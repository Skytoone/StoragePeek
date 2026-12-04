package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import fr.skynex.storagepeek.util.FoliaScheduler;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Directional;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class NetworkSubCommand implements SubCommand {

    private final StoragePeek plugin;
    private final Map<UUID, FoliaScheduler.RepeatingTask> activeTasks = new ConcurrentHashMap<>();

    public NetworkSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "network"; }

    @Override
    public String getPermission() { return "storagepeek.network"; }

    @Override
    public String getUsage() { return "/sp network [radius]"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (!player.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        FoliaScheduler.RepeatingTask existing = activeTasks.remove(player.getUniqueId());
        if (existing != null) {
            existing.cancel();
            player.sendMessage("§e[StoragePeek] §fVue réseau Redstone/Hoppers désactivée.");
            return true;
        }
        int radius = 12;
        if (args.length >= 2) {
            try {
                radius = Math.min(24, Math.max(4, Integer.parseInt(args[1])));
            } catch (NumberFormatException ignored) {}
        }
        final int r = radius;
        final int[] ticks = {0};
        FoliaScheduler.RepeatingTask task = FoliaScheduler.runTimer(plugin, player, () -> {
            if (!player.isOnline() || ticks[0]++ >= 30) {
                FoliaScheduler.RepeatingTask t = activeTasks.remove(player.getUniqueId());
                if (t != null) t.cancel();
                return;
            }
            renderNetwork(player, r);
        }, 1L, 10L);
        activeTasks.put(player.getUniqueId(), task);
        player.sendMessage("§a[StoragePeek] §fVue réseau activée (15s, rayon " + r + "m) : §aVert = Fluide§f, §cRouge = Bloqué/Plein§f, §eJaune = Vide.");
        return true;
    }

    private void renderNetwork(Player player, int radius) {
        Location center = player.getLocation();
        int px = center.getBlockX(), py = center.getBlockY(), pz = center.getBlockZ();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius / 2; dy <= radius / 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Block block = center.getWorld().getBlockAt(px + dx, py + dy, pz + dz);
                    Material type = block.getType();
                    if (type != Material.HOPPER && type != Material.DROPPER && type != Material.DISPENSER && type != Material.CRAFTER) {
                        continue;
                    }
                    if (!(block.getBlockData() instanceof Directional dir)) continue;
                    Block target = block.getRelative(dir.getFacing());
                    boolean blocked = block.isBlockPowered() || block.isBlockIndirectlyPowered();
                    boolean empty = false;
                    if (block.getState() instanceof Container c) {
                        empty = c.getInventory().isEmpty();
                    }
                    boolean targetFull = false;
                    if (target.getState() instanceof Container tc) {
                        Inventory tinv = tc.getInventory();
                        targetFull = tinv.firstEmpty() == -1;
                    }
                    Color color = (blocked || targetFull) ? Color.RED : (empty ? Color.YELLOW : Color.LIME);
                    Particle.DustOptions dust = new Particle.DustOptions(color, 1.0f);
                    Location from = block.getLocation().add(0.5, 0.5, 0.5);
                    Location to = target.getLocation().add(0.5, 0.5, 0.5);
                    Vector step = to.toVector().subtract(from.toVector()).multiply(0.25);
                    for (int i = 1; i <= 4; i++) {
                        Location pLoc = from.clone().add(step.clone().multiply(i));
                        player.spawnParticle(Particle.DUST, pLoc, 1, 0, 0, 0, 0, dust);
                    }
                }
            }
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) return List.of("8", "12", "16", "24");
        return Collections.emptyList();
    }
}
