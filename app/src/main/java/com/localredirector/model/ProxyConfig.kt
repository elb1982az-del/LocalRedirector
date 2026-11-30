package com.localredirector.model

import kotlinx.serialization.Serializable

@Serializable
data class ProxyConfig(
    val enabled: Boolean = false,
    val type: ProxyType = ProxyType.SOCKS5,
    val host: String = "127.0.0.1",
    val port: Int = 9050,
    val username: String = "",
    val password: String = ""
) {
    enum class ProxyType {
        SOCKS5, HTTP, NONE
    }

    fun toMitmproxyArgs(): List<String> = if (enabled && type != ProxyType.NONE) {
        val auth = if (username.isNotBlank() && password.isNotBlank()) "$username:$password@" else ""
        listOf("--upstream-proxy", "${type.name.lowercase()}://$auth$host:$port")
    } else emptyList()
}