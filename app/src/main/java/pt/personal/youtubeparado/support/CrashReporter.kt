package pt.personal.youtubeparado.support

import android.util.Log
import pt.personal.youtubeparado.BuildConfig

object CrashReporter {
    private const val TAG = "YouTubeParado"

    fun init() {
        if (!BuildConfig.CRASHLYTICS_ENABLED) return
        runCatching {
            val clazz = Class.forName("com.google.firebase.crashlytics.FirebaseCrashlytics")
            val instance = clazz.getMethod("getInstance").invoke(null)
            clazz.getMethod("setCrashlyticsCollectionEnabled", Boolean::class.javaPrimitiveType).invoke(instance, true)
        }.onFailure { Log.w(TAG, "Crashlytics indisponível", it) }
    }

    fun record(throwable: Throwable) {
        Log.e(TAG, throwable.message, throwable)
        if (!BuildConfig.CRASHLYTICS_ENABLED) return
        runCatching {
            val clazz = Class.forName("com.google.firebase.crashlytics.FirebaseCrashlytics")
            val instance = clazz.getMethod("getInstance").invoke(null)
            clazz.getMethod("recordException", Throwable::class.java).invoke(instance, throwable)
        }
    }
}