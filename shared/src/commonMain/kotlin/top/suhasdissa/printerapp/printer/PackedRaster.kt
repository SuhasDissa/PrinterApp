package top.suhasdissa.printerapp.printer

data class PackedRaster(
    val data: ByteArray,
    val widthDots: Int,
    val height: Int
) {
    val widthBytes: Int get() = widthDots / 8

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PackedRaster) return false
        return widthDots == other.widthDots && height == other.height && data.contentEquals(other.data)
    }

    override fun hashCode(): Int {
        var result = data.contentHashCode()
        result = 31 * result + widthDots
        result = 31 * result + height
        return result
    }
}
