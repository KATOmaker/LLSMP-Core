package br.com.llsmp.core;

import org.bukkit.plugin.java.JavaPlugin;

public final class LLSMPCore extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        var cmd = getCommand("llsmp");
        var exec = new LLSMPCommand(this);
        cmd.setExecutor(exec);
        cmd.setTabCompleter(exec);
        getServer().getPluginManager().registerEvents(new BossRewardListener(this), this);
        getServer().getPluginManager().registerEvents(new SpecialFishingListener(this), this);
        BossDirector director = new BossDirector(this);
        getServer().getPluginManager().registerEvents(director, this);
        director.start();
        getLogger().info("LLSMP-Core enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("LLSMP-Core disabled.");
    }
}
