package com.example.nisehaplanner

import com.example.nisehaplanner.data.local.entity.SinItem
import com.example.nisehaplanner.ui.examine.ExamineProfileFilter
import com.example.nisehaplanner.ui.examine.ExamineViewModel
import com.example.nisehaplanner.util.AmharicNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmharicNormalizerTest {

    @Test
    fun normalizeAmharic_collapsesHomophoneFamilies() {
        // ሀ/ሐ/ኀ/ሃ/ሓ/ኃ and vowel orders
        assertEquals(
            AmharicNormalizer.normalizeAmharic("ሀ ሁ ሂ ሄ ህ ሆ"),
            AmharicNormalizer.normalizeAmharic("ሐ ሑ ሒ ሔ ሕ ሖ")
        )
        assertEquals(
            AmharicNormalizer.normalizeAmharic("ሀ ሁ ሂ ሄ ህ ሆ"),
            AmharicNormalizer.normalizeAmharic("ኀ ኁ ኂ ኄ ኅ ኆ")
        )
        assertEquals(
            AmharicNormalizer.normalizeAmharic("ሃ ሓ ኃ"),
            AmharicNormalizer.normalizeAmharic("ሀ ሐ ኀ")
        )

        // ሰ/ሠ series
        assertEquals(
            AmharicNormalizer.normalizeAmharic("ሰ ሱ ሲ ሳ ሴ ስ ሶ ሷ"),
            AmharicNormalizer.normalizeAmharic("ሠ ሡ ሢ ሣ ሤ ሥ ሦ ሧ")
        )

        // አ/ዐ series
        assertEquals(
            AmharicNormalizer.normalizeAmharic("አ ኡ ኢ ኣ ኤ እ ኦ"),
            AmharicNormalizer.normalizeAmharic("ዐ ዑ ዒ ዓ ዔ ዕ ዖ")
        )

        // ጸ/ፀ series
        assertEquals(
            AmharicNormalizer.normalizeAmharic("ጸ ጹ ጺ ጻ ጼ ጽ ጾ"),
            AmharicNormalizer.normalizeAmharic("ፀ ፁ ፂ ፃ ፄ ፅ ፆ")
        )
    }

    @Test
    fun filterSins_matchesAcrossAllFieldsWithHomophonesAndTrailingSpace() {
        val sampleSins = listOf(
            SinItem(
                id = 1,
                categoryId = 1,
                categoryNameAm = "አሥርቱ ትእዛዛት",
                titleAm = "የክፉ ሐሳብ እና የመጥፎ ፍላጎቶች መመላለስ",
                reflectionQuestionAm = "በአእምሮዬ ውስጥ መጥፎ ሐሳቦችን አስተናግጃለሁ?",
                explanationAm = "ኃጢአት በግብር ከመገለጹ በፊት በሐሳብ ይጀመራል።",
                verseReferenceAm = "ማቴዎስ 5:28",
                verseTextAm = "ወደ ሴት ያየ ሁሉ በልቡ አመንዝሯል።"
            ),
            SinItem(
                id = 2,
                categoryId = 4,
                categoryNameAm = "ከእግዚአብሔር ጋር ያለው ግንኙነት",
                titleAm = "ጸሎትንና መንፈሳዊ ሕይወትን ቸል ማለት",
                reflectionQuestionAm = "በየቀኑ ለመጸለይ ጊዜ እሰጣለሁ?",
                explanationAm = "የዓይንን ንጽሕና እና የጸሎት ሥራን መጠበቅ ያስፈልጋል።",
                verseReferenceAm = "1 ተሰሎንቄ 5:17",
                verseTextAm = "ሳታቋርጡ ጸልዩ።"
            )
        )

        val allProfile = ExamineProfileFilter(categoryId = 0, guideScope = null)

        // Search title with ሀ instead of ሐ + trailing space
        val byThought = ExamineViewModel.filterSins(sampleSins, allProfile, "ሀሳብ ")
        assertEquals(listOf(1), byThought.map { it.id })

        // Search explanation with ሀጢአት instead of ኃጢአት
        val bySinWord = ExamineViewModel.filterSins(sampleSins, allProfile, "ሀጢአት")
        assertEquals(listOf(1), bySinWord.map { it.id })

        // Search categoryNameAm with አስርቱ instead of አሥርቱ
        val byCategory = ExamineViewModel.filterSins(sampleSins, allProfile, "አስርቱ")
        assertEquals(listOf(1), byCategory.map { it.id })

        // Search title with ፀሎት instead of ጸሎት
        val byPrayer = ExamineViewModel.filterSins(sampleSins, allProfile, "ፀሎት")
        assertEquals(listOf(2), byPrayer.map { it.id })

        // Search explanation with አይን / ስራ instead of ዓይን / ሥራ
        val byEye = ExamineViewModel.filterSins(sampleSins, allProfile, "አይን")
        assertEquals(listOf(2), byEye.map { it.id })
        val byWork = ExamineViewModel.filterSins(sampleSins, allProfile, "ስራ")
        assertEquals(listOf(2), byWork.map { it.id })

        // Search verseReferenceAm
        val byRef = ExamineViewModel.filterSins(sampleSins, allProfile, "ማቴዎስ")
        assertEquals(listOf(1), byRef.map { it.id })

        // Search reflectionQuestionAm
        val byQuestion = ExamineViewModel.filterSins(sampleSins, allProfile, "አስተናግጃለሁ")
        assertEquals(listOf(1), byQuestion.map { it.id })

        // Non-matching query returns empty list cleanly
        val empty = ExamineViewModel.filterSins(sampleSins, allProfile, "ያልተጻፈቃል")
        assertTrue(empty.isEmpty())
    }
}
