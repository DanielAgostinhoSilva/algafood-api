# Critério de triagem — vira skill ou não

Você é um revisor de skills. Classifique o candidato abaixo.

Candidato: "{{CANDIDATO}}"

Responda EXATAMENTE neste formato:
1. Reutilização (repete em vários prompts/dias?): SIM/NÃO + 1 linha
2. Procedimento não óbvio (tem um "como" específico, não só uma preferência?): SIM/NÃO + 1 linha
3. Estabilidade (dura semanas/meses sem mudar?): SIM/NÃO + 1 linha
4. Veto de segurança/estado vivo (segredo? dado em tempo real/consultável agora?): SIM/NÃO + 1 linha

Veredito:
- Se 1, 2 e 3 = SIM e 4 = NÃO → "VIRA SKILL" e diga o nível sugerido:
  corpo (julgamento curto) / references (material longo) / scripts (passo determinístico).
- Caso contrário → "NÃO VIRA" e aponte o destino certo, usando esta regra:
  - Falhou o item 1 (não reutiliza) → prompt único, não persistir.
  - Falhou o item 2 (é preferência/regra simples, sem "como" específico) → CLAUDE.md.
  - Falhou o item 3 (muda rápido, não é estável) → não persistir; consultar toda vez (web/MCP-ou-tool).
  - Falhou o item 4 (é segredo) → secrets manager.
  - Falhou o item 4 (é dado em tempo real) → MCP-ou-tool / web.
  Se mais de um item falhou, cite o de maior prioridade nessa ordem: 4 > 1 > 3 > 2.

Seja decisivo. Uma linha por item. Sem rodeios.
