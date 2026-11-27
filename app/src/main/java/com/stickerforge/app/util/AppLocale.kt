package com.stickerforge.app.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.stickerforge.app.model.AppLanguage
import java.util.Locale

object AppLocale {
    var currentLanguage by mutableStateOf(AppLanguage.AUTO)
        private set

    var isEnglish by mutableStateOf(resolveIsEnglish(AppLanguage.AUTO))
        private set

    fun resolveIsEnglish(
        language: AppLanguage,
        systemLocale: Locale = Locale.getDefault()
    ): Boolean {
        return when (language) {
            AppLanguage.SPANISH -> false
            AppLanguage.ENGLISH -> true
            AppLanguage.AUTO -> !systemLocale.language.equals("es", ignoreCase = true)
        }
    }

    fun updateLanguage(language: AppLanguage, systemLocale: Locale = Locale.getDefault()) {
        currentLanguage = language
        isEnglish = resolveIsEnglish(language, systemLocale)
    }

    fun localizedContext(base: Context, language: AppLanguage = currentLanguage): Context {
        val targetLocale = if (resolveIsEnglish(language)) Locale.ENGLISH else Locale("es")
        val baseResources = base.resources ?: return base
        val config = Configuration(baseResources.configuration)
        config.setLocale(targetLocale)
        val configContext = base.createConfigurationContext(config) ?: return base
        // ContextWrapper preserva la cadena hacia Activity (necesaria para Launchers y BackHandler)
        // mientras delega resources/assets al contexto localizado.
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = configContext.resources
            override fun getAssets(): AssetManager = configContext.assets
        }
    }
}

fun tr(es: String, en: String): String {
    return if (AppLocale.isEnglish) en else es
}
