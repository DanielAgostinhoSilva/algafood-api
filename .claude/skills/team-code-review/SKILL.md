---
name: team-code-review
description: >
  Use ao revisar um diff, pull request ou alterações staged neste repositório
  Kotlin/Spring Boot. Acionado por "revisar", "code review", "revisa meu PR",
  "revisa minhas alterações", "olha meu diff". Aplica o checklist do time:
  corretude, segurança (OWASP), camadas (layering), nomenclatura e cobertura
  de testes, e reporta os achados agrupados por severidade. NÃO use para
  escrever novas funcionalidades, gerar testes (use gen-tests), criar a
  estrutura de um novo serviço (use scaffold-service), ou revisar
  prosa/documentação.
allowed-tools: Read, Grep, Bash
---

# Code Review do Time

Revise alterações em Kotlin/Spring Boot seguindo os padrões do time. Seja
específico, cite `arquivo:linha` e nunca aprove em silêncio.

## Passo 0 — Carregar contexto (obrigatório)

Primeiro, leia `references/team_conventions.md`. Para qualquer alteração que
toque tratamento de entrada, autenticação, acesso a dados (JPA/JDBC) ou
chamadas externas, leia também `references/owasp_checklist.md` antes de
revisar.

## Passo 1 — Obter as alterações

Se o usuário indicou um caminho ou PR, revise isso. Caso contrário, colete o
diff staged:

```bash
bash ${CLAUDE_SKILL_DIR}/scripts/collect_diff.sh
```

Se o diff estiver vazio, diga isso e pare — não invente achados.

## Passo 2 — Revisar nesta ordem fixa

1. **Corretude & casos extremos** — `!!` que pode estourar
   `NullPointerException`, tipo de plataforma vindo de API Java tratado
   como não nulo, `Optional.get()` sem checagem na fronteira com Java,
   `.first()`/`.single()` em coleção possivelmente vazia
   (`NoSuchElementException`), `lateinit` acessado antes de inicializar,
   exceptions engolidas (`catch {}` vazio, `runCatching` descartado),
   recursos não fechados (faltando `.use { }`), `data class` usada como
   `@Entity`, `runBlocking` em thread de request/`GlobalScope`, condições de
   corrida em código concorrente.
2. **Segurança** — aplique `references/owasp_checklist.md` em qualquer
   entrada, autenticação, consultas (JPQL/SQL/JDBC) ou chamadas externas.
   Aponte injeção (inclusive via string template `"$param"` em query),
   validação ausente (inclusive anotação de Bean Validation sem `@field:`,
   que não valida nada), segredos no código, desserialização insegura.
3. **Camadas (layering)** — nenhuma regra de negócio em `@RestController`;
   nenhuma query JPQL/SQL ou acesso a dados em use case/service que
   deveria delegar para um repository; nenhuma dependência apontando para
   fora (domínio importando Spring/JPA, `application` importando
   `infra`). Todo adapter (API REST, persistência, clients, listeners) fica
   no pacote único `infra`
   (por tipo de adapter), nunca em `<feature>.infrastructure`/`<feature>.web`.
4. **Nomenclatura & legibilidade** — conforme `team_conventions.md`.
5. **Cobertura de testes** — aponte qualquer função pública nova, endpoint
   de controller ou use case/service sem teste correspondente
   (`*Test.kt` com JUnit 5 + MockK).

## Passo 3 — Formato de saída

Agrupe os achados por severidade. Para cada achado, informe `arquivo:linha`,
o problema em uma frase e uma correção sugerida e concreta.

```
## Code Review — <branch ou PR>

### 🔴 Bloqueador (N)
- src/main/kotlin/.../LoginController.kt:42 — Senha recebida comparada
  em texto puro com `==` contra o valor armazenado (sem hash e sem
  comparação em tempo constante). Use `passwordEncoder.matches(...)`.

### 🟡 Deveria corrigir (N)
- src/main/kotlin/.../OrderRepositoryAdapter.kt:88 — Query JPQL montada
  com string template (`"... where id = $id"`). Use parâmetro nomeado
  (`:id`) em um `@Query` parametrizado.

### ⚪ Nit (N)
- src/main/kotlin/.../DateUtils.kt:12 — `d2` não é claro; renomeie para
  `endDate`.

### ✅ Veredito
Bloqueadores devem ser resolvidos antes do merge. Se estiver limpo, diga
isso explicitamente.
```

Nunca termine sem um veredito explícito. Se não houver achados, afirme que a
alteração passa o checklist e explique por quê.
