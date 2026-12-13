package me.rxmas;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class XmasCommand implements CommandExecutor, TabCompleter {

    private final RXmas plugin;

    public XmasCommand(RXmas plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "shop":
                return shop(sender, args);
            case "candies":
            case "balance":
                return balance(sender, args);
            case "give":
            case "take":
            case "set":
                return admin(sender, args);
            case "spawngift":
                return spawnGift(sender);
            case "reload":
                if (!sender.hasPermission("rxmas.admin")) {
                    plugin.msg(sender, "no-permission");
                    return true;
                }
                plugin.reloadConfig();
                plugin.msg(sender, "reloaded");
                return true;
            default:
                help(sender);
                return true;
        }
    }

    private void help(CommandSender s) {
        s.sendMessage(RXmas.color("&c&lrXmas &7commands:"));
        s.sendMessage(RXmas.color("&a/xmas shop &7- open the shop"));
        s.sendMessage(RXmas.color("&a/xmas candies [player] &7- see candies"));
        if (s.hasPermission("rxmas.admin")) {
            s.sendMessage(RXmas.color("&e/xmas shop addhanditem <price> &7- add held item (auto slot)"));
            s.sendMessage(RXmas.color("&e/xmas shop removeslot <1-3>"));
            s.sendMessage(RXmas.color("&e/xmas give|take|set <player> <amount>"));
            s.sendMessage(RXmas.color("&e/xmas spawngift &7- place a gift at your feet"));
            s.sendMessage(RXmas.color("&e/xmas reload"));
        }
    }

    private boolean shop(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "players-only");
            return true;
        }

        // /xmas shop
        if (args.length == 1) {
            if (!p.hasPermission("rxmas.shop")) {
                plugin.msg(p, "no-permission");
                return true;
            }
            p.openInventory(plugin.shop().build(p));
            return true;
        }

        if (!p.hasPermission("rxmas.admin")) {
            plugin.msg(p, "no-permission");
            return true;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "addhanditem": {
                if (args.length < 3) {
                    p.sendMessage(RXmas.color("&cUsage: /xmas shop addhanditem <price>"));
                    return true;
                }
                int price = parse(args[2]);
                if (price <= 0) {
                    plugin.msg(p, "invalid-number");
                    return true;
                }
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.msg(p, "shop-empty-hand");
                    return true;
                }
                int slot = plugin.shop().addItem(hand, price); // auto slot
                if (slot == -1) {
                    plugin.msg(p, "shop-full");
                } else {
                    plugin.msg(p, "shop-added", "slot", String.valueOf(slot + 1), "price", String.valueOf(price));
                }
                return true;
            }
            case "removeslot": {
                if (args.length < 3) {
                    p.sendMessage(RXmas.color("&cUsage: /xmas shop removeslot <1-3>"));
                    return true;
                }
                int slot = parse(args[2]);
                if (slot < 1 || slot > ShopManager.SLOTS) {
                    plugin.msg(p, "invalid-number");
                    return true;
                }
                if (plugin.shop().remove(slot - 1)) {
                    plugin.msg(p, "shop-removed", "slot", String.valueOf(slot));
                } else {
                    plugin.msg(p, "shop-slot-empty");
                }
                return true;
            }
            default:
                help(p);
                return true;
        }
    }

    private boolean balance(CommandSender sender, String[] args) {
        if (args.length >= 2) {
            Player t = Bukkit.getPlayerExact(args[1]);
            if (t == null) {
                plugin.msg(sender, "unknown-player");
                return true;
            }
            plugin.msg(sender, "balance-other", "player", t.getName(),
                    "total", String.valueOf(plugin.candies().get(t.getUniqueId())));
            return true;
        }
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "players-only");
            return true;
        }
        plugin.msg(p, "balance", "total", String.valueOf(plugin.candies().get(p.getUniqueId())));
        return true;
    }

    private boolean admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rxmas.admin")) {
            plugin.msg(sender, "no-permission");
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(RXmas.color("&cUsage: /xmas " + args[0] + " <player> <amount>"));
            return true;
        }
        Player t = Bukkit.getPlayerExact(args[1]);
        if (t == null) {
            plugin.msg(sender, "unknown-player");
            return true;
        }
        int amount = parse(args[2]);
        if (amount < 0) {
            plugin.msg(sender, "invalid-number");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give":
                plugin.candies().add(t.getUniqueId(), amount);
                break;
            case "take":
                plugin.candies().add(t.getUniqueId(), -amount);
                break;
            default:
                plugin.candies().set(t.getUniqueId(), amount);
        }
        plugin.msg(sender, "admin-changed", "player", t.getName(),
                "total", String.valueOf(plugin.candies().get(t.getUniqueId())));
        return true;
    }

    private boolean spawnGift(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "players-only");
            return true;
        }
        if (!p.hasPermission("rxmas.admin")) {
            plugin.msg(p, "no-permission");
            return true;
        }
        Block b = p.getLocation().getBlock();
        if (plugin.gifts().place(b)) {
            plugin.msg(p, "gift-spawned");
        }
        return true;
    }

    private int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        boolean admin = sender.hasPermission("rxmas.admin");

        if (args.length == 1) {
            out.addAll(Arrays.asList("shop", "candies"));
            if (admin) out.addAll(Arrays.asList("give", "take", "set", "spawngift", "reload"));
        } else if (args.length == 2) {
            String a = args[0].toLowerCase(Locale.ROOT);
            if (a.equals("shop") && admin) {
                out.addAll(Arrays.asList("addhanditem", "removeslot"));
            } else if (a.equals("candies") || (admin && (a.equals("give") || a.equals("take") || a.equals("set")))) {
                for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("shop") && args[1].equalsIgnoreCase("removeslot")) {
            out.addAll(Arrays.asList("1", "2", "3"));
        }

        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
