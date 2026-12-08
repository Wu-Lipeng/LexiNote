package com.lexinote.mobile

/** Existing wordbooks do not label languages, so filter only whole lines without Chinese. */
internal fun displayMeanings(meanings: List<String>, showEnglish: Boolean): String {
    if (showEnglish) return meanings.joinToString("\n")
    return meanings.flatMap { it.lines() }
        .filter { line -> line.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN } }
        .joinToString("\n")
}