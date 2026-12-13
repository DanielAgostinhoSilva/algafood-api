# Otimização da description — medindo, não opinando

Objetivo: melhorar uma description MEDINDO, não opinando.

Contexto:
- Description atual:
  {{DESCRIPTION_ATUAL}}
- O que a skill faz:
  {{O_QUE_A_SKILL_FAZ}}
- Skills vizinhas (candidatas a confusão):
  {{SKILLS_VIZINHAS}}

PASSO 1 — Conjunto de teste (monte uma vez):
- 8 pedidos que DEVEM disparar (positivos, fraseados de formas variadas)
- 8 que NÃO devem: 4 da skill vizinha, 2 "quase-mas-não", 2 triviais
- 2 adversariais deliberadamente difíceis, escritos para tentar quebrar a
  description: 1 quase-positivo que ela poderia rejeitar por engano e 1
  quase-negativo que ela poderia aceitar por engano. Vão sempre para o
  held-out, nunca para o treino.
Do restante (16 itens), separe 60% para treino e 40% para teste (held-out).

PASSO 2 — Pontue a description ATUAL no conjunto de TREINO:
para cada pedido, decida SÓ pela description se a skill dispararia (SIM/NÃO).
Compare com o gabarito. Liste os ERROS: falso-positivo (disparou e não devia)
e falso-negativo (não disparou e devia).

PASSO 3 — Reestruture mirando os erros:
- falso-negativo → adicione gatilho / clareza no "quando usar"
- falso-positivo → aperte a fronteira / reforce o "NÃO use"
Mude só o necessário.

PASSO 4 — Repontue a nova versão nos MESMOS itens de treino.
Subiu → adota. Não subiu → descarta e tenta outro ajuste.
Repita até 3 iterações sem ganho, ou acerto total.

PASSO 5 — Só no fim, pontue a melhor versão no conjunto de TESTE held-out,
incluindo os 2 adversariais. Esse é o número honesto — evita "decorar" os
itens de treino. Um erro num adversarial NÃO é descartável só por ser
held-out: se algum dos dois falhar, volte ao PASSO 3 mirando esse erro
específico e repita (isso conta como uma nova iteração, respeitando o limite
de 3 sem ganho do PASSO 4).

Devolva: tabela iteração × score, a melhor description, e os casos ainda
errados no teste (destacando se são os adversariais).
