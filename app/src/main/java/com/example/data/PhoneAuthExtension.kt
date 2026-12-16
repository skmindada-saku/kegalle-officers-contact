package com.example.data

import android.content.Context
import com.example.R
import com.example.config.LanguageManager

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
  val noticeResId: Int = R.string.phone_otp_notice,
) {
  fun localizedNotice(context: Context): String = LanguageManager.getString(context, noticeResId)
}

interface PhoneAuthGateway {
  fun capability(): PhoneOtpCapability
}

class DefaultPhoneAuthGateway : PhoneAuthGateway {
  override fun capability(): PhoneOtpCapability = PhoneOtpCapability()
}
