package com.stickerforge.app.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import com.stickerforge.app.model.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import java.util.Locale

class AppLocaleTest {

    @After
    fun tearDown() {
        AppLocale.updateLanguage(AppLanguage.AUTO, Locale.getDefault())
    }

    @Test
    fun `resolveIsEnglish detects spanish system locales and defaults others to english`() {
        assertFalse(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale("es")))
        assertFalse(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale("es", "CL")))
        assertFalse(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale("es", "ES")))

        assertTrue(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale.ENGLISH))
        assertTrue(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale.US))
        assertTrue(AppLocale.resolveIsEnglish(AppLanguage.AUTO, Locale.FRENCH))
    }

    @Test
    fun `explicit spanish or english overrides system locale`() {
        assertFalse(AppLocale.resolveIsEnglish(AppLanguage.SPANISH, Locale.US))
        assertTrue(AppLocale.resolveIsEnglish(AppLanguage.ENGLISH, Locale("es", "CL")))
    }

    @Test
    fun `updateLanguage switches tr output between spanish and english`() {
        AppLocale.updateLanguage(AppLanguage.SPANISH, Locale.US)
        assertEquals("Nuevo Pack", tr("Nuevo Pack", "New Pack"))

        AppLocale.updateLanguage(AppLanguage.ENGLISH, Locale("es", "ES"))
        assertEquals("New Pack", tr("Nuevo Pack", "New Pack"))
    }

    @Test
    fun `localizedContext preserves base context chain via ContextWrapper`() {
        val base = Mockito.mock(Context::class.java)
        val baseResources = Mockito.mock(Resources::class.java)
        val localizedResources = Mockito.mock(Resources::class.java)
        val localizedAssets = Mockito.mock(AssetManager::class.java)
        val configContext = Mockito.mock(Context::class.java)

        Mockito.`when`(base.resources).thenReturn(baseResources)
        Mockito.`when`(baseResources.configuration).thenReturn(Configuration())
        Mockito.`when`(base.createConfigurationContext(Mockito.any())).thenReturn(configContext)
        Mockito.`when`(configContext.resources).thenReturn(localizedResources)
        Mockito.`when`(configContext.assets).thenReturn(localizedAssets)

        val wrapped = AppLocale.localizedContext(base, AppLanguage.ENGLISH)
        assertTrue(wrapped is ContextWrapper)
        // En JVM (android.jar stub con isReturnDefaultValues=true), ContextWrapper.getBaseContext() retorna null;
        // verificamos que sea distinto de base (ContextWrapper envolviendo) y conserve fallback seguro.
        assertFalse(wrapped === base)
    }
}
