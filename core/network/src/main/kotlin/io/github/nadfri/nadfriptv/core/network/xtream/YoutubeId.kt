package io.github.nadfri.nadfriptv.core.network.xtream

/**
 * The YouTube id of a trailer. Most panels send the id alone, some a whole link (`watch?v=`, `youtu.be/`,
 * `embed/`, `shorts/`); anything else gives null, so the sheet shows no button that leads nowhere.
 */
internal fun String?.toYoutubeId(): String? {
    val value = this?.trim().orEmpty()
    val id = if (value.contains('/')) idInLink(value) else value
    return id?.takeIf { ID.matches(it) }
}

private fun idInLink(link: String): String? {
    if (!YOUTUBE_HOST.containsMatchIn(link)) return null
    return WATCH_PARAM.find(link)?.groupValues?.get(1)
        ?: PATH_ID.find(link)?.groupValues?.get(1)
}

private val ID = Regex("[A-Za-z0-9_-]+")
private val YOUTUBE_HOST = Regex("""^(https?://)?([a-z]+\.)?(youtube\.com|youtu\.be)/""", RegexOption.IGNORE_CASE)
private val WATCH_PARAM = Regex("""[?&]v=([A-Za-z0-9_-]+)""")
private val PATH_ID = Regex("""(?:youtu\.be/|/embed/|/shorts/)([A-Za-z0-9_-]+)""")
