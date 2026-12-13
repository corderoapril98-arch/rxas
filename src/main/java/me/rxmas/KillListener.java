package me.rxmas;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class KillListener implements Listener {

    private final RXmas plugin;
    private final Map<String, Long> cooldowns = new HashMap<>();

    public KillListener(RXmas plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null || killer == e.getEntity()) return;

        if (e.getEntity() instanceof Player victim) {
            // anti farm cooldown
            String key = killer.getUniqueId() + ":" + victim.getUniqueId();
            long now = System.currentTimeMillis();
            long cd = plugin.getConfig().getLong("rewards.same-victim-cooldown-seconds", 60) * 1000L;
            Long last = cooldowns.get(key);
            if (last != null && now - last < cd) return;
            cooldowns.put(key, now);

            int amount = roll("rewards.player-kill");
            reward(killer, amount, victim.getName());
        } else if (plugin.getConfig().getBoolean("rewards.mob-kill.enabled", false)) {
            int amount = roll("rewards.mob-kill");
            reward(killer, amount, e.getEntity().getName());
        }
    }

    private void reward(Player killer, int amount, String victimName) {
        UUID id = killer.getUniqueId();
        int total = plugin.candies().add(id, amount);
        plugin.msg(killer, "kill-reward", "amount", String.valueOf(amount), "victim", victimName, "total", String.valueOf(total));
        killer.playSound(killer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
    }

    private int roll(String path) {
        int min = plugin.getConfig().getInt(path + ".min", 1);
        int max = plugin.getConfig().getInt(path + ".max", min);
        if (max < min) max = min;
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}
