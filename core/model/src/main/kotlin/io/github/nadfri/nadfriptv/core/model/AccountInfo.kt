package io.github.nadfri.nadfriptv.core.model

/** What an Xtream server says about the subscription. */
data class AccountInfo(
    val status: String?,
    /** Expiry date in epoch milliseconds, null when the subscription never expires. */
    val expiresAt: Long?,
    val maxConnections: Int?,
)
