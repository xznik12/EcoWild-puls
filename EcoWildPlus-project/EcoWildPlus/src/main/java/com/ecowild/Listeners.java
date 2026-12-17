package com.ecowild;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;
import java.util.Locale;

final class Listeners implements Listener {
    private final EcoWildPlus pl;
    Listeners(EcoWildPlus pl) { this.pl = pl; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof Gui g && e.getWhoClicked() instanceof Player p) g.click(e, p);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Gui g) g.drag(e);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Gui g && e.getPlayer() instanceof Player p) g.close(p);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getFinalDamage() > 0) pl.tpa.onDamage(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.tpa.onQuit(e.getPlayer());
        Gui.forget(e.getPlayer().getUniqueId());
    }

    /**
     * 별칭 검색: 설정된 플러그인(기본 EcoWild, EcoWildPlus)의 명령어에서만
     * 인자의 별칭을 실제 닉네임으로 바꿔 준다. 바닐라/타 플러그인 명령어는 건드리지 않는다.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        String msg = e.getMessage();
        if (msg.length() < 2) return;
        String[] parts = msg.substring(1).split(" ", -1);
        if (parts.length < 2) return;
        Command cmd = Bukkit.getCommandMap().getCommand(parts[0].toLowerCase(Locale.ROOT));
        if (!(cmd instanceof PluginCommand pc)) return;
        List<String> targets = pl.getConfig().getStringList("alias-plugins");
        if (targets.stream().noneMatch(n -> n.equalsIgnoreCase(pc.getPlugin().getName()))) return;
        boolean changed = false;
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            String real = pl.nicknames.realNameForAlias(parts[i]);
            if (real != null) { parts[i] = real; changed = true; }
        }
        if (changed) e.setMessage("/" + String.join(" ", parts));
    }
}
