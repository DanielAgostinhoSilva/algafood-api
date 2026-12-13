package br.com.algawork.algafood.shared.config

import io.micrometer.observation.Observation
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.http.server.observation.ServerRequestObservationContext
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@ExtendWith(MockKExtension::class)
class ActuatorObservationFilterTest {

    @MockK
    private lateinit var request: HttpServletRequest

    @MockK
    private lateinit var response: HttpServletResponse

    @MockK
    private lateinit var serverContextWithoutRequest: ServerRequestObservationContext

    private lateinit var filter: ActuatorObservationFilter

    @BeforeEach
    fun setUp() {
        filter = ActuatorObservationFilter("/actuator")
        every { request.contextPath } returns "/algafood-api"
    }

    @Test
    @DisplayName("Deve descartar a observação quando a requisição é para um endpoint do actuator")
    fun shouldDiscardObservationWhenRequestIsForActuatorEndpoint() {
        // given
        every { request.requestURI } returns "/algafood-api/actuator/health"
        val context = ServerRequestObservationContext(request, response)

        // when
        val observed = filter.test("http.server.requests", context)

        // then
        assertFalse(observed)
    }

    @Test
    @DisplayName("Deve descartar a observação quando a requisição é para a raiz do actuator")
    fun shouldDiscardObservationWhenRequestIsForActuatorRoot() {
        // given
        every { request.requestURI } returns "/algafood-api/actuator"
        val context = ServerRequestObservationContext(request, response)

        // when
        val observed = filter.test("http.server.requests", context)

        // then
        assertFalse(observed)
    }

    @Test
    @DisplayName("Deve manter a observação quando a requisição é para um endpoint da aplicação")
    fun shouldKeepObservationWhenRequestIsForApplicationEndpoint() {
        // given
        every { request.requestURI } returns "/algafood-api/cozinhas"
        val context = ServerRequestObservationContext(request, response)

        // when
        val observed = filter.test("http.server.requests", context)

        // then
        assertTrue(observed)
    }

    @Test
    @DisplayName("Deve manter a observação quando o caminho apenas começa com o nome do actuator")
    fun shouldKeepObservationWhenPathOnlyStartsWithActuatorName() {
        // given
        every { request.requestURI } returns "/algafood-api/actuatorx"
        val context = ServerRequestObservationContext(request, response)

        // when
        val observed = filter.test("http.server.requests", context)

        // then
        assertTrue(observed)
    }

    @Test
    @DisplayName("Deve manter a observação quando o contexto HTTP não tem a requisição")
    fun shouldKeepObservationWhenServerContextHasNoRequest() {
        // given
        every { serverContextWithoutRequest.carrier } returns null

        // when
        val observed = filter.test("http.server.requests", serverContextWithoutRequest)

        // then
        assertTrue(observed)
    }

    @Test
    @DisplayName("Deve manter a observação quando ela não é de uma requisição HTTP recebida")
    fun shouldKeepObservationWhenContextIsNotServerRequest() {
        // given
        val context = Observation.Context()

        // when
        val observed = filter.test("custom.operation", context)

        // then
        assertTrue(observed)
    }
}
