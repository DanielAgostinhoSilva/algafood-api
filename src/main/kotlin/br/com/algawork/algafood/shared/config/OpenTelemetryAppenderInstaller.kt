package br.com.algawork.algafood.shared.config

import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender
import org.springframework.beans.factory.InitializingBean
import org.springframework.stereotype.Component

/**
 * Conecta o appender OTEL do logback-spring.xml ao SDK do OpenTelemetry
 * configurado pelo Spring Boot. Sem isso o appender existe, mas não exporta nada.
 */
@Component
class OpenTelemetryAppenderInstaller(
    private val openTelemetry: OpenTelemetry,
) : InitializingBean {

    override fun afterPropertiesSet() {
        OpenTelemetryAppender.install(openTelemetry)
    }
}
