---
name: application-layer
description: >
  Use quando o usuário pedir para criar ou alterar um artefato da camada de
  aplicação (Clean Architecture + DDD) neste projeto Kotlin/Spring Boot: um
  Use Case (orquestra só dentro da própria feature), um Service que
  orquestra use cases de duas ou mais features/bounded contexts diferentes
  (ex.: um fluxo de compra que precisa de produto + pessoa + financeiro),
  um Command/Query de entrada, um Result de saída, ou uma porta adicional
  que o use case precisa (ex.: gateway de pagamento, envio de e-mail) —
  sempre sem regra de negócio própria. Acionado por: "cria o use case de
  cancelar pedido", "cria o service que orquestra registrar produto,
  cadastrar pessoa e cobrar no financeiro", "implementa o processo que
  chama use cases de contexts diferentes pra atender essa compra", "define
  o command de entrada do caso de uso de reembolso", "cria a porta de
  PaymentGateway que o use case de pagamento vai usar", "implementa o caso
  de uso que carrega o pedido, aplica o desconto e salva". Aplica
  `references/application-conventions.md` (dependência só de `domain`
  para Use Case; um Service de orquestração cross-context depende das
  `application` de outras features, nunca do `domain`/`infrastructure`
  delas; sem regra de negócio própria; sem Spring Data/HTTP direto) e
  garante o
  teste unitário do arquivo criado, delegando a geração do teste para
  `gen-tests`. NÃO use para implementar uma feature inteira do domínio até
  a API (use `implement-feature`, que orquestra as 4 camadas e chama esta
  skill internamente), para Entities/Value Objects/regras de negócio
  (`domain-layer`), para implementações de repository/adapters de
  persistência/clients externos (`infrastructure-layer`), para
  controllers/DTOs de API (`interface-layer`), nem só para gerar o teste de
  um use case já existente sem mudar produção (`gen-tests` isolada).
  Produz: o arquivo de produção da camada de aplicação e seu teste unitário
  correspondente, já validados por convenção e cobertura.
allowed-tools: Read, Grep, Write, Edit, Bash, Skill
---

# Camada de Aplicação (Use Cases)

Produz um único artefato da camada de aplicação por vez, sem regra de
negócio própria, e garante o teste dele. Se o pedido depender de portas que
ainda não existem no domínio, ou de adapters que ainda não existem em
`infrastructure`, assuma apenas a assinatura da interface necessária e
sinalize a dependência no relatório final — não implemente a porta nem o
adapter aqui.

## Passo 0 — Carregar as convenções (obrigatório)

Leia `references/application-conventions.md` antes de escrever qualquer
coisa. Se a skill estiver sendo chamada por `implement-feature`, use o
pacote de destino (`<feature>.application`) e as interfaces de domínio já
criadas na camada anterior.

## Passo 1 — Identificar o bloco de construção certo

Decida, pela tabela de `application-conventions.md`, se o pedido é um Use
Case, um Service (orquestrador entre bounded contexts), um Command/Query,
um Result ou uma porta adicional. O critério entre Use Case e Service é o
número de features envolvidas: orquestra só dentro da própria feature →
`XxxUseCase`; precisa chamar use cases de duas ou mais features diferentes
para cumprir o fluxo → `XxxService` (ver "Orquestração entre bounded
contexts" em `references/clean-architecture-ddd.md` da skill
`implement-feature`, inclusive a nota sobre quando isso vira saga). Se o
pedido descrever regra de negócio (validação de invariante, decisão
baseada só em estado de um agregado) em vez de orquestração, isso pertence
a `domain-layer`, não aqui — **pare e sinalize** em vez de implementar a
regra dentro do use case/service. Se não estiver claro qual porta de
repository (ou qual use case de outra feature) a classe deveria depender,
pare e sinalize a dependência faltante.

## Passo 2 — Escrever o arquivo de produção

Escreva a classe/data class em `src/main/kotlin/.../<feature>/application/...`
aplicando `application-conventions.md`: um método público de entrada,
orquestração via portas do domínio, nenhuma anotação/import de
`infrastructure` ou `web`.

## Passo 3 — Garantir o teste do arquivo

Invoque a skill `gen-tests` apontando para o arquivo que acabou de criar,
mockando as portas envolvidas, para que o teste siga os padrões do time.
Não escreva o teste manualmente fora desse fluxo.

## Passo 4 — Reportar

Devolva: o caminho do arquivo criado, o bloco de construção escolhido e por
quê, o resultado do teste (via `gen-tests`), e qualquer porta/dependência de
outra camada que ficou assumida como contrato (ex.: "assume que
`infrastructure` vai implementar `PaymentGateway`").