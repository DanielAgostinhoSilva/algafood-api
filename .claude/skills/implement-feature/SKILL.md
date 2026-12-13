---
name: implement-feature
description: >
  Use quando o usuário pedir para implementar uma feature nova por completo
  neste projeto Kotlin/Spring Boot, do domínio até a API, seguindo Clean
  Architecture + DDD. Orquestra o trabalho sem escrever código diretamente:
  planeja os arquivos de cada camada (domain, application, infrastructure,
  interface) e delega a produção de cada arquivo — com seu teste — à
  sub-skill da camada correspondente, na ordem da Regra de Dependência.
  Acionado por: "implementa a feature de cancelamento de pedido seguindo
  clean architecture", "cria essa funcionalidade do zero com DDD, do
  domínio ao endpoint", "monta o fluxo completo de assinatura: domínio, use
  case, repositório e controller", "implementa esse caso de uso de ponta a
  ponta, com testes", "preciso da feature de reembolso inteira seguindo a
  arquitetura em camadas", "orquestra a implementação dessa história".
  Sempre que um ponto de decisão arquitetural ficar ambíguo (fronteira de
  agregado, escolha de adapter, requisito faltando) ou uma sub-skill de
  camada não conseguir prosseguir, para o fluxo inteiro e pergunta ao
  usuário antes de continuar — nunca assume um default sozinho. NÃO use
  para criar ou alterar um único arquivo de uma única camada isolada (chame
  direto a sub-skill da camada: domain-layer, application-layer,
  infrastructure-layer ou interface-layer), para revisar um diff/PR já
  implementado (team-code-review), para gerar apenas o teste de uma classe
  já existente sem tocar produção (gen-tests, aliás chamada internamente por
  cada sub-skill de camada), nem para triagem de TODOs/FIXMEs
  (pendency-triage). Produz: um plano de arquivos por camada, os arquivos de
  produção e teste de cada camada da feature (via as sub-skills), e um
  relatório final com o que foi criado, o que passou nos testes e quais
  decisões ficaram pendentes para o usuário.
allowed-tools: Skill, Read, Grep, Bash, TaskCreate, TaskUpdate, AskUserQuestion
---

# Implementar Feature (Clean Architecture + DDD)

Orquestra a implementação completa de uma feature delegando cada camada a
uma sub-skill especializada. Esta skill **nunca escreve código de produção
ou de teste diretamente** — o papel dela é planejar, sequenciar, delegar e
parar o fluxo quando algo for ambíguo.

## Passo 0 — Carregar o contrato entre camadas (obrigatório)

Leia `references/clean-architecture-ddd.md` antes de planejar qualquer
coisa. Ele define a Regra de Dependência, a convenção de pacote por
feature/camada e a ordem fixa de execução
(`domain-layer` → `application-layer` → `infrastructure-layer` →
`interface-layer`).

## Passo 1 — Levantar a feature

A partir do pedido do usuário, identifique: o nome da feature/bounded
context, o(s) caso(s) de uso envolvido(s), as entidades/agregados
principais e as regras de negócio conhecidas. Se qualquer um desses pontos
estiver ambíguo ou faltando para começar o planejamento (ex.: não dá para
saber onde fica a fronteira do agregado, ou falta critério de aceite),
**pare aqui** e use `AskUserQuestion` — não adivinhe requisito de negócio.

## Passo 2 — Planejar os arquivos por camada

Monte a lista de arquivos a criar/alterar, agrupados por camada, seguindo
os "Blocos de construção por camada" de
`references/clean-architecture-ddd.md`. Para cada arquivo, registre: camada,
caminho de pacote esperado (`<feature>.domain`, `<feature>.application`,
`infra.<adapter>...` — ex.: `infra.persistence.model`, `infra.api.controller`) e
uma frase do que ele faz.

Crie uma task (`TaskCreate`) por arquivo do plano, uma por uma, para
acompanhar o progresso arquivo a arquivo pedido pelo usuário. Mostre o plano
completo antes de começar a executar.

## Passo 3 — Executar camada por camada, arquivo por arquivo

Siga a ordem fixa: `domain-layer` → `application-layer` →
`infrastructure-layer` → `interface-layer`. Dentro de cada camada, para
cada arquivo do plano:

1. Marque a task do arquivo como em andamento (`TaskUpdate`).
2. Invoque, via `Skill`, a sub-skill da camada correspondente
   (`domain-layer`, `application-layer`, `infrastructure-layer` ou
   `interface-layer`), passando: o nome da feature, o caminho de pacote
   esperado, o que o arquivo deve fazer, e — a partir da segunda camada em
   diante — os contratos (interfaces/assinaturas) já criados pelas camadas
   anteriores que este arquivo precisa consumir.
3. A sub-skill é responsável por produzir o arquivo de produção **e**
   garantir o teste dele (ela aplica suas próprias `references/` e decide
   como gerar o teste). Não escreva nem edite esse arquivo você mesmo.
4. Confira o resultado reportado pela sub-skill. Se ela sinalizar uma
   falha de decisão (ambiguidade que só o usuário resolve, ex.: qual
   tecnologia de persistência usar, como nomear um contrato que outra
   camada já depende), **pare o fluxo inteiro** — não pule para o próximo
   arquivo nem para a próxima camada — e use `AskUserQuestion`. Só retome
   depois da resposta, e só o arquivo em questão.
5. Marque a task como concluída (`TaskUpdate`) e siga para o próximo
   arquivo. Só avance para a próxima camada depois que todos os arquivos da
   camada atual estiverem concluídos.

## Passo 4 — Verificar a observabilidade da feature (obrigatório se houver endpoint)

Com todas as camadas concluídas, se a feature criou ou alterou algum
endpoint (`interface-layer`), invoque a skill `observability-check` uma
única vez, passando o nome da feature e a lista de endpoints. Ela confere a
instrumentação, cria o dashboard da feature (via `grafana-dashboard`) e o
`dev/<feature>.http` se faltarem, e valida o dado chegando ao LGTM. Se ela
apontar problema de instrumentação em código de produção, trate como item
de decisão (Passo 3, item 4): devolva à sub-skill da camada responsável e
só então rode a verificação de novo. Crie uma task para este passo no
plano (Passo 2).

## Passo 5 — Relatório final

Resuma, por camada: os arquivos criados/alterados e seus testes
correspondentes, as references aplicadas por cada sub-skill, o resultado
da `observability-check` (tabela por endpoint e URL do dashboard), e
qualquer decisão que ficou pendente ou foi resolvida com o usuário no meio
do caminho. Nunca encerre a skill em silêncio se alguma camada ficou
incompleta — diga explicitamente o que falta e por quê.