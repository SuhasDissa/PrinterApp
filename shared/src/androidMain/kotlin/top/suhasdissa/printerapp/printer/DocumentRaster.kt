package top.suhasdissa.printerapp.printer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import top.suhasdissa.printerapp.print.LabelElement
import top.suhasdissa.printerapp.print.LabelKind
import top.suhasdissa.printerapp.print.ReceiptBlock
import top.suhasdissa.printerapp.print.ReceiptFontSize
import top.suhasdissa.printerapp.print.ScaleMode
import top.suhasdissa.printerapp.printer.TextAlign as Align

internal object DocumentRaster {

    fun receipt(blocks: List<ReceiptBlock>, widthDots: Int): PackedRaster {
        val w = ((widthDots + 7) / 8) * 8
        if (blocks.isEmpty()) {
            val blank = Bitmap.createBitmap(w, 48, Bitmap.Config.ARGB_8888)
            Canvas(blank).drawColor(Color.WHITE)
            val packed = ImageRaster.toPacked(blank, HalftoneMode.Text, 128)
            blank.recycle()
            return packed
        }
        val parts = ArrayList<Bitmap>(blocks.size)
        try {
            for (block in blocks) {
                parts += renderReceiptBlock(block, w)
            }
            val totalH = parts.sumOf { it.height }.coerceAtLeast(1)
            val out = Bitmap.createBitmap(w, totalH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            var y = 0
            for (part in parts) {
                canvas.drawBitmap(part, 0f, y.toFloat(), null)
                y += part.height
            }
            val packed = ImageRaster.toPacked(out, HalftoneMode.Text, 128)
            out.recycle()
            return packed
        } finally {
            parts.forEach { it.recycle() }
        }
    }

    fun label(widthMm: Int, heightMm: Int, elements: List<LabelElement>): PackedRaster {
        val w = PrinterSpec.mmToDots(widthMm)
        val h = (heightMm.coerceAtLeast(1) * PrinterSpec.DOTS_PER_MM).coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (el in elements) {
            val left = el.xMm * PrinterSpec.DOTS_PER_MM
            val top = el.yMm * PrinterSpec.DOTS_PER_MM
            val ew = el.wMm * PrinterSpec.DOTS_PER_MM
            val eh = el.hMm * PrinterSpec.DOTS_PER_MM
            canvas.save()
            canvas.rotate(el.rotation.toFloat(), left + ew / 2f, top + eh / 2f)
            when (el.kind) {
                LabelKind.Text -> drawTextBox(
                    canvas,
                    el.text.ifBlank { " " },
                    left, top, ew, eh,
                    el.fontSize.toFloat(),
                    el.bold,
                    Align.LEFT
                )
                LabelKind.Barcode -> {
                    val bmp = BarcodeFactory.encode(
                        el.barcodeKind,
                        el.payload,
                        ew.toInt().coerceAtLeast(8),
                        eh.toInt().coerceAtLeast(8)
                    )
                    if (bmp != null) {
                        canvas.drawBitmap(bmp, null, RectF(left, top, left + ew, top + eh), paint)
                        bmp.recycle()
                    }
                }
                LabelKind.Qr -> {
                    val side = minOf(ew, eh).toInt().coerceAtLeast(8)
                    val bmp = BarcodeFactory.encode(BarcodeKind.QR, el.payload, side, side)
                    if (bmp != null) {
                        val x = left + (ew - side) / 2f
                        val y = top + (eh - side) / 2f
                        canvas.drawBitmap(bmp, null, RectF(x, y, x + side, y + side), paint)
                        bmp.recycle()
                    }
                }
                LabelKind.Image -> {
                    val bytes = el.image
                    if (bytes != null) {
                        val src = ImageRaster.decode(bytes)
                        if (src != null) {
                            val fitted = ImageRaster.transform(
                                src,
                                ew.toInt().coerceAtLeast(8),
                                eh.toInt().coerceAtLeast(8),
                                ScaleMode.CenterInside,
                                0,
                                false
                            )
                            val packed = ImageRaster.toPacked(fitted, HalftoneMode.Image, 128, DitherKind.Jarvis)
                            val mono = unpackToBitmap(packed)
                            canvas.drawBitmap(mono, left, top, paint)
                            mono.recycle()
                            if (fitted != src) fitted.recycle()
                            src.recycle()
                        }
                    }
                }
                LabelKind.Line -> {
                    paint.color = Color.BLACK
                    paint.style = Paint.Style.FILL
                    val thickness = eh.coerceAtLeast(1f)
                    val mid = top + eh / 2f
                    canvas.drawRect(left, mid - thickness / 2f, left + ew, mid + thickness / 2f, paint)
                }
            }
            canvas.restore()
        }
        val packed = ImageRaster.toPacked(out, HalftoneMode.Text, 128)
        out.recycle()
        return packed
    }

    private fun renderReceiptBlock(block: ReceiptBlock, width: Int): Bitmap {
        return when (block) {
            is ReceiptBlock.Text -> {
                val size = when (block.size) {
                    ReceiptFontSize.Small -> 22f
                    ReceiptFontSize.Medium -> 32f
                    ReceiptFontSize.Large -> 44f
                }
                textLayoutBitmap(
                    block.content.ifBlank { " " },
                    width,
                    size,
                    block.bold,
                    block.align
                )
            }
            is ReceiptBlock.Barcode -> {
                val h = block.heightDots.coerceIn(32, 240)
                val bmp = BarcodeFactory.encode(block.kind, block.data, width - 16, h)
                    ?: textLayoutBitmap(block.data.ifBlank { "?" }, width, 22f, false, Align.CENTER)
                val out = Bitmap.createBitmap(width, bmp.height + 16, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawColor(Color.WHITE)
                val x = (width - bmp.width) / 2f
                c.drawBitmap(bmp, x, 8f, null)
                if (bmp != out) bmp.recycle()
                out
            }
            is ReceiptBlock.Qr -> {
                val side = 192
                val bmp = BarcodeFactory.encode(BarcodeKind.QR, block.data, side, side)
                    ?: textLayoutBitmap(block.data.ifBlank { "?" }, width, 22f, false, Align.CENTER)
                val out = Bitmap.createBitmap(width, bmp.height + 16, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawColor(Color.WHITE)
                c.drawBitmap(bmp, (width - bmp.width) / 2f, 8f, null)
                bmp.recycle()
                out
            }
            is ReceiptBlock.Image -> {
                val src = ImageRaster.decode(block.bytes) ?: return textLayoutBitmap(" ", width, 22f, false, Align.LEFT)
                val h = (src.height.toFloat() / src.width * width).toInt().coerceAtLeast(8)
                val scaled = ImageRaster.transform(src, width, h, ScaleMode.FitXy, 0, false)
                src.recycle()
                val packed = ImageRaster.toPacked(scaled, HalftoneMode.Image, 128, DitherKind.Jarvis)
                if (scaled != src) scaled.recycle()
                unpackToBitmap(packed)
            }
            is ReceiptBlock.Line -> {
                val out = Bitmap.createBitmap(width, 16, Bitmap.Config.ARGB_8888)
                val c = Canvas(out)
                c.drawColor(Color.WHITE)
                val p = Paint().apply { color = Color.BLACK; strokeWidth = 2f }
                c.drawLine(4f, 8f, width - 4f, 8f, p)
                out
            }
        }
    }

    private fun textLayoutBitmap(
        text: String,
        width: Int,
        textSize: Float,
        bold: Boolean,
        align: Align
    ): Bitmap {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.textSize = textSize
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val alignment = when (align) {
            Align.LEFT -> Layout.Alignment.ALIGN_NORMAL
            Align.CENTER -> Layout.Alignment.ALIGN_CENTER
            Align.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, (width - 8).coerceAtLeast(8))
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
        val h = (layout.height + 8).coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.translate(4f, 4f)
        layout.draw(canvas)
        canvas.restore()
        return bmp
    }

    private fun drawTextBox(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        textSize: Float,
        bold: Boolean,
        align: Align
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.textSize = textSize.coerceAtLeast(8f)
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val alignment = when (align) {
            Align.LEFT -> Layout.Alignment.ALIGN_NORMAL
            Align.CENTER -> Layout.Alignment.ALIGN_CENTER
            Align.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        val boxW = width.toInt().coerceAtLeast(8)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, boxW)
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.clipRect(left, top, left + width, top + height)
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    fun unpackToBitmap(raster: PackedRaster): Bitmap {
        val w = raster.widthDots
        val h = raster.height
        val pixels = IntArray(w * h)
        val packed = raster.data
        val wb = w / 8
        for (y in 0 until h) {
            for (bx in 0 until wb) {
                val byte = packed[y * wb + bx].toInt() and 0xFF
                for (bit in 0 until 8) {
                    val on = (byte and (0x80 shr bit)) != 0
                    pixels[y * w + bx * 8 + bit] = if (on) Color.BLACK else Color.WHITE
                }
            }
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }
}
