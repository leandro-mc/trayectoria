package com.edumora.trayectoria.unit.profiles

import com.edumora.trayectoria.application.usecase.candidate.EducationUseCase
import com.edumora.trayectoria.application.usecase.candidate.WorkExperienceUseCase
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.EducationRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.WorkExperienceRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.unit.support.aUser
import com.edumora.trayectoria.unit.support.anyOf
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import com.edumora.trayectoria.web.mapper.CandidateProfileMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import java.util.Optional
import kotlin.test.assertFailsWith

@DisplayName("Education and work experience, ownership of entries (unit)")
class ProfileEntriesOwnershipTest {

    private val userRepository = mockOf<UserRepository>()
    private val educationRepository = mockOf<EducationRepository>()
    private val experienceRepository = mockOf<WorkExperienceRepository>()

    private val education = EducationUseCase(
        userRepository, mockOf<CandidateProfileRepository>(), educationRepository, mockOf<CandidateProfileMapper>()
    )
    private val experience = WorkExperienceUseCase(
        userRepository, mockOf<CandidateProfileRepository>(), experienceRepository, mockOf<CandidateProfileMapper>()
    )

    @BeforeEach
    fun setUp() {
        whenever(userRepository.findByEmail("ana@test.com")).thenReturn(Optional.of(aUser(1L, "ana@test.com")))
    }

    @Test
    @DisplayName("an education entry that belongs to someone else cannot be deleted (403)")
    fun `delete foreign education`() {
        // Verifies: REQ-PROF-002
        whenever(educationRepository.existsByIdAndCandidateUserId(5L, 1L)).thenReturn(false)

        assertFailsWith<ForbiddenException> { education.delete("ana@test.com", 5L) }

        Mockito.verify(educationRepository, Mockito.never()).deleteById(anyOf(5L))
    }

    @Test
    @DisplayName("the owner deletes their education entry")
    fun `delete own education`() {
        // Verifies: REQ-PROF-002
        whenever(educationRepository.existsByIdAndCandidateUserId(5L, 1L)).thenReturn(true)

        education.delete("ana@test.com", 5L)

        Mockito.verify(educationRepository).deleteById(5L)
    }

    @Test
    @DisplayName("a work experience entry that belongs to someone else cannot be deleted (403)")
    fun `delete foreign experience`() {
        // Verifies: REQ-PROF-002
        whenever(experienceRepository.existsByIdAndCandidateUserId(8L, 1L)).thenReturn(false)

        assertFailsWith<ForbiddenException> { experience.delete("ana@test.com", 8L) }

        Mockito.verify(experienceRepository, Mockito.never()).deleteById(anyOf(8L))
    }

    @Test
    @DisplayName("the owner deletes their work experience entry")
    fun `delete own experience`() {
        // Verifies: REQ-PROF-002
        whenever(experienceRepository.existsByIdAndCandidateUserId(8L, 1L)).thenReturn(true)

        experience.delete("ana@test.com", 8L)

        Mockito.verify(experienceRepository).deleteById(8L)
    }
}
