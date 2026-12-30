package br.com.llsmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.*;

final class LLSMPCommand implements CommandExecutor, TabCompleter {
    private final LLSMPCore plugin;
    LLSMPCommand(LLSMPCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§6[LLSMP] §f/llsmp reload | status | giveweapon <boss> [jogador] | hush ... | npc ...");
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
            if (args.length < 2) { sender.sendMessage("§cUso: /llsmp npc hush|comingsoon"); return true; }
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
            sender.sendMessage("§cUso: /llsmp npc hush|comingsoon");
            return true;
        }
        sender.sendMessage("§6[LLSMP] §cUso: /llsmp reload|status|giveweapon|hush|npc");
        return true;
    }

    private boolean handleHush(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§6[Hush] §f/llsmp hush join|leave|start|stop|status|setcenter|setspawn|setexit|adddoor|cleardoors|buildarena");
            return true;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        var hush = plugin.getHushManager();
        switch (sub) {
            case "join" -> { if (sender instanceof Player p) hush.join(p); else sender.sendMessage("§cApenas jogadores."); }
            case "leave" -> { if (sender instanceof Player p) hush.leave(p); else sender.sendMessage("§cApenas jogadores."); }
            case "start" -> { if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; } hush.start(sender); }
            case "stop" -> { if (!sender.hasPermission("minecraft.command.give")) { sender.sendMessage("§cSem permissão."); return true; } hush.stop(true); sender.sendMessage("§6[Hush] §fPartida encerrada."); }
            case "status" -> sender.sendMessage("§6[Hush] §fRodando: " + hush.isRunning() + " | horda: " + hush.getWave() + " | jogadores: " + hush.playerCount());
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

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("reload", "status", "giveweapon", "hush", "npc")) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("giveweapon")) {
            for (String s : BossWeapons.allIds()) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("hush")) {
            for (String s : List.of("join","leave","start","stop","status","setcenter","setspawn","setexit","adddoor","cleardoors","buildarena")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("npc")) {
            for (String s : List.of("hush","comingsoon")) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("giveweapon")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[2].toLowerCase())) out.add(p.getName());
        }
        return out;
    }
}
