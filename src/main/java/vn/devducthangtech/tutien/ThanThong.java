package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Locale;

/**
 * Hệ thống Thần Thông riêng biệt (trang bị vào 5 ô Z, X, C, V, B).
 * v1.14.0: Cân bằng lại chỉ số sát thương & tiêu hao linh lực mạnh theo cảnh giới và mức sát thương.
 */
enum ThanThong {
    THIEN_PHAT_LOI("Thiên Phạt Lôi Kiếp", "Giáng 3 đạo thiên lôi oanh tạc mục tiêu đang nhìn", Material.TRIDENT, 2, 1, 260, 18, 36, 0),
    VAN_KIEM_QUY_TONG("Vạn Kiếm Quy Tông", "Khóa cố định vạn kiếm kín trời (cực hạn 10,000 thanh), bắn trực tiếp tăng tốc tới mục tiêu.", Material.NETHERITE_SWORD, 2, 3, 220, 16, 28, 1),
    PHAP_THIEN_TUONG_DIA("Pháp Thiên Tượng Địa", "Phóng to cơ thể (an toàn chống anticheat), tăng mạnh sức mạnh, phá khối & tăng sát thương thuật pháp", Material.TOTEM_OF_UNDYING, 2, 5, 320, 30, 0, 2),
    TINH_THAN_HO_THE("Tinh Thần Hộ Thể", "Ngưng tụ tinh quang hộ thuẫn giảm 65% sát thương (10s)", Material.NETHER_STAR, 2, 7, 240, 28, 0, 3),
    PHA_KHONG_DON("Phá Không Độn", "Xé rách không gian lướt tới 16 ô, chém xuyên kẻ địch trên đường", Material.ENDER_PEARL, 3, 1, 350, 14, 24, 4),
    LOI_HAI("Lôi Hải", "Mở giới vực bán kính 100 block: 3 tia sét/s dồn sinh vật hoặc đánh ngẫu nhiên. Ấn lại để tắt.", Material.LIGHTNING_ROD, 2, 1, 120, 0, 26, 4);

    static final int MAX = 10;
    static final int SO_O = 5;
    static final String[] PHIM = {"Z", "X", "C", "V", "B"};

    final String ten, moTa;
    final Material icon;
    final int canhGioi, tang, linhLuc, hoiChieu, oGoiY;
    final double goc;

    ThanThong(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc, int oGoiY) {
        this.ten = ten;
        this.moTa = moTa;
        this.icon = icon;
        this.canhGioi = cg;
        this.tang = tang;
        this.linhLuc = ll;
        this.hoiChieu = cd;
        this.goc = goc;
        this.oGoiY = oGoiY;
    }

    static double nhan(int cap) { return 1.0 + 0.22 * (cap - 1); }

    int linhLuc(int cap) {
        return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.75, 1.0 - 0.025 * (cap - 1))));
    }

    /** Tính tiêu hao linh lực thực tế của Thần Thông: mạnh theo cảnh giới và mức sát thương. */
    double tinhTieuHao(int cap, int canhGioiNguoi, int tangNguoi, double maxLl) {
        double base = linhLuc(cap);
        double pct;
        if (this == PHAP_THIEN_TUONG_DIA) pct = 28.0;
        else if (this == THIEN_PHAT_LOI) pct = 22.0;
        else if (this == PHA_KHONG_DON) pct = 18.0;
        else if (this == TINH_THAN_HO_THE) pct = 16.0;
        else pct = 18.0;

        int vuot = Math.max(0, canhGioiNguoi - canhGioi);
        double heSo = Math.max(0.45, 1.0 - vuot * 0.18 - Math.max(0, tangNguoi - 1) * 0.02);
        double tuPhanTram = Math.ceil(maxLl * (pct * heSo) / 100.0);
        return Math.max(base, tuPhanTram);
    }

    double hoiChieu(int cap) { return 0.0; }
    static long giaNang(int cap) { return 15L * cap * cap; }

    static int chiSoPhim(String s) {
        if (s == null) return -1;
        return switch (s.toUpperCase(Locale.ROOT)) {
            case "Z", "1", "5" -> 0;
            case "X", "2", "6" -> 1;
            case "C", "3", "7" -> 2;
            case "V", "4", "8" -> 3;
            case "B", "9" -> 4;
            default -> -1;
        };
    }

    static ThanThong tim(String s) {
        if (s == null) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return null; }
    }

    static void thiTrien(TuTienPlugin pl, Player p, ThanThong tt) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        Integer cap = n.thanThong.get(tt);
        if (cap == null) {
            T.gui(p, "&cChưa lĩnh ngộ thần thông &f" + tt.ten + "&c!");
            return;
        }
        long gio = System.currentTimeMillis();
        boolean xoaCd = pl.getConfig().getBoolean("ky-nang.xoa-het-cd", true);
        if (!xoaCd) {
            long het = n.hoiChieuThanThong.getOrDefault(tt, 0L);
            if (!n.boHoiChieu && het > gio) {
                pl.thanhNho(p, "&d" + tt.ten + " còn " + T.so((het - gio) / 1000.0) + "s");
                return;
            }
        }
        if (tt == VAN_KIEM_QUY_TONG) {
            if (pl.vanKiem.kichHoatHoacTat(p, n, cap)) {
                pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
            }
            return;
        }
        if (tt == LOI_HAI) {
            if (pl.loiHai.batTat(p, n, cap)) {
                pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
            }
            return;
        }
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llCan = tt.tinhTieuHao(cap, n.canhGioi, n.tang, maxLl);
        if (p.getGameMode() != GameMode.CREATIVE && llCan > 0 && n.linhLuc < llCan) {
            pl.thanhNho(p, "&cThiếu linh lực cho " + tt.ten + ": " + T.so(n.linhLuc) + "/" + T.so(llCan));
            return;
        }
        if (tt == PHA_KHONG_DON && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển Phá Không Độn khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        double luc = tt.goc * nhan(cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId());
        World w = p.getWorld();
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();

        switch (tt) {
            case THIEN_PHAT_LOI -> {
                RayTraceResult r = w.rayTrace(mat, huong, 32, FluidCollisionMode.NEVER, true, 0.8, e -> pl.thiTrien.trung(p, e));
                Location target = r == null ? mat.clone().add(huong.clone().multiply(32)) : r.getHitPosition().toLocation(w);
                for (int i = 0; i < 3; i++) {
                    Location strike = target.clone().add((i - 1) * 1.4, 0, (i == 1 ? 0 : (i == 0 ? -1.0 : 1.0)));
                    w.strikeLightningEffect(strike);
                }
                HieuUng.vongXoan(target, "ELECTRIC_SPARK", 3.5, 28, 0.8);
                w.playSound(target, "entity.lightning_bolt.thunder", 1.0f, 0.85f);
                for (LivingEntity e : pl.thiTrien.quanh(p, target, 6.0, null)) {
                    pl.thiTrien.danh(p, e, luc);
                }
            }
            case VAN_KIEM_QUY_TONG, LOI_HAI -> { }
            case PHAP_THIEN_TUONG_DIA -> pl.phapThien.kichHoat(p, n, cap);
            case TINH_THAN_HO_THE -> {
                n.hoTheDen = Math.max(n.hoTheDen, gio + 10_000L + cap * 500L);
                n.hoTheGiam = Math.max(n.hoTheGiam, Math.min(0.75, 0.55 + 0.02 * cap));
                double maxHp = pl.mauToiDa(p);
                p.setHealth(Math.min(maxHp, p.getHealth() + maxHp * 0.12));
                HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.6, 28, 2.0);
                w.playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.5f);
            }
            case PHA_KHONG_DON -> {
                double dist = Math.min(16.0, 9.0 + 0.7 * cap);
                RayTraceResult r = w.rayTraceBlocks(mat, huong, dist, FluidCollisionMode.NEVER, true);
                double travel = r == null ? dist : Math.max(0.0, r.getHitPosition().distance(mat.toVector()) - 0.9);
                Location tu = p.getLocation();
                Location toi = tu.clone();
                for (double d = travel; d > 0.5; d -= 0.5) {
                    Location thu = tu.clone().add(huong.clone().multiply(d));
                    if (!thu.getBlock().getType().isSolid() && !thu.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                        toi = thu;
                        break;
                    }
                }
                ThiTrien.ve(tu.clone().add(0, 1.0, 0), toi.clone().add(0, 1.0, 0), Particle.PORTAL, 0.35);
                ThiTrien.ve(tu.clone().add(0, 1.0, 0), toi.clone().add(0, 1.0, 0), Particle.END_ROD, 0.65);
                for (Entity e : w.getNearbyEntities(tu, dist + 2, dist + 2, dist + 2)) {
                    if (pl.thiTrien.trung(p, e) && e.getBoundingBox().expand(1.1).rayTrace(mat.toVector(), huong, travel) != null) {
                        pl.thiTrien.danh(p, (LivingEntity) e, luc);
                    }
                }
                toi.setYaw(tu.getYaw());
                toi.setPitch(tu.getPitch());
                p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
                w.playSound(toi, "entity.enderman.teleport", 0.9f, 0.9f);
            }
        }

        if (p.getGameMode() != GameMode.CREATIVE) {
            n.linhLuc = Math.max(0, n.linhLuc - llCan);
        }
        if (!xoaCd && !n.boHoiChieu) {
            n.hoiChieuThanThong.put(tt, gio + Math.round(tt.hoiChieu(cap) * 1000.0));
        }
        pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
        pl.thanhNho(p, "&d&l✦ THẦN THÔNG: " + tt.ten + " (Cấp " + cap + ") &7| -" + T.so(llCan) + " linh lực");
    }
}
