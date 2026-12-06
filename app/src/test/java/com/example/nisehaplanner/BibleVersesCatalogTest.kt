package com.example.nisehaplanner

import com.example.nisehaplanner.data.bible.BibleVersesCatalog
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BibleVersesCatalogTest {

    private fun loadBuiltInSins(assetName: String = "sins_am.json"): List<SinItem> {
        val candidates = listOf(
            File("src/main/assets/$assetName"),
            File("app/src/main/assets/$assetName")
        )
        val jsonFile = candidates.first { it.exists() }
        val listType = object : TypeToken<List<SinItem>>() {}.type
        return Gson().fromJson(jsonFile.readText(Charsets.UTF_8), listType)
    }

    @Test
    fun allExtraReferencesInSinsJson_haveDistinctVerseContent() {
        verifyExtraReferences(loadBuiltInSins("sins_am.json"), AppLanguage.AMHARIC)
    }

    @Test
    fun allExtraReferencesInTigrinyaSinsJson_haveDistinctVerseContent() {
        verifyExtraReferences(loadBuiltInSins("sins_ti.json"), AppLanguage.TIGRINYA)
    }

    private fun verifyExtraReferences(sins: List<SinItem>, language: AppLanguage) {
        assertTrue(sins.isNotEmpty())
        val catalog = when (language) {
            AppLanguage.AMHARIC -> BibleVersesCatalog.extraVersesByReference
            AppLanguage.TIGRINYA -> BibleVersesCatalog.extraVersesTiByReference
        }

        for (sin in sins) {
            val extraRefs = sin.extraReferencesAm
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            assertEquals(
                sin.verseTextAm,
                BibleVersesCatalog.resolveVerseText(sin.verseReferenceAm, sin, language)
            )

            for (extraRef in extraRefs) {
                assertTrue(
                    "Missing $language verse content in BibleVersesCatalog for: $extraRef",
                    catalog.containsKey(extraRef)
                )
                val resolved = BibleVersesCatalog.resolveVerseText(extraRef, sin, language)
                assertTrue("Blank $language verse content for: $extraRef", resolved.isNotBlank())
                assertNotEquals(
                    "Extra reference $extraRef ($language) fell back to primary verse text",
                    sin.verseTextAm,
                    resolved
                )
            }
        }
    }
}
