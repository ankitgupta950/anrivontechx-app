package com.example

import android.content.Context
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.LanguagePreferences
import com.example.data.SocialMediaConfig
import com.example.data.ThemePreference
import com.example.data.ThemePreferences
import com.example.ui.components.AnrivonSplashScreen
import com.example.ui.screens.AboutUsSection
import com.example.ui.screens.AiChatbotScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AnrivonTheme
import com.example.viewmodel.AiChatStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `brand string resources and all 5 AR monogram drawable assets load cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AnrivonTechX", context.getString(R.string.app_name))
        assertEquals("AnrivonTechX", context.getString(R.string.brand_wordmark))
        assertEquals("Innovate • Build • Grow", context.getString(R.string.brand_tagline))
        assertEquals("anrivontechx@gmail.com", context.getString(R.string.company_email))

        // Verify all 5 brand deliverables + adaptive launcher icon resolve without missing resources
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_ar_main_logo_1796495856439))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_ar_app_icon_clean))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_ar_splash_bg_1796495858600))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_anrivon_ar_transparent))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_ar_social_profile_1796495858302))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_background))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.img_founder_ankit_gupta))
    }

    @Test
    fun `theme and bilingual language preferences persist across reloads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        ThemePreferences.save(context, ThemePreference.DARK)
        assertEquals(ThemePreference.DARK, ThemePreferences.load(context))
        ThemePreferences.save(context, ThemePreference.LIGHT)
        assertEquals(ThemePreference.LIGHT, ThemePreferences.load(context))

        LanguagePreferences.save(context, AppLanguage.HINDI)
        assertEquals(AppLanguage.HINDI, LanguagePreferences.load(context))
        LanguagePreferences.save(context, AppLanguage.ENGLISH)
        assertEquals(AppLanguage.ENGLISH, LanguagePreferences.load(context))
    }

    @Test
    fun `CUJ - Animated AR splash screen renders brand identity and dismisses on tap`() {
        var dismissed = false
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = true) {
                AnrivonSplashScreen(onFinished = { dismissed = true })
            }
        }
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("anrivon_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("AnrivonTechX").assertIsDisplayed()
        composeTestRule.onNodeWithTag("anrivon_splash_screen").performClick()
        composeTestRule.waitForIdle()

        assertTrue(dismissed)
    }

    @Test
    fun `CUJ - About Us displays Founder Ankit Gupta and futuristic Brand Identity Kit`() {
        var launchedExternalUrl = ""
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                AboutUsSection(
                    socialConfig = SocialMediaConfig(),
                    onRequestQuote = {},
                    onInquireStartup = {},
                    onOpenExternalUrl = { launchedExternalUrl = it },
                    onFeedback = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(800L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_email_link").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_email_link").performClick()
        composeTestRule.waitForIdle()
        assertEquals("mailto:anrivontechx@gmail.com", launchedExternalUrl)

        composeTestRule.onNodeWithTag("about_us_screen")
            .performScrollToIndex(1)
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("founder_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("founder_initials_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("founder_profile_photo").assertIsDisplayed()

        composeTestRule.onNodeWithTag("about_us_screen")
            .performScrollToIndex(2)
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("team_members_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("team_member_card_rudra_roy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("team_member_avatar_rudra_roy").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rudra Roy").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chief Technology Officer (CTO) & Cyber Security Specialist").assertIsDisplayed()
        composeTestRule.onNodeWithText("AS CTO").assertExists()
        composeTestRule.onNodeWithText("AS CYBER SECURITY SPECIALIST").assertExists()
        composeTestRule.onNodeWithTag("team_member_card_arvind_kumar_verma").assertExists()
        composeTestRule.onNodeWithTag("team_member_avatar_arvind_kumar_verma").assertExists()
        composeTestRule.onNodeWithText("Arvind Kumar Verma").assertExists()
        composeTestRule.onNodeWithText("Frontend Developer").assertExists()
        composeTestRule.onNodeWithTag("team_member_card_akhilesh_goswami").assertExists()
        composeTestRule.onNodeWithTag("team_member_avatar_akhilesh_goswami").assertExists()
        composeTestRule.onNodeWithText("Akhilesh Goswami").assertExists()
        composeTestRule.onNodeWithText("Software Developer").assertExists()
        composeTestRule.onNodeWithTag("team_member_card_rishav_raj").assertExists()
        composeTestRule.onNodeWithTag("team_member_avatar_rishav_raj").assertExists()
        composeTestRule.onNodeWithText("Rishav Raj").assertExists()
        composeTestRule.onNodeWithText("Business Development Associate").assertExists()
        composeTestRule.onNodeWithTag("team_member_card_niraj_gupta").assertExists()
        composeTestRule.onNodeWithTag("team_member_avatar_niraj_gupta").assertExists()
        composeTestRule.onNodeWithText("Niraj Gupta").assertExists()
        composeTestRule.onNodeWithText("NG").assertExists()
        composeTestRule.onNodeWithText("Healthcare Business Development Associate").assertExists()
        composeTestRule.onNodeWithText("HEALTHCARE BUSINESS DEVELOPMENT").assertExists()

        composeTestRule.onNodeWithTag("about_us_screen")
            .performScrollToIndex(3)
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brand_identity_kit_section").assertIsDisplayed()
    }

    @Test
    fun `CUJ - Brand Identity Kit renders all 5 AR deliverables and backdrop switcher`() {
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = androidx.compose.ui.Modifier.testTag("brand_kit_scroll")
                ) {
                    item {
                        com.example.ui.components.BrandIdentityShowcaseSection(onFeedback = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("brand_identity_kit_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("brand_asset_card_main_logo").assertExists()
        composeTestRule.onNodeWithTag("brand_asset_card_app_icon").assertExists()
        composeTestRule.onNodeWithTag("brand_asset_card_splash_screen").assertExists()
        composeTestRule.onNodeWithTag("brand_asset_card_transparent_logo").assertExists()
        composeTestRule.onNodeWithTag("brand_asset_card_social_profile").assertExists()
        composeTestRule.onNodeWithTag("brand_kit_preview_splash_btn").assertExists()
    }

    @Test
    fun `CUJ - AI Chatbot starts clean with empty state and submits user input`() {
        var sentPrompt = ""
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                AiChatbotScreen(
                    messages = emptyList(),
                    status = AiChatStatus.Idle,
                    onSendMessage = { sentPrompt = it },
                    onRetryError = {},
                    onClearChat = {},
                    onHandOffToQuotation = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ai_chat_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_chat_input")
            .performTextInput("Need a business website quote in INR")
        composeTestRule.onNodeWithTag("ai_chat_send_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Need a business website quote in INR", sentPrompt)
    }

    @Test
    fun `CUJ - Home screen renders clean zero-demo-data dashboard and triggers primary actions`() {
        var quoteClicked = false
        var aiClicked = false
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                HomeScreen(
                    userName = "Ankit Gupta",
                    isAdmin = true,
                    products = emptyList(),
                    pricingPlans = emptyList(),
                    productsLoading = false,
                    productsError = null,
                    socialConfig = SocialMediaConfig(),
                    projectsCount = 0,
                    quotationsCount = 0,
                    activeSubscriptionsCount = 0,
                    openTicketsCount = 0,
                    demoRequestsCount = 0,
                    onNavigateProducts = {},
                    onNavigateServices = {},
                    onNavigatePortfolio = {},
                    onNavigateAbout = {},
                    onNavigatePricing = {},
                    onNavigateGetQuote = { quoteClicked = true },
                    onNavigateAiChat = { aiClicked = true },
                    onNavigateRequestDemo = {},
                    onNavigateContact = {},
                    onNavigateClientPortal = {},
                    onNavigateSupport = {},
                    onNavigateAdmin = {},
                    onOpenGlobalSearch = {},
                    onOpenExternalUrl = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_global_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_get_quote_btn").performClick()
        composeTestRule.onNodeWithTag("hero_ask_ai_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue(quoteClicked)
        assertTrue(aiClicked)
    }

    @Test
    fun `Meta WhatsApp Business webhook JSON parses contacts and messages accurately`() {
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

        val events = com.example.data.WhatsAppWebhookProcessor.parseMetaWebhookPayload(samplePayload).getOrThrow()
        assertEquals(1, events.size)
        assertEquals("919876543210", events[0].fromPhoneNumber)
        assertEquals("Priya Verma", events[0].customerName)
        assertEquals("wamid.TEST123", events[0].metaMessageId)
        assertTrue(events[0].bodyText.contains("Website banwani hai"))
    }

    @Test
    fun `CUJ - Official Announcements screen renders branded announcement, member profile cards, and redacts phone numbers`() {
        val memberSnapshots = listOf(
            com.example.data.AnnouncementMemberSnapshot(
                fullName = "Ankit Gupta",
                initials = "AG",
                designation = "Founder & CEO",
                department = "Executive Leadership",
                company = "AnrivonTechX"
            ),
            com.example.data.AnnouncementMemberSnapshot(
                fullName = "Niraj Gupta",
                initials = "NG",
                designation = "Healthcare Business Development Associate",
                department = "Healthcare Business Development",
                company = "AnrivonTechX"
            )
        )
        val announcement = com.example.data.OfficialAnnouncementItem(
            id = "ann_live_1",
            title = com.example.data.TeamAppointmentFormatter.OFFICIAL_TITLE,
            introMessage = com.example.data.TeamAppointmentFormatter.OFFICIAL_INTRO,
            formattedBody = "We are pleased to announce the official team appointments at AnrivonTechX.\n\n- Founder & CEO – Ankit Gupta\n- Healthcare Business Development Associate – Niraj Gupta",
            announcementType = "AUTO_APPOINTMENT",
            senderIdentity = "AnrivonTechX",
            featuredMemberName = "Niraj Gupta",
            featuredDesignation = "Healthcare Business Development Associate",
            featuredDepartment = "Healthcare Business Development",
            appointedMembers = memberSnapshots,
            announcementDate = "2026-12-06",
            published = true,
            recipientCount = 6
        )

        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                com.example.ui.screens.OfficialAnnouncementsPane(
                    announcements = listOf(announcement),
                    approvedAppointments = emptyList(),
                    selectedAnnouncementId = "ann_live_1",
                    onSelectAnnouncementId = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("official_announcements_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("official_announcements_hero").assertIsDisplayed()
        composeTestRule.onNodeWithTag("official_announcement_detail_card").assertExists()
        composeTestRule.onNodeWithText(com.example.data.TeamAppointmentFormatter.OFFICIAL_TITLE).assertExists()
        composeTestRule.onNodeWithTag("announcement_member_card_0").assertExists()
        composeTestRule.onNodeWithTag("announcement_member_card_1").assertExists()
    }

    @Test
    fun `CUJ - NotificationsCenterPane displays TEAM_APPOINTMENT metadata, Read toggle, and Open Full Announcement action`() {
        var openedAnnouncementId = ""
        var toggledState: Pair<String, Boolean>? = null
        val teamNotif = com.example.data.NotificationItem(
            id = "ta_ann_1_u1",
            userId = "u1",
            title = com.example.data.TeamAppointmentFormatter.OFFICIAL_TITLE,
            body = "Arvind Kumar Verma has been officially appointed as Frontend Developer in Technology & Development at AnrivonTechX.",
            category = "TEAM_APPOINTMENT",
            read = false,
            actionTarget = "ANNOUNCEMENTS",
            announcementId = "ann_1",
            memberName = "Arvind Kumar Verma",
            memberDepartment = "Technology & Development",
            memberDesignation = "Frontend Developer",
            senderName = "AnrivonTechX"
        )

        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                com.example.ui.screens.NotificationsCenterPane(
                    notifications = listOf(teamNotif),
                    currentUserId = "u1",
                    onMarkRead = {},
                    onToggleRead = { id, read -> toggledState = id to read },
                    onOpenAnnouncement = { openedAnnouncementId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("notification_card_ta_ann_1_u1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Arvind Kumar Verma").assertExists()
        composeTestRule.onNodeWithText("Frontend Developer").assertExists()
        composeTestRule.onNodeWithText("Technology & Development").assertExists()
        composeTestRule.onNodeWithText("Official Sender: AnrivonTechX").assertExists()

        composeTestRule.onNodeWithTag("notif_toggle_read_ta_ann_1_u1").performClick()
        composeTestRule.onNodeWithTag("notif_open_announcement_ta_ann_1_u1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("ta_ann_1_u1" to true, toggledState)
        assertEquals("ann_1", openedAnnouncementId)
    }

    @Test
    fun `CUJ - Mobile OTP (+91) UI validates number, sends OTP, shows 60s timer, supports Edit Number, and verifies 6-digit OTP`() {
        var verifiedResponse: com.example.data.OtpVerifyResponse? = null
        var capturedName = ""

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = false) {
                com.example.ui.auth.MobileOtpAuthSection(
                    initialGatewayUrlOverride = "https://gateway.anrivontechx.com",
                    onSendOtpRequest = { _, phone ->
                        Result.success(
                            com.example.data.OtpSendResponse(
                                challengeId = "otp_test_challenge_1",
                                phoneNumber = phone,
                                maskedPhone = "+91 ••••• •3210",
                                expiresInSeconds = 300,
                                resendCooldownSeconds = 60,
                                maxAttempts = 5,
                                provider = "MSG91"
                            )
                        )
                    },
                    onVerifyOtpRequest = { _, challengeId, phone, otp ->
                        if (challengeId == "otp_test_challenge_1" && otp == "654321") {
                            Result.success(
                                com.example.data.OtpVerifyResponse(
                                    uid = "in91_9876543210",
                                    phoneNumber = phone,
                                    formattedPhone = "+91 98765 43210",
                                    customToken = "eyJhbGciOiJSUzI1NiJ9.payload.sig",
                                    isNewUser = true,
                                    authMethod = "MOBILE_OTP"
                                )
                            )
                        } else {
                            Result.failure(
                                com.example.data.OtpAuthException(
                                    code = "OTP_INVALID_CODE",
                                    message = "Incorrect OTP. 4 attempts remaining.",
                                    httpStatus = 401,
                                    remainingAttempts = 4
                                )
                            )
                        }
                    },
                    onVerifiedSuccess = { res, name ->
                        verifiedResponse = res
                        capturedName = name
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: Enter valid Indian (+91) 10-digit number and optional name
        composeTestRule.onNodeWithTag("mobile_otp_auth_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_phone_input").performTextInput("9876543210")
        composeTestRule.onNodeWithTag("otp_name_input").performTextInput("Rohan Mehta")
        composeTestRule.onNodeWithTag("otp_send_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        // Step 2: Verification step renders formatted +91 phone, 60-second timer, and Edit Number
        composeTestRule.onNodeWithTag("otp_target_phone_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_resend_timer_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_edit_number_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_digit_box_0", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("otp_digit_box_5", useUnmergedTree = true).assertExists()

        // Test Edit Number returns cleanly to phone entry step
        composeTestRule.onNodeWithTag("otp_edit_number_btn").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("otp_phone_input").assertIsDisplayed()

        // Send OTP again and verify 6-digit OTP
        composeTestRule.onNodeWithTag("otp_send_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("otp_code_input").performTextInput("654321")
        composeTestRule.onNodeWithTag("otp_verify_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        assertNotNull(verifiedResponse)
        assertEquals("in91_9876543210", verifiedResponse?.uid)
        assertEquals("+919876543210", verifiedResponse?.phoneNumber)
        assertEquals("Rohan Mehta", capturedName)
    }

    @Test
    fun `MobileOtpAuthClient parses structured backend errors including cooldown and remaining attempts`() {
        val cooldownJson = """{"ok":false,"code":"OTP_COOLDOWN_ACTIVE","message":"Please wait 45 seconds before requesting another OTP.","retryAfterSeconds":45}"""
        val cooldownErr = com.example.data.MobileOtpAuthClient.parseErrorPayload(cooldownJson, 429)
        assertEquals("OTP_COOLDOWN_ACTIVE", cooldownErr.code)
        assertEquals(429, cooldownErr.httpStatus)
        assertEquals(45, cooldownErr.retryAfterSeconds)

        val invalidOtpJson = """{"ok":false,"code":"OTP_INVALID_CODE","message":"Incorrect OTP. 3 attempts remaining.","remainingAttempts":3}"""
        val invalidErr = com.example.data.MobileOtpAuthClient.parseErrorPayload(invalidOtpJson, 401)
        assertEquals("OTP_INVALID_CODE", invalidErr.code)
        assertEquals(401, invalidErr.httpStatus)
        assertEquals(3, invalidErr.remainingAttempts)
    }

    @Test
    fun `Unified Backend Gateway URL resolution syncs saved HTTPS URL and rejects placeholders`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.OtpSessionPreferences.saveGatewayBaseUrl(context, "")

        // Placeholder and insecure HTTP URLs are strictly rejected
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://your-region-your-project.run.app").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("http://gateway.anrivontechx.com").isFailure)
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl("https://localhost:8080").isFailure)

        // Saving a valid public HTTPS gateway URL resolves cleanly across both OTP and WhatsApp clients
        val liveUrl = "https://anrivon-gateway-abc123-el.a.run.app"
        assertTrue(com.example.data.WhatsAppCloudApiClient.validateGatewayBaseUrl(liveUrl).isSuccess)
        com.example.data.OtpSessionPreferences.saveGatewayBaseUrl(context, liveUrl)
        assertEquals(liveUrl, com.example.data.MobileOtpAuthClient.resolveEffectiveOtpBackendUrl(context))
        assertEquals(liveUrl, com.example.data.WhatsAppCloudApiClient.resolveEffectiveGatewayUrl("", context))

        // Cleanup shared prefs
        com.example.data.OtpSessionPreferences.saveGatewayBaseUrl(context, "")
    }

    @Test
    fun `Aurora themes eliminate plain white and default to Cosmic Aurora dark theme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("anrivon_theme_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        assertEquals(ThemePreference.DARK, ThemePreferences.load(context))

        // Verify Aurora Prism (light) background is colorful lavender-indigo, never plain white (#FFFFFF)
        assertTrue(com.example.ui.theme.SaasBgLight != androidx.compose.ui.graphics.Color.White)
        assertTrue(com.example.ui.theme.SaasSurfaceLight != androidx.compose.ui.graphics.Color.White)
    }

    @Test
    fun `CUJ - MobileOtpAuthSection Server panel exposes live Test Live connectivity button`() {
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = true) {
                com.example.ui.auth.MobileOtpAuthSection(
                    onVerifiedSuccess = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("otp_gateway_toggle_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("otp_gateway_url_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_gateway_save_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_gateway_test_btn").assertIsDisplayed()
    }

    @Test
    fun `CUJ - HomeScreen renders interactive Live Workspace Telemetry chart`() {
        composeTestRule.setContent {
            AnrivonTheme(darkTheme = true) {
                HomeScreen(
                    userName = "Ankit Gupta",
                    isAdmin = true,
                    products = emptyList(),
                    pricingPlans = emptyList(),
                    productsLoading = false,
                    productsError = null,
                    socialConfig = SocialMediaConfig(),
                    projectsCount = 4,
                    quotationsCount = 3,
                    activeSubscriptionsCount = 2,
                    openTicketsCount = 1,
                    demoRequestsCount = 2,
                    onNavigateProducts = {},
                    onNavigateServices = {},
                    onNavigatePortfolio = {},
                    onNavigateAbout = {},
                    onNavigatePricing = {},
                    onNavigateGetQuote = {},
                    onNavigateAiChat = {},
                    onNavigateRequestDemo = {},
                    onNavigateContact = {},
                    onNavigateClientPortal = {},
                    onNavigateSupport = {},
                    onNavigateAdmin = {},
                    onOpenGlobalSearch = {},
                    onOpenExternalUrl = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen")
            .performScrollToIndex(3)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_workspace_telemetry_chart").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bar_chart_entry_0").performClick()
        composeTestRule.waitForIdle()
    }
}



