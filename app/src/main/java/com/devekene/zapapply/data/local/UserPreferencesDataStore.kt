package com.devekene.zapapply.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.util.ExperienceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userDataStore: DataStore<Preferences> by preferencesDataStore(name = "zap_apply_user_slice")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
        val FIRST_NAME = stringPreferencesKey("first_name")
        val LAST_NAME = stringPreferencesKey("last_name")
        val EMAIL = stringPreferencesKey("email")
        val REGISTRATION_DATE = stringPreferencesKey("registration_date")
        val MEMBERSHIP_TIER = stringPreferencesKey("membership_tier")
        val PROVIDER = stringPreferencesKey("provider")
        val AVATAR_URL = stringPreferencesKey("avatar_url")
        val TAILORS_USED_THIS_MONTH = intPreferencesKey("tailors_used_this_month")
    }

    val userSliceFlow: Flow<UserSliceState> = context.userDataStore.data.map { prefs ->
        UserSliceState(
            isAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false,
            firstName = prefs[Keys.FIRST_NAME].orEmpty(),
            lastName = prefs[Keys.LAST_NAME].orEmpty(),
            email = prefs[Keys.EMAIL].orEmpty(),
            registrationDate = prefs[Keys.REGISTRATION_DATE].orEmpty(),
            membershipTier = MembershipTier.fromId(prefs[Keys.MEMBERSHIP_TIER]),
            provider = AuthProvider.fromId(prefs[Keys.PROVIDER]),
            avatarUrl = prefs[Keys.AVATAR_URL].orEmpty(),
            tailorsUsedThisMonth = prefs[Keys.TAILORS_USED_THIS_MONTH] ?: 0
        )
    }

    suspend fun loginUser(
        email: String,
        firstName: String,
        lastName: String,
        provider: AuthProvider,
        avatarUrl: String = ""
    ) {
        context.userDataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = true
            prefs[Keys.EMAIL] = email.trim()
            if (firstName.isNotBlank()) prefs[Keys.FIRST_NAME] = firstName.trim()
            if (lastName.isNotBlank()) prefs[Keys.LAST_NAME] = lastName.trim()
            if (prefs[Keys.REGISTRATION_DATE].isNullOrBlank()) {
                prefs[Keys.REGISTRATION_DATE] = ExperienceCalculator.todayIsoDate()
            }
            prefs[Keys.PROVIDER] = provider.id
            prefs[Keys.AVATAR_URL] = avatarUrl
        }
    }

    suspend fun signupUser(
        firstName: String,
        lastName: String,
        email: String,
        registrationDate: String,
        provider: AuthProvider
    ) {
        context.userDataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = true
            prefs[Keys.FIRST_NAME] = firstName.trim()
            prefs[Keys.LAST_NAME] = lastName.trim()
            prefs[Keys.EMAIL] = email.trim()
            prefs[Keys.REGISTRATION_DATE] = registrationDate.ifBlank { ExperienceCalculator.todayIsoDate() }
            prefs[Keys.PROVIDER] = provider.id
            prefs[Keys.MEMBERSHIP_TIER] = MembershipTier.SILVER.id
        }
    }

    suspend fun logoutUser() {
        context.userDataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = false
        }
    }

    suspend fun updateMembershipTier(tier: MembershipTier) {
        context.userDataStore.edit { prefs ->
            prefs[Keys.MEMBERSHIP_TIER] = tier.id
        }
    }

    suspend fun updateUserProfile(firstName: String, lastName: String, email: String) {
        context.userDataStore.edit { prefs ->
            prefs[Keys.FIRST_NAME] = firstName.trim()
            prefs[Keys.LAST_NAME] = lastName.trim()
            prefs[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun incrementTailorUsage() {
        context.userDataStore.edit { prefs ->
            val current = prefs[Keys.TAILORS_USED_THIS_MONTH] ?: 0
            prefs[Keys.TAILORS_USED_THIS_MONTH] = current + 1
        }
    }
}
