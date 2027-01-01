package br.com.llsmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import java.util.*;

final class LLSMPCommand implements CommandExecutor, TabCompleter {
    private final LLSMPCore plugin;
    LLSMPCommand(LLSMPCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§6[LLSMP] §f/llsmp reload | status | giveweapon <boss> [jogador] | boss spawn <boss> [nivel] | hush ... | npc ... | arena theme <boss>");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§6[LLSMP] §aConfig recarregada.");
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            var h = plugin.getHushManager();
            sender.sendMessage("§6[LLSMP] §fCore ativo. Módulos: boss-xp-daily, boss-unique-weapon, pesca-lava-void, boss-director, hush.");
            sender.sendMessage("§7Hush: " + (h!=null && h.isRunning() ? "rodando horda "+h.getWave()+" ("+h.playerCount()+" jogadores)" : "parado"));
            sender.sendMessage("§7Bosses: " + String.join(", ", BossWeapons.allIds()));
            return true;
        }
        if (args[0].equalsIgnoreCase("giveweapon")) {
            if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
            if (args.length < 2) { sender.sendMessage("§cUso: /llsmp giveweapon <boss> [jogador]"); return true; }
            String bossId = BossWeapons.normalizeBossId(args[1]);
            var weapon = BossWeapons.create(plugin, bossId);
            if (weapon == null) { sender.sendMessage("§cBoss inválido. Use: " + String.join(", ", BossWeapons.allIds())); return true; }
            Player target;
            if (args.length >= 3) { target = Bukkit.getPlayerExact(args[2]); if (target==null){ sender.sendMessage("§cJogador offline: "+args[2]); return true; } }
            else if (sender instanceof Player p) target = p; else { sender.sendMessage("§cInforme o jogador."); return true; }
            var left = target.getInventory().addItem(weapon);
            for (var it : left.values()) target.getWorld().dropItemNaturally(target.getLocation(), it);
            target.sendMessage("§6[LLSMP] §fVocê recebeu: " + weapon.getItemMeta().getDisplayName());
            sender.sendMessage("§6[LLSMP] §aArma entregue: §f" + BossWeapons.bossName(bossId) + " -> " + target.getName());
            return true;
        }
        if (args[0].equalsIgnoreCase("hush")) {
            return handleHush(sender, args);
        }
        if (args[0].equalsIgnoreCase("npc")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
            if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
            if (args.length < 2) { sender.sendMessage("§cUso: /llsmp npc hush|comingsoon|setup"); return true; }
            String type = args[1].toLowerCase(Locale.ROOT);
            if (type.equals("hush")) {
                org.bukkit.entity.Villager v = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(p.getLocation(), org.bukkit.entity.EntityType.VILLAGER);
                v.setCustomName("§6§lHora do Hush");
                v.setCustomNameVisible(true);
                v.setInvulnerable(true);
                v.setAI(false);
                v.setPersistent(true);
                v.addScoreboardTag("ll.npc.hush");
                sender.sendMessage("§6[LLSMP] §aNPC Hora do Hush criado.");
                return true;
            }
            if (type.equals("comingsoon")) {
                org.bukkit.entity.Villager v = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(p.getLocation(), org.bukkit.entity.EntityType.VILLAGER);
                v.setCustomName("§7§lEm breve");
                v.setCustomNameVisible(true);
                v.setInvulnerable(true);
                v.setAI(false);
                v.setPersistent(true);
                v.addScoreboardTag("ll.npc.comingsoon");
                sender.sendMessage("§6[LLSMP] §aNPC Em breve criado.");
                return true;
            }
            if (type.equals("setup")) {
                org.bukkit.entity.Entity base = null;
                for (org.bukkit.entity.Entity e : p.getNearbyEntities(8, 4, 8)) {
                    if (e instanceof org.bukkit.entity.Villager && e.getCustomName() != null && !e.getScoreboardTags().contains("ll.npc.hush") && !e.getScoreboardTags().contains("ll.npc.comingsoon")) { base = e; break; }
                }
                Location baseLoc = base != null ? base.getLocation() : p.getLocation();
                Location left = baseLoc.clone().add(-2, 0, 0);
                Location right = baseLoc.clone().add(2, 0, 0);
                org.bukkit.entity.Villager h = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(left, org.bukkit.entity.EntityType.VILLAGER);
                h.setCustomName("§6§lHora do Hush"); h.setCustomNameVisible(true); h.setInvulnerable(true); h.setAI(false); h.setPersistent(true); h.addScoreboardTag("ll.npc.hush");
                org.bukkit.entity.Villager c = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(right, org.bukkit.entity.EntityType.VILLAGER);
                c.setCustomName("§7§lEm breve"); c.setCustomNameVisible(true); c.setInvulnerable(true); c.setAI(false); c.setPersistent(true); c.addScoreboardTag("ll.npc.comingsoon");
                sender.sendMessage("§6[LLSMP] §aNPCs criados ao lado do NPC base (Hush à esquerda, Em breve à direita).");
                return true;
            }
            sender.sendMessage("§cUso: /llsmp npc hush|comingsoon|setup");
            return true;
        }
        if (args[0].equalsIgnoreCase("kit")) {
            if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
            if (args.length < 2) { sender.sendMessage("§cUso: /llsmp kit <jogador> [nivel 1-5]"); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { sender.sendMessage("§cJogador offline: " + args[1]); return true; }
            int tier = 5;
            if (args.length >= 3) try { tier = Integer.parseInt(args[2]); } catch (Exception ignored) {}
            if (tier < 1) tier = 1; if (tier > 5) tier = 5;
            giveKit(target, tier);
            sender.sendMessage("§6[LLSMP] §aKit maestria nível " + tier + " entregue para " + target.getName() + ".");
            return true;
        }
        if (args[0].equalsIgnoreCase("boss")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
            if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
            if (args.length >= 2 && args[1].equalsIgnoreCase("menu")) { new BossMenu(plugin).open(p); return true; }
            if (args.length < 3 || !args[1].equalsIgnoreCase("spawn")) {
                sender.sendMessage("§cUso: /llsmp boss spawn <boss> [nivel] | /llsmp boss menu");
                return true;
            }
            String id = BossWeapons.normalizeBossId(args[2]);
            int level = 50;
            if (args.length >= 4) try { level = Integer.parseInt(args[3]); } catch (Exception ignored) {}
            var e = BossFactory.spawn(plugin, p.getLocation().add(2,0,2), id, level);
            if (e == null) { sender.sendMessage("§cBoss inválido."); return true; }
            sender.sendMessage("§6[LLSMP] §aBoss spawnado (core): §f" + id + " §7(nível " + level + ")");
            return true;
        }
        if (args[0].equalsIgnoreCase("arena")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
            if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
            if (args.length < 2) { sender.sendMessage("§cUso: /llsmp arena theme <boss>"); return true; }
            if (args[1].equalsIgnoreCase("theme")) {
                if (args.length < 3) { sender.sendMessage("§cUso: /llsmp arena theme <boss>"); return true; }
                String id = BossWeapons.normalizeBossId(args[2]);
                int changed = themeArena(p.getLocation(), id);
                sender.sendMessage("§6[LLSMP] §aTema aplicado para " + id + ". Blocos alterados: " + changed);
                return true;
            }
            if (args[1].equalsIgnoreCase("prepare")) {
                if (args.length < 3) { sender.sendMessage("§cUso: /llsmp arena prepare <boss> [nivel]"); return true; }
                String id = BossWeapons.normalizeBossId(args[2]);
                int level = args.length >= 4 ? Integer.parseInt(args[3]) : 50;
                themeArena(p.getLocation(), id);
                var e = BossFactory.spawn(plugin, p.getLocation().add(2,0,2), id, level);
                if (e == null) { sender.sendMessage("§cBoss inválido."); return true; }
                sender.sendMessage("§6[LLSMP] §aArena temática preparada e boss spawnado: " + id);
                return true;
            }
            sender.sendMessage("§cUso: /llsmp arena theme <boss> | /llsmp arena prepare <boss> [nivel]");
            return true;
        }
        sender.sendMessage("§6[LLSMP] §cUso: /llsmp reload|status|giveweapon|boss|hush|npc|arena");
        return true;
    }

    private boolean handleHush(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§6[Hush] §f/llsmp hush join|leave|start|stop|status|setwave <horda>|setcenter|setspawn|setexit|adddoor|cleardoors|buildarena|testboss <boss> (dono da sala ou admin pode iniciar)");
            return true;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        var hush = plugin.getHushManager();
        switch (sub) {
            case "join" -> {
                if (args.length >= 3) {
                    Player tp = Bukkit.getPlayerExact(args[2]);
                    if (tp == null) { sender.sendMessage("§cJogador offline: " + args[2]); return true; }
                    hush.join(tp);
                } else if (sender instanceof Player p) { hush.join(p); }
                else sender.sendMessage("§cUso: /llsmp hush join <jogador>");
            }
            case "leave" -> { if (sender instanceof Player p) hush.leave(p); else sender.sendMessage("§cApenas jogadores."); }
            case "start" -> {
                if (sender instanceof Player p && !hush.canStart(p)) {
                    sender.sendMessage("§c[Hush] Só o dono da sala (" + hush.ownerName() + ") ou um admin pode iniciar a Hora do Hush.");
                    return true;
                }
                hush.start(sender);
            }
            case "stop" -> { if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; } hush.stop(true); sender.sendMessage("§6[Hush] §fPartida encerrada."); }
            case "status" -> sender.sendMessage("§6[Hush] §fRodando: " + hush.isRunning() + " | horda: " + hush.getWave() + " | jogadores: " + hush.playerCount() + " | dono: " + hush.ownerName());
            case "setwave", "skipwave" -> {
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUso: /llsmp hush setwave <horda>"); return true; }
                try { hush.setWave(sender, Integer.parseInt(args[2])); }
                catch (NumberFormatException ex) { sender.sendMessage("§cNúmero inválido: " + args[2]); }
            }
            case "setcenter", "setspawn", "setexit" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                String key = sub.equals("setcenter") ? "hush.center" : sub.equals("setspawn") ? "hush.spawn" : "hush.exit";
                setLoc(key, p.getLocation());
                sender.sendMessage("§6[Hush] §a" + key + " definido.");
            }
            case "adddoor" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                List<Map<?,?>> list = new ArrayList<>(plugin.getConfig().getMapList("hush.doors"));
                Map<String,Object> m = new LinkedHashMap<>();
                m.put("world", p.getWorld().getName()); m.put("x", p.getLocation().getX()); m.put("y", p.getLocation().getY()); m.put("z", p.getLocation().getZ());
                list.add(m);
                plugin.getConfig().set("hush.doors", list);
                plugin.saveConfig();
                sender.sendMessage("§6[Hush] §aPorta adicionada. Total: " + list.size());
            }
            case "cleardoors" -> {
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                plugin.getConfig().set("hush.doors", new ArrayList<>());
                plugin.saveConfig();
                sender.sendMessage("§6[Hush] §aPortas limpas.");
            }
            case "buildarena" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                hush.buildArena(p.getLocation());
                sender.sendMessage("§6[Hush] §aArena/coliseu básico construído e config salvo (center/spawn/exit/doors).");
            }
            case "testboss" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cApenas jogadores."); return true; }
                if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUso: /llsmp hush testboss <king_slime|bruxa_71|piglin_ancestral|mestre_invocadores|gravaton|general_espectral|craken_luz>"); return true; }
                hush.spawnTestBoss(p.getLocation().add(2,0,2), args[2]);
                sender.sendMessage("§6[Hush] §aBoss de teste spawnado: " + args[2]);
            }
            default -> sender.sendMessage("§cUso: /llsmp hush join|leave|start|stop|status|setcenter|setspawn|setexit|adddoor|cleardoors");
        }
        return true;
    }

    private void setLoc(String key, Location l) {
        plugin.getConfig().set(key + ".world", l.getWorld().getName());
        plugin.getConfig().set(key + ".x", l.getX());
        plugin.getConfig().set(key + ".y", l.getY());
        plugin.getConfig().set(key + ".z", l.getZ());
        plugin.saveConfig();
    }

    private int themeArena(Location center, String bossId) {
        Material floor; Material wall; Material accent;
        switch (bossId) {
            case "golias" -> { floor = Material.GRASS_BLOCK; wall = Material.OAK_LOG; accent = Material.MOSSY_COBBLESTONE; }
            case "skeleton_king" -> { floor = Material.STONE_BRICKS; wall = Material.DEEPSLATE_BRICKS; accent = Material.BONE_BLOCK; }
            case "spider_queen" -> { floor = Material.MOSS_BLOCK; wall = Material.DARK_OAK_WOOD; accent = Material.COBWEB; }
            case "devourer" -> { floor = Material.DEEPSLATE_TILES; wall = Material.POLISHED_BLACKSTONE_BRICKS; accent = Material.RED_NETHER_BRICKS; }
            case "ash_lord" -> { floor = Material.BLACKSTONE; wall = Material.POLISHED_BLACKSTONE_BRICKS; accent = Material.MAGMA_BLOCK; }
            case "archmage" -> { floor = Material.DARK_OAK_PLANKS; wall = Material.SPRUCE_PLANKS; accent = Material.BOOKSHELF; }
            case "abyss" -> { floor = Material.SCULK; wall = Material.DEEPSLATE_TILES; accent = Material.SCULK_CATALYST; }
            default -> { floor = Material.STONE_BRICKS; wall = Material.POLISHED_ANDESITE; accent = Material.CHISELED_STONE_BRICKS; }
        }
        int r = 20; int changed = 0;
        for (int x=-r; x<=r; x++) for (int z=-r; z<=r; z++) {
            double d = Math.sqrt(x*x+z*z);
            if (d > r) continue;
            Block ground = center.clone().add(x,-1,z).getBlock();
            if (ground.getType().isSolid() && ground.getType()!=Material.BEDROCK && ground.getType()!=Material.BARRIER) {
                ground.setType((Math.abs(x)+Math.abs(z)) % 7 == 0 ? accent : floor); changed++;
            }
            if (d >= r-2) {
                for (int y=0;y<5;y++) {
                    Block b = center.clone().add(x,y,z).getBlock();
                    if (b.getType() == Material.AIR || b.getType().isSolid()) { b.setType((y==4) ? accent : wall); changed++; }
                }
            }
        }
        // atmosphere/skybox-ish mood
        if (bossId.equals("ash_lord")) { center.getWorld().setTime(18000); }
        if (bossId.equals("abyss")) { center.getWorld().setTime(18000); for (org.bukkit.entity.Player pl : center.getWorld().getPlayers()) pl.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.DARKNESS, 20*10, 0, false, false)); }
        if (bossId.equals("spider_queen")) { center.getWorld().setTime(16000); }
        return changed;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("reload", "status", "giveweapon", "hush", "npc", "arena", "boss", "kit")) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("giveweapon")) {
            for (String s : BossWeapons.allIds()) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("hush")) {
            for (String s : List.of("join","leave","start","stop","status","setwave","skipwave","setcenter","setspawn","setexit","adddoor","cleardoors","buildarena","testboss")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("hush") && args[1].equalsIgnoreCase("testboss")) {
            for (String s : List.of("king_slime","bruxa_71","piglin_ancestral","mestre_invocadores","gravaton","general_espectral","craken_luz")) if (s.startsWith(args[2].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("npc")) {
            for (String s : List.of("hush","comingsoon","setup")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("boss")) {
            for (String s : List.of("spawn","menu")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("boss") && args[1].equalsIgnoreCase("spawn")) {
            for (String s : BossWeapons.allIds()) if (s.startsWith(args[2].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("arena")) {
            for (String s : List.of("theme","prepare")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("arena") && (args[1].equalsIgnoreCase("theme") || args[1].equalsIgnoreCase("prepare"))) {
            for (String s : BossWeapons.allIds()) if (s.startsWith(args[2].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("kit")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) out.add(p.getName());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("kit")) {
            for (String s2 : List.of("1","2","3","4","5")) if (s2.startsWith(args[2])) out.add(s2);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("giveweapon")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[2].toLowerCase())) out.add(p.getName());
        }
        return out;
    }

    private void giveKit(Player p, int tier) {
        int level = tier * 10;
        // set ll.lv50 scoreboard level if exists
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "scoreboard players set " + p.getName() + " ll.lv50 " + level);
        p.getInventory().clear();
        Material swordMat = tier <= 2 ? Material.IRON_SWORD : (tier == 3 ? Material.DIAMOND_SWORD : (tier == 4 ? Material.DIAMOND_SWORD : Material.NETHERITE_SWORD));
        Material axeMat = tier <= 2 ? Material.IRON_AXE : (tier == 3 ? Material.DIAMOND_AXE : (tier == 4 ? Material.DIAMOND_AXE : Material.NETHERITE_AXE));
        Material pickMat = tier <= 2 ? Material.IRON_PICKAXE : (tier == 3 ? Material.DIAMOND_PICKAXE : (tier == 4 ? Material.DIAMOND_PICKAXE : Material.NETHERITE_PICKAXE));
        Material shovelMat = tier <= 2 ? Material.IRON_SHOVEL : (tier == 3 ? Material.DIAMOND_SHOVEL : (tier == 4 ? Material.DIAMOND_SHOVEL : Material.NETHERITE_SHOVEL));
        Material helmMat = tier <= 2 ? Material.IRON_HELMET : (tier == 3 ? Material.DIAMOND_HELMET : (tier == 4 ? Material.DIAMOND_HELMET : Material.NETHERITE_HELMET));
        Material chestMat = tier <= 2 ? Material.IRON_CHESTPLATE : (tier == 3 ? Material.DIAMOND_CHESTPLATE : (tier == 4 ? Material.DIAMOND_CHESTPLATE : Material.NETHERITE_CHESTPLATE));
        Material legMat = tier <= 2 ? Material.IRON_LEGGINGS : (tier == 3 ? Material.DIAMOND_LEGGINGS : (tier == 4 ? Material.DIAMOND_LEGGINGS : Material.NETHERITE_LEGGINGS));
        Material bootMat = tier <= 2 ? Material.IRON_BOOTS : (tier == 3 ? Material.DIAMOND_BOOTS : (tier == 4 ? Material.DIAMOND_BOOTS : Material.NETHERITE_BOOTS));
        ItemStack sword = new ItemStack(swordMat);
        ItemStack axe = new ItemStack(axeMat);
        ItemStack pick = new ItemStack(pickMat);
        ItemStack shovel = new ItemStack(shovelMat);
        ItemStack bow = new ItemStack(Material.BOW);
        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        int sharp = tier==1?1:(tier==2?2:(tier==3?3:(tier==4?4:5)));
        int eff = tier<=2?2:(tier==3?3:(tier==4?4:5));
        int prot = tier==1?1:(tier==2?2:(tier==3?3:(tier==4?4:4)));
        sword.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.SHARPNESS, sharp);
        axe.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.SHARPNESS, Math.max(1, sharp-1));
        axe.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.EFFICIENCY, eff);
        pick.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.EFFICIENCY, eff);
        pick.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.UNBREAKING, Math.min(3,tier));
        shovel.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.EFFICIENCY, eff);
        bow.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.POWER, Math.max(1,tier));
        if (tier >= 4) bow.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.PUNCH, 1);
        rod.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.LUCK_OF_THE_SEA, Math.min(3,tier));
        p.getInventory().addItem(sword, axe, pick, shovel, bow, rod, shield);
        ItemStack helm = new ItemStack(helmMat); ItemStack chest = new ItemStack(chestMat); ItemStack leg = new ItemStack(legMat); ItemStack boot = new ItemStack(bootMat);
        for (ItemStack arm : new ItemStack[]{helm,chest,leg,boot}) { arm.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.PROTECTION, prot); arm.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.UNBREAKING, Math.min(3,tier)); }
        if (tier >= 4) boot.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.FEATHER_FALLING, 4);
        p.getInventory().setHelmet(helm); p.getInventory().setChestplate(chest); p.getInventory().setLeggings(leg); p.getInventory().setBoots(boot);
        p.getInventory().addItem(new ItemStack(Material.COOKED_BEEF, 32 + (tier*16)));
        p.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, Math.max(2, tier*2)));
        p.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, Math.max(1, tier-1)));
        p.getInventory().addItem(new ItemStack(Material.ENDER_PEARL, 8 + tier*4));
        p.getInventory().addItem(new ItemStack(Material.TOTEM_OF_UNDYING, tier>=3?1:0 + (tier>=5?1:0)));
        p.getInventory().addItem(new ItemStack(Material.EXPERIENCE_BOTTLE, 16 * tier));
        p.sendMessage("§6[LLSMP] §fKit maestria nível §e" + tier + " §f(nível " + level + ") recebido.");
    }
}