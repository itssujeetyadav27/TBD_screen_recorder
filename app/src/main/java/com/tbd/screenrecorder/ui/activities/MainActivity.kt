package com.tbd.screenrecorder.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.tbd.screenrecorder.R
import com.tbd.screenrecorder.databinding.ActivityMain
import com.tbd.screenrecorder.service.ScreenRecorderService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMain
    private var isRecording = false

    companion object {
        private const val PERMISSION_REQ_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMain.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNav()
        setupListeners()
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_video -> {
                    Toast.makeText(this, "Videos Tab", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_photo -> {
                    Toast.makeText(this, "Photos Tab", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_edit -> {
                    Toast.makeText(this, "Edit Tools Tab (Trim, Merge, Compress)", Toast.LENGTH_LONG).show()
                    true
                }
                R.id.nav_settings -> {
                    Toast.makeText(this, "Settings Tab", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupListeners() {
        binding.fabRecord.setOnClickListener {
            if (!checkPermissions()) {
                requestPermissions()
                return@setOnClickListener
            }

            if (!isRecording) {
                startScreenRecording()
            } else {
                stopScreenRecording()
            }
        }
    }

    private fun checkPermissions(): Boolean {
        val audio = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val storage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        return audio && storage
    }

    private fun requestPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), PERMISSION_REQ_CODE)
    }

    private fun startScreenRecording() {
        val intent = Intent(this, ScreenRecorderService::class.java).apply {
            action = ScreenRecorderService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        isRecording = true
        binding.fabRecord.setImageResource(android.R.drawable.ic_media_pause)
        Toast.makeText(this, "Screen Recording Started", Toast.LENGTH_SHORT).show()
    }

    private fun stopScreenRecording() {
        val intent = Intent(this, ScreenRecorderService::class.java).apply {
            action = ScreenRecorderService.ACTION_STOP
        }
        startService(intent)
        isRecording = false
        binding.fabRecord.setImageResource(android.R.drawable.ic_media_play)
        Toast.makeText(this, "Screen Recording Stopped", Toast.LENGTH_SHORT).show()
    }
}
