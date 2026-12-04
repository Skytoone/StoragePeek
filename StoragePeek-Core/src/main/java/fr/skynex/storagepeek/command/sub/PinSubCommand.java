package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import fr.skynex.storagepeek.session.PeekSession;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class PinSubCommand implements SubCommand {

    private final StoragePeek plugin;

    public PinSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "pin"; }

    @Override
    public String getPermission() { return "storagepeek.pin"; }

    @Override
    public String getUsage() { return "/sp pin"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (!player.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        PeekSession session = plugin.getActiveSessions().get(player.getUniqueId());
        if (session == null) {
            player.sendMessage("§c[StoragePeek] §fRegardez un conteneur pour l'épingler.");
            return true;
        }
        boolean next = !session.isPinned();
        session.setPinned(next);
        player.sendMessage(next ? "§b[StoragePeek] §fHUD épinglé sur place !" : "§e[StoragePeek] §fHUD désépinglé.");
        session.update(true);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
