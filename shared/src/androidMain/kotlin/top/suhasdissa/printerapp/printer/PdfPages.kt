package top.suhasdissa.printerapp.printer

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import top.suhasdissa.printerapp.AppContext
import java.io.ByteArrayOutputStream
import java.io.File

internal object PdfPages {

    fun pageCount(bytes: ByteArray): Int = withRenderer(bytes) { it.pageCount }

    fun pageSize(bytes: ByteArray, pageIndex: Int): Pair<Int, Int>? = withRenderer(bytes) { renderer ->
        if (pageIndex !in 0 until renderer.pageCount) return@withRenderer null
        renderer.openPage(pageIndex).use { page -> page.width to page.height }
    }

    fun renderPage(bytes: ByteArray, pageIndex: Int, targetWidth: Int): Bitmap? = withRenderer(bytes) { renderer ->
        if (pageIndex !in 0 until renderer.pageCount) return@withRenderer null
        renderer.openPage(pageIndex).use { page ->
            val w = targetWidth.coerceAtLeast(8)
            val h = ((page.height.toFloat() / page.width) * w).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
            bmp
        }
    }

    fun thumbnailPng(bytes: ByteArray, pageIndex: Int, maxWidth: Int): ByteArray? {
        val bmp = renderPage(bytes, pageIndex, maxWidth) ?: return null
        return try {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        } finally {
            bmp.recycle()
        }
    }

    private fun <T> withRenderer(bytes: ByteArray, block: (PdfRenderer) -> T): T {
        val ctx = AppContext.get()
        val file = File.createTempFile("print", ".pdf", ctx.cacheDir)
        try {
            file.writeBytes(bytes)
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    return block(renderer)
                }
            }
        } finally {
            file.delete()
        }
    }
}
