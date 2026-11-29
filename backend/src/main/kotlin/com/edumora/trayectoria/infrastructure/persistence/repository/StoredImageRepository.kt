package com.edumora.trayectoria.infrastructure.persistence.repository

import com.edumora.trayectoria.infrastructure.persistence.entity.StoredImageEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

interface StoredImageRepository : JpaRepository<StoredImageEntity, UUID> {

    // A bulk delete runs at once, before the replacement is inserted (one picture per owner and kind)
    @Transactional
    @Modifying
    @Query("DELETE FROM StoredImageEntity i WHERE i.ownerId = :ownerId AND i.kind = :kind")
    fun deleteByOwnerAndKind(@Param("ownerId") ownerId: Long, @Param("kind") kind: String): Int
}
