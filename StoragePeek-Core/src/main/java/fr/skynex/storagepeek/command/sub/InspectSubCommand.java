package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import fr.skynex.storagepeek.session.PeekSession;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.Collections;
import java.util.List;

public class InspectSubCommand implements SubCommand {

    private final StoragePeek plugin;

    public InspectSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "inspect"; }

    @Override
    public String getPermission() { return "storagepeek.inspect"; }

    @Override
    public String getUsage() { return "/sp inspect <player> [enderchest|inventory]"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player admin = (Player) sender;
        if (!admin.hasPermission(getPermission())) {
            admin.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        if (args.length < 2) {
            PeekSession existing = plugin.getActiveSessions().remove(admin.getUniqueId());
            if (existing != null && existing.isPinned()) {
                existing.cleanup(true);
                admin.sendMessage("§e[StoragePeek] §fInspection 3D fermée.");
                return true;
            }
            admin.sendMessage("§eUsage: §f" + getUsage());
            return true;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null || !target.isOnline()) {
            admin.sendMessage("§c[StoragePeek] §fJoueur introuvable ou hors ligne : " + args[1]);
            return true;
        }
        boolean useInv = args.length >= 3 && (args[2].equalsIgnoreCase("inventory") || args[2].equalsIgnoreCase("inv"));
        Inventory targetInv = useInv ? target.getInventory() : target.getEnderChest();
        String title = useInv ? "§d[Inspect Inv: " + target.getName() + "]" : "§5[Inspect EnderChest: " + target.getName() + "]";

        PeekSession prev = plugin.getActiveSessions().remove(admin.getUniqueId());
        if (prev != null) prev.cleanup(true);

        PeekSession session = new PeekSession(admin, null, null, targetInv, title);
        Location front = admin.getEyeLocation().add(admin.getEyeLocation().getDirection().normalize().multiply(2.0));
        session.setPinned(true);
        session.setPinnedLocation(front);
        session.update(true);
        plugin.getActiveSessions().put(admin.getUniqueId(), session);

        admin.sendMessage("§a[StoragePeek] §fInspection 3D ouverte : " + title + " §7(§e/sp pin §fou §e/sp inspect §fpour fermer)");
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) {
            String input = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(input))
                    .toList();
        }
        if (args.length == 3) {
            return List.of("enderchest", "inventory");
        }
        return Collections.emptyList();
    }
}
