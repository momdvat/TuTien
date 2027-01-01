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
            "LARGE_SMOKE", "SMOKE_LARGE", "SMOKE", "SMOKE_NORMAL", "WITCH", "SPELL_WITCH",
            "SPLASH", "WATER_SPLASH", "DRIPPING_WATER", "DRIP_WATER", "FISHING", "WATER_WAKE");
    /** Chiều ngược lại: tên cũ -> tên mới, để hạt không biến mất trên 1.20.5+. */
    private static final java.util.Map<String, String> TEN_MOI = java.util.Map.of(
            "EXPLOSION_LARGE", "EXPLOSION", "EXPLOSION_HUGE", "EXPLOSION_EMITTER", "SLIME", "ITEM_SLIME",
            "ENCHANTMENT_TABLE", "ENCHANT", "TOTEM", "TOTEM_OF_UNDYING", "REDSTONE", "DUST");
    private static final java.util.Map<String, java.util.Optional<Particle>> NHO = new java.util.HashMap<>();

    private static Particle tim(String n) {
        return NHO.computeIfAbsent(n, k -> {
            for (String x : new String[]{k, TEN_CU.getOrDefault(k, k), TEN_MOI.getOrDefault(k, k)}) {
                try { return java.util.Optional.of(Particle.valueOf(x)); } catch (IllegalArgumentException ignored) {}
            }
            return java.util.Optional.empty();
        }).orElse(null);
    }

    static void hat(Location l, String name, int count, double ox, double oy, double oz, double speed) {
        if (l == null || l.getWorld() == null) return;
        Particle p = tim(name);
        if (p == null) return;
        try {
            Object data = p.getDataType() == Color.class ? Color.WHITE : null; // FLASH từ 1.21.9 bắt buộc kèm màu
            l.getWorld().spawnParticle(p, l, count, ox, oy, oz, speed, data, count <= 60 && XA.contains(name));
        } catch (Throwable ignored) {}
    }
    /** Hạt chỉ gửi cho một nhóm người xem (tôn trọng lựa chọn tắt hiệu ứng của từng người). */
    static void hatCho(java.util.Collection<Player> xem, Location l, String name, int count, double ox, double oy, double oz, double speed) {
        Particle p = tim(name); if (p == null) return;
        try { for (Player v : xem) v.spawnParticle(p, l, count, ox, oy, oz, speed); } catch (Throwable ignored) {}
    }
    static void mauCho(java.util.Collection<Player> xem, Location l, int rgb, float co) {
        try { Particle.DustOptions o = new Particle.DustOptions(Color.fromRGB(rgb), co); for (Player v : xem) v.spawnParticle(Particle.REDSTONE, l, 1, 0, 0, 0, 0, o); } catch (Throwable ignored) {}
    }
    /** Gửi thẳng cho một nhóm người xem, luôn hiện dù đặt chế độ hạt xa. Dùng cho trường vực siêu rộng. */
    static void hatNhom(java.util.List<Player> xem, Location l, String name, int count, double ox, double oy, double oz, double speed) {
        Particle p = tim(name); if (p == null || xem.isEmpty()) return;
        try { l.getWorld().spawnParticle(p, xem, null, l.getX(), l.getY(), l.getZ(), count, ox, oy, oz, speed, p.getDataType() == Color.class ? Color.WHITE : null, true); } catch (Throwable ignored) {}
    }
    static void mauNhom(java.util.List<Player> xem, Location l, int rgb, float co, int count, double ox, double oy, double oz) {
        if (xem.isEmpty()) return;
        try { l.getWorld().spawnParticle(Particle.REDSTONE, xem, null, l.getX(), l.getY(), l.getZ(), count, ox, oy, oz, 0, new Particle.DustOptions(Color.fromRGB(rgb), co), true); } catch (Throwable ignored) {}
    }
    /** Các hạt của cảnh lớn cần nhìn thấy quá 32 khối. */
    private static final java.util.Set<String> XA = java.util.Set.of("FLASH", "EXPLOSION_HUGE", "EXPLOSION_LARGE", "EXPLOSION_EMITTER", "SOUL", "TOTEM_OF_UNDYING", "SWEEP_ATTACK");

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

    /** Ngự Phong: hai luồng gió xoáy quanh thân, gọi lặp lại (mỗi vài tick hoặc mỗi giây) để thấy chuyển động. */
    static void nguPhongAura(Player p) {
        if (p == null) return;
        Location l = p.getLocation();
        double goc = gocQuay(1600);
        for (int i = 0; i < 12; i++) {
            double tl = i / 12.0, ang = goc + tl * 2 * Math.PI, r = 1.0 - tl * 0.45;
            double x = Math.cos(ang) * r, z = Math.sin(ang) * r;
            hat(l.clone().add(x, 0.1 + tl * 1.7, z), "CLOUD", 1, 0, 0, 0, 0);
            if (i % 2 == 0) hat(l.clone().add(-x, 0.1 + tl * 1.7, -z), "END_ROD", 1, 0, 0, 0, 0);
        }
        hat(l.clone().add(0, 0.1, 0), "CLOUD", 5, 0.35, 0.05, 0.35, 0.03);
    }

    /** Tích Cốc: linh khí từ vòng ngoài tụ dần vào đan điền. */
    static void tichCoc(Player p) {
        if (p == null) return;
        Location l = p.getLocation();
        double goc = gocQuay(3000);
        for (int nhanh = 0; nhanh < 3; nhanh++) {
            for (int i = 0; i < 6; i++) {
                double tl = i / 6.0, ang = goc + nhanh * 2 * Math.PI / 3 + tl * Math.PI, r = 1.5 * (1 - tl);
                hat(l.clone().add(Math.cos(ang) * r, 0.2 + tl * 0.8, Math.sin(ang) * r), "HAPPY_VILLAGER", 1, 0, 0, 0, 0);
            }
        }
        hat(l.clone().add(0, 1.0, 0), "END_ROD", 4, 0.15, 0.15, 0.15, 0.02);
        hat(l.clone().add(0, 1.4, 0), "ENCHANT", 10, 0.4, 0.4, 0.4, 0.2);
        p.playSound(l, "block.amethyst_block.chime", 0.5f, 1.3f);
    }

    /** Hô Phong Hoán Vũ: đang hóa vũ thì mây xoáy tụ lại; hoàn thành thì mây dày, mưa trút và tia điện. */
    static void hoPhongHoanVu(Location tam, boolean hoanThanh) {
        if (tam == null || tam.getWorld() == null) return;
        Location may = tam.clone().add(0, 4.2, 0);
        double goc = gocQuay(hoanThanh ? 2000 : 4000);
        for (int nhanh = 0; nhanh < 3; nhanh++) {
            for (int i = 1; i <= 7; i++) {
                double r = i * 0.5, ang = goc + nhanh * 2 * Math.PI / 3 + i * 0.35;
                hat(may.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r), "CLOUD", 1, 0.1, 0.05, 0.1, 0);
            }
        }
        if (hoanThanh) {
            hat(may, "LARGE_SMOKE", 14, 1.8, 0.2, 1.8, 0.01);
            hat(may.clone().add(0, -0.3, 0), "FALLING_WATER", 30, 2.0, 0.1, 2.0, 0);
            hat(may, "ELECTRIC_SPARK", 8, 1.6, 0.2, 1.6, 0.08);
            hat(tam.clone().add(0, 0.1, 0), "SPLASH", 24, 2.0, 0.05, 2.0, 0.1);
        } else {
            hat(may.clone().add(0, -0.3, 0), "DRIPPING_WATER", 10, 1.8, 0.1, 1.8, 0);
            vongXoan(tam, "CLOUD", 2.2, 14, 3.8);
        }
    }

    /**
     * Thủy Long Quấn: phase 1 = tụ thủy, phase 2 = thủy long giáng xuống, phase 3 trở lên = va chạm.
     * progress là tiến độ 0..1 trong phase 1 và 2. Chỉ là hình ảnh và âm thanh, không gây sát thương.
     */
    static void thuyLongQuan(Location target, int phase, double progress) {
        if (target == null || target.getWorld() == null) return;
        double t = Double.isNaN(progress) ? 0 : Math.max(0, Math.min(1, progress));
        if (phase <= 1) {
            double r = 14.0 * (1 - t) + 2.0, y = 2.0 + t * 18.0;
            for (int i = 0; i < 8; i++) {
                double ang = 2 * Math.PI * i / 8 + t * 2 * Math.PI;
                Location pt = target.clone().add(Math.cos(ang) * r, y, Math.sin(ang) * r);
                hat(pt, "SPLASH", 6, 0.35, 0.35, 0.35, 0.05);
                hat(pt, "BUBBLE_POP", 3, 0.25, 0.25, 0.25, 0.02);
            }
            vongXoan(target.clone().add(0, 20.0, 0), "CLOUD", 1.0 + 2.5 * t, 18, 1.0);
        } else if (phase == 2) {
            double dau = 22.0 * (1 - t);
            for (double y = dau; y <= 22.0; y += 0.8) {
                double ang = y * 0.7 + t * 4 * Math.PI, x = Math.cos(ang) * 1.8, z = Math.sin(ang) * 1.8;
                hat(target.clone().add(x, y, z), "SPLASH", 4, 0.2, 0.2, 0.2, 0.05);
                hat(target.clone().add(-x, y, -z), "FALLING_WATER", 3, 0.2, 0.2, 0.2, 0);
            }
            Location dauRong = target.clone().add(0, dau, 0);
            hat(dauRong, "CLOUD", 10, 0.6, 0.4, 0.6, 0.03);
            hat(dauRong, "NAUTILUS", 10, 0.6, 0.5, 0.6, 0.2);
        } else {
            for (int i = 1; i <= 3; i++) vongXoan(target.clone().add(0, 0.2, 0), "SPLASH", i * 2.1, 14 + i * 8, 0);
            vongXoan(target, "BUBBLE_POP", 1.6, 24, 3.0);
            hat(target.clone().add(0, 0.8, 0), "CLOUD", 30, 2.2, 0.5, 2.2, 0.08);
            hat(target.clone().add(0, 1.5, 0), "FALLING_WATER", 40, 3.0, 1.2, 3.0, 0);
            amThanh(target, "entity.player.splash.high_speed", 1.2f, 0.7f);
        }
    }

    /** Hỏa Vực: vành lửa bán kính banKinh cùng lưỡi lửa bên trong. Không đặt lửa, không đốt block. */
    static void hoaVuc(Location tam, int banKinh) {
        if (tam == null || tam.getWorld() == null || banKinh <= 0) return;
        int r = Math.min(banKinh, 32);
        Location dat = tam.clone().add(0, 0.2, 0);
        vongXoan(dat, "FLAME", r, Math.min(64, 16 + r * 3), 0);
        double goc = gocQuay(5000);
        for (int nhanh = 0; nhanh < 4; nhanh++) {
            for (int i = 1; i <= 6; i++) {
                double d = r * i / 6.0, ang = goc + nhanh * Math.PI / 2 + i * 0.25;
                hat(dat.clone().add(Math.cos(ang) * d, 0, Math.sin(ang) * d), "SOUL_FIRE_FLAME", 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
        double lan = r * 0.45;
        hat(dat, "FLAME", Math.min(40, 10 + r * 2), lan, 0.2, lan, 0.02);
        hat(dat, "LAVA", Math.min(10, 2 + r / 2), lan, 0.1, lan, 0);
        hat(dat.clone().add(0, 0.8, 0), "LARGE_SMOKE", 8, lan, 0.3, lan, 0.01);
    }

    /** Lôi Vân Khởi: mây đen xoáy trên cao, tia điện rủ xuống. Không gọi sét thật nên không cháy, không sát thương. */
    static void loiVanKhoi(Location tam) {
        if (tam == null || tam.getWorld() == null) return;
        Location may = tam.clone().add(0, 7.0, 0);
        double goc = gocQuay(3000);
        for (int nhanh = 0; nhanh < 4; nhanh++) {
            for (int i = 1; i <= 7; i++) {
                double r = i * 0.6, ang = goc + nhanh * Math.PI / 2 + i * 0.3;
                hat(may.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r), "LARGE_SMOKE", 1, 0.15, 0.08, 0.15, 0);
            }
        }
        hat(may.clone().add(0, 0.4, 0), "CLOUD", 14, 2.2, 0.2, 2.2, 0.01);
        hat(may, "ELECTRIC_SPARK", 16, 2.0, 0.3, 2.0, 0.1);
        java.util.concurrent.ThreadLocalRandom rng = java.util.concurrent.ThreadLocalRandom.current();
        for (int tia = 0; tia < 2; tia++) {
            double x = rng.nextDouble(-2.0, 2.0), z = rng.nextDouble(-2.0, 2.0);
            for (double y = 0; y < 6.5; y += 0.4) {
                x += rng.nextDouble(-0.25, 0.25);
                z += rng.nextDouble(-0.25, 0.25);
                hat(may.clone().add(x, -y, z), "ELECTRIC_SPARK", 1, 0, 0, 0, 0);
            }
        }
        amThanh(tam, "entity.lightning_bolt.thunder", 0.6f, 0.8f);
    }

    /** Góc quay theo thời gian thực, đủ một vòng sau chuKyMs. */
    private static double gocQuay(long chuKyMs) {
        return 2 * Math.PI * (System.currentTimeMillis() % chuKyMs) / chuKyMs;
    }

    /** Vẽ vòng tròn ngang tại tâm với bán kính r (dùng cho trận pháp / sóng xung kích). */
    static void vongTron(Location tam, String particleName, double r, int diem) {
        if (tam == null || tam.getWorld() == null) return;
        Particle p = tim(particleName);
        if (p == null) return;
        for (int i = 0; i < diem; i++) {
            double ang = (2 * Math.PI * i) / diem;
            Location pt = tam.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
            try { tam.getWorld().spawnParticle(p, pt, 1, 0, 0, 0, 0); } catch (Throwable ignored) {}
        }
    }

    /** Vẽ trụ quang thẳng đứng tại tâm (cao h, bán kính r). */
    static void truQuang(Location tam, String particleName, double r, double cao, int buoc) {
        if (tam == null || tam.getWorld() == null) return;
        for (int i = 0; i <= buoc; i++) {
            double y = (cao * i) / Math.max(1, buoc);
            vongTron(tam.clone().add(0, y, 0), particleName, r, 10);
        }
    }

    /** Hạt màu DustOptions an toàn cho mọi phiên bản Paper 1.20 - 1.21.11. */
    static void hatMau(Location l, int r, int g, int b, float co, int count, double ox, double oy, double oz) {
        if (l == null || l.getWorld() == null) return;
        try {
            Particle.DustOptions opt = new Particle.DustOptions(Color.fromRGB(r, g, b), co);
            l.getWorld().spawnParticle(Particle.REDSTONE, l, count, ox, oy, oz, 0, opt, true); // true: thấy được từ xa, không chỉ 32 khối
        } catch (Throwable ignored) {}
    }

    /** Vẽ vòng trận Ngũ Hành 5 màu (Kim vàng, Mộc xanh lá, Thủy lam, Hỏa đỏ, Thổ nâu vàng). */
    static void tranNguHanh(Location tam, double r, double gocOffset) {
        if (tam == null || tam.getWorld() == null) return;
        int[][] mau = {{255, 220, 90}, {70, 210, 90}, {60, 170, 255}, {255, 80, 40}, {195, 145, 70}};
        for (int i = 0; i < 5; i++) {
            double a1 = gocOffset + i * (2 * Math.PI / 5);
            double a2 = gocOffset + ((i + 2) % 5) * (2 * Math.PI / 5);
            Location p1 = tam.clone().add(Math.cos(a1) * r, 0.25, Math.sin(a1) * r);
            Location p2 = tam.clone().add(Math.cos(a2) * r, 0.25, Math.sin(a2) * r);
            hatMau(p1, mau[i][0], mau[i][1], mau[i][2], 1.8f, 3, 0.1, 0.1, 0.1);
            for (int j = 0; j <= 8; j++) {
                double t = j / 8.0;
                Location pt = p1.clone().add((p2.getX() - p1.getX()) * t, 0, (p2.getZ() - p1.getZ()) * t);
                hatMau(pt, mau[i][0], mau[i][1], mau[i][2], 1.2f, 1, 0, 0, 0);
            }
        }
    }

    /** Chữ thập Canh Kim xoay ngang trên mục tiêu. */
    static void chuThapKim(Location tam, double dai) {
        if (tam == null || tam.getWorld() == null) return;
        for (double d = -dai; d <= dai; d += 0.35) {
            hatMau(tam.clone().add(d, 0, 0), 255, 230, 100, 1.5f, 1, 0.02, 0.02, 0.02);
            hatMau(tam.clone().add(0, d * 0.7, 0), 255, 245, 180, 1.5f, 1, 0.02, 0.02, 0.02);
            hatMau(tam.clone().add(0, 0, d), 255, 215, 70, 1.5f, 1, 0.02, 0.02, 0.02);
        }
        hat(tam, "ELECTRIC_SPARK", 18, 0.6, 0.6, 0.6, 0.12);
    }

    private static void amThanh(Location l, String ten, float to, float cao) {
        try { l.getWorld().playSound(l, ten, to, cao); } catch (Throwable ignored) {}
    }
}
