package com.example

import com.example.data.ActivityLogItem
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessReportExporter
import com.example.data.EmployeeItem
import com.example.data.GlobalSearchEngine
import com.example.data.GstInvoicePdfGenerator
import com.example.data.InvoiceItem
import com.example.data.LeadItem
import com.example.data.ProjectItem
import com.example.data.QuotationItem
import com.example.data.SearchCategory
import com.example.data.SearchNavigationTarget
import com.example.data.SiteContentConfig
import com.example.data.SocialMediaConfig
import com.example.data.SupportTicketItem
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.formatInrStarting
import com.example.viewmodel.AnalyticsCalculator
import com.example.viewmodel.AnalyticsTimeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnrivonPlatformTest {

    @Test
    fun `INR currency formatter uses authentic Indian grouping`() {
        assertEquals("₹0", formatInr(0L))
        assertEquals("₹1,999", formatInr(1999L))
        assertEquals("₹9,999", formatInr(9999L))
        assertEquals("₹1,25,000", formatInr(125000L))
        assertEquals("₹10,00,000", formatInr(1000000L))
        assertEquals("Starting from ₹2,999", formatInrStarting(2999L))
    }

    @Test
    fun `GST invoice calculator splits CGST and SGST accurately across slabs`() {
        val breakdown18 = GstInvoicePdfGenerator.calculateGst(subtotalInr = 10000L, gstRatePercent = 18)
        assertEquals(10000L, breakdown18.subtotalInr)
        assertEquals(18, breakdown18.gstRatePercent)
        assertEquals(900L, breakdown18.cgstInr)
        assertEquals(900L, breakdown18.sgstInr)
        assertEquals(1800L, breakdown18.gstAmountInr)
        assertEquals(11800L, breakdown18.grandTotalInr)

        val breakdown12 = GstInvoicePdfGenerator.calculateGst(subtotalInr = 4999L, gstRatePercent = 12)
        assertEquals(600L, breakdown12.gstAmountInr)
        assertEquals(300L, breakdown12.cgstInr)
        assertEquals(300L, breakdown12.sgstInr)
        assertEquals(5599L, breakdown12.grandTotalInr)

        val breakdown0 = GstInvoicePdfGenerator.calculateGst(subtotalInr = 4999L, gstRatePercent = 0)
        assertEquals(0L, breakdown0.gstAmountInr)
        assertEquals(4999L, breakdown0.grandTotalInr)
    }

    @Test
    fun `AnalyticsCalculator computes real KPIs, conversion rate, monthly revenue, and CRM auto-assignment`() {
        val clients = listOf(
            UserProfile(userId = "c1", fullName = "A", email = "a@in.co"),
            UserProfile(userId = "c2", fullName = "B", email = "b@in.co")
        )
        val projects = listOf(
            ProjectItem(id = "p1", userId = "c1", title = "Web", status = "IN_PROGRESS", progressPercent = 50),
            ProjectItem(id = "p2", userId = "c2", title = "Bot", status = "COMPLETED", progressPercent = 100)
        )
        val invoices = listOf(
            InvoiceItem(id = "i1", amountInr = 10000L, status = "PAID", issuedDate = "2026-11-12"),
            InvoiceItem(id = "i2", amountInr = 5000L, status = "PAID", issuedDate = "2026-12-02"),
            InvoiceItem(id = "i3", amountInr = 3000L, status = "DUE", issuedDate = "2026-12-04")
        )
        val leads = listOf(
            LeadItem(id = "l1", status = "NEW", assignedTo = "Priya", source = "WEBSITE"),
            LeadItem(id = "l2", status = "CONVERTED", assignedTo = "Priya", source = "WHATSAPP"),
            LeadItem(id = "l3", status = "WON", assignedTo = "Arjun", source = "WEBSITE"),
            LeadItem(id = "l4", status = "REJECTED", assignedTo = "", source = "REFERRAL")
        )
        val quotations = listOf(
            QuotationItem(id = "q1", status = "ESTIMATE_REQUESTED"),
            QuotationItem(id = "q2", status = "CONFIRMED_QUOTATION")
        )

        val summary = AnalyticsCalculator.compute(
            clients = clients,
            products = emptyList(),
            quotations = quotations,
            projects = projects,
            subs = emptyList(),
            invoices = invoices,
            demos = emptyList(),
            tickets = emptyList(),
            leads = leads
        )

        assertEquals(2, summary.totalClients)
        assertEquals(2, summary.totalProjects)
        assertEquals(1, summary.activeProjects)
        assertEquals(1, summary.completedProjects)
        assertEquals(75, summary.averageProjectProgress)
        assertEquals(15000L, summary.paidInvoicesTotalInr)
        assertEquals(3000L, summary.dueInvoicesTotalInr)
        assertEquals(83, summary.collectionRatePercent)
        assertEquals(6000L, summary.averageInvoiceInr)
        assertEquals(50, summary.quotationApprovalRatePercent)
        assertEquals(1, summary.newLeads)
        assertEquals(2, summary.convertedLeads)
        assertEquals(50, summary.conversionRatePercent)
        assertEquals(3, summary.leadSourceSeries.size)
        assertEquals(2, summary.monthlyRevenueSeries.size)
        assertEquals("26-11", summary.monthlyRevenueSeries[0].monthLabel)
        assertEquals(10000L, summary.monthlyRevenueSeries[0].amountInr)
        assertEquals("26-12", summary.monthlyRevenueSeries[1].monthLabel)
        assertEquals(5000L, summary.monthlyRevenueSeries[1].amountInr)

        val picked = AnalyticsCalculator.pickAutoAssignee(
            employees = listOf(
                EmployeeItem(id = "e1", fullName = "Priya", department = "SALES", active = true),
                EmployeeItem(id = "e2", fullName = "Arjun", department = "SALES", active = true),
                EmployeeItem(id = "e3", fullName = "InactiveRep", department = "SALES", active = false)
            ),
            leads = listOf(
                LeadItem(id = "l1", assignedTo = "Priya", status = "NEW"),
                LeadItem(id = "l2", assignedTo = "Priya", status = "CONTACTED")
            )
        )
        assertEquals("Arjun", picked?.fullName)
    }

    @Test
    fun `AnalyticsCalculator timeframe filter isolates 30-day records accurately`() {
        val now = 1_780_000_000_000L
        val fiveDaysAgo = com.google.firebase.Timestamp(java.util.Date(now - 5L * 86_400_000L))
        val sixtyDaysAgo = com.google.firebase.Timestamp(java.util.Date(now - 60L * 86_400_000L))

        val invoices = listOf(
            InvoiceItem(id = "recent", amountInr = 12000L, status = "PAID", createdAt = fiveDaysAgo),
            InvoiceItem(id = "older", amountInr = 8000L, status = "PAID", createdAt = sixtyDaysAgo)
        )
        val leads = listOf(
            LeadItem(id = "l_recent", status = "CONVERTED", source = "WHATSAPP", createdAt = fiveDaysAgo),
            LeadItem(id = "l_old", status = "NEW", source = "WEBSITE", createdAt = sixtyDaysAgo)
        )

        val last30 = AnalyticsCalculator.computeForTimeframe(
            timeframe = AnalyticsTimeframe.LAST_30_DAYS,
            clients = emptyList(),
            products = emptyList(),
            quotations = emptyList(),
            projects = emptyList(),
            subs = emptyList(),
            invoices = invoices,
            demos = emptyList(),
            tickets = emptyList(),
            leads = leads,
            nowMillis = now
        )
        assertEquals(12000L, last30.paidInvoicesTotalInr)
        assertEquals(1, last30.convertedLeads)
        assertEquals(100, last30.conversionRatePercent)

        val allTime = AnalyticsCalculator.computeForTimeframe(
            timeframe = AnalyticsTimeframe.ALL_TIME,
            clients = emptyList(),
            products = emptyList(),
            quotations = emptyList(),
            projects = emptyList(),
            subs = emptyList(),
            invoices = invoices,
            demos = emptyList(),
            tickets = emptyList(),
            leads = leads,
            nowMillis = now
        )
        assertEquals(20000L, allTime.paidInvoicesTotalInr)
        assertEquals(1, allTime.newLeads)
        assertEquals(1, allTime.convertedLeads)
        assertEquals(50, allTime.conversionRatePercent)
    }

    @Test
    fun `GlobalSearchEngine enforces RBAC isolation and resolves typed navigation targets`() {
        val invoices = listOf(InvoiceItem(id = "i1", invoiceNumber = "INV-2026-009", productName = "E-commerce", amountInr = 9999L, status = "PAID"))
        val leads = listOf(LeadItem(id = "l1", name = "Rohan Mehta", company = "Mehta Retail", subject = "Need AI Bot"))
        val clients = listOf(UserProfile(userId = "u1", fullName = "Mehta Retail", email = "rohan@mehta.in"))
        val logs = listOf(ActivityLogItem(id = "a1", action = "INVOICE_CREATED", summary = "Mehta Retail invoice", actorEmail = "admin@anrivon.in"))
        val tickets = listOf(SupportTicketItem(id = "t1", subject = "SSL renewal", clientName = "Rohan"))

        // Non-admin search must never expose admin-only collections (leads, clients, audit logs)
        val clientHits = GlobalSearchEngine.search(
            rawQuery = "Mehta",
            isAdmin = false,
            products = emptyList(),
            pricingPlans = emptyList(),
            projects = emptyList(),
            quotations = emptyList(),
            invoices = invoices,
            tickets = tickets,
            leads = leads,
            clients = clients,
            activityLogs = logs
        )
        assertTrue(clientHits.isEmpty())
        assertFalse(GlobalSearchEngine.availableCategories(isAdmin = false).contains(SearchCategory.LEAD))

        val clientInvHits = GlobalSearchEngine.search(
            rawQuery = "INV-2026-009",
            isAdmin = false,
            products = emptyList(),
            pricingPlans = emptyList(),
            projects = emptyList(),
            quotations = emptyList(),
            invoices = invoices,
            tickets = emptyList(),
            leads = emptyList(),
            clients = emptyList(),
            activityLogs = emptyList()
        )
        assertEquals(1, clientInvHits.size)
        assertEquals(SearchNavigationTarget.PortalInvoices, clientInvHits.first().target)

        // Admin search returns Leads, Clients, and Audit Logs with Admin targets
        val adminHits = GlobalSearchEngine.search(
            rawQuery = "Mehta",
            isAdmin = true,
            products = emptyList(),
            pricingPlans = emptyList(),
            projects = emptyList(),
            quotations = emptyList(),
            invoices = invoices,
            tickets = tickets,
            leads = leads,
            clients = clients,
            activityLogs = logs
        )
        assertEquals(3, adminHits.size)
        assertTrue(adminHits.any { it.target == SearchNavigationTarget.AdminLeads })
        assertTrue(adminHits.any { it.target == SearchNavigationTarget.AdminClients })
        assertTrue(adminHits.any { it.target == SearchNavigationTarget.AdminLogs })
    }

    @Test
    fun `BusinessReportExporter neutralizes spreadsheet formula injection and generates 7-sheet Excel workbook`() {
        assertEquals("'=SUM(A1:A5)", BusinessReportExporter.sanitizeSpreadsheetCell("=SUM(A1:A5)"))
        assertEquals("'+cmd|' /C calc'!A0", BusinessReportExporter.sanitizeSpreadsheetCell("+cmd|' /C calc'!A0"))
        assertEquals("Normal Text", BusinessReportExporter.sanitizeSpreadsheetCell("Normal Text"))
        assertEquals("A &amp; B &lt;C&gt;", BusinessReportExporter.escapeXml("A & B <C>"))

        val csv = BusinessReportExporter.buildCsvContent(
            headers = listOf("Name", "Formula"),
            rows = listOf(listOf("Anrivon, Inc.", "=1+1"))
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Anrivon, Inc.\""))
        assertTrue(csv.contains("'=1+1"))

        val summary = AnalyticsCalculator.compute(
            clients = emptyList(), products = emptyList(), quotations = emptyList(),
            projects = emptyList(), subs = emptyList(), invoices = emptyList(),
            demos = emptyList(), tickets = emptyList(), leads = emptyList()
        )
        val workbook = BusinessReportExporter.buildFullAdminExcelWorkbook(
            analytics = summary,
            timeframeLabel = "All Time",
            invoices = listOf(InvoiceItem(invoiceNumber = "INV-1", clientName = "Mehta", productName = "Web", amountInr = 4999L, status = "PAID")),
            projects = emptyList(),
            quotations = emptyList(),
            leads = emptyList(),
            clients = emptyList(),
            activityLogs = emptyList()
        )
        assertTrue(workbook.contains("<?mso-application progid=\"Excel.Sheet\"?>"))
        assertTrue(workbook.contains("ss:Name=\"Executive Summary\""))
        assertTrue(workbook.contains("ss:Name=\"GST Invoices\""))
        assertTrue(workbook.contains("ss:Name=\"Audit Logs\""))
        assertTrue(workbook.contains("INV-1"))
    }

    @Test
    fun `Hindi and English localization provides distinct bilingual strings and toggles cleanly`() {
        assertEquals(AppLanguage.HINDI, AppLanguage.ENGLISH.toggle())
        assertEquals(AppLanguage.ENGLISH, AppLanguage.HINDI.toggle())

        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)
        assertEquals("Home", en.navHome)
        assertEquals("होम", hi.navHome)
        assertTrue(hi.globalSearchTitle.isNotBlank() && hi.globalSearchTitle != en.globalSearchTitle)
        assertTrue(hi.exportPdf.contains("PDF"))
        assertTrue(hi.exportExcel.contains("Excel"))
    }

    @Test
    fun `Official WhatsApp link and default CMS branding match ANRIVONTECHX`() {
        val social = SocialMediaConfig()
        assertEquals("91", social.whatsappCountryCode)
        assertEquals("9532466506", social.whatsappPhone)
        assertEquals("https://wa.me/919532466506", social.whatsappUrl)
        assertTrue(social.whatsappMessage.contains("AnrivonTechX"))

        val cms = SiteContentConfig.defaultContent()
        assertTrue(cms.companyLegalName.startsWith("ANRIVONTECHX"))
        assertEquals("anrivontechx@gmail.com", cms.supportEmail)
        assertEquals("anrivontechx@gmail.com", com.example.data.CompanyStaticContent.OFFICIAL_EMAIL)
        assertEquals("mailto:anrivontechx@gmail.com", com.example.data.CompanyStaticContent.buildMailtoUrl())
        assertTrue(
            com.example.data.CompanyStaticContent.buildMailtoUrl(subject = "Business Inquiry")
                .startsWith("mailto:anrivontechx@gmail.com?subject=")
        )
        assertTrue(com.example.ui.components.isAllowedExternalLaunchUrl("mailto:anrivontechx@gmail.com"))
        assertTrue(com.example.ui.components.isAllowedExternalLaunchUrl("https://anrivontechx.com"))
        assertFalse(com.example.ui.components.isAllowedExternalLaunchUrl("javascript:alert(1)"))
        assertFalse(com.example.ui.components.isAllowedExternalLaunchUrl("mailto:not-an-email"))
    }

    @Test
    fun `Official brand identity defines Founder Ankit Gupta, Vision, Mission, and five Core Values`() {
        assertEquals("Ankit Gupta", com.example.data.CompanyStaticContent.FOUNDER_NAME)
        assertEquals("Founder", com.example.data.CompanyStaticContent.FOUNDER_DESIGNATION)
        assertEquals("AG", com.example.data.CompanyStaticContent.FOUNDER_INITIALS)
        assertTrue(com.example.data.CompanyStaticContent.ABOUT_COMPANY_SUMMARY.contains("innovative technology startup"))
        assertTrue(com.example.data.CompanyStaticContent.COMPANY_VISION.contains("empowers every business"))
        assertTrue(com.example.data.CompanyStaticContent.COMPANY_MISSION.contains("solve real-world problems"))
        assertEquals(
            listOf("Innovation", "Quality", "Transparency", "Customer Satisfaction", "Reliability"),
            com.example.data.CompanyStaticContent.coreValues.map { it.title }
        )

        val arvind = com.example.data.CompanyStaticContent.teamMembers.firstOrNull {
            it.id == "arvind_kumar_verma"
        }
        assertTrue(arvind != null)
        assertEquals("Arvind Kumar Verma", arvind?.fullName)
        assertEquals("AV", arvind?.initials)
        assertEquals("Frontend Developer", arvind?.designation)
        assertEquals("Technology & Development", arvind?.department)
        assertEquals("AnrivonTechX", arvind?.company)
        assertEquals(6, arvind?.responsibilities?.size)
        assertTrue(arvind?.responsibilities?.any { it.contains("HTML, CSS, JavaScript") } == true)
        assertTrue(arvind?.responsibilities?.any { it.contains("Collaborating with backend developers") } == true)

        val akhilesh = com.example.data.CompanyStaticContent.teamMembers.firstOrNull {
            it.id == "akhilesh_goswami"
        }
        assertTrue(akhilesh != null)
        assertEquals("Akhilesh Goswami", akhilesh?.fullName)
        assertEquals("AG", akhilesh?.initials)
        assertEquals("Software Developer", akhilesh?.designation)
        assertEquals("Software Development", akhilesh?.department)
        assertEquals("AnrivonTechX", akhilesh?.company)
        assertEquals(7, akhilesh?.responsibilities?.size)
        assertTrue(akhilesh?.responsibilities?.any { it.contains("Software and application development") } == true)
        assertTrue(akhilesh?.responsibilities?.any { it.contains("Contributing to innovative technology solutions") } == true)

        val rudra = com.example.data.CompanyStaticContent.teamMembers.firstOrNull {
            it.id == "rudra_roy"
        }
        assertTrue(rudra != null)
        assertEquals("Rudra Roy", rudra?.fullName)
        assertEquals("RR", rudra?.initials)
        assertEquals("Chief Technology Officer (CTO) & Cyber Security Specialist", rudra?.designation)
        assertEquals("Technology & Cyber Security", rudra?.department)
        assertEquals("AnrivonTechX", rudra?.company)
        assertEquals(10, rudra?.responsibilities?.size)
        assertEquals(2, rudra?.responsibilityGroups?.size)
        assertEquals("As CTO", rudra?.responsibilityGroups?.get(0)?.title)
        assertEquals(5, rudra?.responsibilityGroups?.get(0)?.items?.size)
        assertEquals("As Cyber Security Specialist", rudra?.responsibilityGroups?.get(1)?.title)
        assertEquals(5, rudra?.responsibilityGroups?.get(1)?.items?.size)

        val rishav = com.example.data.CompanyStaticContent.teamMembers.firstOrNull {
            it.id == "rishav_raj"
        }
        assertTrue(rishav != null)
        assertEquals("Rishav Raj", rishav?.fullName)
        assertEquals("RR", rishav?.initials)
        assertEquals("Business Development Associate", rishav?.designation)
        assertEquals("Business & Operations", rishav?.department)
        assertEquals("AnrivonTechX", rishav?.company)
        assertTrue(rishav?.responsibilities?.isEmpty() == true)

        val niraj = com.example.data.CompanyStaticContent.teamMembers.firstOrNull {
            it.id == "niraj_gupta"
        }
        assertTrue(niraj != null)
        assertEquals("Niraj Gupta", niraj?.fullName)
        assertEquals("NG", niraj?.initials)
        assertEquals("Healthcare Business Development Associate", niraj?.designation)
        assertEquals("Healthcare Business Development", niraj?.department)
        assertEquals("AnrivonTechX", niraj?.company)
        assertEquals(5, niraj?.responsibilities?.size)
        assertTrue(niraj?.responsibilities?.any { it.contains("Healthcare and pharmaceutical industry research") } == true)
        assertTrue(niraj?.responsibilities?.any { it.contains("Supporting healthcare business development and client communication") } == true)

        val waPrompt = com.example.data.WhatsAppAiEngine().buildWhatsAppSystemPrompt(
            settings = com.example.data.WhatsAppBotSettings.defaultConfig(),
            knowledgeBase = emptyList(),
            pricingPlans = emptyList(),
            products = emptyList(),
            socialConfig = SocialMediaConfig()
        )
        assertTrue(waPrompt.contains("Ankit Gupta"))
        assertTrue(waPrompt.contains("anrivontechx@gmail.com"))
        assertFalse(waPrompt.contains("contact@anrivontechx.com"))
        assertTrue(waPrompt.contains("Rudra Roy — Chief Technology Officer (CTO) & Cyber Security Specialist"))
        assertTrue(waPrompt.contains("Arvind Kumar Verma — Frontend Developer"))
        assertTrue(waPrompt.contains("Akhilesh Goswami — Software Developer"))
        assertTrue(waPrompt.contains("Rishav Raj — Business Development Associate"))
        assertTrue(waPrompt.contains("Niraj Gupta — Healthcare Business Development Associate"))
    }

    @Test
    fun `Production data integrity guarantees zero fake analytics and zero unconfigured pricing fallbacks`() {
        val emptyAnalytics = AnalyticsCalculator.compute(
            products = emptyList(),
            subs = emptyList(),
            invoices = emptyList(),
            quotations = emptyList(),
            projects = emptyList(),
            demos = emptyList(),
            leads = emptyList(),
            tickets = emptyList(),
            clients = emptyList()
        )
        assertEquals(0L, emptyAnalytics.totalRevenueInr)
        assertEquals(0L, emptyAnalytics.paidInvoicesTotalInr)
        assertEquals(0L, emptyAnalytics.dueInvoicesTotalInr)
        assertEquals(0, emptyAnalytics.totalClients)
        assertEquals(0, emptyAnalytics.totalProjects)
        assertEquals(0, emptyAnalytics.activeLeads)
        assertEquals(0, emptyAnalytics.openTickets)
        assertTrue(emptyAnalytics.monthlyRevenueSeries.isEmpty())
        assertTrue(emptyAnalytics.leadSourceSeries.isEmpty())

        // No hardcoded fallback pricing plans should appear in GlobalSearch when Firestore pricing_plans is empty
        val pricingHits = GlobalSearchEngine.search(
            rawQuery = "",
            categoryFilter = SearchCategory.PRICING,
            isAdmin = true,
            products = emptyList(),
            pricingPlans = emptyList(),
            projects = emptyList(),
            quotations = emptyList(),
            invoices = emptyList(),
            tickets = emptyList(),
            leads = emptyList(),
            clients = emptyList(),
            activityLogs = emptyList()
        )
        assertTrue(pricingHits.isEmpty())

        // Static service catalog carries zero unconfigured hardcoded starting prices
        assertTrue(com.example.data.CompanyStaticContent.services.all { it.startingPriceInr == 0L })
    }

    @Test
    fun `AR Monogram brand identity kit defines exact AnrivonTechX spelling, tagline, and all 5 exportable deliverables`() {
        assertEquals("AnrivonTechX", com.example.data.CompanyStaticContent.COMPANY_DISPLAY_NAME)
        assertEquals("Innovate • Build • Grow", com.example.data.CompanyStaticContent.COMPANY_TAGLINE)
        assertEquals("Innovate • Build • Grow", AppStrings.forLanguage(AppLanguage.ENGLISH).brandTagline)

        val variants = com.example.data.BrandAssetVariant.entries
        assertEquals(5, variants.size)
        assertEquals(variants.size, variants.map { it.fileName }.toSet().size)
        assertTrue(variants.all { it.fileName.endsWith(".png") })
        assertTrue(variants.all { it.title.isNotBlank() && it.subtitle.isNotBlank() && it.dimensionsLabel.isNotBlank() })
    }

    @Test
    fun `Google Sign-In error mapper returns clear user-facing messages for credential failures`() {
        val noCredMsg = com.example.ui.auth.mapGoogleAuthError(
            androidx.credentials.exceptions.NoCredentialException("No credentials available")
        )
        assertTrue(noCredMsg.contains("Google account", ignoreCase = true))

        val parseMsg = com.example.ui.auth.mapGoogleAuthError(
            com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException(
                RuntimeException("Malformed token")
            )
        )
        assertTrue(parseMsg.contains("Google ID token", ignoreCase = true))

        val customMsg = com.example.ui.auth.mapGoogleAuthError(
            IllegalStateException("Custom auth error")
        )
        assertEquals("Custom auth error", customMsg)

        val fallbackMsg = com.example.ui.auth.mapGoogleAuthError(RuntimeException())
        assertTrue(fallbackMsg.contains("Google Sign-In failed", ignoreCase = true))
    }

    @Test
    fun `WhatsAppWebhookProcessor verifies GET handshake, HMAC-SHA256 signatures, and official Meta webhook JSON`() {
        val okHandshake = com.example.data.WhatsAppWebhookProcessor.verifyWebhookHandshake(
            mode = "subscribe",
            providedToken = "anrivon_secret_verify_token",
            challenge = "challenge_998877",
            expectedToken = "anrivon_secret_verify_token"
        )
        assertTrue(okHandshake.verified)
        assertEquals("challenge_998877", okHandshake.challenge)

        val badHandshake = com.example.data.WhatsAppWebhookProcessor.verifyWebhookHandshake(
            mode = "subscribe",
            providedToken = "wrong_token",
            challenge = "challenge_998877",
            expectedToken = "anrivon_secret_verify_token"
        )
        assertFalse(badHandshake.verified)

        val samplePayload = """
            {
              "object": "whatsapp_business_account",
              "entry": [
                {
                  "id": "1234567890",
                  "changes": [
                    {
                      "field": "messages",
                      "value": {
                        "contacts": [
                          { "wa_id": "919876543210", "profile": { "name": "Priya Verma" } }
                        ],
                        "messages": [
                          {
                            "from": "919876543210",
                            "id": "wamid.TEST123",
                            "timestamp": "1733472000",
                            "type": "text",
                            "text": { "body": "Namaste! Website banwani hai, price kitna hoga?" }
                          }
                        ]
                      }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val secret = "test_meta_app_secret_123"
        val validSig = com.example.data.WhatsAppWebhookProcessor.computeHmacSha256Signature(samplePayload, secret)
        assertTrue(validSig.startsWith("sha256="))
        assertTrue(com.example.data.WhatsAppWebhookProcessor.verifyHmacSignature(samplePayload, validSig, secret))
        assertFalse(com.example.data.WhatsAppWebhookProcessor.verifyHmacSignature(samplePayload, "sha256=deadbeef", secret))
    }

    @Test
    fun `WhatsAppAutomationLogic detects Hindi, English, and Hinglish, triggers handoff, and computes real analytics`() {
        assertEquals(
            com.example.data.WhatsAppLanguage.HINDI,
            com.example.data.WhatsAppAutomationLogic.detectLanguage("नमस्ते, मुझे वेबसाइट बनवानी है")
        )
        assertEquals(
            com.example.data.WhatsAppLanguage.HINGLISH,
            com.example.data.WhatsAppAutomationLogic.detectLanguage("Bhai website banwani hai, price kitna hai?")
        )
        assertEquals(
            com.example.data.WhatsAppLanguage.ENGLISH,
            com.example.data.WhatsAppAutomationLogic.detectLanguage("Hello, we need an e-commerce web application.")
        )
        assertEquals("919876543210", com.example.data.WhatsAppAutomationLogic.normalizePhoneNumber("+91 98765-43210"))
        assertEquals("919876543210", com.example.data.WhatsAppAutomationLogic.normalizePhoneNumber("9876543210"))
        assertTrue(
            com.example.data.WhatsAppAutomationLogic.shouldTriggerHumanHandoff(
                "Please connect me with Ankit or a human agent",
                listOf("human", "agent", "ankit")
            )
        )

        // Zero data -> all analytics strictly zero
        val zeroSummary = com.example.data.WhatsAppAutomationLogic.computeAnalytics(emptyList(), emptyList())
        assertEquals(0, zeroSummary.totalConversations)
        assertEquals(0, zeroSummary.whatsappLeadsCaptured)
        assertEquals(0L, zeroSummary.avgAiLatencyMs)

        // Real conversations -> accurate metrics
        val convs = listOf(
            com.example.data.WhatsAppConversation(
                id = "wa_1",
                phoneNumber = "919876543210",
                detectedLanguage = "HINGLISH",
                status = "ACTIVE",
                leadCaptured = true,
                aiRepliesCount = 2,
                humanRepliesCount = 0,
                totalResponseLatencyMs = 1600L
            ),
            com.example.data.WhatsAppConversation(
                id = "wa_2",
                phoneNumber = "919876543211",
                detectedLanguage = "HINDI",
                status = "HUMAN_TAKEOVER",
                leadCaptured = false,
                aiRepliesCount = 1,
                humanRepliesCount = 3,
                totalResponseLatencyMs = 800L
            )
        )
        val realSummary = com.example.data.WhatsAppAutomationLogic.computeAnalytics(convs, emptyList())
        assertEquals(2, realSummary.totalConversations)
        assertEquals(2, realSummary.totalCustomers)
        assertEquals(1, realSummary.activeChats)
        assertEquals(1, realSummary.humanTakeoverChats)
        assertEquals(1, realSummary.whatsappLeadsCaptured)
        assertEquals(3, realSummary.totalAiReplies)
        assertEquals(3, realSummary.totalHumanReplies)
        assertEquals(800L, realSummary.avgAiLatencyMs)
        assertEquals(1, realSummary.hinglishCount)
        assertEquals(1, realSummary.hindiCount)
        assertEquals(0, realSummary.englishCount)
    }

    @Test
    fun `WhatsAppCloudApiClient enforces strict public HTTPS gateway URLs and rejects unsafe hosts`() {
        val valid = com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl(
            "https://whatsapp-gateway-xyz.a.run.app/"
        )
        assertTrue(valid.isSuccess)
        assertEquals("https://whatsapp-gateway-xyz.a.run.app", valid.getOrNull())

        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("http://gateway.example.com").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://localhost:8080").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://127.0.0.1:8080").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://169.254.169.254/latest").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://10.0.0.5").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://user:pass@gateway.example.com").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("javascript:alert(1)").isFailure)
    }

    @Test
    fun `BackendStatusResponse isProductionLive is true ONLY when health, all 4 server secrets, and live Meta Graph API pass`() {
        val allSecrets = com.example.data.ServerSecretsStatus(
            hasAccessToken = true,
            hasPhoneNumberId = true,
            hasWebhookVerifyToken = true,
            hasAppSecret = true,
            maskedPhoneNumberId = "••••0987"
        )
        val liveProfile = com.example.data.MetaPhoneProfile(
            maskedPhoneNumberId = "••••0987",
            verifiedName = "AnrivonTechX",
            displayPhoneNumber = "+91 95324 66506",
            qualityRating = "GREEN"
        )

        val liveResponse = com.example.data.BackendStatusResponse(
            healthOk = true,
            healthLatencyMs = 84L,
            authenticatedAdmin = "ankitgupta97574@gmail.com",
            secretsStatus = allSecrets,
            missingSecrets = emptyList(),
            metaConnected = true,
            metaProfile = liveProfile,
            metaError = ""
        )
        assertTrue(liveResponse.isProductionLive)

        assertFalse(
            liveResponse.copy(
                secretsStatus = allSecrets.copy(hasAppSecret = false),
                missingSecrets = listOf("WHATSAPP_APP_SECRET")
            ).isProductionLive
        )

        assertFalse(
            liveResponse.copy(
                metaConnected = false,
                metaProfile = null,
                metaError = "Meta Cloud API error (HTTP 401): Invalid OAuth access token."
            ).isProductionLive
        )

        assertFalse(liveResponse.copy(healthOk = false).isProductionLive)
    }

    @Test
    fun `TeamAppointmentFormatter formats dynamic official announcements, redacts phone numbers, and prevents duplicates`() {
        val roster = com.example.data.TeamAppointmentFormatter.defaultOfficialRoster(todayIso = "2026-12-06")
        assertTrue(roster.any { it.fullName == "Ankit Gupta" && it.designation == "Founder & CEO" })
        assertTrue(roster.any { it.fullName == "Rudra Roy" && it.designation.contains("CTO") })
        assertTrue(roster.any { it.fullName == "Arvind Kumar Verma" && it.designation == "Frontend Developer" })
        assertTrue(roster.any { it.fullName == "Niraj Gupta" && it.designation == "Healthcare Business Development Associate" })
        assertTrue(
            com.example.data.TeamAppointmentFormatter.DESIGNATION_PRESETS.contains("Biotechnology Research Associate")
        )

        val biotech = com.example.data.TeamAppointmentItem(
            id = "appt_bio",
            fullName = "Dr. Meera Singh",
            initials = "MS",
            designation = "Biotechnology Research Associate",
            department = "Biotechnology & Research",
            company = "AnrivonTechX",
            status = "APPROVED",
            displayOrder = 7,
            appointedDate = "2026-12-06"
        )
        val body = com.example.data.TeamAppointmentFormatter.buildOfficialAnnouncementBody(
            approvedAppointments = roster + biotech
        )
        assertTrue(body.startsWith(com.example.data.TeamAppointmentFormatter.OFFICIAL_INTRO))
        assertTrue(body.contains("- Founder & CEO – Ankit Gupta"))
        assertTrue(body.contains("- Frontend Developer – Arvind Kumar Verma"))
        assertTrue(body.contains("- Healthcare Business Development Associate – Niraj Gupta"))
        assertTrue(body.contains("- Biotechnology Research Associate – Dr. Meera Singh"))

        // Founder privacy guard: personal phone numbers must be redacted
        val leaked = "Official update by AnrivonTechX. Call +91 98765-43210 or 9532466506."
        val sanitized = com.example.data.TeamAppointmentFormatter.sanitizeNoPersonalPhone(leaked)
        assertFalse(sanitized.contains("98765"))
        assertFalse(sanitized.contains("9532466506"))
        assertTrue(sanitized.contains("AnrivonTechX"))

        // Auto-announce triggers on new APPROVED or designation change, never on duplicate unchanged save or PENDING
        val pending = biotech.copy(status = "PENDING")
        assertFalse(com.example.data.TeamAppointmentFormatter.shouldAutoAnnounce(null, pending))
        assertTrue(com.example.data.TeamAppointmentFormatter.shouldAutoAnnounce(pending, biotech))
        assertFalse(com.example.data.TeamAppointmentFormatter.shouldAutoAnnounce(biotech, biotech))
        assertTrue(
            com.example.data.TeamAppointmentFormatter.shouldAutoAnnounce(
                biotech,
                biotech.copy(designation = "Lead Biotechnology Research Associate")
            )
        )

        // Deterministic per-user notification ID prevents duplicate alerts for same announcement & user
        val docId1 = com.example.data.TeamAppointmentFormatter.computeNotificationDocId("ann_123", "uid_alice")
        val docId2 = com.example.data.TeamAppointmentFormatter.computeNotificationDocId("ann_123", "uid_alice")
        val docIdBob = com.example.data.TeamAppointmentFormatter.computeNotificationDocId("ann_123", "uid_bob")
        assertEquals(docId1, docId2)
        assertFalse(docId1 == docIdBob)
    }

    @Test
    fun `IndianMobileValidator validates +91 Indian numbers, rejects invalid numbers, and formats cleanly`() {
        assertTrue(com.example.data.IndianMobileValidator.isValidIndianMobile("9876543210"))
        assertTrue(com.example.data.IndianMobileValidator.isValidIndianMobile("+91 98765 43210"))
        assertTrue(com.example.data.IndianMobileValidator.isValidIndianMobile("919876543210"))
        assertTrue(com.example.data.IndianMobileValidator.isValidIndianMobile("09876543210"))
        assertTrue(com.example.data.IndianMobileValidator.isValidIndianMobile("6000012345"))

        assertFalse(com.example.data.IndianMobileValidator.isValidIndianMobile("5876543210"))
        assertFalse(com.example.data.IndianMobileValidator.isValidIndianMobile("1234567890"))
        assertFalse(com.example.data.IndianMobileValidator.isValidIndianMobile("987654321"))
        assertFalse(com.example.data.IndianMobileValidator.isValidIndianMobile(""))

        assertEquals("+919876543210", com.example.data.IndianMobileValidator.toE164("98765 43210"))
        assertEquals(null, com.example.data.IndianMobileValidator.toE164("12345"))
        assertEquals("+91 98765 43210", com.example.data.IndianMobileValidator.formatDisplay("+919876543210"))
        assertEquals("+91 ••••• •3210", com.example.data.IndianMobileValidator.maskDisplay("9876543210"))

        assertTrue(com.example.data.IndianMobileValidator.isValidSixDigitOtp("482913"))
        assertFalse(com.example.data.IndianMobileValidator.isValidSixDigitOtp("12345"))
        assertFalse(com.example.data.IndianMobileValidator.isValidSixDigitOtp("1234567"))
        assertFalse(com.example.data.IndianMobileValidator.isValidSixDigitOtp("12a456"))

        assertEquals(
            "+919876543210",
            com.example.data.OtpSessionPreferences.derivePhoneFromUidIfMobileOtp("in91_9876543210")
        )
        assertEquals(
            "",
            com.example.data.OtpSessionPreferences.derivePhoneFromUidIfMobileOtp("google_uid_abc")
        )
    }
}





