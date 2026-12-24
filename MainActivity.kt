package com.mira.agent

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("MiraPrefs", Context.MODE_PRIVATE)
        val etApiKey = findViewById<EditText>(R.id.etApiKey)
        val btnSaveKey = findViewById<Button>(R.id.btnSaveKey)
        val btnAccessibility = findViewById<Button>(R.id.btnAccessibility)
        val btnStartMira = findViewById<Button>(R.id.btnStartMira)

        etApiKey.setText(prefs.getString("GEMINI_API_KEY", ""))

        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.ANSWER_PHONE_CALLS,
                Manifest.permission.READ_PHONE_STATE
            ),
            101
        )

        btnSaveKey.setOnClickListener {
            val key = etApiKey.text.toString().trim()
            prefs.edit().putString("GEMINI_API_KEY", key).apply()
            val msg = if (key.isEmpty()) "ডিফল্ট লোকাল মোড চালু করা হয়েছে" else "Gemini API Key সেভ হয়েছে!"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnStartMira.setOnClickListener {
            val intent = Intent(this, VoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            Toast.makeText(this, "Mira Agent চালু হয়েছে! 'মিরা' বলে ডাকুন।", Toast.LENGTH_SHORT).show()
        }
    }
}
