package top.suhasdissa.printerapp.print

import androidx.compose.ui.graphics.ImageBitmap
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.PrinterSpec

expect object PrintMedia {
    fun imageSize(bytes: ByteArray): Pair<Int, Int>?

    fun rasterPhoto(
        imageBytes: ByteArray,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        mirror: Boolean,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind = DitherKind.Jarvis,
        maxDots: Int = PrinterSpec.MAX_DOTS
    ): PackedRaster?

    fun pdfPageCount(bytes: ByteArray): Int
    fun pdfPageSize(bytes: ByteArray, pageIndex: Int): Pair<Int, Int>?
    fun pdfThumbnail(bytes: ByteArray, pageIndex: Int, maxWidth: Int): ByteArray?

    fun rasterPdfPage(
        pdfBytes: ByteArray,
        pageIndex: Int,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind = DitherKind.Jarvis,
        maxDots: Int = PrinterSpec.MAX_DOTS
    ): PackedRaster?

    fun rasterReceipt(blocks: List<ReceiptBlock>, widthDots: Int = PrinterSpec.MAX_DOTS): PackedRaster?

    fun rasterLabel(widthMm: Int, heightMm: Int, elements: List<LabelElement>): PackedRaster?

    fun packedPreview(raster: PackedRaster): ImageBitmap?

    fun barcodeImage(kind: BarcodeKind, data: String, widthPx: Int, heightPx: Int): ImageBitmap?

    fun qrImage(data: String, sizePx: Int): ImageBitmap?
}
