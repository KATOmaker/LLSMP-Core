package br.com.llsmp.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

final class LLSMPCommand implements CommandExecutor {
    private final LLSMPCore plugin;
    LLSMPCommand(LLSMPCore plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§6[LLSMP] §f/llsmp reload | /llsmp status");
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage("§6[LLSMP] §aConfig recarregada.");
            return true;
        }
        if (args[0].equalsIgnoreCase("status")) {
            sender.sendMessage("§6[LLSMP] §fCore ativo. Módulos: boss-xp-daily, vanilla-xp-reward (base).");
            return true;
        }
        sender.sendMessage("§6[LLSMP] §cUso: /llsmp reload|status");
        return true;
    }
}
