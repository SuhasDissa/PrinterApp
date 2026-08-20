package top.suhasdissa.printerapp

import android.annotation.SuppressLint
import android.content.Context

@SuppressLint("StaticFieldLeak")
object AppContext {
    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
    }

    fun get(): Context = app ?: error("AppContext not initialized. Call AppContext.init from Application or MainActivity.")
}
