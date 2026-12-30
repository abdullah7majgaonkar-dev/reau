package com.reau.app.ui

import com.reau.app.settings.AppLanguage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies the Settings language row reflects the English-only configuration. */
class LanguageChoiceTest {
    @Test
    fun `language group shows English only without non-English choices`() {
        assertEquals(listOf(AppLanguage.EN), AppLanguage.entries)
        val settings = File("src/main/java/com/reau/app/ui/SettingsScreen.kt").readText()
        assertTrue(settings.contains("AppLanguage.EN.nameRes"))
    }
}
