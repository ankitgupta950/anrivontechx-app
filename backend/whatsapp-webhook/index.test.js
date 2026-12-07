const { test, before, after } = require("node:test");
const assert = require("node:assert/strict");
const {
  computeMetaSignature,
  verifyMetaSignature,
  handleWebhookVerification,
  parseMetaWebhookPayload,
  enforceAdminClaims,
  createRequestHandler,
  createWhatsAppGatewayServer,
  createRateLimiter,
} = require("./index.js");

const TEST_CONFIG = {
  port: 0,
  accessToken: "EAAG_SERVER_ONLY_SECRET_TOKEN_987654321",
  phoneNumberId: "109876543210987",
  webhookVerifyToken: "anrivon_server_verify_token_abc",
  appSecret: "meta_server_app_secret_xyz",
  firebaseProjectId: "anrivon-test-project",
  adminEmails: ["ankitgupta97574@gmail.com"],
  allowedOrigins: ["https://admin.anrivontechx.com"],
};

const SAMPLE_WEBHOOK_JSON = JSON.stringify({
  object: "whatsapp_business_account",
  entry: [
    {
      id: "1234567890",
      changes: [
        {
          field: "messages",
          value: {
            contacts: [
              { wa_id: "919876543210", profile: { name: "Priya Verma" } },
            ],
            messages: [
              {
                from: "919876543210",
                id: "wamid.HBgMOTE5ODc2NTQzMjEw",
                timestamp: "1733472000",
                type: "text",
                text: { body: "Namaste! Website banwani hai, price kitna hoga?" },
              },
            ],
          },
        },
      ],
    },
  ],
});

let server;
let baseUrl;
let receivedWebhookBatches = [];
let outboundMetaCalls = [];

before(async () => {
  const mockFetch = async (url, init) => {
    outboundMetaCalls.push({ url, method: init?.method, headers: init?.headers, body: init?.body });
    if (String(url).includes("/messages")) {
      return {
        ok: true,
        status: 200,
        json: async () => ({
          messaging_product: "whatsapp",
          messages: [{ id: "wamid.SERVER_DISPATCH_001" }],
        }),
      };
    }
    return {
      ok: true,
      status: 200,
      json: async () => ({
        verified_name: "AnrivonTechX",
        display_phone_number: "+91 95324 66506",
        quality_rating: "GREEN",
      }),
    };
  };

  const mockVerifyToken = async (token) => {
    if (token === "valid-admin-jwt") {
      return enforceAdminClaims(
        { sub: "admin_uid_1", email: "ankitgupta97574@gmail.com", email_verified: true },
        TEST_CONFIG.adminEmails
      );
    }
    if (token === "unverified-admin-jwt") {
      return enforceAdminClaims(
        { sub: "spoof_uid", email: "ankitgupta97574@gmail.com", email_verified: false },
        TEST_CONFIG.adminEmails
      );
    }
    if (token === "client-user-jwt") {
      return enforceAdminClaims(
        { sub: "client_uid_1", email: "client@example.com", email_verified: true },
        TEST_CONFIG.adminEmails
      );
    }
    throw Object.assign(new Error("Invalid authentication token."), { statusCode: 401 });
  };

  server = createWhatsAppGatewayServer({
    config: TEST_CONFIG,
    fetchImpl: mockFetch,
    verifyTokenFn: mockVerifyToken,
    onWebhookEvents: async (events) => {
      receivedWebhookBatches.push(events);
    },
    rateLimiter: createRateLimiter({ windowMs: 60_000, maxRequests: 100 }),
  });

  await new Promise((resolve) => {
    server.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      baseUrl = `http://127.0.0.1:${addr.port}`;
      resolve();
    });
  });
});

after(async () => {
  if (server) {
    await new Promise((resolve) => server.close(resolve));
  }
});

test("GET /health returns liveness with security headers and zero secrets", async () => {
  const res = await fetch(`${baseUrl}/health`);
  assert.equal(res.status, 200);
  assert.equal(res.headers.get("cache-control"), "no-store");
  assert.equal(res.headers.get("x-content-type-options"), "nosniff");
  const text = await res.text();
  assert.ok(!text.includes(TEST_CONFIG.accessToken));
  assert.ok(!text.includes(TEST_CONFIG.appSecret));
  const json = JSON.parse(text);
  assert.equal(json.ok, true);
  assert.equal(json.service, "anrivontechx-whatsapp-gateway");
  assert.equal(json.graphApiVersion, "v21.0");
  assert.ok(typeof json.serverTimestamp === "string" && json.serverTimestamp.length > 10);
});

test("GET /webhook verifies Meta hub.verify_token in constant time and rejects invalid tokens", async () => {
  const okRes = await fetch(
    `${baseUrl}/webhook?hub.mode=subscribe&hub.verify_token=${TEST_CONFIG.webhookVerifyToken}&hub.challenge=challenge_42`
  );
  assert.equal(okRes.status, 200);
  assert.equal(await okRes.text(), "challenge_42");

  const badRes = await fetch(
    `${baseUrl}/webhook?hub.mode=subscribe&hub.verify_token=wrong_token&hub.challenge=challenge_42`
  );
  assert.equal(badRes.status, 403);
});

test("POST /webhook enforces X-Hub-Signature-256 HMAC verification and parses Meta messages", async () => {
  // Missing signature -> 401
  const noSigRes = await fetch(`${baseUrl}/webhook`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: SAMPLE_WEBHOOK_JSON,
  });
  assert.equal(noSigRes.status, 401);

  // Forged signature -> 401
  const forgedRes = await fetch(`${baseUrl}/webhook`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Hub-Signature-256": "sha256=deadbeef",
    },
    body: SAMPLE_WEBHOOK_JSON,
  });
  assert.equal(forgedRes.status, 401);

  // Valid HMAC signature -> 200 + event parsed
  const validSig = computeMetaSignature(SAMPLE_WEBHOOK_JSON, TEST_CONFIG.appSecret);
  assert.equal(verifyMetaSignature(SAMPLE_WEBHOOK_JSON, validSig, TEST_CONFIG.appSecret), true);

  const okRes = await fetch(`${baseUrl}/webhook`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Hub-Signature-256": validSig,
    },
    body: SAMPLE_WEBHOOK_JSON,
  });
  assert.equal(okRes.status, 200);
  const body = await okRes.json();
  assert.equal(body.ok, true);
  assert.equal(body.receivedEvents, 1);
  assert.equal(receivedWebhookBatches.length, 1);
  assert.equal(receivedWebhookBatches[0][0].fromPhoneNumber, "919876543210");
  assert.equal(receivedWebhookBatches[0][0].customerName, "Priya Verma");
});

test("Protected /api/whatsapp/* routes reject unauthenticated, client, and unverified-email callers", async () => {
  const noAuth = await fetch(`${baseUrl}/api/whatsapp/status`);
  assert.equal(noAuth.status, 401);

  const badToken = await fetch(`${baseUrl}/api/whatsapp/status`, {
    headers: { Authorization: "Bearer garbage" },
  });
  assert.equal(badToken.status, 401);

  const nonAdmin = await fetch(`${baseUrl}/api/whatsapp/status`, {
    headers: { Authorization: "Bearer client-user-jwt" },
  });
  assert.equal(nonAdmin.status, 403);

  const unverifiedAdmin = await fetch(`${baseUrl}/api/whatsapp/status`, {
    headers: { Authorization: "Bearer unverified-admin-jwt" },
  });
  assert.equal(unverifiedAdmin.status, 403);
});

test("Verified Admin GET /api/whatsapp/status fetches live Meta profile without ever exposing secrets", async () => {
  const res = await fetch(`${baseUrl}/api/whatsapp/status`, {
    headers: { Authorization: "Bearer valid-admin-jwt" },
  });
  assert.equal(res.status, 200);
  const rawText = await res.text();
  // Critical: zero server secrets may ever appear in any API response
  assert.ok(!rawText.includes(TEST_CONFIG.accessToken));
  assert.ok(!rawText.includes(TEST_CONFIG.appSecret));
  assert.ok(!rawText.includes(TEST_CONFIG.webhookVerifyToken));
  assert.ok(!rawText.includes(TEST_CONFIG.phoneNumberId));

  const data = JSON.parse(rawText);
  assert.equal(data.ok, true);
  assert.equal(data.authenticatedAdmin, "ankitgupta97574@gmail.com");
  assert.equal(data.metaConnected, true);
  assert.equal(data.metaError, "");
  assert.deepEqual(data.missingSecrets, []);
  assert.equal(data.secretsStatus.hasAccessToken, true);
  assert.equal(data.secretsStatus.hasAppSecret, true);
  assert.equal(data.secretsStatus.maskedPhoneNumberId, "••••0987");
  assert.equal(data.metaProfile.verifiedName, "AnrivonTechX");
  assert.equal(data.metaProfile.qualityRating, "GREEN");
});

test("Verified Admin POST /api/whatsapp/messages validates inputs and dispatches server-side via Meta Cloud API", async () => {
  // Invalid phone rejected with 400
  const invalidPhone = await fetch(`${baseUrl}/api/whatsapp/messages`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ toPhoneNumber: "123", bodyText: "Hello" }),
  });
  assert.equal(invalidPhone.status, 400);

  // Empty body rejected with 400
  const emptyBody = await fetch(`${baseUrl}/api/whatsapp/messages`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ toPhoneNumber: "9876543210", bodyText: "   " }),
  });
  assert.equal(emptyBody.status, 400);

  // Valid message succeeds and uses server-side Meta token
  outboundMetaCalls = [];
  const okRes = await fetch(`${baseUrl}/api/whatsapp/messages`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      toPhoneNumber: "9876543210",
      bodyText: "Namaste! Business website starts at ₹4,999.",
    }),
  });
  assert.equal(okRes.status, 200);
  const payload = await okRes.json();
  assert.equal(payload.ok, true);
  assert.equal(payload.metaMessageId, "wamid.SERVER_DISPATCH_001");
  assert.equal(payload.toPhoneNumber, "919876543210");
  assert.equal(outboundMetaCalls.length, 1);
  assert.equal(
    outboundMetaCalls[0].headers.Authorization,
    `Bearer ${TEST_CONFIG.accessToken}`
  );
  assert.ok(outboundMetaCalls[0].url.startsWith("https://graph.facebook.com/v21.0/"));
});

test("Verified Admin POST /api/whatsapp/webhook/verify-test and /ingest run server-side without client secrets", async () => {
  const handshakeRes = await fetch(`${baseUrl}/api/whatsapp/webhook/verify-test`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      type: "handshake",
      mode: "subscribe",
      token: TEST_CONFIG.webhookVerifyToken,
      challenge: "ok_challenge_99",
    }),
  });
  assert.equal(handshakeRes.status, 200);
  const handshakeJson = await handshakeRes.json();
  assert.equal(handshakeJson.verified, true);
  assert.equal(handshakeJson.challenge, "ok_challenge_99");

  const validSig = computeMetaSignature(SAMPLE_WEBHOOK_JSON, TEST_CONFIG.appSecret);
  const ingestRes = await fetch(`${baseUrl}/api/whatsapp/webhook/ingest`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      rawPayload: SAMPLE_WEBHOOK_JSON,
      signatureHeader: validSig,
      verifySignature: true,
    }),
  });
  assert.equal(ingestRes.status, 200);
  const ingestJson = await ingestRes.json();
  assert.equal(ingestJson.ok, true);
  assert.equal(ingestJson.events.length, 1);
  assert.equal(ingestJson.events[0].fromPhoneNumber, "919876543210");

  // Forged signature rejected on server
  const badIngest = await fetch(`${baseUrl}/api/whatsapp/webhook/ingest`, {
    method: "POST",
    headers: {
      Authorization: "Bearer valid-admin-jwt",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      rawPayload: SAMPLE_WEBHOOK_JSON,
      signatureHeader: "sha256=bad000",
      verifySignature: true,
    }),
  });
  assert.equal(badIngest.status, 401);
});

test("Direct helpers parse Meta payload and verify handshake cleanly", () => {
  const res = handleWebhookVerification(
    { "hub.mode": "subscribe", "hub.verify_token": "tok", "hub.challenge": "c1" },
    "tok"
  );
  assert.equal(res.status, 200);
  assert.equal(res.body, "c1");
  const events = parseMetaWebhookPayload(SAMPLE_WEBHOOK_JSON);
  assert.equal(events.length, 1);
});

test("Firebase Functions 2nd Gen req.rawBody Buffer path verifies HMAC-SHA256 and root / webhook mount", async () => {
  const captured = [];
  const handler = createRequestHandler({
    config: TEST_CONFIG,
    onWebhookEvents: async (events) => captured.push(...events),
  });

  // Simulate Firebase Functions GET /?hub.mode=subscribe...
  let getStatus = 0;
  let getBody = "";
  await handler(
    {
      method: "GET",
      url: `/?hub.mode=subscribe&hub.verify_token=${TEST_CONFIG.webhookVerifyToken}&hub.challenge=fb_fn_ok`,
      headers: {},
    },
    {
      setHeader: () => {},
      set statusCode(code) { getStatus = code; },
      end: (chunk) => { getBody = String(chunk || ""); },
    }
  );
  assert.equal(getStatus, 200);
  assert.equal(getBody, "fb_fn_ok");

  // Simulate Firebase Functions POST / with pre-buffered req.rawBody
  const validSig = computeMetaSignature(SAMPLE_WEBHOOK_JSON, TEST_CONFIG.appSecret);
  let postStatus = 0;
  let postBody = "";
  await handler(
    {
      method: "POST",
      url: "/",
      headers: { "x-hub-signature-256": validSig },
      rawBody: Buffer.from(SAMPLE_WEBHOOK_JSON, "utf8"),
    },
    {
      setHeader: () => {},
      set statusCode(code) { postStatus = code; },
      end: (chunk) => { postBody = String(chunk || ""); },
    }
  );
  assert.equal(postStatus, 200);
  const parsed = JSON.parse(postBody);
  assert.equal(parsed.ok, true);
  assert.equal(parsed.receivedEvents, 1);
  assert.equal(captured.length, 1);
});

test("GET /api/whatsapp/status reports real sanitized metaError and metaConnected=false when Meta API rejects token", async () => {
  const failingFetch = async () => ({
    ok: false,
    status: 401,
    json: async () => ({
      error: {
        message: "Error validating access token EAAG_LEAKED_TOKEN_VALUE_1234567890",
        code: 190,
      },
    }),
  });
  const handler = createRequestHandler({
    config: TEST_CONFIG,
    fetchImpl: failingFetch,
    verifyTokenFn: async () => ({
      uid: "admin_1",
      email: "ankitgupta97574@gmail.com",
      emailVerified: true,
    }),
  });

  let statusCode = 0;
  let bodyText = "";
  await handler(
    {
      method: "GET",
      url: "/api/whatsapp/status",
      headers: { authorization: "Bearer test-jwt" },
    },
    {
      setHeader: () => {},
      set statusCode(c) { statusCode = c; },
      end: (chunk) => { bodyText = String(chunk || ""); },
    }
  );

  assert.equal(statusCode, 200);
  assert.ok(!bodyText.includes("EAAG_LEAKED_TOKEN_VALUE_1234567890"));
  const data = JSON.parse(bodyText);
  assert.equal(data.ok, true);
  assert.equal(data.metaConnected, false);
  assert.equal(data.metaProfile, null);
  assert.ok(data.metaError.includes("HTTP 401"));
  assert.ok(data.metaError.includes("[REDACTED]"));
});

test("GET /api/whatsapp/status lists exact missingSecrets and metaConnected=false when secrets are unset", async () => {
  const handler = createRequestHandler({
    config: {
      ...TEST_CONFIG,
      accessToken: "",
      appSecret: "YOUR_META_APP_SECRET",
    },
    verifyTokenFn: async () => ({
      uid: "admin_1",
      email: "ankitgupta97574@gmail.com",
      emailVerified: true,
    }),
  });

  let statusCode = 0;
  let bodyText = "";
  await handler(
    {
      method: "GET",
      url: "/api/whatsapp/status",
      headers: { authorization: "Bearer test-jwt" },
    },
    {
      setHeader: () => {},
      set statusCode(c) { statusCode = c; },
      end: (chunk) => { bodyText = String(chunk || ""); },
    }
  );

  assert.equal(statusCode, 200);
  const data = JSON.parse(bodyText);
  assert.equal(data.ok, true);
  assert.equal(data.metaConnected, false);
  assert.deepEqual(data.missingSecrets, [
    "WHATSAPP_CLOUD_ACCESS_TOKEN",
    "WHATSAPP_APP_SECRET",
  ]);
  assert.ok(data.metaError.includes("WHATSAPP_CLOUD_ACCESS_TOKEN"));
});

test("Mobile (+91) OTP Auth: validates Indian numbers, blocks unconfigured SMS provider (zero demo OTPs), enforces 60s cooldown, 5-attempt lockout, 5m expiry, anti-replay, and mints real RS256 Firebase Custom Tokens", async () => {
  const crypto = require("node:crypto");
  const {
    normalizeIndianMobileNumber,
    deriveDeterministicPhoneUid,
    createOtpAuthEngine,
  } = require("./otp-auth");

  // 1. Indian (+91) mobile number normalization & strict 6-9 series validation
  const norm = normalizeIndianMobileNumber("+91 98765-43210");
  assert.equal(norm.e164, "+919876543210");
  assert.equal(norm.digits10, "9876543210");
  assert.equal(norm.masked, "+91 ••••• •3210");
  assert.equal(deriveDeterministicPhoneUid(norm.digits10), "in91_9876543210");
  assert.throws(() => normalizeIndianMobileNumber("1234567890"), /INVALID_INDIAN_MOBILE|valid 10-digit/);
  assert.throws(() => normalizeIndianMobileNumber("+1 555 234 5678"), /INVALID_INDIAN_MOBILE|valid 10-digit/);

  // 2. Unconfigured SMS provider MUST fail with 503 OTP_PROVIDER_NOT_CONFIGURED (never fake/demo OTP)
  const unconfiguredEngine = createOtpAuthEngine({
    getOtpConfig: () => ({ smsProvider: "", otpHashPepper: "test-pepper", firebaseServiceAccount: null }),
  });
  assert.equal(unconfiguredEngine.getStatus().readyForProductionOtp, false);
  await assert.rejects(
    () => unconfiguredEngine.sendOtp({ phoneNumber: "+919876543210", clientIp: "203.0.113.1" }),
    (err) => err.statusCode === 503 && err.code === "OTP_PROVIDER_NOT_CONFIGURED"
  );

  // 3. Full lifecycle with real ephemeral RSA-2048 keypair (verifying genuine RS256 Firebase Custom Token)
  const { publicKey, privateKey } = crypto.generateKeyPairSync("rsa", {
    modulusLength: 2048,
    publicKeyEncoding: { type: "spki", format: "pem" },
    privateKeyEncoding: { type: "pkcs8", format: "pem" },
  });
  let currentNow = 1_780_000_000_000;
  let lastDispatchedOtp = "";
  const testOtpConfig = {
    smsProvider: "MSG91",
    msg91AuthKey: "real-msg91-key-value",
    msg91TemplateId: "tmpl_anrivon_otp_01",
    otpHashPepper: "unit-test-pepper-32bytes",
    firebaseServiceAccount: {
      clientEmail: "firebase-adminsdk@anrivontechx.iam.gserviceaccount.com",
      privateKey,
      projectId: "anrivontechx",
    },
  };

  const handler = createRequestHandler({
    config: TEST_CONFIG,
    otpConfig: testOtpConfig,
    otpNowFn: () => currentNow,
    smsDispatcher: async ({ phone, otp }) => {
      assert.match(otp, /^\d{6}$/);
      assert.equal(phone.e164.startsWith("+91"), true);
      lastDispatchedOtp = otp;
      return { provider: "MSG91", providerRequestId: "msg91_req_01" };
    },
  });

  async function invokeJson(method, path, bodyObj) {
    let statusCode = 0;
    let bodyText = "";
    const raw = bodyObj ? Buffer.from(JSON.stringify(bodyObj), "utf8") : undefined;
    await handler(
      {
        method,
        url: path,
        headers: {
          "content-type": "application/json",
          "x-forwarded-for": "198.51.100.42",
        },
        rawBody: raw,
      },
      {
        setHeader: () => {},
        set statusCode(c) { statusCode = c; },
        end: (chunk) => { bodyText = String(chunk || ""); },
      }
    );
    return { statusCode, data: JSON.parse(bodyText) };
  }

  // Status reports ready with zero secrets leaked
  const statusRes = await invokeJson("GET", "/api/auth/otp/status");
  assert.equal(statusRes.statusCode, 200);
  assert.equal(statusRes.data.readyForProductionOtp, true);
  assert.equal(statusRes.data.providerName, "MSG91");
  assert.equal(statusRes.data.resendCooldownSeconds, 60);

  // Send OTP succeeds (never returns OTP in JSON)
  const send1 = await invokeJson("POST", "/api/auth/otp/send", { phoneNumber: "+91 98765 43210" });
  assert.equal(send1.statusCode, 200);
  assert.equal(send1.data.ok, true);
  assert.equal(send1.data.otp, undefined);
  assert.equal(send1.data.expiresInSeconds, 300);
  assert.equal(send1.data.resendCooldownSeconds, 60);
  const firstOtp = lastDispatchedOtp;

  // Immediate resend blocked by 60-second cooldown
  currentNow += 15_000;
  const cooldownRes = await invokeJson("POST", "/api/auth/otp/send", { phoneNumber: "9876543210" });
  assert.equal(cooldownRes.statusCode, 429);
  assert.equal(cooldownRes.data.code, "OTP_COOLDOWN_ACTIVE");
  assert.equal(cooldownRes.data.retryAfterSeconds, 45);

  // Wrong OTP decrements remainingAttempts, then 5th wrong attempt locks & invalidates challenge
  const wrongOtp = firstOtp === "123456" ? "654321" : "123456";
  for (let i = 1; i <= 4; i++) {
    const bad = await invokeJson("POST", "/api/auth/otp/verify", {
      challengeId: send1.data.challengeId,
      phoneNumber: "+919876543210",
      otp: wrongOtp,
    });
    assert.equal(bad.statusCode, 401);
    assert.equal(bad.data.code, "OTP_INVALID_CODE");
    assert.equal(bad.data.remainingAttempts, 5 - i);
  }
  const locked = await invokeJson("POST", "/api/auth/otp/verify", {
    challengeId: send1.data.challengeId,
    phoneNumber: "+919876543210",
    otp: wrongOtp,
  });
  assert.equal(locked.statusCode, 429);
  assert.equal(locked.data.code, "OTP_MAX_ATTEMPTS_EXCEEDED");

  // Wait out cooldown -> resend fresh OTP -> test 5-minute expiry
  currentNow += 50_000;
  const send2 = await invokeJson("POST", "/api/auth/otp/send", { phoneNumber: "+919876543210" });
  assert.equal(send2.statusCode, 200);
  const expiredOtp = lastDispatchedOtp;
  currentNow += 301_000; // > 5 minutes
  const expRes = await invokeJson("POST", "/api/auth/otp/verify", {
    challengeId: send2.data.challengeId,
    phoneNumber: "+919876543210",
    otp: expiredOtp,
  });
  assert.equal(expRes.statusCode, 401);
  assert.equal(expRes.data.code, "OTP_EXPIRED");

  // Fresh send -> verify succeeds -> returns real RS256 Firebase Custom Token & auto-registers new user
  const send3 = await invokeJson("POST", "/api/auth/otp/send", { phoneNumber: "+919876543210" });
  assert.equal(send3.statusCode, 200);
  const validOtp = lastDispatchedOtp;
  const verifyOk = await invokeJson("POST", "/api/auth/otp/verify", {
    challengeId: send3.data.challengeId,
    phoneNumber: "+919876543210",
    otp: validOtp,
  });
  assert.equal(verifyOk.statusCode, 200);
  assert.equal(verifyOk.data.ok, true);
  assert.equal(verifyOk.data.uid, "in91_9876543210");
  assert.equal(verifyOk.data.isNewUser, true);
  assert.equal(verifyOk.data.authMethod, "MOBILE_OTP");

  // Cryptographically verify the RS256 Firebase Custom Token signature and payload claims
  const jwtParts = String(verifyOk.data.customToken).split(".");
  assert.equal(jwtParts.length, 3);
  const verifier = crypto.createVerify("RSA-SHA256");
  verifier.update(`${jwtParts[0]}.${jwtParts[1]}`);
  verifier.end();
  const sigBuf = Buffer.from(jwtParts[2].replace(/-/g, "+").replace(/_/g, "/"), "base64");
  assert.equal(verifier.verify(publicKey, sigBuf), true);
  const jwtPayload = JSON.parse(
    Buffer.from(jwtParts[1].replace(/-/g, "+").replace(/_/g, "/"), "base64").toString("utf8")
  );
  assert.equal(jwtPayload.uid, "in91_9876543210");
  assert.equal(jwtPayload.claims.phone_number, "+919876543210");
  assert.equal(jwtPayload.claims.phone_verified, true);
  assert.equal(jwtPayload.claims.auth_method, "MOBILE_OTP");

  // Single-use anti-replay: reusing the same verified OTP MUST fail
  const replayRes = await invokeJson("POST", "/api/auth/otp/verify", {
    challengeId: send3.data.challengeId,
    phoneNumber: "+919876543210",
    otp: validOtp,
  });
  assert.equal(replayRes.statusCode, 401);

  // Returning user login: same phone logs into same UID with isNewUser === false
  currentNow += 65_000;
  const send4 = await invokeJson("POST", "/api/auth/otp/send", { phoneNumber: "+919876543210" });
  assert.equal(send4.statusCode, 200);
  const returningVerify = await invokeJson("POST", "/api/auth/otp/verify", {
    challengeId: send4.data.challengeId,
    phoneNumber: "+919876543210",
    otp: lastDispatchedOtp,
  });
  assert.equal(returningVerify.statusCode, 200);
  assert.equal(returningVerify.data.uid, "in91_9876543210");
  assert.equal(returningVerify.data.isNewUser, false);
});


