package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Đại cảnh v1.24.0: Lôi Kiếm oanh tạc và lớp hoành tráng của thần thông, dựng bằng hạt, sét và âm thanh của Minecraft, gần như không dùng mô hình.
 * Chạy trong PhapTuong.Canh nên tự dọn khi thoát game, đổi thế giới hoặc tắt plugin. Mỗi cảnh có hạn mức hạt mỗi tick, tự giảm khi nhiều cảnh cùng mở.
 */
final class DaiCanh {
    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl; private final PhapTuong pt; private int mo;
    DaiCanh(TuTienPlugin pl) { this.pl = pl; pt = pl.phapThuat.pt; }

    private double mat() { return Math.max(0.25, CanBang.so("dai-canh.mat-do", 1.0) / Math.max(1, mo)); }
    static List<Player> xem(Location g, double R) { List<Player> l = new ArrayList<>(); for (Player q : g.getWorld().getPlayers()) if (Math.hypot(q.getLocation().getX() - g.getX(), q.getLocation().getZ() - g.getZ()) < R + 110) l.add(q); return l; }
    private static Location o(Location g, double R, double a, double y) { return new Location(g.getWorld(), g.getX() + Math.cos(a) * R, y, g.getZ() + Math.sin(a) * R); }
    private static double dat(Location g, double R, double a) { return SieuPham.dat(g.getWorld(), g.getX() + Math.cos(a) * R, g.getZ() + Math.sin(a) * R, g.getY()); }
    private static double rd(double a, double b) { return ThreadLocalRandom.current().nextDouble(a, b); }
    /** Âm thanh phân tầng: gần nghe đanh, xa nghe trầm và nhỏ dần. */
    private static void tieng(List<Player> xem, Location l, String gan, String xa, double R) { for (Player q : xem) { double d = q.getLocation().distance(l); if (d < 28) q.playSound(l, gan, 1.4f, (float) rd(0.9, 1.3)); else q.playSound(q.getLocation().add(l.toVector().subtract(q.getLocation().toVector()).normalize().multiply(12)), xa, (float) Math.max(0.15, 1.1 - d / (R + 80)), (float) rd(0.5, 0.75)); } }
    /** Địch hợp lệ trong trụ bán kính R, gần tâm trước. */
    List<LivingEntity> dich(Player p, Location g, double R, int max) {
        List<LivingEntity> l = new ArrayList<>(); for (Entity e : g.getWorld().getNearbyEntities(g, R, 70, R)) if (e instanceof LivingEntity x && pl.thiTrien.trung(p, e) && Math.hypot(e.getLocation().getX() - g.getX(), e.getLocation().getZ() - g.getZ()) <= R && (e.getLocation().distanceSquared(g) < 900 || pl.sieuPham.hopLe(p, x))) l.add(x);
        l.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(g))); return l.size() > max ? new ArrayList<>(l.subList(0, max)) : l;
    }

    // ==================== LÔI KIẾM ====================
    /** Một tia lôi kiếm: cột điện từ trời, vệt kiếm ở mũi và tia lửa khi cắm đất. that: kèm tia sét thật của Minecraft. */
    void tia(List<Player> xem, Location l, double cao, boolean kiem, boolean that, double nghieng) {
        if (that) l.getWorld().strikeLightningEffect(l); double a = rd(0, PI2), nx = Math.cos(a) * nghieng, nz = Math.sin(a) * nghieng; int k = that ? 7 : 11;
        for (int i = 0; i < k; i++) { double t = (i + rd(0, 0.6)) / k; HieuUng.mauNhom(xem, new Location(l.getWorld(), l.getX() + nx * t + rd(-0.35, 0.35), l.getY() + cao * t, l.getZ() + nz * t + rd(-0.35, 0.35)), i % 3 == 0 ? 0xFFFFFF : kiem ? 0x9FE8FF : 0xB070FF, kiem && i < 3 ? 2.6f : 3.4f, 1, 0.05, cao / k / 3, 0.05); }
        Location d = l.clone().add(0, 0.4, 0); HieuUng.hatNhom(xem, d, "ELECTRIC_SPARK", 6, 0.8, 0.5, 0.8, 0.25); HieuUng.hatNhom(xem, d, kiem ? "CRIT" : "LARGE_SMOKE", 3, 0.6, 0.3, 0.6, 0.08); if (kiem) HieuUng.hatNhom(xem, d.add(0, 0.8, 0), "END_ROD", 2, 0.1, 0.9, 0.1, 0.02);
    }
    private int soVat(PhapTuong.Canh c) { return c.vat.size(); }

    /** Oanh tạc: nhiều đợt nối nhau, đợt lẻ theo vành, đợt chẵn theo lưới, đợt ba theo xoắn ốc; mỗi đợt còn giáng riêng lên từng kẻ địch. */
    void loiKiem(Player p, Location tam, double R, double luc, int dot, int moiDot) {
        Location g = tam.clone(); g.setYaw(0); g.setPitch(0); final int cach = 14, dai = dot * cach + 30, kiemMax = 18; mo++; List<Player>[] nx = new List[]{List.of()}; List<LivingEntity>[] bia = new List[]{List.of()};
        boolean pha = CanBang.co("loi-kiem.pha-khoi", false); double cao = 38; double nhanDich = 1.0 / Math.max(1, dot) * 1.6;
        PhapTuong.Canh k = pt.dien(p, null, dai, c -> {
            if (c.t % 10 == 0) nx[0] = xem(g, R);
            if (c.t == 0) { for (int i = 0; i < kiemMax; i++) c.vat(i % 3 == 0 ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD, g, 0x9FE8FF); tieng(nx[0], g, "entity.lightning_bolt.thunder", "entity.wither.spawn", R); }
            if (c.t % 20 == 0) pl.moiTruong.toiTroi(g, R + 40, 45);
            double mo1 = ham(c.doan(0, 16)), tan = 1 - c.doan(dai - 14, dai), m = mat() * tan;
            if (c.t % 3 == 0) tranTroi(nx[0], g, R * mo1, cao, c.t, 0xB070FF, 0x9FE8FF, m);
            int t = c.t - 12, d = Math.floorDiv(t, cach), n = Math.floorMod(t, cach); if (t < 0 || d >= dot) return;
            if (n == 0) { bia[0] = dich(p, g, R, 60); tieng(nx[0], o(g, rd(0, R * 0.7), rd(0, PI2), g.getY()), "item.trident.thunder", "entity.lightning_bolt.thunder", R); }
            int moi = (int) Math.ceil(moiDot * Math.min(1, m + 0.15) / cach);
            for (int i = 0; i < moi; i++) {
                double s = (n * moi + i + rd(0, 1)) / (moi * cach), a, r;
                if (d % 3 == 0) { int v = 1 + (n * moi + i) % 5; r = R * v / 5; a = s * PI2 * 5 + d; } // vành
                else if (d % 3 == 1) { double x = rd(-1, 1), z = -1 + 2 * s; r = R * Math.min(1, Math.hypot(x, z)); a = Math.atan2(z, x); } // lưới quét ngang
                else { r = R * Math.sqrt(s); a = s * PI2 * 7 + d; } // xoắn ốc
                r = Math.max(1, Math.min(R, r + rd(-R / 14, R / 14))); a += rd(-0.08, 0.08); Location l = o(g, r, a, dat(g, r, a)); tia(nx[0], l, cao, i % 2 == 0, i == 0 && n % 3 == 0, i % 3 == 0 ? 14 : 2);
                if (pha && i == 0 && n % 5 == 0 && !pl.khongGian.trongVungBaoVe(l)) l.getWorld().createExplosion(l, 1.8f, false, true, p);
            }
            if (n % 2 == 0) { int i = (d * cach + n) / 2 % Math.max(1, soVat(c)); List<LivingEntity> b = bia[0]; double a = rd(0, PI2), r = R * Math.sqrt(rd(0, 1)) * 0.5; Location l = b.isEmpty() ? o(g, r, a, dat(g, r, a)) : b.get(i % b.size()).getLocation(); c.vat.get(i).dat(cong(l, rd(-1, 1), 1.6, rd(-1, 1)), new org.joml.Quaternionf().rotateZ((float) (Math.PI + rd(-0.35, 0.35))), 2.4, 4.6, 2.4); }
            for (int i = n; i < bia[0].size(); i += cach) { // mỗi địch đúng một nhát mỗi đợt, rải đều theo tick
                LivingEntity e = bia[0].get(i); if (!e.isValid() || e.isDead()) continue; Location l = e.getLocation(); tia(nx[0], l, cao, true, n % 4 == 0, 6); c.danh(e, luc * nhanDich); e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 20, 1, false, false, false)); if (i < cach) tieng(nx[0], l, "item.trident.hit_ground", "entity.lightning_bolt.impact", R);
            }
        }); khiKet(k);
    }
    private void khiKet(PhapTuong.Canh c) { Runnable cu = c.khiKet; c.khiKet = () -> { mo = Math.max(0, mo - 1); if (cu != null) cu.run(); }; }

    /** Trận đồ trên trời và trên đất: ba vành, tám tia nối, hai hoa văn sáu cánh quay ngược nhau. */
    void tranTroi(List<Player> xem, Location g, double R, double cao, int t, int m1, int m2, double m) {
        if (R < 2 || m <= 0) return; int k = (int) Math.max(10, 34 * m); float co = R > 60 ? 4f : 2.8f;
        for (int v = 1; v <= 3; v++) { double r = R * v / 3, q = t * 0.02 * (v % 2 == 0 ? -1 : 1); for (int i = 0; i < k; i++) { double a = q + (i + rd(0, 1)) * PI2 / k; HieuUng.mauNhom(xem, o(g, r, a, g.getY() + cao + v * 2), v == 2 ? m2 : m1, co, 2, r * PI2 / k / 5, 0.1, r * PI2 / k / 5); if (i % 2 == 0) HieuUng.mauNhom(xem, o(g, r, a, dat(g, r, a) + 0.4), v == 2 ? m1 : m2, co * 0.7f, 2, r * PI2 / k / 5, 0.1, r * PI2 / k / 5); } }
        for (int i = 0; i < k; i++) { double a = rd(0, PI2), r = R * Math.abs(Math.cos(3 * a)); HieuUng.mauNhom(xem, o(g, r, a + t * 0.015, g.getY() + cao + 1), m2, co * 0.8f, 1, 0.3, 0.1, 0.3); int c = i % 8; HieuUng.mauNhom(xem, o(g, R * rd(0.05, 1), c * PI2 / 8 + t * 0.02, g.getY() + cao), m1, co * 0.6f, 1, 0.2, 0.1, 0.2); }
    }

    // ==================== ĐẠI CẢNH THẦN THÔNG ====================
    /** kieu: SET mưa sét, KIEM mưa kiếm quang, LUA hỏa trụ, DA sóng đất, SAO cột sao. Ba dư chấn, mỗi dư chấn ăn phan lần sát thương gốc. */
    void thanThong(Player p, Location tam, double R, String kieu, int m1, int m2, double luc, double phan, int huong) {
        Location g = PhapThuat.san(tam); mo++; int dai = 84; List<Player>[] nx = new List[]{List.of()}; int[] song = {10, 28, 46}; double[] rs = {0, 0, 0}; List<Set<UUID>> an = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
        PhapTuong.Canh k = pt.dien(p, null, dai, c -> {
            if (c.t % 10 == 0) nx[0] = xem(g, R); double m = mat() * (1 - c.doan(dai - 16, dai)); List<Player> x = nx[0];
            if (c.t == 0) { tieng(x, g, "block.beacon.activate", "entity.ender_dragon.growl", R); pl.moiTruong.toiTroi(g, R + 30, 90); }
            if (c.t % 3 == 0) tranTroi(x, g, R * ham(c.doan(0, 18)), 30, c.t, m1, m2, m * 0.8);
            if (c.t % 2 == 0) for (int i = 0; i < 9; i++) HieuUng.mauNhom(x, cong(g, 0, i * 5 + rd(0, 5), 0), i % 2 == 0 ? m1 : m2, 4f, 3, 0.9 + i * 0.05, 1.6, 0.9 + i * 0.05); // cột sáng trung tâm
            if (c.t % 4 == 0) for (int i = 0; i < 8; i++) { double a = i * PI2 / 8 + c.t * 0.012; Location l = o(g, R * 0.62, a, dat(g, R * 0.62, a)); for (int j = 0; j < 5; j++) HieuUng.mauNhom(x, cong(l, 0, j * 5 + rd(0, 5), 0), m2, 3.4f, 1, 0.3, 1.4, 0.3); }
            int so = (int) Math.ceil(3 * m); if (c.t > 8 && c.t < dai - 14) for (int i = 0; i < so; i++) {
                double a = rd(0, PI2), r = R * Math.sqrt(rd(0, 1)); Location l = o(g, r, a, dat(g, r, a));
                switch (kieu) {
                    case "SET" -> tia(x, l, 34, false, i == 0 && c.t % 4 == 0, 5);
                    case "KIEM" -> tia(x, l, 26, true, false, 9);
                    case "LUA" -> { for (int j = 0; j < 6; j++) HieuUng.mauNhom(x, cong(l, 0, j * 1.6, 0), j < 3 ? m2 : m1, 3.6f, 2, 0.5, 0.6, 0.5); HieuUng.hatNhom(x, l, "FLAME", 12, 0.6, 2.2, 0.6, 0.06); HieuUng.hatNhom(x, l, "LAVA", 3, 0.4, 0.4, 0.4, 0); }
                    case "DA" -> { HieuUng.hatNhom(x, l, "CAMPFIRE_COSY_SMOKE", 3, 1, 0.4, 1, 0.03); HieuUng.hatNhom(x, l, "EXPLOSION_LARGE", 1, 0.4, 0.2, 0.4, 0); HieuUng.mauNhom(x, cong(l, 0, 1.5, 0), m1, 4f, 4, 0.9, 1.4, 0.9); }
                    default -> { for (int j = 0; j < 8; j++) HieuUng.mauNhom(x, cong(l, 0, j * 3, 0), j % 2 == 0 ? m1 : m2, 3f, 1, 0.1, 1, 0.1); HieuUng.hatNhom(x, l, "END_ROD", 6, 0.4, 1, 0.4, 0.08); }
                }
            }
            for (int s = 0; s < 3; s++) { // ba sóng xung kích lan tròn trên mặt đất
                int t = c.t - song[s]; if (t < 0 || t > 22) continue; double cu = rs[s]; rs[s] = R * ham(t / 22.0); int q = (int) Math.max(16, 48 * m);
                if (t == 0) { tieng(x, g, "entity.generic.explode", "entity.lightning_bolt.thunder", R); HieuUng.hatNhom(x, cong(g, 0, 1.5, 0), "FLASH", 1, 0, 0, 0, 0); HieuUng.hatNhom(x, cong(g, 0, 1, 0), "EXPLOSION_EMITTER", 2, 3, 0.5, 3, 0); }
                for (int i = 0; i < q; i++) { double a = (i + rd(0, 1)) * PI2 / q; Location l = o(g, rs[s], a, dat(g, rs[s], a)); HieuUng.mauNhom(x, cong(l, 0, 0.6, 0), i % 3 == 0 ? m2 : m1, 4f, 2, rs[s] / q * 1.6, 0.7, rs[s] / q * 1.6); if (i % 4 == 0) HieuUng.hatNhom(x, l, "CLOUD", 2, 0.8, 0.3, 0.8, 0.05); }
                if (t % 3 != 0 || !(phan > 0)) continue;
                for (LivingEntity e : dich(p, g, rs[s], 60)) { double d = Math.hypot(e.getLocation().getX() - g.getX(), e.getLocation().getZ() - g.getZ()); if (d < cu - R / 6 || !an.get(s).add(e.getUniqueId())) continue; c.danh(e, luc * phan); Vector v = e.getLocation().toVector().subtract(g.toVector()).setY(0); if (huong != 0 && v.lengthSquared() > 1) PhapThuat.day(e, v.normalize().multiply(0.7 * huong).setY(0.35)); }
            }
        }); khiKet(k);
    }
    /** Lớp đại cảnh ứng với từng thần thông, chỉ chạy đủ quy mô từ Trúc Cơ; Luyện Khí ra bản hư ảnh nhỏ. */
    void chieu(Player p, ThanThong t, Location ngam, NguoiChoi n, double luc) {
        double R = CanBang.so("dai-canh." + (n.canhGioi >= 2 ? "truc-co" : "luyen-khi"), n.canhGioi >= 2 ? 80 : 30), ph = CanBang.so("dai-canh.du-chan", 0.22);
        switch (t) {
            case THIEN_PHAT_LOI -> thanThong(p, ngam, R * 0.6, "SET", 0xB060FF, 0xE8D8FF, luc, ph, 0);
            case KIEM_VUC_PHONG_THIEN -> thanThong(p, p.getLocation(), R, "KIEM", 0x80D8FF, 0xFFFFFF, luc, ph, -1);
            case BAN_CO_KAI_THIEN -> thanThong(p, ngam, R, "DA", 0xFFBE3C, 0xFFF0C0, luc, ph, 1);
            case HUYET_MA_PHUONG_HOANG -> thanThong(p, ngam, R * 0.75, "LUA", 0xFF2828, 0xFFB040, luc, ph, 1);
            case NGU_HANH_DIET_THE -> thanThong(p, ngam, R * 1.25, "SAO", 0xFFDC50, 0x60E0FF, luc, ph, -1);
            default -> { }
        }
    }
}
