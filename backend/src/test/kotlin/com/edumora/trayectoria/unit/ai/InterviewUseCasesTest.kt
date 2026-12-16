package com.edumora.trayectoria.unit.ai

import com.edumora.trayectoria.application.usecase.ai.CompleteInterviewUseCase
import com.edumora.trayectoria.application.usecase.ai.GetInterviewsUseCase
import com.edumora.trayectoria.application.usecase.ai.SendInterviewMessageUseCase
import com.edumora.trayectoria.application.usecase.ai.StartInterviewUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.InterviewMessageEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.SimulatedInterviewEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.InterviewMessageRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.SimulatedInterviewRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.InternalException
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.shared.exception.UnprocessableEntityException
import com.edumora.trayectoria.unit.support.FakeAiGenerationPort
import com.edumora.trayectoria.unit.support.aCandidate
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anOffer
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.request.ai.SendMessageRequest
import com.edumora.trayectoria.web.dto.request.ai.StartInterviewRequest
import com.edumora.trayectoria.web.mapper.InterviewMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mapstruct.factory.Mappers
import org.mockito.Mockito
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Unit tests for the simulated-interview use cases. The AI provider is replaced by a fake and the
 * database by Mockito doubles; the MapStruct mapper is the real one.
 */
@DisplayName("Interview use cases (unit, AI provider replaced by a fake)")
class InterviewUseCasesTest {

    private val userRepository = mockOf<UserRepository>()
    private val candidateRepository = mockOf<CandidateProfileRepository>()
    private val offerRepository = mockOf<JobOfferRepository>()
    private val interviewRepository = mockOf<SimulatedInterviewRepository>()
    private val messageRepository = mockOf<InterviewMessageRepository>()
    private val mapper: InterviewMapper = Mappers.getMapper(InterviewMapper::class.java)
    private val ai = FakeAiGenerationPort()
    private val objectMapper = jacksonObjectMapper()

    private val start = StartInterviewUseCase(
        userRepository, candidateRepository, offerRepository, interviewRepository, messageRepository, ai, mapper
    )
    private val send = SendInterviewMessageUseCase(userRepository, interviewRepository, messageRepository, ai, mapper)
    private val complete = CompleteInterviewUseCase(userRepository, interviewRepository, ai, objectMapper, mapper)
    private val read = GetInterviewsUseCase(userRepository, interviewRepository, mapper)

    private val savedMessages = mutableListOf<InterviewMessageEntity>()
    private val savedInterviews = mutableListOf<SimulatedInterviewEntity>()
    private var created: SimulatedInterviewEntity? = null
    private val validFeedback =
        """{"overallScore":8,"summary":"Good","strengths":["Clear"],"areasForImprovement":["Examples"],"recommendation":"YES","details":"d"}"""

    @BeforeEach
    fun setUp() {
        // Candidate 1 (Ana) owns the interviews; candidate 2 (Bruno) is another user.
        whenever(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(aUser(1L, "ana@test.com")))
        whenever(userRepository.findByEmail("bruno@test.com")).thenReturn(Optional.of(aUser(2L, "bruno@test.com")))
        whenever(messageRepository.save(anyOf(InterviewMessageEntity()))).thenAnswer {
            val message = it.getArgument<InterviewMessageEntity>(0)
            savedMessages.add(message)
            // What the database would hold afterwards: a saved message belongs to the created interview.
            created?.messages?.add(message)
            message
        }
        whenever(interviewRepository.save(anyOf(SimulatedInterviewEntity()))).thenAnswer {
            val interview = it.getArgument<SimulatedInterviewEntity>(0)
            savedInterviews.add(interview)
            created ?: interview
        }
    }

    private fun message(id: Long, role: String, content: String) =
        InterviewMessageEntity(id = id, role = role, content = content)

    /** An interview of candidate 1 with a SYSTEM summary, a greeting and [userTurns] answered questions. */
    private fun interview(status: String = "IN_PROGRESS", userTurns: Int = 0): SimulatedInterviewEntity {
        val entity = SimulatedInterviewEntity(id = 10L, candidate = aCandidate(1L), jobOffer = anOffer(10L), status = status)
        entity.messages.add(message(1L, "SYSTEM", "JOB SUMMARY"))
        entity.messages.add(message(2L, "ASSISTANT", "Hello, I am Alex"))
        repeat(userTurns) {
            entity.messages.add(message(10L + it * 2, "USER", "answer $it"))
            entity.messages.add(message(11L + it * 2, "ASSISTANT", "question $it"))
        }
        whenever(interviewRepository.findByIdWithMessages(10L, 1L)).thenReturn(Optional.of(entity))
        return entity
    }

    // ── StartInterviewUseCase ────────────────────────────────────────────────

    private fun prepareStart(): SimulatedInterviewEntity {
        val interview = SimulatedInterviewEntity(id = 10L, candidate = aCandidate(1L), jobOffer = anOffer(10L), status = "IN_PROGRESS")
        created = interview
        whenever(candidateRepository.findByUserId(1L)).thenReturn(Optional.of(aCandidate(1L)))
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.of(anOffer(10L, title = "Kotlin Developer")))
        whenever(interviewRepository.findByIdWithMessages(10L, 1L)).thenReturn(Optional.of(interview))
        return interview
    }

    @Test
    @DisplayName("starting an interview saves an IN_PROGRESS interview, the SYSTEM summary and the ASSISTANT greeting")
    fun `start interview`() {
        // Verifies: REQ-INT-001
        prepareStart()
        ai.textAnswersOf("JOB SUMMARY", "Hello, I am Alex")

        start.execute("ana@test.com", StartInterviewRequest(10L))

        assertEquals("IN_PROGRESS", savedInterviews.single().status)
        assertEquals(listOf("SYSTEM", "ASSISTANT"), savedMessages.map { it.role })
        assertEquals(listOf("JOB SUMMARY", "Hello, I am Alex"), savedMessages.map { it.content })
        assertEquals(2, ai.textCalls.size)
        assertTrue(ai.textCalls[0].userPrompt.contains("Kotlin Developer"))
        assertTrue(ai.textCalls[1].systemPrompt.contains("JOB SUMMARY"))
    }

    @Test
    @DisplayName("starting an interview for an unknown offer is a 404 and the AI is not called")
    fun `start interview for missing offer`() {
        // Verifies: REQ-INT-001
        whenever(candidateRepository.findByUserId(1L)).thenReturn(Optional.of(aCandidate(1L)))
        whenever(offerRepository.findByIdWithSkills(10L)).thenReturn(Optional.empty())

        assertFailsWith<NotFoundException> { start.execute("ana@test.com", StartInterviewRequest(10L)) }

        assertTrue(ai.textCalls.isEmpty())
        assertTrue(savedInterviews.isEmpty())
    }

    @Test
    @DisplayName("the response of starting an interview includes the SYSTEM message with the job summary (Finding HAL-013)")
    fun `start interview exposes the system message`() {
        // Verifies: REQ-INT-002
        // Characterization test: StartInterviewUseCase uses the mapper overload that does not filter
        // SYSTEM messages. See docs/testing/hallazgos.md, HAL-013.
        prepareStart()
        ai.textAnswersOf("JOB SUMMARY with the confidential interview instructions", "Hello")

        val response = start.execute("ana@test.com", StartInterviewRequest(10L))

        assertTrue(response.messages.any { it.role == "SYSTEM" })
    }

    // ── GetInterviewsUseCase ─────────────────────────────────────────────────

    @Test
    @DisplayName("reading an interview hides the SYSTEM messages")
    fun `read interview hides system messages`() {
        // Verifies: REQ-INT-002
        interview(userTurns = 1)

        val response = read.getById("ana@test.com", 10L)

        assertFalse(response.messages.any { it.role == "SYSTEM" })
        assertEquals(listOf("ASSISTANT", "USER", "ASSISTANT"), response.messages.map { it.role })
    }

    @Test
    @DisplayName("another candidate does not find the interview (404)")
    fun `read foreign interview`() {
        // Verifies: REQ-INT-006
        interview()

        assertFailsWith<NotFoundException> { read.getById("bruno@test.com", 10L) }
    }

    // ── SendInterviewMessageUseCase ──────────────────────────────────────────

    @Test
    @DisplayName("a message is saved, the AI answers with the job summary as context and the answer is saved")
    fun `send message`() {
        // Verifies: REQ-INT-003
        interview(userTurns = 1)
        ai.defaultText = "Tell me about a project."

        val response = send.execute("ana@test.com", 10L, SendMessageRequest("I like Kotlin"))

        assertEquals(listOf("USER", "ASSISTANT"), savedMessages.map { it.role })
        assertEquals("I like Kotlin", savedMessages[0].content)
        assertEquals("ASSISTANT", response.role)
        assertEquals("Tell me about a project.", response.content)
        val call = ai.textCalls.single()
        assertTrue(call.systemPrompt.contains("JOB SUMMARY"))
        assertTrue(call.userPrompt.contains("I like Kotlin"))
        assertFalse(call.userPrompt.contains("JOB SUMMARY"), "the SYSTEM message is context, not conversation")
    }

    @Test
    @DisplayName("a completed interview refuses new messages with 422 and the AI is not called")
    fun `send message to completed interview`() {
        // Verifies: REQ-INT-003
        interview(status = "COMPLETED")

        assertFailsWith<UnprocessableEntityException> { send.execute("ana@test.com", 10L, SendMessageRequest("Hello?")) }

        assertTrue(ai.textCalls.isEmpty())
        assertTrue(savedMessages.isEmpty())
    }

    @Test
    @DisplayName("another candidate cannot send messages to the interview (404) and the AI is not called")
    fun `send message to foreign interview`() {
        // Verifies: REQ-INT-006
        interview()

        assertFailsWith<NotFoundException> { send.execute("bruno@test.com", 10L, SendMessageRequest("Hi")) }

        assertTrue(ai.textCalls.isEmpty())
        assertTrue(savedMessages.isEmpty())
    }

    @Test
    @DisplayName("the eighth candidate message asks the AI to wrap up; the seventh does not")
    fun `closing hint on the eighth message`() {
        // Verifies: REQ-INT-004
        interview(userTurns = 6)
        send.execute("ana@test.com", 10L, SendMessageRequest("seventh"))
        assertFalse(ai.textCalls.last().userPrompt.contains("This should be your last question"))

        interview(userTurns = 7)
        send.execute("ana@test.com", 10L, SendMessageRequest("eighth"))
        assertTrue(ai.textCalls.last().userPrompt.contains("This should be your last question"))
    }

    @Test
    @DisplayName("a ninth candidate message is still accepted: the limit of eight is only a hint to the AI (Finding HAL-023)")
    fun `message limit is not enforced`() {
        // Verifies: REQ-INT-004
        // Characterization test. See docs/testing/hallazgos.md, HAL-023.
        interview(userTurns = 9)

        val response = send.execute("ana@test.com", 10L, SendMessageRequest("one more"))

        assertEquals("ASSISTANT", response.role)
        assertTrue(ai.textCalls.single().userPrompt.contains("This should be your last question"))
    }

    @Test
    @DisplayName("an empty answer from the AI is saved as the assistant's message (Finding HAL-015)")
    fun `blank ai answer is stored`() {
        // Verifies: REQ-INT-003
        // Characterization test: the answer is not checked. See docs/testing/hallazgos.md, HAL-015.
        interview()
        ai.defaultText = ""

        val response = send.execute("ana@test.com", 10L, SendMessageRequest("Hello"))

        assertEquals("", response.content)
        assertEquals("", savedMessages.last().content)
    }

    // ── CompleteInterviewUseCase ─────────────────────────────────────────────

    @Test
    @DisplayName("completing an interview saves it as COMPLETED with feedback and without SYSTEM messages")
    fun `complete interview`() {
        // Verifies: REQ-INT-005, REQ-INT-002
        val entity = interview(userTurns = 2)
        ai.jsonAnswer = validFeedback

        val response = complete.execute("ana@test.com", 10L)

        assertEquals("COMPLETED", entity.status)
        assertNotNull(entity.completedAt)
        Mockito.verify(interviewRepository).save(entity)
        assertEquals(8, response.feedback.overallScore)
        assertEquals("YES", response.feedback.recommendation)
        assertFalse(response.interview.messages.any { it.role == "SYSTEM" })
        assertTrue(ai.jsonCalls.single().userPrompt.contains("[USER]: answer 0"))
    }

    @Test
    @DisplayName("feedback that is not valid JSON gives an InternalException and the interview stays open")
    fun `complete with invalid feedback`() {
        // Verifies: REQ-INT-005
        val entity = interview(userTurns = 1)
        ai.jsonAnswer = "Great interview, 8 out of 10."

        val error = assertFailsWith<InternalException> { complete.execute("ana@test.com", 10L) }

        assertTrue(error.message!!.startsWith("Could not parse interview feedback"))
        assertEquals("IN_PROGRESS", entity.status)
        assertNull(entity.completedAt)
        assertTrue(savedInterviews.isEmpty())
    }

    @Test
    @DisplayName("when the AI provider fails the interview stays open")
    fun `complete with provider failure`() {
        // Verifies: REQ-INT-005
        val entity = interview(userTurns = 1)
        ai.failure = InternalException("AI service unavailable. Please try again later.")

        assertFailsWith<InternalException> { complete.execute("ana@test.com", 10L) }

        assertEquals("IN_PROGRESS", entity.status)
        assertTrue(savedInterviews.isEmpty())
    }

    @Test
    @DisplayName("another candidate cannot complete the interview (404) and the AI is not called")
    fun `complete foreign interview`() {
        // Verifies: REQ-INT-006
        interview()

        assertFailsWith<NotFoundException> { complete.execute("bruno@test.com", 10L) }

        assertTrue(ai.jsonCalls.isEmpty())
    }

    @Test
    @DisplayName("an interview that is already completed can be completed again, calling the AI once more (Finding HAL-012)")
    fun `complete twice`() {
        // Verifies: REQ-INT-005
        // Characterization test: there is no status check. See docs/testing/hallazgos.md, HAL-012.
        interview(status = "COMPLETED")
        ai.jsonAnswer = validFeedback

        val response = complete.execute("ana@test.com", 10L)

        assertEquals(8, response.feedback.overallScore)
        assertEquals(1, ai.jsonCalls.size)
    }
}
