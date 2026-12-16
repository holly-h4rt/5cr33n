package com.screen.browser.privacy

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivacyGradeTest {

    @Test
    fun `no blocked trackers earns an A`() {
        assertEquals(PrivacyGrade.A, PrivacyGradeCalculator.of(0))
    }

    @Test
    fun `a couple of trackers earns a B`() {
        assertEquals(PrivacyGrade.B, PrivacyGradeCalculator.of(1))
        assertEquals(PrivacyGrade.B, PrivacyGradeCalculator.of(2))
    }

    @Test
    fun `several trackers earns a C`() {
        assertEquals(PrivacyGrade.C, PrivacyGradeCalculator.of(3))
        assertEquals(PrivacyGrade.C, PrivacyGradeCalculator.of(5))
    }

    @Test
    fun `many trackers earns a D`() {
        assertEquals(PrivacyGrade.D, PrivacyGradeCalculator.of(6))
        assertEquals(PrivacyGrade.D, PrivacyGradeCalculator.of(40))
    }
}
