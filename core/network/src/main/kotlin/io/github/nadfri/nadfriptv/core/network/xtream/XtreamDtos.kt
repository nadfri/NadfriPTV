package io.github.nadfri.nadfriptv.core.network.xtream

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** Shapes of the `player_api.php` answers. Only the fields the app uses are declared. */
internal val XtreamJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

@Serializable
internal data class XtreamAuthDto(
    @SerialName("user_info") val user: XtreamUserInfoDto? = null,
)

@Serializable
internal data class XtreamUserInfoDto(
    val auth: Flex = null,
    val status: Flex = null,
    @SerialName("exp_date") val expDate: Flex = null,
    @SerialName("max_connections") val maxConnections: Flex = null,
)

@Serializable
internal data class XtreamCategoryDto(
    @SerialName("category_id") val id: Flex = null,
    @SerialName("category_name") val name: Flex = null,
)

@Serializable
internal data class XtreamLiveDto(
    val num: Flex = null,
    val name: Flex = null,
    @SerialName("stream_id") val streamId: Flex = null,
    @SerialName("stream_icon") val icon: Flex = null,
    @SerialName("epg_channel_id") val epgChannelId: Flex = null,
    @SerialName("category_id") val categoryId: Flex = null,
)

@Serializable
internal data class XtreamVodDto(
    val name: Flex = null,
    @SerialName("stream_id") val streamId: Flex = null,
    @SerialName("stream_icon") val icon: Flex = null,
    val rating: Flex = null,
    val added: Flex = null,
    val year: Flex = null,
    @SerialName("category_id") val categoryId: Flex = null,
    @SerialName("container_extension") val extension: Flex = null,
)

@Serializable
internal data class XtreamSeriesDto(
    val name: Flex = null,
    @SerialName("series_id") val seriesId: Flex = null,
    val cover: Flex = null,
    val rating: Flex = null,
    val year: Flex = null,
    @SerialName("releaseDate") val releaseDate: Flex = null,
    @SerialName("last_modified") val lastModified: Flex = null,
    @SerialName("category_id") val categoryId: Flex = null,
)

/** `info` is an object, or `[]` when the panel has nothing. */
@Serializable
internal data class XtreamVodInfoDto(val info: JsonElement? = null)

@Serializable
internal data class XtreamVodInfoBodyDto(
    val plot: Flex = null,
    val genre: Flex = null,
    val director: Flex = null,
    val cast: Flex = null,
    @SerialName("duration_secs") val durationSecs: Flex = null,
    /** A list of links or a single link, depending on the panel. */
    @SerialName("backdrop_path") val backdrop: JsonElement? = null,
    @SerialName("youtube_trailer") val trailer: Flex = null,
    @SerialName("tmdb_id") val tmdbId: Flex = null,
)

/** `episodes` is `{"1": [...], "2": [...]}`, or a list of lists on some panels. */
@Serializable
internal data class XtreamSeriesInfoDto(val info: JsonElement? = null, val episodes: JsonElement? = null)

@Serializable
internal data class XtreamSeriesInfoBodyDto(
    val plot: Flex = null,
    val genre: Flex = null,
    val director: Flex = null,
    val cast: Flex = null,
    /** A list of links or a single link, depending on the panel. */
    @SerialName("backdrop_path") val backdrop: JsonElement? = null,
    @SerialName("youtube_trailer") val trailer: Flex = null,
)

@Serializable
internal data class XtreamEpisodeDto(
    val id: Flex = null,
    @SerialName("episode_num") val number: Flex = null,
    val title: Flex = null,
    val season: Flex = null,
    @SerialName("container_extension") val extension: Flex = null,
    val info: JsonElement? = null,
)

@Serializable
internal data class XtreamEpisodeInfoDto(
    @SerialName("duration_secs") val durationSecs: Flex = null,
    val plot: Flex = null,
    /** A still of the episode; some panels call it `cover_big`. */
    @SerialName("movie_image") val image: Flex = null,
    @SerialName("cover_big") val cover: Flex = null,
)

@Serializable
internal data class XtreamShortEpgDto(
    @SerialName("epg_listings") val listings: List<XtreamEpgListingDto> = emptyList(),
)

/** Titles and descriptions are Base64 encoded. */
@Serializable
internal data class XtreamEpgListingDto(
    val title: Flex = null,
    val description: Flex = null,
    @SerialName("start_timestamp") val start: Flex = null,
    @SerialName("stop_timestamp") val stop: Flex = null,
    @SerialName("epg_id") val epgId: Flex = null,
    @SerialName("channel_id") val channelId: Flex = null,
)
