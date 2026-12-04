package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class BlockLockerHook implements ProtectionHook {
    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        try {
            Class<?> api = Class.forName("nl.rutgerkok.blocklocker.BlockLockerAPIv2");
            Method isProtected = api.getMethod("isProtected", Block.class);
            if (!(boolean) isProtected.invoke(null, location.getBlock())) return true;
            Method isAllowed = api.getMethod("isAllowed", Player.class, Block.class, boolean.class);
            return (boolean) isAllowed.invoke(null, player, location.getBlock(), false);
        } catch (Throwable t) {
            return true;
        }
    }
}
