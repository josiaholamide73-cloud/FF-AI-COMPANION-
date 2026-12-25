export default async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", req.headers.origin || "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");

  if (req.method === "OPTIONS") return res.status(204).end();

  if (req.method === "GET") {
    return res.status(200).json({
      ok: true,
      service: "RK Free Fire AI Companion",
      endpoint: "/api/chat",
      method: "POST"
    });
  }

  if (req.method !== "POST") {
    res.setHeader("Allow", "GET, POST, OPTIONS");
    return res.status(405).json({ error: "Method not allowed. Send a POST request to /api/chat." });
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return res.status(500).json({
      error: "Server is missing GEMINI_API_KEY. Add it in Vercel Environment Variables and redeploy."
    });
  }

  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "Please describe the shared screen and give one useful Free Fire coaching tip.";
  const image = req.body?.image && typeof req.body.image.data === "string" ? req.body.image : null;
  if (!message && !image) return res.status(400).json({ error: "Please provide a message or screen image." });
  if (image && (!/^image\/(jpeg|png|webp)$/.test(image.mimeType || "") || image.data.length > 1800000)) return res.status(413).json({ error: "Screen image must be JPEG, PNG or WebP and under 1.3 MB." });
  if (message.length > 1000) {
    return res.status(413).json({ error: "Message is too long. Limit it to 1000 characters." });
  }

  const primaryModel = process.env.GEMINI_MODEL || "gemini-3.8-flash";
  const fallbackModel = process.env.GEMINI_FALLBACK_MODEL || "gemini-3.5-flash-lite";
  const transientStatuses = new Set([429, 500, 502, 503, 504]);

  const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

  async function generateWithRetry(model) {
    let lastStatus = 0;
    let lastMessage = "Google did not return a response.";

    // Three attempts with short exponential backoff for temporary provider overload.
    for (let attempt = 0; attempt < 3; attempt++) {
      try {
        const response = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
          {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              "x-goog-api-key": apiKey
            },
            body: JSON.stringify({
              systemInstruction: {
                parts: [{
                  text: "You are RK, a friendly Free Fire practice coach. You may analyse a user-consented screen image and explain visible content. Do not claim to see anything outside the supplied image. Give safe, fair-play advice about practice, teamwork, game knowledge, and match review. Never suggest cheats, scripts, macros, automation, or bypassing game protections. FORMAT EVERY ANSWER FOR EASY READING ON A PHONE: use a short title when useful; put each main point on its own line; leave a blank line between sections and numbered points; use short paragraphs of 1-3 sentences; use simple bullet points when listing tips. Never squeeze several numbered points into one paragraph. Avoid Markdown symbols such as **, ##, or long unbroken blocks. Keep the wording clear and concise."
                }]
              },
              contents: [{ role: "user", parts: [
                { text: message || "Analyse this shared screen. Describe only what is visible, then give one concise, fair-play coaching suggestion. Do not guess hidden information." },
                ...(image ? [{ inline_data: { mime_type: image.mimeType, data: image.data } }] : [])
              ] }],
              generationConfig: { maxOutputTokens: 500 }
            })
          }
        );

        const data = await response.json().catch(() => ({}));
        if (response.ok) {
          const reply = data?.candidates?.[0]?.content?.parts
            ?.map((part) => part.text || "")
            .join("")
            .trim();
          if (reply) return { reply, model };
          lastStatus = 502;
          lastMessage = "Gemini returned no text.";
        } else {
          lastStatus = response.status;
          lastMessage = data?.error?.message || "Google returned an unspecified error.";
          if (!transientStatuses.has(response.status)) {
            return { error: lastMessage, status: response.status, model };
          }
          console.error("Gemini temporary API error:", response.status, lastMessage);
          if (attempt < 2) {
            const retryAfter = Number(response.headers.get("retry-after"));
            const delay = Number.isFinite(retryAfter) && retryAfter > 0
              ? Math.min(retryAfter * 1000, 4000)
              : 600 * (2 ** attempt);
            await wait(delay);
          }
          continue;
        }
      } catch (error) {
        lastStatus = 0;
        lastMessage = error?.message || "Network request failed.";
        console.error("Gemini network error:", lastMessage);
        if (attempt < 2) await wait(600 * (2 ** attempt));
      }
    }

    return { error: lastMessage, status: lastStatus || 502, model };
  }

  try {
    let result = await generateWithRetry(primaryModel);

    // If the primary model remains overloaded, make one bounded attempt sequence
    // against the configured fallback model (defaults to Gemini Flash-Lite).
    if (result.error && transientStatuses.has(result.status) && fallbackModel !== primaryModel) {
      console.warn("Primary Gemini model unavailable; trying fallback:", fallbackModel);
      result = await generateWithRetry(fallbackModel);
    }

    if (result.error) {
      return res.status(502).json({
        error: "Gemini is temporarily unavailable. Please try again shortly.",
        upstreamStatus: result.status,
        details: result.error
      });
    }

    return res.status(200).json({ reply: result.reply, model: result.model });
  } catch (error) {
    console.error("Chat backend error:", error);
    return res.status(500).json({ error: "The chat service could not reach Google. Check the Vercel function logs." });
  }
}
