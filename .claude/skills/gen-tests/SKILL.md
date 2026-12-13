---
name: gen-tests
description: >
  Use quando o usuário pedir para gerar, criar ou completar testes unitários
  de classes Kotlin neste projeto, incluindo identificar quais classes ainda
  não têm teste e validar se a cobertura resultante atende ao padrão.
  Acionado por: "gera os testes unitários dessa classe", "cria teste
  unitário para X", "quais classes não têm teste?", "preciso de cobertura de
  teste completa", "roda a cobertura e me diz o que falta", "gerar testes
  seguindo os padrões do time". Identifica via script os arquivos sem teste
  unitário, gera os testes seguindo os padrões de boas práticas documentados
  (nomenclatura em inglês, @DisplayName em português, Given/When/Then,
  isolamento com MockK, asserções kotlin.test) e, ao final, roda dois
  scripts de checagem determinística: convenções de teste e cobertura
  (JaCoCo via Gradle, exigindo 100% de linha/instrução e mínimo de 90% para
  branch e demais métricas). NÃO use apenas para avaliar a cobertura de
  testes de um PR/diff já existente sem gerar novos testes, nem para revisar
  corretude/segurança/layering de um diff (isso é team-code-review), nem
  para triagem de TODOs/FIXMEs (pendency-triage), nem para revisão de
  segurança isolada (security-review). Produz: os arquivos de teste
  unitário criados/atualizados e um relatório indicando se a cobertura
  mínima foi atingida, com o que falta caso não.
allowed-tools: Read, Grep, Write, Edit, Bash
---

# Geração de Testes Unitários

Gera testes unitários para classes Kotlin deste projeto seguindo os padrões
do time, e valida ao final — **por script, nunca só por leitura visual** —
que o resultado bate dois padrões: convenção de teste (nomenclatura,
`@DisplayName`, Given/When/Then, MockK) e cobertura (**100% de
LINE/INSTRUCTION**, **mínimo de 90% para BRANCH e demais métricas**:
METHOD, CLASS, COMPLEXITY). As regras de cobertura estão configuradas no
`build.gradle.kts` via plugin `jacoco` do Gradle (task
`jacocoTestCoverageVerification`); as regras de convenção estão em
`scripts/check-test-conventions.sh`. Nenhuma das duas checagens é opcional,
e nenhuma é feita "de olho": ambas rodam via script e têm exit code 0/1.

## Passo 0 — Carregar os padrões (obrigatório)

Leia `references/best-practices.md` antes de escrever qualquer teste.
Ele define nomenclatura, isolamento (MockK, sem contexto Spring), o que
cobrir por comportamento (caminho feliz, branches, bordas, exceptions) e o
que **não** vale a pena testar (`data class` sem lógica, propriedades
simples, interfaces sem default).

Em seguida, leia `references/example-test-ok.md` e
`references/example-test-not-ok.md` — mostram lado a lado um teste que
segue cada regra e um que as viola, com o motivo de cada violação. Use-os
como referência concreta ao gerar e ao revisar os testes do Passo 2.

## Passo 1 — Identificar arquivos sem teste

Se o usuário já indicou a classe alvo, pule para o Passo 2 com ela. Caso
contrário, rode o script de varredura para descobrir o que falta:

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/find-untested-classes.sh [módulo]
```

A saída é uma lista de arquivos `.kt` em `src/main/kotlin` sem
`ArquivoTest.kt`/`ArquivoTests.kt` correspondente em `src/test/kotlin`,
marcados com o tipo da declaração principal (`[class]`, `[data class]`,
`[file]` etc.). Se vier vazia, informe que todos os arquivos já têm teste
e pare — não invente lacunas.

Antes de gerar teste para cada arquivo da lista, leia-o com `Read` e
avalie contra a seção "O que não gerar" de `best-practices.md`: pule
`data class` sem lógica e interfaces/enums sem comportamento, explicando
por quê.

## Passo 2 — Gerar os testes

Para cada arquivo elegível, escreva `src/test/kotlin/.../<Arquivo>Test.kt`
aplicando `references/best-practices.md`. Cubra caminho feliz, cada branch
de decisão (inclusive `?.`/`?:`), bordas e exceptions esperadas — não
apenas uma chamada de fachada para "pintar a linha".

## Passo 3 — Verificar convenções (determinístico)

Antes de rodar build ou cobertura, rode o lint de convenções nos arquivos
de teste que você acabou de escrever/alterar:

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/check-test-conventions.sh [módulo] [arquivo.kt ...]
```

Passando os caminhos dos `*Test.kt` que você tocou neste passo, ou sem
argumentos para varrer todo `src/test/kotlin`. O script confere, por texto
— não por opinião — cada `@Test`: presença de `@DisplayName`, nome da
função começando com `should` (camelCase, sem crases), comentários
`// when`/`// then` no corpo; e por arquivo: ausência de `@SpringBootTest`,
de mock inline (`mockk<...>()`), de Mockito e de fakes manuais
(`object : Interface { override ... }`).

Exit code `0` = nenhuma violação. Exit code `1` = a saída lista
`arquivo:linha: descrição` de cada violação — corrija o teste
correspondente e rode de novo até sair limpo. Não avance para o Passo 4 com
violações pendentes.

## Passo 4 — Verificar cobertura

Com as convenções limpas, rode a verificação de cobertura:

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/check-coverage.sh [módulo]
```

O script roda `./gradlew test jacocoTestReport jacocoTestCoverageVerification`
e imprime:
- as classes abaixo do padrão (INSTRUCTION < 100%, LINE < 100% ou
  BRANCH < 90%), com os números de cada uma — top-level functions aparecem
  como `<Arquivo>Kt` (ex.: `ApplicationKt` para o `main`);
- os totais do módulo por métrica;
- o veredito final (`RESULTADO: ... dentro do padrão` ou `... ABAIXO do
  padrão`), refletindo o exit code do build.

Se o script falhar, **não pare aqui**, mas também não assuma
automaticamente que "falta teste": para cada branch/instrução ainda sem
cobertura, primeiro pergunte se existe algum input, via API pública da
classe, capaz de exercitá-lo.
- Se existir → volte ao Passo 2 e escreva o teste que falta (branch,
  borda, exception).
- Se **não existir nenhuma combinação de input capaz de alcançar aquele
  branch** → é código morto, não lacuna de teste. Siga a seção "Quando mais
  teste não resolve" de `references/best-practices.md`: ajuste a classe de
  produção para remover o trecho inalcançável (ou torne a defesa
  explícita, se for genuinamente necessária) em vez de insistir em mais
  testes que nunca vão fechar aquele número.

Repita Passo 2 → Passo 3 → Passo 4 quantas vezes forem necessárias — os
dois scripts, não a leitura do código, são quem decide se o teste está
pronto. Se você alterar a classe de produção neste passo, rode o Passo 3 de
novo nos testes afetados antes de repetir o Passo 4.

## Passo 5 — Relatório final

Ao terminar, resuma para o usuário:
- quais arquivos ganharam teste novo (ou foram completados);
- quais foram pulados e por quê (`data class` sem lógica etc.);
- o resultado do lint de convenções (Passo 3) e da cobertura (Passo 4).

Nunca encerre a skill com o lint de convenções ou o build de cobertura
falhando sem avisar explicitamente o usuário e listar o que ainda falta.
