package com.screen.browser.privacy

enum class PrivacyGrade(val letter: String, val description: String) {
    A("A", "No trackers blocked on this page"),
    B("B", "A couple of trackers were blocked"),
    C("C", "Several trackers were blocked"),
    D("D", "Many trackers were blocked"),
}

object PrivacyGradeCalculator {
    fun of(blockedTrackers: Int): PrivacyGrade = when {
        blockedTrackers <= 0 -> PrivacyGrade.A
        blockedTrackers <= 2 -> PrivacyGrade.B
        blockedTrackers <= 5 -> PrivacyGrade.C
        else -> PrivacyGrade.D
    }
}
