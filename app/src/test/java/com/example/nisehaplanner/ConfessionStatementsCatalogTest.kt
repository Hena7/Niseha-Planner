package com.example.nisehaplanner

import com.example.nisehaplanner.data.confession.ConfessionStatementsCatalog
import com.example.nisehaplanner.data.local.entity.SinItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConfessionStatementsCatalogTest {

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
    fun allBuiltInSins_haveFirstPersonConfessionStatements() {
        val sins = loadBuiltInSins()
        assertTrue(sins.isNotEmpty())

        for (sin in sins) {
            assertTrue(
                "Missing first-person statement for built-in sin id=${sin.id}",
                ConfessionStatementsCatalog.firstPersonStatementsById.containsKey(sin.id)
            )
            val statement = ConfessionStatementsCatalog.readingTextFor(sin)
            assertTrue("Blank statement for sin id=${sin.id}", statement.isNotBlank())
            assertNotEquals(
                "Built-in sin id=${sin.id} should be paraphrased into first-person reading form",
                sin.titleAm,
                statement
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

        assertEquals(customSin.titleAm, ConfessionStatementsCatalog.readingTextFor(customSin))
    }
}
