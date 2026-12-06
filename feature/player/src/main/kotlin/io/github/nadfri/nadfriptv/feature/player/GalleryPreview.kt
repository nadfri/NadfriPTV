package io.github.nadfri.nadfriptv.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.feature.player.ui.NpPlayerLoader
import io.github.nadfri.nadfriptv.feature.player.ui.VideoFrame
import io.github.nadfri.nadfriptv.feature.player.ui.problemText

/** A non-focusable view of the player, embedded inside the Direct gallery. */
@Composable
fun GalleryPreview(viewModel: PlayerViewModel, state: PlayerUiState) {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val problem = state.problem
        if (problem != null) {
            Text(
                problemText(problem, state.problemCode),
                Modifier.padding(NpDimens.SpaceM),
                style = MaterialTheme.typography.bodySmall,
                color = NpTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
        } else {
            VideoFrame(viewModel.surfacePlayer, AspectFormat.FIT, state.videoWidth, state.videoHeight)
            if (state.loading || !state.hasStarted || state.buffering) NpPlayerLoader(compact = true)
        }
    }
}
