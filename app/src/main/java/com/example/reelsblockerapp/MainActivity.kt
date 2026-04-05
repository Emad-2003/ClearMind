package com.example.reelsblockerapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.semantics.text
import kotlin.io.path.name

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Use preference name "reels_prefs" to match what the service will read
        prefs = getSharedPreferences("reels_prefs", MODE_PRIVATE)

        val toggle = findViewById<Switch>(R.id.toggle_blocking)
        val statusText = findViewById<TextView>(R.id.status_text)
        val permissionBtn = findViewById<Button>(R.id.btn_permission)

        // Set current state (default to true)
        toggle.isChecked = prefs.getBoolean("blocking_enabled", true)

        toggle.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("blocking_enabled", isChecked).apply()
            updateStatusUI()
        }

        // Button to open Accessibility Settings
        permissionBtn.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatusUI()
    }

    private fun updateStatusUI() {
        val statusText = findViewById<TextView>(R.id.status_text)
        val isServiceEnabled = isAccessibilityServiceEnabled()
        val isBlockingToggledOn = prefs.getBoolean("blocking_enabled", true)

        if (!isServiceEnabled) {
            statusText.text = "⚠ Please enable accessibility permission"
        } else if (!isBlockingToggledOn) {
            statusText.text = "Service is active, but blocking is PAUSED"
        } else {
            statusText.text = "Service active — Reels will be blocked"
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val serviceId = "$packageName/${ReelsBlockerService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)

        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(serviceId, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}