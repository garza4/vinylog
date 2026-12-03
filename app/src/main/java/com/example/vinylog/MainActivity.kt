package com.example.vinylog

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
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
    private var deliverImport: (Uri) -> Unit = {}
    private var cancelImport: () -> Unit = {}
    private val importPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) cancelImport() else deliverImport(uri)
    }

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
                    var importing by remember { mutableStateOf(false) }
                    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }
                    val busy = exporting || importing || pendingImport != null
                    deliverImport = { uri ->
                        readImport(
                            uri,
                            onReady = { pendingImport = it },
                            onFinished = { importing = false },
                        )
                    }
                    cancelImport = { importing = false }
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
                        Row(
                            modifier = Modifier.padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { exportLibrary { exporting = it } },
                                enabled = !busy,
                            ) {
                                Text(if (exporting) "Exporting…" else "Export")
                            }
                            TextButton(
                                onClick = {
                                    importing = true
                                    try {
                                        importPicker.launch(arrayOf("*/*"))
                                    } catch (exception: Exception) {
                                        importing = false
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Could not open a file picker.",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                },
                                enabled = !busy,
                            ) {
                                Text(if (importing) "Importing…" else "Import")
                            }
                        }
                        pendingImport?.let { pending ->
                            AlertDialog(
                                onDismissRequest = { if (!importing) pendingImport = null },
                                title = { Text("Import library") },
                                text = { Text(LibraryExport.importPrompt(pending.fresh.size, pending.skipped)) },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            importing = true
                                            saveImport(pending.incoming) { message, saved ->
                                                importing = false
                                                if (saved) pendingImport = null
                                                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        enabled = !importing,
                                    ) {
                                        Text("Import")
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { pendingImport = null },
                                        enabled = !importing,
                                    ) {
                                        Text("Cancel")
                                    }
                                },
                            )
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

    private fun readImport(uri: Uri, onReady: (PendingImport) -> Unit, onFinished: () -> Unit) {
        lifecycleScope.launch {
            try {
                val pending = withContext(Dispatchers.IO) {
                    val json = contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error("empty")
                    val incoming = LibraryExport.fromJson(json)
                    val fresh = LibraryExport.newEntries(
                        DatabaseSingleton.getDatabase(applicationContext).libraryDao().getAllNow(),
                        incoming,
                    )
                    PendingImport(incoming, fresh, incoming.size - fresh.size)
                }
                when {
                    pending.incoming.isEmpty() -> Toast.makeText(
                        this@MainActivity,
                        "That file has no entries.",
                        Toast.LENGTH_LONG,
                    ).show()
                    pending.fresh.isEmpty() -> Toast.makeText(
                        this@MainActivity,
                        LibraryExport.importMessage(0, pending.skipped),
                        Toast.LENGTH_LONG,
                    ).show()
                    else -> onReady(pending)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                Toast.makeText(this@MainActivity, "Could not read that library file.", Toast.LENGTH_LONG).show()
            } finally {
                onFinished()
            }
        }
    }

    private fun saveImport(incoming: List<Album>, onDone: (String, Boolean) -> Unit) {
        lifecycleScope.launch {
            try {
                val message = withContext(Dispatchers.IO) {
                    val dao = DatabaseSingleton.getDatabase(applicationContext).libraryDao()
                    val fresh = LibraryExport.newEntries(dao.getAllNow(), incoming)
                    if (fresh.isNotEmpty()) dao.insertAll(*fresh.toTypedArray())
                    LibraryExport.importMessage(fresh.size, incoming.size - fresh.size)
                }
                onDone(message, true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                onDone("Could not import the library.", false)
            }
        }
    }
}

private data class PendingImport(
    val incoming: List<Album>,
    val fresh: List<Album>,
    val skipped: Int,
)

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