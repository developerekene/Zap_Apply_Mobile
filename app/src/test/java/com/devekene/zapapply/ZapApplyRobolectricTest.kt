package com.devekene.zapapply

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.devekene.zapapply.data.local.LocalWorkspaceRepository
import com.devekene.zapapply.data.local.LocalWorkspaceSnapshot
import com.devekene.zapapply.domain.model.ApplicationStatus
import com.devekene.zapapply.domain.model.MembershipTier
import com.devekene.zapapply.domain.model.TrackedApplication
import com.devekene.zapapply.domain.util.SampleCvFixtures
import com.devekene.zapapply.ui.screens.SplashConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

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
    fun `persists workspace and authenticates accounts locally without backend`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(context.cacheDir, "zap_test_${UUID.randomUUID()}").apply { mkdirs() }
        val repo = LocalWorkspaceRepository(tempDir)

        val signUp = repo.signUpAccount("Ada", "Lovelace", "ada@example.com", "secret123")
        assertTrue(signUp.isSuccess)
        val user = signUp.getOrThrow()
        assertEquals("Ada", user.firstName)
        assertTrue(user.isAuthenticated)

        assertTrue(repo.signInAccount("ada@example.com", "wrongpass").isFailure)
        assertTrue(repo.signInAccount("ada@example.com", "secret123").isSuccess)

        val sample = SampleCvFixtures.sampleResumeData("Ada Lovelace", "ada@example.com")
        val tracked = TrackedApplication(
            id = "app_1",
            jobTitle = "Staff Android Engineer",
            companyName = "Monzo",
            atsScore = 91,
            status = ApplicationStatus.APPLIED
        )
        repo.saveWorkspace(
            LocalWorkspaceSnapshot(
                userSlice = user.copy(membershipTier = MembershipTier.GOLD, tailorsUsedThisMonth = 3),
                resumeData = sample,
                trackedApplications = listOf(tracked)
            )
        )

        val reloaded = repo.loadWorkspace()
        assertEquals(MembershipTier.GOLD, reloaded.userSlice.membershipTier)
        assertEquals(3, reloaded.userSlice.tailorsUsedThisMonth)
        assertEquals("Ada Lovelace", reloaded.resumeData.contact.fullName)
        assertEquals(1, reloaded.trackedApplications.size)
        assertEquals("Monzo", reloaded.trackedApplications.first().companyName)

        tempDir.deleteRecursively()
    }
}
