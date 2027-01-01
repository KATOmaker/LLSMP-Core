package br.com.llsmp.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;

/**
 * Placar flutuante da maior horda registrada na Hora do Hush, no mesmo estilo
 * dos tops do LagLegalMastery (armor stands invisíveis, 10 lugares).
 */
final class HushLeaderboard {
    private static final String TAG = "ll.npc_top_hush";
    private static final int PLACES = 10;
    private static final double LINE_HEIGHT = 0.28;

    private record Place(String name, int value) {
    }

    private final LLSMPCore plugin;
    private final List<ArmorStand> lines = new ArrayList<>();

    HushLeaderboard(LLSMPCore plugin) {
        this.plugin = plugin;
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::refresh, 100L, 100L);
    }

    private void refresh() {
        ConfigurationSection at = plugin.getConfig().getConfigurationSection("hush.leaderboard");
        if (at == null) {
            clear();
            return;
        }
        World world = Bukkit.getWorld(at.getString("world", "hub"));
        if (world == null) return;
        Location base = new Location(world, at.getDouble("x"), at.getDouble("y"), at.getDouble("z"));
        if (!world.isChunkLoaded(base.getBlockX() >> 4, base.getBlockZ() >> 4)) return;
        List<Component> text = text();
        if (lines.size() != text.size() || lines.stream().anyMatch(line -> !line.isValid())) {
            clear();
            for (int i = 0; i < text.size(); i++) {
                lines.add(spawn(base.clone().add(0, (text.size() - i) * LINE_HEIGHT, 0)));
            }
        }
        for (int i = 0; i < text.size(); i++) {
            lines.get(i).customName(text.get(i));
        }
    }

    private List<Component> text() {
        List<Place> places = new ArrayList<>();
        var hush = plugin.getHushManager();
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            if (player.getName() == null) continue;
            int value = hush == null ? 0 : hush.bestWave(player);
            if (value > 0) places.add(new Place(player.getName(), value));
        }
        places.sort(Comparator.comparingInt((Place place) -> place.value()).reversed()
                .thenComparing(Place::name, String.CASE_INSENSITIVE_ORDER));
        List<Component> text = new ArrayList<>();
        text.add(Component.text("TOP maior horda registrada", NamedTextColor.GOLD));
        for (int i = 0; i < Math.min(PLACES, places.size()); i++) {
            Place place = places.get(i);
            text.add(Component.text((i + 1) + ". " + place.name() + " - " + place.value(),
                    i == 0 ? NamedTextColor.YELLOW : NamedTextColor.WHITE));
        }
        if (places.isEmpty()) {
            text.add(Component.text("Ninguém jogou a Hora do Hush ainda", NamedTextColor.GRAY));
        }
        return text;
    }

    private ArmorStand spawn(Location location) {
        return location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setPersistent(false);
            stand.setInvisible(true);
            stand.setMarker(true);
            stand.setGravity(false);
            stand.setInvulnerable(true);
            stand.setCustomNameVisible(true);
            stand.addScoreboardTag(TAG);
        });
    }

    void clear() {
        lines.forEach(line -> line.remove());
        lines.clear();
    }
}
