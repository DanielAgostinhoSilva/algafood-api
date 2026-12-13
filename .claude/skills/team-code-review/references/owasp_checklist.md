# Checklist OWASP para Revisão (condensado) — Kotlin/Spring Boot

Carregado apenas quando a alteração toca tratamento de entrada, autenticação,
consultas a dados ou chamadas externas. Esta é a referência "pesada" que
justifica mantê-la fora do corpo do SKILL.md.

## A01 — Broken Access Control (Controle de Acesso Quebrado)
- Toda rota protegida verifica autorização, não só autenticação
  (`@PreAuthorize`, `@Secured`, `SecurityFilterChain`)?
- IDs de objetos são validados contra o usuário atual (sem IDOR)?
- Ações restritas a admin são controladas no backend, não só escondidas na
  UI?

## A02 — Cryptographic Failures (Falhas Criptográficas)
- Segredos lidos de variáveis de ambiente/secret manager, nunca hardcoded
  em `application.yml`/`application.properties` ou no código.
- Senhas com hash via `BCryptPasswordEncoder`/Argon2, nunca MD5/SHA1/texto
  puro.
- Comparação de segredos/tokens usa `MessageDigest.isEqual` ou
  `passwordEncoder.matches(...)`, nunca `==` (que em Kotlin é `equals`, não é
  tempo constante) ou `.equals()` simples em uma
  String sensível.
- TLS obrigatório em qualquer chamada externa (`RestClient`/`WebClient`/
  `RestTemplate`) que carregue credenciais.

## A03 — Injection (Injeção)
- Queries JPQL/SQL parametrizadas (`@Param`, `?1`, named params) — nunca
  concatenação/string template (`"... $param"`) de entrada do usuário em `@Query` ou
  `JdbcTemplate`.
- Chamadas a `ProcessBuilder`/`Runtime.getRuntime().exec(...)` evitam interpolar entrada
  do usuário sem sanitização.
- Parsers XML configurados contra XXE (`disallow-doctype-decl`,
  `FEATURE_SECURE_PROCESSING` habilitado).
- Saída codificada para o destino (HTML, URL, shell) para prevenir XSS.

## A04 — Insecure Design (Design Inseguro)
- Rate limiting em endpoints de autenticação e endpoints custosos.
- Validação no servidor de toda entrada do cliente (`@Valid` + Bean
  Validation), nunca confiar apenas em validação do frontend.

## A05 — Security Misconfiguration (Configuração Incorreta de Segurança)
- Nenhum stack trace verboso ou erro interno exposto ao cliente
  (`server.error.include-stacktrace=never`, `@ControllerAdvice` trata erros).
- CORS não configurado como `*` para endpoints com credenciais
  (`allowCredentials(true)` + `allowedOrigins("*")` é inválido e perigoso).
- Headers de segurança presentes (defaults do Spring Security ou
  equivalente).

## A08 — Software & Data Integrity (Integridade de Software e Dados)
- Nenhuma desserialização Java nativa (`ObjectInputStream`) de fonte não
  confiável; cuidado com desserialização polimórfica do Jackson
  (`@JsonTypeInfo` sem allowlist de tipos permitidos).

## A09 — Logging & Monitoring (Logging & Monitoramento)
- Falhas de autenticação e negações de controle de acesso são logadas.
- Logs NÃO contêm senhas, tokens ou PII completo.

## Sinais de alerta rápidos (alvos de grep)
- `==` comparando senha/token em texto puro, `Runtime.exec(`, `ProcessBuilder(`,
  concatenação ou string template dentro de uma query (`"SELECT ... " + `, `"... WHERE id = $id"`,
  `"FROM ... WHERE " + `), segredo sendo logado (`log.info(...password...)`),
  `.allowedOrigins("*")` junto de `.allowCredentials(true)`, `apiKey =`,
  `password =`, `secret =` hardcoded no código ou em arquivos de
  configuração versionados.
