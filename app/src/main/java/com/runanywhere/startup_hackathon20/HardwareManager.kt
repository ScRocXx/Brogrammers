package com.runanywhere.startup_hackathon20

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * HardwareManager - Unified handler for all hardware sensors and tools
 *
 * Features:
 * - Flashlight & SOS Signal
 * - GPS Location
 * - Compass (Azimuth)
 */
class HardwareManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var cameraId: String? = null
    private var sosJob: Job? = null
    private var flashlightJob: Job? = null

    // Flashlight state
    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    // Compass state (Azimuth in degrees 0-360)
    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    // Location state
    private val _locationString = MutableStateFlow<String?>(null)
    val locationString: StateFlow<String?> = _locationString.asStateFlow()

    init {
        // Initialize camera ID for flashlight
        try {
            cameraId = cameraManager.cameraIdList.firstOrNull()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ============================================
    // 1. FLASHLIGHT & SOS
    // ============================================

    /**
     * Set flashlight state (persistent)
     * @param enabled true to turn on, false to turn off
     * @param scope CoroutineScope to keep the flashlight on
     */
    fun setFlashlight(enabled: Boolean, scope: CoroutineScope) {
        // Cancel existing flashlight job
        flashlightJob?.cancel()

        _isFlashlightOn.value = enabled

        if (enabled) {
            // Keep flashlight on continuously
            flashlightJob = scope.launch {
                try {
                    if (cameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        cameraManager.setTorchMode(cameraId!!, true)
                        // Keep the coroutine alive while flashlight should be on
                        while (isActive && _isFlashlightOn.value) {
                            delay(100)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    if (!_isFlashlightOn.value) {
                        turnOffFlashlightImmediate()
                    }
                }
            }
        } else {
            turnOffFlashlightImmediate()
        }
    }

    /**
     * Turn off flashlight immediately
     */
    private fun turnOffFlashlightImmediate() {
        try {
            if (cameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager.setTorchMode(cameraId!!, false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Turn off flashlight and cancel job
     */
    fun turnOffFlashlight() {
        _isFlashlightOn.value = false
        flashlightJob?.cancel()
        flashlightJob = null
        turnOffFlashlightImmediate()
    }

    /**
     * Signal SOS using flashlight
     * Pattern: ... --- ... (3 short, 3 long, 3 short)
     *
     * @param scope CoroutineScope to run the signal loop
     * @return Job that can be cancelled to stop the signal
     */
    fun signalSOS(scope: CoroutineScope): Job {
        // Stop any existing SOS
        stopSOS()

        sosJob = scope.launch {
            try {
                // SOS timing in Morse code
                val shortFlash = 200L      // Dot: 200ms
                val longFlash = 600L       // Dash: 600ms
                val gapBetweenFlashes = 200L
                val gapBetweenLetters = 600L
                val gapBetweenWords = 1400L

                while (isActive) {
                    // S: ... (3 short)
                    repeat(3) {
                        flashOn()
                        delay(shortFlash)
                        flashOff()
                        delay(gapBetweenFlashes)
                    }

                    delay(gapBetweenLetters)

                    // O: --- (3 long)
                    repeat(3) {
                        flashOn()
                        delay(longFlash)
                        flashOff()
                        delay(gapBetweenFlashes)
                    }

                    delay(gapBetweenLetters)

                    // S: ... (3 short)
                    repeat(3) {
                        flashOn()
                        delay(shortFlash)
                        flashOff()
                        delay(gapBetweenFlashes)
                    }

                    delay(gapBetweenWords)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                flashOff()
            }
        }

        return sosJob!!
    }

    /**
     * Stop SOS signal
     */
    fun stopSOS() {
        sosJob?.cancel()
        sosJob = null
        turnOffFlashlight()
    }

    /**
     * Check if SOS is currently running
     */
    fun isSOSActive(): Boolean = sosJob?.isActive == true

    private fun flashOn() {
        try {
            if (cameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager.setTorchMode(cameraId!!, true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun flashOff() {
        try {
            if (cameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager.setTorchMode(cameraId!!, false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ============================================
    // 2. OFFLINE LOCATOR (GPS)
    // ============================================

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            updateLocationString(location)
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {
            _locationString.value = "GPS is disabled"
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {
        }
    }

    /**
     * Get current GPS location
     * Handles permission checking internally
     *
     * @return String formatted as "Lat: XX.XXXX, Long: YY.YYYY, Alt: ZZ m"
     *         or error message if permission denied/location unavailable
     */
    @SuppressLint("MissingPermission")
    fun getCurrentLocation(): String {
        // Check for location permission
        if (!hasLocationPermission()) {
            _locationString.value = "Location permission not granted"
            return "Location permission not granted"
        }

        try {
            // Check if location is enabled
            val isGPSEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled =
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!isGPSEnabled && !isNetworkEnabled) {
                _locationString.value = "GPS is disabled"
                return "GPS is disabled"
            }

            // Try to get last known location FIRST (instant display)
            val lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            if (lastKnown != null) {
                // IMMEDIATELY update the StateFlow with cached location
                val formattedLocation = formatLocation(lastKnown)
                _locationString.value = formattedLocation

                // Still request fresh updates in the background for better accuracy
                if (isGPSEnabled) {
                    locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000L,
                        1f,
                        locationListener
                    )
                }

                if (isNetworkEnabled) {
                    locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        1000L,
                        1f,
                        locationListener
                    )
                }

                return formattedLocation
            }

            // No cached location - request fresh updates
            _locationString.value = "Acquiring GPS signal..."

            if (isGPSEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    locationListener
                )
            }

            if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000L,
                    1f,
                    locationListener
                )
            }

            return "Acquiring GPS signal..."

        } catch (e: SecurityException) {
            _locationString.value = "Location permission not granted"
            return "Location permission not granted"
        } catch (e: Exception) {
            val errorMsg = "Error getting location: ${e.message}"
            _locationString.value = errorMsg
            return errorMsg
        }
    }

    /**
     * Format location as required string
     */
    private fun formatLocation(location: Location): String {
        return String.format(
            "Lat: %.4f, Long: %.4f, Alt: %.0f m",
            location.latitude,
            location.longitude,
            location.altitude
        )
    }

    /**
     * Update location string state
     */
    private fun updateLocationString(location: Location) {
        _locationString.value = formatLocation(location)
    }

    /**
     * Stop location updates
     */
    fun stopLocationUpdates() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    /**
     * Check if app has location permission
     */
    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    // ============================================
    // 3. COMPASS (Azimuth)
    // ============================================

    private val accelerometerReading = FloatArray(3)
    private val magnetometerReading = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var isCompassActive = false

    private val compassListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(
                        event.values,
                        0,
                        accelerometerReading,
                        0,
                        accelerometerReading.size
                    )
                }

                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(
                        event.values,
                        0,
                        magnetometerReading,
                        0,
                        magnetometerReading.size
                    )
                }
            }

            updateAzimuth()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    /**
     * Calculate and update azimuth (compass direction)
     * Azimuth is the angle between magnetic north and device's Y-axis
     * Range: 0-360 degrees (0/360 = North, 90 = East, 180 = South, 270 = West)
     */
    private fun updateAzimuth() {
        // Calculate rotation matrix
        val success = SensorManager.getRotationMatrix(
            rotationMatrix,
            null,
            accelerometerReading,
            magnetometerReading
        )

        if (success) {
            // Get orientation angles
            SensorManager.getOrientation(rotationMatrix, orientationAngles)

            // Convert azimuth from radians to degrees
            var azimuthDegrees = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()

            // Normalize to 0-360 range
            if (azimuthDegrees < 0) {
                azimuthDegrees += 360f
            }

            _azimuth.value = azimuthDegrees
        }
    }

    /**
     * Start compass (returns azimuth as Flow<Float>)
     * Access via: hardwareManager.azimuth.collectAsState()
     */
    fun startCompass() {
        if (isCompassActive) return

        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(
                compassListener,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            )
            sensorManager.registerListener(
                compassListener,
                magnetometer,
                SensorManager.SENSOR_DELAY_UI
            )
            isCompassActive = true
        }
    }

    /**
     * Stop compass updates
     */
    fun stopCompass() {
        if (isCompassActive) {
            sensorManager.unregisterListener(compassListener)
            isCompassActive = false
        }
    }

    /**
     * Get compass direction as string (N, NE, E, SE, S, SW, W, NW)
     */
    fun getCompassDirection(azimuth: Float): String {
        return when {
            azimuth >= 337.5 || azimuth < 22.5 -> "N"
            azimuth >= 22.5 && azimuth < 67.5 -> "NE"
            azimuth >= 67.5 && azimuth < 112.5 -> "E"
            azimuth >= 112.5 && azimuth < 157.5 -> "SE"
            azimuth >= 157.5 && azimuth < 202.5 -> "S"
            azimuth >= 202.5 && azimuth < 247.5 -> "SW"
            azimuth >= 247.5 && azimuth < 292.5 -> "W"
            azimuth >= 292.5 && azimuth < 337.5 -> "NW"
            else -> "N"
        }
    }

    // ============================================
    // CLEANUP
    // ============================================

    /**
     * Cleanup all resources
     * Call this in onDestroy() or DisposableEffect
     */
    fun cleanup() {
        turnOffFlashlight()
        stopSOS()
        stopLocationUpdates()
        stopCompass()
    }
}
