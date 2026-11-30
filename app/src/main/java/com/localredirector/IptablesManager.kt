package com.localredirector

import android.util.Log

class IptablesManager {
    companion object {
        private const val TAG = "IptablesManager"
        private var loaded = false

        init {
            try {
                System.loadLibrary("native-lib")
                loaded = true
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "Load fail", e)
            }
        }

        external fun enableIpForwarding(): Boolean
        external fun disableIpForwarding(): Boolean
        external fun setupRedirect(port: Int): Boolean
        external fun teardownRedirect(port: Int): Boolean
        external fun isRootAvailable(): Boolean
        external fun getRules(): String

        fun checkRoot() = loaded && isRootAvailable()
        fun applyRedirect(p: Int = Constants.MITMPROXY_PORT) = loaded && enableIpForwarding() && setupRedirect(p)
        fun removeRedirect(p: Int = Constants.MITMPROXY_PORT) = loaded && teardownRedirect(p) && disableIpForwarding()
    }
}