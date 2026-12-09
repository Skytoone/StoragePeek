package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class FactionsHook implements ProtectionHook {
    private java.lang.reflect.Constructor<?> fLocationConstructor;
    private Object boardInstance;
    private Method getFactionAtMethod;
    private Method isWildernessMethod;
    private Object fPlayersInstance;
    private Method getByPlayerMethod;
    private Method getFactionMethod;
    private boolean initFailed = false;

    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        if (initFailed) return false;
        try {
            if (fLocationConstructor == null) {
                Class<?> fLocationClass = Class.forName("com.massivecraft.factions.FLocation");
                fLocationConstructor = fLocationClass.getConstructor(Location.class);
                Class<?> boardClass = Class.forName("com.massivecraft.factions.Board");
                boardInstance = boardClass.getMethod("getInstance").invoke(null);
                getFactionAtMethod = boardClass.getMethod("getFactionAt", fLocationClass);
                Class<?> fPlayersClass = Class.forName("com.massivecraft.factions.FPlayers");
                fPlayersInstance = fPlayersClass.getMethod("getInstance").invoke(null);
                getByPlayerMethod = fPlayersClass.getMethod("getByPlayer", Player.class);
            }
            Object fLoc = fLocationConstructor.newInstance(location);
            Object factionAt = getFactionAtMethod.invoke(boardInstance, fLoc);
            if (factionAt == null) return true;
            if (isWildernessMethod == null) {
                isWildernessMethod = factionAt.getClass().getMethod("isWilderness");
            }
            if ((boolean) isWildernessMethod.invoke(factionAt)) return true;

            Object fPlayer = getByPlayerMethod.invoke(fPlayersInstance, player);
            if (getFactionMethod == null) {
                getFactionMethod = fPlayer.getClass().getMethod("getFaction");
            }
            Object playerFaction = getFactionMethod.invoke(fPlayer);
            return factionAt.equals(playerFaction);
        } catch (Throwable t) {
            initFailed = true;
            org.bukkit.Bukkit.getLogger().warning("[StoragePeek] FactionsHook failed, failing closed: " + t.getMessage());
            return false;
        }
    }
}
