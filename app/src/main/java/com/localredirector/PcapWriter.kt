package com.localredirector

import android.content.Context
import android.util.Log
import com.localredirector.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class PcapWriter(private val ctx: Context) {
    private const val TAG = "PcapWriter"
    private var fos: FileOutputStream? = null
    private var cnt = 0L
    private val scope = CoroutineScope(Dispatchers.IO)

    private val SHB = 0x0A0D0D0A
    private val SHB_T = 0x1
    private val IDB_T = 0x1
    private val EPB_T = 0x6

    fun start(): Boolean = try {
        val d = File(ctx.getExternalFilesDir(null), Constants.PCAP_DIR).apply { mkdirs() }
        val f = File(d, "capture_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))}.pcapng")
        fos = FileOutputStream(f)
        writeSHB()
        writeIDB()
        Log.i(TAG, "PCAP: ${f.absolutePath}")
        true
    } catch (e: Exception) {
        Log.e(TAG, "Start fail", e)
        false
    }

    fun write(ts: Long, sip: String, dip: String, sp: Int, dp: Int, proto: String, data: ByteArray) {
        scope.launch {
            synchronized(this@PcapWriter) {
                fos?.use { writeEPB(it, ts, data.size, data); cnt++ }
            }
        }
    }

    fun stop() {
        scope.launch {
            synchronized(this@PcapWriter) {
                fos?.close()
                fos = null
                Log.i(TAG, "Stop. pkts=$cnt")
            }
        }
    }

    private fun writeSHB() {
        val b = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(SHB)
            putInt(SHB_T)
            putInt(20)
            putInt(0x1A2B3C4D)
            putShort(1)
            putShort(0)
            putLong(-1)
            putInt(20)
        }
        fos?.write(b.array())
    }

    private fun writeIDB() {
        val b = ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(IDB_T)
            putInt(32)
            putShort(1)
            putShort(0)
            putInt(65535)
            putInt(32)
        }
        fos?.write(b.array())
    }

    private fun writeEPB(o: OutputStream, ts: Long, len: Int, d: ByteArray) {
        val th = (ts / 1000000).toInt()
        val tl = ((ts % 1000000) * 1000).toInt()
        val bl = 32 + d.size + (4 - d.size % 4) % 4
        val b = ByteBuffer.allocate(bl).order(ByteOrder.LITTLE_ENDIAN).apply {
            putInt(EPB_T)
            putInt(bl)
            putInt(0)
            putInt(th)
            putInt(tl)
            putInt(len)
            putInt(len)
            put(d)
            val pd = (4 - d.size % 4) % 4
            if (pd > 0) put(ByteArray(pd))
            putInt(bl)
        }
        o.write(b.array())
    }
}