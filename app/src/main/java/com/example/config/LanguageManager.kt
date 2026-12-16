package com.example.config

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import java.util.Locale

enum class AppLanguage(val tag: String, val nativeLabel: String) {
  SINHALA("si", "සිංහල"),
  ENGLISH("en", "English");

  val locale: Locale
    get() = Locale.forLanguageTag(tag)

  companion object {
    fun fromTag(tag: String?): AppLanguage {
      return when (tag?.lowercase(Locale.ROOT)?.trim()) {
        "en" -> ENGLISH
        else -> SINHALA
      }
    }
  }
}

class LocalizedContextWrapper(
  base: Context,
  private val localizedResources: Resources,
) : ContextWrapper(base) {
  override fun getResources(): Resources = localizedResources

  override fun getAssets(): AssetManager = localizedResources.assets
}

object LanguageManager {
  const val PREFS_NAME = "kegalle_ui_prefs"
  const val KEY_APP_LANGUAGE = "app_language"

  fun getSavedLanguage(context: Context): AppLanguage {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SINHALA.tag))
  }

  fun saveLanguage(context: Context, language: AppLanguage) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_APP_LANGUAGE, language.tag).apply()
    Locale.setDefault(language.locale)
  }

  fun createLocalizedConfiguration(baseContext: Context, language: AppLanguage): Configuration {
    val locale = language.locale
    Locale.setDefault(locale)
    val config = Configuration(baseContext.resources.configuration)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      config.setLocale(locale)
      config.setLocales(android.os.LocaleList(locale))
    } else {
      @Suppress("DEPRECATION")
      config.locale = locale
    }
    config.setLayoutDirection(locale)
    return config
  }

  fun wrapActivityContext(baseContext: Context, language: AppLanguage): ContextWrapper {
    val config = createLocalizedConfiguration(baseContext, language)
    val configContext = baseContext.createConfigurationContext(config)
    return LocalizedContextWrapper(baseContext, configContext.resources)
  }

  fun localizedContext(context: Context): Context {
    val language = getSavedLanguage(context)
    val config = createLocalizedConfiguration(context, language)
    return context.createConfigurationContext(config)
  }

  fun getString(context: Context, resId: Int, vararg formatArgs: Any): String {
    val localized = localizedContext(context)
    return if (formatArgs.isEmpty()) {
      localized.getString(resId)
    } else {
      localized.getString(resId, *formatArgs)
    }
  }
}
