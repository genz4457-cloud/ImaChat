package com.example

import com.example.core.util.SpecialDayKind
import com.example.core.util.SpecialDayResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpecialDayResolverTest {

    @Test
    fun `national and memorial holidays resolve properly`() {
        val oct29 = SpecialDayResolver.resolveForDate(2026, 10, 29)
        assertNotNull(oct29)
        assertEquals(SpecialDayKind.NATIONAL, oct29?.kind)
        assertTrue(oct29?.message?.contains("29 Ekim") == true)

        val nov10 = SpecialDayResolver.resolveForDate(2026, 11, 10)
        assertNotNull(nov10)
        assertEquals(SpecialDayKind.MEMORIAL, nov10?.kind)
        assertTrue(nov10?.message?.contains("10 Kasım") == true)

        val apr23 = SpecialDayResolver.resolveForDate(2026, 4, 23)
        assertTrue(apr23?.message?.contains("23 Nisan") == true)

        val aug30 = SpecialDayResolver.resolveForDate(2026, 8, 30)
        assertTrue(aug30?.message?.contains("30 Ağustos") == true)
    }

    @Test
    fun `religious holidays and kandils resolve properly`() {
        val ramazan = SpecialDayResolver.resolveForDate(2026, 3, 20)
        assertNotNull(ramazan)
        assertEquals(SpecialDayKind.RELIGIOUS, ramazan?.kind)
        assertTrue(ramazan?.message?.contains("Ramazan Bayramı") == true)

        val kurban = SpecialDayResolver.resolveForDate(2026, 5, 27)
        assertNotNull(kurban)
        assertEquals(SpecialDayKind.RELIGIOUS, kurban?.kind)
        assertTrue(kurban?.message?.contains("Kurban Bayramı") == true)

        val regaib = SpecialDayResolver.resolveForDate(2026, 12, 10)
        assertNotNull(regaib)
        assertEquals(SpecialDayKind.RELIGIOUS, regaib?.kind)
        assertTrue(regaib?.message?.contains("Regaib") == true)
    }

    @Test
    fun `new year and march 9 app anniversary resolve with celebration effects`() {
        val newYear = SpecialDayResolver.resolveForDate(2027, 1, 1)
        assertNotNull(newYear)
        assertEquals(SpecialDayKind.NEW_YEAR, newYear?.kind)
        assertTrue(newYear?.message?.contains("2027") == true)
        assertTrue(SpecialDayResolver.isCelebrationEffectDay(newYear?.kind))
        assertTrue(SpecialDayResolver.isNewYearSnowThemeDate(1, 1))
        assertFalse(SpecialDayResolver.isNewYearSnowThemeDate(1, 2))
        assertFalse(SpecialDayResolver.isNewYearSnowThemeDate(12, 31))
        assertEquals("✨ 2027", SpecialDayResolver.headerBadgeLabel(2027, 1, 1)?.first)

        val anniversary = SpecialDayResolver.resolveForDate(2027, 3, 9)
        assertNotNull(anniversary)
        assertEquals(SpecialDayKind.ANNIVERSARY, anniversary?.kind)
        assertTrue(anniversary?.message?.contains("9 Mart") == true)
        assertTrue(anniversary?.message?.contains("İmaChat") == true)
        assertTrue(SpecialDayResolver.isCelebrationEffectDay(anniversary?.kind))
        assertFalse(SpecialDayResolver.isNewYearSnowThemeDate(3, 9))
        assertEquals("🎂 9 Mart", SpecialDayResolver.headerBadgeLabel(2027, 3, 9)?.first)
    }

    @Test
    fun `ordinary day returns null`() {
        val ordinary = SpecialDayResolver.resolveForDate(2026, 12, 9)
        assertNull(ordinary)
        assertNull(SpecialDayResolver.headerBadgeLabel(2026, 12, 9))
    }
}
