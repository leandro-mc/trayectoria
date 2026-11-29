package com.edumora.trayectoria.web.controller

import com.edumora.trayectoria.infrastructure.persistence.repository.StoredImageRepository
import com.edumora.trayectoria.shared.util.orThrow
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Duration
import java.util.UUID

/**
 * GET /v1/images/{id} -> a picture stored in the database. Public: an <img> tag sends no token,
 * and the ids are random. A picture never changes under the same id, so it is cached for a year.
 */
@RestController
@RequestMapping("/v1/images")
@Tag(name = "Images")
class ImageController(
    private val repository: StoredImageRepository
) {
    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): ResponseEntity<ByteArray> {
        val image = repository.findById(id).orThrow("Image not found")
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(image.contentType))
            .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
            .body(image.data)
    }
}
