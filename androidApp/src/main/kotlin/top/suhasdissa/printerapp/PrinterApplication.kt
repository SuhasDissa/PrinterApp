package top.suhasdissa.printerapp

import android.app.Application

class PrinterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContext.init(this)
    }
}
