package com.example.nisehaplanner

import com.example.nisehaplanner.data.bible.BibleVersesCatalog
import com.example.nisehaplanner.data.confession.ConfessionStatementsCatalog
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class TigrinyaLocalizationTest {

    private fun resolveProjectFile(relativeToApp: String): File {
        return listOf(
            File(relativeToApp),
            File("app/$relativeToApp")
        ).first { it.exists() }
    }

    private fun parseStringResources(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            map[element.getAttribute("name")] = element.textContent
        }
        return map
    }

    @Test
    fun appLanguage_fromCode_resolvesSafelyWithAmharicDefault() {
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode("am"))
        assertEquals(AppLanguage.TIGRINYA, AppLanguage.fromCode("ti"))
        assertEquals(AppLanguage.TIGRINYA, AppLanguage.fromCode("TI"))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode("en"))
    }

    @Test
    fun valuesAndValuesTi_haveExactKeyAndPlaceholderParity() {
        val amStrings = parseStringResources(resolveProjectFile("src/main/res/values/strings.xml"))
        val tiStrings = parseStringResources(resolveProjectFile("src/main/res/values-ti/strings.xml"))

        assertEquals(
            "values-ti/strings.xml keys must match values/strings.xml keys exactly",
            amStrings.keys,
            tiStrings.keys
        )

        val placeholderRegex = Regex("%\\d+\\$[sd]")
        for ((key, amValue) in amStrings) {
            val tiValue = tiStrings.getValue(key)
            assertTrue("Tigrinya string '$key' must not be blank", tiValue.isNotBlank())
            val amPlaceholders = placeholderRegex.findAll(amValue).map { it.value }.toList()
            val tiPlaceholders = placeholderRegex.findAll(tiValue).map { it.value }.toList()
            assertEquals(
                "Format placeholders mismatch for string '$key'",
                amPlaceholders,
                tiPlaceholders
            )
        }
    }

    @Test
    fun sinsTiJson_matchesStructureAndTranslatesAllBuiltInSins() {
        val listType = object : TypeToken<List<SinItem>>() {}.type
        val amSins: List<SinItem> = Gson().fromJson(
            resolveProjectFile("src/main/assets/sins_am.json").readText(Charsets.UTF_8),
            listType
        )
        val tiSins: List<SinItem> = Gson().fromJson(
            resolveProjectFile("src/main/assets/sins_ti.json").readText(Charsets.UTF_8),
            listType
        )

        assertEquals(amSins.size, tiSins.size)
        assertEquals(amSins.map { it.id }, tiSins.map { it.id })
        assertEquals(amSins.map { it.categoryId }, tiSins.map { it.categoryId })
        assertEquals(amSins.map { it.questionnairePart }, tiSins.map { it.questionnairePart })
        assertEquals(amSins.map { it.guideTag }, tiSins.map { it.guideTag })

        val amById = amSins.associateBy { it.id }
        for (tiSin in tiSins) {
            val amSin = amById.getValue(tiSin.id)
            assertTrue("Blank titleAm for id=${tiSin.id}", tiSin.titleAm.isNotBlank())
            assertTrue("Blank reflectionQuestionAm for id=${tiSin.id}", tiSin.reflectionQuestionAm.isNotBlank())
            assertTrue("Blank explanationAm for id=${tiSin.id}", tiSin.explanationAm.isNotBlank())
            assertTrue("Blank verseReferenceAm for id=${tiSin.id}", tiSin.verseReferenceAm.isNotBlank())
            assertTrue("Blank verseTextAm for id=${tiSin.id}", tiSin.verseTextAm.isNotBlank())
            assertNotEquals("Sin title not translated for id=${tiSin.id}", amSin.titleAm, tiSin.titleAm)
            assertNotEquals("Sin explanation not translated for id=${tiSin.id}", amSin.explanationAm, tiSin.explanationAm)
        }
    }

    @Test
    fun tigrinyaContent_usesEthiopianTigrayTigrinyaWithoutEritreanForms() {
        val disallowedEritreanWords = listOf("ሕጂ", "ጥራሕ")
        val allTigrinyaTexts = buildList {
            add(resolveProjectFile("src/main/res/values-ti/strings.xml").readText(Charsets.UTF_8))
            add(resolveProjectFile("src/main/assets/sins_ti.json").readText(Charsets.UTF_8))
            ConfessionalPrayersCatalog.getPrayers(AppLanguage.TIGRINYA).forEach { prayer ->
                add(prayer.titleAm)
                prayer.subtitleAm?.let(::add)
                addAll(prayer.paragraphsAm)
            }
            addAll(ConfessionStatementsCatalog.firstPersonStatementsTiById.values)
            addAll(BibleVersesCatalog.extraVersesTiByReference.values)
        }

        for (text in allTigrinyaTexts) {
            for (disallowed in disallowedEritreanWords) {
                assertFalse(
                    "Found disallowed Eritrean Tigrinya form '$disallowed' in: $text",
                    text.contains(disallowed)
                )
            }
        }
    }
}
