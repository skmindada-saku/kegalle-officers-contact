package com.example.data

/**
 * Architectural extension point for Firebase Phone OTP authentication.
 *
 * Firebase Spark Plan Notice:
 * Production SMS OTP delivery requires Firebase Blaze (Pay-as-you-go) SMS quotas
 * and Play Integrity / reCAPTCHA configuration. Unverified phone numbers are NEVER
 * accepted as authentication proof.
 */
data class PhoneOtpCapability(
  val isEnabledInBuild: Boolean = false,
  val planNoticeSi: String =
    "දුරකථන OTP (SMS) පිවිසුම විකල්ප විශේෂාංගයක් ලෙස සැලසුම් කර ඇත. " +
      "දැනට Firebase Spark සැලැස්ම භාවිත කරන බැවින් නිෂ්පාදන SMS OTP සඳහා Blaze සැලැස්ම සහ Play Integrity සැකසීම අවශ්‍ය වේ. " +
      "කරුණාකර Google හෝ Email/Password මඟින් පිවිසෙන්න.",
)

interface PhoneAuthGateway {
  fun capability(): PhoneOtpCapability
}

class DefaultPhoneAuthGateway : PhoneAuthGateway {
  override fun capability(): PhoneOtpCapability = PhoneOtpCapability()
}
