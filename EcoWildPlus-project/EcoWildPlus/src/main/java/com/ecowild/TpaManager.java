package com.ecowild;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

final class TpaManager {
    private record Request(UUID sender, UUID target, long created, long expireAt) {}
    private static final class Warmup {
        final UUID sender, target; final Location start; int elapsed; BukkitTask task;
        Warmup(UUID s, UUID t, Location l) { sender = s; target = t; start = l; }
    }

    private final EcoWildPlus pl;
    private final Map<UUID, Request> pending = new HashMap<>();   // key: 요청자
    private final Map<UUID, Warmup> warmups = new HashMap<>();    // key: 요청자
    private final BukkitTask expiry;

    TpaManager(EcoWildPlus pl) {
        this.pl = pl;
        expiry = Bukkit.getScheduler().runTaskTimer(pl, this::expire, 20L, 20L);
    }

    private String name(UUID id) { return pl.nicknames.display(id); }
    private int warmupSec() { return Math.max(1, pl.getConfig().getInt("tpa.warmup-seconds", 3)); }

    void request(Player s, Player t) {
        if (s.getUniqueId().equals(t.getUniqueId())) { Msg.err(s, "자기 자신에게는 요청할 수 없습니다."); return; }
        if (warmups.containsKey(s.getUniqueId())) { Msg.err(s, "이미 이동 대기 중입니다."); return; }
        Request old = pending.get(s.getUniqueId());
        if (old != null && System.currentTimeMillis() <= old.expireAt()) {
            Msg.err(s, "이미 " + name(old.target()) + "님에게 보낸 요청이 진행 중입니다. (/tpacancel)"); return;
        }
        long now = System.currentTimeMillis();
        long sec = Math.max(5, pl.getConfig().getLong("tpa.timeout-seconds", 60));
        pending.put(s.getUniqueId(), new Request(s.getUniqueId(), t.getUniqueId(), now, now + sec * 1000));
        Msg.ok(s, name(t.getUniqueId()) + "님에게 순간이동 요청을 보냈습니다. (" + sec + "초 후 만료)");
        Msg.ok(t, name(s.getUniqueId()) + "님이 순간이동을 요청했습니다. /tpaccept 로 수락, /tpdeny 로 거절 (" + sec + "초 후 만료)");
    }

    private Request pick(Player t, String arg) {
        long now = System.currentTimeMillis();
        if (arg != null) {
            UUID id = pl.nicknames.resolve(arg);
            Request r = id == null ? null : pending.get(id);
            return r != null && r.target().equals(t.getUniqueId()) && r.expireAt() >= now ? r : null;
        }
        Request best = null;
        for (Request r : pending.values())
            if (r.target().equals(t.getUniqueId()) && r.expireAt() >= now && (best == null || r.created() > best.created())) best = r;
        return best;
    }

    void accept(Player t, String arg) {
        Request r = pick(t, arg);
        if (r == null) { Msg.err(t, "수락할 요청이 없습니다."); return; }
        pending.remove(r.sender());                         // 중복 수락 방지
        Player s = Bukkit.getPlayer(r.sender());
        if (s == null) { Msg.err(t, "요청한 플레이어가 오프라인입니다."); return; }
        if (warmups.containsKey(s.getUniqueId())) { Msg.err(t, "이미 처리 중인 요청입니다."); return; }
        Warmup w = new Warmup(s.getUniqueId(), t.getUniqueId(), s.getLocation());
        warmups.put(s.getUniqueId(), w);
        w.task = Bukkit.getScheduler().runTaskTimer(pl, () -> tick(w), 5L, 5L);
        Msg.ok(t, name(s.getUniqueId()) + "님의 요청을 수락했습니다.");
        Msg.ok(s, name(t.getUniqueId()) + "님이 수락했습니다. " + warmupSec() + "초 동안 움직이지 마세요!");
    }

    private void tick(Warmup w) {
        Player s = Bukkit.getPlayer(w.sender), t = Bukkit.getPlayer(w.target);
        if (s == null || t == null) { cancelWarmup(w.sender, "상대가 접속을 종료해 취소되었습니다.", "상대가 접속을 종료해 취소되었습니다."); return; }
        Location c = s.getLocation();
        if (c.getWorld() != w.start.getWorld() || c.distanceSquared(w.start) > 0.0625) {
            cancelWarmup(w.sender, "움직여서 순간이동이 취소되었습니다.", name(w.sender) + "님이 움직여서 순간이동이 취소되었습니다."); return;
        }
        w.elapsed += 5;
        int total = warmupSec() * 20;
        if (w.elapsed >= total) {
            warmups.remove(w.sender);
            w.task.cancel();
            s.teleportAsync(t.getLocation());
            Msg.ok(s, name(w.target) + "님에게 이동했습니다.");
            Msg.ok(t, name(w.sender) + "님이 당신에게 이동했습니다.");
        } else if (w.elapsed % 20 == 0) {
            s.sendActionBar(Component.text("이동까지 " + ((total - w.elapsed) / 20) + "초...", NamedTextColor.YELLOW));
        }
    }

    private void cancelWarmup(UUID sender, String toSender, String toTarget) {
        Warmup w = warmups.remove(sender);
        if (w == null) return;
        w.task.cancel();
        Player s = Bukkit.getPlayer(w.sender), t = Bukkit.getPlayer(w.target);
        if (s != null) Msg.err(s, toSender);
        if (t != null) Msg.err(t, toTarget);
    }

    void deny(Player t, String arg) {
        Request r = pick(t, arg);
        if (r == null) { Msg.err(t, "거절할 요청이 없습니다."); return; }
        pending.remove(r.sender());
        Msg.ok(t, name(r.sender()) + "님의 요청을 거절했습니다.");
        Player s = Bukkit.getPlayer(r.sender());
        if (s != null) Msg.err(s, name(t.getUniqueId()) + "님이 요청을 거절했습니다.");
    }

    void cancel(Player s) {
        if (warmups.containsKey(s.getUniqueId())) {
            cancelWarmup(s.getUniqueId(), "순간이동을 취소했습니다.", name(s.getUniqueId()) + "님이 순간이동을 취소했습니다."); return;
        }
        Request r = pending.remove(s.getUniqueId());
        if (r == null) { Msg.err(s, "취소할 요청이 없습니다."); return; }
        Msg.ok(s, "요청을 취소했습니다.");
        Player t = Bukkit.getPlayer(r.target());
        if (t != null) Msg.ok(t, name(s.getUniqueId()) + "님이 요청을 취소했습니다.");
    }

    void onDamage(Player p) {
        if (warmups.containsKey(p.getUniqueId()))
            cancelWarmup(p.getUniqueId(), "피해를 입어 순간이동이 취소되었습니다.", name(p.getUniqueId()) + "님이 피해를 입어 순간이동이 취소되었습니다.");
    }

    void onQuit(Player p) {
        UUID id = p.getUniqueId();
        Request own = pending.remove(id);
        if (own != null) { Player t = Bukkit.getPlayer(own.target()); if (t != null) Msg.err(t, name(id) + "님이 나가서 요청이 취소되었습니다."); }
        pending.values().removeIf(r -> {
            if (!r.target().equals(id)) return false;
            Player s = Bukkit.getPlayer(r.sender());
            if (s != null) Msg.err(s, "상대가 접속을 종료해 요청이 취소되었습니다.");
            return true;
        });
        cancelWarmup(id, "접속 종료로 취소되었습니다.", "상대가 접속을 종료해 취소되었습니다.");
        for (Warmup w : new ArrayList<>(warmups.values()))
            if (w.target.equals(id)) cancelWarmup(w.sender, "상대가 접속을 종료해 취소되었습니다.", "");
    }

    private void expire() {
        long now = System.currentTimeMillis();
        pending.values().removeIf(r -> {
            if (r.expireAt() >= now) return false;
            Player s = Bukkit.getPlayer(r.sender()), t = Bukkit.getPlayer(r.target());
            if (s != null) Msg.err(s, name(r.target()) + "님에게 보낸 요청이 만료되었습니다.");
            if (t != null) Msg.err(t, name(r.sender()) + "님의 요청이 만료되었습니다.");
            return true;
        });
    }

    void shutdown() {
        expiry.cancel();
        for (Warmup w : warmups.values()) w.task.cancel();
        warmups.clear();
        pending.clear();
    }
}
