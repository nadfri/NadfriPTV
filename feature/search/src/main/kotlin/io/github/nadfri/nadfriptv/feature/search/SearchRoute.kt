package io.github.nadfri.nadfriptv.feature.search

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.SearchTab

/**
 * Recherche on the playlist being watched, on [initialTab] (the section it was opened from); [onOpen]
 * leads to a result: a film's or a series' sheet, or the channel playing.
 */
@Composable
fun SearchRoute(
    initialTab: SearchTab,
    onOpen: (SearchItem) -> Unit,
    modifier: Modifier = Modifier,
    interfaceLanguage: String = stringResource(R.string.search_interface_language),
    viewModel: SearchViewModel =
        hiltViewModel<SearchViewModel, SearchViewModel.Factory>(key = "search-$initialTab") {
            it.create(initialTab, interfaceLanguage)
        },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voice = rememberVoiceSearch(viewModel::onQueryChange)
    val actions =
        remember(viewModel, onOpen, voice) {
            SearchActions(
                onQueryChange = viewModel::onQueryChange,
                onSelectTab = viewModel::onSelectTab,
                onOpen = onOpen,
                onOpenPanel = viewModel::onOpenPanel,
                onClosePanel = viewModel::onClosePanel,
                onToggleLanguage = viewModel::onToggleLanguage,
                onShowOtherLanguages = viewModel::onShowOtherLanguages,
                onToggleQuality = viewModel::onToggleQuality,
                onAllQualities = { viewModel.onChooseQualities(emptySet()) },
                onFhdAndUp = { viewModel.onChooseQualities(SearchQuality.FHD_AND_UP) },
                onVoice = voice,
            )
        }
    SearchScreen(state, actions, modifier)
}

/**
 * The system's speech recognition (13b): what it heard goes into the field. Null when no app on the
 * device recognises speech, so no microphone is shown for nothing.
 */
@Composable
private fun rememberVoiceSearch(onHeard: (String) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val prompt = stringResource(R.string.search_voice_prompt)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (result.resultCode == Activity.RESULT_OK && !heard.isNullOrBlank()) onHeard(heard)
        }
    return remember(context, prompt, launcher) {
        val intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        if (intent.resolveActivity(context.packageManager) == null) {
            null
        } else {
            {
                try {
                    launcher.launch(intent)
                } catch (_: ActivityNotFoundException) {
                    // The recogniser went away since: nothing to listen with.
                }
            }
        }
    }
}
