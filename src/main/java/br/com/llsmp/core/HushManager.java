package br.com.llsmp.core;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.command.CommandSender;

final class HushManager implements Listener {
    private final LLSMPCore plugin;
    private final Random rng = new Random();
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Set<UUID> mobs = new HashSet<>();
    private boolean running = false;
    private boolean between = false;
    private int wave = 0;
    private BukkitTask task;
    private final Map<UUID, Integer> killScore = new HashMap<>();

    HushManager(LLSMPCore plugin) { this.plugin = plugin; }

    boolean isRunning() { return running; }
    int getWave() { return wave; }
    int playerCount() { return players.size(); }

    void join(Player p) {
        if (running) { p.sendMessage("§c[Hush] Já está em andamento. Aguarde a próxima rodada."); return; }
        if (players.size() >= 6) { p.sendMessage("§c[Hush] Sala cheia (máx 6)."); return; }
        if (!players.add(p.getUniqueId())) { p.sendMessage("§e[Hush] Você já está na fila."); return; }
        p.sendMessage("§6[Hush] §fVocê entrou na fila. (" + players.size() + "/6)");
        broadcast("§e" + p.getName() + " §fentrou na Hora do Hush (" + players.size() + "/6).");
    }

    void leave(Player p) {
        if (players.remove(p.getUniqueId())) {
            p.sendMessage("§6[Hush] §fVocê saiu da fila/partida.");
            if (running) checkEnd();
        }
    }

    private void checkEnd() {
        ensureAlivePlayers();
        if (alivePlayers().isEmpty()) { broadcast("§c[Hush] Todos saíram/caíram. Encerrando..."); stop(true); }
    }

    void start(CommandSender sender) {
        if (running) { sender.sendMessage("§c[Hush] Já está rodando."); return; }
        if (players.isEmpty()) { sender.sendMessage("§c[Hush] Ninguém na fila. Use /llsmp hush join."); return; }
        Location center = getCenter();
        if (center == null) { sender.sendMessage("§c[Hush] Centro não definido. Use /llsmp hush setcenter."); return; }
        running = true; between = false; wave = 0; mobs.clear(); killScore.clear();
        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.teleport(getSpawn());
                p.sendTitle("§6Hora do Hush", "§fPrepare-se!", 10, 60, 10);
                p.sendMessage("§6[Hush] §fA partida começou! Fique vivo e elimine as hordas.");
            }
        }
        scheduleNextWave();
    }

    void stop(boolean reward) {
        if (!running) return;
        running = false; between = false;
        if (task != null) { task.cancel(); task = null; }
        for (UUID id : new ArrayList<>(mobs)) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        mobs.clear();
        if (reward) giveRewards();
        Location exit = getExit();
        for (UUID id : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.sendTitle("§6Hora do Hush", "§fFim da partida!", 10, 60, 10); p.sendMessage("§e[Hush] §fVocê tem 15 segundos para pegar as recompensas no chão!");
                if (exit != null) Bukkit.getScheduler().runTaskLater(plugin, () -> { if (p.isOnline()) p.teleport(exit); }, 20L * 15);
            }
        }
        players.clear();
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
        final int[] left = {seconds};
        new BukkitRunnable() {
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

    private void spawnWave() {
        broadcast("§6[Hush] §fHorda §e" + wave + " §fcomeçou!");
        int playerFactor = Math.max(1, alivePlayers().size());
        int mobCount = mobCountFor(wave, playerFactor);
        int bossCount = bossCountFor(wave);

        for (int i=0;i<mobCount;i++) spawnHushMob(randomDoor(), wave, false);
        for (int i=0;i<bossCount;i++) spawnHushBoss(randomDoor(), wave);

        // periodic check
        task = new BukkitRunnable() {
            @Override public void run() {
                if (!running) { cancel(); return; }
                mobs.removeIf(id -> { Entity e = Bukkit.getEntity(id); return e == null || e.isDead() || !e.isValid(); });
                ensureAlivePlayers();
                if (alivePlayers().isEmpty()) { broadcast("§c[Hush] Todos caíram! Fim na horda " + wave + "."); stop(true); cancel(); return; }
                if (mobs.isEmpty()) { broadcast("§a[Hush] Horda " + wave + " concluída!"); giveWaveBonus(); cancel(); scheduleNextWave(); }
            }
        }.runTaskTimer(plugin, 40L, 20L);
    }

    private int mobCountFor(int wave, int players) {
        int base = 4 + wave * 2 + (players - 1) * 2;
        if (wave >= 50) base = Math.min(base, 80 + (players - 1) * 6);
        return Math.min(base, 120);
    }

    private int bossCountFor(int wave) {
        if (wave < 10) return 0;
        if (wave < 30) return 1; // at every 10th is common; but prompt says "a cada 10 hordas um boss" then escalates
        if (wave < 40) return 1;
        if (wave < 50) return 2;
        return 3;
    }

    private void spawnHushMob(Location loc, int wave, boolean elite) {
        EntityType type = pickMobType(wave);
        LivingEntity mob = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        mob.addScoreboardTag("ll.hush.mob");
        mob.setPersistent(false);
        double hpMul = 1.0 + (wave * 0.04) + (alivePlayers().size()-1)*0.08;
        double dmgMul = 1.0 + (wave * 0.02) + (alivePlayers().size()-1)*0.05;
        AttributeInstance hp = mob.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) { hp.setBaseValue(Math.min(200, hp.getBaseValue() * hpMul)); mob.setHealth(hp.getBaseValue()); }
        AttributeInstance dmg = mob.getAttribute(Attribute.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(Math.min(20, Math.max(2.0, dmg.getBaseValue() * dmgMul)));
        if (wave >= 30) mob.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED, 20*9999, 0, false, false));
        mobs.add(mob.getUniqueId());
    }

    private void spawnHushBoss(Location loc, int wave) {
        // cycle special bosses by wave milestones, else random arena/vanilla boss-like
        EntityType type = pickBossType(wave);
        LivingEntity boss = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        boss.addScoreboardTag("ll.hush.mob");
        boss.addScoreboardTag("ll.hush.boss");
        boss.addScoreboardTag("ll.raidboss"); // integrate with rewards
        boss.setPersistent(false);
        boss.setCustomNameVisible(true);
        String name = bossNameFor(type, wave);
        boss.setCustomName(name);
        double hpMul = 2.5 + (wave * 0.08) + (alivePlayers().size()-1)*0.25;
        AttributeInstance hp = boss.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) { double v = Math.min(900, Math.max(120, hp.getBaseValue() * hpMul)); hp.setBaseValue(v); boss.setHealth(v); }
        AttributeInstance dmg = boss.getAttribute(Attribute.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(Math.min(24, Math.max(6, dmg.getBaseValue() * (1.0 + wave*0.03))));
        // special sizes
        AttributeInstance scale = boss.getAttribute(Attribute.SCALE);
        if (scale != null) {
            if (type == EntityType.SLIME || type == EntityType.MAGMA_CUBE) scale.setBaseValue(4.0);
            else if (type == EntityType.GLOW_SQUID) scale.setBaseValue(3.5);
            else if (type == EntityType.VEX) scale.setBaseValue(2.2);
            else scale.setBaseValue(Math.max(scale.getBaseValue(), 1.5));
        }
        mobs.add(boss.getUniqueId());
        broadcast("§c[Hush] §fUm boss entrou na arena: " + name);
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
        for (UUID id : alivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            p.giveExp(xp);
            p.sendMessage("§6[Hush] §f+ " + xp + " XP de encantamento por concluir a horda " + wave + ".");
        }
    }

    private void giveRewards() {
        broadcast("§6[Hush] §fEntregando recompensas finais...");
        for (UUID id : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            int score = killScore.getOrDefault(id, 0);
            int levels = Math.max(1, wave / 2);
            int vanillaXp = 100 + (wave * 35) + (score * 2);
            p.giveExp(vanillaXp);
            giveItemOrDrop(p, new ItemStack(Material.GOLDEN_APPLE, Math.max(2, Math.min(16, wave/2))));
            giveItemOrDrop(p, new ItemStack(Material.COOKED_BEEF, Math.max(8, Math.min(64, wave))));
            if (wave >= 10) giveItemOrDrop(p, new ItemStack(Material.DIAMOND, Math.max(1, wave/5)));
            if (wave >= 20) giveItemOrDrop(p, new ItemStack(Material.NETHERITE_SCRAP, Math.max(1, wave/10)));
            if (wave >= 30) giveItemOrDrop(p, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
            p.sendMessage("§6[Hush] §fRecompensas: §e+" + vanillaXp + " XP§f, comida/itens. Horda alcançada: §e" + wave + "§f. Kills: §e" + score);
        }
    }

    private void giveItemOrDrop(Player p, ItemStack item) {
        var left = p.getInventory().addItem(item);
        for (ItemStack it : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), it);
    }

    private void ensureAlivePlayers() {
        players.removeIf(id -> { Player p = Bukkit.getPlayer(id); return p == null || !p.isOnline(); });
    }

    private List<UUID> alivePlayers() {
        List<UUID> alive = new ArrayList<>();
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null && p.isOnline() && !p.isDead()) alive.add(id); }
        return alive;
    }

    private Location randomDoor() {
        Location c = getCenter();
        List<Location> doors = getDoors();
        if (doors.isEmpty()) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double r = 14 + rng.nextInt(6);
            return c.clone().add(Math.cos(angle)*r, 0, Math.sin(angle)*r);
        }
        return doors.get(rng.nextInt(doors.size())).clone();
    }

    private Location getCenter() {
        String w = plugin.getConfig().getString("hush.center.world", "bosses_arenas");
        World world = Bukkit.getWorld(w); if (world == null) world = Bukkit.getWorlds().get(0);
        return new Location(world,
            plugin.getConfig().getDouble("hush.center.x", 0.5),
            plugin.getConfig().getDouble("hush.center.y", 100),
            plugin.getConfig().getDouble("hush.center.z", 0.5));
    }
    private Location getSpawn() {
        String w = plugin.getConfig().getString("hush.spawn.world", "bosses_arenas");
        World world = Bukkit.getWorld(w); if (world == null) world = Bukkit.getWorlds().get(0);
        return new Location(world,
            plugin.getConfig().getDouble("hush.spawn.x", 0.5),
            plugin.getConfig().getDouble("hush.spawn.y", 100),
            plugin.getConfig().getDouble("hush.spawn.z", -10.5));
    }
    private Location getExit() {
        String w = plugin.getConfig().getString("hush.exit.world", "world");
        World world = Bukkit.getWorld(w); if (world == null) return null;
        return new Location(world,
            plugin.getConfig().getDouble("hush.exit.x", 0.5),
            plugin.getConfig().getDouble("hush.exit.y", 100),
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
        plugin.getConfig().set("hush.exit.x", cx+0.5); plugin.getConfig().set("hush.exit.y", cy+1); plugin.getConfig().set("hush.exit.z", cz + r + 4.5);
        plugin.saveConfig();
    }

    private Map<String,Object> door(int x,int y,int z,String world) {
        Map<String,Object> m = new LinkedHashMap<>();
        m.put("world", world); m.put("x", x+0.5); m.put("y", (double)y); m.put("z", z+0.5); return m;
    }
    void spawnTestBoss(Location loc, String name) {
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
        int w = Math.max(1, this.wave);
        // spawn using same logic
        LivingEntity boss = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        boss.addScoreboardTag("ll.hush.mob");
        boss.addScoreboardTag("ll.hush.boss");
        boss.addScoreboardTag("ll.raidboss");
        boss.setPersistent(false);
        boss.setCustomNameVisible(true);
        boss.setCustomName(bossNameFor(type, Math.max(10,w)));
        double hpMul = 2.5 + (Math.max(10,w) * 0.08);
        AttributeInstance hp = boss.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) { double v = Math.min(900, Math.max(120, hp.getBaseValue() * hpMul)); hp.setBaseValue(v); boss.setHealth(v); }
        AttributeInstance scale = boss.getAttribute(Attribute.SCALE);
        if (scale != null) {
            if (type == EntityType.SLIME || type == EntityType.MAGMA_CUBE) scale.setBaseValue(4.0);
            else if (type == EntityType.GLOW_SQUID) scale.setBaseValue(3.5);
            else if (type == EntityType.VEX) scale.setBaseValue(2.2);
            else scale.setBaseValue(Math.max(scale.getBaseValue(), 1.5));
        }
        mobs.add(boss.getUniqueId());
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

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { if (players.contains(e.getPlayer().getUniqueId())) leave(e.getPlayer()); }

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
        inv.setItem(11, menuItem(Material.LIME_WOOL, "§aEntrar na fila", "§7Entra na fila da Hora do Hush", "§7Máximo: 6 jogadores"));
        inv.setItem(13, menuItem(Material.CLOCK, "§eStatus", "§7Rodando: " + (running ? "sim" : "não"), "§7Horda: " + wave, "§7Jogadores: " + players.size() + "/6"));
        inv.setItem(15, menuItem(Material.RED_WOOL, "§cSair da fila", "§7Sai da fila/partida"));
        if (p.hasPermission("minecraft.command.give")) {
            inv.setItem(26, menuItem(Material.NETHER_STAR, "§6Iniciar (Admin)", "§7Inicia a Hora do Hush"));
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
        if (name.contains("Entrar na fila")) { join(p); p.closeInventory(); openMenu(p); }
        else if (name.contains("Sair da fila")) { leave(p); p.closeInventory(); }
        else if (name.contains("Iniciar")) { if (p.hasPermission("minecraft.command.give")) { start(p); p.closeInventory(); } }
        else if (name.contains("Status")) { openMenu(p); }
    }

    
}
