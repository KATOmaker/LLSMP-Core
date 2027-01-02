package br.com.llsmp.core;

import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import java.util.Locale;

final class BossFactory {
    private BossFactory() {}

    static LivingEntity spawn(LLSMPCore plugin, Location loc, String bossId, int level) {
        return spawnScaled(loc, bossId, level, 1);
    }

    /**
     * Escala estilo "modo boss", mas também considera quantidade de jogadores.
     * Usado tanto no /llsmp boss quanto na Hora do Hush.
     */
    static LivingEntity spawnScaled(Location loc, String bossId, int avgLevel, int playerCount) {
        String id = BossWeapons.normalizeBossId(bossId);
        EntityType type = typeFor(id);
        if (type == null || loc == null || loc.getWorld() == null) return null;
        LivingEntity e = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        e.addScoreboardTag("ll.raidboss");
        e.addScoreboardTag("ll.boss." + id);
        e.setPersistent(false);
        e.setRemoveWhenFarAway(false);
        e.setCustomNameVisible(true);
        e.setCustomName(display(id));

        double baseHp = switch (id) {
            case "golias" -> 340; case "skeleton_king" -> 383; case "spider_queen" -> 468;
            case "devourer" -> 765; case "ash_lord" -> 595; case "archmage" -> 510; case "abyss" -> 870;
            case "king_slime" -> 520; case "bruxa_71" -> 360; case "piglin_ancestral" -> 560;
            case "mestre_invocadores" -> 430; case "gravaton" -> 500; case "general_espectral" -> 420;
            case "craken_luz" -> 600; default -> 360;
        };
        double baseDmg = switch (id) {
            case "golias" -> 10; case "skeleton_king" -> 8; case "spider_queen" -> 12;
            case "devourer" -> 18; case "ash_lord" -> 14; case "archmage" -> 14; case "abyss" -> 24;
            case "king_slime" -> 10; case "bruxa_71" -> 10; case "piglin_ancestral" -> 14;
            case "mestre_invocadores" -> 10; case "gravaton" -> 12; case "general_espectral" -> 11;
            case "craken_luz" -> 13; default -> 10;
        };
        int minLevel = switch (id) {
            case "golias" -> 10; case "skeleton_king" -> 20; case "spider_queen" -> 30;
            case "devourer" -> 35; case "ash_lord" -> 40; case "archmage" -> 45; case "abyss" -> 50;
            default -> 15; // bosses da Hush
        };
        int extra = Math.max(0, avgLevel - minLevel);
        int players = Math.max(1, playerCount);
        double groupHp = 1.0 + (players - 1) * 0.35;
        double groupDmg = 1.0 + (players - 1) * 0.12;
        double hp = baseHp * (1.0 + extra * 0.04) * groupHp;
        double dmg = baseDmg * (1.0 + extra * 0.03) * groupDmg;

        setAttr(e, Attribute.MAX_HEALTH, hp); e.setHealth(hp);
        setAttr(e, Attribute.ATTACK_DAMAGE, dmg);
        setAttr(e, Attribute.FOLLOW_RANGE, 64);
        setAttr(e, Attribute.KNOCKBACK_RESISTANCE, 0.85);
        if (id.equals("abyss")) setAttr(e, Attribute.ATTACK_DAMAGE, Math.min(dmg, 14.0)); // nerf do doc

        double scale = switch (id) {
            case "golias" -> 3.0; case "skeleton_king" -> 2.0; case "spider_queen" -> 2.5;
            case "devourer" -> 1.5; case "ash_lord" -> 2.2; case "archmage" -> 1.8; case "abyss" -> 1.2;
            case "king_slime" -> 4.0; case "bruxa_71" -> 1.15; case "piglin_ancestral" -> 1.35;
            case "mestre_invocadores" -> 1.1; case "gravaton" -> 1.3; case "general_espectral" -> 2.2;
            case "craken_luz" -> 3.5; default -> 1.2;
        };
        setAttr(e, Attribute.SCALE, scale);

        if (e instanceof Mob mob) {
            mob.setRemoveWhenFarAway(false);
            mob.setAware(true);
        }
        if (id.equals("craken_luz")) {
            e.setGravity(false);
            e.addScoreboardTag("ll.hush.flying");
            e.setGlowing(true);
            e.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false));
        }
        if (e.getEquipment() != null) {
            e.getEquipment().clear();
            if (id.equals("skeleton_king")) e.getEquipment().setItemInMainHand(new ItemStack(Material.BOW));
            if (id.equals("ash_lord")) e.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
            e.getEquipment().setItemInMainHandDropChance(0f);
        }
        return e;
    }

    static EntityType typeFor(String id) {
        return switch (BossWeapons.normalizeBossId(id)) {
            case "golias" -> EntityType.ZOMBIE;
            case "skeleton_king" -> EntityType.SKELETON;
            case "spider_queen" -> EntityType.SPIDER;
            case "devourer" -> EntityType.RAVAGER;
            case "ash_lord" -> EntityType.WITHER_SKELETON;
            case "archmage" -> EntityType.EVOKER;
            case "abyss" -> EntityType.WARDEN;
            case "king_slime" -> EntityType.SLIME;
            case "bruxa_71" -> EntityType.WITCH;
            case "piglin_ancestral" -> EntityType.PIGLIN_BRUTE;
            case "mestre_invocadores" -> EntityType.EVOKER;
            case "gravaton" -> EntityType.SHULKER;
            case "general_espectral" -> EntityType.VEX;
            case "craken_luz" -> EntityType.GLOW_SQUID;
            default -> null;
        };
    }

    static String display(String id) {
        return switch (BossWeapons.normalizeBossId(id)) {
            case "golias" -> "§6§lGolias";
            case "skeleton_king" -> "§f§lRei Esqueleto";
            case "spider_queen" -> "§2§lRainha Aranha";
            case "devourer" -> "§4§lDevorador";
            case "ash_lord" -> "§c§lLorde das Cinzas";
            case "archmage" -> "§5§lDisciplo do I8";
            case "abyss" -> "§3§lThe Abyss";
            case "king_slime" -> "§a§lKing Slime";
            case "bruxa_71" -> "§5§lBruxa do 71";
            case "piglin_ancestral" -> "§6§lPiglin Ancestral";
            case "mestre_invocadores" -> "§d§lMestre dos Invocadores";
            case "gravaton" -> "§d§lGravaton";
            case "general_espectral" -> "§f§lGeneral Espectral";
            case "craken_luz" -> "§b§lCRAKEN DA LUZ";
            default -> id;
        };
    }

    private static void setAttr(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }
}
