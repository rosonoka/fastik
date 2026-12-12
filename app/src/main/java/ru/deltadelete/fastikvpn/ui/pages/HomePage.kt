package ru.deltadelete.fastikvpn.ui.pages

import android.app.Activity
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.service.VpnRepository
import ru.deltadelete.fastikvpn.service.XrayService
import ru.deltadelete.fastikvpn.service.VpnState
import ru.deltadelete.fastikvpn.ui.theme.InterFontFamily
import ru.deltadelete.fastikvpn.ui.theme.bgFirstCircleGradient
import ru.deltadelete.fastikvpn.ui.theme.bgSecondCircle
import ru.deltadelete.fastikvpn.ui.theme.bgThirdCircle
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@Composable
fun HomePage(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val status by viewModel.state.collectAsStateWithLifecycle()
    val lastError by viewModel.error.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val addr by viewModel.addr.collectAsStateWithLifecycle()

    fun startVpn() {
        ContextCompat.startForegroundService(
            context,
            XrayService.startIntent(context)
        )
    }

    val vpnPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) startVpn()
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    var showErrorAlert = false

    LaunchedEffect(lastError) {
        if (lastError == null) {
            showErrorAlert = false
        } else {
            showErrorAlert = true
        }
    }

    if (showErrorAlert) {
        AlertDialog(
            onDismissRequest = { showErrorAlert = false },
            title = { Text(stringResource(R.string.title_dialog_error)) },
            text = { Text(lastError.toString()) },
            confirmButton = {
                TextButton(onClick = { showErrorAlert = false }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.8f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .clip(CircleShape)
                    .background(bgThirdCircle)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(40.dp)
                    .clip(CircleShape)
                    .background(bgSecondCircle)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(60.dp)
                    .clip(CircleShape)
                    .background(brush = bgFirstCircleGradient)
                    .clickable {
                        when (status) {
                            VpnState.Connected -> context.stopService(
                                XrayService.stopIntent(context)
                            )

                            else -> VpnService.prepare(context)?.let { vpnPermission.launch(it) }
                                ?: startVpn()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Wifi,
                    tint = Color.White,
                    contentDescription = stringResource(R.string.desc_connect_button),
                    modifier = Modifier.fillMaxSize(0.5f)
                )
            }
        }
        Text(
            stringResource(status.toStringId()),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(48.dp))
                Column {
                    Text("Address: %s".format(addr))
                    Text("Time: %s".format(stats.elapsedSecs.seconds.toString()))
                }
                Column {
                    Text("DL: %s B/s".format(stats.downloadSpeed))
                    Text("UP: %s B/s".format(stats.uploadSpeed))
                }
                Column {
                    Text("TDL: %s B".format(stats.downloadBytes))
                    Text("TUP: %s B".format(stats.uploadBytes))
                }
            }
        }
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val _repository: VpnRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val state = _repository.state
    val error = _repository.error
    val stats = _repository.stats
    val addr = _repository.serverAddress
}