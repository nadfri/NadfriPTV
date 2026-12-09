// Fake data: the numbers only spread values (years, ratings, dates) over a realistic range.
@file:Suppress("MagicNumber")

package io.github.nadfri.nadfriptv.core.testing

/**
 * Builds large fake catalogues for import and performance tests, without committing megabytes of files.
 * Names look like real ones (quality markers, accents), hosts are `example.test`.
 */
object CatalogGenerator {
    private const val CATEGORY_COUNT = 40

    fun xtreamLiveStreams(count: Int, idOffset: Int = 0): String =
        jsonArray(count) { index ->
            val id = index + idOffset
            """{"num":$id,"name":"Chaîne $id ${quality(id)}","stream_type":"live","stream_id":$id,""" +
                """"stream_icon":"http://img.example.test/$id.png","epg_channel_id":"ch$id.fr",""" +
                """"added":"1700000000","category_id":"${id % CATEGORY_COUNT}","tv_archive":0}"""
        }

    fun xtreamMovies(count: Int, idOffset: Int = 0): String =
        jsonArray(count) { index ->
            val id = index + idOffset
            """{"num":$id,"name":"Film n°$id (20${id % 25})","stream_id":$id,""" +
                """"stream_icon":"http://img.example.test/m$id.jpg",""" +
                """"rating":"${id % 10}.5","added":"${1_700_000_000 + id}","category_id":"${id % CATEGORY_COUNT}",""" +
                """"container_extension":"mkv"}"""
        }

    fun xtreamSeries(count: Int, idOffset: Int = 0): String =
        jsonArray(count) { index ->
            val id = index + idOffset
            """{"num":$id,"name":"Série $id","series_id":$id,"cover":"http://img.example.test/s$id.jpg",""" +
                """"rating":"7","last_modified":"${1_700_000_000 + id}","category_id":"${id % CATEGORY_COUNT}"}"""
        }

    fun xtreamCategories(prefix: String): String =
        jsonArray(CATEGORY_COUNT) { index ->
            """{"category_id":"$index","category_name":"$prefix $index","parent_id":0}"""
        }

    fun m3u(count: Int): String =
        buildString {
            append("#EXTM3U\n")
            repeat(count) { id ->
                append("#EXTINF:-1 tvg-id=\"ch$id.fr\" tvg-logo=\"http://img.example.test/$id.png\" ")
                append("group-title=\"Groupe ${id % CATEGORY_COUNT}\",Chaîne $id ${quality(id)}\n")
                append("http://stream.example.test/live/user/pass/$id.ts\n")
            }
        }

    /**
     * Varied titles as providers write them (language tag, accents, year, quality), for search tests:
     * « FR ✪ La Dernière Étoile du Nord - 2011 [FHD] ».
     */
    fun title(id: Int): String {
        val language = languages[id % languages.size]
        val first = words[id % words.size]
        val second = words[(id / words.size + id * 7) % words.size]
        val third = words[(id / 3 + 11) % words.size]
        return "$language ✪ $first $second $third ${id % 97} - ${1970 + id % 55} [${quality(id)}]"
    }

    private val languages = listOf("FR", "AR", "DE", "EN", "AS")

    private val words =
        listOf(
            "La",
            "Dernière",
            "Étoile",
            "du",
            "Nord",
            "Avatar",
            "Royaume",
            "Ombre",
            "Lumière",
            "Été",
            "Hiver",
            "Océan",
            "Désert",
            "Mémoire",
            "Retour",
            "Secret",
            "Légende",
            "Château",
            "Forêt",
            "Rivière",
            "Nuit",
            "Matin",
            "Cœur",
            "Héros",
            "Voyage",
            "Ville",
            "Fleuve",
            "Montagne",
            "Île",
            "Guerre",
            "Paix",
            "Temps",
            "Silence",
            "Tempête",
            "Soleil",
            "Lune",
            "Chemin",
            "Frontière",
            "Empire",
            "Destin",
            "Rêve",
            "Feu",
        )

    private fun quality(id: Int) = listOf("SD", "HD", "FHD", "4K")[id % 4]

    private fun jsonArray(count: Int, item: (Int) -> String): String =
        buildString {
            append('[')
            repeat(count) { index ->
                if (index > 0) append(',')
                append(item(index))
            }
            append(']')
        }
}
