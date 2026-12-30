# LLSMP-Core

Plugin core do LLSMP (Paper 1.21+/26.x, Java 25) para substituir/migrar gradualmente o `LagLegalMastery.jar` (sem código-fonte), mantendo compatibilidade com o servidor.

## Status (em desenvolvimento sequencial)

### Implementado
- **Recompensa de boss da arena (`ll.raidboss`)**: concede XP vanilla (encantamento) proporcional à vida máxima do boss.
  - Limite: XP cheio **2x por dia por boss** por jogador; após isso, 20% (mín. 10).
  - `event.setDroppedExp(0)` para evitar XP vanilla duplicado de outros plugins.
- **Armas únicas por boss** (vanilla + PDC + `laglegalmastery:talents` + encantos/atributos):
  - `golias` -> Pá Colossal do Golias (IRON_SHOVEL)
  - `skeleton_king` -> Arco Ósseo do Rei Esqueleto (BOW)
  - `spider_queen` -> Presa da Rainha Aranha (DIAMOND_SWORD)
  - `devourer` -> Mandíbula do Devorador (NETHERITE_AXE)
  - `ash_lord` -> Lâmina das Cinzas (NETHERITE_SWORD)
  - `archmage` -> Cetro de Guerra do Arquimago (MACE)
  - `abyss` -> Arpão do Abismo (TRIDENT)
- **Drop de arma única** ao matar boss da arena: chance configurável (`boss.unique-weapon-chance`, padrão 12%).
- **Pesca especial (melhorada)**
  - Upgrade no pescador (NPC com tag `ll.npc_fisher`): clicar com vara na mão principal.
  - Offhand com `NETHERITE_INGOT`: adiciona upgrade **Pesca na Lava**.
  - Offhand com `END_STONE` (vara já com upgrade de lava): adiciona upgrade **Pesca no Void (The End)**.
  - Pesca na lava: watcher periódico (partículas de lava), simula fisgada e dá loot do Nether.
  - Pesca no void do End: watcher periódico (partículas de portal) quando no The End sobre o void; simula fisgada e dá loot do End.
- **Comandos admin**
  - `/llsmp status`
  - `/llsmp reload`
  - `/llsmp giveweapon <boss> [jogador]`

### Planejado (próximas fases)
1. Melhorar pesca (partículas, timing, tabelas configuráveis, feedback).
2. Armas únicas: balanceamento, efeitos especiais por arma, integração completa com maestria.
3. Reworks dos 7 bosses da arena (fases por 1/3 de vida, 2 habilidades por fase 2/3, mecânicas temáticas).
4. Arenas temáticas por boss (decoração/skybox/schematics) + hooks de textura por fase.
5. Modo "Hora do Hush" (NPC/menu, 1-6 jogadores, coliseu, hordas escalonadas, bosses especiais, recompensas finais).
6. Música sem copyright (resource pack de sons / noteblock).
7. Migração completa do LagLegalMastery para LLSMP-Core.

## Config

`plugins/LLSMP-Core/config.yml`

```yml
boss:
  vanilla-xp-per-health: 0.4
  vanilla-xp-reward: 250
  unique-weapon-chance: 0.12
```

## Build

```bat
gradle build
```

O jar é gerado em `build/libs/LLSMP-Core-<versão>.jar`.

## Notas de servidor
- Servidor alvo: MCServer/Paper no diretório do app MCServer.
- Não instalar plugins sem aprovação.
- Em manutenção pode reiniciar sem aviso (quando autorizado pelo dono).
