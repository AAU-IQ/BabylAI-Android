/*
 * MainActivity.kt
 * BabylAI Android Example App
 *
 * Created by Ahmed Raad on 08/08/2025.
 */

package iq.aau.babylai.android.BabylAI

import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import iq.aau.babylai.android.BabylAI.debug.DebugOverlay
import iq.aau.babylai.android.BabylAI.debug.ShakeDetector
import iq.aau.babylai.android.BabylAI.ui.theme.BabylAITheme

/**
 * Main activity for BabylAI Example App
 */
class MainActivity : ComponentActivity() {

    private val showDebugLogs = mutableStateOf(false)
    private val shakeDetector = ShakeDetector(onShake = { showDebugLogs.value = true })
    private val sensorManager by lazy { getSystemService(SensorManager::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val logStore = (application as ExampleApplication).logStore
        setContent {
            BabylAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DebugOverlay(
                        store = logStore,
                        showLogs = showDebugLogs.value,
                        onShowLogs = { showDebugLogs.value = true },
                        onDismissLogs = { showDebugLogs.value = false }
                    ) {
                        BabylAIExampleView()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        shakeDetector.start(sensorManager)
    }

    override fun onPause() {
        shakeDetector.stop(sensorManager)
        super.onPause()
    }
}
