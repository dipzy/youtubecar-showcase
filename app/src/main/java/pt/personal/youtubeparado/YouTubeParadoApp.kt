package pt.personal.youtubeparado

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import pt.personal.youtubeparado.support.CrashReporter

@HiltAndroidApp
class YouTubeParadoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.init()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            CrashReporter.record(throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }
}