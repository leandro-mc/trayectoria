package com.edumora.trayectoria.unit.security

import com.edumora.trayectoria.web.controller.ApplicationController
import com.edumora.trayectoria.web.controller.AuthController
import com.edumora.trayectoria.web.controller.CandidateController
import com.edumora.trayectoria.web.controller.CompanyController
import com.edumora.trayectoria.web.controller.CurriculumController
import com.edumora.trayectoria.web.controller.InterviewController
import com.edumora.trayectoria.web.controller.JobOfferController
import com.edumora.trayectoria.web.controller.SavedOfferController
import com.edumora.trayectoria.web.controller.VoiceInterviewController
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import java.lang.reflect.Method
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The URL rules in SecurityConfig are the first layer; the @PreAuthorize annotations are the second.
 * This test reads them with reflection, so it needs neither Spring nor a database. It checks that the
 * second layer exists; the behaviour of both layers together is covered by SecurityIntegrationTest.
 */
@DisplayName("Controller @PreAuthorize annotations (unit)")
class ControllerAccessAnnotationsTest {

    private fun classRule(type: Class<*>): String? = type.getAnnotation(PreAuthorize::class.java)?.value

    private fun mappedMethods(type: Class<*>): List<Method> = type.declaredMethods.filter { method ->
        listOf(
            GetMapping::class.java, PostMapping::class.java, PutMapping::class.java,
            PatchMapping::class.java, DeleteMapping::class.java
        ).any { method.isAnnotationPresent(it) }
    }

    private fun methodRule(method: Method): String? = method.getAnnotation(PreAuthorize::class.java)?.value

    @Test
    @DisplayName("candidate-only and company-only controllers are protected at class level")
    fun `class level rules`() {
        // Verifies: REQ-ROLE-004
        assertEquals("hasRole('CANDIDATE')", classRule(CandidateController::class.java))
        assertEquals("hasRole('CANDIDATE')", classRule(SavedOfferController::class.java))
        assertEquals("hasRole('CANDIDATE')", classRule(InterviewController::class.java))
        assertEquals("hasRole('CANDIDATE')", classRule(VoiceInterviewController::class.java))
        assertEquals("hasRole('CANDIDATE')", classRule(CurriculumController::class.java))
        assertEquals("hasRole('COMPANY')", classRule(CompanyController::class.java))
    }

    @Test
    @DisplayName("every endpoint of ApplicationController has its own role rule")
    fun `application endpoints`() {
        // Verifies: REQ-ROLE-004
        val methods = mappedMethods(ApplicationController::class.java)

        assertTrue(methods.size >= 5, "expected the 5 application endpoints, found ${methods.size}")
        methods.forEach {
            assertNotNull(methodRule(it), "${it.name} has no @PreAuthorize")
        }
    }

    @Test
    @DisplayName("in JobOfferController only the two public reads are open; everything else needs the company role")
    fun `job offer endpoints`() {
        // Verifies: REQ-ROLE-004
        val methods = mappedMethods(JobOfferController::class.java)
        val open = methods.filter { methodRule(it) == null }

        assertEquals(2, open.size, "only GET /v1/job-offers and GET /v1/job-offers/{id} should be open")
        open.forEach {
            assertNotNull(it.getAnnotation(GetMapping::class.java), "${it.name} is open but is not a GET")
        }
        methods.filter { it !in open }.forEach {
            assertEquals("hasRole('COMPANY')", methodRule(it), "${it.name} must require the company role")
        }
    }

    @Test
    @DisplayName("the authentication endpoints carry no role rule because they are public")
    fun `auth controller is public`() {
        // Verifies: REQ-ROLE-003
        assertNull(classRule(AuthController::class.java))
        mappedMethods(AuthController::class.java).forEach { assertNull(methodRule(it)) }
        // PreAuthorize is looked up as a merged annotation too, in case it is meta-annotated.
        assertNull(AnnotatedElementUtils.findMergedAnnotation(AuthController::class.java, PreAuthorize::class.java))
    }
}
