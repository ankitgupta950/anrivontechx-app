/**
 * Production Meta WhatsApp Business Cloud API Backend Gateway & 24/7 Webhook Server
 * Company: AnrivonTechX (Founder: Ankit Gupta)
 *
 * Compatible with BOTH:
 *   1. Google Cloud Run (standalone HTTP server listening on `process.env.PORT`)
 *   2. Firebase Functions 2nd Gen / Cloud Functions (`whatsappGatewayHandler(req, res)` + `req.rawBody`)
 *
 * Security Architecture:
 * - Holds ALL permanent Meta credentials exclusively on the server (`process.env` / Secret Manager):
 *     WHATSAPP_CLOUD_ACCESS_TOKEN, WHATSAPP_PHONE_NUMBER_ID,
 *     WHATSAPP_WEBHOOK_VERIFY_TOKEN, WHATSAPP_APP_SECRET
 * - Zero Meta credentials ever leave the server, enter logs, or enter the Android APK.
 * - Authenticates Android Admin calls via Firebase Auth ID Token JWT (RS256 verified
 *   against Google's official X.509 certificates) + verified admin email allowlist.
 * - Verifies Meta Webhook GET handshakes and POST X-Hub-Signature-256 headers using
 *   constant-time HMAC-SHA256 comparisons.
 */

const crypto = require("node:crypto");
const http = require("node:http");
const { URL } = require("node:url");
const {
  createOtpAuthEngine,
  loadOtpConfig,
} = require("./otp-auth");

const GRAPH_API_VERSION = "v21.0";
const GRAPH_API_BASE = `https://graph.facebook.com/${GRAPH_API_VERSION}`;
const GOOGLE_X509_CERTS_URL =
  "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
const DEFAULT_ADMIN_EMAILS = ["ankitgupta97574@gmail.com"];
const MAX_API_BODY_BYTES = 64 * 1024; // 64 KB
const MAX_WEBHOOK_BODY_BYTES = 256 * 1024; // 256 KB
const META_FETCH_TIMEOUT_MS = 15_000;

let cachedCerts = null;
let cachedCertsExpiresAt = 0;

/**
 * Checks whether an environment secret is genuinely configured (not blank or placeholder).
 */
function isConfiguredSecret(value) {
  const clean = String(value || "").trim();
  if (!clean) return false;
  const upper = clean.toUpperCase();
  return (
    !upper.startsWith("YOUR_") &&
    !upper.includes("DEFAULT_VALUE") &&
    !upper.includes("PLACEHOLDER")
  );
}

/**
 * Constant-time UTF-8 string comparison.
 */
function safeTimingEqual(a, b) {
  const bufA = Buffer.from(String(a || ""), "utf8");
  const bufB = Buffer.from(String(b || ""), "utf8");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

/**
 * Computes Meta's HMAC-SHA256 signature header (`sha256=<hex>`).
 */
function computeMetaSignature(rawBodyBuffer, appSecret) {
  const buf = Buffer.isBuffer(rawBodyBuffer)
    ? rawBodyBuffer
    : Buffer.from(String(rawBodyBuffer || ""), "utf8");
  return (
    "sha256=" +
    crypto.createHmac("sha256", String(appSecret)).update(buf).digest("hex")
  );
}

/**
 * Verifies Meta's X-Hub-Signature-256 header using HMAC-SHA256 & constant-time comparison.
 */
function verifyMetaSignature(rawBodyBuffer, signatureHeader, appSecret) {
  if (
    !signatureHeader ||
    !isConfiguredSecret(appSecret) ||
    !String(signatureHeader).startsWith("sha256=")
  ) {
    return false;
  }
  const expected = computeMetaSignature(rawBodyBuffer, appSecret);
  return safeTimingEqual(String(signatureHeader).trim(), expected);
}

/**
 * Handles Meta Webhook GET verification handshake (`hub.mode`, `hub.verify_token`, `hub.challenge`).
 */
function handleWebhookVerification(query, verifyToken) {
  const mode = query && query["hub.mode"];
  const token = query && query["hub.verify_token"];
  const challenge = query && query["hub.challenge"];

  if (!isConfiguredSecret(verifyToken)) {
    return {
      status: 503,
      verified: false,
      body: "Webhook verify token is not configured on the server.",
    };
  }
  if (mode !== "subscribe") {
    return {
      status: 403,
      verified: false,
      body: "Forbidden: invalid hub.mode",
    };
  }
  if (safeTimingEqual(token, verifyToken)) {
    return {
      status: 200,
      verified: true,
      body: String(challenge || ""),
    };
  }
  return {
    status: 403,
    verified: false,
    body: "Forbidden: invalid verify_token",
  };
}

/**
 * Normalizes a WhatsApp E.164 phone number (defaults 10-digit Indian numbers to +91).
 */
function normalizePhoneNumber(raw) {
  const digits = String(raw || "").replace(/\D+/g, "");
  if (digits.length === 10) return `91${digits}`;
  return digits;
}

/**
 * Parses an official Meta WhatsApp Business Cloud API webhook JSON payload
 * into normalized incoming customer message events.
 */
function parseMetaWebhookPayload(rawJson) {
  let root;
  try {
    root = typeof rawJson === "string" ? JSON.parse(rawJson) : rawJson;
  } catch {
    throw new Error("Invalid JSON syntax in Meta webhook payload.");
  }
  if (!root || typeof root !== "object" || !Array.isArray(root.entry)) {
    throw new Error("Webhook JSON missing required 'entry' array.");
  }

  const events = [];
  for (const entry of root.entry) {
    const changes = Array.isArray(entry?.changes) ? entry.changes : [];
    for (const change of changes) {
      const value = change?.value;
      if (!value || typeof value !== "object") continue;

      const contactNames = new Map();
      const contacts = Array.isArray(value.contacts) ? value.contacts : [];
      for (const contact of contacts) {
        const waId = String(contact?.wa_id || "").trim();
        const name = String(contact?.profile?.name || "").trim();
        if (waId && name) contactNames.set(waId, name.slice(0, 100));
      }

      const messages = Array.isArray(value.messages) ? value.messages : [];
      for (const msg of messages) {
        const from = String(msg?.from || "").trim();
        const msgId = String(msg?.id || "").trim().slice(0, 200);
        const tsSec = Number.parseInt(String(msg?.timestamp || "0"), 10) || 0;
        const type = String(msg?.type || "");

        let bodyText = "";
        if (type === "text") {
          bodyText = String(msg?.text?.body || "").trim();
        } else if (type === "button") {
          bodyText = String(msg?.button?.text || "").trim();
        } else if (type === "interactive") {
          bodyText = String(
            msg?.interactive?.button_reply?.title ||
              msg?.interactive?.list_reply?.title ||
              ""
          ).trim();
        }

        const normalizedPhone = normalizePhoneNumber(from);
        if (normalizedPhone.length >= 10 && bodyText) {
          events.push({
            metaMessageId: msgId,
            fromPhoneNumber: normalizedPhone,
            customerName: contactNames.get(from) || "WhatsApp Customer",
            bodyText: bodyText.slice(0, 4096),
            timestampSeconds: tsSec,
          });
        }
      }
    }
  }
  return events;
}

/**
 * Fetches & caches Google's Firebase Auth X.509 signing certificates.
 */
async function getFirebasePublicCerts(fetchImpl = fetch) {
  const now = Date.now();
  if (cachedCerts && now < cachedCertsExpiresAt) {
    return cachedCerts;
  }
  const response = await fetchImpl(GOOGLE_X509_CERTS_URL, {
    method: "GET",
    headers: { Accept: "application/json" },
  });
  if (!response.ok) {
    throw new Error("Unable to fetch Firebase Auth signing certificates.");
  }
  const certs = await response.json();
  const cacheControl = response.headers.get("cache-control") || "";
  const maxAgeMatch = /max-age=(\d+)/i.exec(cacheControl);
  const ttlSec = maxAgeMatch ? Math.min(parseInt(maxAgeMatch[1], 10), 21600) : 3600;
  cachedCerts = certs;
  cachedCertsExpiresAt = now + ttlSec * 1000;
  return certs;
}

function decodeBase64UrlJson(segment) {
  const padded = segment.replace(/-/g, "+").replace(/_/g, "/");
  const jsonStr = Buffer.from(padded, "base64").toString("utf8");
  return JSON.parse(jsonStr);
}

/**
 * Cryptographically verifies a Firebase Auth ID Token (RS256) and enforces verified Admin RBAC.
 */
async function verifyFirebaseAdminToken(idToken, config, fetchImpl = fetch) {
  if (!idToken || typeof idToken !== "string") {
    throw Object.assign(new Error("Missing Bearer ID token."), {
      statusCode: 401,
      code: "UNAUTHORIZED",
    });
  }
  const parts = idToken.split(".");
  if (parts.length !== 3) {
    throw Object.assign(new Error("Malformed authentication token."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }
  const [headerB64, payloadB64, signatureB64] = parts;
  let header;
  let payload;
  try {
    header = decodeBase64UrlJson(headerB64);
    payload = decodeBase64UrlJson(payloadB64);
  } catch {
    throw Object.assign(new Error("Invalid token encoding."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }

  if (header.alg !== "RS256" || !header.kid) {
    throw Object.assign(new Error("Unsupported token algorithm."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }

  const projectId = String(config.firebaseProjectId || "").trim();
  if (!projectId) {
    throw Object.assign(
      new Error("Server FIREBASE_PROJECT_ID environment variable is not configured."),
      { statusCode: 503, code: "SERVER_PROJECT_ID_MISSING" }
    );
  }

  const certs = await getFirebasePublicCerts(fetchImpl);
  const publicCert = certs[header.kid];
  if (!publicCert) {
    throw Object.assign(new Error("Unknown token signing key."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }

  const verifier = crypto.createVerify("RSA-SHA256");
  verifier.update(`${headerB64}.${payloadB64}`);
  verifier.end();
  const sigBuf = Buffer.from(
    signatureB64.replace(/-/g, "+").replace(/_/g, "/"),
    "base64"
  );
  if (!verifier.verify(publicCert, sigBuf)) {
    throw Object.assign(new Error("Invalid token signature."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const expectedIssuer = `https://securetoken.google.com/${projectId}`;
  if (payload.iss !== expectedIssuer || payload.aud !== projectId) {
    throw Object.assign(
      new Error("Firebase ID token project mismatch. Verify FIREBASE_PROJECT_ID on the server."),
      { statusCode: 401, code: "PROJECT_MISMATCH" }
    );
  }
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) {
    throw Object.assign(new Error("Authentication token has expired. Sign in again."), {
      statusCode: 401,
      code: "TOKEN_EXPIRED",
    });
  }
  if (typeof payload.iat !== "number" || payload.iat > nowSec + 300) {
    throw Object.assign(new Error("Invalid token issue timestamp."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }
  if (!payload.sub || typeof payload.sub !== "string") {
    throw Object.assign(new Error("Token missing subject."), {
      statusCode: 401,
      code: "INVALID_TOKEN",
    });
  }

  return enforceAdminClaims(payload, config.adminEmails);
}

/**
 * Enforces verified email + Admin RBAC allowlist on decoded Firebase Auth claims.
 */
function enforceAdminClaims(claims, adminEmails = DEFAULT_ADMIN_EMAILS) {
  const email = String(claims?.email || "").trim().toLowerCase();
  const verified = claims?.email_verified === true;
  const allowlist = new Set(
    (adminEmails || DEFAULT_ADMIN_EMAILS)
      .map((e) => String(e || "").trim().toLowerCase())
      .filter(Boolean)
  );
  if (!verified || !email || !allowlist.has(email)) {
    throw Object.assign(
      new Error("Forbidden: Verified AnrivonTechX Admin privileges are required."),
      { statusCode: 403, code: "ADMIN_REQUIRED" }
    );
  }
  return {
    uid: String(claims.sub || claims.uid || ""),
    email,
    emailVerified: true,
  };
}

/**
 * Fetches live WhatsApp Business Phone profile from Meta Graph API v21.0 (server-side only).
 */
async function fetchMetaPhoneProfile(
  { accessToken, phoneNumberId },
  fetchImpl = fetch
) {
  if (!isConfiguredSecret(accessToken) || !isConfiguredSecret(phoneNumberId)) {
    throw Object.assign(
      new Error(
        "Server Meta WhatsApp credentials are not configured (WHATSAPP_CLOUD_ACCESS_TOKEN / WHATSAPP_PHONE_NUMBER_ID)."
      ),
      { statusCode: 503, code: "META_NOT_CONFIGURED" }
    );
  }
  const cleanPhoneId = String(phoneNumberId).trim();
  if (!/^\d{5,30}$/.test(cleanPhoneId)) {
    throw Object.assign(
      new Error("Server WHATSAPP_PHONE_NUMBER_ID must be a numeric Meta Phone Number ID."),
      { statusCode: 500, code: "INVALID_SERVER_CONFIG" }
    );
  }

  const endpoint = `${GRAPH_API_BASE}/${encodeURIComponent(
    cleanPhoneId
  )}?fields=verified_name,display_phone_number,quality_rating`;

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), META_FETCH_TIMEOUT_MS);
  try {
    const response = await fetchImpl(endpoint, {
      method: "GET",
      headers: {
        Authorization: `Bearer ${accessToken.trim()}`,
        Accept: "application/json",
      },
      signal: controller.signal,
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw Object.assign(
        new Error(sanitizeMetaError(payload, response.status)),
        { statusCode: 502, code: "META_UPSTREAM_ERROR" }
      );
    }
    return {
      maskedPhoneNumberId: maskId(cleanPhoneId),
      verifiedName: String(payload.verified_name || "AnrivonTechX"),
      displayPhoneNumber: String(payload.display_phone_number || ""),
      qualityRating: String(payload.quality_rating || "UNKNOWN"),
    };
  } finally {
    clearTimeout(timeout);
  }
}

/**
 * Sends a text message through the official Meta WhatsApp Business Cloud API v21.0 (server-side only).
 */
async function sendWhatsAppCloudMessage(
  { accessToken, phoneNumberId, toPhoneNumber, bodyText },
  fetchImpl = fetch
) {
  if (!isConfiguredSecret(accessToken) || !isConfiguredSecret(phoneNumberId)) {
    throw Object.assign(
      new Error(
        "Server Meta WhatsApp credentials are not configured. Set WHATSAPP_CLOUD_ACCESS_TOKEN and WHATSAPP_PHONE_NUMBER_ID on the backend server."
      ),
      { statusCode: 503, code: "META_NOT_CONFIGURED" }
    );
  }
  const cleanPhoneId = String(phoneNumberId).trim();
  if (!/^\d{5,30}$/.test(cleanPhoneId)) {
    throw Object.assign(
      new Error("Server WHATSAPP_PHONE_NUMBER_ID must be a numeric Meta Phone Number ID."),
      { statusCode: 500, code: "INVALID_SERVER_CONFIG" }
    );
  }

  const normalizedTo = normalizePhoneNumber(toPhoneNumber);
  if (!/^\d{10,15}$/.test(normalizedTo)) {
    throw Object.assign(
      new Error("Invalid recipient WhatsApp phone number (expected 10–15 E.164 digits)."),
      { statusCode: 400, code: "INVALID_PHONE" }
    );
  }
  const cleanBody = String(bodyText || "").trim();
  if (!cleanBody || cleanBody.length > 4096) {
    throw Object.assign(
      new Error("Message body must be between 1 and 4096 characters."),
      { statusCode: 400, code: "INVALID_BODY" }
    );
  }

  const endpoint = `${GRAPH_API_BASE}/${encodeURIComponent(
    cleanPhoneId
  )}/messages`;

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), META_FETCH_TIMEOUT_MS);
  try {
    const response = await fetchImpl(endpoint, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken.trim()}`,
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify({
        messaging_product: "whatsapp",
        recipient_type: "individual",
        to: normalizedTo,
        type: "text",
        text: {
          preview_url: false,
          body: cleanBody,
        },
      }),
      signal: controller.signal,
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw Object.assign(
        new Error(sanitizeMetaError(payload, response.status)),
        { statusCode: 502, code: "META_UPSTREAM_ERROR" }
      );
    }
    const metaMessageId = String(payload?.messages?.[0]?.id || "");
    return {
      ok: true,
      metaMessageId,
      toPhoneNumber: normalizedTo,
    };
  } finally {
    clearTimeout(timeout);
  }
}

function maskId(rawId) {
  const s = String(rawId || "").trim();
  if (!isConfiguredSecret(s)) return "Not Configured";
  if (s.length <= 4) return "Configured";
  return `••••${s.slice(-4)}`;
}

/**
 * Strips any potential token echoes or stack details from Meta API errors.
 */
function sanitizeMetaError(payload, httpStatus) {
  const errCode = payload?.error?.code;
  const rawMsg = String(payload?.error?.message || "")
    .replace(/Bearer\s+[A-Za-z0-9._-]+/gi, "Bearer [REDACTED]")
    .replace(/EAA[A-Za-z0-9._-]{10,}/g, "[REDACTED]")
    .slice(0, 240);
  if (rawMsg) {
    const codeSuffix = errCode ? `, code ${errCode}` : "";
    return `Meta Cloud API Error (HTTP ${httpStatus}${codeSuffix}): ${rawMsg}`;
  }
  return `Meta Cloud API returned HTTP ${httpStatus}`;
}

/**
 * Loads server-only configuration from `process.env`.
 */
function loadServerConfig(env = process.env) {
  const adminEmailsRaw = String(
    env.ADMIN_EMAILS || DEFAULT_ADMIN_EMAILS.join(",")
  );
  const allowedOriginsRaw = String(env.ALLOWED_ORIGINS || "");
  return {
    port: Number.parseInt(String(env.PORT || "8080"), 10) || 8080,
    accessToken: String(env.WHATSAPP_CLOUD_ACCESS_TOKEN || "").trim(),
    phoneNumberId: String(env.WHATSAPP_PHONE_NUMBER_ID || "").trim(),
    webhookVerifyToken: String(env.WHATSAPP_WEBHOOK_VERIFY_TOKEN || "").trim(),
    appSecret: String(env.WHATSAPP_APP_SECRET || "").trim(),
    firebaseProjectId: String(
      env.FIREBASE_PROJECT_ID || env.GCLOUD_PROJECT || env.GOOGLE_CLOUD_PROJECT || ""
    ).trim(),
    adminEmails: adminEmailsRaw
      .split(",")
      .map((s) => s.trim().toLowerCase())
      .filter(Boolean),
    allowedOrigins: allowedOriginsRaw
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean),
  };
}

/**
 * Sliding-window in-memory rate limiter for protected API routes.
 */
function createRateLimiter({ windowMs = 60_000, maxRequests = 60 } = {}) {
  const buckets = new Map();
  return function checkLimit(key) {
    const now = Date.now();
    const list = (buckets.get(key) || []).filter((ts) => now - ts < windowMs);
    if (list.length >= maxRequests) {
      buckets.set(key, list);
      return false;
    }
    list.push(now);
    buckets.set(key, list);
    return true;
  };
}

/**
 * Reads raw request body bytes, supporting BOTH:
 * - Firebase Functions / Cloud Functions (which populate `req.rawBody` Buffer ahead of time)
 * - Standalone Node.js / Cloud Run HTTP streams
 */
function readRequestBody(req, maxBytes) {
  if (Buffer.isBuffer(req.rawBody)) {
    if (req.rawBody.length > maxBytes) {
      return Promise.reject(
        Object.assign(new Error("Request payload exceeds maximum allowed size."), {
          statusCode: 413,
          code: "PAYLOAD_TOO_LARGE",
        })
      );
    }
    return Promise.resolve(req.rawBody);
  }
  if (typeof req.rawBody === "string") {
    const buf = Buffer.from(req.rawBody, "utf8");
    if (buf.length > maxBytes) {
      return Promise.reject(
        Object.assign(new Error("Request payload exceeds maximum allowed size."), {
          statusCode: 413,
          code: "PAYLOAD_TOO_LARGE",
        })
      );
    }
    return Promise.resolve(buf);
  }
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on("data", (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        reject(
          Object.assign(new Error("Request payload exceeds maximum allowed size."), {
            statusCode: 413,
            code: "PAYLOAD_TOO_LARGE",
          })
        );
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", (err) => reject(err));
  });
}

function writeSecurityHeaders(res, reqOrigin, allowedOrigins) {
  res.setHeader("Cache-Control", "no-store");
  res.setHeader("Pragma", "no-cache");
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Referrer-Policy", "no-referrer");
  res.setHeader("X-Frame-Options", "DENY");
  // Strict CORS: never wildcard on authenticated routes
  if (reqOrigin && allowedOrigins.includes(reqOrigin)) {
    res.setHeader("Access-Control-Allow-Origin", reqOrigin);
    res.setHeader("Vary", "Origin");
    res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
    res.setHeader(
      "Access-Control-Allow-Headers",
      "Authorization, Content-Type"
    );
  }
}

function sendJson(res, statusCode, body) {
  res.statusCode = statusCode;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.end(JSON.stringify(body));
}

/**
 * Normalizes pathname across Cloud Run root paths and Firebase Functions mount paths.
 */
function normalizeRoutePath(rawUrl) {
  const parsed = new URL(rawUrl || "/", "http://localhost");
  const clean = parsed.pathname.replace(/\/+$/, "") || "/";
  return { parsedUrl: parsed, pathname: clean };
}

/**
 * Builds the runtime-agnostic `(req, res)` HTTP request handler compatible with:
 * - Google Cloud Run (`http.createServer(handler)`)
 * - Firebase Functions 2nd Gen (`onRequest(..., handler)`)
 */
function createRequestHandler(options = {}) {
  const getConfig = () => options.config || loadServerConfig(process.env);
  const fetchImpl = options.fetchImpl || fetch;
  const onWebhookEvents = options.onWebhookEvents || null;
  const checkRateLimit =
    options.rateLimiter || createRateLimiter({ windowMs: 60_000, maxRequests: 60 });
  const otpEngine =
    options.otpEngine ||
    createOtpAuthEngine({
      getOtpConfig: () => options.otpConfig || loadOtpConfig(process.env),
      fetchImpl,
      ...(options.otpNowFn ? { nowFn: options.otpNowFn } : {}),
      ...(options.smsDispatcher ? { smsDispatcher: options.smsDispatcher } : {}),
    });

  return async function whatsappGatewayHandler(req, res) {
    const config = getConfig();
    const verifyTokenFn =
      options.verifyTokenFn ||
      ((token) => verifyFirebaseAdminToken(token, config, fetchImpl));

    const origin = req.headers.origin;
    writeSecurityHeaders(res, origin, config.allowedOrigins);

    if (req.method === "OPTIONS") {
      res.statusCode = 204;
      res.end();
      return;
    }

    const { parsedUrl, pathname } = normalizeRoutePath(req.url);

    try {
      // 1. Public Liveness Check (zero secrets or internal state)
      if (req.method === "GET" && pathname === "/health") {
        return sendJson(res, 200, {
          ok: true,
          service: "anrivontechx-whatsapp-gateway",
          graphApiVersion: GRAPH_API_VERSION,
          otpAuthSupported: true,
          serverTimestamp: new Date().toISOString(),
        });
      }

      // 1b. Mobile Number (+91) OTP Authentication Endpoints (Rate-limited, zero demo OTPs)
      if (pathname.startsWith("/api/auth/otp")) {
        const forwardedFor = String(req.headers["x-forwarded-for"] || "")
          .split(",")[0]
          .trim();
        const clientIp =
          forwardedFor || req.socket?.remoteAddress || "unknown";

        if (req.method === "GET" && pathname === "/api/auth/otp/status") {
          return sendJson(res, 200, otpEngine.getStatus());
        }

        if (req.method === "POST" && pathname === "/api/auth/otp/send") {
          const rawBuf = await readRequestBody(req, MAX_API_BODY_BYTES);
          let body;
          try {
            body = JSON.parse(rawBuf.toString("utf8"));
          } catch {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_JSON",
              message: "Request body must be valid JSON.",
            });
          }
          const result = await otpEngine.sendOtp({
            phoneNumber: body?.phoneNumber,
            clientIp,
          });
          return sendJson(res, 200, result);
        }

        if (req.method === "POST" && pathname === "/api/auth/otp/verify") {
          const rawBuf = await readRequestBody(req, MAX_API_BODY_BYTES);
          let body;
          try {
            body = JSON.parse(rawBuf.toString("utf8"));
          } catch {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_JSON",
              message: "Request body must be valid JSON.",
            });
          }
          const result = await otpEngine.verifyOtp({
            challengeId: body?.challengeId,
            phoneNumber: body?.phoneNumber,
            otp: body?.otp,
          });
          return sendJson(res, 200, result);
        }

        return sendJson(res, 404, {
          ok: false,
          code: "NOT_FOUND",
          message: "OTP Auth endpoint not found.",
        });
      }

      // 2. Meta Webhook GET Verification Handshake (/webhook or root with hub.mode)
      if (
        req.method === "GET" &&
        (pathname === "/webhook" ||
          (pathname === "/" && parsedUrl.searchParams.has("hub.mode")))
      ) {
        const query = Object.fromEntries(parsedUrl.searchParams.entries());
        const result = handleWebhookVerification(query, config.webhookVerifyToken);
        res.statusCode = result.status;
        res.setHeader("Content-Type", "text/plain; charset=utf-8");
        res.end(result.body);
        return;
      }

      // 3. Meta Webhook POST Event Receiver (/webhook or root with X-Hub-Signature-256)
      if (req.method === "POST" && (pathname === "/webhook" || pathname === "/")) {
        const rawBuf = await readRequestBody(req, MAX_WEBHOOK_BODY_BYTES);
        const signatureHeader = req.headers["x-hub-signature-256"];
        if (!verifyMetaSignature(rawBuf, signatureHeader, config.appSecret)) {
          return sendJson(res, 401, {
            ok: false,
            code: "INVALID_SIGNATURE",
            message: "Webhook rejected: invalid or missing X-Hub-Signature-256.",
          });
        }
        const events = parseMetaWebhookPayload(rawBuf.toString("utf8"));
        if (typeof onWebhookEvents === "function" && events.length > 0) {
          await onWebhookEvents(events);
        }
        return sendJson(res, 200, {
          ok: true,
          receivedEvents: events.length,
        });
      }

      // 4. Protected Admin API Routes (/api/whatsapp/*)
      if (pathname.startsWith("/api/whatsapp/")) {
        const authHeader = String(req.headers.authorization || "");
        const match = /^Bearer\s+(.+)$/i.exec(authHeader);
        if (!match) {
          return sendJson(res, 401, {
            ok: false,
            code: "UNAUTHORIZED",
            message: "Missing Authorization: Bearer <Firebase ID Token> header.",
          });
        }

        const adminUser = await verifyTokenFn(match[1].trim());
        const rateKey = adminUser.uid || req.socket?.remoteAddress || "anon";
        if (!checkRateLimit(rateKey)) {
          return sendJson(res, 429, {
            ok: false,
            code: "RATE_LIMITED",
            message: "Too many WhatsApp API requests. Please wait a moment.",
          });
        }

        // GET /api/whatsapp/status -> Server secret readiness + live Meta Graph API v21.0 check
        if (req.method === "GET" && pathname === "/api/whatsapp/status") {
          const secretsStatus = {
            hasAccessToken: isConfiguredSecret(config.accessToken),
            hasPhoneNumberId: isConfiguredSecret(config.phoneNumberId),
            hasWebhookVerifyToken: isConfiguredSecret(config.webhookVerifyToken),
            hasAppSecret: isConfiguredSecret(config.appSecret),
            maskedPhoneNumberId: maskId(config.phoneNumberId),
          };
          const missingSecrets = [];
          if (!secretsStatus.hasAccessToken) missingSecrets.push("WHATSAPP_CLOUD_ACCESS_TOKEN");
          if (!secretsStatus.hasPhoneNumberId) missingSecrets.push("WHATSAPP_PHONE_NUMBER_ID");
          if (!secretsStatus.hasWebhookVerifyToken) missingSecrets.push("WHATSAPP_WEBHOOK_VERIFY_TOKEN");
          if (!secretsStatus.hasAppSecret) missingSecrets.push("WHATSAPP_APP_SECRET");

          const verifyLive = parsedUrl.searchParams.get("verifyLive") !== "false";
          if (!verifyLive || !secretsStatus.hasAccessToken || !secretsStatus.hasPhoneNumberId) {
            return sendJson(res, 200, {
              ok: true,
              service: "anrivontechx-whatsapp-gateway",
              graphApiVersion: GRAPH_API_VERSION,
              authenticatedAdmin: adminUser.email,
              secretsStatus,
              missingSecrets,
              metaConnected: false,
              metaProfile: null,
              metaError:
                !secretsStatus.hasAccessToken || !secretsStatus.hasPhoneNumberId
                  ? `Missing required server secrets: ${missingSecrets.join(", ")}`
                  : "",
            });
          }

          try {
            const metaProfile = await fetchMetaPhoneProfile(
              {
                accessToken: config.accessToken,
                phoneNumberId: config.phoneNumberId,
              },
              fetchImpl
            );
            return sendJson(res, 200, {
              ok: true,
              service: "anrivontechx-whatsapp-gateway",
              graphApiVersion: GRAPH_API_VERSION,
              authenticatedAdmin: adminUser.email,
              secretsStatus,
              missingSecrets,
              metaConnected: true,
              metaProfile,
              metaError: "",
            });
          } catch (metaErr) {
            return sendJson(res, 200, {
              ok: true,
              service: "anrivontechx-whatsapp-gateway",
              graphApiVersion: GRAPH_API_VERSION,
              authenticatedAdmin: adminUser.email,
              secretsStatus,
              missingSecrets,
              metaConnected: false,
              metaProfile: null,
              metaError: String(metaErr?.message || "Meta Graph API check failed.").slice(0, 260),
            });
          }
        }

        // POST /api/whatsapp/messages -> Server-side Meta Graph API text dispatch
        if (req.method === "POST" && pathname === "/api/whatsapp/messages") {
          const rawBuf = await readRequestBody(req, MAX_API_BODY_BYTES);
          let body;
          try {
            body = JSON.parse(rawBuf.toString("utf8"));
          } catch {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_JSON",
              message: "Request body must be valid JSON.",
            });
          }
          const result = await sendWhatsAppCloudMessage(
            {
              accessToken: config.accessToken,
              phoneNumberId: config.phoneNumberId,
              toPhoneNumber: body?.toPhoneNumber,
              bodyText: body?.bodyText,
            },
            fetchImpl
          );
          return sendJson(res, 200, result);
        }

        // POST /api/whatsapp/webhook/verify-test -> Server-side handshake & HMAC-SHA256 verification
        if (req.method === "POST" && pathname === "/api/whatsapp/webhook/verify-test") {
          const rawBuf = await readRequestBody(req, MAX_API_BODY_BYTES);
          let body;
          try {
            body = JSON.parse(rawBuf.toString("utf8"));
          } catch {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_JSON",
              message: "Request body must be valid JSON.",
            });
          }

          if (body?.type === "signature") {
            const rawPayload = String(body?.rawPayload || "");
            const signatureHeader = String(body?.signatureHeader || "");
            const valid = verifyMetaSignature(
              Buffer.from(rawPayload, "utf8"),
              signatureHeader,
              config.appSecret
            );
            return sendJson(res, 200, {
              ok: true,
              verified: valid,
              reason: valid
                ? "Server verified X-Hub-Signature-256 against WHATSAPP_APP_SECRET."
                : "Signature mismatch or WHATSAPP_APP_SECRET is not configured on the server.",
            });
          }

          const handshake = handleWebhookVerification(
            {
              "hub.mode": body?.mode,
              "hub.verify_token": body?.token,
              "hub.challenge": body?.challenge,
            },
            config.webhookVerifyToken
          );
          return sendJson(res, 200, {
            ok: true,
            verified: handshake.verified,
            challenge: handshake.verified ? handshake.body : "",
            reason: handshake.verified
              ? "Server verified Meta webhook GET handshake."
              : handshake.body,
          });
        }

        // POST /api/whatsapp/webhook/ingest -> Server-side HMAC validation + payload parsing for Admin Hub
        if (req.method === "POST" && pathname === "/api/whatsapp/webhook/ingest") {
          const rawBuf = await readRequestBody(req, MAX_WEBHOOK_BODY_BYTES);
          let body;
          try {
            body = JSON.parse(rawBuf.toString("utf8"));
          } catch {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_JSON",
              message: "Request body must be valid JSON.",
            });
          }
          const rawPayload = String(body?.rawPayload || "");
          if (!rawPayload.trim()) {
            return sendJson(res, 400, {
              ok: false,
              code: "MISSING_PAYLOAD",
              message: "rawPayload is required.",
            });
          }
          const verifySignature = body?.verifySignature !== false;
          if (verifySignature) {
            const sigOk = verifyMetaSignature(
              Buffer.from(rawPayload, "utf8"),
              body?.signatureHeader,
              config.appSecret
            );
            if (!sigOk) {
              return sendJson(res, 401, {
                ok: false,
                code: "INVALID_SIGNATURE",
                message:
                  "Server rejected webhook: X-Hub-Signature-256 verification failed against WHATSAPP_APP_SECRET.",
              });
            }
          }
          let events;
          try {
            events = parseMetaWebhookPayload(rawPayload);
          } catch (err) {
            return sendJson(res, 400, {
              ok: false,
              code: "INVALID_WEBHOOK_JSON",
              message: err.message,
            });
          }
          return sendJson(res, 200, {
            ok: true,
            events,
          });
        }

        return sendJson(res, 404, {
          ok: false,
          code: "NOT_FOUND",
          message: "Endpoint not found.",
        });
      }

      return sendJson(res, 404, {
        ok: false,
        code: "NOT_FOUND",
        message: "Route not found.",
      });
    } catch (err) {
      const statusCode =
        typeof err?.statusCode === "number" && err.statusCode >= 400 && err.statusCode < 600
          ? err.statusCode
          : 500;
      const safeCode = err?.code || (statusCode === 500 ? "INTERNAL_ERROR" : "REQUEST_ERROR");
      const safeMessage =
        statusCode < 500 || err?.code
          ? String(err.message || "Request failed.").slice(0, 300)
          : "Internal server error.";
      if (statusCode >= 500) {
        console.error(`[WhatsAppGateway] ${pathname} failed (${statusCode} / ${safeCode})`);
      }
      const errBody = {
        ok: false,
        code: safeCode,
        message: safeMessage,
      };
      if (typeof err?.retryAfterSeconds === "number") {
        errBody.retryAfterSeconds = err.retryAfterSeconds;
        res.setHeader("Retry-After", String(err.retryAfterSeconds));
      }
      if (typeof err?.remainingAttempts === "number") {
        errBody.remainingAttempts = err.remainingAttempts;
      }
      return sendJson(res, statusCode, errBody);
    }
  };
}

/**
 * Creates a standalone Node.js HTTP server for Google Cloud Run.
 */
function createWhatsAppGatewayServer(options = {}) {
  return http.createServer(createRequestHandler(options));
}

// Default Cloud Run / Firebase Functions runtime-agnostic handler
const whatsappGatewayHandler = createRequestHandler();

// Start HTTP server directly when run on Google Cloud Run or standalone Node.js
if (require.main === module) {
  const cfg = loadServerConfig(process.env);
  const server = createWhatsAppGatewayServer({ config: cfg });
  server.listen(cfg.port, "0.0.0.0", () => {
    console.log(
      `[AnrivonTechX] WhatsApp Cloud API Gateway listening on 0.0.0.0:${cfg.port} (Meta Graph ${GRAPH_API_VERSION})`
    );
  });

  const shutdown = (signal) => {
    console.log(`[AnrivonTechX] Received ${signal}, shutting down WhatsApp Gateway gracefully.`);
    server.close(() => process.exit(0));
  };
  process.on("SIGTERM", () => shutdown("SIGTERM"));
  process.on("SIGINT", () => shutdown("SIGINT"));
}

module.exports = {
  GRAPH_API_VERSION,
  isConfiguredSecret,
  computeMetaSignature,
  verifyMetaSignature,
  handleWebhookVerification,
  normalizePhoneNumber,
  parseMetaWebhookPayload,
  verifyFirebaseAdminToken,
  enforceAdminClaims,
  fetchMetaPhoneProfile,
  sendWhatsAppCloudMessage,
  loadServerConfig,
  createRateLimiter,
  createRequestHandler,
  createWhatsAppGatewayServer,
  whatsappGatewayHandler,
};
