package br.com.llsmp.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

final class SpecialFishingListener implements Listener {
    private final LLSMPCore plugin;
    private final Random rng = new Random();
    SpecialFishingListener(LLSMPCore plugin) { this.plugin = plugin; }

    private NamespacedKey lavaKey() { return new NamespacedKey(plugin, "rod_lava"); }
    private NamespacedKey endKey() { return new NamespacedKey(plugin, "rod_end"); }

    private boolean hasLavaRod(ItemStack rod) {
        if (rod == null || !rod.hasItemMeta()) return false;
        return rod.getItemMeta().getPersistentDataContainer().has(lavaKey(), PersistentDataType.BYTE);
    }
    private boolean hasEndRod(ItemStack rod) {
        if (rod == null || !rod.hasItemMeta()) return false;
        return rod.getItemMeta().getPersistentDataContainer().has(endKey(), PersistentDataType.BYTE);
    }

    @EventHandler
    public void onInteractFisher(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Entity clicked = event.getRightClicked();
        if (!clicked.getScoreboardTags().contains("ll.npc_fisher")) return;
        Player p = event.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType() != Material.FISHING_ROD) return;
        ItemStack off = p.getInventory().getItemInOffHand();

        if (off.getType() == Material.NETHERITE_INGOT && !hasLavaRod(hand)) {
            ItemMeta meta = hand.getItemMeta();
            meta.getPersistentDataContainer().set(lavaKey(), PersistentDataType.BYTE, (byte)1);
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("§6Upgrade: Pesca na Lava");
            meta.setLore(lore);
            hand.setItemMeta(meta);
            off.setAmount(off.getAmount() - 1);
            p.sendMessage("§6[Pescador] §fSua vara agora pesca na lava do Nether!");
            event.setCancelled(true);
            return;
        }
        if (off.getType() == Material.END_STONE && hasLavaRod(hand) && !hasEndRod(hand)) {
            ItemMeta meta = hand.getItemMeta();
            meta.getPersistentDataContainer().set(endKey(), PersistentDataType.BYTE, (byte)1);
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("§dUpgrade: Pesca no Void (The End)");
            meta.setLore(lore);
            hand.setItemMeta(meta);
            off.setAmount(off.getAmount() - 1);
            p.sendMessage("§6[Pescador] §fSua vara agora pesca no void do The End!");
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFish(PlayerFishEvent event) {
        Player p = event.getPlayer();
        ItemStack rod = p.getInventory().getItemInMainHand();
        if (rod.getType() != Material.FISHING_ROD) rod = p.getInventory().getItemInOffHand();
        boolean lavaRod = hasLavaRod(rod);
        boolean endRod = hasEndRod(rod);
        FishHook hook = event.getHook();

        if (event.getState() == PlayerFishEvent.State.FISHING) {
            // schedule simulated catch for lava/end
            Bukkit.getScheduler().runTaskLater(plugin, () -> simulateBite(event, p, hook, lavaRod, endRod), 60L + rng.nextInt(80));
            return;
        }
        if (event.getState() == PlayerFishEvent.State.REEL_IN || event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            // if hook was in lava/end and we marked it, give custom loot
            if (hook.getScoreboardTags().contains("llsmp_lava_bite")) {
                event.setCancelled(true);
                hook.remove();
                giveLoot(p, netherLoot());
                p.sendMessage("§6[Pesca] §fVocê pescou algo na lava!");
            } else if (hook.getScoreboardTags().contains("llsmp_end_bite")) {
                event.setCancelled(true);
                hook.remove();
                giveLoot(p, endLoot());
                p.sendMessage("§d[Pesca] §fVocê pescou algo no void!");
            }
        }
    }

    private void simulateBite(PlayerFishEvent event, Player p, FishHook hook, boolean lavaRod, boolean endRod) {
        if (hook == null || hook.isDead() || !p.isOnline()) return;
        Location loc = hook.getLocation();
        Material at = loc.getBlock().getType();
        boolean inLava = at == Material.LAVA;
        boolean endVoid = (p.getWorld().getEnvironment() == World.Environment.THE_END && endRod && isOverVoid(loc));
        if (inLava && lavaRod) {
            hook.addScoreboardTag("llsmp_lava_bite");
            p.playSound(p.getLocation(), "entity.fishing_bobber.splash", 1f, 1f);
            p.sendMessage("§6[Pesca] §ePuxou! Recolha a vara!");
        } else if (endVoid) {
            hook.addScoreboardTag("llsmp_end_bite");
            p.playSound(p.getLocation(), "entity.fishing_bobber.splash", 1f, 0.7f);
            p.sendMessage("§d[Pesca] §eAlgo mordeu no void! Recolha a vara!");
        }
    }

    private boolean isOverVoid(Location loc) {
        World w = loc.getWorld();
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        int y = loc.getBlockY();
        // consider "over void" if there are no solid blocks below in the End
        for (int yy = y; yy >= Math.max(w.getMinHeight(), y - 40); yy--) {
            Material m = w.getBlockAt(x, yy, z).getType();
            if (m.isSolid()) return false;
        }
        return loc.getY() < 80; // End islands are around y 60; void below
    }

    private void giveLoot(Player p, ItemStack item) {
        var left = p.getInventory().addItem(item);
        for (ItemStack it : left.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), it);
        }
        p.giveExp(2);
    }

    private ItemStack netherLoot() {
        Material[] pool = {
            Material.NETHERRACK, Material.QUARTZ, Material.GOLD_NUGGET, Material.GLOWSTONE_DUST,
            Material.MAGMA_CREAM, Material.BLAZE_ROD, Material.GHAST_TEAR, Material.NETHERITE_SCRAP,
            Material.BONE, Material.SOUL_SAND
        };
        Material m = pool[rng.nextInt(pool.length)];
        int amount = 1 + rng.nextInt(3);
        if (m == Material.NETHERITE_SCRAP) amount = 1;
        if (m == Material.BLAZE_ROD || m == Material.GHAST_TEAR) amount = 1;
        return new ItemStack(m, amount);
    }

    private ItemStack endLoot() {
        Material[] pool = {
            Material.END_STONE, Material.CHORUS_FRUIT, Material.ENDER_PEARL, Material.OBSIDIAN,
            Material.PHANTOM_MEMBRANE, Material.SHULKER_SHELL, Material.POPPED_CHORUS_FRUIT
        };
        Material m = pool[rng.nextInt(pool.length)];
        int amount = 1 + rng.nextInt(2);
        if (m == Material.SHULKER_SHELL) amount = 1;
        return new ItemStack(m, amount);
    }
}
