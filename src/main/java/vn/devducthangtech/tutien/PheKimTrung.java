package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Phệ Kim Trùng Kinh (v1.19.0): Trùng Số 0-100 tích khi giao chiến, bốn chiêu và nội tại Phệ Linh Chi Trùng.
 * Mọi mô hình (trùng, phân thân, thương, cánh) ghép từ khối nhỏ, không cần resource pack.
 */
final class PheKimTrung {
    static final int VANG = 0xF5B700, DONG = 0x3B2A1A, TU_KIM = 0x9B30FF, NGOC = 0x3CEBC5;
    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl; private final PhapTuong pt; private final Random r = new Random();
    private static final class Dan { PhapTuong.Canh canh; double luc; double[] hp; int[] lao; UUID[] dich; long lanHop; boolean tuBao; }
    private final Map<UUID, Dan> phanThan = new HashMap<>();
    private final Map<UUID, Long> cuong = new HashMap<>();
    private final Map<UUID, PhapTuong.Canh> cau = new HashMap<>();
    private boolean dangHop;

    PheKimTrung(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; }

    // ---------- Trùng Số ----------
    private PhaBao.ThongTin hap(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n != null && n.oMon[0] != null && n.oMon[0].pb() != null && n.oMon[0].pb().loai() == PhaBao.Loai.TRUNG_HAP) return n.oMon[0].pb();
        for (var i : new org.bukkit.inventory.ItemStack[]{p.getInventory().getItemInMainHand(), p.getInventory().getItemInOffHand()}) { PhaBao.ThongTin t = PhaBao.doc(i); if (t != null && t.loai() == PhaBao.Loai.TRUNG_HAP) return t; }
        return null;
    }
    void tich(Player p, double x) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || !BoCongPhap.TRUNG.co(n)) return;
        n.trungSo = Math.max(0, Math.min(100, n.trungSo + (x > 0 && hap(p) != null ? x * 1.2 : x)));
    }
    boolean cuongTrung(UUID id) { return cuong.getOrDefault(id, 0L) > System.currentTimeMillis(); }

    void giay() {
        cuong.values().removeIf(x -> x < System.currentTimeMillis());
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || !BoCongPhap.TRUNG.co(n) || p.isDead()) continue;
            boolean danh = pl.giaoChien(p.getUniqueId(), 10_000);
            if (danh) { tich(p, 2); BoCongPhap.ngo(pl, p, n, BoCongPhap.TRUNG, 0.5); }
            PhapTuong.Canh c = cau.get(p.getUniqueId());
            if (danh && n.trungSo >= 30 && (c == null || !pt.con(c))) cau.put(p.getUniqueId(), cauTrung(p, n));
            if (danh && !n.cheDoSkill) pl.thanhNho(p, "&6Trùng Số: &e" + (int) n.trungSo + "/100 " + thanh(n.trungSo, 100, "&e") + (cuongTrung(p.getUniqueId()) ? " &5Cuồng Trùng" : ""));
        }
        cau.values().removeIf(x -> !pt.con(x)); phanThan.values().removeIf(x -> !pt.con(x.canh));
    }
    static String thanh(double x, double max, String mau) { int k = (int) Math.max(0, Math.min(10, Math.round(x * 10 / max))); return "&8[" + mau + "|".repeat(k) + "&8" + "-".repeat(10 - k) + "]"; }

    /** Cứ 30 Trùng Số có một quả cầu trùng bay quanh thân, tối đa 3 quả. */
    private PhapTuong.Canh cauTrung(Player p, NguoiChoi n) {
        List<List<Phan>> q = new ArrayList<>();
        return pt.dien(p, null, 12000, c -> {
            Location o = p.getLocation(); int so = (int) Math.min(3, n.trungSo / 30);
            if (c.t == 0) for (int i = 0; i < 3; i++) q.add(trung(c, o));
            if (so == 0 || c.t % 20 == 0 && !pl.giaoChien(p.getUniqueId(), 15_000)) { c.ket(); return; }
            for (int i = 0; i < 3; i++) { double g = c.t * 0.12 + i * PI2 / Math.max(1, so); veTrung(q.get(i), tron(o, 1.15, g, 1.1 + Math.sin(c.t * 0.1 + i) * 0.25), huongTron(g), i < so ? 1.5 : 0, c.t + i * 3); }
        });
    }
    private static Vector huongTron(double g) { return new Vector(-Math.sin(g), 0, Math.cos(g)); }

    // ---------- mô hình ----------
    /** Một con trùng: thân vàng, đầu đồng đen, hai cánh kính vỗ liên tục. Đầu hướng +Z. */
    private static List<Phan> trung(PhapTuong.Canh c, Location l) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(Material.GOLD_BLOCK, l), 0, 0, -0.04, 0.2, 0.16, 0.32));
        b.add(phan(c.vat(Material.BLACK_TERRACOTTA, l), 0, -0.01, 0.17, 0.15, 0.13, 0.14));
        for (int s = -1; s <= 1; s += 2) b.add(phan(c.vat(Material.YELLOW_STAINED_GLASS, l), s * 0.2, 0.1, -0.05, 0.3, 0.02, 0.2));
        return b;
    }
    private static void veTrung(List<Phan> b, Location l, Vector h, double co, int t) {
        for (int i = 2; i < 4; i++) b.get(i).xoay().identity().rotateZ((i == 2 ? -1 : 1) * (0.25f + 0.65f * (float) Math.sin(t * 2.1)));
        ghep(b, l, nhin(h), co);
    }
    /** Phân thân giáp đồng đen viền vàng, cao khoảng 1.9 khối, tay cầm thương chĩa +Z. */
    private static List<Phan> phanThanMau(PhapTuong.Canh c, Location l) {
        List<Phan> b = new ArrayList<>(); Material d = Material.BLACK_TERRACOTTA, v = Material.GOLD_BLOCK;
        b.add(phan(c.vat(d, l), 0, 1.68, 0, 0.44, 0.44, 0.44));      // đầu
        b.add(phan(c.vat(v, l), 0, 1.9, 0, 0.5, 0.1, 0.5));          // vành mũ
        b.add(phan(c.vat(v, l), 0, 1.68, 0.23, 0.3, 0.06, 0.03));    // khe mắt
        b.add(phan(c.vat(d, l), 0, 1.1, 0, 0.52, 0.68, 0.3));        // thân
        b.add(phan(c.vat(v, l), 0, 1.22, 0.155, 0.3, 0.3, 0.03));    // hộ tâm
        for (int s = -1; s <= 1; s += 2) {
            b.add(phan(c.vat(v, l), s * 0.38, 1.38, 0, 0.26, 0.16, 0.36));  // giáp vai
            Phan tay = phan(c.vat(d, l), s * 0.36, 1.08, 0.14, 0.18, 0.2, 0.52); tay.xoay().rotateX(0.35f); b.add(tay);
            b.add(phan(c.vat(d, l), s * 0.14, 0.42, -0.06, 0.22, 0.72, 0.24)); // chân
        }
        b.addAll(thuong(c, l, 0.36, 1.0, 0.45));
        return b;
    }
    /** Phệ Kim Trùng Thương dài 2.6 khối, mũi ba ngạnh về +Z. */
    private static List<Phan> thuong(PhapTuong.Canh c, Location l, double x, double y, double z) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(Material.BLACK_TERRACOTTA, l), x, y, z, 0.07, 0.07, 2.0));
        b.add(phan(c.vat(Material.GOLD_BLOCK, l, VANG), x, y, z + 1.3, 0.1, 0.1, 0.62));
        for (int s = -1; s <= 1; s += 2) { Phan f = phan(c.vat(Material.GOLD_BLOCK, l), x + s * 0.13, y, z + 1.12, 0.06, 0.08, 0.42); f.xoay().rotateY(s * 0.25f); b.add(f); }
        b.add(phan(c.vat(Material.AMETHYST_BLOCK, l), x, y, z + 0.95, 0.17, 0.17, 0.14));
        return b;
    }

    // ---------- sát thương ----------
    private static boolean coThuan(NguoiChoi n, Player q) { return q.getAbsorptionAmount() > 0 || n != null && (n.hoTheDen > System.currentTimeMillis() || n.thuanLoai != null && n.thuanBen > 0); }
    /** Đòn của trùng: +35% lên hộ thuẫn, 25% gặm 3-6% linh lực và hoàn nửa cho chủ. */
    private void can(PhapTuong.Canh c, LivingEntity e, double luc, boolean bay) {
        Player p = c.p; NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        if (bay) luc *= 1 + 0.004 * n.trungSo;
        if (e instanceof Player q) {
            NguoiChoi m = pl.kho.lay(q.getUniqueId()); boolean th = coThuan(m, q);
            if (th) luc *= hap(p) != null ? 1.45 : 1.35;
            if (bay && (th || m != null && m.linhLuc > 0) && c.daTrung.add(q.getUniqueId())) tich(p, 12);
            if (m != null && r.nextInt(4) == 0) {
                double x = Math.min(m.linhLuc, pl.luat.chiSoTong(q, m).linhLuc() * (0.03 + r.nextDouble() * 0.03));
                m.linhLuc -= x; n.linhLuc = Math.min(pl.luat.chiSoTong(p, n).linhLuc(), n.linhLuc + x * 0.5);
                bui(cong(q.getLocation(), 0, 1.2, 0), NGOC, 1.3f, 6, 0.3, 0.3, 0.3);
            }
        }
        dangHop = true; try { c.danh(e, luc); } finally { dangHop = false; }
    }
    private static boolean con(LivingEntity e, World w) { return e != null && e.isValid() && !e.isDead() && e.getWorld() == w; }

    // ---------- Chiêu 1: Phệ Kim Quần Công ----------
    PhapTuong.Canh quanCong(Player p, double luc, int cg) {
        LivingEntity e = pl.docQuyen.dich(p, 24); if (e == null) { pl.thanhNho(p, "&7Chưa khóa được mục tiêu để thả trùng."); return null; }
        double nhip = luc * (cg >= 3 ? 1.136 : 1) / 5; int so = cg >= 2 ? 12 : 8; List<List<Phan>> b = new ArrayList<>(); Location[] cuoi = {e.getLocation()};
        return pt.dien(p, KyNang.PK_QUAN_CONG, 78, c -> {
            Location tay = cong(p.getLocation(), 0, 1.3, 0);
            if (c.t == 0) { for (int i = 0; i < so; i++) b.add(trung(c, tay)); c.tieng(tay, "entity.bee.loop_aggressive", 1.4, 0.7); }
            if (con(e, c.w)) cuoi[0] = e.getLocation(); else if (c.t < 62) c.t = 62;
            double di = em(c.doan(0, 12)), ve = em(c.doan(62, 78));
            for (int i = 0; i < so; i++) {
                double g = c.t * (0.28 + i % 3 * 0.05) * (i % 2 == 0 ? 1 : -1) + i * PI2 / so, cao = 0.4 + (i * 0.618 % 1) * 1.7;
                Location vay = tron(cuoi[0], 0.9 + 0.35 * Math.sin(c.t * 0.2 + i), g, cao), l = c.t < 62 ? noi(tay, vay, di) : noi(vay, tay, ve);
                veTrung(b.get(i), l, c.t < 12 ? cuoi[0].toVector().subtract(p.getLocation().toVector()) : c.t < 62 ? huongTron(g).multiply(i % 2 == 0 ? 1 : -1) : tay.toVector().subtract(cuoi[0].toVector()), 1.25 * (1 - 0.8 * ve), c.t + i);
                if (c.t % 2 == 0) mau(l, VANG, 0.8f);
            }
            if (c.t >= 12 && c.t < 62 && (c.t - 12) % 10 == 0 && con(e, c.w) && pl.thiTrien.trung(p, e)) {
                can(c, e, nhip, true); bui(cong(cuoi[0], 0, 1, 0), VANG, 1.4f, 12, 0.4, 0.6, 0.4); c.tieng(cuoi[0], "entity.silverfish.hurt", 1, 0.6);
                if (cg >= 2) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 14, 0, false, true, false));
                if (cg >= 3) HieuUng.hat(cong(cuoi[0], 0, 1, 0), "DAMAGE_INDICATOR", 4, 0.3, 0.3, 0.3, 0.05);
            }
            if (c.t == 77) { tich(p, 10); if (cg >= 3 && con(e, c.w)) can(c, e, nhip * 0.5, false); }
        });
    }

    // ---------- Chiêu 2: Trùng Phân Thân ----------
    PhapTuong.Canh phanThan(Player p, double luc, int cg) {
        PhaBao.ThongTin h = hap(p); int so = cg >= 3 || cg == 2 && h != null ? 4 : cg == 2 ? 2 : 1, dai = cg >= 2 ? 320 : 240;
        Dan d = new Dan(); d.luc = luc; d.hp = new double[so]; d.lao = new int[so]; d.dich = new UUID[so]; Arrays.fill(d.hp, pl.mauToiDa(p) * 0.35);
        List<List<Phan>> b = new ArrayList<>(); Location[] dung = new Location[so];
        d.canh = pt.dien(p, KyNang.PK_PHAN_THAN, dai, c -> {
            Location o = p.getLocation(); Vector f = phang(o.getDirection()), ph = phai(f);
            if (c.t == 0) { for (int i = 0; i < so; i++) b.add(phanThanMau(c, o)); c.tieng(o, "block.beehive.exit", 1.5, 0.6); c.tieng(o, "item.armor.equip_netherite", 1.2, 0.8); }
            if (d.tuBao) { noTung(c, d, dung); c.ket(); return; }
            boolean het = true; double hien = em(c.doan(0, 10)) * (1 - em(c.doan(dai - 10, dai)));
            for (int i = 0; i < so; i++) {
                if (d.hp[i] <= 0) { ghep(b.get(i), o, new Quaternionf(), 0); continue; }
                het = false; int s = i % 2 == 0 ? 1 : -1; double xa = i < 2 ? 1.6 : 2.6, lui = i < 2 ? -0.5 : -1.3;
                Location nha = cong(cong(o, ph, s * xa), f, lui).add(0, 0.25 + 0.12 * Math.sin(c.t * 0.12 + i), 0), l = nha; Vector mat = f;
                Entity e = d.dich[i] == null ? null : Bukkit.getEntity(d.dich[i]);
                if (d.lao[i] > 0 && e instanceof LivingEntity le && con(le, c.w)) {
                    // 12 nhịp: lao tới 5, đâm ở nhịp 5, lùi về 7
                    int k = 12 - --d.lao[i]; Vector v = le.getLocation().toVector().subtract(nha.toVector()); double cach = Math.max(0, v.length() - 1.7), t = k <= 5 ? ham(k / 5.0) : 1 - em((k - 5) / 7.0);
                    if (v.lengthSquared() > 0.01) { mat = v.clone(); l = cong(nha, v.normalize(), cach * t); }
                    if (k == 5) { can(c, le, d.luc * 0.35, false); bui(cong(le.getLocation(), 0, 1, 0), VANG, 1.5f, 8, 0.2, 0.3, 0.2); c.tieng(le.getLocation(), "item.trident.hit", 0.8, 1.4); }
                } else d.lao[i] = 0;
                dung[i] = l; ghep(b.get(i), l, nhin(phang(mat)), hien);
                if (c.t % 3 == 0) mau(cong(l, 0, 0.1, 0), NGOC, 1.1f);
            }
            if (het) c.ket();
        });
        phanThan.put(p.getUniqueId(), d);
        return d.canh;
    }
    private void noTung(PhapTuong.Canh c, Dan d, Location[] dung) {
        for (int i = 0; i < dung.length; i++) {
            if (d.hp[i] <= 0 || dung[i] == null) continue; Location l = cong(dung[i], 0, 1, 0);
            HieuUng.hat(l, "EXPLOSION_LARGE", 2, 0.4, 0.4, 0.4, 0); bui(l, VANG, 2f, 40, 1.2, 0.9, 1.2); c.tieng(l, "entity.generic.explode", 1.1, 1.3);
            for (LivingEntity e : pl.thiTrien.quanh(c.p, l, 3.5, null)) can(c, e, d.luc * 0.9, false);
        }
    }
    int soPhanThan(Player p) { Dan d = phanThan.get(p.getUniqueId()); return d == null || !pt.con(d.canh) ? 0 : (int) Arrays.stream(d.hp).filter(x -> x > 0).count(); }
    /** Bấm lại Trùng Phân Thân: tất cả tự bạo. */
    boolean tuBao(Player p) { if (soPhanThan(p) == 0) return false; phanThan.get(p.getUniqueId()).tuBao = true; return true; }
    boolean hoiPhanThan(Player p) { if (soPhanThan(p) == 0) return false; Arrays.fill(phanThan.get(p.getUniqueId()).hp, pl.mauToiDa(p) * 0.35); return true; }
    /** Chủ đánh trúng ai thì phân thân lao vào đâm theo. */
    void hopKich(Player p, LivingEntity e) {
        if (dangHop) return; Dan d = phanThan.get(p.getUniqueId()); long gio = System.currentTimeMillis();
        if (d == null || gio - d.lanHop < 700 || !pt.con(d.canh) || e.getLocation().distanceSquared(p.getLocation()) > 400) return;
        d.lanHop = gio; for (int i = 0; i < d.hp.length; i++) if (d.hp[i] > 0 && d.lao[i] == 0) { d.lao[i] = 12; d.dich[i] = e.getUniqueId(); }
    }
    /** Đòn đánh vào chủ lan sang phân thân; hỏa và lôi quét gấp ba. */
    void lan(Player p, double x, String he) {
        Dan d = phanThan.get(p.getUniqueId()); if (d == null || !pt.con(d.canh)) return; boolean khac = "HOA".equals(he) || "LOI".equals(he);
        for (int i = 0; i < d.hp.length; i++) if (d.hp[i] > 0) { d.hp[i] -= khac ? x * 3 : x; if (d.hp[i] <= 0) p.getWorld().playSound(p.getLocation(), "entity.item.break", 1f, 0.6f); if (!khac) return; }
    }

    // ---------- Chiêu 3: Phệ Kim Trùng Thương ----------
    PhapTuong.Canh trungThuong(Player p, double luc, int cg) {
        Vector h = p.getEyeLocation().getDirection().normalize(), ngang = h.clone().setY(Math.max(-0.25, Math.min(0.35, h.getY()))).normalize();
        double xa = cg >= 2 ? 10 : 7; int so = soPhanThan(p); double them = luc * (cg >= 2 ? 0.25 : 0.375) * so; List<Phan> th = new ArrayList<>(); List<List<Phan>> phu = new ArrayList<>(); LivingEntity[] dau = {null};
        pl.phapThien.mienTruTam(p); Location goc0 = p.getLocation();
        return pt.dien(p, KyNang.PK_TRUNG_THUONG, 22, c -> {
            Location o = cong(p.getLocation(), 0, 1.1, 0);
            if (c.t == 0) { th.addAll(thuong(c, o, 0, 0, 0)); for (int i = 0; i < so; i++) phu.add(thuong(c, o, 0, 0, 0)); c.tieng(o, "item.trident.riptide_2", 1.2, 1.1); }
            if (c.t >= 1 && c.t <= 5) { p.setVelocity(ngang.clone().multiply(xa / 5.5)); p.setFallDistance(0); }
            if (c.t == 6) p.setVelocity(ngang.clone().multiply(0.15));
            Location mui = cong(o, h, 1.2 + 1.2 * ham(c.doan(0, 6))); ghep(th, mui, new Quaternionf(nhin(h)).rotateZ(c.t * 0.8f), 1.5 * (1 - em(c.doan(14, 22))));
            for (int i = 0; i < 4; i++) { double g = c.t * 0.9 + i * PI2 / 4; mau(cong(cong(mui, phai(h), Math.cos(g) * 0.7), 0, Math.sin(g) * 0.7, 0), i % 2 == 0 ? VANG : NGOC, 1.2f); }
            // Máy chủ thấy người chơi trễ theo ping nên quét cả điểm mũi thương phải tới, không chỉ chỗ đang đứng
            Set<LivingEntity> gan = new LinkedHashSet<>(); if (c.t <= 7) { gan.addAll(pl.thiTrien.quanh(p, p.getLocation(), 3, null)); gan.addAll(pl.thiTrien.quanh(p, cong(goc0, ngang, xa * c.doan(0, 6)), 2.5, null)); }
            for (LivingEntity e : gan) if (!c.daTrung.contains(e.getUniqueId())) { c.daTrung.add(e.getUniqueId()); if (dau[0] == null) dau[0] = e; can(c, e, luc, false); tich(p, 6); c.tieng(e.getLocation(), "item.trident.hit", 1.2, 0.8); }
            // Thương của phân thân từ hai bên hội tụ vào mục tiêu đầu tiên
            Location dich = con(dau[0], c.w) ? cong(dau[0].getLocation(), 0, 1, 0) : cong(o, h, 5);
            for (int i = 0; i < so; i++) { double g = i * PI2 / so + 0.6; Location tu = tron(dich, 5, g, 2.2), l = noi(tu, dich, vut(c.doan(4, 12))); ghep(phu.get(i), l, nhin(dich.toVector().subtract(tu.toVector())), em(c.doan(2, 5)) * (1 - em(c.doan(13, 18)))); mau(l, VANG, 1.1f); }
            if (c.t == 12 && so > 0 && con(dau[0], c.w)) { can(c, dau[0], them, false); bui(dich, VANG, 2f, 30, 0.5, 0.6, 0.5); c.tieng(dich, "block.anvil.land", 0.8, 1.6); }
        });
    }

    /** Chiêu của pháp khí Phệ Kim Trùng Thương: phóng thương xuyên 14 ô rồi thu về tay. */
    void xuyenPha(Player p, double luc) {
        Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(); var tuong = p.getWorld().rayTraceBlocks(o, h, 14, FluidCollisionMode.NEVER, true);
        double xa = tuong == null ? 14 : Math.max(1.5, tuong.getHitPosition().distance(o.toVector()) - 1); List<Phan> th = new ArrayList<>();
        pt.dien(p, null, 22, c -> {
            if (c.t == 0) { th.addAll(thuong(c, o, 0, 0, 0)); c.tieng(o, "item.trident.throw", 1.2, 0.9); c.tieng(o, "entity.bee.loop_aggressive", 0.8, 1.2); }
            boolean ve = c.t > 11; Location goc = ve ? p.getEyeLocation() : o, cuoi = cong(o, h, xa), l = noi(cong(goc, h, 1), cuoi, ve ? 1 - em(c.doan(11, 21)) : ham(c.doan(0, 9))).add(0, -0.25, 0);
            ghep(th, l, new Quaternionf(nhin(h)).rotateZ(c.t * 0.9f), 1.25);
            for (int i = 0; i < 3; i++) { double g = c.t * 1.1 + i * PI2 / 3; mau(cong(cong(l, phai(h), Math.cos(g) * 0.5), 0, Math.sin(g) * 0.5, 0), i == 0 ? NGOC : VANG, 1.1f); }
            if (c.t <= 10) for (LivingEntity e : pl.thiTrien.quanh(p, cong(l, 0, -0.9, 0), 2, x -> !c.daTrung.contains(x.getUniqueId()))) { c.daTrung.add(e.getUniqueId()); can(c, e, luc, false); tich(p, 6); hopKich(p, e); c.tieng(e.getLocation(), "item.trident.hit", 1, 0.9); }
        });
    }
    /** Đâm thường bằng Phệ Kim Trùng Thương: trả về hệ số sát thương. */
    double damThuong(Player p, Entity e) { tich(p, 6); return e instanceof Player q && coThuan(pl.kho.lay(q.getUniqueId()), q) ? hap(p) != null ? 1.45 : 1.35 : 1; }

    // ---------- Chiêu 4: Tử Kim Trùng Vương ----------
    PhapTuong.Canh trungVuong(Player p, double luc, int cg) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return null;
        if (n.trungSo < 50) { pl.thanhNho(p, "&cCần tối thiểu 50 Trùng Số &7(đang có " + (int) n.trungSo + ")"); return null; }
        n.trungSo -= 50; double st = luc * (cg >= 3 ? 1.186 : 1); List<Phan> canhTrai = new ArrayList<>(), canhPhai = new ArrayList<>(); List<List<Phan>> bay = new ArrayList<>(); Vector[] h = {phang(p.getLocation().getDirection())};
        return pt.dien(p, KyNang.PK_TRUNG_VUONG, 64, c -> {
            Location o = p.getLocation(); if (c.t < 26) h[0] = phang(o.getDirection());
            if (c.t == 0) {
                for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) {
                    double dai = 3.6 - i * 0.45; Phan m = phan(c.vat(i % 2 == 0 ? Material.YELLOW_STAINED_GLASS : Material.ORANGE_STAINED_GLASS, o, i == 0 ? VANG : -1), s * dai * 0.45, 1.9 - i * 0.62, -i * 0.05, dai, 0.5, 0.05); m.xoay().rotateZ(s * (0.6f - i * 0.28f)); (s < 0 ? canhTrai : canhPhai).add(m);
                    Phan g = phan(c.vat(Material.GOLD_BLOCK, o), s * dai * 0.45, 2.15 - i * 0.62, -i * 0.05, dai, 0.07, 0.07); g.xoay().rotateZ(s * (0.6f - i * 0.28f)); (s < 0 ? canhTrai : canhPhai).add(g);
                }
                for (int i = 0; i < 10; i++) bay.add(trung(c, o));
                c.tieng(o, "entity.wither.spawn", 0.9, 1.5); c.tieng(o, "entity.bee.loop_aggressive", 2, 0.5);
            }
            // Sương tím bùng cao 10-14 khối
            if (c.t < 40) for (int i = 0; i < 7; i++) { double y = r.nextDouble() * (10 + 4 * c.doan(0, 26)), g = r.nextDouble() * PI2; Location l = tron(o, 1 + r.nextDouble() * 2.6, g, y); HieuUng.hat(l, "WITCH", 1, 0.2, 0.3, 0.2, 0.01); mau(l, TU_KIM, 2f); }
            double hien = em(c.doan(2, 16)) * (1 - em(c.doan(52, 64))), vo = 0.35 * Math.sin(c.t * 0.45); Location lung = cong(cong(o, h[0], -0.5), 0, 0.7, 0);
            ghep(canhTrai, lung, new Quaternionf(nhin(h[0])).rotateY((float) vo), hien * 1.35); ghep(canhPhai, lung, new Quaternionf(nhin(h[0])).rotateY((float) -vo), hien * 1.35);
            if (c.t >= 6 && c.t < 34 && c.t % 2 == 0) { double k = em(c.doan(6, 22)); anDung(cong(cong(o, h[0], 2.6), 0, 1.8, 0), h[0], 3.2 * k, c.t * 0.12, VANG); anDung(cong(cong(o, h[0], 3), 0, 1.8, 0), h[0], 1.9 * k, -c.t * 0.16, TU_KIM); }
            double lao = ham(c.doan(26, 40));
            for (int i = 0; i < 10; i++) { double g = c.t * 0.3 + i * PI2 / 10, rr = c.t < 26 ? 2.4 : 1.2 + 3 * lao; Location l = cong(cong(o, h[0], 2.4 + 11 * lao), phai(h[0]), Math.cos(g) * rr).add(0, 1.8 + Math.sin(g) * rr * 0.6, 0); veTrung(bay.get(i), l, h[0], 2.6 * hien, c.t + i); }
            if (c.t == 26) {
                c.tieng(o, "entity.warden.sonic_boom", 1.4, 1.2); c.tieng(o, "entity.generic.explode", 1.2, 0.8);
                for (double d = 2; d <= 12; d += 1.2) bui(cong(cong(o, h[0], d), 0, 1.2, 0), d % 2 < 1 ? VANG : TU_KIM, 2.2f, 14, d * 0.18, 0.8, d * 0.18);
                for (LivingEntity e : pl.thiTrien.quanh(p, o, 13, x -> { Vector v = x.getLocation().toVector().subtract(o.toVector()).setY(0); return v.lengthSquared() < 6 || v.normalize().dot(h[0]) > 0.45; })) {
                    can(c, e, st, false);
                    if (cg >= 2) {
                        if (e instanceof Player q) { NguoiChoi m = pl.kho.lay(q.getUniqueId()); if (q.getAbsorptionAmount() > 0) q.setAbsorptionAmount(0); else if (m != null) m.hoTheDen = 0; if (cg >= 3) pl.docQuyen.khoaHoiTam(q, 80); }
                        else { Vector v = e.getLocation().toVector().subtract(o.toVector()).setY(0); if (v.lengthSquared() > 0.01) e.setVelocity(v.normalize().multiply(1.3).setY(0.5)); }
                    }
                }
                if (cg >= 2) { cuong.put(p.getUniqueId(), System.currentTimeMillis() + 6000); T.gui(p, "&5✦ Cuồng Trùng! &7+25% sát thương trong 6 giây."); }
                else { p.setHealth(Math.max(1, p.getHealth() - pl.mauToiDa(p) * 0.12)); pl.docQuyen.moiMetTam(p, 80); T.gui(p, "&4✦ Trùng vương phản phệ: &7mất 12% máu, mỏi mệt 4 giây."); }
            }
        });
    }
    void xoa(UUID id) { phanThan.remove(id); cuong.remove(id); cau.remove(id); }
}
