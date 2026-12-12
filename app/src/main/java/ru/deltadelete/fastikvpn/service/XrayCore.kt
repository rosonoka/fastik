package ru.deltadelete.fastikvpn.service

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class XrayCore
@Inject constructor(
    @ApplicationContext private val context: Context
)
{
    private var controller: CoreController? = null

    private val callbackHandler = object : CoreCallbackHandler {
        override fun startup(): Long {
            Log.i(TAG, "started")
            return 0
        }

        override fun shutdown(): Long {
            Log.i(TAG, "stopped")
            return 0
        }

        override fun onEmitStatus(p0: Long, p1: String?): Long {
            Log.i(TAG, p1.toString())
            return 0
        }
    }

    @Synchronized
    fun start(configJson: String, tunFd: Int) {
        if (controller != null) return

        Libv2ray.initCoreEnv(context.filesDir.absolutePath, "")

        val newController = Libv2ray.newCoreController(callbackHandler)
        newController.startLoop(configJson, tunFd)

        controller = newController
    }

    @Synchronized
    fun stop() {
        val current = controller ?: return
        controller = null
        try {
            current.stopLoop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop core: ${e.javaClass.simpleName}")
        }
    }

    fun measureDelay(url: String): Long {
        val current = synchronized(this) {controller} ?: error("Core is not started")
        return current.measureDelay(url)
    }

    fun queryTraffic(): String {
        val current = synchronized(this) { controller } ?: return ""
        return current.queryAllOutboundTrafficStats()
    }

    companion object {
        const val TAG = "Fastik.Core"
    }
}