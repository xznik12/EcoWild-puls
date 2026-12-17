package com.ecowild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

abstract class PagedGui extends Gui {
    protected final EcoWildPlus pl;
    protected int page;

    PagedGui(EcoWildPlus pl) { this.pl = pl; }

    abstract int total();
    abstract ItemStack item(int i);
    abstract void entry(InventoryClickEvent e, Player p, int i);
    abstract Component title();
    String perm() { return null; }
    void reload() {}
    void extra() {}
    void extraClick(InventoryClickEvent e, Player p, int raw) {}

    void open(Player p) {
        if (perm() != null && !(p.hasPermission(perm()) || p.hasPermission("ecowild.admin"))) { Msg.err(p, "권한이 없습니다."); return; }
        if (inv == null) inv = Bukkit.createInventory(this, 54, title());
        render();
        p.openInventory(inv);
    }

    int maxPage() { return Math.max(0, (total() - 1) / 45); }

    void render() {
        reload();
        inv.clear();
        int max = maxPage();
        if (page > max) page = max;
        for (int s = 0; s < 45; s++) {
            int i = page * 45 + s;
            if (i < total()) inv.setItem(s, item(i));
        }
        ItemStack f = Items.of(Material.GRAY_STAINED_GLASS_PANE, " ", NamedTextColor.GRAY);
        for (int s = 45; s < 54; s++) inv.setItem(s, f);
        if (page > 0) inv.setItem(45, Items.of(Material.ARROW, "이전 페이지", NamedTextColor.YELLOW));
        if (page < max) inv.setItem(53, Items.of(Material.ARROW, "다음 페이지", NamedTextColor.YELLOW));
        inv.setItem(49, Items.of(Material.PAPER, (page + 1) + " / " + (max + 1), NamedTextColor.WHITE));
        extra();
    }

    @Override
    void click(InventoryClickEvent e, Player p) {
        e.setCancelled(true);
        if (perm() != null && !(p.hasPermission(perm()) || p.hasPermission("ecowild.admin"))) { Bukkit.getScheduler().runTask(pl, p::closeInventory); return; }
        int raw = e.getRawSlot();
        if (raw < 0 || raw >= 54) return;
        if (throttled(p)) return;
        if (raw < 45) {
            int i = page * 45 + raw;
            if (i < total()) entry(e, p, i);
        } else if (raw == 45 && page > 0) { page--; render(); }
        else if (raw == 53 && page < maxPage()) { page++; render(); }
        else extraClick(e, p, raw);
    }
}
