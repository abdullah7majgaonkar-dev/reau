package com.reau.app.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies the app is configured as English-only. */
class AppLanguagesTest {
    @Test
    fun `only English is configured in AppLanguage and locales_config`() {
        assertEquals(listOf(AppLanguage.EN), AppLanguage.entries)
        assertEquals(AppLanguage.EN, AppLanguages.fromTag("pt-BR"))
        assertEquals(AppLanguage.EN, AppLanguages.fromTag("hi"))
        assertEquals(AppLanguage.EN, AppLanguages.fromTag(null))
        assertEquals(AppLanguage.EN, AppLanguages.fromTag("en"))
        val config = File("src/main/res/xml/locales_config.xml").readText()
        assertTrue(config.contains("""android:name="en""""))
        assertEquals(1, Regex("""<locale\s""").findAll(config).count())
    }
}
