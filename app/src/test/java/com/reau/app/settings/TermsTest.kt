package com.reau.app.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies English-only Terms of Use asset and metadata. */
class TermsTest {
    @Test
    fun `only English terms are bundled and load cleanly`() {
        assertEquals(listOf(AppLanguage.EN), Terms.TEXTS.keys.toList())
        assertEquals(AppLanguage.EN, Terms.FALLBACK)
        assertEquals(AppLanguage.EN, Terms.languageOf("pt"))
        assertEquals(AppLanguage.EN, Terms.languageOf("en"))
        val asset = File("src/main/assets/${Terms.TEXTS.getValue(AppLanguage.EN).asset}")
        assertTrue("English terms asset exists", asset.isFile)
        val blocks = Terms.parse(asset.readText())
        assertTrue("Parsed terms contain blocks", blocks.isNotEmpty())
        val allTerms = File("src/main/assets/terms").listFiles().orEmpty().map { it.name }.sorted()
        assertEquals(listOf("terms.en.md"), allTerms)
    }
}
