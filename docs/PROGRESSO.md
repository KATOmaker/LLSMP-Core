# Progresso LLSMP

## 2026-12-30

### Aplicado no servidor (datapack `laglegal-mobs`)
- Nerf de XP base dos mobs: ~45% (ex.: zumbi 5->3, esqueleto 7->4, enderman 12->7, warden 300->165, wither 500->275, ender dragon 800->440).
- BÃƒÂ´nus de elite: 60 -> 20 XP.
- Bosses vanilla (warden/wither/ender_dragon): XP cheio apenas 2x por dia por jogador; 3Ã‚Âª+ kill no dia = 20% da base. Contador diÃƒÂ¡rio reseta a cada 24000 ticks.

Arquivos alterados no datapack:
- `data/laglegal_mobs/function/xp/kill/*.mcfunction`
- `data/laglegal_mobs/function/xp/elite.mcfunction`
- `data/laglegal_mobs/function/xp/rest_tick.mcfunction`
- `data/laglegal_mobs/function/load.mcfunction`

### Aplicado no servidor (LagLegalMastery.jar - patch)
- `/kitmaestria <jogador> [1-5]`
  - 1 = nÃƒÂ­vel 10 (ferro)
  - 2 = nÃƒÂ­vel 20 (ferro + maestria parcial)
  - 3 = nÃƒÂ­vel 30 (diamante)
  - 4 = nÃƒÂ­vel 40 (diamante full)
  - 5 = nÃƒÂ­vel 50 (netherite full)
- Kits incluem comida, golden apples e enchanted golden apples (quantidade melhora por nÃƒÂ­vel).
- Backup do jar antes do patch: `LagLegalMastery.jar.before-kit-levels-20261230-115036.jar` (Temp/opencode).

### Aplicado no servidor (datapack/NPC)
- Mercador de fragmentos atualizado com itens especiais (encantos + maestria), incluindo lanÃƒÂ§a.

### LLSMP-Core
- v0.1.0: base do plugin + recompensa de XP vanilla para boss de arena (`ll.raidboss`) com limite 2x/dia.
- v0.2.0: armas ÃƒÂºnicas por boss, drop configurÃƒÂ¡vel, comando `/llsmp giveweapon`, pesca lava/void MVP, correÃƒÂ§ÃƒÂ£o de XP duplicado (`setDroppedExp(0)`).

## Pendente (escopo do prompt "AtualizaÃƒÂ§ÃƒÂµes no servidor")
- Pesca: refinar mecÃƒÂ¢nica visual/partÃƒÂ­culas e tabelas de loot.
- XP vanilla ao terminar horda/fase do Hush e recompensas equivalentes.
- Reworks completos dos 7 bosses de arena (fases por terÃƒÂ§o de vida, 2 habilidades por fase 2/3, mecÃƒÂ¢nicas especÃƒÂ­ficas).
- Armas ÃƒÂºnicas: efeitos especiais mais profundos por boss.
- Arenas temÃƒÂ¡ticas por boss + skybox visual (schematics).
- MÃƒÂºsica por boss sem copyright (resource pack de sons recomendado).
- Modo Hora do Hush completo (NPC/menu, 1-6 jogadores, coliseu, hordas, 7 bosses, fase infinita, recompensas finais).
- Bosses novos do Hush: King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, Craken da Luz.
- Hooks de textura/aparÃƒÂªncia por fase (para resource pack futuro).
- DocumentaÃƒÂ§ÃƒÂ£o final/wiki.

- v0.4.0 (primeira passagem do BossDirector):
  - DetecÃƒÂ§ÃƒÂ£o de boss de arena (ll.raidboss) e fases por 1/3 da vida (tÃƒÂ­tulos/sons).
  - Golias: fase 2 armadura/espada de ferro por nÃƒÂ­vel; fase 3 evento \"PROTEJA OS VILLAGERS\" (nomes aleatÃƒÂ³rios), zumbis extras, zumbi alfa se villagers morrerem.
  - Rei Esqueleto: fase 2 \"momento enlouquecer\" (rajada circular de flechas + movimento errÃƒÂ¡tico); fase 3 alterna arco/espada netherite e invoca esqueletos.
  - Rainha Aranha: fase 2 teias nos jogadores; fase 3 salto/levitaÃƒÂ§ÃƒÂ£o e chuva de poÃƒÂ§ÃƒÂµes de veneno; aranhas minion deixam teia ao morrer.
  - Devorador: fase 2 cargas com trilha de partÃƒÂ­culas vermelhas (3x) e atordoamento ao final; fase 3 6 cargas mais rÃƒÂ¡pidas + onda de invasores.
  - Lorde das Cinzas: intro com falas, subordinado (wither skeleton equipado), sequÃƒÂªncia de trava/dano atÃƒÂ© meio coraÃƒÂ§ÃƒÂ£o/cura/liberaÃƒÂ§ÃƒÂ£o; fase 2 transformaÃƒÂ§ÃƒÂ£o progressiva do chÃƒÂ£o + wither skulls; fase 3 armadura/espada netherite e mais velocidade.
  - Arquimago/Disciplo do I8: teleporte + invocaÃƒÂ§ÃƒÂµes; fase 2 pentagrama + animais reforÃƒÂ§ados; fase 3 ciclo de escudo com 3 cristais do End para quebrar.
  - The Abyss: dano base nerfado, efeito de \"medo\"/heartbeat; fase 2 escuridÃƒÂ£o + \"AGACHE-SE\" + relÃƒÂ­quia para pegar + puniÃƒÂ§ÃƒÂ£o controlada para quem nÃƒÂ£o agacha; fase 3 rajadas sÃƒÂ´nicas direcionais e rajadas do chÃƒÂ£o marcadas.
  - LimitaÃƒÂ§ÃƒÂ£o: sem cÃƒÂ³digo-fonte do LagLegalMastery, habilidades internas originais (ex.: explosÃƒÂ£o) nÃƒÂ£o foram removidas no cÃƒÂ³digo original; o diretor adiciona mecÃƒÂ¢nicas por cima.
- v0.5.0 (MVP Hora do Hush):
  - /llsmp hush join|leave|start|stop|status|setcenter|setspawn|setexit|adddoor|cleardoors
  - Fila 1-6 jogadores, countdown 10s entre hordas, hordas escalonadas.
  - Escala de mobs por horda e nÃ‚Âº de jogadores; boss a cada 10+ hordas (1 boss em 10-39, 2 em 40-49, 3 em 50+).
  - Pool de bosses inclui os 7 especiais (King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, CRAKEN DA LUZ) + bosses vanilla/arena.
  - Recompensas finais ao tÃƒÂ©rmino (XP vanilla + comida/itens; drops no chÃƒÂ£o se inventÃƒÂ¡rio cheio). Teleporte de saÃƒÂ­da 15s apÃƒÂ³s fim.
  - LimitaÃƒÂ§ÃƒÂ£o: precisa configurar centro/spawn/exit/portas no mundo de arena; arena/coliseu e NPCs de entrada precisam ser posicionados in-game.
- v0.5.1: /llsmp hush buildarena (coliseu bÃƒÂ¡sico + doors/config), /llsmp npc hush|comingsoon, NPC Hush clicÃƒÂ¡vel para entrar na fila.

- v0.6.0: habilidades fase 2/3 dos 7 bosses do Hush (King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, Craken da Luz) integradas ao BossDirector.

- v0.7.0: hooks de mÃƒÂºsica por boss/fase (som vanilla fallback + som custom llsmp.music.<boss> para RP), hooks de textura/fase (tags ll.phaseN/ll.boss.*), comando /llsmp arena theme <boss> para tematizaÃƒÂ§ÃƒÂ£o bÃƒÂ¡sica de arena.

- v0.7.1: cancelamento de explosÃƒÂ£o de entidades raidboss/minion (mitiga 'remover habilidade de explodir'), comando /llsmp hush testboss, aviso de 15s para pegar recompensas no Hush.

- v0.8.0: BossFactory + /llsmp boss spawn <id> [nivel] (spawn core-side com tags ll.raidboss/ll.boss.<id>, stats escalÃƒÂ¡veis) para migraÃƒÂ§ÃƒÂ£o gradual do LagLegalMastery.

- v0.8.1: /llsmp npc setup (coloca NPC Hora do Hush e Em breve ao lado do NPC base de bosses).

- v0.8.2: mÃƒÂºsica/tÃƒÂ­tulo no inÃƒÂ­cio da luta (boss detectado), /llsmp arena prepare <boss> [nivel] (tema + spawn core).

- v0.8.3: /llsmp boss menu (GUI simples de spawn core-side).

- v0.9.0: /llsmp kit <jogador> [1-5] portado para o core; tentativa de remoÃƒÂ§ÃƒÂ£o total do legado revertida (LagLegalMastery falha ao habilitar sem comandos esperados). Core agora cobre boss menu/spawn/prepare/kit/hush/recompensas/pesca; LagLegalMastery mantido para sistemas legados restantes.
- Schematics: baixado 'compact-roman-colosseum-minecraft-schematic.schem' (Schemcraft/BuildSchem, CC BY-NC) para plugins/WorldEdit/schematics/hush-colosseum.schem (pronto para //schem load hush-colosseum / //paste).
- Skybox: skybox real ÃƒÂ© recurso de textura/RP (deixado por ÃƒÂºltimo conforme pedido); aplicado atmosfera/tema por comando.

- v0.9.1: cooldowns reduzidos (eventos mais frequentes), Lorde das Cinzas invulnerÃƒÂ¡vel durante subordinado, zombies do evento Golias mais rÃƒÂ¡pidos e focando villagers, Arquimago renomeia/forÃƒÂ§a invocaÃƒÂ§ÃƒÂµes agressivas, Abismo renomeia e evento de perder de vista teleporta warden para longe/limpa alvo.

- v0.9.2: Golias evento villagers reduzido (2-3), zumbis retarget contÃƒÂ­nuo em villagers; eventos repetem por cooldown (rodÃƒÂ­zio); escudo Disciplo do I8 mais alto e cristais sem dano/explosÃƒÂ£o; cobweb insta-break handler; Abyss perde-de-vista teleporta/limpa alvo.

- v0.9.3: frequÃƒÂªncia de habilidades aumentada ainda mais (cooldowns menores).

- v0.9.4: limpeza automÃƒÂ¡tica da arena ao fim da luta (minions, teias, sculk, vidro roxo, lava/magma/crying obsidian do Lorde das Cinzas).

- v0.9.6: painel GUI da Hora do Hush ao clicar no NPC 'Juiz da Treta' (e tambÃƒÂ©m no NPC ll.npc.hush).

- v0.9.7: NPC Juiz da Treta mantÃƒÂ©m painel antigo (clique normal) e abre painel Hush com Shift+clique direito.

- v0.9.8: Hora do Hush corrigida Ã¢â‚¬â€ centro/spawn/portas configurados no Coliseu 1 existente do world `bosses_arenas` (x=500.5, y=101, z=0.5, piso y=100) em vez do void em 0.5/100/0.5; saÃƒÂ­da configurada para o hub (0.5, 117, 0.5); teleporte seguro (encontra chÃƒÂ£o sÃƒÂ³lido), resgate de jogadores que caem no void, inventÃƒÂ¡rio/nÃƒÂ­veis mantidos ao morrer no Hush, respawn na arena, proteÃƒÂ§ÃƒÂ£o contra explosÃƒÂµes/quebra de blocos no coliseu, limpeza de mobs remanescentes, bosses a cada 10 hordas, CRAKEN DA GLOW com respiraÃƒÂ§ÃƒÂ£o aquÃƒÂ¡tica; `buildarena` nÃƒÂ£o define mais saÃƒÂ­da fora do piso; datapack `laglegal-mobs`: removido BOM UTF-8 de `xp/kill/{wither,ender_dragon,warden}.mcfunction` que causava falha de carregamento.

- v0.9.9: morte de jogador na Hora do Hush encerra a partida na hora (sem perda de itens/nÃƒÂ­veis) e o jogador renasce no hub em vez do spawn do world `bosses_arenas` (8,64,8 no void, que causava respawn infinito); King Slime nÃƒÂ£o se multiplica mais infinitamente Ã¢â‚¬â€ `SlimeSplitEvent` cancelado para bosses/minions/slimes na arena do Hush, limite de 6 slimes vivos (8 na fase 3) e limpeza de `ll.bossminion`/`ll.raidboss` ao iniciar/parar o Hush.

- v0.9.10: comando admin `/llsmp hush setwave <horda>` (alias `skipwave`) para pular a partida em andamento direto para a horda desejada; cancela countdown/horda atual, limpa mobs/bosses/minions da Hush e inicia a horda informada na hora (com boss se for mÃƒÂºltiplo de 10).
- v0.9.15: Hora do Hush - jogador morto vira espectador e volta ao fim da horda se aliados concluírem a onda; recompensa da Hush só é entregue no encerramento da partida (entregue ao renascer se o player estava morto no fim); Golias nerf (falha na defesa dos villagers remove zumbis normais e mantém só zumbis alfa com armadura adaptada ao nível do jogador; sucesso remove metade dos zumbis normais).
- v0.9.14: buff dos bosses (dano/vida escalam por quantidade de jogadores e nÃ­vel no Hush, estilo modo boss); bosses do modo boss podem aparecer na Hora do Hush; armas Ãºnicas novas para os 7 bosses temÃ¡ticos (King Slime, Bruxa do 71, Piglin Ancestral, Mestre dos Invocadores, Gravaton, General Espectral, Craken da Luz); ajustes para seguir o documento (Golias 3-5 villagers, Rei Esqueleto flechas com efeito/troca arco-espada, Rainha Aranha agro/teias/veneno fase 3, Devorador atordoamento por escudo sÃ³ fase 2/invasÃ£o fase 3, Lorde das Cinzas intro/fogo/armadura, Disciplo do I8 nome/pentagrama/escudo 3 ciclos, The Abyss nerf/tremor/agache+relÃ­quia/rajadas).
- v0.9.13: Hush usa os elites REAIS do overworld (`ll.elite` do datapack laglegal-mobs, com equipamento, atributos, skills e raid do LagLegalMastery Ã¢â‚¬â€ spawn via funÃƒÂ§ÃƒÂµes `laglegal_mobs:elite/*`, skills rodando em `bosses_arenas`); recompensas de horda e finais viram bolsinhas "EspÃƒÂ³lio: ..." no mesmo formato dos bosses (bundle dourado marcado, some ao esvaziar), incluindo loot por horda e Ticket de Isca compatÃƒÂ­vel; agro dos mobs da Hush reforÃƒÂ§ado (alvo sempre em participante vivo, follow range maior, re-mira a cada 0,5s e redirecionamento de target); mobs da Hush nÃƒÂ£o dropam mais itens no chÃƒÂ£o (sÃƒÂ³ XP).
- v0.9.12: placar flutuante "TOP maior horda registrada" no hub (mesmo estilo dos tops de mortes/nÃƒÂ­vel do LagLegalMastery, 10 lugares, armor stands invisÃƒÂ­veis), alimentado pela maior horda que cada jogador alcanÃƒÂ§ou na Hora do Hush (PDC `hush_best_wave`); local configurÃƒÂ¡vel em `hush.leaderboard` (inicialmente em `hub 17.70, 117.0, -35.46`, onde KATOnew estava).
- v0.9.11: Hush com bosses a cada 5 hordas (5, 10, 15...) e horda de boss sem mobs comuns/especiais (sÃƒÂ³ bosses); inimigo especial em toda horda sem boss (ondas 1-4 especial sem elite; apÃƒÂ³s o 1Ã‚Âº boss na onda 5, elites que aumentam em quantidade/forÃƒÂ§a conforme a horda); CRAKEN DA LUZ voa (sem gravidade, flutua e circula os jogadores); sala da Hush com dono (qualquer jogador cria a sala, amigos entram e sÃƒÂ³ o dono/admin inicia a onda, como o Juiz da Treta).
