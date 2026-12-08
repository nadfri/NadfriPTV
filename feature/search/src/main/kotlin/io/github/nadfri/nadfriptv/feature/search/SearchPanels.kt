package io.github.nadfri.nadfriptv.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCheckRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSidePanel
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSmallButton
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import java.util.Locale

/** The panel of the filter being changed, along the right edge; Back closes it. */
@Composable
internal fun BoxScope.SearchPanels(
    state: SearchUiState,
    actions: SearchActions,
) {
    // The last panel opened stays drawn while it slides out.
    val last = remember { arrayOfNulls<SearchPanel>(1) }
    state.panel?.let { last[0] = it }
    val panel = last[0] ?: return
    val open = state.panel != null
    BackHandler(enabled = open, onBack = actions.onClosePanel)
    val first = remember { FocusRequester() }
    when (panel) {
        SearchPanel.LANGUAGES -> LanguagePanel(open, state, actions, first)
        SearchPanel.QUALITIES -> QualityPanel(open, state, actions, first)
    }
    LaunchedEffect(state.panel) { if (state.panel != null) first.requestFocus() }
}

@Composable
private fun BoxScope.LanguagePanel(
    open: Boolean,
    state: SearchUiState,
    actions: SearchActions,
    first: FocusRequester,
) {
    val numbers = rememberNpNumberFormat()
    NpSidePanel(open, stringResource(R.string.search_languages_title)) {
        state.languages.forEachIndexed { index, option ->
            key(option.code) {
                NpCheckRow(
                    label = languageName(option.code),
                    checked = option.checked,
                    onToggle = { actions.onToggleLanguage(option.code) },
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                    count = numbers.format(option.count),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.QualityPanel(
    open: Boolean,
    state: SearchUiState,
    actions: SearchActions,
    first: FocusRequester,
) {
    val numbers = rememberNpNumberFormat()
    NpSidePanel(open, stringResource(R.string.search_quality_title)) {
        Row(
            Modifier.padding(bottom = NpDimens.SpaceS),
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        ) {
            NpSmallButton(
                stringResource(R.string.search_quality_all_shortcut),
                actions.onAllQualities,
                Modifier.focusRequester(first),
            )
            NpSmallButton(stringResource(R.string.search_quality_fhd_and_up), actions.onFhdAndUp)
        }
        state.qualities.forEach { option ->
            NpCheckRow(
                label = option.quality.label,
                checked = option.checked,
                onToggle = { actions.onToggleQuality(option.quality) },
                count = numbers.format(option.count),
            )
        }
    }
}

/** « Français », « Sans langue », or the provider's own code when it is no known language (« AS »). */
@Composable
internal fun languageName(code: String): String {
    val locale = interfaceLocale()
    val none = stringResource(R.string.search_no_language)
    return when {
        code == NO_LANGUAGE -> none
        code.any { it.isUpperCase() } -> code
        else ->
            Locale
                .forLanguageTag(code)
                .getDisplayLanguage(locale)
                .replaceFirstChar {
                    it.titlecase(locale)
                }.ifEmpty { code }
    }
}

/** The button's text: the languages kept, the first one and how many more. */
@Composable
internal fun languagesLabel(chosen: Set<String>): String {
    val named = chosen.filter { it != NO_LANGUAGE }.sorted()
    return when {
        chosen.isEmpty() -> stringResource(R.string.search_languages_none)
        named.isEmpty() -> languageName(NO_LANGUAGE)
        named.size == 1 -> languageName(named.single())
        else -> stringResource(R.string.search_languages_more, languageName(named.first()), named.size - 1)
    }
}

/** « Aucun résultat en français », or in the languages kept when there are several. */
@Composable
internal fun nothingInLanguages(chosen: Set<String>): String {
    val named = chosen.filter { it != NO_LANGUAGE }
    return if (named.size == 1) {
        val locale = interfaceLocale()
        val code = named.single()
        val name = if (code.any { it.isUpperCase() }) code else Locale.forLanguageTag(code).getDisplayLanguage(locale)
        stringResource(R.string.search_nothing_in_language, name)
    } else {
        stringResource(R.string.search_nothing_in_languages)
    }
}

/** « Toutes », or the qualities kept in the order of the panel. */
@Composable
internal fun qualitiesLabel(chosen: Set<SearchQuality>): String =
    if (chosen.isEmpty()) {
        stringResource(R.string.search_quality_all)
    } else {
        chosen.sortedBy { it.ordinal }.joinToString(", ") { it.label }
    }

/** Language names are written in the language of the app, whatever the system's. */
@Composable
private fun interfaceLocale(): Locale = Locale.forLanguageTag(stringResource(R.string.search_interface_language))
