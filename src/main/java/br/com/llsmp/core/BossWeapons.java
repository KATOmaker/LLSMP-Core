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
        String id = normalizeBossId(bossId);
        return switch (id) {
            case "golias" -> golias(plugin);
            case "skeleton_king" -> skeletonKing(plugin);
            case "spider_queen" -> spiderQueen(plugin);
            case "devourer" -> devourer(plugin);
            case "ash_lord" -> ashLord(plugin);
            case "archmage" -> archmage(plugin);
            case "abyss" -> abyss(plugin);
            case "king_slime" -> kingSlime(plugin);
            case "bruxa_71" -> bruxa71(plugin);
            case "piglin_ancestral" -> piglinAncestral(plugin);
            case "mestre_invocadores" -> mestreInvocadores(plugin);
            case "gravaton" -> gravaton(plugin);
            case "general_espectral" -> generalEspectral(plugin);
            case "craken_luz" -> crakenLuz(plugin);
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
            case "archmage", "arquimago", "disciplo_do_i8", "discipulo_do_i8" -> "archmage";
            case "abyss", "o_abismo", "abismo", "the_abyss" -> "abyss";
            case "king_slime", "kingslime", "slime" -> "king_slime";
            case "bruxa_71", "bruxa71", "bruxa_do_71", "bruxa" -> "bruxa_71";
            case "piglin_ancestral", "piglin" -> "piglin_ancestral";
            case "mestre_invocadores", "mestre_dos_invocadores", "invocador", "evoker" -> "mestre_invocadores";
            case "gravaton", "gráviton", "shulker" -> "gravaton";
            case "general_espectral", "espectral", "vex" -> "general_espectral";
            case "craken_luz", "craken_da_luz", "kraken_da_luz", "kraken_luz", "craken", "squid", "glow_squid" -> "craken_luz";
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
            case "archmage" -> "Disciplo do I8";
            case "abyss" -> "The Abyss";
            case "king_slime" -> "King Slime";
            case "bruxa_71" -> "Bruxa do 71";
            case "piglin_ancestral" -> "Piglin Ancestral";
            case "mestre_invocadores" -> "Mestre dos Invocadores";
            case "gravaton" -> "Gravaton";
            case "general_espectral" -> "General Espectral";
            case "craken_luz" -> "CRAKEN DA LUZ";
            default -> bossId;
        };
    }

    public static List<String> allIds() {
        return List.of("golias", "skeleton_king", "spider_queen", "devourer", "ash_lord", "archmage", "abyss",
                "king_slime", "bruxa_71", "piglin_ancestral", "mestre_invocadores", "gravaton", "general_espectral", "craken_luz");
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
            case "golias" -> "4,8,14,19,20,21,22,23,24";
            case "skeleton_king" -> "2,4,8,14,19,20,21,22,23,24";
            case "spider_queen" -> "1,4,9,14,19,20,21,22,23,24";
            case "devourer" -> "1,4,7,14,19,20,21,22,23,24";
            case "ash_lord" -> "1,4,10,14,19,20,21,22,23,24";
            case "archmage" -> "4,6,9,14,19,20,21,22,23,24";
            case "abyss" -> "1,4,8,10,14,19,20,21,22,23,24";
            case "king_slime" -> "1,4,8,14,19,20,21,22,23,24";
            case "bruxa_71" -> "2,4,9,14,19,20,21,22,23,24";
            case "piglin_ancestral" -> "1,4,7,10,19,20,21,22,23,24";
            case "mestre_invocadores" -> "4,6,9,14,19,20,21,22,23,24";
            case "gravaton" -> "4,8,9,14,19,20,21,22,23,24";
            case "general_espectral" -> "1,4,6,14,19,20,21,22,23,24";
            case "craken_luz" -> "2,4,8,14,19,20,21,22,23,24";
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
        ItemStack it = base(plugin, Material.MACE, "§5§lCetro do Disciplo do I8", "archmage", 51006,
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

    // === HORA DO HUSH (7 bosses temáticos) ===

    private static ItemStack kingSlime(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.SLIME_BALL, "§a§lCetro Gelatinoso do Rei", "king_slime", 51008,
                "O núcleo vivo do King Slime.", "Gruda, esmaga e ricocheteia.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.KNOCKBACK, 3, true);
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "ks_damage", 9.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "ks_speed", -2.4, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_KNOCKBACK, "ks_kb", 1.2, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack bruxa71(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.STICK, "§5§lCajado da Bruxa do 71", "bruxa_71", 51009,
                "Um cajado encharcado de poções proibidas.", "Quem é tocado sente o caldeirão.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 4, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 1, true);
        meta.addEnchant(Enchantment.LOOTING, 3, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "b71_damage", 7.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "b71_speed", -2.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack piglinAncestral(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.GOLDEN_AXE, "§6§lMachado Ancestral Dourado", "piglin_ancestral", 51010,
                "Ouro antigo banhado em fúria.", "Um golpe digno de uma horda.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.FIRE_ASPECT, 2, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "pig_damage", 11.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "pig_speed", -3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack mestreInvocadores(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.TOTEM_OF_UNDYING, "§d§lTotem do Mestre dos Invocadores", "mestre_invocadores", 51011,
                "Pulsando com almas convocadas.", "O véu obedece ao portador.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 4, true);
        meta.addEnchant(Enchantment.KNOCKBACK, 1, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "inv_damage", 8.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "inv_speed", -2.2, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack gravaton(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.NETHER_STAR, "§d§lNúcleo de Gravaton", "gravaton", 51012,
                "Um fragmento de gravidade colapsada.", "Puxa o mundo ao redor do impacto.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.KNOCKBACK, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "grav_damage", 9.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "grav_speed", -2.6, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_KNOCKBACK, "grav_kb", 0.8, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack generalEspectral(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.PHANTOM_MEMBRANE, "§f§lLâmina Espectral do General", "general_espectral", 51013,
                "Corta o ar como um fantasma.", "Leve, rápida e mortal.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.SHARPNESS, 6, true);
        meta.addEnchant(Enchantment.SWEEPING_EDGE, 3, true);
        meta.addEnchant(Enchantment.LOOTING, 2, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "ge_damage", 8.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "ge_speed", -1.8, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.MOVEMENT_SPEED, "ge_move", 0.02, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack crakenLuz(LLSMPCore plugin) {
        ItemStack it = base(plugin, Material.TRIDENT, "§b§lTridente do Craken da Luz", "craken_luz", 51014,
                "Um tridente banhado em luz abissal.", "Perfura e relampeja em mar aberto.");
        ItemMeta meta = it.getItemMeta();
        meta.addEnchant(Enchantment.IMPALING, 6, true);
        meta.addEnchant(Enchantment.LOYALTY, 3, true);
        meta.addEnchant(Enchantment.CHANNELING, 1, true);
        meta.addEnchant(Enchantment.UNBREAKING, 4, true);
        addAttr(meta, Attribute.ATTACK_DAMAGE, "craken_damage", 10.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        addAttr(meta, Attribute.ATTACK_SPEED, "craken_speed", -2.7, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
        it.setItemMeta(meta);
        return it;
    }
}
