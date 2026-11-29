package com.example.voicesmartkeyboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val requestAudio = 41
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudio)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF10131A.toInt())
        }
        fun label(text: String, size: Float, color: Int) = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color); gravity = Gravity.CENTER
            setPadding(8, 14, 8, 14)
        }
        root.addView(label("VOICE SMART KEYBOARD", 24f, 0xFFFFFFFF.toInt()))
        root.addView(label("Speak naturally or use commands:\nOne → 1   Two → 2   A → A\nEnter • Space • Clear • Backspace • Stop", 16f, 0xFFCFD4E0.toInt()))
        val enable = Button(this).apply { text = "1. Enable Keyboard"; setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } }
        val choose = Button(this).apply {
            text = "2. Select Voice Smart Keyboard"
            setOnClickListener { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() }
        }
        val test = Button(this).apply { text = "3. Try Keyboard"; setOnClickListener { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker() } }
        root.addView(enable); root.addView(choose); root.addView(test)
        root.addView(label("Keep the keyboard open while listening. Android may stop speech recognition when the app or screen is backgrounded.", 13f, 0xFF9DA7B8.toInt()))
        setContentView(root)
    }
}
