package com.edumora.trayectoria.unit.auth

import com.edumora.trayectoria.web.dto.request.ai.SendMessageRequest
import com.edumora.trayectoria.web.dto.request.application.UpdateApplicationStatusRequest
import com.edumora.trayectoria.web.dto.request.auth.RegisterCandidateRequest
import com.edumora.trayectoria.web.dto.request.auth.RegisterCompanyRequest
import com.edumora.trayectoria.web.dto.request.joboffer.CreateJobOfferRequest
import com.edumora.trayectoria.web.dto.request.joboffer.UpdateJobOfferStatusRequest
import jakarta.validation.Validation
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the Bean Validation annotations of the request DTOs with the real validator.
 * No Spring context is started.
 */
@DisplayName("Request DTO validation (unit)")
class RequestValidationTest {

    private val validator = Validation.buildDefaultValidatorFactory().validator

    private fun violatedFields(target: Any): Set<String> =
        validator.validate(target).map { it.propertyPath.toString() }.toSet()

    @Test
    @DisplayName("a correct candidate registration has no violations")
    fun `candidate registration valid`() {
        // Verifies: REQ-AUTH-005
        assertTrue(violatedFields(RegisterCandidateRequest("ana@test.com", "password123", "Ana", "Mora")).isEmpty())
    }

    @Test
    @DisplayName("candidate registration rejects a bad email, a short password and blank names")
    fun `candidate registration invalid`() {
        // Verifies: REQ-AUTH-005
        val fields = violatedFields(RegisterCandidateRequest("not-an-email", "short", " ", ""))

        assertEquals(setOf("email", "password", "firstName", "lastName"), fields)
    }

    @Test
    @DisplayName("candidate registration rejects an empty email")
    fun `candidate registration empty email`() {
        // Verifies: REQ-AUTH-005
        assertTrue("email" in violatedFields(RegisterCandidateRequest("", "password123", "Ana", "Mora")))
    }

    @Test
    @DisplayName("a password of exactly 8 characters is accepted and 7 is not")
    fun `password length boundary`() {
        // Verifies: REQ-AUTH-005
        assertTrue(violatedFields(RegisterCandidateRequest("ana@test.com", "12345678", "Ana", "Mora")).isEmpty())
        assertEquals(setOf("password"), violatedFields(RegisterCandidateRequest("ana@test.com", "1234567", "Ana", "Mora")))
    }

    @Test
    @DisplayName("company registration rejects a bad email, a short password and a blank company name")
    fun `company registration invalid`() {
        // Verifies: REQ-AUTH-005
        val fields = violatedFields(RegisterCompanyRequest("bad", "short", " "))

        assertEquals(setOf("email", "password", "companyName"), fields)
    }

    @Test
    @DisplayName("a job offer without a title is rejected")
    fun `job offer title required`() {
        // Verifies: REQ-JOB-003
        assertEquals(setOf("title"), violatedFields(CreateJobOfferRequest(title = " ")))
        assertTrue(violatedFields(CreateJobOfferRequest(title = "Kotlin Developer")).isEmpty())
    }

    @Test
    @DisplayName("an application status outside the allowed set is rejected")
    fun `application status values`() {
        // Verifies: REQ-APP-005
        listOf("VIEWED", "IN_REVIEW", "ACCEPTED", "REJECTED").forEach {
            assertTrue(violatedFields(UpdateApplicationStatusRequest(it)).isEmpty(), "$it should be accepted")
        }
        assertEquals(setOf("status"), violatedFields(UpdateApplicationStatusRequest("PENDING")))
        assertEquals(setOf("status"), violatedFields(UpdateApplicationStatusRequest("anything")))
        assertEquals(setOf("status"), violatedFields(UpdateApplicationStatusRequest("")))
    }

    @Test
    @DisplayName("an interview message must not be blank or longer than 2000 characters")
    fun `interview message limits`() {
        // Verifies: REQ-INT-003
        assertTrue(violatedFields(SendMessageRequest("a".repeat(2000))).isEmpty())
        assertEquals(setOf("content"), violatedFields(SendMessageRequest("a".repeat(2001))))
        assertEquals(setOf("content"), violatedFields(SendMessageRequest("   ")))
    }

    @Test
    @DisplayName("the job offer status only has to be non-blank, so any text is accepted (Finding HAL-011)")
    fun `job offer status is not restricted`() {
        // Verifies: REQ-JOB-005
        // Characterization test. See docs/testing/hallazgos.md, HAL-011.
        assertTrue(violatedFields(UpdateJobOfferStatusRequest("NOT_A_STATUS")).isEmpty())
        assertEquals(setOf("status"), violatedFields(UpdateJobOfferStatusRequest(" ")))
    }
}
