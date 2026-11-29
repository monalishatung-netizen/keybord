# Voice Smart Keyboard (Android / Kotlin)

A starter Android IME keyboard with English voice dictation and spoken-key commands.

## Features
- Android system keyboard (IME), selectable in Settings.
- English speech recognition using Android `SpeechRecognizer`.
- Continuous listen/restart while the keyboard remains open; say **Stop** to pause.
- Spoken number keys: zero–nine (including common recognition variants).
- Spoken alphabet names A–Z (phonetic names such as “bee”, “see”, “aitch”, “double you”).
- Commands: **Enter**, **Space**, **Clear**, **Backspace**, **Stop**, **Start**.
- Basic on-screen QWERTY keyboard.
- Ordinary speech is inserted as recognized (dictation mode).

## Build
1. Install Android Studio (Ladybug or newer) and Android SDK Platform 35.
2. Open this folder (`VoiceSmartKeyboard`) in Android Studio.
3. Use JDK 17 when prompted; allow Gradle sync.
4. Connect an Android phone with USB debugging, or create an emulator.
5. Press Run.

## First use
1. Open the app and grant Microphone permission.
2. Tap **Enable Keyboard** and enable Voice Smart Keyboard in Android settings.
3. Return to the app and select it using **Select Voice Smart Keyboard**.
4. Open any text field and choose the keyboard if needed.
5. Tap **Start**. Keep the keyboard visible while speaking. Say **Stop** to pause.

## Important behavior / limitations
- Android speech recognition depends on an installed recognition provider (often Google) and may require internet. Device/provider behavior varies.
- Continuous listening is supported while the IME is visible. Android may suspend or stop microphone recognition when the keyboard is hidden, the app is backgrounded, the screen is locked, or the recognition provider imposes limits. This starter does not run a microphone foreground service in the background.
- `Clear` deletes text around the current cursor. Android's InputConnection does not expose a universal “clear the entire field” operation; this implementation requests deletion on both sides, but some apps/editors may limit the amount they allow.
- Alphabet words can overlap ordinary speech (for example “you” can mean U). The app treats a phrase as spoken keys only if every token is a recognized key; otherwise it inserts the whole recognized phrase as normal dictation. Single-word alphabet commands are therefore interpreted as letters.
- This is a functional starter project, not a production-ready Play Store release. Test on multiple Android versions and text fields, add privacy disclosure, accessibility polish, and provider-specific handling before publishing.

## Project structure
```
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/voicesmartkeyboard/MainActivity.kt
app/src/main/java/com/example/voicesmartkeyboard/VoiceKeyboardService.kt
app/src/main/res/xml/method.xml
app/src/main/res/values/styles.xml
```


## Manual keyboard modes
- **ABC mode:** manual A–Z alphabet keys, plus Backspace, Space, and Enter actions.
- **123 mode:** manual 0–9 number keys. This layout also includes Tab and Enter navigation/action keys, plus Backspace and Space actions.
- In voice mode, say **Tab** or **Next** to move to the next field, and **Previous** or **Previous field** to move backward (Shift+Tab).

Tab/Previous navigation depends on the target app exposing focusable fields and honoring Android key events.

## Spoken punctuation (updated)
- Say **Dot** or **Period** to insert `.`.
- Say **Comma** to insert `,`.
- Say **Slash** to insert `/`.
- Punctuation words are also converted inside ordinary dictation, e.g. “hello comma how are you” becomes “hello, how are you”.


## Strict character-only voice input (updated)

Voice recognition no longer inserts ordinary recognized words or free-form dictation. In ABC mode it accepts only recognized A-Z letter names; in 123 mode it accepts only number words zero-nine. Unknown words are ignored. Recognized characters are concatenated without automatic spaces. A space is inserted only when the user says `Space`. Punctuation commands (`Dot`, `Period`, `Comma`, `Slash`) and keyboard commands (`Enter`, `Tab`, `Previous`, `Clear`, `Backspace`, `Stop`) remain available.
