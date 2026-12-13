package br.com.algawork.algafood.shared.config

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import kotlin.test.assertIs

class ObservationConfigTest {

    @Test
    @DisplayName("Deve criar o filtro de observações do actuator com o caminho base informado")
    fun shouldCreateActuatorObservationFilterWhenBeanIsRequested() {
        // given
        val config = ObservationConfig()

        // when
        val predicate = config.actuatorObservationFilter("/actuator")

        // then
        assertIs<ActuatorObservationFilter>(predicate)
    }
}
