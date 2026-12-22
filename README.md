# FF AI Companion — Android prototype 0.4

A permitted Free Fire coaching companion for Android. It does not automate taps, aiming, firing, movement, or bypass game protections.

## Available in 0.4
- Offline training lessons for headshot control, movement, aim accuracy and game awareness.
- Daily practice checklist.
- User-controlled Android MediaProjection screen-sharing permission.
- Foreground notification and a stop control for screen sharing.
- Live screen-frame capture, reduced to a maximum width of 720 pixels to limit load.
- Bundled on-device ML Kit text recognition; the text model is packaged with the app and works offline.
- Automatic spoken coaching when supported game-screen text cues are recognised (for example, zone, revive, airdrop and victory text).

## Important limitations
This version recognises selected on-screen text; it does not yet understand the full game scene, detect opponents, evaluate aim/headshots, or provide general-purpose visual AI reasoning. OCR cues can be missed or misread depending on game language, resolution, overlays and animations.

Offline lessons, text recognition and rule-based voice tips work without an internet connection. Internet permission is present for a future online AI service, but no cloud vision endpoint or API credentials are configured in this build. Therefore online AI scene analysis is not yet available. Screen frames are processed on-device and are not uploaded by this implementation.

## Use
1. Install the debug APK.
2. Open FF AI Companion and tap **START SCREEN SHARING**.
3. Approve Android's screen-capture prompt.
4. Switch to Free Fire. Keep the companion's foreground notification visible.
5. The app speaks tips when supported text cues are recognised.
6. To stop, return to the companion and tap **STOP COMPANION**.

Android displays a persistent screen-sharing notification while capture is active. Stop sharing when finished.

## Build
GitHub Actions builds a debug APK when changes are pushed to the default branch. Download the artifact named `FF-AI-Companion-debug-APK` from the successful workflow run. The workflow is `.github/workflows/build-apk.yml`.
