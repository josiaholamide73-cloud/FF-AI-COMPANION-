import { Ratelimit } from "@upstash/ratelimit";
import { Redis } from "@upstash/redis";

const MAX_MESSAGE_LENGTH = 2000;
const MODEL = process.env.GEMINI_MODEL || "gemini-2.5-flash";

function send(res, status, body) {
  res.status(status).setHeader("Content-Type", "application/json; charset=utf-8");
  res.setHeader("Cache-Control", "no-store");
  return res.end(JSON.stringify(body));
}

function allowedOrigin(origin) {
  if (!origin) return true; // Native Android requests do not send an Origin header.
  const allowed = (process.env.ALLOWED_ORIGINS || "")
    .split(",").map((value) => value.trim()).filter(Boolean);
  return allowed.includes(origin);
}

let limiter;
function getLimiter() {
  if (!limiter) {
    if (!process.env.UPSTASH_REDIS_REST_URL || !process.env.UPSTASH_REDIS_REST_TOKEN) {
      throw new Error("Rate-limit service is not configured");
    }
    limiter = new Ratelimit({
      redis: Redis.fromEnv(),
      limiter: Ratelimit.slidingWindow(20, "1 m"),
      prefix: "rk-ai-chat",
    });
  }
  return limiter;
}

export default async function handler(req, res) {
  const origin = req.headers.origin;
  if (origin && !allowedOrigin(origin)) return send(res, 403, { error: "Origin not allowed" });
  if (origin) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
  }
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "POST") return send(res, 405, { error: "Method not allowed" });
  if (!process.env.GEMINI_API_KEY) return send(res, 503, { error: "AI service is not configured" });
  if (!req.headers["content-type"]?.includes("application/json")) {
    return send(res, 415, { error: "Content-Type must be application/json" });
  }

  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  if (!message || message.length > MAX_MESSAGE_LENGTH) {
    return send(res, 400, { error: `Message must contain 1–${MAX_MESSAGE_LENGTH} characters` });
  }

  try {
    const forwarded = req.headers["x-forwarded-for"];
    const ip = (Array.isArray(forwarded) ? forwarded[0] : forwarded || "unknown").split(",")[0].trim();
    const { success, reset } = await getLimiter().limit(ip || "unknown");
    if (!success) {
      res.setHeader("Retry-After", String(Math.max(1, Math.ceil((reset - Date.now()) / 1000))));
      return send(res, 429, { error: "Too many requests. Please wait a minute and try again." });
    }

    const upstream = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(MODEL)}:generateContent`,
      {
        method: "POST",
        headers: {
          "x-goog-api-key": process.env.GEMINI_API_KEY,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          systemInstruction: {
            parts: [{
              text: "You are RK, a helpful Free Fire learning and practice companion. Give clear, fair-play coaching about game strategy, teamwork, settings, survival, and reviewing matches. Do not provide cheats, macros, automated aiming, game-memory manipulation, or anti-cheat bypass instructions. Be honest about limitations and never claim to see gameplay unless the user supplied relevant information."
            }]
          },
          contents: [{ role: "user", parts: [{ text: message }] }],
          generationConfig: { maxOutputTokens: 500 },
        }),
        signal: AbortSignal.timeout(25000),
      }
    );

    if (!upstream.ok) {
      return send(res, upstream.status === 429 ? 503 : 502, {
        error: upstream.status === 429
          ? "The AI service is temporarily busy. Try again shortly."
          : "The AI service could not complete the request.",
      });
    }
    const data = await upstream.json();
    const reply = Array.isArray(data.candidates?.[0]?.content?.parts)
      ? data.candidates[0].content.parts
          .filter((part) => typeof part.text === "string")
          .map((part) => part.text).join("\n").trim()
      : "";
    if (!reply) return send(res, 502, { error: "The AI returned an empty response. Please try again." });
    return send(res, 200, { reply, model: MODEL });
  } catch (error) {
    if (error?.message === "Rate-limit service is not configured") {
      return send(res, 503, { error: "Backend rate limiting is not configured" });
    }
    return send(res, 502, { error: "Could not reach the AI service. Please try again." });
  }
}
