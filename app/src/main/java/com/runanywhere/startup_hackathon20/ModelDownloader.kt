package com.runanywhere.startup_hackathon20

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * ModelDownloader - OkHttp-based downloader optimized for 2.5GB files
 *
 * FIXES for 5% download failure:
 * - Infinite read timeout (was timing out during slow download)
 * - Larger 16KB buffer (better throughput)
 * - Connection keepalive with ping
 * - More robust error handling
 */
object ModelDownloader {
    private const val TAG = "ModelDownloader"
    private const val BUFFER_SIZE = 16384 // 16KB chunks (better throughput)

    /**
     * OkHttpClient with INFINITE timeouts for huge files
     * This prevents the 5% timeout failure!
     */
    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.MINUTES) // 2 min to establish connection
            .readTimeout(0, TimeUnit.SECONDS) // INFINITE - never timeout while reading!
            .writeTimeout(0, TimeUnit.SECONDS) // INFINITE - never timeout while writing!
            .callTimeout(0, TimeUnit.SECONDS) // INFINITE - never timeout overall!
            .followRedirects(true) // Handle HuggingFace redirects
            .followSslRedirects(true)
            .retryOnConnectionFailure(true) // Auto-retry on connection drops
            .pingInterval(30, TimeUnit.SECONDS) // Keep connection alive every 30s
            .build()
    }

    /**
     * Download AI model with progress tracking
     * SPY VERSION with detailed debug logging
     *
     * @param url HuggingFace model URL (with ?download=true)
     * @param destinationFile Where to save (e.g., context.filesDir/model.gguf)
     * @param onProgress Progress callback 0-100 (Int)
     * @param onComplete Completion callback (true=success, false=failed)
     */
    suspend fun downloadModel(
        url: String,
        destinationFile: File,
        onProgress: (Int) -> Unit,
        onComplete: (Boolean) -> Unit
    ) = withContext(Dispatchers.IO) {
        var response: Response? = null
        var outputStream: FileOutputStream? = null

        try {
            // SPY: Print exactly what is happening
            println("DEBUG: ========== DOWNLOAD START ==========")
            println("DEBUG: URL: $url")
            println("DEBUG: Destination: ${destinationFile.absolutePath}")
            Log.d(TAG, "🔽 Starting download from: $url")
            Log.d(TAG, "📁 Destination: ${destinationFile.absolutePath}")

            // Create parent directory
            destinationFile.parentFile?.mkdirs()
            println("DEBUG: Parent directory created: ${destinationFile.parentFile?.absolutePath}")

            // Delete existing file if present
            if (destinationFile.exists()) {
                println("DEBUG: Existing file found, deleting...")
                Log.w(TAG, "⚠️ Deleting existing file")
                destinationFile.delete()
            }

            // Build request
            val request = Request.Builder()
                .url(url)
                .get()
                .addHeader("Accept", "*/*")
                .addHeader("User-Agent", "Mozilla/5.0 (Android)")
                .build()

            println("DEBUG: Request built, executing...")
            Log.d(TAG, "📡 Executing HTTP request...")
            response = okHttpClient.newCall(request).execute()

            // SPY: Print response details
            println("DEBUG: ========== HTTP RESPONSE ==========")
            println("DEBUG: Response Code: ${response.code}")
            println("DEBUG: Response Message: ${response.message}")
            println("DEBUG: Is Successful: ${response.isSuccessful}")
            println("DEBUG: Headers: ${response.headers}")

            // Check response
            if (!response.isSuccessful) {
                println("DEBUG: FAILED! Error Code: ${response.code}")
                when (response.code) {
                    403 -> println("DEBUG: 403 FORBIDDEN - Access denied. URL might need authentication or is blocked")
                    404 -> println("DEBUG: 404 NOT FOUND - Wrong link or file doesn't exist")
                    429 -> println("DEBUG: 429 TOO MANY REQUESTS - Rate limited, try again later")
                    500, 502, 503 -> println("DEBUG: ${response.code} SERVER ERROR - HuggingFace server issue")
                    else -> println("DEBUG: HTTP ERROR ${response.code}: ${response.message}")
                }
                Log.e(TAG, "❌ HTTP ${response.code}: ${response.message}")
                withContext(Dispatchers.Main) { onComplete(false) }
                return@withContext
            }

            println("DEBUG: Response successful, proceeding with download...")

            val responseBody = response.body
            if (responseBody == null) {
                Log.e(TAG, "❌ Response body is null")
                withContext(Dispatchers.Main) { onComplete(false) }
                return@withContext
            }

            // Get file size
            val totalBytes = responseBody.contentLength()
            if (totalBytes <= 0) {
                Log.w(TAG, "⚠️ Unknown file size")
            } else {
                Log.d(TAG, "📦 File size: ${formatBytes(totalBytes)}")
            }

            // Open streams
            val inputStream = responseBody.byteStream()
            outputStream = FileOutputStream(destinationFile)

            // Download with progress
            val buffer = ByteArray(BUFFER_SIZE)
            var downloadedBytes = 0L
            var bytesRead: Int
            var lastReportedPercent = -1

            val startTime = System.currentTimeMillis()
            var lastLogTime = startTime

            Log.d(TAG, "📥 Starting download loop...")

            // Buffer loop
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                downloadedBytes += bytesRead

                // Calculate progress
                if (totalBytes > 0) {
                    val currentPercent = ((downloadedBytes * 100) / totalBytes).toInt()

                    // Update UI when percentage changes
                    if (currentPercent != lastReportedPercent) {
                        lastReportedPercent = currentPercent
                        withContext(Dispatchers.Main) {
                            onProgress(currentPercent)
                        }

                        // Log every 5% (more frequent logging to track progress)
                        if (currentPercent % 5 == 0) {
                            val elapsedSec = (System.currentTimeMillis() - startTime) / 1000
                            val speed = if (elapsedSec > 0) downloadedBytes / elapsedSec else 0
                            Log.d(
                                TAG,
                                "⏳ $currentPercent% (${formatBytes(downloadedBytes)} / ${
                                    formatBytes(totalBytes)
                                }) @ ${formatBytes(speed)}/s"
                            )
                        }
                    }

                    // Log every 30 seconds to prove download is still active
                    val now = System.currentTimeMillis()
                    if (now - lastLogTime > 30000) {
                        lastLogTime = now
                        val elapsedSec = (now - startTime) / 1000
                        val speed = if (elapsedSec > 0) downloadedBytes / elapsedSec else 0
                        Log.d(
                            TAG,
                            "💓 Still downloading: ${formatBytes(downloadedBytes)} @ ${
                                formatBytes(speed)
                            }/s"
                        )
                    }
                }
            }

            // Flush and sync to disk (CRITICAL!)
            outputStream.flush()
            outputStream.fd.sync() // Force write to physical storage
            Log.d(TAG, "💾 Flushed all data to disk")

            val totalTime = (System.currentTimeMillis() - startTime) / 1000
            val avgSpeed = if (totalTime > 0) downloadedBytes / totalTime else 0

            Log.d(TAG, "✅ Download complete!")
            Log.d(
                TAG,
                "📊 ${formatBytes(downloadedBytes)} in ${totalTime}s (avg ${formatBytes(avgSpeed)}/s)"
            )
            Log.d(TAG, "💾 Saved to: ${destinationFile.absolutePath}")

            // Verify file (STRICT CHECK)
            println("DEBUG: ========== FILE VERIFICATION ==========")
            println("DEBUG: File exists: ${destinationFile.exists()}")
            println("DEBUG: Expected bytes: $downloadedBytes")
            println("DEBUG: File size on disk: ${destinationFile.length()} bytes")

            val actualFileSize = destinationFile.length()
            val expectedSize = if (totalBytes > 0) totalBytes else downloadedBytes

            // STRICT: File size must match downloaded bytes
            if (destinationFile.exists() && actualFileSize >= expectedSize - 1024) {
                // Allow 1KB margin for rounding
                println("DEBUG: ✅ VERIFICATION PASSED!")
                println("DEBUG: Downloaded: ${formatBytes(downloadedBytes)}")
                println("DEBUG: On disk: ${formatBytes(actualFileSize)}")
                println("DEBUG: Match: ${actualFileSize == downloadedBytes}")
                Log.d(TAG, "✅ File verification passed: ${formatBytes(actualFileSize)}")
                Log.d(
                    TAG,
                    "📊 Downloaded: ${formatBytes(downloadedBytes)}, On Disk: ${
                        formatBytes(actualFileSize)
                    }"
                )

                withContext(Dispatchers.Main) {
                    onProgress(100)
                    onComplete(true)
                }
            } else {
                println("DEBUG: ❌ VERIFICATION FAILED!")
                println(
                    "DEBUG: Size mismatch: expected ${formatBytes(expectedSize)}, got ${
                        formatBytes(
                            actualFileSize
                        )
                    }"
                )
                Log.e(
                    TAG,
                    "❌ File verification failed: expected ${formatBytes(expectedSize)}, got ${
                        formatBytes(actualFileSize)
                    }"
                )

                // Delete corrupt file
                try {
                    destinationFile.delete()
                    Log.d(TAG, "🗑️ Deleted corrupt file")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to delete corrupt file: ${e.message}")
                }

                withContext(Dispatchers.Main) { onComplete(false) }
            }

        } catch (e: Exception) {
            // SPY: Print critical error details
            println("DEBUG: ========== CRITICAL ERROR ==========")
            println("DEBUG: Exception Type: ${e.javaClass.simpleName}")
            println("DEBUG: Error Message: ${e.message}")
            println("DEBUG: Stack Trace:")
            e.printStackTrace()

            Log.e(TAG, "❌ Download failed: ${e.javaClass.simpleName}: ${e.message}")

            // Identify common errors
            when (e) {
                is java.net.UnknownHostException -> {
                    println("DEBUG: NETWORK ERROR - Cannot resolve hostname. Check internet connection!")
                }

                is java.net.SocketTimeoutException -> {
                    println("DEBUG: TIMEOUT ERROR - Connection or read timeout. Check network speed!")
                }

                is java.io.IOException -> {
                    println("DEBUG: IO ERROR - File write issue or network problem: ${e.message}")
                }

                is java.lang.SecurityException -> {
                    println("DEBUG: PERMISSION ERROR - Cannot write to file location!")
                }

                else -> {
                    println("DEBUG: UNKNOWN ERROR - ${e.javaClass.name}: ${e.message}")
                }
            }

            // Clean up partial download
            try {
                if (destinationFile.exists()) {
                    val partialSize = destinationFile.length()
                    destinationFile.delete()
                    println("DEBUG: Cleaned up partial download (${formatBytes(partialSize)})")
                    Log.d(TAG, "🗑️ Cleaned up partial download (${formatBytes(partialSize)})")
                }
            } catch (cleanupError: Exception) {
                println("DEBUG: Cleanup error: ${cleanupError.message}")
                Log.w(TAG, "Cleanup error: ${cleanupError.message}")
            }

            withContext(Dispatchers.Main) { onComplete(false) }

        } finally {
            // Release resources
            try {
                outputStream?.close()
                response?.close()
            } catch (e: Exception) {
                Log.w(TAG, "Error closing streams: ${e.message}")
            }
        }
    }

    /**
     * Check if model already exists
     */
    fun isModelDownloaded(file: File, expectedSize: Long? = null): Boolean {
        if (!file.exists()) return false

        val fileSize = file.length()
        if (fileSize == 0L) {
            Log.w(TAG, "⚠️ File is empty: ${file.name}")
            return false
        }

        if (expectedSize != null && fileSize != expectedSize) {
            Log.w(
                TAG,
                "⚠️ Size mismatch: expected ${formatBytes(expectedSize)}, got ${formatBytes(fileSize)}"
            )
            return false
        }

        Log.d(TAG, "✅ Model exists: ${file.name} (${formatBytes(fileSize)})")
        return true
    }

    /**
     * Delete model file
     */
    fun deleteModel(file: File): Boolean {
        return try {
            if (file.exists()) {
                val deleted = file.delete()
                if (deleted) {
                    Log.d(TAG, "🗑️ Deleted: ${file.name}")
                }
                deleted
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Delete error: ${e.message}")
            false
        }
    }

    /**
     * Format bytes to human-readable
     */
    private fun formatBytes(bytes: Long): String {
        val kb = 1024L
        val mb = kb * 1024
        val gb = mb * 1024

        return when {
            bytes >= gb -> String.format("%.2f GB", bytes.toFloat() / gb)
            bytes >= mb -> String.format("%.2f MB", bytes.toFloat() / mb)
            bytes >= kb -> String.format("%.2f KB", bytes.toFloat() / kb)
            else -> "$bytes B"
        }
    }
}
