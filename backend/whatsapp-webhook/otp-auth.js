/**
 * Production Indian (+91) Mobile Number OTP Authentication & Real SMS Gateway Module
 * Company: AnrivonTechX (Founder: Ankit Gupta)
 *
 * Security & Production Guarantees:
 * - Zero demo OTPs, zero hardcoded OTPs, zero fake SMS delivery.
 * - Cryptographically secure 6-digit OTP generation via `crypto.randomInt(100000, 1000000)`.
 * - OTPs are NEVER stored in plaintext or logged; stored only as salted `scrypt` hashes
 *   with a server-side pepper and verified with `crypto.timingSafeEqual`.
 * - Enforces:
 *     * Strict Indian (+91) mobile number validation (`^[6-9]\d{9}$`)
 *     * 5-minute OTP expiry (300 seconds)
 *     * 60-second resend cooldown per mobile number
 *     * Max 5 verification attempts per OTP challenge (auto-invalidated on exhaustion)
 *     * Per-phone rate limits (5 / 15 min, 10 / 24 hr) and per-IP rate limits (20 / 15 min)
 *     * Single-use anti-replay invalidation immediately upon successful verification
 * - Real SMS provider integration (server-side credentials ONLY):
 *     * MSG91 (India DLT OTP API v5)
 *     * Twilio (Programmable SMS API)
 *     * Fast2SMS (India DLT / OTP API)
 * - Real Firebase Auth Custom Token (RS256 JWT) minting signed by Firebase Service Account,
 *   producing deterministic UID `in91_<10digits>` so new verified users are auto-registered
 *   and returning users seamlessly log into their existing Firebase & Firestore account.
 */

const crypto = require("node:crypto");

const OTP_EXPIRY_SECONDS = 300; // 5 minutes
const RESEND_COOLDOWN_SECONDS = 60; // 60 seconds
const MAX_VERIFY_ATTEMPTS = 5;
const PHONE_LIMIT_15M = 5;
const PHONE_LIMIT_24H = 10;
const IP_LIMIT_15M = 20;
const WINDOW_15M_MS = 15 * 60 * 1000;
const WINDOW_24H_MS = 24 * 60 * 60 * 1000;
const SMS_FETCH_TIMEOUT_MS = 15_000;
const FIREBASE_CUSTOM_TOKEN_AUD =
  "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit";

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

function base64UrlEncode(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(String(input), "utf8");
  return buf
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

function createHttpError(statusCode, code, message, extra = {}) {
  const err = new Error(message);
  err.statusCode = statusCode;
  err.code = code;
  Object.assign(err, extra);
  return err;
}

/**
 * Validates and normalizes an Indian mobile number (+91, 10 digits starting with 6-9).
 */
function normalizeIndianMobileNumber(rawInput) {
  const stripped = String(rawInput || "").replace(/[\s\-().]+/g, "").trim();
  let digits = stripped.replace(/^\+/, "");
  if (digits.startsWith("91") && digits.length === 12) {
    digits = digits.slice(2);
  } else if (digits.startsWith("0") && digits.length === 11) {
    digits = digits.slice(1);
  }
  if (!/^[6-9]\d{9}$/.test(digits)) {
    throw createHttpError(
      400,
      "INVALID_INDIAN_MOBILE",
      "Enter a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9."
    );
  }
  return {
    digits10: digits,
    digits12: `91${digits}`,
    e164: `+91${digits}`,
    formatted: `+91 ${digits.slice(0, 5)} ${digits.slice(5)}`,
    masked: `+91 ••••• •${digits.slice(-4)}`,
  };
}

/**
 * Deterministic Firebase UID for verified Indian mobile numbers.
 * Guaranteed alphanumeric + underscore (matches Firestore `isValidId`).
 */
function deriveDeterministicPhoneUid(digits10) {
  if (!/^[6-9]\d{9}$/.test(String(digits10 || ""))) {
    throw createHttpError(400, "INVALID_INDIAN_MOBILE", "Invalid Indian mobile number.");
  }
  return `in91_${digits10}`;
}

/**
 * Cryptographically secure 6-digit numeric OTP (100000 - 999999).
 */
function generateSixDigitOtp() {
  return String(crypto.randomInt(100000, 1000000));
}

function hashOtp(otp, saltHex, pepper) {
  const derived = crypto.scryptSync(`${String(otp)}:${String(pepper)}`, saltHex, 32);
  return derived.toString("hex");
}

function verifyOtpHash(otp, saltHex, pepper, expectedHex) {
  const actualBuf = Buffer.from(hashOtp(otp, saltHex, pepper), "hex");
  const expectedBuf = Buffer.from(String(expectedHex || ""), "hex");
  if (actualBuf.length === 0 || actualBuf.length !== expectedBuf.length) {
    return false;
  }
  return crypto.timingSafeEqual(actualBuf, expectedBuf);
}

/**
 * Parses Firebase Service Account credentials from server environment variables.
 * Supports either `FIREBASE_SERVICE_ACCOUNT_JSON` or separate
 * `FIREBASE_SERVICE_ACCOUNT_CLIENT_EMAIL` + `FIREBASE_SERVICE_ACCOUNT_PRIVATE_KEY`.
 */
function parseFirebaseServiceAccount(env = process.env) {
  const rawJson = String(env.FIREBASE_SERVICE_ACCOUNT_JSON || "").trim();
  if (isConfiguredSecret(rawJson)) {
    try {
      const parsed = JSON.parse(rawJson);
      const clientEmail = String(parsed.client_email || "").trim();
      const privateKey = String(parsed.private_key || "")
        .replace(/\\n/g, "\n")
        .trim();
      if (isConfiguredSecret(clientEmail) && privateKey.includes("PRIVATE KEY")) {
        return {
          clientEmail,
          privateKey,
          projectId: String(parsed.project_id || env.FIREBASE_PROJECT_ID || "").trim(),
        };
      }
    } catch {
      // Fall through to individual env vars check
    }
  }
  const clientEmail = String(env.FIREBASE_SERVICE_ACCOUNT_CLIENT_EMAIL || "").trim();
  const privateKey = String(env.FIREBASE_SERVICE_ACCOUNT_PRIVATE_KEY || "")
    .replace(/\\n/g, "\n")
    .trim();
  if (isConfiguredSecret(clientEmail) && privateKey.includes("PRIVATE KEY")) {
    return {
      clientEmail,
      privateKey,
      projectId: String(env.FIREBASE_PROJECT_ID || "").trim(),
    };
  }
  return null;
}

/**
 * Mints an official Firebase Auth Custom Token (RS256 JWT) using the Firebase Service Account.
 * Compatible directly with `FirebaseAuth.getInstance().signInWithCustomToken(token)`.
 */
function mintFirebaseCustomToken({ uid, claims = {}, serviceAccount, nowSeconds }) {
  if (!serviceAccount || !serviceAccount.clientEmail || !serviceAccount.privateKey) {
    throw createHttpError(
      503,
      "FIREBASE_SIGNER_NOT_CONFIGURED",
      "Server Firebase Service Account signing credentials (FIREBASE_SERVICE_ACCOUNT_JSON) are not configured."
    );
  }
  const iat = typeof nowSeconds === "number" ? Math.floor(nowSeconds) : Math.floor(Date.now() / 1000);
  const exp = iat + 3600; // Firebase max custom token TTL is 1 hour
  const header = { alg: "RS256", typ: "JWT" };
  const payload = {
    iss: serviceAccount.clientEmail,
    sub: serviceAccount.clientEmail,
    aud: FIREBASE_CUSTOM_TOKEN_AUD,
    iat,
    exp,
    uid: String(uid),
    claims,
  };
  const signingInput = `${base64UrlEncode(JSON.stringify(header))}.${base64UrlEncode(JSON.stringify(payload))}`;
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(signingInput);
  signer.end();
  const signature = signer.sign(serviceAccount.privateKey);
  return `${signingInput}.${base64UrlEncode(signature)}`;
}

/**
 * Loads server-side OTP Auth & SMS provider configuration from `process.env`.
 */
function loadOtpConfig(env = process.env) {
  const provider = String(env.SMS_PROVIDER || "").trim().toUpperCase();
  const pepperRaw = String(env.OTP_HASH_PEPPER || "").trim();
  // Ephemeral random pepper fallback in memory if OTP_HASH_PEPPER not explicitly set
  const otpHashPepper = isConfiguredSecret(pepperRaw)
    ? pepperRaw
    : crypto.randomBytes(32).toString("hex");

  return {
    smsProvider: provider, // "MSG91" | "TWILIO" | "FAST2SMS"
    otpHashPepper,
    // MSG91 (India DLT OTP API v5)
    msg91AuthKey: String(env.MSG91_AUTH_KEY || "").trim(),
    msg91TemplateId: String(env.MSG91_TEMPLATE_ID || "").trim(),
    // Twilio Programmable SMS
    twilioAccountSid: String(env.TWILIO_ACCOUNT_SID || "").trim(),
    twilioAuthToken: String(env.TWILIO_AUTH_TOKEN || "").trim(),
    twilioFromNumber: String(env.TWILIO_FROM_NUMBER || "").trim(),
    // Fast2SMS (India DLT / OTP API)
    fast2smsApiKey: String(env.FAST2SMS_API_KEY || "").trim(),
    fast2smsSenderId: String(env.FAST2SMS_SENDER_ID || "").trim(),
    fast2smsDltTemplateId: String(env.FAST2SMS_DLT_TEMPLATE_ID || "").trim(),
    // Firebase Service Account for real custom token minting
    firebaseServiceAccount: parseFirebaseServiceAccount(env),
  };
}

/**
 * Detects which real SMS gateway is fully configured on the server.
 */
function resolveActiveSmsProvider(otpConfig) {
  const requested = String(otpConfig?.smsProvider || "").trim().toUpperCase();

  const hasMsg91 =
    isConfiguredSecret(otpConfig?.msg91AuthKey) &&
    isConfiguredSecret(otpConfig?.msg91TemplateId);
  const hasTwilio =
    isConfiguredSecret(otpConfig?.twilioAccountSid) &&
    isConfiguredSecret(otpConfig?.twilioAuthToken) &&
    isConfiguredSecret(otpConfig?.twilioFromNumber);
  const hasFast2Sms = isConfiguredSecret(otpConfig?.fast2smsApiKey);

  if (requested === "MSG91") return hasMsg91 ? "MSG91" : null;
  if (requested === "TWILIO") return hasTwilio ? "TWILIO" : null;
  if (requested === "FAST2SMS") return hasFast2Sms ? "FAST2SMS" : null;

  // Auto-detect if SMS_PROVIDER omitted but credentials for one provider exist
  if (hasMsg91) return "MSG91";
  if (hasTwilio) return "TWILIO";
  if (hasFast2Sms) return "FAST2SMS";
  return null;
}

function sanitizeGatewayError(rawText, providerName, httpStatus) {
  const clean = String(rawText || "")
    .replace(/Basic\s+[A-Za-z0-9+/=]+/gi, "Basic [REDACTED]")
    .replace(/Bearer\s+[A-Za-z0-9._-]+/gi, "Bearer [REDACTED]")
    .slice(0, 220);
  return `${providerName} SMS gateway error (HTTP ${httpStatus})${clean ? `: ${clean}` : ""}`;
}

/**
 * Dispatches a real 6-digit OTP SMS through the configured SMS gateway.
 * NEVER logs the OTP or provider credentials; NEVER simulates SMS delivery.
 */
async function dispatchRealOtpSms({ phone, otp, otpConfig, fetchImpl = fetch }) {
  const activeProvider = resolveActiveSmsProvider(otpConfig);
  if (!activeProvider) {
    throw createHttpError(
      503,
      "OTP_PROVIDER_NOT_CONFIGURED",
      "Real SMS OTP gateway is not configured on the backend server. Configure MSG91, Twilio, or Fast2SMS credentials in server environment secrets."
    );
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), SMS_FETCH_TIMEOUT_MS);

  try {
    if (activeProvider === "MSG91") {
      const url = new URL("https://control.msg91.com/api/v5/otp");
      url.searchParams.set("template_id", otpConfig.msg91TemplateId);
      url.searchParams.set("mobile", phone.digits12);
      url.searchParams.set("otp", otp);
      url.searchParams.set("otp_expiry", String(Math.floor(OTP_EXPIRY_SECONDS / 60)));

      const resp = await fetchImpl(url.toString(), {
        method: "POST",
        headers: {
          authkey: otpConfig.msg91AuthKey,
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          company: "AnrivonTechX",
          otp,
        }),
        signal: controller.signal,
      });
      const text = await resp.text();
      let payload = {};
      try {
        payload = text ? JSON.parse(text) : {};
      } catch {
        payload = {};
      }
      if (!resp.ok || String(payload?.type || "").toLowerCase() === "error") {
        throw createHttpError(
          502,
          "SMS_DELIVERY_FAILED",
          sanitizeGatewayError(payload?.message || text, "MSG91", resp.status)
        );
      }
      return {
        provider: "MSG91",
        providerRequestId: String(payload?.request_id || "sent"),
      };
    }

    if (activeProvider === "TWILIO") {
      const endpoint = `https://api.twilio.com/2010-04-01/Accounts/${encodeURIComponent(
        otpConfig.twilioAccountSid
      )}/Messages.json`;
      const basicAuth = Buffer.from(
        `${otpConfig.twilioAccountSid}:${otpConfig.twilioAuthToken}`,
        "utf8"
      ).toString("base64");
      const formBody = new URLSearchParams({
        To: phone.e164,
        From: otpConfig.twilioFromNumber,
        Body: `Your AnrivonTechX verification code is ${otp}. Valid for 5 minutes. Never share this OTP with anyone.`,
      });

      const resp = await fetchImpl(endpoint, {
        method: "POST",
        headers: {
          Authorization: `Basic ${basicAuth}`,
          "Content-Type": "application/x-www-form-urlencoded",
          Accept: "application/json",
        },
        body: formBody.toString(),
        signal: controller.signal,
      });
      const text = await resp.text();
      let payload = {};
      try {
        payload = text ? JSON.parse(text) : {};
      } catch {
        payload = {};
      }
      if (!resp.ok) {
        throw createHttpError(
          502,
          "SMS_DELIVERY_FAILED",
          sanitizeGatewayError(payload?.message || text, "Twilio", resp.status)
        );
      }
      return {
        provider: "TWILIO",
        providerRequestId: String(payload?.sid || "sent"),
      };
    }

    if (activeProvider === "FAST2SMS") {
      const useDlt =
        isConfiguredSecret(otpConfig.fast2smsSenderId) &&
        isConfiguredSecret(otpConfig.fast2smsDltTemplateId);
      const bodyPayload = useDlt
        ? {
            route: "dlt",
            sender_id: otpConfig.fast2smsSenderId,
            message: otpConfig.fast2smsDltTemplateId,
            variables_values: otp,
            flash: 0,
            numbers: phone.digits10,
          }
        : {
            route: "otp",
            variables_values: otp,
            flash: 0,
            numbers: phone.digits10,
          };

      const resp = await fetchImpl("https://www.fast2sms.com/dev/bulkV2", {
        method: "POST",
        headers: {
          authorization: otpConfig.fast2smsApiKey,
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify(bodyPayload),
        signal: controller.signal,
      });
      const text = await resp.text();
      let payload = {};
      try {
        payload = text ? JSON.parse(text) : {};
      } catch {
        payload = {};
      }
      if (!resp.ok || payload?.return === false) {
        throw createHttpError(
          502,
          "SMS_DELIVERY_FAILED",
          sanitizeGatewayError(payload?.message || text, "Fast2SMS", resp.status)
        );
      }
      return {
        provider: "FAST2SMS",
        providerRequestId: String(payload?.request_id || "sent"),
      };
    }

    throw createHttpError(
      503,
      "OTP_PROVIDER_NOT_CONFIGURED",
      "Unsupported SMS provider configured on the server."
    );
  } catch (err) {
    if (err?.name === "AbortError") {
      throw createHttpError(
        504,
        "SMS_GATEWAY_TIMEOUT",
        `${activeProvider} SMS gateway timed out. Please retry in a moment.`
      );
    }
    throw err;
  } finally {
    clearTimeout(timeout);
  }
}

/**
 * Creates a stateful OTP Auth Engine with:
 * - Hashed challenge storage & automatic cleanup
 * - 60-second resend cooldown
 * - Per-phone (15m & 24h) and per-IP (15m) sliding window rate limits
 * - Max 5 failed verification attempts lockout
 * - Single-use anti-replay verification
 * - Real SMS dispatch + real Firebase Auth Custom Token minting
 */
function createOtpAuthEngine({
  getOtpConfig = () => loadOtpConfig(process.env),
  fetchImpl = fetch,
  nowFn = () => Date.now(),
  smsDispatcher = dispatchRealOtpSms,
} = {}) {
  const activeChallenges = new Map(); // challengeId -> { challengeId, e164, digits10, saltHex, otpHash, createdAt, expiresAt, attempts }
  const latestChallengeByPhone = new Map(); // e164 -> { challengeId, sentAt }
  const phoneSendHistory = new Map(); // e164 -> number[]
  const ipSendHistory = new Map(); // ip -> number[]
  const verifiedPhoneRegistry = new Set(); // e164 (tracks returning accounts within runtime)

  function pruneExpired(now) {
    for (const [id, ch] of activeChallenges.entries()) {
      if (ch.expiresAt <= now) {
        activeChallenges.delete(id);
      }
    }
  }

  function getStatus() {
    const cfg = getOtpConfig();
    const activeProvider = resolveActiveSmsProvider(cfg);
    return {
      ok: true,
      smsProviderConfigured: Boolean(activeProvider),
      providerName: activeProvider || "NOT_CONFIGURED",
      firebaseTokenSignerConfigured: Boolean(cfg.firebaseServiceAccount),
      readyForProductionOtp: Boolean(activeProvider && cfg.firebaseServiceAccount),
      countryCode: "+91",
      otpLength: 6,
      otpExpirySeconds: OTP_EXPIRY_SECONDS,
      resendCooldownSeconds: RESEND_COOLDOWN_SECONDS,
      maxVerifyAttempts: MAX_VERIFY_ATTEMPTS,
    };
  }

  async function sendOtp({ phoneNumber, clientIp = "unknown" }) {
    const now = nowFn();
    pruneExpired(now);

    const phone = normalizeIndianMobileNumber(phoneNumber);
    const cfg = getOtpConfig();

    // Verify both SMS gateway & Firebase token signer are configured BEFORE sending any SMS
    const activeProvider = resolveActiveSmsProvider(cfg);
    if (!activeProvider) {
      throw createHttpError(
        503,
        "OTP_PROVIDER_NOT_CONFIGURED",
        "Real SMS OTP gateway is not configured on the backend server. Configure MSG91, Twilio, or Fast2SMS credentials in server environment secrets."
      );
    }
    if (!cfg.firebaseServiceAccount) {
      throw createHttpError(
        503,
        "FIREBASE_SIGNER_NOT_CONFIGURED",
        "Firebase Service Account signing key (FIREBASE_SERVICE_ACCOUNT_JSON) is not configured on the server."
      );
    }

    // 1. Enforce 60-second resend cooldown per mobile number
    const lastSent = latestChallengeByPhone.get(phone.e164);
    if (lastSent) {
      const elapsedMs = now - lastSent.sentAt;
      const cooldownMs = RESEND_COOLDOWN_SECONDS * 1000;
      if (elapsedMs < cooldownMs) {
        const retryAfterSeconds = Math.max(1, Math.ceil((cooldownMs - elapsedMs) / 1000));
        throw createHttpError(
          429,
          "OTP_COOLDOWN_ACTIVE",
          `Please wait ${retryAfterSeconds} seconds before requesting another OTP.`,
          { retryAfterSeconds }
        );
      }
    }

    // 2. Enforce per-IP sliding window rate limit (20 / 15 min)
    const ipKey = String(clientIp || "unknown").slice(0, 64);
    const ipTimestamps = (ipSendHistory.get(ipKey) || []).filter((ts) => now - ts < WINDOW_15M_MS);
    if (ipTimestamps.length >= IP_LIMIT_15M) {
      const retryAfterSeconds = Math.max(
        1,
        Math.ceil((WINDOW_15M_MS - (now - ipTimestamps[0])) / 1000)
      );
      throw createHttpError(
        429,
        "OTP_IP_RATE_LIMITED",
        "Too many OTP requests from this network. Please try again later.",
        { retryAfterSeconds }
      );
    }

    // 3. Enforce per-phone rolling rate limits (5 / 15 min, 10 / 24 hr)
    const phoneTimestamps24h = (phoneSendHistory.get(phone.e164) || []).filter(
      (ts) => now - ts < WINDOW_24H_MS
    );
    const phoneTimestamps15m = phoneTimestamps24h.filter((ts) => now - ts < WINDOW_15M_MS);
    if (phoneTimestamps15m.length >= PHONE_LIMIT_15M) {
      const retryAfterSeconds = Math.max(
        1,
        Math.ceil((WINDOW_15M_MS - (now - phoneTimestamps15m[0])) / 1000)
      );
      throw createHttpError(
        429,
        "OTP_RATE_LIMITED",
        "Too many OTP requests for this mobile number. Please wait before trying again.",
        { retryAfterSeconds }
      );
    }
    if (phoneTimestamps24h.length >= PHONE_LIMIT_24H) {
      throw createHttpError(
        429,
        "OTP_DAILY_LIMIT_EXCEEDED",
        "Daily OTP request limit reached for this mobile number. Please try again tomorrow.",
        { retryAfterSeconds: 3600 }
      );
    }

    // 4. Generate cryptographic 6-digit OTP and dispatch via real SMS provider
    const otp = generateSixDigitOtp();
    const dispatchResult = await smsDispatcher({
      phone,
      otp,
      otpConfig: cfg,
      fetchImpl,
    });

    // 5. Invalidate any previous challenge for this mobile number so only the newest OTP works
    if (lastSent && activeChallenges.has(lastSent.challengeId)) {
      activeChallenges.delete(lastSent.challengeId);
    }

    // 6. Store ONLY salted scrypt hash (never plaintext OTP)
    const challengeId = `otp_${crypto.randomBytes(16).toString("hex")}`;
    const saltHex = crypto.randomBytes(16).toString("hex");
    const otpHash = hashOtp(otp, saltHex, cfg.otpHashPepper);

    activeChallenges.set(challengeId, {
      challengeId,
      e164: phone.e164,
      digits10: phone.digits10,
      saltHex,
      otpHash,
      createdAt: now,
      expiresAt: now + OTP_EXPIRY_SECONDS * 1000,
      attempts: 0,
    });
    latestChallengeByPhone.set(phone.e164, { challengeId, sentAt: now });

    phoneTimestamps24h.push(now);
    phoneSendHistory.set(phone.e164, phoneTimestamps24h);
    ipTimestamps.push(now);
    ipSendHistory.set(ipKey, ipTimestamps);

    return {
      ok: true,
      challengeId,
      phoneNumber: phone.e164,
      maskedPhone: phone.masked,
      expiresInSeconds: OTP_EXPIRY_SECONDS,
      resendCooldownSeconds: RESEND_COOLDOWN_SECONDS,
      maxAttempts: MAX_VERIFY_ATTEMPTS,
      provider: dispatchResult.provider,
    };
  }

  async function verifyOtp({ challengeId, phoneNumber, otp }) {
    const now = nowFn();
    pruneExpired(now);

    const cleanChallengeId = String(challengeId || "").trim();
    const cleanOtp = String(otp || "").replace(/\s+/g, "");
    const phone = normalizeIndianMobileNumber(phoneNumber);

    if (!cleanChallengeId) {
      throw createHttpError(400, "MISSING_CHALLENGE_ID", "OTP session expired or missing. Please request a new OTP.");
    }
    if (!/^\d{6}$/.test(cleanOtp)) {
      throw createHttpError(400, "INVALID_OTP_FORMAT", "Please enter the valid 6-digit numeric OTP.");
    }

    const challenge = activeChallenges.get(cleanChallengeId);
    if (!challenge || challenge.e164 !== phone.e164) {
      throw createHttpError(
        401,
        "OTP_EXPIRED",
        "This OTP has expired or is no longer active. Please request a new OTP."
      );
    }

    if (challenge.expiresAt <= now) {
      activeChallenges.delete(cleanChallengeId);
      throw createHttpError(
        401,
        "OTP_EXPIRED",
        "This OTP has expired. Please tap Resend OTP to receive a fresh 6-digit code."
      );
    }

    if (challenge.attempts >= MAX_VERIFY_ATTEMPTS) {
      activeChallenges.delete(cleanChallengeId);
      throw createHttpError(
        429,
        "OTP_MAX_ATTEMPTS_EXCEEDED",
        "Maximum verification attempts reached. Please request a new OTP."
      );
    }

    const cfg = getOtpConfig();
    const matched = verifyOtpHash(cleanOtp, challenge.saltHex, cfg.otpHashPepper, challenge.otpHash);
    if (!matched) {
      challenge.attempts += 1;
      const remainingAttempts = Math.max(0, MAX_VERIFY_ATTEMPTS - challenge.attempts);
      if (remainingAttempts === 0) {
        activeChallenges.delete(cleanChallengeId);
        throw createHttpError(
          429,
          "OTP_MAX_ATTEMPTS_EXCEEDED",
          "Maximum verification attempts reached. This OTP has been invalidated — please request a new OTP.",
          { remainingAttempts: 0 }
        );
      }
      throw createHttpError(
        401,
        "OTP_INVALID_CODE",
        `Incorrect OTP. ${remainingAttempts} attempt${remainingAttempts === 1 ? "" : "s"} remaining.`,
        { remainingAttempts }
      );
    }

    // Valid OTP! Immediately delete challenge to guarantee strict single-use anti-replay
    activeChallenges.delete(cleanChallengeId);

    const uid = deriveDeterministicPhoneUid(phone.digits10);
    const isNewUser = !verifiedPhoneRegistry.has(phone.e164);
    verifiedPhoneRegistry.add(phone.e164);

    const customToken = mintFirebaseCustomToken({
      uid,
      claims: {
        phone_number: phone.e164,
        phone_verified: true,
        auth_method: "MOBILE_OTP",
      },
      serviceAccount: cfg.firebaseServiceAccount,
      nowSeconds: Math.floor(now / 1000),
    });

    return {
      ok: true,
      uid,
      phoneNumber: phone.e164,
      formattedPhone: phone.formatted,
      customToken,
      isNewUser,
      authMethod: "MOBILE_OTP",
      sessionExpiresInSeconds: 3600,
    };
  }

  return {
    getStatus,
    sendOtp,
    verifyOtp,
  };
}

module.exports = {
  OTP_EXPIRY_SECONDS,
  RESEND_COOLDOWN_SECONDS,
  MAX_VERIFY_ATTEMPTS,
  normalizeIndianMobileNumber,
  deriveDeterministicPhoneUid,
  generateSixDigitOtp,
  hashOtp,
  verifyOtpHash,
  parseFirebaseServiceAccount,
  mintFirebaseCustomToken,
  loadOtpConfig,
  resolveActiveSmsProvider,
  dispatchRealOtpSms,
  createOtpAuthEngine,
};
