package com.localredirector

import android.app.*
import android.content.*
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import com.localredirector.model.ProxyConfig
import com.localredirector.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class RedirectService : Service() {
    private const val TAG = "RedirectService"
    private var mitm: MitmProxyManager? = null
    private var pcap: PcapWriter? = null
    private var running = false
    private val scope = CoroutineScope(Dispatchers.IO)
    private lateinit var prefs: SharedPreferences

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE)
        mitm = MitmProxyManager(this)
        pcap = PcapWriter(this)
        createChan()
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        when (i?.action) {
            Constants.ACTION_START -> start()
            Constants.ACTION_STOP -> stop()
        }
        return START_STICKY
    }

    private fun start() {
        if (running) return
        scope.launch {
            val cfg = Json.decodeFromString<ProxyConfig>(prefs.getString(Constants.KEY_UPSTREAM_PROXY, "{}") ?: "{}")
            if (!IptablesManager.checkRoot()) {
                log("No root")
                stopSelf()
                return@launch
            }
            if (!IptablesManager.applyRedirect()) {
                log("iptables fail")
                stopSelf()
                return@launch
            }
            if (!pcap?.start() == true) log("PCAP fail")
            mitm?.setLogCallback { log(it) }
            mitm?.start(cfg) { ok ->
                if (ok) {
                    running = true
                    updNotif("Running", "Redirecting")
                    log("Started")
                } else {
                    log("mitm fail")
                    stop()
                }
            }
        }
    }

    private fun stop() {
        if (!running) return
        scope.launch {
            mitm?.stop()
            pcap?.stop()
            IptablesManager.removeRedirect()
            running = false
            updNotif("Stopped", "Stopped")
            stopForeground(true)
            stopSelf()
            log("Stopped")
        }
    }

    private fun createChan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val c = NotificationChannel(Constants.NOTIFICATION_CHANNEL_ID, "Traffic Redirect", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Local traffic redirect" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(c)
        }
    }

    private fun updNotif(t: String, tx: String) {
        val n = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(t)
            .setContentText(tx)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(running)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (running) startForeground(Constants.NOTIFICATION_ID, n)
        else getSystemService(NotificationManager::class.java).notify(Constants.NOTIFICATION_ID, n)
    }

    private fun log(m: String) {
        Log.d(TAG, m)
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onDestroy() {
        stop()
        scope.cancel()
        super.onDestroy()
    }
}