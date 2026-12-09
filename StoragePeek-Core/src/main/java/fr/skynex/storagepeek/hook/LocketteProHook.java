package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class LocketteProHook implements ProtectionHook {
    private Method isProtectedMethod;
    private Method isUserMethod;
    private boolean initFailed = false;

    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        if (initFailed) return false;
        try {
            if (isProtectedMethod == null) {
                Class<?> api = Class.forName("me.crafter.mc.lockettepro.LocketteProAPI");
                isProtectedMethod = api.getMethod("isProtected", Block.class);
                isUserMethod = api.getMethod("isUser", Block.class, Player.class);
            }
            if (!(boolean) isProtectedMethod.invoke(null, location.getBlock())) return true;
            return (boolean) isUserMethod.invoke(null, location.getBlock(), player);
        } catch (Throwable t) {
            initFailed = true;
            org.bukkit.Bukkit.getLogger().warning("[StoragePeek] LocketteProHook failed, failing closed: " + t.getMessage());
            return false;
        }
    }
}
