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
