package com.irl.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.irl.app.ui.IrlButton
import kotlinx.coroutines.launch
import java.io.IOException

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreatorMemeTools(app: IrlApplication) {
    val scope = rememberCoroutineScope()
    var category by rememberSaveable { mutableStateOf(CreatorReaction.RETURN) }
    var count by remember { mutableIntStateOf(0) }
    var importing by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(app) { count = CreatorMemePack.count(app) }
    fun importSelection(uri: Uri?, tree: Boolean) {
        if (uri == null || importing) return
        val reaction = category
        importing = true
        scope.launch {
            try {
                val result = CreatorMemePack.importCollection(app, uri, reaction, tree)
                count = result.total
                val limit = if (result.partial) " Import stopped at a safety limit." else ""
                status = "Added ${result.added}, skipped ${result.skipped}.$limit"
            } catch (_: IOException) {
                count = CreatorMemePack.count(app)
                status = "Could not finish reading this collection. Valid images already copied are available."
            } catch (_: SecurityException) {
                status = "Android denied access to this collection. Select it again to retry."
            } finally {
                importing = false
            }
        }
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importSelection(it, false) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { importSelection(it, true) }
    Text("Personal meme pack", style = MaterialTheme.typography.titleMedium)
    Text("$count imported images. Choose a reaction for each ZIP or folder. Creator Mode uses these images for Chaotic notifications.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CreatorReaction.entries.forEach { option ->
            IrlButton(option.label, { category = option }, filled = category == option, enabled = !importing)
        }
        IrlButton("Import ZIP", { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }, enabled = !importing)
        IrlButton("Import folder", { folderPicker.launch(null) }, enabled = !importing)
    }
    if (importing) Text("Importing images…") else status?.let { Text(it) }
}
