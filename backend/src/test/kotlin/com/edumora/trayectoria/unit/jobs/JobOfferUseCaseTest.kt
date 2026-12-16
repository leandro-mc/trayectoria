package com.edumora.trayectoria.unit.jobs

import com.edumora.trayectoria.application.usecase.joboffer.JobOfferUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.JobOfferEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.SkillEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.CompanyProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.SkillRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.unit.support.aCompany
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anOffer
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.joboffer.CreateJobOfferRequest
import com.edumora.trayectoria.web.dto.request.joboffer.UpdateJobOfferStatusRequest
import com.edumora.trayectoria.web.dto.response.JobOfferResponse
import com.edumora.trayectoria.web.mapper.JobOfferMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

@DisplayName("JobOfferUseCase (unit)")
class JobOfferUseCaseTest {

    private val userRepository = mockOf<UserRepository>()
    private val companyRepository = mockOf<CompanyProfileRepository>()
    private val offerRepository = mockOf<JobOfferRepository>()
    private val skillRepository = mockOf<SkillRepository>()
    private val mapper = mockOf<JobOfferMapper>()
    private val response = mockOf<JobOfferResponse>()
    private val savedOffers = mutableListOf<JobOfferEntity>()

    private val useCase = JobOfferUseCase(userRepository, companyRepository, offerRepository, skillRepository, mapper)
    private val company = aCompany(5L)

    @BeforeEach
    fun setUp() {
        // Company 5 owns offer 10; company 6 owns nothing.
        whenever(userRepository.findByEmail("hr@acme.com")).thenReturn(Optional.of(aUser(5L, "hr@acme.com", "ROLE_COMPANY")))
        whenever(userRepository.findByEmail("hr@other.com")).thenReturn(Optional.of(aUser(6L, "hr@other.com", "ROLE_COMPANY")))
        whenever(companyRepository.findByUserId(5L)).thenReturn(Optional.of(company))
        whenever(offerRepository.existsByIdAndCompanyUserId(10L, 5L)).thenReturn(true)
        whenever(offerRepository.save(anyOf(JobOfferEntity()))).thenAnswer {
            val offer = it.getArgument<JobOfferEntity>(0)
            savedOffers.add(offer)
            offer
        }
        whenever(mapper.toResponse(anyOf(JobOfferEntity()))).thenReturn(response)
    }

    @Test
    @DisplayName("a company creates an ACTIVE offer tied to its own profile, with the requested skills")
    fun `create offer`() {
        // Verifies: REQ-JOB-002
        whenever(skillRepository.findAllByIdIn(listOf(1L, 2L)))
            .thenReturn(listOf(SkillEntity(1L, "Kotlin"), SkillEntity(2L, "Spring")))

        val result = useCase.execute("hr@acme.com", listOf(1L, 2L))

        assertSame(response, result)
        val offer = savedOffers.single()
        assertSame(company, offer.company)
        assertEquals("Kotlin Developer", offer.title)
        assertEquals("ACTIVE", offer.status)
        assertEquals(setOf("Kotlin", "Spring"), offer.skills.map { it.name }.toSet())
    }

    private fun JobOfferUseCase.execute(email: String, skillIds: List<Long>) =
        create(email, CreateJobOfferRequest(title = "Kotlin Developer", skillIds = skillIds))

    @Test
    @DisplayName("an offer created without skills does not query the skill table")
    fun `create offer without skills`() {
        // Verifies: REQ-JOB-002
        useCase.create("hr@acme.com", CreateJobOfferRequest(title = "Kotlin Developer"))

        assertTrue(savedOffers.single().skills.isEmpty())
        Mockito.verifyNoInteractions(skillRepository)
    }

    @Test
    @DisplayName("a company that does not own the offer gets 403 on update, status change, delete and instructions")
    fun `foreign company is refused`() {
        // Verifies: REQ-JOB-004
        val request = CreateJobOfferRequest(title = "Hijacked")

        assertFailsWith<ForbiddenException> { useCase.update("hr@other.com", 10L, request) }
        assertFailsWith<ForbiddenException> { useCase.changeStatus("hr@other.com", 10L, UpdateJobOfferStatusRequest("CLOSED")) }
        assertFailsWith<ForbiddenException> { useCase.delete("hr@other.com", 10L) }
        assertFailsWith<ForbiddenException> { useCase.getInterviewInstructions("hr@other.com", 10L) }

        assertTrue(savedOffers.isEmpty())
        Mockito.verify(offerRepository, Mockito.never()).deleteById(anyOf(10L))
    }

    @Test
    @DisplayName("the owner changes the status and the new value is saved")
    fun `owner changes status`() {
        // Verifies: REQ-JOB-005
        val offer = anOffer(10L, company, "ACTIVE")
        whenever(offerRepository.findById(10L)).thenReturn(Optional.of(offer))

        val result = useCase.changeStatus("hr@acme.com", 10L, UpdateJobOfferStatusRequest("CLOSED"))

        assertSame(response, result)
        assertEquals("CLOSED", savedOffers.single().status)
    }

    @Test
    @DisplayName("a made-up status is saved as it is (Finding HAL-011)")
    fun `status value is not validated`() {
        // Verifies: REQ-JOB-005
        // Characterization test. See docs/testing/hallazgos.md, HAL-011.
        val offer = anOffer(10L, company, "ACTIVE")
        whenever(offerRepository.findById(10L)).thenReturn(Optional.of(offer))

        useCase.changeStatus("hr@acme.com", 10L, UpdateJobOfferStatusRequest("NOT_A_STATUS"))

        assertEquals("NOT_A_STATUS", savedOffers.single().status)
    }

    @Test
    @DisplayName("the owner updates the fields of the offer")
    fun `owner updates offer`() {
        // Verifies: REQ-JOB-004
        val offer = anOffer(10L, company)
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.of(offer))

        useCase.update("hr@acme.com", 10L, CreateJobOfferRequest(title = "Senior Kotlin Developer", location = "Remote"))

        assertEquals("Senior Kotlin Developer", savedOffers.single().title)
        assertEquals("Remote", savedOffers.single().location)
    }

    @Test
    @DisplayName("updating with an empty skill list keeps the old skills, so they cannot be cleared (Finding HAL-021)")
    fun `update with empty skills keeps old skills`() {
        // Verifies: REQ-JOB-004
        // Characterization test. See docs/testing/hallazgos.md, HAL-021.
        val offer = anOffer(10L, company)
        offer.skills = mutableSetOf(SkillEntity(1L, "Kotlin"))
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.of(offer))

        useCase.update("hr@acme.com", 10L, CreateJobOfferRequest(title = "Kotlin Developer", skillIds = emptyList()))

        assertEquals(setOf("Kotlin"), savedOffers.single().skills.map { it.name }.toSet())
    }

    @Test
    @DisplayName("the owner reads the interview instructions of the offer")
    fun `owner reads interview instructions`() {
        // Verifies: REQ-JOB-004
        val offer = anOffer(10L, company)
        offer.interviewInstructions = "Ask about Kotlin coroutines"
        offer.requiresInterview = true
        whenever(offerRepository.findById(10L)).thenReturn(Optional.of(offer))

        val result = useCase.getInterviewInstructions("hr@acme.com", 10L)

        assertEquals("Ask about Kotlin coroutines", result.interviewInstructions)
        assertTrue(result.requiresInterview)
    }

    @Test
    @DisplayName("the owner deletes the offer")
    fun `owner deletes offer`() {
        // Verifies: REQ-JOB-004
        useCase.delete("hr@acme.com", 10L)

        Mockito.verify(offerRepository).deleteById(10L)
    }
}
