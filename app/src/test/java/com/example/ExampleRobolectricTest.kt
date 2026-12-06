package com.example

import android.content.Context
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
}
