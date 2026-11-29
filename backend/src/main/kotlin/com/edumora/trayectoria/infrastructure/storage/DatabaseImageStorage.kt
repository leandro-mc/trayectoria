package com.edumora.trayectoria.infrastructure.storage

import com.edumora.trayectoria.application.port.output.ImageKind
import com.edumora.trayectoria.application.port.output.ImageStoragePort
import com.edumora.trayectoria.application.port.output.ProcessedImage
import com.edumora.trayectoria.infrastructure.persistence.entity.StoredImageEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.StoredImageRepository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Keeps pictures in PostgreSQL, served by GET /v1/images/{id}. Needs no account or disk, and the
 * pictures are included in the database's backups.
 *
 * Every upload gets a new random id: the address changes with the picture, so it can be cached
 * forever, and it cannot be guessed.
 */
@Transactional
class DatabaseImageStorage(
    private val repository: StoredImageRepository
) : ImageStoragePort {

    override fun store(ownerId: Long, kind: ImageKind, image: ProcessedImage): String {
        repository.deleteByOwnerAndKind(ownerId, kind.name)
        val id = UUID.randomUUID()
        repository.save(
            StoredImageEntity(
                id          = id,
                ownerId     = ownerId,
                kind        = kind.name,
                contentType = image.contentType,
                data        = image.bytes
            )
        )
        return "/v1/images/$id"
    }
}
