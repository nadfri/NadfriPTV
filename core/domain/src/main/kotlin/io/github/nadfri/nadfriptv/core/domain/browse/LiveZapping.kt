package io.github.nadfri.nadfriptv.core.domain.browse

/** Previous / next channel of the list being watched, wrapping around at both ends. */
object LiveZapping {
    fun <T> neighbor(items: List<T>, current: T, step: Int): T? {
        val index = items.indexOf(current)
        if (index < 0 || items.size < 2) return null
        return items[Math.floorMod(index + step, items.size)]
    }
}
