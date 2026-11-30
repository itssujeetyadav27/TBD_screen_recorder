package com.tbd.screenrecorder.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.tbd.screenrecorder.R

class ScreenRecorderService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_PAUSE_RESUME = "ACTION_PAUSE_RESUME"
        private const val CHANNEL_ID = "ScreenRecorderChannel"
        private const val NOTIF_ID = 1
    }

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var isPaused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecordingService()
            ACTION_STOP -> stopRecordingService()
            ACTION_PAUSE_RESUME -> togglePauseResume()
        }
        return START_NOT_STICKY
    }

    private fun startRecordingService() {
        createNotificationChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TBD Screen Recorder")
            .setContentText("Recording in progress...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()

        startForeground(NOTIF_ID, notification)
        showFloatingWindow()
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
            val btnStop = floatingView?.findViewById<ImageButton>(R.id.btnStop)

            btnPauseResume?.setOnClickListener {
                togglePauseResume()
                if (isPaused) {
                    btnPauseResume.setImageResource(android.R.drawable.ic_media_play)
                    Toast.makeText(this, "Recording Paused", Toast.LENGTH_SHORT).show()
                } else {
                    btnPauseResume.setImageResource(android.R.drawable.ic_media_pause)
                    Toast.makeText(this, "Recording Resumed", Toast.LENGTH_SHORT).show()
                }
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

    private fun togglePauseResume() {
        isPaused = !isPaused
    }

    private fun stopRecordingService() {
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

    override fun onDestroy() {
        super.onDestroy()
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
