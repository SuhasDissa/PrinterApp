package top.suhasdissa.printerapp.printer

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal class UsbPrinterTransport(
    private val context: Context,
    private val device: UsbDevice,
    private val timeoutMs: Int = 3000
) : PrinterTransport {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private var connection: UsbDeviceConnection? = null
    private var outEp: UsbEndpoint? = null
    private var inEp: UsbEndpoint? = null
    private var claimedInterface: UsbInterface? = null

    override val isConnected: Boolean
        get() = connection != null && outEp != null

    fun hasPermission(): Boolean = usbManager.hasPermission(device)

    suspend fun requestPermission(): Boolean = suspendCancellableCoroutine { cont ->
        if (hasPermission()) {
            cont.resume(true)
            return@suspendCancellableCoroutine
        }
        val action = ACTION_USB_PERMISSION
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 31) {
            flags = flags or PendingIntent.FLAG_MUTABLE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            0,
            Intent(action).setPackage(context.packageName),
            flags
        )
        val filter = IntentFilter(action)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                ctx.unregisterReceiver(this)
                val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                if (cont.isActive) cont.resume(granted)
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        cont.invokeOnCancellation {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
        usbManager.requestPermission(device, pi)
    }

    override fun connect() {
        close()
        if (!hasPermission()) {
            throw PrinterException("USB permission not granted for ${device.deviceName}")
        }
        val iface = findPrinterInterface(device)
            ?: throw PrinterException("No bulk USB interface on this device")
        val conn = usbManager.openDevice(device)
            ?: throw PrinterException("openDevice failed")
        if (!conn.claimInterface(iface, true)) {
            conn.close()
            throw PrinterException("claimInterface failed")
        }
        var out: UsbEndpoint? = null
        var inp: UsbEndpoint? = null
        for (i in 0 until iface.endpointCount) {
            val ep = iface.getEndpoint(i)
            if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                if (ep.direction == UsbConstants.USB_DIR_OUT) out = ep
                else inp = ep
            }
        }
        if (out == null) {
            conn.releaseInterface(iface)
            conn.close()
            throw PrinterException("No bulk OUT endpoint")
        }
        connection = conn
        outEp = out
        inEp = inp
        claimedInterface = iface
    }

    override fun write(data: ByteArray) {
        val conn = connection ?: throw PrinterIoException("not connected")
        val ep = outEp ?: throw PrinterIoException("not connected")
        var offset = 0
        while (offset < data.size) {
            val n = minOf(PrinterSpec.USB_CHUNK, data.size - offset)
            val chunk = if (offset == 0 && n == data.size) data else data.copyOfRange(offset, offset + n)
            val sent = conn.bulkTransfer(ep, chunk, chunk.size, timeoutMs)
            if (sent < 0) throw PrinterIoException("USB bulkTransfer write failed ($sent)")
            offset += if (sent == 0) n else sent
        }
    }

    override fun read(timeoutMs: Int): ByteArray {
        val conn = connection ?: return ByteArray(0)
        val ep = inEp ?: return ByteArray(0)
        val buf = ByteArray(64)
        val n = conn.bulkTransfer(ep, buf, buf.size, timeoutMs)
        return if (n > 0) buf.copyOf(n) else ByteArray(0)
    }

    override fun close() {
        try {
            claimedInterface?.let { connection?.releaseInterface(it) }
        } catch (_: Exception) {
        }
        try {
            connection?.close()
        } catch (_: Exception) {
        }
        connection = null
        outEp = null
        inEp = null
        claimedInterface = null
    }

    companion object {
        const val ACTION_USB_PERMISSION = "top.suhasdissa.printerapp.USB_PERMISSION"

        fun findPrinterInterface(device: UsbDevice): UsbInterface? {
            val indices = (0 until device.interfaceCount).sortedBy { if (it == 0) 0 else 1 }
            for (i in indices) {
                val iface = device.getInterface(i)
                var hasOut = false
                var hasBulk = false
                for (e in 0 until iface.endpointCount) {
                    val ep = iface.getEndpoint(e)
                    if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                        hasBulk = true
                        if (ep.direction == UsbConstants.USB_DIR_OUT) hasOut = true
                    }
                }
                if (hasBulk && hasOut) return iface
            }
            return null
        }

        fun isLikelyPrinter(device: UsbDevice): Boolean {
            for (i in 0 until device.interfaceCount) {
                val iface = device.getInterface(i)
                if (iface.interfaceClass == PrinterSpec.USB_PRINTER_CLASS) return true
            }
            return findPrinterInterface(device) != null
        }

        fun listPrinters(context: Context): List<UsbDevice> {
            val mgr = context.getSystemService(Context.USB_SERVICE) as UsbManager
            return mgr.deviceList.values.filter { isLikelyPrinter(it) }
        }
    }
}
