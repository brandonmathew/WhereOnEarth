package com.makoallc.whereonearth

import android.app.Application
import com.makoallc.whereonearth.crash.CrashHandler

/**
 * Application entry point.
 *
 * The crash handler is installed here, before anything else can fail, so a
 * crash anywhere in the app leaves a report the player can review and send
 * on the next launch (see [CrashHandler]).
 */
class WhereOnEarthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
    }
}
