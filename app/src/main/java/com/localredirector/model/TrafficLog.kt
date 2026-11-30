package com.localredirector.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(tableName = "traffic_logs")
@Serializable
data class TrafficLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val sourceIp: String = "",
    val destIp: String = "",
    val sourcePort: Int = 0,
    val destPort: Int = 0,
    val protocol: String = "TCP",
    val tlsVersion: String? = null,
    val sni: String? = null,
    val httpMethod: String? = null,
    val httpHost: String? = null,
    val httpPath: String? = null,
    val httpStatus: Int? = null,
    val bytesUp: Long = 0,
    val bytesDown: Long = 0,
    val rawPreview: String = ""
) {
    val timeString = Instant.ofEpochMilli(timestamp).toString()
}