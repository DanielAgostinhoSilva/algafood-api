# Geração da description — classificador, não documentação

Você escreve a `description` de uma skill — é um CLASSIFICADOR que decide se a
skill dispara, não documentação.

Entrada:
- O que a skill faz:
  {{O_QUE_FAZ}}
- O que ela produz:
  {{O_QUE_PRODUZ}}
- Skills vizinhas (candidatas a confusão):
  {{SKILLS_VIZINHAS}}

Gere a description na fórmula de 4 partes, em frase corrida (folded scalar),
≤ 1536 caracteres:
1. Quando usar
2. Gatilhos concretos entre aspas — 4 a 6 frases que um usuário REALMENTE
   digitaria
3. Quando NÃO usar → cite a skill vizinha pelo nome
4. O que produz

Regras: verbos de ação; nada de "helps with"/marketing; não repita o nome da
skill; gatilhos realistas. Devolva só o bloco YAML da description.
