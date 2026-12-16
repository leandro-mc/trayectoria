package com.edumora.trayectoria.unit.auth

import com.edumora.trayectoria.application.usecase.auth.RefreshTokenUseCase
import com.edumora.trayectoria.infrastructure.security.jwt.JwtService
import com.edumora.trayectoria.shared.exception.UnauthorizedException
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.auth.RefreshTokenRequest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@DisplayName("RefreshTokenUseCase (unit)")
class RefreshTokenUseCaseTest {

    private fun secretOf(text: String) = Base64.getEncoder().encodeToString(text.toByteArray())

    private val secret = secretOf("unit-test-secret-key-with-at-least-32-bytes!!")
    private val jwtService = JwtService(secret, 60_000L, 600_000L)
    private val userDetailsService = mockOf<UserDetailsService>()
    private val useCase = RefreshTokenUseCase(jwtService, userDetailsService)

    private fun details(role: String = "ROLE_COMPANY", enabled: Boolean = true): UserDetails =
        User.builder().username("acme@test.com").password("x").authorities(role).disabled(!enabled).build()

    @Test
    @DisplayName("a valid refresh token returns a new pair of tokens for the same user, with the role from the database")
    fun `refresh success`() {
        // Verifies: REQ-AUTH-010
        val details = details("ROLE_COMPANY")
        whenever(userDetailsService.loadUserByUsername("acme@test.com")).thenReturn(details)
        val refreshToken = jwtService.generateRefreshToken(details)

        val response = useCase.execute(RefreshTokenRequest(refreshToken))

        assertEquals("acme@test.com", response.email)
        assertEquals("COMPANY", response.role)
        assertEquals("acme@test.com", jwtService.extractEmail(response.accessToken))
        assertEquals("acme@test.com", jwtService.extractEmail(response.refreshToken))
    }

    @Test
    @DisplayName("a malformed refresh token is rejected with 401 and no user is loaded")
    fun `refresh malformed`() {
        // Verifies: REQ-AUTH-011
        val error = assertFailsWith<UnauthorizedException> { useCase.execute(RefreshTokenRequest("garbage")) }

        assertEquals("Invalid refresh token", error.message)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("a refresh token signed with another key is rejected with 401")
    fun `refresh wrong key`() {
        // Verifies: REQ-AUTH-011
        val foreign = JwtService(secretOf("another-secret-key-with-at-least-32-bytes!!"), 60_000L, 600_000L)
            .generateRefreshToken(details())

        assertFailsWith<UnauthorizedException> { useCase.execute(RefreshTokenRequest(foreign)) }
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("an expired refresh token is rejected with 401 (message is 'Invalid', not 'expired': Finding HAL-002)")
    fun `refresh expired`() {
        // Verifies: REQ-AUTH-011
        // Characterization: the 'Refresh token has expired' branch is unreachable because
        // extractEmail already throws for an expired token. See docs/testing/hallazgos.md, HAL-002.
        val expired = JwtService(secret, 60_000L, -5_000L).generateRefreshToken(details())

        val error = assertFailsWith<UnauthorizedException> { useCase.execute(RefreshTokenRequest(expired)) }

        assertEquals("Invalid refresh token", error.message)
        Mockito.verifyNoInteractions(userDetailsService)
    }

    @Test
    @DisplayName("an access token is accepted as a refresh token (Finding HAL-001)")
    fun `refresh accepts access token`() {
        // Verifies: REQ-AUTH-010
        // Characterization: tokens have no type claim. See docs/testing/hallazgos.md, HAL-001.
        val details = details()
        whenever(userDetailsService.loadUserByUsername("acme@test.com")).thenReturn(details)
        val accessToken = jwtService.generateAccessToken(details)

        val response = useCase.execute(RefreshTokenRequest(accessToken))

        assertEquals("acme@test.com", response.email)
    }

    @Test
    @DisplayName("a disabled account can still renew its tokens (Finding HAL-019)")
    fun `refresh does not check the account status`() {
        // Verifies: REQ-AUTH-010
        // Characterization: only login checks enabled/locked. See docs/testing/hallazgos.md, HAL-019.
        val disabled = details(enabled = false)
        whenever(userDetailsService.loadUserByUsername("acme@test.com")).thenReturn(disabled)
        val refreshToken = jwtService.generateRefreshToken(disabled)

        val response = useCase.execute(RefreshTokenRequest(refreshToken))

        assertEquals("acme@test.com", response.email)
    }
}
