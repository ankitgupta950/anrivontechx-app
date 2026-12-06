# AnrivonTechX WhatsApp Gateway — Production Deployment Guide

Deploy `backend/whatsapp-webhook/index.js` to **Google Cloud Run** (recommended — zero npm dependencies) or **Firebase Functions (2nd Gen)**. Permanent Meta credentials stay exclusively in Google Cloud Secret Manager and are never compiled into the Android APK.

---

## Option A: Deploy to Google Cloud Run (Recommended)

### 1. Authenticate with Google Cloud
```bash
gcloud auth login
gcloud config set project YOUR_FIREBASE_PROJECT_ID
gcloud services enable run.googleapis.com cloudbuild.googleapis.com secretmanager.googleapis.com
```

### 2. Create Server-Only Secrets in Secret Manager
Run each command and paste the real secret value when prompted (never commit secrets to Git):
```bash
printf '%s' 'YOUR_META_PERMANENT_ACCESS_TOKEN' | gcloud secrets create WHATSAPP_CLOUD_ACCESS_TOKEN --data-file=-
printf '%s' 'YOUR_META_PHONE_NUMBER_ID'       | gcloud secrets create WHATSAPP_PHONE_NUMBER_ID --data-file=-
printf '%s' 'YOUR_CUSTOM_WEBHOOK_VERIFY_TOKEN'| gcloud secrets create WHATSAPP_WEBHOOK_VERIFY_TOKEN --data-file=-
printf '%s' 'YOUR_META_APP_SECRET'            | gcloud secrets create WHATSAPP_APP_SECRET --data-file=-
```

### 3. Deploy the Container from `backend/whatsapp-webhook/`
```bash
gcloud run deploy anrivontechx-whatsapp-gateway \
  --source backend/whatsapp-webhook \
  --region asia-south1 \
  --platform managed \
  --allow-unauthenticated \
  --set-env-vars "FIREBASE_PROJECT_ID=YOUR_FIREBASE_PROJECT_ID,ADMIN_EMAILS=ankitgupta97574@gmail.com" \
  --set-secrets "WHATSAPP_CLOUD_ACCESS_TOKEN=WHATSAPP_CLOUD_ACCESS_TOKEN:latest,WHATSAPP_PHONE_NUMBER_ID=WHATSAPP_PHONE_NUMBER_ID:latest,WHATSAPP_WEBHOOK_VERIFY_TOKEN=WHATSAPP_WEBHOOK_VERIFY_TOKEN:latest,WHATSAPP_APP_SECRET=WHATSAPP_APP_SECRET:latest"
```
Copy the live HTTPS Service URL printed at the end (for example, `https://anrivontechx-whatsapp-gateway-xxxx-el.a.run.app`).

*(Note: `--allow-unauthenticated` is required only so Meta's webhook servers and your Android app can reach HTTPS; every `/api/whatsapp/*` admin route strictly verifies a signed Firebase Auth Admin JWT, and `/webhook` strictly verifies Meta's `hub.verify_token` and HMAC-SHA256 `X-Hub-Signature-256`.)*

---

## Option B: Deploy to Firebase Functions (2nd Gen)

1. In your Firebase Functions workspace (`functions/`), install `firebase-functions` (`npm install firebase-functions`).
2. Copy `backend/whatsapp-webhook/index.js` and `backend/whatsapp-webhook/firebase-function.js` into `functions/`.
3. Export `exports.whatsappWebhook = require("./firebase-function").whatsappWebhook;` from `functions/index.js`.
4. Store all 4 secrets in Firebase Secret Manager:
   ```bash
   firebase functions:secrets:set WHATSAPP_CLOUD_ACCESS_TOKEN
   firebase functions:secrets:set WHATSAPP_PHONE_NUMBER_ID
   firebase functions:secrets:set WHATSAPP_WEBHOOK_VERIFY_TOKEN
   firebase functions:secrets:set WHATSAPP_APP_SECRET
   ```
5. Deploy:
   ```bash
   firebase deploy --only functions:whatsappWebhook
   ```

---

## Step 3: Configure Meta Developer Portal Webhook

1. Open **Meta for Developers → Your App → WhatsApp → Configuration → Webhook → Edit**.
2. **Callback URL:** `<YOUR_DEPLOYED_HTTPS_URL>/webhook`
3. **Verify Token:** Exact value you stored in `WHATSAPP_WEBHOOK_VERIFY_TOKEN`.
4. Click **Verify and Save** (Meta calls `GET /webhook` and verifies the constant-time token check).
5. Under **Webhook Fields**, subscribe to **`messages`**.

---

## Step 4: Connect & Verify in the Android App

1. Open the **AnrivonTechX** app signed in as Admin (`ankitgupta97574@gmail.com`).
2. Go to **Admin → WhatsApp AI → Meta Cloud & Webhook**.
3. Paste your live deployed HTTPS URL (without `/webhook`) into **Public HTTPS Backend Gateway URL** and tap **Save Gateway URL**.
4. Tap **Test Backend & Meta API**.
5. Confirm all 4 real checks pass:
   - Backend `/health` reachable
   - Firebase Admin JWT verified
   - All 4 server-side Meta secrets present
   - Live Meta Graph API v21.0 Phone Number verified (`verifiedName`, `displayPhoneNumber`, `qualityRating`)
