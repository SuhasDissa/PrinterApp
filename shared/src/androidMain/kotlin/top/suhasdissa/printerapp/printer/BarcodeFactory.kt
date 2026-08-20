package top.suhasdissa.printerapp.printer

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import top.suhasdissa.printerapp.printer.BarcodeKind as Kind

internal object BarcodeFactory {

    fun encode(kind: Kind, data: String, width: Int, height: Int): Bitmap? {
        if (data.isBlank()) return null
        val format = when (kind) {
            Kind.CODE128 -> BarcodeFormat.CODE_128
            Kind.CODE39 -> BarcodeFormat.CODE_39
            Kind.EAN13 -> BarcodeFormat.EAN_13
            Kind.QR -> BarcodeFormat.QR_CODE
        }
        val hints = hashMapOf<EncodeHintType, Any>(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        if (kind == Kind.QR) hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.M
        val w = width.coerceAtLeast(8)
        val h = height.coerceAtLeast(8)
        val matrix = try {
            MultiFormatWriter().encode(data, format, w, h, hints)
        } catch (_: Exception) {
            return null
        }
        val bw = matrix.width
        val bh = matrix.height
        val pixels = IntArray(bw * bh)
        var i = 0
        for (y in 0 until bh) {
            for (x in 0 until bw) {
                pixels[i++] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, bw, 0, 0, bw, bh)
        return bmp
    }
}
