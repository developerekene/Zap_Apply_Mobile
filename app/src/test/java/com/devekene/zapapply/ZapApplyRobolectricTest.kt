package com.devekene.zapapply

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
}
