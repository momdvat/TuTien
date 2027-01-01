package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Chiêu của pháp khí công pháp (v1.24.0). Mỗi món khai một mẫu gồm kiểu chiêu, hai màu và loại hạt, nên thêm món mới chỉ cần thêm một dòng ở PhapKhi.Loai.
 * Mỗi cảnh dùng nhiều nhất ba vật hiển thị (chính món đó phóng to), còn lại là hạt, sét và âm thanh của Minecraft.
 */
final class ChieuCongPhap {
    enum Kieu {
        PHI("Phóng 3 đạo linh quang xuyên địch hết tầm nhìn", 6), MUA("Linh quang trút như mưa xuống vùng đang ngắm", 12), MUA_LOI("Mưa thiên lôi giáng dồn dập xuống vùng đang ngắm", 14),
        OANH("Lôi kiếm oanh tạc nhiều đợt phủ kín vùng đang ngắm", 30), TRAN("Mở trận ở chỗ ngắm, giữ chân địch và gây sát thương theo nhịp", 25), SONG("Ba lớp sóng xung kích quanh thân đẩy lùi kẻ địch", 8),
        HO("Hộ thể giảm sát thương, vòng sáng quanh thân chấn địch áp sát", 45), HUT("Rút khí huyết địch ở vùng ngắm về hồi máu cho mình", 10), HOI("Hồi máu và linh lực, tẩy hiệu ứng xấu", 25),
        GIANG("Hư ảnh khổng lồ giáng từ trời, chấn nát mặt đất", 10), LOI("Thiên lôi nhảy qua nhiều kẻ địch", 7);
        final String moTa; final int hoi; Kieu(String m, int h) { moTa = m; hoi = h; }
        boolean hoTro() { return this == HO || this == HOI; }
    }
    record Mau(String ten1, Kieu k1, String ten2, Kieu k2, int m1, int m2, String hat, String nguHanh, String khiChat) {}

    private final TuTienPlugin pl; private final PhapTuong pt;
    ChieuCongPhap(TuTienPlugin pl) { this.pl = pl; pt = pl.phapThuat.pt; }

    private static final double PI2 = Math.PI * 2;
    private static void hieu(LivingEntity e, PotionEffectType t, int tick, int cap) { e.addPotionEffect(new PotionEffect(t, tick, cap, false, true, false)); }
    private static double rd(double a, double b) { return PhapThuat.rd(a, b); }

    boolean dung(Player p, PhapKhi.Loai l, int k, double luc) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); Mau m = l.mau; Kieu kieu = k == 2 ? m.k2 : m.k1; if (n == null || kieu == null) return false;
        String ten = k == 2 ? m.ten2 : m.ten1; int cg = Math.max(1, Math.min(5, n.canhGioi)); boolean lon = l.cg >= 2;
        switch (kieu) {
            case PHI -> phi(p, l, luc * 0.55, lon);
            case MUA -> mua(p, l, luc * 0.42, (lon ? 14 : 8) + 2 * cg, false);
            case MUA_LOI -> mua(p, l, luc * 0.42, (lon ? 16 : 9) + 2 * cg, true);
            case OANH -> pl.daiCanh.loiKiem(p, PhapThuat.san(pl.phapThuat.ngam(p, 40)), 50 + 6 * cg, luc * 0.9, 5, 70);
            case TRAN -> tran(p, l, ten, luc * 0.16, (lon ? 11 : 7) + 1.5 * cg, CanBang.phapBao(n, 1) * 0.4);
            case SONG -> song(p, l, luc * 0.6, (lon ? 14 : 9) + 2 * cg);
            case HO -> ho(p, n, l, ten, luc * 0.12, lon ? 0.45 : 0.32);
            case HUT -> hut(p, l, luc * 0.28, (lon ? 11 : 7) + cg);
            case HOI -> { double max = pl.mauToiDa(p), ll = pl.luat.chiSoTong(p, n).linhLuc(); if (p.getHealth() >= max && n.linhLuc >= ll) { pl.thanhNho(p, "&7Khí huyết và linh lực đều đang đầy."); return false; } hoi(p, n, l, lon ? 0.35 : 0.22); }
            case GIANG -> giang(p, l, luc * 1.35, (lon ? 11 : 7) + 1.5 * cg);
            case LOI -> loi(p, l, luc * 0.8, lon ? 9 : 5);
        }
        return true;
    }

    /** Ba đạo linh quang bay thẳng, xuyên địch, hai đạo bên xoắn quanh đạo giữa. */
    private void phi(Player p, PhapKhi.Loai l, double luc, boolean lon) {
        Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize(), ph = phai(h); double tam = CanBang.tamPhep(pl, p); RayTraceResult r = p.getWorld().rayTraceBlocks(m, h, tam, FluidCollisionMode.NEVER, true);
        double xa = r == null ? tam : Math.max(3, r.getHitPosition().distance(m.toVector())), toc = Math.max(3.2, xa / 24); int bay = (int) Math.ceil(xa / toc); Map<UUID, Integer> da = new HashMap<>();
        pt.dien(p, null, bay + 10, c -> {
            if (c.t == 0) { c.vat(l.mat, m, l.mau.m1); c.tieng(m, "item.trident.throw", 1.2, 1.3); c.tieng(m, "entity.player.attack.sweep", 1.1, 0.7); }
            double cu = Math.max(0, (c.t - 1) * toc), s = Math.min(xa, c.t * toc); if (c.t > bay) { c.vat.get(0).an(m); return; }
            Location g = cong(m, h, s); c.vat.get(0).dat(g, doc(h).rotateY(c.t * 0.5f), 1.7, 2.2, 1.7);
            for (double d = cu; d < s; d += 0.55) for (int i = 0; i < 3; i++) { double a = d * 0.55 + i * PI2 / 3, w = i == 0 ? 0 : 0.9; mau(cong(cong(m, h, d), ph, Math.cos(a) * w).add(0, Math.sin(a) * w, 0), i == 0 ? l.mau.m2 : l.mau.m1, i == 0 ? 1.8f : 1.5f); }
            HieuUng.hat(g, l.mau.hat, 4, 0.25, 0.25, 0.25, 0.03);
            double be = CanBang.beRong(1.1, s); for (Entity e : p.getWorld().getNearbyEntities(cong(m, h, (cu + s) / 2), toc / 2 + 3, toc / 2 + 3, toc / 2 + 3)) {
                if (!pl.thiTrien.trung(p, e) || da.getOrDefault(e.getUniqueId(), 0) >= 1 || e.getBoundingBox().expand(be).rayTrace(m.toVector(), h, s + 0.5) == null) continue;
                da.put(e.getUniqueId(), 1); LivingEntity x = (LivingEntity) e; for (int i = 0; i < 2; i++) c.danh(x, luc); HieuUng.hat(cong(x.getLocation(), 0, 1, 0), "SWEEP_ATTACK", 2, 0.3, 0.3, 0.3, 0); PhapThuat.day(x, h.clone().multiply(0.4).setY(0.15)); hau(l, x);
            }
            if (c.t == bay) { cau(g, lon ? 3 : 2, l.mau.m1, 2.2f, 30, 0); c.tieng(g, "entity.generic.explode", 0.8, 1.5); }
        });
    }
    /** Dư kình theo hệ của món. */
    private void hau(PhapKhi.Loai l, LivingEntity e) {
        switch (l.bo) { case PHUONG, TAOHOA -> e.setFireTicks(Math.max(e.getFireTicks(), 80)); case HON, MA -> hieu(e, PotionEffectType.WITHER, 50, 0); case TRUNG -> hieu(e, PotionEffectType.POISON, 60, 0); case DAO, TINH, LUANHOI, CUUDAO -> hieu(e, PotionEffectType.SLOW, 50, 1); case HUYET -> hieu(e, PotionEffectType.WEAKNESS, 60, 0); default -> { } }
    }

    private void mua(Player p, PhapKhi.Loai l, double luc, double R, boolean set) {
        Location g = PhapThuat.san(pl.phapThuat.ngam(p, 40));
        pt.dien(p, null, 74, c -> {
            if (c.t == 0) { for (int i = 0; i < 3; i++) c.vat(l.mat, g, l.mau.m1); c.tieng(g, "block.beacon.activate", 2, 0.7); if (set) pl.moiTruong.toiTroi(g, R + 24, 80); }
            double mo = ham(c.doan(0, 14)), tan = 1 - c.doan(64, 74);
            if (c.t % 2 == 0) { tranDo(cong(g, 0, 16, 0), R * mo, 8, c.t * 0.04, l.mau.m1, l.mau.m2); vong(cong(g, 0, 0.15, 0), R * mo, l.mau.m1, 1.6f, (int) (R * 4), -c.t * 0.03); }
            if (c.t < 12 || c.t > 64) { for (Vat v : c.vat) v.an(g); return; }
            for (int i = 0; i < 6; i++) { Location d = PhapThuat.san(cong(tron(g, R * Math.sqrt(rd(0, 1)), rd(0, PI2), 0), 0, 2, 0)); if (set && i == 0 && c.t % 3 == 0) d.getWorld().strikeLightningEffect(d); double y = 16 * (1 - (c.t % 4) / 4.0); for (int j = 0; j < 5; j++) mau(cong(d, 0, y * j / 5 + rd(0, 1), 0), j % 2 == 0 ? l.mau.m1 : l.mau.m2, 2f); HieuUng.hat(d, l.mau.hat, 3, 0.3, 0.3, 0.3, 0.04); }
            for (int i = 0; i < 3; i++) { double q = ((c.t + i * 4) % 12) / 12.0; Location d = tron(g, R * 0.6, i * PI2 / 3 + (c.t + i * 4) / 12, 15 * (1 - vut(q)) + 1); c.vat.get(i).dat(d, new Quaternionf().rotateZ((float) Math.PI), 3 * tan, 3.6 * tan, 3 * tan); }
            if (c.t % 10 == 4) { c.trung(g, R, luc, false, e -> { doanThang(cong(e.getLocation(), 0, 14, 0), e.getLocation(), l.mau.m2, 1.8f, 0.7); hau(l, e); }); c.tieng(g, set ? "entity.lightning_bolt.impact" : "item.trident.hit_ground", 1.4, rd(0.8, 1.2)); }
        });
    }

    private void tran(Player p, PhapKhi.Loai l, String ten, double luc, double R, double giay) {
        Location g = PhapThuat.san(pl.phapThuat.ngam(p, 32)); int dai = (int) Math.max(120, giay * 20); pl.hieuLuc.dat(p, "TRAN_" + l.name(), "&f" + ten, HieuLuc.Loai.PHAP_BAO, dai / 20.0, l.mau.m1, null, null); boolean ta = l.phe == PhePhai.TA_DAO;
        pt.dien(p, null, dai, c -> {
            if (c.t == 0) { c.vat(l.mat, g, l.mau.m1); c.tieng(g, "block.beacon.activate", 1.6, ta ? 0.5 : 1.1); c.tieng(g, ta ? "entity.wither.ambient" : "block.bell.resonate", 1.2, 0.7); }
            double mo = ham(c.doan(0, 16)) * (1 - em(c.doan(dai - 12, dai))); c.vat.get(0).dat(cong(g, 0, 3.6 + Math.sin(c.t * 0.08) * 0.4, 0), quayY(c.t * 0.07), 3.2 * mo);
            if (c.t % 3 == 0) { tranDo(cong(g, 0, 0.12, 0), R * mo, 8, c.t * 0.02, l.mau.m1, l.mau.m2); for (int i = 0; i < 10; i++) { double a = i * PI2 / 10 + c.t * 0.02; mau(tron(g, R * mo, a, rd(0, 5)), i % 2 == 0 ? l.mau.m1 : l.mau.m2, 2f); } HieuUng.hat(tron(g, R * rd(0, 1), rd(0, PI2), 0.6), l.mau.hat, 4, 0.5, 0.6, 0.5, 0.03); }
            if (c.t >= 16 && c.t % 20 == 0) { c.trung(g, R, luc, false, e -> { hieu(e, PotionEffectType.SLOW, 30, 1); if (e.getLocation().distanceSquared(g) > 9) PhapThuat.keo(e, g, 0.35); doanThang(cong(g, 0, 3.6, 0), cong(e.getLocation(), 0, 1, 0), l.mau.m2, 1.3f, 0.7); hau(l, e); }); c.tieng(g, ta ? "entity.vex.charge" : "block.amethyst_block.chime", 1.2, 0.7); }
        });
    }

    private void song(Player p, PhapKhi.Loai l, double luc, double R) {
        Location g = PhapThuat.san(p.getLocation()); List<Set<UUID>> da = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
        pt.dien(p, null, 40, c -> {
            if (c.t == 0) { c.vat(l.mat, g, l.mau.m1); c.tieng(g, "entity.generic.explode", 1.2, 0.6); }
            c.vat.get(0).dat(cong(g, 0, 3.4, 0), quayY(c.t * 0.3), 3.4 * em(c.doan(0, 8)) * (1 - em(c.doan(30, 40))));
            for (int s = 0; s < 3; s++) { double q = c.doan(s * 9 + 2, s * 9 + 18); if (q <= 0 || q >= 1) continue; double r = R * ham(q); for (int j = 0; j < 3; j++) vong(cong(g, 0, 0.3 + j * 0.7, 0), Math.max(0.3, r - j * 0.5), j == 1 ? l.mau.m2 : l.mau.m1, 2.4f, (int) (18 + r * 4), c.t * 0.05); if (c.t == s * 9 + 3) c.tieng(g, "block.bell.use", 1.5, 0.6 + s * 0.15);
                Set<UUID> d = da.get(s); for (LivingEntity e : pl.thiTrien.quanh(p, g, r, x -> !d.contains(x.getUniqueId()))) { d.add(e.getUniqueId()); c.danh(e, luc); hieu(e, PotionEffectType.SLOW, 40, 1); hau(l, e); Vector v = e.getLocation().toVector().subtract(g.toVector()).setY(0); PhapThuat.day(e, (v.lengthSquared() < 0.01 ? new Vector(0, 0, 0) : v.normalize().multiply(0.7)).setY(0.35)); } }
        });
    }

    private void ho(Player p, NguoiChoi n, PhapKhi.Loai l, String ten, double luc, double giam) {
        String ma = "PK_" + l.name(); boolean cu = pl.hieuLuc.con(p.getUniqueId(), ma); pl.hieuLuc.hoThe(p, n, ma, (l.phe == PhePhai.TA_DAO ? "&5" : "&e") + ten, giam, CanBang.phapBao(n, 1), l.mau.m1, l.mau.hat); if (cu) return;
        pt.dien(p, null, 20 * 95, c -> {
            Location g = p.getLocation(); if (!pl.hieuLuc.con(p.getUniqueId(), ma)) { c.ket(); return; } if (c.t == 0) { for (int i = 0; i < 2; i++) c.vat(l.mat, g, l.mau.m1); c.tieng(g, "block.beacon.power_select", 1.2, 0.8); }
            double k = ham(c.doan(0, 12)); for (int i = 0; i < 2; i++) { double a = c.t * 0.12 + i * Math.PI; c.vat.get(i).dat(tron(g, 1.9, a, 1.2 + Math.sin(c.t * 0.1 + i) * 0.2), quayY(Math.PI / 2 - a), 0.9 * k); }
            if (c.t % 20 == 10) { int x = c.trung(g, 4.5, luc, false, e -> { Vector v = e.getLocation().toVector().subtract(g.toVector()).setY(0); if (v.lengthSquared() > 0.01) PhapThuat.day(e, v.normalize().multiply(0.45).setY(0.2)); }); if (x > 0) { vong(cong(g, 0, 0.9, 0), 4, l.mau.m2, 1.8f, 36, 0); c.tieng(g, "block.amethyst_block.hit", 1, 1.2); } }
        });
    }

    private void hut(Player p, PhapKhi.Loai l, double luc, double R) {
        Location g = PhapThuat.san(pl.phapThuat.ngam(p, 32));
        pt.dien(p, null, 62, c -> {
            Location ta = cong(p.getLocation(), 0, 1.2, 0); if (c.t == 0) { c.vat(l.mat, g, l.mau.m1); c.tieng(g, "entity.wither.ambient", 1.1, 0.6); }
            double mo = ham(c.doan(0, 12)) * (1 - em(c.doan(52, 62))); c.vat.get(0).dat(cong(g, 0, 3.5, 0), quayY(-c.t * 0.15), 3 * mo);
            if (c.t % 2 == 0) { vong(cong(g, 0, 0.2, 0), R * mo, l.mau.m1, 1.8f, (int) (R * 4), c.t * 0.05); for (int i = 0; i < 12; i++) { double q = (c.t * 0.05 + i / 12.0) % 1; mau(tron(g, R * (1 - q) * mo, i * PI2 / 12 + q * 5, 0.3 + q * 3), i % 2 == 0 ? l.mau.m1 : l.mau.m2, 1.7f); } }
            if (c.t % 10 != 9 || c.t > 52) return; double[] hoi = {0};
            c.trung(g, R, luc, false, e -> { hoi[0] += 0.012; hau(l, e); Location d = cong(e.getLocation(), 0, 1, 0); for (int i = 0; i < 10; i++) mau(noi(d, ta, i / 10.0).add(0, Math.sin(i / 10.0 * Math.PI) * 1.4, 0), l.mau.m1, 1.6f); PhapThuat.keo(e, g, 0.3); });
            if (hoi[0] > 0 && !p.isDead()) { p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + pl.mauToiDa(p) * Math.min(0.05, hoi[0]))); c.tieng(ta, "entity.generic.drink", 0.8, 0.7); }
        });
    }

    private void hoi(Player p, NguoiChoi n, PhapKhi.Loai l, double phan) {
        for (PotionEffectType t : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOW, PotionEffectType.WEAKNESS, PotionEffectType.BLINDNESS}) p.removePotionEffect(t); p.setFireTicks(0);
        pt.dien(p, null, 82, c -> { // năm nhịp, đánh dồn vẫn có thể hạ được chứ không hồi tức thì
            Location g = p.getLocation(); if (c.t == 0) { c.vat(l.mat, g, l.mau.m1); c.tieng(g, "block.beacon.activate", 1.1, 1.5); } c.vat.get(0).dat(cong(g, 0, 2.9, 0), quayY(c.t * 0.1), 1.3 * em(c.doan(0, 10)) * (1 - em(c.doan(72, 82))));
            if (c.t % 2 == 0) for (int i = 0; i < 6; i++) mau(tron(g, 1.4, c.t * 0.15 + i * PI2 / 6, (c.t % 20) * 0.12), i % 2 == 0 ? l.mau.m1 : l.mau.m2, 1.5f);
            if (c.t % 20 == 1 && !p.isDead()) { double ll = pl.luat.chiSoTong(p, n).linhLuc(); p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + pl.mauToiDa(p) * phan / 5)); n.linhLuc = Math.min(ll, n.linhLuc + ll * phan / 5); HieuUng.hat(cong(g, 0, 1.4, 0), "HEART", 3, 0.4, 0.3, 0.4, 0); }
        });
    }

    private void giang(Player p, PhapKhi.Loai l, double luc, double R) {
        Location g = PhapThuat.san(pl.phapThuat.ngam(p, 40));
        pt.dien(p, null, 52, c -> {
            if (c.t == 0) { c.vat(l.mat, cong(g, 0, 24, 0), l.mau.m1); c.tieng(g, "entity.ender_dragon.growl", 1.2, 0.7); }
            double xuong = vut(c.doan(12, 20)), co = R * 0.95 * ham(c.doan(0, 12)) * (1 - em(c.doan(40, 52))); c.vat.get(0).dat(cong(g, 0, 24 - 24 * xuong + co * 0.42, 0), quayY(c.t < 20 ? c.t * 0.08 : 1.6), co);
            if (c.t < 20 && c.t % 2 == 0) { tranDo(cong(g, 0, 0.15, 0), R * ham(c.doan(0, 14)), 8, c.t * 0.05, l.mau.m1, l.mau.m2); for (int i = 0; i < 8; i++) mau(cong(g, rd(-1, 1), rd(0, 20), rd(-1, 1)), l.mau.m2, 2f); }
            if (c.t == 20) { c.trung(g, R, luc, false, e -> { PhapThuat.day(e, new Vector(0, 0.6, 0)); hieu(e, PotionEffectType.SLOW, 60, 3); hau(l, e); }); c.tieng(g, "block.anvil.land", 1.6, 0.5); c.tieng(g, "entity.generic.explode", 1.8, 0.6); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_EMITTER", 2, 2, 0.4, 2, 0); HieuUng.hat(cong(g, 0, 1, 0), l.mau.hat, 50, R * 0.35, 0.8, R * 0.35, 0.1); }
            if (c.t >= 20 && c.t < 34) { PhapThuat.song(g, R * ham(c.doan(20, 34)), l.mau.m1, 2.6f); PhapThuat.song(g, R * 0.6 * ham(c.doan(20, 34)), l.mau.m2, 2.2f); }
        });
    }

    private void loi(Player p, PhapKhi.Loai l, double luc, int max) {
        Location g = pl.phapThuat.ngam(p, 32); Set<UUID> da = new HashSet<>(); Location[] tu = {cong(p.getEyeLocation(), p.getEyeLocation().getDirection(), 1)};
        pt.dien(p, null, max * 3 + 8, c -> {
            if (c.t == 0) c.tieng(tu[0], "item.trident.thunder", 1, 1.5); if (c.t % 3 != 1 || da.size() >= max) return;
            List<LivingEntity> ds = pl.thiTrien.quanh(p, da.isEmpty() ? g : tu[0], da.isEmpty() ? 5 : 11, x -> !da.contains(x.getUniqueId()));
            if (ds.isEmpty()) { if (da.isEmpty() && c.t == 1) { doanThang(tu[0], g, l.mau.m1, 1.8f, 0.5); g.getWorld().strikeLightningEffect(PhapThuat.san(g)); } return; }
            LivingEntity e = ds.get(0); da.add(e.getUniqueId()); Location d = cong(e.getLocation(), 0, 1, 0); Location cu = tu[0]; int n = Math.max(3, (int) (cu.distance(d) / 1.6)); Location q = cu;
            for (int i = 1; i <= n; i++) { Location x = i == n ? d : noi(cu, d, i / (double) n).add(rd(-0.6, 0.6), rd(-0.5, 0.5), rd(-0.6, 0.6)); doanThang(q, x, i % 2 == 0 ? l.mau.m1 : l.mau.m2, 1.7f, 0.35); q = x; }
            e.getWorld().strikeLightningEffect(e.getLocation()); c.danh(e, luc * Math.pow(0.9, da.size() - 1)); HieuUng.hat(d, "ELECTRIC_SPARK", 14, 0.4, 0.6, 0.4, 0.15); tu[0] = d;
        });
    }
}
