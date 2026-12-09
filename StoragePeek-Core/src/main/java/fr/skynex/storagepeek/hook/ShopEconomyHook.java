package fr.skynex.storagepeek.hook;

import fr.skynex.storagepeek.api.StoragePeekProvider;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

public class ShopEconomyHook {

    private boolean shopGuiPlus = false;
    private boolean economyShopGui = false;
    private boolean quickShop = false;

    private Method shopGuiSellMethod;
    private Method esgSellMethod;
    private Method qsGetInstanceMethod;
    private Method qsGetShopManagerMethod;
    private Method qsGetAllShopsMethod;
    private Method qsGetItemMethod;
    private Method qsGetPriceMethod;
    private final java.util.Map<org.bukkit.Material, Double> quickShopPriceCache = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile long quickShopCacheExpiry = 0L;

    public ShopEconomyHook() {
        shopGuiPlus = Bukkit.getPluginManager().isPluginEnabled("ShopGUIPlus");
        economyShopGui = Bukkit.getPluginManager().isPluginEnabled("EconomyShopGUI")
                || Bukkit.getPluginManager().isPluginEnabled("EconomyShopGUI-Premium");
        quickShop = Bukkit.getPluginManager().isPluginEnabled("QuickShop-Hikari")
                || Bukkit.getPluginManager().isPluginEnabled("QuickShop");

        if (shopGuiPlus) {
            try {
                Class<?> api = Class.forName("net.brcdev.shopgui.ShopGuiPlusApi");
                shopGuiSellMethod = api.getMethod("getItemStackPriceSell", ItemStack.class);
            } catch (Throwable ignored) {
                shopGuiPlus = false;
            }
        }
        if (economyShopGui) {
            try {
                Class<?> api = Class.forName("me.gypopo.economyshopgui.api.EconomyShopGUIHook");
                esgSellMethod = api.getMethod("getItemSellPrice", ItemStack.class);
            } catch (Throwable ignored) {
                economyShopGui = false;
            }
        }
        if (quickShop) {
            try {
                Class<?> apiClass = Class.forName("com.ghostchu.quickshop.api.QuickShopAPI");
                qsGetInstanceMethod = apiClass.getMethod("getInstance");
                Object api = qsGetInstanceMethod.invoke(null);
                qsGetShopManagerMethod = api.getClass().getMethod("getShopManager");
                Object shopManager = qsGetShopManagerMethod.invoke(api);
                qsGetAllShopsMethod = shopManager.getClass().getMethod("getAllShops");
            } catch (Throwable ignored) {
                quickShop = false;
            }
        }

        if (isActive() && StoragePeekProvider.get() != null) {
            StoragePeekProvider.get().registerItemValuer(this::getUnitPrice);
        }
    }

    public boolean isActive() {
        return shopGuiPlus || economyShopGui || quickShop;
    }

    public double getUnitPrice(ItemStack item) {
        if (item == null || item.getType().isAir()) return 0.0;
        if (shopGuiPlus && shopGuiSellMethod != null) {
            try {
                double p = ((Number) shopGuiSellMethod.invoke(null, item)).doubleValue();
                if (p > 0) return p / Math.max(1, item.getAmount());
            } catch (Throwable ignored) {}
        }
        if (economyShopGui && esgSellMethod != null) {
            try {
                Object res = esgSellMethod.invoke(null, item);
                if (res instanceof Number n && n.doubleValue() > 0) {
                    return n.doubleValue() / Math.max(1, item.getAmount());
                }
            } catch (Throwable ignored) {}
        }
        if (quickShop && qsGetInstanceMethod != null && qsGetAllShopsMethod != null) {
            long now = System.currentTimeMillis();
            if (now > quickShopCacheExpiry) {
                refreshQuickShopCache(now);
            }
            return quickShopPriceCache.getOrDefault(item.getType(), 0.0);
        }
        return 0.0;
    }

    private synchronized void refreshQuickShopCache(long now) {
        if (now <= quickShopCacheExpiry) return;
        try {
            Object api = qsGetInstanceMethod.invoke(null);
            Object shopManager = qsGetShopManagerMethod.invoke(api);
            java.util.Collection<?> shops = (java.util.Collection<?>) qsGetAllShopsMethod.invoke(shopManager);
            quickShopPriceCache.clear();
            for (Object shop : shops) {
                if (qsGetItemMethod == null) {
                    qsGetItemMethod = shop.getClass().getMethod("getItem");
                    qsGetPriceMethod = shop.getClass().getMethod("getPrice");
                }
                ItemStack shopItem = (ItemStack) qsGetItemMethod.invoke(shop);
                if (shopItem != null && !shopItem.getType().isAir()) {
                    double price = ((Number) qsGetPriceMethod.invoke(shop)).doubleValue();
                    if (price > 0) {
                        quickShopPriceCache.putIfAbsent(shopItem.getType(), price);
                    }
                }
            }
            quickShopCacheExpiry = now + 10_000L;
        } catch (Throwable ignored) {
            quickShopCacheExpiry = now + 10_000L;
        }
    }
}
