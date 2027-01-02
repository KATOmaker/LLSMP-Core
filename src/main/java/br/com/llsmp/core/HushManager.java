package br.com.llsmp.core;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.command.CommandSender;

final class HushManager implements Listener {
    private final LLSMPCore plugin;
    private final Random rng = new Random();
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Set<UUID> mobs = new HashSet<>();
    private final Set<UUID> pendingExit = new HashSet<>();
    private final Set<UUID> deadSpectators = new HashSet<>();
    private final Set<UUID> rewarded = new HashSet<>();
    private final Set<UUID> pendingFinalReward = new HashSet<>();
    private boolean running = false;
    private boolean between = false;
    private boolean deathEndScheduled = false;
    private UUID owner = null;
    private int wave = 0;
    private BukkitTask task;
    private BukkitTask guardTask;
    private BukkitTask countdownTask;
    private BukkitTask eliteSkillTask;
    private static final String[] OVERWORLD_ELITE_FUNCS = {"zombie", "skeleton", "spider", "cave_spider", "enderman"};
    private final Map<UUID, Integer> killScore = new HashMap<>();

    HushManager(LLSMPCore plugin) { this.plugin = plugin; }

    static NamespacedKey bestWaveKey(LLSMPCore plugin) { return new NamespacedKey(plugin, "hush_best_wave"); }

    int bestWave(OfflinePlayer p) {
        if (p == null) return 0;
        try {
            Integer v = p.getPersistentDataContainer().get(bestWaveKey(plugin), PersistentDataType.INTEGER);
            return v == null ? 0 : v;
        } catch (Throwable ignored) { return 0; }
    }

    private void recordBestWave(int reached) {
        if (reached <= 0) return;
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            int best = bestWave(p);
            if (reached > best) {
                p.getPersistentDataContainer().set(bestWaveKey(plugin), PersistentDataType.INTEGER, reached);
            }
        }
    }

    boolean isRunning() { return running; }
    int getWave() { return wave; }
    int playerCount() { return players.size(); }
    UUID getOwner() { return owner; }
    boolean isOwner(Player p) { return p != null && owner != null && owner.equals(p.getUniqueId()); }
    boolean inRoom(Player p) { return p != null && players.contains(p.getUniqueId()); }
    boolean canStart(Player p) { return p != null && (isOwner(p) || p.hasPermission("minecraft.command.give")); }
    String ownerName() {
        if (owner == null) return "ninguém";
        Player p = Bukkit.getPlayer(owner);
        return p != null ? p.getName() : "offline";
    }
    List<String> roomNames() {
        List<String> out = new ArrayList<>();
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null) out.add(p.getName()); }
        return out;
    }

    void join(Player p) {
        if (running) { p.sendMessage("§c[Hush] Já está em andamento. Aguarde a próxima rodada."); return; }
        if (players.size() >= 6) { p.sendMessage("§c[Hush] Sala cheia (máx 6)."); return; }
        if (!players.add(p.getUniqueId())) { p.sendMessage("§e[Hush] Você já está na sala."); return; }
        if (owner == null || Bukkit.getPlayer(owner) == null) owner = p.getUniqueId();
        if (isOwner(p)) {
            p.sendMessage("§6[Hush] §fVocê criou a sala da Hora do Hush e é o dono! (" + players.size() + "/6)");
            broadcast("§e" + p.getName() + " §fcriou a sala da Hora do Hush (" + players.size() + "/6).");
        } else {
            p.sendMessage("§6[Hush] §fVocê entrou na sala de " + ownerName() + ". (" + players.size() + "/6)");
            broadcast("§e" + p.getName() + " §fentrou na sala (" + players.size() + "/6).");
        }
    }

    void leave(Player p) {
        if (!players.remove(p.getUniqueId())) {
            p.sendMessage("§e[Hush] Você não está na sala.");
            return;
        }
        p.sendMessage("§6[Hush] §fVocê saiu da sala/partida.");
        if (!running && isOwner(p)) {
            // O dono desfaz a sala (mesma regra do Juiz da Treta)
            broadcast("§c[Hush] §f" + p.getName() + " (dono) desfez a sala.");
            players.clear();
            owner = null;
            return;
        }
        if (isOwner(p) && running) {
            owner = players.stream().filter(id -> Bukkit.getPlayer(id) != null).findFirst().orElse(null);
            broadcast("§e[Hush] §f" + p.getName() + " saiu da partida.");
        }
        if (running) {
            // Quem sai no meio da partida volta para a saída, não fica preso no coliseu
            Location exit = getExit();
            if (exit != null) teleportSafe(p, exit);
            checkEnd();
        } else if (players.isEmpty()) {
            owner = null;
        }
    }

        private void checkEnd() {
        ensureAlivePlayers();
        if (players.isEmpty()) { stop(false); return; }
        if (alivePlayers().isEmpty() && deadSpectators.isEmpty()) { broadcast("§c[Hush] Todos saíram. Encerrando..."); stop(false); return; }
        if (alivePlayers().isEmpty()) { broadcast("§c[Hush] Todos caíram! Fim na horda " + wave + "."); stop(false); }
    }

    void start(CommandSender sender) {
        if (running) { sender.sendMessage("§c[Hush] Já está rodando."); return; }
        if (sender instanceof Player starter) {
            if (!canStart(starter)) {
                starter.sendMessage("§c[Hush] Só o dono da sala (" + ownerName() + ") ou um admin pode iniciar a Hora do Hush.");
                return;
            }
        }
        if (players.isEmpty()) { sender.sendMessage("§c[Hush] Ninguém na sala. Use /llsmp hush join."); return; }
        Location center = getCenter();
        if (center == null) { sender.sendMessage("§c[Hush] Centro não definido. Use /llsmp hush setcenter."); return; }
        Location spawn = resolveSpawn();
        if (spawn == null) { sender.sendMessage("§c[Hush] Não encontrei chão seguro na arena. Use /llsmp hush buildarena ou verifique hush.center/spawn."); return; }
        running = true; between = false; deathEndScheduled = false; wave = 0; mobs.clear(); killScore.clear(); pendingExit.clear(); deadSpectators.clear(); rewarded.clear(); pendingFinalReward.clear();
        clearArenaMobs(center);
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.setFallDistance(0f);
                p.setFireTicks(0);
                p.setGameMode(GameMode.SURVIVAL);
                p.teleport(spawn);
                p.sendTitle("§6Hora do Hush", "§fPrepare-se!", 10, 60, 10);
                p.sendMessage("§6[Hush] §fA partida começou! Fique vivo e elimine as hordas.");
            }
        }
        startGuardTask();
        startEliteSkillTask();
        scheduleNextWave();
    }

    void stop(boolean reward) {
        if (!running) return;
        running = false; between = false;
        if (task != null) { task.cancel(); task = null; }
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        if (guardTask != null) { guardTask.cancel(); guardTask = null; }
        if (eliteSkillTask != null) { eliteSkillTask.cancel(); eliteSkillTask = null; }
        clearArenaMobs(getCenter());
        mobs.clear();
        // Recompensas só chegam nas mãos do player quando a partida se encerrar.
        // Quem morreu fica em espectador até o fim; ao encerrar entregamos a bolsinha/XP.
        deliverFinalRewards();
        Location exit = getExit();
        for (UUID id : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            boolean wasSpectator = deadSpectators.contains(id);
            deadSpectators.remove(id);
            pendingExit.add(id);
            if (p.isDead()) {
                p.sendMessage("§c[Hush] §fFim da Hora do Hush! Clique em renascer para voltar ao hub (sua recompensa será entregue ao renascer).");
                continue;
            }
            if (wasSpectator || p.getGameMode() == GameMode.SPECTATOR) {
                p.setGameMode(GameMode.SURVIVAL);
                if (resolveSpawn() != null) teleportSafe(p, resolveSpawn());
            }
            p.sendTitle("§6Hora do Hush", "§fFim da partida!", 10, 60, 10);
            p.sendMessage("§e[Hush] §fFim da partida! Recompensa entregue. Você voltará para a saída em 10 segundos.");
            if (exit != null) Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player pl = Bukkit.getPlayer(id);
                if (pl != null && pl.isOnline()) {
                    pendingExit.remove(id);
                    clearSpectatorState(id);
                    teleportSafe(pl, exit);
                }
            }, 20L * 10);
        }
        deadSpectators.clear();
        // NÃO limpar pendingFinalReward aqui: jogadores mortos recebem ao renascer.
        players.clear();
        owner = null;
    }

    private void deliverFinalRewards() {
        broadcast("§6[Hush] §fEntregando recompensas da partida...");
        for (UUID id : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            // se ainda estiver morto, entrega no respawn (para não perder)
            if (p.isDead()) { pendingFinalReward.add(id); continue; }
            giveFinalReward(p);
        }
    }

    private void startGuardTask() {
        if (guardTask != null) guardTask.cancel();
        guardTask = new BukkitRunnable() {
            @Override public void run() {
                if (!running) { cancel(); return; }
                Location center = getCenter();
                Location spawn = resolveSpawn();
                if (center == null || spawn == null) return;
                for (UUID id : new ArrayList<>(players)) {
                    Player p = Bukkit.getPlayer(id);
                    if (p == null || !p.isOnline()) continue;
                    // Jogador caiu no void do coliseu: volta para o spawn sem perder itens
                    if (p.getWorld().equals(center.getWorld()) && p.getLocation().getY() < center.getY() - 25) {
                        p.setFallDistance(0f);
                        teleportSafe(p, spawn);
                        p.sendMessage("┬ºe[Hush] ┬ºfVoc├¬ caiu no void e foi resgatado para a arena!");
                        p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
                    }
                }
                // Inimigos do overworld/ajudantes entram no controle da Hush e n├úo ficam parados
                collectHushAdds(center);
                maintainAggro(center);
            }
        }.runTaskTimer(plugin, 20L, 10L);
    }

    private void clearArenaMobs(Location center) {
        if (center == null || center.getWorld() == null) return;
        for (Entity e : center.getWorld().getNearbyEntities(center, 80, 80, 80)) {
            if (e.getScoreboardTags().contains("ll.hush.mob") || e.getScoreboardTags().contains("ll.hush.boss")
                    || e.getScoreboardTags().contains("ll.bossminion") || e.getScoreboardTags().contains("ll.raidboss")
                    || e.getScoreboardTags().contains("ll.raidminion") || e.getScoreboardTags().contains("ll.elite")) e.remove();
        }
    }

    void forceStop() { stop(false); }

    private void scheduleNextWave() {
        if (!running) return;
        between = true;
        countdown(10, () -> {
            between = false;
            if (!running) return;
            wave++;
            spawnWave();
        });
    }

    private void countdown(int seconds, Runnable done) {
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        final int[] left = {seconds};
        countdownTask = new BukkitRunnable() {
            @Override public void run() {
                if (!running) { cancel(); return; }
                if (left[0] <= 0) { cancel(); done.run(); return; }
                for (UUID id : players) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) {
                        p.sendActionBar("§ePróxima horda em §c" + left[0] + "s §7(Horda " + (wave+1) + ")");
                        if (left[0] <= 3) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1f);
                    }
                }
                left[0]--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    /** Pula a partida em andamento direto para a horda informada (admin). */
    void setWave(CommandSender sender, int target) {
        if (!running) { sender.sendMessage("§c[Hush] A partida não está rodando."); return; }
        int w = Math.max(1, Math.min(999, target));
        if (task != null) { task.cancel(); task = null; }
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        between = false;
        clearArenaMobs(getCenter());
        mobs.clear();
        wave = w;
        broadcast("§6[Hush] §eHorda pulada para a horda " + wave + "!");
        spawnWave();
        sender.sendMessage("§6[Hush] §aPartida pulada para a horda " + wave + ".");
    }

    private void spawnWave() {
        recordBestWave(wave);
        int playerFactor = Math.max(1, alivePlayers().size());
        int bossCount = bossCountFor(wave);
        boolean bossWave = bossCount > 0;

        if (bossWave) {
            broadcast("§6[Hush] §cHorda de BOSS §e" + wave + "§f! Enfrente apenas " + (bossCount > 1 ? "os bosses" : "o boss") + ", sem horda de apoio!");
        } else {
            broadcast("§6[Hush] §fHorda §e" + wave + " §fcomeçou!");
            int mobCount = mobCountFor(wave, playerFactor);
            for (int i=0;i<mobCount;i++) {
                Location loc = randomDoor();
                if (loc != null) spawnHushMob(loc, wave, 0);
            }
            // Inimigo(s) especial(is): ondas 1-4 têm um especial sem elite; após o 1º boss (onda 5), elites
            if (wave < 6) {
                Location loc = randomDoor();
                if (loc != null) spawnHushMob(loc, wave, 1);
                broadcast("§e[Hush] §fUm inimigo especial entrou na arena!");
            } else {
                int elites = eliteCountFor(wave);
                for (int i=0;i<elites;i++) {
                    Location loc = randomDoor();
                    if (loc != null) spawnHushElite(loc, wave);
                }
                if (elites > 0) broadcast("§c[Hush] §f" + elites + " elite" + (elites > 1 ? "s entraram" : " entrou") + " na arena!");
            }
        }
        if (bossWave) {
            for (int i=0;i<bossCount;i++) {
                Location loc = randomDoor();
                if (loc != null) spawnHushBoss(loc, wave);
            }
        }

        // periodic check
        task = new BukkitRunnable() {
            @Override public void run() {
                if (!running) { cancel(); return; }
                Location center = getCenter();
                collectHushAdds(center);
                maintainAggro(center);
                mobs.removeIf(id -> { Entity e = Bukkit.getEntity(id); return e == null || e.isDead() || !e.isValid(); });
                ensureAlivePlayers();
                if (alivePlayers().isEmpty()) { broadcast("§c[Hush] Todos caíram! Fim na horda " + wave + "."); stop(true); cancel(); return; }
                if (mobs.isEmpty()) {
                    broadcast("§a[Hush] Horda " + wave + " concluída!");
                    reviveDeadSpectators();
                    cancel();
                    scheduleNextWave();
                }
            }
        }.runTaskTimer(plugin, 40L, 20L);
    }

    private int mobCountFor(int wave, int players) {
        int base = 4 + wave * 2 + (players - 1) * 2;
        if (wave >= 50) base = Math.min(base, 80 + (players - 1) * 6);
        return Math.min(base, 120);
    }

    /** Bosses aparecem a cada 5 hordas (5, 10, 15, ...). */
    private int bossCountFor(int wave) {
        if (wave < 5 || wave % 5 != 0) return 0;
        if (wave < 30) return 1;
        if (wave < 50) return 2;
        return 3;
    }

    /** Quantidade de elites em ondas sem boss (só depois do primeiro boss, onda 5). */
    private int eliteCountFor(int wave) {
        if (wave < 6) return 0;
        int extra = Math.max(0, (wave - 6) / 10);
        int byPlayers = Math.max(0, alivePlayers().size() - 1) / 2;
        return Math.min(6, 1 + extra + byPlayers);
    }

    /**
     * special: 0 = mob normal, 1 = inimigo especial (ondas iniciais, sem elite).
     * Os elites de verdade (ll.elite do overworld) são criados por spawnHushElite().
     */
    private void spawnHushMob(Location loc, int wave, int special) {
        EntityType type = pickMobType(wave);
        LivingEntity mob = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        mob.addScoreboardTag("ll.hush.mob");
        mob.setPersistent(false);
        mob.setRemoveWhenFarAway(false);
        int playerCount = Math.max(1, alivePlayers().size());
        double hpMul = 1.0 + (wave * 0.04) + (playerCount-1)*0.08;
        double dmgMul = 1.0 + (wave * 0.02) + (playerCount-1)*0.05;
        if (special == 1) {
            hpMul *= 1.35;
            dmgMul *= 1.15;
            mob.addScoreboardTag("ll.hush.special");
            mob.setCustomName("§eInimigo Especial");
            mob.setCustomNameVisible(true);
        }
        AttributeInstance hp = mob.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) {
            double cap = special == 1 ? 180 : 200;
            hp.setBaseValue(Math.min(cap, Math.max(1.0, hp.getBaseValue() * hpMul)));
            mob.setHealth(hp.getBaseValue());
        }
        AttributeInstance dmg = mob.getAttribute(Attribute.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(Math.min(20, Math.max(2.0, dmg.getBaseValue() * dmgMul)));
        if (wave >= 30) {
            mob.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED, 20*9999, 0, false, false));
        }
        setFollowRange(mob, 48);
        mobs.add(mob.getUniqueId());
        ensureAggro(mob);
    }

    /**
     * Spawna um elite REAL do overworld usando as funções do datapack laglegal-mobs
     * (mesmos mobs, equipamento, atributos, nome, skill e loot table do overworld).
     */
    private void spawnHushElite(Location loc, int wave) {
        if (loc == null || loc.getWorld() == null) return;
        String func = OVERWORLD_ELITE_FUNCS[rng.nextInt(OVERWORLD_ELITE_FUNCS.length)];
        String gear = eliteGearTier();
        String dim = loc.getWorld().getKey().toString();
        String cmd = String.format(Locale.ROOT,
                "execute in %s positioned %.3f %.3f %.3f run function laglegal_mobs:elite/%s {gear:\"%s\"}",
                dim, loc.getX(), loc.getY(), loc.getZ(), func, gear);
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        } catch (Throwable t) {
            plugin.getLogger().warning("Falha ao invocar elite do datapack: " + t.getMessage());
        }
        LivingEntity elite = findNewElite(loc);
        if (elite == null) {
            plugin.getLogger().warning("Elite do datapack não apareceu em " + loc.getWorld().getName()
                    + " (" + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ() + ")");
            return;
        }
        elite.addScoreboardTag("ll.hush.mob");
        elite.addScoreboardTag("ll.hush.elite");
        elite.addScoreboardTag("ll.hush.special");
        elite.setPersistent(false);
        if (elite instanceof Mob m) {
            m.setRemoveWhenFarAway(false);
            m.setAware(true);
        }
        setFollowRange(elite, 48);
        mobs.add(elite.getUniqueId());
        ensureAggro(elite);
    }

    private String eliteGearTier() {
        int lvl = 10;
        try {
            var obj = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("ll.lv50");
            if (obj != null) {
                for (UUID id : alivePlayers()) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) lvl = Math.max(lvl, obj.getScore(p.getName()).getScore());
                }
            }
        } catch (Throwable ignored) {}
        if (lvl >= 40) return "netherite";
        if (lvl >= 25) return "diamond";
        return "iron";
    }

    private LivingEntity findNewElite(Location loc) {
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : loc.getWorld().getNearbyEntities(loc, 3, 3, 3)) {
            if (!(e instanceof LivingEntity le) || le.isDead() || !le.isValid()) continue;
            Set<String> tags = le.getScoreboardTags();
            if (!tags.contains("ll.elite") || tags.contains("ll.hush.mob") || mobs.contains(le.getUniqueId())) continue;
            double d = le.getLocation().distanceSquared(loc);
            if (d < bestDist) { bestDist = d; best = le; }
        }
        return best;
    }

    /** Roda as skills do datapack (Gélido, Tóxico, Sombrio, Regenerador, Teleportador, Furioso) na dimensão da Hush. */
    private void startEliteSkillTask() {
        if (eliteSkillTask != null) eliteSkillTask.cancel();
        eliteSkillTask = new BukkitRunnable() {
            @Override public void run() {
                if (!running) { cancel(); return; }
                Location center = getCenter();
                if (center == null || center.getWorld() == null) return;
                String dim = center.getWorld().getKey().toString();
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "execute in " + dim
                                    + " as @e[tag=ll.elite,tag=ll.hush.mob] at @s"
                                    + " if entity @a[distance=..32,gamemode=!spectator]"
                                    + " run function laglegal_mobs:elite/skill");
                } catch (Throwable ignored) {}
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void spawnHushBoss(Location loc, int wave) {
        String bossId = pickBossId(wave);
        EntityType fallback = pickBossType(wave);
        LivingEntity boss = null;
        // Bosses do "modo boss" (Golias/Abismo etc) e os 7 da Hush usam o mesmo factory/escala
        if (bossId.equals("wither_boss") || bossId.equals("iron_golem_boss")) {
            fallback = bossId.equals("wither_boss") ? EntityType.WITHER : EntityType.IRON_GOLEM;
            bossId = "unknown";
        }
        if (BossFactory.typeFor(bossId) != null) {
            int players = Math.max(1, alivePlayers().size());
            int avgLvl = avgPlayerLevel();
            // nível efetivo sobe com a horda e com jogadores, igual à ideia do modo boss
            int level = Math.max(avgLvl, 10 + (wave * 2) + (players - 1) * 4);
            boss = BossFactory.spawnScaled(loc, bossId, level, players);
            if (boss != null) {
                boss.addScoreboardTag("ll.hush.mob");
                boss.addScoreboardTag("ll.hush.boss");
                // garante escala extra por horda alta (buff "Hush")
                double extraHp = 1.0 + Math.max(0, wave - 10) * 0.015;
                AttributeInstance hp = boss.getAttribute(Attribute.MAX_HEALTH);
                if (hp != null) { double v = Math.min(1400.0, hp.getBaseValue() * extraHp); hp.setBaseValue(v); boss.setHealth(v); }
                AttributeInstance dmg = boss.getAttribute(Attribute.ATTACK_DAMAGE);
                if (dmg != null) dmg.setBaseValue(Math.min(35.0, dmg.getBaseValue() * (1.0 + Math.max(0, wave - 10) * 0.008)));
            }
        }
        if (boss == null) {
            // fallback: boss vanilla (ex.: Wither/Iron Golem) escalado por jogadores/nível/horda
            boss = (LivingEntity) loc.getWorld().spawnEntity(loc, fallback);
            boss.addScoreboardTag("ll.hush.mob");
            boss.addScoreboardTag("ll.hush.boss");
            boss.addScoreboardTag("ll.raidboss");
            boss.setPersistent(false);
            boss.setCustomNameVisible(true);
            boss.setCustomName(bossNameFor(fallback, wave));
            int players = Math.max(1, alivePlayers().size());
            int lvl = avgPlayerLevel();
            double hpMul = 2.8 + (wave * 0.10) + (players - 1) * 0.45 + Math.max(0, lvl - 10) * 0.02;
            double dmgMul = 1.2 + (wave * 0.04) + (players - 1) * 0.12 + Math.max(0, lvl - 10) * 0.01;
            AttributeInstance hp = boss.getAttribute(Attribute.MAX_HEALTH);
            if (hp != null) { double v = Math.min(1400, Math.max(180, hp.getBaseValue() * hpMul)); hp.setBaseValue(v); boss.setHealth(v); }
            AttributeInstance dmg = boss.getAttribute(Attribute.ATTACK_DAMAGE);
            if (dmg != null) dmg.setBaseValue(Math.min(35, Math.max(8, dmg.getBaseValue() * dmgMul)));
        }
        if (boss.getType() == EntityType.GLOW_SQUID) {
            boss.setGravity(false);
            boss.addScoreboardTag("ll.hush.flying");
            boss.teleport(loc.clone().add(0, 4, 0));
            boss.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false));
        }
        setFollowRange(boss, 64);
        if (boss instanceof Mob bm) bm.setRemoveWhenFarAway(false);
        mobs.add(boss.getUniqueId());
        ensureAggro(boss);
        broadcast("§c[Hush] §fUm boss entrou na arena: " + (boss.getCustomName() == null ? "Boss" : boss.getCustomName()));
    }

    private int avgPlayerLevel() {
        int sum = 0; int n = 0;
        for (UUID id : alivePlayers()) { Player p = Bukkit.getPlayer(id); if (p != null) { sum += Math.max(1, p.getLevel()); n++; } }
        return n == 0 ? 10 : sum / n;
    }

    private String pickBossId(int wave) {
        List<String> pool = new ArrayList<>(List.of(
                "king_slime", "bruxa_71", "piglin_ancestral", "mestre_invocadores", "gravaton", "general_espectral", "craken_luz"
        ));
        // Bosses do modo /boss também podem aparecer
        if (wave >= 10) { pool.add("golias"); pool.add("skeleton_king"); pool.add("spider_queen"); }
        if (wave >= 15) { pool.add("devourer"); pool.add("abyss"); }
        if (wave >= 20) { pool.add("ash_lord"); pool.add("archmage"); }
        if (wave >= 25) { pool.add("wither_boss"); pool.add("iron_golem_boss"); }
        return pool.get(rng.nextInt(pool.size()));
    }

    private EntityType pickMobType(int wave) {
        List<EntityType> pool = new ArrayList<>(List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER));
        if (wave >= 5) pool.addAll(List.of(EntityType.CREEPER, EntityType.DROWNED, EntityType.HUSK));
        if (wave >= 10) pool.addAll(List.of(EntityType.WITCH, EntityType.PILLAGER, EntityType.ENDERMAN));
        if (wave >= 20) pool.addAll(List.of(EntityType.BLAZE, EntityType.WITHER_SKELETON, EntityType.VINDICATOR));
        if (wave >= 30) pool.addAll(List.of(EntityType.RAVAGER, EntityType.EVOKER, EntityType.PIGLIN_BRUTE));
        if (wave >= 40) pool.addAll(List.of(EntityType.VEX, EntityType.ZOGLIN, EntityType.BREEZE));
        return pool.get(rng.nextInt(pool.size()));
    }

    private EntityType pickBossType(int wave) {
        List<EntityType> pool = new ArrayList<>();
        // 7 special + vanilla/arena bosses can appear
        pool.add(EntityType.SLIME); // King Slime
        pool.add(EntityType.WITCH); // Bruxa do 71
        pool.add(EntityType.PIGLIN_BRUTE); // Piglin Ancestral
        pool.add(EntityType.EVOKER); // Mestre dos Invocadores
        pool.add(EntityType.SHULKER); // Gravaton
        pool.add(EntityType.VEX); // General Espectral
        pool.add(EntityType.GLOW_SQUID); // CRAKEN DA LUZ
        if (wave >= 15) { pool.add(EntityType.WARDEN); pool.add(EntityType.RAVAGER); pool.add(EntityType.IRON_GOLEM); }
        if (wave >= 25) { pool.add(EntityType.WITHER); }
        return pool.get(rng.nextInt(pool.size()));
    }

    private String bossNameFor(EntityType type, int wave) {
        return switch (type) {
            case SLIME -> "§aKing Slime";
            case WITCH -> "§5Bruxa do 71";
            case PIGLIN_BRUTE -> "§6Piglin Ancestral";
            case EVOKER -> "§dMestre dos Invocadores";
            case SHULKER -> "§dGravaton";
            case VEX -> "§fGeneral Espectral";
            case GLOW_SQUID -> "§bCRAKEN DA LUZ";
            case WARDEN -> "§3The Abyss (Hush)";
            case RAVAGER -> "§4Devorador (Hush)";
            default -> "§cBoss da Horda";
        };
    }

    private void giveWaveBonus() {
        int xp = 20 + wave * 8;
        HushLoot loot = plugin.getHushLoot();
        for (UUID id : alivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            p.giveExp(xp);
            p.sendMessage("§6[Hush] §f+ " + xp + " XP de encantamento por concluir a horda " + wave + ".");
            if (loot != null) loot.giveBag(p, "Horda " + wave, loot.waveLoot(wave));
        }
    }

    private void giveRewards() {
        broadcast("§6[Hush] §fEntregando recompensas finais...");
        HushLoot loot = plugin.getHushLoot();
        for (UUID id : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            int score = killScore.getOrDefault(id, 0);
            int vanillaXp = 100 + (wave * 35) + (score * 2);
            p.giveExp(vanillaXp);
            if (loot != null) loot.giveBag(p, "Hora do Hush (Horda " + wave + ")", loot.finalLoot(wave));
            p.sendMessage("§6[Hush] §fRecompensas: §e+" + vanillaXp + " XP§f e bolsinha com o espólio. Horda alcançada: §e" + wave + "§f. Kills: §e" + score);
        }
    }

    private void setFollowRange(LivingEntity entity, double range) {
        if (entity == null) return;
        AttributeInstance fr = entity.getAttribute(Attribute.FOLLOW_RANGE);
        if (fr != null) fr.setBaseValue(Math.max(fr.getBaseValue(), range));
    }

    private boolean isHushAggroTag(Set<String> tags) {
        return tags.contains("ll.hush.mob") || tags.contains("ll.hush.boss") || tags.contains("ll.raidboss")
                || tags.contains("ll.raidminion") || tags.contains("ll.bossminion") || tags.contains("ll.elite")
                || tags.contains("ll.hush.special") || tags.contains("ll.hush.elite");
    }

    private List<Player> aliveParticipantPlayers() {
        List<Player> out = new ArrayList<>();
        for (UUID id : alivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline() && !p.isDead()) out.add(p);
        }
        return out;
    }

    private Player nearestParticipant(Location loc, List<Player> pool) {
        Player best = null;
        double bestD = Double.MAX_VALUE;
        for (Player p : pool) {
            if (p == null || !p.isOnline() || p.isDead()) continue;
            if (loc.getWorld() != null && !loc.getWorld().equals(p.getWorld())) continue;
            double d = p.getLocation().distanceSquared(loc);
            if (d < bestD) { bestD = d; best = p; }
        }
        return best;
    }

    /** Faz um mob da Hush perseguir um participante vivo (mesmo que o alvo vanilla tenha sumido). */
    private void ensureAggro(LivingEntity entity) {
        if (!(entity instanceof Mob mob) || mob.isDead() || !mob.isValid()) return;
        List<Player> pool = aliveParticipantPlayers();
        if (pool.isEmpty()) return;
        LivingEntity current = mob.getTarget();
        if (current instanceof Player tp && pool.contains(tp)) return;
        Player best = nearestParticipant(mob.getLocation(), pool);
        if (best != null) {
            mob.setAware(true);
            mob.setTarget(best);
        }
    }

    /** Adiciona elites reais e ajudantes (raidminion/bossminion) que nasceram na arena ao controle da Hush. */
    private void collectHushAdds(Location center) {
        if (!running || center == null || center.getWorld() == null) return;
        for (Entity e : center.getWorld().getNearbyEntities(center, 50, 40, 50)) {
            if (!(e instanceof LivingEntity le) || le.isDead() || !le.isValid()) continue;
            if (le instanceof Player) continue;
            Set<String> tags = le.getScoreboardTags();
            boolean hushSpecial = tags.contains("ll.elite") || tags.contains("ll.raidminion") || tags.contains("ll.bossminion");
            if (!hushSpecial) continue;
            if (!tags.contains("ll.hush.mob") && !isInArena(le.getLocation())) continue;
            if (!tags.contains("ll.hush.mob")) le.addScoreboardTag("ll.hush.mob");
            if (tags.contains("ll.elite")) le.addScoreboardTag("ll.hush.elite");
            if (mobs.add(le.getUniqueId())) ensureAggro(le);
        }
    }

    /** Reativa o agro de todos os mobs da Hush a cada meio segundo. */
    private void maintainAggro(Location center) {
        if (!running || center == null || center.getWorld() == null) return;
        List<Player> pool = aliveParticipantPlayers();
        if (pool.isEmpty()) return;
        for (Entity e : center.getWorld().getNearbyEntities(center, 60, 50, 60)) {
            if (!(e instanceof Mob mob) || mob.isDead() || !mob.isValid()) continue;
            if (!isHushAggroTag(mob.getScoreboardTags())) continue;
            LivingEntity current = mob.getTarget();
            if (current instanceof Player tp && pool.contains(tp)) continue;
            Player best = nearestParticipant(mob.getLocation(), pool);
            if (best != null) {
                mob.setAware(true);
                mob.setTarget(best);
            }
        }
    }

    private void ensureAlivePlayers() {
        players.removeIf(id -> { Player p = Bukkit.getPlayer(id); return p == null || !p.isOnline(); });
    }

    private List<UUID> alivePlayers() {
        List<UUID> alive = new ArrayList<>();
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline() || p.isDead()) continue;
            if (deadSpectators.contains(id)) continue;
            if (p.getGameMode() == GameMode.SPECTATOR) continue;
            alive.add(id);
        }
        return alive;
    }

    private void reviveDeadSpectators() {
        if (deadSpectators.isEmpty()) return;
        Location spawn = resolveSpawn();
        for (UUID id : new ArrayList<>(deadSpectators)) {
            Player p = Bukkit.getPlayer(id);
            deadSpectators.remove(id);
            if (p == null || !p.isOnline()) continue;
            if (spawn != null) teleportSafe(p, spawn);
            p.setGameMode(GameMode.SURVIVAL);
            p.setFallDistance(0f);
            p.setFireTicks(0);
            p.setHealth(Math.max(1.0, p.getAttribute(Attribute.MAX_HEALTH).getValue()));
            p.sendTitle("§aVocê voltou!", "§fSeus aliados concluíram a horda.", 10, 50, 10);
            p.sendMessage("§a[Hush] §fVocê voltou para a batalha porque seus aliados terminaram a onda!");
            p.playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 0.8f, 1.4f);
        }
    }

    private void clearSpectatorState(UUID id) {
        deadSpectators.remove(id);
        Player p = Bukkit.getPlayer(id);
        if (p != null && p.getGameMode() == GameMode.SPECTATOR) {
            p.setGameMode(GameMode.SURVIVAL);
        }
    }

    private Location randomDoor() {
        Location c = getCenter();
        if (c == null) return null;
        List<Location> valid = new ArrayList<>();
        for (Location d : getDoors()) {
            if (d.getWorld() != null && d.getWorld().equals(c.getWorld()) && isStandable(d.getWorld(), d.getBlockX(), d.getBlockY(), d.getBlockZ())) {
                valid.add(d);
            }
        }
        if (!valid.isEmpty()) return valid.get(rng.nextInt(valid.size())).clone();
        // Sem portas configuradas (ou inválidas): escolhe um ponto com chão dentro do piso do coliseu
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double r = 10 + rng.nextDouble() * 8;
            Location candidate = c.clone().add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
            Location safe = safeGround(candidate);
            if (safe != null) return safe;
        }
        return resolveSpawn();
    }

    /** Encontra um local com chão sólido e espaço para ficar em pé (nunca no void). */
    private Location safeGround(Location loc) {
        if (loc == null) return null;
        World w = loc.getWorld();
        if (w == null) return null;
        int bx = loc.getBlockX(), by = loc.getBlockY(), bz = loc.getBlockZ();
        if (isStandable(w, bx, by, bz)) return loc.clone();
        // procura na mesma coluna: primeiro para baixo, depois para cima
        for (int d = 1; d <= 16; d++) {
            if (isStandable(w, bx, by - d, bz)) return new Location(w, loc.getX(), by - d, loc.getZ(), loc.getYaw(), loc.getPitch());
            if (isStandable(w, bx, by + d, bz)) return new Location(w, loc.getX(), by + d, loc.getZ(), loc.getYaw(), loc.getPitch());
        }
        // vizinhança pequena (coordenadas levemente fora do centro)
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                int x = bx + dx, z = bz + dz;
                for (int d = 0; d <= 8; d++) {
                    if (isStandable(w, x, by - d, z)) return new Location(w, x + 0.5, by - d, z + 0.5, loc.getYaw(), loc.getPitch());
                    if (isStandable(w, x, by + d, z)) return new Location(w, x + 0.5, by + d, z + 0.5, loc.getYaw(), loc.getPitch());
                }
            }
        }
        return null;
    }

    private boolean isStandable(World w, int x, int y, int z) {
        if (y <= w.getMinHeight() + 1 || y >= w.getMaxHeight() - 1) return false;
        Block below = w.getBlockAt(x, y - 1, z);
        Block feet = w.getBlockAt(x, y, z);
        Block head = w.getBlockAt(x, y + 1, z);
        return below.getType().isSolid() && below.getType() != Material.BARRIER
                && feet.isPassable() && head.isPassable();
    }

    private Location resolveSpawn() {
        Location spawn = safeGround(getSpawn());
        if (spawn != null) return spawn;
        return safeGround(getCenter());
    }

    private void teleportSafe(Player p, Location dest) {
        Location safe = safeGround(dest);
        if (safe == null) safe = dest;
        p.setFallDistance(0f);
        p.teleport(safe);
    }

    private Location getCenter() {
        String w = plugin.getConfig().getString("hush.center.world", "bosses_arenas");
        World world = Bukkit.getWorld(w); if (world == null) world = Bukkit.getWorld("bosses_arenas");
        if (world == null) return null;
        return new Location(world,
            plugin.getConfig().getDouble("hush.center.x", 500.5),
            plugin.getConfig().getDouble("hush.center.y", 101.0),
            plugin.getConfig().getDouble("hush.center.z", 0.5));
    }
    private Location getSpawn() {
        String w = plugin.getConfig().getString("hush.spawn.world", "bosses_arenas");
        World world = Bukkit.getWorld(w); if (world == null) world = Bukkit.getWorld("bosses_arenas");
        if (world == null) return null;
        return new Location(world,
            plugin.getConfig().getDouble("hush.spawn.x", 500.5),
            plugin.getConfig().getDouble("hush.spawn.y", 101.0),
            plugin.getConfig().getDouble("hush.spawn.z", 0.5));
    }
    private Location getExit() {
        String w = plugin.getConfig().getString("hush.exit.world", "hub");
        World world = Bukkit.getWorld(w);
        if (world == null) world = Bukkit.getWorld("hub");
        if (world == null) return null;
        return new Location(world,
            plugin.getConfig().getDouble("hush.exit.x", 0.5),
            plugin.getConfig().getDouble("hush.exit.y", 117.0),
            plugin.getConfig().getDouble("hush.exit.z", 0.5));
    }
    private List<Location> getDoors() {
        List<Location> out = new ArrayList<>();
        List<Map<?,?>> list = plugin.getConfig().getMapList("hush.doors");
        for (Map<?,?> m : list) {
            try {
                World w = Bukkit.getWorld(String.valueOf(m.get("world")));
                if (w == null) continue;
                out.add(new Location(w, ((Number)m.get("x")).doubleValue(), ((Number)m.get("y")).doubleValue(), ((Number)m.get("z")).doubleValue()));
            } catch (Exception ignored) {}
        }
        return out;
    }

    void buildArena(Location center) {
        World w = center.getWorld();
        int cx = center.getBlockX(); int cy = center.getBlockY(); int cz = center.getBlockZ();
        int r = 18;
        // floor and clear
        for (int x=-r-2;x<=r+2;x++) for (int z=-r-2;z<=r+2;z++) {
            double d = Math.sqrt(x*x+z*z);
            for (int y=-1;y<=8;y++) {
                Block b = w.getBlockAt(cx+x, cy+y, cz+z);
                if (y == -1) { if (d <= r+1) b.setType(Material.SMOOTH_STONE); }
                else if (d >= r-1 && d <= r+1 && y <= 5) {
                    boolean gate = (Math.abs(x) < 3 && Math.abs(z) > r-3) || (Math.abs(z) < 3 && Math.abs(x) > r-3);
                    b.setType(gate ? Material.AIR : Material.DEEPSLATE_BRICKS);
                } else if (d < r-1 && y == 0) {
                    b.setType(Material.AIR);
                } else if (d < r-1 && y > 0 && y <= 5) {
                    if (b.getType() != Material.AIR) b.setType(Material.AIR);
                } else if (y > 5) {
                    if (b.getType() != Material.AIR && d <= r+2) b.setType(Material.AIR);
                }
            }
        }
        // pillars and torches
        for (int i=0;i<8;i++) {
            double a = (Math.PI*2/8)*i;
            int px = cx + (int)Math.round(Math.cos(a)*(r-1));
            int pz = cz + (int)Math.round(Math.sin(a)*(r-1));
            for (int y=0;y<=6;y++) w.getBlockAt(px, cy+y, pz).setType(Material.POLISHED_BASALT);
            w.getBlockAt(px, cy+7, pz).setType(Material.SOUL_LANTERN);
        }
        // doors config
        List<Map<?,?>> doors = new ArrayList<>();
        doors.add(door(cx + r, cy, cz, w.getName()));
        doors.add(door(cx - r, cy, cz, w.getName()));
        doors.add(door(cx, cy, cz + r, w.getName()));
        doors.add(door(cx, cy, cz - r, w.getName()));
        plugin.getConfig().set("hush.doors", doors);
        plugin.getConfig().set("hush.center.world", w.getName());
        plugin.getConfig().set("hush.center.x", cx+0.5); plugin.getConfig().set("hush.center.y", cy); plugin.getConfig().set("hush.center.z", cz+0.5);
        plugin.getConfig().set("hush.spawn.world", w.getName());
        plugin.getConfig().set("hush.spawn.x", cx+0.5); plugin.getConfig().set("hush.spawn.y", cy); plugin.getConfig().set("hush.spawn.z", cz+0.5);
        plugin.getConfig().set("hush.exit.world", w.getName());
        // a saída fica no próprio centro da arena (fora do piso seria void)
        plugin.getConfig().set("hush.exit.x", cx+0.5); plugin.getConfig().set("hush.exit.y", cy); plugin.getConfig().set("hush.exit.z", cz+0.5);
        plugin.saveConfig();
    }

    private Map<String,Object> door(int x,int y,int z,String world) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("world", world); m.put("x", x+0.5); m.put("y", (double)y); m.put("z", z+0.5); return m;
    }
    void spawnTestBoss(Location loc, String name) {
        String bossId = BossWeapons.normalizeBossId(name);
        int w = Math.max(1, this.wave);
        int players = Math.max(1, Math.max(alivePlayers().size(), 1));
        int level = Math.max(avgPlayerLevel(), 10 + (w * 2) + (players - 1) * 4);
        LivingEntity boss = BossFactory.spawnScaled(loc, bossId, level, players);
        if (boss == null) {
            // fallback antigo
            EntityType type = switch (name.toLowerCase(Locale.ROOT)) {
                case "king_slime", "slime" -> EntityType.SLIME;
                case "bruxa_71", "witch" -> EntityType.WITCH;
                case "piglin_ancestral", "piglin" -> EntityType.PIGLIN_BRUTE;
                case "mestre_invocadores", "evoker" -> EntityType.EVOKER;
                case "gravaton", "shulker" -> EntityType.SHULKER;
                case "general_espectral", "vex" -> EntityType.VEX;
                case "craken_luz", "craken", "squid" -> EntityType.GLOW_SQUID;
                default -> EntityType.ZOMBIE;
            };
            boss = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
            boss.addScoreboardTag("ll.raidboss");
            boss.setCustomNameVisible(true);
            boss.setCustomName(bossNameFor(type, Math.max(10,w)));
        }
        boss.addScoreboardTag("ll.hush.mob");
        boss.addScoreboardTag("ll.hush.boss");
        boss.setPersistent(false);
        if (boss.getType() == EntityType.GLOW_SQUID) {
            boss.setGravity(false);
            boss.addScoreboardTag("ll.hush.flying");
            boss.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false));
        }
        setFollowRange(boss, 64);
        if (boss instanceof Mob bm) bm.setRemoveWhenFarAway(false);
        mobs.add(boss.getUniqueId());
        ensureAggro(boss);
    }

    private void broadcast(String msg) {
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null) p.sendMessage(msg); }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (!running) return;
        if (mobs.contains(e.getEntity().getUniqueId())) {
            Player k = e.getEntity().getKiller();
            if (k != null) killScore.merge(k.getUniqueId(), 1, Integer::sum);
            mobs.remove(e.getEntity().getUniqueId());
        }
    }

    /** Mobs da Hush não dropam itens: só XP (a recompensa vai em bolsinha ao concluir a horda). */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHushDrops(EntityDeathEvent e) {
        if (!running) return;
        LivingEntity dead = e.getEntity();
        if (dead instanceof Player) return;
        Set<String> tags = dead.getScoreboardTags();
        boolean hushMob = tags.contains("ll.hush.mob") || tags.contains("ll.hush.boss")
                || (isInArena(dead.getLocation()) && (tags.contains("ll.elite") || tags.contains("ll.raidminion")
                || tags.contains("ll.bossminion") || tags.contains("ll.raidboss")));
        if (!hushMob) return;
        // Mantém event.getDroppedExp() (XP vanilla); remove apenas os itens do chão.
        e.getDrops().clear();
    }

    /** Todo mob da Hush deve mirar num participante vivo, nunca em outro mob ou em quem está fora. */
    @EventHandler
    public void onHushTarget(EntityTargetLivingEntityEvent e) {
        if (!running) return;
        Entity ent = e.getEntity();
        if (!isHushAggroTag(ent.getScoreboardTags())) return;
        LivingEntity target = e.getTarget();
        if (target instanceof Player p && players.contains(p.getUniqueId()) && !p.isDead()) return;
        Player best = nearestParticipant(ent.getLocation(), aliveParticipantPlayers());
        if (best != null) e.setTarget(best);
        else e.setCancelled(true);
    }

    @EventHandler
    public void onHushPlayerDeath(PlayerDeathEvent e) {
        if (!running || !players.contains(e.getEntity().getUniqueId())) return;
        Player p = e.getEntity();
        UUID id = p.getUniqueId();
        // Sem perda permanente de inventário durante a Hora do Hush
        e.setKeepInventory(true);
        e.setKeepLevel(true);
        e.setDroppedExp(0);
        e.getDrops().clear();
        deadSpectators.add(id);
        // Recompensa só é entregue quando a partida se encerrar.
        pendingFinalReward.add(id);
        p.sendMessage("§c[Hush] §fVocê caiu! Agora você está em espectador.");
        p.sendMessage("§7[Hush] Você volta para a batalha se seus aliados concluírem a onda. Se todos caírem, a partida termina e sua recompensa será entregue.");
        broadcast("§e[Hush] §f" + p.getName() + " caiu e virou espectador (" + alivePlayers().size() + " vivo(s)).");
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!running || !players.contains(id)) return;
            Player pl = Bukkit.getPlayer(id);
            if (pl == null) return;
            if (pl.isDead()) pl.spigot().respawn();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player pl2 = Bukkit.getPlayer(id);
                if (!running || pl2 == null || !players.contains(id)) return;
                Location center = getCenter();
                Location at = (center != null ? center.clone().add(0, 8, 0) : pl2.getLocation());
                pl2.teleport(at);
                pl2.setGameMode(GameMode.SPECTATOR);
                pl2.setFallDistance(0f);
                pl2.sendTitle("§cVocê caiu", "§7Espectador até a onda acabar", 10, 50, 10);
                // encerra só quando não sobrar ninguém vivo
                if (alivePlayers().isEmpty()) {
                    broadcast("§c[Hush] Todos caíram! Fim na horda " + wave + ".");
                    stop(false);
                }
            }, 2L);
        });
    }

    private void giveFinalReward(Player p) {
        if (p == null || !rewarded.add(p.getUniqueId())) return;
        pendingFinalReward.remove(p.getUniqueId());
        HushLoot loot = plugin.getHushLoot();
        int score = killScore.getOrDefault(p.getUniqueId(), 0);
        int vanillaXp = Math.max(40, 40 + (wave * 20) + (score * 2));
        p.giveExp(vanillaXp);
        if (loot != null) {
            if (wave > 0) loot.giveBag(p, "Horda " + wave, loot.waveLoot(wave));
            loot.giveBag(p, "Hora do Hush (Horda " + wave + ")", loot.finalLoot(wave));
        }
        p.sendMessage("§6[Hush] §fRecompensa recebida (fim da partida): §e+" + vanillaXp + " XP§f e bolsinha(s). Horda: §e" + wave + "§f. Kills: §e" + score + "§f.");
    }
    @EventHandler
    public void onHushPlayerRespawn(PlayerRespawnEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        if (running && players.contains(id) && deadSpectators.contains(id)) {
            Location center = getCenter();
            Location at = (center != null ? center.clone().add(0, 8, 0) : getExit());
            if (at != null) e.setRespawnLocation(at);
            return;
        }
        if (pendingExit.remove(id) || (running && players.contains(id))) {
            // Saída segura no hub; nunca renascer no spawn do world bosses_arenas (void)
            Location exit = getExit();
            if (exit != null) {
                Location safe = safeGround(exit);
                e.setRespawnLocation(safe != null ? safe : exit);
            }
            // recompensa final pendente (morreu e partida encerrou antes de renascer)
            if (pendingFinalReward.contains(id)) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null && p.isOnline()) giveFinalReward(p);
                });
            }
        }
    }
    @EventHandler
    public void onSlimeSplit(SlimeSplitEvent e) {
        var s = e.getEntity();
        if (s.getScoreboardTags().contains("ll.hush.mob") || s.getScoreboardTags().contains("ll.hush.boss")
                || s.getScoreboardTags().contains("ll.bossminion") || s.getScoreboardTags().contains("ll.raidboss")
                || (running && isInArena(s.getLocation()))) {
            // King Slime e slimes de boss não se multiplicam infinitamente
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHushExplode(EntityExplodeEvent e) {
        if (running && isInArena(e.getLocation())) e.blockList().clear();
    }

    @EventHandler
    public void onHushBreak(BlockBreakEvent e) {
        if (!(running && players.contains(e.getPlayer().getUniqueId()) && isInArena(e.getBlock().getLocation()))) return;
        Material m = e.getBlock().getType();
        // Permite quebrar teias (Rainha Aranha) e pilares/escudo do Arquimago na Hush
        if (m == Material.COBWEB || m == Material.OBSIDIAN || m == Material.PURPLE_STAINED_GLASS) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onHushPlace(BlockPlaceEvent e) {
        if (running && players.contains(e.getPlayer().getUniqueId()) && isInArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    @EventHandler
    public void onHushChange(EntityChangeBlockEvent e) {
        if (running && isInArena(e.getBlock().getLocation())) e.setCancelled(true);
    }

    private boolean isInArena(Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        Location c = getCenter();
        if (c == null || !loc.getWorld().equals(c.getWorld())) return false;
        double dx = loc.getX() - c.getX(), dz = loc.getZ() - c.getZ();
        return dx * dx + dz * dz <= 36 * 36 && Math.abs(loc.getY() - c.getY()) <= 45;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        pendingExit.remove(id);
        boolean wasOwner = owner != null && owner.equals(id);
        if (players.remove(id)) {
            deadSpectators.remove(id);
            if (!running && wasOwner) {
                broadcast("§c[Hush] §f" + e.getPlayer().getName() + " (dono) saiu e desfez a sala.");
                players.clear();
                owner = null;
                return;
            }
            broadcast("§e[Hush] §f" + e.getPlayer().getName() + " saiu da partida.");
            if (wasOwner) {
                owner = players.stream().filter(pid -> Bukkit.getPlayer(pid) != null).findFirst().orElse(null);
            }
            if (!running && players.isEmpty()) owner = null;
            if (running) checkEnd();
        }
    }

    @EventHandler
    public void onNpcClick(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        String name = e.getRightClicked().getCustomName();
        String plain = name == null ? "" : name.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        boolean hushNpc = e.getRightClicked().getScoreboardTags().contains("ll.npc.hush");
        boolean juiz = plain.contains("juiz da treta");
        if (hushNpc) {
            e.setCancelled(true);
            openMenu(e.getPlayer());
            return;
        }
        if (juiz) {
            // Shift+clique direito abre o painel da Hora do Hush; clique normal mantém o painel antigo
            if (e.getPlayer().isSneaking()) {
                e.setCancelled(true);
                openMenu(e.getPlayer());
            }
            return;
        }
    }

    void openMenu(Player p) {
        org.bukkit.inventory.Inventory inv = Bukkit.createInventory(null, 27, "§8Hora do Hush");
        boolean in = inRoom(p);
        if (!in) {
            if (owner == null || Bukkit.getPlayer(owner) == null) {
                inv.setItem(11, menuItem(Material.LIME_WOOL, "§aCriar sala da Hush",
                        "§7Cria a sala e você vira o dono.",
                        "§7Seus amigos entram e você inicia a onda.",
                        "§7Máximo: 6 jogadores"));
            } else {
                inv.setItem(11, menuItem(Material.EMERALD, "§aEntrar na sala de " + ownerName(),
                        "§7Entra na sala da Hora do Hush.",
                        "§7Jogadores: " + players.size() + "/6"));
            }
        } else {
            inv.setItem(11, menuItem(Material.LIME_DYE, isOwner(p) ? "§aVocê é o dono da sala" : "§aVocê está na sala",
                    "§7Aguarde o dono (" + ownerName() + ") iniciar a onda."));
        }
        List<String> statusLore = new ArrayList<>();
        statusLore.add("§7Rodando: " + (running ? "sim" : "não"));
        statusLore.add("§7Horda: " + wave);
        statusLore.add("§7Dono da sala: " + ownerName());
        statusLore.add("§7Jogadores (" + players.size() + "/6): " + String.join(", ", roomNames()));
        inv.setItem(13, menuItem(Material.CLOCK, "§eSala da Hora do Hush", statusLore.toArray(new String[0])));
        inv.setItem(15, menuItem(Material.RED_WOOL, in ? "§cSair da sala" : "§7Sair",
                in && isOwner(p) && !running ? "§7Você é o dono: sair desfaz a sala" : "§7Sai da sala/partida"));
        if (canStart(p) && !running && !players.isEmpty()) {
            inv.setItem(26, menuItem(Material.NETHER_STAR, "§6Iniciar Hora do Hush",
                    "§7Inicia a onda da sala.",
                    isOwner(p) ? "§7Você é o dono da sala." : "§7(Admin)"));
        }
        p.openInventory(inv);
    }

    private ItemStack menuItem(Material mat, String name, String... lore) {
        ItemStack it = new ItemStack(mat);
        var meta = it.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(java.util.Arrays.asList(lore));
        it.setItemMeta(meta);
        return it;
    }

    @EventHandler
    public void onMenuClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!e.getView().getTitle().equals("§8Hora do Hush")) return;
        e.setCancelled(true);
        ItemStack it = e.getCurrentItem();
        if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasDisplayName()) return;
        String name = it.getItemMeta().getDisplayName();
        if (name.contains("Criar sala") || name.contains("Entrar na sala")) { join(p); p.closeInventory(); openMenu(p); }
        else if (name.contains("Sair da sala") || name == "§7Sair") { leave(p); p.closeInventory(); if (inRoom(p) || owner != null) openMenu(p); }
        else if (name.contains("Iniciar")) { if (canStart(p)) { start(p); p.closeInventory(); } else p.sendMessage("§c[Hush] Só o dono da sala pode iniciar."); }
        else if (name.contains("Sala da Hora do Hush")) { openMenu(p); }
    }

    
}
