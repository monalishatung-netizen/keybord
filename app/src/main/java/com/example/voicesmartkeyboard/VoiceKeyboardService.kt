package com.example.voicesmartkeyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class VoiceKeyboardService : InputMethodService() {
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var restarting = false
    private enum class KeyboardMode { ALPHABET, NUMBER }
    private var keyboardMode = KeyboardMode.ALPHABET
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val restartTask = Runnable { if (listening) startRecognition() }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 10, 10, 12)
            setBackgroundColor(0xFF171B24.toInt())
        }
        status = TextView(this).apply {
            text = "Voice Smart Keyboard • Ready"
            textSize = 14f; gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt()); setPadding(4, 8, 4, 12)
        }
        root.addView(status)
        fun button(title: String, action: () -> Unit) = Button(this).apply {
            text = title; isAllCaps = false; textSize = 12f
            setOnClickListener { action() }
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        controls.addView(button("🎙 Start") { startListening() }, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(button("■ Stop") { stopListening() }, LinearLayout.LayoutParams(0, -2, 1f))
        controls.addView(button("⌫") { currentInputConnection?.deleteSurroundingText(1, 0) }, LinearLayout.LayoutParams(0, -2, 0.65f))
        root.addView(controls)

        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        modes.addView(button("ABC") { keyboardMode = KeyboardMode.ALPHABET; rebuildKeyboard(root) }, LinearLayout.LayoutParams(0, 44, 1f))
        modes.addView(button("123") { keyboardMode = KeyboardMode.NUMBER; rebuildKeyboard(root) }, LinearLayout.LayoutParams(0, 44, 1f))
        root.addView(modes)

        val keyboardArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "keyboard_area" }
        root.addView(keyboardArea)
        renderKeys(keyboardArea)
        return root
    }

    private fun rebuildKeyboard(root: LinearLayout) {
        val area = root.findViewWithTag<LinearLayout>("keyboard_area") ?: return
        renderKeys(area)
    }

    private fun renderKeys(area: LinearLayout) {
        area.removeAllViews()
        fun button(title: String, action: () -> Unit) = Button(this).apply {
            text = title; isAllCaps = false; textSize = 14f; minWidth = 0; minimumWidth = 0
            setPadding(0, 0, 0, 0); setOnClickListener { action() }
        }
        fun addRow(labels: List<String>, height: Int = 48, weight: Float = 1f) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            labels.forEach { label ->
                val key = button(label) {
                    when (label) {
                        "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                        "Space" -> currentInputConnection?.commitText(" ", 1)
                        "Tab" -> sendTab(currentInputConnection)
                        "Enter" -> sendEnter(currentInputConnection)
                        else -> currentInputConnection?.commitText(label, 1)
                    }
                }
                line.addView(key, LinearLayout.LayoutParams(0, height, if (label == "Space") 4f else weight).apply { setMargins(2, 2, 2, 2) })
            }
            area.addView(line)
        }
        if (keyboardMode == KeyboardMode.ALPHABET) {
            listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEach { row -> addRow(row.map { it.toString() }) }
            addRow(listOf("⌫", "Space", "Enter"))
        } else {
            addRow(listOf("1", "2", "3"))
            addRow(listOf("4", "5", "6"))
            addRow(listOf("7", "8", "9"))
            addRow(listOf("Tab", "0", "Enter"))
            addRow(listOf("⌫", "Space"))
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            status.text = "Grant microphone permission in the app first"; return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is unavailable on this device"; return
        }
        listening = true
        if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { it.setRecognitionListener(listener) }
        status.text = "● Listening… say Stop to pause"
        startRecognition()
    }

    private fun startRecognition() {
        if (!listening) return
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) { scheduleRestart() }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { status.text = "● Listening… say Stop to pause" }
        override fun onBeginningOfSpeech() { status.text = "● Hearing you…" }
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { status.text = "Processing…" }
        override fun onError(error: Int) { if (listening) scheduleRestart() }
        override fun onResults(results: Bundle?) {
            val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!spoken.isNullOrBlank()) processSpeech(spoken)
            if (listening) scheduleRestart()
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun scheduleRestart() {
        handler.removeCallbacks(restartTask)
        if (listening) handler.postDelayed(restartTask, 450)
    }

    private fun processSpeech(raw: String) {
        val input = currentInputConnection ?: return
        val normalized = raw.lowercase(Locale.US).trim()
            .replace(Regex("\\s+"), " ")
        if (normalized.isBlank()) return

        // Global commands are checked before character input.
        when (normalized) {
            "stop", "stop listening" -> { stopListening(); return }
            "start", "start listening", "resume" -> { startListening(); return }
            "clear", "clear all", "clear text" -> {
                input.deleteSurroundingText(Int.MAX_VALUE, Int.MAX_VALUE); return
            }
            "enter", "new line", "return" -> { sendEnter(input); return }
            "tab", "next", "next field" -> { sendTab(input); return }
            "previous", "previous field", "previous item" -> { sendPrevious(input); return }
            "space" -> { input.commitText(" ", 1); return }
            "dot", "period", "full stop" -> { input.commitText(".", 1); return }
            "comma" -> { input.commitText(",", 1); return }
            "slash" -> { input.commitText("/", 1); return }
            "backspace", "delete last", "delete" -> {
                input.deleteSurroundingText(1, 0); return
            }
        }

        // Strict character mode: never fall back to free-form dictation.
        // Unknown words are ignored. No spaces are inserted unless the user says "Space".
        val numberCommands = mapOf(
            "zero" to "0", "oh" to "0", "one" to "1", "won" to "1",
            "two" to "2", "too" to "2", "to" to "2", "three" to "3",
            "four" to "4", "for" to "4", "five" to "5", "six" to "6",
            "seven" to "7", "eight" to "8", "ate" to "8", "nine" to "9"
        )
        val letterCommands = mapOf(
            "ay" to "A", "a" to "A", "bee" to "B", "be" to "B", "b" to "B",
            "see" to "C", "sea" to "C", "c" to "C", "dee" to "D", "d" to "D",
            "ee" to "E", "e" to "E", "ef" to "F", "eff" to "F", "f" to "F",
            "gee" to "G", "g" to "G", "aitch" to "H", "h" to "H",
            "eye" to "I", "i" to "I", "jay" to "J", "j" to "J",
            "kay" to "K", "k" to "K", "el" to "L", "ell" to "L", "l" to "L",
            "em" to "M", "m" to "M", "en" to "N", "n" to "N",
            "oh" to "O", "o" to "O", "pee" to "P", "p" to "P",
            "cue" to "Q", "queue" to "Q", "q" to "Q", "are" to "R", "ar" to "R", "r" to "R",
            "ess" to "S", "s" to "S", "tee" to "T", "t" to "T",
            "you" to "U", "u" to "U", "vee" to "V", "v" to "V",
            "double you" to "W", "w" to "W", "ex" to "X", "x" to "X",
            "why" to "Y", "y" to "Y", "zee" to "Z", "zed" to "Z", "z" to "Z"
        )
        val punctuation = mapOf(
            "dot" to ".", "period" to ".", "comma" to ",", "slash" to "/"
        )

        // Speech recognizers may return several spoken keys in one result.
        // Handle two-word commands first, then process each remaining token.
        val tokens = normalized.split(" ")
        val output = StringBuilder()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token == "double" && i + 1 < tokens.size && tokens[i + 1] == "you") {
                if (keyboardMode == KeyboardMode.ALPHABET) output.append("W")
                i += 2
                continue
            }
            if (token == "full" && i + 1 < tokens.size && tokens[i + 1] == "stop") {
                output.append(".")
                i += 2
                continue
            }

            when (token) {
                "space" -> output.append(" ")
                "enter", "return" -> { if (output.isNotEmpty()) { input.commitText(output.toString(), 1); output.clear() }; sendEnter(input) }
                "tab", "next" -> { if (output.isNotEmpty()) { input.commitText(output.toString(), 1); output.clear() }; sendTab(input) }
                "previous" -> { if (output.isNotEmpty()) { input.commitText(output.toString(), 1); output.clear() }; sendPrevious(input) }
                "clear" -> { output.clear(); input.deleteSurroundingText(Int.MAX_VALUE, Int.MAX_VALUE) }
                "backspace", "delete" -> { if (output.isNotEmpty()) output.deleteCharAt(output.length - 1) else input.deleteSurroundingText(1, 0) }
                "stop" -> { if (output.isNotEmpty()) { input.commitText(output.toString(), 1); output.clear() }; stopListening() }
                else -> {
                    when (keyboardMode) {
                        KeyboardMode.ALPHABET -> output.append(letterCommands[token].orEmpty())
                        KeyboardMode.NUMBER -> output.append(numberCommands[token].orEmpty())
                    }
                    // Punctuation is accepted in either character mode.
                    if (token in punctuation) output.append(punctuation.getValue(token))
                }
            }
            i++
        }
        if (output.isNotEmpty()) input.commitText(output.toString(), 1)
    }

    private fun sendTab(connection: InputConnection?) {
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB))
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB))
    }

    private fun sendPrevious(connection: InputConnection?) {
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT))
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB))
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB))
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT))
    }

    private fun sendEnter(connection: InputConnection?) {
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        connection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun stopListening() {
        listening = false
        handler.removeCallbacks(restartTask)
        try { recognizer?.cancel() } catch (_: Exception) {}
        status.text = "Paused • tap Start to listen"
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopListening()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        stopListening()
        recognizer?.destroy(); recognizer = null
        super.onDestroy()
    }
}
