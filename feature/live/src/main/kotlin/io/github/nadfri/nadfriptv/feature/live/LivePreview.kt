package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPillStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpProgressBar
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpClockFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.Quality
import java.util.Date

/**
 * The channel in preview (or under focus before the first OK) and its programmes.
 */
@Composable
internal fun LivePreview(
    channel: LiveChannel,
    modifier: Modifier = Modifier,
    video: LiveVideoPreview? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
        VideoArea(channel.logoUrl, video?.content)
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
            NpPill(stringResource(R.string.live_badge), style = NpPillStyle.Live)
            channel.quality?.let { NpPill(stringResource(it.label()), style = NpPillStyle.Neutral) }
        }
        val title = video?.title?.takeIf { it.isNotBlank() } ?: channel.name
        Text(title, style = MaterialTheme.typography.headlineMedium, color = NpTheme.colors.textPrimary)
        if (video == null || video.channelId == channel.channelId) Programmes(channel)
        Text(
            stringResource(if (video?.canExpand == true) R.string.live_hint_fullscreen else R.string.live_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NpTheme.colors.textTertiary,
        )
    }
}

@Immutable
data class LiveVideoPreview(
    val channelId: Long,
    val title: String,
    val canExpand: Boolean,
    val content: @Composable () -> Unit,
)

@Composable
private fun VideoArea(logoUrl: String?, video: (@Composable () -> Unit)?) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(VIDEO_RATIO)
            .background(NpTheme.colors.surface1, NpDimens.LargeShape),
        contentAlignment = Alignment.Center,
    ) {
        if (video == null) {
            NpRemoteImage(logoUrl, PreviewLogoWidth, PreviewLogoHeight, contentScale = ContentScale.Fit)
        } else {
            video()
        }
    }
}

@Composable
private fun Programmes(channel: LiveChannel) {
    val clock = rememberNpClockFormat()
    val colors = NpTheme.colors
    val current = channel.current
    if (current == null) {
        Text(
            stringResource(R.string.live_no_guide),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textTertiary,
        )
    } else {
        Text(
            stringResource(R.string.live_now, clock.format(Date(current.startAt)), clock.format(Date(current.endAt))),
            style = MaterialTheme.typography.labelMedium,
            color = colors.accent,
        )
        Text(current.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        NpProgressBar(channel.progress)
        current.description?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = DESCRIPTION_LINES,
            )
        }
    }
    channel.next?.let { next ->
        Text(
            stringResource(R.string.live_next, clock.format(Date(next.startAt))),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary,
        )
        Text(next.title, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
    }
}

internal fun Quality.label(): Int =
    when (this) {
        Quality.SD -> R.string.quality_sd
        Quality.HD -> R.string.quality_hd
        Quality.FHD -> R.string.quality_fhd
        Quality.UHD -> R.string.quality_uhd
    }

private const val VIDEO_RATIO = 16f / 9f
private const val DESCRIPTION_LINES = 3
private val PreviewLogoWidth = 120.dp
private val PreviewLogoHeight = 80.dp
