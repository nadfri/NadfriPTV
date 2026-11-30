package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.domain.playback.DefaultTracks
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.feature.player.EpisodeLabel
import io.github.nadfri.nadfriptv.feature.player.QualityKey
import io.github.nadfri.nadfriptv.feature.player.QualityOption
import io.github.nadfri.nadfriptv.feature.player.R
import io.github.nadfri.nadfriptv.feature.player.TrackOption
import java.text.NumberFormat
import java.util.Locale

/** Texts of the player built from its data, in the interface language ([languageTag]). */
@Composable
internal fun episodeText(episode: EpisodeLabel) =
    stringResource(R.string.player_episode, episode.season, episode.number, episode.title)

/** « Anglais », or the track's own label, or « Piste 2 » when the stream names nothing. */
@Composable
internal fun trackName(option: TrackOption, index: Int, languageTag: String): String {
    val language = languageName(option.language, languageTag)
    val name = language ?: option.label ?: stringResource(R.string.player_track_unknown, index + 1)
    return if (option.hearingImpaired) "$name — ${stringResource(R.string.player_track_sdh)}" else name
}

internal fun languageName(code: String?, languageTag: String): String? {
    val iso = DefaultTracks.languageCode(code) ?: return null
    val ui = Locale.forLanguageTag(languageTag)
    val name = Locale.forLanguageTag(iso).getDisplayLanguage(ui)
    return name.takeIf { it.isNotBlank() && it != iso }?.replaceFirstChar { it.titlecase(ui) }
}

/** Short value on the bar: « FR 5.1 », « EN ». */
internal fun audioValue(option: TrackOption?): String? {
    option ?: return null
    val language = DefaultTracks.languageCode(option.language)?.uppercase()
    val channels =
        when (option.channelCount) {
            null -> null
            1 -> "1.0"
            2 -> "2.0"
            else -> "${option.channelCount - 1}.1"
        }
    return listOfNotNull(language, channels).joinToString(" ").ifEmpty { null }
}

internal fun speedText(speed: Float, languageTag: String): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag(languageTag)).apply { maximumFractionDigits = 2 }.format(speed)

@Composable
internal fun qualityText(option: QualityOption): String =
    when {
        option.key == QualityKey.Auto -> stringResource(R.string.player_quality_auto)
        option.quality != null -> qualityName(option.quality)
        option.height != null -> stringResource(R.string.player_quality_height, option.height)
        else -> stringResource(R.string.player_quality_auto)
    }

internal fun qualityName(quality: Quality) = if (quality == Quality.UHD) "4K" else quality.name

@Composable
internal fun aspectText(aspect: AspectFormat) =
    stringResource(
        when (aspect) {
            AspectFormat.FIT -> R.string.player_aspect_fit
            AspectFormat.FILL -> R.string.player_aspect_fill
            AspectFormat.ZOOM -> R.string.player_aspect_zoom
            AspectFormat.RATIO_16_9 -> R.string.player_aspect_16_9
            AspectFormat.RATIO_4_3 -> R.string.player_aspect_4_3
        },
    )

@Composable
internal fun subtitleSizeText(size: SubtitleSize) =
    stringResource(
        when (size) {
            SubtitleSize.SMALL -> R.string.player_subtitle_small
            SubtitleSize.MEDIUM -> R.string.player_subtitle_medium
            SubtitleSize.LARGE -> R.string.player_subtitle_large
        },
    )
