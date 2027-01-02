# Progresso LLSMP

## 2026-12-30

### Aplicado no servidor (datapack `laglegal-mobs`)
- Nerf de XP base dos mobs: ~45% (ex.: zumbi 5->3, esqueleto 7->4, enderman 12->7, warden 300->165, wither 500->275, ender dragon 800->440).
- Bônus de elite: 60 -> 20 XP.
- Bosses vanilla (warden/wither/ender_dragon): XP cheio apenas 2x por dia por jogador; 3ª+ kill no dia = 20% da base. Contador diário reseta a cada 24000 ticks.

Arquivos alterados no datapack:
- `data/laglegal_mobs/function/xp/kill/*.mcfunction`
- `data/laglegal_mobs/function/xp/elite.mcfunction`
- `data/laglegal_mobs/function/xp/rest_tick.mcfunction`
- `data/laglegal_mobs/function/load.mcfunction`

### Aplicado no servidor (LagLegalMastery.jar - patch)
- `/kitmaestria <jogador> [1-5]`
  - 1 = nível 10 (ferro)
  - 2 = nível 20 (ferro + maestria parcial)
  - 3 = nível 30 (diamante)
  - 4 = nível 40 (diamante full)
  - 5 = nível 50 (netherite full)
- Kits incluem comida, golden apples e enchanted golden apples (quantidade melhora por nível).
- Backup do jar antes do patch: `LagLegalMastery.jar.before-kit-levels-20261230-115036.jar` (Temp/opencode).

### Aplicado no servidor (datapack/NPC)
- Mercador de fragmentos atualizado com itens especiais (encantos + maestria), incluindo lança.

### LLSMP-Core
- v0.1.0: base do plugin + recompensa de XP vanilla para boss de arena (`ll.raidboss`) com limite 2x/dia.
- v0.2.0: armas únicas por boss, drop configurável, comando `/llsmp giveweapon`, pesca lava/void MVP, correção de XP duplicado (`setDroppedExp(0)`).

## Pendente (escopo do prompt "Atualizações no servidor")
- Pesca: refinar mecânica visual/partículas e tabelas de loot.
- XP vanilla ao terminar horda/fase do Hush e recompensas equivalentes.
- Reworks completos dos 7 bosses de arena (fases por terço de vida, 2 habilidades por fase 2/3, mecânicas específicas).
- Armas únicas: efeitos especiais mais profundos por boss.
- Arenas temáticas por boss + skybox visual (schematics).
- Música por boss sem copyright (resource pack de sons recomendado).
- Modo Hora do Hush completo (NPC/menu, 1-6 jogadores, coliseu, hordas, 7 bosses, fase infinita, recompensas finais).
- Bosses novos do Hush: King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, Craken da Luz.
- Hooks de textura/aparência por fase (para resource pack futuro).
- Documentação final/wiki.

- v0.4.0 (primeira passagem do BossDirector):
  - Detecção de boss de arena (ll.raidboss) e fases por 1/3 da vida (títulos/sons).
  - Golias: fase 2 armadura/espada de ferro por nível; fase 3 evento \"PROTEJA OS VILLAGERS\" (nomes aleatórios), zumbis extras, zumbi alfa se villagers morrerem.
  - Rei Esqueleto: fase 2 \"momento enlouquecer\" (rajada circular de flechas + movimento errático); fase 3 alterna arco/espada netherite e invoca esqueletos.
  - Rainha Aranha: fase 2 teias nos jogadores; fase 3 salto/levitação e chuva de poções de veneno; aranhas minion deixam teia ao morrer.
  - Devorador: fase 2 cargas com trilha de partículas vermelhas (3x) e atordoamento ao final; fase 3 6 cargas mais rápidas + onda de invasores.
  - Lorde das Cinzas: intro com falas, subordinado (wither skeleton equipado), sequência de trava/dano até meio coração/cura/liberação; fase 2 transformação progressiva do chão + wither skulls; fase 3 armadura/espada netherite e mais velocidade.
  - Arquimago/Disciplo do I8: teleporte + invocações; fase 2 pentagrama + animais reforçados; fase 3 ciclo de escudo com 3 cristais do End para quebrar.
  - The Abyss: dano base nerfado, efeito de \"medo\"/heartbeat; fase 2 escuridão + \"AGACHE-SE\" + relíquia para pegar + punição controlada para quem não agacha; fase 3 rajadas sônicas direcionais e rajadas do chão marcadas.
  - Limitação: sem código-fonte do LagLegalMastery, habilidades internas originais (ex.: explosão) não foram removidas no código original; o diretor adiciona mecânicas por cima.
- v0.5.0 (MVP Hora do Hush):
  - /llsmp hush join|leave|start|stop|status|setcenter|setspawn|setexit|adddoor|cleardoors
  - Fila 1-6 jogadores, countdown 10s entre hordas, hordas escalonadas.
  - Escala de mobs por horda e nº de jogadores; boss a cada 10+ hordas (1 boss em 10-39, 2 em 40-49, 3 em 50+).
  - Pool de bosses inclui os 7 especiais (King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, CRAKEN DA LUZ) + bosses vanilla/arena.
  - Recompensas finais ao término (XP vanilla + comida/itens; drops no chão se inventário cheio). Teleporte de saída 15s após fim.
  - Limitação: precisa configurar centro/spawn/exit/portas no mundo de arena; arena/coliseu e NPCs de entrada precisam ser posicionados in-game.
- v0.5.1: /llsmp hush buildarena (coliseu básico + doors/config), /llsmp npc hush|comingsoon, NPC Hush clicável para entrar na fila.

- v0.6.0: habilidades fase 2/3 dos 7 bosses do Hush (King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, Craken da Luz) integradas ao BossDirector.

- v0.7.0: hooks de música por boss/fase (som vanilla fallback + som custom llsmp.music.<boss> para RP), hooks de textura/fase (tags ll.phaseN/ll.boss.*), comando /llsmp arena theme <boss> para tematização básica de arena.

- v0.7.1: cancelamento de explosão de entidades raidboss/minion (mitiga 'remover habilidade de explodir'), comando /llsmp hush testboss, aviso de 15s para pegar recompensas no Hush.

- v0.8.0: BossFactory + /llsmp boss spawn <id> [nivel] (spawn core-side com tags ll.raidboss/ll.boss.<id>, stats escaláveis) para migração gradual do LagLegalMastery.

- v0.8.1: /llsmp npc setup (coloca NPC Hora do Hush e Em breve ao lado do NPC base de bosses).

- v0.8.2: música/título no início da luta (boss detectado), /llsmp arena prepare <boss> [nivel] (tema + spawn core).

- v0.8.3: /llsmp boss menu (GUI simples de spawn core-side).

- v0.9.0: /llsmp kit <jogador> [1-5] portado para o core; tentativa de remoção total do legado revertida (LagLegalMastery falha ao habilitar sem comandos esperados). Core agora cobre boss menu/spawn/prepare/kit/hush/recompensas/pesca; LagLegalMastery mantido para sistemas legados restantes.
- Schematics: baixado 'compact-roman-colosseum-minecraft-schematic.schem' (Schemcraft/BuildSchem, CC BY-NC) para plugins/WorldEdit/schematics/hush-colosseum.schem (pronto para //schem load hush-colosseum / //paste).
- Skybox: skybox real é recurso de textura/RP (deixado por último conforme pedido); aplicado atmosfera/tema por comando.

- v0.9.1: cooldowns reduzidos (eventos mais frequentes), Lorde das Cinzas invulnerável durante subordinado, zombies do evento Golias mais rápidos e focando villagers, Arquimago renomeia/força invocações agressivas, Abismo renomeia e evento de perder de vista teleporta warden para longe/limpa alvo.

- v0.9.2: Golias evento villagers reduzido (2-3), zumbis retarget contínuo em villagers; eventos repetem por cooldown (rodízio); escudo Disciplo do I8 mais alto e cristais sem dano/explosão; cobweb insta-break handler; Abyss perde-de-vista teleporta/limpa alvo.

- v0.9.3: frequência de habilidades aumentada ainda mais (cooldowns menores).

- v0.9.4: limpeza automática da arena ao fim da luta (minions, teias, sculk, vidro roxo, lava/magma/crying obsidian do Lorde das Cinzas).

- v0.9.6: painel GUI da Hora do Hush ao clicar no NPC 'Juiz da Treta' (e também no NPC ll.npc.hush).

- v0.9.7: NPC Juiz da Treta mantém painel antigo (clique normal) e abre painel Hush com Shift+clique direito.

- v0.9.8: Hora do Hush corrigida — centro/spawn/portas configurados no Coliseu 1 existente do world `bosses_arenas` (x=500.5, y=101, z=0.5, piso y=100) em vez do void em 0.5/100/0.5; saída configurada para o hub (0.5, 117, 0.5); teleporte seguro (encontra chão sólido), resgate de jogadores que caem no void, inventário/níveis mantidos ao morrer no Hush, respawn na arena, proteção contra explosões/quebra de blocos no coliseu, limpeza de mobs remanescentes, bosses a cada 10 hordas, CRAKEN DA GLOW com respiração aquática; `buildarena` não define mais saída fora do piso; datapack `laglegal-mobs`: removido BOM UTF-8 de `xp/kill/{wither,ender_dragon,warden}.mcfunction` que causava falha de carregamento.

- v0.9.9: morte de jogador na Hora do Hush encerra a partida na hora (sem perda de itens/níveis) e o jogador renasce no hub em vez do spawn do world `bosses_arenas` (8,64,8 no void, que causava respawn infinito); King Slime não se multiplica mais infinitamente — `SlimeSplitEvent` cancelado para bosses/minions/slimes na arena do Hush, limite de 6 slimes vivos (8 na fase 3) e limpeza de `ll.bossminion`/`ll.raidboss` ao iniciar/parar o Hush.

- v0.9.10: comando admin `/llsmp hush setwave <horda>` (alias `skipwave`) para pular a partida em andamento direto para a horda desejada; cancela countdown/horda atual, limpa mobs/bosses/minions da Hush e inicia a horda informada na hora (com boss se for múltiplo de 10).
- v0.9.13: Hush usa os elites REAIS do overworld (`ll.elite` do datapack laglegal-mobs, com equipamento, atributos, skills e raid do LagLegalMastery — spawn via funções `laglegal_mobs:elite/*`, skills rodando em `bosses_arenas`); recompensas de horda e finais viram bolsinhas "Espólio: ..." no mesmo formato dos bosses (bundle dourado marcado, some ao esvaziar), incluindo loot por horda e Ticket de Isca compatível; agro dos mobs da Hush reforçado (alvo sempre em participante vivo, follow range maior, re-mira a cada 0,5s e redirecionamento de target); mobs da Hush não dropam mais itens no chão (só XP).
- v0.9.12: placar flutuante "TOP maior horda registrada" no hub (mesmo estilo dos tops de mortes/nível do LagLegalMastery, 10 lugares, armor stands invisíveis), alimentado pela maior horda que cada jogador alcançou na Hora do Hush (PDC `hush_best_wave`); local configurável em `hush.leaderboard` (inicialmente em `hub 17.70, 117.0, -35.46`, onde KATOnew estava).
- v0.9.11: Hush com bosses a cada 5 hordas (5, 10, 15...) e horda de boss sem mobs comuns/especiais (só bosses); inimigo especial em toda horda sem boss (ondas 1-4 especial sem elite; após o 1º boss na onda 5, elites que aumentam em quantidade/força conforme a horda); CRAKEN DA LUZ voa (sem gravidade, flutua e circula os jogadores); sala da Hush com dono (qualquer jogador cria a sala, amigos entram e só o dono/admin inicia a onda, como o Juiz da Treta).
