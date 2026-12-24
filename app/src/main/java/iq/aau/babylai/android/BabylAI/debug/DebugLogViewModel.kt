package iq.aau.babylai.android.BabylAI.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class DebugLogViewModel(private val store: LogcatStore) : ViewModel() {

    private val _filter = MutableStateFlow(LogFilter.NETWORK)
    val filter: StateFlow<LogFilter> = _filter.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val entries: StateFlow<List<LogEntry>> = combine(store.lines, _filter, _query) { lines, filter, query ->
        DebugLogEntries.search(DebugLogEntries.build(lines, filter), query)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectFilter(filter: LogFilter) {
        _filter.value = filter
    }

    fun search(query: String) {
        _query.value = query
    }

    fun clear() = store.clear()

    fun exportText(): String = DebugLogEntries.export(entries.value)
}
