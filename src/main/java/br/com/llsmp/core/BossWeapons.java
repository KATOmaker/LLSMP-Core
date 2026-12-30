package br.com.llsmp.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class BossWeapons {
    private BossWeapons() {}

    public static NamespacedKey weaponKey(LLSMPCore plugin) {
        return new NamespacedKey(plugin, "boss_weapon");
    }

    public static ItemStack create(LLSMPCore plugin, String bossId) {
        String id = bossId.toLowerCase(Locale.ROOT);
        return switch (id) {
            case "golias" -> golias(plugin);
            case "skeleton_king", "rei_esqueleto" -> skeletonKing(plugin);
            case "spider_queen", "rainha_aranha" -> spiderQueen(plugin);
            case "devourer", "devorador" -> devourer(plugin);
            case "ash_lord", "lorde_das_cinzas" -> ashLord(plugin);
            case "archmage", "arquimago" -> archmage(plugin);
            case "abyss", "abismo" -> abyss(plugin);
            default -> null;
        };
    }

    public static String normalizeBossId(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).trim();
        s = s.replace(" ", "_").replace("-", "_");
        return switch (s) {
            case "golias" -> "golias";
            case "skeleton_king", "rei_esqueleto", "rei" -> "skeleton_king";
            case "spider_queen", "rainha_aranha", "aranha" -> "spider_queen";
            case "devourer", "devorador" -> "devourer";
            case "ash_lord", "lorde_das_cinzas", "lorde" -> "ash_lord";
            case "archmage", "arquimago" -> "archmage";
            case "abyss", "o_abismo", "abismo" -> "abyss";
            default -> s;
        };
    }

    public static String bossName(String bossId) {
        return switch (normalizeBossId(bossId)) {
            case "golias" -> "Golias";
            case "skeleton_king" -> "Rei Esqueleto";
            case "spider_queen" -> "Rainha Aranha";
            case "devourer" -> "Devorador";
            case "ash_lord" -> "Lorde das Cinzas";
            case "archmage" -> "Arquimago";
            case "abyss" -> "O Abismo";
            default -> bossId;
        };
    }

    public static List<String> allIds() {
        return List.of("golias", "skeleton_king", "spider_queen", "devourer", "ash_lord", "archmage", "abyss");
    }

    private static ItemStack base(LLSMPCore plugin, Material mat, String name, String bossId, int cmd, String lore1, String lore2) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        List<String> lore = new ArrayList<>();
        lore.add("§7" + lore1);
        lore.add("§8" + lore2);
        lore.add("§6Arma única de boss");
        lore.add("§8ID: " + bossId);
        meta.setLore(lore);
        meta.setCustomModelData(cmd);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(weaponKey(plugin), PersistentDataType.STRING, bossId);
        // Integrate with LagLegalMastery talent system (same PDC key format)
        NamespacedKey talents = new NamespacedKey("laglegalmastery", "talents");
        meta.getPersistentDataContainer().set(talents, PersistentDataType.STRING, talentsFor(bossId));
        it.setItemMeta(meta);
        return it;
    }

    private static String talentsFor(String bossId) {
        return switch (normalizeBossId(bossId)) {
            case "golias" -> "4,8,14,19,20,21,22,23,24"; // vigor+proteção+fortuna etc
            case "skeleton_king" -> "2,4,8,14,19,20,21,22,23,24";
            case "spider_queen" -> "1,4,9,14,19,20,21,22,23,24";
            case "devourer" -> "1,4,7,14,19,20,21,22,23,24";
            case "ash_lord" -> "1,4,10,14,19,20,21,22,23,24";
            case "archmage" -> "4,6,9,14,19,20,21,22,23,24";
            case "abyss" -> "1,4,8,10,14,19,20,21,22,23,24";
            default -> "4,9,13,14,19,20,21,22,23,24";
        };
    }

    private static void addAttr(ItemMeta meta, Attribute attr, String name, double amount, AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        meta.addAttributeModifier(attr, new AttributeModifier(new NamespacedKey("llsmp", name), amount, op, slot));
    }

    private static ItemStack golias(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.IRON_SHOVEL, "§6§lPá Colossal do Golias", "golias", 51001,
                "Uma pá gigante arrancada do punho do Golias.", "Lenta, pesada e devastadora.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "golias_damage", 11.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "golias_speed", -3.2, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack skeletonKing(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.BOW, "§f§lArco Ósseo do Rei Esqueleto", "skeleton_king", 51002,
                "Feito com os ossos de um rei caído.", "Suas flechas nunca erram o alvo.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.POWER, 6, true);
        meta.addEnchant(Enchantment.PUNCH, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        meta.addEnchant(Enchantment.INFINITY, 1, true);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack spiderQueen(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.DIAMOND_SWORD, "§2§lPresa da Rainha Aranha", "spider_queen", 51003,
                "Uma lâmina envenenada pelas presas da rainha.", "Rápida e cruel.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.BANE_OF_ARTHROPODS, 6, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "spider_damage", 8.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "spider_speed", -2.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        meta.addEnchant(Enchantment.SWEEPING_EDGE, 3, true);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack devourer(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.NETHERITE_AXE, "§4§lMandíbula do Devorador", "devourer", 51004,
                "Forjada com a fúria de uma besta faminta.", "Cada golpe arranca um pedaço.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "dev_damage", 13.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "dev_speed", -3.1, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack ashLord(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.NETHERITE_SWORD, "§c§lLâmina das Cinzas", "ash_lord", 51005,
                "Aço negro que ainda queima com brasas eternas.", "Deixa cinzas por onde passa.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "ash_damage", 9.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "ash_speed", -2.3, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack archmage(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.MACE, "§5§lCetro de Guerra do Arquimago", "archmage", 51006,
                "Um artefato arcano pesado de poder brutal.", "Cai como um julgamento.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.DENSITY, 4, true);
        meta.addEnchant(Enchantment.BREACH, 3, true);
        meta.addEnchant(Enchantment.WIND_BURST, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "arch_damage", 10.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "arch_speed", -3.3, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack abyss(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.TRIDENT, "§3§lArpão do Abismo", "abyss", 51007,
                "Arrancado das profundezas onde a luz morre.", "O vazio devolve o que toma.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.IMPALING, 6, true);
        meta.addEnchant(Enchantment.LOYALTY, 3, true);
        meta.addEnchant(Enchantment.CHANNELING, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "abyss_damage", 11.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "abyss_speed", -2.8, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }
}
