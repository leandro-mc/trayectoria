package com.edumora.trayectoria.unit.ai

import com.edumora.trayectoria.application.usecase.ai.GetBaseCurriculumUseCase
import com.edumora.trayectoria.application.usecase.ai.GetCurriculaUseCase
import com.edumora.trayectoria.infrastructure.persistence.entity.CandidateLanguageEmbeddable
import com.edumora.trayectoria.infrastructure.persistence.entity.CandidateProfileEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.EducationEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.GeneratedCurriculumEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.SkillEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.WorkExperienceEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.GeneratedCurriculumRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.unit.support.aCandidate
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.dto.response.GeneratedCurriculumResponse
import com.edumora.trayectoria.web.mapper.CurriculumMapper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.time.LocalDate
import java.util.Locale
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

@DisplayName("Curriculum access and base curriculum (unit)")
class CurriculumAccessTest {

    private val userRepository = mockOf<UserRepository>()
    private val curriculumRepository = mockOf<GeneratedCurriculumRepository>()
    private val candidateRepository = mockOf<CandidateProfileRepository>()
    private val mapper = mockOf<CurriculumMapper>()
    private val response = mockOf<GeneratedCurriculumResponse>()

    private val curricula = GetCurriculaUseCase(userRepository, curriculumRepository, mapper)
    private lateinit var base: GetBaseCurriculumUseCase
    private lateinit var previousLocale: Locale

    @BeforeEach
    fun setUp() {
        // The base curriculum formats dates with the default locale, so the tests pin it.
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        base = GetBaseCurriculumUseCase(userRepository, candidateRepository)

        // Candidate 1 (Ana), candidate 2 (Bruno), company 9.
        whenever(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(aUser(1L, "ana@test.com")))
        whenever(userRepository.findByEmail("hr@acme.com")).thenReturn(Optional.of(aUser(9L, "hr@acme.com", "ROLE_COMPANY")))
        whenever(mapper.toResponse(anyOf(GeneratedCurriculumEntity()))).thenReturn(response)
    }

    @AfterEach
    fun restoreLocale() = Locale.setDefault(previousLocale)

    private fun brunosCurriculum(): GeneratedCurriculumEntity {
        val entity = GeneratedCurriculumEntity(id = 3L, candidate = aCandidate(2L, aUser(2L, "bruno@test.com")))
        whenever(curriculumRepository.findById(3L)).thenReturn(Optional.of(entity))
        return entity
    }

    // ── GetCurriculaUseCase ──────────────────────────────────────────────────

    @Test
    @DisplayName("a candidate cannot open another candidate's curriculum (403)")
    fun `candidate reads foreign curriculum`() {
        // Verifies: REQ-ROLE-006
        brunosCurriculum()

        assertFailsWith<ForbiddenException> { curricula.getById("ana@test.com", 3L) }
    }

    @Test
    @DisplayName("a candidate opens their own curriculum")
    fun `candidate reads own curriculum`() {
        // Verifies: REQ-ROLE-006
        val own = GeneratedCurriculumEntity(id = 4L, candidate = aCandidate(1L, aUser(1L, "ana@test.com")))
        whenever(curriculumRepository.findById(4L)).thenReturn(Optional.of(own))

        assertSame(response, curricula.getById("ana@test.com", 4L))
    }

    @Test
    @DisplayName("a candidate cannot ask for another candidate's latest curriculum (403) and nothing is queried")
    fun `candidate reads foreign latest curriculum`() {
        // Verifies: REQ-ROLE-006
        assertFailsWith<ForbiddenException> { curricula.getLatestByOfferAndCandidate("ana@test.com", 2L, 10L) }

        Mockito.verifyNoInteractions(curriculumRepository)
    }

    @Test
    @DisplayName("a candidate cannot delete another candidate's curriculum (403)")
    fun `candidate deletes foreign curriculum`() {
        // Verifies: REQ-ROLE-006
        brunosCurriculum()

        assertFailsWith<ForbiddenException> { curricula.delete("ana@test.com", 3L) }

        Mockito.verify(curriculumRepository, Mockito.never()).deleteById(anyOf(3L))
    }

    @Test
    @DisplayName("any company can open any curriculum by id, with no link to an application (Finding HAL-014)")
    fun `company reads any curriculum`() {
        // Verifies: REQ-ROLE-006
        // Characterization test: the ownership check only applies to candidates.
        // See docs/testing/hallazgos.md, HAL-014.
        brunosCurriculum()

        assertSame(response, curricula.getById("hr@acme.com", 3L))
    }

    // ── GetBaseCurriculumUseCase ─────────────────────────────────────────────

    private fun profileWithHistory(): CandidateProfileEntity {
        val profile = CandidateProfileEntity(userId = 2L, bio = "Backend developer")
        profile.skills.addAll(listOf(SkillEntity(1L, "Zeta"), SkillEntity(2L, "Alpha")))
        profile.workExperiences.add(
            WorkExperienceEntity(
                company = "ACME", position = "Developer", description = "APIs",
                startDate = LocalDate.of(2020, 1, 1), endDate = LocalDate.of(2021, 3, 1), isCurrent = false
            )
        )
        profile.workExperiences.add(
            WorkExperienceEntity(company = "Globex", position = "Lead", startDate = LocalDate.of(2022, 5, 1), isCurrent = true)
        )
        profile.educations.add(
            EducationEntity(institution = "UCR", degree = "BSc", fieldOfStudy = "Computer Science", startDate = LocalDate.of(2015, 2, 1), endDate = LocalDate.of(2019, 12, 1))
        )
        profile.languages.add(CandidateLanguageEmbeddable("English", "B2"))
        return profile
    }

    @Test
    @DisplayName("the base curriculum is built from the profile: sorted skills, formatted periods, not AI-generated")
    fun `base curriculum content`() {
        // Verifies: REQ-AI-006
        whenever(candidateRepository.findById(2L)).thenReturn(Optional.of(profileWithHistory()))

        val result = base.execute("hr@acme.com", 2L)

        assertFalse(result.isAiGenerated)
        assertEquals(0L, result.id)
        assertEquals("Backend developer", result.content.summary)
        assertEquals(listOf("Alpha", "Zeta"), result.content.skills)
        assertEquals("Jan 2020 – Mar 2021", result.content.experience[0].period)
        assertEquals("May 2022 – Present", result.content.experience[1].period)
        assertEquals("BSc en Computer Science", result.content.education.single().degree)
        assertEquals("English", result.content.languages.single().language)
        assertTrue(result.content.highlights.isEmpty())
    }

    @Test
    @DisplayName("the base curriculum is never saved")
    fun `base curriculum is not stored`() {
        // Verifies: REQ-AI-006
        whenever(candidateRepository.findById(2L)).thenReturn(Optional.of(profileWithHistory()))

        base.execute("hr@acme.com", 2L)

        Mockito.verifyNoInteractions(curriculumRepository)
        Mockito.verify(candidateRepository, Mockito.never()).save(anyOf(CandidateProfileEntity()))
    }

    @Test
    @DisplayName("a candidate cannot ask for another candidate's base curriculum (403)")
    fun `candidate reads foreign base curriculum`() {
        // Verifies: REQ-ROLE-006
        assertFailsWith<ForbiddenException> { base.execute("ana@test.com", 2L) }

        Mockito.verifyNoInteractions(candidateRepository)
    }

    @Test
    @DisplayName("a candidate gets their own base curriculum")
    fun `candidate reads own base curriculum`() {
        // Verifies: REQ-ROLE-006, REQ-AI-006
        whenever(candidateRepository.findById(1L)).thenReturn(Optional.of(CandidateProfileEntity(userId = 1L, bio = "Mine")))

        assertEquals("Mine", base.execute("ana@test.com", 1L).content.summary)
    }

    @Test
    @DisplayName("an unknown candidate is a 404")
    fun `base curriculum of unknown candidate`() {
        // Verifies: REQ-AI-006
        whenever(candidateRepository.findById(2L)).thenReturn(Optional.empty())

        assertFailsWith<NotFoundException> { base.execute("hr@acme.com", 2L) }
    }

    @Test
    @DisplayName("month names follow the server locale, so the text changes with it (Finding HAL-022)")
    fun `period format depends on the default locale`() {
        // Verifies: REQ-AI-006
        // Characterization test. See docs/testing/hallazgos.md, HAL-022.
        Locale.setDefault(Locale.forLanguageTag("es-CR"))
        val spanishBase = GetBaseCurriculumUseCase(userRepository, candidateRepository)
        whenever(candidateRepository.findById(2L)).thenReturn(Optional.of(profileWithHistory()))

        val period = spanishBase.execute("hr@acme.com", 2L).content.experience[0].period

        assertNotEquals("Jan 2020 – Mar 2021", period)
    }
}
