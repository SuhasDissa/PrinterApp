package top.suhasdissa.printerapp.print

import top.suhasdissa.printerapp.printer.BarcodeKind
import top.suhasdissa.printerapp.printer.TextAlign

enum class ScaleMode { FitXy, CenterInside }

enum class ReceiptFontSize { Small, Medium, Large }

enum class LabelKind { Text, Barcode, Qr, Image, Line }

sealed class ReceiptBlock {
    abstract val id: String

    data class Text(
        override val id: String,
        val content: String,
        val size: ReceiptFontSize = ReceiptFontSize.Medium,
        val bold: Boolean = false,
        val align: TextAlign = TextAlign.LEFT
    ) : ReceiptBlock()

    data class Barcode(
        override val id: String,
        val data: String,
        val kind: BarcodeKind = BarcodeKind.CODE128,
        val heightDots: Int = 72
    ) : ReceiptBlock()

    data class Qr(
        override val id: String,
        val data: String
    ) : ReceiptBlock()

    data class Image(
        override val id: String,
        val bytes: ByteArray
    ) : ReceiptBlock() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Image) return false
            return id == other.id && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = 31 * id.hashCode() + bytes.contentHashCode()
    }

    data class Line(override val id: String) : ReceiptBlock()
}

data class LabelElement(
    val id: String,
    val kind: LabelKind,
    val xMm: Float,
    val yMm: Float,
    val wMm: Float,
    val hMm: Float,
    val rotation: Int = 0,
    val text: String = "",
    val fontSize: Int = 24,
    val bold: Boolean = false,
    val barcodeKind: BarcodeKind = BarcodeKind.CODE128,
    val payload: String = "",
    val image: ByteArray? = null
) {
    fun moved(dxMm: Float, dyMm: Float, maxW: Float, maxH: Float): LabelElement {
        val nx = (xMm + dxMm).coerceIn(0f, (maxW - wMm).coerceAtLeast(0f))
        val ny = (yMm + dyMm).coerceIn(0f, (maxH - hMm).coerceAtLeast(0f))
        return copy(xMm = nx, yMm = ny)
    }

    fun resized(dwMm: Float, dhMm: Float, maxW: Float, maxH: Float): LabelElement {
        val nw = (wMm + dwMm).coerceIn(2f, (maxW - xMm).coerceAtLeast(2f))
        val nh = (hMm + dhMm).coerceIn(2f, (maxH - yMm).coerceAtLeast(2f))
        return copy(wMm = nw, hMm = nh)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LabelElement) return false
        return id == other.id && kind == other.kind &&
            xMm == other.xMm && yMm == other.yMm && wMm == other.wMm && hMm == other.hMm &&
            rotation == other.rotation && text == other.text && fontSize == other.fontSize &&
            bold == other.bold && barcodeKind == other.barcodeKind && payload == other.payload &&
            image.contentEquals(other.image)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + kind.hashCode()
        result = 31 * result + xMm.hashCode()
        result = 31 * result + yMm.hashCode()
        result = 31 * result + wMm.hashCode()
        result = 31 * result + hMm.hashCode()
        result = 31 * result + rotation
        result = 31 * result + text.hashCode()
        result = 31 * result + fontSize
        result = 31 * result + bold.hashCode()
        result = 31 * result + barcodeKind.hashCode()
        result = 31 * result + payload.hashCode()
        result = 31 * result + (image?.contentHashCode() ?: 0)
        return result
    }
}
