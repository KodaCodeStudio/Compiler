import http from "node:http";

const PORT = Number(process.env.PORT || 8080);
const ELY_TOKEN_URL = "https://account.ely.by/api/oauth2/v1/token";
const ELY_INFO_URL = "https://account.ely.by/api/account/v1/info";
const RATE_LIMIT = Math.max(10, Math.min(300, Number(process.env.RATE_LIMIT_PER_MINUTE || 60)));
const requests = new Map();
const WINDOW_MS = 60_000;
const MAX_BODY = 8 * 1024;

function sendJson(res, status, value) {
  const body = Buffer.from(JSON.stringify(value));
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "content-length": body.length,
    "cache-control": "no-store",
    "x-content-type-options": "nosniff",
    "access-control-allow-origin": "*",
  });
  res.end(body);
}
function sendError(res, status, message) { sendJson(res, status, { error: message }); }

function allowedRequest(req, res) {
  const now = Date.now();
  const forwarded = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim();
  const ip = forwarded || req.socket.remoteAddress || "unknown";
  let record = requests.get(ip);
  if (!record || now - record.start >= WINDOW_MS) {
    record = { start: now, count: 0 };
    requests.set(ip, record);
  }
  record.count += 1;
  if (record.count > RATE_LIMIT) {
    sendError(res, 429, "Too many requests. Please try again in a minute.");
    return false;
  }
  if (requests.size > 5000) {
    for (const [key, value] of requests) {
      if (now - value.start >= WINDOW_MS) requests.delete(key);
    }
  }
  return true;
}

async function readJson(req) {
  const chunks = [];
  let total = 0;
  for await (const chunk of req) {
    total += chunk.length;
    if (total > MAX_BODY) throw new Error("Request body is too large.");
    chunks.push(chunk);
  }
  if (!total) return {};
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

function requireElyConfig() {
  const clientId = process.env.ELY_BY_CLIENT_ID;
  const clientSecret = process.env.ELY_BY_CLIENT_SECRET;
  const redirectUri = process.env.ELY_BY_REDIRECT_URI;
  if (!clientId || !clientSecret || !redirectUri) {
    throw new Error("Ely.by OAuth is not configured on the secure service.");
  }
  return { clientId, clientSecret, redirectUri };
}

async function exchangeElyCode(code, redirectUri) {
  const config = requireElyConfig();
  if (redirectUri !== config.redirectUri) throw new Error("Ely.by redirect URI did not match the registered application.");
  const body = new URLSearchParams({
    client_id: config.clientId,
    client_secret: config.clientSecret,
    redirect_uri: config.redirectUri,
    grant_type: "authorization_code",
    code,
  });
  const response = await fetch(ELY_TOKEN_URL, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded", "accept": "application/json" },
    body,
    signal: AbortSignal.timeout(20_000),
  });
  const token = await response.json().catch(() => ({}));
  if (!response.ok || !token.access_token) throw new Error("Ely.by could not complete the sign-in exchange.");
  const infoResponse = await fetch(ELY_INFO_URL, {
    headers: { authorization: `Bearer ${token.access_token}`, accept: "application/json" },
    signal: AbortSignal.timeout(20_000),
  });
  const info = await infoResponse.json().catch(() => ({}));
  if (!infoResponse.ok || !info.uuid || !info.username) throw new Error("Ely.by did not return a valid account profile.");
  return {
    access_token: token.access_token,
    refresh_token: token.refresh_token || null,
    user: { uuid: info.uuid, username: info.username },
  };
}

async function refreshElyToken(refreshToken) {
  const config = requireElyConfig();
  const body = new URLSearchParams({
    client_id: config.clientId,
    client_secret: config.clientSecret,
    scope: "account_info minecraft_server_session offline_access",
    grant_type: "refresh_token",
    refresh_token: refreshToken,
  });
  const response = await fetch(ELY_TOKEN_URL, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded", "accept": "application/json" },
    body,
    signal: AbortSignal.timeout(20_000),
  });
  const token = await response.json().catch(() => ({}));
  if (!response.ok || !token.access_token) throw new Error("Ely.by token refresh failed. Please reconnect your account.");
  return { access_token: token.access_token, refresh_token: token.refresh_token || null };
}

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") {
    res.writeHead(204, {
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET, POST, OPTIONS",
      "access-control-allow-headers": "content-type",
      "access-control-max-age": "600",
    });
    return res.end();
  }
  if (!allowedRequest(req, res)) return;

  const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
  try {
    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { ok: true, service: "MiD secure API" });
    }
    if (req.method === "POST" && url.pathname === "/api/auth/ely/exchange") {
      const body = await readJson(req);
      const code = String(body.code || "");
      const redirectUri = String(body.redirect_uri || "");
      if (code.length < 8 || code.length > 512) return sendError(res, 400, "Invalid Ely.by authorization code.");
      const result = await exchangeElyCode(code, redirectUri);
      return sendJson(res, 200, result);
    }
    if (req.method === "POST" && url.pathname === "/api/auth/ely/refresh") {
      const body = await readJson(req);
      const refreshToken = String(body.refresh_token || "");
      if (refreshToken.length < 12 || refreshToken.length > 512) return sendError(res, 400, "Invalid Ely.by refresh token.");
      const result = await refreshElyToken(refreshToken);
      return sendJson(res, 200, result);
    }
    return sendError(res, 404, "Endpoint not found.");
  } catch (error) {
    const message = String(error?.message || "Request failed.");
    const status = /not configured/i.test(message) ? 503 : 502;
    console.error(`${req.method} ${url.pathname}: ${message}`);
    return sendError(res, status, message);
  }
});
server.listen(PORT, "0.0.0.0", () => console.log(`MiD secure API listening on port ${PORT}`));
for (const signal of ["SIGINT", "SIGTERM"]) {
  process.on(signal, () => server.close(() => process.exit(0)));
}
