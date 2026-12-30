package br.com.llsmp.core;

import java.time.LocalDate;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

final class BossRewardListener implements Listener {
    private final LLSMPCore plugin;
    BossRewardListener(LLSMPCore plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        var entity = event.getEntity();
        var tags = entity.getScoreboardTags();
        boolean raidBoss = tags.contains("ll.raidboss");
        if (!raidBoss) return;
        Player killer = entity.getKiller();
        if (killer == null) return;

        // Vanilla XP reward (enchant XP) on arena boss completion.
        int base = plugin.getConfig().getInt("boss.vanilla-xp-reward", 250);
        double hp = 300.0;
        try {
            var attr = entity.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            if (attr != null) hp = attr.getValue();
        } catch (Throwable ignored) {}
        int reward = (int) Math.max(base, Math.round(hp * plugin.getConfig().getDouble("boss.vanilla-xp-per-health", 0.4)));
        // daily limit: full XP only 2x/day
        String day = LocalDate.now().toString();
        NamespacedKey dayKey = new NamespacedKey(plugin, "boss_xp_day");
        NamespacedKey countKey = new NamespacedKey(plugin, "boss_xp_count");
        var pdc = killer.getPersistentDataContainer();
        String storedDay = pdc.get(dayKey, PersistentDataType.STRING);
        int count = (storedDay != null && storedDay.equals(day)) ? pdc.getOrDefault(countKey, PersistentDataType.INTEGER, 0) : 0;
        count++;
        pdc.set(dayKey, PersistentDataType.STRING, day);
        pdc.set(countKey, PersistentDataType.INTEGER, count);
        if (count > 2) reward = Math.max(10, (int) Math.round(reward * 0.2));

        // give vanilla XP (enchanting XP)
        killer.giveExp(reward);
        killer.sendMessage("§6[LLSMP] §f+" + reward + " XP de encantamento por derrotar o boss." + (count > 2 ? " §7(limite diário de XP cheio: 2x)" : ""));
    }
}
