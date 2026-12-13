---
name: interface-layer
description: >
  Use quando o usuário pedir para criar ou alterar um artefato da camada de
  interface/apresentação (Clean Architecture + DDD) neste projeto
  Kotlin/Spring Boot: um `@RestController`, um DTO de request/response, o
  mapper entre DTO e Command/Result da aplicação, ou o
  `@ControllerAdvice`/`@ExceptionHandler` que traduz exceptions de
  domínio/aplicação em resposta HTTP no formato do modelo `Problem` do
  projeto (RFC 7807 + status/timestamp/type/title/detail/userMessage/objects).
  Acionado por: "cria o endpoint REST de cancelar pedido", "implementa o
  controller que chama esse use case", "cria o DTO de request e response
  desse endpoint", "adiciona o exception handler pra essa exception de
  domínio virar 409", "expõe esse caso de uso como API". Aplica
  `references/interface-conventions.md` (controller sem regra de negócio,
  sem acesso a dados, pacote `infra.api` — nunca `interface`, palavra
  reservada em Kotlin; toda resposta de erro é um `Problem` compartilhado
  (`infra.api.exceptionhandler.Problem`), nunca um `Map`/DTO de erro
  ad-hoc por feature) e
  garante o teste do arquivo
  criado, delegando a geração do teste para `gen-tests`. NÃO use para
  implementar uma feature inteira do domínio até a API (use
  `implement-feature`, que orquestra as 4 camadas e chama esta skill
  internamente), para Entities/Value Objects/regras de negócio
  (`domain-layer`), para use cases/application services
  (`application-layer`), para repositories/adapters/persistência
  (`infrastructure-layer`), nem só para gerar o teste de um controller já
  existente sem mudar produção (`gen-tests` isolada). Produz: o arquivo de
  produção da camada de interface e seu teste correspondente, já validados
  por convenção e cobertura.
allowed-tools: Read, Grep, Write, Edit, Bash, Skill
---

# Camada de Interface (API)

Produz um único artefato da camada de interface/apresentação por vez,
chamando exatamente um Use Case da camada de aplicação, e garante o teste
dele. Nunca acessa repository, Entity de domínio ou entidade JPA
diretamente.

## Passo 0 — Carregar as convenções (obrigatório)

Leia `references/interface-conventions.md` antes de escrever qualquer
coisa. Se a skill estiver sendo chamada por `implement-feature`, use o
pacote de destino (`infra.api.controller`, `infra.api.model`,
`infra.api.mapper` ou `infra.api.exceptionhandler` — nunca `interface`) e a assinatura
exata do Use Case/Command/Result já criados na camada de aplicação.

## Passo 1 — Identificar o bloco de construção certo

Decida, pela tabela de `interface-conventions.md`, se o pedido é um
Controller, um DTO, um mapper ou um exception handler. Se o Use Case que o
controller precisa chamar ainda não existe na camada de aplicação, ou se o
pedido embutir regra de negócio no controller (ex.: decidir se o pedido
pode ser cancelado antes de chamar o use case), **pare e sinalize** — isso
pertence a outra camada.

## Passo 2 — Escrever o arquivo de produção

Escreva a classe/data class em `src/main/kotlin/br/com/algawork/algafood/infra/api/...`
(subpacote conforme a tabela "Pacote" de `interface-conventions.md`, nome
prefixado pelo agregado) aplicando
`interface-conventions.md`: parse/validação de entrada, chamada a um único
Use Case, mapeamento do Result para o DTO de resposta, sem lógica de
negócio. Se o arquivo for um exception handler, a resposta de erro usa o
modelo `Problem` compartilhado (criando-o em `infra.api.exceptionhandler` se ainda não
existir) — ver a seção "Formato de erro" de `interface-conventions.md`.

## Passo 3 — Garantir o teste do arquivo

Invoque a skill `gen-tests` apontando para o arquivo que acabou de criar,
mockando o Use Case com MockK (controller via MockMvc standalone, sem
`@WebMvcTest`), para que o teste siga os padrões do time. Não escreva o teste
manualmente fora desse fluxo.

## Passo 4 — Garantir a observabilidade do endpoint

Se o arquivo criado/alterado é um Controller (endpoint novo ou rota
alterada) **e esta skill foi chamada diretamente** (não por
`implement-feature`), invoque a skill `observability-check` informando a
feature e os endpoints tocados. Dentro de `implement-feature` não invoque
aqui — ela roda a verificação uma vez, no fim da feature, com todos os
endpoints. DTOs, mappers e exception handlers não disparam este passo
sozinhos (o handler muda status HTTP: mencione no relatório para a
verificação da feature considerar).

## Passo 5 — Reportar

Devolva: o caminho do arquivo criado, o Use Case que ele chama, o resultado
do teste (via `gen-tests`), o resultado da `observability-check` (quando
rodou no Passo 4), e qualquer dependência de um Use Case ainda não
existente que ficou assumida como contrato.