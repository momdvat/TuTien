package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Pháp bảo ma đạo Vạn Hồn Phiên (v1.19.0): Hồn Lực 0-100, phất phiên, nhiếp hồn và hắc triều gọi oán linh. */
final class VanHonPhien {
    private static final double PI2 = Math.PI * 2; private static final int LAM = 0x7FA8D8, XAM = 0xC8D0DC, DEN = 0x140A1E, U = 0x35E0C0;
    private static final class Tu { long dau, cuoi; PhapTuong.Canh canh; }
    private static final class Vung { Player chu; Location tam; double r, luc; boolean maTu; PhapTuong.Canh canh; List<LivingEntity> dich = List.of(); final List<Vex> hon = new ArrayList<>(); final Map<UUID, Long> lanCan = new HashMap<>(); }
    private final TuTienPlugin pl; private final PhapTuong pt; private final Random r = new Random();
    private final Map<UUID, Tu> tu = new HashMap<>(); private final Map<UUID, Vung> vung = new HashMap<>(); private final Map<UUID, Long> choPhat = new HashMap<>(), choNhiep = new HashMap<>(), choTrieu = new HashMap<>(), lanBam = new HashMap<>(); private int dem;

    private static TuTienPlugin goc; private boolean thu; // thu: đang bắn thử, bỏ qua mọi chi phí
    /** Chiêu 1-3 từ ô 1, menu hoặc lệnh thử. */
    boolean chieu(Player p, PhaBao.ThongTin t, int k, boolean thu) {
        this.thu = thu; try { return k == 1 ? phat(p, t) : k == 2 ? nhiepNgay(p, t) : trieu(p, t); } finally { this.thu = false; }
    }
    long conCho(UUID id, int k) { return Math.max(0, (k == 1 ? choPhat : k == 2 ? choNhiep : choTrieu).getOrDefault(id, 0L) - System.currentTimeMillis()); }
    private boolean nhiepNgay(Player p, PhaBao.ThongTin t) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); long c = conCho(p.getUniqueId(), 2); if (!thu && n != null && !n.boHoiChieu && c > 0) { pl.thanhNho(p, "&cHuyền Âm Nhiếp Hồn còn " + T.so(c / 1000.0) + "s"); return false; }
        return nhiep(p, t, 0.6);
    }
    VanHonPhien(TuTienPlugin pl) { goc = pl; this.pl = pl; this.pt = pl.phapThuat.pt; Bukkit.getScheduler().runTaskTimer(pl, this::nhip, 2, 2); }

    static double toiDa(PhaBao.Pham p) { return p.ordinal() >= 3 ? 100 : p.ordinal() >= 1 ? 80 : 60; }
    private static int soHon(PhaBao.Pham p) { return new int[]{6, 8, 10, 12, 14}[p.ordinal()]; }
    /** Bách Hồn (Hạ) 80, Thiên Hồn (Trung, Thượng) 110-140, Vạn Hồn (Cực, Tiên) 160-200. */
    private double rong(PhaBao.Pham p) { return pl.sieuPham.bat() ? pl.sieuPham.banKinh(SieuPham.Kieu.VAN_HON, p.ordinal() / 4.0) : p.ordinal() >= 3 ? 14 : p.ordinal() >= 1 ? 11 : 8; }
    /** Phiên đang dùng được: cầm tay hoặc đeo ở ô 1. */
    static PhaBao.ThongTin cam(Player p) {
        PhaBao.ThongTin t = camTay(p); if (t != null) return t; NguoiChoi n = goc.kho.lay(p.getUniqueId());
        OTrangBi.Mon m = n == null ? null : n.oMon[0]; return m != null && m.pb() != null && m.pb().loai() == PhaBao.Loai.VAN_HON_PHIEN && n.canhGioi >= m.pb().pham().canhGioi ? m.pb() : null;
    }
    static PhaBao.ThongTin camTay(Player p) {
        PhaBao.ThongTin t = PhaBao.doc(p.getInventory().getItemInMainHand()); if (t != null && t.loai() == PhaBao.Loai.VAN_HON_PHIEN) return t;
        t = PhaBao.doc(p.getInventory().getItemInOffHand()); return t != null && t.loai() == PhaBao.Loai.VAN_HON_PHIEN ? t : null;
    }
    /** Nạp hồn cho phiên đang cầm. */
    boolean hon(Player p, double x) {
        PhaBao.ThongTin t = cam(p); NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (t == null || n == null) return false;
        double max = toiDa(t.pham()); if (n.honLuc >= max) return false; n.honLuc = Math.min(max, n.honLuc + x); return true;
    }
    private double luc(Player p, NguoiChoi n, PhaBao.ThongTin t) { return 7 * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * Math.sqrt(t.pham().uy) * (1 + 0.05 * t.cap()); }
    /** Mốc chuẩn Trúc Cơ, càng lên cao càng nhẹ. */
    private double ton(Player p, NguoiChoi n, double pct) { return thu ? 0 : Luat.tonLl(pct, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc()); }
    private boolean dungDuoc(Player p, NguoiChoi n, PhaBao.ThongTin t) {
        if (n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) return false;
        if (!thu && n.camLangDen > System.currentTimeMillis()) { pl.thanhNho(p, "&5Bị sóng âm chấn hồn, chưa thể thôi động phiên!"); return false; }
        if (!thu && n.canhGioi < t.pham().canhGioi) { pl.thanhNho(p, "&cCảnh giới chưa đủ để thôi động " + t.ten() + "&c!"); return false; }
        if (pl.khongGian.trongVungBaoVe(p.getLocation())) { pl.thanhNho(p, "&cChủ Thành cấm động thủ!"); return false; }
        return !pl.tuLuyen.ds.containsKey(p.getUniqueId());
    }

    // ---------- chuột trái: Phất Phiên Tụ Quỷ Hồn ----------
    void phat(Player p) {
        PhaBao.ThongTin t = PhaBao.doc(p.getInventory().getItemInMainHand()); if (t != null && t.loai() == PhaBao.Loai.VAN_HON_PHIEN && !pl.kho.lay(p.getUniqueId()).cheDoSkill && !BatTat.tat(pl.kho.lay(p.getUniqueId()), "PB:VAN_HON_PHIEN:1")) phat(p, t);
    }
    private boolean phat(Player p, PhaBao.ThongTin t) {
        UUID id = p.getUniqueId(); long gio = System.currentTimeMillis(); NguoiChoi n = pl.kho.lay(id);
        if (!thu && (gio - lanBam.getOrDefault(id, 0L) < 300 || choPhat.getOrDefault(id, 0L) > gio) || tu.containsKey(id) || !dungDuoc(p, n, t)) return false;
        double ton = ton(p, n, 4); if (n.linhLuc < ton) { pl.thanhNho(p, "&cThiếu linh lực để phất phiên."); return false; }
        n.linhLuc -= ton; if (!thu) choPhat.put(id, gio + 1200); double tam = 14 + 4.0 * Math.min(3, t.pham().ordinal()) / 3; boolean nap = !thu; pl.phapBaoBay.phanUng(p, "VAN_HON_PHIEN", null, 1.5, 22); double st = luc(p, n, t) * (n.canhGioi >= 2 ? 1.9 : 1.4) / 3; Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h);
        List<List<Phan>> b = new ArrayList<>(); Set<Integer> xong = new HashSet<>(); boolean[] tich = {!nap};
        pl.moiTruong.vet(p, p.getLocation(), h, tam, 1.4, MoiTruongChieu.He.AM, 1, 3);
        pt.dien(p, null, 18, c -> {
            if (c.t == 0) { for (int i = 0; i < 3; i++) b.add(hon(c, o, 0.95)); c.tieng(o, "entity.vex.charge", 0.9, 0.6); }
            for (int i = 0; i < 3; i++) {
                if (xong.contains(i)) { ghep(b.get(i), o, new Quaternionf(), 0); continue; }
                Vector v = h.clone().add(a.clone().multiply((i - 1) * 0.14)).normalize(); Location l = cong(o, v, 1 + (tam - 1) * c.doan(0, 18)).add(0, 0.25 * Math.sin(c.t * 0.8 + i * 2), 0);
                ghep(b.get(i), l, nhin(v), 1); mau(cong(l, v, -0.5), i == 1 ? XAM : LAM, 1.5f); HieuUng.hat(l, "SOUL", 2, 0.2, 0.2, 0.2, 0.01); bui(cong(l, v, -1), 0x2A1040, 2.4f, 3, 0.35, 0.35, 0.35);
                if (l.getBlock().getType().isSolid()) { xong.add(i); continue; }
                for (LivingEntity e : pl.thiTrien.quanh(p, cong(l, 0, -0.8, 0), 2.1, null)) { c.danh(e, st); xong.add(i); if (!tich[0]) { tich[0] = true; hon(p, 2); } break; }
            }
        });
        return true;
    }
    /** Mảnh oán hồn: đầu lâu xương mắt lục, đuôi khói vuốt về sau. */
    private static List<Phan> hon(PhapTuong.Canh c, Location l, double s) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(Material.BONE_BLOCK, l), 0, 0, 0, s, s * 0.9, s)); b.add(phan(c.vat(Material.BONE_BLOCK, l), 0, -s * 0.55, s * 0.12, s * 0.7, s * 0.25, s * 0.7));
        for (int k = -1; k <= 1; k += 2) b.add(phan(c.vat(Material.SEA_LANTERN, l, U), k * s * 0.24, s * 0.05, s * 0.5, s * 0.22, s * 0.24, s * 0.06));
        b.add(phan(c.vat(Material.LIGHT_GRAY_STAINED_GLASS, l), 0, -s * 0.1, -s, s * 0.7, s * 0.7, s * 1.2)); b.add(phan(c.vat(Material.LIGHT_BLUE_STAINED_GLASS, l), 0, -s * 0.15, -s * 2, s * 0.4, s * 0.4, s));
        return b;
    }

    // ---------- giữ chuột phải: Huyền Âm Nhiếp Hồn ----------
    void bam(Player p, PhaBao.ThongTin t) {
        UUID id = p.getUniqueId(); long gio = System.currentTimeMillis(); NguoiChoi n = pl.kho.lay(id); lanBam.put(id, gio);
        if (p.isSneaking()) { trieu(p, t); return; }
        Tu x = tu.get(id); if (x != null) { x.cuoi = gio; return; }
        if (!n.boHoiChieu && choNhiep.getOrDefault(id, 0L) > gio) { if (choNhiep.get(id) - gio < 6500) pl.thanhNho(p, "&cHuyền Âm Nhiếp Hồn còn " + T.so((choNhiep.get(id) - gio) / 1000.0) + "s"); return; }
        if (!dungDuoc(p, n, t)) return;
        if (n.linhLuc < ton(p, n, n.canhGioi >= 2 ? 9 : 16)) { pl.thanhNho(p, "&cThiếu linh lực cho Huyền Âm Nhiếp Hồn."); return; }
        Tu m = new Tu(); m.dau = m.cuoi = gio; List<Vat> v = new ArrayList<>();
        m.canh = pt.dien(p, null, 40, c -> { // hồn khí xoáy vào đầu phiên khi tụ
            Location o = cong(p.getEyeLocation(), p.getEyeLocation().getDirection(), 1.3); double k = Math.min(1, c.t / 24.0);
            if (c.t == 0) { v.add(c.vat(Material.CRYING_OBSIDIAN, o, U)); for (int i = 0; i < 6; i++) v.add(c.vat(Material.LIGHT_BLUE_STAINED_GLASS, o)); c.tieng(o, "block.respawn_anchor.charge", 1, 0.5); }
            v.get(0).dat(o, new Quaternionf().rotateXYZ(c.t * 0.2f, c.t * 0.3f, 0), 0.15 + 0.3 * k);
            for (int i = 0; i < 6; i++) { double g = c.t * 0.4 + i * PI2 / 6, rr = 1.2 - 0.6 * k; v.get(i + 1).dat(tron(o, rr, g, Math.sin(g) * 0.4), quayY(-g), 0.08, 0.08, 0.5); mau(tron(o, rr * 1.8, -g, 0), LAM, 1f); }
        });
        tu.put(id, m);
    }
    private void nhip() {
        long gio = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(tu.keySet())) {
            Tu x = tu.get(id); Player p = Bukkit.getPlayer(id); if (p == null || p.isDead()) { x.canh.ket(); tu.remove(id); continue; }
            if (gio - x.cuoi <= 320 && gio - x.dau < 1200) continue;
            tu.remove(id); x.canh.ket(); PhaBao.ThongTin t = cam(p); if (t != null) nhiep(p, t, Math.max(0, Math.min(1, (x.cuoi - x.dau - 300) / 900.0)));
        }
        for (Vung v : new ArrayList<>(vung.values())) diHon(v, gio);
    }
    private boolean nhiep(Player p, PhaBao.ThongTin t, double tuLuc) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (!dungDuoc(p, n, t)) return false; boolean nap = !thu; boolean tc = n.canhGioi >= 2;
        double ton = ton(p, n, tc ? 9 : 16); if (n.linhLuc < ton) { pl.thanhNho(p, "&cThiếu linh lực cho Huyền Âm Nhiếp Hồn."); return false; } n.linhLuc -= ton; if (!thu) choNhiep.put(p.getUniqueId(), System.currentTimeMillis() + 7000);
        pl.phapBaoBay.phanUng(p, "VAN_HON_PHIEN", null, 0, 40); List<Phan> co = new ArrayList<>(); pl.moiTruong.vet(p, p.getLocation(), p.getLocation().getDirection(), 12, 3.5, MoiTruongChieu.He.AM, 2, 3);
        double xa = 12 + 4 * tuLuc, st = luc(p, n, t) * (tc ? 3.8 : 2.4) * (0.75 + 0.25 * tuLuc); Location o = p.getEyeLocation(); Vector h = o.getDirection().normalize(), a = phai(h), d = a.clone().crossProduct(h).normalize(); double[] hut = {0}; List<LivingEntity> trung = new ArrayList<>(); List<List<Phan>> b = new ArrayList<>();
        pt.dien(p, null, 24, c -> {
            if (c.t == 0) {
                c.tieng(o, "entity.warden.sonic_charge", 1.2, 1.5); c.tieng(o, "entity.ghast.scream", 0.5, 0.5);
                for (LivingEntity e : pl.thiTrien.quanh(p, p.getLocation(), xa, e -> h.dot(cong(e.getLocation(), 0, e.getHeight() / 2, 0).toVector().subtract(o.toVector()).normalize()) > 0.8)) {
                    if (trung.size() >= 8) break; double truoc = e.getHealth(); c.danh(e, st); hut[0] += pl.raTim(p, Math.max(0, truoc - (e.isDead() ? 0 : e.getHealth())) / Math.max(1, pl.mauToiDa2(e)) * pl.mauThucToiDa(e) * 0.2); trung.add(e); if (nap) hon(p, e instanceof Player ? 12 : 8);
                    e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 50, 0)); e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 50, 1)); b.add(hon(c, e.getLocation(), 0.45));
                }
                if (hut[0] > 0 && !p.isDead()) { double max = pl.mauToiDa(p); p.setHealth(Math.min(max, p.getHealth() + Math.min(hut[0], max * pl.getConfig().getDouble("van-hon-phien.mau-toi-da-moi-lan", 12) / 100))); }
            }
            // Lá phiên dựng trước ngực, sau lưng nó là vòng trận âm khí
            if (c.t == 0) co.addAll(MoHinh.dung("VAN_HON_PHIEN", (m, s) -> c.vat(m, o, s)));
            Location truoc = cong(cong(p.getEyeLocation(), phang(h), 1.9), 0, -0.3, 0); MoHinh.dong("VAN_HON_PHIEN", co, c.t * 2, n.honLuc); ghep(co, truoc, nhin(phang(h)), 1.6 * em(c.doan(0, 5)) * (1 - em(c.doan(19, 24)))); if (c.t % 2 == 0) anDung(cong(truoc, h, 0.5), h, 2.4, c.t * 0.12, U);
            // Luồng hút xoáy hình nón chảy ngược về phiên
            for (int i = 0; i < 16; i++) { double k = 1 - (c.t * 0.07 + i / 16.0) % 1, g = i * 2.4 + c.t * 0.5, rr = k * xa * 0.42; mau(cong(cong(cong(o, h, 1 + k * xa), a, Math.cos(g) * rr), d, Math.sin(g) * rr), i % 3 == 0 ? U : i % 3 == 1 ? LAM : XAM, 1.6f); }
            Location ve = cong(p.getEyeLocation(), h, 0.8);
            for (int i = 0; i < b.size(); i++) { Location tu = cong(trung.get(i).getLocation(), 0, 1.2, 0); if (tu.getWorld() != c.w) continue; double k = vut(c.doan(3, 22)); ghep(b.get(i), noi(tu, ve, k).add(0, Math.sin(k * Math.PI), 0), nhin(ve.toVector().subtract(tu.toVector())), 1 - 0.7 * k); }
        });
        pl.thanhNho(p, "&3✦ Huyền Âm Nhiếp Hồn &7| Hồn Lực &b" + (int) n.honLuc);
        return true;
    }

    // ---------- Shift + chuột phải: Vạn Hồn Hắc Triều ----------
    private boolean trieu(Player p, PhaBao.ThongTin t) {
        UUID id = p.getUniqueId(); long gio = System.currentTimeMillis(); NguoiChoi n = pl.kho.lay(id); if (vung.containsKey(id)) { if (!thu) return false; vung.get(id).canh.ket(); } if (!dungDuoc(p, n, t)) return false;
        if (!thu && !n.boHoiChieu && choTrieu.getOrDefault(id, 0L) > gio) { pl.thanhNho(p, "&cVạn Hồn Hắc Triều còn " + T.so((choTrieu.get(id) - gio) / 1000.0) + "s"); return false; }
        if (!thu && n.honLuc < 60) { pl.thanhNho(p, "&cCần 60 Hồn Lực &7(đang có " + (int) n.honLuc + ")"); return false; }
        double ton = ton(p, n, 15); if (n.linhLuc < ton) { pl.thanhNho(p, "&cThiếu linh lực cho Hắc Triều."); return false; }
        n.linhLuc -= ton; if (!thu) { n.honLuc -= 60; choTrieu.put(id, gio + 30_000); } int dai = n.canhGioi >= 2 ? 300 : 240, max = soHon(t.pham());
        Vung v = new Vung(); v.chu = p; v.tam = PhapThuat.san(p.getLocation()); v.r = rong(t.pham()); v.luc = luc(p, n, t); v.maTu = n.layLuuPhai() == LuuPhai.MA_TU; vung.put(id, v);
        Location g = v.tam, treo = cong(g, 0, 16, 0); pl.phapBaoBay.phanUng(p, "VAN_HON_PHIEN", treo, 0, dai); pl.moiTruong.canh(p, MoiTruongChieu.He.AM, g, 14, Math.max(1, n.canhGioi), 0, 6);
        // Trường vực lo phiên khổng lồ khóa giữa trời, hắc vụ, bầy khô lâu quanh người xem và vòng biên
        pl.sieuPham.mo(p, SieuPham.Kieu.VAN_HON, g, t.pham().ordinal() / 4.0, 0, 0, dai, 16, 90, 164, 238).bien("VAN_HON_PHIEN", 11, 16);
        boolean nho = !pl.sieuPham.bat(); List<Phan> phien = new ArrayList<>(); // tắt siêu phạm vi thì tự dựng lá phiên nhỏ
        int[] daGoi = {0}; int N = (int) Math.round(64 * Math.min(1.5, pl.sieuPham.mat())), P = 56, CAN = 10; List<Vat> lau = new ArrayList<>(), can = new ArrayList<>(); double[][] d = new double[N][]; double[] co = {3.4, 3.4, 3.4}; Location[] moi = new Location[CAN];
        v.canh = pt.dien(p, null, dai, c -> {
            if (c.t == 0) {
                for (int i = 0; i < N + CAN; i++) { Vat x = c.vat(i % 3 == 1 ? Material.WITHER_SKELETON_SKULL : Material.SKELETON_SKULL, treo, i % 4 == 0 || i >= N ? U : -1); if (x.d != null) { x.d.setViewRange(8f); x.d.setTeleportDuration(0); } (i < N ? lau : can).add(x); }
                c.tieng(g, "entity.wither.spawn", 4, 0.5); c.tieng(g, "entity.ender_dragon.flap", 3, 0.5);
            }
            if (nho) { if (c.t == 0) phien.addAll(MoHinh.dung("VAN_HON_PHIEN", (m, x) -> c.vat(m, treo, x))); MoHinh.dong("VAN_HON_PHIEN", phien, c.t, 100); ghep(phien, treo, quayY(c.t * 0.03), 5 * em(c.doan(0, 16)) * (1 - em(c.doan(dai - 16, dai)))); }
            if (c.t == 18) { c.tieng(treo, "entity.warden.roar", 5, 0.5); c.tieng(treo, "entity.ghast.scream", 4, 0.5); HieuUng.hat(treo, "SONIC_BOOM", 1, 0, 0, 0, 0); }
            if (c.t % 45 == 30) { c.tieng(treo, "item.elytra.flying", 1.2, 0.5); c.tieng(treo, "particle.soul_escape", 5, 0.5); c.tieng(treo, "entity.phantom.ambient", 4, 0.5); }
            if (c.t % 2 == 0 && c.t > 8) { bui(cong(treo, 0, -2, 0), DEN, 4f, 26, 4, 5, 4); HieuUng.hat(treo, "LARGE_SMOKE", 24, 3, 4, 3, 0.12); HieuUng.hat(treo, "SOUL_FIRE_FLAME", 8, 3, 4, 3, 0.05); }
            // Khô lâu phun từ mặt phiên, xoáy ra tới rìa vùng như đàn quạ
            for (int i = 0; i < N; i++) {
                int f = c.t - 16 - i * P / N, h = Math.floorMod(f, P); if (f < 0 || c.t > dai - 22 && h == 0) continue; Vat x = lau.get(i);
                if (h == 0) { d[i] = new double[]{r.nextDouble() * PI2, v.r * (0.35 + 0.65 * r.nextDouble()), 1.5 + r.nextDouble() * 9, (r.nextBoolean() ? 1 : -1) * (0.35 + r.nextDouble() * 0.6), 0.8 + r.nextDouble() * 0.9}; pl.sieuPham.doi(x, treo, treo.getX(), treo.getY(), treo.getZ(), quayY(d[i][0] + Math.PI), co, 0.05, 0); continue; }
                if (d[i] == null || h != 1 && h != 13 && h != 25 && h != 37 && h != 49) continue; if (h == 49) { d[i][4] = 0.01; }
                double k = Math.min(1, (h + 11) / 48.0), a = d[i][0] + d[i][3] * k * 2, a2 = a + d[i][3] * 0.5, rr = d[i][1] * k, r2 = d[i][1] * Math.min(1.25, k + 0.25); Location l = tron(g, rr, a, 16 + (d[i][2] - 16) * k + 5 * Math.sin(k * Math.PI)), toi = tron(g, r2, a2, 0);
                pl.sieuPham.doi(x, treo, l.getX(), l.getY(), l.getZ(), SieuPham.huongBay(SieuPham.Mua.KHO_LAU, Math.atan2(toi.getX() - l.getX(), toi.getZ() - l.getZ())), co, d[i][4] * (0.5 + 0.7 * k), h == 49 ? 6 : 12); if (h == 49) d[i] = null; else if (i % 2 == 0) HieuUng.hat(l, "SOUL", 3, 0.8, 0.5, 0.8, 0.04);
            }
            if (c.t % 10 == 4) v.dich = pl.sieuPham.quet(p, g, v.r, 0);
            if (c.t % 15 == 8 && c.t > 20 && daGoi[0] < max && c.t < dai - 30) { daGoi[0]++; goiHon(v); }
            if (c.t % 20 == 14 && c.t > 20) { // săn hồn: khô lâu lao vào cắn, u minh ăn mòn cả vùng
                int i = 0; for (LivingEntity e : v.dich) {
                    if (!e.isValid() || e.isDead() || !pl.thiTrien.trung(p, e)) continue; double xa = Math.hypot(e.getLocation().getX() - g.getX(), e.getLocation().getZ() - g.getZ());
                    c.danh(e, v.luc * 0.4 * pl.sieuPham.xaDan(xa, v.r)); e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 40, 0, false, true, false)); e.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false, false));
                    if (i < CAN) { Location l = cong(e.getLocation(), 0, 1.2, 0), tu = tron(l, 11, r.nextDouble() * PI2, 6); moi[i] = l; pl.sieuPham.doi(can.get(i), treo, tu.getX(), tu.getY(), tu.getZ(), SieuPham.huongBay(SieuPham.Mua.KHO_LAU, Math.atan2(l.getX() - tu.getX(), l.getZ() - tu.getZ())), co, 0.9, 0); doanThang(tu, l, DEN, 3f, 1); i++; }
                }
                for (; i < CAN; i++) moi[i] = null;
            }
            if (c.t % 20 == 15 || c.t % 20 == 3) for (int i = 0; i < CAN; i++) if (moi[i] != null) { boolean lao = c.t % 20 == 15; Vat x = can.get(i); if (x.d == null) continue; pl.sieuPham.doi(x, treo, moi[i].getX(), moi[i].getY(), moi[i].getZ(), new Quaternionf(x.d.getTransformation().getLeftRotation()), co, lao ? 0.7 : 0.01, lao ? 7 : 3); if (!lao) { HieuUng.hat(moi[i], "SOUL", 10, 0.4, 0.6, 0.4, 0.06); c.tieng(moi[i], "entity.phantom.bite", 1, 0.6); } }
        });
        v.canh.khiKet = () -> { v.hon.forEach(Entity::remove); v.hon.clear(); vung.remove(id, v); };
        String ten = t.pham().ordinal() >= 3 ? "Vạn" : t.pham().ordinal() >= 1 ? "Thiên" : "Bách"; T.gui(p, "&5✦ " + ten + " Hồn Hắc Triều! &7Hắc vụ che trời &f" + (int) v.r + " ô&7 trong " + dai / 20 + " giây, phiên trấn tại chỗ" + (v.maTu ? ", &cMa Tu +20% sát thương, +10% hút máu" : "") + "&7.");
        return true;
    }
    private void goiHon(Vung v) {
        LivingEntity gan = v.dich.isEmpty() ? null : v.dich.get(r.nextInt(v.dich.size())); // trồi lên cạnh con mồi, không có thì quanh phiên
        Location l = PhapThuat.san(gan != null && gan.isValid() && gan.getWorld() == v.tam.getWorld() ? tron(gan.getLocation(), 5, r.nextDouble() * PI2, 0.5) : tron(v.tam, 2 + r.nextDouble() * Math.min(20, v.r * 0.6), r.nextDouble() * PI2, 0.5)); double hp = v.luc * 3;
        Vex x = v.tam.getWorld().spawn(cong(l, 0, -0.6, 0), Vex.class, e -> { e.setPersistent(false); e.setAI(false); e.setSilent(true); e.addScoreboardTag("tt_oan_linh"); e.setRemoveWhenFarAway(false); if (e.getEquipment() != null) e.getEquipment().clear(); e.setCustomName(T.c("&8Oán Linh")); });
        var a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health")); if (a == null) a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health")); var i = a == null ? null : x.getAttribute(a); if (i != null) { i.setBaseValue(40); x.setHealth(i.getValue()); } pl.datMauThuc(x, hp);
        v.hon.add(x); HieuUng.hat(l, "SOUL", 14, 0.3, 0.2, 0.3, 0.06); l.getWorld().playSound(l, "entity.vex.ambient", 1f, 0.6f);
    }
    /** Oán linh tự bay tới địch gần nhất trong vùng; không có địch thì lượn quanh phiên. */
    private void diHon(Vung v, long gio) {
        v.hon.removeIf(x -> !x.isValid() || x.isDead()); if (v.hon.isEmpty()) return; List<LivingEntity> ds = v.dich.stream().filter(y -> y.isValid() && !y.isDead() && y.getWorld() == v.tam.getWorld() && pl.thiTrien.trung(v.chu, y)).toList(); dem++;
        for (int i = 0; i < v.hon.size(); i++) {
            Vex x = v.hon.get(i); LivingEntity e = ds.isEmpty() ? null : ds.stream().min(Comparator.comparingDouble(y -> y.getLocation().distanceSquared(x.getLocation()))).get(); Location l = x.getLocation(), den = e != null ? cong(e.getLocation(), 0, 0.9, 0) : tron(v.tam, Math.min(18, v.r * 0.45), dem * 0.05 + i, 1.6);
            Vector h = den.toVector().subtract(l.toVector()); double xa = h.length(); if (xa > 0.05) { Location toi = cong(l, h.normalize(), Math.min(e == null ? 0.35 : 0.62, Math.max(0, xa - (e == null ? 0 : 0.7)))); toi.setDirection(h); if (toi.getWorld().isChunkLoaded(toi.getBlockX() >> 4, toi.getBlockZ() >> 4)) x.teleport(toi); }
            HieuUng.hat(cong(l, 0, 0.4, 0), "SOUL_FIRE_FLAME", 1, 0.1, 0.1, 0.1, 0.005);
            if (e != null && xa < 1.8 && gio - v.lanCan.getOrDefault(x.getUniqueId(), 0L) >= 1000) { v.lanCan.put(x.getUniqueId(), gio); pl.thiTrien.danh(v.chu, e, v.luc * 0.55); e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 30, 1, false, true, false)); }
        }
    }
    static boolean laOanLinh(Entity e) { return e.getScoreboardTags().contains("tt_oan_linh"); }
    boolean cuaMinh(Player p, Entity e) { Vung v = vung.get(p.getUniqueId()); return v != null && v.hon.contains(e); }
    /** Ma Tu đứng trong vùng đen của mình. */
    boolean maVuc(Player p) { Vung v = vung.get(p.getUniqueId()); return v != null && v.maTu && trongVung(v, p); }
    private static boolean trongVung(Vung v, Player p) { return p.getWorld() == v.tam.getWorld() && Math.hypot(p.getLocation().getX() - v.tam.getX(), p.getLocation().getZ() - v.tam.getZ()) <= v.r; }
    double heSoHoi(Player p) { for (Vung v : vung.values()) if (v.chu != p && trongVung(v, p)) return 0.85; return 1; }

    void giay() {
        long gio = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) continue; PhaBao.ThongTin t = cam(p);
            if (gio / 1000 % 10 == 0 && n.honLuc > 0 && !pl.giaoChien(p.getUniqueId(), 60_000)) { double san = t != null && t.pham().ordinal() >= 3 ? 20 : 0; if (n.honLuc > san) n.honLuc = Math.max(san, n.honLuc - 1); }
            if (camTay(p) != null && !n.cheDoSkill && !tu.containsKey(p.getUniqueId())) pl.thanhNho(p, "&3Hồn Lực: &b" + (int) n.honLuc + "/" + (int) toiDa(t.pham()) + " " + PheKimTrung.thanh(n.honLuc, toiDa(t.pham()), "&b"));
        }
    }
    void xoa(UUID id) { Tu x = tu.remove(id); if (x != null) x.canh.ket(); Vung v = vung.get(id); if (v != null) v.canh.ket(); choPhat.remove(id); lanBam.remove(id); }
    void tatHet() { for (UUID u : new HashSet<>(vung.keySet())) xoa(u); }
}
