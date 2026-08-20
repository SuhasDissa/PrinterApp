package top.suhasdissa.printerapp.print

import androidx.compose.ui.graphics.ImageBitmap
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.PackedRaster

actual object PrintMedia {
    actual fun imageSize(bytes: ByteArray): Pair<Int, Int>? = null

    actual fun rasterPhoto(
        imageBytes: ByteArray,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        mirror: Boolean,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind,
        maxDots: Int
    ): PackedRaster? = null

    actual fun pdfPageCount(bytes: ByteArray): Int = 0
    actual fun pdfPageSize(bytes: ByteArray, pageIndex: Int): Pair<Int, Int>? = null
    actual fun pdfThumbnail(bytes: ByteArray, pageIndex: Int, maxWidth: Int): ByteArray? = null

    actual fun rasterPdfPage(
        pdfBytes: ByteArray,
        pageIndex: Int,
        widthMm: Int,
        heightMm: Int,
        scale: ScaleMode,
        rotate: Int,
        halftone: HalftoneMode,
        threshold: Int,
        dither: DitherKind,
        maxDots: Int
    ): PackedRaster? = null

    actual fun rasterReceipt(blocks: List<ReceiptBlock>, widthDots: Int): PackedRaster? = null
    actual fun rasterLabel(widthMm: Int, heightMm: Int, elements: List<LabelElement>): PackedRaster? = null
    actual fun packedPreview(raster: PackedRaster): ImageBitmap? = null
    actual fun barcodeImage(kind: BarcodeKind, data: String, widthPx: Int, heightPx: Int): ImageBitmap? = null
    actual fun qrImage(data: String, sizePx: Int): ImageBitmap? = null
}
