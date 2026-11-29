package com.edumora.trayectoria.application.usecase

import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.CompanyProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobApplicationRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.JobOfferRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.shared.exception.ForbiddenException
import com.edumora.trayectoria.shared.util.orThrow
import com.edumora.trayectoria.web.dto.response.CandidatePublicProfileResponse
import com.edumora.trayectoria.web.dto.response.CompanyPublicProfileResponse
import com.edumora.trayectoria.web.mapper.CandidateProfileMapper
import com.edumora.trayectoria.web.mapper.JobOfferMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Profiles seen by someone other than their owner. */
@Service
class GetPublicProfileUseCase(
    private val userRepository: UserRepository,
    private val companyProfileRepository: CompanyProfileRepository,
    private val candidateProfileRepository: CandidateProfileRepository,
    private val jobOfferRepository: JobOfferRepository,
    private val jobApplicationRepository: JobApplicationRepository,
    private val jobOfferMapper: JobOfferMapper,
    private val candidateMapper: CandidateProfileMapper
) {
    @Transactional(readOnly = true)
    fun company(companyId: Long): CompanyPublicProfileResponse {
        val company = companyProfileRepository.findById(companyId)
            .orThrow("Company not found: $companyId")

        return CompanyPublicProfileResponse(
            userId       = company.userId,
            companyName  = company.companyName,
            industry     = company.industry,
            about        = company.about,
            website      = company.website,
            logoUrl      = company.logoUrl,
            location     = company.location,
            activeOffers = jobOfferRepository
                .findByCompanyUserIdAndStatusOrderByCreatedAtDesc(companyId, "ACTIVE")
                .map { jobOfferMapper.toSummaryResponse(it) }
        )
    }

    /**
     * A company may only open the profile of a candidate who applied to one of its offers.
     * The check comes first, so an unrelated company cannot even learn whether the id exists.
     */
    @Transactional(readOnly = true)
    fun candidate(companyEmail: String, candidateId: Long): CandidatePublicProfileResponse {
        val company = userRepository.findByEmail(companyEmail).orThrow("User not found")
        if (!jobApplicationRepository.existsByCandidateUserIdAndJobOfferCompanyUserId(candidateId, company.id)) {
            throw ForbiddenException("You can only view candidates who applied to your offers")
        }

        val profile = candidateProfileRepository.findByUserIdWithSkills(candidateId)
            .orThrow("Candidate profile not found: $candidateId")
        val full = candidateMapper.toResponse(profile)

        return CandidatePublicProfileResponse(
            userId          = full.userId,
            email           = full.email,
            firstName       = full.firstName,
            lastName        = full.lastName,
            location        = full.location,
            bio             = full.bio,
            profileImageUrl = full.profileImageUrl,
            linkedinUrl     = full.linkedinUrl,
            githubUrl       = full.githubUrl,
            portfolioUrl    = full.portfolioUrl,
            skills          = full.skills,
            workExperiences = full.workExperiences,
            educations      = full.educations,
            languages       = full.languages
        )
    }
}
