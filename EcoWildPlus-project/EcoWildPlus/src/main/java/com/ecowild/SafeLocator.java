package com.ecowild;

import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.EnumSet;
import java.util.Set;

/** 안전 위치 검사 및 /top 탐색. */
final class SafeLocator {
    private static final Set<Material> BAD = EnumSet.of(
            Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.MAGMA_BLOCK, Material.CACTUS, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
            Material.POWDER_SNOW, Material.COBWEB, Material.NETHER_PORTAL, Material.END_PORTAL,
            Material.END_GATEWAY, Material.POINTED_DRIPSTONE, Material.TNT);

    private static boolean bad(Block b) { return BAD.contains(b.getType()); }
    private static boolean free(Block b) { return b.isPassable() && !b.isLiquid() && !bad(b); }

    /** feet: 발이 닿는 블록 위치. */
    boolean isSafe(Location l) {
        World w = l.getWorld();
        if (w == null) return false;
        int x = l.getBlockX(), y = l.getBlockY(), z = l.getBlockZ();
        if (y <= w.getMinHeight() + 1 || y >= w.getMaxHeight() - 2) return false;
        Block feet = w.getBlockAt(x, y, z);
        Block head = feet.getRelative(BlockFace.UP);
        Block ground = feet.getRelative(BlockFace.DOWN);
        if (!free(feet) || !free(head)) return false;
        if (ground.isPassable() || ground.isLiquid() || bad(ground)) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) {
            Material m = w.getBlockAt(x + dx, y + dy, z + dz).getType();
            if (m == Material.LAVA || m == Material.FIRE || m == Material.SOUL_FIRE) return false;
        }
        return true;
    }

    /** X,Z 를 최대한 유지하며 안전한 지상 위치 탐색 (반경 5칸까지). */
    Location findTop(World w, int bx, int bz) {
        for (int r = 0; r <= 5; r++)
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                Location l = column(w, bx + dx, bz + dz);
                if (l != null) return l;
            }
        return null;
    }

    private Location column(World w, int x, int z) {
        int start, end;
        if (w.getEnvironment() == World.Environment.NETHER) {
            start = w.getLogicalHeight() - 8;      // 천장 아래부터
            end = w.getMinHeight() + 1;
        } else {
            start = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING) + 1;
            end = start - 8;                       // 지상 근처만 허용
        }
        for (int y = start; y >= end; y--) {
            Location l = new Location(w, x + 0.5, y, z + 0.5);
            if (isSafe(l)) return l;
        }
        return null;
    }
}
