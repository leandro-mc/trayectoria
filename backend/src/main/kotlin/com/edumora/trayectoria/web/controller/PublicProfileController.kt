package com.edumora.trayectoria.web.controller

import com.edumora.trayectoria.application.usecase.GetPublicProfileUseCase
import com.edumora.trayectoria.shared.util.SecurityUtils
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * GET /v1/companies/{id}   -> public, like the job board
 * GET /v1/candidates/{id}  -> companies, only for their own applicants
 *
 * Separate from the "me" controllers, whose class-level role restriction does not apply here.
 * The numeric patterns keep "/me" out.
 */
@RestController
@RequestMapping("/v1")
@Tag(name = "Public Profiles")
class PublicProfileController(
    private val useCase: GetPublicProfileUseCase
) {
    @GetMapping("/companies/{id:[0-9]+}")
    fun getCompany(@PathVariable id: Long) =
        ResponseEntity.ok(useCase.company(id))

    @GetMapping("/candidates/{id:[0-9]+}")
    @PreAuthorize("hasRole('COMPANY')")
    fun getCandidate(@PathVariable id: Long) =
        ResponseEntity.ok(useCase.candidate(SecurityUtils.currentUserEmail(), id))
}
