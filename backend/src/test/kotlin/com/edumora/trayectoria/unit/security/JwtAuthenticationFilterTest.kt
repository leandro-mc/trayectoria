package com.edumora.trayectoria.unit.security

import com.edumora.trayectoria.infrastructure.security.jwt.JwtAuthenticationFilter
import com.edumora.trayectoria.infrastructure.security.jwt.JwtService
import com.edumora.trayectoria.infrastructure.security.service.UserDetailsServiceImpl
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UsernameNotFoundException
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@DisplayName("JwtAuthenticationFilter (unit)")
class JwtAuthenticationFilterTest {

    private val jwtService = JwtService(
        Base64.getEncoder().encodeToString("unit-test-secret-key-with-at-least-32-bytes!!".toByteArray()),
        60_000L,
        600_000L
    )
    private val userDetailsService = mockOf<UserDetailsServiceImpl>()
    private val filter = JwtAuthenticationFilter(jwtService, userDetailsService)

    @BeforeEach
    @AfterEach
    fun clearContext() = SecurityContextHolder.clearContext()

    private fun details(disabled: Boolean = false): UserDetails =
        User.builder().username("ana@test.com").password("x").authorities("ROLE_CANDIDATE").disabled(disabled).build()

    /** Runs the filter with the given Authorization header and returns the chain, to see if it was continued. */
    private fun runFilter(authorization: String?): MockFilterChain {
        val request = MockHttpServletRequest("GET", "/v1/candidates/me")
        authorization?.let { request.addHeader("Authorization", it) }
        val chain = MockFilterChain()
        filter.doFilter(request, MockHttpServletResponse(), chain)
        return chain
    }

    @Test
    @DisplayName("a valid Bearer token authenticates the request with the authorities from the database")
    fun `valid token`() {
        // Verifies: REQ-AUTH-013
        val details = details()
        whenever(userDetailsService.loadUserByUsername("ana@test.com")).thenReturn(details)

        val chain = runFilter("Bearer " + jwtService.generateAccessToken(details))

        val authentication = SecurityContextHolder.getContext().authentication
        assertNotNull(authentication)
        assertEquals("ana@test.com", (authentication.principal as UserDetails).username)
        assertEquals(setOf("ROLE_CANDIDATE"), authentication.authorities.map { it.authority }.toSet())
        assertNotNull(chain.request, "the filter chain must continue")
    }

    @Test
    @DisplayName("without an Authorization header the request continues unauthenticated")
    fun `no header`() {
        // Verifies: REQ-AUTH-013
        val chain = runFilter(null)

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("a header that does not start with 'Bearer ' is ignored")
    fun `not a bearer header`() {
        // Verifies: REQ-AUTH-013
        runFilter("Basic dXNlcjpwYXNz")

        assertNull(SecurityContextHolder.getContext().authentication)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("a garbage token leaves the request unauthenticated and does not load any user")
    fun `garbage token`() {
        // Verifies: REQ-AUTH-009, REQ-AUTH-013
        val chain = runFilter("Bearer not-a-jwt")

        assertNull(SecurityContextHolder.getContext().authentication)
        assertNotNull(chain.request)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("an expired token leaves the request unauthenticated")
    fun `expired token`() {
        // Verifies: REQ-AUTH-009, REQ-AUTH-013
        val expired = JwtService(
            Base64.getEncoder().encodeToString("unit-test-secret-key-with-at-least-32-bytes!!".toByteArray()),
            -5_000L,
            600_000L
        ).generateAccessToken(details())

        runFilter("Bearer $expired")

        assertNull(SecurityContextHolder.getContext().authentication)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("a token for a user that no longer exists makes the filter throw (Finding HAL-016)")
    fun `token of a missing user`() {
        // Verifies: REQ-AUTH-013
        // Characterization: the exception escapes the filter. See docs/testing/hallazgos.md, HAL-016.
        whenever(userDetailsService.loadUserByUsername("ana@test.com")).thenThrow(UsernameNotFoundException("gone"))
        val token = jwtService.generateAccessToken(details())

        assertFailsWith<UsernameNotFoundException> { runFilter("Bearer $token") }
    }

    @Test
    @DisplayName("a valid token of a disabled account still authenticates (Finding HAL-019)")
    fun `token of a disabled account`() {
        // Verifies: REQ-AUTH-013
        // Characterization: the filter does not look at enabled/locked. See docs/testing/hallazgos.md, HAL-019.
        val disabled = details(disabled = true)
        whenever(userDetailsService.loadUserByUsername("ana@test.com")).thenReturn(disabled)

        runFilter("Bearer " + jwtService.generateAccessToken(disabled))

        assertNotNull(SecurityContextHolder.getContext().authentication)
    }
}
