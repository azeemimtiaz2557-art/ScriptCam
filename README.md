# ScriptCam Android

A native Android starter project for ScriptCam, built with Kotlin and Jetpack Compose.

## Included in this starter
- Ice Blue light theme and true-black dark theme
- System / Light / Dark theme selection
- Home, Scripts, Recording Studio, Library and Settings screens
- Responsive Compose UI foundation
- Basic local in-memory navigation and sample content

## Important status
This is **Stage 1: UI foundation**, not a finished recording application.
CameraX recording, persistent script storage, teleprompter timing/scrolling,
audio processing, export and device testing are not implemented yet.

## Open in Android Studio
1. Download and extract this ZIP.
2. Open the extracted `ScriptCam-Android` folder in Android Studio.
3. Allow Gradle sync and install any requested Android SDK components.
4. Run the `app` configuration on an Android device or emulator.

Recommended: Android Studio with JDK 17 and Android SDK 35.

## Build
From the project root, after Android Studio has configured Gradle:
`gradle :app:assembleDebug`

The APK is normally created at:
`app/build/outputs/apk/debug/app-debug.apk`

## Next development stages
1. CameraX preview and video recording.
2. Teleprompter engine with adjustable speed, font size, mirror mode and positioning.
3. Room database for scripts and recordings.
4. Audio enhancement with device capability checks and a real DSP/post-processing path.
5. Video playback, sharing and export.
6. Test on the target OPPO device.

Do not advertise audio or camera controls as functional until those stages are implemented and tested.
