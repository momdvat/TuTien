package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu OP lấy toàn bộ vật phẩm để test (/ttop items | /ttop kho):
 * - Tab 0: Vật Phẩm (Linh Thạch, Đan Dược, Vật Liệu, Linh Thảo, Linh Ngọc, Phù Cường Hóa)
 * - Tab 1: Pháp Khí (11 loại — Chuột trái: Đã nhận chủ sẵn test | Shift+Trái: Chưa nhận chủ)
 * - Tab 2: Phù Lục (16 loại — Chuột trái: x1 | Shift+Trái: x16)
 * - Tab 3: Bí Tịch (Pháp Thuật, Thần Thông, Tâm Pháp Bị Động)
 * - Tab 4: Pháp Bảo (6 loại — Tiên Phẩm / Cực Phẩm)
 * Có thêm nút tiện ích: Hồi Đầy Linh Lực + HP, Xóa Hồi Chiêu.
 */
final class OpItemMenu {
    private static final int MOI_TRANG = 28; // 4 hàng x 7 ô (10..16, 19..25, 28..34, 37..43)
    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final String[] TEN_TAB = {
            "Vật Phẩm", "Pháp Khí", "Phù Lục", "Bí Tịch", "Pháp Bảo", "Hộ Thân"
    };

    private final TuTienPlugin pl;

    OpItemMenu(TuTienPlugin pl) {
        this.pl = pl;
    }

    void mo(Player p, int tab, int trang) {
        if (!p.hasPermission("tutien.admin")) {
            T.gui(p, "&cChỉ OP mới được mở menu test vật phẩm!");
            return;
        }
        int fTab = Math.max(0, Math.min(TEN_TAB.length - 1, tab));
        List<ItemEntry> entries = layDanhSach(p, fTab);
        int tongTrang = Math.max(1, (int) Math.ceil(entries.size() / (double) MOI_TRANG));
        int fTrang = Math.max(0, Math.min(tongTrang - 1, trang));

        Menu m = new Menu("&4&lOP TEST: " + TEN_TAB[fTab] + " &8(" + (fTrang + 1) + "/" + tongTrang + ")", 6);

        // Thanh tab hàng trên (slot 1, 2, 3, 4, 5)
        Material[] icons = {
                Material.EMERALD, Material.IRON_SWORD, Material.PAPER, Material.ENCHANTED_BOOK, Material.HEART_OF_THE_SEA, Material.CHAINMAIL_CHESTPLATE
        };
        for (int i = 0; i < TEN_TAB.length; i++) {
            int idx = i;
            String mau = (i == fTab) ? "&a&l✦ " : "&7";
            m.dat(1 + i, Menu.o(icons[i], mau + TEN_TAB[i],
                    i == fTab ? "&eĐang mở danh mục này" : "&7Bấm để chuyển sang " + TEN_TAB[i]),
                    c -> mo(p, idx, 0));
        }

        // Nút tiện ích OP góc phải hàng trên
        m.dat(7, Menu.o(Material.POTION, "&b&lHồi Đầy LL & HP",
                "&7Lập tức hồi đầy 100% Linh Lực & Máu để test"), c -> {
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n != null) {
                double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
                n.linhLuc = maxLl;
                p.setHealth(pl.mauToiDa(p));
                p.setFoodLevel(20);
                p.setSaturation(20f);
                pl.kho.luu(n);
                pl.thanhNho(p, "&a✦ Đã hồi đầy 100% Linh Lực (" + T.so(maxLl) + ") & Máu!");
            }
        });
        m.dat(8, Menu.o(Material.CLOCK, "&e&lXóa Hồi Chiêu",
                "&7Xóa toàn bộ thời gian chờ kỹ năng, thần thông, đột phá"), c -> {
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n != null) {
                n.hoiChieu.clear();
                n.hoiChieuThanThong.clear();
                n.choPhaBao.clear();
                n.choDotPha = 0;
                n.choDoKiep = 0;
                n.batKhuatCho = 0;
                n.thanhTamCho = 0;
                n.khiThuanCho = 0;
                pl.kho.luu(n);
                pl.thanhNho(p, "&e✦ Đã xóa toàn bộ hồi chiêu!");
            }
        });

        // Nội dung trang
        int batDau = fTrang * MOI_TRANG;
        for (int i = 0; i < SLOTS.length && batDau + i < entries.size(); i++) {
            ItemEntry en = entries.get(batDau + i);
            m.dat(SLOTS[i], en.hienThi, c -> {
                ItemStack cap = c.isShiftClick() ? en.khiShift.get() : en.khiTrai.get();
                pl.cho(p, cap);
                p.playSound(p.getLocation(), "entity.item.pickup", 0.7f, 1.3f);
            });
        }

        // Điều hướng hàng dưới
        if (fTrang > 0) {
            m.dat(45, Menu.o(Material.ARROW, "&b← Trang trước"), c -> mo(p, fTab, fTrang - 1));
        }
        m.dat(49, Menu.o(Material.NETHER_STAR, "&6&lThông tin Test OP",
                "&7• Tab hiện tại: &f" + TEN_TAB[fTab] + " &8(" + entries.size() + " mục)",
                "&7• Chuột trái: &eLấy x1 (Pháp khí: đã nhận chủ)",
                "&7• Shift + Trái: &eLấy x16 (Pháp khí: chưa nhận chủ)"),
                c -> {});
        if (fTrang < tongTrang - 1) {
            m.dat(53, Menu.o(Material.ARROW, "&bTrang sau →"), c -> mo(p, fTab, fTrang + 1));
        }
        m.dat(48, Menu.o(Material.BARRIER, "&cĐóng"), c -> p.closeInventory());

        pl.giaoDien.vien(m, 6);
        p.openInventory(m.getInventory());
    }

    private List<ItemEntry> layDanhSach(Player p, int tab) {
        List<ItemEntry> ds = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                for (VatPham vp : VatPham.values()) {
                    ItemStack icon = Menu.themDong(vp.tao(1), "", "&aChuột trái: &fLấy x1", "&eShift + Trái: &fLấy x16");
                    ds.add(new ItemEntry(icon, () -> vp.tao(1), () -> vp.tao(16)));
                }
            }
            case 1 -> {
                for (PhapKhi.Loai pk : PhapKhi.Loai.values()) {
                    ItemStack icon = Menu.themDong(PhapKhi.tao(pk), "",
                            "&aChuột trái: &fLấy (Đã nhận chủ sẵn test)",
                            "&eShift + Trái: &fLấy (Chưa nhận chủ)");
                    ds.add(new ItemEntry(icon,
                            () -> PhapKhi.tao(pk, pk.doBenMax, p.getUniqueId().toString(), p.getName()),
                            () -> PhapKhi.tao(pk)));
                }
            }
            case 2 -> {
                for (PhuLuc.Loai pluc : PhuLuc.Loai.values()) {
                    ItemStack icon = Menu.themDong(PhuLuc.tao(pluc, 1), "",
                            "&aChuột trái: &fLấy x1", "&eShift + Trái: &fLấy x16");
                    ds.add(new ItemEntry(icon, () -> PhuLuc.tao(pluc, 1), () -> PhuLuc.tao(pluc, 16)));
                }
            }
            case 3 -> {
                for (BoCongPhap b : BoCongPhap.values()) {
                    if (b.phai != null) continue;
                    ds.add(new ItemEntry(Menu.themDong(BiTich.taoKyThu(b), "", "&aBấm để nhận Kỳ Thư"), () -> BiTich.taoKyThu(b), () -> BiTich.taoKyThu(b)));
                }
                for (KyNang k : KyNang.values()) {
                    if (k.bo != null) continue;
                    ItemStack icon = Menu.themDong(BiTich.taoKyNang(k), "", "&aBấm để nhận Bí Tịch");
                    ds.add(new ItemEntry(icon, () -> BiTich.taoKyNang(k), () -> BiTich.taoKyNang(k)));
                }
                for (ThanThong tt : ThanThong.values()) {
                    ItemStack icon = Menu.themDong(BiTich.taoThanThong(tt), "", "&aBấm để nhận Thần Thông");
                    ds.add(new ItemEntry(icon, () -> BiTich.taoThanThong(tt), () -> BiTich.taoThanThong(tt)));
                }
                for (NoiTai nt : NoiTai.values()) {
                    ItemStack icon = Menu.themDong(BiTich.taoNoiTai(nt), "", "&aBấm để nhận Tâm Pháp Bị Động");
                    ds.add(new ItemEntry(icon, () -> BiTich.taoNoiTai(nt), () -> BiTich.taoNoiTai(nt)));
                }
            }
            case 4 -> {
                for (PhaBao.Loai pb : PhaBao.Loai.values()) {
                    ItemStack icon = Menu.themDong(PhaBao.tao(pb, PhaBao.Pham.CUC), "",
                            "&aChuột trái: &fLấy Cực Phẩm",
                            "&eShift + Trái: &fLấy Tiên Phẩm");
                    ds.add(new ItemEntry(icon,
                            () -> PhaBao.tao(pb, PhaBao.Pham.CUC),
                            () -> PhaBao.tao(pb, PhaBao.Pham.TIEN)));
                }
            }
            case 5 -> {
                for (HoThan.Bo b : HoThan.Bo.values()) for (HoThan.O o : HoThan.O.values()) {
                    ds.add(new ItemEntry(Menu.themDong(HoThan.tao(o, b, TrangBi.Pham.CUC, 2), "", "&aChuột trái: &fLấy Cực Phẩm Trúc Cơ", "&eShift + Trái: &fLấy Hạ Phẩm Luyện Khí"),
                            () -> HoThan.tao(o, b, TrangBi.Pham.CUC, 2), () -> HoThan.tao(o, b, TrangBi.Pham.HA, 1)));
                }
            }
            default -> {}
        }
        return ds;
    }

    @FunctionalInterface
    private interface TaoItem {
        ItemStack get();
    }

    private record ItemEntry(ItemStack hienThi, TaoItem khiTrai, TaoItem khiShift) {}
}
