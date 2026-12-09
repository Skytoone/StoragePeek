package fr.skynex.storagepeek.hook;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class RpgItemHook {

    private static final NamespacedKey MMOITEMS_TIER_KEY = new NamespacedKey("mmoitems", "mmoitems_tier");

    private final boolean mmoItems;
    private final boolean mythicMobs;
    private final boolean executableItems;

    public RpgItemHook() {
        this.mmoItems = Bukkit.getPluginManager().isPluginEnabled("MMOItems");
        this.mythicMobs = Bukkit.getPluginManager().isPluginEnabled("MythicMobs");
        this.executableItems = Bukkit.getPluginManager().isPluginEnabled("ExecutableItems");
    }

    public boolean isActive() {
        return mmoItems || mythicMobs || executableItems;
    }

    public Color getRpgGlowColor(ItemStack item) {
        if (!isActive() || item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        if (mmoItems) {
            String tier = pdc.get(MMOITEMS_TIER_KEY, PersistentDataType.STRING);
            if (tier != null) {
                return switch (tier.toUpperCase()) {
                    case "MYTHICAL", "MYTHIC" -> Color.fromRGB(255, 85, 255);
                    case "LEGENDARY" -> Color.fromRGB(255, 170, 0);
                    case "EPIC" -> Color.fromRGB(170, 0, 255);
                    case "RARE" -> Color.fromRGB(85, 170, 255);
                    case "UNCOMMON" -> Color.fromRGB(85, 255, 85);
                    default -> Color.fromRGB(200, 200, 200);
                };
            }
        }
        if (mythicMobs) {
            for (NamespacedKey key : pdc.getKeys()) {
                if (key.getNamespace().equals("mythicmobs") || key.getKey().equalsIgnoreCase("mythic_type")) {
                    return Color.fromRGB(255, 100, 50);
                }
            }
        }
        if (executableItems) {
            for (NamespacedKey key : pdc.getKeys()) {
                if (key.getNamespace().equals("executableitems") || key.getKey().equalsIgnoreCase("ei-id")) {
                    return Color.fromRGB(0, 220, 255);
                }
            }
        }
        return null;
    }

    public String formatRpgHoverLabel(ItemStack item, String currentLabel) {
        if (!isActive() || item == null || !item.hasItemMeta()) return currentLabel;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        if (mmoItems) {
            String tier = pdc.get(MMOITEMS_TIER_KEY, PersistentDataType.STRING);
            if (tier != null) {
                return currentLabel + " §7[§d" + tier + "§7]";
            }
        }
        if (mythicMobs) {
            for (NamespacedKey key : pdc.getKeys()) {
                if (key.getNamespace().equals("mythicmobs") || key.getKey().equalsIgnoreCase("mythic_type")) {
                    return currentLabel + " §6[Mythic]";
                }
            }
        }
        if (executableItems) {
            for (NamespacedKey key : pdc.getKeys()) {
                if (key.getNamespace().equals("executableitems") || key.getKey().equalsIgnoreCase("ei-id")) {
                    return currentLabel + " §b[EI]";
                }
            }
        }
        return currentLabel;
    }
}
