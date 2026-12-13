---
name: infrastructure-layer
description: >
  Use quando o usuário pedir para criar ou alterar um artefato da camada de
  infraestrutura (Clean Architecture + DDD) neste projeto Kotlin/Spring Boot:
  uma entidade JPA de persistência, o mapper domínio↔persistência, a
  implementação concreta de uma interface de Repository do domínio, um
  client de serviço externo que implementa uma porta da aplicação, ou
  configuração de framework específica da feature. Acionado por: "implementa
  o repository JPA de Pedido", "cria a entidade de persistência OrderJpaEntity
  e o mapper para o domínio", "implementa o adapter HTTP do gateway de
  pagamento", "cria a configuração do client REST desse serviço externo".
  Aplica `references/infrastructure-conventions.md` (é a única camada que
  pode importar Spring Data/JPA/HTTP client, nunca contém regra de negócio)
  e garante o teste do arquivo criado, delegando a geração do teste para
  `gen-tests`. NÃO use para implementar uma feature inteira do domínio até a
  API (use `implement-feature`, que orquestra as 4 camadas e chama esta
  skill internamente), para Entities/Value Objects/regras de negócio
  (`domain-layer`), para use cases/application services (`application-layer`),
  para controllers/DTOs de API (`interface-layer`), nem só para gerar o
  teste de uma classe de infraestrutura já existente sem mudar produção
  (`gen-tests` isolada). Produz: o arquivo de produção da camada de
  infraestrutura e seu teste correspondente, já validados por convenção e
  cobertura.
allowed-tools: Read, Grep, Write, Edit, Bash, Skill
---

# Camada de Infraestrutura (Adapters)

Produz um único artefato da camada de infraestrutura por vez, implementando
uma porta já declarada em `domain`/`application`, e garante o teste dele.
Nunca invente a assinatura da porta — se a interface que precisa ser
implementada ainda não existe, pare e sinalize em vez de criar uma versão
provisória divergente.

## Passo 0 — Carregar as convenções (obrigatório)

Leia `references/infrastructure-conventions.md` antes de escrever qualquer
coisa. Se a skill estiver sendo chamada por `implement-feature`, use o
pacote de destino (`infra.<tipo de adapter>.<tipo de classe>`, ex.:
`infra.persistence.model` — não existe `<feature>.infrastructure`) e a interface exata (porta)
já declarada nas camadas anteriores que este adapter precisa implementar.

## Passo 1 — Identificar o bloco de construção certo

Decida, pela tabela de `infrastructure-conventions.md`, se o pedido é uma
entidade de persistência, um mapper, uma implementação de repository, um
client externo ou configuração. Se a porta a implementar não estiver
definida em `domain`/`application`, ou se o pedido embutir uma regra de
negócio dentro do adapter (ex.: decidir se um pedido pode ser cancelado
dentro do repository), **pare e sinalize** — isso pertence a outra camada,
não deve ser resolvido aqui.

## Passo 2 — Escrever o arquivo de produção

Escreva a classe em `src/main/kotlin/br/com/algawork/algafood/infra/<adapter>/...`
(pacote conforme a tabela da seção "Pacote" de
`infrastructure-conventions.md`), com o nome prefixado pelo agregado
(`CozinhaJpaEntity`, `JpaCozinhaRepository`), aplicando `infrastructure-conventions.md`: implementa a interface do
domínio/aplicação exatamente como declarada, queries sempre parametrizadas,
sem lógica de negócio.

## Passo 3 — Garantir o teste do arquivo

Invoque a skill `gen-tests` apontando para o arquivo que acabou de criar.
Se o comportamento depender de fato do banco (ex.: uma `@Query`
customizada), sinalize isso no pedido a `gen-tests`/no relatório para que o
teste de integração fique separado dos unitários, como pede
`infrastructure-conventions.md`. Não escreva o teste manualmente fora desse
fluxo.

## Passo 4 — Reportar

Devolva: o caminho do arquivo criado, a porta que ele implementa, o
resultado do teste (via `gen-tests`), e qualquer coisa que ficou assumida
por falta de uma interface ainda não declarada em outra camada.