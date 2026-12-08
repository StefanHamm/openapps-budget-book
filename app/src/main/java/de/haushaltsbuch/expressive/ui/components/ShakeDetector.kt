package de.haushaltsbuch.expressive.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sqrt

/**
 * Pure accelerometer evaluator that detects intentional wrist shakes while filtering out
 * single jolts (like setting the phone down on a desk) and double-triggers.
 */
class ShakeEventEvaluator(
    private val shakeThresholdG: Float = 2.25f,
    private val requiredPeaks: Int = 2,
    private val peakWindowMs: Long = 550L,
    private val minPeakSpacingMs: Long = 75L,
    private val cooldownMs: Long = 1200L
) {
    private var peakCount = 0
    private var firstPeakMs = 0L
    private var lastPeakMs = 0L
    private var lastTriggerMs = 0L

    fun onAcceleration(x: Float, y: Float, z: Float, nowMs: Long): Boolean {
        if (lastTriggerMs != 0L && nowMs - lastTriggerMs < cooldownMs) {
            return false
        }

        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce < shakeThresholdG) {
            if (peakCount > 0 && nowMs - firstPeakMs > peakWindowMs) {
                resetPeaks()
            }
            return false
        }

        if (lastPeakMs != 0L && nowMs - lastPeakMs < minPeakSpacingMs) {
            return false
        }

        if (peakCount == 0 || nowMs - firstPeakMs > peakWindowMs) {
            firstPeakMs = nowMs
            peakCount = 1
        } else {
            peakCount++
        }
        lastPeakMs = nowMs

        if (peakCount >= requiredPeaks) {
            lastTriggerMs = nowMs
            resetPeaks()
            return true
        }
        return false
    }

    private fun resetPeaks() {
        peakCount = 0
        firstPeakMs = 0L
        lastPeakMs = 0L
    }
}

/**
 * Listens for device shakes while the screen is resumed and [enabled] is true.
 * Automatically unregisters in ON_PAUSE so there is zero background battery impact.
 */
@Composable
fun ShakeToToggleEffect(
    enabled: Boolean,
    onShake: () -> Unit
) {
    if (!enabled) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val currentOnShake by rememberUpdatedState(onShake)
    val evaluator = remember { ShakeEventEvaluator() }

    DisposableEffect(context, lifecycleOwner, enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose { }
        }

        var isRegistered = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val triggered = evaluator.onAcceleration(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    nowMs = System.currentTimeMillis()
                )
                if (triggered) {
                    val hapticFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                    view.performHapticFeedback(hapticFlag)
                    currentOnShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (!isRegistered) {
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                isRegistered = true
            }
        }

        fun unregister() {
            if (isRegistered) {
                sensorManager.unregisterListener(listener)
                isRegistered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}
