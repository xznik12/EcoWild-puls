package com.ecowild;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class EcoWildPlus extends JavaPlugin {
    HomeManager homes;
    NicknameManager nicknames;
    SafeLocator safe;
    TpaManager tpa;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        homes = new HomeManager(this);
        nicknames = new NicknameManager(this);
        safe = new SafeLocator();
        tpa = new TpaManager(this);
        getServer().getPluginManager().registerEvents(new Listeners(this), this);
        Commands cmd = new Commands(this);
        for (String n : new String[]{"홈", "top", "tpa", "tpaccept", "tpdeny", "tpacancel", "닉네임설정", "닉네임삭제", "닉네임목록"}) {
            PluginCommand pc = getCommand(n);
            if (pc != null) { pc.setExecutor(cmd); pc.setTabCompleter(cmd); }
        }
    }

    @Override
    public void onDisable() {
        if (tpa != null) tpa.shutdown();
    }
}
