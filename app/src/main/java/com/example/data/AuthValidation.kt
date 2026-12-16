package com.example.data

import androidx.annotation.StringRes
import com.example.R

data class ValidationError(
  @StringRes val resId: Int,
  val fallbackMessage: String,
)

object AuthValidation {
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
  private val ALLOWED_PHONE_CHARS = Regex("^[+]?[0-9\\s\\-()]+$")

  fun normalizeMobileNumber(input: String): String {
    return input.trim().replace(Regex("\\s+"), " ")
  }

  fun validateFullNameError(name: String): ValidationError? {
    val clean = name.trim()
    return when {
      clean.isEmpty() ->
        ValidationError(R.string.error_name_empty, "සම්පූර්ණ නම ඇතුළත් කරන්න.")
      clean.length < 2 ->
        ValidationError(R.string.error_name_too_short, "නම අක්ෂර 2 කට වඩා වැඩි විය යුතුය.")
      clean.length > 200 ->
        ValidationError(R.string.error_name_too_long, "නම අක්ෂර 200 ට වඩා අඩු විය යුතුය.")
      else -> null
    }
  }

  fun validateEmailError(email: String): ValidationError? {
    val clean = email.trim()
    return when {
      clean.isEmpty() ->
        ValidationError(R.string.error_email_empty, "විද්‍යුත් තැපෑල ඇතුළත් කරන්න.")
      !EMAIL_REGEX.matches(clean) ->
        ValidationError(R.string.error_email_invalid, "වලංගු විද්‍යුත් තැපැල් ලිපිනයක් ඇතුළත් කරන්න.")
      else -> null
    }
  }

  fun validateMobileNumberError(mobile: String, required: Boolean): ValidationError? {
    val clean = normalizeMobileNumber(mobile)
    if (clean.isEmpty()) {
      return if (required) {
        ValidationError(R.string.error_mobile_empty, "ජංගම දුරකථන අංකය ඇතුළත් කරන්න.")
      } else {
        null
      }
    }
    if (clean.length > 40) {
      return ValidationError(
        R.string.error_mobile_too_long,
        "දුරකථන අංකය අක්ෂර 40 ට වඩා අඩු විය යුතුය.",
      )
    }
    if (!ALLOWED_PHONE_CHARS.matches(clean)) {
      return ValidationError(
        R.string.error_mobile_chars,
        "දුරකථන අංකයට ඉලක්කම් සහ + ලකුණ පමණක් භාවිත කරන්න.",
      )
    }
    val digits = clean.count { it.isDigit() }
    if (digits < 9 || digits > 15) {
      return ValidationError(
        R.string.error_mobile_invalid,
        "වලංගු දුරකථන අංකයක් ඇතුළත් කරන්න (උදා: 0712345678 හෝ +94712345678).",
      )
    }
    return null
  }

  fun validatePasswordError(password: String): ValidationError? {
    return when {
      password.isEmpty() ->
        ValidationError(R.string.error_password_empty, "මුරපදය ඇතුළත් කරන්න.")
      password.length < 6 ->
        ValidationError(R.string.error_password_short, "මුරපදය අවම වශයෙන් අක්ෂර 6 ක් විය යුතුය.")
      else -> null
    }
  }

  fun validateConfirmPasswordError(password: String, confirmPassword: String): ValidationError? {
    return when {
      confirmPassword.isEmpty() ->
        ValidationError(R.string.error_confirm_password_empty, "මුරපදය නැවත ඇතුළත් කරන්න.")
      password != confirmPassword ->
        ValidationError(R.string.error_password_mismatch, "මුරපද දෙක නොගැළපේ.")
      else -> null
    }
  }

  fun validateFullName(name: String): String? = validateFullNameError(name)?.fallbackMessage

  fun validateEmail(email: String): String? = validateEmailError(email)?.fallbackMessage

  fun validateMobileNumber(mobile: String, required: Boolean): String? =
    validateMobileNumberError(mobile, required)?.fallbackMessage

  fun validatePassword(password: String): String? = validatePasswordError(password)?.fallbackMessage

  fun validateConfirmPassword(password: String, confirmPassword: String): String? =
    validateConfirmPasswordError(password, confirmPassword)?.fallbackMessage
}
