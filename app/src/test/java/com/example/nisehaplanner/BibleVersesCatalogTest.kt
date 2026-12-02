package com.example.nisehaplanner

import com.example.nisehaplanner.data.bible.BibleVersesCatalog
import com.example.nisehaplanner.data.local.entity.SinItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BibleVersesCatalogTest {

    private fun loadBuiltInSins(): List<SinItem> {
        val candidates = listOf(
            File("src/main/assets/sins_am.json"),
            File("app/src/main/assets/sins_am.json")
        )
        val jsonFile = candidates.first { it.exists() }
        val listType = object : TypeToken<List<SinItem>>() {}.type
        return Gson().fromJson(jsonFile.readText(Charsets.UTF_8), listType)
    }

    @Test
    fun allExtraReferencesInSinsJson_haveDistinctVerseContent() {
        val sins = loadBuiltInSins()
        assertTrue(sins.isNotEmpty())

        for (sin in sins) {
            val extraRefs = sin.extraReferencesAm
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            assertEquals(
                sin.verseTextAm,
                BibleVersesCatalog.resolveVerseText(sin.verseReferenceAm, sin)
            )

            for (extraRef in extraRefs) {
                assertTrue(
                    "Missing verse content in BibleVersesCatalog for: $extraRef",
                    BibleVersesCatalog.extraVersesByReference.containsKey(extraRef)
                )
                val resolved = BibleVersesCatalog.resolveVerseText(extraRef, sin)
                assertTrue("Blank verse content for: $extraRef", resolved.isNotBlank())
                assertNotEquals(
                    "Extra reference $extraRef fell back to primary verse text",
                    sin.verseTextAm,
                    resolved
                )
            }
        }
    }
}
