package br.com.llsmp.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * "Bolsinhas" (bundles) do modo Hush, no mesmo formato das recompensas dos bosses
 * do LagLegalMastery: bundle com nome dourado "Espólio: ..." que desaparece quando
 * é esvaziado.
 */
final class HushLoot {
    private static final class Entry {
        final Material material;
        final int min;
        final int max;
        final int weight;
        final boolean ticket;

        Entry(Material material, int min, int max, int weight, boolean ticket) {
            this.material = material;
            this.min = min;
            this.max = max;
            this.weight = weight;
            this.ticket = ticket;
        }
    }

    private final LLSMPCore plugin;
    private final Random rng = new Random();
    private final NamespacedKey bagKey;

    HushLoot(LLSMPCore plugin) {
        this.plugin = plugin;
        this.bagKey = new NamespacedKey(plugin, "loot_bag");
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::sweepAll, 20L, 10L);
    }

    /** Bundle vazio marcado por nós é removido, como o LootBags do boss mode. */
    private void sweepAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            sweep(player);
        }
    }

    private void sweep(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (spent(inventory.getItem(slot))) {
                inventory.setItem(slot, null);
            }
        }
        if (spent(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
        }
    }

    private boolean spent(ItemStack item) {
        if (item == null || !(item.getItemMeta() instanceof BundleMeta meta) || meta.hasItems()) {
            return false;
        }
        return meta.getPersistentDataContainer().has(bagKey, PersistentDataType.BYTE);
    }

    /**
     * Entrega uma bolsinha "Espólio: <title>". Se o inventário estiver cheio,
     * a bolsinha cai no chão reservada para o jogador, sem se perder.
     */
    void giveBag(Player player, String title, List<ItemStack> items) {
        if (player == null || items == null || items.isEmpty()) return;
        ItemStack bundle = createBag(title, items);
        var leftovers = player.getInventory().addItem(bundle);
        if (leftovers.isEmpty()) {
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            player.sendMessage(Component.text("Sua bolsinha chegou: Espólio: " + title, NamedTextColor.GOLD));
            return;
        }
        for (ItemStack rest : leftovers.values()) {
            Item dropped = player.getWorld().dropItem(player.getLocation(), rest);
            dropped.setOwner(player.getUniqueId());
            dropped.setUnlimitedLifetime(true);
        }
        player.sendMessage(Component.text("Inventário cheio: sua bolsinha caiu no chão (Espólio: " + title + ").",
                NamedTextColor.GOLD));
    }

    private ItemStack createBag(String title, List<ItemStack> items) {
        ItemStack bundle = new ItemStack(Material.BUNDLE);
        BundleMeta meta = (BundleMeta) bundle.getItemMeta();
        meta.displayName(Component.text("Espólio: " + title, NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.getPersistentDataContainer().set(bagKey, PersistentDataType.BYTE, (byte) 1);
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            for (int left = item.getAmount(); left > 0; left -= item.getMaxStackSize()) {
                ItemStack part = item.clone();
                part.setAmount(Math.min(left, item.getMaxStackSize()));
                meta.addItem(part);
            }
        }
        bundle.setItemMeta(meta);
        return bundle;
    }

    /** Loot de uma horda concluída (uma bolsinha por participante vivo). */
    List<ItemStack> waveLoot(int wave) {
        List<Entry> table = new ArrayList<>();
        table.add(new Entry(Material.EMERALD, 4, 12, 25, false));
        table.add(new Entry(Material.IRON_INGOT, 6, 14, 20, false));
        table.add(new Entry(Material.GOLD_INGOT, 4, 10, 15, false));
        table.add(new Entry(Material.DIAMOND, 1, 2, 12, false));
        table.add(new Entry(Material.GOLDEN_APPLE, 1, 2, 12, false));
        table.add(new Entry(Material.EXPERIENCE_BOTTLE, 6, 12, 10, false));
        table.add(new Entry(Material.PAPER, 1, 2, 8, true));
        if (wave >= 15) table.add(new Entry(Material.NETHERITE_SCRAP, 1, 2, 8, false));
        if (wave >= 30) table.add(new Entry(Material.ENCHANTED_GOLDEN_APPLE, 1, 1, 4, false));
        int rolls = Math.min(4, 1 + wave / 8);
        return roll(table, rolls);
    }

    /** Recompensa final da partida, dentro de uma bolsinha (os itens antigos). */
    List<ItemStack> finalLoot(int wave) {
        List<ItemStack> items = new ArrayList<>();
        items.add(new ItemStack(Material.GOLDEN_APPLE, Math.max(2, Math.min(8, 1 + wave / 3))));
        items.add(new ItemStack(Material.COOKED_BEEF, Math.max(8, Math.min(32, wave))));
        if (wave >= 10) items.add(new ItemStack(Material.DIAMOND, Math.max(1, Math.min(8, wave / 5))));
        if (wave >= 20) items.add(new ItemStack(Material.NETHERITE_SCRAP, Math.max(1, Math.min(4, wave / 10))));
        if (wave >= 30) items.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
        return items;
    }

    private List<ItemStack> roll(List<Entry> table, int rolls) {
        int total = 0;
        for (Entry e : table) total += e.weight;
        List<ItemStack> drops = new ArrayList<>();
        if (total <= 0) return drops;
        for (int roll = 0; roll < rolls; roll++) {
            int pick = rng.nextInt(total);
            for (Entry e : table) {
                pick -= e.weight;
                if (pick >= 0) continue;
                ItemStack item = e.ticket ? ticket() : new ItemStack(e.material);
                item.setAmount(e.min + rng.nextInt(Math.max(1, e.max - e.min + 1)));
                drops.add(item);
                break;
            }
        }
        return drops;
    }

    /** Ticket de Isca compatível com o item do LagLegalMastery (PDC laglegalmastery:ticket). */
    private static ItemStack ticket() {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Ticket de Isca", NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text("Troque por iscas no Pescador.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(new NamespacedKey("laglegalmastery", "ticket"),
                PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }
}
