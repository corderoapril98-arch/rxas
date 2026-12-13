package me.rxmas;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ShopManager {

    public static final int SLOTS = 3;
    /** Hopper GUI has 5 slots: 0 filler | 1 2 3 = shop slots | 4 filler */
    public static final int GUI_OFFSET = 1;

    public static class ShopItem {
        public final ItemStack item;
        public final int price;

        public ShopItem(ItemStack item, int price) {
            this.item = item;
            this.price = price;
        }
    }

    public static class ShopHolder implements InventoryHolder {
        private Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final RXmas plugin;
    private final File file;
    private final ShopItem[] items = new ShopItem[SLOTS];

    public ShopManager(RXmas plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "shop.yml");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack it = y.getItemStack("slots." + i + ".item");
            int price = y.getInt("slots." + i + ".price", 1);
            if (it != null) items[i] = new ShopItem(it, price);
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (int i = 0; i < SLOTS; i++) {
            if (items[i] != null) {
                y.set("slots." + i + ".item", items[i].item);
                y.set("slots." + i + ".price", items[i].price);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save shop.yml: " + ex.getMessage());
        }
    }

    public ShopItem get(int slot) {
        return (slot < 0 || slot >= SLOTS) ? null : items[slot];
    }

    /** Auto slot: puts the item in the first free slot. @return slot index (0-2) or -1 if full */
    public int addItem(ItemStack item, int price) {
        for (int i = 0; i < SLOTS; i++) {
            if (items[i] == null) {
                items[i] = new ShopItem(item.clone(), price);
                save();
                return i;
            }
        }
        return -1;
    }

    public boolean remove(int slot) {
        if (slot < 0 || slot >= SLOTS || items[slot] == null) return false;
        items[slot] = null;
        save();
        return true;
    }

    public Inventory build(Player player) {
        ShopHolder holder = new ShopHolder();
        String title = RXmas.color(plugin.getConfig().getString("shop.title", "&c&lXmas Shop"));
        Inventory inv = Bukkit.createInventory(holder, InventoryType.HOPPER, title);
        holder.inv = inv;

        ItemStack redFill = filler(Material.RED_STAINED_GLASS_PANE);
        ItemStack greenFill = filler(Material.LIME_STAINED_GLASS_PANE);
        inv.setItem(0, redFill);
        inv.setItem(4, greenFill);

        int balance = plugin.candies().get(player.getUniqueId());
        for (int i = 0; i < SLOTS; i++) {
            ShopItem si = items[i];
            if (si == null) {
                ItemStack empty = new ItemStack(Material.BARRIER);
                ItemMeta m = empty.getItemMeta();
                m.setDisplayName(RXmas.color("&7Empty slot"));
                empty.setItemMeta(m);
                inv.setItem(GUI_OFFSET + i, empty);
                continue;
            }
            ItemStack display = si.item.clone();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                lore.add("");
                lore.add(RXmas.color("&7Price: &d" + si.price + " " + plugin.candyName()));
                lore.add(RXmas.color("&7You have: &d" + balance));
                lore.add(RXmas.color("&eClick to buy"));
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inv.setItem(GUI_OFFSET + i, display);
        }
        return inv;
    }

    private ItemStack filler(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.setDisplayName(" ");
        it.setItemMeta(m);
        return it;
    }
}
