package com.edumora.trayectoria.unit.auth

import com.edumora.trayectoria.application.usecase.auth.LoginUseCase
import com.edumora.trayectoria.infrastructure.security.jwt.JwtService
import com.edumora.trayectoria.shared.exception.UnauthorizedException
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.auth.LoginRequest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetailsService
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@DisplayName("LoginUseCase (unit)")
class LoginUseCaseTest {

    private val authenticationManager = mockOf<AuthenticationManager>()
    private val userDetailsService = mockOf<UserDetailsService>()
    private val jwtService = JwtService(
        Base64.getEncoder().encodeToString("unit-test-secret-key-with-at-least-32-bytes!!".toByteArray()),
        60_000L,
        600_000L
    )
    private val useCase = LoginUseCase(authenticationManager, userDetailsService, jwtService)

    @Test
    @DisplayName("valid credentials return both tokens, the email and the role")
    fun `login success`() {
        // Verifies: REQ-AUTH-006
        val details = User.builder().username("ana@test.com").password("x").authorities("ROLE_CANDIDATE").build()
        whenever(userDetailsService.loadUserByUsername("ana@test.com")).thenReturn(details)

        val response = useCase.execute(LoginRequest("ana@test.com", "password123"))

        assertEquals("ana@test.com", response.email)
        assertEquals("CANDIDATE", response.role)
        assertEquals("ana@test.com", jwtService.extractEmail(response.accessToken))
        assertEquals("ana@test.com", jwtService.extractEmail(response.refreshToken))
    }

    @Test
    @DisplayName("bad credentials give a generic 401 and never load the user")
    fun `login bad credentials`() {
        // Verifies: REQ-AUTH-007
        whenever(authenticationManager.authenticate(anyOf<Authentication>(UsernamePasswordAuthenticationToken("a", "b"))))
            .thenThrow(BadCredentialsException("Bad credentials"))

        val error = assertFailsWith<UnauthorizedException> {
            useCase.execute(LoginRequest("nobody@test.com", "wrong-password"))
        }

        assertEquals("Invalid credentials", error.message)
        assertTrue(!error.message!!.contains("nobody@test.com"))
        Mockito.verifyNoInteractions(userDetailsService)
    }
}
