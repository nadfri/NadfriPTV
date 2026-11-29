package io.github.nadfri.nadfriptv.core.model

data class Category(
    val id: Long,
    val playlistId: Long,
    val type: ContentType,
    val remoteId: String,
    val name: String,
    val position: Int,
)
