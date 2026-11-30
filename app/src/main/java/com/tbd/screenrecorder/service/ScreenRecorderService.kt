package com.tbd.screenrecorder.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.tbd.screenrecorder.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class ScreenRecorderService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_PAUSE_RESUME = "ACTION_PAUSE_RESUME"
        const val ACTION_SCREENSHOT = "ACTION_SCREENSHOT"
        const val EXTRA_RESULT_CODE = "EXTRA_RESULT_CODE"
        const val EXTRA_RESULT_DATA = "EXTRA_RESULT_DATA"
        private const val CHANNEL_ID = "ScreenRecorderChannel"
        private const val NOTIF_ID = 1
    }

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var mediaProjection: MediaProjection? = null
    private var mediaRecorder: MediaRecorder? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var virtualDisplayScreenshot: VirtualDisplay? = null
    private var isPaused = false
    private var videoFile: File? = null
    private var screenWidth = 720
    private var screenHeight = 1280
    private var screenDensity = 160

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
                if (resultCode != 0 && resultData != null) {
                    startRecordingService(resultCode, resultData)
                }
            }
            ACTION_STOP -> stopRecordingService()
            ACTION_PAUSE_RESUME -> togglePauseResume()
            ACTION_SCREENSHOT -> captureScreenshot()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingService(resultCode: Int, resultData: Intent) {
        createNotificationChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TBD Screen Recorder")
            .setContentText("Recording screen in progress...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()

        startForeground(NOTIF_ID, notification)

        try {
            val metrics = DisplayMetrics()
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            wm.defaultDisplay.getMetrics(metrics)

            val prefs = getSharedPreferences("TBDRecorderPrefs", Context.MODE_PRIVATE)
            val resolutionIndex = prefs.getInt("pref_resolution", 0)
            when (resolutionIndex) {
                1 -> { screenWidth = 1080; screenHeight = 1920 }
                2 -> { screenWidth = 720; screenHeight = 1280 }
                3 -> { screenWidth = 480; screenHeight = 854 }
                else -> {
                    screenWidth = metrics.widthPixels
                    screenHeight = metrics.heightPixels
                }
            }

            // H.264 encoder requires width and height to be even numbers
            screenWidth = screenWidth and 1.inv()
            screenHeight = screenHeight and 1.inv()

            screenDensity = metrics.densityDpi

            setupMediaRecorder()
            val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, resultData)

            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "ScreenRecorder",
                screenWidth,
                screenHeight,
                screenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mediaRecorder?.surface,
                null,
                null
            )

            imageReader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2)
            virtualDisplayScreenshot = mediaProjection?.createVirtualDisplay(
                "ScreenScreenshot",
                screenWidth,
                screenHeight,
                screenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                null
            )

            mediaRecorder?.start()
            showFloatingWindow()

            // Setup Shake Detector if enabled in preferences
            val shakeEnabled = prefs.getBoolean("pref_shake_to_stop", false)
            if (shakeEnabled) {
                sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
                accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                accelerometer?.let {
                    sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
            }

            Toast.makeText(this, "Screen Recording Started", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to start recording: ${e.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }
    }

    private fun setupMediaRecorder() {
        // Save to app-specific external files dir + public Movies dir to guarantee accessibility
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "TBD_Recorder")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        videoFile = File(dir, "VID_$timestamp.mp4")

        val prefs = getSharedPreferences("TBDRecorderPrefs", Context.MODE_PRIVATE)
        val audioSourceIndex = prefs.getInt("pref_audio_source", 0)

        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            if (audioSourceIndex != 3) {
                setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (audioSourceIndex != 3) {
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            }
            setVideoEncodingBitRate(4096 * 1000)
            setVideoFrameRate(30)
            setVideoSize(screenWidth, screenHeight)
            setOutputFile(videoFile?.absolutePath)
            prepare()
        }
    }

    private fun captureScreenshot() {
        try {
            val image = imageReader?.acquireLatestImage() ?: run {
                Toast.makeText(this, "Screenshot capture failed", Toast.LENGTH_SHORT).show()
                return
            }
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * screenWidth

            val bitmap = Bitmap.createBitmap(screenWidth + rowPadding / pixelStride, screenHeight, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(buffer)
            image.close()

            val croppedBitmap = Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)

            val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "TBD_Recorder")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(dir, "IMG_$timestamp.png")
            val fos = FileOutputStream(file)
            croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            fos.flush()
            fos.close()

            MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("image/png"), null)
            Toast.makeText(this, "Screenshot Saved", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Screenshot error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showFloatingWindow() {
        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val inflater = LayoutInflater.from(this)
            floatingView = inflater.inflate(R.layout.floating_control, null)

            val LAYOUT_FLAG = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                LAYOUT_FLAG,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 100
                y = 200
            }

            val btnPauseResume = floatingView?.findViewById<ImageButton>(R.id.btnPauseResume)
            val btnScreenshot = floatingView?.findViewById<ImageButton>(R.id.btnScreenshot)
            val btnStop = floatingView?.findViewById<ImageButton>(R.id.btnStop)

            btnPauseResume?.setOnClickListener {
                togglePauseResume(btnPauseResume)
            }

            btnScreenshot?.setOnClickListener {
                captureScreenshot()
            }

            btnStop?.setOnClickListener {
                stopRecordingService()
                Toast.makeText(this, "Recording Saved Successfully", Toast.LENGTH_LONG).show()
            }

            windowManager?.addView(floatingView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun togglePauseResume(btn: ImageButton) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (isPaused) {
                mediaRecorder?.resume()
                isPaused = false
                btn.setImageResource(android.R.drawable.ic_media_pause)
                Toast.makeText(this, "Recording Resumed", Toast.LENGTH_SHORT).show()
            } else {
                mediaRecorder?.pause()
                isPaused = true
                btn.setImageResource(android.R.drawable.ic_media_play)
                Toast.makeText(this, "Recording Paused", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Pause/Resume requires Android 7.0+", Toast.LENGTH_SHORT).show()
        }
    }

    private fun togglePauseResume() {
        val btn = floatingView?.findViewById<ImageButton>(R.id.btnPauseResume)
        if (btn != null) {
            togglePauseResume(btn)
        }
    }

    private fun stopRecordingService() {
        try {
            mediaRecorder?.stop()
            mediaRecorder?.reset()
            mediaRecorder?.release()
            mediaRecorder = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        videoFile?.absolutePath?.let { path ->
            MediaScannerConnection.scanFile(this, arrayOf(path), arrayOf("video/mp4"), null)
        }

        virtualDisplay?.release()
        virtualDisplay = null

        virtualDisplayScreenshot?.release()
        virtualDisplayScreenshot = null

        imageReader?.close()
        imageReader = null

        mediaProjection?.stop()
        mediaProjection = null

        sensorManager?.unregisterListener(this)

        removeFloatingWindow()
        stopForeground(true)
        stopSelf()
    }

    private fun removeFloatingWindow() {
        try {
            if (floatingView != null && windowManager != null) {
                windowManager?.removeView(floatingView)
                floatingView = null
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val gX = x / SensorManager.GRAVITY_EARTH
            val gY = y / SensorManager.GRAVITY_EARTH
            val gZ = z / SensorManager.GRAVITY_EARTH

            val gForce = sqrt((gX * gX + gY * gY + gZ * gZ).toDouble()).toFloat()
            if (gForce > 2.7f) { // Shake threshold
                val now = System.currentTimeMillis()
                if (now - lastShakeTime > 1000) {
                    lastShakeTime = now
                    Toast.makeText(this, "Shake detected! Stopping recording...", Toast.LENGTH_SHORT).show()
                    stopRecordingService()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        sensorManager?.unregisterListener(this)
        removeFloatingWindow()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Screen Recorder Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(serviceChannel)
        }
    }
}
