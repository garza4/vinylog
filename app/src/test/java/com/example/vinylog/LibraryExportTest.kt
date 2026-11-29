package com.example.vinylog

import com.example.vinylog.export.LibraryExport
import com.example.vinylog.objects.Album
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LibraryExportTest {
    @Test
    fun toJson_groupsEveryShelfAndKeepsEachField() {
        val show = Album(
            "The Office",
            "Greg Daniels",
            "",
            "2005",
            "sitcom",
            "TV Shows",
            "",
            "",
            "NBC",
            "",
            "Steve Carell",
            "9",
            "Blu-ray",
            "",
            "201",
        )
        show.id = 4
        val vinyl = Album(
            "Invisible People",
            "Chicano Batman",
            "1. The Invisible People",
            "2020",
            "",
            "Vinyl",
            "880882399016",
            "https://example.com/a.jpg",
            "ATO Records",
        )
        vinyl.id = 1
        val game = Album(
            "Portal 2",
            "Valve",
            "",
            "2011",
            "",
            "PlayStation 3",
            "014633157854",
            "",
            "Valve",
            "",
            "",
            "",
            "",
            "E",
            "1",
        )
        game.id = 8
        val movie = Album(
            "Signs",
            "M. Night Shyamalan",
            "stray track",
            "2002",
            "science fiction film",
            "Movies",
            "786936767155",
            "https://example.com/signs.jpg",
            "Touchstone",
            "102 min",
            "Mel Gibson",
            "",
            "DVD",
            "",
            "",
        )
        movie.id = 5

        val root = JsonParser.parseString(
            LibraryExport.toJson(listOf(show, vinyl, game, movie)),
        ).asJsonObject
        val libraries = root.getAsJsonArray("libraries")
        assertEquals(4, libraries.size())
        assertEquals("Movies", libraries[0].asJsonObject.get("mediaType").asString)
        assertEquals("PlayStation 3", libraries[1].asJsonObject.get("mediaType").asString)
        assertEquals("TV Shows", libraries[2].asJsonObject.get("mediaType").asString)
        assertEquals("Vinyl", libraries[3].asJsonObject.get("mediaType").asString)

        val film = libraries[0].asJsonObject.getAsJsonArray("entries")[0].asJsonObject
        assertEquals("Signs", film.get("title").asString)
        assertEquals("M. Night Shyamalan", film.get("director").asString)
        assertEquals("Touchstone", film.get("studio").asString)
        assertEquals("102 min", film.get("runtime").asString)
        assertEquals("Mel Gibson", film.get("cast").asString)
        assertEquals("DVD", film.get("format").asString)
        assertEquals("stray track", film.get("tracks").asString)
        assertEquals("https://example.com/signs.jpg", film.get("cover").asString)

        val portal = libraries[1].asJsonObject.getAsJsonArray("entries")[0].asJsonObject
        assertEquals("PlayStation 3", portal.get("mediaType").asString)
        assertEquals("Valve", portal.get("developer").asString)
        assertEquals("E", portal.get("rating").asString)
        assertEquals("1", portal.get("players").asString)

        val office = libraries[2].asJsonObject.getAsJsonArray("entries")[0].asJsonObject
        assertEquals(4, office.get("id").asLong)
        assertEquals("Greg Daniels", office.get("creator").asString)
        assertEquals("NBC", office.get("network").asString)
        assertEquals("9", office.get("seasons").asString)
        assertEquals("201", office.get("episodes").asString)
        assertEquals("Steve Carell", office.get("cast").asString)
        assertFalse(office.has("pages"))
        assertFalse(office.has("players"))

        val record = libraries[3].asJsonObject.getAsJsonArray("entries")[0].asJsonObject
        assertEquals("Chicano Batman", record.get("artist").asString)
        assertEquals("ATO Records", record.get("label").asString)
        assertEquals("1. The Invisible People", record.get("tracks").asString)
        assertEquals("880882399016", record.get("barcode").asString)
        assertFalse(record.has("cast"))
    }

    @Test
    fun toJson_sortsEntriesInsideALibrary() {
        val later = Album("Zebra", "", "", "", "", "CDs")
        later.id = 2
        val earlier = Album("Alpha", "", "", "", "", "CDs")
        earlier.id = 9
        val libraries = JsonParser.parseString(LibraryExport.toJson(listOf(later, earlier)))
            .asJsonObject
            .getAsJsonArray("libraries")
        val titles = libraries[0].asJsonObject.getAsJsonArray("entries").map {
            it.asJsonObject.get("title").asString
        }
        assertEquals(listOf("Alpha", "Zebra"), titles)
    }

    @Test
    fun toJson_emptyLibraryIsAnEmptyList() {
        val libraries = JsonParser.parseString(LibraryExport.toJson(emptyList()))
            .asJsonObject
            .getAsJsonArray("libraries")
        assertEquals(0, libraries.size())
    }
}
