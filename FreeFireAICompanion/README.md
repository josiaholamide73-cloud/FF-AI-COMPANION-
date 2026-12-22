# FF AI Companion — Android prototype

This is an Android Studio starter project for a permitted Free Fire coaching companion.

## Current prototype
- Native Android app shell.
- User-triggered Android MediaProjection permission flow.
- Foreground notification while screen sharing is active.
- Stop control.

## Not implemented yet
This prototype does **not** yet read or analyse frames, identify enemies, provide live AI advice, or create an APK. Those require a frame-processing pipeline and an on-device vision model or a secure backend. Screen capture is user-consented and does not automate game controls or bypass anti-cheat.

## Build
1. Open this folder in Android Studio.
2. Let Gradle sync (Android SDK 35 and JDK 17 are recommended).
3. Run the app configuration on an Android device.
4. Tap **START SCREEN SHARING** and accept Android's system prompt.

The project uses Android Gradle Plugin 8.7.3 and Kotlin 2.0.21.
