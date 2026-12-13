package br.com.algawork.algafood

import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.SpringApplication
import org.springframework.context.ConfigurableApplicationContext
import kotlin.test.assertNotNull

@ExtendWith(MockKExtension::class)
class ApplicationTest {

    @MockK
    private lateinit var context: ConfigurableApplicationContext

    @AfterEach
    fun tearDown() {
        unmockkStatic(SpringApplication::class)
    }

    @Test
    @DisplayName("Deve iniciar o Spring com a classe da aplicação e os argumentos recebidos")
    fun shouldRunSpringApplicationWhenMainIsCalled() {
        // given
        mockkStatic(SpringApplication::class)
        every { SpringApplication.run(Application::class.java, *anyVararg<String>()) } returns context

        // when
        main(arrayOf("--server.port=0"))

        // then
        verify(exactly = 1) { SpringApplication.run(Application::class.java, "--server.port=0") }
    }

    @Test
    @DisplayName("Deve instanciar a classe da aplicação quando o construtor é chamado")
    fun shouldCreateInstanceWhenConstructorIsCalled() {
        // when
        val application = Application()

        // then
        assertNotNull(application)
    }
}
