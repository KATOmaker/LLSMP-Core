package br.com.llsmp.core;

import java.time.LocalDate;
import java.util.Locale;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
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
        LivingEntity entity = event.getEntity();
        var tags = entity.getScoreboardTags();
        boolean raidBoss = tags.contains("ll.raidboss");
        if (!raidBoss) return;
        Player killer = entity.getKiller();
        if (killer == null) return;

        String bossId = detectBossId(entity);

        // Vanilla XP reward (enchant XP) on arena boss completion.
        int base = plugin.getConfig().getInt("boss.vanilla-xp-reward", 250);
        double hp = 300.0;
        try {
            var attr = entity.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            if (attr != null) hp = attr.getValue();
        } catch (Throwable ignored) {}
        int reward = (int) Math.max(base, Math.round(hp * plugin.getConfig().getDouble("boss.vanilla-xp-per-health", 0.4)));
        // prevent double vanilla XP from other plugins; LLSMP-Core controls boss XP reward
        event.setDroppedExp(0);
        // daily limit: full XP only 2x/day per boss
        String day = LocalDate.now().toString();
        NamespacedKey dayKey = new NamespacedKey(plugin, "boss_xp_day_" + bossId);
        NamespacedKey countKey = new NamespacedKey(plugin, "boss_xp_count_" + bossId);
        var pdc = killer.getPersistentDataContainer();
        String storedDay = pdc.get(dayKey, PersistentDataType.STRING);
        int count = (storedDay != null && storedDay.equals(day)) ? pdc.getOrDefault(countKey, PersistentDataType.INTEGER, 0) : 0;
        count++;
        pdc.set(dayKey, PersistentDataType.STRING, day);
        pdc.set(countKey, PersistentDataType.INTEGER, count);
        boolean full = count <= 2;
        if (!full) reward = Math.max(10, (int) Math.round(reward * 0.2));

        killer.giveExp(reward);
        killer.sendMessage("§6[LLSMP] §f+" + reward + " XP de encantamento por derrotar " + BossWeapons.bossName(bossId) + "." + (full ? "" : " §7(limite diário de XP cheio: 2x)"));

        // Unique weapon drop
        double chance = plugin.getConfig().getDouble("boss.unique-weapon-chance", 0.12);
        if (Math.random() <= chance) {
            var weapon = BossWeapons.create(plugin, bossId);
            if (weapon != null) {
                entity.getWorld().dropItemNaturally(entity.getLocation(), weapon);
                killer.sendMessage("§d[LLSMP] §fO boss dropou uma arma única: §e" + weapon.getItemMeta().getDisplayName());
                plugin.getServer().broadcastMessage("§6[LLSMP] §e" + killer.getName() + " §fconseguiu §e" + weapon.getItemMeta().getDisplayName() + " §fao derrotar §c" + BossWeapons.bossName(bossId) + "§f!");
            }
        }
    }

    private String detectBossId(LivingEntity entity) {
        // Check scoreboard tags for explicit boss id
        for (String tag : entity.getScoreboardTags()) {
            if (tag.startsWith("ll.boss.")) return BossWeapons.normalizeBossId(tag.substring("ll.boss.".length()));
            if (tag.startsWith("boss_")) return BossWeapons.normalizeBossId(tag.substring("boss_".length()));
        }
        String name = entity.getCustomName();
        if (name != null) {
            String lower = strip(name).toLowerCase(Locale.ROOT);
            if (lower.contains("king slime")) return "king_slime";
            if (lower.contains("bruxa do 71")) return "bruxa_71";
            if (lower.contains("piglin ancestral")) return "piglin_ancestral";
            if (lower.contains("mestre dos invocadores")) return "mestre_invocadores";
            if (lower.contains("gravaton")) return "gravaton";
            if (lower.contains("general espectral")) return "general_espectral";
            if (lower.contains("craken da luz") || lower.contains("kraken da luz")) return "craken_luz";
            if (lower.contains("golias")) return "golias";
            if (lower.contains("rei esqueleto") || lower.contains("skeleton")) return "skeleton_king";
            if (lower.contains("rainha aranha") || lower.contains("aranha")) return "spider_queen";
            if (lower.contains("devorador")) return "devourer";
            if (lower.contains("lorde das cinzas") || lower.contains("cinzas")) return "ash_lord";
            if (lower.contains("discip") || lower.contains("arquimago") || lower.contains("arqui")) return "archmage";
            if (lower.contains("the abyss") || lower.contains("abismo") || lower.contains("abyss")) return "abyss";
        }
        // fallback by entity type (best-effort)
        return switch (entity.getType().name()) {
            case "ZOMBIE" -> "golias";
            case "SKELETON", "STRAY" -> "skeleton_king";
            case "SPIDER" -> "spider_queen";
            case "RAVAGER" -> "devourer";
            case "WITHER_SKELETON" -> "ash_lord";
            case "EVOKER" -> "archmage";
            case "WARDEN" -> "abyss";
            case "SLIME", "MAGMA_CUBE" -> "king_slime";
            case "WITCH" -> "bruxa_71";
            case "PIGLIN_BRUTE" -> "piglin_ancestral";
            case "SHULKER" -> "gravaton";
            case "VEX" -> "general_espectral";
            case "GLOW_SQUID" -> "craken_luz";
            default -> "unknown";
        };
    }

    private static String strip(String s) {
        return s.replaceAll("§.", "").trim();
    }
}
