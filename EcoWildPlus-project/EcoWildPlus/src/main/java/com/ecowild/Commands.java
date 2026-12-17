package com.ecowild;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.*;

final class Commands implements TabExecutor {
    private final EcoWildPlus pl;
    Commands(EcoWildPlus pl) { this.pl = pl; }

    private Player player(CommandSender s) {
        if (s instanceof Player p) return p;
        Msg.err(s, "플레이어만 사용할 수 있습니다.");
        return null;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        switch (c.getName()) {
            case "홈" -> home(s, a);
            case "top" -> top(s);
            case "tpa" -> tpa(s, a);
            case "tpaccept" -> { Player p = player(s); if (p != null) pl.tpa.accept(p, a.length > 0 ? a[0] : null); }
            case "tpdeny" -> { Player p = player(s); if (p != null) pl.tpa.deny(p, a.length > 0 ? a[0] : null); }
            case "tpacancel" -> { Player p = player(s); if (p != null) pl.tpa.cancel(p); }
            case "닉네임설정" -> nickSet(s, a);
            case "닉네임삭제" -> nickDel(s, a);
            case "닉네임목록" -> nickList(s);
            default -> { return false; }
        }
        return true;
    }

    private void home(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        String sub = a.length > 0 ? a[0] : "";
        switch (sub) {
            case "설정" -> {
                if (p.getWorld().getEnvironment() != World.Environment.NORMAL) { Msg.err(p, "홈은 오버월드에서만 설정할 수 있습니다."); return; }
                String name = a.length > 1 ? a[1] : "home";
                String err = pl.homes.set(p, name);
                if (err != null) Msg.err(p, err); else Msg.ok(p, "홈 '" + name + "' 을(를) 저장했습니다.");
            }
            case "삭제" -> {
                var m = pl.homes.all(p.getUniqueId());
                String name = a.length > 1 ? a[1] : (m.size() == 1 ? m.keySet().iterator().next() : "home");
                if (pl.homes.delete(p.getUniqueId(), name)) Msg.ok(p, "홈 '" + name + "' 을(를) 삭제했습니다.");
                else Msg.err(p, "해당 홈이 없습니다. 이름을 확인하세요: " + String.join(", ", m.keySet()));
            }
            case "정보" -> {
                var m = pl.homes.all(p.getUniqueId());
                if (m.isEmpty()) { Msg.ok(p, "저장된 홈이 없습니다. (최대 " + pl.homes.max() + "개)"); return; }
                Msg.ok(p, "홈 " + m.size() + "/" + pl.homes.max());
                m.forEach((n, h) -> {
                    World w = Bukkit.getWorld(h.world());
                    Msg.ok(p, "- " + n + ": " + (w != null ? w.getName() : "알 수 없는 월드") + " " + (int) h.x() + ", " + (int) h.y() + ", " + (int) h.z());
                });
            }
            default -> {
                var m = pl.homes.all(p.getUniqueId());
                if (m.isEmpty()) { Msg.err(p, "저장된 홈이 없습니다. /홈 설정"); return; }
                String key = a.length > 0 ? a[0] : (m.size() == 1 ? m.keySet().iterator().next() : (m.containsKey("home") ? "home" : null));
                if (key == null || !m.containsKey(key)) { Msg.err(p, "홈 이름을 입력하세요: " + String.join(", ", m.keySet())); return; }
                Location l = m.get(key).toLocation();
                if (l == null) { Msg.err(p, "홈의 월드를 찾을 수 없습니다."); return; }
                if (!pl.safe.isSafe(l)) { Msg.err(p, "홈 위치가 안전하지 않아 이동하지 않았습니다. (용암/막힘/낙하 위험)"); return; }
                p.teleportAsync(l);
                Msg.ok(p, "홈 '" + key + "' 으로 이동했습니다.");
            }
        }
    }

    private void top(CommandSender s) {
        Player p = player(s);
        if (p == null) return;
        Location cur = p.getLocation();
        Location t = pl.safe.findTop(p.getWorld(), cur.getBlockX(), cur.getBlockZ());
        if (t == null) { Msg.err(p, "근처에 안전한 위치가 없어 이동하지 않았습니다."); return; }
        t.setYaw(cur.getYaw());
        t.setPitch(cur.getPitch());
        p.teleportAsync(t);
        Msg.ok(p, "안전한 지상으로 이동했습니다.");
    }

    private void tpa(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length < 1) { Msg.err(p, "사용법: /tpa <닉네임>"); return; }
        UUID id = pl.nicknames.resolve(a[0]);
        Player t = id == null ? null : Bukkit.getPlayer(id);
        if (t == null) { Msg.err(p, "접속 중인 플레이어를 찾을 수 없습니다."); return; }
        pl.tpa.request(p, t);
    }

    private void nickSet(CommandSender s, String[] a) {
        if (!NicknameManager.admin(s)) { Msg.err(s, "권한이 없습니다."); return; }
        if (a.length < 2) { Msg.err(s, "사용법: /닉네임설정 <실제닉네임> <별칭>"); return; }
        UUID id = pl.nicknames.resolveReal(a[0]);
        if (id == null) { Msg.err(s, "실제 닉네임 '" + a[0] + "' 의 플레이어를 찾을 수 없습니다. (접속 이력 필요)"); return; }
        String err = pl.nicknames.set(s, id, a[1]);
        if (err != null) Msg.err(s, err); else Msg.ok(s, pl.nicknames.realName(id) + " → 별칭 '" + a[1] + "' 설정 완료");
    }

    private void nickDel(CommandSender s, String[] a) {
        if (!NicknameManager.admin(s)) { Msg.err(s, "권한이 없습니다."); return; }
        if (a.length < 1) { Msg.err(s, "사용법: /닉네임삭제 <실제닉네임>"); return; }
        UUID id = pl.nicknames.resolveReal(a[0]);
        if (id == null) { Msg.err(s, "플레이어를 찾을 수 없습니다."); return; }
        String err = pl.nicknames.remove(s, id);
        if (err != null) Msg.err(s, err); else Msg.ok(s, pl.nicknames.realName(id) + " 의 별칭을 삭제했습니다.");
    }

    private void nickList(CommandSender s) {
        if (!NicknameManager.admin(s)) { Msg.err(s, "권한이 없습니다."); return; }
        if (s instanceof Player p) { new NickGui(pl).open(p); return; }
        for (UUID id : pl.nicknames.all()) Msg.ok(s, pl.nicknames.realName(id) + " → " + pl.nicknames.aliasOf(id));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> out = new ArrayList<>();
        switch (c.getName()) {
            case "tpa", "tpaccept", "tpdeny" -> { if (a.length == 1) out.addAll(pl.nicknames.completions()); }
            case "홈" -> {
                if (a.length == 1) { out.addAll(List.of("설정", "삭제", "정보")); if (s instanceof Player p) out.addAll(pl.homes.all(p.getUniqueId()).keySet()); }
                else if (a.length == 2 && s instanceof Player p) out.addAll(pl.homes.all(p.getUniqueId()).keySet());
            }
            case "닉네임설정", "닉네임삭제" -> {
                if (a.length == 1 && NicknameManager.admin(s)) for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            }
            default -> {}
        }
        String pre = a.length > 0 ? a[a.length - 1].toLowerCase(Locale.ROOT) : "";
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(pre));
        return out;
    }
}
