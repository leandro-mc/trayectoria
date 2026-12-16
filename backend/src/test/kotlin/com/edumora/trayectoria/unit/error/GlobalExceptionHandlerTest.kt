package com.edumora.trayectoria.unit.error

import com.edumora.trayectoria.shared.exception.BadRequestException
import com.edumora.trayectoria.shared.exception.ConflictException
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.shared.exception.GlobalExceptionHandler
import com.edumora.trayectoria.shared.exception.InternalException
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.shared.exception.UnauthorizedException
import com.edumora.trayectoria.shared.exception.UnprocessableEntityException
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.DisabledException
import org.springframework.security.authentication.LockedException
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@DisplayName("GlobalExceptionHandler (unit)")
class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    @DisplayName("each domain exception becomes its HTTP status with the ErrorResponse body")
    fun `domain exceptions map to statuses`() {
        // Verifies: REQ-ERR-001
        val cases = listOf(
            handler.handleBadRequest(BadRequestException("bad")) to 400,
            handler.handleUnauthorized(UnauthorizedException("no")) to 401,
            handler.handleForbidden(ForbiddenException("denied")) to 403,
            handler.handleNotFound(NotFoundException("missing")) to 404,
            handler.handleConflict(ConflictException("dup")) to 409,
            handler.handleUnprocessable(UnprocessableEntityException("closed")) to 422
        )

        cases.forEach { (response, expectedStatus) ->
            assertEquals(expectedStatus, response.statusCode.value())
            val body = assertNotNull(response.body)
            assertEquals(expectedStatus, body.status)
            assertTrue(body.message.isNotBlank())
            assertTrue(body.error.isNotBlank())
        }
    }

    @Test
    @DisplayName("the message of the domain exception is the message of the response")
    fun `domain message is kept`() {
        // Verifies: REQ-ERR-001
        assertEquals("missing", handler.handleNotFound(NotFoundException("missing")).body?.message)
    }

    @Test
    @DisplayName("authentication errors give 401 with fixed messages")
    fun `authentication errors`() {
        // Verifies: REQ-ERR-001, REQ-AUTH-007, REQ-AUTH-012
        assertEquals("Invalid credentials", handler.handleBadCredentials(BadCredentialsException("db said no")).body?.message)
        assertEquals("Account is disabled", handler.handleDisabled(DisabledException("x")).body?.message)
        assertEquals("Account is locked", handler.handleLocked(LockedException("x")).body?.message)
        assertEquals(401, handler.handleBadCredentials(BadCredentialsException("x")).statusCode.value())
        assertEquals(401, handler.handleDisabled(DisabledException("x")).statusCode.value())
        assertEquals(401, handler.handleLocked(LockedException("x")).statusCode.value())
    }

    @Test
    @DisplayName("an unexpected exception gives 500 with a generic message that hides its own text")
    fun `unexpected exception is hidden`() {
        // Verifies: REQ-ERR-002
        val response = handler.handleGeneral(IllegalStateException("password=hunter2 at jdbc:postgresql://db"))

        assertEquals(500, response.statusCode.value())
        assertEquals("An unexpected error occurred", response.body?.message)
        assertFalse(response.body.toString().contains("hunter2"))
        assertNull(response.body?.details)
    }

    @Test
    @DisplayName("an InternalException also reaches the client only as the generic 500")
    fun `internal exception is hidden`() {
        // Verifies: REQ-ERR-001, REQ-ERR-002
        // There is no dedicated handler for InternalException; it goes through the catch-all.
        val response = handler.handleGeneral(InternalException("Gemini blocked the prompt: SAFETY"))

        assertEquals(500, response.statusCode.value())
        assertEquals("An unexpected error occurred", response.body?.message)
    }

    @Test
    @DisplayName("a validation failure gives 400 with one 'field: message' line per error")
    fun `validation errors`() {
        // Verifies: REQ-ERR-003
        val bindingResult = BeanPropertyBindingResult(Any(), "request").apply {
            addError(FieldError("request", "email", "Invalid email format"))
            addError(FieldError("request", "password", "Password must be at least 8 characters"))
        }
        val exception = mockOf<MethodArgumentNotValidException>()
        whenever(exception.bindingResult).thenReturn(bindingResult)

        val response = handler.handleValidation(exception)

        assertEquals(400, response.statusCode.value())
        assertEquals("Validation failed", response.body?.message)
        assertEquals(
            listOf("email: Invalid email format", "password: Password must be at least 8 characters"),
            response.body?.details
        )
    }
}
