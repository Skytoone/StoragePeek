package fr.skynex.storagepeek.manager;

import fr.skynex.storagepeek.StoragePeek;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class StockAlertManager {

    private final StoragePeek plugin;
    private final File file;
    private final Map<String, Map<Material, Integer>> alerts = new ConcurrentHashMap<>();
    private final Map<String, TextDisplay> activeBadges = new ConcurrentHashMap<>();

    public StockAlertManager(StoragePeek plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "alerts.yml");
        load();
    }

    private String key(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    public void setAlert(Location loc, Material mat, int minAmount) {
        alerts.computeIfAbsent(key(loc), k -> new ConcurrentHashMap<>()).put(mat, minAmount);
        save();
    }

    public void clearAlerts(Location loc) {
        String k = key(loc);
        alerts.remove(k);
        TextDisplay badge = activeBadges.remove(k);
        if (badge != null && badge.isValid()) badge.remove();
        save();
    }

    public void tickAll() {
        if (alerts.isEmpty()) return;
        for (Map.Entry<String, Map<Material, Integer>> entry : alerts.entrySet()) {
            String k = entry.getKey();
            String[] parts = k.split(":");
            if (parts.length != 4) continue;
            World w = Bukkit.getWorld(parts[0]);
            if (w == null) continue;
            int x, y, z;
            try {
                x = Integer.parseInt(parts[1]);
                y = Integer.parseInt(parts[2]);
                z = Integer.parseInt(parts[3]);
            } catch (NumberFormatException ignored) {
                continue;
            }
            Location loc = new Location(w, x, y, z);
            if (fr.skynex.storagepeek.util.FoliaScheduler.isFolia()) {
                fr.skynex.storagepeek.util.FoliaScheduler.runRegionTask(plugin, loc, () -> tickAlertAtLocation(k, w, x, y, z, loc, entry.getValue()));
            } else {
                tickAlertAtLocation(k, w, x, y, z, loc, entry.getValue());
            }
        }
    }

    private void tickAlertAtLocation(String k, World w, int x, int y, int z, Location loc, Map<Material, Integer> requirements) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            removeBadge(k);
            return;
        }
        boolean playerNear = false;
        Player nearPlayer = null;
        for (Player p : w.getPlayers()) {
            if (p.getLocation().distanceSquared(loc) <= 256.0) {
                playerNear = true;
                nearPlayer = p;
                break;
            }
        }
        if (!playerNear) {
            removeBadge(k);
            return;
        }
        Block block = loc.getBlock();
        Inventory inv = plugin.getHookManager().getInventory(block, nearPlayer);
        if (inv == null) {
            removeBadge(k);
            return;
        }
        List<String> warnings = new ArrayList<>();
        for (Map.Entry<Material, Integer> req : requirements.entrySet()) {
            int count = 0;
            for (ItemStack item : inv.getContents()) {
                if (item != null && item.getType() == req.getKey()) {
                    count += item.getAmount();
                }
            }
            if (count < req.getValue()) {
                warnings.add("§c⚠ " + req.getKey().name() + " §7(" + count + "/" + req.getValue() + ")");
            }
        }
        if (warnings.isEmpty()) {
            removeBadge(k);
        } else {
            String text = "§4§l[STOCK BAS]\n" + String.join("\n", warnings);
            Location badgeLoc = loc.clone().add(0.5, 1.45, 0.5);
            TextDisplay badge = activeBadges.get(k);
            if (badge == null || !badge.isValid()) {
                badge = w.spawn(badgeLoc, TextDisplay.class, ent -> {
                    plugin.tagDisplayEntity(ent);
                    ent.setBillboard(Display.Billboard.CENTER);
                    ent.setBrightness(new Display.Brightness(15, 15));
                    ent.setBackgroundColor(Color.fromARGB(170, 50, 10, 10));
                    Transformation t = ent.getTransformation();
                    t.getScale().set(0.28f, 0.28f, 0.28f);
                    ent.setTransformation(t);
                });
                activeBadges.put(k, badge);
            }
            badge.text(LegacyComponentSerializer.legacySection().deserialize(text));
        }
    }

    private void removeBadge(String k) {
        TextDisplay badge = activeBadges.remove(k);
        if (badge != null && badge.isValid()) {
            badge.remove();
        }
    }

    public void cleanupAll() {
        for (TextDisplay badge : activeBadges.values()) {
            if (badge != null && badge.isValid()) badge.remove();
        }
        activeBadges.clear();
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("alerts");
        if (sec == null) return;
        for (String locKey : sec.getKeys(false)) {
            ConfigurationSection matSec = sec.getConfigurationSection(locKey);
            if (matSec == null) continue;
            Map<Material, Integer> map = new ConcurrentHashMap<>();
            for (String matName : matSec.getKeys(false)) {
                try {
                    map.put(Material.valueOf(matName), matSec.getInt(matName));
                } catch (IllegalArgumentException ignored) {}
            }
            if (!map.isEmpty()) alerts.put(locKey, map);
        }
    }

    private final Object saveLock = new Object();

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<String, Map<Material, Integer>> e : alerts.entrySet()) {
            for (Map.Entry<Material, Integer> m : e.getValue().entrySet()) {
                cfg.set("alerts." + e.getKey() + "." + m.getKey().name(), m.getValue());
            }
        }
        fr.skynex.storagepeek.util.FoliaScheduler.runAsync(plugin, () -> {
            synchronized (saveLock) {
                try {
                    if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
                    cfg.save(file);
                } catch (IOException e) {
                    plugin.getLogger().warning("[StoragePeek] Failed to save stock-alerts.yml: " + e.getMessage());
                }
            }
        });
    }
}
