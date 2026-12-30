package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

/**
 * Menu riêng cho:
 * 1. Luyện Khí (/luyenkhi) — chế tạo pháp khí Luyện Khí kỳ (Kiếm, Trùy, Ấn, Rìu, Thuẫn, Lôi Lệnh) kèm tỉ lệ thất bại.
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

    /** Menu Luyện Khí (/luyenkhi) */
    void mo(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Menu m = new Menu("&8Lò Luyện Khí (/luyenkhi)", 5);
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22};
        PhapKhi.Loai[] ds = PhapKhi.Loai.values();
        for (int i = 0; i < Math.min(slots.length, ds.length); i++) {
            PhapKhi.Loai l = ds[i];
            int co = pl.demVatPham(p, l.nguyenLieu);
            double tiLe = Math.min(92.0, 55.0 + n.ngheCap[KyNghe.REN_KHI.ordinal()] * 1.5);
            m.dat(slots[i], Menu.o(l.mat, "&e&l" + l.ten,
                    "&7Kỹ năng: " + l.kyNang.mau + l.kyNang.ten,
                    "&7" + l.moTa,
                    "",
                    "&6Chi phí rèn:",
                    "&7• " + l.nguyenLieu.ten + " &fx" + l.slNguyenLieu + " &8(có: " + co + ")",
                    "&7• &b" + T.so(l.giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                    "&7Tỉ lệ thành công: &a" + T.so(tiLe) + "% &8(có thể thất bại!)",
                    "&eBấm để luyện chế"), c -> {
                if (pl.demVatPham(p, l.nguyenLieu) < l.slNguyenLieu) {
                    T.gui(p, "&cThiếu " + l.nguyenLieu.ten + " &c(cần " + l.slNguyenLieu + "). Mua tại NPC &6Lý Hàn&c!");
                    return;
                }
                if (!pl.truTien(p, n, l.giaLt, "LINH_THACH")) return;
                pl.truVatPham(p, l.nguyenLieu, l.slNguyenLieu);
                if (rng.nextDouble() * 100.0 < tiLe) {
                    pl.cho(p, PhapKhi.tao(l));
                    pl.themNghe(p, KyNghe.REN_KHI, 15);
                    HieuUng.nangCapThanh(p, 3);
                    T.gui(p, "&a&l✦ LUYỆN KHÍ THÀNH CÔNG! &7Nhận &e" + l.ten + "&7 (Shift+Chuột phải để nhận chủ).");
                } else {
                    pl.themNghe(p, KyNghe.REN_KHI, 6);
                    HieuUng.nangCapHong(p);
                    T.gui(p, "&c&l✖ LUYỆN KHÍ THẤT BẠI! &7Linh hỏa mất kiểm soát, tiêu hao vật liệu & linh thạch.");
                }
                pl.kho.luu(n);
                mo(p);
            });
        }
        m.dat(38, Menu.o(Material.PAPER, "&d&lLuyện Phù (/luyenphu)", "&7Chuyển sang bàn vẽ Phù Lục"), c -> moLuyenPhu(p));
        m.dat(40, Menu.o(Material.SHIELD, "&e&lTrang Bị Pháp Khí (/phapkhi)", "&7Đeo Hộ Thân Thuẫn bay quanh thân"), c -> pl.phapKhi.menuTrangBi(p));
        m.dat(42, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 5);
        p.openInventory(m.getInventory());
    }

    /** Menu Luyện Phù (/luyenphu) */
    void moLuyenPhu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Menu m = new Menu("&8Bàn Luyện Phù (/luyenphu)", 3);
        int[] slots = {10, 12, 14, 16};
        PhuLuc.Loai[] ds = PhuLuc.Loai.values();
        int giayCo = demGiay(p);
        for (int i = 0; i < ds.length; i++) {
            PhuLuc.Loai l = ds[i];
            double tiLe = Math.min(95.0, l.tiLeThanhCong + n.ngheCap[KyNghe.PHU_VAN.ordinal()] * 1.2);
            m.dat(slots[i], Menu.o(l.mat, l.mau + l.ten,
                    "&7" + l.moTa[0],
                    "&8" + l.moTa[1],
                    "",
                    "&6Chi phí luyện phù:",
                    "&7• Giấy (Paper): &fx" + l.soGiayCan + " &8(có: " + giayCo + ")",
                    "&7• &b" + T.so(l.giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                    "&7Tỉ lệ thành công: &a" + T.so(tiLe) + "% &8(có thể thất bại!)",
                    "&eBấm để vẽ phù"), c -> {
                if (demGiay(p) < l.soGiayCan) {
                    T.gui(p, "&cThiếu Giấy (Paper)! Cần &f" + l.soGiayCan + " &ctờ.");
                    return;
                }
                if (!pl.truTien(p, n, l.giaLt, "LINH_THACH")) return;
                truGiay(p, l.soGiayCan);
                if (rng.nextDouble() * 100.0 < tiLe) {
                    pl.cho(p, PhuLuc.tao(l, 1));
                    pl.themNghe(p, KyNghe.PHU_VAN, 12);
                    HieuUng.nangCapThanh(p, 2);
                    T.gui(p, "&a&l✦ VẼ PHÙ THÀNH CÔNG! &7Nhận 1x " + l.mau + l.ten);
                } else {
                    pl.themNghe(p, KyNghe.PHU_VAN, 4);
                    HieuUng.nangCapHong(p);
                    T.gui(p, "&c&l✖ VẼ PHÙ THẤT BẠI! &7Lá phù cháy rụi, mất giấy và linh thạch.");
                }
                pl.kho.luu(n);
                moLuyenPhu(p);
            });
        }
        m.dat(22, Menu.o(Material.ANVIL, "&6&lLò Luyện Khí (/luyenkhi)", "&7Quay lại luyện chế pháp khí"), c -> mo(p));
        pl.giaoDien.vien(m, 3);
        p.openInventory(m.getInventory());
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
                {VatPham.PHU_NANG_CAP, 30L, 1}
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
        m.dat(29, Menu.o(Material.ANVIL, "&6&lMở Lò Luyện Khí (/luyenkhi)"), c -> mo(p));
        m.dat(31, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        m.dat(33, Menu.o(Material.ENCHANTED_BOOK, "&d&lMở Bàn Luyện Phù (/luyenphu)"), c -> moLuyenPhu(p));
        pl.giaoDien.vien(m, 4);
        p.openInventory(m.getInventory());
    }
}
