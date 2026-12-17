package com.ecowild;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.regex.Pattern;

final class HomeManager {
    record Home(UUID world, double x, double y, double z, float yaw, float pitch) {
        Location toLocation() {
            World w = Bukkit.getWorld(world);
            return w == null ? null : new Location(w, x, y, z, yaw, pitch);
        }
    }

    private static final Pattern NAME = Pattern.compile("^[\\p{L}\\p{N}_]{1,16}$");
    private final EcoWildPlus pl;
    private final YamlStore store;
    private final Map<UUID, LinkedHashMap<String, Home>> homes = new HashMap<>();

    HomeManager(EcoWildPlus pl) {
        this.pl = pl;
        store = new YamlStore(pl, "homes.yml");
        var root = store.cfg.getConfigurationSection("homes");
        if (root != null) for (String u : root.getKeys(false)) {
            try {
                UUID id = UUID.fromString(u);
                var ps = root.getConfigurationSection(u);
                if (ps == null) continue;
                LinkedHashMap<String, Home> m = new LinkedHashMap<>();
                for (String n : ps.getKeys(false)) {
                    var h = ps.getConfigurationSection(n);
                    if (h == null) continue;
                    m.put(n, new Home(UUID.fromString(h.getString("world", "")), h.getDouble("x"), h.getDouble("y"),
                            h.getDouble("z"), (float) h.getDouble("yaw"), (float) h.getDouble("pitch")));
                }
                homes.put(id, m);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    int max() { return Math.max(1, pl.getConfig().getInt("homes.max", 1)); }

    synchronized Map<String, Home> all(UUID id) { return new LinkedHashMap<>(homes.getOrDefault(id, new LinkedHashMap<>())); }

    /** @return 오류 메시지 또는 null */
    synchronized String set(Player p, String name) {
        if (!NAME.matcher(name).matches()) return "홈 이름은 공백 없이 1~16자여야 합니다.";
        var m = homes.computeIfAbsent(p.getUniqueId(), k -> new LinkedHashMap<>());
        if (!m.containsKey(name) && m.size() >= max()) return "홈은 최대 " + max() + "개까지 설정할 수 있습니다. (/홈 삭제 로 정리)";
        Location l = p.getLocation();
        m.put(name, new Home(l.getWorld().getUID(), l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch()));
        persist();
        return null;
    }

    synchronized boolean delete(UUID id, String name) {
        var m = homes.get(id);
        if (m == null || m.remove(name) == null) return false;
        persist();
        return true;
    }

    private void persist() {
        store.cfg.set("homes", null);
        for (var e : homes.entrySet()) for (var h : e.getValue().entrySet()) {
            String b = "homes." + e.getKey() + "." + h.getKey() + ".";
            Home v = h.getValue();
            store.cfg.set(b + "world", v.world().toString());
            store.cfg.set(b + "x", v.x()); store.cfg.set(b + "y", v.y()); store.cfg.set(b + "z", v.z());
            store.cfg.set(b + "yaw", v.yaw()); store.cfg.set(b + "pitch", v.pitch());
        }
        store.save();
    }
}
