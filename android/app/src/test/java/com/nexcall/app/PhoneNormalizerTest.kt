package com.nexcall.app

import com.nexcall.app.core.phone.PhoneNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNormalizerTest {

    @Test
    fun normalizesColombianMobileWithoutCountryCode() {
        val result = PhoneNormalizer.normalize("300 123 4567", "CO")
        assertTrue(result.isValid)
        assertEquals("+573001234567", result.e164)
        assertEquals("CO", result.countryCode)
        assertEquals("Colombia", result.countryNameEs)
    }

    @Test
    fun normalizesColombianNumberWithPlus57() {
        val result = PhoneNormalizer.normalize("+57 601 234 5678", "CO")
        assertTrue(result.isValid)
        assertEquals("+576012345678", result.e164)
        assertEquals("CO", result.countryCode)
    }

    @Test
    fun normalizesInternationalLatamNumber() {
        val result = PhoneNormalizer.normalize("+52 55 1234 5678", "CO")
        assertTrue(result.isValid)
        assertEquals("+525512345678", result.e164)
        assertEquals("MX", result.countryCode)
        assertEquals("México", result.countryNameEs)
    }

    @Test
    fun rejectsEmptyInput() {
        val result = PhoneNormalizer.normalize("   ", "CO")
        assertFalse(result.isValid)
    }
}
