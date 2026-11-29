package com.edumora.trayectoria.web.dto.response

/** A company as anyone may see it: no account e-mail, plus its open offers. */
data class CompanyPublicProfileResponse(
    val userId: Long,
    val companyName: String?,
    val industry: String?,
    val about: String?,
    val website: String?,
    val logoUrl: String?,
    val location: String?,
    val activeOffers: List<JobOfferSummaryResponse>
)

/**
 * A candidate as seen by a company they applied to: contact and career data.
 * Phone and birth date are deliberately left out.
 */
data class CandidatePublicProfileResponse(
    val userId: Long,
    val email: String,
    val firstName: String?,
    val lastName: String?,
    val location: String?,
    val bio: String?,
    val profileImageUrl: String?,
    val linkedinUrl: String?,
    val githubUrl: String?,
    val portfolioUrl: String?,
    val skills: List<SkillResponse>,
    val workExperiences: List<WorkExperienceResponse>,
    val educations: List<EducationResponse>,
    val languages: List<LanguageResponse>
)
