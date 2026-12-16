package com.edumora.trayectoria.unit.config

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean
import org.springframework.core.io.ClassPathResource
import java.util.Properties
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Reads the YAML files as plain text properties (placeholders are not resolved), to check what is
 * written in them. No Spring context is started.
 */
@DisplayName("Configuration files (unit)")
class ConfigurationFilesTest {

    private fun load(file: String): Properties {
        val factory = YamlPropertiesFactoryBean()
        factory.setResources(ClassPathResource(file))
        return assertNotNull(factory.getObject())
    }

    private val main = load("application.yml")

    @Test
    @DisplayName("the JWT secret and the database password come from environment variables with no default")
    fun `secrets have no default`() {
        // Verifies: REQ-SEC-003
        assertEquals("\${JWT_SECRET}", main.getProperty("jwt.secret"))
        assertEquals("\${DB_PASSWORD}", main.getProperty("spring.datasource.password"))
    }

    @Test
    @DisplayName("every key, secret or password in application.yml is a placeholder whose default is empty or a marker")
    fun `no literal secrets`() {
        // Verifies: REQ-SEC-003
        val sensitive = Regex("(secret|password|api-key|apikey|api_key|token)$", RegexOption.IGNORE_CASE)
        val allowed = Regex("""\$\{[A-Z0-9_]+(:(sk-not-configured)?)?}""")

        val offenders = main.stringPropertyNames()
            .filter { sensitive.containsMatchIn(it) && !it.endsWith("max-tokens") && !it.endsWith("max-output-tokens") }
            .filter { !allowed.matches(main.getProperty(it).trim()) }

        assertTrue(offenders.isEmpty(), "literal values found for: $offenders")
    }

    @Test
    @DisplayName("the default profile is dev when SPRING_PROFILES_ACTIVE is not set (Finding HAL-017)")
    fun `default profile is dev`() {
        // Verifies: REQ-SEC-003
        // Characterization test. See docs/testing/hallazgos.md, HAL-017.
        assertEquals("\${SPRING_PROFILES_ACTIVE:dev}", main.getProperty("spring.profiles.active"))
        assertEquals("\${DB_PASSWORD:sys}", load("application-dev.yml").getProperty("spring.datasource.password"))
    }

    @Test
    @DisplayName("the OpenAI model, max tokens and temperature sit under spring.flyway, so Spring AI never reads them (Finding HAL-004)")
    fun `openai options are misplaced`() {
        // Verifies: REQ-AI-009
        // Characterization test. See docs/testing/hallazgos.md, HAL-004.
        assertNotNull(main.getProperty("spring.flyway.ai.openai.chat.options.model"))
        assertNull(main.getProperty("spring.ai.openai.chat.options.model"))
        assertNull(main.getProperty("spring.ai.openai.chat.options.temperature"))
    }

    @Test
    @DisplayName("the AI provider is selected with app.ai.provider")
    fun `ai provider property`() {
        // Verifies: REQ-AI-009
        val providerKey = main.stringPropertyNames().firstOrNull { it.endsWith("ai.provider") }
        assertNotNull(providerKey, "no *.ai.provider key found in application.yml")
        assertEquals("app.ai.provider", providerKey)
    }

    @Test
    @DisplayName("application-test.yml ships in the main resources with a literal JWT secret (Finding HAL-025)")
    fun `test profile has a literal secret`() {
        // Verifies: REQ-SEC-003
        // Characterization test. See docs/testing/hallazgos.md, HAL-025.
        val secret = load("application-test.yml").getProperty("jwt.secret")

        assertNotNull(secret)
        assertTrue(!secret.startsWith("\${"), "the test profile uses a literal secret")
    }
}
