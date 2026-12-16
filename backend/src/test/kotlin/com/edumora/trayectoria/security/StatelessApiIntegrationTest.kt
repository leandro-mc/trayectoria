package com.edumora.trayectoria.security

import com.edumora.trayectoria.BaseIntegrationTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import kotlin.test.assertNull

@DisplayName("Security — Stateless API")
class StatelessApiIntegrationTest : BaseIntegrationTest() {

    @Test
    @DisplayName("an authenticated request creates no HTTP session and sets no cookie")
    fun `no session and no cookie`() {
        // Verifies: REQ-SEC-001
        val token = candidateToken()

        val result = mockMvc.get("/v1/candidates/me") {
            header("Authorization", "Bearer $token")
        }.andExpect { status { isOk() } }.andReturn()

        assertNull(result.request.getSession(false), "the API must not create a session")
        assertNull(result.response.getHeader("Set-Cookie"), "the API must not set cookies")
    }
}
