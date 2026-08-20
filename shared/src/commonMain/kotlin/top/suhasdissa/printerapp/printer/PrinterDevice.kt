package top.suhasdissa.printerapp.printer

enum class DeviceKind { BLUETOOTH, USB }

data class PrinterDevice(
    val id: String,
    val name: String,
    val address: String,
    val kind: DeviceKind
)

enum class BarcodeKind { CODE128, CODE39, EAN13, QR }

enum class TextAlign { LEFT, CENTER, RIGHT }
