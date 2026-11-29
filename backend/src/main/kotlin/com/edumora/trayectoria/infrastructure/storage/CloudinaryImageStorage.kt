package com.edumora.trayectoria.infrastructure.storage

import com.edumora.trayectoria.application.port.output.ImageKind
import com.edumora.trayectoria.application.port.output.ImageStoragePort
import com.edumora.trayectoria.application.port.output.ProcessedImage
import com.edumora.trayectoria.infrastructure.persistence.repository.StoredImageRepository
import com.edumora.trayectoria.shared.exception.InternalException
import com.fasterxml.jackson.databind.JsonNode
import org.slf4j.LoggerFactory
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.MediaType
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import java.security.MessageDigest
import java.time.Clock

/**
 * Uploads pictures to Cloudinary through its signed upload API, with Spring's RestClient (no
 * extra dependency). Each owner has one asset per kind, overwritten on every upload; the returned
 * address carries a version number, so browsers fetch the new picture.
 *
 * The API secret only signs the request: it is never sent.
 */
class CloudinaryImageStorage(
    restClientBuilder: RestClient.Builder,
    private val cloudName: String,
    private val apiKey: String,
    private val apiSecret: String,
    private val folder: String,
    private val databaseImages: StoredImageRepository,
    private val clock: Clock = Clock.systemUTC()
) : ImageStoragePort {

    private val log = LoggerFactory.getLogger(CloudinaryImageStorage::class.java)

    private val client: RestClient = restClientBuilder.clone().baseUrl(API_URL).build()

    override fun store(ownerId: Long, kind: ImageKind, image: ProcessedImage): String {
        val signed = mapOf(
            "invalidate" to "true",   // drops the CDN's copies of the replaced picture
            "overwrite"  to "true",
            "public_id"  to "$folder/${kind.name.lowercase()}s/$ownerId",
            "timestamp"  to clock.instant().epochSecond.toString()
        )

        val form = LinkedMultiValueMap<String, Any>()
        signed.forEach { (name, value) -> form.add(name, value) }
        form.add("api_key", apiKey)
        form.add("signature", sign(signed, apiSecret))
        form.add("file", object : ByteArrayResource(image.bytes) {
            // Without a file name the part is not treated as a file.
            override fun getFilename() = if (image.contentType == "image/png") "picture.png" else "picture.jpg"
        })

        val url = runCatching {
            client.post()
                .uri("/{cloud}/image/upload", cloudName)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .body(JsonNode::class.java)
                ?.path("secure_url")?.asText()
        }.getOrElse { e ->
            log.error("Cloudinary upload failed: ${e.message}", e)
            null
        }
        if (url.isNullOrBlank()) throw InternalException("Image storage unavailable. Please try again later.")

        // A picture saved before Cloudinary was configured is no longer needed.
        databaseImages.deleteByOwnerAndKind(ownerId, kind.name)
        return url
    }

    companion object {
        private const val API_URL = "https://api.cloudinary.com/v1_1"

        /** SHA-1 of the parameters, sorted by name and joined like a query string, followed by the secret. */
        fun sign(params: Map<String, String>, secret: String): String {
            val payload = params.toSortedMap().entries.joinToString("&") { "${it.key}=${it.value}" } + secret
            return MessageDigest.getInstance("SHA-1")
                .digest(payload.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }
    }
}
