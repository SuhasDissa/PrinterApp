package top.suhasdissa.printerapp.printer

open class PrinterException(message: String, cause: Throwable? = null) : Exception(message, cause)

class PrinterNotConnectedException : PrinterException("Printer is not connected")

class PrinterIoException(message: String, cause: Throwable? = null) : PrinterException(message, cause)
