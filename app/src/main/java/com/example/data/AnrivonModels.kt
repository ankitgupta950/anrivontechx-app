package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "ankitgupta97574@gmail.com"
const val BROADCAST_ALL_CLIENTS = "ALL_CLIENTS"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val companyName: String = "",
    val phone: String = "",
    val industry: String = "",
    val role: String = "CLIENT",
    val accountStatus: String = "ACTIVE",
    val consentAccepted: Boolean = false,
    val authMethod: String = "GOOGLE",
    val phoneVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EmployeeItem(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val roleTitle: String = "",
    val department: String = "ENGINEERING",
    val accessLevel: String = "MEMBER",
    val linkedUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val category: String = "",
    val tagline: String = "",
    val description: String = "",
    val features: List<String> = emptyList(),
    val monthlyPrice: Long = 0L,
    val annualPrice: Long = 0L,
    val oneTimePrice: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val published: Boolean = true,
    val featured: Boolean = false,
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PricingPlanItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val billingCycle: String = "STARTING_FROM",
    val priceInr: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val subtitle: String = "",
    val highlights: List<String> = emptyList(),
    val popular: Boolean = false,
    val published: Boolean = true,
    val indicative: Boolean = true,
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val effectivePriceInr: Long
        get() = priceInr
}

@Keep
@IgnoreExtraProperties
data class QuotationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val companyName: String = "",
    val selectedServices: List<String> = emptyList(),
    val requirements: String = "",
    val timeline: String = "",
    val estimatedAmountInr: Long = 0L,
    val quotedAmountInr: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val status: String = "ESTIMATE_REQUESTED",
    val adminNotes: String = "",
    val includesExclusionsAck: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProjectMilestone(
    val title: String = "",
    val dueDate: String = "",
    val status: String = "PENDING", // PENDING, IN_PROGRESS, COMPLETED
    val weight: Int = 25,
)

@Keep
@IgnoreExtraProperties
data class ProjectTask(
    val title: String = "",
    val assignee: String = "",
    val status: String = "TODO", // TODO, IN_PROGRESS, DONE
    val priority: String = "MEDIUM",
)

@Keep
@IgnoreExtraProperties
data class ProjectDeliverable(
    val name: String = "",
    val url: String = "",
    val uploadedBy: String = "",
    val uploadedAt: String = "",
)

@Keep
@IgnoreExtraProperties
data class ProjectComment(
    val authorName: String = "",
    val authorRole: String = "CLIENT",
    val message: String = "",
    val createdAtStr: String = "",
)

@Keep
@IgnoreExtraProperties
data class ProjectItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val title: String = "",
    val serviceType: String = "",
    val description: String = "",
    val status: String = "PLANNING",
    val progressPercent: Int = 0,
    val assignedTeam: List<String> = emptyList(),
    val leadAssignee: String = "",
    val startDate: String = "",
    val estimatedDeliveryDate: String = "",
    val budgetInr: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val deliveryConfirmedByClient: Boolean = false,
    val milestones: List<ProjectMilestone> = emptyList(),
    val tasks: List<ProjectTask> = emptyList(),
    val deliverables: List<ProjectDeliverable> = emptyList(),
    val comments: List<ProjectComment> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DemoRequestItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val companyName: String = "",
    val phone: String = "",
    val productName: String = "",
    val preferredDate: String = "",
    val notes: String = "",
    val status: String = "PENDING",
    val adminNotes: String = "",
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeadItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val company: String = "",
    val subject: String = "",
    val message: String = "",
    val source: String = "CONTACT_FORM",
    val status: String = "NEW",
    val assignedTo: String = "",
    val followUpDate: String = "",
    val adminNotes: String = "",
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val productCode: String = "",
    val productName: String = "",
    val planName: String = "",
    val billingCycle: String = "PROJECT",
    val amountInr: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val status: String = "ACTIVE",
    val renewalDate: String = "",
    val seatsCount: Long = 1L,
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val effectiveAmountInr: Long
        get() = amountInr
}

@Keep
@IgnoreExtraProperties
data class InvoiceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val clientName: String = "",
    val productName: String = "",
    val amountInr: Long = 0L,
    val currency: String = CURRENCY_CODE_INR,
    val status: String = "DUE",
    val issuedDate: String = "",
    val dueDate: String = "",
    val subtotalInr: Long = 0L,
    val gstRatePercent: Int = 18,
    val gstAmountInr: Long = 0L,
    val sacCode: String = "998314",
    val clientGstin: String = "",
    val paymentMethod: String = "",
    val paymentReference: String = "",
    val paidAtDate: String = "",
    val receiptNumber: String = "",
    val refundStatus: String = "NONE",
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val effectiveAmountInr: Long
        get() = amountInr

    @get:Exclude
    val effectiveSubtotalInr: Long
        get() = if (subtotalInr > 0L) subtotalInr else effectiveAmountInr
}

@Keep
@IgnoreExtraProperties
data class SupportTicketItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientEmail: String = "",
    val productName: String = "",
    val subject: String = "",
    val description: String = "",
    val priority: String = "MEDIUM",
    val status: String = "OPEN",
    val adminReply: String = "",
    val attachmentName: String = "",
    val attachmentUrl: String = "",
    val demoTag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT",
    val read: Boolean = false,
    val actionTarget: String = "",
    val announcementId: String = "",
    val memberName: String = "",
    val memberDepartment: String = "",
    val memberDesignation: String = "",
    val senderName: String = "",
    val dedupKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLogItem(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = "CLIENT",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeletionRequestItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val requestType: String = "DATA_DELETION",
    val reason: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SiteContentConfig(
    @DocumentId val id: String = "",
    val heroHeadline: String = "Modern Websites & AI Chatbots for Growing Indian Businesses",
    val heroSubtitle: String = "AnrivonTechX builds responsive websites, custom web applications, and AI chatbots with transparent INR pricing and dedicated delivery.",
    val announcementBanner: String = "",
    val companyLegalName: String = "ANRIVONTECHX Digital Solutions",
    val companyGstin: String = "GSTIN Pending / Unregistered Startup",
    val companyAddress: String = "India (Remote-First Software & AI Studio)",
    val supportEmail: String = CompanyStaticContent.OFFICIAL_EMAIL,
    val supportHours: String = "Mon–Sat, 10:00 AM – 7:00 PM IST",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val DOC_ID = "site_content"
        fun defaultContent(): SiteContentConfig = SiteContentConfig(id = DOC_ID)
    }
}

// Static Company Service Info & Verified Demo-Cleanup Audit Model
data class CompanyService(
    val id: String,
    val title: String,
    val summary: String,
    val deliverables: List<String>,
    val startingPriceInr: Long,
    val billingLabel: String,
)

data class DemoAuditRecord(
    val collection: String,
    val documentId: String,
    val label: String,
)

data class SecurityPillar(
    val title: String,
    val detail: String,
)

@Keep
@IgnoreExtraProperties
data class SocialMediaConfig(
    @DocumentId val id: String = "",
    val instagramUsername: String = "anrivontechx",
    val instagramUrl: String = "https://instagram.com/anrivontechx",
    val instagramVerified: Boolean = false,
    val twitterUsername: String = "anrivontechx",
    val twitterUrl: String = "https://x.com/anrivontechx",
    val twitterVerified: Boolean = false,
    val linkedinUsername: String = "anrivontechx",
    val linkedinUrl: String = "https://linkedin.com/company/anrivontechx",
    val linkedinVerified: Boolean = false,
    val youtubeUsername: String = "anrivontechx",
    val youtubeUrl: String = "https://youtube.com/@anrivontechx",
    val youtubeVerified: Boolean = false,
    val facebookUsername: String = "anrivontechx",
    val facebookUrl: String = "https://facebook.com/anrivontechx",
    val facebookVerified: Boolean = false,
    val whatsappCountryCode: String = "91",
    val whatsappPhone: String = "9532466506",
    val whatsappUrl: String = "https://wa.me/919532466506",
    val whatsappMessage: String = "Hello AnrivonTechX, I want to know about your web development and AI chatbot services.",
    val whatsappVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun buildWhatsAppLaunchUrl(): String {
        val digitsCode = whatsappCountryCode.filter { it.isDigit() }.ifBlank { "91" }
        val digitsPhone = whatsappPhone.filter { it.isDigit() }.ifBlank { "9532466506" }
        val base = whatsappUrl.trim().takeIf { it.startsWith("https://") }
            ?: "https://wa.me/$digitsCode$digitsPhone"
        val cleanMsg = whatsappMessage.trim()
        if (cleanMsg.isEmpty()) return base
        val encoded = android.net.Uri.encode(cleanMsg)
        val separator = if (base.contains("?")) "&" else "?"
        return "$base${separator}text=$encoded"
    }

    companion object {
        const val DOC_ID = "social_media"
        fun defaultAnrivon(): SocialMediaConfig = SocialMediaConfig(id = DOC_ID)
    }
}
