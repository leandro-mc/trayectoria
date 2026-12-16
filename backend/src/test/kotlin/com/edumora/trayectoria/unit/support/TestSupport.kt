package com.edumora.trayectoria.unit.support

import com.edumora.trayectoria.application.port.output.AiGenerationPort
import com.edumora.trayectoria.infrastructure.persistence.entity.CandidateProfileEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.CompanyProfileEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.JobOfferEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.RoleEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.UserEntity
import org.mockito.ArgumentMatchers
import org.mockito.Mockito
import org.mockito.stubbing.OngoingStubbing

// Small helpers so the unit tests can use Mockito from Kotlin without adding mockito-kotlin.
// Mockito's own any()/eq() return null, which Kotlin rejects for non-null parameters, so these
// register the matcher and hand back a real placeholder value instead.

inline fun <reified T : Any> mockOf(): T = Mockito.mock(T::class.java)

fun <T> whenever(call: T): OngoingStubbing<T> = Mockito.`when`(call)

/** Matches any argument. [placeholder] only satisfies the type system; it is never compared. */
fun <T> anyOf(placeholder: T): T {
    ArgumentMatchers.any<T>()
    return placeholder
}

/** Matches an argument equal to [value] (use it when another argument in the same call uses [anyOf]). */
fun <T> eqTo(value: T): T {
    ArgumentMatchers.eq(value)
    return value
}

// ── Entity builders ──────────────────────────────────────────────────────────

fun aUser(
    id: Long = 1L,
    email: String = "user@test.com",
    role: String = "ROLE_CANDIDATE",
    enabled: Boolean = true
): UserEntity = UserEntity(
    id = id,
    email = email,
    password = "hashed-password",
    enabled = enabled,
    roles = mutableSetOf(RoleEntity(id = 1L, name = role))
)

fun aCandidate(userId: Long = 1L, user: UserEntity? = null): CandidateProfileEntity =
    CandidateProfileEntity(userId = userId, user = user, firstName = "Ana", lastName = "Mora")

fun aCompany(userId: Long = 5L, user: UserEntity? = null): CompanyProfileEntity =
    CompanyProfileEntity(userId = userId, user = user, companyName = "Acme")

fun anOffer(
    id: Long = 10L,
    company: CompanyProfileEntity? = aCompany(),
    status: String = "ACTIVE",
    title: String = "Kotlin Developer"
): JobOfferEntity = JobOfferEntity(id = id, company = company, status = status, title = title)

/**
 * Test double for the AI output port. It records every call and returns canned answers,
 * so no test ever reaches OpenAI or Gemini.
 */
class FakeAiGenerationPort(
    private val textAnswers: MutableList<String> = mutableListOf(),
    var defaultText: String = "fake text answer",
    var jsonAnswer: String = "{}",
    var failure: RuntimeException? = null
) : AiGenerationPort {

    data class Call(val systemPrompt: String, val userPrompt: String)

    /** Queues answers that [generate] returns in order before falling back to [defaultText]. */
    fun textAnswersOf(vararg answers: String) {
        textAnswers.addAll(answers)
    }

    val textCalls = mutableListOf<Call>()
    val jsonCalls = mutableListOf<Call>()

    override fun generate(systemPrompt: String, userPrompt: String): String {
        textCalls.add(Call(systemPrompt, userPrompt))
        failure?.let { throw it }
        return if (textAnswers.isNotEmpty()) textAnswers.removeAt(0) else defaultText
    }

    override fun generateJson(systemPrompt: String, userPrompt: String): String {
        jsonCalls.add(Call(systemPrompt, userPrompt))
        failure?.let { throw it }
        return jsonAnswer
    }
}
