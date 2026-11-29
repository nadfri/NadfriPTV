package io.github.nadfri.nadfriptv.core.datastore

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class CredentialStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var key: SecretKey = newKey()

    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private fun TestScope.store() =
        CredentialStore(
            folder.preferencesStore(backgroundScope, "credentials"),
            AesGcmCipher { key },
            testDispatchers(testScheduler),
        )

    @Test
    fun `stores and reads back every kind of connection`() =
        runTest {
            val store = store()
            val xtream = PlaylistConnection.Xtream("http://tv.example.test", "demo", "s3cret")

            store.save(1, xtream)
            store.save(2, PlaylistConnection.M3uUrl("http://tv.example.test/get.php?username=a&password=b"))
            store.save(3, PlaylistConnection.M3uFile("content://downloads/42"))

            assertThat(store.get(1)).isEqualTo(xtream)
            assertThat(store.get(2)).isInstanceOf(PlaylistConnection.M3uUrl::class.java)
            assertThat((store.get(3) as PlaylistConnection.M3uFile).uri).isEqualTo("content://downloads/42")
            assertThat(store.get(4)).isNull()
        }

    @Test
    fun `nothing readable is written to disk`() =
        runTest {
            store().save(1, PlaylistConnection.Xtream("http://tv.example.test", "demo", "s3cret"))
            testScheduler.advanceUntilIdle()

            val onDisk =
                folder.root
                    .walk()
                    .filter { it.isFile }
                    .joinToString { it.readBytes().decodeToString() }
            assertThat(onDisk).isNotEmpty()
            assertThat(onDisk).doesNotContain("s3cret")
            assertThat(onDisk).doesNotContain("tv.example.test")
        }

    @Test
    fun `a lost key gives no connection instead of a crash`() =
        runTest {
            val store = store()
            store.save(1, PlaylistConnection.M3uUrl("http://tv.example.test/list.m3u"))

            key = newKey()

            assertThat(store.get(1)).isNull()
        }

    @Test
    fun `deleting removes the connection`() =
        runTest {
            val store = store()
            store.save(1, PlaylistConnection.M3uUrl("http://tv.example.test/list.m3u"))

            store.delete(1)

            assertThat(store.get(1)).isNull()
        }
}
