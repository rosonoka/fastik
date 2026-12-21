package ru.deltadelete.fastikvpn.viewmodel.pages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.data.xray.Dns
import ru.deltadelete.fastikvpn.data.xray.DomainStrategy
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingProfileEditUiState
import javax.inject.Inject
import kotlin.collections.map

@HiltViewModel
class DnsSettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {
    /** null — настройки ещё читаются. */
    val servers: StateFlow<List<String>?> = settings.dns
        .map { it.servers }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setServers(newServers: List<String>) = update { it.copy(servers = newServers) }

    fun addServer(server: String) = update { dns ->
        if (dns.servers.any { it.equals(server, ignoreCase = true) }) dns
        else dns.copy(servers = dns.servers + server)
    }

    fun replaceServer(old: String, new: String) = update { dns ->
        dns.copy(servers = dns.servers.map { if (it == old) new else it })
    }

    fun deleteServer(server: String) = update { dns ->
        // Пустой список DNS сломал бы разрешение имён, поэтому последний сервер не удаляем
        if (dns.servers.size <= 1) dns else dns.copy(servers = dns.servers.filterNot { it == server })
    }

    fun reset() = update { Dns() }

    private fun update(block: (Dns) -> Dns) {
        viewModelScope.launch { settings.updateDns(block) }
    }
}
