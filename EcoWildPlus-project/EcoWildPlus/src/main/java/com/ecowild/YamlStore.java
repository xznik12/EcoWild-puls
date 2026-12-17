package com.ecowild;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;

/** 임시 파일에 쓴 뒤 교체하는 안전한 저장. */
final class YamlStore {
    final File file;
    final YamlConfiguration cfg;
    private final EcoWildPlus pl;

    YamlStore(EcoWildPlus pl, String name) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), name);
        this.cfg = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    synchronized void save() {
        try {
            file.getParentFile().mkdirs();
            File tmp = new File(file.getPath() + ".tmp");
            Files.writeString(tmp.toPath(), cfg.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            pl.getLogger().log(Level.SEVERE, "저장 실패: " + file.getName(), e);
        }
    }
}
