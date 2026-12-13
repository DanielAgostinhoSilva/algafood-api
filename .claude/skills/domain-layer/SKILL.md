---
name: domain-layer
description: >
  Use quando o usuário pedir para criar ou alterar um artefato da camada de
  domínio (Clean Architecture + DDD) neste projeto Kotlin/Spring Boot: uma
  Entity, Value Object, Aggregate, Domain Service, Domain Event, a interface
  de Repository (porta) ou uma exception de domínio — sem nenhuma
  dependência de framework. Acionado por: "cria a entidade de domínio
  Order", "implementa o value object Money com as invariantes de valor
  positivo e moeda", "define a interface do repositório de Pedido no
  domínio", "cria o agregado de Assinatura com as regras de renovação",
  "adiciona um domain event de PedidoCancelado", "implementa essa exception
  de domínio para pedido já cancelado". Aplica
  `references/domain-conventions.md` (invariantes, imutabilidade, ausência
  de anotações Spring/JPA) e garante o teste unitário do arquivo criado,
  delegando a geração do teste para `gen-tests`. NÃO use para implementar
  uma feature inteira do domínio até a API (use `implement-feature`, que
  orquestra as 4 camadas e chama esta skill internamente), para use
  cases/application services (`application-layer`), para adapters de
  persistência/JPA ou clients externos (`infrastructure-layer`), para
  controllers/DTOs de API (`interface-layer`), nem só para gerar o teste de
  uma classe de domínio já existente sem mudar produção (`gen-tests`
  isolada). Produz: o arquivo de produção da camada de domínio e seu teste
  unitário correspondente, já validados por convenção e cobertura.
allowed-tools: Read, Grep, Write, Edit, Bash, Skill
---

# Camada de Domínio (DDD)

Produz um único artefato da camada de domínio por vez, sem framework, e
garante o teste dele. Não decide o design de outras camadas — se o pedido
depender de algo que ainda não existe em `application`/`infrastructure`,
assuma apenas a forma da porta/contrato que o domínio expõe (ex.: a
assinatura da interface de Repository) e sinalize a dependência no
relatório final.

## Passo 0 — Carregar as convenções (obrigatório)

Leia `references/domain-conventions.md` antes de escrever qualquer coisa.
Se a skill estiver sendo chamada por `implement-feature`, leia também o
pacote de destino (`<feature>.domain`) e o contexto do agregado que veio
junto do pedido.

## Passo 1 — Identificar o bloco de construção certo

A partir do pedido, decida qual bloco da tabela de
`domain-conventions.md` se aplica (Entity, Value Object, Aggregate, Domain
Service, Domain Event, Repository, Exception). Se o pedido descrever uma
regra de negócio que parece pertencer a outra camada (ex.: orquestra
múltiplos agregados diferentes e depende de I/O — isso é
`application-layer`, não domínio), ou se a fronteira do agregado for
ambígua (não dá pra saber quem é a raiz), **pare e responda isso
explicitamente** para quem chamou a skill em vez de decidir sozinho um
design de fronteira que pode quebrar invariantes depois.

## Passo 2 — Escrever o arquivo de produção

Escreva a classe/data class em `src/main/kotlin/.../<feature>/domain/...`
aplicando `domain-conventions.md`: invariantes validadas no
construtor/factory, imutabilidade onde for Value Object, métodos de negócio
com nome de intenção (não setters genéricos).

## Passo 3 — Garantir o teste do arquivo

Invoque a skill `gen-tests` apontando para o arquivo que acabou de criar,
para que o teste siga os padrões do time (nomenclatura, `@DisplayName`,
Given/When/Then, convenção e cobertura verificadas por script). Não escreva
o teste manualmente fora desse fluxo.

## Passo 4 — Reportar

Devolva: o caminho do arquivo criado, o bloco de construção escolhido e por
quê, o resultado do teste (via `gen-tests`), e qualquer dependência de
outra camada que ficou assumida como contrato (ex.: "assume que
`application` vai chamar `PedidoRepository.save`").