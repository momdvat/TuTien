package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.IntToDoubleFunction;

import vn.devducthangtech.tutien.PhapTuong.Canh;
import static vn.devducthangtech.tutien.PhapTuong.*;
import static vn.devducthangtech.tutien.MoiTruongChieu.He;

/** Chiêu của pháp bảo và 7 pháp khí làm lại (v1.20.0). luc là sát thương thực của một nhịp, đã nhân hệ số trong bảng chiêu. */
final class ChieuPhapBao {
    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl; private final PhapTuong pt; private final Random r = new Random(); private boolean dangPhan;
    ChieuPhapBao(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; }

    // ==================== đồ nghề ====================
    private int cg(Player p) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); return n == null ? 1 : Math.max(1, n.canhGioi); }
    private int muc(Player p) { return Math.max(0, Math.min(3, cg(p) - 1)); }
    private static List<Phan> mo(Canh c, String ma, Location l) { return MoHinh.dung(ma, (m, s) -> c.vat(m, l, s)); }
    private static void hieu(LivingEntity e, PotionEffectType t, int tick, int cap) { e.addPotionEffect(new PotionEffect(t, tick, cap, false, true, false)); }
    /** Người chơi trúng thì tạm không ra chiêu được; quái thì suy yếu. */
    private void camLang(LivingEntity e, int ms) { if (e instanceof Player q) { NguoiChoi n = pl.kho.lay(q.getUniqueId()); long gio = System.currentTimeMillis(); if (n != null && gio - n.camLangDen > 5000) n.camLangDen = gio + ms; } else hieu(e, PotionEffectType.WEAKNESS, 60, 1); }
    private Location nham(Player p, double xa) {
        Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize();
        double dai = Math.max(xa, CanBang.tamPhep(pl, p)); RayTraceResult k = p.getWorld().rayTrace(m, h, dai, FluidCollisionMode.NEVER, true, CanBang.beRong(0.9, dai), e -> pl.thiTrien.trung(p, e));
        Location l = k == null ? cong(m, h, Math.min(dai, xa * 1.6)) : k.getHitEntity() != null ? k.getHitEntity().getLocation() : k.getHitPosition().toLocation(p.getWorld());
        return PhapThuat.san(l);
    }
    private LivingEntity dich(Player p, double xa) {
        Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize();
        double dai = Math.max(xa, CanBang.tamPhep(pl, p)); RayTraceResult k = p.getWorld().rayTrace(m, h, dai, FluidCollisionMode.NEVER, true, CanBang.beRong(1.2, dai), e -> pl.thiTrien.trung(p, e));
        if (k != null && k.getHitEntity() instanceof LivingEntity e) return e;
        return pl.thiTrien.quanh(p, p.getLocation(), xa, e -> h.dot(giua(e).toVector().subtract(m.toVector()).normalize()) > 0.75).stream().findFirst().orElse(null);
    }
    private static Location giua(LivingEntity e) { return e.getLocation().add(0, e.getHeight() * 0.55, 0); }
    private void hatTung(Player p, LivingEntity e, double ngang, double cao) { Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0); PhapThuat.day(e, (v.lengthSquared() < 0.01 ? new Vector(0, 0, 0) : v.normalize().multiply(ngang)).setY(cao)); }
    private void hoi(Player p, double phan) { if (!p.isDead()) p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + pl.mauToiDa(p) * phan)); }
    private void hoiLl(Player p, NguoiChoi n, double phan) { double m = pl.luat.chiSoTong(p, n).linhLuc(); n.linhLuc = Math.min(m, n.linhLuc + m * phan); }
    private static void tay(Player p) { for (PotionEffectType x : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.BLINDNESS, PotionEffectType.WEAKNESS, PotionEffectType.SLOW, PotionEffectType.CONFUSION}) p.removePotionEffect(x); p.setFireTicks(0); }
    /** Hộ thể của pháp bảo, trả về số giây duy trì. */
    private double hoThe(Player p, NguoiChoi n, String ma, String ten, double giam, double cap, int rgb) { double s = CanBang.phapBao(n, 1 + cap); pl.hieuLuc.hoThe(p, n, ma, ten, giam, s, rgb, null); return s; }

    /** Phản đòn: chạy ở tick sau để không lồng vào phép tính sát thương đang dở, và đòn phản không bị phản lại. */
    void phanDon(Player p, NguoiChoi n, double x, EntityDamageEvent e) { phanDonTiLe(p, x, n.phanTiLe, e); }
    void phanDonTiLe(Player p, double x, double tiLe, EntityDamageEvent e) {
        if (dangPhan) return; Entity g = pl.thiTrien.nguoiDanh != null ? pl.thiTrien.nguoiDanh : e instanceof EntityDamageByEntityEvent b ? b.getDamager() instanceof Projectile j && j.getShooter() instanceof Entity s ? s : b.getDamager() : null;
        if (!(g instanceof LivingEntity k) || !pl.thiTrien.trung(p, k)) return;
        double thuc = Math.min(1, x / Math.max(1, pl.mauToiDa(p))) * pl.mauThucToiDa(p) * tiLe;
        Bukkit.getScheduler().runTask(pl, () -> { if (!p.isOnline() || !k.isValid() || k.isDead() || k.getWorld() != p.getWorld()) return; dangPhan = true; try { pl.thiTrien.danh(p, k, thuc); } finally { dangPhan = false; } doanThang(cong(p.getLocation(), 0, 1.2, 0), giua(k), 0xFFF0A0, 1.4f, 0.5); });
    }

    /** Bắn nhiều mô hình bay thẳng. goc(i) là độ lệch ngang; xuyen = trúng rồi vẫn bay tiếp. */
    private void ban(Player p, String ma, int n, int cach, double xa, double toc, IntToDoubleFunction goc, double co, double luc, boolean xuyen, boolean xoay, int rgb, String tieng, Consumer<LivingEntity> them) {
        xa = Math.min(CanBang.tamPhep(pl, p), xa * 3); toc = Math.max(toc * 1.7, xa / 26); banThang(p, ma, n, cach, xa, toc, goc, co, luc, xuyen, xoay, rgb, tieng, them);
    }
    private void banThang(Player p, String ma, int n, int cach, double xa, double toc, IntToDoubleFunction goc, double co, double luc, boolean xuyen, boolean xoay, int rgb, String tieng, Consumer<LivingEntity> them) {
        record Dan(List<Phan> b, Location o, Vector h, Set<UUID> da) {} List<Dan> ds = new ArrayList<>(); Set<Integer> xong = new HashSet<>(); int bay = (int) Math.ceil(xa / toc);
        pt.dien(p, null, n * cach + bay + 6, c -> {
            while (ds.size() < n && c.t >= ds.size() * cach) { int i = ds.size(); Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize().rotateAroundY(goc.applyAsDouble(i)); Location o = cong(cong(m, h, 1), 0, -0.2, 0); ds.add(new Dan(mo(c, ma, o), o, h, new HashSet<>())); c.tieng(m, tieng, 0.9, 1.2 + i * 0.07); }
            for (int i = 0; i < ds.size(); i++) {
                Dan d = ds.get(i); if (xong.contains(i)) continue; double s = (c.t - i * cach) * toc; Location l = cong(d.o, d.h, s);
                if (s > xa || l.getBlock().getType().isSolid()) { xong.add(i); ghep(d.b, l, new Quaternionf(), 0); HieuUng.hat(l, "CRIT", 10, 0.2, 0.2, 0.2, 0.2); continue; }
                ghep(d.b, l, xoay ? doc(new Vector(0, 1, 0)).rotateY(c.t * 1.1f).rotateX(0.25f) : doc(d.h).rotateY(c.t * 0.5f), co); mau(cong(l, d.h, -0.7), rgb, 1.7f); mau(cong(l, d.h, -1.4), rgb, 1.1f);
                for (LivingEntity e : pl.thiTrien.quanh(p, cong(l, 0, -0.9, 0), Math.max(1.9, toc * 0.75), x -> !d.da.contains(x.getUniqueId()))) {
                    d.da.add(e.getUniqueId()); c.danh(e, luc); if (them != null) them.accept(e); HieuUng.hat(giua(e), "SWEEP_ATTACK", 1, 0.2, 0.2, 0.2, 0); c.tieng(l, "item.trident.hit", 0.8, 1.4);
                    if (!xuyen) { xong.add(i); ghep(d.b, l, new Quaternionf(), 0); break; }
                }
            }
        });
    }
    /** Pháp tướng lớn rơi từ trời xuống g rồi chìm dần. */
    private void roi(Player p, String ma, Location g, double co, double cao, int treo, int giu, Consumer<Canh> khiCham) {
        List<Phan> b = new ArrayList<>(); double nen = co * 0.32;
        pt.dien(p, null, treo + 6 + giu, c -> {
            if (c.t == 0) { b.addAll(mo(c, ma, g)); c.tieng(g, "block.beacon.activate", 1.2, 0.6); }
            double hien = em(c.doan(0, 8)), xuong = vut(c.doan(treo, treo + 6)), tan = em(c.doan(treo + giu - 4, treo + 6 + giu)); Location l = cong(g, 0, nen + cao * (1 - xuong), 0);
            ghep(b, l, quayY(c.t < treo + 6 ? c.t * 0.12 : (treo + 6) * 0.12), co * hien * (1 - tan));
            if (c.t < treo + 6 && c.t % 2 == 0) tranDo(cong(g, 0, 0.15, 0), co * 0.62 * hien, 8, c.t * 0.06, MoHinh.mau(ma), 0xFFFFFF);
            if (c.t == treo + 6) { c.tieng(g, "block.anvil.land", 1.4, 0.5); c.tieng(g, "entity.generic.explode", 1.3, 0.6); HieuUng.hat(g, "EXPLOSION_LARGE", 6, co * 0.3, 0.4, co * 0.3, 0); khiCham.accept(c); }
        });
    }

    // ==================== 7 pháp khí làm lại ====================
    boolean phapKhi(Player p, PhapKhi.Loai l, int k, double luc) {
        switch (l) {
            case DOAT_MENH_TIEN -> { if (k == 2) { ban(p, "TIEU", 9, 0, 20, 1.5, i -> (i - 4) * 0.17, 1.0, luc, true, true, 0xD8E8FF, "entity.arrow.shoot", null); vongNo(p, 0xD8E8FF, 3); } else ban(p, "TIEU", 5, 3, 28, 1.9, i -> 0, 1.1, luc * 0.55, false, true, 0xD8E8FF, "entity.arrow.shoot", e -> HieuUng.hat(giua(e), "ELECTRIC_SPARK", 8, 0.3, 0.3, 0.3, 0.08)); }
            case XICH_HOA_TIEN -> xichHoa(p, luc);
            case BAT_QUAI_KINH -> batQuai(p, luc);
            case TRAM_TIEN_PHIEN -> tramTien(p, luc);
            case PHU_TRAN_CO -> coCam(p, luc);
            case HAN_BANG_THUONG -> hanBang(p, luc);
            case PHACH_HON_CHUNG -> hoiChuong(p, "PHACH_HON_CHUNG", nham(p, 18), 5.2, 10 + muc(p) * 0.7, luc * 0.55, true);
            default -> { return false; }
        }
        pl.phapBaoBay.phanUng(p, l.name(), null, l == PhapKhi.Loai.DOAT_MENH_TIEN ? 1.6 : 0, 40); pl.sieuPham.phapKhi(p, l, k, luc); return true;
    }
    private void vongNo(Player p, int rgb, double R) { Location g = p.getLocation(); pt.dien(p, null, 8, c -> vong(cong(g, 0, 1, 0), R * ham(c.doan(0, 8)), rgb, 1.8f, 30, 0)); }

    private void xichHoa(Player p, double luc) {
        Location o = cong(p.getEyeLocation(), 0, -0.3, 0); Vector h = o.getDirection().normalize(), a = phai(h); double L = 14 + muc(p) * 2; int N = 20; List<Vat> v = new ArrayList<>();
        pl.moiTruong.vet(p, p.getLocation(), h, L, 1.6, He.HOA, 4, 4);
        pt.dien(p, null, 34, c -> { // sóng roi chạy theo thời gian từ tay ra ngọn
            if (c.t == 0) { for (int i = 0; i < N; i++) v.add(c.vat(i % 3 == 0 ? Material.SHROOMLIGHT : i % 3 == 1 ? Material.MAGMA_BLOCK : Material.GILDED_BLACKSTONE, o, i % 5 == 0 ? 0xFF5010 : -1)); c.tieng(o, "entity.blaze.shoot", 1.2, 0.8); }
            double dai = L * ham(c.doan(0, 9)) * (1 - em(c.doan(26, 34))); Location cu = o;
            for (int i = 0; i < N; i++) {
                double s = (i + 1.0) / N, bien = (0.3 + 2.4 * s) * Math.sin(s * 7 - c.t * 0.55); Location l = cong(cong(cong(o, h, dai * s), a, bien), 0, 0.7 * s * Math.cos(s * 5 - c.t * 0.4), 0);
                PhapThuat.khuc(v.get(i), cu, l, 0.42 - 0.2 * s); if (i % 2 == 0) HieuUng.hat(l, "FLAME", 2, 0.1, 0.1, 0.1, 0.02); cu = l;
                if (c.t >= 3 && c.t <= 26 && i % 3 == 0) c.trung(cong(l, 0, -0.9, 0), 2.1, luc * 0.8, true, e -> { e.setFireTicks(100); PhapThuat.keo(e, p.getLocation(), 0.65); });
            }
            if (c.t == 5 || c.t == 14) c.tieng(cu, "entity.firework_rocket.blast", 1, 0.6);
            if (c.t == 24) { Location no = PhapThuat.san(cu); pl.moiTruong.canh(p, He.HOA, no, 5 + muc(p) * 2, cg(p), luc * 1.6, 0); c.tieng(no, "entity.generic.explode", 1, 0.8); }
        });
    }
    private void batQuai(Player p, double luc) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n != null) { double s = hoThe(p, n, "BAT_QUAI", "&eBát Quái Kính", 0.6, 0, 0xFFE9A0); n.phanDen = System.currentTimeMillis() + (long) (s * 1000); n.phanTiLe = 0.3; }
        List<List<Phan>> que = new ArrayList<>(); List<Phan> kinh = new ArrayList<>(); List<Vat> tia = new ArrayList<>(); boolean[][] hao = {{true, true, true}, {false, true, true}, {true, false, true}, {false, false, true}, {true, true, false}, {false, true, false}, {true, false, false}, {false, false, false}}; Vector[] huong = {null}; Set<UUID> da = new HashSet<>();
        pl.moiTruong.canh(p, He.PHAT, p.getLocation(), 5, 1, 0, 2);
        pt.dien(p, null, 80, c -> {
            Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize(); Location g = cong(cong(m, h, 2.4), 0, -0.1, 0); Quaternionf q = nhin(h);
            if (c.t == 0) {
                kinh.addAll(mo(c, "BAT_QUAI_KINH", g)); for (int i = 0; i < 3; i++) tia.add(c.vat(i == 0 ? Material.SEA_LANTERN : Material.YELLOW_STAINED_GLASS, g, i == 0 ? 0xFFF0A0 : -1)); c.tieng(g, "block.beacon.activate", 1.2, 1.5);
                for (int i = 0; i < 8; i++) { List<Phan> b = new ArrayList<>(); for (int j = 0; j < 3; j++) { double y = (j - 1) * 0.17; if (hao[i][j]) b.add(phan(c.vat(Material.GOLD_BLOCK, g, j == 1 ? 0xFFE070 : -1), 0, y, 0, 0.7, 0.09, 0.06)); else for (int s = -1; s <= 1; s += 2) b.add(phan(c.vat(Material.GOLD_BLOCK, g), s * 0.21, y, 0, 0.28, 0.09, 0.06)); } que.add(b); }
            }
            double hien = em(c.doan(0, 8)) * (1 - em(c.doan(72, 80))), R = 1.9 * hien; ghep(kinh, g, new Quaternionf(q).rotateZ(-c.t * 0.05f), 1.9 * hien);
            for (int i = 0; i < 8; i++) { float w = (float) (i * Math.PI / 4 + c.t * 0.07); Quaternionf qi = new Quaternionf(q).rotateZ(w); org.joml.Vector3f d = new org.joml.Vector3f(0, (float) R, 0).rotate(qi); ghep(que.get(i), g.clone().add(d.x, d.y, d.z), qi, hien); }
            if (c.t >= 12 && c.t < 34) { // chùm quang xuyên 24 ô
                if (c.t == 12) { huong[0] = h; c.tieng(g, "entity.warden.sonic_boom", 0.8, 1.6); } Location den = cong(g, h, 24); double to = 0.55 * (1 - em(c.doan(28, 34))) + 0.05 * Math.sin(c.t);
                for (int i = 0; i < 3; i++) PhapThuat.khuc(tia.get(i), g, den, to * (i == 0 ? 0.45 : i == 1 ? 0.9 : 1.4)); for (int i = 0; i < 8; i++) mau(cong(g, h, r.nextDouble() * 24), 0xFFF0A0, 2f);
                for (LivingEntity e : pl.thiTrien.quanh(p, p.getLocation(), 26, x -> { Vector d = giua(x).toVector().subtract(g.toVector()); double doc = d.dot(h); return doc > 0 && doc < 24 && d.subtract(h.clone().multiply(doc)).lengthSquared() < 2.6; })) if (da.add(e.getUniqueId())) { c.danh(e, luc); e.setFireTicks(60); }
            } else if (c.t == 34) tia.forEach(x -> x.an(g));
        });
    }
    private void tramTien(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h); int mu = muc(p); double L = 15 + mu * 2; List<List<Vat>> luoi = new ArrayList<>(); List<Phan> quat = new ArrayList<>(); List<Vat> la = new ArrayList<>(); hieu(p, PotionEffectType.SPEED, 60, 1); List<Set<UUID>> da = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>()); Location[] loc = {null};
        pt.dien(p, null, 62, c -> {
            if (c.t == 0) { quat.addAll(mo(c, "TRAM_TIEN_PHIEN", o)); for (int i = 0; i < 3; i++) { List<Vat> v = new ArrayList<>(); for (int j = 0; j < 9; j++) v.add(c.vat(j % 2 == 0 ? Material.CYAN_STAINED_GLASS : Material.WHITE_STAINED_GLASS, o, j == 4 ? 0x60FFE0 : -1)); luoi.add(v); } }
            if (c.t <= 14) ghep(quat, cong(o, h, 1.5), nhin(h).rotateZ((float) (1.1 * Math.sin(c.t * 0.75))), 2.2 * (1 - em(c.doan(10, 14))));
            for (int i = 0; i < 3; i++) {
                int t0 = i * 5; if (c.t < t0) continue; if (c.t == t0) c.tieng(o, "entity.ender_dragon.flap", 1.2, 1.1 + i * 0.15); double s = c.doan(t0, t0 + 14), tan = 1 - em(c.doan(t0 + 11, t0 + 14)), rong = (2.4 + 1.6 * s) * (1 + mu * 0.12), xoay = (i - 1) * 0.55; Location tam = cong(o, h, 1.5 + L * s);
                for (int j = 0; j < 9; j++) { // bán nguyệt: hai đầu vuốt về sau
                    double k = (j - 4) / 4.0, n = Math.sin(k * 1.45) * rong, lui = (1 - Math.cos(k * 1.45)) * rong * 0.8; Location l = cong(cong(cong(tam, a, n * Math.cos(xoay)), h, -lui), 0, n * Math.sin(xoay), 0);
                    luoi.get(i).get(j).dat(l, nhin(h).rotateZ((float) -xoay).rotateY((float) (-k * 1.1)), rong * 0.4, 0.75 * (1 - Math.abs(k) * 0.7) * tan, 0.09 * tan);
                }
                if (s < 1) { HieuUng.hat(tam, "CLOUD", 4, rong * 0.5, 0.4, rong * 0.5, 0.04); Set<UUID> d = da.get(i); for (LivingEntity e : pl.thiTrien.quanh(p, cong(tam, 0, -0.9, 0), rong + 0.4, x -> !d.contains(x.getUniqueId()))) { d.add(e.getUniqueId()); c.danh(e, luc * 0.5); } }
            }
            if (c.t == 22) { loc[0] = PhapThuat.san(cong(o, h, L * 0.75)); for (int i = 0; i < 18; i++) la.add(c.vat(i % 3 == 0 ? Material.CHERRY_LEAVES : i % 3 == 1 ? Material.AZALEA_LEAVES : Material.WHITE_STAINED_GLASS, loc[0])); pl.moiTruong.canh(p, He.MOC, loc[0], 5 + mu, 1, 0, 0); c.tieng(loc[0], "item.elytra.flying", 0.7, 1.5); }
            if (loc[0] != null) { // lốc xoáy cuốn lá, hất tung địch
                double hien = em(c.doan(22, 28)) * (1 - em(c.doan(54, 62)));
                for (int i = 0; i < la.size(); i++) { double y = (i * 0.4 + c.t * 0.16) % 7, g = i * 2.1 + c.t * 0.5; la.get(i).dat(tron(loc[0], (0.7 + y * 0.42) * (1 + mu * 0.15), g, y), quayY(-g), 0.38 * hien); }
                if (c.t % 2 == 0) for (int i = 0; i < 6; i++) { double y = i * 1.1; HieuUng.hat(tron(loc[0], 0.7 + y * 0.42, c.t * 0.6 + i, y), "CLOUD", 1, 0.1, 0.1, 0.1, 0.01); }
                if (c.t % 10 == 4) c.trung(loc[0], 4 + mu, luc * 0.2, false, e -> PhapThuat.day(e, new Vector(r.nextGaussian() * 0.15, 0.85, r.nextGaussian() * 0.15)));
            }
        });
    }
    private void coCam(Player p, double luc) {
        List<Phan> dan = new ArrayList<>(); double R = 10 + muc(p) * 1.3; int[] moc = {4, 16, 28}; Location g = p.getLocation(); List<Set<UUID>> da = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>()); float[] cao = {0.8f, 1.06f, 1.42f};
        pl.moiTruong.canh(p, He.MOC, g, R * 0.7, 1, 0, 2);
        pt.dien(p, null, 48, c -> {
            Location l = p.getEyeLocation(); Vector f = phang(l.getDirection()); Location t = cong(cong(l, f, 1.6), 0, -0.65, 0); if (c.t == 0) dan.addAll(mo(c, "PHU_TRAN_CO", t)); ghep(dan, t, nhin(f).rotateX(0.35f), 2.0 * em(c.doan(0, 5)) * (1 - em(c.doan(42, 48)))); if (c.t % 3 == 0) HieuUng.hat(cong(t, 0, 0.6, 0), "NOTE", 2, 0.8, 0.2, 0.3, 1);
            for (int i = 0; i < 3; i++) {
                if (c.t == moc[i]) for (int j = 0; j < 3; j++) c.tieng(g, j == 0 ? "block.note_block.harp" : j == 1 ? "block.note_block.bell" : "block.amethyst_block.resonate", 1.6, cao[i]);
                double s = c.doan(moc[i], moc[i] + 11); if (s <= 0 || s >= 1) continue; double rr = R * ham(s); int mau = i == 0 ? 0xC0A0FF : i == 1 ? 0xA0FFD0 : 0xFFD890;
                for (int y = 0; y < 4; y++) { double v = y * 0.38; vong(cong(g, 0, 0.3 + Math.sin(v) * rr * 0.55, 0), Math.cos(v) * rr, mau, 1.7f, (int) (14 + rr * (3.2 - y * 0.6)), c.t * 0.1 + y); } // vòm âm ba
                Set<UUID> d = da.get(i); for (LivingEntity e : pl.thiTrien.quanh(p, g, rr, x -> !d.contains(x.getUniqueId()))) { d.add(e.getUniqueId()); c.danh(e, luc * 0.6); hieu(e, PotionEffectType.SLOW, 70, 1); camLang(e, 1500); }
            }
        });
    }
    private void hanBang(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h); int mu = muc(p); double R = He.BANG.tam(cg(p)); List<Phan> t1 = new ArrayList<>(), to = new ArrayList<>(); Set<UUID> d1 = new HashSet<>(), d2 = new HashSet<>(); Location[] ha = {null}; Location chan = p.getLocation();
        pl.moiTruong.vet(p, chan, h, 14, 1.4, He.BANG, 2, 5);
        Consumer<LivingEntity> buot = e -> { hieu(e, PotionEffectType.SLOW, 100, 2); e.setFreezeTicks(Math.max(e.getFreezeTicks(), 160)); };
        pt.dien(p, null, 70, c -> {
            if (c.t == 0) { t1.addAll(mo(c, "HAN_BANG_THUONG", o)); c.tieng(o, "item.trident.throw", 1.2, 0.9); }
            if (c.t <= 10) { // đoạn 1: đâm xuyên
                double s = Math.sin(Math.PI * c.doan(0, 11)); Location l = cong(o, h, 1.5 + 11 * s); ghep(t1, l, doc(h).rotateY(c.t * 0.6f), 2.2); HieuUng.hat(l, "SNOWFLAKE", 8, 0.4, 0.4, 0.4, 0.04); mau(l, 0x90E0FF, 2.4f);
                for (LivingEntity e : pl.thiTrien.quanh(p, cong(l, 0, -0.9, 0), 2.6, x -> !d1.contains(x.getUniqueId()))) { d1.add(e.getUniqueId()); c.danh(e, luc * 0.6); buot.accept(e); }
            } else if (c.t <= 26) { // đoạn 2: quét ngang một vòng
                if (c.t == 12) c.tieng(chan, "item.trident.riptide_2", 1, 1.2); double g = Math.atan2(h.getZ(), h.getX()) + (c.t - 11) * 0.45; Location g0 = cong(p.getLocation(), 0, 1.1, 0); Vector v = new Vector(Math.cos(g), 0, Math.sin(g)); ghep(t1, cong(g0, v, 3.6), doc(v), 2.6);
                for (int i = 2; i < 7; i++) mau(cong(g0, v, i), i % 2 == 0 ? 0x90E0FF : 0xE8FAFF, 1.9f); HieuUng.hat(cong(g0, v, 6), "SNOWFLAKE", 5, 0.4, 0.3, 0.4, 0.03);
                for (LivingEntity e : pl.thiTrien.quanh(p, cong(cong(g0, v, 3.6), 0, -1, 0), 3.6, x -> !d2.contains(x.getUniqueId()))) { d2.add(e.getUniqueId()); c.danh(e, luc * 0.6); buot.accept(e); }
            } else { // đoạn 3: cự thương từ trời, băng trụ mọc khắp vùng
                if (c.t == 27) { ghep(t1, o, new Quaternionf(), 0); ha[0] = nham(p, 20); to.addAll(mo(c, "HAN_BANG_THUONG", ha[0])); pl.moiTruong.toiTroi(ha[0], R + 24, 110); pl.moiTruong.canh(p, He.BANG, ha[0], R, cg(p), luc * 1.6, 13); c.tieng(ha[0], "entity.player.hurt_freeze", 1.4, 0.5); }
                double x = vut(c.doan(32, 40)), co = 5 + mu * 1.4; Location l = cong(ha[0], 0, co * 0.7 + 16 * (1 - x), 0); ghep(to, l, doc(new Vector(0, -1, 0)).rotateY(c.t < 40 ? c.t * 0.3f : 12f), co * em(c.doan(27, 32)) * (1 - em(c.doan(62, 70))));
                if (c.t < 40 && c.t % 2 == 0) tranDo(cong(ha[0], 0, 0.2, 0), Math.min(R, 9), 6, c.t * 0.05, 0x90E0FF, 0xFFFFFF);
                if (c.t == 40) { c.tieng(ha[0], "block.glass.break", 1.8, 0.5); c.tieng(ha[0], "entity.generic.explode", 1, 1.3); c.trung(ha[0], 5 + mu, luc, false, e -> { buot.accept(e); PhapThuat.day(e, new Vector(0, 0.6, 0)); }); }
            }
        });
    }
    /** Chuông lớn lơ lửng, 3 vòng phù văn xoay và 3 hồi sóng chấn động lan tới R. */
    private void hoiChuong(Player p, String ma, Location g, double co, double R, double luc, boolean suy) {
        String chu = "鎮魂伏魔破邪金鐘"; List<Phan> b = new ArrayList<>(); List<Vat> van = new ArrayList<>(); List<Set<UUID>> da = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>()); int[] moc = {10, 24, 38}; int rgb = MoHinh.mau(ma); Location treo = cong(g, 0, co * 0.5 + 3.2, 0);
        pl.moiTruong.canh(p, He.PHAT, g, R, cg(p), 0, 4);
        pt.dien(p, null, 60, c -> {
            if (c.t == 0) { b.addAll(mo(c, ma, treo)); for (int i = 0; i < 24; i++) van.add(c.chu(String.valueOf(chu.charAt(i % 8)), i / 8 == 1 ? 0xFFF4C0 : rgb, treo)); }
            double hien = em(c.doan(0, 8)) * (1 - em(c.doan(52, 60))), lac = 0; for (int m : moc) if (c.t >= m && c.t < m + 14) lac = 0.32 * Math.sin((c.t - m) * 0.9) * (1 - (c.t - m) / 14.0);
            ghep(b, treo, new Quaternionf().rotateZ((float) lac), co * hien);
            for (int i = 0; i < 24; i++) { int v = i / 8; double w = i % 8 * PI2 / 8 + c.t * 0.05 * (v == 1 ? -1.4 : 1), rr = co * (0.62 + v * 0.14); van.get(i).dat(tron(treo, rr, w, (v - 1) * co * 0.36), quayY(Math.PI / 2 - w), 3.4 * hien); }
            for (int i = 0; i < 3; i++) {
                if (c.t == moc[i]) { c.tieng(treo, "block.bell.use", 2, 0.5 + i * 0.08); c.tieng(treo, "block.bell.resonate", 1.6, 0.7); } double s = c.doan(moc[i], moc[i] + 12); if (s <= 0 || s >= 1) continue; double rr = R * ham(s);
                vong(cong(g, 0, 0.4, 0), rr, rgb, 2.4f, (int) (18 + rr * 4), 0); vong(cong(g, 0, 1.6, 0), rr * 0.94, 0xFFF4C0, 1.6f, (int) (14 + rr * 3), 0.2);
                Set<UUID> d = da.get(i); for (LivingEntity e : pl.thiTrien.quanh(p, g, rr, x -> !d.contains(x.getUniqueId()))) { d.add(e.getUniqueId()); c.danh(e, luc); hieu(e, PotionEffectType.SLOW, 60, 1); if (suy) hieu(e, PotionEffectType.WEAKNESS, 80, 1); camLang(e, 1200); }
            }
        });
    }

    // ==================== pháp bảo ====================
    /** Trả về false khi chưa đủ điều kiện ra chiêu (không trừ linh lực, không vào hồi chiêu). */
    boolean dung(Player p, NguoiChoi n, PhaBao.ThongTin t, int k, double luc, double uy) {
        String ma = t.loai().name(); Location g = p.getLocation(); World w = p.getWorld(); int mu = muc(p), cg = cg(p); double phong = 0; int nhip = 40; Location cam = null;
        switch (t.loai()) {
            case PHI_KIEM -> { if (!phiKiem(p, luc)) return false; phong = 1.8; nhip = 30; }
            case HO_TAM_KINH -> { hoThe(p, n, "HO_TAM_KINH", "&eKính Quang Hộ Thể", Math.min(0.65, 0.25 + 0.07 * t.pham().ordinal() + 0.01 * t.cap()), t.cap(), 0xFFE060); tay(p); pl.moiTruong.canh(p, He.PHAT, g, 5 + mu, 1, 0, 2); vongHo(p, ma, 3, 2.1, 1.7, 120, null); w.playSound(g, "block.amethyst_block.chime", 1.4f, 0.7f); nhip = 110; }
            case DINH_LO -> { danHoa(p, luc); nhip = 74; }
            case LINH_CHAU -> {
                if (n.linhLuc >= pl.luat.chiSoTong(p, n).linhLuc() && p.getHealth() >= pl.mauToiDa(p)) { pl.thanhNho(p, "&7Linh lực và máu đều đang đầy."); return false; }
                hoiLl(p, n, Math.min(0.6, 0.15 * uy)); hoi(p, Math.min(0.4, 0.08 * uy)); pl.moiTruong.canh(p, He.THUY, g, 6 + mu, 1, 0, 3); linhChau(p); nhip = 50; w.playSound(g, "block.beacon.activate", 1f, 1.6f);
            }
            case THAN_AN -> { Location d = cam = nham(p, 18); double R = 6 + mu * 2; roi(p, ma, d, 6 + mu * 1.6, 15, 14, 34, c -> { pl.moiTruong.canh(p, He.THO, d, R, cg, luc, 0); c.trung(d, R, luc, true, e -> { hieu(e, PotionEffectType.SLOW, 60, 3); hieu(e, PotionEffectType.WEAKNESS, 80, 0); }); }); nhip = 56; }
            case PHONG_PHIEN -> { cuongPhong(p, luc); nhip = 28; }
            case TRUNG_HAP -> {
                if (!BoCongPhap.TRUNG.co(n)) { pl.thanhNho(p, "&cChưa tu &6Phệ Kim Trùng Kinh&c, trùng trong hạp không nghe lệnh."); return false; }
                pl.pheKimTrung.tich(p, 20); pl.pheKimTrung.hoiPhanThan(p); w.playSound(g, "block.beehive.exit", 1.4f, 0.7f); phong = 2.2;
                pt.dien(p, null, 44, c -> { for (int i = 0; i < 14; i++) { double q = i * 0.45 + c.t * 0.28, y = (i * 0.21 + c.t * 0.05) % 3; mau(tron(p.getLocation(), 1.1 + 0.5 * Math.sin(q * 2), q, y), i % 3 == 0 ? 0xFFF0A0 : 0xE0A020, 1.4f); } });
            }
            case VAN_KIEM_HAP -> {
                if (k == 1) { ban(p, "PHI_KIEM", 5, 0, 20 + mu * 2, 1.6, i -> (i - 2) * 0.2, 1.7, luc, true, false, 0xFFE9A0, "item.trident.throw", null); pl.moiTruong.rach(p, g, g.getDirection(), 14, 1, 0, 2); phong = 1.6; nhip = 26; }
                else if (k == 2) { double s = hoThe(p, n, "KIEM_TRAN", "&bKiếm Hạp Hộ Trận", 0.25, t.cap(), 0x9FE8FF); vongHo(p, "PHI_KIEM", 4, 3.2, 1.6, (int) (s * 20), c -> { if (c.t % 10 == 5) c.trung(p.getLocation(), 4.8, luc, false, e -> HieuUng.hat(giua(e), "SWEEP_ATTACK", 1, 0.2, 0.2, 0.2, 0)); }); w.playSound(g, "item.armor.equip_netherite", 1.4f, 1.6f); phong = 1.3; nhip = 118; }
                else { kiemVu(p, luc); cam = cong(g, 0, 5, 0); phong = 2.6; nhip = 70; }
            }
            case CUU_TIEU_LOI_DINH -> {
                if (k == 1) { LivingEntity e = dich(p, 24); if (e == null) return khong(p); Location d = PhapThuat.san(e.getLocation()); loiDinh(p, d, 3.2, 5 + mu, luc); cam = null; nhip = 56; }
                else if (k == 2) { loiTrao(p, 8 + mu * 1.5, luc); phong = 1.8; nhip = 50; cam = cong(g, 0, 3.4, 0); }
                else { Location d = nham(p, 28); loiVuc(p, d, luc); nhip = 118; }
            }
            case DONG_HOANG_CHUNG -> {
                if (k == 1) { hoiChuong(p, ma, PhapThuat.san(g), 4.6, 12 + mu, luc, false); nhip = 58; }
                else if (k == 2) { double s = hoThe(p, n, "KIM_CHUNG_PB", "&6Kim Chung Hộ Thể", 0.5, t.cap(), 0xFFC030); n.phanDen = System.currentTimeMillis() + (long) (s * 1000); n.phanTiLe = 0.2; kimChung(p); nhip = 118; }
                else { Location d = nham(p, 26); double R = 8 + mu * 3; pl.moiTruong.toiTroi(d, R + 24, 60); roi(p, ma, d, 11 + mu * 3, 24, 20, 50, c -> { pl.moiTruong.canh(p, He.THO, d, R, cg, luc, 0); c.tieng(d, "block.bell.use", 2, 0.5); c.tieng(d, "block.bell.resonate", 2, 0.5); c.trung(d, R, luc, true, e -> { hieu(e, PotionEffectType.SLOW, 80, 4); camLang(e, 2000); }); }); nhip = 78; }
            }
            case THAI_CUC_BAN -> {
                if (k == 1) { songNgu(p, luc); phong = 1.7; nhip = 26; }
                else if (k == 2) { hoi(p, Math.min(0.4, 0.12 * uy)); hoiLl(p, n, Math.min(0.4, 0.12 * uy)); tay(p); for (LivingEntity e : pl.thiTrien.quanh(p, g, 7, null)) hatTung(p, e, 1.1, 0.4); luongNghi(p); nhip = 48; }
                else { thaiCucDo(p, 14 + mu * 1.5, luc); cam = cong(g, 0, 4.5, 0); phong = 3; nhip = 118; }
            }
            case TRU_TIEN_KIEM_ANH -> { if (k == 1) { songTram(p, luc); nhip = 26; } else { if (dich(p, 20) == null && !pl.sieuPham.bat()) return khong(p); truyAnh(p, luc); nhip = 52; } }
            case TU_DIEN_PHI_LUAN -> { if (k == 1) { LivingEntity e = dich(p, 24); if (e == null) return khong(p); giapKich(p, e, luc); nhip = 34; } else { luanVu(p, luc); nhip = 78; } }
            case HUYEN_VU_PHIEN -> { hoThe(p, n, "HUYEN_VU", "&3Huyền Vũ Trấn Hải", 0.45, t.cap(), 0x30A0A0); huyenVu(p, luc); nhip = 100; }
            case HUYEN_THIEN_HO_LO -> { if (k == 1) { chanHoa(p, luc); nhip = 48; } else { thonVu(p, n, luc, uy); nhip = 48; } }
            case CUU_PHAM_LIEN_DAI -> { hoi(p, Math.min(0.35, 0.1 * uy)); tay(p); lienDai(p, luc); nhip = 60; }
            case NGU_SAC_PHIEN -> {
                He[] he = {He.KIM, He.MOC, He.THUY, He.HOA, He.THO}; String[] ten = {"&eKim", "&aMộc", "&9Thủy", "&cHỏa", "&6Thổ"}; int i = Math.floorMod(n.nguSac, 5); n.nguSac = (i + 1) % 5; double R = 7 + mu * 3;
                if (i == 0) { pl.moiTruong.rach(p, g, g.getDirection(), 18 + mu * 4, cg, luc * 2.85, 4); } else { Location d = nham(p, 20); if (i == 3) pl.thiTrien.ghiHe(p, "HOA"); pl.moiTruong.canh(p, he[i], d, R, cg, luc * 2.85, 5); }
                nguSac(p, i); T.gui(p, "&7Ngũ Sắc Phiên: " + ten[i] + " &7| lần tới: " + ten[(i + 1) % 5]); phong = 2.4; nhip = 34;
            }
            case VAN_HON_PHIEN -> { return false; }
        }
        pl.phapBaoBay.phanUng(p, ma, cam, phong, nhip); pl.sieuPham.phapBao(p, t, k, luc); return true;
    }
    private boolean khong(Player p) { pl.thanhNho(p, "&7Không có kẻ địch trước mặt."); return false; }

    /** Nhiều bản sao của món xoay quanh người thi triển. */
    private void vongHo(Player p, String ma, int so, double R, double co, int dai, Consumer<Canh> them) {
        List<List<Phan>> b = new ArrayList<>(); boolean kiem = ma.equals("PHI_KIEM");
        pt.dien(p, null, dai, c -> {
            Location g = p.getLocation(); if (c.t == 0) for (int i = 0; i < so; i++) b.add(mo(c, ma, g)); double hien = em(c.doan(0, 8)) * (1 - em(c.doan(dai - 8, dai)));
            for (int i = 0; i < so; i++) { double w = i * PI2 / so + c.t * (kiem ? 0.22 : 0.09); ghep(b.get(i), tron(g, R * hien, w, 1.2 + 0.15 * Math.sin(c.t * 0.1 + i)), kiem ? doc(new Vector(-Math.sin(w), 0.25, Math.cos(w))) : quayY(Math.PI / 2 - w), co * hien); }
            if (c.t % 4 == 0) vong(cong(g, 0, 0.15, 0), R, MoHinh.mau(ma), 1.4f, 26, c.t * 0.05); if (them != null) them.accept(c);
        });
    }
    private boolean phiKiem(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(); List<LivingEntity> ds = pl.thiTrien.quanh(p, p.getLocation(), 18, e -> h.dot(giua(e).toVector().subtract(o.toVector()).normalize()) > 0.45); if (ds.isEmpty() && !pl.sieuPham.bat()) return khong(p);
        List<List<Phan>> b = new ArrayList<>(); Vector a = phai(h); Set<Integer> xong = new HashSet<>(); pl.moiTruong.rach(p, p.getLocation(), h, 16, 1, 0, 14);
        pt.dien(p, null, 46, c -> {
            if (c.t == 0) { for (int i = 0; i < 5; i++) b.add(mo(c, "PHI_KIEM", o)); c.tieng(o, "item.trident.throw", 1.2, 0.8); }
            for (int i = 0; i < 5; i++) {
                if (xong.contains(i)) continue; double x = (i - 2) * 1.5; Location cho = cong(cong(cong(o, a, x), h, -1.2), 0, 2.2 - Math.abs(i - 2) * 0.4, 0); int t0 = 12 + i * 4; LivingEntity e = ds.isEmpty() ? null : ds.get(i % ds.size());
                if (c.t < t0) { ghep(b.get(i), noi(o, cho, em(c.doan(0, 8))), doc(h), 2.6 * em(c.doan(0, 8))); continue; }
                if (e != null && e.getWorld() != c.w) { xong.add(i); ghep(b.get(i), cho, new Quaternionf(), 0); continue; }
                Location d = e == null ? cong(cong(o, h, 24), a, x * 2) : giua(e); double s = vut(c.doan(t0, t0 + 7)); Location l = noi(cho, d, s); Vector v = d.toVector().subtract(cho.toVector()); ghep(b.get(i), l, doc(v), 2.6); mau(l, 0xBFF6FF, 2.2f); mau(cong(l, v.normalize(), -1.2), 0xFFE9A0, 1.8f);
                if (c.t >= t0 + 7) { xong.add(i); ghep(b.get(i), l, new Quaternionf(), 0); if (e != null && pl.thiTrien.trung(p, e)) c.danh(e, luc); HieuUng.hat(d, "SWEEP_ATTACK", 2, 0.4, 0.4, 0.4, 0); HieuUng.hat(d, "CRIT", 14, 0.4, 0.4, 0.4, 0.3); c.tieng(d, "item.trident.hit", 1, 1.2 + i * 0.08); }
            }
        });
        return true;
    }
    private void danHoa(Player p, double luc) {
        List<Phan> b = new ArrayList<>(); double R = 6 + muc(p) * 1.5; pl.moiTruong.canh(p, He.HOA, p.getLocation(), R, cg(p), 0, 8);
        pt.dien(p, null, 74, c -> {
            Location g = p.getLocation(), l = cong(g, 0, 5, 0); if (c.t == 0) { b.addAll(mo(c, "DINH_LO", l)); c.tieng(g, "block.blastfurnace.fire_crackle", 2, 0.6); } double hien = em(c.doan(0, 8)) * (1 - em(c.doan(66, 74))); ghep(b, l, quayY(c.t * 0.05).rotateX((float) (0.25 * Math.sin(c.t * 0.12))), 3.8 * hien);
            for (int i = 0; i < 8; i++) { double w = c.t * 0.35 + i * PI2 / 8, s = (c.t * 0.05 + i * 0.13) % 1; Location f = tron(l, 0.8 + (R - 0.8) * s, w, -0.4 - 4.4 * s * s); HieuUng.hat(f, "FLAME", 2, 0.1, 0.1, 0.1, 0.01); mau(f, 0xFF7020, 2f); }
            if (c.t % 20 == 14 && !pl.khongGian.trongVungBaoVe(g)) { c.tieng(g, "item.firecharge.use", 1.2, 0.6); vong(cong(g, 0, 0.4, 0), R, 0xFF5010, 2.6f, 50, 0); c.trung(g, R, luc, false, e -> e.setFireTicks(Math.max(e.getFireTicks(), 80))); }
        });
    }
    private void linhChau(Player p) {
        List<Phan> b = new ArrayList<>();
        pt.dien(p, null, 50, c -> { Location g = p.getLocation(), l = cong(g, 0, 3.2, 0); if (c.t == 0) b.addAll(mo(c, "LINH_CHAU", l)); MoHinh.dong("LINH_CHAU", b, c.t * 2, 0); ghep(b, l, new Quaternionf(), 3 * em(c.doan(0, 8)) * (1 - em(c.doan(42, 50)))); for (int i = 0; i < 10; i++) { double w = c.t * 0.25 + i * 0.63, s = (c.t * 0.04 + i * 0.1) % 1; mau(tron(g, 2.4 * (1 - s) + 0.3, w, 3 * s), i % 2 == 0 ? 0x50C0FF : 0xD0F4FF, 1.7f); } if (c.t % 12 == 0) c.tieng(g, "block.bubble_column.upwards_ambient", 1, 1.2); });
    }
    private void cuongPhong(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h); double L = 14 + muc(p) * 2; List<Phan> b = new ArrayList<>(); List<Vat> la = new ArrayList<>(); hieu(p, PotionEffectType.SPEED, 80, 1); pl.moiTruong.vet(p, p.getLocation(), h, L, 3.2, He.MOC, 2, 3);
        pt.dien(p, null, 28, c -> {
            if (c.t == 0) { b.addAll(mo(c, "PHONG_PHIEN", o)); for (int i = 0; i < 16; i++) la.add(c.vat(i % 2 == 0 ? Material.OAK_LEAVES : Material.CHERRY_LEAVES, o)); c.tieng(o, "entity.ender_dragon.flap", 1.4, 0.9); c.tieng(o, "item.trident.riptide_3", 0.7, 1.3); }
            ghep(b, cong(o, h, 1.7), nhin(h).rotateZ((float) (1.2 * Math.sin(c.t * 0.5))), 2.6 * em(c.doan(0, 3)) * (1 - em(c.doan(20, 28)))); double d = 1.5 + L * c.doan(0, 16);
            for (int i = 0; i < 16; i++) { double s = Math.max(0, d - (i % 4) * 1.1), rr = s * 0.36, w = i * 0.8 + c.t * 0.45; la.get(i).dat(cong(cong(cong(o, h, s), a, Math.cos(w) * rr), 0, Math.sin(w) * rr * 0.6, 0), quayY(w), 0.36 * (1 - em(c.doan(18, 26)))); }
            if (c.t <= 16) { Location tam = cong(o, h, d); HieuUng.hat(tam, "CLOUD", 14, d * 0.2, 0.4 + d * 0.06, d * 0.2, 0.08); for (LivingEntity e : pl.thiTrien.quanh(p, p.getLocation(), d + 1, x -> !c.daTrung.contains(x.getUniqueId()) && h.dot(giua(x).toVector().subtract(o.toVector()).normalize()) > 0.72)) { c.daTrung.add(e.getUniqueId()); c.danh(e, luc); if (e instanceof Player) hieu(e, PotionEffectType.SLOW, 40, 1); hatTung(p, e, 1.3, 0.6); } }
        });
    }

    // ---------- Vạn Kiếm Hạp ----------
    private void kiemVu(Player p, double luc) {
        Location g = nham(p, 26); int mu = muc(p), N = new int[]{12, 14, 17, 20}[mu]; double R = 7 + mu * 2.5; List<List<Phan>> b = new ArrayList<>(); List<Location> cho = new ArrayList<>(); Set<Integer> cham = new HashSet<>(); for (int i = 0; i < N; i++) cho.add(PhapThuat.san(tron(g, i == 0 ? 0 : R * Math.sqrt(r.nextDouble()), i * 2.4, 0.5)));
        pl.moiTruong.toiTroi(g, R + 28, 90); for (int i = 0; i < 3; i++) pl.moiTruong.rach(p, tron(g, R, i * PI2 / 3, 0), g.toVector().subtract(tron(g, R, i * PI2 / 3, 0).toVector()), R * 2, 1, 0, 24 + i * 6);
        pt.dien(p, null, 92, c -> {
            if (c.t == 0) { for (int i = 0; i < N; i++) b.add(mo(c, "PHI_KIEM", cong(g, 0, 18, 0))); c.tieng(p.getLocation(), "block.beacon.power_select", 1.4, 1.5); } if (c.t < 60 && c.t % 2 == 0) { tranDo(cong(g, 0, 17, 0), R * em(c.doan(0, 12)), 9, c.t * 0.05, 0xFFE9A0, 0xBFF6FF); vong(cong(g, 0, 0.2, 0), R, 0xFFE9A0, 1.5f, 40, 0); }
            for (int i = 0; i < N; i++) {
                int t0 = 12 + i * 2; double co = (i == 0 ? 5.5 : 3.2) + mu * 0.5; Location d = cho.get(i), l = cong(d, 0, co * 0.42 + 16 * (1 - vut(c.doan(t0, t0 + 7))), 0); Vector v = new Vector(0.16 * Math.cos(i), -1, 0.16 * Math.sin(i));
                ghep(b.get(i), l, doc(v), co * em(c.doan(2, 10)) * (1 - em(c.doan(82, 92)))); if (c.t >= t0 && c.t < t0 + 7) mau(cong(l, 0, 1.5, 0), 0xFFF0B0, 2.4f);
                if (c.t >= t0 + 7 && cham.add(i)) { c.tieng(d, "item.trident.hit_ground", 1.2, 0.7 + r.nextDouble() * 0.4); HieuUng.hat(d, "EXPLOSION_LARGE", 1, 0.2, 0.2, 0.2, 0); c.trung(d, i == 0 ? 4.5 : 3.2, luc * (i == 0 ? 1.6 : 0.55), false, null); }
            }
        });
    }

    // ---------- Cửu Tiêu Lôi Đỉnh ----------
    private void set(Canh c, Location d) { c.w.strikeLightningEffect(d); PhapTuong.set(cong(d, 0, 14, 0), d, 0xC8A0FF, 1.1, 1); HieuUng.hat(d, "ELECTRIC_SPARK", 24, 1, 0.6, 1, 0.25); }
    private void loiDinh(Player p, Location d, double co, double R, double luc) {
        List<Phan> b = new ArrayList<>(); pl.moiTruong.toiTroi(d, R + 24, 80); pl.moiTruong.hoa(p, d, R, 12, 4, (x, z) -> r.nextInt(3) == 0 ? null : r.nextInt(5) == 0 ? Material.CRYING_OBSIDIAN : Material.BLACKSTONE);
        pt.dien(p, null, 58, c -> {
            if (c.t == 0) b.addAll(mo(c, "CUU_TIEU_LOI_DINH", d)); Location l = noi(cong(p.getLocation(), 0, 2.4, 0), cong(d, 0, 7, 0), em(c.doan(0, 12))); ghep(b, l, quayY(c.t * 0.12), co * (0.4 + 0.6 * em(c.doan(0, 12))) * (1 - em(c.doan(50, 58)))); if (c.t % 2 == 0) vong(l, co * 0.7, 0xB070FF, 1.6f, 18, c.t * 0.1);
            if (c.t == 14 || c.t == 26 || c.t == 38) { set(c, d); doanThang(l, d, 0xE8D8FF, 2.6f, 0.4); c.tieng(d, "entity.lightning_bolt.thunder", 1.6, 1); c.tieng(d, "entity.lightning_bolt.impact", 1.4, 0.8); c.trung(d, R, luc, false, e -> hieu(e, PotionEffectType.SLOW, 25, 2)); }
        });
    }
    private void loiTrao(Player p, double R, double luc) {
        pl.moiTruong.toiTroi(p.getLocation(), R + 20, 70);
        pt.dien(p, null, 48, c -> { Location g = p.getLocation(); if (c.t % 2 == 0) cau(cong(g, 0, 1.1, 0), 2.1, 0xB070FF, 1.4f, 30, c.t * 0.1); if (c.t % 14 == 6) { c.tieng(g, "entity.lightning_bolt.impact", 1.2, 1.1); for (int i = 0; i < 6; i++) { Location d = PhapThuat.san(tron(g, R * (0.5 + 0.45 * r.nextDouble()), i * PI2 / 6 + c.t, 0.5)); set(c, d); PhapTuong.set(cong(g, 0, 1.4, 0), d, 0xD0B0FF, 0.7, 0); } vong(cong(g, 0, 0.3, 0), R, 0xB070FF, 2.2f, 54, 0); c.trung(g, R, luc, false, e -> hatTung(p, e, 0.5, 0.25)); } });
    }
    private void loiVuc(Player p, Location d, double luc) {
        List<Phan> b = new ArrayList<>(); double R = 16 + muc(p) * 2; int tia = 2 + muc(p); pl.moiTruong.canh(p, He.LOI, d, R, cg(p), luc * 1.5, 14);
        pt.dien(p, null, 118, c -> {
            Location l = cong(d, 0, 13, 0); if (c.t == 0) { b.addAll(mo(c, "CUU_TIEU_LOI_DINH", l)); c.tieng(d, "entity.lightning_bolt.thunder", 2, 0.5); } ghep(b, l, quayY(c.t * 0.07), 6.5 * em(c.doan(0, 14)) * (1 - em(c.doan(108, 118)))); if (c.t % 3 == 0) { tranDo(l, R * 0.45, 8, c.t * 0.04, 0xB070FF, 0xE8D8FF); vong(cong(d, 0, 0.3, 0), R, 0xB070FF, 2f, 60, c.t * 0.02); }
            if (c.t < 16 || c.t > 112) return; if (c.t % 5 == 0) for (int i = 0; i < tia; i++) set(c, PhapThuat.san(tron(d, R * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0.5)));
            if (c.t % 16 == 0) { int[] k = {0}; c.trung(d, R, luc, false, e -> { if (k[0]++ < 6) { c.w.strikeLightningEffect(e.getLocation()); doanThang(l, giua(e), 0xD8C0FF, 1.8f, 0.8); } }); c.tieng(d, "entity.lightning_bolt.thunder", 1.6, 0.7 + r.nextDouble() * 0.4); }
        });
    }

    // ---------- Đông Hoàng Chung ----------
    private void kimChung(Player p) {
        List<Phan> b = new ArrayList<>(); List<Vat> van = new ArrayList<>(); String chu = "東皇太一鎮世金鐘";
        pt.dien(p, null, 120, c -> { // chỉ dựng vành miệng, chữ và nét vòm để người bên trong vẫn nhìn được ra ngoài
            Location g = p.getLocation(); if (c.t == 0) { b.addAll(mo(c, "DONG_HOANG_CHUNG", g)); for (int i = 0; i < 16; i++) van.add(c.chu(String.valueOf(chu.charAt(i % 8)), 0xFFE070, g)); c.tieng(g, "block.bell.use", 1.8, 0.6); }
            double hien = em(c.doan(0, 8)) * (1 - em(c.doan(110, 120))); ghep(b, cong(g, 0, 4.1, 0), quayY(c.t * 0.05), 2.2 * hien); for (int i = 0; i < 16; i++) { double w = i % 8 * PI2 / 8 + c.t * 0.04 * (i < 8 ? 1 : -1); van.get(i).dat(tron(g, 2.3, w, i < 8 ? 0.7 : 2.3), quayY(Math.PI / 2 - w), 2.6 * hien); }
            if (c.t % 3 == 0) for (int i = 0; i < 6; i++) { double y = i * 0.55; vong(cong(g, 0, 0.1 + y, 0), 2.35 - y * y * 0.13, i % 2 == 0 ? 0xFFD040 : 0xFFF4C0, 1.3f, 20, c.t * 0.06 + i); } if (c.t % 40 == 20) c.tieng(g, "block.bell.resonate", 0.8, 1.1);
        });
    }

    // ---------- Thái Cực Âm Dương Bàn ----------
    private void songNgu(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h), d = a.clone().crossProduct(h).normalize(); List<Vat> v = new ArrayList<>(); double L = 22 + muc(p) * 2;
        pt.dien(p, null, 26, c -> {
            if (c.t == 0) { for (int i = 0; i < 20; i++) v.add(c.vat(i < 10 ? Material.QUARTZ_BLOCK : Material.BLACK_CONCRETE, o, i % 10 == 0 ? i < 10 ? 0xFFFFFF : 0x6040A0 : -1)); c.tieng(o, "block.beacon.power_select", 1.4, 0.8); c.tieng(o, "entity.warden.sonic_charge", 0.7, 1.7); }
            for (int i = 0; i < 20; i++) { double s = L * c.doan(0, 22) - (i % 10) * 0.75; if (s <= 0 || c.t >= 23) { v.get(i).an(o); continue; } double w = s * 0.55 + (i < 10 ? 0 : Math.PI), to = 0.85 * (1 - (i % 10) * 0.08); Location l = cong(cong(cong(o, h, 1 + s), a, Math.cos(w) * 1.5), d, Math.sin(w) * 1.5); v.get(i).dat(l, nhin(h).rotateZ((float) w), to); if (i % 10 == 0) mau(l, i < 10 ? 0xFFFFFF : 0x181020, 2.6f); }
            c.trung(cong(cong(o, h, 1 + L * c.doan(0, 22)), 0, -0.9, 0), 3, luc, true, e -> hieu(e, PotionEffectType.WEAKNESS, 60, 0));
        });
    }
    private void luongNghi(Player p) {
        List<Phan> b = new ArrayList<>(); Location g0 = p.getLocation(); pl.moiTruong.hoa(p, g0, 5, 1, 3, (x, z) -> thaiCuc(x, z, 5, 0));
        pt.dien(p, null, 48, c -> { Location g = p.getLocation(); if (c.t == 0) { b.addAll(mo(c, "THAI_CUC_BAN", g)); c.tieng(g, "block.beacon.activate", 1.2, 1.2); } ghep(b, cong(g, 0, 3.4 - 3.2 * em(c.doan(6, 40)), 0), new Quaternionf().rotateX((float) -Math.PI / 2).rotateZ(c.t * 0.12f), 3.4 * em(c.doan(0, 6)) * (1 - em(c.doan(40, 48)))); for (int i = 0; i < 8; i++) { double w = c.t * 0.3 + i * PI2 / 8; mau(tron(g, 1.6, w, (c.t * 0.07 + i * 0.35) % 2.8), i % 2 == 0 ? 0xFFFFFF : 0x302040, 1.7f); } });
    }
    /** Khối trắng hoặc đen của hình thái cực tại (x, z), quay một góc pha. */
    private static Material thaiCuc(double x0, double z0, double R, double pha) {
        double x = x0 * Math.cos(pha) - z0 * Math.sin(pha), z = x0 * Math.sin(pha) + z0 * Math.cos(pha), d1 = Math.hypot(x, z - R / 2), d2 = Math.hypot(x, z + R / 2); if (Math.hypot(x, z) > R - 0.9) return Material.GOLD_BLOCK;
        boolean trang = d1 < R / 2 || d2 >= R / 2 && x > 0; if (d1 < R * 0.13) trang = false; if (d2 < R * 0.13) trang = true; return trang ? Material.SMOOTH_QUARTZ : Material.BLACK_CONCRETE;
    }
    private void thaiCucDo(Player p, double R, double luc) {
        Location g = PhapThuat.san(p.getLocation()); pl.moiTruong.hoa(p, g, Math.min(R, 13.8), 2, 6, (x, z) -> thaiCuc(x, z, Math.min(R, 13.8), 0)); pl.moiTruong.toiTroi(g, R + 20, 130);
        pt.dien(p, null, 124, c -> {
            if (c.t == 0) { c.tieng(g, "block.end_portal.spawn", 0.7, 1.4); c.tieng(g, "block.beacon.activate", 1.6, 0.5); } double hien = em(c.doan(0, 12)); if (c.t % 3 == 0) { vong(cong(g, 0, 0.3, 0), R * hien, 0xFFFFFF, 2f, 56, c.t * 0.03); vong(cong(g, 0, 0.3, 0), R * hien * 0.5, 0x302040, 2f, 34, -c.t * 0.05); }
            for (int i = 0; i < 6; i++) { double s = (c.t * 0.02 + i / 6.0) % 1; Location l = tron(g, R * (1 - s), c.t * 0.12 + i * PI2 / 6, 0.6); mau(l, i % 2 == 0 ? 0xFFFFFF : 0x181020, 2.4f); HieuUng.hat(l, i % 2 == 0 ? "END_ROD" : "SMOKE", 1, 0.1, 0.1, 0.1, 0.01); }
            if (c.t >= 12 && c.t % 5 == 0) for (LivingEntity e : pl.thiTrien.quanh(p, g, R, null)) PhapThuat.keo(e, g, 0.3); if (c.t >= 12 && c.t % 18 == 0) { c.tieng(g, "block.amethyst_block.resonate", 1.4, 0.6); c.trung(g, R, luc, false, e -> hieu(e, PotionEffectType.SLOW, 30, 1)); }
        });
    }

    // ---------- Tru Tiên Kiếm Ảnh ----------
    private void songTram(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h); int mu = muc(p); double L = 22 + mu * 3, co = 6 + mu * 1.2; List<Vat> v = new ArrayList<>(); pl.moiTruong.rach(p, p.getLocation(), h, L, cg(p), 0, 6);
        pt.dien(p, null, 30, c -> {
            if (c.t == 0) { for (int i = 0; i < 2; i++) { v.add(c.vat(Material.NETHERITE_SWORD, o, 0xFF3020)); v.add(c.vat(Material.RED_STAINED_GLASS, o)); } c.tieng(o, "item.trident.riptide_3", 1.1, 0.8); }
            double s = c.t < 6 ? 0 : c.doan(6, 22), hien = em(c.doan(0, 5)) * (1 - em(c.doan(23, 30))); Location l = cong(o, h, 2.5 + L * s);
            for (int i = 0; i < 2; i++) { int d = i * 2 - 1; Vector truc = a.clone().multiply(d * 0.75).add(new Vector(0, 0.7, 0)); double vung = c.t < 6 ? (6 - c.t) * 0.16 * d : 0; Quaternionf q = doc(truc).rotateZ((float) vung); v.get(i * 2).dat(l, q, co * hien, co * hien, co * 0.6 * hien); v.get(i * 2 + 1).dat(cong(l, h, -0.4), q, 0.5 * hien, co * 1.2 * hien, 0.08 * hien); }
            if (c.t >= 6 && c.t < 23) { for (int i = -4; i <= 4; i++) { double k = i / 4.0 * co * 0.5; mau(cong(cong(l, a, k), 0, k * 0.9, 0), 0xFF4030, 2.2f); mau(cong(cong(l, a, k), 0, -k * 0.9, 0), 0xFFB060, 1.8f); } if (c.t % 4 == 2) c.tieng(l, "entity.player.attack.sweep", 1.3, 0.6); c.trung(cong(l, 0, -0.9, 0), co * 0.5 + 0.6, luc, true, e -> e.setFireTicks(70)); }
        });
    }
    private void truyAnh(Player p, double luc) {
        List<Vat> v = new ArrayList<>(); Location[] vt = {null, null}, tu = {null, null}; LivingEntity[] m = {null, null};
        pt.dien(p, null, 54, c -> {
            Location o = cong(p.getLocation(), 0, 2, 0); if (c.t == 0) { for (int i = 0; i < 2; i++) { v.add(c.vat(Material.NETHERITE_SWORD, o, 0xFF3020)); vt[i] = o; } }
            for (int i = 0; i < 2; i++) {
                int t = c.t - i * 8; if (t < 0) continue; int k = t % 15; if (t >= 45) { v.get(i).dat(vt[i] = noi(vt[i], o, 0.35), doc(new Vector(0, 1, 0)), 2.4 * (1 - c.doan(46, 54))); continue; }
                if (k == 0) { m[i] = dich(p, 22); tu[i] = vt[i]; c.tieng(vt[i], "item.trident.throw", 0.8, 1.6); } if (m[i] == null || !m[i].isValid() || m[i].isDead() || m[i].getWorld() != c.w) continue;
                Location d = giua(m[i]); Vector n = d.toVector().subtract(tu[i].toVector()); if (n.lengthSquared() < 0.1) n = new Vector(0, -1, 0); Vector nn = n.clone().normalize();
                vt[i] = k <= 7 ? noi(tu[i], d, vut(k / 7.0)) : cong(cong(d, nn, (k - 7) * 0.55), 0, (k - 7) * 0.4, 0); v.get(i).dat(vt[i], doc(nn), 2.6); mau(vt[i], 0xFF4030, 2f); mau(cong(vt[i], nn, -1), 0xFF9060, 1.5f);
                if (k == 7) { if (pl.thiTrien.trung(p, m[i])) c.danh(m[i], luc); HieuUng.hat(d, "SWEEP_ATTACK", 2, 0.4, 0.4, 0.4, 0); c.tieng(d, "entity.player.attack.crit", 1, 0.8); }
            }
        });
    }

    // ---------- Tử Điện Phi Luân ----------
    static List<Phan> luan(Canh c, Location l) { List<Phan> b = new ArrayList<>(); for (int i = 0; i < 10; i++) { double g = i * PI2 / 10; Phan f = phan(c.vat(i % 2 == 0 ? Material.AMETHYST_BLOCK : Material.PURPLE_STAINED_GLASS, l, i == 0 ? 0xB060FF : -1), 0, Math.cos(g) * 0.5, Math.sin(g) * 0.5, 0.08, 0.14, 0.42); f.xoay().rotateX((float) g + 0.35f); b.add(f); } b.add(phan(c.vat(Material.SEA_LANTERN, l), 0, 0, 0, 0.14, 0.24, 0.24)); return b; }
    private void giapKich(Player p, LivingEntity e, double luc) {
        List<List<Phan>> b = new ArrayList<>(); Location o = cong(p.getLocation(), 0, 1.4, 0); Location[] cuoi = {giua(e)};
        pt.dien(p, null, 34, c -> {
            if (c.t == 0) { b.add(luan(c, o)); b.add(luan(c, o)); c.tieng(o, "item.trident.riptide_2", 1, 1.5); } if (e.isValid() && e.getWorld() == c.w) cuoi[0] = giua(e); Location d = cuoi[0]; Vector n = d.toVector().subtract(o.toVector()), a = phai(n); double xa = Math.max(3, n.length()), s = em(c.doan(0, 15));
            for (int i = 0; i < 2; i++) { int k = i * 2 - 1; Location l = c.t <= 15 ? cong(noi(o, d, s), a, k * Math.sin(s * Math.PI) * xa * 0.45 + k * 0.7 * s) : cong(d, a, k * (0.7 + 4 * em(c.doan(20, 34)))); ghep(b.get(i), l, nhin(n).rotateX(c.t * 0.9f), 2.6 * em(c.doan(0, 4)) * (1 - em(c.doan(24, 34)))); mau(l, 0xB070FF, 2.4f); HieuUng.hat(l, "ELECTRIC_SPARK", 3, 0.3, 0.3, 0.3, 0.1); }
            if (c.t == 15 || c.t == 19) { set(c, PhapThuat.san(d)); vong(d, 2.4, 0xE0C8FF, 2f, 24, 0); c.tieng(d, "entity.lightning_bolt.impact", 1.3, 1.2); c.trung(cong(d, 0, -1, 0), 3.4 + muc(p) * 0.6, luc, false, x -> hieu(x, PotionEffectType.SLOW, 30, 2)); if (c.t == 15) pl.moiTruong.toiTroi(d, 30, 50); }
        });
    }
    private void luanVu(Player p, double luc) {
        List<List<Phan>> b = new ArrayList<>(); double R = 4.5 + muc(p) * 0.8;
        pt.dien(p, null, 80, c -> { Location g = cong(p.getLocation(), 0, 1.1, 0); if (c.t == 0) for (int i = 0; i < 2; i++) b.add(luan(c, g)); double hien = em(c.doan(0, 8)) * (1 - em(c.doan(72, 80))); for (int i = 0; i < 2; i++) { double w = c.t * 0.32 + i * Math.PI; Location l = tron(g, R * hien, w, 0); ghep(b.get(i), l, quayY(-w).rotateX(c.t * 0.9f), 2.4 * hien); for (int j = 1; j < 4; j++) mau(tron(g, R * hien, w - j * 0.18, 0), 0xB070FF, 2.2f - j * 0.4f); } if (c.t % 10 == 6) { c.tieng(g, "block.beehive.work", 0.8, 2); c.trung(p.getLocation(), R + 1, luc, false, e -> PhapTuong.set(g, giua(e), 0xD0B0FF, 0.5, 0)); } });
    }

    // ---------- Huyền Vũ, Hồ Lô, Liên Đài, Ngũ Sắc ----------
    private void huyenVu(Player p, double luc) {
        List<Phan> b = new ArrayList<>(); double R = 8 + muc(p) * 2; Set<UUID> da = new HashSet<>(); Location[] g0 = {null};
        pt.dien(p, null, 116, c -> {
            if (c.t < 100) { Location g = p.getLocation(); if (c.t == 0) { b.addAll(mo(c, "HUYEN_VU_PHIEN", g)); c.tieng(g, "item.armor.equip_turtle", 1.8, 0.6); } MoHinh.dong("HUYEN_VU_PHIEN", b, c.t * 1.6, 0); ghep(b, cong(g, 0, 1.2, 0), new Quaternionf(), 1.7 * em(c.doan(0, 8))); if (c.t % 5 == 0) cau(cong(g, 0, 1.1, 0), 2.1, 0x40D0B0, 1.2f, 22, c.t * 0.05); return; }
            if (c.t == 100) { g0[0] = PhapThuat.san(p.getLocation()); ghep(b, g0[0], new Quaternionf(), 0); pl.moiTruong.canh(p, He.THUY, g0[0], R, cg(p), 0, 0); c.tieng(g0[0], "item.shield.break", 1.5, 0.6); c.tieng(g0[0], "entity.generic.splash", 1.6, 0.5); }
            double rr = R * ham(c.doan(100, 114)); for (int y = 0; y < 3; y++) vong(cong(g0[0], 0, 0.4 + y * 0.7, 0), rr - y * 0.4, y == 2 ? 0xE0FFFF : 0x3C9CFF, 2.4f, (int) (16 + rr * 4), y * 0.1); for (LivingEntity e : pl.thiTrien.quanh(p, g0[0], rr, x -> !da.contains(x.getUniqueId()))) { da.add(e.getUniqueId()); c.danh(e, luc); hatTung(p, e, 1.5, 0.5); hieu(e, PotionEffectType.SLOW, 50, 1); }
        });
    }
    private void chanHoa(Player p, double luc) {
        double L = 14 + muc(p) * 2; Location dat = p.getLocation(); Vector h0 = phang(dat.getDirection()); List<Phan> b = new ArrayList<>(); pl.moiTruong.hoa(p, cong(dat, h0, L / 2), L / 2 + 2, 4, 4, (x, z) -> { double doc = x * h0.getX() + z * h0.getZ() + L / 2, ngang = Math.abs(-x * h0.getZ() + z * h0.getX()); return doc < 1.5 || doc > L || ngang > doc * 0.42 ? null : r.nextInt(4) == 0 ? Material.BLACKSTONE : r.nextInt(4) == 0 ? Material.NETHERRACK : Material.MAGMA_BLOCK; });
        pt.dien(p, null, 48, c -> {
            Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize(), a = phai(h), d = a.clone().crossProduct(h).normalize(); Location o = cong(cong(cong(m, h, 1.2), a, 0.9), 0, -0.2, 0); if (c.t == 0) b.addAll(mo(c, "HUYEN_THIEN_HO_LO", o)); ghep(b, o, doc(h), 2 * em(c.doan(0, 5)) * (1 - em(c.doan(42, 48)))); if (c.t < 5 || c.t > 42) return; if (c.t % 6 == 5) c.tieng(o, "entity.blaze.shoot", 1, 0.6);
            for (int i = 0; i < 16; i++) { double s = L * Math.pow(r.nextDouble(), 0.7) * c.doan(4, 10), w = r.nextDouble() * PI2, rr = s * 0.36 * Math.sqrt(r.nextDouble()); Location l = cong(cong(cong(o, h, 0.8 + s), a, Math.cos(w) * rr), d, Math.sin(w) * rr); if (i % 2 == 0) HieuUng.hat(l, "FLAME", 2, 0.15, 0.15, 0.15, 0.03); else mau(l, i % 3 == 0 ? 0xFFE080 : 0xFF5818, 2.6f); }
            if (c.t % 7 == 0) for (LivingEntity e : pl.thiTrien.quanh(p, p.getLocation(), L, x -> h.dot(giua(x).toVector().subtract(m.toVector()).normalize()) > 0.82)) { c.danh(e, luc); e.setFireTicks(Math.max(e.getFireTicks(), 100)); }
        });
    }
    private void thonVu(Player p, NguoiChoi n, double luc, double uy) {
        List<Phan> b = new ArrayList<>(); double R = 12 + muc(p) * 1.5;
        pt.dien(p, null, 48, c -> {
            Location g = p.getLocation(), o = cong(g, 0, 3.6, 0); if (c.t == 0) { b.addAll(mo(c, "HUYEN_THIEN_HO_LO", o)); c.tieng(g, "entity.warden.sonic_charge", 1, 1.3); } ghep(b, o, quayY(c.t * 0.2), 3.6 * em(c.doan(0, 6)) * (1 - em(c.doan(40, 48)))); Location mi = cong(o, 0, 1.7, 0);
            for (int i = 0; i < 18; i++) { double s = (c.t * 0.05 + i / 18.0) % 1, w = i * 2.4 + c.t * 0.22 + s * 4; mau(noi(tron(g, R * (1 - s), w, 0.6), mi, s * s), i % 3 == 0 ? 0x90E8FF : 0xE8F8FF, 1.9f); }
            if (c.t % 4 == 0) for (LivingEntity e : pl.thiTrien.quanh(p, g, R, null)) PhapThuat.keo(e, g, 0.5); if (c.t == 10 || c.t == 24 || c.t == 38) { c.trung(g, R, luc, false, e -> hieu(e, PotionEffectType.SLOW, 30, 1)); hoiLl(p, n, Math.min(0.15, 0.05 * uy)); c.tieng(g, "entity.generic.drink", 1.2, 0.6); }
        });
    }
    private void lienDai(Player p, double luc) {
        List<Phan> b = new ArrayList<>(); double R = He.PHAT.tam(cg(p)); Location g = PhapThuat.san(p.getLocation()); pl.moiTruong.canh(p, He.MOC, g, R * 0.6, 1, 0, 2); pl.moiTruong.canh(p, He.PHAT, g, R, cg(p), luc * 0.6, 8);
        pt.dien(p, null, 62, c -> {
            if (c.t == 0) { b.addAll(mo(c, "CUU_PHAM_LIEN_DAI", g)); c.tieng(g, "block.amethyst_block.chime", 1.6, 0.7); c.tieng(g, "block.beacon.activate", 1.2, 1.4); } ghep(b, cong(g, 0, 0.2, 0), quayY(c.t * 0.03), (4.5 + muc(p)) * em(c.doan(0, 14)) * (1 - em(c.doan(54, 62))));
            for (int i = 0; i < 5; i++) { double w = r.nextDouble() * PI2, rr = R * Math.sqrt(r.nextDouble()); HieuUng.hat(tron(g, rr, w, 0.4), "END_ROD", 1, 0.1, 0.1, 0.1, 0.05); mau(tron(g, rr, w, r.nextDouble() * 5), i % 2 == 0 ? 0xFFB0E0 : 0xFFF0B0, 1.8f); }
            if (c.t == 14) c.trung(g, R, luc, true, null); if (c.t > 14 && c.t < 28) vong(cong(g, 0, 0.5, 0), R * c.doan(14, 28), 0xFFF0B0, 2.4f, 50, 0); if (c.t == 20 || c.t == 40) hoi(p, 0.04);
        });
    }
    private void nguSac(Player p, int he) {
        int[] m = {0xFFE060, 0x60FF60, 0x4080FF, 0xFF4030, 0xC08040}; Vector f = phang(p.getLocation().getDirection());
        pt.dien(p, null, 24, c -> { Location g = cong(cong(p.getLocation(), f, -0.8), 0, 1.9, 0); double k = 1.8 * em(c.doan(0, 6)); for (int i = 0; i < 5; i++) { double w = i * PI2 / 5 + c.t * 0.12; Location l = cong(cong(g, phai(f), Math.cos(w) * k), 0, Math.sin(w) * k, 0); mau(l, m[i], i == he ? 3.4f : 1.6f); } if (c.t == 0) c.tieng(g, "entity.ender_dragon.flap", 1, 1.5); });
    }
}
