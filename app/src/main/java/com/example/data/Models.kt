package com.example.data

import androidx.annotation.Keep
import com.example.ui.theme.PlotPlanAccentTheme
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object AppConstants {
    const val CREATOR_ADMIN_EMAIL = "sonisumantkumari88@gmail.com"
    const val DEFAULT_UPI_PHONE = "9899999228"
    const val DEFAULT_MERCHANT_NAME = "PlotPlan Official"
    const val DEFAULT_IRL_DELIVERY_TEXT = "Orders are placed and delivered in 7-10 days after confirming payment."
    const val IRL_PLANNER_PRICE_INR = 79
}

enum class PlanTier(
    val code: String,
    val label: String,
    val priceInr: Int,
    val tagline: String,
    val perks: List<String>
) {
    FREE(
        code = "FREE",
        label = "Free Base",
        priceInr = 0,
        tagline = "Core daily schedule plotting.",
        perks = listOf(
            "30-second context setup",
            "Live AI daily block plotting",
            "Free-space finder & task privacy",
            "Daily streak tracking"
        )
    ),
    AMETHYST(
        code = "AMETHYST",
        label = "Amethyst",
        priceInr = 99,
        tagline = "Custom themes, badges & banners.",
        perks = listOf(
            "Amethyst Glow custom theme",
            "Custom profile badges & banners",
            "Personalized shareable streak cards",
            "Everything in Free Base"
        )
    ),
    PLATINUM(
        code = "PLATINUM",
        label = "Platinum",
        priceInr = 159,
        tagline = "Smart rescheduling & AI chat.",
        perks = listOf(
            "Enhanced Gemini AI coach chat",
            "Smart energy-adaptive rescheduling",
            "Habit support & deeper tracking",
            "Platinum Ice theme included"
        )
    ),
    EMERALD(
        code = "EMERALD",
        label = "Emerald",
        priceInr = 249,
        tagline = "All themes plus full roadmaps.",
        perks = listOf(
            "All themes, badges & banners unlocked",
            "Full custom multi-week AI roadmaps",
            "Priority creator support",
            "Includes Amethyst & Platinum perks"
        )
    );

    fun includesTheme(theme: PlotPlanAccentTheme): Boolean = when (theme) {
        PlotPlanAccentTheme.EMERALD_CYBER -> true
        PlotPlanAccentTheme.AMETHYST_GLOW -> this == AMETHYST || this == PLATINUM || this == EMERALD
        PlotPlanAccentTheme.PLATINUM_ICE -> this == PLATINUM || this == EMERALD
    }

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: FREE
    }
}

enum class EnergyLevel(val code: String, val label: String, val subtitle: String) {
    LOW("LOW", "Low", "Light pace, extra buffers"),
    MEDIUM("MEDIUM", "Balanced", "Steady student rhythm"),
    HIGH("HIGH", "Peak", "Deep focus & heavy blocks");

    companion object {
        fun fromRaw(raw: String?): EnergyLevel =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: MEDIUM
    }
}

enum class BlockCategory(val code: String, val label: String) {
    FIXED("FIXED", "Fixed"),
    STUDY("STUDY", "Study"),
    DEEP_WORK("DEEP_WORK", "Deep Work"),
    BREAK("BREAK", "Break"),
    HABIT("HABIT", "Habit"),
    WORKOUT("WORKOUT", "Workout");

    companion object {
        fun fromRaw(raw: String?): BlockCategory =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: STUDY
    }
}

enum class OrderStatus(val code: String, val label: String) {
    PENDING_VERIFICATION("PENDING_VERIFICATION", "Pending Verification"),
    CONFIRMED("CONFIRMED", "Confirmed"),
    DISPATCHED("DISPATCHED", "Dispatched"),
    DELIVERED("DELIVERED", "Delivered"),
    REJECTED("REJECTED", "Needs Review");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: PENDING_VERIFICATION
    }
}

fun themeFromRaw(raw: String?): PlotPlanAccentTheme =
    PlotPlanAccentTheme.entries.firstOrNull { it.name == raw?.uppercase() }
        ?: PlotPlanAccentTheme.EMERALD_CYBER

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "payment",
    val upiPhone: String = AppConstants.DEFAULT_UPI_PHONE,
    val upiId: String = "",
    val merchantName: String = AppConstants.DEFAULT_MERCHANT_NAME,
    val qrImageBase64: String = "",
    val irlDeliveryText: String = AppConstants.DEFAULT_IRL_DELIVERY_TEXT,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val handle: String = "student",
    val bio: String = "",
    val activeTier: String = "FREE",
    val selectedTheme: String = "EMERALD_CYBER",
    val streakDays: Long = 1L,
    val level: Long = 1L,
    val completedToday: Long = 0L,
    val totalToday: Long = 0L,
    val energyLevel: String = "MEDIUM",
    val fixedHoursText: String = "",
    val dailyGoalsText: String = "",
    val irlNotebookCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val category: String = "STUDY",
    val energyTag: String = "MEDIUM",
    val completed: Boolean = false,
    val aiGenerated: Boolean = false,
    val notes: String = "",
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendUid: String = "",
    val friendHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String = "",
    val activeTier: String = "FREE",
    val selectedTheme: String = "EMERALD_CYBER",
    val streakDays: Long = 1L,
    val level: Long = 1L,
    val completedToday: Long = 0L,
    val totalToday: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val buyerName: String = "",
    val buyerEmail: String = "",
    val itemType: String = "TIER",
    val itemCode: String = "AMETHYST",
    val itemName: String = "",
    val amountInr: Long = 0L,
    val upiPhoneUsed: String = AppConstants.DEFAULT_UPI_PHONE,
    val utrReference: String = "",
    val screenshotBase64: String = "",
    val shippingName: String = "",
    val shippingPhone: String = "",
    val shippingAddress: String = "",
    val shippingPincode: String = "",
    val status: String = "PENDING_VERIFICATION",
    val deliveryEtaText: String = AppConstants.DEFAULT_IRL_DELIVERY_TEXT,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminNotification(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val buyerUserId: String = "",
    val buyerName: String = "",
    val itemType: String = "IRL_PLANNER",
    val title: String = "",
    val message: String = "",
    val amountInr: Long = 0L,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CheckoutItem(
    val itemType: String,   // "TIER" or "IRL_PLANNER"
    val itemCode: String,   // "AMETHYST", "PLATINUM", "EMERALD", "IRL_NOTEBOOK"
    val itemName: String,
    val amountInr: Int,
    val subtitle: String
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
