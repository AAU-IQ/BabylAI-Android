package iq.aau.babylai.android.BabylAI.debug

enum class LogFilter(val title: String) {
    NETWORK("Network"),
    REALTIME("Realtime"),
    ALL("All")
}

enum class EntryKind { REQUEST, RESPONSE, FAILURE, LOG }

data class LogEntry(
    val time: String,
    val level: Char,
    val kind: EntryKind,
    val title: String,
    val body: String
) {
    val isError: Boolean get() = level == 'E' || kind == EntryKind.FAILURE

    fun asText(): String = if (body.isEmpty()) "$time $title" else "$time $title\n$body"
}

/** Turns raw logcat lines into the entries one debug tab shows, with secrets masked. */
object DebugLogEntries {

    private const val SDK_TAG = "BabylAI"
    private const val STDOUT_TAG = "System.out"

    fun build(lines: List<LogLine>, filter: LogFilter): List<LogEntry> = when (filter) {
        LogFilter.NETWORK -> segment(lines).filterIsInstance<Segment.Http>().map { it.toEntry() }
        LogFilter.REALTIME -> segment(lines).filterIsInstance<Segment.Plain>().map { it.line }.filter(::isRealtime).map(::plainEntry)
        LogFilter.ALL -> lines.map(::plainEntry)
    }

    fun search(entries: List<LogEntry>, query: String): List<LogEntry> {
        if (query.isBlank()) return entries
        return entries.filter { it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true) }
    }

    fun export(entries: List<LogEntry>, maxChars: Int = 100_000): String =
        entries.joinToString("\n\n") { it.asText() }.takeLast(maxChars)

    private sealed interface Segment {
        class Plain(val line: LogLine) : Segment
        class Http(val first: LogLine, val kind: EntryKind, val body: MutableList<String> = mutableListOf()) : Segment {
            fun toEntry(): LogEntry {
                val failed = kind == EntryKind.FAILURE || (kind == EntryKind.RESPONSE && !RESPONSE_OK.containsMatchIn(first.message))
                val level = if (failed) 'E' else first.level
                return LogEntry(first.time, level, kind, redact(first.message), body.joinToString("\n"))
            }
        }
    }

    /** Splits lines into OkHttp logging-interceptor blocks (one per request or response) and everything else. */
    private fun segment(lines: List<LogLine>): List<Segment> {
        val segments = mutableListOf<Segment>()
        var open: Segment.Http? = null
        for (line in lines) {
            val message = line.message
            if (line.tag != SDK_TAG) {
                segments += Segment.Plain(line)
                continue
            }
            when {
                message.startsWith("--> END") || message.startsWith("<-- END") -> open = null
                message.startsWith("<-- HTTP FAILED") -> {
                    open = null
                    segments += Segment.Http(line, EntryKind.FAILURE)
                }
                message.startsWith("--> ") || message.startsWith("<-- ") -> {
                    val kind = if (message.startsWith("--> ")) EntryKind.REQUEST else EntryKind.RESPONSE
                    open = Segment.Http(line, kind).also { segments += it }
                }
                open != null -> open.body += redact(message)
                else -> segments += Segment.Plain(line)
            }
        }
        return segments
    }

    private fun isRealtime(line: LogLine): Boolean = when (line.tag) {
        SDK_TAG -> true
        STDOUT_TAG -> line.message.contains("io.ably")
        else -> false
    }

    private fun plainEntry(line: LogLine) =
        LogEntry(line.time, line.level, EntryKind.LOG, "${line.tag}: ${redact(line.message)}", "")

    private fun redact(text: String): String = text
        .replace(AUTH_HEADER, "$1<redacted>")
        .replace(TOKEN_FIELD, "\"$1\":\"<redacted>\"")
        .replace(TOKEN_QUERY, "$1<redacted>")

    private val RESPONSE_OK = Regex("""^<-- [23]\d\d""")
    private val AUTH_HEADER = Regex("""(?i)^((?:authorization|proxy-authorization|cookie|set-cookie|x-api-key|x-auth-token)\s*:\s*).*""")
    private val TOKEN_FIELD = Regex("""(?i)"(\w*(?:token|key|secret|password))"\s*:\s*"[^"]*"""")
    private val TOKEN_QUERY = Regex("""(?i)((?:\w*token|\w*key|secret|sig|signature|password)[=:])[^&\s,\]]+""")
}
