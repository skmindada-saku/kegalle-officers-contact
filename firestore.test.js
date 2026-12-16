const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const USER_A_UID = "user_alpha_001";
const USER_B_UID = "user_beta_002";
const ADMIN_UID = "admin_kegalle_001";
const INACTIVE_ADMIN_UID = "admin_revoked_002";
const NON_ADMIN_ROLE_UID = "admin_wrong_role_003";
const UNVERIFIED_UID = "user_unverified_004";
const ANON_UID = "user_anonymous_005";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  return new Date(Date.now() - 2000);
}

async function seedAdmin(uid, role, active) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("adminUsers").doc(uid).set({ role, active });
  });
}

async function seedUserProfile(uid, displayName, mobileNumber, directoryConsent) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const data = { displayName, mobileNumber };
    if (typeof directoryConsent === "boolean") {
      data.directoryConsent = directoryConsent;
    }
    await context.firestore().collection("userProfiles").doc(uid).set(data);
  });
}

async function seedOfficer(docId, displayName, mobileNumber) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("officers").doc(docId).set({
      displayName,
      mobileNumber,
    });
  });
}

async function seedConsentedDirectoryEntry(uid, publicDocId, displayName, mobileNumber) {
  const ts = pastTimestamp();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("userProfiles").doc(uid).set({
      displayName,
      mobileNumber,
      directoryConsent: true,
    });
    await db.collection("userDirectoryOwners").doc(uid).set({
      publicDocId,
      updatedAt: ts,
    });
    await db.collection("publicUserDirectory").doc(publicDocId).set({
      displayName,
      mobileNumber,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

function verifiedContext(uid) {
  return testEnv.authenticatedContext(uid, {
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  });
}

function unverifiedEmailContext(uid) {
  return testEnv.authenticatedContext(uid, {
    email_verified: false,
    firebase: { sign_in_provider: "password" },
  });
}

function anonymousContext(uid) {
  return testEnv.authenticatedContext(uid, {
    email_verified: false,
    firebase: { sign_in_provider: "anonymous" },
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("1. Unauthenticated & Anonymous users: cannot read or write officers, userProfiles, publicUserDirectory, userDirectoryOwners, or adminUsers", async () => {
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  await seedConsentedDirectoryEntry(USER_A_UID, "pub_rand_001", "Officer Alpha", "0711111111");
  await seedAdmin(ADMIN_UID, "admin", true);

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const anonDb = anonymousContext(ANON_UID).firestore();

  for (const db of [unauthDb, anonDb]) {
    await assertFails(db.collection("officers").doc("c_01").get());
    await assertFails(db.collection("officers").get());
    await assertFails(
      db.collection("officers").doc("c_02").set({
        displayName: "SI 99999 Test",
        mobileNumber: "0770000002",
      })
    );
    await assertFails(db.collection("userProfiles").doc(USER_A_UID).get());
    await assertFails(db.collection("publicUserDirectory").doc("pub_rand_001").get());
    await assertFails(db.collection("publicUserDirectory").get());
    await assertFails(db.collection("userDirectoryOwners").doc(USER_A_UID).get());
    await assertFails(db.collection("adminUsers").doc(ADMIN_UID).get());
  }
});

test("2. Unverified Email/Password user: denied reading officers, publicUserDirectory, or writing userProfiles", async () => {
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  await seedConsentedDirectoryEntry(USER_A_UID, "pub_rand_001", "Officer Alpha", "0711111111");
  const unverifiedDb = unverifiedEmailContext(UNVERIFIED_UID).firestore();

  await assertFails(unverifiedDb.collection("officers").doc("c_01").get());
  await assertFails(unverifiedDb.collection("officers").get());
  await assertFails(unverifiedDb.collection("publicUserDirectory").get());
  await assertFails(
    unverifiedDb.collection("userProfiles").doc(UNVERIFIED_UID).set({
      displayName: "Unverified User",
      mobileNumber: "0710000099",
    })
  );
});

test("3. Verified normal USER (no userAccess doc required): CAN read officers, CANNOT create/update/delete officers", async () => {
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  const userDb = verifiedContext(USER_A_UID).firestore();

  await assertSucceeds(userDb.collection("officers").doc("c_01").get());
  await assertSucceeds(userDb.collection("officers").get());

  await assertFails(
    userDb.collection("officers").doc("c_02").set({
      displayName: "PC 22222 Unauthorized Write",
      mobileNumber: "0710000002",
    })
  );
  await assertFails(
    userDb.collection("officers").doc("c_01").update({
      mobileNumber: "0719999999",
    })
  );
  await assertFails(userDb.collection("officers").doc("c_01").delete());
});

test("4. Normal USER: CAN create/read/update own userProfiles/{uid}, CANNOT read/write other profiles or escalate privilege fields", async () => {
  await seedUserProfile(USER_B_UID, "Officer Beta", "0772222222");
  const userDb = verifiedContext(USER_A_UID).firestore();

  await assertSucceeds(
    userDb.collection("userProfiles").doc(USER_A_UID).set({
      displayName: "PC 10101 Saman Kumara",
      mobileNumber: "0711111111",
    })
  );
  await assertSucceeds(userDb.collection("userProfiles").doc(USER_A_UID).get());
  await assertSucceeds(
    userDb.collection("userProfiles").doc(USER_A_UID).update({
      mobileNumber: "0713333333",
      directoryConsent: false,
    })
  );

  await assertFails(userDb.collection("userProfiles").doc(USER_B_UID).get());
  await assertFails(userDb.collection("userProfiles").get());
  await assertFails(
    userDb.collection("userProfiles").doc(USER_B_UID).set({
      displayName: "Hijack",
      mobileNumber: "0700000000",
    })
  );
  await assertFails(userDb.collection("userProfiles").doc(USER_A_UID).delete());

  await assertFails(
    userDb.collection("userProfiles").doc(USER_A_UID).update({
      role: "admin",
      active: true,
    })
  );
  await assertFails(
    userDb.collection("userProfiles").doc(USER_A_UID).update({
      admin: true,
    })
  );
});

test("5. Normal USER: CANNOT write adminUsers/{uid} to self-promote, CANNOT read other adminUsers docs or list adminUsers", async () => {
  await seedAdmin(ADMIN_UID, "admin", true);
  const userDb = verifiedContext(USER_A_UID).firestore();

  await assertFails(userDb.collection("adminUsers").doc(USER_A_UID).set({ role: "admin", active: true }));
  await assertFails(userDb.collection("adminUsers").doc(ADMIN_UID).get());
  await assertFails(userDb.collection("adminUsers").get());
  await assertFails(userDb.collection("adminUsers").doc(ADMIN_UID).update({ active: false }));
  await assertFails(userDb.collection("adminUsers").doc(ADMIN_UID).delete());
});

test("6. Active ADMIN: CAN read own adminUsers, read/list userProfiles count, and read/create/update two-field officers; CANNOT delete officers", async () => {
  await seedAdmin(ADMIN_UID, "admin", true);
  await seedUserProfile(USER_A_UID, "Officer Alpha", "0711111111");
  const adminDb = verifiedContext(ADMIN_UID).firestore();

  await assertSucceeds(adminDb.collection("adminUsers").doc(ADMIN_UID).get());
  await assertSucceeds(adminDb.collection("userProfiles").get());
  await assertFails(adminDb.collection("adminUsers").doc(USER_A_UID).set({ role: "admin", active: true }));

  await assertSucceeds(
    adminDb.collection("officers").doc("imp_001").set({
      displayName: "පො.කො. 45120 කේ.පී. සමන්",
      mobileNumber: "0710000011",
    })
  );
  await assertSucceeds(
    adminDb.collection("officers").doc("imp_002").set({
      displayName: "IP 10203 A.B. Perera",
      mobileNumber: "",
    })
  );
  await assertSucceeds(
    adminDb.collection("officers").doc("imp_002").update({
      mobileNumber: "+94770000022",
    })
  );
  await assertSucceeds(adminDb.collection("officers").get());
  await assertFails(adminDb.collection("officers").doc("imp_001").delete());
});

test("7. Inactive or non-admin role in adminUsers: CANNOT add or edit officers", async () => {
  await seedAdmin(INACTIVE_ADMIN_UID, "admin", false);
  await seedAdmin(NON_ADMIN_ROLE_UID, "user", true);
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");

  for (const uid of [INACTIVE_ADMIN_UID, NON_ADMIN_ROLE_UID]) {
    const db = verifiedContext(uid).firestore();
    await assertSucceeds(db.collection("officers").get());
    await assertFails(
      db.collection("officers").doc("c_02").set({
        displayName: "PC 33333 Blocked",
        mobileNumber: "0710000003",
      })
    );
    await assertFails(
      db.collection("officers").doc("c_01").update({
        mobileNumber: "0719999999",
      })
    );
  }
});

test("8. Schema enforcement for officers: reject extra fields, wrong types, missing fields, or empty displayName even for Admin", async () => {
  await seedAdmin(ADMIN_UID, "admin", true);
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  const adminDb = verifiedContext(ADMIN_UID).firestore();

  await assertFails(
    adminDb.collection("officers").doc("c_extra_1").set({
      id: "c_extra_1",
      displayName: "PC 11111 Test",
      mobileNumber: "0710000001",
    })
  );
  await assertFails(
    adminDb.collection("officers").doc("c_extra_2").set({
      displayName: "PC 11111 Test",
      mobileNumber: "0710000001",
      branch: "Kegalle",
    })
  );
  await assertFails(
    adminDb.collection("officers").doc("c_bad_1").set({
      displayName: "   ",
      mobileNumber: "0710000001",
    })
  );
  await assertFails(
    adminDb.collection("officers").doc("c_bad_2").set({
      displayName: "PC 12345 Numeric Mobile",
      mobileNumber: 710000001,
    })
  );
});

test("9. Real-time admin revocation & legacy userAccess lockdown", async () => {
  await seedAdmin(ADMIN_UID, "admin", true);
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  const adminDb = verifiedContext(ADMIN_UID).firestore();

  await assertSucceeds(
    adminDb.collection("officers").doc("c_01").update({ mobileNumber: "0718888888" })
  );

  await seedAdmin(ADMIN_UID, "admin", false);
  await assertFails(
    adminDb.collection("officers").doc("c_01").update({ mobileNumber: "0719999999" })
  );
  await assertSucceeds(adminDb.collection("officers").get());

  await assertFails(adminDb.collection("userAccess").doc(ADMIN_UID).get());
  await assertFails(adminDb.collection("userAccess").doc(ADMIN_UID).set({ active: true }));
});

test("10. Public User Directory: consent OFF prevents publishing; consent ON atomically publishes public entry + ownership mapping", async () => {
  const userADb = verifiedContext(USER_A_UID).firestore();
  const userBDb = verifiedContext(USER_B_UID).firestore();
  const ts = pastTimestamp();
  const publicDocId = "pub_random_alpha_991";

  // Without consent=true in batch, creating publicUserDirectory or userDirectoryOwners MUST fail
  await assertFails(
    userADb.collection("publicUserDirectory").doc(publicDocId).set({
      displayName: "PC 10101 Saman",
      mobileNumber: "0711111111",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid atomic batch with consent ON succeeds
  const batch = userADb.batch();
  batch.set(userADb.collection("userProfiles").doc(USER_A_UID), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    directoryConsent: true,
  });
  batch.set(userADb.collection("userDirectoryOwners").doc(USER_A_UID), {
    publicDocId,
    updatedAt: ts,
  });
  batch.set(userADb.collection("publicUserDirectory").doc(publicDocId), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Other signed-in user CAN read publicUserDirectory, CANNOT read userDirectoryOwners
  const readSnap = await assertSucceeds(userBDb.collection("publicUserDirectory").get());
  if (readSnap.size !== 1) {
    throw new Error(`Expected 1 public entry, got ${readSnap.size}`);
  }
  await assertFails(userBDb.collection("userDirectoryOwners").doc(USER_A_UID).get());
  await assertFails(userBDb.collection("userDirectoryOwners").get());
});

test("11. Public User Directory: rejects using Firebase UID as publicDocId and rejects email/uid/extra fields", async () => {
  const userADb = verifiedContext(USER_A_UID).firestore();
  const ts = pastTimestamp();

  // Attempt to use own UID as public document ID -> MUST fail
  const uidBatch = userADb.batch();
  uidBatch.set(userADb.collection("userProfiles").doc(USER_A_UID), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    directoryConsent: true,
  });
  uidBatch.set(userADb.collection("userDirectoryOwners").doc(USER_A_UID), {
    publicDocId: USER_A_UID,
    updatedAt: ts,
  });
  uidBatch.set(userADb.collection("publicUserDirectory").doc(USER_A_UID), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(uidBatch.commit());

  // Attempt to include email or uid inside publicUserDirectory -> MUST fail
  const extraFieldBatch = userADb.batch();
  const randId = "pub_random_alpha_992";
  extraFieldBatch.set(userADb.collection("userProfiles").doc(USER_A_UID), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    directoryConsent: true,
  });
  extraFieldBatch.set(userADb.collection("userDirectoryOwners").doc(USER_A_UID), {
    publicDocId: randId,
    updatedAt: ts,
  });
  extraFieldBatch.set(userADb.collection("publicUserDirectory").doc(randId), {
    displayName: "PC 10101 Saman",
    mobileNumber: "0711111111",
    email: "leak@example.com",
    uid: USER_A_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(extraFieldBatch.commit());
});

test("12. Public User Directory: cross-user ownership hijacking, editing, and deletion strictly blocked", async () => {
  const victimPublicId = "pub_victim_doc_777";
  await seedConsentedDirectoryEntry(USER_A_UID, victimPublicId, "Victim Officer", "0711111111");

  const attackerDb = verifiedContext(USER_B_UID).firestore();
  const ts = pastTimestamp();

  // Attacker cannot update or delete Victim's public document directly
  await assertFails(
    attackerDb.collection("publicUserDirectory").doc(victimPublicId).update({
      displayName: "Hijacked Name",
      mobileNumber: "0700000000",
      updatedAt: ts,
    })
  );
  await assertFails(attackerDb.collection("publicUserDirectory").doc(victimPublicId).delete());

  // Attacker cannot create false ownership mapping pointing to Victim's existing public document
  const hijackBatch = attackerDb.batch();
  hijackBatch.set(attackerDb.collection("userProfiles").doc(USER_B_UID), {
    displayName: "Attacker",
    mobileNumber: "0779999999",
    directoryConsent: true,
  });
  hijackBatch.set(attackerDb.collection("userDirectoryOwners").doc(USER_B_UID), {
    publicDocId: victimPublicId,
    updatedAt: ts,
  });
  await assertFails(hijackBatch.commit());
});

test("13. Public User Directory: owner CAN update name/mobile preserving createdAt, and revoking consent removes public entry & owner mapping", async () => {
  const publicId = "pub_owner_doc_555";
  await seedConsentedDirectoryEntry(USER_A_UID, publicId, "Initial Name", "0711111111");

  const userADb = verifiedContext(USER_A_UID).firestore();
  const existingDoc = await assertSucceeds(userADb.collection("publicUserDirectory").doc(publicId).get());
  const originalCreatedAt = existingDoc.data().createdAt;
  const ts = pastTimestamp();

  // Owner updates name & mobile cleanly
  const updateBatch = userADb.batch();
  updateBatch.set(userADb.collection("userProfiles").doc(USER_A_UID), {
    displayName: "Updated Name",
    mobileNumber: "0712223334",
    directoryConsent: true,
  });
  updateBatch.set(userADb.collection("userDirectoryOwners").doc(USER_A_UID), {
    publicDocId: publicId,
    updatedAt: ts,
  });
  updateBatch.update(userADb.collection("publicUserDirectory").doc(publicId), {
    displayName: "Updated Name",
    mobileNumber: "0712223334",
    createdAt: originalCreatedAt,
    updatedAt: ts,
  });
  await assertSucceeds(updateBatch.commit());

  // Owner revokes consent -> removes public entry and ownership mapping atomically
  const revokeBatch = userADb.batch();
  revokeBatch.set(userADb.collection("userProfiles").doc(USER_A_UID), {
    displayName: "Updated Name",
    mobileNumber: "0712223334",
    directoryConsent: false,
  });
  revokeBatch.delete(userADb.collection("publicUserDirectory").doc(publicId));
  revokeBatch.delete(userADb.collection("userDirectoryOwners").doc(USER_A_UID));
  await assertSucceeds(revokeBatch.commit());

  const afterRevoke = await assertSucceeds(userADb.collection("publicUserDirectory").doc(publicId).get());
  if (afterRevoke.exists) {
    throw new Error("Public entry should be deleted when consent is revoked");
  }
});
