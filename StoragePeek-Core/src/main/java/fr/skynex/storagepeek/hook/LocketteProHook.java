package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class LocketteProHook implements ProtectionHook {
    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        try {
            Class<?> api = Class.forName("me.crafter.mc.lockettepro.LocketteProAPI");
            Method isProtected = api.getMethod("isProtected", Block.class);
            if (!(boolean) isProtected.invoke(null, location.getBlock())) return true;
            Method isUser = api.getMethod("isUser", Block.class, Player.class);
            return (boolean) isUser.invoke(null, location.getBlock(), player);
        } catch (Throwable t) {
            return true;
        }
    }
}
