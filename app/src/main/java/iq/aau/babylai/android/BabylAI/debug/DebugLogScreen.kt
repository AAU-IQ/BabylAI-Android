package iq.aau.babylai.android.BabylAI.debug

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun DebugLogScreen(store: LogcatStore, onDismiss: () -> Unit) {
    val viewModel = viewModel { DebugLogViewModel(store) }
    val filter by viewModel.filter.collectAsState()
    val query by viewModel.query.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Debug logs (${entries.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, viewModel.exportText())
                        context.startActivity(Intent.createChooser(share, "Share logs"))
                    }) { Icon(Icons.Filled.Share, contentDescription = "Share") }
                    IconButton(onClick = viewModel::clear) { Icon(Icons.Filled.Delete, contentDescription = "Clear") }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                TabRow(selectedTabIndex = filter.ordinal) {
                    LogFilter.entries.forEach { option ->
                        Tab(selected = option == filter, onClick = { viewModel.selectFilter(option) }, text = { Text(option.title) })
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::search,
                    placeholder = { Text("Search") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                )
                LogList(entries)
            }
        }
    }
}

@Composable
private fun LogList(entries: List<LogEntry>) {
    val listState = rememberLazyListState()
    val expanded = remember { mutableStateMapOf<LogEntry, Boolean>() }
    val followLatest by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            info.totalItemsCount == 0 || (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 2
        }
    }
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty() && followLatest) listState.scrollToItem(entries.lastIndex)
    }
    SelectionContainer {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(entries) { entry ->
                LogRow(entry, isExpanded = expanded[entry] == true, onToggle = { expanded[entry] = expanded[entry] != true })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry, isExpanded: Boolean, onToggle: () -> Unit) {
    val canExpand = entry.body.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (entry.isError) Color(0x22FF3B30) else Color.Transparent)
            .clickable(enabled = canExpand, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(entry.time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
        Text(
            text = (if (canExpand) (if (isExpanded) "▾ " else "▸ ") else "") + entry.title,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (entry.kind == EntryKind.LOG) FontWeight.Normal else FontWeight.SemiBold,
            color = entryColor(entry),
            maxLines = if (isExpanded) Int.MAX_VALUE else 4
        )
        if (isExpanded) {
            Text(entry.body, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun entryColor(entry: LogEntry): Color = when {
    entry.isError -> Color(0xFFD32F2F)
    entry.level == 'W' -> Color(0xFFE65100)
    entry.kind == EntryKind.REQUEST -> Color(0xFF1565C0)
    entry.kind == EntryKind.RESPONSE -> Color(0xFF2E7D32)
    else -> MaterialTheme.colorScheme.onSurface
}
