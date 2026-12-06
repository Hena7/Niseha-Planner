package com.example.nisehaplanner

import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfessionalPrayersCatalogTest {

    @Test
    fun catalog_containsAllNineAmharicPrayersAndPsalmsInOrder() {
        val prayers = ConfessionalPrayersCatalog.prayers
        assertEquals(9, prayers.size)
        assertEquals(
            listOf(
                "prayer_repentance",
                "prayer_before_confession",
                "prayer_after_confession",
                "psalm_50",
                "psalm_6",
                "psalm_31",
                "psalm_37",
                "psalm_102",
                "psalm_142"
            ),
            prayers.map { it.id }
        )
        assertTrue(prayers.all { it.titleAm.isNotBlank() && it.paragraphsAm.isNotEmpty() })
        assertTrue(prayers.all { prayer -> prayer.paragraphsAm.all { it.isNotBlank() } })
    }

    @Test
    fun catalog_containsAllNineTigrinyaPrayersAndPsalmsInOrder() {
        val amPrayers = ConfessionalPrayersCatalog.getPrayers(AppLanguage.AMHARIC)
        val tiPrayers = ConfessionalPrayersCatalog.getPrayers(AppLanguage.TIGRINYA)
        assertEquals(9, tiPrayers.size)
        assertEquals(amPrayers.map { it.id }, tiPrayers.map { it.id })
        assertTrue(tiPrayers.all { it.titleAm.isNotBlank() && it.paragraphsAm.isNotEmpty() })
        assertTrue(tiPrayers.all { prayer -> prayer.paragraphsAm.all { it.isNotBlank() } })
        assertEquals("ናይ ንስሓ ጸሎት", ConfessionalPrayersCatalog.findById("prayer_repentance", AppLanguage.TIGRINYA).titleAm)
        assertNotEquals(
            ConfessionalPrayersCatalog.findById("psalm_50", AppLanguage.AMHARIC).paragraphsAm.first(),
            ConfessionalPrayersCatalog.findById("psalm_50", AppLanguage.TIGRINYA).paragraphsAm.first()
        )
    }

    @Test
    fun findById_returnsMatchingPrayerOrFallsBackToFirst() {
        assertEquals("መዝሙር 50 (51)", ConfessionalPrayersCatalog.findById("psalm_50").titleAm)
        assertEquals("prayer_repentance", ConfessionalPrayersCatalog.findById("unknown_id").id)
        assertEquals("prayer_repentance", ConfessionalPrayersCatalog.findById(null).id)
    }
}
