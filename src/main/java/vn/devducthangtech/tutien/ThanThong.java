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
 * - Học từ Sách Bí Tịch Thần Thông (mua ở Tàng Kinh Các hoặc thưởng Nhiệm Vụ Chính Tuyến).
 * - Thi triển qua:
 *   + Lệnh gắn phím mod client: /thanthong cast <z|x|c|v|b> (hoặc /thanthong <z|x|c|v|b>)
 *   + Vanilla không mod: nhấn F vào Chế Độ Skill rồi bấm phím 5, 6, 7, 8, 9 tương ứng Z, X, C, V, B.
 */
enum ThanThong {
    THIEN_PHAT_LOI("Thiên Phạt Lôi Kiếp", "Giáng 3 đạo thiên lôi oanh tạc mục tiêu đang nhìn", Material.TRIDENT, 2, 1, 80, 18, 22, 0),
    VAN_KIEM_QUY_TONG("Vạn Kiếm Quy Tông", "Tụ kiếm khí quét sạch kẻ địch xung quanh", Material.NETHERITE_SWORD, 2, 3, 70, 16, 18, 1),
    PHAP_THIEN_TUONG_DIA("Pháp Thiên Tượng Địa", "Bộc phát cường thể: tăng Sức Mạnh, Kháng Cự, Tốc Độ (10s)", Material.TOTEM_OF_UNDYING, 2, 5, 90, 30, 0, 2),
    TINH_THAN_HO_THE("Tinh Thần Hộ Thể", "Ngưng tụ tinh quang hộ thuẫn giảm 65% sát thương (10s)", Material.NETHER_STAR, 2, 7, 85, 28, 0, 3),
    PHA_KHONG_DON("Phá Không Độn", "Xé rách không gian lướt tới 16 ô, chém xuyên kẻ địch trên đường", Material.ENDER_PEARL, 3, 1, 100, 14, 16, 4);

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

    static double nhan(int cap) { return 1.0 + 0.18 * (cap - 1); }

    int linhLuc(int cap) {
        return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.70, 1.0 - 0.03 * (cap - 1))));
    }

    double hoiChieu(int cap) {
        return Math.max(2.0, hoiChieu * Math.max(0.50, 1.0 - 0.05 * (cap - 1)));
    }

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
        long het = n.hoiChieuThanThong.getOrDefault(tt, 0L);
        if (!n.boHoiChieu && het > gio) {
            pl.thanhNho(p, "&d" + tt.ten + " còn " + T.so((het - gio) / 1000.0) + "s");
            return;
        }
        double llCan = tt.linhLuc(cap);
        if (llCan > 0 && n.linhLuc < llCan) {
            pl.thanhNho(p, "&cThiếu linh lực cho " + tt.ten + ": " + T.so(n.linhLuc) + "/" + T.so(llCan));
            return;
        }
        if (tt == PHA_KHONG_DON && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển Phá Không Độn khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        double luc = tt.goc * nhan(cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p);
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
            case VAN_KIEM_QUY_TONG -> {
                Location tam = p.getLocation().add(0, 1.0, 0);
                HieuUng.vongXoan(tam, "SWEEP_ATTACK", 4.0, 20, 0.2);
                HieuUng.vongXoan(tam, "END_ROD", 5.5, 32, 0.4);
                w.playSound(tam, "entity.player.attack.sweep", 1.2f, 0.7f);
                w.playSound(tam, "item.trident.return", 1.0f, 1.3f);
                for (LivingEntity e : pl.thiTrien.quanh(p, tam, 7.5, null)) {
                    pl.thiTrien.danh(p, e, luc);
                }
            }
            case PHAP_THIEN_TUONG_DIA -> {
                int ticks = 200 + cap * 20;
                int amp = Math.min(2, cap / 4);
                p.addPotionEffect(new PotionEffect(PotionEffectType.INCREASE_DAMAGE, ticks, amp, false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, ticks, Math.min(2, cap / 5), false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks, Math.min(1, cap / 5), false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, Math.min(100, 60 + cap * 4), 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "TOTEM_OF_UNDYING", 1.8, 28, 2.2);
                w.playSound(p.getLocation(), "entity.ender_dragon.growl", 0.7f, 1.2f);
            }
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

        n.linhLuc = Math.max(0, n.linhLuc - llCan);
        if (!n.boHoiChieu) {
            n.hoiChieuThanThong.put(tt, gio + Math.round(tt.hoiChieu(cap) * 1000.0));
        }
        pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
        pl.thanhNho(p, "&d&l✦ THẦN THÔNG: " + tt.ten + " (Cấp " + cap + ") &7| -" + T.so(llCan) + " linh lực");
    }
}
