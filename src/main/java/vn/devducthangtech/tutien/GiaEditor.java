package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

/**
 * Giao diện OP chỉnh giá trực tiếp trong game cho:
 *  1) Toàn bộ đồ vật Tu Tiên (VatPham -> config.yml shop + tỉ giá bán Linh Thạch Hạ Phẩm)
 *  2) Toàn bộ khối & tài nguyên Minecraft (ShopKhoi -> shop_khoi.yml)
 * Hỗ trợ cả nút +/- và nhập số chính xác qua chat (gõ "huy" để hủy).
 */
final class GiaEditor {
    record ChoNhap(boolean laVatPham, String key, boolean laMua, int catQuay, int trangQuay) {}

    private final TuTienPlugin pl;
    private final Map<UUID, ChoNhap> dangNhap = new HashMap<>();

    GiaEditor(TuTienPlugin pl) { this.pl = pl; }

    boolean dangChoNhap(UUID u) { return dangNhap.containsKey(u); }

    /** Xử lý chat nếu admin đang nhập giá. Trả về true nếu đã nuốt tin nhắn. */
    boolean xuLyChat(Player p, String raw) {
        ChoNhap c = dangNhap.remove(p.getUniqueId());
        if (c == null) return false;
        String s = raw == null ? "" : raw.trim().replace(",", "");
        if (s.equalsIgnoreCase("huy") || s.equalsIgnoreCase("cancel")) {
            T.gui(p, "&8Đã hủy nhập giá.");
            Bukkit.getScheduler().runTask(pl, () -> moLai(p, c));
            return true;
        }
        double val;
        try {
            val = Double.parseDouble(s);
            if (Double.isNaN(val) || Double.isInfinite(val) || val < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            T.gui(p, "&cSố không hợp lệ! Nhập số >= 0 (vd: &f100&c, &f33.33&c, &f10000&c) hoặc gõ &fhuy&c.");
            dangNhap.put(p.getUniqueId(), c);
            return true;
        }
        val = ShopKhoi.round2(val);
        final double valF = val;
        Bukkit.getScheduler().runTask(pl, () -> {
            if (c.laVatPham()) {
                if (c.key().equals("LINH_THACH_HA")) {
                    pl.getConfig().set("linh-thach.gia-ban", valF);
                    pl.saveConfig();
                    pl.shopKhoi.tai();
                    T.gui(p, "&aĐã đặt tỉ giá BÁN 1 Hạ Phẩm Linh Thạch = &e" + ShopKhoi.fmt(valF) + " " + pl.tien.ten() + " &a(Shop vẫn KHÔNG bán lại LT).");
                    moChinhSuaTuTien(p, "LINH_THACH_HA", c.trangQuay());
                } else {
                    capNhatShopTuTien(c.key(), Math.max(0, Math.round(valF)), null, null);
                    T.gui(p, "&aĐã cập nhật giá &f" + c.key() + " &a= &e" + T.so(Math.round(valF)));
                    moChinhSuaTuTien(p, c.key(), c.trangQuay());
                }
            } else {
                Material m = Material.matchMaterial(c.key());
                if (m != null) {
                    ShopKhoi.Muc muc = pl.shopKhoi.lay(m);
                    double mua = muc != null ? muc.mua() : 0;
                    double ban = muc != null ? muc.ban() : 0;
                    boolean bat = muc == null || muc.bat();
                    if (c.laMua()) mua = valF; else ban = valF;
                    pl.shopKhoi.datGia(m, mua, ban, bat);
                    T.gui(p, "&aĐã cập nhật &f" + ShopKhoi.tenDep(m) + "&a: Mua &e" + ShopKhoi.fmt(mua) + " &7| Bán &a" + ShopKhoi.fmt(ban));
                    moChinhSuaKhoi(p, m, c.catQuay(), c.trangQuay());
                }
            }
        });
        return true;
    }

    private void moLai(Player p, ChoNhap c) {
        if (c.laVatPham()) moChinhSuaTuTien(p, c.key(), c.trangQuay());
        else {
            Material m = Material.matchMaterial(c.key());
            if (m != null) moChinhSuaKhoi(p, m, c.catQuay(), c.trangQuay());
            else moDanhSachKhoi(p, c.catQuay(), c.trangQuay());
        }
    }

    // ==================== MENU CHÍNH (/ttop gia | /setgia) ====================
    void moChinh(Player p) {
        if (!p.hasPermission("tutien.admin")) { T.gui(p, "&cChỉ OP mới được mở menu set giá!"); return; }
        double giaLt = pl.getConfig().getDouble("linh-thach.gia-ban", 10000);
        Menu m = new Menu("&8&l✦ QUẢN LÝ GIÁ VẬT PHẨM (OP) ✦", 3);

        m.dat(11, Menu.o(Material.NETHER_STAR, "&d&lMenu Đồ Vật Tu Tiên",
                "&7Chỉnh giá &f/tushop &7cho toàn bộ vật phẩm Tu Tiên",
                "&7(đan dược, phù, vật liệu, linh thảo, linh ngọc...)",
                "&7• Bật/tắt bán trong shop",
                "&7• Đổi tiền tệ: &eVAULT &7↔ &bLINH_THACH",
                "&eBấm để mở danh sách"),
                t -> moDanhSachTuTien(p, 0));

        m.dat(13, Menu.o(Material.PLAYER_HEAD, "&b&lTỉ Giá Bán Linh Thạch",
                "&7Bán 1 Hạ Phẩm → &e" + ShopKhoi.fmt(giaLt) + " " + pl.tien.ten(),
                "&7Trung Phẩm (x10) → &e" + ShopKhoi.fmt(giaLt * 10),
                "&7Thượng Phẩm (x100) → &e" + ShopKhoi.fmt(giaLt * 100),
                "&cShop KHÔNG bán lại Linh Thạch",
                "&eBấm để chỉnh tỉ giá bán LT"),
                t -> moChinhSuaTuTien(p, "LINH_THACH_HA", 0));

        m.dat(15, Menu.o(Material.DIAMOND, "&a&lMenu Khối & Vật Phẩm Minecraft",
                "&7Chỉnh giá &f/shop &7cho toàn bộ khối & tài nguyên",
                "&7Chuẩn Kim Cương (1% của " + ShopKhoi.fmt(giaLt) + "):",
                "&7• Mua: &e" + ShopKhoi.fmt(pl.shopKhoi.chuanKimCuongMua()),
                "&7• Bán: &a" + ShopKhoi.fmt(pl.shopKhoi.chuanKimCuongBan()) + " &8(1/3 giá mua)",
                "&eBấm để mở danh sách"),
                t -> moDanhSachKhoi(p, 0, 0));

        m.dat(22, Menu.o(Material.BARRIER, "&cĐóng"), t -> p.closeInventory());
        pl.giaoDien.vien(m, 3);
        p.openInventory(m.getInventory());
    }

    // ==================== DANH SÁCH ĐỒ VẬT TU TIÊN ====================
    void moDanhSachTuTien(Player p, int trang) {
        if (!p.hasPermission("tutien.admin")) return;
        List<VatPham> ds = new ArrayList<>();
        for (VatPham v : VatPham.values()) {
            // Linh thạch trung/thượng/cực không bán qua shop (chỉ chỉnh tỉ giá bán hạ phẩm)
            if (v == VatPham.LINH_THACH_TRUNG || v == VatPham.LINH_THACH_THUONG || v == VatPham.LINH_THACH_CUC) continue;
            ds.add(v);
        }
        int moiTrang = 36;
        int tongTrang = Math.max(1, (ds.size() + moiTrang - 1) / moiTrang);
        int tr = Math.max(0, Math.min(trang, tongTrang - 1));
        Menu m = new Menu("&8Set Giá Tu Tiên &7(" + (tr + 1) + "/" + tongTrang + ")", 6);

        Map<String, Map<?, ?>> trongShop = mapShopTuTien();
        int start = tr * moiTrang;
        for (int i = 0; i < moiTrang && start + i < ds.size(); i++) {
            VatPham v = ds.get(start + i);
            ItemStack it = v.tao(1);
            if (v == VatPham.LINH_THACH_HA) {
                double giaBan = pl.getConfig().getDouble("linh-thach.gia-ban", 10000);
                m.dat(i, Menu.themDong(it, "",
                        "&7Loại: &bTỉ giá bán (Shop KHÔNG bán lại)",
                        "&71 Hạ Phẩm bán được: &e" + ShopKhoi.fmt(giaBan) + " " + pl.tien.ten(),
                        "&eBấm để chỉnh tỉ giá"),
                        t -> moChinhSuaTuTien(p, v.name(), tr));
            } else {
                Map<?, ?> row = trongShop.get(v.name());
                boolean ban = row != null;
                long gia = row != null ? ChoDen.so(row, "gia", 0) : 0;
                String loai = row != null ? String.valueOf(row.get("tien")) : "VAULT";
                m.dat(i, Menu.themDong(it, "",
                        ban ? "&aĐang bán trong /tushop" : "&8Chưa bật bán trong /tushop",
                        ban ? "&7Giá: " + pl.gia(gia, loai) : "&7Bấm để bật bán & đặt giá",
                        "&eBấm để chỉnh giá"),
                        t -> moChinhSuaTuTien(p, v.name(), tr));
            }
        }

        m.dat(45, Menu.o(Material.ARROW, tr > 0 ? "&e← Trang trước" : "&8Trang đầu"),
                tr > 0 ? t -> moDanhSachTuTien(p, tr - 1) : null);
        m.dat(49, Menu.o(Material.NETHER_STAR, "&b← Quay lại Quản Lý Giá"), t -> moChinh(p));
        m.dat(50, Menu.o(Material.EMERALD, "&aXem /tushop thực tế"), t -> pl.giaoDien.shop(p));
        m.dat(53, Menu.o(Material.ARROW, tr + 1 < tongTrang ? "&eTrang sau →" : "&8Trang cuối"),
                tr + 1 < tongTrang ? t -> moDanhSachTuTien(p, tr + 1) : null);
        p.openInventory(m.getInventory());
    }

    private void moChinhSuaTuTien(Player p, String vpId, int trangQuay) {
        VatPham v = VatPham.tim(vpId);
        if (v == null) { moDanhSachTuTien(p, trangQuay); return; }
        boolean laLtHa = v == VatPham.LINH_THACH_HA;

        Menu m = new Menu("&8Chỉnh giá: &f" + vpId, 4);
        if (laLtHa) {
            double giaBan = pl.getConfig().getDouble("linh-thach.gia-ban", 10000);
            m.dat(4, Menu.themDong(v.tao(1), "",
                    "&7Tỉ giá BÁN 1 Hạ Phẩm LT:",
                    "&e" + ShopKhoi.fmt(giaBan) + " " + pl.tien.ten(),
                    "&7Trung Phẩm (x10): &e" + ShopKhoi.fmt(giaBan * 10),
                    "&7Thượng Phẩm (x100): &e" + ShopKhoi.fmt(giaBan * 100),
                    "&cShop KHÔNG bán lại Linh Thạch"));

            double[] deltas = {-1000, -100, -10, 10, 100, 1000};
            int[] slots = {10, 11, 12, 14, 15, 16};
            for (int i = 0; i < deltas.length; i++) {
                double d = deltas[i];
                m.dat(slots[i], Menu.o(d < 0 ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE,
                        (d > 0 ? "&a+" : "&c") + ShopKhoi.fmt(d),
                        "&7Shift: x10 (&f" + ShopKhoi.fmt(Math.abs(d * 10)) + "&7)"),
                        t -> {
                            double cur = pl.getConfig().getDouble("linh-thach.gia-ban", 10000);
                            double moi = Math.max(0, ShopKhoi.round2(cur + d * (t.isShiftClick() ? 10 : 1)));
                            pl.getConfig().set("linh-thach.gia-ban", moi);
                            pl.saveConfig();
                            pl.shopKhoi.tai();
                            moChinhSuaTuTien(p, vpId, trangQuay);
                        });
            }
            m.dat(22, Menu.o(Material.NAME_TAG, "&e&lNhập Tỉ Giá Bằng Chat",
                    "&7Gõ số chính xác (vd: &f10000&7)"), t -> {
                p.closeInventory();
                dangNhap.put(p.getUniqueId(), new ChoNhap(true, vpId, false, 0, trangQuay));
                T.gui(p, "&eHãy nhập tỉ giá bán mới cho &b1 Hạ Phẩm Linh Thạch &e(gõ &fhuy &eđể hủy):");
            });
        } else {
            Map<String, Map<?, ?>> trongShop = mapShopTuTien();
            Map<?, ?> row = trongShop.get(vpId);
            boolean bat = row != null;
            long gia = row != null ? ChoDen.so(row, "gia", 100) : 100;
            String loai = row != null ? String.valueOf(row.get("tien")) : "VAULT";

            m.dat(4, Menu.themDong(v.tao(1), "",
                    "&7Trạng thái: " + (bat ? "&aĐANG BÁN trong /tushop" : "&cĐÃ TẮT"),
                    "&7Giá: " + pl.gia(gia, loai),
                    "&7Tiền tệ: &f" + loai));

            long[] deltas = {-100, -10, -1, 1, 10, 100};
            int[] slots = {10, 11, 12, 14, 15, 16};
            for (int i = 0; i < deltas.length; i++) {
                long d = deltas[i];
                m.dat(slots[i], Menu.o(d < 0 ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE,
                        (d > 0 ? "&a+" : "&c") + d,
                        "&7Shift: x10 (&f" + Math.abs(d * 10) + "&7)"),
                        t -> {
                            long moi = Math.max(0, gia + d * (t.isShiftClick() ? 10 : 1));
                            capNhatShopTuTien(vpId, moi, loai, true);
                            moChinhSuaTuTien(p, vpId, trangQuay);
                        });
            }
            m.dat(20, Menu.o(bat ? Material.LIME_DYE : Material.GRAY_DYE,
                    bat ? "&aĐang BẬT bán (/tushop)" : "&cĐang TẮT bán",
                    "&eBấm để đổi trạng thái"), t -> {
                capNhatShopTuTien(vpId, gia, loai, !bat);
                moChinhSuaTuTien(p, vpId, trangQuay);
            });
            m.dat(22, Menu.o(Material.NAME_TAG, "&e&lNhập Giá Bằng Chat",
                    "&7Gõ số chính xác (vd: &f500&7, &f2500&7)"), t -> {
                p.closeInventory();
                dangNhap.put(p.getUniqueId(), new ChoNhap(true, vpId, true, 0, trangQuay));
                T.gui(p, "&eHãy nhập giá mới cho &f" + vpId + " &e(gõ &fhuy &eđể hủy):");
            });
            m.dat(24, Menu.o(loai.equals("VAULT") ? Material.GOLD_INGOT : Material.AMETHYST_SHARD,
                    "&bTiền tệ: &f" + loai,
                    "&eBấm để đổi giữa &fVAULT &evà &bLINH_THACH"), t -> {
                String moiLoai = loai.equals("VAULT") ? "LINH_THACH" : "VAULT";
                capNhatShopTuTien(vpId, gia, moiLoai, true);
                moChinhSuaTuTien(p, vpId, trangQuay);
            });
        }
        m.dat(31, Menu.o(Material.ARROW, "&b← Về Danh Sách Đồ Tu Tiên"), t -> moDanhSachTuTien(p, trangQuay));
        pl.giaoDien.vien(m, 4);
        p.openInventory(m.getInventory());
    }

    private Map<String, Map<?, ?>> mapShopTuTien() {
        Map<String, Map<?, ?>> map = new LinkedHashMap<>();
        for (Map<?, ?> row : pl.getConfig().getMapList("shop")) {
            Object vp = row.get("vat-pham");
            if (vp != null) map.put(String.valueOf(vp).toUpperCase(Locale.ROOT), row);
        }
        return map;
    }

    private void capNhatShopTuTien(String vpId, long gia, String loai, Boolean bat) {
        List<Map<String, Object>> ds = new ArrayList<>();
        boolean timThay = false;
        for (Map<?, ?> row : pl.getConfig().getMapList("shop")) {
            Map<String, Object> copy = new LinkedHashMap<>();
            row.forEach((k, v) -> copy.put(String.valueOf(k), v));
            String id = String.valueOf(copy.get("vat-pham")).toUpperCase(Locale.ROOT);
            if (id.equals(vpId.toUpperCase(Locale.ROOT))) {
                timThay = true;
                if (bat != null && !bat) continue; // xóa khỏi shop
                copy.put("gia", Math.max(0, gia));
                if (loai != null) copy.put("tien", loai);
            }
            ds.add(copy);
        }
        if (!timThay && (bat == null || bat)) {
            Map<String, Object> moi = new LinkedHashMap<>();
            moi.put("vat-pham", vpId.toUpperCase(Locale.ROOT));
            moi.put("gia", Math.max(0, gia));
            moi.put("tien", loai == null ? "VAULT" : loai);
            ds.add(moi);
        }
        pl.getConfig().set("shop", ds);
        pl.saveConfig();
    }

    // ==================== DANH SÁCH KHỐI MINECRAFT ====================
    void moDanhSachKhoi(Player p, int cat, int trang) {
        if (!p.hasPermission("tutien.admin")) return;
        List<Material> all = new ArrayList<>();
        for (Material m : pl.shopKhoi.tatCa()) {
            ShopKhoi.Muc muc = pl.shopKhoi.lay(m);
            if (muc != null && (cat == 0 || muc.cat() == cat)) all.add(m);
        }
        int moiTrang = 36;
        int tongTrang = Math.max(1, (all.size() + moiTrang - 1) / moiTrang);
        int tr = Math.max(0, Math.min(trang, tongTrang - 1));
        final int catF = cat;
        Menu m = new Menu("&8Set Giá Khối MC &7- " + ShopKhoi.DanhMuc.values()[cat].ten + " &8(" + (tr + 1) + "/" + tongTrang + ")", 6);

        for (int i = 0; i < ShopKhoi.DanhMuc.values().length; i++) {
            final int ci = i;
            ShopKhoi.DanhMuc d = ShopKhoi.DanhMuc.values()[i];
            m.dat(i, Menu.o(d.icon, (i == cat ? "&a&l► " : "&7") + d.ten, "&eBấm để lọc"),
                    t -> moDanhSachKhoi(p, ci, 0));
        }

        int start = tr * moiTrang;
        for (int i = 0; i < moiTrang && start + i < all.size(); i++) {
            Material mat = all.get(start + i);
            ShopKhoi.Muc muc = pl.shopKhoi.lay(mat);
            m.dat(9 + i, Menu.o(mat, (muc.bat() ? "&f" : "&8[TẮT] ") + ShopKhoi.tenDep(mat),
                    "&7Mua: &e" + ShopKhoi.fmt(muc.mua()) + " &7| Bán: &a" + ShopKhoi.fmt(muc.ban()),
                    "&eBấm để chỉnh giá"),
                    t -> moChinhSuaKhoi(p, mat, catF, tr));
        }

        m.dat(45, Menu.o(Material.ARROW, tr > 0 ? "&e← Trang trước" : "&8Trang đầu"),
                tr > 0 ? t -> moDanhSachKhoi(p, catF, tr - 1) : null);
        m.dat(49, Menu.o(Material.NETHER_STAR, "&b← Quay lại Quản Lý Giá"), t -> moChinh(p));
        m.dat(50, Menu.o(Material.GRASS_BLOCK, "&aMở /shop thực tế"), t -> pl.shopKhoi.mo(p, catF, tr));
        m.dat(53, Menu.o(Material.ARROW, tr + 1 < tongTrang ? "&eTrang sau →" : "&8Trang cuối"),
                tr + 1 < tongTrang ? t -> moDanhSachKhoi(p, catF, tr + 1) : null);
        p.openInventory(m.getInventory());
    }

    private void moChinhSuaKhoi(Player p, Material mat, int catQuay, int trangQuay) {
        ShopKhoi.Muc muc = pl.shopKhoi.lay(mat);
        if (muc == null) { moDanhSachKhoi(p, catQuay, trangQuay); return; }
        Menu m = new Menu("&8Giá MC: &f" + ShopKhoi.tenDep(mat), 4);
        m.dat(4, Menu.o(mat, "&e&l" + ShopKhoi.tenDep(mat),
                "&7Trạng thái: " + (muc.bat() ? "&aĐANG BÁN" : "&cĐÃ TẮT"),
                "&7Shop bán (người chơi mua): &e" + ShopKhoi.fmt(muc.mua()),
                "&7Shop mua (người chơi bán): &a" + ShopKhoi.fmt(muc.ban())));

        // Hàng 1: chỉnh giá MUA
        m.dat(10, Menu.o(Material.RED_STAINED_GLASS_PANE, "&cMua -10", "&7Shift: -100"),
                t -> { pl.shopKhoi.datGia(mat, Math.max(0, muc.mua() - (t.isShiftClick() ? 100 : 10)), muc.ban(), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(11, Menu.o(Material.RED_STAINED_GLASS_PANE, "&cMua -1", "&7Shift: -0.1"),
                t -> { pl.shopKhoi.datGia(mat, Math.max(0, muc.mua() - (t.isShiftClick() ? 0.1 : 1)), muc.ban(), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(13, Menu.o(Material.NAME_TAG, "&e&lNhập Giá MUA (Chat)", "&7Hiện tại: &e" + ShopKhoi.fmt(muc.mua())), t -> {
            p.closeInventory();
            dangNhap.put(p.getUniqueId(), new ChoNhap(false, mat.name(), true, catQuay, trangQuay));
            T.gui(p, "&eNhập giá SHOP BÁN (người chơi mua) cho &f" + ShopKhoi.tenDep(mat) + " &e(gõ &fhuy &eđể hủy):");
        });
        m.dat(15, Menu.o(Material.LIME_STAINED_GLASS_PANE, "&aMua +1", "&7Shift: +0.1"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua() + (t.isShiftClick() ? 0.1 : 1), muc.ban(), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(16, Menu.o(Material.LIME_STAINED_GLASS_PANE, "&aMua +10", "&7Shift: +100"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua() + (t.isShiftClick() ? 100 : 10), muc.ban(), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });

        // Hàng 2: chỉnh giá BÁN
        m.dat(19, Menu.o(Material.ORANGE_STAINED_GLASS_PANE, "&cBán -10", "&7Shift: -100"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua(), Math.max(0, muc.ban() - (t.isShiftClick() ? 100 : 10)), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(20, Menu.o(Material.ORANGE_STAINED_GLASS_PANE, "&cBán -1", "&7Shift: -0.1"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua(), Math.max(0, muc.ban() - (t.isShiftClick() ? 0.1 : 1)), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(22, Menu.o(Material.NAME_TAG, "&a&lNhập Giá BÁN (Chat)", "&7Hiện tại: &a" + ShopKhoi.fmt(muc.ban())), t -> {
            p.closeInventory();
            dangNhap.put(p.getUniqueId(), new ChoNhap(false, mat.name(), false, catQuay, trangQuay));
            T.gui(p, "&aNhập giá SHOP MUA (người chơi bán) cho &f" + ShopKhoi.tenDep(mat) + " &a(gõ &fhuy &ađể hủy):");
        });
        m.dat(24, Menu.o(Material.CYAN_STAINED_GLASS_PANE, "&aBán +1", "&7Shift: +0.1"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua(), muc.ban() + (t.isShiftClick() ? 0.1 : 1), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(25, Menu.o(Material.CYAN_STAINED_GLASS_PANE, "&aBán +10", "&7Shift: +100"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua(), muc.ban() + (t.isShiftClick() ? 100 : 10), muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });

        // Hàng 3: nút phụ
        m.dat(29, Menu.o(muc.bat() ? Material.LIME_DYE : Material.GRAY_DYE,
                muc.bat() ? "&aĐang BẬT" : "&cĐang TẮT", "&eBấm để bật/tắt trong /shop"),
                t -> { pl.shopKhoi.datGia(mat, muc.mua(), muc.ban(), !muc.bat()); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });
        m.dat(31, Menu.o(Material.ARROW, "&b← Về Danh Sách"), t -> moDanhSachKhoi(p, catQuay, trangQuay));
        m.dat(33, Menu.o(Material.BOOK, "&eKhôi phục giá mặc định", "&7Xóa override về công thức chuẩn"),
                t -> { pl.shopKhoi.xoaOverride(mat); moChinhSuaKhoi(p, mat, catQuay, trangQuay); });

        pl.giaoDien.vien(m, 4);
        p.openInventory(m.getInventory());
    }
}
