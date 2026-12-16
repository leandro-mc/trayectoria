package com.edumora.trayectoria.unit.security

import com.edumora.trayectoria.infrastructure.security.config.SecurityConfig
import com.edumora.trayectoria.infrastructure.security.jwt.JwtAuthenticationFilter
import com.edumora.trayectoria.infrastructure.security.service.UserDetailsServiceImpl
import com.edumora.trayectoria.unit.support.mockOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@DisplayName("SecurityConfig beans (unit)")
class SecurityConfigTest {

    private val config = SecurityConfig(mockOf<JwtAuthenticationFilter>(), mockOf<UserDetailsServiceImpl>())

    @Test
    @DisplayName("CORS accepts only the listed origins, with credentials and the expected methods")
    fun `cors configuration`() {
        // Verifies: REQ-SEC-002
        val cors = config.corsConfigurationSource()
            .getCorsConfiguration(MockHttpServletRequest("GET", "/v1/job-offers"))
        assertNotNull(cors)

        assertEquals("https://trayectoria-web.vercel.app", cors.checkOrigin("https://trayectoria-web.vercel.app"))
        assertEquals("http://localhost:3000", cors.checkOrigin("http://localhost:3000"))
        assertNull(cors.checkOrigin("https://evil.example.com"))
        assertNull(cors.checkOrigin("https://trayectoria-web.vercel.app.evil.com"))
        assertEquals(true, cors.allowCredentials)
        assertEquals(listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"), cors.allowedMethods)
        assertFalse(cors.allowedOriginPatterns.orEmpty().contains("*"))
    }

    @Test
    @DisplayName("passwords are hashed with salted BCrypt and the hash verifies")
    fun `password encoder`() {
        // Verifies: REQ-AUTH-004
        val encoder = config.passwordEncoder()

        val first = encoder.encode("password123")
        val second = encoder.encode("password123")

        assertTrue(first.startsWith("\$2a\$"))
        assertTrue(first != second, "each hash must use its own salt")
        assertTrue(encoder.matches("password123", first))
        assertFalse(encoder.matches("other-password", first))
    }

    @Test
    @DisplayName("BCrypt runs with the default strength 10 although the code comment says 12 (Finding HAL-006)")
    fun `password encoder strength`() {
        // Verifies: REQ-AUTH-004
        // Characterization test. See docs/testing/hallazgos.md, HAL-006.
        assertTrue(config.passwordEncoder().encode("password123").startsWith("\$2a\$10\$"))
    }
}
