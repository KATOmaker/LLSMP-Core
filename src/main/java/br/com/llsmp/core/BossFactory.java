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
        String id = BossWeapons.normalizeBossId(bossId);
        EntityType type = switch (id) {
            case "golias" -> EntityType.ZOMBIE;
            case "skeleton_king" -> EntityType.SKELETON;
            case "spider_queen" -> EntityType.SPIDER;
            case "devourer" -> EntityType.RAVAGER;
            case "ash_lord" -> EntityType.WITHER_SKELETON;
            case "archmage" -> EntityType.EVOKER;
            case "abyss" -> EntityType.WARDEN;
            default -> null;
        };
        if (type == null) return null;
        LivingEntity e = (LivingEntity) loc.getWorld().spawnEntity(loc, type);
        e.addScoreboardTag("ll.raidboss");
        e.addScoreboardTag("ll.boss." + id);
        e.setPersistent(false);
        e.setRemoveWhenFarAway(false);
        e.setCustomNameVisible(true);
        e.setCustomName(display(id));

        double baseHp = switch (id) { case "golias"->340; case "skeleton_king"->383; case "spider_queen"->468; case "devourer"->765; case "ash_lord"->595; case "archmage"->510; case "abyss"->870; default->300; };
        double baseDmg = switch (id) { case "golias"->10; case "skeleton_king"->8; case "spider_queen"->12; case "devourer"->18; case "ash_lord"->14; case "archmage"->14; case "abyss"->24; default->8; };
        int minLevel = switch (id) { case "golias"->10; case "skeleton_king"->20; case "spider_queen"->30; case "devourer"->35; case "ash_lord"->40; case "archmage"->45; case "abyss"->50; default->10; };
        int extra = Math.max(0, level - minLevel);
        double hp = baseHp * (1.0 + extra * 0.4);
        double dmg = baseDmg * (1.0 + extra * 0.3);

        setAttr(e, Attribute.MAX_HEALTH, hp); e.setHealth(hp);
        setAttr(e, Attribute.ATTACK_DAMAGE, dmg);
        setAttr(e, Attribute.FOLLOW_RANGE, 40);
        setAttr(e, Attribute.KNOCKBACK_RESISTANCE, 0.6);
        if (id.equals("abyss")) setAttr(e, Attribute.ATTACK_DAMAGE, Math.min(dmg, 16.0)); // nerf

        double scale = switch (id) { case "golias"->3.0; case "skeleton_king"->2.0; case "spider_queen"->2.5; case "devourer"->1.5; case "ash_lord"->2.2; case "archmage"->1.8; case "abyss"->1.2; default->1.0; };
        setAttr(e, Attribute.SCALE, scale);

        if (e.getEquipment() != null) {
            e.getEquipment().clear();
            if (id.equals("skeleton_king")) e.getEquipment().setItemInMainHand(new ItemStack(Material.BOW));
            if (id.equals("ash_lord")) e.getEquipment().setItemInMainHand(new ItemStack(Material.NETHERITE_SWORD));
            e.getEquipment().setItemInMainHandDropChance(0f);
        }
        return e;
    }

    static String display(String id) {
        return switch (id) {
            case "golias" -> "§6§lGolias";
            case "skeleton_king" -> "§f§lRei Esqueleto";
            case "spider_queen" -> "§2§lRainha Aranha";
            case "devourer" -> "§4§lDevorador";
            case "ash_lord" -> "§c§lLorde das Cinzas";
            case "archmage" -> "§5§lDisciplo do I8";
            case "abyss" -> "§3§lThe Abyss";
            default -> id;
        };
    }

    private static void setAttr(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }
}
