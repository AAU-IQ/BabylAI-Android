package iq.aau.babylai.android.BabylAI.debug

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Draws [content] with a draggable debug button; the button or a shake opens the log screen. */
@Composable
fun DebugOverlay(
    store: LogcatStore,
    showLogs: Boolean,
    onShowLogs: () -> Unit,
    onDismissLogs: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        DebugButton(onClick = onShowLogs, modifier = Modifier.align(Alignment.CenterEnd))
        if (showLogs) DebugLogScreen(store, onDismiss = onDismissLogs)
    }
}

@Composable
private fun DebugButton(onClick: () -> Unit, modifier: Modifier) {
    var offset by remember { mutableStateOf(Offset.Zero) }
    SmallFloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .padding(end = 8.dp)
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    offset += drag
                }
            }
            .alpha(0.75f)
    ) {
        Icon(Icons.Filled.BugReport, contentDescription = "Debug logs")
    }
}
