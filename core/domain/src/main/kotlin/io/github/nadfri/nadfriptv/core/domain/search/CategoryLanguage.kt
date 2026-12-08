package io.github.nadfri.nadfriptv.core.domain.search

import java.lang.Character.UnicodeScript

/**
 * The language of a provider category, read from its name for the « Langues » filter of the search.
 *
 * 1. A code at the start of the name, followed by a symbol: « FR ✪ Films », « AR ❖ Séries », « |UK| Sport »,
 *    « FR: Cinéma », « [DE] Kino ». A region is tied to its language when that is certain (REU, CAR → French;
 *    MA → Arabic); an unknown two-letter code is kept as it is (« AS »).
 * 2. Otherwise the script of the name: Arabic letters are Arabic, Cyrillic ones Russian…
 * 3. Otherwise none (« VIP ❖ Films », a name in Latin letters without code): « Sans langue ».
 *
 * Returns an ISO 639-1 code in lower case (`fr`), an unknown code in capitals (`AS`), or null.
 */
object CategoryLanguage {
    private val leadingCode = Regex("""^\s*[|\[(]?\s*([A-Z]{2,3})\s*(?:[|\]):\-]|[^\p{L}\p{N}\s])""")

    fun of(name: String): String? = codeOf(name) ?: scriptOf(name)

    private fun codeOf(name: String): String? {
        val code =
            leadingCode
                .find(name)
                ?.groupValues
                ?.get(1)
                ?.takeUnless { it in notLanguages } ?: return null
        return languages[code] ?: code.takeIf { it.length == 2 }
    }

    /** The language of the script most letters of [name] are written in, when it is not Latin. */
    private fun scriptOf(name: String): String? {
        val counts = HashMap<UnicodeScript, Int>()
        name.codePoints().forEach { point ->
            if (Character.isLetter(point)) {
                val script = UnicodeScript.of(point)
                counts[script] = (counts[script] ?: 0) + 1
            }
        }
        val dominant = counts.maxByOrNull { it.value }?.key ?: return null
        return scripts[dominant]
    }

    /** Tags providers put first that say nothing of the language. */
    private val notLanguages =
        setOf("VIP", "VOD", "HD", "SD", "FHD", "UHD", "TOP", "NEW", "ALL", "TV", "KID", "XXX", "PPV", "BOX", "OTT")

    private val scripts =
        mapOf(
            UnicodeScript.ARABIC to "ar",
            UnicodeScript.CYRILLIC to "ru",
            UnicodeScript.GREEK to "el",
            UnicodeScript.HEBREW to "he",
            UnicodeScript.HAN to "zh",
            UnicodeScript.HIRAGANA to "ja",
            UnicodeScript.KATAKANA to "ja",
            UnicodeScript.HANGUL to "ko",
            UnicodeScript.THAI to "th",
            UnicodeScript.DEVANAGARI to "hi",
            UnicodeScript.ARMENIAN to "hy",
            UnicodeScript.GEORGIAN to "ka",
        )

    /** Codes of languages, of countries and of regions whose language is certain. */
    private val languages: Map<String, String> =
        buildMap {
            fun tie(language: String, vararg codes: String) = codes.forEach { put(it, language) }
            tie("fr", "FR", "FRA", "FRE", "VF", "REU", "CAR", "QC", "MQ", "GP")
            tie(
                "ar",
                "AR",
                "ARA",
                "ARB",
                "MA",
                "DZ",
                "TN",
                "EG",
                "SA",
                "AE",
                "LB",
                "QA",
                "KW",
                "IQ",
                "SY",
                "JO",
                "LY",
                "OM",
                "BH",
                "YE",
                "PS",
                "KSA",
                "UAE",
            )
            tie("de", "DE", "GER", "DEU", "AT")
            tie("en", "EN", "ENG", "UK", "GB", "US", "USA", "AU", "NZ", "IE")
            tie("es", "ES", "ESP", "SPA", "MX")
            tie("it", "IT", "ITA")
            tie("pt", "PT", "POR", "BR")
            tie("nl", "NL", "NLD", "DUT")
            tie("tr", "TR", "TUR")
            tie("pl", "PL", "POL")
            tie("ru", "RU", "RUS")
            tie("uk", "UA", "UKR")
            tie("el", "GR", "GRE", "EL")
            tie("ro", "RO", "ROM", "ROU")
            tie("sq", "AL", "ALB")
            tie("sv", "SE", "SWE", "SV")
            tie("no", "NO", "NOR")
            tie("da", "DK", "DAN", "DA")
            tie("fi", "FI", "FIN")
            tie("fa", "IR", "FA", "PER")
            tie("ku", "KU", "KUR")
            tie("ur", "PK", "UR", "URD")
            tie("hi", "HI", "HIN")
            tie("zh", "CN", "ZH", "CHI")
            tie("ja", "JP", "JA", "JPN")
            tie("ko", "KR", "KO", "KOR")
            tie("he", "IL", "HE", "HEB")
            tie("hu", "HU", "HUN")
            tie("cs", "CZ", "CS", "CZE")
            tie("bg", "BG", "BUL")
            tie("hr", "HR")
            tie("sr", "RS", "SR", "SRB")
        }
}
