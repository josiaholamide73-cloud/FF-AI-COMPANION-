# FF AI Companion — Android prototype 0.3

A permitted Free Fire coaching companion for Android.

## Available now
- Native Android app shell.
- Offline training lessons for headshot control, movement, aim accuracy and game awareness.
- Daily practice checklist.
- User-controlled Android screen-sharing permission flow.
- Foreground notification and a stop control for screen sharing.

## In development
Screen sharing is currently only a capture foundation. The app does not yet process live frames, recognize enemies, or provide real-time AI coaching. A reliable live coach needs a tested frame-processing pipeline and a suitable vision model. The companion will not automate taps, aim, firing, movement, or bypass game protections.

## Build
GitHub Actions builds a debug APK when changes are pushed to the default branch. Download the artifact named `FF-AI-Companion-debug-APK` from the successful workflow run.


## APK build
The Android debug APK is built by the GitHub Actions workflow in `.github/workflows/build-apk.yml`. Open the Actions tab and download the `FF-AI-Companion-debug-APK` artifact from a successful run.
