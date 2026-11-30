package io.github.nadfri.nadfriptv.core.domain.guide

import io.github.nadfri.nadfriptv.core.model.EpgProgram

/** What a channel shows now and next (live list, preview panel). */
data class NowNext(val current: EpgProgram?, val next: EpgProgram?) {
    /** Share of the current programme already aired, 0..1; null without a current programme. */
    fun progress(now: Long): Float? =
        current?.let { ((now - it.startAt).toFloat() / (it.endAt - it.startAt)).coerceIn(0f, 1f) }

    companion object {
        val None = NowNext(null, null)

        /** [programs] of one channel, in any order. Overlapping entries (sloppy guides): the latest start wins. */
        fun of(programs: List<EpgProgram>, now: Long): NowNext {
            val sorted = programs.sortedBy { it.startAt }
            val current = sorted.lastOrNull { it.startAt <= now && now < it.endAt }
            val next = sorted.firstOrNull { it.startAt >= (current?.endAt ?: now) && it.startAt > now }
            return NowNext(current, next)
        }

        /** Now / next for every channel of a guide extract, by guide id. */
        fun byChannel(programs: List<EpgProgram>, now: Long): Map<String, NowNext> =
            programs.groupBy { it.epgChannelId }.mapValues { (_, list) -> of(list, now) }
    }
}
