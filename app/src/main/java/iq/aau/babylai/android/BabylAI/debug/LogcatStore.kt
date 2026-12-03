package iq.aau.babylai.android.BabylAI.debug

import android.os.Process
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread

data class LogLine(val time: String, val level: Char, val tag: String, val message: String)

/** Streams this process's logcat into a capped in-memory buffer the debug screen observes. */
class LogcatStore(private val capacity: Int = 5_000) {

    private val buffer = ArrayDeque<LogLine>()
    private val _lines = MutableStateFlow<List<LogLine>>(emptyList())
    val lines: StateFlow<List<LogLine>> = _lines.asStateFlow()

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        thread(name = "LogcatStore", isDaemon = true) { readLogcat() }
    }

    fun clear() = synchronized(buffer) {
        buffer.clear()
        _lines.value = emptyList()
    }

    private fun readLogcat() {
        try {
            val process = ProcessBuilder("logcat", "-v", "time", "--pid=${Process.myPid()}")
                .redirectErrorStream(true)
                .start()
            val reader = process.inputStream.bufferedReader()
            var lastPublish = 0L
            while (true) {
                val raw = reader.readLine() ?: break
                parse(raw)?.let(::append)
                val now = System.currentTimeMillis()
                // Publishing once per burst keeps a chatty Ably log from recomposing the screen per line.
                if (!reader.ready() || now - lastPublish > PUBLISH_INTERVAL_MS) {
                    publish()
                    lastPublish = now
                }
            }
        } catch (error: IOException) {
            Log.w(TAG, "Debug log capture stopped", error)
        }
    }

    private fun append(line: LogLine) = synchronized(buffer) {
        buffer.addLast(line)
        while (buffer.size > capacity) buffer.removeFirst()
    }

    private fun publish() = synchronized(buffer) {
        _lines.value = buffer.toList()
    }

    private fun parse(raw: String): LogLine? {
        val match = LINE_PATTERN.matchEntire(raw) ?: return null
        val (time, level, tag, message) = match.destructured
        return LogLine(time, level.first(), tag.trim(), message)
    }

    private companion object {
        const val TAG = "LogcatStore"
        const val PUBLISH_INTERVAL_MS = 250L
        val LINE_PATTERN = Regex("""^(\d\d-\d\d \d\d:\d\d:\d\d\.\d{3}) ([VDIWEFA])/(.*?)\(\s*\d+\): ?(.*)$""")
    }
}
