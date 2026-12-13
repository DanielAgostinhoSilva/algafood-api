---
name: skill-triage
description: >
  Use quando o usuário pedir para criar, propor ou avaliar uma nova skill do
  Claude Code neste repositório — decide se o pedido de fato deve virar skill
  antes de qualquer arquivo ser criado. Aciona em: "cria uma skill pra isso",
  "isso deveria virar uma skill?", "quero uma skill que faça X", "transforma
  esse prompt em skill", "vale a pena ter uma skill pra Y", "monta uma skill
  de Z pra mim". NÃO use para editar, revisar ou depurar uma skill que já
  existe (edite o SKILL.md diretamente) nem para executar o conteúdo de uma
  skill já criada (invoque a skill em questão pelo nome). Produz: o veredito
  da triagem (VIRA SKILL / NÃO VIRA + destino certo) e, quando aprovado, a
  description otimizada com tabela de score por iteração e o arquivo
  `.claude/skills/<nome>/SKILL.md` criado, mediante confirmação do nome.
allowed-tools: Read, Write, Bash, Grep, Glob, AskUserQuestion
---

# Triagem de skill

Decide se um pedido do usuário deve virar uma skill nova, e só então gera a
description e cria o arquivo. Nunca pule direto para criar o arquivo sem
antes rodar a triagem — o objetivo é evitar skills desnecessárias (ruído que
compete por atenção com as skills que já disparam corretamente).

## Passo 1 — Levantar o candidato

A partir do pedido do usuário, identifique:
- **O que a skill faz** (o procedimento/ação)
- **O que ela produz** (a saída esperada)

Se algum dos dois não estiver claro pela conversa, pergunte objetivamente
com `AskUserQuestion` em vez de assumir — a triagem e a description dependem
disso.

## Passo 2 — Rodar a triagem

Siga `references/01-decide-skill.md`, substituindo `{{CANDIDATO}}` por uma
frase curta descrevendo o que a skill faria.

- Se o veredito for **NÃO VIRA**: pare aqui. Reporte o veredito, os 4
  critérios e o destino certo (CLAUDE.md, prompt único, MCP-ou-tool/web ou
  secrets manager). Não crie nenhum arquivo.
- Se o veredito for **VIRA SKILL**: siga para o Passo 3, levando o nível
  sugerido (corpo / references / scripts).

## Passo 3 — Mapear skills vizinhas

Antes de gerar a description, mapeie AMBOS os escopos — pular o pessoal é o
erro mais comum aqui, porque o candidato costuma colidir com uma skill
global (ex.: `code-review`, `dataviz`) que não aparece no grep do projeto:

```bash
grep -l '^name:' .claude/skills/*/SKILL.md 2>/dev/null
grep -l '^name:' ~/.claude/skills/*/SKILL.md 2>/dev/null
```

Some a isso a lista de skills disponíveis que já aparece no seu contexto de
sistema nesta sessão (inclui skills pessoais/globais que talvez não tenham
arquivo local acessível). Leia o campo `description` de cada skill vizinha
que atue em domínio próximo ao candidato (mesma linguagem, mesmo tipo de
tarefa — commit, review, testes, etc). Essas são as skills que a nova
description precisa excluir explicitamente no "quando NÃO usar".

## Passo 4 — Gerar a description

Siga `references/02-decide-description.md`, preenchendo `{{O_QUE_FAZ}}`,
`{{O_QUE_PRODUZ}}` e `{{SKILLS_VIZINHAS}}` (nomes reais encontrados no Passo
3). Guarde o resultado como a description candidata (v0).

## Passo 5 — Otimizar a description

Siga `references/03-optimize-description.md` usando a v0 como
`{{DESCRIPTION_ATUAL}}`. Antes de montar o conjunto de teste "normal", escreva
2 casos adversariais deliberadamente difíceis (um quase-positivo que a
description poderia rejeitar por engano, um quase-negativo que ela poderia
aceitar por engano) e inclua-os no held-out — quem escreve a description não
pode ser a única cabeça validando se ela é boa. Rode as iterações e reporte
a tabela iteração × score. "Acerto total" só conta se os 2 adversariais
também passarem; se algum deles falhar, trate como erro normal e ajuste
(volta ao Passo 3/reestruture), mesmo que o resto do treino já batesse 100%.
Pare em acerto total (incluindo os adversariais) ou em 3 iterações sem
ganho no treino. Ao final, pontue no held-out — esse é o número que vai
para o relatório.

## Passo 6 — Confirmar nome, escopo e se cria agora (obrigatório)

Sempre use `AskUserQuestion` para confirmar, mesmo quando parecer óbvio pelo
pedido — este passo nunca é pulado. Pergunte:
- Nome da skill em kebab-case (deve bater com o nome do diretório)
- Escopo: skill do projeto (`.claude/skills/<nome>/`) ou pessoal
  (`~/.claude/skills/<nome>/`)
- Criar o arquivo agora, ou só aprovar o veredito e a description e parar
  por aqui (o usuário revisa e pede a criação depois)

Se a resposta for "só aprovar": pule o Passo 7, vá direto para o Passo 8 e
reporte o veredito + description como resultado final, deixando claro que
nenhum arquivo foi criado.

Se a resposta for "criar agora": verifique que o diretório ainda não existe
antes de criar — nunca sobrescreva uma skill existente sem avisar. Se o
nome colidir com uma skill de outro escopo (ex.: já existe uma pessoal com o
mesmo nome de uma nova de projeto), avise o usuário sobre a ambiguidade
antes de criar.

## Passo 7 — Criar o arquivo (só se o Passo 6 confirmou "criar agora")

Crie `<escopo>/<nome>/SKILL.md` com:

```yaml
---
name: <nome>
description: >
  <description otimizada do Passo 5>
allowed-tools: <ferramentas mínimas necessárias ao procedimento>
---
```

seguido de um corpo com passos numerados cobrindo o procedimento descrito
pelo usuário no Passo 1. Se o nível sugerido no Passo 2 for `references` ou
`scripts`, crie as subpastas correspondentes e referencie-as via
`${CLAUDE_SKILL_DIR}` (veja `.claude/skills/team-code-review/` como
exemplo). Não invente passos que o usuário não descreveu — se faltar
detalhe do procedimento, pergunte antes de escrever o corpo.

## Passo 8 — Reportar

Devolva ao usuário, nesta ordem: o veredito da triagem, a tabela de score da
otimização, a description final, e o caminho do arquivo criado — ou, se o
Passo 6 optou por só aprovar, diga isso explicitamente em vez do caminho do
arquivo.
