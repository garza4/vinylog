package com.example.vinylog.export

import com.example.vinylog.media.entryFields
import com.example.vinylog.media.valueOf
import com.example.vinylog.objects.Album
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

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

    fun fromJson(json: String): List<Album> {
        val root = JsonParser.parseString(json.trim().trimStart('\uFEFF'))
        if (!root.isJsonObject) throw IllegalArgumentException("Expected a library file.")
        val libraries = root.asJsonObject.get("libraries")
            ?: throw IllegalArgumentException("Expected a library file.")
        if (!libraries.isJsonArray) throw IllegalArgumentException("Expected a library file.")
        return libraries.asJsonArray.flatMap { libraryElement ->
            if (!libraryElement.isJsonObject) return@flatMap emptyList()
            val library = libraryElement.asJsonObject
            val libraryType = text(library, "mediaType")
            val entries = library.get("entries")
            if (entries == null || !entries.isJsonArray) return@flatMap emptyList()
            entries.asJsonArray.mapNotNull { entryElement ->
                if (!entryElement.isJsonObject) null else albumFrom(entryElement.asJsonObject, libraryType)
            }
        }
    }

    fun newEntries(existing: List<Album>, incoming: List<Album>): List<Album> {
        val seen = existing.map { contentKey(it) }.toMutableSet()
        return incoming.filter { seen.add(contentKey(it)) }
    }

    fun contentKey(album: Album): String = listOf(
        album.mediaType.orEmpty(),
        album.albumName.orEmpty(),
        album.artistName.orEmpty(),
        album.songsOnRecord.orEmpty(),
        album.yearPublished.orEmpty(),
        album.genre.orEmpty(),
        album.barcode.orEmpty(),
        album.coverUrl.orEmpty(),
        album.recordLabel.orEmpty(),
        album.runtime.orEmpty(),
        album.castNames.orEmpty(),
        album.pageCount.orEmpty(),
        album.formatName.orEmpty(),
        album.contentRating.orEmpty(),
        album.playerCount.orEmpty(),
    ).joinToString("\u0000")

    fun importPrompt(fresh: Int, skipped: Int): String {
        val add = "Add ${count(fresh)} from this file?"
        if (skipped == 0) return add
        val already = if (skipped == 1) {
            "1 entry already in the library stays as it is."
        } else {
            "$skipped entries already in the library stay as they are."
        }
        return "$add $already"
    }

    fun importMessage(added: Int, skipped: Int): String = when {
        added == 0 -> "Those entries are already in the library."
        skipped == 0 -> "Imported ${count(added)}."
        else -> "Imported ${count(added)}. ${if (skipped == 1) "1 entry was already saved." else "$skipped entries were already saved."}"
    }

    private fun count(count: Int) = if (count == 1) "1 entry" else "$count entries"

    private fun albumFrom(entry: JsonObject, libraryType: String): Album {
        val mediaType = pick(entry, "mediaType", "media_type").ifBlank { libraryType }
        return Album(
            pick(entry, "title", "albumName"),
            pick(entry, "artist", "director", "author", "developer", "creator", "artistName"),
            pick(entry, "tracks", "songs", "songsOnRecord"),
            pick(entry, "year", "yearPublished"),
            pick(entry, "genre"),
            mediaType,
            pick(entry, "barcode"),
            pick(entry, "cover", "coverUrl", "cover_url"),
            pick(entry, "label", "studio", "publisher", "network", "recordLabel", "record_label"),
            pick(entry, "runtime"),
            pick(entry, "cast", "castNames", "cast_names"),
            pick(entry, "seasons", "pages", "pageCount", "page_count"),
            pick(entry, "format", "formatName", "format_name"),
            pick(entry, "rating", "contentRating", "content_rating"),
            pick(entry, "episodes", "players", "playerCount", "player_count"),
        )
    }

    private fun pick(entry: JsonObject, vararg keys: String): String {
        var fallback = ""
        for (key in keys) {
            if (!entry.has(key) || entry.get(key).isJsonNull) continue
            val value = text(entry, key)
            if (value.isNotBlank()) return value
            fallback = value
        }
        return fallback
    }

    private fun text(obj: JsonObject, key: String): String {
        val value = obj.get(key) ?: return ""
        if (value.isJsonNull || !value.isJsonPrimitive) return ""
        val primitive = value.asJsonPrimitive
        return if (primitive.isString) primitive.asString else primitive.toString()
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
