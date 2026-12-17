package com.ecowild;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

final class Items {
    static ItemStack of(Material m, String name, NamedTextColor c, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Msg.t(name, c));
        if (lore.length > 0) meta.lore(Arrays.stream(lore).map(l -> Msg.t(l, NamedTextColor.GRAY)).toList());
        it.setItemMeta(meta);
        return it;
    }
}
