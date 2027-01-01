package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Menu riêng cho:
 * 1. Luyện Khí (/luyenkhi) — chế pháp khí theo ba tab Phổ Thông, Chính Đạo, Tà Đạo; công thức hệ phái khóa tới khi tu công pháp.
 * 2. Luyện Phù (/luyenphu) — vẽ phù lục từ Giấy kèm tỉ lệ thất bại.
 * 3. Cửa hàng vật liệu Luyện Khí của NPC Lý Hàn.
 */
final class LuyenKhiMenu {
    private final TuTienPlugin pl;
    private final Random rng = new Random();

    LuyenKhiMenu(TuTienPlugin pl) {
        this.pl = pl;
    }

    private int demGiay(Player p) {
        int t = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) {
            if (it != null && it.getType() == Material.PAPER && PhuLuc.doc(it) == null && VatPham.cua(it) == null) {
                t += it.getAmount();
            }
        }
        return t;
    }

    private boolean truGiay(Player p, int sl) {
        if (demGiay(p) < sl) return false;
        int con = sl;
        for (int i = 0; i < 36 && con > 0; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it != null && it.getType() == Material.PAPER && PhuLuc.doc(it) == null && VatPham.cua(it) == null) {
                int lay = Math.min(con, it.getAmount());
                it.setAmount(it.getAmount() - lay);
                if (it.getAmount() <= 0) p.getInventory().setItem(i, null);
                con -= lay;
            }
        }
        return true;
    }

    static BoCongPhap boCua(LuuPhai lp) { for (BoCongPhap b : BoCongPhap.values()) if (b.phai == lp) return b; return null; }
    static List<PhapKhi.Loai> congThuc(BoCongPhap b) { return Arrays.stream(PhapKhi.Loai.values()).filter(x -> x.bo == b && x != PhapKhi.Loai.PHE_KIM_TRUNG_THUONG).toList(); }
    static boolean daMo(NguoiChoi n, PhapKhi.Loai l) { return l.bo == null || l.bo.co(n); }
    /** Báo số công thức vừa mở khi học một công pháp (pháp khí và bộ hộ thân cùng hệ). */
    void baoMoKhoa(Player p, BoCongPhap b) {
        if (b == null) return; List<PhapKhi.Loai> l = congThuc(b); int bo = 0; for (HoThan.Bo x : HoThan.Bo.values()) if (x.bo == b) bo = 6;
        T.gui(p, "&a✦ Đã mở khóa &f" + (l.size() + bo) + " &acông thức luyện chế đi kèm công pháp " + b.mau + b.ten + "&a: &f" + String.join("&7, &f", l.stream().map(x -> x.ten).toList()) + (bo > 0 ? "&7, &f6 món hộ thân" : "") + "&a. Xem ở &f/luyenkhi&a.");
    }

    private enum Tab { PHO_THONG("Phổ Thông", "&f", Material.IRON_INGOT), CHINH("Chính Đạo", "&b", Material.TOTEM_OF_UNDYING), TA("Tà Đạo", "&4", Material.WITHER_ROSE); final String ten, mau; final Material icon; Tab(String t, String m, Material i) { ten = t; mau = m; icon = i; } }
    private final Map<UUID, Boolean> chiMo = new HashMap<>();
    void mo(Player p) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; mo(p, Tab.PHO_THONG, null, 0); }
    /** Lò Luyện Khí: tab theo phe, hàng hai lọc theo hệ phái, dưới là công thức. */
    private void mo(Player p, Tab tab, BoCongPhap loc, int trang) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; boolean chi = chiMo.getOrDefault(p.getUniqueId(), false);
        Menu m = new Menu("&8Lò Luyện Khí: " + tab.ten + (loc == null ? "" : " / " + loc.ten), 6); int s = 2;
        for (Tab t : Tab.values()) {
            List<PhapKhi.Loai> c = Arrays.stream(PhapKhi.Loai.values()).filter(x -> x != PhapKhi.Loai.PHE_KIM_TRUNG_THUONG && thuoc(x, t)).toList(); long mo = c.stream().filter(x -> daMo(n, x)).count();
            m.dat(s, Menu.o(t.icon, (t == tab ? "&e&l▶ " : "") + t.mau + "&l" + t.ten, "&7Đã mở: &a" + mo + "&7/" + c.size() + " công thức", "&eBấm để xem"), x -> mo(p, t, null, 0)); s += 2;
        }
        if (tab != Tab.PHO_THONG) { int o = 9; for (BoCongPhap b : BoCongPhap.values()) if ((PhePhai.cua(b) == PhePhai.CHINH_DAO) == (tab == Tab.CHINH)) { if (congThuc(b).isEmpty()) continue; boolean co = b.co(n);
            if (o < 18) m.dat(o++, Menu.o(b.icon, (b == loc ? "&e&l▶ " : "") + b.mau + b.ten, PhePhai.cua(b).nhan(), co ? "&a✔ Đã tu" : "&c✖ Chưa tu", "&7Công thức: &f" + congThuc(b).size(), b == loc ? "&eBấm để bỏ lọc" : "&eBấm để lọc hệ này"), x -> mo(p, tab, b == loc ? null : b, 0));
            else m.dat(7 + o++ - 18, Menu.o(b.icon, (b == loc ? "&e&l▶ " : "") + b.mau + b.ten, PhePhai.cua(b).nhan(), co ? "&a✔ Đã tu" : "&c✖ Chưa tu", "&7Công thức: &f" + congThuc(b).size(), b == loc ? "&eBấm để bỏ lọc" : "&eBấm để lọc hệ này"), x -> mo(p, tab, b == loc ? null : b, 0)); } }
        List<PhapKhi.Loai> ds = Arrays.stream(PhapKhi.Loai.values()).filter(x -> x != PhapKhi.Loai.PHE_KIM_TRUNG_THUONG && thuoc(x, tab) && (loc == null || x.bo == loc) && (!chi || daMo(n, x))).toList(); int max = Math.max(0, (ds.size() - 1) / 27), t = Math.max(0, Math.min(max, trang));
        for (int i = 0; i < 27 && t * 27 + i < ds.size(); i++) { PhapKhi.Loai l = ds.get(t * 27 + i); m.dat(18 + i, oCongThuc(p, n, l), x -> ren(p, n, l, tab, loc, t)); }
        if (ds.isEmpty()) m.dat(31, Menu.o(Material.BARRIER, "&7Chưa mở công thức nào ở đây", "&7Tu công pháp tương ứng ở &f/tangkinh&7, &f/congphap"));
        if (t > 0) m.dat(45, Menu.o(Material.ARROW, "&eTrang trước"), x -> mo(p, tab, loc, t - 1)); if (t < max) m.dat(53, Menu.o(Material.ARROW, "&eTrang sau"), x -> mo(p, tab, loc, t + 1));
        m.dat(46, Menu.o(chi ? Material.ENDER_EYE : Material.ENDER_PEARL, chi ? "&aChỉ hiện công thức đã mở" : "&7Đang hiện mọi công thức", "&eBấm để đổi"), x -> { chiMo.put(p.getUniqueId(), !chi); mo(p, tab, loc, 0); });
        m.dat(47, Menu.o(Material.PAPER, "&d&lLuyện Phù (/luyenphu)", "&7Chuyển sang bàn vẽ Phù Lục"), x -> moLuyenPhu(p)); m.dat(48, Menu.o(Material.CHAINMAIL_CHESTPLATE, "&6&lRèn Hộ Thân (/hothan)", "&76 ô trang bị hộ thân, bộ theo hệ phái"), x -> pl.hoThan.ren(p, HoThan.Bo.TAN_TU, false));
        m.dat(49, Menu.o(Material.ARROW, "&b← Về Menu"), x -> pl.giaoDien.menuTong(p)); m.dat(50, Menu.o(Material.SHIELD, "&e&lTrang Bị Pháp Khí (/phapkhi)", "&7Đeo Hộ Thân Thuẫn bay quanh thân"), x -> pl.phapKhi.menuTrangBi(p)); m.dat(51, Menu.o(Material.CHEST, "&fVật liệu ở Lý Hàn"), x -> moShopLyHan(p));
        pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
    private static boolean thuoc(PhapKhi.Loai l, Tab t) { return t == Tab.PHO_THONG ? l.bo == null : l.bo != null && (l.phe == PhePhai.CHINH_DAO) == (t == Tab.CHINH); }
    private static double tiLeRen(NguoiChoi n, PhapKhi.Loai l) { return Math.min(92, (l.cg >= 2 ? 42 : 55) + n.ngheCap[KyNghe.REN_KHI.ordinal()] * 1.5); }
    private ItemStack oCongThuc(Player p, NguoiChoi n, PhapKhi.Loai l) {
        boolean mo = daMo(n, l); List<String> d = new ArrayList<>(); d.add("&7Cảnh giới: " + (l.cg >= 2 ? "&bTrúc Cơ" : "&aLuyện Khí")); d.add("&7Phe: " + l.phe.nhan()); d.add("&7Công pháp: " + (l.bo == null ? "&fkhông cần" : (mo ? "&a✔ " : "&c✖ ") + l.bo.mau + l.bo.ten));
        if (l.mau != null) { d.add("&7Khí tức: " + l.mau.nguHanh() + " &8| &7" + l.mau.khiChat()); d.add("&7Chiêu 1: &f" + l.mau.ten1() + " &8- &7" + l.mau.k1().moTa); if (l.mau.k2() != null) d.add("&7Chiêu 2: &f" + l.mau.ten2() + " &8- &7" + l.mau.k2().moTa); } else d.add("&7Hiệu ứng: " + l.kyNang.mau + l.kyNang.ten + " &8- &7" + l.moTa);
        d.add(""); d.add("&6Nguyên liệu:"); l.vl.forEach((v, c) -> { int co = pl.demVatPham(p, v); d.add("&7• " + v.ten + " &fx" + c + (co >= c ? " &a(có " : " &c(có ") + co + ")"); }); d.add("&7• &b" + T.so(l.giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")"); d.add("&7Tỉ lệ thành công: &a" + T.so(tiLeRen(n, l)) + "%");
        d.add(!mo ? "&c🔒 Tu &f" + l.bo.ten + " &cđể mở công thức" : n.canhGioi < l.cg ? "&cCần Trúc Cơ mới rèn được" : "&eBấm để luyện chế"); return Menu.o(mo ? l.mat : Material.GRAY_STAINED_GLASS_PANE, (mo ? l.phe == PhePhai.TA_DAO ? "&c&l" : l.phe == PhePhai.CHINH_DAO ? "&b&l" : "&e&l" : "&8🔒 ") + l.ten, d.toArray(String[]::new));
    }
    private void ren(Player p, NguoiChoi n, PhapKhi.Loai l, Tab tab, BoCongPhap loc, int trang) {
        if (!daMo(n, l)) { T.gui(p, "&cCông thức còn khóa: phải tu &f" + l.bo.ten + " " + l.phe.nhan() + " &ctrước."); return; } if (n.canhGioi < l.cg) { T.gui(p, "&cCần " + (l.cg >= 2 ? "Trúc Cơ" : "Luyện Khí") + " mới khống chế được linh hỏa."); return; }
        for (var e : l.vl.entrySet()) if (pl.demVatPham(p, e.getKey()) < e.getValue()) { T.gui(p, "&cThiếu " + e.getKey().ten + " &c(cần " + e.getValue() + ")."); return; }
        if (!pl.truTien(p, n, l.giaLt, "LINH_THACH")) return; l.vl.forEach((v, c) -> pl.truVatPham(p, v, c));
        if (rng.nextDouble() * 100.0 < tiLeRen(n, l)) { pl.cho(p, PhapKhi.tao(l)); pl.themNghe(p, KyNghe.REN_KHI, l.cg >= 2 ? 30 : 15); HieuUng.nangCapThanh(p, 3); T.gui(p, "&a&l✦ LUYỆN KHÍ THÀNH CÔNG! &7Nhận &e" + l.ten + "&7 (Shift+Chuột phải để nhận chủ)."); }
        else { pl.themNghe(p, KyNghe.REN_KHI, 6); HieuUng.nangCapHong(p); T.gui(p, "&c&l✖ LUYỆN KHÍ THẤT BẠI! &7Linh hỏa mất kiểm soát, tiêu hao vật liệu & linh thạch."); }
        pl.kho.luu(n); mo(p, tab, loc, trang);
    }

    void moLuyenPhu(Player p) { moLuyenPhu(p, null, 0); }
    /** Bàn vẽ phù: hàng đầu lọc theo nhóm, bậc phù ra ngẫu nhiên theo cấp Phù Văn. */
    private void moLuyenPhu(Player p, PhuLuc.Nhom nhom, int trang) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; int cap = n.ngheCap[KyNghe.PHU_VAN.ordinal()];
        Menu m = new Menu("&8Bàn Luyện Phù (/luyenphu): " + PhuLuc.Loai.values().length + " Loại", 6); int s = 2;
        for (PhuLuc.Nhom g : PhuLuc.Nhom.values()) m.dat(s++, Menu.o(Material.PAPER, (g == nhom ? "&e&l▶ " : "") + g.mau + g.ten, "&eBấm để " + (g == nhom ? "bỏ lọc" : "lọc nhóm này")), c -> moLuyenPhu(p, g == nhom ? null : g, 0));
        List<PhuLuc.Loai> ds = Arrays.stream(PhuLuc.Loai.values()).filter(x -> nhom == null || x.nhom == nhom).toList(); int giayCo = demGiay(p), max = Math.max(0, (ds.size() - 1) / 28), t = Math.max(0, Math.min(max, trang)), chuSa = pl.demVatPham(p, VatPham.CHU_SA);
        for (int i = 0; i < 28 && t * 28 + i < ds.size(); i++) {
            PhuLuc.Loai l = ds.get(t * 28 + i); Map<VatPham, Integer> vl = PhuLuc.vatLieu(l); double tiLe = Math.min(95.0, l.tiLeThanhCong + cap * 1.2); boolean them = vl.isEmpty() && chuSa > 0;
            List<String> d = new ArrayList<>(List.of("&8Nhóm: " + l.nhom.mau + l.nhom.ten, "&7" + l.moTa[0], "&8" + l.moTa[1], "", "&6Chi phí luyện phù:", "&7• Giấy (Paper): &fx" + l.soGiayCan + " &8(có: " + giayCo + ")")); vl.forEach((v, c) -> { int co = pl.demVatPham(p, v); d.add("&7• " + v.ten + " &fx" + c + (co >= c ? " &a(có " : " &c(có ") + co + ")"); });
            d.add("&7• &b" + T.so(l.giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")"); d.add("&7Tỉ lệ thành công: &a" + T.so(tiLe) + "%"); d.add("&7Bậc ra: &fSơ &8→ &aTrung &8→ &bCao &8→ &6Cực &8→ &dCổ"); if (vl.isEmpty()) d.add(them ? "&cTự dùng 1 Chu Sa để dễ ra bậc cao" : "&8Có Chu Sa trong túi sẽ dễ ra bậc cao"); d.add("&eBấm để vẽ phù");
            m.dat(10 + i % 7 + i / 7 * 9, Menu.o(l.mat, l.mau + l.ten, d.toArray(String[]::new)), c -> {
                if (demGiay(p) < l.soGiayCan) { T.gui(p, "&cThiếu Giấy (Paper)! Cần &f" + l.soGiayCan + " &ctờ."); return; } for (var e : vl.entrySet()) if (pl.demVatPham(p, e.getKey()) < e.getValue()) { T.gui(p, "&cThiếu " + e.getKey().ten + " &c(cần " + e.getValue() + ")."); return; }
                if (!pl.truTien(p, n, l.giaLt, "LINH_THACH")) return; truGiay(p, l.soGiayCan); vl.forEach((v, k) -> pl.truVatPham(p, v, k)); boolean cs = !vl.isEmpty() || pl.truVatPham(p, VatPham.CHU_SA, 1) && them;
                if (rng.nextDouble() * 100.0 < tiLe) { double x = rng.nextDouble() * 100 + cap + (cs ? 12 : 0); PhuLuc.Bac b = x < 62 ? PhuLuc.Bac.SO : x < 88 ? PhuLuc.Bac.TRUNG : x < 107 ? PhuLuc.Bac.CAO : x < 122 ? PhuLuc.Bac.CUC : PhuLuc.Bac.CO; pl.cho(p, PhuLuc.tao(l, b, 1)); pl.themNghe(p, KyNghe.PHU_VAN, 12); HieuUng.nangCapThanh(p, 2 + b.ordinal()); T.gui(p, "&a&l✦ VẼ PHÙ THÀNH CÔNG! &7Nhận 1x " + l.mau + l.ten + " " + b.mau + "[" + b.ten + "]"); }
                else { pl.themNghe(p, KyNghe.PHU_VAN, 4); HieuUng.nangCapHong(p); T.gui(p, "&c&l✖ VẼ PHÙ THẤT BẠI! &7Lá phù cháy rụi, mất vật liệu và linh thạch."); }
                pl.kho.luu(n); moLuyenPhu(p, nhom, t);
            });
        }
        if (t > 0) m.dat(45, Menu.o(Material.ARROW, "&eTrang trước"), c -> moLuyenPhu(p, nhom, t - 1)); if (t < max) m.dat(53, Menu.o(Material.ARROW, "&eTrang sau"), c -> moLuyenPhu(p, nhom, t + 1));
        m.dat(47, Menu.o(Material.ANVIL, "&6&lLò Luyện Khí (/luyenkhi)", "&7Quay lại luyện chế pháp khí"), c -> mo(p)); m.dat(49, Menu.o(Material.PAPER, "&f&lMua Giấy, Chu Sa", "&7Tới NPC Lý Hàn mua giấy & vật liệu"), c -> moShopLyHan(p)); m.dat(51, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }

    /** Cửa hàng vật liệu Luyện Khí của NPC Lý Hàn. */
    void moShopLyHan(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Menu m = new Menu("&8Lý Hàn — Vật Liệu Luyện Khí", 4);
        Object[][] hang = {
                {VatPham.TINH_THIET, 15L, 1},
                {VatPham.LINH_BI, 12L, 1},
                {VatPham.MOC_LINH, 10L, 1},
                {VatPham.HUYEN_NGOC, 45L, 1},
                {VatPham.HON_THACH, 85L, 1},
                {VatPham.CHU_SA, 4L, 1}
        };
        int o = 10;
        for (Object[] h : hang) {
            VatPham vp = (VatPham) h[0];
            long gia = (long) h[1];
            int sl = (int) h[2];
            m.dat(o++, Menu.themDong(vp.tao(sl), "", "&7Giá: &b" + T.so(gia) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")", "&eBấm để mua"), c -> {
                if (!pl.truTien(p, n, gia, "LINH_THACH")) return;
                pl.cho(p, vp.tao(sl));
                pl.kho.luu(n);
                T.gui(p, "&aĐã mua &f" + sl + "x " + vp.ten + " &atừ Lý Hàn!");
                moShopLyHan(p);
            });
        }
        m.dat(16, Menu.o(Material.PAPER, "&f&lGiấy Vẽ Phù (x8)", "&7Dùng để luyện phù tại &f/luyenphu", "&7Giá: &b8 hạ phẩm LT", "&eBấm để mua"), c -> {
            if (!pl.truTien(p, n, 8, "LINH_THACH")) return;
            pl.cho(p, new ItemStack(Material.PAPER, 8));
            pl.kho.luu(n);
            T.gui(p, "&aĐã mua &f8x Giấy Vẽ Phù &atừ Lý Hàn!");
            moShopLyHan(p);
        });
        m.dat(28, Menu.themDong(VatPham.PHU_NANG_CAP.tao(1), "", "&7Giá: &b30 hạ phẩm LT", "&eBấm để mua"), c -> { if (!pl.truTien(p, n, 30, "LINH_THACH")) return; pl.cho(p, VatPham.PHU_NANG_CAP.tao(1)); pl.kho.luu(n); moShopLyHan(p); });
        m.dat(29, Menu.o(Material.ANVIL, "&6&lMở Lò Luyện Khí (/luyenkhi)"), c -> mo(p));
        m.dat(31, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        m.dat(33, Menu.o(Material.ENCHANTED_BOOK, "&d&lMở Bàn Luyện Phù (/luyenphu)"), c -> moLuyenPhu(p));
        pl.giaoDien.vien(m, 4);
        p.openInventory(m.getInventory());
    }
}
