const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_root_001";
const ADMIN_EMAIL = "ankitgupta97574@gmail.com";
const ALICE_UID = "client_alice_123";
const BOB_UID = "client_bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("published", "==", true).get());
  await assertFails(unauthDb.collection("pricing_plans").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("demo_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("quotations").where("userId", "==", ALICE_UID).get());
});

test("Email spoofing attack (unverified admin email) is strictly rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const ts = pastDate();
  await assertFails(
    spoofedDb.collection("products").doc("ERP001").set({
      code: "ERP001",
      name: "School ERP",
      category: "Education",
      tagline: "Smart School ERP",
      description: "Comprehensive school management platform.",
      features: ["Attendance", "Fees"],
      monthlyPrice: 1999,
      annualPrice: 19999,
      oneTimePrice: 9999,
      currency: "INR",
      published: true,
      featured: true,
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(spoofedDb.collection("users").get());
});

test("Client profile: self-create CLIENT succeeds, role escalation & cross-user PII read fail", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@school.org", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.org", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Role escalation attempt blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@school.org",
      companyName: "Oakridge School",
      phone: "+1-555-0101",
      industry: "Education",
      role: "SUPER_ADMIN",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public admin registration attempt blocked
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      email: "alice@school.org",
      role: "SUPER_ADMIN",
      grantedBy: ALICE_UID,
      createdAt: ts,
    })
  );

  // Valid CLIENT profile create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@school.org",
      companyName: "Oakridge School",
      phone: "+1-555-0101",
      industry: "Education",
      role: "CLIENT",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice S. Sharma",
      companyName: "Oakridge International",
      phone: "+1-555-0199",
      industry: "Education",
      updatedAt: pastDate(500),
    })
  );

  // Shadow update with ghost field or role mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read and collection listing blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Products & Pricing catalog: admin CRUD succeeds, client reads published only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@school.org", email_verified: true })
    .firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("products").doc("ERP001").set({
      code: "ERP001",
      name: "School ERP",
      category: "Education",
      tagline: "Complete school automation suite",
      description: "Manages students, teachers, attendance, fees, exams, and results.",
      features: ["Student Management", "Attendance", "Fees Management"],
      monthlyPrice: 2999,
      annualPrice: 29999,
      oneTimePrice: 9999,
      currency: "INR",
      published: true,
      featured: true,
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can create editable INR starting pricing plan
  await assertSucceeds(
    adminDb.collection("pricing_plans").doc("plan_business_web").set({
      name: "Basic Business Website",
      billingCycle: "STARTING_FROM",
      priceInr: 4999,
      currency: "INR",
      subtitle: "Indicative starting price for growing Indian businesses",
      highlights: ["Multi-page responsive website", "WhatsApp & lead enquiry form", "SEO basics"],
      popular: true,
      published: true,
      indicative: true,
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-INR currency is strictly rejected even for admin
  await assertFails(
    adminDb.collection("pricing_plans").doc("plan_usd_invalid").set({
      name: "USD Invalid Plan",
      billingCycle: "MONTHLY",
      priceInr: 4999,
      currency: "USD",
      subtitle: "Should be blocked",
      highlights: ["Invalid currency"],
      popular: false,
      published: true,
      indicative: true,
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client filtered catalog queries succeed
  await assertSucceeds(aliceDb.collection("products").where("published", "==", true).get());
  await assertSucceeds(aliceDb.collection("pricing_plans").where("published", "==", true).get());

  // Unfiltered client catalog query fails (rules are not filters)
  await assertFails(aliceDb.collection("products").get());

  // Client cannot write products or pricing plans
  await assertFails(
    aliceDb.collection("products").doc("ERP001").update({
      monthlyPrice: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("pricing_plans").doc("plan_business_web").delete());
});

test("Demo requests & Support tickets: client lifecycle, terminal locking, and admin management", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@school.org", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.org", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Client creates PENDING demo request (Kotlin-aligned payload, no `id` field)
  await assertSucceeds(
    aliceDb.collection("demo_requests").doc("demo_01").set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@school.org",
      companyName: "Oakridge School",
      phone: "+1-555-0101",
      productName: "School ERP",
      preferredDate: "2026-12-15",
      notes: "Need 800 student seats.",
      status: "PENDING",
      adminNotes: "",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("demo_requests").doc("demo_future").set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@school.org",
      companyName: "Oakridge School",
      phone: "+1-555-0101",
      productName: "School ERP",
      preferredDate: "2026-12-15",
      notes: "",
      status: "PENDING",
      adminNotes: "",
      demoTag: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Client lists own demo requests; unfiltered query fails; cross-user get fails
  await assertSucceeds(aliceDb.collection("demo_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("demo_requests").get());
  await assertFails(bobDb.collection("demo_requests").doc("demo_01").get());

  // Admin lists all demo requests and schedules it
  await assertSucceeds(adminDb.collection("demo_requests").get());
  await assertSucceeds(
    adminDb.collection("demo_requests").doc("demo_01").update({
      status: "SCHEDULED",
      adminNotes: "Confirmed for 11:00 AM UTC via Google Meet.",
      updatedAt: pastDate(500),
    })
  );

  // Client creates OPEN support ticket
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_01").set({
      userId: ALICE_UID,
      clientName: "Alice Sharma",
      clientEmail: "alice@school.org",
      productName: "School ERP",
      subject: "Fee receipt PDF alignment",
      description: "Logo header slightly clips on A5 thermal receipt format.",
      priority: "HIGH",
      status: "OPEN",
      adminReply: "",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin replies & resolves ticket
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_01").update({
      status: "RESOLVED",
      adminReply: "Patched receipt margin template in build 4.2.1.",
      updatedAt: pastDate(500),
    })
  );

  // Client closes own ticket
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_01").update({
      status: "CLOSED",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: client cannot mutate CLOSED ticket
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_01").update({
      status: "OPEN",
      updatedAt: pastDate(100),
    })
  );
});

test("Subscriptions, Invoices & Leads: strict owner read and admin write", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@school.org", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.org", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Admin assigns INR project subscription & invoice to Alice
  await assertSucceeds(
    adminDb.collection("subscriptions").doc("sub_01").set({
      userId: ALICE_UID,
      clientName: "Oakridge School",
      productCode: "WEB001",
      productName: "Business Website + AI Chatbot",
      planName: "Custom Project",
      billingCycle: "PROJECT",
      amountInr: 7998,
      currency: "INR",
      status: "ACTIVE",
      renewalDate: "2027-12-01",
      seatsCount: 5,
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("invoices").doc("inv_01").set({
      userId: ALICE_UID,
      invoiceNumber: "INV-2026-1001",
      clientName: "Oakridge School",
      productName: "Business Website + AI Chatbot",
      amountInr: 7998,
      currency: "INR",
      status: "PAID",
      issuedDate: "2026-12-01",
      dueDate: "2026-12-15",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can read own subscription & invoice; Bob cannot; Alice cannot forge invoices
  await assertSucceeds(aliceDb.collection("subscriptions").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("invoices").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("subscriptions").doc("sub_01").get());
  await assertFails(bobDb.collection("invoices").doc("inv_01").get());
  await assertFails(
    aliceDb.collection("invoices").doc("inv_01").update({
      status: "REFUNDED",
      updatedAt: pastDate(500),
    })
  );

  // Client submits Contact Us lead; Admin updates pipeline status
  await assertSucceeds(
    aliceDb.collection("leads").doc("lead_01").set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      email: "alice@school.org",
      phone: "+1-555-0101",
      company: "Oakridge School",
      subject: "Custom Mobile App Inquiry",
      message: "Looking for a companion parent portal Android and iOS app.",
      source: "CONTACT_FORM",
      status: "NEW",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("leads").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("leads").doc("lead_01").get());
  await assertSucceeds(
    adminDb.collection("leads").doc("lead_01").update({
      status: "QUALIFIED",
      updatedAt: pastDate(400),
    })
  );
});

test("Company social_media settings: admin CRUD & HTTPS guard, client read-only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@school.org", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  const validSocialPayload = {
    instagramUsername: "anrivontechx",
    instagramUrl: "https://instagram.com/anrivontechx",
    instagramVerified: false,
    twitterUsername: "anrivontechx",
    twitterUrl: "https://x.com/anrivontechx",
    twitterVerified: false,
    linkedinUsername: "anrivontechx",
    linkedinUrl: "https://linkedin.com/company/anrivontechx",
    linkedinVerified: false,
    youtubeUsername: "anrivontechx",
    youtubeUrl: "https://youtube.com/@anrivontechx",
    youtubeVerified: false,
    facebookUsername: "anrivontechx",
    facebookUrl: "https://facebook.com/anrivontechx",
    facebookVerified: false,
    whatsappCountryCode: "91",
    whatsappPhone: "9532466506",
    whatsappUrl: "https://wa.me/919532466506",
    whatsappMessage: "Hello AnrivonTechX, I want to know about your software services.",
    whatsappVerified: false,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated read blocked
  await assertFails(unauthDb.collection("company_settings").doc("social_media").get());

  // Non-admin cannot write social media settings
  await assertFails(aliceDb.collection("company_settings").doc("social_media").set(validSocialPayload));

  // Unsafe non-HTTPS scheme rejected even for admin
  await assertFails(
    adminDb.collection("company_settings").doc("social_media").set({
      ...validSocialPayload,
      instagramUrl: "javascript:alert(1)",
    })
  );

  // Admin writes valid social media settings
  await assertSucceeds(adminDb.collection("company_settings").doc("social_media").set(validSocialPayload));

  // Signed-in client can read social_media document, cannot list collection or update
  await assertSucceeds(aliceDb.collection("company_settings").doc("social_media").get());
  await assertFails(aliceDb.collection("company_settings").get());
  await assertFails(
    aliceDb.collection("company_settings").doc("social_media").update({
      instagramVerified: true,
      updatedAt: pastDate(400),
    })
  );

  // Admin updates verified flag & message cleanly
  await assertSucceeds(
    adminDb.collection("company_settings").doc("social_media").update({
      linkedinVerified: true,
      whatsappMessage: "Hello AnrivonTechX, please share ERP demo details.",
      updatedAt: pastDate(300),
    })
  );
});

test("Quotations (INR): client estimate request, owner read, non-INR block, client withdraw, and admin confirmation", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  const validQuotePayload = {
    userId: ALICE_UID,
    clientName: "Alice Sharma",
    clientEmail: "alice@startup.in",
    clientPhone: "+91 9876543210",
    companyName: "Sharma Organics",
    selectedServices: ["Basic Business Website", "AI Chatbot Integration"],
    requirements: "Need a 6-page business site with an AI chatbot for product FAQs.",
    timeline: "2-3 weeks",
    estimatedAmountInr: 7998,
    quotedAmountInr: 0,
    currency: "INR",
    status: "ESTIMATE_REQUESTED",
    adminNotes: "",
    includesExclusionsAck: true,
    createdAt: ts,
    updatedAt: ts,
  };

  // Client creates valid INR indicative estimate request
  await assertSucceeds(aliceDb.collection("quotations").doc("quote_01").set(validQuotePayload));

  // Client cannot forge CONFIRMED_QUOTATION, non-zero quotedAmountInr, or non-INR currency
  await assertFails(
    aliceDb.collection("quotations").doc("quote_forged_status").set({
      ...validQuotePayload,
      status: "CONFIRMED_QUOTATION",
    })
  );
  await assertFails(
    aliceDb.collection("quotations").doc("quote_forged_amount").set({
      ...validQuotePayload,
      quotedAmountInr: 1999,
    })
  );
  await assertFails(
    aliceDb.collection("quotations").doc("quote_forged_currency").set({
      ...validQuotePayload,
      currency: "USD",
    })
  );

  // Owner lists own quotations; unfiltered list and cross-user read blocked
  await assertSucceeds(aliceDb.collection("quotations").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("quotations").get());
  await assertFails(bobDb.collection("quotations").doc("quote_01").get());

  // Admin lists all quotations and confirms final INR quotation
  await assertSucceeds(adminDb.collection("quotations").get());
  await assertSucceeds(
    adminDb.collection("quotations").doc("quote_01").update({
      status: "CONFIRMED_QUOTATION",
      quotedAmountInr: 9500,
      adminNotes: "Confirmed ₹9,500 for 6-page site + AI FAQ bot. Domain/hosting & API usage billed separately.",
      updatedAt: pastDate(500),
    })
  );

  // Client cannot withdraw or edit once admin confirmed the quotation
  await assertFails(
    aliceDb.collection("quotations").doc("quote_01").update({
      status: "DECLINED",
      updatedAt: pastDate(300),
    })
  );

  // Client creates a second quotation request and withdraws it cleanly
  await assertSucceeds(aliceDb.collection("quotations").doc("quote_02").set(validQuotePayload));
  await assertSucceeds(
    aliceDb.collection("quotations").doc("quote_02").update({
      status: "DECLINED",
      updatedAt: pastDate(400),
    })
  );

  // Once DECLINED, client cannot re-open
  await assertFails(
    aliceDb.collection("quotations").doc("quote_02").update({
      status: "ESTIMATE_REQUESTED",
      updatedAt: pastDate(200),
    })
  );
});

test("Projects: admin CRUD, client read/comment (+1 only), delivery sign-off, and cross-user isolation", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  const projectPayload = {
    userId: ALICE_UID,
    clientName: "Alice Sharma",
    title: "Sharma Organics Web & AI Bot",
    serviceType: "E-commerce Website",
    description: "Storefront with INR checkout and AI assistant.",
    status: "IN_PROGRESS",
    progressPercent: 60,
    assignedTeam: ["Rohan Verma", "Ananya Rao"],
    leadAssignee: "Rohan Verma",
    startDate: "2026-12-01",
    estimatedDeliveryDate: "2026-12-25",
    budgetInr: 14999,
    currency: "INR",
    deliveryConfirmedByClient: false,
    milestones: [{ title: "UI Sign-off", dueDate: "2026-12-10", completed: true }],
    tasks: [{ title: "Build catalog", assignee: "Rohan Verma", status: "DONE" }],
    deliverables: [{ name: "Wireframes.pdf", url: "https://anrivontechx.com/docs/wf.pdf", uploadedBy: "Admin", uploadedAt: "2026-12-05" }],
    comments: [{ authorName: "Admin", authorRole: "SUPER_ADMIN", message: "Sprint 1 complete.", createdAt: "2026-12-05" }],
    createdAt: ts,
    updatedAt: ts,
  };

  // Client cannot create a project
  await assertFails(aliceDb.collection("projects").doc("proj_01").set(projectPayload));

  // Admin creates project
  await assertSucceeds(adminDb.collection("projects").doc("proj_01").set(projectPayload));

  // Owner reads own project; Bob blocked; unfiltered query blocked for client
  await assertSucceeds(aliceDb.collection("projects").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("projects").get());
  await assertFails(bobDb.collection("projects").doc("proj_01").get());

  // Client appends exactly 1 comment succeeds
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_01").update({
      comments: [
        ...projectPayload.comments,
        { authorName: "Alice", authorRole: "CLIENT", message: "Looks great!", createdAt: "2026-12-06" },
      ],
      updatedAt: pastDate(500),
    })
  );

  // Client trying to edit budget or add 2 comments at once fails
  await assertFails(
    aliceDb.collection("projects").doc("proj_01").update({
      budgetInr: 1,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("projects").doc("proj_01").update({
      comments: [
        ...projectPayload.comments,
        { authorName: "Alice", authorRole: "CLIENT", message: "One", createdAt: "2026-12-06" },
        { authorName: "Alice", authorRole: "CLIENT", message: "Two", createdAt: "2026-12-06" },
        { authorName: "Alice", authorRole: "CLIENT", message: "Three", createdAt: "2026-12-06" },
      ],
      updatedAt: pastDate(400),
    })
  );

  // Client cannot confirm delivery while still IN_PROGRESS
  await assertFails(
    aliceDb.collection("projects").doc("proj_01").update({
      deliveryConfirmedByClient: true,
      status: "COMPLETED",
      progressPercent: 100,
      updatedAt: pastDate(400),
    })
  );

  // Admin marks project DELIVERED, then client confirms delivery -> COMPLETED (100%)
  await assertSucceeds(
    adminDb.collection("projects").doc("proj_01").update({
      status: "DELIVERED",
      progressPercent: 95,
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_01").update({
      deliveryConfirmedByClient: true,
      status: "COMPLETED",
      progressPercent: 100,
      updatedAt: pastDate(200),
    })
  );
});

test("Employees directory: admin CRUD only, clients blocked", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  const empPayload = {
    fullName: "Rohan Verma",
    email: "rohan@anrivontechx.com",
    phone: "+91 9876543210",
    roleTitle: "Senior Android & Full-Stack Engineer",
    department: "ENGINEERING",
    accessLevel: "STAFF",
    linkedUid: "",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("employees").doc("emp_01").set(empPayload));
  await assertSucceeds(adminDb.collection("employees").doc("emp_01").set(empPayload));
  await assertSucceeds(adminDb.collection("employees").get());
  await assertFails(aliceDb.collection("employees").get());
  await assertFails(aliceDb.collection("employees").doc("emp_01").get());
  await assertSucceeds(adminDb.collection("employees").doc("emp_01").delete());
});

test("Notifications & Broadcasts: admin create, client read own + ALL_CLIENTS, client mark-read only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_alice").set({
      userId: ALICE_UID,
      title: "Invoice INV-2026-1001 Issued",
      body: "GST Tax Invoice generated for your project.",
      category: "INVOICE",
      read: false,
      actionTarget: "INVOICES",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_broadcast").set({
      userId: "ALL_CLIENTS",
      title: "Maintenance Notice",
      body: "Scheduled cloud upgrade this Sunday at 2 AM IST.",
      category: "ANNOUNCEMENT",
      read: false,
      actionTarget: "HOME",
      createdAt: ts,
    })
  );

  // Client cannot create notifications
  await assertFails(
    aliceDb.collection("notifications").doc("notif_fake").set({
      userId: "ALL_CLIENTS",
      title: "Fake Alert",
      body: "Unauthorized broadcast",
      category: "ANNOUNCEMENT",
      read: false,
      actionTarget: "HOME",
      createdAt: ts,
    })
  );

  // Alice queries own + broadcast; Bob cannot read Alice's targeted alert
  await assertSucceeds(
    aliceDb.collection("notifications").where("userId", "in", [ALICE_UID, "ALL_CLIENTS"]).get()
  );
  await assertFails(bobDb.collection("notifications").doc("notif_alice").get());
  await assertSucceeds(bobDb.collection("notifications").doc("notif_broadcast").get());

  // Alice marks own notification read; cannot edit title
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_alice").update({ read: true })
  );
  await assertFails(
    aliceDb.collection("notifications").doc("notif_alice").update({
      title: "Tampered Title",
    })
  );
});

test("Activity logs: append-only creation, admin-only read, strictly immutable (no update/delete)", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("activity_logs").doc("log_client_01").set({
      actorUid: ALICE_UID,
      actorEmail: "alice@startup.in",
      actorRole: "CLIENT",
      action: "CREATE_QUOTATION",
      targetCollection: "quotations",
      targetId: "quote_01",
      summary: "Requested INR estimate",
      createdAt: ts,
    })
  );

  // Client cannot impersonate SUPER_ADMIN in audit log
  await assertFails(
    aliceDb.collection("activity_logs").doc("log_forged").set({
      actorUid: ALICE_UID,
      actorEmail: "alice@startup.in",
      actorRole: "SUPER_ADMIN",
      action: "FAKE_ADMIN_ACTION",
      targetCollection: "users",
      targetId: ALICE_UID,
      summary: "Forged",
      createdAt: ts,
    })
  );

  // Only admin can read audit logs
  await assertSucceeds(adminDb.collection("activity_logs").get());
  await assertFails(aliceDb.collection("activity_logs").get());

  // Immutability: even admin cannot update or delete an activity log
  await assertFails(
    adminDb.collection("activity_logs").doc("log_client_01").update({ summary: "Erased" })
  );
  await assertFails(adminDb.collection("activity_logs").doc("log_client_01").delete());
});

test("Site content CMS, deletion requests, GST invoice fields, and user self-deletion", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@clinic.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  // Site Content CMS: admin writes, client reads, client write blocked
  const sitePayload = {
    heroHeadline: "Building Smart Digital Solutions.",
    heroSubtitle: "Transparent INR web & AI engineering.",
    announcementBanner: "Introductory startup slots open this month.",
    companyLegalName: "ANRIVONTECHX",
    companyGstin: "09ABCDE1234F1Z5",
    companyAddress: "Lucknow, Uttar Pradesh, India",
    supportEmail: "contact@anrivontechx.com",
    supportHours: "Mon-Sat 10 AM - 7 PM IST",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("company_settings").doc("site_content").set(sitePayload));
  await assertSucceeds(adminDb.collection("company_settings").doc("site_content").set(sitePayload));
  await assertSucceeds(aliceDb.collection("company_settings").doc("site_content").get());

  // GST Invoice with full tax & payment metadata
  await assertSucceeds(
    adminDb.collection("invoices").doc("inv_gst_01").set({
      userId: ALICE_UID,
      invoiceNumber: "INV-2026-2001",
      clientName: "Sharma Organics",
      productName: "E-commerce Website",
      amountInr: 11799,
      subtotalInr: 9999,
      gstRatePercent: 18,
      gstAmountInr: 1800,
      sacCode: "998314",
      clientGstin: "27AAAAA0000A1Z5",
      paymentMethod: "UPI",
      paymentReference: "UTR432198765",
      paidAtDate: "2026-12-05",
      receiptNumber: "RCPT-2026-2001",
      refundStatus: "NONE",
      currency: "INR",
      status: "PAID",
      issuedDate: "2026-12-05",
      dueDate: "2026-12-12",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Privacy deletion request: client creates SUBMITTED, admin completes, Bob blocked
  await assertSucceeds(
    aliceDb.collection("deletion_requests").doc("del_01").set({
      userId: ALICE_UID,
      email: "alice@startup.in",
      requestType: "DATA_DELETION",
      reason: "Please purge my old inquiry logs.",
      status: "SUBMITTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("deletion_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("deletion_requests").doc("del_01").get());
  await assertSucceeds(
    adminDb.collection("deletion_requests").doc("del_01").update({
      status: "COMPLETED",
      updatedAt: pastDate(300),
    })
  );

  // User profile consent update + self-service deletion (Google Play compliance)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@startup.in",
      companyName: "Sharma Organics",
      phone: "+91 9876543210",
      industry: "Retail",
      role: "CLIENT",
      accountStatus: "ACTIVE",
      consentAccepted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      consentAccepted: false,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("WhatsApp AI Automation: admin-only isolation, immutable messages, bot settings, knowledge base, and WHATSAPP_AI leads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@startup.in", email_verified: true })
    .firestore();
  const ts = pastDate();

  // 1. Unauthenticated and non-admin clients are strictly blocked from all WhatsApp collections
  await assertFails(unauthDb.collection("whatsapp_conversations").get());
  await assertFails(aliceDb.collection("whatsapp_conversations").get());
  await assertFails(aliceDb.collection("whatsapp_knowledge_base").get());
  await assertFails(aliceDb.collection("company_settings").doc("whatsapp_bot").get());

  // 2. Admin saves WhatsApp Bot Settings cleanly; client write rejected
  const botSettingsPayload = {
    autoReplyEnabled: true,
    autoLeadCapture: true,
    aiPersonality: "PROFESSIONAL_CONSULTANT",
    systemInstructions: "Represent AnrivonTechX founded by Ankit Gupta and quote INR only.",
    supportedLanguages: ["ENGLISH", "HINDI", "HINGLISH"],
    businessHoursEnabled: false,
    businessHoursStart: "09:30",
    businessHoursEnd: "20:00",
    businessTimezone: "Asia/Kolkata",
    afterHoursMessage: "Namaste! We will reply shortly.",
    handoffKeywords: ["human", "agent", "ankit"],
    backendGatewayUrl: "https://whatsapp-gateway.anrivontechx.com",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("company_settings").doc("whatsapp_bot").set(botSettingsPayload));
  await assertFails(
    adminDb.collection("company_settings").doc("whatsapp_bot").set({
      ...botSettingsPayload,
      backendGatewayUrl: "http://insecure.anrivontechx.com",
    })
  );
  await assertSucceeds(adminDb.collection("company_settings").doc("whatsapp_bot").set(botSettingsPayload));
  await assertSucceeds(
    adminDb.collection("company_settings").doc("whatsapp_bot").update({
      autoReplyEnabled: false,
      updatedAt: pastDate(400),
    })
  );

  // 3. Admin creates & updates WhatsApp Conversation; createdAt immutable; client blocked
  const convPayload = {
    phoneNumber: "919876543210",
    customerName: "Rohan Sharma",
    detectedLanguage: "HINGLISH",
    status: "ACTIVE",
    aiAutoReplyEnabled: true,
    unreadCount: 1,
    lastMessagePreview: "Website banwani hai, price kitna hoga?",
    lastMessageRole: "CUSTOMER",
    projectRequirements: "",
    leadCaptured: false,
    linkedLeadId: "",
    aiRepliesCount: 0,
    humanRepliesCount: 0,
    totalResponseLatencyMs: 0,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("whatsapp_conversations").doc("wa_919876543210").set(convPayload));
  await assertSucceeds(adminDb.collection("whatsapp_conversations").doc("wa_919876543210").set(convPayload));
  await assertSucceeds(
    adminDb.collection("whatsapp_conversations").doc("wa_919876543210").update({
      status: "HUMAN_TAKEOVER",
      aiAutoReplyEnabled: false,
      updatedAt: pastDate(300),
    })
  );
  // Mutating createdAt must fail
  await assertFails(
    adminDb.collection("whatsapp_conversations").doc("wa_919876543210").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // 4. WhatsApp messages subcollection: admin create/read/delete allowed, update strictly immutable, client blocked
  const msgPayload = {
    conversationId: "wa_919876543210",
    sender: "AI_BOT",
    body: "Namaste Rohan ji! Business website ₹4,999 se start hoti hai.",
    detectedLanguage: "HINGLISH",
    deliveryStatus: "SENT_META_CLOUD",
    metaMessageId: "wamid.HBgMOTE5ODc2NTQzMjEw",
    responseLatencyMs: 820,
    aiModelUsed: "gemini-4-hydrogen",
    createdAt: ts,
  };
  await assertFails(
    aliceDb
      .collection("whatsapp_conversations")
      .doc("wa_919876543210")
      .collection("messages")
      .doc("msg_01")
      .set(msgPayload)
  );
  await assertSucceeds(
    adminDb
      .collection("whatsapp_conversations")
      .doc("wa_919876543210")
      .collection("messages")
      .doc("msg_01")
      .set(msgPayload)
  );
  await assertFails(
    adminDb
      .collection("whatsapp_conversations")
      .doc("wa_919876543210")
      .collection("messages")
      .doc("msg_01")
      .update({ body: "Tampered message" })
  );

  // 5. WhatsApp Knowledge Base: admin CRUD succeeds, client blocked
  const kbPayload = {
    category: "PRICING_INR",
    question: "What is the starting price for an AI chatbot?",
    answer: "AI Chatbot integration starts at ₹2,999; API usage is billed separately.",
    keywords: ["chatbot", "price", "inr"],
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("whatsapp_knowledge_base").doc("kb_01").set(kbPayload));
  await assertSucceeds(adminDb.collection("whatsapp_knowledge_base").doc("kb_01").set(kbPayload));
  await assertSucceeds(
    adminDb.collection("whatsapp_knowledge_base").doc("kb_01").update({
      active: false,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(adminDb.collection("whatsapp_knowledge_base").doc("kb_01").delete());

  // 6. CRM Lead auto-capture with source = WHATSAPP_AI succeeds for admin
  await assertSucceeds(
    adminDb.collection("leads").doc("lead_wa_01").set({
      userId: ADMIN_UID,
      name: "Rohan Sharma",
      email: "whatsapp-919876543210@anrivontechx.com",
      phone: "+919876543210",
      company: "WhatsApp Business Lead",
      subject: "WhatsApp AI Lead (HINGLISH)",
      message: "Needs a business website and AI WhatsApp chatbot.",
      source: "WHATSAPP_AI",
      status: "NEW",
      adminNotes: "Captured via AnrivonTechX AI WhatsApp Chatbot (wa_919876543210)",
      demoTag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Clean up message & conversation
  await assertSucceeds(
    adminDb
      .collection("whatsapp_conversations")
      .doc("wa_919876543210")
      .collection("messages")
      .doc("msg_01")
      .delete()
  );
  await assertSucceeds(adminDb.collection("whatsapp_conversations").doc("wa_919876543210").delete());
});

test("Official Team Appointments & Announcements: admin RBAC, privacy guard (no phone PII), filtered member reads, and TEAM_APPOINTMENT notifications", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@anrivontechx.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@anrivontechx.com", email_verified: true })
    .firestore();
  const ts = pastDate();

  // 1. Unauthenticated users are blocked from reading team_appointments & official_announcements
  await assertFails(unauthDb.collection("team_appointments").where("status", "==", "APPROVED").get());
  await assertFails(unauthDb.collection("official_announcements").where("published", "==", true).get());

  const approvedAppt = {
    fullName: "Ankit Gupta",
    initials: "AG",
    designation: "Founder & CEO",
    department: "Executive Leadership",
    company: "AnrivonTechX",
    status: "APPROVED",
    displayOrder: 1,
    appointedDate: "2026-12-06",
    approvedByBrand: "AnrivonTechX",
    createdAt: ts,
    updatedAt: ts,
  };

  const pendingAppt = {
    fullName: "Priya Nair",
    initials: "PN",
    designation: "Biotechnology Research Associate",
    department: "Biotechnology & Research",
    company: "AnrivonTechX",
    status: "PENDING",
    displayOrder: 7,
    appointedDate: "2026-12-06",
    approvedByBrand: "AnrivonTechX",
    createdAt: ts,
    updatedAt: ts,
  };

  // 2. Non-admin cannot create or modify team appointments
  await assertFails(aliceDb.collection("team_appointments").doc("appt_ankit").set(approvedAppt));

  // 3. Founder privacy guard: personal phone/mobile fields are strictly rejected even for Admin
  await assertFails(
    adminDb.collection("team_appointments").doc("appt_phone_leak").set({
      ...approvedAppt,
      phone: "+91 9876543210",
    })
  );

  // 4. Admin creates APPROVED and PENDING appointments
  await assertSucceeds(adminDb.collection("team_appointments").doc("appt_ankit").set(approvedAppt));
  await assertSucceeds(adminDb.collection("team_appointments").doc("appt_priya").set(pendingAppt));

  // 5. Signed-in member can read APPROVED appointments via filtered query, cannot read PENDING or unfiltered list
  await assertSucceeds(aliceDb.collection("team_appointments").where("status", "==", "APPROVED").get());
  await assertSucceeds(aliceDb.collection("team_appointments").doc("appt_ankit").get());
  await assertFails(aliceDb.collection("team_appointments").doc("appt_priya").get());
  await assertFails(aliceDb.collection("team_appointments").get());

  // 6. Admin approves pending appointment; createdAt remains immutable
  await assertFails(
    adminDb.collection("team_appointments").doc("appt_priya").update({
      status: "APPROVED",
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    adminDb.collection("team_appointments").doc("appt_priya").update({
      status: "APPROVED",
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(aliceDb.collection("team_appointments").doc("appt_priya").get());

  // 7. Official Announcements: admin creates published & draft; client reads only published
  const publishedAnnouncement = {
    title: "🎉 Official Team Appointment Announcement",
    introMessage: "We are pleased to announce the official team appointments at AnrivonTechX.",
    formattedBody:
      "We are pleased to announce the official team appointments at AnrivonTechX.\n\n- Founder & CEO – Ankit Gupta\n- Biotechnology Research Associate – Priya Nair",
    announcementType: "AUTO_APPOINTMENT",
    senderIdentity: "AnrivonTechX",
    featuredMemberName: "Priya Nair",
    featuredDesignation: "Biotechnology Research Associate",
    featuredDepartment: "Biotechnology & Research",
    appointedMembers: [
      {
        fullName: "Ankit Gupta",
        initials: "AG",
        designation: "Founder & CEO",
        department: "Executive Leadership",
        company: "AnrivonTechX",
      },
      {
        fullName: "Priya Nair",
        initials: "PN",
        designation: "Biotechnology Research Associate",
        department: "Biotechnology & Research",
        company: "AnrivonTechX",
      },
    ],
    announcementDate: "2026-12-06",
    published: true,
    dedupKey: "appt_priya_biotechnology_research_associate_approved",
    recipientCount: 2,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(
    aliceDb.collection("official_announcements").doc("ann_01").set(publishedAnnouncement)
  );
  await assertSucceeds(
    adminDb.collection("official_announcements").doc("ann_01").set(publishedAnnouncement)
  );
  await assertSucceeds(
    adminDb.collection("official_announcements").doc("ann_draft").set({
      ...publishedAnnouncement,
      published: false,
      dedupKey: "draft_01",
    })
  );

  // Member reads published announcements with filter; cannot list all or read draft; cannot delete
  await assertSucceeds(
    aliceDb.collection("official_announcements").where("published", "==", true).get()
  );
  await assertSucceeds(aliceDb.collection("official_announcements").doc("ann_01").get());
  await assertFails(aliceDb.collection("official_announcements").doc("ann_draft").get());
  await assertFails(aliceDb.collection("official_announcements").get());
  await assertFails(aliceDb.collection("official_announcements").doc("ann_01").delete());

  // 8. TEAM_APPOINTMENT notification delivery & per-user Read/Unread toggle
  const teamNotifPayload = {
    userId: ALICE_UID,
    title: "🎉 Official Team Appointment Announcement",
    body: "Priya Nair has been officially appointed as Biotechnology Research Associate in Biotechnology & Research at AnrivonTechX.",
    category: "TEAM_APPOINTMENT",
    read: false,
    actionTarget: "ANNOUNCEMENTS",
    announcementId: "ann_01",
    memberName: "Priya Nair",
    memberDepartment: "Biotechnology & Research",
    memberDesignation: "Biotechnology Research Associate",
    senderName: "AnrivonTechX",
    dedupKey: "appt_priya_biotechnology_research_associate_approved",
    createdAt: ts,
  };

  await assertSucceeds(
    adminDb.collection("notifications").doc(`ta_ann_01_${ALICE_UID}`).set(teamNotifPayload)
  );
  await assertFails(bobDb.collection("notifications").doc(`ta_ann_01_${ALICE_UID}`).get());

  // Alice toggles Read -> true and back -> false; cannot tamper with memberDesignation
  await assertSucceeds(
    aliceDb.collection("notifications").doc(`ta_ann_01_${ALICE_UID}`).update({ read: true })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").doc(`ta_ann_01_${ALICE_UID}`).update({ read: false })
  );
  await assertFails(
    aliceDb.collection("notifications").doc(`ta_ann_01_${ALICE_UID}`).update({
      read: true,
      memberDesignation: "Tampered Role",
    })
  );

  // Clean up
  await assertSucceeds(adminDb.collection("official_announcements").doc("ann_01").delete());
  await assertSucceeds(adminDb.collection("official_announcements").doc("ann_draft").delete());
  await assertSucceeds(adminDb.collection("team_appointments").doc("appt_priya").delete());
});

test("Mobile (+91) OTP User Profiles: auto-registration with verified phone claims, anti-spoofing, and verified phone immutability", async () => {
  const OTP_UID = "in91_9876543210";
  const otpUserDb = testEnv
    .authenticatedContext(OTP_UID, {
      phone_number: "+919876543210",
      phone_verified: true,
      auth_method: "MOBILE_OTP",
    })
    .firestore();
  const spoofUserDb = testEnv
    .authenticatedContext("uid_spoofer", {
      email: "spoofer@example.com",
      email_verified: true,
    })
    .firestore();
  const ts = pastDate();

  // Verified Mobile OTP user auto-registers with blank email and verified +91 phone
  await assertSucceeds(
    otpUserDb.collection("users").doc(OTP_UID).set({
      userId: OTP_UID,
      fullName: "Vikram Verma",
      email: "",
      companyName: "",
      phone: "+919876543210",
      industry: "",
      role: "CLIENT",
      accountStatus: "ACTIVE",
      authMethod: "MOBILE_OTP",
      phoneVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User without matching phone_verified custom token claim CANNOT spoof phoneVerified=true
  await assertFails(
    spoofUserDb.collection("users").doc("uid_spoofer").set({
      userId: "uid_spoofer",
      fullName: "Spoofer",
      email: "spoofer@example.com",
      companyName: "",
      phone: "+919876543210",
      industry: "",
      role: "CLIENT",
      accountStatus: "ACTIVE",
      authMethod: "MOBILE_OTP",
      phoneVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Mobile OTP user can update fullName & optional email, but CANNOT mutate verified phone number
  await assertSucceeds(
    otpUserDb.collection("users").doc(OTP_UID).update({
      fullName: "Vikram Kumar Verma",
      email: "vikram@anrivon.in",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    otpUserDb.collection("users").doc(OTP_UID).update({
      phone: "+919999999999",
      updatedAt: pastDate(100),
    })
  );

  // Cleanup
  await assertSucceeds(otpUserDb.collection("users").doc(OTP_UID).delete());
});






