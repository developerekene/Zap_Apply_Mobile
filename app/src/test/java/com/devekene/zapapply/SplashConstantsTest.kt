package com.devekene.zapapply

import com.devekene.zapapply.ui.screens.SplashConstants
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashConstantsTest {

    @Test
    fun `splash screen lasts at least 6 seconds`() {
        assertTrue(SplashConstants.SPLASH_DURATION_MS >= 6_000L)
    }
}
