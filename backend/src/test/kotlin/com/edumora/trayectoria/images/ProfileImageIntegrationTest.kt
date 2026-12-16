package com.edumora.trayectoria.images

import com.edumora.trayectoria.BaseIntegrationTest
import com.edumora.trayectoria.extractField
import com.edumora.trayectoria.extractLong
import com.edumora.trayectoria.toJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.post
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

/** Without Cloudinary keys (the test profile) pictures live in the database. */
@DisplayName("Profile Images API")
class ProfileImageIntegrationTest : BaseIntegrationTest() {

    private fun upload(path: String, token: String, bytes: ByteArray) =
        mockMvc.multipart(HttpMethod.PATCH, path) {
            file(MockMultipartFile("file", "picture.png", "image/png", bytes))
            header("Authorization", "Bearer $token")
        }

    @Test
    @DisplayName("a candidate uploads a photo, it is served publicly and replaced by the next one")
    fun `avatar upload`() {
        // Verifies: REQ-IMG-002
        val token = candidateToken()

        val first = upload("/v1/candidates/me/avatar", token, sampleImage(1200, 600, "png"))
            .andExpect { status { isOk() } }
            .andReturn().extractField(objectMapper, "profileImageUrl")

        mockMvc.get("/v1/candidates/me") { header("Authorization", "Bearer $token") }
            .andExpect { jsonPath("$.profileImageUrl") { value(first) } }

        // No token: an <img> tag sends none
        val served = mockMvc.get(first)
            .andExpect {
                status { isOk() }
                content { contentType("image/jpeg") }
                header { string("Cache-Control", "max-age=31536000, public, immutable") }
            }.andReturn().response.contentAsByteArray
        assertEquals(512, ImageIO.read(ByteArrayInputStream(served)).width)

        val second = upload("/v1/candidates/me/avatar", token, sampleImage(50, 50, "png"))
            .andExpect { status { isOk() } }
            .andReturn().extractField(objectMapper, "profileImageUrl")

        assertNotEquals(first, second)
        mockMvc.get(first).andExpect { status { isNotFound() } }
        mockMvc.get(second).andExpect { status { isOk() } }
    }

    @Test
    @DisplayName("a company uploads its logo, which shows on its public profile")
    fun `logo upload`() {
        // Verifies: REQ-IMG-002, REQ-PROF-004
        val token = companyToken()

        val result = upload("/v1/companies/me/logo", token, sampleImage(80, 80, "png", alpha = true))
            .andExpect { status { isOk() } }
            .andReturn()
        val url = result.extractField(objectMapper, "logoUrl")

        mockMvc.get(url).andExpect { content { contentType("image/png") } }
        val companyId = mockMvc.get("/v1/companies/me") { header("Authorization", "Bearer $token") }
            .andReturn().response.contentAsString.let { objectMapper.readTree(it)["userId"].asLong() }
        mockMvc.get("/v1/companies/$companyId").andExpect { jsonPath("$.logoUrl") { value(url) } }

        // Job offers carry the logo, in the detail and in the lists
        val offerId = mockMvc.post("/v1/job-offers") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = mapOf("title" to "Offer with logo").toJson(objectMapper)
        }.andReturn().extractLong(objectMapper, "id")

        mockMvc.get("/v1/job-offers/$offerId").andExpect { jsonPath("$.companyLogoUrl") { value(url) } }
        mockMvc.get("/v1/companies/$companyId").andExpect { jsonPath("$.activeOffers[0].companyLogoUrl") { value(url) } }
    }

    @Test
    @DisplayName("rejects non-images and the wrong role")
    fun `invalid uploads`() {
        // Verifies: REQ-IMG-001, REQ-IMG-002
        val candidate = candidateToken()

        upload("/v1/candidates/me/avatar", candidate, "not an image".toByteArray())
            .andExpect { status { isBadRequest() } }
        upload("/v1/companies/me/logo", candidate, sampleImage(10, 10, "png"))
            .andExpect { status { isForbidden() } }
        upload("/v1/candidates/me/avatar", companyToken(), sampleImage(10, 10, "png"))
            .andExpect { status { isForbidden() } }
    }
}
