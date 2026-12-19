package com.example.fitnesstracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitnesstracker.ui.theme.FitnessTrackerTheme
// Class 1
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextMotion
import kotlin.math.sqrt

@SuppressLint("SetTextI18n")
class MainActivity : ComponentActivity(), SensorEventListener {

    // compose state - read by fitnesstrackerscreen(), written from sensor callbacks
    private var motionText by mutableStateOf("Motion: Stationary")
    private var gyroText by mutableStateOf("Rotation (Pitch, Roll, Yaw): 0.00, 0.00, 0.00")
    private var directionText by mutableStateOf("Direction:")

    // Sensors
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null
    private var magnetometer: Sensor? = null

    // Sensor fusion - the compass needs the latest reading of both sensors
    private var accelValues = FloatArray(3)
    private var magnetValues = FloatArray(3)

    // baseline - cancels gravity
    private var baselineX = 0f
    private var baselineY = 0f
    private var baselineZ = 9.8f

    companion object {
        // Motion threshold in m/s^2 after the baseline is subtracted
        private const val STATIONARY_THRESHOLD = 2.0f
        private const val WALKING_THRESHOLD = 12.0f
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initSensors()
        setContent {
            FitnessTrackerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FitnessTrackerScreen(
                        motionText = motionText,
                        gyroText = gyroText,
                        directionText = directionText
                    )
                }
            }
        }
    }

    // LISTEN: start when the screen is visible, stop when its not
    override fun onResume() {
        super.onResume()
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)}
        gyroscope?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)}
        magnetometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)}
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    // FIND: ask android's sensor desk for each sensor
    private fun initSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    // Use: android calls this with every new reading from every sensor we listen to
    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                accelValues = event.values.clone()
                handleAccelerometer(event.values)
            }
            // ---- ASSIGNMENT 1
            // Add 2 more cases here, about 7 lines. Copy the shape of the
            // accelerometer case above: sensor type, arrow, curly braces.
            // Case 1, the gyroscope: send its values to the function that
            //   already builds the Rotation text (its name starts with handle).
            // Case 2, the magnetometer (Sensor.TYPE_MAGNETIC_FIELD): keep a
            //   safe copy of its values in magnetValues, the same way the
            //   accelerometer case does, then call the compass function.
        }
    }

    // required by SensorEventListener
    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {

    }

    // Remove gravity, combine x,y,z into on number, then name the motion
    private fun handleAccelerometer(values: FloatArray) {
        val x = values[0] - baselineX
        val y = values[1] - baselineY
        val z = values[2] - baselineZ
        val magnitude = sqrt(x * x + y * y + z * z)
        motionText = "Motion: ${classifyMotion(magnitude)}"
    }

    //when with no value = a chain of if/else if. the first true line wins
    private fun classifyMotion(magnitude: Float): String = when {
        magnitude < STATIONARY_THRESHOLD -> "Stationary" // < 2.0 = still
        magnitude < WALKING_THRESHOLD -> "Walking"       // 2.0 - 12.0
        else -> "Jogging"
    }

    // Sensor fusion: the accelerometer knows which way is down, the magnetometer know north
    private fun updateCompass() {
        val rotationMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, accelValues, magnetValues)){
            val orientation = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientation)
            val degrees = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360) % 360 //0 -360
            directionText = "Direction: ${getDirection(degrees)}"
        }
    }

    private fun getDirection(degrees: Float): String = when {
        degrees < 45 || degrees >= 315 -> "N" // 0-44 and 315-359 // || = or   ? = if
        degrees < 135 -> "E"  // 45- 134
        degrees < 225 -> "S"  // 135- 224
        else -> "W"           // 225-314
    }
}

@Composable
fun FitnessTrackerScreen(
    motionText: String,
    gyroText: String,
    directionText: String) {
    // One scrolling column: Motion, Rotation, Direction
    Column(modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(24.dp)
    ) {
        Text(text = motionText, fontSize = 20.sp, modifier = Modifier.padding(bottom = 20.dp))
        Text(text = gyroText, fontSize = 20.sp, modifier = Modifier.padding(bottom = 20.dp))
        Text(text = directionText, fontSize = 20.sp, modifier = Modifier.padding(bottom = 20.dp))
    }
}




























