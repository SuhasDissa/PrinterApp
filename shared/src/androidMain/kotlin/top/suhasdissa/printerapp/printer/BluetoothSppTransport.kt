package top.suhasdissa.printerapp.printer

import android.bluetooth.BluetoothSocket
import android.os.Build
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

internal interface PrinterTransport {
    val isConnected: Boolean
    fun connect()
    fun write(data: ByteArray)
    fun read(timeoutMs: Int): ByteArray
    fun close()
}

internal class BluetoothSppTransport(
    private val device: android.bluetooth.BluetoothDevice,
    private val chunkSize: Int = 1024
) : PrinterTransport {

    private var socket: BluetoothSocket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    override val isConnected: Boolean
        get() = socket?.isConnected == true && output != null

    @android.annotation.SuppressLint("MissingPermission")
    override fun connect() {
        close()
        val uuid = UUID.fromString(PrinterSpec.SPP_UUID)
        var last: Exception? = null
        val attempts = listOf(
            { device.createRfcommSocketToServiceRecord(uuid) },
            {
                if (Build.VERSION.SDK_INT >= 10) {
                    device.createInsecureRfcommSocketToServiceRecord(uuid)
                } else {
                    throw PrinterException("insecure RFCOMM not available")
                }
            },
            {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                m.invoke(device, 1) as BluetoothSocket
            }
        )
        for (factory in attempts) {
            try {
                val s = factory()
                s.connect()
                socket = s
                input = s.inputStream
                output = s.outputStream
                return
            } catch (e: Exception) {
                last = e
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
                socket = null
            }
        }
        throw PrinterException("Bluetooth connect failed to ${device.address}", last)
    }

    override fun write(data: ByteArray) {
        val out = output ?: throw PrinterIoException("not connected")
        try {
            var offset = 0
            while (offset < data.size) {
                val n = minOf(chunkSize, data.size - offset)
                out.write(data, offset, n)
                out.flush()
                offset += n
            }
        } catch (e: IOException) {
            throw PrinterIoException("Bluetooth write failed", e)
        }
    }

    override fun read(timeoutMs: Int): ByteArray {
        val ins = input ?: return ByteArray(0)
        val deadline = System.currentTimeMillis() + timeoutMs
        try {
            while (ins.available() <= 0 && System.currentTimeMillis() < deadline) {
                Thread.sleep(20)
            }
            val n = ins.available()
            if (n <= 0) return ByteArray(0)
            return ByteArray(n).also { ins.read(it) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return ByteArray(0)
        } catch (e: IOException) {
            throw PrinterIoException("Bluetooth read failed", e)
        }
    }

    override fun close() {
        try {
            input?.close()
        } catch (_: Exception) {
        }
        try {
            output?.close()
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        input = null
        output = null
        socket = null
    }
}
