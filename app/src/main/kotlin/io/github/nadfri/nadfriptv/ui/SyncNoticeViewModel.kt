package io.github.nadfri.nadfriptv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncNotice
import io.github.nadfri.nadfriptv.core.data.work.automaticEndings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The end of an automatic update of the active playlist (SPEC-UX § 7), shown for a few seconds over
 * whatever screen is open; a newer one replaces it.
 */
@HiltViewModel
class SyncNoticeViewModel
    @Inject
    constructor(
        browse: BrowseRepository,
        sync: CatalogSyncController,
    ) : ViewModel() {
        private val current = MutableStateFlow<SyncNotice?>(null)

        /** Null when nothing is to be shown. */
        val notice: StateFlow<SyncNotice?> = current.asStateFlow()

        init {
            viewModelScope.launch {
                @OptIn(ExperimentalCoroutinesApi::class)
                browse.session
                    .map { it?.playlist?.id }
                    .distinctUntilChanged()
                    .flatMapLatest { id -> id?.let { sync.status(it).automaticEndings() } ?: emptyFlow() }
                    .collectLatest { notice ->
                        current.value = notice
                        delay(SHOWN_MS)
                        current.value = null
                    }
            }
        }

        companion object {
            const val SHOWN_MS = 6_000L
        }
    }
