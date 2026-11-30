package io.github.nadfri.nadfriptv.core.player.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.player.ExoPlayerEngine
import io.github.nadfri.nadfriptv.core.player.PlayerEngine
import io.github.nadfri.nadfriptv.core.player.external.InstalledPlayers
import io.github.nadfri.nadfriptv.core.player.external.LocalStreamRelay
import io.github.nadfri.nadfriptv.core.player.external.PackageManagerPlayers
import io.github.nadfri.nadfriptv.core.player.external.RelayKeepAlive
import io.github.nadfri.nadfriptv.core.player.external.ServiceKeepAlive
import io.github.nadfri.nadfriptv.core.player.external.StreamRelay

@Module
@InstallIn(SingletonComponent::class)
internal interface PlayerModule {
    @Binds
    fun engine(impl: ExoPlayerEngine): PlayerEngine

    @Binds
    fun installedPlayers(impl: PackageManagerPlayers): InstalledPlayers

    @Binds
    fun streamRelay(impl: LocalStreamRelay): StreamRelay

    @Binds
    fun relayKeepAlive(impl: ServiceKeepAlive): RelayKeepAlive
}
