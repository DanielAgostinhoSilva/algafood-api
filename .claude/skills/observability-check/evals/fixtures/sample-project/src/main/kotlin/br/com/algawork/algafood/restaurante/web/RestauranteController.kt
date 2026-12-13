package br.com.algawork.algafood.restaurante.web

import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping(path = ["/restaurantes"])
class RestauranteController {

    @GetMapping
    fun listar(): List<String> = emptyList()

    @PutMapping("/{id}/ativo")
    fun ativar(@PathVariable id: Long) = Unit

    @GetMapping(PATH_RELATORIO)
    fun relatorio(): String = ""

    companion object {
        const val PATH_RELATORIO = "/relatorio"
    }
}
