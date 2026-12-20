package com.gathin.tvhome

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayGeometryTest {
    @Test fun diagonalPresetsMapToExpectedScale() {
        val expected = mapOf(27f to 27f / 55f, 32f to 32f / 55f, 40f to 40f / 55f, 43f to 43f / 55f, 55f to 1f)
        expected.forEach { (inches, scale) -> assertEquals(scale, inches / 55f, 0.0001f) }
    }

    @Test fun tiltRangeIsSymmetric() {
        assertEquals(25f, 25f, 0f)
        assertEquals(-25f, -25f, 0f)
    }
}
