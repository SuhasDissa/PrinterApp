package top.suhasdissa.printerapp.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.os.Build
import kotlinx.coroutines.delay
import top.suhasdissa.printerapp.AppContext

actual class PrinterController actual constructor() {

    private var transport: PrinterTransport? = null
    private var connectedDevice: PrinterDevice? = null
    private var lastPaper: PrinterStatus? = null
    private var scanReceiver: BroadcastReceiver? = null
    private val discovered = LinkedHashMap<String, PrinterDevice>()

    actual val isConnected: Boolean
        get() = transport?.isConnected == true

    actual val connectedLabel: String?
        get() = connectedDevice?.let { "${it.name}  ${it.address}" }

    actual val paperStatus: PrinterStatus?
        get() = lastPaper

    @SuppressLint("MissingPermission")
    actual fun listBluetooth(): List<PrinterDevice> {
        val adapter = adapter() ?: return emptyList()
        val bonded = adapter.bondedDevices.orEmpty().map { it.toPrinterDevice() }
        val extra = discovered.values.filter { d -> bonded.none { it.id == d.id } }
        return bonded + extra
    }

    actual fun listUsb(): List<PrinterDevice> {
        val ctx = AppContext.get()
        return UsbPrinterTransport.listPrinters(ctx).map { usb ->
            val name = usb.productName?.takeIf { it.isNotBlank() }
                ?: "USB ${usb.vendorId.toString(16)}:${usb.productId.toString(16)}"
            PrinterDevice(
                id = usb.deviceName,
                name = name,
                address = usb.deviceName,
                kind = DeviceKind.USB
            )
        }
    }

    actual suspend fun connect(device: PrinterDevice) {
        disconnect()
        val t = when (device.kind) {
            DeviceKind.BLUETOOTH -> {
                val adapter = adapter() ?: throw PrinterException("Bluetooth not available")
                @SuppressLint("MissingPermission")
                val bt = adapter.getRemoteDevice(device.address)
                BluetoothSppTransport(bt)
            }
            DeviceKind.USB -> {
                val ctx = AppContext.get()
                val usb = UsbPrinterTransport.listPrinters(ctx).find { it.deviceName == device.id }
                    ?: throw PrinterException("USB printer gone")
                val usbT = UsbPrinterTransport(ctx, usb)
                if (!usbT.hasPermission()) {
                    val granted = usbT.requestPermission()
                    if (!granted) throw PrinterException("USB permission denied")
                }
                usbT
            }
        }
        t.connect()
        delay(80)
        transport = t
        connectedDevice = device
        t.write(EscPos().init().toByteArray())
        lastPaper = runCatching { queryPaper() }.getOrNull()
    }

    actual fun disconnect() {
        stopScan()
        try {
            transport?.close()
        } catch (_: Exception) {
        }
        transport = null
        connectedDevice = null
        lastPaper = null
    }

    @SuppressLint("MissingPermission")
    actual fun startScan(onUpdate: (List<PrinterDevice>) -> Unit) {
        stopScan()
        val ctx = AppContext.get()
        val adapter = adapter() ?: return
        discovered.clear()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        if (device != null) {
                            val mapped = device.toPrinterDevice()
                            discovered[mapped.id] = mapped
                            onUpdate(listBluetooth())
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        onUpdate(listBluetooth())
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, filter)
        }
        scanReceiver = receiver
        onUpdate(listBluetooth())
        adapter.cancelDiscovery()
        adapter.startDiscovery()
    }

    @SuppressLint("MissingPermission")
    actual fun stopScan() {
        val ctx = AppContext.get()
        scanReceiver?.let {
            try {
                ctx.unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        scanReceiver = null
        try {
            adapter()?.cancelDiscovery()
        } catch (_: Exception) {
        }
    }

    actual suspend fun printText(
        text: String,
        align: TextAlign,
        bold: Boolean,
        doubleSize: Boolean
    ) {
        val t = requireTransport()
        if (needsRaster(text)) {
            t.write(EscPos().init().toByteArray())
            val paintAlign = when (align) {
                TextAlign.LEFT -> Paint.Align.LEFT
                TextAlign.CENTER -> Paint.Align.CENTER
                TextAlign.RIGHT -> Paint.Align.RIGHT
            }
            val sizePx = if (doubleSize) 40f else 26f
            text.split('\n').forEach { line ->
                val r = ImageRaster.fromText(line.ifEmpty { " " }, sizePx, bold, PrinterSpec.MAX_DOTS, paintAlign)
                t.write(EscPos().raster(r.data, r.widthDots, r.height).toByteArray())
            }
            t.write(EscPos().feed(3).toByteArray())
        } else {
            val w = if (doubleSize) 2 else 1
            val job = EscPos()
                .init()
                .align(align)
                .size(w, w)
                .printMode(bold = bold, doubleHeight = doubleSize, doubleWidth = doubleSize)
            text.split('\n').forEach { job.textLn(it) }
            job.size(1, 1).printMode().feed(3)
            t.write(job.toByteArray())
        }
    }

    actual suspend fun printQr(data: String, moduleSize: Int) {
        val t = requireTransport()
        t.write(
            EscPos()
                .init()
                .align(TextAlign.CENTER)
                .qr(data, moduleSize = moduleSize)
                .feed(3)
                .toByteArray()
        )
    }

    actual suspend fun printBarcode(type: BarcodeKind, data: String, height: Int) {
        val t = requireTransport()
        if (type == BarcodeKind.QR) {
            printQr(data)
            return
        }
        val bt = when (type) {
            BarcodeKind.CODE128 -> EscPos.BarcodeType.CODE128
            BarcodeKind.CODE39 -> EscPos.BarcodeType.CODE39
            BarcodeKind.EAN13 -> EscPos.BarcodeType.EAN13
            BarcodeKind.QR -> EscPos.BarcodeType.CODE128
        }
        t.write(
            EscPos()
                .init()
                .align(TextAlign.CENTER)
                .barcode(bt, data, height = height)
                .feed(3)
                .toByteArray()
        )
    }

    actual suspend fun printImage(bytes: ByteArray) {
        val t = requireTransport()
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw PrinterException("Could not decode image")
        try {
            val r = ImageRaster.fromBitmap(bmp, PrinterSpec.MAX_DOTS)
            t.write(
                EscPos()
                    .init()
                    .align(TextAlign.CENTER)
                    .raster(r.data, r.widthDots, r.height)
                    .feed(3)
                    .toByteArray()
            )
        } finally {
            bmp.recycle()
        }
    }

    actual suspend fun printRasterEsc(bytes: ByteArray, widthDots: Int, height: Int, copies: Int) {
        val t = requireTransport()
        val job = EscPos()
            .init()
            .align(TextAlign.CENTER)
            .raster(bytes, widthDots, height, mode = 0x30)
            .gsFf()
            .toByteArray()
        repeat(copies.coerceAtLeast(1)) { t.write(job) }
    }

    actual suspend fun printRasterTspl(widthMm: Int, heightMm: Int, raster: PackedRaster, copies: Int) {
        val t = requireTransport()
        val job = Tspl.bitmapJob(widthMm, heightMm, raster)
        repeat(copies.coerceAtLeast(1)) { t.write(job) }
    }

    actual suspend fun feed(lines: Int) {
        requireTransport().write(EscPos().feed(lines).toByteArray())
    }

    actual suspend fun testPage() {
        val t = requireTransport()
        val job = EscPos()
            .init()
            .align(TextAlign.CENTER)
            .size(2, 2)
            .printMode(bold = true)
            .textLn("PrinterApp")
            .size(1, 1)
            .printMode()
            .textLn("PT210L-GZP  58 mm")
            .feedDots(8)
            .align(TextAlign.LEFT)
            .textLn("Normal line")
            .printMode(bold = true)
            .textLn("Bold line")
            .printMode()
            .size(2, 1)
            .textLn("Wide")
            .size(1, 2)
            .textLn("Tall")
            .size(1, 1)
            .printMode()
            .align(TextAlign.CENTER)
            .barcode(EscPos.BarcodeType.CODE128, "PRINTERAPP", height = 72)
            .qr("PrinterApp PT210L")
            .feed(4)
        t.write(job.toByteArray())
    }

    actual suspend fun queryPaper(): PrinterStatus? {
        val t = transport ?: return null
        t.write(byteArrayOf(0x1D, 0x61, 0x00))
        val gsA = t.read(400)
        if (gsA.size >= 3) {
            lastPaper = PrinterStatus.fromGsA(gsA)
            return lastPaper
        }
        t.write(byteArrayOf(0x10, 0x04, 0x04))
        val resp = t.read(400)
        if (resp.isEmpty()) return null
        lastPaper = PrinterStatus.fromDleEot4(resp.last())
        return lastPaper
    }

    private fun requireTransport(): PrinterTransport {
        val t = transport
        if (t == null || !t.isConnected) throw PrinterNotConnectedException()
        return t
    }

    private fun adapter(): BluetoothAdapter? {
        val ctx = AppContext.get()
        val mgr = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return mgr?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.toPrinterDevice(): PrinterDevice {
        val n = try {
            name
        } catch (_: SecurityException) {
            null
        }
        return PrinterDevice(
            id = address,
            name = n?.takeIf { it.isNotBlank() } ?: "Bluetooth printer",
            address = address,
            kind = DeviceKind.BLUETOOTH
        )
    }

    private fun needsRaster(s: String): Boolean = s.any { it.code > 0xFF }
}
