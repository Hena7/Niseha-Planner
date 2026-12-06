package com.example.nisehaplanner

import com.example.nisehaplanner.data.confession.ConfessionStatementsCatalog
import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConfessionStatementsCatalogTest {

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
    fun allBuiltInSins_haveFirstPersonConfessionStatements() {
        val sins = loadBuiltInSins("sins_am.json")
        assertTrue(sins.isNotEmpty())

        for (sin in sins) {
            assertTrue(
                "Missing first-person statement for built-in sin id=${sin.id}",
                ConfessionStatementsCatalog.firstPersonStatementsById.containsKey(sin.id)
            )
            val statement = ConfessionStatementsCatalog.readingTextFor(sin, AppLanguage.AMHARIC)
            assertTrue("Blank statement for sin id=${sin.id}", statement.isNotBlank())
            assertNotEquals(
                "Built-in sin id=${sin.id} should be paraphrased into first-person reading form",
                sin.titleAm,
                statement
            )
        }
    }

    @Test
    fun allBuiltInSins_haveTigrinyaFirstPersonConfessionStatements() {
        val sins = loadBuiltInSins("sins_ti.json")
        assertEquals(27, sins.size)

        for (sin in sins) {
            assertTrue(
                "Missing Tigrinya first-person statement for built-in sin id=${sin.id}",
                ConfessionStatementsCatalog.firstPersonStatementsTiById.containsKey(sin.id)
            )
            val statementTi = ConfessionStatementsCatalog.readingTextFor(sin, AppLanguage.TIGRINYA)
            val statementAm = ConfessionStatementsCatalog.readingTextFor(sin, AppLanguage.AMHARIC)
            assertTrue("Blank Tigrinya statement for sin id=${sin.id}", statementTi.isNotBlank())
            assertNotEquals(
                "Built-in Tigrinya sin id=${sin.id} should be paraphrased into first-person form",
                sin.titleAm,
                statementTi
            )
            assertNotEquals(
                "Tigrinya statement id=${sin.id} should differ from Amharic",
                statementAm,
                statementTi
            )
        }
    }

    @Test
    fun customSin_preservesUserEnteredTextInReadingMode() {
        val customSin = SinItem(
            id = -1,
            categoryId = 2,
            categoryNameAm = "በሐሳብ፣ በቃል እና በግብር",
            titleAm = "ዛሬ በንግግሬ ሰው አስከፍቻለሁ",
            reflectionQuestionAm = "",
            explanationAm = "",
            verseReferenceAm = "",
            verseTextAm = "",
            isCustom = true
        )

        assertEquals(customSin.titleAm, ConfessionStatementsCatalog.readingTextFor(customSin, AppLanguage.AMHARIC))
        assertEquals(customSin.titleAm, ConfessionStatementsCatalog.readingTextFor(customSin, AppLanguage.TIGRINYA))
    }
}
