package br.com.llsmp.core;

import org.bukkit.plugin.java.JavaPlugin;

public final class LLSMPCore extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        getCommand("llsmp").setExecutor(new LLSMPCommand(this));
        getServer().getPluginManager().registerEvents(new BossRewardListener(this), this);
        getServer().getPluginManager().registerEvents(new SpecialFishingListener(this), this);
        getLogger().info("LLSMP-Core enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("LLSMP-Core disabled.");
    }
}
