package com.example.vinylog.export

import com.example.vinylog.media.entryFields
import com.example.vinylog.media.valueOf
import com.example.vinylog.objects.Album
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject

object LibraryExport {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun toJson(albums: List<Album>): String {
        val grouped = albums.groupBy { it.mediaType.orEmpty() }
        val libraries = JsonArray()
        for (mediaType in grouped.keys.sortedWith(String.CASE_INSENSITIVE_ORDER)) {
            val library = JsonObject()
            library.addProperty("mediaType", mediaType)
            val entries = JsonArray()
            val rows = grouped.getValue(mediaType).sortedWith(
                compareBy({ it.albumName.orEmpty().lowercase() }, { it.id }),
            )
            for (album in rows) {
                entries.add(entry(album))
            }
            library.add("entries", entries)
            libraries.add(library)
        }
        val root = JsonObject()
        root.add("libraries", libraries)
        return gson.toJson(root)
    }

    private fun entry(album: Album): JsonObject {
        val mediaType = album.mediaType.orEmpty()
        val item = JsonObject()
        item.addProperty("id", album.id)
        item.addProperty("mediaType", mediaType)
        val used = mutableSetOf<String>()
        for (field in entryFields(mediaType)) {
            item.addProperty(field.key, album.valueOf(field.key))
            used += field.key
        }
        for ((key, value) in storedExtras(album)) {
            if (key in used || value.isBlank()) continue
            if (key == "pages" && "seasons" in used) continue
            if (key == "players" && "episodes" in used) continue
            item.addProperty(key, value)
        }
        return item
    }

    private fun storedExtras(album: Album): List<Pair<String, String>> = listOf(
        "tracks" to album.songsOnRecord.orEmpty(),
        "cast" to album.castNames.orEmpty(),
        "runtime" to album.runtime.orEmpty(),
        "pages" to album.pageCount.orEmpty(),
        "format" to album.formatName.orEmpty(),
        "rating" to album.contentRating.orEmpty(),
        "players" to album.playerCount.orEmpty(),
    )
}
