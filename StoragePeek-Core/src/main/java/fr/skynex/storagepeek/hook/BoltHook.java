package fr.skynex.storagepeek.hook;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;

public class BoltHook implements ProtectionHook {
    private Class<?> apiClass;
    private Method canAccessMethod;
    private boolean initFailed = false;

    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        if (initFailed) return false;
        try {
            if (apiClass == null) {
                apiClass = Class.forName("org.popcraft.bolt.BoltAPI");
                canAccessMethod = apiClass.getMethod("canAccess", Block.class, UUID.class, String[].class);
            }
            Object api = Bukkit.getServicesManager().load(apiClass);
            if (api == null) return false;
            return (boolean) canAccessMethod.invoke(api, location.getBlock(), player.getUniqueId(), new String[]{"interact"});
        } catch (Throwable t) {
            initFailed = true;
            Bukkit.getLogger().warning("[StoragePeek] BoltHook failed, failing closed: " + t.getMessage());
            return false;
        }
    }
}
