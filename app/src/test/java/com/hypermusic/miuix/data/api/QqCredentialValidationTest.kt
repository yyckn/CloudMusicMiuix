package com.hypermusic.miuix.data.api

import com.google.gson.JsonObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QqCredentialValidationTest {
    @Test
    fun validCredentialDoesNotRequestADeviceSession() {
        var retried = false
        validateQqCredential(
            request = { JsonObject() },
            requestWithSession = { retried = true; JsonObject() },
        )
        assertFalse(retried)
    }

    @Test
    fun authenticationError1000CanBeRetriedWithDeviceSession() {
        var retried = false
        validateQqCredential(
            request = { throw QqMusicCgiException(1000, "request failed") },
            requestWithSession = { retried = true; JsonObject() },
        )
        assertTrue(retried)
    }

    @Test
    fun aCredentialRejectedByTheSessionIsNotAccepted() {
        val failure = assertThrows(IllegalStateException::class.java) {
            validateQqCredential(
                request = { JsonObject().apply { addProperty("code", 1000) } },
                requestWithSession = { JsonObject().apply { addProperty("code", 104401) } },
            )
        }
        assertTrue(failure.message.orEmpty().contains("重新登录"))
    }

    @Test
    fun rateLimitErrorDoesNotRetryWithDeviceSession() {
        val original = QqMusicCgiException(2001, "请稍后再试")
        val failure = assertThrows(QqMusicCgiException::class.java) {
            validateQqCredential(
                request = { throw original },
                requestWithSession = { error("Unexpected retry") },
            )
        }
        assertSame(original, failure)
    }
}
