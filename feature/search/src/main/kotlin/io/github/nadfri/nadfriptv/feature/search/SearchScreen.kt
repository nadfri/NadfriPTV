package io.github.nadfri.nadfriptv.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFilterButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIconButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSmallButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTextField
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.SearchTab

@Immutable
data class SearchActions(
    val onQueryChange: (String) -> Unit = {},
    val onSelectTab: (SearchTab) -> Unit = {},
    val onOpen: (SearchItem) -> Unit = {},
    val onOpenPanel: (SearchPanel) -> Unit = {},
    val onClosePanel: () -> Unit = {},
    val onToggleLanguage: (String) -> Unit = {},
    val onShowOtherLanguages: () -> Unit = {},
    val onToggleQuality: (SearchQuality) -> Unit = {},
    val onAllQualities: () -> Unit = {},
    val onFhdAndUp: () -> Unit = {},
    /** Null when no app on the device recognises speech: the microphone is not shown then. */
    val onVoice: (() -> Unit)? = null,
)

/**
 * Recherche (SPEC-UX screen 13), without state: the field and the microphone, the tabs with their
 * counts and the filters, then the results in one vertical grid. Back empties the field, then leaves.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    val field = remember { FocusRequester() }
    val firstResult = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val filterButtons = rememberFilterButtons(state.panel)
    Box(modifier.fillMaxSize().voiceKey(actions.onVoice)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = NpDimens.SpaceXl, end = NpDimens.SpaceXl, top = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            SearchField(state.query, actions, Modifier.focusRequester(field)) {
                keyboard?.hide()
                if (state.results.isNotEmpty()) firstResult.requestFocus()
            }
            FilterRow(state, actions, filterButtons)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.results.isEmpty()) {
                    Message(state, actions)
                } else {
                    SearchGrid(state.results, actions.onOpen, firstResult)
                }
            }
        }
        SearchPanels(state, actions)
    }
    BackHandler(enabled = state.query.isNotEmpty() && state.panel == null) {
        actions.onQueryChange("")
        field.requestFocus()
    }
    LaunchedEffect(Unit) { field.requestFocus() }
}

/** The microphone key of the remote, when the system lets it through. */
private fun Modifier.voiceKey(onVoice: (() -> Unit)?): Modifier =
    onPreviewKeyEvent { event ->
        val pressed = event.type == KeyEventType.KeyDown && (event.key == Key.Search || event.key == Key.VoiceAssist)
        if (pressed && onVoice != null) onVoice()
        pressed && onVoice != null
    }

/**
 * The focus of each filter button; a closed panel gives the focus back to its button, not to the
 * field (which would open the keyboard).
 */
@Composable
private fun rememberFilterButtons(panel: SearchPanel?): Map<SearchPanel, FocusRequester> {
    val buttons = remember { SearchPanel.entries.associateWith { FocusRequester() } }
    var opened by remember { mutableStateOf<SearchPanel?>(null) }
    LaunchedEffect(panel) {
        val closed = opened
        opened = panel
        if (panel == null && closed != null) buttons.getValue(closed).requestFocus()
    }
    return buttons
}

@Composable
private fun SearchField(
    query: String,
    actions: SearchActions,
    modifier: Modifier,
    onSearch: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NpTextField(
            value = query,
            onValueChange = actions.onQueryChange,
            label = "",
            modifier = modifier.weight(1f),
            placeholder = stringResource(R.string.search_placeholder),
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Search,
            onDone = onSearch,
            keyboardOnFocus = true,
        )
        actions.onVoice?.let { voice ->
            NpIconButton(NpIcons.Mic, stringResource(R.string.search_voice), onClick = voice)
        }
    }
}

@Composable
private fun FilterRow(
    state: SearchUiState,
    actions: SearchActions,
    buttons: Map<SearchPanel, FocusRequester>,
) {
    val numbers = rememberNpNumberFormat()
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tabs = SearchTab.entries
        val labels =
            tabs.map { tab ->
                val name = stringResource(tabLabel(tab))
                if (state.query.isBlank()) {
                    name
                } else {
                    stringResource(
                        R.string.search_tab_count,
                        name,
                        numbers.format(
                            state.tabCounts[tab] ?: 0,
                        ),
                    )
                }
            }
        NpTabs(labels, tabs.indexOf(state.tab), { actions.onSelectTab(tabs[it]) })
        Box(Modifier.weight(1f))
        NpFilterButton(
            stringResource(R.string.search_languages, languagesLabel(state.chosenLanguages)),
            active = false,
            onClick = { actions.onOpenPanel(SearchPanel.LANGUAGES) },
            modifier = Modifier.focusRequester(buttons.getValue(SearchPanel.LANGUAGES)),
        )
        NpFilterButton(
            stringResource(R.string.search_quality, qualitiesLabel(state.chosenQualities)),
            active = state.chosenQualities.isNotEmpty(),
            onClick = { actions.onOpenPanel(SearchPanel.QUALITIES) },
            modifier = Modifier.focusRequester(buttons.getValue(SearchPanel.QUALITIES)),
        )
    }
}

/** What the results area says when it shows no card. */
@Composable
private fun Message(
    state: SearchUiState,
    actions: SearchActions,
) {
    val numbers = rememberNpNumberFormat()
    val style = MaterialTheme.typography.bodyLarge
    val color = NpTheme.colors.textTertiary
    when {
        state.query.isBlank() -> Text(stringResource(R.string.search_hint), style = style, color = color)
        state.searching && state.total == 0 -> Unit
        state.nothingFound ->
            Text(
                stringResource(R.string.search_nothing, state.query.trim()),
                style = style,
                color = color,
            )
        state.otherLanguages > 0 ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val other =
                    pluralStringResource(
                        R.plurals.search_other_languages,
                        state.otherLanguages,
                        numbers.format(state.otherLanguages),
                    )
                Text("${nothingInLanguages(state.chosenLanguages)} · $other", style = style, color = color)
                NpSmallButton(stringResource(R.string.search_show_other_languages), actions.onShowOtherLanguages)
            }
        state.chosenQualities.isNotEmpty() ->
            Text(
                stringResource(R.string.search_nothing_in_quality),
                style = style,
                color = color,
            )
        else -> Text(stringResource(R.string.search_nothing_in_tab), style = style, color = color)
    }
}

internal fun tabLabel(tab: SearchTab): Int =
    when (tab) {
        SearchTab.ALL -> R.string.search_tab_all
        SearchTab.CHANNELS -> R.string.search_tab_channels
        SearchTab.MOVIES -> R.string.search_tab_movies
        SearchTab.SERIES -> R.string.search_tab_series
    }
