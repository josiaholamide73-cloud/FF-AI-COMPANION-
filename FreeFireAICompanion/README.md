# RK — Free Fire MAX Companion for Android

RK is a separate Android companion app for Free Fire MAX. It uses Android's official, user-approved MediaProjection screen-sharing prompt; it does not modify Free Fire MAX or interact with its controls.

## Live companion flow

1. Open RK and confirm the secure backend URL is set to the RK `/api/chat` endpoint.
2. Tap **START LIVE SCREEN COACHING**.
3. Accept Android's screen-sharing permission prompt.
4. Switch to Free Fire MAX. RK continues screen capture in a foreground service.
5. RK sends a reduced JPEG still frame to its HTTPS backend approximately every six seconds and shows the AI's reply when it returns.
6. Return to RK and tap **STOP SCREEN SHARING** to end capture immediately. Android also exposes the active screen-capture notification and system stop controls.

## Privacy and fair-play limits

- Screen capture starts only after the user taps the start button and approves Android's system prompt.
- While sharing is active, screen frames are sent to the configured RK backend for AI analysis. Do not share private messages, passwords, payment screens, or other sensitive content.
- Frames are reduced in size before upload. Temporary network errors do not stop the local capture; the next frame may be tried.
- RK does not read game memory, inspect private game files, inject code, automate taps, aim, fire, or bypass anti-cheat.
- The AI can only comment on what is visible in the submitted frame. It cannot reliably identify every enemy, infer hidden game state, or guarantee coaching accuracy.

## Build

Open this folder in Android Studio with JDK 17 and Android SDK 35, or use the **Android APK** GitHub Actions workflow. The workflow builds a debug APK and uploads it as the `FF-AI-Companion-debug-APK` artifact. Verify the workflow succeeds before installing the artifact.
