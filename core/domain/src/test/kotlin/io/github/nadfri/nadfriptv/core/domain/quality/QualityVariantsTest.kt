package io.github.nadfri.nadfriptv.core.domain.quality

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Quality
import org.junit.Test

/** SPEC-UX § 8: variants are merged; playback takes the preferred quality, else the best one. */
class QualityVariantsTest {
    private val channels = listOf("FR | TF1 SD", "FR | France 2 HD", "FR | TF1 FHD", "FR | TF1 4K", "FR | France 2 SD")

    @Test
    fun `spec 8 - merges variants into one entry, in order of first appearance`() {
        val groups = groupQualityVariants(channels) { it }

        assertThat(groups.map { it.displayName }).containsExactly("TF1", "France 2").inOrder()
        assertThat(groups[0].variants.map { it.first }).containsExactly("FR | TF1 SD", "FR | TF1 FHD", "FR | TF1 4K")
        assertThat(groups[0].qualities).containsExactly(Quality.SD, Quality.FHD, Quality.UHD).inOrder()
    }

    @Test
    fun `spec 8 - plays the preferred quality when it exists`() {
        val tf1 = groupQualityVariants(channels) { it }.first()

        assertThat(tf1.pick(Quality.FHD)).isEqualTo("FR | TF1 FHD")
    }

    @Test
    fun `spec 8 - otherwise plays the best quality available`() {
        val france2 = groupQualityVariants(channels) { it }[1]

        assertThat(france2.pick(Quality.UHD)).isEqualTo("FR | France 2 HD")
    }

    @Test
    fun `a name without marker counts as HD`() {
        val group = groupQualityVariants(listOf("Arte SD", "Arte")) { it }.single()

        assertThat(group.pick(Quality.UHD)).isEqualTo("Arte")
    }

    @Test
    fun `works on categories too`() {
        val groups = groupQualityVariants(listOf("FR | Sport HD", "FR | Sport FHD", "FR | Cinéma")) { it }

        assertThat(groups.map { it.displayName }).containsExactly("Sport", "Cinéma").inOrder()
    }
}
