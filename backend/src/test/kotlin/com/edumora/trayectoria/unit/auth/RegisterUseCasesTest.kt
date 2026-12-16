package com.edumora.trayectoria.unit.auth

import com.edumora.trayectoria.application.usecase.auth.RegisterCandidateUseCase
import com.edumora.trayectoria.application.usecase.auth.RegisterCompanyUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.CandidateProfileEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.CompanyProfileEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.RoleEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.UserEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.CompanyProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.RoleRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.infrastructure.security.jwt.JwtService
import com.edumora.trayectoria.shared.exception.ConflictException
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.auth.RegisterCandidateRequest
import com.edumora.trayectoria.web.dto.request.auth.RegisterCompanyRequest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.Base64
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@DisplayName("Registration use cases (unit)")
class RegisterUseCasesTest {

    private val userRepository = mockOf<UserRepository>()
    private val roleRepository = mockOf<RoleRepository>()
    private val candidateRepository = mockOf<CandidateProfileRepository>()
    private val companyRepository = mockOf<CompanyProfileRepository>()
    private val encoder = BCryptPasswordEncoder()
    private val jwtService = JwtService(
        Base64.getEncoder().encodeToString("unit-test-secret-key-with-at-least-32-bytes!!".toByteArray()),
        60_000L,
        600_000L
    )

    private val savedUsers = mutableListOf<UserEntity>()
    private val savedCandidates = mutableListOf<CandidateProfileEntity>()
    private val savedCompanies = mutableListOf<CompanyProfileEntity>()

    private val candidateUseCase = RegisterCandidateUseCase(
        userRepository, roleRepository, candidateRepository, encoder, jwtService
    )
    private val companyUseCase = RegisterCompanyUseCase(
        userRepository, roleRepository, companyRepository, encoder, jwtService
    )

    private fun recordSaves() {
        whenever(userRepository.save(anyOf(UserEntity()))).thenAnswer {
            val user = it.getArgument<UserEntity>(0)
            savedUsers.add(user)
            user
        }
        whenever(candidateRepository.save(anyOf(CandidateProfileEntity()))).thenAnswer {
            val profile = it.getArgument<CandidateProfileEntity>(0)
            savedCandidates.add(profile)
            profile
        }
        whenever(companyRepository.save(anyOf(CompanyProfileEntity()))).thenAnswer {
            val profile = it.getArgument<CompanyProfileEntity>(0)
            savedCompanies.add(profile)
            profile
        }
    }

    @Test
    @DisplayName("registering a candidate saves a hashed password, the candidate role and the profile names")
    fun `register candidate success`() {
        // Verifies: REQ-AUTH-001, REQ-AUTH-004
        whenever(roleRepository.findByName("ROLE_CANDIDATE")).thenReturn(Optional.of(RoleEntity(id = 1L, name = "ROLE_CANDIDATE")))
        recordSaves()

        val response = candidateUseCase.execute(
            RegisterCandidateRequest("ana@test.com", "password123", "Ana", "Mora")
        )

        assertEquals(1, savedUsers.size)
        val user = savedUsers.single()
        assertEquals("ana@test.com", user.email)
        assertNotEquals("password123", user.password)
        assertTrue(encoder.matches("password123", user.password))
        assertEquals(setOf("ROLE_CANDIDATE"), user.roles.map { it.name }.toSet())
        assertEquals("Ana", savedCandidates.single().firstName)
        assertEquals("Mora", savedCandidates.single().lastName)
        assertEquals("CANDIDATE", response.role)
        assertEquals("ana@test.com", jwtService.extractEmail(response.accessToken))
    }

    @Test
    @DisplayName("registering a company saves a hashed password, the company role and the company name")
    fun `register company success`() {
        // Verifies: REQ-AUTH-002, REQ-AUTH-004
        whenever(roleRepository.findByName("ROLE_COMPANY")).thenReturn(Optional.of(RoleEntity(id = 2L, name = "ROLE_COMPANY")))
        recordSaves()

        val response = companyUseCase.execute(RegisterCompanyRequest("hr@acme.com", "password123", "Acme"))

        val user = savedUsers.single()
        assertNotEquals("password123", user.password)
        assertTrue(encoder.matches("password123", user.password))
        assertEquals(setOf("ROLE_COMPANY"), user.roles.map { it.name }.toSet())
        assertEquals("Acme", savedCompanies.single().companyName)
        assertEquals("COMPANY", response.role)
        assertEquals("hr@acme.com", jwtService.extractEmail(response.refreshToken))
    }

    @Test
    @DisplayName("a candidate with an existing email gets 409 and nothing is saved")
    fun `register candidate duplicate`() {
        // Verifies: REQ-AUTH-003
        whenever(userRepository.existsByEmail("dup@test.com")).thenReturn(true)

        val error = assertFailsWith<ConflictException> {
            candidateUseCase.execute(RegisterCandidateRequest("dup@test.com", "password123", "Ana", "Mora"))
        }

        // Characterization (Finding HAL-009): the message repeats the email, which confirms it exists.
        assertEquals("Email already in use: dup@test.com", error.message)
        Mockito.verify(userRepository, Mockito.never()).save(anyOf(UserEntity()))
        Mockito.verify(candidateRepository, Mockito.never()).save(anyOf(CandidateProfileEntity()))
    }

    @Test
    @DisplayName("a company with an existing email gets 409 and nothing is saved")
    fun `register company duplicate`() {
        // Verifies: REQ-AUTH-003
        whenever(userRepository.existsByEmail("dup@acme.com")).thenReturn(true)

        assertFailsWith<ConflictException> {
            companyUseCase.execute(RegisterCompanyRequest("dup@acme.com", "password123", "Acme"))
        }

        Mockito.verify(userRepository, Mockito.never()).save(anyOf(UserEntity()))
        Mockito.verify(companyRepository, Mockito.never()).save(anyOf(CompanyProfileEntity()))
    }
}
