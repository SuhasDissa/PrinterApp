package top.suhasdissa.printerapp.printer

private const val IOS_UNAVAILABLE =
    "Printing is available on Android (this unit is Classic Bluetooth SPP / USB). iOS cannot open the PT210 RFCOMM socket without MFi."

actual class PrinterController actual constructor() {

    actual val isConnected: Boolean get() = false
    actual val connectedLabel: String? get() = null
    actual val paperStatus: PrinterStatus? get() = null

    actual fun listBluetooth(): List<PrinterDevice> = emptyList()
    actual fun listUsb(): List<PrinterDevice> = emptyList()

    actual suspend fun connect(device: PrinterDevice) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual fun disconnect() {}

    actual fun startScan(onUpdate: (List<PrinterDevice>) -> Unit) {
        onUpdate(emptyList())
    }

    actual fun stopScan() {}

    actual suspend fun printText(
        text: String,
        align: TextAlign,
        bold: Boolean,
        doubleSize: Boolean
    ) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun printQr(data: String, moduleSize: Int) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun printBarcode(type: BarcodeKind, data: String, height: Int) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun printImage(bytes: ByteArray) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun printRasterEsc(bytes: ByteArray, widthDots: Int, height: Int, copies: Int) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun printRasterTspl(widthMm: Int, heightMm: Int, raster: PackedRaster, copies: Int) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun feed(lines: Int) {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun testPage() {
        throw PrinterException(IOS_UNAVAILABLE)
    }

    actual suspend fun queryPaper(): PrinterStatus? = null
}
