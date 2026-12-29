# BhashaVoice AI — Offline Legal Document Creator

A production-ready Android application that lets users dictate entire legal documents using their voice, with fully offline speech recognition, editing, and export to PDF / DOCX / TXT.

## Features
- **Offline ASR** via Whisper.cpp JNI (stub included; swap in real whisper.cpp for production)
- **Priority languages**: Marathi, Hindi, English — plus Gujarati, Bengali, Tamil, Telugu, Kannada, Malayalam, Punjabi, Urdu, and other Indian languages
- **Long-form legal dictation**: pause/resume, multiple segments, auto-paragraph formatting, voice formatting commands
- **Document templates**: Legal application, affidavit, notice, declaration, agreement, letter, complaint, blank
- **Document editor**: editable transcription, undo/redo, find & replace, font size, alignment, autosave, local library
- **Export**: PDF (A4, page numbers, Devanagari-capable), DOCX (editable Word), TXT
- **Share & Print**: native Android share sheet, Android Print Framework
- **Privacy**: 100% local processing, no cloud uploads, temp audio deleted after processing

## Project Structure
```
BhashaVoiceAI/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/bhashavoiceai/
│   │   │   ├── App.kt
│   │   │   ├── audio/            (AudioRecorder, RecordingSession)
│   │   │   ├── asr/              (AsrEngine, AsrController, WhisperEngine, VoiceCommandParser)
│   │   │   ├── domain/model/     (Document, RecognitionResult, VoiceCommand)
│   │   │   ├── data/local/       (Room DB, DAO, Entity)
│   │   │   ├── data/repository/  (DocumentRepository)
│   │   │   ├── export/           (DocumentExporter — PDF/DOCX/TXT)
│   │   │   ├── share/            (DocumentSharer, DocumentPrinter)
│   │   │   ├── viewmodel/        (DocumentViewModel, SettingsViewModel)
│   │   │   └── ui/               (Compose screens, theme)
│   │   ├── res/                  (strings, colors, themes, styles, xml)
│   │   └── jni/                  (CMakeLists.txt, whisper stub, JNI glue)
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/wrapper/
└── releases/                      (APKs go here)
```

## Build Instructions
1. Open the project in Android Studio (Giraffe / Hedgehog or newer).
2. Ensure Android SDK 34 and NDK r25+ are installed.
3. **Real ASR**: Clone `https://github.com/ggerganov/whisper.cpp` into `app/src/main/jni/whisper/` (replacing the stub). Then place a GGML whisper model (e.g. `ggml-small.bin` or a multilingual Indic model) in `app/src/main/assets/models/`.
4. Run `./gradlew assembleDebug` (or `assembleRelease` with signing config).
5. The APK will be in `app/build/outputs/apk/`. Copy it to `releases/`.

## Notes on ASR
The included WhisperEngine uses a stub JNI implementation so the project compiles end-to-end without whisper.cpp. For actual transcription, drop in the real whisper.cpp source and rebuild with NDK. The Kotlin API surface (AsrEngine) is unchanged.

## Privacy
All speech recognition, transcription, editing, and export happen on-device. No cloud API, no Firebase, no internet required after model installation. Temporary audio is deleted after processing; documents are stored in the app-private Room database.
