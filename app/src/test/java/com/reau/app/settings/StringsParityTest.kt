package com.reau.app.settings

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies only English resource directories exist and English XML strings are valid with no duplicate keys. */
class StringsParityTest {
    @Test
    fun `only English values directories exist in main and debug`() {
        val mainDirs = File("src/main/res").listFiles { f -> f.isDirectory && f.name.startsWith("values") }.orEmpty().map { it.name }.sorted()
        val debugDirs = File("src/debug/res").listFiles { f -> f.isDirectory && f.name.startsWith("values") }.orEmpty().map { it.name }.sorted()
        assertEquals(listOf("values"), mainDirs)
        assertEquals(listOf("values"), debugDirs)
    }

    @Test
    fun `all English string XML files parse cleanly without duplicate keys`() {
        val files = listOf(File("src/main/res/values"), File("src/debug/res/values"))
            .flatMap { dir -> dir.listFiles { f -> f.extension == "xml" && f.name.startsWith("strings") }.orEmpty().toList() }
        assertTrue("English strings XML files exist", files.isNotEmpty())
        val factory = DocumentBuilderFactory.newInstance()
        val seen = mutableSetOf<String>()
        for (file in files) {
            val doc = factory.newDocumentBuilder().parse(file)
            val nodes = doc.getElementsByTagName("string")
            for (i in 0 until nodes.length) {
                val name = nodes.item(i).attributes.getNamedItem("name").nodeValue
                assertTrue("Duplicate key $name in ${file.name}", seen.add(name))
            }
        }
        assertTrue("Expected >1500 English string keys, got ${seen.size}", seen.size > 1500)
    }
}
