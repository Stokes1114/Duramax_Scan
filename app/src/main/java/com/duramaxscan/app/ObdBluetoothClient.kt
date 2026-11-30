package com.duramaxscan.app

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/**
 * Bluetooth Classic SPP transport for OBDLink MX.
 * Uses the standard Serial Port Profile UUID. The adapter must already be paired
 * in Android Settings; this class intentionally does not perform discovery.
 */
class ObdBluetoothClient {
    companion object {
        private val SPP_UUID: UUID =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null

    fun pairedDevices(adapter: BluetoothAdapter): List<BluetoothDevice> =
        adapter.bondedDevices?.sortedBy { it.name ?: it.address } ?: emptyList()

    suspend fun connect(device: BluetoothDevice) = withContext(Dispatchers.IO) {
        close()
        val candidate = device.createRfcommSocketToServiceRecord(SPP_UUID)
        try {
            candidate.connect()
            socket = candidate
        } catch (e: Exception) {
            try { candidate.close() } catch (_: Exception) {}
            throw IOException("Could not connect to ${device.name ?: device.address}: ${e.message}", e)
        }
    }

    suspend fun command(command: String, timeoutMs: Long = 2500): String =
        withContext(Dispatchers.IO) {
            val active = socket ?: throw IOException("Not connected")
            val input = active.inputStream
            val output = active.outputStream
            // Drain stale bytes before issuing the next single command.
            while (input.available() > 0) input.read()
            output.write((command.trim() + "\r").toByteArray(Charsets.US_ASCII))
            output.flush()

            val response = StringBuilder()
            val started = System.currentTimeMillis()
            var lastByteAt = started
            while (System.currentTimeMillis() - started < timeoutMs) {
                if (input.available() > 0) {
                    val value = input.read()
                    if (value >= 0) {
                        val ch = value.toChar()
                        if (ch == '>') break
                        response.append(ch)
                        lastByteAt = System.currentTimeMillis()
                    }
                } else {
                    if (response.isNotEmpty() &&
                        System.currentTimeMillis() - lastByteAt > 250) break
                    Thread.sleep(10)
                }
            }
            response.toString().trim()
        }

    fun isConnected(): Boolean = socket?.isConnected == true

    fun close() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }
}
