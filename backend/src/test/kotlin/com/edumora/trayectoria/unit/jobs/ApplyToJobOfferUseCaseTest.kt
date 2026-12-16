package com.edumora.trayectoria.unit.jobs

import com.edumora.trayectoria.application.usecase.jobapplication.ApplyToJobOfferUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.GeneratedCurriculumEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.JobApplicationEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.GeneratedCurriculumRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobApplicationRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ConflictException
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.shared.exception.UnprocessableEntityException
import com.edumora.trayectoria.unit.support.aCandidate
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anOffer
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.application.ApplyRequest
import com.edumora.trayectoria.web.dto.response.JobApplicationResponse
import com.edumora.trayectoria.web.mapper.JobApplicationMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@DisplayName("ApplyToJobOfferUseCase (unit)")
class ApplyToJobOfferUseCaseTest {

    private val userRepository = mockOf<UserRepository>()
    private val candidateRepository = mockOf<CandidateProfileRepository>()
    private val offerRepository = mockOf<JobOfferRepository>()
    private val applicationRepository = mockOf<JobApplicationRepository>()
    private val curriculumRepository = mockOf<GeneratedCurriculumRepository>()
    private val mapper = mockOf<JobApplicationMapper>()
    private val response = mockOf<JobApplicationResponse>()
    private val saved = mutableListOf<JobApplicationEntity>()

    private val useCase = ApplyToJobOfferUseCase(
        userRepository, candidateRepository, offerRepository, applicationRepository, curriculumRepository, mapper
    )

    @BeforeEach
    fun setUp() {
        whenever(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(aUser(1L, "ana@test.com")))
        whenever(candidateRepository.findByUserId(1L)).thenReturn(Optional.of(aCandidate(1L)))
        whenever(applicationRepository.save(anyOf(JobApplicationEntity()))).thenAnswer {
            val application = it.getArgument<JobApplicationEntity>(0)
            saved.add(application)
            application
        }
        whenever(mapper.toResponse(anyOf(JobApplicationEntity()))).thenReturn(response)
    }

    private fun offerIs(status: String) {
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.of(anOffer(10L, status = status)))
    }

    @Test
    @DisplayName("applying to an active offer saves a PENDING application for the candidate and the offer")
    fun `apply success`() {
        // Verifies: REQ-APP-001
        offerIs("ACTIVE")

        val result = useCase.execute("ana@test.com", 10L, ApplyRequest())

        assertSame(response, result)
        val application = saved.single()
        assertEquals("PENDING", application.status)
        assertEquals(1L, application.candidate?.userId)
        assertEquals(10L, application.jobOffer?.id)
        assertNull(application.curriculum)
    }

    @Test
    @DisplayName("an offer that is not ACTIVE is refused with 422 and nothing is saved")
    fun `apply to inactive offer`() {
        // Verifies: REQ-APP-002
        listOf("CLOSED", "DRAFT").forEach { status ->
            offerIs(status)

            val error = assertFailsWith<UnprocessableEntityException> {
                useCase.execute("ana@test.com", 10L, ApplyRequest())
            }

            assertEquals("Cannot apply to a ${status.lowercase()} job offer", error.message)
        }
        assertTrue(saved.isEmpty())
    }

    @Test
    @DisplayName("a second application to the same offer is refused with 409")
    fun `apply twice`() {
        // Verifies: REQ-APP-003
        offerIs("ACTIVE")
        whenever(applicationRepository.existsByCandidateUserIdAndJobOfferId(1L, 10L)).thenReturn(true)

        assertFailsWith<ConflictException> { useCase.execute("ana@test.com", 10L, ApplyRequest()) }

        assertTrue(saved.isEmpty())
    }

    @Test
    @DisplayName("a curriculum that is not the candidate's is refused with 404 and nothing is saved")
    fun `apply with foreign curriculum`() {
        // Verifies: REQ-APP-004
        offerIs("ACTIVE")
        whenever(curriculumRepository.findByIdAndCandidateUserId(99L, 1L)).thenReturn(Optional.empty())

        assertFailsWith<NotFoundException> { useCase.execute("ana@test.com", 10L, ApplyRequest(curriculumId = 99L)) }

        assertTrue(saved.isEmpty())
    }

    @Test
    @DisplayName("the candidate's own curriculum is attached to the application")
    fun `apply with own curriculum`() {
        // Verifies: REQ-APP-004
        offerIs("ACTIVE")
        whenever(curriculumRepository.findByIdAndCandidateUserId(7L, 1L))
            .thenReturn(Optional.of(GeneratedCurriculumEntity(id = 7L)))

        useCase.execute("ana@test.com", 10L, ApplyRequest(curriculumId = 7L))

        assertEquals(7L, saved.single().curriculum?.id)
    }

    @Test
    @DisplayName("an unknown offer is a 404 and nothing is saved")
    fun `apply to missing offer`() {
        // Verifies: REQ-APP-001
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.empty())

        assertFailsWith<NotFoundException> { useCase.execute("ana@test.com", 10L, ApplyRequest()) }

        assertTrue(saved.isEmpty())
    }
}
