package me.rxmas;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CandyManager {

    private final RXmas plugin;
    private final File file;
    private final Map<UUID, Integer> data = new HashMap<>();

    public CandyManager(RXmas plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (String key : y.getKeys(false)) {
            try {
                data.put(UUID.fromString(key), y.getInt(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, Integer> e : data.entrySet()) {
            y.set(e.getKey().toString(), e.getValue());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save data.yml: " + ex.getMessage());
        }
    }

    public synchronized int get(UUID id) {
        return data.getOrDefault(id, 0);
    }

    public synchronized void set(UUID id, int amount) {
        data.put(id, Math.max(0, amount));
    }

    public synchronized int add(UUID id, int amount) {
        int now = Math.max(0, get(id) + amount);
        data.put(id, now);
        return now;
    }

    /** @return true if the player had enough and it was taken */
    public synchronized boolean take(UUID id, int amount) {
        int cur = get(id);
        if (cur < amount) return false;
        data.put(id, cur - amount);
        return true;
    }
}
