package com.tbd.screenrecorder.ui.activities

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.MenuItem
import android.widget.AdapterView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationBarView
import com.tbd.screenrecorder.R
import com.tbd.screenrecorder.databinding.ActivityMainBinding
import com.tbd.screenrecorder.service.ScreenRecorderService
import com.tbd.screenrecorder.ui.adapters.MediaAdapter
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var isRecording = false

    companion object {
        private const val PERMISSION_REQ_CODE = 1001
        private const val SCREEN_CAPTURE_REQ_CODE = 1002
        private const val OVERLAY_REQ_CODE = 1003
        private const val PREFS_NAME = "TBDRecorderPrefs"
        const val PREF_RESOLUTION = "pref_resolution"
        const val PREF_AUDIO_SOURCE = "pref_audio_source"
        const val PREF_SHAKE_TO_STOP = "pref_shake_to_stop"
        const val PREF_FLOATING_BALL = "pref_floating_ball"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNav()
        setupListeners()
        loadVideoTab()
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.setOnItemSelectedListener(object : NavigationBarView.OnItemSelectedListener {
            override fun onNavigationItemSelected(item: MenuItem): Boolean {
                when (item.itemId) {
                    R.id.nav_video -> {
                        loadVideoTab()
                        return true
                    }
                    R.id.nav_photo -> {
                        loadPhotoTab()
                        return true
                    }
                    R.id.nav_edit -> {
                        loadEditTab()
                        return true
                    }
                    R.id.nav_settings -> {
                        loadSettingsTab()
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun loadVideoTab() {
        val view = layoutInflater.inflate(R.layout.fragment_media_list, binding.fragmentContainer, false)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerView)

        val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "TBD_Recorder")
        val appDir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir, "TBD_Recorder")

        val videoFiles = mutableListOf<File>()
        if (publicDir.exists() && publicDir.isDirectory) {
            publicDir.listFiles { file -> file.extension == "mp4" }?.let { videoFiles.addAll(it) }
        }
        if (appDir.exists() && appDir.isDirectory) {
            appDir.listFiles { file -> file.extension == "mp4" }?.let { videoFiles.addAll(it) }
        }

        val sortedFiles = videoFiles.distinctBy { it.absolutePath }.sortedByDescending { it.lastModified() }

        if (sortedFiles.isEmpty()) {
            tvEmpty.visibility = TextView.VISIBLE
            tvEmpty.text = "No videos recorded till now"
            recyclerView.visibility = RecyclerView.GONE
        } else {
            tvEmpty.visibility = TextView.GONE
            recyclerView.visibility = RecyclerView.VISIBLE
            recyclerView.layoutManager = LinearLayoutManager(this)
            recyclerView.adapter = MediaAdapter(sortedFiles, true)
        }

        binding.fragmentContainer.removeAllViews()
        binding.fragmentContainer.addView(view)
    }

    private fun loadPhotoTab() {
        val view = layoutInflater.inflate(R.layout.fragment_media_list, binding.fragmentContainer, false)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerView)

        val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "TBD_Recorder")
        val appDir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: filesDir, "TBD_Recorder")

        val photoFiles = mutableListOf<File>()
        if (publicDir.exists() && publicDir.isDirectory) {
            publicDir.listFiles { file -> file.extension == "png" || file.extension == "jpg" }?.let { photoFiles.addAll(it) }
        }
        if (appDir.exists() && appDir.isDirectory) {
            appDir.listFiles { file -> file.extension == "png" || file.extension == "jpg" }?.let { photoFiles.addAll(it) }
        }

        val sortedFiles = photoFiles.distinctBy { it.absolutePath }.sortedByDescending { it.lastModified() }

        if (sortedFiles.isEmpty()) {
            tvEmpty.visibility = TextView.VISIBLE
            tvEmpty.text = "No photos captured till now"
            recyclerView.visibility = RecyclerView.GONE
        } else {
            tvEmpty.visibility = TextView.GONE
            recyclerView.visibility = RecyclerView.VISIBLE
            recyclerView.layoutManager = LinearLayoutManager(this)
            recyclerView.adapter = MediaAdapter(sortedFiles, false)
        }

        binding.fragmentContainer.removeAllViews()
        binding.fragmentContainer.addView(view)
    }

    private fun loadEditTab() {
        val view = layoutInflater.inflate(R.layout.fragment_edit, binding.fragmentContainer, false)
        binding.fragmentContainer.removeAllViews()
        binding.fragmentContainer.addView(view)
    }

    private fun loadSettingsTab() {
        val view = layoutInflater.inflate(R.layout.fragment_settings, binding.fragmentContainer, false)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val spinnerResolution = view.findViewById<Spinner>(R.id.spinnerResolution)
        val spinnerAudioSource = view.findViewById<Spinner>(R.id.spinnerAudioSource)
        val switchShakeToStop = view.findViewById<SwitchCompat>(R.id.switchShakeToStop)
        val switchFloatingBall = view.findViewById<SwitchCompat>(R.id.switchFloatingBall)

        var isInitializing = true

        spinnerResolution.setSelection(prefs.getInt(PREF_RESOLUTION, 0))
        spinnerAudioSource.setSelection(prefs.getInt(PREF_AUDIO_SOURCE, 0))
        switchShakeToStop?.isChecked = prefs.getBoolean(PREF_SHAKE_TO_STOP, false)
        switchFloatingBall?.isChecked = prefs.getBoolean(PREF_FLOATING_BALL, true)

        isInitializing = false

        spinnerResolution.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                if (!isInitializing) {
                    prefs.edit().putInt(PREF_RESOLUTION, position).apply()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        spinnerAudioSource.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                if (!isInitializing) {
                    prefs.edit().putInt(PREF_AUDIO_SOURCE, position).apply()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        switchShakeToStop?.setOnCheckedChangeListener { _, isChecked ->
            if (!isInitializing) {
                prefs.edit().putBoolean(PREF_SHAKE_TO_STOP, isChecked).apply()
            }
        }

        switchFloatingBall?.setOnCheckedChangeListener { _, isChecked ->
            if (!isInitializing) {
                prefs.edit().putBoolean(PREF_FLOATING_BALL, isChecked).apply()
            }
        }

        binding.fragmentContainer.removeAllViews()
        binding.fragmentContainer.addView(view)
    }

    private fun setupListeners() {
        binding.fabRecord.setOnClickListener {
            if (!checkPermissions()) {
                requestPermissions()
                return@setOnClickListener
            }

            if (!checkOverlayPermission()) {
                requestOverlayPermission()
                return@setOnClickListener
            }

            if (!isRecording) {
                startScreenRecordingConsent()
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

    private fun checkOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, OVERLAY_REQ_CODE)
            Toast.makeText(this, "Please enable 'Display over other apps' permission", Toast.LENGTH_LONG).show()
        }
    }

    private fun startScreenRecordingConsent() {
        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(projectionManager.createScreenCaptureIntent(), SCREEN_CAPTURE_REQ_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SCREEN_CAPTURE_REQ_CODE && resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, ScreenRecorderService::class.java).apply {
                action = ScreenRecorderService.ACTION_START
                putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenRecorderService.EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            isRecording = true
            binding.fabRecord.setImageResource(android.R.drawable.ic_media_pause)
            Toast.makeText(this, "Screen Recording Started", Toast.LENGTH_SHORT).show()
        } else if (requestCode == OVERLAY_REQ_CODE) {
            if (checkOverlayPermission()) {
                Toast.makeText(this, "Permission granted! Tap record again.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Display over other apps permission is required for floating controls.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun stopScreenRecording() {
        val intent = Intent(this, ScreenRecorderService::class.java).apply {
            action = ScreenRecorderService.ACTION_STOP
        }
        startService(intent)
        isRecording = false
        binding.fabRecord.setImageResource(android.R.drawable.ic_media_play)
        Toast.makeText(this, "Recording Stopped & Saved", Toast.LENGTH_SHORT).show()
        loadVideoTab()
    }
}
