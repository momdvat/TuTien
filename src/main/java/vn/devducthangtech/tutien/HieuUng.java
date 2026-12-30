package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Hiệu ứng hạt Minecraft và âm thanh an toàn cho mọi phiên bản Paper 1.20 - 1.21.11. */
final class HieuUng {
    private HieuUng() {}

    /** Tên hạt từ 1.20.5 -> tên cũ. Thiếu bảng này thì trên 1.20.4 hạt lặng lẽ không hiện. */
    private static final java.util.Map<String, String> TEN_CU = java.util.Map.of(
            "TOTEM_OF_UNDYING", "TOTEM", "HAPPY_VILLAGER", "VILLAGER_HAPPY", "ENCHANT", "ENCHANTMENT_TABLE",
            "LARGE_SMOKE", "SMOKE_LARGE", "SMOKE", "SMOKE_NORMAL", "WITCH", "SPELL_WITCH");
    private static final java.util.Map<String, java.util.Optional<Particle>> NHO = new java.util.HashMap<>();

    private static Particle tim(String n) {
        return NHO.computeIfAbsent(n, k -> {
            for (String x : new String[]{k, TEN_CU.getOrDefault(k, k)}) {
                try { return java.util.Optional.of(Particle.valueOf(x)); } catch (IllegalArgumentException ignored) {}
            }
            return java.util.Optional.empty();
        }).orElse(null);
    }

    static void hat(Location l, String name, int count, double ox, double oy, double oz, double speed) {
        if (l == null || l.getWorld() == null) return;
        Particle p = tim(name);
        if (p == null) return;
        try { l.getWorld().spawnParticle(p, l, count, ox, oy, oz, speed); } catch (Throwable ignored) {}
    }

    static void vongXoan(Location tam, String particleName, double r, int diem, double cao) {
        if (tam == null || tam.getWorld() == null) return;
        Particle p = tim(particleName);
        if (p == null) return;
        for (int i = 0; i < diem; i++) {
            double ang = (2 * Math.PI * i) / diem;
            double y = (cao * i) / Math.max(1, diem);
            Location pt = tam.clone().add(Math.cos(ang) * r, y, Math.sin(ang) * r);
            try { tam.getWorld().spawnParticle(p, pt, 1, 0, 0, 0, 0); } catch (Throwable ignored) {}
        }
    }

    static void dotPha(Player p) {
        Location l = p.getLocation();
        vongXoan(l, "END_ROD", 1.2, 24, 2.2);
        hat(l.clone().add(0, 1.2, 0), "TOTEM_OF_UNDYING", 30, 0.5, 0.8, 0.5, 0.12);
        hat(l.clone().add(0, 1.0, 0), "ENCHANT", 25, 0.6, 0.7, 0.6, 0.2);
        p.playSound(l, "entity.player.levelup", 1f, 1.2f);
    }

    static void nangCapThanh(Player p, int cap) {
        Location l = p.getLocation().add(0, 1.1, 0);
        hat(l, cap >= 7 ? "TOTEM_OF_UNDYING" : "HAPPY_VILLAGER", 20 + cap * 3, 0.5, 0.5, 0.5, 0.1);
        vongXoan(p.getLocation(), "END_ROD", 0.9, 16, 1.8);
        p.playSound(l, cap >= 7 ? "ui.toast.challenge_complete" : "block.anvil.use", 0.9f, 1.2f + cap * 0.05f);
    }

    static void nangCapHong(Player p) {
        Location l = p.getLocation().add(0, 1.1, 0);
        hat(l, "LARGE_SMOKE", 16, 0.4, 0.4, 0.4, 0.03);
        hat(l, "SOUL_FIRE_FLAME", 8, 0.3, 0.3, 0.3, 0.05);
        p.playSound(l, "block.anvil.break", 0.8f, 0.8f);
    }

    static void dichChuyen(Player p) {
        Location l = p.getLocation();
        vongXoan(l, "PORTAL", 1.0, 20, 2.0);
        hat(l.clone().add(0, 1, 0), "END_ROD", 14, 0.4, 0.6, 0.4, 0.04);
        p.playSound(l, "entity.enderman.teleport", 0.8f, 1.1f);
    }

    static void danhTrung(Location l, boolean chiMang, String pham) {
        if (l == null || l.getWorld() == null) return;
        if (chiMang) {
            hat(l.clone().add(0, 1.0, 0), "CRIT", 14, 0.3, 0.3, 0.3, 0.15);
            hat(l.clone().add(0, 1.0, 0), "SWEEP_ATTACK", 1, 0, 0, 0, 0);
        }
        switch (pham) {
            case "CUC" -> hat(l.clone().add(0, 1.0, 0), "FLAME", 10, 0.3, 0.3, 0.3, 0.05);
            case "THUONG" -> hat(l.clone().add(0, 1.0, 0), "SOUL_FIRE_FLAME", 8, 0.3, 0.3, 0.3, 0.04);
            case "TRUNG" -> hat(l.clone().add(0, 1.0, 0), "ENCHANT", 10, 0.3, 0.3, 0.3, 0.2);
            default -> {}
        }
    }

    static void haoQuangBo(Player p) {
        Location l = p.getLocation().add(0, 0.15, 0);
        Vector d = p.getLocation().getDirection().setY(0);
        if (d.lengthSquared() > 0) d.normalize();
        hat(l, "END_ROD", 2, 0.35, 0.05, 0.35, 0.01);
    }

    static void tuLuyen(Player p) {
        vongXoan(p.getLocation(), "END_ROD", 0.9, 10, 1.6);
        hat(p.getLocation().add(0, 1.0, 0), "ENCHANT", 8, 0.4, 0.5, 0.4, 0.15);
    }

    static void chonLuuPhai(Player p, LuuPhai lp) {
        Location l = p.getLocation();
        vongXoan(l, lp.hat2, 1.3, 28, 2.5);
        hat(l.clone().add(0, 1.2, 0), lp.hat1, 24, 0.6, 0.7, 0.6, 0.12);
        String sound = switch (lp) {
            case KIEM_TU -> "entity.player.attack.sweep";
            case THE_TU -> "entity.iron_golem.hurt";
            case DAO_TU -> "block.amethyst_block.chime";
            case PHAT_TU -> "block.bell.use";
            case MA_TU -> "entity.wither.spawn";
        };
        p.playSound(l, sound, 1.0f, 1.1f);
    }

    static void nhapMa(Player p) {
        Location l = p.getLocation();
        try { l.getWorld().strikeLightningEffect(l); } catch (Throwable ignored) {}
        vongXoan(l, "PORTAL", 1.5, 36, 3.0);
        hat(l.clone().add(0, 1.0, 0), "DAMAGE_INDICATOR", 28, 0.7, 0.9, 0.7, 0.1);
        hat(l.clone().add(0, 1.2, 0), "LARGE_SMOKE", 22, 0.6, 0.7, 0.6, 0.05);
        p.playSound(l, "entity.wither.spawn", 1.0f, 0.7f);
    }

    static void dapDau(Player p) {
        Location l = p.getLocation().add(0, 0.9, 0);
        hat(l, "WAX_ON", 6, 0.35, 0.35, 0.35, 0.04);
        hat(l, "TOTEM_OF_UNDYING", 3, 0.25, 0.3, 0.25, 0.05);
        p.playSound(l, "block.bell.resonate", 0.35f, 1.5f);
    }
}
