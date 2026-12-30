package com.reau.app.settings

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.StringRes
import com.reau.app.R
import java.util.Locale

/**
 * The app is English-only.
 */
enum class AppLanguage(val tag: String, @param:StringRes val nameRes: Int) {
    EN("en", R.string.language_en),
}

/**
 * Locks the app locale to English across all Android versions.
 */
object AppLanguages {
    fun fromTag(@Suppress("UnusedParameter") tag: String?): AppLanguage = AppLanguage.EN

    fun current(@Suppress("UnusedParameter") context: Context): AppLanguage = AppLanguage.EN

    fun set(@Suppress("UnusedParameter") activity: Activity, @Suppress("UnusedParameter") language: AppLanguage) = Unit

    fun wrap(base: Context): Context {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(Locale.ENGLISH)
        return base.createConfigurationContext(configuration)
    }

    internal fun localeList(@Suppress("UnusedParameter") language: AppLanguage): LocaleList =
        LocaleList.forLanguageTags(AppLanguage.EN.tag)
}
