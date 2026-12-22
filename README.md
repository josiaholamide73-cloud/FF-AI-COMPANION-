# FF AI Companion — Android prototype 0.5

A coaching companion for Android. It does not automate taps, aiming, firing, movement, or bypass game protections.

## Included
- Expanded Skill Academy with Free Fire history, game evolution, modes, weapons, character abilities, maps, aiming, headshot fundamentals, movement, survival, teamwork, ranked play, match review, fair play and account safety lessons. Lessons include beginner/intermediate/advanced labels and local progress tracking.
- User-controlled Android screen capture with a foreground notification and stop control.
- On-device ML Kit OCR and spoken reminders for a small set of visible text cues.
- A short, local-only OCR diagnostic sample stored on the device; captured frames are not uploaded.
- Match Review: enter eliminations, damage, placement and survival time to save a local practice score and receive suggested drills.
- Match review data is stored in app-private preferences and remains on the device.

## Honest capability limits
This release does **not** contain a trained Free Fire scene-understanding model. It cannot reliably identify enemies, tell whether a shot was a headshot, measure crosshair placement, or infer player skill from screen pixels. The match score is based only on values the user enters and is a practice indicator, not an official rank or objective skill rating. OCR reminders depend on readable on-screen text and can miss or misread cues.

Offline lessons, OCR and rule-based voice tips are available without internet. Online AI vision is **not connected**: it requires a secure backend service, a privacy design and credentials managed outside the Android app. No API key is embedded. Screen frames are processed locally and are not sent to a server.

## Use
1. Install the debug APK.
2. Open FF AI Companion and tap **START LIVE COACHING**.
3. Approve Android's screen-capture prompt.
4. Switch to Free Fire. Android shows a persistent capture notification.
5. Return to the companion and tap **STOP COMPANION** when finished.
6. Open **MATCH REVIEW** after a match and enter the results shown in-game.

## Build
GitHub Actions builds a debug APK on pushes and manual workflow dispatch. Download the FF-AI-Companion-debug-APK artifact from a successful workflow run. A source update is not proof of a successful build; check that the workflow completed successfully before installing.
