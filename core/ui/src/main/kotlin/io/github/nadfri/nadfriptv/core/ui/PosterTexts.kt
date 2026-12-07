package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge

/** What a grid adds to its posters besides their own titles: hearts, season counts, progress bars. */
@Immutable
data class GridMarks(
    val favoriteIds: Set<Long> = emptySet(),
    val seasonCounts: Map<Long, Int> = emptyMap(),
    val progress: Map<Long, Float> = emptyMap(),
    val badges: TitleBadges = TitleBadges(),
)

internal fun VodGridUiState.marks() = GridMarks(favoriteIds, seasonCounts, progress, badges)

/**
 * The news a poster tells: « Nouveau » for a title the last updates brought ([newIds]), or, on a followed
 * series, its new episodes. Never both: a followed series speaks through its episodes.
 */
@Immutable
data class TitleBadges(
    private val newIds: Set<Long> = emptySet(),
    private val followed: Set<Long> = emptySet(),
    private val episodes: Map<Long, NewEpisodesBadge> = emptyMap(),
) {
    fun episodesFor(id: Long): NewEpisodesBadge? = episodes[id].takeIf { id in followed }

    fun isNew(id: Long): Boolean = id in newIds && id !in followed
}

@Composable
fun newTitleText(isNew: Boolean): String? = if (isNew) LocalResources.current.getString(R.string.vod_new) else null

/**
 * Texts of the marks on a poster, read once per grid. The language the interface is written in is not
 * written on posters: « FR » on every poster of a French playlist would say nothing. It is the language
 * of the app's texts, not of the device: a French app on a TV set to English still hides « FR ».
 */
internal class PosterTexts(
    val newBadge: String,
    /** In the rating's place when the provider gives none, so the quality under it never moves up. */
    val noRating: String,
    private val ownLanguage: String,
    private val seasons: (Int) -> String,
) {
    fun tags(poster: PosterItem, seasonCount: Int?): List<String> =
        listOfNotNull(poster.language?.takeIf { it != ownLanguage }, seasonCount?.let(seasons))
}

@Composable
internal fun rememberPosterTexts(): PosterTexts {
    val resources = LocalResources.current
    return remember(resources) {
        PosterTexts(
            resources.getString(R.string.vod_new),
            resources.getString(R.string.vod_no_rating),
            resources.getString(R.string.vod_own_language),
        ) { count ->
            resources.getQuantityString(R.plurals.vod_seasons, count, count)
        }
    }
}
