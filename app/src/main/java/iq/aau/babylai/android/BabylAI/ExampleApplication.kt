/*
 * ExampleApplication.kt
 * BabylAI Android Example App
 *
 * Created by Ahmed Raad on 08/08/2025.
 */

package iq.aau.babylai.android.BabylAI

import android.app.Application
import iq.aau.babylai.android.BabylAI.debug.LogcatStore

/**
 * Application class for BabylAI Example App
 */
class ExampleApplication : Application() {

    val logStore = LogcatStore()

    override fun onCreate() {
        super.onCreate()
        logStore.start()
    }
}
