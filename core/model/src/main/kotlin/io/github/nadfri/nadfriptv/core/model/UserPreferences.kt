package io.github.nadfri.nadfriptv.core.model

/** User settings (SPEC-UX § 7 and the settings screens). Defaults are those of the spec. */
data class UserPreferences(
    /** BCP 47 tag of the interface language; null follows the system. */
    val appLanguage: String? = null,
    val catalogUpdate: UpdateFrequency = UpdateFrequency.DAILY,
    val guideUpdate: UpdateFrequency = UpdateFrequency.DAILY,
    val notifyNewEpisodes: Boolean = true,
    val preferredQuality: Quality = Quality.FHD,
    /** Package of the external player to use by default; null plays in the built-in player. */
    val defaultPlayerPackage: String? = null,
    /** Its name as the device shows it (« VLC »), for the « Lecteur » buttons. */
    val defaultPlayerLabel: String? = null,
    /** Name of the chosen theme; null is the default theme. */
    val themeName: String? = null,
    /** Custom accent colour as ARGB; null keeps the theme accent. */
    val customAccentArgb: Long? = null,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val activePlaylistId: Long? = null,
    /** Sort of the Films grid, remembered from one visit to the next. */
    val movieSort: VodSort = VodSort.NEWEST,
    val seriesSort: VodSort = VodSort.NEWEST,
    /**
     * Languages the search shows (see `CategoryLanguage`), « Sans langue » included as
     * [NO_LANGUAGE]; null until the user changes them: the interface language and « Sans langue ».
     */
    val searchLanguages: Set<String>? = null,
)

/** « Sans langue » among [UserPreferences.searchLanguages]: a category whose name tells no language. */
const val NO_LANGUAGE = "_"

enum class UpdateFrequency { ON_START, DAILY, EVERY_3_DAYS, WEEKLY, MANUAL }
