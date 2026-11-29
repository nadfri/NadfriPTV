package io.github.nadfri.nadfriptv.core.model

/** One programme of the TV guide. Times are epoch milliseconds. */
data class EpgProgram(
    val epgChannelId: String,
    val startAt: Long,
    val endAt: Long,
    val title: String,
    val description: String?,
)
