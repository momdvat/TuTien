package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;

/** Luyện đan: cấp Đan Sư chính là cấp kỹ nghệ Luyện Đan sẵn có. Nguyên liệu trừ trước, thoát giữa chừng được hoàn lại. */
final class LuyenDan {
    record Phuong(VatPham dan, int cap, int canhGioi, long lt, double tiLe, int giay, int xp, Map<VatPham, Integer> vl) {}
    private static final class Lo { Phuong f; int sl, con, tong; }

    static final List<Phuong> DS = List.of(
            f(VatPham.HOI_XUAN_DAN, 0, 0, 3, 85, 4, 8, VatPham.LINH_THAO, 2, VatPham.HUYET_SAM, 1),
            f(VatPham.TU_KHI_DAN, 1, 1, 3, 85, 4, 10, VatPham.LINH_THAO, 3, VatPham.YEU_DAN_SO, 1),
            f(VatPham.HOI_LINH_DAN, 2, 1, 4, 80, 5, 12, VatPham.LINH_THAO, 2, VatPham.BANG_TAM_LIEN, 1),
            f(VatPham.HO_TAM_DAN, 4, 1, 10, 72, 7, 20, VatPham.HUYET_SAM, 3, VatPham.LINH_BI, 4, VatPham.YEU_DAN_SO, 2),
            f(VatPham.TU_LINH_DAN, 5, 1, 6, 72, 7, 20, VatPham.LINH_THAO, 4, VatPham.TU_DUONG_HOA, 1, VatPham.YEU_DAN_SO, 2),
            f(VatPham.THANH_TAM_DAN, 7, 1, 20, 65, 9, 28, VatPham.BANG_TAM_LIEN, 4, VatPham.TU_DUONG_HOA, 1),
            f(VatPham.TRUC_CO_DAN, 9, 1, 25, 55, 12, 40, VatPham.TU_DUONG_HOA, 3, VatPham.HUYET_SAM, 3, VatPham.HUYEN_NGOC, 2),
            f(VatPham.HO_MACH_DAN, 10, 1, 18, 58, 12, 40, VatPham.BANG_TAM_LIEN, 3, VatPham.HUYET_SAM, 3, VatPham.TU_DUONG_HOA, 1),
            f(VatPham.TI_LOI_DAN, 14, 2, 45, 48, 15, 60, VatPham.THIEN_LINH_QUA, 1, VatPham.BANG_TAM_LIEN, 5, VatPham.HON_THACH, 1));

    private static Phuong f(VatPham dan, int cap, int cg, long lt, double tl, int giay, int xp, Object... vl) {
        Map<VatPham, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < vl.length; i += 2) m.put((VatPham) vl[i], (Integer) vl[i + 1]);
        return new Phuong(dan, cap, cg, lt, tl, giay, xp, m);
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
        int x = r.nextInt(100);
        VatPham v = x < 52 ? VatPham.LINH_THAO : x < 72 ? VatPham.HUYET_SAM : x < 90 ? VatPham.BANG_TAM_LIEN : x < 98 ? VatPham.TU_DUONG_HOA : VatPham.THIEN_LINH_QUA;
        l.getWorld().dropItemNaturally(l, v.tao(1));
        HieuUng.hat(l.clone().add(0.5, 0.6, 0.5), "HAPPY_VILLAGER", 6, 0.3, 0.3, 0.3, 0.02);
        if (v == VatPham.THIEN_LINH_QUA) T.gui(p, "&6✦ Kỳ ngộ! Tìm thấy " + v.ten + "&6!");
        pl.nhiemVu.tien(p, NhiemVu.Viec.LINH_THAO, 1);
    }

    // ---------- lò đan ----------
    private void khaiLo(Player p, NguoiChoi n, Phuong f, int sl) {
        if (ds.containsKey(p.getUniqueId())) { T.gui(p, "&eLò đang đỏ lửa, chờ mẻ này xong đã."); return; }
        if (n.canhGioi < f.canhGioi || cap(n) < f.cap) { T.gui(p, "&cChưa đủ cảnh giới hoặc cấp Đan Sư."); return; }
        for (var e : f.vl.entrySet()) if (pl.demVatPham(p, e.getKey()) < e.getValue() * sl) { T.gui(p, "&cThiếu " + e.getKey().ten + " &c(cần " + e.getValue() * sl + ")."); return; }
        if (!pl.truTien(p, n, f.lt * sl, "LINH_THACH")) return;
        f.vl.forEach((v, c) -> pl.truVatPham(p, v, c * sl));
        Lo lo = new Lo(); lo.f = f; lo.sl = sl; lo.tong = lo.con = f.giay + (sl - 1) * Math.max(1, f.giay / 3); ds.put(p.getUniqueId(), lo);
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
    private void xong(Player p, NguoiChoi n, Lo lo) {
        double tl = tiLe(p, n, lo.f), song = tiLeSong(n, lo.f); int thanh = 0, vien = 0;
        for (int i = 0; i < lo.sl; i++) if (r.nextDouble() * 100 < tl) { thanh++; vien += r.nextDouble() * 100 < song ? 2 : 1; }
        if (vien > 0) { pl.cho(p, lo.f.dan.tao(vien)); pl.nhiemVu.tien(p, NhiemVu.Viec.LUYEN_DAN, thanh); }
        pl.themNghe(p, KyNghe.LUYEN_DAN, lo.f.xp * thanh + lo.f.xp / 3 * (lo.sl - thanh));
        if (thanh > 0) HieuUng.nangCapThanh(p, 3); else HieuUng.nangCapHong(p);
        T.gui(p, thanh > 0 ? "&aĐan thành! Nhận &f" + vien + "x " + lo.f.dan.ten + " &7(" + thanh + "/" + lo.sl + " mẻ thành công)" : "&cNổ lò! Nguyên liệu hóa tro tàn, nhưng ngươi lĩnh ngộ được chút ít.");
        pl.kho.luu(n);
    }
    /** Hoàn nguyên liệu và linh thạch khi thoát game hoặc tắt server. */
    void huy(Player p, NguoiChoi n) {
        Lo lo = ds.remove(p.getUniqueId()); if (lo == null) return;
        n.vi += lo.f.lt * lo.sl;
        lo.f.vl.forEach((v, c) -> { for (int con = c * lo.sl; con > 0; con -= 64) pl.cho(p, v.tao(Math.min(64, con))); });
    }
    void huyHet() { for (UUID u : new ArrayList<>(ds.keySet())) { Player p = Bukkit.getPlayer(u); NguoiChoi n = pl.kho.lay(u); if (p != null && n != null) huy(p, n); } ds.clear(); }

    // ---------- /luyendan ----------
    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        int c = cap(n); double dinh = PhaBao.congLuyenDan(p);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("luyendan", "&8Lò Luyện Đan (/luyendan)") : "&8Lò Luyện Đan (/luyendan)", 5);
        m.dat(4, Menu.o(Material.BREWING_STAND, "&6&l" + danhXung(c) + " &7- cấp &f" + c, "&7Kinh nghiệm: &b" + n.ngheXp[KyNghe.LUYEN_DAN.ordinal()] + "/" + pl.luat.xpNghe(c),
                "&7Mỗi cấp dư: +1% tỉ lệ (tối đa 20%), +2% ra 2 viên", "&7Đỉnh Lò đang cầm: " + (dinh > 0 ? "&a+" + T.so(dinh) + "%" : "&8không có"), "&7Ví: &b" + T.so(n.vi) + " hạ phẩm LT"));
        int o = 10;
        for (Phuong f : DS) {
            while (o % 9 == 0 || o % 9 == 8) o++;
            boolean mo = n.canhGioi >= f.canhGioi && c >= f.cap;
            List<String> d = new ArrayList<>(); d.add(""); d.add("&6Đan phương:");
            for (var e : f.vl.entrySet()) { int co = pl.demVatPham(p, e.getKey()); d.add("&7• " + e.getKey().ten + " &fx" + e.getValue() + (co >= e.getValue() ? " &a(có " : " &c(có ") + co + ")"); }
            d.add("&7• &b" + f.lt + " hạ phẩm LT"); d.add("&7Thời gian: &f" + f.giay + "s &7| Tỉ lệ: &e" + (mo ? T.so(tiLe(p, n, f)) + "%" : "?"));
            d.add(mo ? "&eTrái: luyện 1 mẻ | Shift: luyện 5 mẻ" : "&cCần Đan Sư cấp " + f.cap + (f.canhGioi > n.canhGioi ? ", " + pl.luat.ds.get(f.canhGioi - 1).ten() : ""));
            m.dat(o++, Menu.themDong(f.dan.tao(1), d.toArray(String[]::new)), t -> khaiLo(p, n, f, t.isShiftClick() ? 5 : 1));
        }
        int k = 29;
        for (VatPham v : VatPham.values()) if (v.laLinhThao()) m.dat(k++, Menu.themDong(v.tao(1), "&7Đang có: &f" + pl.demVatPham(p, v)));
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("luyendan", m, p);
        p.openInventory(m.getInventory());
    }
}
