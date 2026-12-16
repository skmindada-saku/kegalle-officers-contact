package com.example.data

object AuthValidation {
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
  private val ALLOWED_PHONE_CHARS = Regex("^[+]?[0-9\\s\\-()]+$")

  fun normalizeMobileNumber(input: String): String {
    return input.trim().replace(Regex("\\s+"), " ")
  }

  fun validateFullName(name: String): String? {
    val clean = name.trim()
    return when {
      clean.isEmpty() -> "සම්පූර්ණ නම ඇතුළත් කරන්න."
      clean.length < 2 -> "නම අක්ෂර 2 කට වඩා වැඩි විය යුතුය."
      clean.length > 200 -> "නම අක්ෂර 200 ට වඩා අඩු විය යුතුය."
      else -> null
    }
  }

  fun validateEmail(email: String): String? {
    val clean = email.trim()
    return when {
      clean.isEmpty() -> "විද්‍යුත් තැපෑල ඇතුළත් කරන්න."
      !EMAIL_REGEX.matches(clean) -> "වලංගු විද්‍යුත් තැපැල් ලිපිනයක් ඇතුළත් කරන්න."
      else -> null
    }
  }

  fun validateMobileNumber(mobile: String, required: Boolean): String? {
    val clean = normalizeMobileNumber(mobile)
    if (clean.isEmpty()) {
      return if (required) "ජංගම දුරකථන අංකය ඇතුළත් කරන්න." else null
    }
    if (clean.length > 40) {
      return "දුරකථන අංකය අක්ෂර 40 ට වඩා අඩු විය යුතුය."
    }
    if (!ALLOWED_PHONE_CHARS.matches(clean)) {
      return "දුරකථන අංකයට ඉලක්කම් සහ + ලකුණ පමණක් භාවිත කරන්න."
    }
    val digits = clean.count { it.isDigit() }
    if (digits < 9 || digits > 15) {
      return "වලංගු දුරකථන අංකයක් ඇතුළත් කරන්න (උදා: 0712345678 හෝ +94712345678)."
    }
    return null
  }

  fun validatePassword(password: String): String? {
    return when {
      password.isEmpty() -> "මුරපදය ඇතුළත් කරන්න."
      password.length < 6 -> "මුරපදය අවම වශයෙන් අක්ෂර 6 ක් විය යුතුය."
      else -> null
    }
  }

  fun validateConfirmPassword(password: String, confirmPassword: String): String? {
    return when {
      confirmPassword.isEmpty() -> "මුරපදය නැවත ඇතුළත් කරන්න."
      password != confirmPassword -> "මුරපද දෙක නොගැළපේ."
      else -> null
    }
  }
}
