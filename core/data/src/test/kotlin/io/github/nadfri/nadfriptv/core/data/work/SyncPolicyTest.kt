package io.github.nadfri.nadfriptv.core.data.work

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.UpdateFrequency
import org.junit.Test

/** SPEC-UX § 7: automatic update frequency. */
class SyncPolicyTest {
    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun `spec 7 - every launch, daily, every 3 days, weekly, manual`() {
        assertThat(UpdateFrequency.entries.map(SyncPolicy::periodDays)).containsExactly(null, 1, 3, 7, null).inOrder()
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.ON_START, lastSyncAt = 10 * day, now = 10 * day)).isTrue()
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.MANUAL, lastSyncAt = null, now = 10 * day)).isFalse()
    }

    @Test
    fun `a periodic update missed while the TV was off happens at launch`() {
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.DAILY, lastSyncAt = 0, now = day - 1)).isFalse()
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.DAILY, lastSyncAt = 0, now = day)).isTrue()
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.WEEKLY, lastSyncAt = 0, now = 6 * day)).isFalse()
        assertThat(SyncPolicy.syncOnStart(UpdateFrequency.EVERY_3_DAYS, lastSyncAt = null, now = 0)).isTrue()
    }
}
