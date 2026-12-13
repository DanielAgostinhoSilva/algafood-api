package br.com.algawork.algafood.shared.config

import io.micrometer.observation.ObservationPredicate
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class ObservationConfig {

    @Bean
    fun actuatorObservationFilter(
        @Value("\${management.endpoints.web.base-path:/actuator}") actuatorBasePath: String,
    ): ObservationPredicate = ActuatorObservationFilter(actuatorBasePath)
}
