export default async function handler(req, res) {
  res.setHeader("Access-Control-Allow-Origin", req.headers.origin || "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");

  if (req.method === "OPTIONS") return res.status(204).end();

  // A simple health check makes /api/chat safe to open in a browser.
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

  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  if (!message) return res.status(400).json({ error: "Please provide a message." });
  if (message.length > 1000) {
    return res.status(413).json({ error: "Message is too long. Limit it to 1000 characters." });
  }

  const model = process.env.GEMINI_MODEL || "gemini-3.8-flash";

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
              text: "You are RK, a friendly Free Fire practice coach. Give safe, fair-play advice about practice, teamwork, game knowledge, and match review. Never suggest cheats, scripts, macros, automation, or bypassing game protections. Keep replies clear and concise."
            }]
          },
          contents: [{ role: "user", parts: [{ text: message }] }],
          generationConfig: { maxOutputTokens: 500 }
        })
      }
    );

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      const upstreamMessage = data?.error?.message || "Google returned an unspecified error.";
      console.error("Gemini API error:", response.status, upstreamMessage);
      return res.status(502).json({
        error: "Gemini API rejected the request.",
        upstreamStatus: response.status,
        details: upstreamMessage
      });
    }

    const reply = data?.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();

    if (!reply) {
      console.error("Gemini returned no text:", JSON.stringify(data?.promptFeedback || data?.candidates?.[0]?.finishReason || {}));
      return res.status(502).json({ error: "Gemini returned no text. Please try another message." });
    }

    return res.status(200).json({ reply });
  } catch (error) {
    console.error("Chat backend error:", error);
    return res.status(500).json({ error: "The chat service could not reach Google. Check the Vercel function logs." });
  }
}
