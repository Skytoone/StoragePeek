package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class KingdomsHook implements ProtectionHook {
    private Method getLandMethod;
    private Method isClaimedMethod;
    private Method getLandKingdomMethod;
    private Method getKingdomPlayerMethod;
    private Method getPlayerKingdomMethod;
    private boolean initFailed = false;

    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        if (initFailed) return false;
        try {
            if (getLandMethod == null) {
                Class<?> landClass = Class.forName("org.kingdoms.constants.land.Land");
                getLandMethod = landClass.getMethod("getLand", Location.class);
                isClaimedMethod = landClass.getMethod("isClaimed");
                getLandKingdomMethod = landClass.getMethod("getKingdom");
                Class<?> kpClass = Class.forName("org.kingdoms.constants.player.KingdomPlayer");
                getKingdomPlayerMethod = kpClass.getMethod("getKingdomPlayer", Player.class);
                getPlayerKingdomMethod = kpClass.getMethod("getKingdom");
            }
            Object land = getLandMethod.invoke(null, location);
            if (land == null) return true;
            if (!(boolean) isClaimedMethod.invoke(land)) return true;
            Object landKingdom = getLandKingdomMethod.invoke(land);
            if (landKingdom == null) return true;

            Object kp = getKingdomPlayerMethod.invoke(null, player);
            Object playerKingdom = getPlayerKingdomMethod.invoke(kp);
            return landKingdom.equals(playerKingdom);
        } catch (Throwable t) {
            initFailed = true;
            org.bukkit.Bukkit.getLogger().warning("[StoragePeek] KingdomsHook failed, failing closed: " + t.getMessage());
            return false;
        }
    }
}
