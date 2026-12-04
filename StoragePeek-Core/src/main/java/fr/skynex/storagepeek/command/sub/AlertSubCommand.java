package fr.skynex.storagepeek.command.sub;

import fr.skynex.storagepeek.StoragePeek;
import fr.skynex.storagepeek.command.SubCommand;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class AlertSubCommand implements SubCommand {

    private final StoragePeek plugin;

    public AlertSubCommand(StoragePeek plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() { return "alert"; }

    @Override
    public String getPermission() { return "storagepeek.alert"; }

    @Override
    public String getUsage() { return "/sp alert <material|clear> [min]"; }

    @Override
    public boolean isPlayerOnly() { return true; }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (!player.hasPermission(getPermission())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission"));
            return true;
        }
        Block target = player.getTargetBlockExact(6);
        if (target == null || target.getType().isAir()) {
            player.sendMessage("§c[StoragePeek] §fVisez un conteneur pour configurer une alerte de stock.");
            return true;
        }
        if (args.length < 2) {
            player.sendMessage("§eUsage: §f" + getUsage());
            return true;
        }
        if (args[1].equalsIgnoreCase("clear")) {
            plugin.getStockAlertManager().clearAlerts(target.getLocation());
            player.sendMessage("§a[StoragePeek] §fAlertes supprimées pour ce conteneur.");
            return true;
        }
        Material mat;
        try {
            mat = Material.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage("§c[StoragePeek] §fMatériau invalide : " + args[1]);
            return true;
        }
        int min = 64;
        if (args.length >= 3) {
            try {
                min = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException ignored) {}
        }
        plugin.getStockAlertManager().setAlert(target.getLocation(), mat, min);
        player.sendMessage("§a[StoragePeek] §fAlerte définie : §e" + mat.name() + " < " + min);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) {
            String input = args[1].toUpperCase();
            List<String> opts = new java.util.ArrayList<>();
            if ("CLEAR".startsWith(input)) opts.add("clear");
            Arrays.stream(Material.values())
                    .filter(Material::isItem)
                    .map(Enum::name)
                    .filter(n -> n.startsWith(input))
                    .limit(25)
                    .forEach(opts::add);
            return opts;
        }
        if (args.length == 3 && !args[1].equalsIgnoreCase("clear")) {
            return List.of("16", "32", "64", "128", "512");
        }
        return Collections.emptyList();
    }
}
