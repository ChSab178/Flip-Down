package com.flipanddown.app.ui.settings

import android.app.*
import android.content.*
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.*
import com.flipanddown.app.R
import com.flipanddown.app.domain.*
import com.flipanddown.app.ui.components.open
import java.io.File
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

fun csv(rows: List<Session>) = buildString {
    appendLine("id,startedAt,endedAt,plannedDurationMs,focusedDurationMs,status,flipUpCount,label")
    for (r in rows) {
        val safe =
            if (r.label.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'" + r.label
            else r.label
        val label = safe.replace("\"", "\"\"")
        appendLine(
            "${r.id},${Instant.ofEpochMilli(r.startedAt)},${Instant.ofEpochMilli(r.endedAt)},${r.plannedDurationMs},${r.focusedDurationMs},${r.status},${r.flipUpCount},\"${label}\""
        )
    }
}

class SettingsModel : ViewModel() {
    fun share(c: Context, rows: List<Session>) = viewModelScope.launch {
        try {
            val uri =
                withContext(Dispatchers.IO) {
                    val dir = File(c.cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, "flip-and-down.csv")
                    file.writeText(csv(rows))
                    FileProvider.getUriForFile(c, c.packageName + ".files", file)
                }
            c.open(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    c.getString(R.string.export),
                )
            )
        } catch (_: java.io.IOException) {
            Toast.makeText(c, R.string.export_error, Toast.LENGTH_SHORT).show()
        }
    }
}
