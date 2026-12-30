package br.com.llsmp.core;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.ArrayList;
import java.util.List;

final class LLSMPCommand implements CommandExecutor, TabCompleter {
    private final LLSMPCore plugin;
    LLSMPCommand(LLSMPCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§6[LLSMP] §f/llsmp reload | /llsmp status | /llsmp giveweapon <boss> [jogador]");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§6[LLSMP] §aConfig recarregada.");
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            sender.sendMessage("§6[LLSMP] §fCore ativo. Módulos: boss-xp-daily, boss-unique-weapon, pesca-lava-void.");
            sender.sendMessage("§7Bosses: " + String.join(", ", BossWeapons.allIds()));
            return true;
        }
        if (args[0].equalsIgnoreCase("giveweapon")) {
            if (!sender.hasPermission("minecraft.command.give")) {
                sender.sendMessage("§cSem permissão.");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage("§cUso: /llsmp giveweapon <boss> [jogador]");
                sender.sendMessage("§7Bosses: " + String.join(", ", BossWeapons.allIds()));
                return true;
            }
            String bossId = BossWeapons.normalizeBossId(args[1]);
            var weapon = BossWeapons.create(plugin, bossId);
            if (weapon == null) {
                sender.sendMessage("§cBoss inválido: " + args[1]);
                sender.sendMessage("§7Bosses: " + String.join(", ", BossWeapons.allIds()));
                return true;
            }
            Player target;
            if (args.length >= 3) {
                target = Bukkit.getPlayerExact(args[2]);
                if (target == null) {
                    sender.sendMessage("§cJogador offline: " + args[2]);
                    return true;
                }
            } else if (sender instanceof Player p) {
                target = p;
            } else {
                sender.sendMessage("§cInforme o jogador.");
                return true;
            }
            var left = target.getInventory().addItem(weapon);
            for (var it : left.values()) target.getWorld().dropItemNaturally(target.getLocation(), it);
            target.sendMessage("§6[LLSMP] §fVocê recebeu: " + weapon.getItemMeta().getDisplayName());
            sender.sendMessage("§6[LLSMP] §aArma entregue: §f" + BossWeapons.bossName(bossId) + " -> " + target.getName());
            return true;
        }
        sender.sendMessage("§6[LLSMP] §cUso: /llsmp reload|status|giveweapon <boss> [jogador]");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("reload", "status", "giveweapon")) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("giveweapon")) {
            for (String s : BossWeapons.allIds()) if (s.startsWith(args[1].toLowerCase())) out.add(s);
        } else if (args.length == 3 && args[0].equalsIgnoreCase("giveweapon")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[2].toLowerCase())) out.add(p.getName());
        }
        return out;
    }
}
