package com.example.ui.field

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IndiaCities
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioCyan
import com.example.ui.theme.PanelOutline
import com.example.ui.theme.ShadeCrimson
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGoldBright
import com.example.ui.theme.YieldEmerald
import com.example.viewmodel.HelioGridViewModel
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun FieldToolsScreen(
    viewModel: HelioGridViewModel,
    onNavigateToStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bundle by viewModel.studioBundle.collectAsStateWithLifecycle()
    val city = IndiaCities.byName(bundle.config.cityName)

    var azimuthDeg by remember { mutableDoubleStateOf(180.0) }
    var tiltDeg by remember { mutableDoubleStateOf(city.optimalTiltDeg) }
    var sensorActive by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMag = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                sensorActive = true
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val rotMatrix = FloatArray(9)
                        val orientation = FloatArray(3)
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val az = (Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0
                        val pitch = abs(Math.toDegrees(orientation[1].toDouble())).coerceIn(0.0, 60.0)
                        azimuthDeg = azimuthDeg * 0.8 + az * 0.2
                        tiltDeg = tiltDeg * 0.8 + pitch * 0.2
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                        val gNorm = sqrt((gravity[0] * gravity[0] + gravity[1] * gravity[1] + gravity[2] * gravity[2]).toDouble()).coerceAtLeast(0.01)
                        val measuredTilt = abs(Math.toDegrees(atan2(sqrt((gravity[0] * gravity[0] + gravity[1] * gravity[1]).toDouble()), abs(gravity[2].toDouble())))).coerceIn(0.0, 60.0)
                        if (gNorm > 1.0) {
                            tiltDeg = tiltDeg * 0.85 + measuredTilt * 0.15
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMag = true
                    }
                }
                if (rotationSensor == null && hasGravity && hasMag) {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                        val orient = FloatArray(3)
                        SensorManager.getOrientation(r, orient)
                        val az = (Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0
                        azimuthDeg = azimuthDeg * 0.8 + az * 0.2
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (sensorManager != null) {
            if (accelSensor != null) sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            if (magSensor != null) sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val southDeviation = abs(((azimuthDeg - 180.0 + 540.0) % 360.0) - 180.0)
    val alignmentGood = southDeviation <= 20.0
    val tiltDiff = abs(tiltDeg - city.optimalTiltDeg)
    val tiltGood = tiltDiff <= 5.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Field Site Survey Kit",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Live hardware compass & roof tilt clinometer synced directly to 3D Studio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = if (sensorActive) YieldEmerald.copy(alpha = 0.16f) else SolarAmber.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Sensor Status",
                        tint = if (sensorActive) YieldEmerald else SolarGoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (sensorActive) "LIVE IMU" else "WAIT SENSOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sensorActive) YieldEmerald else SolarGoldBright
                    )
                }
            }
        }

        // Solar Azimuth Compass Card
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Solar Azimuth Finder", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (alignmentGood) "OPTIMAL SOUTH" else "Δ ${southDeviation.roundToInt()}° from South",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alignmentGood) YieldEmerald else SolarAmber
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f - 10f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(DeepObsidian, radius = r, center = c)
                        drawCircle(PanelOutline, radius = r, center = c, style = Stroke(width = 3f))

                        // Optimal South Zone Arc (160°..200° at bottom of compass)
                        drawArc(
                            color = YieldEmerald.copy(alpha = 0.35f),
                            startAngle = 70f,
                            sweepAngle = 40f,
                            useCenter = true,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f)
                        )

                        // Degree ticks
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble() - 90.0)
                            val inner = if (deg % 90 == 0) r - 16f else r - 8f
                            drawLine(
                                color = if (deg == 180) YieldEmerald else if (deg == 0) ShadeCrimson else PanelOutline,
                                start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                                end = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat()),
                                strokeWidth = if (deg % 90 == 0) 3.5f else 1.5f
                            )
                        }

                        // Live Heading Needle
                        val needleRad = Math.toRadians(azimuthDeg - 90.0)
                        val tip = Offset(
                            c.x + (cos(needleRad) * (r - 22f)).toFloat(),
                            c.y + (sin(needleRad) * (r - 22f)).toFloat()
                        )
                        drawLine(
                            color = SolarGoldBright,
                            start = c,
                            end = tip,
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(SolarAmber, radius = 8f, center = c)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${azimuthDeg.roundToInt()}°",
                            style = MaterialTheme.typography.headlineLarge,
                            color = SolarGoldBright
                        )
                        Text(
                            text = cardinalDirection(azimuthDeg),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.applyFieldSensorMeasurements(azimuthDeg = azimuthDeg)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_azimuth_button")
                ) {
                    Icon(Icons.Default.CompassCalibration, contentDescription = "Apply Azimuth", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Apply ${azimuthDeg.roundToInt()}° Azimuth to 3D Studio")
                }
            }
        }

        // Roof Pitch / Tilt Clinometer Card
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, PanelOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Roof Tilt Clinometer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Optimal for ${city.name}: ${city.optimalTiltDeg.roundToInt()}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = HelioCyan
                        )
                    }
                    Text(
                        text = "${String.format("%.1f", tiltDeg)}°",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (tiltGood) YieldEmerald else HelioCyan
                    )
                }

                // Visual Inclination Bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                ) {
                    val baseY = size.height - 12f
                    drawLine(PanelOutline, Offset(16f, baseY), Offset(size.width - 16f, baseY), strokeWidth = 3f)
                    val pivot = Offset(32f, baseY)
                    val barLen = size.width - 64f
                    val rad = Math.toRadians(tiltDeg.coerceIn(0.0, 45.0))
                    val endPt = Offset(
                        pivot.x + (cos(rad) * barLen).toFloat(),
                        pivot.y - (sin(rad) * barLen * 0.45f).toFloat()
                    )
                    drawLine(
                        color = if (tiltGood) YieldEmerald else HelioCyan,
                        start = pivot,
                        end = endPt,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(SolarGoldBright, radius = 7f, center = pivot)
                }

                Button(
                    onClick = {
                        viewModel.applyFieldSensorMeasurements(azimuthDeg = azimuthDeg, tiltDeg = tiltDeg)
                        onNavigateToStudio()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = Color(0xFF1A1000)
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_both_sensors_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Apply Sensors", modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Apply Azimuth & Tilt → Open 3D Studio", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun cardinalDirection(deg: Double): String {
    val norm = (deg + 360.0) % 360.0
    return when {
        norm < 22.5 || norm >= 337.5 -> "N"
        norm < 67.5 -> "NE"
        norm < 112.5 -> "E"
        norm < 157.5 -> "SE"
        norm < 202.5 -> "S (Ideal)"
        norm < 247.5 -> "SW"
        norm < 292.5 -> "W"
        else -> "NW"
    }
}
