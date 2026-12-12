package ru.deltadelete.fastikvpn.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.deltadelete.fastikvpn.R
import javax.inject.Inject
import javax.inject.Singleton

enum class VpnState {
    Disconnected,
    Connecting,
    Connected;

    fun toStringId(): Int = when (this) {
        Disconnected -> R.string.state_not_connected
        Connecting -> R.string.state_connecting
        Connected -> R.string.state_connected
    }
}

data class Stats(
    val uploadBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val uploadSpeed: Long = 0L,
    val downloadSpeed: Long = 0L,
    val elapsedSecs: Long = 0L,
)

@Singleton
class VpnRepository @Inject constructor() {
    private val _state = MutableStateFlow(VpnState.Disconnected)
    private val _serverAddr = MutableStateFlow<String?>(null)
    private val _error = MutableStateFlow<String?>(null)
    private val _stats = MutableStateFlow(Stats())

    val state = _state.asStateFlow()
    val serverAddress = _serverAddr.asStateFlow()
    val error = _error.asStateFlow()
    val stats = _stats.asStateFlow()

    fun set(state: VpnState) {
        _state.value = state
    }

    fun setServerAddr(addr: String?) {
        _serverAddr.value = addr
    }

    fun error(e: String?) {
        _error.value = null
    }

    fun updateStats(stats: Stats) {
        _stats.value = stats
    }

    fun resetStats() {
        _stats.value = Stats()
    }
}