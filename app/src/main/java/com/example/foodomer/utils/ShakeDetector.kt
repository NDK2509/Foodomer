package com.example.foodomer.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.sqrt

object ShakeDetectorConfig {
    const val ACCELERATION_THRESHOLD_MS2 = 12.5f
    const val COOLDOWN_MS = 1500L

    fun netLinearAcceleration(x: Float, y: Float, z: Float): Float {
        val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        return abs(magnitude - SensorManager.GRAVITY_EARTH)
    }
}

@Composable
fun ShakeDetectorEffect(
    enabled: Boolean,
    onShake: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnShake by rememberUpdatedState(onShake)

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val accelerometer = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    DisposableEffect(enabled, lifecycleOwner, sensorManager, accelerometer) {
        if (!enabled || sensorManager == null || accelerometer == null) {
            onDispose {}
        } else {
            var lastTriggerMs = 0L
            var isRegistered = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val values = event?.values ?: return
                    if (values.size < 3) return
                    val netAccel = ShakeDetectorConfig.netLinearAcceleration(
                        values[0],
                        values[1],
                        values[2]
                    )
                    if (netAccel > ShakeDetectorConfig.ACCELERATION_THRESHOLD_MS2) {
                        val now = System.currentTimeMillis()
                        if (now - lastTriggerMs >= ShakeDetectorConfig.COOLDOWN_MS) {
                            lastTriggerMs = now
                            latestOnShake()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun register() {
                if (!isRegistered) {
                    isRegistered = sensorManager.registerListener(
                        listener,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_UI
                    )
                }
            }

            fun unregister() {
                if (isRegistered) {
                    sensorManager.unregisterListener(listener)
                    isRegistered = false
                }
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> unregister()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                register()
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                unregister()
            }
        }
    }
}
