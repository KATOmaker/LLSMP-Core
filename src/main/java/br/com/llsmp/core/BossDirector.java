package br.com.llsmp.core;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

final class BossDirector implements Listener {
    private final LLSMPCore plugin;
    private final Map<UUID, Fight> fights = new HashMap<>();
    private final Random rng = new Random();

    BossDirector(LLSMPCore plugin) { this.plugin = plugin; }

    void start() {
        new BukkitRunnable() {
            @Override public void run() { tick(); }
        }.runTaskTimer(plugin, 40L, 20L);
    }

    @EventHandler
    public void onPrime(ExplosionPrimeEvent e) {
        Entity ent = e.getEntity();
        if (ent.getScoreboardTags().contains("ll.raidboss") || ent.getScoreboardTags().contains("ll.bossminion")) {
            e.setCancelled(true);
        }
        // also suppress explosions near raidbosses
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        Entity ent = e.getEntity();
        if (ent.getScoreboardTags().contains("ll.raidboss") || ent.getScoreboardTags().contains("ll.bossminion") || ent.getScoreboardTags().contains("ll.archmage.crystal")) {
            e.blockList().clear();
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onCrystalDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager().getScoreboardTags().contains("ll.archmage.crystal")) {
            e.setCancelled(true);
        }
        if (e.getDamager() instanceof EnderCrystal && e.getEntity() instanceof Player) {
            // prevent crystal explosion hurting players in boss fights
            e.setCancelled(true);
        }
        // Devorador: atordoar com escudo (fase 2) custa durabilidade extra; fase 3 não atordoa por escudo
        if (e.getEntity() instanceof LivingEntity victim && victim.getScoreboardTags().contains("ll.raidboss")) {
            Fight f = fights.get(victim.getUniqueId());
            if (f != null && f.id.equals("devourer") && e.getDamager() instanceof Player p) {
                if (p.isBlocking()) {
                    if (f.phase < 3) {
                        f.stunEntity(victim, 20 * 2);
                        p.getWorld().playSound(p.getLocation(), Sound.ITEM_SHIELD_BREAK, 1f, 0.8f);
                        p.sendMessage("§e[Devorador] §fVocê atordoou o Devorador com o escudo! (gastou mais durabilidade)");
                        // desgaste extra do escudo
                        ItemStack hand = p.getInventory().getItemInMainHand();
                        ItemStack off = p.getInventory().getItemInOffHand();
                        ItemStack shield = hand.getType()==Material.SHIELD ? hand : (off.getType()==Material.SHIELD ? off : null);
                        if (shield != null && shield.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable dmg) {
                            dmg.setDamage(dmg.getDamage() + 30);
                            shield.setItemMeta(dmg);
                        }
                    } else {
                        p.sendMessage("§c[Devorador] §fNa fase 3 ele não pode ser atordoado por escudo!");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onWebDamage(BlockDamageEvent e) {
        if (e.getBlock().getType() == Material.COBWEB) {
            e.setInstaBreak(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        Fight f = fights.remove(e.getEntity().getUniqueId());
        if (f != null) {
            f.cleanup();
            if (f.id.equals("ash_lord")) {
                for (Player p : e.getEntity().getWorld().getPlayers()) {
                    if (p.getLocation().distanceSquared(e.getEntity().getLocation()) <= 1600) {
                        p.sendMessage("§c[Lorde das Cinzas] §fIsso ainda não acabou...");
                        p.setHealth(Math.max(1.0, 1.0));
                        p.sendMessage("§4Você sente o último suspiro do Lorde das Cinzas...");
                    }
                }
            }
        }
        // spider queen: leave cobweb
        if (e.getEntity().getType() == EntityType.CAVE_SPIDER || e.getEntity().getType() == EntityType.SPIDER) {
            if (e.getEntity().getScoreboardTags().contains("ll.bossminion")) {
                Block b = e.getEntity().getLocation().getBlock();
                if (b.getType() == Material.AIR) b.setType(Material.COBWEB);
            }
        }
    }

    private void tick() {
        // discover bosses
        for (World w : Bukkit.getWorlds()) {
            if (!isArenaWorld(w)) continue;
            for (LivingEntity le : w.getLivingEntities()) {
                if (!le.getScoreboardTags().contains("ll.raidboss")) continue;
                if (le.isDead() || !le.isValid()) continue;
                fights.computeIfAbsent(le.getUniqueId(), id -> new Fight(id, le));
            }
        }
        // tick fights
        Iterator<Map.Entry<UUID, Fight>> it = fights.entrySet().iterator();
        while (it.hasNext()) {
            Fight f = it.next().getValue();
            if (f.entity == null || f.entity.isDead() || !f.entity.isValid()) { f.cleanup(); it.remove(); continue; }
            f.tick();
        }
    }

    private boolean isArenaWorld(World w) {
        String n = w.getName().toLowerCase(Locale.ROOT);
        return n.contains("boss") || n.contains("arena") || n.contains("hush");
    }

    private final class Fight {
        final UUID uuid;
        LivingEntity entity;
        String id;
        int phase = 1;
        int age = 0;
        int cdA = 0; int cdB = 0; int cdC = 0;
        boolean introDone = false;
        boolean minionWaveDone = false;
        boolean abyssDark = false;
        int abyssDarkTicks = 0;
        Location abyssItemLoc = null;
        int chargeCount = 0;
        boolean charging = false;
        Vector chargeDir = null;
        int shieldCycles = 0;
        int lastShieldHealthMark = 100;
        List<UUID> crystals = new ArrayList<>();
        List<UUID> shieldBlocks = new ArrayList<>();
        UUID subordinate = null;

        Fight(UUID uuid, LivingEntity entity) {
            this.uuid = uuid; this.entity = entity; this.id = detectBossId(entity);
            normalizeName(entity, id);
            entity.addScoreboardTag("ll.phase1"); entity.addScoreboardTag("ll.boss." + id);
            for (Player p : nearbyPlayers(entity.getLocation(), 60)) {
                p.sendTitle("§c" + bossDisplayName(id), "§eA luta começou!", 10, 50, 10);
                playBossMusic(p, id, 1);
            }
            // abyss nerf
            if (id.equals("abyss")) {
                AttributeInstance dmg = entity.getAttribute(Attribute.ATTACK_DAMAGE);
                if (dmg != null) dmg.setBaseValue(Math.min(dmg.getBaseValue(), 14.0));
            }
            // CRAKEN DA LUZ voa
            if (id.equals("craken_luz")) {
                entity.setGravity(false);
                entity.addScoreboardTag("ll.hush.flying");
                entity.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false));
            }
        }

        void tick() {
            age++; if (cdA>0) cdA--; if (cdB>0) cdB--; if (cdC>0) cdC--;
            // agro: minions/aranhas do boss sempre miram jogadores (dia/noite)
            if (age % 10 == 0) {
                for (Entity en : entity.getWorld().getNearbyEntities(entity.getLocation(), 45, 30, 45)) {
                    if (en instanceof org.bukkit.entity.Mob mob && !mob.isDead()) {
                        var tags = mob.getScoreboardTags();
                        if (tags.contains("ll.bossminion") || tags.contains("ll.hush.mob") || tags.contains("ll.raidboss")) {
                            if (!(mob.getTarget() instanceof Player)) targetNearestPlayer(mob);
                        }
                    }
                }
            }
            double max = attr(entity, Attribute.MAX_HEALTH, 100);
            double hp = entity.getHealth();
            int newPhase = hp <= max/3.0 ? 3 : (hp <= (max*2.0)/3.0 ? 2 : 1);
            if (newPhase > phase) { phase = newPhase; onPhaseStart(); }
            switch (id) {
                case "golias" -> tickGolias();
                case "skeleton_king" -> tickSkeleton();
                case "spider_queen" -> tickSpider();
                case "devourer" -> tickDevourer();
                case "ash_lord" -> tickAshLord();
                case "archmage" -> tickArchmage();
                case "abyss" -> tickAbyss();
                case "king_slime" -> tickKingSlime();
                case "bruxa_71" -> tickBruxa71();
                case "piglin_ancestral" -> tickPiglinAncestral();
                case "mestre_invocadores" -> tickMestreInvocadores();
                case "gravaton" -> tickGravaton();
                case "general_espectral" -> tickGeneralEspectral();
                case "craken_luz" -> tickCrakenLuz();
            }
        }

        void onPhaseStart() {
            String name = bossDisplayName(id);
            // texture/phase hooks
            entity.removeScoreboardTag("ll.phase1"); entity.removeScoreboardTag("ll.phase2"); entity.removeScoreboardTag("ll.phase3");
            entity.addScoreboardTag("ll.phase" + phase);
            entity.addScoreboardTag("ll.boss." + id);
            applyPhaseTextureHooks();
            for (Player p : nearbyPlayers(entity.getLocation(), 60)) {
                p.sendTitle("§c" + name, "§eFase " + phase, 10, 50, 10);
                playBossMusic(p, id, phase);
            }
            if (id.equals("golias")) {
                if (phase == 2) giveGoliasArmor();
                if (phase == 3) startGoliasVillagerEvent();
            }
            if (id.equals("spider_queen") && phase == 3) spiderAirPoison();
            if (id.equals("ash_lord")) {
                entity.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20*9999, 0, false, false));
                if (phase == 2) { broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fSinta o chão arder!"); }
                if (phase == 3) { giveAshLordPhase3(); broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fAgora você verá meu poder real!"); }
            }
            if (id.equals("archmage")) {
                if (phase == 2) broadcast(entity.getWorld(), "§5[Disciplo do I8] §fCriaturas, atendam ao meu chamado!");
                if (phase == 3) startArchmageShieldCycle();
            }
            if (id.equals("abyss")) {
                broadcast(entity.getWorld(), "§3[The Abyss] §fA escuridão se aproxima...");
            }
            if (id.equals("king_slime")) { if (phase==2) broadcast(entity.getWorld(),"§a[King Slime] §fO rei se divide!"); if (phase==3) broadcast(entity.getWorld(),"§a[King Slime] §fChuva de gosma!"); }
            if (id.equals("bruxa_71")) { if (phase==2) broadcast(entity.getWorld(),"§5[Bruxa do 71] §fPoções proibidas!"); if (phase==3) broadcast(entity.getWorld(),"§5[Bruxa do 71] §fO caldeirão vai transbordar!"); }
            if (id.equals("piglin_ancestral")) { if (phase==2) broadcast(entity.getWorld(),"§6[Piglin Ancestral] §fHorda dourada, ataquem!"); if (phase==3) broadcast(entity.getWorld(),"§6[Piglin Ancestral] §fFúria ancestral!"); }
            if (id.equals("mestre_invocadores")) { if (phase==2) broadcast(entity.getWorld(),"§d[Mestre dos Invocadores] §fSirvam-me!"); if (phase==3) broadcast(entity.getWorld(),"§d[Mestre dos Invocadores] §fO véu se abre!"); }
            if (id.equals("gravaton")) { if (phase==2) broadcast(entity.getWorld(),"§d[Gravaton] §fGravidade distorcida!"); if (phase==3) broadcast(entity.getWorld(),"§d[Gravaton] §fTudo será esmagado!"); }
            if (id.equals("general_espectral")) { if (phase==2) broadcast(entity.getWorld(),"§f[General Espectral] §fFantasmas, avancem!"); if (phase==3) broadcast(entity.getWorld(),"§f[General Espectral] §fNinguém escapa do véu!"); }
            if (id.equals("craken_luz")) { if (phase==2) broadcast(entity.getWorld(),"§b[CRAKEN DA LUZ] §fMaré luminosa!"); if (phase==3) broadcast(entity.getWorld(),"§b[CRAKEN DA LUZ] §fTempestade de luz!"); }
        }

        void tickGolias() {
            // phase 2: stronger hits (give iron shovel)
            if (phase >= 2 && entity.getEquipment() != null && entity.getEquipment().getItemInMainHand().getType() != Material.IRON_SHOVEL) {
                entity.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SHOVEL));
                entity.getEquipment().setItemInMainHandDropChance(0f);
            }
            // phase 3: can repeat villager event
            if (phase >= 3 && cdA == 0) { startGoliasVillagerEvent(); cdA = 12 * 20; }
            // summon extra zombies in phase 3
            if (phase >= 3 && cdB == 0) {
                for (int i=0;i<3;i++) { LivingEntity mz=spawnMinion(EntityType.ZOMBIE, entity.getLocation(), 16.0); targetNearestPlayer(mz);} 
                cdB = 6 * 20;
            }
        }

        void giveGoliasArmor() {
            if (entity.getEquipment() == null) return;
            int lvl = avgPlayerLevel(entity.getLocation(), 40);
            Material chest = lvl >= 40 ? Material.DIAMOND_CHESTPLATE : (lvl >= 25 ? Material.IRON_CHESTPLATE : Material.LEATHER_CHESTPLATE);
            Material legs = lvl >= 40 ? Material.DIAMOND_LEGGINGS : (lvl >= 25 ? Material.IRON_LEGGINGS : Material.LEATHER_LEGGINGS);
            Material boots = lvl >= 40 ? Material.DIAMOND_BOOTS : (lvl >= 25 ? Material.IRON_BOOTS : Material.LEATHER_BOOTS);
            entity.getEquipment().setChestplate(new ItemStack(chest));
            entity.getEquipment().setLeggings(new ItemStack(legs));
            entity.getEquipment().setBoots(new ItemStack(boots));
            entity.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SHOVEL));
            entity.getEquipment().setChestplateDropChance(0f); entity.getEquipment().setLeggingsDropChance(0f); entity.getEquipment().setBootsDropChance(0f); entity.getEquipment().setItemInMainHandDropChance(0f);
        }

        void startGoliasVillagerEvent() {
            int lvl = avgPlayerLevel(entity.getLocation(), 40);
            int count = Math.max(3, Math.min(5, 3 + (lvl >= 30 ? 1 : 0) + (lvl >= 50 ? 1 : 0) + (nearbyPlayers(entity.getLocation(), 40).size() >= 4 ? 1 : 0)));
            List<Player> players = nearbyPlayers(entity.getLocation(), 40);
            for (Player p : players) { p.sendTitle("§aPROTEJA OS VILLAGERS", "§fNão deixe eles morrerem!", 10, 60, 10); }
            String[] names = {"Joao","Maria","Pedro","Ana","Carlos","Lia","Rafa","Bruno","Mila","Tomas","Nina","Davi","Luna","Beto","Iris","Vitor","Helena","Caio","Sofia","Leo","Clara","Igor","Yara","Enzo","Lara"};
            List<Villager> villagers = new ArrayList<>();
            for (int i=0;i<count;i++) {
                Location s = entity.getLocation().clone().add(rng.nextInt(7)-3, 0, rng.nextInt(7)-3);
                Villager v = (Villager) entity.getWorld().spawnEntity(s, EntityType.VILLAGER);
                v.setCustomName(names[rng.nextInt(names.length)]);
                v.setCustomNameVisible(true);
                Villager.Profession[] profs = Villager.Profession.values(); v.setProfession(profs[rng.nextInt(profs.length)]);
                v.addScoreboardTag("ll.golias.villager");
                v.setPersistent(false);
                villagers.add(v);
            }
            // freeze boss briefly
            entity.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*10, 6, false, false));
            new BukkitRunnable() {
                int t = 0;
                @Override public void run() {
                    t += 2;
                    if (entity.isDead() || !entity.isValid()) { cleanupVillagers(villagers, false); cancel(); return; }
                    if (t >= 20) { // 20 seconds
                        boolean allAlive = villagers.stream().allMatch(v -> v != null && !v.isDead() && v.isValid());
                        List<Location> deadLocs = new ArrayList<>();
                        for (Villager v : villagers) {
                            if (v != null && (v.isDead() || !v.isValid())) deadLocs.add(v.getLocation().clone());
                        }
                        cleanupVillagers(villagers, !allAlive);
                        int lvlNow = avgPlayerLevel(entity.getLocation(), 40);
                        if (allAlive) {
                            broadcast(entity.getWorld(), "§a[Golias] §fOs villagers foram protegidos! Metade dos zumbis recuaram.");
                            removeHalfNormalZombies();
                        } else {
                            broadcast(entity.getWorld(), "§c[Golias] §fOs villagers caíram... só restaram os zumbis de armadura!");
                            // remove todos os zumbis normais e mantém/spawna apenas os alfas
                            removeNormalZombies();
                            for (Location dl : deadLocs) spawnAlphaZombie(dl, lvlNow);
                        }
                        cancel();
                        return;
                    }
                    // spawn zombies around and force them to target villagers
                    if (t % 2 == 0) {
                        LivingEntity z = spawnMinion(EntityType.ZOMBIE, entity.getLocation(), 20.0);
                        z.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20*30, 2, false, false));
                        z.addScoreboardTag("ll.golias.hunt");
                    }
                    // retarget all hunt zombies to villagers every tick-cycle
                    for (Entity ent : entity.getWorld().getNearbyEntities(entity.getLocation(), 40, 20, 40)) {
                        if (ent instanceof org.bukkit.entity.Mob mz && mz.getScoreboardTags().contains("ll.golias.hunt") && !mz.isDead()) {
                            LivingEntity targetV = null; double bd=Double.MAX_VALUE;
                            for (Villager vv : villagers) { if (vv!=null && !vv.isDead() && vv.isValid()) { double d=vv.getLocation().distanceSquared(mz.getLocation()); if(d<bd){bd=d; targetV=vv;} } }
                            if (targetV != null) mz.setTarget(targetV);
                        }
                    }
                }
            }.runTaskTimer(plugin, 40L, 40L);
        }

        void cleanupVillagers(List<Villager> villagers, boolean transformDead) {
            for (Villager v : villagers) {
                if (v != null && !v.isDead() && v.isValid()) v.remove();
            }
        }

        void spawnAlphaZombie(Location loc) { spawnAlphaZombie(loc, avgPlayerLevel(entity.getLocation(), 40)); }

        void spawnAlphaZombie(Location loc, int playerLevel) {
            Zombie z = (Zombie) loc.getWorld().spawnEntity(loc, EntityType.ZOMBIE);
            z.setCustomName("§cZumbi Alfa");
            z.setCustomNameVisible(true);
            AttributeInstance hp = z.getAttribute(Attribute.MAX_HEALTH); if (hp != null) { hp.setBaseValue(60); z.setHealth(60); }
            AttributeInstance dmg = z.getAttribute(Attribute.ATTACK_DAMAGE); if (dmg != null) dmg.setBaseValue(10);
            if (z.getEquipment() != null) {
                // armadura adaptativa ao nível do jogador (igual ao Golias)
                Material helmMat = playerLevel >= 40 ? Material.DIAMOND_HELMET : (playerLevel >= 25 ? Material.IRON_HELMET : Material.LEATHER_HELMET);
                Material chestMat = playerLevel >= 40 ? Material.DIAMOND_CHESTPLATE : (playerLevel >= 25 ? Material.IRON_CHESTPLATE : Material.LEATHER_CHESTPLATE);
                Material legsMat = playerLevel >= 40 ? Material.DIAMOND_LEGGINGS : (playerLevel >= 25 ? Material.IRON_LEGGINGS : Material.LEATHER_LEGGINGS);
                Material bootsMat = playerLevel >= 40 ? Material.DIAMOND_BOOTS : (playerLevel >= 25 ? Material.IRON_BOOTS : Material.LEATHER_BOOTS);
                z.getEquipment().setHelmet(ench(new ItemStack(helmMat)));
                z.getEquipment().setChestplate(ench(new ItemStack(chestMat)));
                z.getEquipment().setLeggings(ench(new ItemStack(legsMat)));
                z.getEquipment().setBoots(ench(new ItemStack(bootsMat)));
                z.getEquipment().setItemInMainHand(enchSword());
                z.getEquipment().setHelmetDropChance(0f); z.getEquipment().setChestplateDropChance(0f); z.getEquipment().setLeggingsDropChance(0f); z.getEquipment().setBootsDropChance(0f); z.getEquipment().setItemInMainHandDropChance(0f);
            }
            z.addScoreboardTag("ll.bossminion");
            z.addScoreboardTag("ll.golias.alpha");
            z.setPersistent(false);
            targetNearestPlayer(z);
        }

        void removeNormalZombies() {
            for (Entity ent : entity.getWorld().getNearbyEntities(entity.getLocation(), 60, 30, 60)) {
                if (!(ent instanceof Zombie z) || z.isDead() || !z.isValid()) continue;
                if (!z.getScoreboardTags().contains("ll.bossminion")) continue;
                if (z.getScoreboardTags().contains("ll.golias.alpha")) continue;
                // remove apenas zumbis normais do evento (não os alfas)
                z.remove();
            }
        }

        void removeHalfNormalZombies() {
            List<Zombie> normals = new ArrayList<>();
            for (Entity ent : entity.getWorld().getNearbyEntities(entity.getLocation(), 60, 30, 60)) {
                if (!(ent instanceof Zombie z) || z.isDead() || !z.isValid()) continue;
                if (!z.getScoreboardTags().contains("ll.bossminion")) continue;
                if (z.getScoreboardTags().contains("ll.golias.alpha")) continue;
                normals.add(z);
            }
            // remove metade (arredondando para cima) dos zumbis normais
            int toRemove = (normals.size() + 1) / 2;
            for (int i = 0; i < toRemove && i < normals.size(); i++) normals.get(i).remove();
        }

        void tickSkeleton() {
            if (phase >= 2 && cdA == 0) {
                // "momento enlouquecer": spin and shoot arrows around
                cdA = 3 * 20;
                new BukkitRunnable() {
                    int t=0;
                    @Override public void run() {
                        if (entity.isDead() || !entity.isValid()) { cancel(); return; }
                        t++;
                        Location loc = entity.getLocation();
                        double angle = (t * 40) % 360;
                        for (int i=0;i<4;i++) {
                            double a = Math.toRadians(angle + i*90);
                            Vector dir = new Vector(Math.cos(a), 0.15, Math.sin(a)).normalize().multiply(1.4);
                            Arrow ar = entity.getWorld().spawnArrow(entity.getEyeLocation(), dir, 1.6f, 8f);
                            ar.setShooter(entity);
                            ar.setDamage(6);
                            ar.setFireTicks(20*5);
                            if (rng.nextBoolean()) ar.addCustomEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*3, 1), true);
                            else ar.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 20*3, 0), true);
                        }
                        // move erratically
                        entity.setVelocity(new Vector((rng.nextDouble()-0.5)*0.6, 0.1, (rng.nextDouble()-0.5)*0.6));
                        if (t >= 20) cancel();
                    }
                }.runTaskTimer(plugin, 0L, 4L);
            }
            if (phase >= 3) {
                // switch between bow and netherite sword
                if (cdB == 0) {
                    cdB = 6 * 20;
                    boolean useSword = (age / 100) % 2 == 0;
                    if (entity.getEquipment() != null) {
                        entity.getEquipment().setItemInMainHand(new ItemStack(useSword ? Material.NETHERITE_SWORD : Material.BOW));
                        entity.getEquipment().setItemInMainHandDropChance(0f);
                    }
                    if (useSword) {
                        Player target = nearestPlayer(entity.getLocation(), 30);
                        if (target != null) entity.setVelocity(target.getLocation().toVector().subtract(entity.getLocation().toVector()).normalize().multiply(0.8));
                    }
                }
                if (cdC == 0) {
                    cdC = 25 * 20;
                    for (int i=0;i<2;i++) { LivingEntity sk=spawnMinion(EntityType.SKELETON, entity.getLocation(), 16.0); if(sk.getEquipment()!=null){sk.getEquipment().setItemInMainHand(new ItemStack(rng.nextBoolean()?Material.BOW:Material.IRON_SWORD)); sk.getEquipment().setItemInMainHandDropChance(0f);} targetNearestPlayer(sk);} 
                    { LivingEntity st=spawnMinion(EntityType.STRAY, entity.getLocation(), 16.0); if(st.getEquipment()!=null){st.getEquipment().setItemInMainHand(new ItemStack(Material.BOW)); st.getEquipment().setItemInMainHandDropChance(0f);} targetNearestPlayer(st);} 
                }
            }
        }

        void tickSpider() {
            if (phase >= 2 && cdA == 0) {
                cdA = 3 * 20;
                // web trap targets
                for (Player p : nearbyPlayers(entity.getLocation(), 25)) {
                    Block b = p.getLocation().getBlock();
                    if (b.getType() == Material.AIR) b.setType(Material.COBWEB);
                    Block b2 = p.getLocation().clone().add(0,1,0).getBlock();
                    if (rng.nextBoolean() && b2.getType() == Material.AIR) b2.setType(Material.COBWEB);
                    p.sendMessage("§2[Rainha Aranha] §fVocê foi preso em teias!");
                }
            }
            if (phase >= 3 && cdB == 0) {
                spiderAirPoison();
                cdB = 5 * 20;
            }
        }

        void spiderAirPoison() {
            List<Player> players = nearbyPlayers(entity.getLocation(), 35);
            if (players.isEmpty()) return;
            Location center = entity.getLocation().clone();
            entity.teleport(center.add(0, 3, 0));
            entity.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 60, 1, false, false));
            entity.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false));
            int lvl = avgPlayerLevel(entity.getLocation(), 40);
            int shots = Math.max(5, Math.min(10, 4 + players.size() + (lvl/15)));
            new BukkitRunnable() {
                int n=0;
                @Override public void run() {
                    if (entity.isDead() || !entity.isValid() || n >= shots) { cancel(); return; }
                    for (Player p : nearbyPlayers(entity.getLocation(), 35)) {
                        ThrownPotion pot = (ThrownPotion) entity.getWorld().spawnEntity(entity.getEyeLocation(), EntityType.SPLASH_POTION);
                        ItemStack item = new ItemStack(Material.SPLASH_POTION);
                        ItemMeta meta = item.getItemMeta();
                        if (meta instanceof org.bukkit.inventory.meta.PotionMeta pm) {
                            pm.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 20*6, 1), true);
                            pm.addCustomEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*4, 1), true);
                            item.setItemMeta(pm);
                        }
                        pot.setItem(item);
                        Vector dir = p.getEyeLocation().toVector().subtract(entity.getEyeLocation().toVector()).normalize().multiply(0.9);
                        pot.setVelocity(dir);
                    }
                    n++;
                }
            }.runTaskTimer(plugin, 10L, 10L);
        }

        void tickDevourer() {
            if (phase < 2) return;
            if (cdA == 0 && !charging) {
                cdA = phase >= 3 ? 4 * 20 : 6 * 20;
                startDevourerCharges();
            }
        }

        void startDevourerCharges() {
            int total = phase >= 3 ? 6 : 3;
            chargeCount = 0; charging = true;
            new BukkitRunnable() {
                @Override public void run() {
                    if (entity.isDead() || !entity.isValid() || chargeCount >= total) {
                        charging = false;
                        if (phase >= 2) {
                            // stun at end of sequence
                            stunEntity(entity, 20 * 4);
                            broadcast(entity.getWorld(), "§4[Devorador] §fO Devorador está atordoado! Ataquem agora!");
                        }
                        cancel(); return;
                    }
                    Player target = nearestPlayer(entity.getLocation(), 30);
                    if (target == null) { cancel(); charging=false; return; }
                    Vector dir = target.getLocation().toVector().subtract(entity.getLocation().toVector());
                    dir.setY(0); if (dir.lengthSquared() < 0.001) dir = new Vector(1,0,0);
                    dir = dir.normalize();
                    chargeDir = dir.clone();
                    // show red particle path
                    Location start = entity.getLocation().clone();
                    for (int i=1;i<=20;i++) {
                        Location p = start.clone().add(dir.clone().multiply(i));
                        entity.getWorld().spawnParticle(Particle.DUST, p.add(0,1,0), 4, 0.1,0.1,0.1, new Particle.DustOptions(Color.RED, 1.5f));
                    }
                    // charge
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (entity.isDead() || !entity.isValid()) return;
                        double speed = phase >= 3 ? 1.8 : 1.2;
                        entity.setVelocity(chargeDir.clone().multiply(speed).setY(0.2));
                        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1f, 0.8f);
                    }, 20L);
                    chargeCount++;
                }
            }.runTaskTimer(plugin, 0L, 30L);
            if (phase >= 3 && !minionWaveDone) {
                minionWaveDone = true;
                triggerDevourerRaid();
            }
        }

        void triggerDevourerRaid() {
            List<Player> players = nearbyPlayers(entity.getLocation(), 40);
            int lvl = avgPlayerLevel(entity.getLocation(), 40);
            int count = Math.max(3, Math.min(12, players.size() * 2 + (lvl / 10)));
            broadcast(entity.getWorld(), "§6[Devorador] §cUma invasão foi atraída pelo caos!");
            for (int i=0;i<count;i++) {
                EntityType type = (i % 3 == 0) ? EntityType.PILLAGER : (i % 3 == 1 ? EntityType.VINDICATOR : EntityType.WITCH);
                LivingEntity m = (LivingEntity) entity.getWorld().spawnEntity(entity.getLocation().clone().add(rng.nextInt(10)-5,0,rng.nextInt(10)-5), type);
                m.addScoreboardTag("ll.bossminion");
                m.setPersistent(false);
            }
        }

        void tickAshLord() {
            if (!introDone) {
                introDone = true;
                broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fVocê não é digno do meu poder.");
                // freeze boss and spawn subordinate
                entity.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*60*5, 10, false, false));
                entity.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20*60*5, 10, false, false));
                entity.setInvulnerable(true);
                LivingEntity sub = (LivingEntity) entity.getWorld().spawnEntity(entity.getLocation().clone().add(2,0,2), EntityType.WITHER_SKELETON);
                sub.setCustomName("§6Subordinado do Lorde das Cinzas");
                sub.setCustomNameVisible(true);
                AttributeInstance hp = sub.getAttribute(Attribute.MAX_HEALTH); if (hp!=null){ hp.setBaseValue(120); sub.setHealth(120); }
                if (sub.getEquipment()!=null) {
                    ItemStack helm = new ItemStack(Material.DIAMOND_HELMET); ItemStack chest = new ItemStack(Material.DIAMOND_CHESTPLATE);
                    ItemStack legs = new ItemStack(Material.DIAMOND_LEGGINGS); ItemStack boots = new ItemStack(Material.DIAMOND_BOOTS);
                    for (ItemStack a : new ItemStack[]{helm,chest,legs,boots}) a.addUnsafeEnchantment(Enchantment.PROTECTION, 2);
                    ItemStack sword = new ItemStack(Material.DIAMOND_SWORD); sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 3);
                    sub.getEquipment().setHelmet(helm); sub.getEquipment().setChestplate(chest); sub.getEquipment().setLeggings(legs); sub.getEquipment().setBoots(boots); sub.getEquipment().setItemInMainHand(sword);
                    sub.getEquipment().setHelmetDropChance(0f); sub.getEquipment().setChestplateDropChance(0f); sub.getEquipment().setLeggingsDropChance(0f); sub.getEquipment().setBootsDropChance(0f); sub.getEquipment().setItemInMainHandDropChance(0f);
                }
                sub.addScoreboardTag("ll.bossminion");
                subordinate = sub.getUniqueId();
            }
            // wait for subordinate death
            if (subordinate != null) {
                Entity sub = Bukkit.getEntity(subordinate);
                if (sub == null || sub.isDead() || !sub.isValid()) {
                    subordinate = null;
                    broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fSe quer que as coisas saiam como planejado, faça você mesmo.");
                    // dramatic sequence
                    List<Player> players = nearbyPlayers(entity.getLocation(), 40);
                    for (Player p : players) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20*8, 10, false, false));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 20*8, 128, false, false)); // cannot jump
                    }
                    new BukkitRunnable() {
                        int step = 0;
                        @Override public void run() {
                            List<Player> ps = nearbyPlayers(entity.getLocation(), 40);
                            if (step == 0) {
                                for (Player p : ps) { p.damage(0.1); p.setHealth(Math.max(1.0, p.getHealth() - 4.0)); }
                            } else if (step < 6) {
                                for (Player p : ps) { if (p.getHealth() > 1.0) { p.damage(0.1); p.setHealth(Math.max(1.0, p.getHealth() - 4.0)); } }
                            } else if (step == 6) {
                                broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fVocês são fracos.");
                            } else if (step == 9) {
                                broadcast(entity.getWorld(), "§c[Lorde das Cinzas] §fVou fazer com que sejam dignos de mim.");
                                for (Player p : ps) {
                                    p.setHealth(Math.max(1.0, p.getAttribute(Attribute.MAX_HEALTH).getValue()));
                                    p.setFoodLevel(20); p.setSaturation(20f);
                                    p.removePotionEffect(PotionEffectType.SLOWNESS);
                                    p.removePotionEffect(PotionEffectType.JUMP_BOOST);
                                }
                                entity.removePotionEffect(PotionEffectType.SLOWNESS);
                                entity.removePotionEffect(PotionEffectType.RESISTANCE);
                                entity.setInvulnerable(false);
                                cancel();
                                return;
                            }
                            step++;
                        }
                    }.runTaskTimer(plugin, 20L, 20L);
                }
                return;
            }

            if (phase >= 2 && cdA == 0) {
                cdA = 3 * 20;
                ashLordLavaSpread();
            }
            if (phase >= 2 && cdB == 0) {
                cdB = 3 * 20;
                // shoot wither skulls
                for (Player p : nearbyPlayers(entity.getLocation(), 30)) {
                    Vector dir = p.getEyeLocation().toVector().subtract(entity.getEyeLocation().toVector()).normalize().multiply(phase >= 3 ? 1.4 : 0.7);
                    WitherSkull skull = (WitherSkull) entity.getWorld().spawnEntity(entity.getEyeLocation(), EntityType.WITHER_SKULL);
                    skull.setDirection(dir);
                    skull.setVelocity(dir);
                    skull.setShooter(entity);
                    skull.setIsIncendiary(false);
                    skull.setYield(0f);
                }
            }
            if (phase >= 3) {
                // move faster
                entity.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1, false, false));
            }
            entity.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false));
        }

        void giveAshLordPhase3() {
            if (entity.getEquipment() == null) return;
            entity.getEquipment().setHelmet(enchProt(new ItemStack(Material.NETHERITE_HELMET)));
            entity.getEquipment().setChestplate(enchProt(new ItemStack(Material.NETHERITE_CHESTPLATE)));
            entity.getEquipment().setLeggings(enchProt(new ItemStack(Material.NETHERITE_LEGGINGS)));
            entity.getEquipment().setBoots(enchProt(new ItemStack(Material.NETHERITE_BOOTS)));
            ItemStack sword = new ItemStack(Material.NETHERITE_SWORD); sword.addUnsafeEnchantment(Enchantment.SHARPNESS, 3);
            entity.getEquipment().setItemInMainHand(sword);
            entity.getEquipment().setHelmetDropChance(0f); entity.getEquipment().setChestplateDropChance(0f); entity.getEquipment().setLeggingsDropChance(0f); entity.getEquipment().setBootsDropChance(0f); entity.getEquipment().setItemInMainHandDropChance(0f);
        }

        void ashLordLavaSpread() {
            Location c = entity.getLocation();
            int r = 10;
            for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++) {
                if (x*x+z*z > r*r) continue;
                if (rng.nextDouble() > 0.15) continue;
                Block b = c.getWorld().getHighestBlockAt(c.getBlockX()+x, c.getBlockZ()+z).getRelative(0,0,0);
                // find ground near boss level
                Block ground = c.clone().add(x, -1, z).getBlock();
                for (int dy=2; dy>=-3; dy--) {
                    Block t = c.clone().add(x, dy, z).getBlock();
                    if (t.getType().isSolid() && t.getType()!=Material.BEDROCK && t.getType()!=Material.BARRIER) { ground = t; break; }
                }
                Material m = ground.getType();
                if (m==Material.BEDROCK || m==Material.BARRIER || m==Material.END_PORTAL_FRAME) continue;
                if (m == Material.LAVA || m == Material.MAGMA_BLOCK) { ground.setType(Material.LAVA); continue; }
                if (m == Material.CRYING_OBSIDIAN) { ground.setType(Material.MAGMA_BLOCK); continue; }
                if (m == Material.OBSIDIAN || m == Material.STONE || m == Material.COBBLESTONE || m == Material.DEEPSLATE) { ground.setType(Material.CRYING_OBSIDIAN); continue; }
                if (m.isSolid()) ground.setType(Material.STONE);
            }
        }

        void tickArchmage() {
            // rename display
            if (entity.getCustomName() == null || entity.getCustomName().toLowerCase(Locale.ROOT).contains("arquimago")) {
                String base = entity.getCustomName() == null ? "Disciplo do I8" : entity.getCustomName().replace("Arquimago", "Disciplo do I8").replace("Arquimago", "Disciplo do I8");
                entity.setCustomName(base);
            }
            if (cdA == 0) {
                cdA = 3 * 20;
                // teleport
                Location base = entity.getLocation();
                Location tp = base.clone().add(rng.nextInt(16)-8, 0, rng.nextInt(16)-8);
                tp.setY(base.getY());
                entity.teleport(tp);
                entity.getWorld().spawnParticle(Particle.PORTAL, tp, 40, 0.5,1,0.5, 0.1);
            }
            if (cdB == 0) {
                cdB = phase == 1 ? 8*20 : 7*20;
                // summon mobs
                LivingEntity v = spawnMinion(EntityType.VEX, entity.getLocation(), 16); targetNearestPlayer(v);
                LivingEntity z = spawnMinion(EntityType.ZOMBIE, entity.getLocation(), 16); targetNearestPlayer(z);
                LivingEntity sk = spawnMinion(EntityType.SKELETON, entity.getLocation(), 16); targetNearestPlayer(sk);
                if (phase >= 2) {
                    // pentagram: particles in circle + animals
                    Location c = entity.getLocation();
                    for (int i=0;i<36;i++) {
                        double a = Math.toRadians(i*10);
                        c.getWorld().spawnParticle(Particle.WITCH, c.clone().add(Math.cos(a)*4,0.1,Math.sin(a)*4), 2,0,0,0,0);
                    }
                    targetNearestPlayer(spawnStrongAnimal(EntityType.SNIFFER));
                    targetNearestPlayer(spawnStrongAnimal(EntityType.POLAR_BEAR));
                    LivingEntity panda = spawnStrongAnimal(EntityType.PANDA);
                    if (panda instanceof Panda pd) { try { pd.setMainGene(Panda.Gene.BROWN); pd.setHiddenGene(Panda.Gene.BROWN); } catch (Throwable ignored) {} }
                    targetNearestPlayer(panda);
                    targetNearestPlayer(spawnStrongAnimal(EntityType.PARROT));
                    targetNearestPlayer(spawnStrongAnimal(EntityType.FROG));
                    targetNearestPlayer(spawnStrongAnimal(EntityType.FOX));
                    broadcast(entity.getWorld(), "§5[Disciplo do I8] §fO pentagrama responde ao meu chamado!");
                }
            }
            if (phase >= 3 && cdC == 0 && crystals.isEmpty()) {
                startArchmageShieldCycle();
                cdC = 10 * 20;
            }
            if (phase >= 3) {
                // if crystals all broken, drop shield
                crystals.removeIf(id -> { Entity e = Bukkit.getEntity(id); return e==null || e.isDead() || !e.isValid(); });
                if (!shieldBlocks.isEmpty() && crystals.isEmpty()) {
                    clearShield();
                    broadcast(entity.getWorld(), "§aO escudo do Disciplo do I8 caiu!");
                    entity.removePotionEffect(PotionEffectType.RESISTANCE);
                }
                // push players and restore shield on damage threshold
                double max = attr(entity, Attribute.MAX_HEALTH, 100);
                double pct = (entity.getHealth()/max)*100.0;
                if (shieldCycles > 0 && shieldCycles < 3 && pct < lastShieldHealthMark - 10) {
                    lastShieldHealthMark = (int)pct;
                    for (Player p : nearbyPlayers(entity.getLocation(), 10)) {
                        Vector v = p.getLocation().toVector().subtract(entity.getLocation().toVector()).normalize().multiply(1.8).setY(0.6);
                        p.setVelocity(v);
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 5, false, false));
                    }
                    startArchmageShieldCycle();
                }
            }
        }

        void startArchmageShieldCycle() {
            if (phase < 3) return;
            if (shieldCycles >= 3) return;
            clearShield();
            crystals.clear();
            shieldCycles++;
            Location c = entity.getLocation().clone();
            // shield ring (taller)
            for (int i=0;i<24;i++) {
                double a = Math.toRadians(i*15);
                for (int y=0;y<=4;y++) {
                    Block b = c.clone().add(Math.cos(a)*3, y, Math.sin(a)*3).getBlock();
                    if (b.getType() == Material.AIR || b.getType() == Material.PURPLE_STAINED_GLASS) b.setType(Material.PURPLE_STAINED_GLASS);
                }
            }
            // simpler: store locations by placing blocks and not tracking UUIDs badly
            // pillars/crystals
            for (int i=0;i<3;i++) {
                double a = Math.toRadians(i*120);
                Location pLoc = c.clone().add(Math.cos(a)*8, 0, Math.sin(a)*8);
                Block base = pLoc.getBlock(); if (base.getType()==Material.AIR) base.setType(Material.OBSIDIAN);
                Block top = base.getRelative(0,1,0); if (top.getType()==Material.AIR) top.setType(Material.OBSIDIAN);
                EnderCrystal crystal = (EnderCrystal) c.getWorld().spawnEntity(top.getRelative(0,1,0).getLocation().add(0.5,0,0.5), EntityType.END_CRYSTAL);
                crystal.setShowingBottom(false);
                crystal.setInvulnerable(false);
                try { crystal.setBeamTarget(entity.getLocation().clone().add(0,1,0)); } catch (Throwable ignored) {}
                crystal.addScoreboardTag("ll.archmage.crystal"); crystal.addScoreboardTag("ll.bossminion");
                crystals.add(crystal.getUniqueId());
            }
            entity.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20*60, 4, false, false));
            for (Player p : nearbyPlayers(c, 40)) {
                p.sendTitle("§5Quebre os Pilares!", "§fDestrua os cristais do End", 10, 60, 10);
                p.sendMessage("§5[Disciplo do I8] §fVocês nunca quebrarão meu escudo!");
            }
        }

        void clearShield() {
            if (entity == null) return;
            Location c = entity.getLocation();
            int r=5;
            for (int x=-r;x<=r;x++) for (int y=-1;y<=5;y++) for (int z=-r;z<=r;z++) {
                Block b = c.clone().add(x,y,z).getBlock();
                if (b.getType()==Material.PURPLE_STAINED_GLASS) b.setType(Material.AIR);
            }
        }

        void tickAbyss() {
            if (phase == 1 && cdB == 0) { cdB = 10*20; for (Player p : nearbyPlayers(entity.getLocation(), 25)) { p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false)); p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 0.8f, 1f); p.sendMessage("§3[The Abyss] §7Você sente o chão tremer..."); } }
            // rename
            if (entity.getCustomName() == null || entity.getCustomName().toLowerCase(Locale.ROOT).contains("abismo")) {
                String base = entity.getCustomName() == null ? "The Abyss" : entity.getCustomName().replace("O Abismo","The Abyss").replace("Abismo","The Abyss");
                entity.setCustomName(base);
            }
            // efeito de medo/ tremor (sem congelar de verdade)
            if (age % 20 == 0) {
                for (Player p : nearbyPlayers(entity.getLocation(), 30)) {
                    p.spawnParticle(Particle.SCULK_SOUL, p.getLocation().add(0,1,0), 8, 0.3,0.5,0.3, 0.01);
                    p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 0.5f, 1f);
                    try { int max = p.getMaxFreezeTicks(); if (max > 0) p.setFreezeTicks(Math.min(max - 1, 30)); } catch (Throwable ignored) {}
                }
            }
            // nerf warden melee feel by giving players brief resistance periodically? no, better keep boss strong but fair.
            if (phase >= 2 && cdA == 0 && !abyssDark) {
                abyssDark = true; abyssDarkTicks = 20 * 20; cdA = 6 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 40)) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 20*20, 0, false, false));
                    p.sendTitle("§3AGACHE-SE SE QUISER FICAR VIVO", "§fO Warden perdeu vocês de vista...", 10, 60, 10);
                }
                // place sculk decoration around
                Location c = entity.getLocation();
                for (int x=-8;x<=8;x++) for (int z=-8;z<=8;z++) {
                    if (rng.nextDouble()>0.2) continue;
                    Block b = c.clone().add(x,-1,z).getBlock();
                    if (b.getType().isSolid() && b.getType()!=Material.BEDROCK && b.getType()!=Material.BARRIER) b.setType(Material.SCULK);
                }
                // drop relic item
                Location itemLoc = c.clone().add(rng.nextInt(12)-6, 1, rng.nextInt(12)-6);
                ItemStack relic = new ItemStack(Material.ECHO_SHARD);
                ItemMeta meta = relic.getItemMeta(); meta.setDisplayName("§3Relíquia do Abismo"); relic.setItemMeta(meta);
                Item dropped = c.getWorld().dropItem(itemLoc, relic);
                dropped.setGlowing(true);
                dropped.setUnlimitedLifetime(true);
                abyssItemLoc = itemLoc;
                dropped.addScoreboardTag("ll.abyss.relic");
            }
            if (abyssDark) {
                abyssDarkTicks--;
                if (entity instanceof org.bukkit.entity.Mob mobA) { if (mobA.getTarget() instanceof Player tp && tp.isSneaking()) mobA.setTarget(null); }
                // punish standing players (controlled damage)
                for (Player p : nearbyPlayers(entity.getLocation(), 35)) {
                    if (!p.isSneaking() && rng.nextDouble() < 0.08) {
                        p.damage(12.0, entity);
                        p.sendMessage("§3[The Abyss] §cO Warden ouviu você! Agache-se!");
                        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1f, 1f);
                    }
                }
                // check relic pickup
                boolean relicGone = true;
                for (Entity e : entity.getWorld().getNearbyEntities(entity.getLocation(), 40, 20, 40)) {
                    if (e instanceof Item it && it.getScoreboardTags().contains("ll.abyss.relic")) { relicGone = false; break; }
                }
                if (relicGone || abyssDarkTicks <= 0) {
                    abyssDark = false;
                    for (Player p : nearbyPlayers(entity.getLocation(), 40)) {
                        p.removePotionEffect(PotionEffectType.DARKNESS);
                        p.sendTitle("§aSeguro!", "§fA escuridão recuou.", 10, 40, 10);
                    }
                }
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 4 * 20;
                abyssSonicBursts();
            }
            if (phase >= 3 && cdC == 0) {
                cdC = 9 * 20;
                abyssGroundBursts();
            }
        }

        void abyssSonicBursts() {
            Location c = entity.getLocation().clone();
            broadcast(entity.getWorld(), "§3[The Abyss] §fRajadas sônicas!");
            // 4 directions then diagonals
            new BukkitRunnable() {
                int step = 0;
                @Override public void run() {
                    if (entity.isDead() || !entity.isValid() || step >= 2) { cancel(); return; }
                    List<Vector> dirs = new ArrayList<>();
                    if (step == 0) {
                        dirs.add(new Vector(1,0,0)); dirs.add(new Vector(-1,0,0)); dirs.add(new Vector(0,0,1)); dirs.add(new Vector(0,0,-1));
                    } else {
                        dirs.add(new Vector(1,0,1)); dirs.add(new Vector(1,0,-1)); dirs.add(new Vector(-1,0,1)); dirs.add(new Vector(-1,0,-1));
                    }
                    for (Vector d : dirs) {
                        for (int i=1;i<=18;i++) {
                            Location p = c.clone().add(d.clone().normalize().multiply(i)).add(0,1,0);
                            entity.getWorld().spawnParticle(Particle.SONIC_BOOM, p, 1, 0,0,0,0);
                            for (Player pl : nearbyPlayers(p, 2.0)) {
                                pl.damage(10.0, entity);
                                pl.setVelocity(d.clone().normalize().multiply(1.2).setY(0.4));
                            }
                        }
                    }
                    entity.getWorld().playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 2f, 1f);
                    step++;
                }
            }.runTaskTimer(plugin, 0L, 25L);
        }

        void abyssGroundBursts() {
            List<Player> players = nearbyPlayers(entity.getLocation(), 30);
            for (Player p : players) {
                Location t = p.getLocation().getBlock().getLocation();
                new BukkitRunnable() {
                    int stage=0;
                    @Override public void run() {
                        if (stage == 0) { markGround(t, Particle.DUST, Color.RED); }
                        else if (stage == 1) { markGround(t, Particle.DUST, Color.BLUE); }
                        else {
                            markGround(t, Particle.SONIC_BOOM, null);
                            t.getWorld().playSound(t, Sound.ENTITY_WARDEN_SONIC_BOOM, 1f, 1.2f);
                            for (Player near : nearbyPlayers(t, 2.5)) {
                                near.damage(12.0, entity); // ignores armor feel? still damage; armor reduces but boss is strong
                                near.setVelocity(near.getVelocity().setY(1.2));
                                near.sendMessage("§3[The Abyss] §cRajada sônica do chão!");
                            }
                            cancel(); return;
                        }
                        stage++;
                    }
                }.runTaskTimer(plugin, 0L, 15L);
            }
        }

        void markGround(Location t, Particle particle, Color color) {
            for (int x=0;x<2;x++) for (int z=0;z<2;z++) {
                Location p = t.clone().add(x+0.5, 0.2, z+0.5);
                if (particle == Particle.SONIC_BOOM) t.getWorld().spawnParticle(Particle.SONIC_BOOM, p, 1,0,0,0,0);
                else t.getWorld().spawnParticle(Particle.DUST, p, 8, 0.2,0.05,0.2, new Particle.DustOptions(color, 1.2f));
            }
        }

        void tickKingSlime() {
            if (phase >= 2 && cdA == 0) {
                cdA = 3 * 20;
                // Limite de slimes vivos: o Rei Slime não pode multiplicar infinitamente
                final int maxSlimes = phase >= 3 ? 8 : 6;
                int alive = 0;
                for (Entity en : entity.getWorld().getNearbyEntities(entity.getLocation(), 40, 30, 40)) {
                    if (en instanceof Slime && !en.isDead() && en.isValid() && en.getScoreboardTags().contains("ll.bossminion")) alive++;
                }
                int toSpawn = Math.max(0, Math.min(3, maxSlimes - alive));
                for (int i=0;i<toSpawn;i++) spawnMinion(EntityType.SLIME, entity.getLocation(), 16.0);
                for (Player p : nearbyPlayers(entity.getLocation(), 20)) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, false));
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 6 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 25)) {
                    Location t = p.getLocation();
                    t.getWorld().spawnParticle(Particle.ITEM_SLIME, t.add(0,1,0), 40, 1,1,1, 0.1);
                    p.damage(4.0, entity);
                    p.setVelocity(p.getVelocity().setY(0.8));
                }
            }
        }

        void tickBruxa71() {
            if (phase >= 2 && cdA == 0) {
                cdA = 3 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 20)) {
                    ThrownPotion pot = (ThrownPotion) entity.getWorld().spawnEntity(entity.getEyeLocation(), EntityType.SPLASH_POTION);
                    ItemStack item = new ItemStack(Material.SPLASH_POTION);
                    ItemMeta meta = item.getItemMeta();
                    if (meta instanceof org.bukkit.inventory.meta.PotionMeta pm) {
                        pm.addCustomEffect(new PotionEffect(PotionEffectType.POISON, 20*5, 1), true);
                        pm.addCustomEffect(new PotionEffect(PotionEffectType.WEAKNESS, 20*6, 0), true);
                        item.setItemMeta(pm);
                    }
                    pot.setItem(item);
                    pot.setVelocity(p.getEyeLocation().toVector().subtract(entity.getEyeLocation().toVector()).normalize().multiply(0.8));
                }
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 6 * 20;
                spawnMinion(EntityType.CAVE_SPIDER, entity.getLocation(), 12);
                spawnMinion(EntityType.SILVERFISH, entity.getLocation(), 8);
                entity.getWorld().spawnParticle(Particle.WITCH, entity.getLocation().add(0,1,0), 80, 2,1,2, 0.1);
            }
        }

        void tickPiglinAncestral() {
            if (phase >= 2 && cdA == 0) {
                cdA = 6 * 20;
                for (int i=0;i<3;i++) spawnMinion(EntityType.PIGLIN_BRUTE, entity.getLocation(), 30);
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 4 * 20;
                entity.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20*6, 1, false, false));
                entity.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20*6, 1, false, false));
                for (Player p : nearbyPlayers(entity.getLocation(), 6)) { p.damage(6.0, entity); p.setVelocity(p.getLocation().toVector().subtract(entity.getLocation().toVector()).normalize().multiply(1.1).setY(0.4)); }
            }
        }

        void tickMestreInvocadores() {
            if (phase >= 2 && cdA == 0) {
                cdA = 5 * 20;
                spawnMinion(EntityType.VEX, entity.getLocation(), 10);
                spawnMinion(EntityType.VEX, entity.getLocation(), 10);
                spawnMinion(EntityType.ZOMBIE, entity.getLocation(), 20);
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 6 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 20)) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, false));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, false));
                }
                spawnMinion(EntityType.EVOKER, entity.getLocation(), 24);
            }
        }

        void tickGravaton() {
            if (phase >= 2 && cdA == 0) {
                cdA = 4 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 18)) {
                    Vector pull = entity.getLocation().toVector().subtract(p.getLocation().toVector()).normalize().multiply(0.9).setY(0.2);
                    p.setVelocity(pull);
                    p.sendMessage("§d[Gravaton] §fGravidade alterada!");
                }
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 5 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 14)) {
                    p.setVelocity(new Vector(0, 1.1, 0));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 40, 1, false, false));
                    p.damage(4.0, entity);
                }
            }
        }

        void tickGeneralEspectral() {
            if (phase >= 2 && cdA == 0) {
                cdA = 5 * 20;
                for (int i=0;i<3;i++) spawnMinion(EntityType.VEX, entity.getLocation(), 10);
                entity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 0, false, false));
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 4 * 20;
                Location c = entity.getLocation();
                for (Player p : nearbyPlayers(c, 18)) {
                    p.teleport(c.clone().add(rng.nextInt(6)-3, 0, rng.nextInt(6)-3));
                    p.damage(5.0, entity);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false));
                    p.sendMessage("§f[General Espectral] §cO véu espectral te alcançou!");
                }
            }
        }

        void tickCrakenLuz() {
            // Voo: o Craken flutua e circula os jogadores acima do chão (sem gravidade)
            entity.setGravity(false);
            Location loc = entity.getLocation();
            Player flightTarget = nearestPlayer(loc, 48);
            if (flightTarget != null) {
                double angle = age * 0.07;
                double radius = Math.max(5.5, 8.0 - playersNear(loc, 48) * 0.25);
                Location desired = flightTarget.getLocation().clone().add(
                        Math.cos(angle) * radius, 4.5 + Math.sin(age * 0.12) * 0.6, Math.sin(angle) * radius);
                // não voa para fora do chão/piso da arena
                double minY = flightTarget.getLocation().getY() + 2.5;
                if (desired.getY() < minY) desired.setY(minY);
                Vector dir = desired.toVector().subtract(loc.toVector());
                double dist = dir.length();
                if (dist > 0.15) {
                    dir.multiply(1.0 / dist);
                    entity.setVelocity(dir.multiply(Math.min(0.55, 0.16 + dist * 0.05)));
                } else {
                    entity.setVelocity(new Vector(0, 0.02, 0));
                }
            } else {
                // Sem alvo: paira e sobe suavemente se estiver baixo
                entity.setVelocity(new Vector(Math.cos(age * 0.05) * 0.12,
                        age % 40 < 20 ? 0.03 : 0.0, Math.sin(age * 0.05) * 0.12));
            }
            if (age % 4 == 0) {
                entity.getWorld().spawnParticle(Particle.END_ROD, entity.getLocation().add(0, 0.4, 0), 6, 0.4, 0.3, 0.4, 0.01);
            }
            if (phase >= 2 && cdA == 0) {
                cdA = 4 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 20)) {
                    entity.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0,1,0), 30, 0.5,1,0.5, 0.02);
                    p.damage(4.0, entity);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 80, 0, false, false));
                }
            }
            if (phase >= 3 && cdB == 0) {
                cdB = 5 * 20;
                for (Player p : nearbyPlayers(entity.getLocation(), 25)) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, false));
                    p.setVelocity(p.getLocation().toVector().subtract(entity.getLocation().toVector()).normalize().multiply(1.2).setY(0.5));
                    p.damage(6.0, entity);
                }
                entity.getWorld().strikeLightningEffect(entity.getLocation());
            }
        }

        String bossDisplayName(String id) {
            return switch (id) {
                case "golias" -> "Golias";
                case "skeleton_king" -> "Rei Esqueleto";
                case "spider_queen" -> "Rainha Aranha";
                case "devourer" -> "Devorador";
                case "ash_lord" -> "Lorde das Cinzas";
                case "archmage" -> "Disciplo do I8";
                case "abyss" -> "The Abyss";
                case "king_slime" -> "King Slime";
                case "bruxa_71" -> "Bruxa do 71";
                case "piglin_ancestral" -> "Piglin Ancestral";
                case "mestre_invocadores" -> "Mestre dos Invocadores";
                case "gravaton" -> "Gravaton";
                case "general_espectral" -> "General Espectral";
                case "craken_luz" -> "CRAKEN DA LUZ";
                default -> BossWeapons.bossName(id);
            };
        }

        void playBossMusic(Player p, String id, int phase) {
            // Resource-pack hook (custom sound name). Safe if RP absent (client will just ignore missing sound in many cases; also catch).
            try { p.playSound(p.getLocation(), "llsmp.music." + id, 0.8f, 1.0f); } catch (Throwable ignored) {}
            // Built-in vanilla fallback (copyright-safe in-game sounds)
            Sound sound = switch (id) {
                case "golias" -> Sound.MUSIC_DISC_MALL;
                case "skeleton_king" -> Sound.MUSIC_DISC_STRAD;
                case "spider_queen" -> Sound.MUSIC_DISC_CAT;
                case "devourer" -> Sound.MUSIC_DISC_PIGSTEP;
                case "ash_lord" -> Sound.MUSIC_DISC_WARD;
                case "archmage" -> Sound.MUSIC_DISC_MELLOHI;
                case "abyss" -> Sound.MUSIC_DISC_OTHERSIDE;
                case "king_slime" -> Sound.MUSIC_DISC_CHIRP;
                case "bruxa_71" -> Sound.MUSIC_DISC_FAR;
                case "piglin_ancestral" -> Sound.MUSIC_DISC_PIGSTEP;
                case "mestre_invocadores" -> Sound.MUSIC_DISC_MELLOHI;
                case "gravaton" -> Sound.MUSIC_DISC_5;
                case "general_espectral" -> Sound.MUSIC_DISC_13;
                case "craken_luz" -> Sound.MUSIC_DISC_WAIT;
                default -> Sound.ENTITY_WITHER_SPAWN;
            };
            p.playSound(p.getLocation(), sound, 0.5f, 1.0f);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.3f, 1.4f);
        }

        void applyPhaseTextureHooks() {
            // Hook for resource pack / future models: phase tags + optional name color suffix
            if (entity.getEquipment() == null) return;
            // Give visual equipment cues by phase (can be overridden by texture pack using CMD later)
            if (phase == 2) {
                entity.addScoreboardTag("ll.texture.phase2");
            } else if (phase == 3) {
                entity.addScoreboardTag("ll.texture.phase3");
            }
            // Boss-specific visual cues
            if (id.equals("king_slime") && entity instanceof Slime slime) {
                slime.setSize(Math.min(10, 4 + phase));
            }
            if (id.equals("craken_luz")) {
                entity.setGlowing(phase >= 2);
            }
            if (id.equals("general_espectral")) {
                if (phase >= 3) entity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 20*10, 0, false, false));
            }
        }

        void cleanup() {
            clearShield();
            for (UUID id : crystals) { Entity e = Bukkit.getEntity(id); if (e != null) e.remove(); }
            if (subordinate != null) { Entity e = Bukkit.getEntity(subordinate); if (e != null && e.isValid() && e.getScoreboardTags().contains("ll.bossminion")) e.remove(); }
            cleanupArena();
        }

        void cleanupArena() {
            if (entity == null) return;
            Location c = entity.getLocation();
            World w = c.getWorld();
            int r = 35;
            // remove minions/items
            for (Entity e : w.getNearbyEntities(c, r, 20, r)) {
                if (e instanceof Player) continue;
                if (e.getScoreboardTags().contains("ll.bossminion") || e.getScoreboardTags().contains("ll.golias.villager") || e.getScoreboardTags().contains("ll.abyss.relic") || e.getScoreboardTags().contains("ll.archmage.crystal")) {
                    e.remove();
                }
                if (e instanceof Item it) {
                    String name = it.getItemStack().hasItemMeta() && it.getItemStack().getItemMeta().hasDisplayName() ? it.getItemStack().getItemMeta().getDisplayName() : "";
                    if (name.contains("Relíquia do Abismo") || it.getScoreboardTags().contains("ll.abyss.relic")) it.remove();
                }
            }
            // clean common pollution blocks
            for (int x=-r; x<=r; x++) for (int z=-r; z<=r; z++) for (int y=-4; y<=8; y++) {
                Block b = c.clone().add(x,y,z).getBlock();
                Material m = b.getType();
                if (m == Material.COBWEB || m == Material.SCULK || m == Material.SCULK_VEIN || m == Material.PURPLE_STAINED_GLASS) {
                    b.setType(Material.AIR);
                }
                // ash lord lava transformation cleanup
                if (m == Material.LAVA || m == Material.MAGMA_BLOCK || m == Material.CRYING_OBSIDIAN) {
                    b.setType(Material.STONE_BRICKS);
                }
            }
        }

        // helpers
        List<Player> nearbyPlayers(Location loc, double r) {
            List<Player> out = new ArrayList<>();
            for (Entity e : loc.getWorld().getNearbyEntities(loc, r, r, r)) if (e instanceof Player p && !p.isDead() && p.getGameMode()!=GameMode.SPECTATOR) out.add(p);
            return out;
        }
        int playersNear(Location loc, double r) { return nearbyPlayers(loc, r).size(); }
        Player nearestPlayer(Location loc, double r) {
            Player best=null; double bestD=Double.MAX_VALUE;
            for (Player p : nearbyPlayers(loc,r)) { double d=p.getLocation().distanceSquared(loc); if(d<bestD){bestD=d; best=p;} }
            return best;
        }
        int avgPlayerLevel(Location loc, double r) {
            List<Player> ps = nearbyPlayers(loc,r); if (ps.isEmpty()) return 10;
            int sum=0; for (Player p:ps) sum += p.getLevel(); return sum/ps.size();
        }
        double attr(LivingEntity e, Attribute a, double def) { AttributeInstance i=e.getAttribute(a); return i==null?def:i.getValue(); }
        void broadcast(World w, String msg) { for (Player p : w.getPlayers()) p.sendMessage(msg); }
        void stunEntity(LivingEntity e, int ticks) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, 10, false, false));
            e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, ticks, 2, false, false));
            e.setVelocity(new Vector(0,0,0));
        }
        void targetNearestPlayer(LivingEntity mob) {
            if (!(mob instanceof org.bukkit.entity.Mob m)) return;
            Player p = nearestPlayer(mob.getLocation(), 30);
            if (p != null) m.setTarget(p);
        }
        LivingEntity spawnMinion(EntityType type, Location loc, double hp) {
            LivingEntity m = (LivingEntity) loc.getWorld().spawnEntity(loc.clone().add(rng.nextInt(6)-3,0,rng.nextInt(6)-3), type);
            m.addScoreboardTag("ll.bossminion");
            m.setPersistent(false);
            m.setRemoveWhenFarAway(false);
            AttributeInstance mh = m.getAttribute(Attribute.MAX_HEALTH); if (mh!=null) { mh.setBaseValue(Math.max(mh.getBaseValue(), hp)); m.setHealth(Math.min(mh.getBaseValue(), hp)); }
            if (m instanceof org.bukkit.entity.Mob mob) mob.setAware(true);
            targetNearestPlayer(m);
            return m;
        }
        LivingEntity spawnStrongAnimal(EntityType type) {
            LivingEntity m = (LivingEntity) entity.getWorld().spawnEntity(entity.getLocation().clone().add(rng.nextInt(6)-3,0,rng.nextInt(6)-3), type);
            m.setCustomName("§5Invocação do Disciplo");
            m.addScoreboardTag("ll.bossminion");
            m.setPersistent(false);
            AttributeInstance hp = m.getAttribute(Attribute.MAX_HEALTH); if (hp!=null){ hp.setBaseValue(60); m.setHealth(60); }
            AttributeInstance sc = m.getAttribute(Attribute.SCALE); if (sc!=null) sc.setBaseValue(1.8);
            AttributeInstance dmg = m.getAttribute(Attribute.ATTACK_DAMAGE); if (dmg!=null) dmg.setBaseValue(Math.max(6, dmg.getBaseValue()));
            return m;
        }
        ItemStack ench(ItemStack it) { it.addUnsafeEnchantment(Enchantment.PROTECTION, 2); return it; }
        ItemStack enchProt(ItemStack it) { it.addUnsafeEnchantment(Enchantment.PROTECTION, 1); return it; }
        ItemStack enchSword() { ItemStack s = new ItemStack(Material.IRON_SWORD); s.addUnsafeEnchantment(Enchantment.SHARPNESS, 2); return s; }
        String detectBossId(LivingEntity entity) {
            for (String tag : entity.getScoreboardTags()) {
                if (tag.startsWith("ll.boss.")) return BossWeapons.normalizeBossId(tag.substring("ll.boss.".length()));
            }
            String name = entity.getCustomName(); if (name!=null) {
                String lower = name.replaceAll("§.","").toLowerCase(Locale.ROOT);
                if (lower.contains("king slime")) return "king_slime";
                if (lower.contains("bruxa do 71")) return "bruxa_71";
                if (lower.contains("piglin ancestral")) return "piglin_ancestral";
                if (lower.contains("mestre dos invocadores")) return "mestre_invocadores";
                if (lower.contains("gravaton")) return "gravaton";
                if (lower.contains("general espectral")) return "general_espectral";
                if (lower.contains("craken da luz")) return "craken_luz";
                if (lower.contains("golias")) return "golias";
                if (lower.contains("rei esqueleto") || lower.contains("skeleton king")) return "skeleton_king";
                if (lower.contains("rainha aranha")) return "spider_queen";
                if (lower.contains("devorador")) return "devourer";
                if (lower.contains("lorde das cinzas")) return "ash_lord";
                if (lower.contains("arquimago") || lower.contains("discip")) return "archmage";
                if (lower.contains("abismo") || lower.contains("the abyss")) return "abyss";
            }
            return switch (entity.getType().name()) {
                case "ZOMBIE" -> "golias";
                case "SKELETON","STRAY" -> "skeleton_king";
                case "SPIDER" -> "spider_queen";
                case "RAVAGER" -> "devourer";
                case "WITHER_SKELETON" -> "ash_lord";
                case "WARDEN" -> "abyss";
                default -> "unknown";
            };
        }
        void normalizeName(LivingEntity entity, String id) {
            if (id.equals("archmage") && entity.getCustomName()!=null && entity.getCustomName().contains("Arquimago")) {
                entity.setCustomName(entity.getCustomName().replace("Arquimago", "Disciplo do I8"));
            }
            if (id.equals("abyss") && entity.getCustomName()!=null && entity.getCustomName().toLowerCase(Locale.ROOT).contains("abismo")) {
                entity.setCustomName(entity.getCustomName().replace("O Abismo", "The Abyss").replace("Abismo", "The Abyss"));
            }
        }
    }
}
