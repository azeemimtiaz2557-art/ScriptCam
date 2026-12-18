package com.scriptcam.app.ui.scripts

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.data.Script
import com.scriptcam.app.ui.components.ContentRow
import com.scriptcam.app.ui.theme.ScriptCamPalette

fun wordCount(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

@Composable
fun ScriptsScreen(
    palette: ScriptCamPalette,
    scripts: List<Script>,
    onCreate: () -> Unit,
    onOpen: (Script) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = scripts.filter {
        it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("My Scripts", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search scripts") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            singleLine = true,
        )
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Create New Script")
        }
        if (filtered.isEmpty()) {
            Text(
                text = if (scripts.isEmpty()) "No scripts yet. Create a new script." else "No scripts found.",
                color = palette.muted,
                fontSize = 13.sp,
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filtered, key = { it.id }) { script ->
                ContentRow(
                    title = script.title.ifBlank { "Untitled" },
                    subtitle = "${wordCount(script.body)} words",
                    icon = Icons.Default.Description,
                    palette = palette,
                    onClick = { onOpen(script) },
                )
            }
        }
    }
}

@Composable
fun ScriptEditor(
    palette: ScriptCamPalette,
    script: Script?,
    onSave: (title: String, body: String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onRecord: (title: String, body: String) -> Unit,
) {
    var title by remember(script?.id) { mutableStateOf(script?.title ?: "") }
    var body by remember(script?.id) { mutableStateOf(script?.body ?: "") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text(
                text = if (script == null) "New Script" else "Edit Script",
                color = palette.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Script") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onSave(title.trim().ifEmpty { "Untitled" }, body) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
            ) { Text("Save") }
            Button(
                onClick = { onRecord(title.trim().ifEmpty { "Untitled" }, body) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
            ) { Text("Record") }
        }
        if (script != null) {
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text("Delete script", color = palette.muted)
            }
        }
    }
}
