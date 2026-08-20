package top.suhasdissa.printerapp.printer

import android.graphics.Bitmap
import top.suhasdissa.printerapp.print.ScaleMode
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface

internal object ImageRaster {

    fun decode(bytes: ByteArray): Bitmap? =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    fun imageSize(bytes: ByteArray): Pair<Int, Int>? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        return opts.outWidth to opts.outHeight
    }

    fun transform(
        src: Bitmap,
        dstW: Int,
        dstH: Int,
        scale: ScaleMode,
        rotate: Int,
        mirror: Boolean
    ): Bitmap {
        var working = src
        var extra: Bitmap? = null
        if (rotate != 0 || mirror) {
            val matrix = Matrix()
            if (rotate != 0) matrix.postRotate(rotate.toFloat())
            if (mirror) {
                matrix.postScale(-1f, 1f, working.width / 2f, working.height / 2f)
            }
            extra = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
            working = extra
        }
        val out = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        if (scale == ScaleMode.FitXy) {
            canvas.drawBitmap(working, null, Rect(0, 0, dstW, dstH), paint)
        } else {
            val s = minOf(dstW.toFloat() / working.width, dstH.toFloat() / working.height)
            val w = working.width * s
            val h = working.height * s
            val x = (dstW - w) / 2f
            val y = (dstH - h) / 2f
            canvas.drawBitmap(working, null, RectF(x, y, x + w, y + h), paint)
        }
        if (extra != null && extra != src) extra.recycle()
        return out
    }

    fun toPacked(
        src: Bitmap,
        mode: HalftoneMode,
        threshold: Int = 128,
        dither: DitherKind = DitherKind.Jarvis
    ): PackedRaster {
        val width = ((src.width + 7) / 8) * 8
        val height = src.height.coerceAtLeast(1)
        val work = if (width == src.width && src.config == Bitmap.Config.ARGB_8888) {
            src
        } else {
            val padded = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(padded)
            c.drawColor(Color.WHITE)
            c.drawBitmap(src, 0f, 0f, null)
            padded
        }
        val pixels = IntArray(width * height)
        work.getPixels(pixels, 0, width, 0, 0, width, height)
        if (work != src) work.recycle()
        val luma = IntArray(width * height) { i -> luma(pixels[i]) }
        return MonoRaster.fromLuma(luma, width, height, mode, threshold, dither)
    }

    fun fromBitmap(src: Bitmap, maxDots: Int = PrinterSpec.MAX_DOTS): PackedRaster {
        val width = ((maxDots.coerceAtMost(src.width.coerceAtLeast(8)) + 7) / 8) * 8
        val height = (src.height * width / src.width).coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, width, height, true)
        try {
            return toPacked(scaled, HalftoneMode.Text, 128)
        } finally {
            if (scaled != src) scaled.recycle()
        }
    }

    fun fromText(
        text: String,
        textSizePx: Float = 28f,
        bold: Boolean = false,
        maxDots: Int = PrinterSpec.MAX_DOTS,
        align: Paint.Align = Paint.Align.LEFT
    ): PackedRaster {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = textSizePx
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = Paint.Align.LEFT
        }
        val fm = paint.fontMetrics
        val height = (fm.bottom - fm.top + 4).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(maxDots, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val y = -fm.top + 2
        val x = when (align) {
            Paint.Align.CENTER -> (maxDots - paint.measureText(text)) / 2f
            Paint.Align.RIGHT -> maxDots - paint.measureText(text) - 2f
            else -> 2f
        }
        canvas.drawText(text, x.coerceAtLeast(0f), y, paint)
        val packed = fromBitmap(bmp, maxDots)
        bmp.recycle()
        return packed
    }

    fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        val a = (argb ushr 24) and 0xFF
        if (a < 16) return 255
        return (r * 299 + g * 587 + b * 114) / 1000
    }
}
