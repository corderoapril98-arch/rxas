package me.rxmas;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Random gifts that spawn in the overworld / end (configurable worlds). Right-click to collect candies. */
public class GiftManager implements Listener {

    private final RXmas plugin;
    private final Set<Location> gifts = new HashSet<>();

    public GiftManager(RXmas plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true)) return;
        long period = Math.max(5, plugin.getConfig().getLong("gifts.spawn-interval-seconds", 60)) * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, this::spawnTick, period, period);
    }

    private Material material() {
        Material m = Material.matchMaterial(plugin.getConfig().getString("gifts.material", "RED_SHULKER_BOX"));
        return m == null ? Material.RED_SHULKER_BOX : m;
    }

    private void spawnTick() {
        double chance = plugin.getConfig().getDouble("gifts.spawn-chance", 0.6);
        int max = plugin.getConfig().getInt("gifts.max-per-world", 20);
        List<String> worlds = plugin.getConfig().getStringList("gifts.worlds");

        for (String name : worlds) {
            World w = Bukkit.getWorld(name);
            if (w == null || w.getPlayers().isEmpty()) continue;
            if (countIn(w) >= max) continue;
            if (ThreadLocalRandom.current().nextDouble() > chance) continue;

            List<Player> players = w.getPlayers();
            Player target = players.get(ThreadLocalRandom.current().nextInt(players.size()));
            spawnNear(target.getLocation());
        }
    }

    private int countIn(World w) {
        int c = 0;
        for (Location l : gifts) if (l.getWorld() == w) c++;
        return c;
    }

    /** Try to spawn a gift on the surface somewhere around the given location. */
    public void spawnNear(Location center) {
        World w = center.getWorld();
        if (w == null) return;
        int min = plugin.getConfig().getInt("gifts.radius-min", 15);
        int max = Math.max(min + 1, plugin.getConfig().getInt("gifts.radius-max", 50));
        ThreadLocalRandom r = ThreadLocalRandom.current();

        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2;
            double dist = min + r.nextDouble() * (max - min);
            int x = (int) Math.floor(center.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(center.getZ() + Math.sin(angle) * dist);
            if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;

            Block top = w.getHighestBlockAt(x, z);
            if (top.getType().isAir() || top.isLiquid()) continue; // void / ocean
            Block target = top.getRelative(BlockFace.UP);
            if (!target.getType().isAir() || target.getY() >= w.getMaxHeight() - 1) continue;

            place(target);
            return;
        }
    }

    /** Place a gift on a specific (air) block. */
    public boolean place(Block block) {
        if (!block.getType().isAir()) return false;
        block.setType(material());
        Location loc = block.getLocation();
        gifts.add(loc);

        Location fx = loc.clone().add(0.5, 0.7, 0.5);
        particle(fx, "HAPPY_VILLAGER", "VILLAGER_HAPPY", 15, 0.3, 0);

        long life = plugin.getConfig().getLong("gifts.lifetime-seconds", 300) * 20L;
        Bukkit.getScheduler().runTaskLater(plugin, () -> remove(loc), life);
        return true;
    }

    /** Version-safe particle spawn (names changed in 1.20.5). */
    private void particle(Location loc, String modern, String legacy, int count, double offset, double extra) {
        try {
            Particle p = null;
            for (String n : new String[]{modern, legacy}) {
                try {
                    p = Particle.valueOf(n);
                    break;
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (p != null && loc.getWorld() != null) {
                loc.getWorld().spawnParticle(p, loc, count, offset, offset, offset, extra);
            }
        } catch (Throwable ignored) {
        }
    }

    private void remove(Location loc) {
        if (gifts.remove(loc)) {
            loc.getBlock().setType(Material.AIR);
        }
    }

    public void removeAll() {
        for (Location l : new HashSet<>(gifts)) {
            l.getBlock().setType(Material.AIR);
        }
        gifts.clear();
    }

    private void collect(Player p, Block b) {
        int min = plugin.getConfig().getInt("gifts.reward.min", 5);
        int max = Math.max(min, plugin.getConfig().getInt("gifts.reward.max", 15));
        int amount = ThreadLocalRandom.current().nextInt(min, max + 1);
        int total = plugin.candies().add(p.getUniqueId(), amount);

        plugin.msg(p, "gift-reward", "amount", String.valueOf(amount), "total", String.valueOf(total));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
        particle(b.getLocation().add(0.5, 0.7, 0.5), "TOTEM_OF_UNDYING", "TOTEM", 25, 0.3, 0.2);
        remove(b.getLocation());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Block b = e.getClickedBlock();
        if (b == null || !gifts.contains(b.getLocation())) return;
        e.setCancelled(true);
        collect(e.getPlayer(), b);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (!gifts.contains(b.getLocation())) return;
        e.setCancelled(true);
        collect(e.getPlayer(), b);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(b -> gifts.contains(b.getLocation()));
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent e) {
        e.blockList().removeIf(b -> gifts.contains(b.getLocation()));
    }
}
