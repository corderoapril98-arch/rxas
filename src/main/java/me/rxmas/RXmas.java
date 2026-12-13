package me.rxmas;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class RXmas extends JavaPlugin {

    private CandyManager candies;
    private ShopManager shop;
    private GiftManager gifts;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        candies = new CandyManager(this);
        shop = new ShopManager(this);
        gifts = new GiftManager(this);

        Bukkit.getPluginManager().registerEvents(new KillListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ShopListener(this), this);
        Bukkit.getPluginManager().registerEvents(gifts, this);
        gifts.start();

        PluginCommand cmd = getCommand("xmas");
        if (cmd != null) {
            XmasCommand executor = new XmasCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new XmasExpansion(this).register();
            getLogger().info("PlaceholderAPI found - registered %rxmas_candies%");
        }

        // autosave every 5 minutes
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> candies.save(), 20L * 300, 20L * 300);
    }

    @Override
    public void onDisable() {
        if (gifts != null) gifts.removeAll();
        if (candies != null) candies.save();
        if (shop != null) shop.save();
    }

    public CandyManager candies() { return candies; }
    public ShopManager shop() { return shop; }
    public GiftManager gifts() { return gifts; }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }

    public String candyName() {
        return color(getConfig().getString("candy-name", "&dCandy"));
    }

    /** Send a message from config. Pairs: key, value, key, value ... for {key} replacements. */
    public void msg(CommandSender to, String key, String... pairs) {
        String text = getConfig().getString("messages." + key, key);
        text = text.replace("{candy}", getConfig().getString("candy-name", "Candy"));
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        to.sendMessage(color(getConfig().getString("prefix", "") + text));
    }
}
