package com.edumora.trayectoria.unit.security

import com.edumora.trayectoria.infrastructure.persistence.entity.PrivilegeEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.RoleEntity
import com.edumora.trayectoria.infrastructure.persistence.entity.UserEntity
import com.edumora.trayectoria.infrastructure.persistence.repository.UserRepository
import com.edumora.trayectoria.infrastructure.security.service.UserDetailsServiceImpl
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.security.core.userdetails.UsernameNotFoundException
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@DisplayName("UserDetailsServiceImpl (unit)")
class UserDetailsServiceImplTest {

    private val userRepository = mockOf<UserRepository>()
    private val service = UserDetailsServiceImpl(userRepository)

    private fun user(enabled: Boolean): UserEntity {
        val role = RoleEntity(
            id = 1L,
            name = "ROLE_COMPANY",
            privileges = mutableSetOf(PrivilegeEntity(id = 1L, name = "OFFER_WRITE"))
        )
        return UserEntity(id = 1L, email = "hr@acme.com", password = "hash", enabled = enabled, roles = mutableSetOf(role))
    }

    @Test
    @DisplayName("an enabled user is loaded with its roles and privileges as authorities")
    fun `enabled user`() {
        // Verifies: REQ-AUTH-012
        whenever(userRepository.findByEmailWithRoles("hr@acme.com")).thenReturn(Optional.of(user(enabled = true)))

        val details = service.loadUserByUsername("hr@acme.com")

        assertEquals("hr@acme.com", details.username)
        assertEquals(setOf("ROLE_COMPANY", "OFFER_WRITE"), details.authorities.map { it.authority }.toSet())
        assertTrue(details.isEnabled)
        assertTrue(details.isAccountNonLocked)
    }

    @Test
    @DisplayName("a user with enabled = false is loaded as disabled and locked")
    fun `disabled user`() {
        // Verifies: REQ-AUTH-012
        whenever(userRepository.findByEmailWithRoles("hr@acme.com")).thenReturn(Optional.of(user(enabled = false)))

        val details = service.loadUserByUsername("hr@acme.com")

        assertFalse(details.isEnabled)
        assertFalse(details.isAccountNonLocked)
    }

    @Test
    @DisplayName("an unknown email throws UsernameNotFoundException")
    fun `unknown user`() {
        // Verifies: REQ-AUTH-012
        whenever(userRepository.findByEmailWithRoles("ghost@test.com")).thenReturn(Optional.empty())

        assertFailsWith<UsernameNotFoundException> { service.loadUserByUsername("ghost@test.com") }
    }
}
