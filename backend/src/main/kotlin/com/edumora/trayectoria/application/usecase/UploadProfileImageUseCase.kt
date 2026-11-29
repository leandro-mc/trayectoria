package com.edumora.trayectoria.application.usecase

import com.edumora.trayectoria.application.port.output.ImageKind
import com.edumora.trayectoria.application.port.output.ImageStoragePort
import com.edumora.trayectoria.infrastructure.persistence.repository.CandidateProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.CompanyProfileRepository
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.infrastructure.storage.ImageProcessor
import com.edumora.trayectoria.shared.exception.NotFoundException
import com.edumora.trayectoria.shared.util.orThrow
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate

/**
 * A candidate's photo and a company's logo.
 *
 * No transaction spans the whole operation: uploading may be a slow call to another service, and a
 * database connection must not wait for it.
 */
@Service
class UploadProfileImageUseCase(
    private val userRepository: UserRepository,
    private val candidateProfileRepository: CandidateProfileRepository,
    private val companyProfileRepository: CompanyProfileRepository,
    private val processor: ImageProcessor,
    private val storage: ImageStoragePort,
    private val transaction: TransactionTemplate
) {
    /** Returns the URL of the new photo. */
    fun candidateAvatar(email: String, file: ByteArray): String {
        val userId = userRepository.findByEmail(email).orThrow("User not found").id
        if (!candidateProfileRepository.existsById(userId)) throw NotFoundException("Candidate profile not found")

        val url = storage.store(userId, ImageKind.AVATAR, processor.process(file))
        transaction.executeWithoutResult {
            candidateProfileRepository.findById(userId).orThrow("Candidate profile not found").profileImageUrl = url
        }
        return url
    }

    /** Returns the URL of the new logo. */
    fun companyLogo(email: String, file: ByteArray): String {
        val userId = userRepository.findByEmail(email).orThrow("User not found").id
        if (!companyProfileRepository.existsById(userId)) throw NotFoundException("Company profile not found")

        val url = storage.store(userId, ImageKind.LOGO, processor.process(file))
        transaction.executeWithoutResult {
            companyProfileRepository.findById(userId).orThrow("Company profile not found").logoUrl = url
        }
        return url
    }
}
