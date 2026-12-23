# FF AI Companion — Android coaching app

An Android companion for fair-play Free Fire practice. It does not automate taps, aiming, firing, movement, or bypass game protections.

## Available in this build
- Seven offline Training Academy modules covering aim, movement, survival, loadouts, teamwork, match review, and account safety.
- Local lesson-completion tracking.
- Offline Match Review: enter eliminations, damage, placement and survival time to save a practice score and receive a suggested area to work on.
- Optional AI chat connection to a user-managed HTTPS backend. The backend must accept a JSON POST body containing `message` and return JSON containing a non-empty `reply`. No API key is embedded in the Android app.
- RK / ROHAN KISHIBE branding.

## Important limitations
- The Match Review score is a simple practice indicator based only on values entered by the user. It is not an official rank or objective measure of skill.
- Live gameplay analysis, OCR, enemy detection, headshot recognition, crosshair measurement and online AI vision are not implemented in this build.
- The screen-capture permission service is not a gameplay-analysis engine. Do not interpret its presence as proof that the app can read or understand game frames.
- AI chat remains unavailable until a compatible secure backend is configured.

## Build and test
GitHub Actions runs Android unit tests and builds a debug APK for pushes to main and pull requests targeting main. Download the APK artifact only from a successful workflow run. A successful build does not replace installation and runtime testing on a physical Android device.
