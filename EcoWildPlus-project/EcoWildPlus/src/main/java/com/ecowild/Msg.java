package com.ecowild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;

final class Msg {
    static final Component PREFIX = Component.text("[EcoWild] ", NamedTextColor.GREEN);
    static void ok(CommandSender s, String m) { s.sendMessage(PREFIX.append(Component.text(m, NamedTextColor.GRAY))); }
    static void err(CommandSender s, String m) { s.sendMessage(PREFIX.append(Component.text(m, NamedTextColor.RED))); }
    static Component t(String s, NamedTextColor c) { return Component.text(s, c).decoration(TextDecoration.ITALIC, false); }
}
