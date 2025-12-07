package com.runanywhere.startup_hackathon20

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FlashlightManager(context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    // Correctly find a camera that has a flash unit.
    private val cameraId: String? by lazy { findCameraWithFlash() }

    // Fixed a typo for 'K' ("-.- " -> "-.-")
    private val morseCodeMap = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
        'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.- ", 'L' to ".-..",
        'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
        'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
        'Y' to "-.--", 'Z' to "--..",
        '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-", '5' to ".....",
        '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.", '0' to "-----"
    )

    /**
     * Iterates through available cameras and returns the ID of the first one with a flash unit.
     */
    private fun findCameraWithFlash(): String? {
        return try {
            cameraManager.cameraIdList.find { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            // Camera subsystem failed
            null
        }
    }

    private fun setFlashlight(on: Boolean) {
        cameraId?.let {
            try {
                cameraManager.setTorchMode(it, on)
            } catch (e: Exception) {
                // Handle exceptions, e.g., camera in use
            }
        }
    }

    fun transmitMorse(message: String) {
        if (cameraId == null) return

        CoroutineScope(Dispatchers.Default).launch {
            val dotDuration = 200L
            val dashDuration = 600L
            val symbolGap = 200L
            val letterGap = 600L
            val wordGap = 1400L

            message.uppercase().forEach { char ->
                if (char == ' ') {
                    delay(wordGap)
                } else {
                    val morse = morseCodeMap[char]
                    morse?.forEach { symbol ->
                        setFlashlight(true)
                        delay(if (symbol == '.') dotDuration else dashDuration)
                        setFlashlight(false)
                        delay(symbolGap)
                    }
                    delay(letterGap)
                }
            }
        }
    }
}
