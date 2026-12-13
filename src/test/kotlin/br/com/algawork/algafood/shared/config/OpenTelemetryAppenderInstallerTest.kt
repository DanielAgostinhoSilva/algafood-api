package br.com.algawork.algafood.shared.config

import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.just
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import io.mockk.verify
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@ExtendWith(MockKExtension::class)
class OpenTelemetryAppenderInstallerTest {

    @MockK
    private lateinit var openTelemetry: OpenTelemetry

    @InjectMockKs
    private lateinit var installer: OpenTelemetryAppenderInstaller

    @AfterEach
    fun tearDown() {
        unmockkStatic(OpenTelemetryAppender::class)
    }

    @Test
    @DisplayName("Deve instalar o appender de logs no OpenTelemetry quando o bean é inicializado")
    fun shouldInstallLogbackAppenderWhenBeanIsInitialized() {
        // given
        mockkStatic(OpenTelemetryAppender::class)
        every { OpenTelemetryAppender.install(openTelemetry) } just runs

        // when
        installer.afterPropertiesSet()

        // then
        verify(exactly = 1) { OpenTelemetryAppender.install(openTelemetry) }
    }
}
