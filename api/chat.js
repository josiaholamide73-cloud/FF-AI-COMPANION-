export default async function handler(req, res) {
  // Allow the installed app / browser to call this API from a different origin.
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");

  // Browsers send a preflight request before cross-origin JSON POST requests.
  if (req.method === "OPTIONS") {
    return res.status(204).end();
  }

  if (req.method !== "POST") {
    res.setHeader("Allow", "POST, OPTIONS");
    return res.status(405).json({ error: "Method not allowed" });
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return res.status(500).json({ error: "Server is missing GEMINI_API_KEY." });
  }

  const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
  if (!message) {
    return res.status(400).json({ error: "Please provide a message." });
  }
  if (message.length > 1000) {
    return res.status(413).json({ error: "Message is too long. Limit it to 1000 characters." });
  }

  const model = process.env.GEMINI_MODEL || "gemini-3.8-flash";

  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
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

    const data = await response.json();
    if (!response.ok) {
      console.error("Gemini API error:", response.status, data?.error?.message || "Unknown error");
      return res.status(502).json({ error: "Gemini could not answer. Check the model access and API key in Vercel." });
    }

    const reply = data?.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();

    if (!reply) {
      return res.status(502).json({ error: "Gemini returned an empty response. Please try again." });
    }

    return res.status(200).json({ reply });
  } catch (error) {
    console.error("Chat backend error:", error);
    return res.status(500).json({ error: "The chat service encountered an unexpected error." });
  }
}
