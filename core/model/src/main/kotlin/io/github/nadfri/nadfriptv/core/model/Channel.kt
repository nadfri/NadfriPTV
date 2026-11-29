package io.github.nadfri.nadfriptv.core.model

data class Channel(
    val id: Long,
    val playlistId: Long,
    val name: String,
    val number: Int?,
    val logoUrl: String?,
    val categoryRemoteId: String?,
    /** Key of the channel in the TV guide (XMLTV `channel` id). */
    val epgChannelId: String?,
    val stream: StreamLocator,
)
