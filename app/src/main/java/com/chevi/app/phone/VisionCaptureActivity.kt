package com.chevi.app.phone

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.chevi.app.diagnostics.CheviLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream

/**
 * Invisible quick-capture activity for Android 14+ camera privacy rules: opens back or front lens,
 * snaps 1 compressed JPEG frame cleanly, delivers bytes via CompletableDeferred, and finishes immediately.
 */
class VisionCaptureActivity : Activity() {
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var settled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            deliverResult(null)
            return
        }
        val lens = intent?.getStringExtra(EXTRA_LENS)?.lowercase() ?: "back"
        Toast.makeText(this, "Loom Camera Vision active", Toast.LENGTH_SHORT).show()
        val facing = if (lens == "front" || lens == "selfie") {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        startCapture(facing)
    }

    @SuppressLint("MissingPermission")
    private fun startCapture(preferredFacing: Int) {
        try {
            val thread = HandlerThread("LoomVisionCam").also { it.start() }
            cameraThread = thread
            val handler = Handler(thread.looper)
            cameraHandler = handler

            val mgr = getSystemService(CameraManager::class.java)
            val camId = mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == preferredFacing
            } ?: mgr.cameraIdList.firstOrNull()

            if (camId == null) {
                deliverResult(null)
                return
            }

            val reader = ImageReader.newInstance(1280, 960, ImageFormat.JPEG, 2)
            imageReader = reader
            reader.setOnImageAvailableListener({ r ->
                val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                val rawBytes = img.use {
                    val buf = it.planes[0].buffer
                    ByteArray(buf.remaining()).also { arr -> buf.get(arr) }
                }
                val scaled = scaleAndCompressJpeg(rawBytes, maxDim = 896, quality = 82)
                deliverResult(scaled)
            }, handler)

            mgr.openCamera(
                camId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        createSessionAndSnap(camera, reader, handler)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        deliverResult(null)
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        CheviLogger.w("VisionCapture", "Camera error $error")
                        camera.close()
                        deliverResult(null)
                    }
                },
                handler,
            )

            // Safety timeout in case camera HAL stalls
            handler.postDelayed({ deliverResult(null) }, 4500L)
        } catch (e: Exception) {
            CheviLogger.e("VisionCapture", "Capture setup failed", e)
            deliverResult(null)
        }
    }

    private fun createSessionAndSnap(camera: CameraDevice, reader: ImageReader, handler: Handler) {
        try {
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(reader.surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        try {
                            val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                addTarget(reader.surface)
                                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                            }
                            session.capture(req.build(), null, handler)
                        } catch (e: Exception) {
                            CheviLogger.w("VisionCapture", "Still capture failed", e)
                            deliverResult(null)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        deliverResult(null)
                    }
                },
                handler,
            )
        } catch (e: Exception) {
            CheviLogger.w("VisionCapture", "createCaptureSession error", e)
            deliverResult(null)
        }
    }

    private fun scaleAndCompressJpeg(raw: ByteArray, maxDim: Int, quality: Int): ByteArray {
        val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
        val scale = (maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1)).coerceAtMost(1f)
        val finalBmp = if (scale < 0.99f) {
            val m = Matrix().apply { postScale(scale, scale) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also { bmp.recycle() }
        } else {
            bmp
        }
        return ByteArrayOutputStream().use { bos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            finalBmp.recycle()
            bos.toByteArray()
        }
    }

    private fun deliverResult(bytes: ByteArray?) {
        if (settled) return
        settled = true
        cleanup()
        pendingDeferred?.complete(bytes)
        runOnUiThread { finish() }
    }

    private fun cleanup() {
        runCatching { captureSession?.close() }
        runCatching { cameraDevice?.close() }
        runCatching { imageReader?.close() }
        runCatching { cameraThread?.quitSafely() }
        captureSession = null
        cameraDevice = null
        imageReader = null
        cameraThread = null
    }

    override fun onDestroy() {
        cleanup()
        if (!settled) {
            pendingDeferred?.complete(null)
            settled = true
        }
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_LENS = "lens"
        @Volatile
        private var pendingDeferred: CompletableDeferred<ByteArray?>? = null

        suspend fun captureFrame(context: Context, lens: String = "back"): ByteArray? {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                return null
            }
            val deferred = CompletableDeferred<ByteArray?>()
            pendingDeferred = deferred
            val intent = Intent(context, VisionCaptureActivity::class.java)
                .putExtra(EXTRA_LENS, lens)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            return try {
                val launcherCtx: Context = LoomAccessibilityService.instance ?: context
                launcherCtx.startActivity(intent)
                withTimeoutOrNull(5500L) { deferred.await() }
            } catch (e: Exception) {
                CheviLogger.w("VisionCapture", "Failed starting VisionCaptureActivity", e)
                null
            } finally {
                if (pendingDeferred === deferred) pendingDeferred = null
            }
        }
    }
}
