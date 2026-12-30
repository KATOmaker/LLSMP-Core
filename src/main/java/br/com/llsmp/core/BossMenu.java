package br.com.llsmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

final class BossMenu implements Listener {
    private final LLSMPCore plugin;
    static final String TITLE = "§8LLSMP Bosses";

    BossMenu(LLSMPCore plugin) { this.plugin = plugin; }

    void open(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        put(inv, 10, Material.ROTTEN_FLESH, "§6Golias", "golias");
        put(inv, 11, Material.BOW, "§fRei Esqueleto", "skeleton_king");
        put(inv, 12, Material.SPIDER_EYE, "§2Rainha Aranha", "spider_queen");
        put(inv, 13, Material.NETHERITE_SCRAP, "§4Devorador", "devourer");
        put(inv, 14, Material.BLAZE_POWDER, "§cLorde das Cinzas", "ash_lord");
        put(inv, 15, Material.TOTEM_OF_UNDYING, "§5Disciplo do I8", "archmage");
        put(inv, 16, Material.ECHO_SHARD, "§3The Abyss", "abyss");
        p.openInventory(inv);
    }

    private void put(Inventory inv, int slot, Material mat, String name, String id) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(java.util.List.of("§7Clique para spawnar (core)", "§8id:" + id));
        it.setItemMeta(meta);
        inv.setItem(slot, it);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!e.getView().getTitle().equals(TITLE)) return;
        e.setCancelled(true);
        ItemStack it = e.getCurrentItem();
        if (it == null || !it.hasItemMeta() || !it.getItemMeta().hasLore()) return;
        String id = null;
        for (String line : it.getItemMeta().getLore()) {
            if (line.startsWith("§8id:")) id = line.substring("§8id:".length());
        }
        if (id == null) return;
        if (!p.hasPermission("minecraft.command.give")) { p.sendMessage("§cSem permissão."); return; }
        p.closeInventory();
        var ent = BossFactory.spawn(plugin, p.getLocation().add(2,0,2), id, 50);
        if (ent == null) p.sendMessage("§cBoss inválido.");
        else p.sendMessage("§6[LLSMP] §aBoss spawnado: " + id);
    }
}
