# FF AI Companion — Android prototype

This is an Android starter project for a permitted Free Fire coaching companion.

## Current prototype
- Native Android app shell.
- User-triggered Android screen-capture permission flow.
- Foreground notification while screen sharing is active.
- Stop control.

## Not implemented yet
This prototype does **not** yet read or analyse frames, identify enemies, provide live AI advice, or automate game controls. Real-time coaching requires a frame-processing pipeline and a suitable on-device vision model or secure backend. Screen capture is user-consented and does not bypass anti-cheat.

## Build
The GitHub Actions workflow builds a debug APK automatically when code is pushed to the main branch.

The project uses Android Gradle Plugin 8.7.3 and Kotlin 2.0.21.
