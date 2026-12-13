package me.rxmas;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class ShopListener implements Listener {

    private final RXmas plugin;

    public ShopListener(RXmas plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof ShopManager.ShopHolder)) return;
        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;

        int shopSlot = e.getSlot() - ShopManager.GUI_OFFSET;
        ShopManager.ShopItem si = plugin.shop().get(shopSlot);
        if (si == null) return;

        int balance = plugin.candies().get(player.getUniqueId());
        if (balance < si.price) {
            plugin.msg(player, "shop-not-enough", "price", String.valueOf(si.price), "total", String.valueOf(balance));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }

        plugin.candies().take(player.getUniqueId(), si.price);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(si.item.clone());
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }

        int left = plugin.candies().get(player.getUniqueId());
        plugin.msg(player, "shop-bought", "price", String.valueOf(si.price), "total", String.valueOf(left));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);

        // refresh GUI (updates "You have" in lore)
        e.getView().getTopInventory().setContents(plugin.shop().build(player).getContents());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof ShopManager.ShopHolder) {
            e.setCancelled(true);
        }
    }
}
