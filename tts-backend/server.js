import { createServer } from "node:http";

const port = Number(process.env.PORT || 8080);
const apiKey = process.env.GOOGLE_TTS_API_KEY;
const allowedOrigin = process.env.ALLOWED_ORIGIN || "";
const maxTextLength = 5000;
const maxRequestsPerMinute = 20;
const requestCounts = new Map();
const languageCodes = new Set(["id-ID", "en-US", "en-GB", "ja-JP", "ko-KR"]);
const genderValues = new Set(["male", "female", "default"]);

setInterval(() => {
  const cutoff = Date.now() - 60_000;
  for (const [clientKey, entry] of requestCounts) {
    if (entry.startedAt < cutoff) requestCounts.delete(clientKey);
  }
}, 60_000).unref();

function sendJson(response, status, body, origin) {
  if (origin && origin === allowedOrigin) {
    response.setHeader("Access-Control-Allow-Origin", allowedOrigin);
    response.setHeader("Vary", "Origin");
  }
  response.writeHead(status, { "Content-Type": "application/json; charset=utf-8" });
  response.end(JSON.stringify(body));
}

function getClientKey(request) {
  return request.socket.remoteAddress || "unknown";
}

function rateLimited(clientKey) {
  const now = Date.now();
  const existing = requestCounts.get(clientKey);
  if (!existing || now - existing.startedAt >= 60_000) {
    requestCounts.set(clientKey, { startedAt: now, count: 1 });
    return false;
  }
  existing.count += 1;
  return existing.count > maxRequestsPerMinute;
}

async function readJson(request) {
  const chunks = [];
  let size = 0;
  for await (const chunk of request) {
    size += chunk.length;
    if (size > 16_384) {
      const error = new Error("Ukuran permintaan terlalu besar.");
      error.status = 413;
      throw error;
    }
    chunks.push(chunk);
  }

  try {
    return JSON.parse(Buffer.concat(chunks).toString("utf8"));
  } catch {
    const error = new Error("Format permintaan tidak valid.");
    error.status = 400;
    throw error;
  }
}

const server = createServer(async (request, response) => {
  const origin = request.headers.origin || "";
  const path = new URL(request.url || "/", "http://localhost").pathname;

  if (request.method === "OPTIONS") {
    if (origin && origin !== allowedOrigin) {
      response.writeHead(403);
      response.end();
      return;
    }
    response.writeHead(204, {
      "Access-Control-Allow-Origin": allowedOrigin,
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type",
      "Access-Control-Max-Age": "600",
      Vary: "Origin"
    });
    response.end();
    return;
  }

  if (request.method === "GET" && path === "/health") {
    response.writeHead(200, { "Content-Type": "text/plain; charset=utf-8" });
    response.end("ok");
    return;
  }

  if (request.method !== "POST" || path !== "/synthesize") {
    sendJson(response, 404, { error: "Endpoint tidak ditemukan." }, origin);
    return;
  }

  if (origin && origin !== allowedOrigin) {
    sendJson(response, 403, { error: "Origin tidak diizinkan." }, origin);
    return;
  }

  if (rateLimited(getClientKey(request))) {
    sendJson(response, 429, { error: "Terlalu banyak permintaan. Coba lagi satu menit lagi." }, origin);
    return;
  }

  if (!apiKey) {
    sendJson(response, 503, { error: "Backend TTS belum dikonfigurasi." }, origin);
    return;
  }

  try {
    const body = await readJson(request);
    if (!body || typeof body !== "object" || Array.isArray(body)) {
      sendJson(response, 400, { error: "Format permintaan tidak valid." }, origin);
      return;
    }
    const text = typeof body.text === "string" ? body.text.trim() : "";
    const languageCode = body.languageCode;
    const gender = body.gender;
    const speakingRate = Number(body.speakingRate);

    if (!text || text.length > maxTextLength) {
      sendJson(response, 400, { error: `Teks harus berisi 1-${maxTextLength} karakter.` }, origin);
      return;
    }
    if (!languageCodes.has(languageCode) || !genderValues.has(gender)) {
      sendJson(response, 400, { error: "Bahasa atau karakter suara tidak didukung." }, origin);
      return;
    }
    if (!Number.isFinite(speakingRate) || speakingRate < 0.25 || speakingRate > 2) {
      sendJson(response, 400, { error: "Kecepatan harus antara 0,25 dan 2." }, origin);
      return;
    }

    const googleResponse = await fetch(
      `https://texttospeech.googleapis.com/v1/text:synthesize?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          input: { text },
          voice: {
            languageCode,
            ssmlGender: gender === "default" ? "NEUTRAL" : gender.toUpperCase()
          },
          audioConfig: {
            audioEncoding: "MP3",
            speakingRate
          }
        }),
        signal: AbortSignal.timeout(30_000)
      }
    );

    if (!googleResponse.ok) {
      const details = await googleResponse.text();
      console.error("Google TTS request failed:", googleResponse.status, details);
      sendJson(response, 502, { error: "Layanan Google TTS gagal membuat audio." }, origin);
      return;
    }

    const result = await googleResponse.json();
    if (typeof result.audioContent !== "string") {
      sendJson(response, 502, { error: "Layanan TTS tidak mengembalikan audio." }, origin);
      return;
    }

    const audio = Buffer.from(result.audioContent, "base64");
    if (origin && origin === allowedOrigin) {
      response.setHeader("Access-Control-Allow-Origin", allowedOrigin);
      response.setHeader("Vary", "Origin");
    }
    response.writeHead(200, {
      "Content-Type": "audio/mpeg",
      "Content-Length": audio.length,
      "Content-Disposition": 'attachment; filename="suara-studio.mp3"',
      "Cache-Control": "no-store"
    });
    response.end(audio);
  } catch (error) {
    if (error.status) {
      sendJson(response, error.status, { error: error.message }, origin);
      return;
    }
    console.error("TTS request error:", error);
    sendJson(response, 500, { error: "Terjadi kesalahan saat membuat audio." }, origin);
  }
});

server.listen(port, "0.0.0.0", () => {
  console.log(`Suara Studio TTS backend listening on port ${port}`);
});
