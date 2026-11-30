package com.localredirector

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableStateFlow
import com.localredirector.model.ProxyConfig
import com.localredirector.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO)

    val running = MutableStateFlow(false)
    val logs = MutableStateFlow<List<String>>(emptyList())
    val proxyCfg = MutableStateFlow<ProxyConfig>(loadCfg())
    var showLogs = false

    private fun loadCfg() = try {
        Json.decodeFromString<ProxyConfig>(prefs.getString(Constants.KEY_UPSTREAM_PROXY, "{}") ?: "{}")
    } catch (_: Exception) {
        ProxyConfig()
    }

    fun updCfg(c: ProxyConfig) {
        proxyCfg.value = c
        scope.launch {
            prefs.edit().putString(Constants.KEY_UPSTREAM_PROXY, Json.encodeToString(c)).apply()
        }
    }

    fun toggle() {
        val a = if (running.value) Constants.ACTION_STOP else Constants.ACTION_START
        val i = Intent(getApplication(), RedirectService::class.java).apply { action = a }
        getApplication().startForegroundService(i)
    }

    fun addLog(l: String) {
        logs.update { (it + l).take(500) }
    }
}