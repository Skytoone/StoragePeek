package fr.skynex.storagepeek.hook;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

public class FactionsHook implements ProtectionHook {
    @Override
    public boolean canAccess(Player player, Location location) {
        if (player == null || location == null) return true;
        try {
            Class<?> fLocationClass = Class.forName("com.massivecraft.factions.FLocation");
            Object fLoc = fLocationClass.getConstructor(Location.class).newInstance(location);
            Class<?> boardClass = Class.forName("com.massivecraft.factions.Board");
            Object board = boardClass.getMethod("getInstance").invoke(null);
            Object factionAt = boardClass.getMethod("getFactionAt", fLocationClass).invoke(board, fLoc);
            if (factionAt == null) return true;
            boolean isWilderness = (boolean) factionAt.getClass().getMethod("isWilderness").invoke(factionAt);
            if (isWilderness) return true;

            Class<?> fPlayersClass = Class.forName("com.massivecraft.factions.FPlayers");
            Object fPlayers = fPlayersClass.getMethod("getInstance").invoke(null);
            Object fPlayer = fPlayersClass.getMethod("getByPlayer", Player.class).invoke(fPlayers, player);
            Object playerFaction = fPlayer.getClass().getMethod("getFaction").invoke(fPlayer);
            return factionAt.equals(playerFaction);
        } catch (Throwable t) {
            return true;
        }
    }
}
