package com.edumora.trayectoria.unit.profiles

import com.edumora.trayectoria.application.usecase.GetPublicProfileUseCase
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.CompanyProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobApplicationRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.mapper.CandidateProfileMapper
import com.edumora.trayectoria.web.mapper.JobOfferMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@DisplayName("GetPublicProfileUseCase, access to candidate profiles (unit)")
class PublicProfileAccessTest {

    private val userRepository = mockOf<UserRepository>()
    private val companyRepository = mockOf<CompanyProfileRepository>()
    private val candidateRepository = mockOf<CandidateProfileRepository>()
    private val offerRepository = mockOf<JobOfferRepository>()
    private val applicationRepository = mockOf<JobApplicationRepository>()

    private val useCase = GetPublicProfileUseCase(
        userRepository, companyRepository, candidateRepository, offerRepository, applicationRepository,
        mockOf<JobOfferMapper>(), mockOf<CandidateProfileMapper>()
    )

    @Test
    @DisplayName("a company that received no application from the candidate gets 403 and the profile is never read")
    fun `unrelated company is refused`() {
        // Verifies: REQ-ROLE-005
        whenever(userRepository.findByEmail("hr@acme.com")).thenReturn(Optional.of(aUser(5L, "hr@acme.com", "ROLE_COMPANY")))
        whenever(applicationRepository.existsByCandidateUserIdAndJobOfferCompanyUserId(2L, 5L)).thenReturn(false)

        assertFailsWith<ForbiddenException> { useCase.candidate("hr@acme.com", 2L) }

        Mockito.verifyNoInteractions(candidateRepository)
    }

    @Test
    @DisplayName("an id that does not exist gets the same 403 as one that exists, so ids cannot be probed")
    fun `existing and missing ids look the same`() {
        // Verifies: REQ-ROLE-005
        whenever(userRepository.findByEmail("hr@acme.com")).thenReturn(Optional.of(aUser(5L, "hr@acme.com", "ROLE_COMPANY")))

        val existing = assertFailsWith<ForbiddenException> { useCase.candidate("hr@acme.com", 2L) }
        val missing = assertFailsWith<ForbiddenException> { useCase.candidate("hr@acme.com", 99999L) }

        assertEquals(existing.message, missing.message)
    }
}
