package com.edumora.trayectoria.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime
import java.util.UUID

/** A profile picture kept in the database (used when Cloudinary is not configured). */
@Entity
@Table(name = "stored_image")
class StoredImageEntity(

    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "owner_id", nullable = false)
    var ownerId: Long = 0,

    // AVATAR, LOGO
    @Column(nullable = false, length = 20)
    var kind: String = "",

    @Column(name = "content_type", nullable = false, length = 50)
    var contentType: String = "",

    @Column(nullable = false)
    var data: ByteArray = ByteArray(0),

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
)
