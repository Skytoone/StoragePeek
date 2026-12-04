package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class KingdomsHook implements ProtectionHook {
    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        try {
            Class<?> landClass = Class.forName("org.kingdoms.constants.land.Land");
            Object land = landClass.getMethod("getLand", Location.class).invoke(null, location);
            if (land == null) return true;
            boolean isClaimed = (boolean) landClass.getMethod("isClaimed").invoke(land);
            if (!isClaimed) return true;
            Object landKingdom = landClass.getMethod("getKingdom").invoke(land);
            if (landKingdom == null) return true;

            Class<?> kpClass = Class.forName("org.kingdoms.constants.player.KingdomPlayer");
            Object kp = kpClass.getMethod("getKingdomPlayer", Player.class).invoke(null, player);
            Object playerKingdom = kpClass.getMethod("getKingdom").invoke(kp);
            return landKingdom.equals(playerKingdom);
        } catch (Throwable t) {
            return true;
        }
    }
}
