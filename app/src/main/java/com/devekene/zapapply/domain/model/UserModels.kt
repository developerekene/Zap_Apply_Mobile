package com.devekene.zapapply.domain.model

enum class MembershipTier(
    val id: String,
    val displayName: String,
    val badgeLabel: String,
    val priceDisplay: String,
    val monthlyTailorLimit: Int?
) {
    SILVER(
        id = "silver",
        displayName = "Silver Mode",
        badgeLabel = "Silver (Free)",
        priceDisplay = "£0 forever",
        monthlyTailorLimit = 2
    ),
    GOLD(
        id = "gold",
        displayName = "Gold Member",
        badgeLabel = "Gold (£4.99)",
        priceDisplay = "£4.99/month",
        monthlyTailorLimit = null
    ),
    PLATINUM(
        id = "platinum",
        displayName = "Platinum VIP",
        badgeLabel = "Platinum VIP (£9.99)",
        priceDisplay = "£9.99/month",
        monthlyTailorLimit = null
    );

    companion object {
        fun fromId(id: String?): MembershipTier =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SILVER
    }
}

enum class AuthProvider(val id: String, val label: String) {
    EMAIL("email", "Email & Password"),
    GOOGLE("google", "Google"),
    FACEBOOK("facebook", "Facebook");

    companion object {
        fun fromId(id: String?): AuthProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EMAIL
    }
}

data class UserSliceState(
    val isAuthenticated: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val registrationDate: String = "",
    val membershipTier: MembershipTier = MembershipTier.SILVER,
    val provider: AuthProvider = AuthProvider.EMAIL,
    val avatarUrl: String = "",
    val tailorsUsedThisMonth: Int = 0
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Zap.AI Candidate" }

    val initials: String
        get() {
            val f = firstName.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            val l = lastName.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            return (f + l).ifBlank { "ZA" }
        }
}
