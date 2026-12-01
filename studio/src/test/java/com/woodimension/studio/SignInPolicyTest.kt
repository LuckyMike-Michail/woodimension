package com.woodimension.studio

import com.woodimension.shared.CloudConfig
import com.woodimension.shared.CloudEnvironment
import com.woodimension.studio.auth.SignInPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInPolicyTest {
    private val emulator = CloudConfig.emulator()
    private val live = CloudConfig(CloudEnvironment.Production, "woodimension-prod", "1:2:android:3", "key")

    @Test
    fun emailAndPasswordExistOnlyForTheLocalEmulator() {
        assertTrue(SignInPolicy.passwordAllowed(emulator))
        assertFalse("a live backend never offers a password", SignInPolicy.passwordAllowed(live))
        assertFalse(SignInPolicy.passwordAllowed(CloudConfig.NotSetUp))
    }

    @Test
    fun googleSignInNeedsAConfiguredProjectAndAClientId() {
        assertTrue(SignInPolicy.googleAllowed(live, "123.apps.googleusercontent.com"))
        assertFalse(SignInPolicy.googleAllowed(live, ""))
        assertFalse(SignInPolicy.googleAllowed(CloudConfig.NotSetUp, "123.apps.googleusercontent.com"))
    }
}
