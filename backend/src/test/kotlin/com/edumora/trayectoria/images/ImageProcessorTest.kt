package com.edumora.trayectoria.images

import com.edumora.trayectoria.infrastructure.storage.ImageProcessor
import com.edumora.trayectoria.shared.exception.BadRequestException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import javax.imageio.ImageIO

@DisplayName("Profile image processing")
class ImageProcessorTest {

    private val processor = ImageProcessor()

    private fun decode(bytes: ByteArray): BufferedImage = ImageIO.read(ByteArrayInputStream(bytes))

    @Test
    fun `scales large images down keeping their proportions`() {
        // Verifies: REQ-IMG-001
        val result = processor.process(sampleImage(2400, 1200, "jpeg"))

        assertEquals("image/jpeg", result.contentType)
        val image = decode(result.bytes)
        assertEquals(512, image.width)
        assertEquals(256, image.height)
    }

    @Test
    fun `small images keep their size and transparency`() {
        // Verifies: REQ-IMG-001
        val result = processor.process(sampleImage(60, 40, "png", alpha = true))

        assertEquals("image/png", result.contentType)
        val image = decode(result.bytes)
        assertEquals(60, image.width)
        assertEquals(true, image.colorModel.hasAlpha())
    }

    @Test
    fun `turns a photo upright according to its EXIF orientation`() {
        // Verifies: REQ-IMG-001
        // Orientation 6: stored sideways, to be shown rotated 90 degrees clockwise.
        val result = processor.process(withExifOrientation(sampleImage(80, 40, "jpeg"), 6))

        val image = decode(result.bytes)
        assertEquals(40, image.width)
        assertEquals(80, image.height)
    }

    @Test
    fun `reads WebP`() {
        // Verifies: REQ-IMG-001
        val webp = Base64.getDecoder().decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA")

        assertEquals(1, decode(processor.process(webp).bytes).width)
    }

    @Test
    fun `rejects files that are not images`() {
        // Verifies: REQ-IMG-001
        assertThrows<BadRequestException> { processor.process("<script>alert(1)</script>".toByteArray()) }
        assertThrows<BadRequestException> { processor.process(ByteArray(0)) }
        assertThrows<BadRequestException> { processor.process(sampleImage(10, 10, "bmp")) }
    }

    @Test
    fun `rejects files over the size limit`() {
        // Verifies: REQ-IMG-001
        assertThrows<BadRequestException> { processor.process(ByteArray(ImageProcessor.MAX_BYTES + 1)) }
    }

    /** Inserts a minimal EXIF segment holding only the orientation tag. */
    private fun withExifOrientation(jpeg: ByteArray, orientation: Int): ByteArray {
        val tiff = byteArrayOf(
            0x4D, 0x4D, 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08,   // big-endian header, first directory at 8
            0x00, 0x01,                                       // one entry
            0x01, 0x12, 0x00, 0x03, 0x00, 0x00, 0x00, 0x01,   // tag 0x0112, type SHORT, count 1
            0x00, orientation.toByte(), 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00                            // no next directory
        )
        val payload = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff
        val length = payload.size + 2
        val segment = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), (length shr 8).toByte(), length.toByte()) + payload

        val output = ByteArrayOutputStream()
        output.write(jpeg, 0, 2)                              // start-of-image marker
        output.write(segment)
        output.write(jpeg, 2, jpeg.size - 2)
        return output.toByteArray()
    }
}

/** An image file of the given size, for tests. */
fun sampleImage(width: Int, height: Int, format: String, alpha: Boolean = false): ByteArray {
    val type = if (alpha) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB
    val output = ByteArrayOutputStream()
    ImageIO.write(BufferedImage(width, height, type), format, output)
    return output.toByteArray()
}
