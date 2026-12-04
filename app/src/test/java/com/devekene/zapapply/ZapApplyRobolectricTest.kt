package com.devekene.zapapply

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.devekene.zapapply.data.firebase.ensureFirebaseInitialized
import com.devekene.zapapply.data.firebase.resolveDefaultWebClientId
import com.devekene.zapapply.ui.screens.SplashConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZapApplyRobolectricTest {

    @Test
    fun `verifies Zap Apply package id and app name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.devekene.zapapply", context.packageName)
        assertEquals("Zap Apply", context.getString(R.string.app_name))
    }

    @Test
    fun `verifies splash screen duration is at least 6 seconds`() {
        assertTrue(SplashConstants.SPLASH_DURATION_MS >= 6_000L)
    }

    @Test
    fun `verifies default FirebaseApp initializes and resolves web client id`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val firebaseApp = ensureFirebaseInitialized(context)
        assertNotNull(firebaseApp)
        val clientId = resolveDefaultWebClientId(context)
        assertFalse(clientId.isNullOrBlank())
    }
}
