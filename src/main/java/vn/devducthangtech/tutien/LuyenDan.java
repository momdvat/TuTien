package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

import static vn.devducthangtech.tutien.VatPham.*;

/** Luyện đan: cấp Đan Sư chính là cấp kỹ nghệ Luyện Đan sẵn có. Nguyên liệu trừ trước, thoát giữa chừng được hoàn lại. */
final class LuyenDan {
    record Phuong(VatPham dan, int cap, int canhGioi, long lt, double tiLe, int giay, int xp, Map<VatPham, Integer> vl, String nhom, int nien) {}
    private static final class Lo { Phuong f; int sl, con, tong; double tuoi; final List<ItemStack> da = new ArrayList<>(); }

    static final String[] NHOM = {"Hồi Phục", "Tu Luyện", "Đột Phá", "Chiến Đấu", "Đặc Biệt"};
    /** nien: bậc năm tuổi tối thiểu của linh dược (0 = 10 năm, 2 = 100 năm, 3 = 500 năm, 4 = 1.000 năm). */
    static final List<Phuong> DS = List.of(
            f("Hồi Phục", 0, HOI_XUAN_DAN, 0, 0, 3, 85, 4, 8, LINH_THAO, 2, HUYET_SAM, 1),
            f("Hồi Phục", 0, HOI_LINH_DAN, 2, 1, 4, 80, 5, 12, LINH_THAO, 2, BANG_TAM_LIEN, 1),
            f("Hồi Phục", 0, TRUNG_HOI_XUAN_DAN, 4, 1, 8, 76, 6, 18, HUYET_SAM, 3, THANH_LINH_CHI, 1),
            f("Hồi Phục", 1, DAI_HOI_XUAN_DAN, 10, 1, 18, 62, 10, 34, HUYET_SAM, 4, TUYET_LIEN, 1, THANH_LINH_CHI, 2),
            f("Hồi Phục", 1, TAI_SINH_DAN, 9, 1, 20, 62, 10, 32, THANH_LINH_CHI, 4, HAI_LINH_THAO, 3, YEU_HUYET, 2),
            f("Hồi Phục", 0, HUYET_TINH_DAN, 7, 1, 14, 66, 8, 26, HUYET_SAM, 3, HUYET_TINH, 2, U_MINH_THAO, 1),
            f("Hồi Phục", 3, HOAN_HON_DAN, 16, 2, 70, 42, 18, 80, THIEN_LINH_QUA, 1, TUYET_LIEN, 2, OAN_HON_TOAI_PHIEN, 1, HON_THACH, 1),
            f("Tu Luyện", 0, TU_KHI_DAN, 1, 1, 3, 85, 4, 10, LINH_THAO, 3, YEU_DAN_SO, 1),
            f("Tu Luyện", 0, BOI_NGUYEN_DAN, 3, 1, 5, 78, 5, 16, THANH_LINH_CHI, 2, LINH_THAO, 2, NOI_DAN_SO_KY, 1),
            f("Tu Luyện", 0, TU_LINH_DAN, 5, 1, 6, 72, 7, 20, LINH_THAO, 4, TU_DUONG_HOA, 1, YEU_DAN_SO, 2),
            f("Tu Luyện", 1, NGUNG_DAN, 11, 2, 25, 60, 11, 40, THANH_LINH_CHI, 4, TU_DUONG_HOA, 3, NOI_DAN_HAU_KY, 1),
            f("Tu Luyện", 3, THONG_THIEN_DAN, 17, 2, 80, 42, 18, 85, THIEN_LINH_QUA, 1, TU_DUONG_HOA, 4, YEU_DAN_NHI_GIAI, 2),
            f("Tu Luyện", 0, THANH_THAN_DAN, 6, 1, 15, 68, 8, 24, LINH_THAO, 4, BANG_TAM_LIEN, 3, YEU_DAN_SO, 1),
            f("Đột Phá", 0, TRUC_CO_DAN, 9, 1, 25, 55, 12, 40, TU_DUONG_HOA, 3, HUYET_SAM, 3, HUYEN_NGOC, 2),
            f("Đột Phá", 0, HO_MACH_DAN, 10, 1, 18, 58, 12, 40, BANG_TAM_LIEN, 3, HUYET_SAM, 3, TU_DUONG_HOA, 1),
            f("Đột Phá", 0, TI_LOI_DAN, 14, 2, 45, 48, 15, 60, THIEN_LINH_QUA, 1, BANG_TAM_LIEN, 5, HON_THACH, 1),
            f("Đột Phá", 2, KET_KIM_DAN, 15, 2, 90, 44, 18, 80, HOA_LONG_THAO, 4, TU_DUONG_HOA, 3, YEU_DAN_NHI_GIAI, 2, HUYEN_TINH_THACH, 1),
            f("Đột Phá", 3, KHANG_KIEP_DAN, 16, 2, 80, 42, 18, 80, TUYET_LIEN, 3, HAI_LINH_THAO, 3, LOI_TINH, 1, LOI_KIEP_HOI, 3),
            f("Đột Phá", 2, PHA_CANH_DAN, 12, 1, 40, 52, 14, 55, HOA_LONG_THAO, 2, THANH_LINH_CHI, 3, NOI_DAN_HAU_KY, 1),
            f("Chiến Đấu", 0, HO_TAM_DAN, 4, 1, 10, 72, 7, 20, HUYET_SAM, 3, LINH_BI, 4, YEU_DAN_SO, 2),
            f("Chiến Đấu", 0, CUONG_BAO_DAN, 8, 1, 15, 66, 8, 28, HOA_LONG_THAO, 2, HUYET_TINH, 2, YEU_DAN_SO, 1),
            f("Chiến Đấu", 0, KIM_THAN_DAN, 8, 1, 15, 66, 8, 28, TU_DUONG_HOA, 2, CUONG_COT, 1, MAN_HOANG_BI, 1),
            f("Chiến Đấu", 0, THAN_HANH_DAN, 5, 1, 8, 74, 6, 18, LINH_THAO, 3, HAI_LINH_THAO, 2, GAN_YEU, 1),
            f("Chiến Đấu", 0, PHA_GIAP_DAN, 9, 1, 16, 64, 9, 30, U_MINH_THAO, 2, KIM_THIET, 2, TU_KIM_DOC_TUYEN, 1),
            f("Chiến Đấu", 0, KIEM_Y_DAN, 9, 1, 16, 64, 9, 30, BANG_TAM_LIEN, 2, KIEM_Y_TOAI_PHIEN, 1, LINH_THAO, 3),
            f("Chiến Đấu", 0, HAP_HUYET_DAN, 9, 1, 16, 64, 9, 30, HUYET_SAM, 3, HUYET_MA_NHA, 1, U_MINH_THAO, 1),
            f("Đặc Biệt", 0, THANH_TAM_DAN, 7, 1, 20, 65, 9, 28, BANG_TAM_LIEN, 4, TU_DUONG_HOA, 1),
            f("Đặc Biệt", 0, GIAI_DOC_DAN, 3, 1, 4, 82, 5, 14, HAI_LINH_THAO, 2, LINH_THAO, 2),
            f("Đặc Biệt", 0, TICH_COC_DAN, 1, 1, 2, 88, 4, 8, LINH_THAO, 2, THANH_LINH_CHI, 1),
            f("Đặc Biệt", 2, TAY_TUY_DAN, 13, 1, 50, 50, 14, 60, TUYET_LIEN, 2, THANH_TAM_THAO_PHACH, 2, HUYEN_NGOC, 2),
            f("Đặc Biệt", 4, CAI_MENH_DAN, 20, 2, 200, 34, 24, 120, THIEN_LINH_QUA, 2, TUYET_LIEN, 3, HOA_LONG_THAO, 3, DAO_VAN_NGOC, 1));

    private static Phuong f(String nhom, int nien, VatPham dan, int cap, int cg, long lt, double tl, int giay, int xp, Object... vl) {
        Map<VatPham, Integer> m = new LinkedHashMap<>(); for (int i = 0; i < vl.length; i += 2) m.put((VatPham) vl[i], (Integer) vl[i + 1]);
        return new Phuong(dan, cap, cg, lt, tl, giay, xp, m, nhom, nien);
    }

    private final TuTienPlugin pl; private final Map<UUID, Lo> ds = new HashMap<>(); private final Random r = new Random();
    LuyenDan(TuTienPlugin pl) { this.pl = pl; }

    static int cap(NguoiChoi n) { return n.ngheCap[KyNghe.LUYEN_DAN.ordinal()]; }
    static String danhXung(int c) { return c >= 30 ? "Đan Đạo Tông Sư" : c >= 20 ? "Đan Vương" : c >= 12 ? "Địa Cấp Đan Sư" : c >= 5 ? "Nhân Cấp Đan Sư" : "Đan Đồng"; }
    double tiLe(Player p, NguoiChoi n, Phuong f) {
        return Math.min(95, f.tiLe * pl.getConfig().getDouble("luyen-dan.he-so-ti-le", 1.0) + Math.min(20, cap(n) - f.cap) + PhaBao.congLuyenDan(p));
    }
    private static double tiLeSong(NguoiChoi n, Phuong f) { return Math.min(30, 2.0 * (cap(n) - f.cap)); }

    // ---------- linh thảo ----------
    void roiThao(Player p, Location l, double tiLe) {
        if (r.nextDouble() * 100 >= tiLe) return;
        VatPham v = thaoTheoVung(l);
        l.getWorld().dropItemNaturally(l, v.tao(1));
        HieuUng.hat(l.clone().add(0.5, 0.6, 0.5), "HAPPY_VILLAGER", 6, 0.3, 0.3, 0.3, 0.02);
        if (v == VatPham.THIEN_LINH_QUA) T.gui(p, "&6✦ Kỳ ngộ! Tìm thấy " + v.ten + "&6!");
        pl.nhiemVu.tien(p, NhiemVu.Viec.LINH_THAO, 1); BoCongPhap.ngo(pl, p, pl.kho.lay(p.getUniqueId()), BoCongPhap.LIEN, 3);
    }

    /** Mỗi vùng chuộng một loại thảo; loại không hợp vùng vẫn ra nhưng hiếm. */
    private VatPham thaoTheoVung(Location l) {
        String b = YeuThu.biome(l); int[] w = {56, 16, 16, 10, 2}; // linh thảo, huyết sâm, băng tâm liên, tử dương hoa, thiên linh quả
        if (b.contains("LUSH_CAVES") || b.contains("CHERRY")) w = new int[]{56, 12, 12, 8, 12};
        else if (b.contains("SWAMP") || b.contains("DARK_FOREST") || b.contains("PALE_GARDEN") || b.contains("CRIMSON")) w = new int[]{30, 55, 8, 6, 1};
        else if (b.contains("SNOWY") || b.contains("ICE") || b.contains("FROZEN") || b.contains("PEAKS") || b.contains("GROVE") || b.contains("COLD")) w = new int[]{30, 8, 55, 6, 1};
        else if (b.contains("DESERT") || b.contains("SAVANNA") || b.contains("BADLANDS") || l.getWorld().getEnvironment() == World.Environment.NORMAL && l.getY() >= 120) w = new int[]{40, 10, 7, 42, 1};
        else if (b.contains("PLAINS") || b.contains("FOREST") || b.contains("MEADOW")) w = new int[]{76, 9, 7, 7, 1};
        int x = r.nextInt(100); VatPham[] v = {VatPham.LINH_THAO, VatPham.HUYET_SAM, VatPham.BANG_TAM_LIEN, VatPham.TU_DUONG_HOA, VatPham.THIEN_LINH_QUA};
        for (int i = 0; i < 5; i++) if ((x -= w[i]) < 0) return v[i];
        return v[0];
    }

    // ---------- lò đan ----------
    /** Số nguyên liệu dùng được: linh dược phải đủ niên hạn mà đan phương đòi. */
    private int dem(Player p, Phuong f, VatPham v) { int t = 0; for (ItemStack i : p.getInventory().getStorageContents()) if (VatPham.cua(i) == v && (!v.laLinhThao() || LinhDuoc.bac(LinhDuoc.nien(i)) >= f.nien)) t += i.getAmount(); return t; }
    /** Trừ nguyên liệu vào lò; già = ưu tiên dược nhiều năm trước, ngược lại dùng dược non trước. */
    private void tru(Player p, Phuong f, VatPham v, int sl, boolean gia, Lo lo) {
        List<Integer> o = new ArrayList<>(); for (int i = 0; i < 36; i++) { ItemStack x = p.getInventory().getItem(i); if (VatPham.cua(x) == v && (!v.laLinhThao() || LinhDuoc.bac(LinhDuoc.nien(x)) >= f.nien)) o.add(i); }
        if (v.laLinhThao()) o.sort(Comparator.comparingInt(i -> (gia ? -1 : 1) * LinhDuoc.nien(p.getInventory().getItem(i))));
        for (int i : o) { if (sl <= 0) break; ItemStack x = p.getInventory().getItem(i); int lay = Math.min(sl, x.getAmount()); ItemStack c = x.clone(); c.setAmount(lay); lo.da.add(c); if (v.laLinhThao()) lo.tuoi += LinhDuoc.bac(LinhDuoc.nien(x)) * lay; if (x.getAmount() == lay) p.getInventory().setItem(i, null); else x.setAmount(x.getAmount() - lay); sl -= lay; }
    }
    private void khaiLo(Player p, NguoiChoi n, Phuong f, int sl, boolean gia) {
        if (ds.containsKey(p.getUniqueId())) { T.gui(p, "&eLò đang đỏ lửa, chờ mẻ này xong đã."); return; }
        if (n.canhGioi < f.canhGioi || cap(n) < f.cap) { T.gui(p, "&cChưa đủ cảnh giới hoặc cấp Đan Sư."); return; }
        for (var e : f.vl.entrySet()) if (dem(p, f, e.getKey()) < e.getValue() * sl) { T.gui(p, "&cThiếu " + e.getKey().ten + (e.getKey().laLinhThao() && f.nien > 0 ? " &ctừ " + LinhDuoc.chuNam(LinhDuoc.MOC[f.nien]) : "") + " &c(cần " + e.getValue() * sl + ")."); return; }
        if (!pl.truTien(p, n, f.lt * sl, "LINH_THACH")) return;
        Lo lo = new Lo(); f.vl.forEach((v, c) -> tru(p, f, v, c * sl, gia, lo)); int thao = 0; for (var e : f.vl.entrySet()) if (e.getKey().laLinhThao()) thao += e.getValue() * sl; lo.tuoi /= Math.max(1, thao); lo.f = f; lo.sl = sl; lo.tong = lo.con = f.giay + (sl - 1) * Math.max(1, f.giay / 3); ds.put(p.getUniqueId(), lo);
        pl.kho.luu(n); p.closeInventory();
        T.gui(p, "&6Khai lò luyện &f" + sl + "x " + f.dan.ten + "&6, " + lo.tong + " giây.");
        p.playSound(p.getLocation(), "block.brewing_stand.brew", 1f, 0.8f);
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u); NguoiChoi n = pl.kho.lay(u); Lo lo = ds.get(u);
            if (p == null || n == null) { ds.remove(u); continue; }
            if (--lo.con > 0) {
                int x = (lo.tong - lo.con) * 10 / lo.tong;
                pl.thanhNho(p, "&6Luyện " + lo.f.dan.ten + " &a" + "█".repeat(x) + "&8" + "█".repeat(10 - x) + " &f" + lo.con + "s");
                HieuUng.hat(p.getLocation().add(0, 1.2, 0), "WITCH", 4, 0.4, 0.3, 0.4, 0);
                continue;
            }
            ds.remove(u); xong(p, n, lo);
        }
    }
    private DanDuoc.Pham quayPham(Player p, NguoiChoi n, Lo lo) {
        double x = r.nextDouble() * 100 + Math.min(25, (cap(n) - lo.f.cap) * 1.2) + lo.tuoi * 9 + PhaBao.congLuyenDan(p) * 0.3; return x < 60 ? DanDuoc.Pham.HA : x < 85 ? DanDuoc.Pham.TRUNG : x < 105 ? DanDuoc.Pham.THUONG : x < 125 ? DanDuoc.Pham.CUC : DanDuoc.Pham.DAN_VAN;
    }
    private void xong(Player p, NguoiChoi n, Lo lo) {
        double tl = Math.min(97, tiLe(p, n, lo.f) + 3 * lo.tuoi), song = tiLeSong(n, lo.f); int thanh = 0, vien = 0; EnumMap<DanDuoc.Pham, Integer> ra = new EnumMap<>(DanDuoc.Pham.class);
        for (int i = 0; i < lo.sl; i++) if (r.nextDouble() * 100 < tl) { thanh++; int k = r.nextDouble() * 100 < song ? 2 : 1; vien += k; ra.merge(quayPham(p, n, lo), k, Integer::sum); }
        ra.forEach((q, k) -> pl.cho(p, DanDuoc.tao(lo.f.dan, q, k))); if (ra.containsKey(DanDuoc.Pham.DAN_VAN)) { HieuUng.dotPha(p); Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d✦ Đan hương ngập trời! &f" + p.getName() + " &7luyện ra " + lo.f.dan.ten + " &d&l[Đan Văn]&7!")); }
        if (vien > 0) { pl.nhiemVu.tien(p, NhiemVu.Viec.LUYEN_DAN, thanh); BoCongPhap.ngo(pl, p, pl.kho.lay(p.getUniqueId()), BoCongPhap.TAOHOA, 6 * thanh); }
        pl.themNghe(p, KyNghe.LUYEN_DAN, lo.f.xp * thanh + lo.f.xp / 3 * (lo.sl - thanh));
        if (thanh > 0) HieuUng.nangCapThanh(p, 3); else HieuUng.nangCapHong(p);
        T.gui(p, thanh > 0 ? "&aĐan thành! Nhận &f" + vien + "x " + lo.f.dan.ten + " &7(" + thanh + "/" + lo.sl + " mẻ thành công; " + String.join(", ", ra.entrySet().stream().map(e -> e.getValue() + " " + e.getKey().mau + e.getKey().ten + "&7").toList()) + ")" : "&cNổ lò! Nguyên liệu hóa tro tàn, nhưng ngươi lĩnh ngộ được chút ít.");
        pl.kho.luu(n);
    }
    /** Hoàn nguyên liệu và linh thạch khi thoát game hoặc tắt server. */
    void huy(Player p, NguoiChoi n) {
        Lo lo = ds.remove(p.getUniqueId()); if (lo == null) return;
        n.vi += lo.f.lt * lo.sl;
        lo.da.forEach(i -> pl.cho(p, i));
    }
    void huyHet() { for (UUID u : new ArrayList<>(ds.keySet())) { Player p = Bukkit.getPlayer(u); NguoiChoi n = pl.kho.lay(u); if (p != null && n != null) huy(p, n); } ds.clear(); }

    // ---------- /luyendan ----------
    void menu(Player p) { menu(p, NHOM[0]); }
    void menu(Player p, String nhom) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; int c = cap(n); double dinh = PhaBao.congLuyenDan(p);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("luyendan", "&8Lò Luyện Đan (/luyendan)") : "&8Lò Luyện Đan (/luyendan)", 6); Material[] ic = {Material.GHAST_TEAR, Material.GLOWSTONE_DUST, Material.HEART_OF_THE_SEA, Material.BLAZE_POWDER, Material.DRAGON_BREATH};
        m.dat(8, Menu.o(Material.BREWING_STAND, "&6&l" + danhXung(c) + " &7- cấp &f" + c, "&7Kinh nghiệm: &b" + n.ngheXp[KyNghe.LUYEN_DAN.ordinal()] + "/" + pl.luat.xpNghe(c), "&7Mỗi cấp dư: +1% tỉ lệ (tối đa 20%), +2% ra 2 viên", "&7Đỉnh Lò đang cầm: " + (dinh > 0 ? "&a+" + T.so(dinh) + "%" : "&8không có"), "&7Đan độc trong người: &5" + T.so(n.danDoc) + "/100", "&7Ví: &b" + T.so(n.vi) + " hạ phẩm LT"));
        for (int i = 0; i < NHOM.length; i++) { String x = NHOM[i]; m.dat(1 + i, Menu.o(ic[i], (x.equals(nhom) ? "&e&l▶ " : "&f") + x, "&7" + DS.stream().filter(f -> f.nhom.equals(x)).count() + " đan phương"), t -> menu(p, x)); }
        int o = 10;
        for (Phuong f : DS) {
            if (!f.nhom.equals(nhom)) continue; while (o % 9 == 0 || o % 9 == 8) o++; boolean mo = n.canhGioi >= f.canhGioi && c >= f.cap; List<String> d = new ArrayList<>(); d.add(""); d.add("&6Đan phương:");
            for (var e : f.vl.entrySet()) { int co = dem(p, f, e.getKey()); d.add("&7• " + e.getKey().ten + (e.getKey().laLinhThao() && f.nien > 0 ? " &8(từ " + LinhDuoc.chuNam(LinhDuoc.MOC[f.nien]) + "&8)" : "") + " &fx" + e.getValue() + (co >= e.getValue() ? " &a(có " : " &c(có ") + co + ")"); }
            d.add("&7• &b" + f.lt + " hạ phẩm LT"); d.add("&7Thời gian: &f" + f.giay + "s &7| Tỉ lệ: &e" + (mo ? T.so(tiLe(p, n, f)) + "%" : "?")); d.add("&7Đan độc: &5" + T.so(DanDuoc.doc(f.dan)) + " &8| &7dược càng già, phẩm chất càng cao");
            if (mo) { d.add("&eTrái: 1 mẻ, dùng dược non trước | Phải: 1 mẻ, dùng dược già trước"); d.add("&eGiữ Shift: luyện 5 mẻ"); } else d.add("&cCần Đan Sư cấp " + f.cap + (f.canhGioi > n.canhGioi ? ", " + pl.luat.ds.get(f.canhGioi - 1).ten() : ""));
            m.dat(o++, Menu.themDong(f.dan.tao(1), d.toArray(String[]::new)), t -> khaiLo(p, n, f, t.isShiftClick() ? 5 : 1, t.isRightClick()));
        }
        int k = 36; for (VatPham v : VatPham.values()) if (v.laLinhThao() && k < 46) m.dat(k++, Menu.themDong(v.tao(1), "&7Đang có: &f" + pl.demVatPham(p, v)));
        m.dat(49, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p)); m.dat(51, Menu.o(Material.FLOWERING_AZALEA, "&a&lDược Viên (/duocvien)", "&7Trồng và nuôi năm tuổi linh dược"), t -> pl.linhDuoc.menu(p));
        pl.giaoDien.vien(m, 6); if (pl.menuEditor != null) pl.menuEditor.apDung("luyendan", m, p); p.openInventory(m.getInventory());
    }
}
