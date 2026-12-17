package com.example.config

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import java.util.Calendar

/**
 * Controls the Christmas & New Year 2027 seasonal theme window and motion preferences.
 * Automatically activates during December 2026 through January 10, 2027, and reverts
 * cleanly to the standard Sri Lankan Police theme starting January 11, 2027.
 */
object SeasonalThemePolicy {
  const val END_YEAR = 2027
  const val END_MONTH_ONE_BASED = 1
  const val END_DAY_OF_MONTH = 10

  fun isFestiveSeasonActive(calendar: Calendar = Calendar.getInstance()): Boolean {
    val year = calendar.get(Calendar.YEAR)
    val monthOneBased = calendar.get(Calendar.MONTH) + 1
    val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    return isFestiveSeasonActive(year, monthOneBased, dayOfMonth)
  }

  fun isFestiveSeasonActive(
    year: Int,
    monthOneBased: Int,
    dayOfMonth: Int,
  ): Boolean {
    return when {
      year == 2026 && monthOneBased == 12 -> dayOfMonth in 1..31
      year == END_YEAR && monthOneBased == END_MONTH_ONE_BASED ->
        dayOfMonth in 1..END_DAY_OF_MONTH
      else -> false
    }
  }

  fun isBatterySaverEnabled(context: Context): Boolean {
    return try {
      val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
      pm?.isPowerSaveMode == true
    } catch (_: Exception) {
      false
    }
  }

  fun isReducedMotionEnabled(context: Context): Boolean {
    return try {
      val scale =
        Settings.Global.getFloat(
          context.applicationContext.contentResolver,
          Settings.Global.ANIMATOR_DURATION_SCALE,
          1f,
        )
      scale <= 0f
    } catch (_: Exception) {
      false
    }
  }

  fun shouldAnimateFestiveEffects(
    context: Context,
    isFestive: Boolean = isFestiveSeasonActive(),
  ): Boolean {
    if (!isFestive) return false
    return !isBatterySaverEnabled(context) && !isReducedMotionEnabled(context)
  }
}
