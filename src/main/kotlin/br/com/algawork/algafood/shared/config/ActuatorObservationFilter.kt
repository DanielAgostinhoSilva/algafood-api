package br.com.algawork.algafood.shared.config

import io.micrometer.observation.Observation
import io.micrometer.observation.ObservationPredicate
import org.springframework.http.server.observation.ServerRequestObservationContext

/**
 * Descarta a observação (trace + métrica HTTP) das requisições aos endpoints do
 * actuator — health checks e scrapes de monitoramento são ruído nos traces.
 */
class ActuatorObservationFilter(
    private val actuatorBasePath: String,
) : ObservationPredicate {

    override fun test(name: String, context: Observation.Context): Boolean {
        if (context !is ServerRequestObservationContext) return true

        // A API do Spring declara o carrier como anulável; sem request não há caminho
        // para avaliar, então a observação é mantida.
        val request = context.carrier ?: return true
        val path = request.requestURI.removePrefix(request.contextPath)
        return !(path == actuatorBasePath || path.startsWith("$actuatorBasePath/"))
    }
}
