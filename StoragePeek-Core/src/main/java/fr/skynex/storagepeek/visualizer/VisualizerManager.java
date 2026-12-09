package fr.skynex.storagepeek.visualizer;

import fr.skynex.storagepeek.StoragePeek;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VisualizerManager {

    private final StoragePeek plugin;
    private final Map<Location, VisualizerSession> activeSessions = new ConcurrentHashMap<>();
    private fr.skynex.storagepeek.util.FoliaScheduler.RepeatingTask tickTaskHandle;

    public VisualizerManager(StoragePeek plugin) {
        this.plugin = plugin;
        startTicking();
    }

    private void startTicking() {
        tickTaskHandle = fr.skynex.storagepeek.util.FoliaScheduler.runTimer(plugin, null, () -> {
            Iterator<Map.Entry<Location, VisualizerSession>> it = activeSessions.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Location, VisualizerSession> entry = it.next();
                VisualizerSession session = entry.getValue();
                
                // Remove distant/offline viewers
                Location bLoc = entry.getKey();
                if (bLoc.getWorld() == null) {
                    session.cleanup();
                    it.remove();
                    continue;
                }
                if (fr.skynex.storagepeek.util.FoliaScheduler.isFolia()) {
                    for (UUID uuid : new ArrayList<>(session.getViewers())) {
                        Player player = org.bukkit.Bukkit.getPlayer(uuid);
                        if (player == null || !player.isOnline()) {
                            session.getViewers().remove(uuid);
                            continue;
                        }
                        fr.skynex.storagepeek.util.FoliaScheduler.runTask(plugin, player, () -> {
                            Location pLoc = player.getLocation();
                            if (pLoc.getWorld() == null || !pLoc.getWorld().equals(bLoc.getWorld()) || pLoc.distanceSquared(bLoc) > 100) {
                                session.removeViewer(player);
                            }
                        });
                    }
                    fr.skynex.storagepeek.util.FoliaScheduler.runRegionTask(plugin, bLoc, () -> {
                        if (!session.isValid() || session.getViewers().isEmpty()) {
                            session.cleanup();
                            activeSessions.remove(bLoc, session);
                            return;
                        }
                        try {
                            session.update();
                        } catch (Throwable t) {
                            plugin.getLogger().warning("[StoragePeek] Error updating visualizer session: " + t.getMessage());
                            session.cleanup();
                            activeSessions.remove(bLoc, session);
                        }
                    });
                    continue;
                }

                session.getViewers().removeIf(uuid -> {
                    org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(uuid);
                    if (player == null || !player.isOnline()) {
                        return true;
                    }
                    Location pLoc = player.getLocation();
                    if (pLoc.getWorld() == null || !pLoc.getWorld().equals(bLoc.getWorld()) || pLoc.distanceSquared(bLoc) > 100) {
                        session.removeViewer(player);
                        return true;
                    }
                    return false;
                });

                // Cleanup if session is invalid or has no viewers
                if (!session.isValid() || session.getViewers().isEmpty()) {
                    session.cleanup();
                    it.remove();
                    continue;
                }
                
                try {
                    session.update();
                } catch (Throwable t) {
                    plugin.getLogger().warning("[StoragePeek] Error updating visualizer session: " + t.getMessage());
                    session.cleanup();
                    it.remove();
                }
            }
        }, 1L, 2L);
    }

    public void addPlayerToSession(Block block, Player player, Inventory inventory) {
        if (!plugin.getConfig().getBoolean("visualizers.enabled", true)) {
            return;
        }

        Location loc = block.getLocation();
        VisualizerSession session = activeSessions.get(loc);
        if (session == null) {
            session = new VisualizerSession(block, inventory);
            activeSessions.put(loc, session);
        }
        session.addViewer(player);
    }

    public void removePlayerFromSession(Block block, Player player) {
        Location loc = block.getLocation();
        VisualizerSession session = activeSessions.get(loc);
        if (session != null) {
            session.removeViewer(player);
        }
    }

    public void removePlayerFromAll(Player player) {
        UUID uuid = player.getUniqueId();
        for (VisualizerSession session : activeSessions.values()) {
            if (session.getViewers().contains(uuid)) {
                session.removeViewer(player);
            }
        }
    }

    public void clearSession(Block block) {
        Location loc = block.getLocation();
        VisualizerSession session = activeSessions.remove(loc);
        if (session != null) {
            session.cleanup();
        }
    }

    public void cleanupWorld(org.bukkit.World world) {
        if (world == null) return;
        activeSessions.entrySet().removeIf(entry -> {
            if (world.equals(entry.getKey().getWorld())) {
                entry.getValue().cleanup();
                return true;
            }
            return false;
        });
    }

    public void cleanupChunk(org.bukkit.Chunk chunk) {
        if (chunk == null) return;
        org.bukkit.World world = chunk.getWorld();
        int cx = chunk.getX();
        int cz = chunk.getZ();
        activeSessions.entrySet().removeIf(entry -> {
            Location loc = entry.getKey();
            if (world.equals(loc.getWorld()) && (loc.getBlockX() >> 4) == cx && (loc.getBlockZ() >> 4) == cz) {
                entry.getValue().cleanup();
                return true;
            }
            return false;
        });
    }

    public void shutdown() {
        if (tickTaskHandle != null) {
            tickTaskHandle.cancel();
        }
        for (VisualizerSession session : activeSessions.values()) {
            session.cleanup();
        }
        activeSessions.clear();
    }
}
