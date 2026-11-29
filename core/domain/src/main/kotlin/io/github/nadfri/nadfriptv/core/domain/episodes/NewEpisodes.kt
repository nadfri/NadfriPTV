package io.github.nadfri.nadfriptv.core.domain.episodes

/** Season and episode number: how the user names an episode. */
data class EpisodeKey(val season: Int, val number: Int) : Comparable<EpisodeKey> {
    override fun compareTo(other: EpisodeKey) = compareValuesBy(this, other, EpisodeKey::season, EpisodeKey::number)
}

/** What the badge of a followed series says (SPEC-UX § 4). The UI turns it into text. */
sealed interface NewEpisodesBadge {
    /** One new episode: « É5 disponible ». */
    data class OneEpisode(val episode: EpisodeKey) : NewEpisodesBadge

    /** 2 or more episodes of seasons already known: « 3 nouveaux épisodes ». */
    data class Episodes(val count: Int) : NewEpisodesBadge

    /** A new season, which wins over the rest: « Saison 4 disponible ». */
    data class NewSeason(val season: Int) : NewEpisodesBadge

    /** A new season plus episodes of a season already known: « Saison 3 + 1 épisode ». */
    data class NewSeasonAndEpisodes(val season: Int, val otherEpisodes: Int) : NewEpisodesBadge
}

/**
 * Episodes of a followed series that appeared since the user last looked. Kept between updates
 * until each one is launched, or until [EXPIRY_MS] after the last detection.
 */
data class NewEpisodes(
    val episodes: Set<EpisodeKey>,
    /** Seasons the user already had before these episodes came: anything else is a new season. */
    val seasonsKnownBefore: Set<Int>,
    val detectedAt: Long,
) {
    val badge: NewEpisodesBadge
        get() {
            val newSeasons = episodes.map { it.season }.filter { it !in seasonsKnownBefore }.toSet()
            val inKnownSeasons = episodes.count { it.season in seasonsKnownBefore }
            return when {
                newSeasons.isNotEmpty() && inKnownSeasons == 0 -> NewEpisodesBadge.NewSeason(newSeasons.max())
                newSeasons.isNotEmpty() -> NewEpisodesBadge.NewSeasonAndEpisodes(newSeasons.max(), inKnownSeasons)
                episodes.size == 1 -> NewEpisodesBadge.OneEpisode(episodes.single())
                else -> NewEpisodesBadge.Episodes(episodes.size)
            }
        }

    fun isExpired(now: Long) = now - detectedAt >= EXPIRY_MS

    /** The badge disappears for an episode once it is launched; null when nothing new is left. */
    fun afterLaunching(episode: EpisodeKey): NewEpisodes? =
        copy(episodes = episodes - episode).takeIf { it.episodes.isNotEmpty() }

    companion object {
        /** SPEC-UX § 4: badges disappear after 14 days. */
        const val EXPIRY_MS = 14L * 24 * 60 * 60 * 1000

        /**
         * Compares the episodes [known] before an update with those [received], on top of the
         * [previous] state. A series seen for the first time (nothing known) gets no badge: every
         * episode would otherwise look new.
         */
        fun detect(
            previous: NewEpisodes?,
            known: Set<EpisodeKey>,
            received: Set<EpisodeKey>,
            now: Long,
        ): NewEpisodes? {
            val stillValid = previous?.takeUnless { it.isExpired(now) }
            val added = received - known
            if (known.isEmpty() || added.isEmpty()) {
                return stillValid?.let { state ->
                    state.copy(episodes = state.episodes intersect received).takeIf { it.episodes.isNotEmpty() }
                }
            }
            val pending = (stillValid?.episodes.orEmpty() intersect received) + added
            val seasons = stillValid?.seasonsKnownBefore ?: known.map { it.season }.toSet()
            return NewEpisodes(pending, seasons, detectedAt = now)
        }
    }
}
