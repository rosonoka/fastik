package ru.deltadelete.fastikvpn.service

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.xray.Outbound
import ru.deltadelete.fastikvpn.data.xray.XrayConfig
import ru.deltadelete.fastikvpn.data.xray.builder.XrayConfigBuilder
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class XrayService : VpnService() {

    @Inject
    lateinit var state: VpnRepository

    @Inject
    lateinit var notificationFactory: VpnNotificationFactory

    @Inject
    lateinit var xrayCore: XrayCore

    @Inject
    lateinit var configBuilder: XrayConfigBuilder

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var startJob: Job? = null
    private var stopJob: Job? = null

    private var statsJob: Job? = null

    private var tun: ParcelFileDescriptor? = null

    private var activeConfig: XrayConfig? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTunnel()
            ACTION_STOP -> stopTunnel()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startTunnel() {
        if (startJob?.isActive == true || tun != null) return

        state.error(null)
        state.set(VpnState.Connecting)

        showForegroundNotification()

        startJob = serviceScope.launch {
            try {
                val (config, configJson) = configBuilder.build()
                    .map { it to configBuilder.toJson(it) }.getOrElse { e ->
                        throw VpnException(VpnErrorKind.BadConfig, e)
                    }
                activeConfig = config
                tun = runCatching {
                    createTunnelBuilder(activeConfig!!).establish()
                }.getOrNull() ?: throw VpnException(VpnErrorKind.TunnelCreationFailed)

                try {
                    withContext(Dispatchers.IO) {
                        xrayCore.start(configJson, tun!!.fd)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw VpnException(VpnErrorKind.CoreStartFailed, e)
                }
                val addr = activeConfig?.outbounds?.filterIsInstance<Outbound.Vless>()
                    ?.first()?.settings?.address
                state.setServerAddr(addr)
                state.set(VpnState.Connected)
                Log.i(TAG, "VPN connected")
                startStatsCollection()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = (e as? VpnException)?.error ?: VpnErrorKind.Unknown

                Log.e(
                    TAG,
                    "Failed to connect VPN (${error.name}): ${redact(e.cause?.message ?: e.message)}"
                )

                state.error(getString(error.toStringId()))
                stopTunnel()
            }
        }
    }

    private fun showForegroundNotification() {
        val notification = notificationFactory.build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createTunnelBuilder(config: XrayConfig): Builder {
        val builder = Builder().setSession(getString(R.string.app_name)).setMtu(MTU)
            .addAddress(DEFAULT_TUN_IP4, DEFAULT_TUN_PREFIX4)
            .addAddress(DEFAULT_TUN_IP6, DEFAULT_TUN_PREFIX6).addRoute("0.0.0.0", 0)
            .addRoute("::", 0).addDnsServer(DEFAULT_DNS4).addDnsServer(FALLBACK_DNS4)

        try {
            builder.addDisallowedApplication(packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to exclude application from tunnel: ${e.javaClass.simpleName}")
        }

        return builder
    }

    private fun stopTunnel() {
        if (stopJob?.isActive == true) return

        startJob?.cancel()
        startJob = null

        stopJob = serviceScope.launch {
            statsJob?.cancelAndJoin()
            statsJob = null

            withContext(Dispatchers.IO) {
                xrayCore.stop()
            }
            Log.i(TAG, "Stopping: core stopped")

            closeTunnel()
            Log.i(TAG, "Stopping: TUN closed")
            activeConfig = null
            state.setServerAddr(null)
            state.resetStats()
            state.set(VpnState.Disconnected)

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startStatsCollection() {
        statsJob?.cancel()

        statsJob = serviceScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            var lastTick = startedAt
            var totalUpload = 0L
            var totalDownload = 0L
            val outbound = activeConfig?.resolveTerminalOutboundTag() ?: "proxy"

            while (isActive) {
                delay(1000.milliseconds)
                val now = SystemClock.elapsedRealtime()

                val raw = withContext(Dispatchers.IO) {
                    xrayCore.queryTraffic()
                }
                val delta = TrafficStatsParser.parse(raw, outbound)
                val intervalMs = (now - lastTick).coerceAtLeast(1)
                lastTick = now

                totalUpload += delta.uploadBytes
                totalDownload += delta.downloadBytes

                state.updateStats(
                    Stats(
                        uploadBytes = totalUpload,
                        downloadBytes = totalDownload,
                        uploadSpeed = delta.uploadBytes * 1000 / intervalMs,
                        downloadSpeed = delta.downloadBytes * 1000 / intervalMs,
                        elapsedSecs = (now - startedAt) / 1000
                    )
                )
            }
        }
    }

    private fun closeTunnel() {
        try {
            tun?.close()
        } catch (e: IOException) {
            Log.w(TAG, "Failed to close TUN: ${e.javaClass.simpleName}")
        }
        tun = null
    }

    private fun redact(text: String?): String {
        var result = text ?: return "no message"
        // val config = activeConfig ?: return result
        val out =
            activeConfig?.outbounds?.filterIsInstance<Outbound.Vless>()?.first { it.tag == "proxy" }
        out?.let { out ->
            val toRedact = mutableListOf(out.settings.id)
            out.streamSettings?.realitySettings?.password?.let { toRedact += it }
            out.streamSettings?.realitySettings?.shortId?.let { toRedact += it }
            out.streamSettings?.realitySettings?.spiderX?.let { toRedact += it }
            toRedact.filter { it.isNotBlank() }
                .forEach { secret -> result = result.replace(secret, "***") }
        }
        return result
    }

    override fun onRevoke() {
        Log.i(TAG, "VPN permission revoked")
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        xrayCore.stop()
        closeTunnel()
        state.setServerAddr(null)
        state.resetStats()
        state.set(VpnState.Disconnected)
        Log.i(TAG, "Service destroyed")
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Fastik.Service"

        const val ACTION_START = "ru.deltadelete.fastikvpn.start"
        const val ACTION_STOP = "ru.deltadelete.fastikvpn.stop"

        const val NOTIFICATION_ID = 1001

        // TODO: В расширенные настройки
        const val MTU = 1500
        const val DEFAULT_TUN_IP4 = "172.19.0.1"
        const val DEFAULT_TUN_PREFIX4 = 30
        const val DEFAULT_TUN_IP6 = "fdfe:dcba:9876::1"
        const val DEFAULT_TUN_PREFIX6 = 126
        const val DEFAULT_DNS4 = "1.1.1.1"
        const val FALLBACK_DNS4 = "8.8.8.8"

        fun startIntent(context: Context): Intent =
            Intent(context, XrayService::class.java).setAction(ACTION_START)

        fun stopIntent(context: Context): Intent =
            Intent(context, XrayService::class.java).setAction(ACTION_STOP)
    }
}