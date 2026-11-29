package com.example.vinylog.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object LibraryShare {
    fun write(context: Context, json: String): File {
        val dir = File(context.cacheDir, "export")
        dir.mkdirs()
        return File(dir, "vinylog-library.json").apply {
            writeText(json)
        }
    }

    fun send(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "VinyLog library")
            clipData = ClipData.newUri(context.contentResolver, "VinyLog library", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(share, "Export library").apply {
            clipData = ClipData.newUri(context.contentResolver, "VinyLog library", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
