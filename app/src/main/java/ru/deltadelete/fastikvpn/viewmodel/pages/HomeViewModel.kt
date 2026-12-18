package ru.deltadelete.fastikvpn.viewmodel.pages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.deltadelete.fastikvpn.service.VpnRepository
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val _repository: VpnRepository, private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val state = _repository.state
    val error = _repository.error
    val stats = _repository.stats
    val addr = _repository.serverAddress
}