# RK Free Fire AI Companion

An offline-first Free Fire learning companion with optional online AI coaching.

## Gemini backend (secure server-side integration)

The Android app and PWA send only a user message to `POST /api/chat`. The Gemini API key is read only by the server from `GEMINI_API_KEY`; never put it in Android source, website JavaScript, GitHub files, or the APK.

### Deploy the backend to Vercel

1. Import this GitHub repository into Vercel and deploy from the repository root (the folder containing `package.json` and `api/`).
2. Create an Upstash Redis database and copy its REST URL and REST token.
3. In Vercel → Project → Settings → Environment Variables, add:
   - `GEMINI_API_KEY`: a Gemini API key created by the project owner.
   - `GEMINI_MODEL`: optional; defaults to `gemini-2.5-flash`.
   - `UPSTASH_REDIS_REST_URL` and `UPSTASH_REDIS_REST_TOKEN`: the Upstash REST credentials.
   - `ALLOWED_ORIGINS`: comma-separated exact browser origins allowed to call the API, for example the deployed GitHub Pages origin. Do not include a trailing slash. Native Android requests without an Origin header are accepted.
4. Redeploy after adding or changing variables. Your endpoint will be `https://YOUR-VERCEL-DOMAIN/api/chat`.
5. In the Android app's **ONLINE AI CHAT** section, enter that HTTPS URL and send a test question. In the PWA, enter the same URL under **AI connection**, save it, and send a test question.

Create the Gemini key through Google AI Studio: https://aistudio.google.com/app/apikey. Use a trusted adult or project owner to manage account access and any applicable usage or billing settings. Never send API keys or Upstash tokens in chat or commit them to GitHub.

### Backend protections

- Gemini credentials remain server-side.
- Requests are limited to 20 per minute per client IP using Upstash Redis; requests fail closed if rate limiting is not configured.
- Message length is capped at 2,000 characters; only POST JSON is accepted.
- Browser origins are checked against `ALLOWED_ORIGINS`; native Android requests do not send a browser Origin.
- Upstream errors and credentials are not exposed in API responses.
- The backend sends text prompts only. Android screen-capture frames are not uploaded to Gemini.

### Local development

Install Node.js 20+, then run `npm install` and `npx vercel dev`. Configure the environment variables above in your local Vercel environment. Do not commit a real `.env` file.

## Existing app capabilities

- Offline lessons and Skill Academy content.
- Local match review and on-device coaching features.
- Optional Gemini chat when the secure backend is deployed and configured.
- No automated aiming, firing, tapping, game-memory reading, or anti-cheat bypass.

A source change is not proof of a successful APK build or deployed AI service. Verify the GitHub Actions build and complete the Vercel environment setup before treating online AI as live.
