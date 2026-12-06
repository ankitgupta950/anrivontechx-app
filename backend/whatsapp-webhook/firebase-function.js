/**
 * Optional Firebase Functions (2nd Gen) Adapter for AnrivonTechX WhatsApp Gateway.
 *
 * Usage:
 *   1. Install `firebase-functions` in your Firebase Functions directory (`npm install firebase-functions`).
 *   2. Copy `index.js` and this file into your `functions/` folder and export `whatsappWebhook`.
 *   3. Store all 4 secrets in Firebase Secret Manager:
 *        firebase functions:secrets:set WHATSAPP_CLOUD_ACCESS_TOKEN
 *        firebase functions:secrets:set WHATSAPP_PHONE_NUMBER_ID
 *        firebase functions:secrets:set WHATSAPP_WEBHOOK_VERIFY_TOKEN
 *        firebase functions:secrets:set WHATSAPP_APP_SECRET
 *   4. Deploy: `firebase deploy --only functions:whatsappWebhook`
 */

const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { whatsappGatewayHandler } = require("./index.js");

const whatsappCloudAccessToken = defineSecret("WHATSAPP_CLOUD_ACCESS_TOKEN");
const whatsappPhoneNumberId = defineSecret("WHATSAPP_PHONE_NUMBER_ID");
const whatsappWebhookVerifyToken = defineSecret("WHATSAPP_WEBHOOK_VERIFY_TOKEN");
const whatsappAppSecret = defineSecret("WHATSAPP_APP_SECRET");

exports.whatsappWebhook = onRequest(
  {
    region: "asia-south1",
    maxInstances: 10,
    timeoutSeconds: 30,
    secrets: [
      whatsappCloudAccessToken,
      whatsappPhoneNumberId,
      whatsappWebhookVerifyToken,
      whatsappAppSecret,
    ],
  },
  (req, res) => whatsappGatewayHandler(req, res)
);
