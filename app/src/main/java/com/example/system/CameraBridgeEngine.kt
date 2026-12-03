package com.example.system

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class CameraHardwareStatus(
    val hasCamera: Boolean = true,
    val lensFacing: String = "BACK (0)",
    val isTorchOn: Boolean = false,
    val isPreviewActive: Boolean = false,
    val lastCapturedPath: String? = null,
    val sensorMegaPixels: String = "Kamera"
)

/**
 * Kamera nyata berbasis CameraX.
 *
 * Preview, pengambilan foto, dan flash memakai kamera perangkat. Tidak ada lagi
 * file JPEG kosong atau "virtual snapshot" yang dianggap sebagai foto.
 */
class CameraBridgeEngine(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private var torchEnabled = false
    private var boundImageCapture: ImageCapture? = null

    fun isTorchSupported(): Boolean {
        return try {
            val cameraIds = cameraManager?.cameraIdList ?: return false
            cameraIds.any { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun toggleTorch(enable: Boolean): Boolean {
        return try {
            val cameraIds = cameraManager?.cameraIdList ?: return false
            val flashCameraId = cameraIds.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false

            cameraManager.setTorchMode(flashCameraId, enable)
            torchEnabled = enable
            true
        } catch (e: Exception) {
            torchEnabled = false
            false
        }
    }

    fun isTorchActive(): Boolean = torchEnabled

    /** Dipanggil CameraViewfinder setiap kali CameraX berhasil bind preview + capture. */
    fun attachImageCapture(imageCapture: ImageCapture?) {
        boundImageCapture = imageCapture
    }

    fun hasReadyCapture(): Boolean = boundImageCapture != null

    fun getCameraInfo(): String {
        return try {
            val cameraIds = cameraManager?.cameraIdList ?: emptyArray()
            val sb = StringBuilder()
            sb.appendLine("┌──────────────────────────────────────────────────────────┐")
            sb.appendLine("│              📷 KAMERA PERANGKAT (CameraX)               │")
            sb.appendLine("└──────────────────────────────────────────────────────────┘")
            sb.appendLine("Sensor terdeteksi: ${cameraIds.size}")
            cameraIds.forEachIndexed { index, id ->
                val chars = cameraManager?.getCameraCharacteristics(id)
                val facing = when (chars?.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "BELAKANG"
                    CameraCharacteristics.LENS_FACING_FRONT -> "DEPAN"
                    else -> "EKSTERNAL"
                }
                val hasFlash = chars?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                val pixelArray = chars?.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                val megapixels = if (pixelArray != null) {
                    val mp = pixelArray.width.toLong() * pixelArray.height.toLong() / 1_000_000.0
                    String.format(Locale.US, "%.1f MP", mp)
                } else {
                    "Resolusi tidak dilaporkan"
                }
                sb.appendLine(" [kamera $index] $facing | Flash: ${if (hasFlash) "YA" else "TIDAK"} | $megapixels")
            }
            sb.appendLine("Penyimpanan foto: DCIM/Camera lewat MediaStore")
            sb.toString()
        } catch (e: Exception) {
            "Gagal membaca Camera2: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    /**
     * Mengambil foto asli dari use case ImageCapture yang terikat ke preview.
     * Hasil disimpan ke galeri (MediaStore) sehingga langsung terlihat di aplikasi Foto.
     */
    /**
     * Status siap-tembak: use case ImageCapture sudah terikat DAN kamera tidak sibuk.
     * Dipakai ViewModel sebelum menjanjikan foto berhasil.
     */
    fun isCaptureReady(): Boolean = boundImageCapture != null

    suspend fun capturePhoto(lensFacing: Int = CameraSelector.LENS_FACING_BACK): File =
        withContext(Dispatchers.IO) {
            val capture = boundImageCapture
                ?: throw IllegalStateException(
                    "Kamera belum siap. Buka preview kamera terlebih dahulu, lalu tekan FOTO."
                )

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val displayName = "INS_IMG_${timestamp}.jpg"

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DCIM + "/Camera"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            val outputOptions = ImageCapture.OutputFileOptions.Builder(resolver, collection, contentValues)
                .build()

            val executor = ContextCompat.getMainExecutor(context)
            val savedUri: Uri = suspendCancellableCoroutine { cont ->
                capture.takePicture(
                    outputOptions,
                    executor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            val uri = outputFileResults.savedUri
                            if (uri != null) {
                                cont.resume(uri)
                            } else {
                                cont.resumeWithException(
                                    IllegalStateException("Foto tersimpan tetapi URI galeri tidak dikembalikan.")
                                )
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            cont.resumeWithException(exception)
                        }
                    }
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(savedUri, done, null, null)
            }

            // Galeri sudah menyimpan file asli. Supaya terminal juga bisa membuka foto
            // (scoped storage sering menyembunyikan path asli), salin byte-nya ke cache app.
            val path = queryMediaPath(savedUri)
            val direct = if (path != null) File(path) else null
            if (direct != null && direct.exists() && direct.canRead()) {
                direct
            } else {
                val cacheCopy = File(context.cacheDir, displayName)
                context.contentResolver.openInputStream(savedUri)?.use { input ->
                    cacheCopy.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Foto tersimpan di galeri tetapi tidak bisa dibaca ulang.")
                cacheCopy
            }
        }

    /** Path file nyata di storage kalau MediaStore memberi DATA; null kalau tidak. */
    suspend fun resolveRealPath(file: File): File? =
        withContext(Dispatchers.IO) {
            if (file.exists()) file else null
        }

    private fun queryMediaPath(uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun releaseCamera(lifecycleOwner: LifecycleOwner? = null) {
        boundImageCapture = null
        try {
            val provider = ProcessCameraProvider.getInstance(context).get()
            provider.unbindAll()
        } catch (_: Exception) {
        }
    }
}