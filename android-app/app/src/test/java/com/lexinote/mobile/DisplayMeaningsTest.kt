package com.lexinote.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayMeaningsTest {
    private val meanings = listOf("adj. 影响深远的；精液的\nadj containing seeds of later development;\npertaining to semen", "n. 示例")

    @Test fun showsAllByDefaultWhenEnabled() {
        assertEquals(meanings.joinToString("\n"), displayMeanings(meanings, true))
    }

    @Test fun hidesEnglishLinesButKeepsChineseAndPartOfSpeech() {
        assertEquals("adj. 影响深远的；精液的\nn. 示例", displayMeanings(meanings, false))
    }

    @Test fun hidesEnglishOnlyMeanings() {
        assertEquals("", displayMeanings(listOf("adj. important"), false))
    }
}