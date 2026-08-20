package top.suhasdissa.printerapp.printer

expect class PrinterController() {
    fun listBluetooth(): List<PrinterDevice>
    fun listUsb(): List<PrinterDevice>
    suspend fun connect(device: PrinterDevice)
    fun disconnect()
    val isConnected: Boolean
    val connectedLabel: String?
    val paperStatus: PrinterStatus?
    fun startScan(onUpdate: (List<PrinterDevice>) -> Unit)
    fun stopScan()
    suspend fun printText(
        text: String,
        align: TextAlign = TextAlign.LEFT,
        bold: Boolean = false,
        doubleSize: Boolean = false
    )
    suspend fun printQr(data: String, moduleSize: Int = 5)
    suspend fun printBarcode(
        type: BarcodeKind,
        data: String,
        height: Int = 80
    )
    suspend fun printImage(bytes: ByteArray)
    suspend fun printRasterEsc(bytes: ByteArray, widthDots: Int, height: Int, copies: Int = 1)
    suspend fun printRasterTspl(widthMm: Int, heightMm: Int, raster: PackedRaster, copies: Int = 1)
    suspend fun feed(lines: Int)
    suspend fun testPage()
    suspend fun queryPaper(): PrinterStatus?
}
