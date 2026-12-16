package com.edumora.trayectoria.unit.auth

import com.edumora.trayectoria.infrastructure.security.jwt.JwtService
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.io.Decoders
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@DisplayName("JwtService (unit)")
class JwtServiceTest {

    private val secret = Base64.getEncoder()
        .encodeToString("unit-test-secret-key-with-at-least-32-bytes!!".toByteArray())
    private val service = JwtService(secret, 60_000L, 600_000L)

    private fun details(email: String = "ana@test.com", role: String = "ROLE_CANDIDATE"): UserDetails =
        User.builder().username(email).password("x").authorities(role).build()

    private fun claimsOf(token: String) =
        Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)))
            .build()
            .parseSignedClaims(token)
            .payload

    @Test
    @DisplayName("the access token carries the email as subject and the roles as authorities")
    fun `access token claims`() {
        // Verifies: REQ-AUTH-008
        val claims = claimsOf(service.generateAccessToken(details(role = "ROLE_COMPANY")))

        assertEquals("ana@test.com", claims.subject)
        assertEquals("ROLE_COMPANY", claims["authorities"])
    }

    @Test
    @DisplayName("the refresh token has the same subject but no authorities")
    fun `refresh token claims`() {
        // Verifies: REQ-AUTH-008
        val claims = claimsOf(service.generateRefreshToken(details()))

        assertEquals("ana@test.com", claims.subject)
        assertNull(claims["authorities"])
    }

    @Test
    @DisplayName("token lifetimes follow the configured durations")
    fun `token lifetimes`() {
        // Verifies: REQ-AUTH-008
        val access = claimsOf(service.generateAccessToken(details()))
        val refresh = claimsOf(service.generateRefreshToken(details()))

        // JWT dates have one-second precision, hence the tolerance of one second.
        assertTrue((access.expiration.time - access.issuedAt.time) / 1000 in 59L..61L)
        assertTrue((refresh.expiration.time - refresh.issuedAt.time) / 1000 in 599L..601L)
    }

    @Test
    @DisplayName("a valid token is valid for its own user and invalid for another one")
    fun `valid token`() {
        // Verifies: REQ-AUTH-009
        val token = service.generateAccessToken(details("ana@test.com"))

        assertTrue(service.isTokenValid(token, details("ana@test.com")))
        assertFalse(service.isTokenValid(token, details("bob@test.com")))
    }

    @Test
    @DisplayName("a malformed token is not valid")
    fun `malformed token`() {
        // Verifies: REQ-AUTH-009
        assertFalse(service.isTokenValid("not-a-jwt", details()))
    }

    @Test
    @DisplayName("a token signed with another key is not valid")
    fun `wrong key`() {
        // Verifies: REQ-AUTH-009
        val otherSecret = Base64.getEncoder()
            .encodeToString("another-secret-key-with-at-least-32-bytes!!".toByteArray())
        val foreignToken = JwtService(otherSecret, 60_000L, 600_000L).generateAccessToken(details())

        assertFalse(service.isTokenValid(foreignToken, details()))
        assertFailsWith<JwtException> { service.extractEmail(foreignToken) }
    }

    @Test
    @DisplayName("a token whose payload was swapped keeps its old signature and is rejected")
    fun `tampered payload`() {
        // Verifies: REQ-AUTH-009
        val ana = service.generateAccessToken(details("ana@test.com")).split(".")
        val bob = service.generateAccessToken(details("bob@test.com")).split(".")
        val forged = "${ana[0]}.${bob[1]}.${ana[2]}"

        assertFalse(service.isTokenValid(forged, details("bob@test.com")))
        assertFailsWith<JwtException> { service.extractEmail(forged) }
    }

    @Test
    @DisplayName("an expired token is not valid")
    fun `expired token`() {
        // Verifies: REQ-AUTH-009
        val expired = JwtService(secret, -5_000L, -5_000L).generateAccessToken(details())

        assertFalse(service.isTokenValid(expired, details()))
    }

    @Test
    @DisplayName("asking an expired token whether it is expired throws instead of answering true (Finding HAL-002)")
    fun `isTokenExpired throws on expired token`() {
        // Verifies: REQ-AUTH-009
        // Characterization test: documents current behaviour. See docs/testing/hallazgos.md, HAL-002.
        val expired = JwtService(secret, -5_000L, -5_000L).generateAccessToken(details())

        assertFailsWith<ExpiredJwtException> { service.isTokenExpired(expired) }
    }

    @Test
    @DisplayName("a refresh token is also accepted as an access token (Finding HAL-001)")
    fun `refresh token passes the access validation`() {
        // Verifies: REQ-AUTH-009
        // Characterization test: there is no token-type claim. See docs/testing/hallazgos.md, HAL-001.
        val refresh = service.generateRefreshToken(details())

        assertTrue(service.isTokenValid(refresh, details()))
    }
}
