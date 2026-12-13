package me.rxmas;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Placeholders:
 *  %rxmas_candies%            -> 1250
 *  %rxmas_candies_formatted%  -> 1,250
 */
public class XmasExpansion extends PlaceholderExpansion {

    private final RXmas plugin;

    public XmasExpansion(RXmas plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "rxmas";
    }

    @Override
    public String getAuthor() {
        return "rXmas";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) return "0";
        int amount = plugin.candies().get(player.getUniqueId());
        switch (params.toLowerCase(Locale.ROOT)) {
            case "candies":
            case "candy":
                return String.valueOf(amount);
            case "candies_formatted":
            case "candy_formatted":
                return NumberFormat.getInstance(Locale.US).format(amount);
            default:
                return null;
        }
    }
}
