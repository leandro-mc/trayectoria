package com.edumora.trayectoria.images

import com.edumora.trayectoria.application.port.output.ImageKind
import com.edumora.trayectoria.application.port.output.ProcessedImage
import com.edumora.trayectoria.infrastructure.persistence.repository.StoredImageRepository
import com.edumora.trayectoria.infrastructure.storage.CloudinaryImageStorage
import com.edumora.trayectoria.infrastructure.storage.DatabaseImageStorage
import com.edumora.trayectoria.infrastructure.storage.ImageStorageConfig
import com.edumora.trayectoria.shared.exception.InternalException
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest
import org.springframework.web.client.RestClient
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** No Spring context and no network: the Cloudinary API is simulated. */
@DisplayName("Cloudinary image storage")
class CloudinaryImageStorageTest {

    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val databaseImages = mock(StoredImageRepository::class.java)
    private val clock = Clock.fixed(Instant.ofEpochSecond(1_700_000_000), ZoneOffset.UTC)
    private val storage = CloudinaryImageStorage(builder, "my-cloud", "key-123", "top-secret", "trayectoria", databaseImages, clock)
    private val image = ProcessedImage(byteArrayOf(1, 2, 3), "image/jpeg")

    @Test
    fun `signs like the example in Cloudinary's documentation`() {
        // Verifies: REQ-IMG-003
        val params = mapOf(
            "timestamp" to "1315060510",
            "public_id" to "sample_image",
            "eager"     to "w_400,h_300,c_pad|w_260,h_200,c_crop"
        )

        assertEquals("bfd09f95f331f558cbd1320e67aa8d488770583e", CloudinaryImageStorage.sign(params, "abcd"))
    }

    @Test
    fun `uploads a signed request and returns the secure url`() {
        // Verifies: REQ-IMG-003
        val signature = CloudinaryImageStorage.sign(
            mapOf(
                "invalidate" to "true", "overwrite" to "true",
                "public_id" to "trayectoria/avatars/7", "timestamp" to "1700000000"
            ),
            "top-secret"
        )
        server.expect(requestTo("https://api.cloudinary.com/v1_1/my-cloud/image/upload"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(
                content().string(
                    allOf(
                        containsString("trayectoria/avatars/7"),
                        containsString("key-123"),
                        containsString(signature),
                        containsString("filename=\"picture.jpg\""),
                        not(containsString("top-secret"))
                    )
                )
            )
            .andRespond(withSuccess("""{"secure_url":"https://res.cloudinary.com/my-cloud/v1/a.jpg"}""", MediaType.APPLICATION_JSON))

        val url = storage.store(7, ImageKind.AVATAR, image)

        assertEquals("https://res.cloudinary.com/my-cloud/v1/a.jpg", url)
        verify(databaseImages).deleteByOwnerAndKind(7, "AVATAR")
        server.verify()
    }

    @Test
    fun `reports a rejected upload and keeps the previous picture`() {
        // Verifies: REQ-IMG-003
        server.expect(requestTo("https://api.cloudinary.com/v1_1/my-cloud/image/upload"))
            .andRespond(withUnauthorizedRequest())

        assertThrows<InternalException> { storage.store(7, ImageKind.LOGO, image) }

        verify(databaseImages, never()).deleteByOwnerAndKind(7, "LOGO")
    }

    @Test
    fun `is used only when the three keys are set`() {
        // Verifies: REQ-IMG-003
        fun storageFor(cloud: String, key: String, secret: String) =
            ImageStorageConfig().imageStorage(RestClient.builder(), databaseImages, cloud, key, secret, "trayectoria")

        assertInstanceOf(CloudinaryImageStorage::class.java, storageFor("c", "k", "s"))
        assertInstanceOf(DatabaseImageStorage::class.java, storageFor("", "", ""))
        assertInstanceOf(DatabaseImageStorage::class.java, storageFor("c", "k", " "))
    }
}
