package com.localredirector.util

import android.util.Log

object RootExecutor {
    private const val TAG = "RootExecutor"

    fun execute(cmd: String): Boolean {
        try {
            val p = Runtime.getRuntime().exec("su")
            p.outputStream.use { it.write("$cmd\n".toByteArray()) }
            val ec = p.waitFor()
            val o = p.inputStream.bufferedReader().readText()
            val err = p.errorStream.bufferedReader().readText()
            if (ec != 0) {
                Log.e(TAG, "Fail ($ec): $cmd\n$o\n$err")
                return false
            }
            Log.d(TAG, "OK: $cmd\n$o")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Ex: $cmd", e)
            return false
        }
    }

    fun execOut(cmd: String): String {
        try {
            val p = Runtime.getRuntime().exec("su")
            p.outputStream.use { it.write("$cmd\n".toByteArray()) }
            p.waitFor()
            return p.inputStream.bufferedReader().readText()
        } catch (e: Exception) {
            Log.e(TAG, "Ex: $cmd", e)
            return ""
        }
    }
}