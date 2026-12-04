package fr.skynex.storagepeek.hook;

import fr.skynex.storagepeek.api.StoragePeekProvider;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

public class ShopEconomyHook {

    private boolean shopGuiPlus = false;
    private boolean economyShopGui = false;
    private boolean quickShop = false;

    public ShopEconomyHook() {
        shopGuiPlus = Bukkit.getPluginManager().isPluginEnabled("ShopGUIPlus");
        economyShopGui = Bukkit.getPluginManager().isPluginEnabled("EconomyShopGUI")
                || Bukkit.getPluginManager().isPluginEnabled("EconomyShopGUI-Premium");
        quickShop = Bukkit.getPluginManager().isPluginEnabled("QuickShop-Hikari")
                || Bukkit.getPluginManager().isPluginEnabled("QuickShop");

        if (isActive() && StoragePeekProvider.get() != null) {
            StoragePeekProvider.get().registerItemValuer(this::getUnitPrice);
        }
    }

    public boolean isActive() {
        return shopGuiPlus || economyShopGui || quickShop;
    }

    public double getUnitPrice(ItemStack item) {
        if (item == null || item.getType().isAir()) return 0.0;
        if (shopGuiPlus) {
            try {
                Class<?> api = Class.forName("net.brcdev.shopgui.ShopGuiPlusApi");
                Method m = api.getMethod("getItemStackPriceSell", ItemStack.class);
                double p = ((Number) m.invoke(null, item)).doubleValue();
                if (p > 0) return p / Math.max(1, item.getAmount());
            } catch (Throwable ignored) {}
        }
        if (economyShopGui) {
            try {
                Class<?> api = Class.forName("me.gypopo.economyshopgui.api.EconomyShopGUIHook");
                Method m = api.getMethod("getItemSellPrice", ItemStack.class);
                Object res = m.invoke(null, item);
                if (res instanceof Number n && n.doubleValue() > 0) {
                    return n.doubleValue() / Math.max(1, item.getAmount());
                }
            } catch (Throwable ignored) {}
        }
        if (quickShop) {
            try {
                Class<?> apiClass = Class.forName("com.ghostchu.quickshop.api.QuickShopAPI");
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Object shopManager = api.getClass().getMethod("getShopManager").invoke(api);
                @SuppressWarnings("unchecked")
                java.util.Collection<?> shops = (java.util.Collection<?>) shopManager.getClass().getMethod("getAllShops").invoke(shopManager);
                for (Object shop : shops) {
                    ItemStack shopItem = (ItemStack) shop.getClass().getMethod("getItem").invoke(shop);
                    if (shopItem != null && shopItem.getType() == item.getType()) {
                        double price = ((Number) shop.getClass().getMethod("getPrice").invoke(shop)).doubleValue();
                        if (price > 0) return price;
                    }
                }
            } catch (Throwable ignored) {}
        }
        return 0.0;
    }
}
