package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import fr.skynex.storagepeek.session.PeekSession;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class CompareSubCommand implements SubCommand {

    private final StoragePeek plugin;

    public CompareSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "compare"; }

    @Override
    public String getPermission() { return "storagepeek.compare"; }

    @Override
    public String getUsage() { return "/sp compare"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (!player.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        PeekSession existing = plugin.getPinnedSessions().remove(player.getUniqueId());
        if (existing != null) {
            existing.cleanup(true);
            player.sendMessage("§e[StoragePeek] §fComparaison côte à côte désactivée.");
            return true;
        }
        Block target = player.getTargetBlockExact(6);
        if (target == null || target.getType().isAir()) {
            player.sendMessage("§c[StoragePeek] §fVisez un premier conteneur à épingler pour comparer.");
            return true;
        }
        PeekSession compareSession = new PeekSession(player, target, null);
        if (compareSession.getInventory() == null) {
            compareSession.cleanup(true);
            player.sendMessage("§c[StoragePeek] §fCe bloc n'est pas un conteneur valide.");
            return true;
        }
        compareSession.setPinned(true);
        compareSession.setPinnedLocation(target.getLocation().add(0.5, 1.6, 0.5));
        compareSession.update(true);
        plugin.getPinnedSessions().put(player.getUniqueId(), compareSession);
        player.sendMessage("§a[StoragePeek] §fConteneur #1 épinglé ! Regardez maintenant un 2e conteneur pour comparer. (§e/sp compare §fpour fermer)");
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
