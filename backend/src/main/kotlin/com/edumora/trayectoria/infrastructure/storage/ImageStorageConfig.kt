package com.edumora.trayectoria.infrastructure.storage

import com.edumora.trayectoria.application.port.output.ImageStoragePort
import com.edumora.trayectoria.infrastructure.persistence.repository.StoredImageRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

/** Cloudinary when its three keys are set; otherwise the database, so uploads work out of the box. */
@Configuration
class ImageStorageConfig {

    private val log = LoggerFactory.getLogger(ImageStorageConfig::class.java)

    @Bean
    fun imageStorage(
        restClientBuilder: RestClient.Builder,
        databaseImages: StoredImageRepository,
        @Value("\${cloudinary.cloud-name:}") cloudName: String,
        @Value("\${cloudinary.api-key:}") apiKey: String,
        @Value("\${cloudinary.api-secret:}") apiSecret: String,
        @Value("\${cloudinary.folder:trayectoria}") folder: String
    ): ImageStoragePort {
        val keys = listOf(cloudName, apiKey, apiSecret)

        if (keys.all { it.isNotBlank() }) {
            log.info("Image storage: Cloudinary (cloud={})", cloudName.trim())
            return CloudinaryImageStorage(
                restClientBuilder, cloudName.trim(), apiKey.trim(), apiSecret.trim(), folder, databaseImages
            )
        }

        if (keys.any { it.isNotBlank() }) {
            log.warn(
                "Cloudinary is only partly configured (CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY and " +
                    "CLOUDINARY_API_SECRET are all needed): storing images in the database."
            )
        } else {
            log.info("Image storage: database (set the CLOUDINARY_* variables to use Cloudinary)")
        }
        return DatabaseImageStorage(databaseImages)
    }
}
