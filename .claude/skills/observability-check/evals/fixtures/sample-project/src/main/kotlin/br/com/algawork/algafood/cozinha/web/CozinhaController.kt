package br.com.algawork.algafood.cozinha.web

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/cozinhas")
class CozinhaController {

    @GetMapping
    fun listar(): List<String> = emptyList()

    @GetMapping("/{id}")
    fun buscar(@PathVariable id: Long): String = "cozinha $id"

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun adicionar(@RequestBody nome: String): String = nome

    @DeleteMapping(value = ["/{id}"])
    fun remover(@PathVariable id: Long) = Unit
}
