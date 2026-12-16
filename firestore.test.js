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

async function seedAdmin(uid, role, active) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("adminUsers").doc(uid).set({ role, active });
  });
}

async function seedUserProfile(uid, displayName, mobileNumber) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("userProfiles").doc(uid).set({
      displayName,
      mobileNumber,
    });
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

test("1. Unauthenticated & Anonymous users: cannot read or write officers, userProfiles, or adminUsers", async () => {
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  await seedUserProfile(USER_A_UID, "Officer Alpha", "0711111111");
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
    await assertFails(db.collection("userProfiles").doc(ANON_UID).set({
      displayName: "Anon",
      mobileNumber: "0710000000",
    }));
    await assertFails(db.collection("adminUsers").doc(ADMIN_UID).get());
  }
});

test("2. Unverified Email/Password user: denied reading officers or writing userProfiles", async () => {
  await seedOfficer("c_01", "PC 12345 Test Officer", "0710000001");
  const unverifiedDb = unverifiedEmailContext(UNVERIFIED_UID).firestore();

  await assertFails(unverifiedDb.collection("officers").doc("c_01").get());
  await assertFails(unverifiedDb.collection("officers").get());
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

  // Read/list automatically allowed without userAccess allowlist
  await assertSucceeds(userDb.collection("officers").doc("c_01").get());
  await assertSucceeds(userDb.collection("officers").get());

  // Writes strictly denied for normal USER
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

  // Create own valid profile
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
    })
  );

  // Cannot read, list, update, or delete other users' profiles
  await assertFails(userDb.collection("userProfiles").doc(USER_B_UID).get());
  await assertFails(userDb.collection("userProfiles").get());
  await assertFails(
    userDb.collection("userProfiles").doc(USER_B_UID).set({
      displayName: "Hijack",
      mobileNumber: "0700000000",
    })
  );
  await assertFails(userDb.collection("userProfiles").doc(USER_A_UID).delete());

  // Cannot inject role/admin/active/permissions/token into own userProfiles
  await assertFails(
    userDb.collection("userProfiles").doc("escalation_doc").set({
      displayName: "Attacker",
      mobileNumber: "0710000000",
      role: "admin",
    })
  );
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

  // Admin can read own adminUsers doc & userProfiles list
  await assertSucceeds(adminDb.collection("adminUsers").doc(ADMIN_UID).get());
  await assertSucceeds(adminDb.collection("userProfiles").get());

  // Admin still cannot write to adminUsers from client
  await assertFails(adminDb.collection("adminUsers").doc(USER_A_UID).set({ role: "admin", active: true }));

  // Admin can add & update valid two-field officers (Sinhala & empty mobile supported)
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

  // Delete remains strictly forbidden even for Admin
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
      nic: "900000000V",
    })
  );
  await assertFails(
    adminDb.collection("officers").doc("c_01").update({
      updatedAt: new Date(),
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
  await assertFails(
    adminDb.collection("officers").doc("c_bad_3").set({
      displayName: "PC 12345 Missing Mobile",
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

  // Admin revoked in Firebase Console
  await seedAdmin(ADMIN_UID, "admin", false);
  await assertFails(
    adminDb.collection("officers").doc("c_01").update({ mobileNumber: "0719999999" })
  );
  // Still retains read access as a verified user
  await assertSucceeds(adminDb.collection("officers").get());

  // Legacy userAccess collection is completely locked from client access
  await assertFails(adminDb.collection("userAccess").doc(ADMIN_UID).get());
  await assertFails(adminDb.collection("userAccess").doc(ADMIN_UID).set({ active: true }));
});
