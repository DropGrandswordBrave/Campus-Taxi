package edu.kmu.campustaxi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthFailureTest {
    @Test fun recognizesWrappedKeyFailureWithoutEchoingServerText() {
        val detail = "An internal error has occurred. [ API key not valid. Please pass a valid API key. ] private-data"
        val result = authFailureMessage(null, detail, false)
        assertTrue(result.contains("current_key"))
        assertFalse(result.contains("private-data"))
    }

    @Test fun credentialsDoNotRevealWhetherAnAccountExists() {
        val result = authFailureMessage("ERROR_INVALID_CREDENTIAL", null, false)
        assertTrue(result.contains("email and password"))
        for (code in listOf("ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD")) {
            assertEquals(result, authFailureMessage(code, null, false))
        }
    }

    @Test fun separatesNetworkProviderAndPolicyFailures() {
        assertTrue(authFailureMessage("ERROR_NETWORK_REQUEST_FAILED", null, false).contains("connection"))
        assertTrue(authFailureMessage("ERROR_OPERATION_NOT_ALLOWED", null, false).contains("providers"))
        assertTrue(authFailureMessage("ERROR_WEAK_PASSWORD", null, true).contains("policy"))
        assertFalse(authFailureMessage(null, "private-data", false).contains("private-data"))
    }
}
