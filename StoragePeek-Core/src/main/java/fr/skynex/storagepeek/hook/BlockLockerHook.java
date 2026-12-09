package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class BlockLockerHook implements ProtectionHook {
    private Method isProtectedMethod;
    private Method isAllowedMethod;
    private boolean initFailed = false;

    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        if (initFailed) return false;
        try {
            if (isProtectedMethod == null) {
                Class<?> api = Class.forName("nl.rutgerkok.blocklocker.BlockLockerAPIv2");
                isProtectedMethod = api.getMethod("isProtected", Block.class);
                isAllowedMethod = api.getMethod("isAllowed", Player.class, Block.class, boolean.class);
            }
            if (!(boolean) isProtectedMethod.invoke(null, location.getBlock())) return true;
            return (boolean) isAllowedMethod.invoke(null, player, location.getBlock(), false);
        } catch (Throwable t) {
            initFailed = true;
            org.bukkit.Bukkit.getLogger().warning("[StoragePeek] BlockLockerHook failed, failing closed: " + t.getMessage());
            return false;
        }
    }
}
