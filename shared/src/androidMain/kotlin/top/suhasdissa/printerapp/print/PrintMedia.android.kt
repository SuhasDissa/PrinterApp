package top.suhasdissa.printerapp.print

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import top.suhasdissa.printerapp.printer.BarcodeFactory
import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.DitherKind
import top.suhasdissa.printerapp.printer.DocumentRaster
import top.suhasdissa.printerapp.printer.HalftoneMode
import top.suhasdissa.printerapp.printer.ImageRaster
import top.suhasdissa.printerapp.printer.PackedRaster
import top.suhasdissa.printerapp.printer.PdfPages
import top.suhasdissa.printerapp.printer.PrinterSpec

actual object PrintMedia {

    actual fun imageSize(bytes: ByteArray): Pair<Int, Int>? = ImageRaster.imageSize(bytes)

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
    ): PackedRaster? {
        val src = ImageRaster.decode(imageBytes) ?: return null
        try {
            val w = PrinterSpec.mmToDots(widthMm, maxDots)
            val h = (heightMm.coerceAtLeast(1) * PrinterSpec.DOTS_PER_MM).coerceAtLeast(1)
            val transformed = ImageRaster.transform(src, w, h, scale, rotate, mirror)
            try {
                return ImageRaster.toPacked(transformed, halftone, threshold, dither)
            } finally {
                if (transformed != src) transformed.recycle()
            }
        } finally {
            src.recycle()
        }
    }

    actual fun pdfPageCount(bytes: ByteArray): Int = runCatching { PdfPages.pageCount(bytes) }.getOrDefault(0)

    actual fun pdfPageSize(bytes: ByteArray, pageIndex: Int): Pair<Int, Int>? =
        runCatching { PdfPages.pageSize(bytes, pageIndex) }.getOrNull()

    actual fun pdfThumbnail(bytes: ByteArray, pageIndex: Int, maxWidth: Int): ByteArray? =
        runCatching { PdfPages.thumbnailPng(bytes, pageIndex, maxWidth) }.getOrNull()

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
    ): PackedRaster? {
        val wDots = PrinterSpec.mmToDots(widthMm, maxDots)
        val page = PdfPages.renderPage(pdfBytes, pageIndex, wDots.coerceAtLeast(320)) ?: return null
        try {
            val w = PrinterSpec.mmToDots(widthMm, maxDots)
            val h = (heightMm.coerceAtLeast(1) * PrinterSpec.DOTS_PER_MM).coerceAtLeast(1)
            val transformed = ImageRaster.transform(page, w, h, scale, rotate, false)
            try {
                return ImageRaster.toPacked(transformed, halftone, threshold, dither)
            } finally {
                if (transformed != page) transformed.recycle()
            }
        } finally {
            page.recycle()
        }
    }

    actual fun rasterReceipt(blocks: List<ReceiptBlock>, widthDots: Int): PackedRaster? =
        runCatching { DocumentRaster.receipt(blocks, widthDots) }.getOrNull()

    actual fun rasterLabel(widthMm: Int, heightMm: Int, elements: List<LabelElement>): PackedRaster? =
        runCatching { DocumentRaster.label(widthMm, heightMm, elements) }.getOrNull()

    actual fun packedPreview(raster: PackedRaster): ImageBitmap? {
        val bmp = DocumentRaster.unpackToBitmap(raster)
        return bmp.asImageBitmap()
    }

    actual fun barcodeImage(kind: BarcodeKind, data: String, widthPx: Int, heightPx: Int): ImageBitmap? {
        val bmp = BarcodeFactory.encode(kind, data, widthPx, heightPx) ?: return null
        return bmp.asImageBitmap()
    }

    actual fun qrImage(data: String, sizePx: Int): ImageBitmap? {
        val bmp = BarcodeFactory.encode(BarcodeKind.QR, data, sizePx, sizePx) ?: return null
        return bmp.asImageBitmap()
    }
}
