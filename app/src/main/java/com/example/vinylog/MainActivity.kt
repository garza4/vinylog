package com.example.vinylog

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LiveData
import androidx.lifecycle.lifecycleScope
import com.example.vinylog.activities.AlbumView
import com.example.vinylog.activities.GameLibraryActivity
import com.example.vinylog.export.LibraryExport
import com.example.vinylog.export.LibraryShare
import com.example.vinylog.objects.Album
import com.example.vinylog.objects.MCollection
import com.example.vinylog.objects.MusicCollection
import com.example.vinylog.objects.database.DatabaseSingleton
import com.example.vinylog.ui.Book
import com.example.vinylog.ui.CompactDisc
import com.example.vinylog.ui.GameCartridge
import com.example.vinylog.ui.MovieCase
import com.example.vinylog.ui.Television
import com.example.vinylog.ui.VinylRecord
import com.example.vinylog.ui.theme.VinyLogTheme
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!File(filesDir, "lib").exists()) {
            openFileOutput("lib", MODE_PRIVATE).use {
                it.write("{}".toByteArray())
            }
        }
        setContent {
            VinyLogTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val hole = MaterialTheme.colorScheme.background
                    var exporting by remember { mutableStateOf(false) }
                    Column(
                        Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Select Library",
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        TextButton(
                            onClick = { exportLibrary { exporting = it } },
                            enabled = !exporting,
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            Text(if (exporting) "Exporting…" else "Export")
                        }
                        Column(Modifier.weight(1f).fillMaxWidth()) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                LibraryChoice(
                                    label = "Vinyl",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, AlbumView::class.java).putExtra("mt", "Vinyl"))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    VinylRecord(holeColor = hole)
                                }
                                LibraryChoice(
                                    label = "CDs",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, AlbumView::class.java).putExtra("mt", "CDs"))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    CompactDisc(holeColor = hole)
                                }
                            }
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                LibraryChoice(
                                    label = "Movies",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, AlbumView::class.java).putExtra("mt", "Movies"))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    MovieCase()
                                }
                                LibraryChoice(
                                    label = "Video Games",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, GameLibraryActivity::class.java))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    GameCartridge()
                                }
                            }
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                LibraryChoice(
                                    label = "Books",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, AlbumView::class.java).putExtra("mt", "Books"))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    Book()
                                }
                                LibraryChoice(
                                    label = "TV Shows",
                                    onClick = {
                                        startActivity(Intent(this@MainActivity, AlbumView::class.java).putExtra("mt", "TV Shows"))
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                ) {
                                    Television()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun exportLibrary(onExporting: (Boolean) -> Unit) {
        onExporting(true)
        lifecycleScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val albums = DatabaseSingleton.getDatabase(applicationContext).libraryDao().getAllNow()
                    LibraryShare.write(applicationContext, LibraryExport.toJson(albums))
                }
                LibraryShare.send(this@MainActivity, file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Could not export the library.", Toast.LENGTH_LONG).show()
            } finally {
                onExporting(false)
            }
        }
    }
}

@Composable
private fun LibraryChoice(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                art()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
        )
    }
}

fun createCollections(albums:LiveData<List<Album>>, mediaTypes:LiveData<List<String>>):MusicCollection{
    //need a collection for each kind of collection
    val medias = mutableListOf<MCollection>()
    mediaTypes.value?.forEach{media : String ->
        run {
            medias.add(MCollection(media, albums.value?.filter { al -> al.mediaType == media } ?: emptyList()))        }
    }
    return MusicCollection(
        listOf(
            medias
        )
    )
}

val ALBUM_LIST = MusicCollection(
    listOf(
        listOf(
            MCollection("Vinyl",listOf(
                Album("A","","","","","Vinyl"),
                Album("B","","","","","Vinyl"),
                Album("C","","","","","Vinyl"))

            ),
            MCollection("CDs",listOf(
                Album("D","","","","","CD"),
                Album("E","","","","","CD"),
                Album("F","","","","","CD"))

            ),
            MCollection("Movies",listOf(
                Album("G","","","","","DVD"),
                Album("H","","","","","DVD"),
                Album("I","","","","","DVD"))

            ))
    )
);