package com.edumora.trayectoria.application.port.output

/** The pictures a profile can have; a user has at most one of each kind. */
enum class ImageKind { AVATAR, LOGO }

/** A picture ready to be stored: already validated, resized and re-encoded. */
class ProcessedImage(val bytes: ByteArray, val contentType: String)

/**
 * Where profile pictures live. Two implementations: Cloudinary when it is configured and the
 * database otherwise (see infrastructure/storage/ImageStorageConfig).
 */
interface ImageStoragePort {

    /**
     * Stores [image], replacing the owner's previous picture of that kind, and returns its URL.
     * A URL starting with "/" is relative to this API's base path.
     */
    fun store(ownerId: Long, kind: ImageKind, image: ProcessedImage): String
}
