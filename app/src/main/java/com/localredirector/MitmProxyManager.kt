package com.localredirector

import android.content.Context
import android.util.Log
import com.localredirector.model.ProxyConfig
import com.localredirector.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class MitmProxyManager(private val ctx: Context) {
    private const val TAG = "MitmProxyManager"
    private var proc: Process? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var cb: ((String) -> Unit)? = null

    fun setLogCallback(c: (String) -> Unit) {
        cb = c
    }

    fun start(cfg: ProxyConfig, done: (Boolean) -> Unit) {
        scope.launch {
            val ok = try {
                val dir = File(ctx.filesDir, Constants.MITMPROXY_DIR).apply { mkdirs() }
                val ca = File(dir, "mitmproxy-ca-cert.pem")
                if (!ca.exists()) {
                    genCa(dir)
                }
                val cmd = buildCmd(cfg, dir)
                log("Start: ${cmd.joinToString(" ")}")
                val pb = ProcessBuilder(cmd)
                pb.directory(dir)
                pb.redirectErrorStream(true)
                proc = pb.start()
                proc?.inputStream?.bufferedReader()?.use { it.forEachLine { log(it) } }
                (proc?.waitFor() ?: -1) == 0
            } catch (e: Exception) {
                log("Err: ${e.message}")
                false
            }
            done(ok)
        }
    }

    private fun buildCmd(cfg: ProxyConfig, dir: File) = mutableListOf(
        "mitmproxy",
        "--mode", "transparent",
        "--listen-port", "${Constants.MITMPROXY_PORT}",
        "--set", "block_global=false",
        "--set", "confdir=${dir.absolutePath}",
        "--ssl-insecure",
        "--no-http2",
        "--set", "console_eventlog_verbosity=info"
    ).apply { addAll(cfg.toMitmproxyArgs()) }

    private fun genCa(dir: File) {
        try {
            ProcessBuilder("mitmproxy", "--set", "confdir=${dir.absolutePath}", "--quiet")
                .apply { directory(dir); redirectErrorStream(true) }
                .start()
                .waitFor()
            File(dir, "mitmproxy-ca-cert.pem")
                .copyTo(File(ctx.getExternalFilesDir(null), "mitmproxy-ca-cert.pem"), true)
            log("CA copied")
        } catch (e: Exception) {
            log("CA fail: ${e.message}")
        }
    }

    fun stop() {
        proc?.destroy()
        proc = null
        log("Stopped")
    }

    fun isRunning() = proc?.isAlive == true

    private fun log(m: String) {
        Log.d(TAG, m)
        cb?.invoke(m)
    }

    fun getCaPath() = File(ctx.getExternalFilesDir(null), "mitmproxy-ca-cert.pem").absolutePath
}