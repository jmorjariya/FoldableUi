package com.example.foldableui.ui.fold

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

private const val FLAT_ANGLE = 170f
private const val FOLDED_ANGLE = 95f

/** Between these the cover display of a device that is being closed takes over, and that one does not bend. */
private const val COVER_ANGLE = 40f
private const val CLOSED_ANGLE = 10f

/** How much of the paper on it a device open to [degrees] has folded: none when flat, all near a right angle. */
fun foldForHinge(degrees: Float): Float =
    ((FLAT_ANGLE - degrees) / (FLAT_ANGLE - FOLDED_ANGLE)).coerceIn(0f, 1f)

/** How far a sheet is open that opens and closes along with the device. On the cover of a closed one it lies flat again. */
fun openForHinge(degrees: Float): Float {
    val onCover = (COVER_ANGLE - degrees) / (COVER_ANGLE - CLOSED_ANGLE)
    return maxOf(1f - foldForHinge(degrees), onCover).coerceAtMost(1f)
}

/** How far the device is open in degrees, 180 when flat, or null where there is no hinge to measure. */
@Composable
fun rememberHingeAngle(): State<Float?> {
    val context = LocalContext.current
    val angle = remember { mutableStateOf<Float?>(null) }
    LifecycleResumeEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.hingeSensor()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                angle.value = event.values.firstOrNull()
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )
        onPauseOrDispose { manager?.unregisterListener(listener) }
    }
    return angle
}

private fun SensorManager.hingeSensor(): Sensor? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) getDefaultSensor(Sensor.TYPE_HINGE_ANGLE) else null
