package com.ecowild;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 모든 EcoWildPlus GUI 의 기반: 기본적으로 모든 클릭/드래그를 차단. */
abstract class Gui implements InventoryHolder {
    protected Inventory inv;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    @Override public Inventory getInventory() { return inv; }
    void click(InventoryClickEvent e, Player p) { e.setCancelled(true); }
    void drag(InventoryDragEvent e) { e.setCancelled(true); }
    void close(Player p) {}
    void quit(Player p) { close(p); }

    /** 버튼 중복 클릭 방지 (250ms). */
    static boolean throttled(Player p) {
        long n = System.nanoTime();
        Long l = LAST.get(p.getUniqueId());
        if (l != null && n - l < 250_000_000L) return true;
        LAST.put(p.getUniqueId(), n);
        return false;
    }
    static void forget(UUID id) { LAST.remove(id); }
}
