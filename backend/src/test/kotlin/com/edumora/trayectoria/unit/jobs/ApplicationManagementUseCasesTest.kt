package com.edumora.trayectoria.unit.jobs

import com.edumora.trayectoria.application.usecase.jobapplication.DeleteApplicationUseCase
import com.edumora.trayectoria.application.usecase.jobapplication.GetJobApplicationsUseCase
import com.edumora.trayectoria.application.usecase.jobapplication.UpdateApplicationStatusUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.JobApplicationEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.JobApplicationRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.shared.exception.UnprocessableEntityException
import com.edumora.trayectoria.unit.support.aCompany
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anOffer
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.application.UpdateApplicationStatusRequest
import com.edumora.trayectoria.web.dto.response.JobApplicationResponse
import com.edumora.trayectoria.web.mapper.JobApplicationMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@DisplayName("Application management use cases (unit)")
class ApplicationManagementUseCasesTest {

    private val userRepository = mockOf<UserRepository>()
    private val offerRepository = mockOf<JobOfferRepository>()
    private val applicationRepository = mockOf<JobApplicationRepository>()
    private val mapper = mockOf<JobApplicationMapper>()
    private val response = mockOf<JobApplicationResponse>()

    private val updateStatus = UpdateApplicationStatusUseCase(userRepository, applicationRepository, mapper)
    private val delete = DeleteApplicationUseCase(userRepository, applicationRepository)
    private val listForOffer = GetJobApplicationsUseCase(userRepository, offerRepository, applicationRepository, mapper)

    @BeforeEach
    fun setUp() {
        // Company 5 owns the offers, company 6 is another company, candidate 1 is the applicant.
        whenever(userRepository.findByEmail("hr@acme.com")).thenReturn(Optional.of(aUser(5L, "hr@acme.com", "ROLE_COMPANY")))
        whenever(userRepository.findByEmail("hr@other.com")).thenReturn(Optional.of(aUser(6L, "hr@other.com", "ROLE_COMPANY")))
        whenever(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(aUser(1L, "ana@test.com")))
        whenever(applicationRepository.save(anyOf(JobApplicationEntity()))).thenAnswer { it.getArgument<JobApplicationEntity>(0) }
        whenever(mapper.toResponse(anyOf(JobApplicationEntity()))).thenReturn(response)
    }

    private fun application(status: String = "PENDING"): JobApplicationEntity {
        val entity = JobApplicationEntity(id = 7L, jobOffer = anOffer(10L, aCompany(5L)), status = status)
        whenever(applicationRepository.findById(7L)).thenReturn(Optional.of(entity))
        return entity
    }

    // ── UpdateApplicationStatusUseCase ───────────────────────────────────────

    @Test
    @DisplayName("the company that owns the offer changes the application status")
    fun `owner changes status`() {
        // Verifies: REQ-APP-005
        val entity = application("PENDING")

        val result = updateStatus.execute("hr@acme.com", 7L, UpdateApplicationStatusRequest("IN_REVIEW"))

        assertSame(response, result)
        assertEquals("IN_REVIEW", entity.status)
        Mockito.verify(applicationRepository).save(entity)
    }

    @Test
    @DisplayName("another company gets 403 and the status does not change")
    fun `other company cannot change status`() {
        // Verifies: REQ-APP-005
        val entity = application("PENDING")

        assertFailsWith<ForbiddenException> {
            updateStatus.execute("hr@other.com", 7L, UpdateApplicationStatusRequest("ACCEPTED"))
        }

        assertEquals("PENDING", entity.status)
        Mockito.verify(applicationRepository, Mockito.never()).save(anyOf(JobApplicationEntity()))
    }

    @Test
    @DisplayName("an unknown application is a 404")
    fun `status of missing application`() {
        // Verifies: REQ-APP-005
        whenever(applicationRepository.findById(7L)).thenReturn(Optional.empty())

        assertFailsWith<NotFoundException> {
            updateStatus.execute("hr@acme.com", 7L, UpdateApplicationStatusRequest("VIEWED"))
        }
    }

    @Test
    @DisplayName("any status can follow any other, even REJECTED to ACCEPTED (Finding HAL-010)")
    fun `status transitions are not restricted`() {
        // Verifies: REQ-APP-005
        // Characterization test. See docs/testing/hallazgos.md, HAL-010.
        val entity = application("REJECTED")

        updateStatus.execute("hr@acme.com", 7L, UpdateApplicationStatusRequest("ACCEPTED"))

        assertEquals("ACCEPTED", entity.status)
    }

    // ── DeleteApplicationUseCase ─────────────────────────────────────────────

    @Test
    @DisplayName("a candidate withdraws a pending application of their own")
    fun `withdraw own application`() {
        // Verifies: REQ-APP-006
        application("PENDING")
        whenever(applicationRepository.existsByIdAndCandidateUserId(7L, 1L)).thenReturn(true)

        delete.execute("ana@test.com", 7L)

        Mockito.verify(applicationRepository).deleteById(7L)
    }

    @Test
    @DisplayName("someone else's application cannot be withdrawn (403)")
    fun `withdraw foreign application`() {
        // Verifies: REQ-APP-006
        application("PENDING")
        whenever(applicationRepository.existsByIdAndCandidateUserId(7L, 1L)).thenReturn(false)

        assertFailsWith<ForbiddenException> { delete.execute("ana@test.com", 7L) }

        Mockito.verify(applicationRepository, Mockito.never()).deleteById(anyOf(7L))
    }

    @Test
    @DisplayName("an ACCEPTED or REJECTED application cannot be withdrawn (422)")
    fun `withdraw decided application`() {
        // Verifies: REQ-APP-006
        whenever(applicationRepository.existsByIdAndCandidateUserId(7L, 1L)).thenReturn(true)

        listOf("ACCEPTED", "REJECTED").forEach { status ->
            application(status)

            assertFailsWith<UnprocessableEntityException> { delete.execute("ana@test.com", 7L) }
        }

        Mockito.verify(applicationRepository, Mockito.never()).deleteById(anyOf(7L))
    }

    // ── GetJobApplicationsUseCase ────────────────────────────────────────────

    @Test
    @DisplayName("a company that does not own the offer cannot list its applications")
    fun `list applications of a foreign offer`() {
        // Verifies: REQ-APP-007
        whenever(offerRepository.existsByIdAndCompanyUserId(10L, 6L)).thenReturn(false)

        assertFailsWith<ForbiddenException> { listForOffer.execute("hr@other.com", 10L, Pageable.unpaged()) }

        Mockito.verifyNoInteractions(applicationRepository)
    }

    @Test
    @DisplayName("the owner lists the applications of the offer")
    fun `list applications of own offer`() {
        // Verifies: REQ-APP-007
        val entity = JobApplicationEntity(id = 7L, jobOffer = anOffer(10L, aCompany(5L)))
        whenever(offerRepository.existsByIdAndCompanyUserId(10L, 5L)).thenReturn(true)
        whenever(applicationRepository.findByJobOfferIdOrderByAppliedAtDesc(10L, Pageable.unpaged()))
            .thenReturn(PageImpl(listOf(entity)))

        val page = listForOffer.execute("hr@acme.com", 10L, Pageable.unpaged())

        assertEquals(1L, page.totalElements)
        assertSame(response, page.content.single())
    }
}
