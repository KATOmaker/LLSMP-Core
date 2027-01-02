package br.com.llsmp.core;

import org.bukkit.plugin.java.JavaPlugin;

public final class LLSMPCore extends JavaPlugin {
    private HushManager hushManager;
    private HushLeaderboard hushLeaderboard;
    private HushLoot hushLoot;

    public HushManager getHushManager() { return hushManager; }
    public HushLoot getHushLoot() { return hushLoot; }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.hushLoot = new HushLoot(this);
        this.hushManager = new HushManager(this);
        getServer().getPluginManager().registerEvents(hushManager, this);
        var cmd = getCommand("llsmp");
        var exec = new LLSMPCommand(this);
        cmd.setExecutor(exec);
        cmd.setTabCompleter(exec);
        getServer().getPluginManager().registerEvents(new BossRewardListener(this), this);
        getServer().getPluginManager().registerEvents(new SpecialFishingListener(this), this);
        getServer().getPluginManager().registerEvents(new BossMenu(this), this);
        BossDirector director = new BossDirector(this);
        getServer().getPluginManager().registerEvents(director, this);
        director.start();
        this.hushLeaderboard = new HushLeaderboard(this);
        getLogger().info("LLSMP-Core enabled.");
    }

    @Override
    public void onDisable() {
        if (hushLeaderboard != null) hushLeaderboard.clear();
        if (hushManager != null && hushManager.isRunning()) hushManager.forceStop();
        getLogger().info("LLSMP-Core disabled.");
    }
}
