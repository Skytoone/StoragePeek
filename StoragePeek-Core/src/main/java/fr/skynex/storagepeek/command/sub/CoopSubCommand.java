package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import fr.skynex.storagepeek.session.PeekSession;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class CoopSubCommand implements SubCommand {

    private final StoragePeek plugin;

    public CoopSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "coop"; }

    @Override
    public String getPermission() { return "storagepeek.coop"; }

    @Override
    public String getUsage() { return "/sp coop"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (!player.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        boolean enabled;
        if (plugin.getCoopPlayers().remove(player.getUniqueId())) {
            enabled = false;
        } else {
            plugin.getCoopPlayers().add(player.getUniqueId());
            enabled = true;
        }
        PeekSession active = plugin.getActiveSessions().get(player.getUniqueId());
        if (active != null) {
            active.setCoopShared(enabled);
            active.refresh();
        }
        player.sendMessage(enabled
                ? "§a[StoragePeek] §fPartage visuel Coop activé (les joueurs proches voient votre HUD 3D)."
                : "§e[StoragePeek] §fPartage visuel Coop désactivé.");
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
