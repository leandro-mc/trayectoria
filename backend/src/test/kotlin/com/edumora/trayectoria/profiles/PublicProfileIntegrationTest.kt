package com.edumora.trayectoria.profiles

import com.edumora.trayectoria.BaseIntegrationTest
import com.edumora.trayectoria.extractLong
import com.edumora.trayectoria.toJson
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@DisplayName("Public Profiles API")
class PublicProfileIntegrationTest : BaseIntegrationTest() {

    private fun createOffer(companyTok: String): Long =
        mockMvc.post("/v1/job-offers") {
            header("Authorization", "Bearer $companyTok")
            contentType = MediaType.APPLICATION_JSON
            content = mapOf("title" to "Profile Offer").toJson(objectMapper)
        }.andReturn().extractLong(objectMapper, "id")

    private fun idOfCompany(companyTok: String): Long =
        mockMvc.get("/v1/companies/me") { header("Authorization", "Bearer $companyTok") }
            .andReturn().extractLong(objectMapper, "userId")

    private fun idOfCandidate(candidateTok: String): Long =
        mockMvc.get("/v1/candidates/me") { header("Authorization", "Bearer $candidateTok") }
            .andReturn().extractLong(objectMapper, "userId")

    @Test
    @DisplayName("anyone can see a company profile, without its e-mail")
    fun `company profile is public`() {
        // Verifies: REQ-PROF-004
        val companyTok = companyToken()
        createOffer(companyTok)
        val companyId = idOfCompany(companyTok)

        mockMvc.get("/v1/companies/$companyId").andExpect {
            status { isOk() }
            jsonPath("$.companyName") { value("Test Corp") }
            jsonPath("$.activeOffers.length()") { value(1) }
            jsonPath("$.email") { doesNotExist() }
        }
    }

    @Test
    @DisplayName("the own-profile route stays restricted")
    fun `me is not public`() {
        // Verifies: REQ-ROLE-001
        mockMvc.get("/v1/companies/me").andExpect { status { is4xxClientError() } }
    }

    @Test
    @DisplayName("a company sees only the candidates who applied to its offers")
    fun `candidate profile is limited to applicants`() {
        // Verifies: REQ-ROLE-005
        val companyTok = companyToken()
        val otherCompanyTok = companyToken()
        val candidateTok = candidateToken()
        val candidateId = idOfCandidate(candidateTok)
        val offerId = createOffer(companyTok)

        // Before applying, not even this company may look
        mockMvc.get("/v1/candidates/$candidateId") { header("Authorization", "Bearer $companyTok") }
            .andExpect { status { isForbidden() } }

        mockMvc.post("/v1/job-offers/$offerId/apply") {
            header("Authorization", "Bearer $candidateTok")
            contentType = MediaType.APPLICATION_JSON
            content = "{}"
        }.andExpect {
            status { isCreated() }
            jsonPath("$.companyId") { value(idOfCompany(companyTok).toInt()) }
        }

        mockMvc.get("/v1/candidates/$candidateId") { header("Authorization", "Bearer $companyTok") }
            .andExpect {
                status { isOk() }
                jsonPath("$.firstName") { value("Test") }
                jsonPath("$.phone") { doesNotExist() }
                jsonPath("$.birthdate") { doesNotExist() }
            }

        mockMvc.get("/v1/candidates/$candidateId") { header("Authorization", "Bearer $otherCompanyTok") }
            .andExpect { status { isForbidden() } }

        // Candidates cannot browse each other
        mockMvc.get("/v1/candidates/$candidateId") { header("Authorization", "Bearer $candidateTok") }
            .andExpect { status { isForbidden() } }
    }
}
