package top.suhasdissa.printerapp.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.PrinterController
import top.suhasdissa.printerapp.printer.PrinterDevice
import top.suhasdissa.printerapp.printer.PrinterException
import top.suhasdissa.printerapp.printer.TextAlign
import top.suhasdissa.printerapp.print.LabelElement
import top.suhasdissa.printerapp.print.PrintMedia
import top.suhasdissa.printerapp.print.ReceiptBlock
import top.suhasdissa.printerapp.print.ScaleMode

class PrinterViewModel : ViewModel() {
    private val printer = PrinterController()

    var isConnected by mutableStateOf(false)
        private set
    var connectedLabel by mutableStateOf<String?>(null)
        private set
    var paperOut by mutableStateOf<Boolean?>(null)
        private set
    var isPrinting by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var bluetoothDevices by mutableStateOf<List<PrinterDevice>>(emptyList())
        private set
    var usbDevices by mutableStateOf<List<PrinterDevice>>(emptyList())
        private set
    var scanning by mutableStateOf(false)
        private set

    private fun sync() {
        isConnected = printer.isConnected
        connectedLabel = printer.connectedLabel
        paperOut = printer.paperStatus?.paperOut
    }

    fun clearError() {
        errorMessage = null
    }

    fun refreshDevices() {
        bluetoothDevices = printer.listBluetooth()
        usbDevices = printer.listUsb()
        sync()
    }

    fun startScan() {
        scanning = true
        printer.startScan { list ->
            bluetoothDevices = list
            sync()
        }
    }

    fun stopScan() {
        printer.stopScan()
        scanning = false
        refreshDevices()
    }

    fun connect(device: PrinterDevice) {
        runIo("Connect failed") {
            printer.connect(device)
        }
    }

    fun disconnect() {
        printer.disconnect()
        sync()
    }

    fun printText(text: String, align: TextAlign, bold: Boolean, doubleSize: Boolean) {
        runIo("Print failed") {
            printer.printText(text, align, bold, doubleSize)
        }
    }

    fun printBarcode(kind: BarcodeKind, data: String, height: Int) {
        runIo("Print failed") {
            if (kind == BarcodeKind.QR) printer.printQr(data)
            else printer.printBarcode(kind, data, height)
        }
    }

    fun printImage(bytes: ByteArray) {
        runIo("Print failed") {
            printer.printImage(bytes)
        }
    }

    fun printEsc(raster: PackedRaster, copies: Int = 1) {
        runIo("Print failed") {
            printer.printRasterEsc(raster.data, raster.widthDots, raster.height, copies)
        }
    }

    fun printTspl(widthMm: Int, heightMm: Int, raster: PackedRaster, copies: Int = 1) {
        runIo("Print failed") {
            printer.printRasterTspl(widthMm, heightMm, raster, copies)
        }
    }

    fun printPhotos(
        images: List<ByteArray>,
        startIndex: Int,
        endIndex: Int,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        mirror: Boolean,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind,
        copies: Int,
        labelMode: Boolean
    ) {
        runIo("Print failed") {
            if (images.isEmpty()) throw PrinterException("No images")
            val from = startIndex.coerceIn(0, images.lastIndex)
            val to = endIndex.coerceIn(from, images.lastIndex)
            for (i in from..to) {
                val r = PrintMedia.rasterPhoto(
                    images[i], widthMm, heightMm, scale, rotate, mirror, halftone, threshold, dither
                ) ?: throw PrinterException("Could not rasterize image ${i + 1}")
                if (labelMode) printer.printRasterTspl(widthMm, heightMm, r, copies)
                else printer.printRasterEsc(r.data, r.widthDots, r.height, copies)
            }
        }
    }

    fun printPdf(
        pdfBytes: ByteArray,
        startPage: Int,
        endPage: Int,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind,
        copies: Int
    ) {
        runIo("Print failed") {
            val count = PrintMedia.pdfPageCount(pdfBytes)
            if (count <= 0) throw PrinterException("Could not open PDF")
            val from = startPage.coerceIn(0, count - 1)
            val to = endPage.coerceIn(from, count - 1)
            for (i in from..to) {
                val r = PrintMedia.rasterPdfPage(
                    pdfBytes, i, widthMm, heightMm, scale, rotate, halftone, threshold, dither
                ) ?: throw PrinterException("Could not rasterize page ${i + 1}")
                printer.printRasterEsc(r.data, r.widthDots, r.height, copies)
            }
        }
    }

    fun printReceipt(blocks: List<ReceiptBlock>, copies: Int = 1) {
        runIo("Print failed") {
            val r = PrintMedia.rasterReceipt(blocks) ?: throw PrinterException("Could not rasterize receipt")
            printer.printRasterEsc(r.data, r.widthDots, r.height, copies)
        }
    }

    fun printLabel(widthMm: Int, heightMm: Int, elements: List<LabelElement>, copies: Int = 1) {
        runIo("Print failed") {
            val r = PrintMedia.rasterLabel(widthMm, heightMm, elements)
                ?: throw PrinterException("Could not rasterize label")
            printer.printRasterTspl(widthMm, heightMm, r, copies)
        }
    }

    fun testPage() {
        runIo("Print failed") {
            printer.testPage()
        }
    }

    private fun runIo(failLabel: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            isPrinting = true
            errorMessage = null
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                errorMessage = e.message ?: failLabel
            } finally {
                isPrinting = false
                refreshDevices()
            }
        }
    }

    override fun onCleared() {
        printer.stopScan()
        printer.disconnect()
        super.onCleared()
    }
}
