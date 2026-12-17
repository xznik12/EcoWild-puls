package com.ecowild;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.regex.Pattern;

/** UUID 기준 별칭. 별칭 → UUID 검색 시스템. */
final class NicknameManager {
    static final String PERM = "ecowild.nickname.admin";
    static boolean admin(CommandSender s) { return s.hasPermission(PERM) || s.hasPermission("ecowild.admin"); }
    private static final Pattern VALID = Pattern.compile("^[\\p{L}\\p{N}_]{1,16}$");
    private final YamlStore store;
    private final Map<UUID, String> aliases = new LinkedHashMap<>();
    private final Map<String, UUID> byAlias = new HashMap<>();

    NicknameManager(EcoWildPlus pl) {
        store = new YamlStore(pl, "nicknames.yml");
        var sec = store.cfg.getConfigurationSection("aliases");
        if (sec != null) for (String k : sec.getKeys(false)) {
            try {
                UUID id = UUID.fromString(k);
                String a = sec.getString(k);
                if (a != null) { aliases.put(id, a); byAlias.put(a.toLowerCase(Locale.ROOT), id); }
            } catch (IllegalArgumentException ignored) {}
        }
    }

    String realName(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) return p.getName();
        String n = Bukkit.getOfflinePlayer(id).getName();
        return n != null ? n : id.toString().substring(0, 8);
    }

    /** 표시용 이름: 별칭 없으면 실제 닉네임. */
    String display(UUID id) {
        String a = aliases.get(id);
        return a != null ? a : realName(id);
    }

    String aliasOf(UUID id) { return aliases.get(id); }

    /** EcoWildPlus 명령어용 검색: 별칭 → 접속중 닉네임 → 캐시된 닉네임. */
    UUID resolve(String input) {
        if (input == null || input.isEmpty()) return null;
        UUID id = byAlias.get(input.toLowerCase(Locale.ROOT));
        if (id != null) return id;
        return resolveReal(input);
    }

    UUID resolveReal(String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p != null) return p.getUniqueId();
        OfflinePlayer op = Bukkit.getOfflinePlayerIfCached(name);
        return op != null ? op.getUniqueId() : null;
    }

    List<String> completions() {
        List<String> l = new ArrayList<>(aliases.values());
        for (Player p : Bukkit.getOnlinePlayers()) l.add(p.getName());
        return l;
    }

    List<UUID> all() {
        List<UUID> l = new ArrayList<>(aliases.keySet());
        l.sort(Comparator.comparing(id -> display(id).toLowerCase(Locale.ROOT)));
        return l;
    }

    /** @return 오류 메시지, 성공 시 null */
    synchronized String set(CommandSender actor, UUID target, String alias) {
        if (!admin(actor)) return "권한이 없습니다.";
        if (!VALID.matcher(alias).matches()) return "별칭은 공백 없이 1~16자(글자/숫자/_)여야 합니다.";
        UUID owner = byAlias.get(alias.toLowerCase(Locale.ROOT));
        if (owner != null && !owner.equals(target)) return "이미 사용 중인 별칭입니다.";
        Player online = Bukkit.getPlayerExact(alias);
        if (online != null && !online.getUniqueId().equals(target)) return "다른 플레이어의 실제 닉네임과 같은 별칭은 사용할 수 없습니다.";
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(alias);
        if (cached != null && !cached.getUniqueId().equals(target)) return "다른 플레이어의 실제 닉네임과 같은 별칭은 사용할 수 없습니다.";
        String old = aliases.put(target, alias);
        if (old != null) byAlias.remove(old.toLowerCase(Locale.ROOT));
        byAlias.put(alias.toLowerCase(Locale.ROOT), target);
        persist();
        return null;
    }

    synchronized String remove(CommandSender actor, UUID target) {
        if (!admin(actor)) return "권한이 없습니다.";
        String old = aliases.remove(target);
        if (old == null) return "설정된 별칭이 없습니다.";
        byAlias.remove(old.toLowerCase(Locale.ROOT));
        persist();
        return null;
    }

    private void persist() {
        store.cfg.set("aliases", null);
        for (var e : aliases.entrySet()) store.cfg.set("aliases." + e.getKey(), e.getValue());
        store.save();
    }

    /** 별칭이면 실제 닉네임으로, 아니면 null. (명령어 인자 치환용) */
    String realNameForAlias(String input) {
        UUID id = byAlias.get(input.toLowerCase(Locale.ROOT));
        return id == null ? null : realName(id);
    }
}
