package ru.deltadelete.fastikvpn.ui.pages

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.net.VpnService
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.service.Stats
import ru.deltadelete.fastikvpn.service.XrayService
import ru.deltadelete.fastikvpn.service.VpnState
import ru.deltadelete.fastikvpn.ui.theme.InterFontFamily
import ru.deltadelete.fastikvpn.ui.theme.LocalCustomColors
import ru.deltadelete.fastikvpn.ui.utils.formatTime
import ru.deltadelete.fastikvpn.ui.utils.toReadableBytes
import ru.deltadelete.fastikvpn.viewmodel.pages.HomeViewModel
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePage(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val customColors = LocalCustomColors.current

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        enabledValues = setOf(
            SheetValue.PartiallyExpanded, SheetValue.Expanded
        )
    )
    val sheetScaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = sheetState
    )

    val status by viewModel.state.collectAsStateWithLifecycle()
    val lastError by viewModel.error.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val addr by viewModel.addr.collectAsStateWithLifecycle()

    fun startVpn() {
        ContextCompat.startForegroundService(
            context, XrayService.startIntent(context)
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
            })
    }

    BottomSheetScaffold(
        scaffoldState = sheetScaffoldState,
        sheetPeekHeight = 48.dp,
        sheetContent = { StatsCard(stats, addr) },
    ) {

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .height(400.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .clip(CircleShape)
                        .background(customColors.thirdCircleColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(40.dp)
                        .clip(CircleShape)
                        .background(customColors.secondCircleColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(60.dp)
                        .clip(CircleShape)
                        .background(brush = customColors.firstCircleGradient)
                        .clickable {
                            when (status) {
                                VpnState.Connected -> ContextCompat.startForegroundService(
                                    context,
                                    XrayService.stopIntent(context)
                                )

                                else -> VpnService.prepare(context)
                                    ?.let { vpnPermission.launch(it) }
                                    ?: startVpn()
                            }
                        }, contentAlignment = Alignment.Center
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
        }
    }
}

@Composable
fun StatsCard(stats: Stats, addr: String?) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.label_stats_connection),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                StatRow(
                    icon = Icons.Rounded.Public,
                    label = stringResource(R.string.label_stats_address),
                    value = addr ?: stringResource(R.string.unavailable),
                    onClick = {
                        if (addr == null) {
                            return@StatRow
                        }
                        scope.launch {
                            val clipData = ClipData.newPlainText("text", addr).apply {
                                description.extras = PersistableBundle().apply {
                                    val key =
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            ClipDescription.EXTRA_IS_SENSITIVE
                                        } else {
                                            "android.content.extra.IS_SENSITIVE"
                                        }
                                    putBoolean(key, true)
                                }
                            }
                            clipboard.setClipEntry(ClipEntry(clipData))
                        }
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                StatRow(
                    icon = Icons.Rounded.Schedule,
                    label = stringResource(R.string.label_stats_time),
                    value = stats.elapsedSecs.seconds.formatTime(),
                )
            }
        }

        Text(
            text = stringResource(R.string.label_stats_traffic),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TrafficCard(
                title = stringResource(R.string.label_stats_download),
                speed = stats.downloadSpeed.toReadableBytes(),
                total = stats.downloadBytes.toReadableBytes(),
                icon = Icons.Rounded.ArrowDownward,
                modifier = Modifier.weight(1f),
            )
            TrafficCard(
                title = stringResource(R.string.label_stats_upload),
                speed = stats.uploadSpeed.toReadableBytes(),
                total = stats.uploadBytes.toReadableBytes(),
                icon = Icons.Rounded.ArrowUpward,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TrafficCard(
    title: String,
    speed: String,
    total: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = speed,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.label_total, total),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

