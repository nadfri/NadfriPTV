package io.github.nadfri.nadfriptv.core.common

import java.text.Normalizer

private val diacritics = Regex("""\p{Mn}+""")
private val nonWord = Regex("""[^\p{L}\p{N}]+""")

/**
 * Form used to compare names: no accents, lower case, words separated by single spaces.
 * "  Télé-Matin  " and "tele matin" give the same result.
 */
fun String.normalizedForMatching(): String =
    Normalizer
        .normalize(this, Normalizer.Form.NFD)
        .replace(diacritics, "")
        .lowercase()
        .replace(nonWord, " ")
        .trim()

/** Key of the A → Z sort: « Étoile » sits with the E, « l'Inconnue » with the L, whatever the case. */
fun String.sortName(): String = normalizedForMatching()
