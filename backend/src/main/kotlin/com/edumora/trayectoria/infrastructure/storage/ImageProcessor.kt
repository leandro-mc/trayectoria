package com.edumora.trayectoria.infrastructure.storage

import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.exif.ExifIFD0Directory
import com.edumora.trayectoria.application.port.output.ProcessedImage
import com.edumora.trayectoria.shared.exception.BadRequestException
import org.springframework.stereotype.Component
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Turns an uploaded file into the picture that gets stored.
 *
 * The file's content decides what it is (never its name or declared type). It is always decoded
 * and written again, which drops anything hidden in it and its metadata (a phone photo carries
 * the place where it was taken), and scaled down to at most [MAX_SIDE] pixels per side.
 */
@Component
class ImageProcessor {

    fun process(bytes: ByteArray): ProcessedImage {
        if (bytes.size > MAX_BYTES) throw BadRequestException("The image exceeds the 5 MB limit")

        val decoded = decode(bytes)
        val upright = orient(scaleDown(decoded), orientationOf(bytes))
        return encode(upright)
    }

    private fun decode(bytes: ByteArray): BufferedImage {
        val image = runCatching {
            ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { input ->
                val reader = ImageIO.getImageReaders(input).asSequence()
                    .firstOrNull { it.formatName.lowercase() in FORMATS }
                    ?: return@use null
                try {
                    reader.input = input
                    val width = reader.getWidth(0)
                    val height = reader.getHeight(0)
                    // Checked before decoding: a tiny file can declare billions of pixels.
                    if (width.toLong() * height > MAX_PIXELS) {
                        throw BadRequestException("The image dimensions are too large")
                    }
                    // Large photos are read skipping pixels, so memory stays small.
                    val step = max(1, max(width, height) / (MAX_SIDE * 2))
                    val param = reader.defaultReadParam.apply { setSourceSubsampling(step, step, 0, 0) }
                    reader.read(0, param)
                } finally {
                    reader.dispose()
                }
            }
        }.getOrElse { e ->
            if (e is BadRequestException) throw e
            null
        }
        return image ?: throw BadRequestException("The file is not a valid JPG, PNG, GIF or WebP image")
    }

    private fun scaleDown(source: BufferedImage): BufferedImage {
        val ratio = minOf(1.0, MAX_SIDE.toDouble() / max(source.width, source.height))
        val width = max(1, (source.width * ratio).roundToInt())
        val height = max(1, (source.height * ratio).roundToInt())

        return canvas(width, height, source.colorModel.hasAlpha()) {
            it.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            it.drawImage(source, 0, 0, width, height, null)
        }
    }

    /** The EXIF "orientation" tag (1..8): cameras often store photos sideways and note it here. */
    private fun orientationOf(bytes: ByteArray): Int = runCatching {
        ImageMetadataReader.readMetadata(ByteArrayInputStream(bytes))
            .getFirstDirectoryOfType(ExifIFD0Directory::class.java)
            ?.getInteger(ExifIFD0Directory.TAG_ORIENTATION)
    }.getOrNull() ?: 1

    private fun orient(image: BufferedImage, orientation: Int): BufferedImage {
        val w = image.width.toDouble()
        val h = image.height.toDouble()
        val transform = AffineTransform()

        when (orientation) {
            2 -> { transform.scale(-1.0, 1.0); transform.translate(-w, 0.0) }
            3 -> { transform.translate(w, h); transform.rotate(PI) }
            4 -> { transform.scale(1.0, -1.0); transform.translate(0.0, -h) }
            5 -> { transform.rotate(-PI / 2); transform.scale(-1.0, 1.0) }
            6 -> { transform.translate(h, 0.0); transform.rotate(PI / 2) }
            7 -> { transform.scale(-1.0, 1.0); transform.translate(-h, w); transform.rotate(3 * PI / 2) }
            8 -> { transform.translate(0.0, w); transform.rotate(3 * PI / 2) }
            else -> return image
        }

        val turned = orientation >= 5
        return canvas(
            width  = if (turned) image.height else image.width,
            height = if (turned) image.width else image.height,
            alpha  = image.colorModel.hasAlpha()
        ) { it.drawImage(image, transform, null) }
    }

    private fun canvas(width: Int, height: Int, alpha: Boolean, draw: (java.awt.Graphics2D) -> Unit): BufferedImage {
        val type = if (alpha) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB
        val target = BufferedImage(width, height, type)
        val graphics = target.createGraphics()
        try {
            draw(graphics)
        } finally {
            graphics.dispose()
        }
        return target
    }

    /** PNG keeps transparency (logos); everything else becomes a much smaller JPEG. */
    private fun encode(image: BufferedImage): ProcessedImage {
        val output = ByteArrayOutputStream()
        if (image.colorModel.hasAlpha()) {
            ImageIO.write(image, "png", output)
            return ProcessedImage(output.toByteArray(), "image/png")
        }

        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        try {
            ImageIO.createImageOutputStream(output).use { stream ->
                writer.output = stream
                val param = writer.defaultWriteParam.apply {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = JPEG_QUALITY
                }
                writer.write(null, IIOImage(image, null, null), param)
            }
        } finally {
            writer.dispose()
        }
        return ProcessedImage(output.toByteArray(), "image/jpeg")
    }

    companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
        const val MAX_SIDE = 512
        private const val MAX_PIXELS = 100_000_000L
        private const val JPEG_QUALITY = 0.85f
        private val FORMATS = setOf("jpeg", "png", "gif", "webp")
    }
}
