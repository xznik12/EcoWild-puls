package com.ecowild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;

final class NickGui extends PagedGui {
    private List<UUID> list = List.of();

    NickGui(EcoWildPlus pl) { super(pl); }

    @Override String perm() { return NicknameManager.PERM; }
    @Override Component title() { return Component.text("닉네임 별칭 목록", NamedTextColor.DARK_AQUA); }
    @Override void reload() { list = pl.nicknames.all(); }
    @Override int total() { return list.size(); }

    @Override ItemStack item(int i) {
        UUID id = list.get(i);
        ItemStack it = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) it.getItemMeta();
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(id));
        meta.displayName(Msg.t(pl.nicknames.aliasOf(id), NamedTextColor.AQUA));
        meta.lore(List.of(Msg.t("실제 닉네임: " + pl.nicknames.realName(id), NamedTextColor.GRAY),
                Msg.t("Shift+우클릭: 별칭 삭제", NamedTextColor.RED)));
        it.setItemMeta(meta);
        return it;
    }

    @Override void entry(InventoryClickEvent e, Player p, int i) {
        if (!(e.isShiftClick() && e.isRightClick())) return;
        String err = pl.nicknames.remove(p, list.get(i));
        if (err != null) Msg.err(p, err); else { Msg.ok(p, "별칭을 삭제했습니다."); render(); }
    }
}
