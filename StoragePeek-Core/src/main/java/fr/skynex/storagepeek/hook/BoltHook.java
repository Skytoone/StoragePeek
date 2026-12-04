package fr.skynex.storagepeek.hook;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

public class BoltHook implements ProtectionHook {
    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        try {
            Class<?> apiClass = Class.forName("org.popcraft.bolt.BoltAPI");
            Object api = Bukkit.getServicesManager().load(apiClass);
            if (api == null) return true;
            Method canAccess = apiClass.getMethod("canAccess", Block.class, UUID.class, String[].class);
            return (boolean) canAccess.invoke(api, location.getBlock(), player.getUniqueId(), new String[]{"interact"});
        } catch (Throwable t) {
            return true;
        }
    }
}
