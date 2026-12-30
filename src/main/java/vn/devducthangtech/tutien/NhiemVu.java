package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** Nhiệm vụ ngày và tuần: tự đổi theo lịch, thưởng nhận trong /nhiemvu, quên nhận thì được trả khi đổi kỳ. */
final class NhiemVu {
    enum Viec { SAN_QUAI, THIEN, KHAI_KHOANG, LINH_THAO, LUYEN_DAN, KY_NANG, CAU_CA, DOT_PHA }

    enum Muc {
        N_SAN_QUAI(false, Viec.SAN_QUAI, 40, "Săn 40 quái thù địch", Material.IRON_SWORD, 0, 15, 15, VatPham.PHU_NANG_CAP, 1),
        N_THIEN(false, Viec.THIEN, 20, "Tu luyện 20 phút", Material.AMETHYST_SHARD, 1, 12, 20, VatPham.TU_KHI_DAN, 1),
        N_KHAI_KHOANG(false, Viec.KHAI_KHOANG, 150, "Khai khoáng 150 khối", Material.IRON_PICKAXE, 0, 12, 10, VatPham.TINH_THIET, 4),
        N_LINH_THAO(false, Viec.LINH_THAO, 10, "Hái 10 linh thảo", Material.FERN, 0, 12, 10, VatPham.HUYET_SAM, 2),
        N_LUYEN_DAN(false, Viec.LUYEN_DAN, 3, "Luyện thành 3 mẻ đan", Material.BREWING_STAND, 0, 15, 15, VatPham.BANG_TAM_LIEN, 2),
        N_KY_NANG(false, Viec.KY_NANG, 30, "Thi triển kỹ năng 30 lần", Material.BLAZE_POWDER, 1, 12, 15, VatPham.HOI_LINH_DAN, 1),
        N_CAU_CA(false, Viec.CAU_CA, 10, "Câu 10 con cá", Material.FISHING_ROD, 0, 12, 10, VatPham.LINH_THAO, 4),
        T_SAN_QUAI(true, Viec.SAN_QUAI, 400, "Săn 400 quái trong tuần", Material.DIAMOND_SWORD, 0, 100, 120, VatPham.HUYEN_NGOC, 3),
        T_THIEN(true, Viec.THIEN, 240, "Tu luyện 240 phút trong tuần", Material.AMETHYST_CLUSTER, 1, 80, 150, VatPham.TU_LINH_DAN, 3),
        T_KHAI_KHOANG(true, Viec.KHAI_KHOANG, 1500, "Khai khoáng 1,500 khối trong tuần", Material.DIAMOND_PICKAXE, 0, 90, 100, VatPham.HUYEN_NGOC, 2),
        T_LUYEN_DAN(true, Viec.LUYEN_DAN, 20, "Luyện thành 20 mẻ đan trong tuần", Material.CAULDRON, 0, 100, 120, VatPham.TU_DUONG_HOA, 3),
        T_LINH_THAO(true, Viec.LINH_THAO, 80, "Hái 80 linh thảo trong tuần", Material.FLOWERING_AZALEA, 0, 80, 100, VatPham.TU_DUONG_HOA, 2),
        T_DOT_PHA(true, Viec.DOT_PHA, 1, "Đột phá 1 tầng hoặc cảnh giới", Material.NETHER_STAR, 1, 120, 120, VatPham.PHU_BAO_HO, 1);
        final boolean tuan; final Viec viec; final int can, canhGioi, slQua; final String ten; final Material icon; final long lt; final double phut; final VatPham qua;
        Muc(boolean tuan, Viec viec, int can, String ten, Material icon, int cg, long lt, double phut, VatPham qua, int sl) {
            this.tuan = tuan; this.viec = viec; this.can = can; this.ten = ten; this.icon = icon; this.canhGioi = cg; this.lt = lt; this.phut = phut; this.qua = qua; this.slQua = sl;
        }
    }

    /** Nhiệm vụ Chính Tuyến nối tiếp: hoàn thành nhận Sách Bí Tịch Pháp Thuật / Thần Thông / Bị Động. */
    enum ChinhTuyen {
        CT1("Bước Đầu Nhập Đạo", "Đạt cảnh giới Luyện Khí Tầng 1", 1, 1, "KN_HOA_CAU", 20),
        CT2("Thân Pháp Sơ Thành", "Đạt Luyện Khí Tầng 3", 1, 3, "KN_LANG_BA", 30),
        CT3("Tự Hồi Linh Khí", "Đạt Luyện Khí Tầng 5", 1, 5, "NT_TU_HOI_LINH", 45),
        CT4("Ngự Phong Khởi Bước", "Đạt Luyện Khí Tầng 7", 1, 7, "KN_NGU_PHONG", 60),
        CT5("Trúc Cơ Đắc Đạo", "Đột phá thành công Trúc Cơ Tầng 1", 2, 1, "KN_NGU_KIEM", 120),
        CT6("Thiên Phạt Giáng Lâm", "Đạt Trúc Cơ Tầng 3", 2, 3, "TT_THIEN_PHAT_LOI", 180),
        CT7("Vạn Kiếm Quy Tông", "Đạt Trúc Cơ Tầng 6", 2, 6, "TT_VAN_KIEM_QUY_TONG", 250),
        CT8("Kim Đan Bất Hủ", "Độ kiếp lên Kim Đan Tầng 1", 3, 1, "TT_PHA_KHONG_DON", 500);

        final String ten, moTa, maSach;
        final int cg, tang;
        final long lt;
        ChinhTuyen(String ten, String moTa, int cg, int tang, String maSach, long lt) {
            this.ten = ten; this.moTa = moTa; this.cg = cg; this.tang = tang; this.maSach = maSach; this.lt = lt;
        }
        boolean dat(NguoiChoi n) { return n.canhGioi > cg || (n.canhGioi == cg && n.tang >= tang); }
    }

    private final TuTienPlugin pl; private final Random r = new Random();
    NhiemVu(TuTienPlugin pl) { this.pl = pl; }
    private static long kyNgay() { return LocalDate.now().toEpochDay(); }
    private static long kyTuan() { return LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay(); }

    /** Đổi nhiệm vụ nếu sang ngày hoặc tuần mới. */
    void lamMoi(Player p, NguoiChoi n) {
        boolean ngay = n.nvNgay != kyNgay(), tuan = n.nvTuan != kyTuan();
        if (!ngay && !tuan) return;
        // Đặt kỳ mới trước: trả thưởng có thể lên tầng rồi gọi ngược lại vào đây
        n.nvNgay = kyNgay(); n.nvTuan = kyTuan();
        for (Muc m : new ArrayList<>(n.nvDs)) {
            if (!(m.tuan ? tuan : ngay)) continue;
            if (xong(n, m) && !n.nvNhan.contains(m)) traThuong(p, n, m);
            n.nvDs.remove(m); n.nvTienDo.remove(m); n.nvNhan.remove(m);
        }
        if (ngay) chon(n, false, pl.getConfig().getInt("nhiem-vu.so-ngay", 3));
        if (tuan) chon(n, true, pl.getConfig().getInt("nhiem-vu.so-tuan", 2));
        pl.kho.luu(n);
        T.gui(p, "&eNhiệm vụ " + (ngay ? "ngày" : "") + (ngay && tuan ? " và " : "") + (tuan ? "tuần" : "") + " mới đã có: &f/nhiemvu");
    }
    private void chon(NguoiChoi n, boolean tuan, int so) {
        List<Muc> c = new ArrayList<>();
        for (Muc m : Muc.values()) if (m.tuan == tuan && n.canhGioi >= m.canhGioi && !(m.viec == Viec.DOT_PHA && n.canhGioi > 2)) c.add(m);
        Collections.shuffle(c, r);
        n.nvDs.addAll(c.subList(0, Math.max(0, Math.min(so, c.size()))));
    }
    static boolean xong(NguoiChoi n, Muc m) { return n.nvTienDo.getOrDefault(m, 0) >= m.can; }

    void tien(Player p, Viec v, int x) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || x <= 0) return;
        lamMoi(p, n);
        for (Muc m : n.nvDs) {
            if (m.viec != v || xong(n, m)) continue;
            int t = Math.min(m.can, n.nvTienDo.merge(m, x, Integer::sum)); n.nvTienDo.put(m, t);
            if (t >= m.can) {
                T.gui(p, "&a✔ Hoàn thành nhiệm vụ: &f" + m.ten + "&a. Nhận thưởng tại &f/nhiemvu");
                p.playSound(p.getLocation(), "ui.toast.challenge_complete", 0.7f, 1.3f); pl.kho.luu(n);
            }
        }
    }

    private long lt(Muc m) { return Math.round(m.lt * pl.getConfig().getDouble("nhiem-vu.he-so-thuong", 1.0)); }
    private double tuVi(NguoiChoi n, Muc m) { return n.canhGioi == 0 ? 0 : m.phut * pl.luat.cg(n).tuLuyen() * (n.linhCan == null ? 1 : n.linhCan.tocDo); }

    private void traThuong(Player p, NguoiChoi n, Muc m) {
        n.nvNhan.add(m); n.vi += lt(m); pl.cho(p, m.qua.tao(m.slQua));
        double tv = tuVi(n, m); if (tv > 0) pl.themTuVi(p, n, tv);
        StringBuilder s = new StringBuilder("&aThưởng &f" + m.ten + "&a: &b+" + lt(m) + " LT" + (tv > 0 ? "&a, &b+" + T.so(tv) + " tu vi" : "") + "&a, " + m.qua.ten + " &fx" + m.slQua);
        if (m.tuan) {
            VatPham ng = pl.phaBao.ngocNgauNhien(); pl.cho(p, ng.tao(1)); s.append("&a, ").append(ng.ten);
            if (r.nextDouble() * 100 < pl.getConfig().getDouble("nhiem-vu.tuan-phap-bao", 20)) { var pb = pl.phaBao.ngauNhien(PhaBao.Pham.THUONG); pl.cho(p, pb); s.append("&a, ").append(pb.getItemMeta().getDisplayName()); }
        }
        T.gui(p, s.toString()); pl.kho.luu(n);
    }

    static String tomTat(NguoiChoi n, boolean tuan) {
        int x = 0, t = 0; for (Muc m : Muc.values()) if (m.tuan == tuan && n.nvDs.contains(m)) { t++; if (xong(n, m)) x++; }
        return x + "/" + t;
    }

    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        lamMoi(p, n);
        Menu m = new Menu("&8Nhiệm Vụ Tu Tiên (/nhiemvu)", 5);
        LocalDateTime gio = LocalDateTime.now(); long ph = Duration.between(gio, gio.toLocalDate().plusDays(1).atStartOfDay()).toMinutes();
        m.dat(4, Menu.o(Material.WRITABLE_BOOK, "&e&lNhiệm Vụ Trưởng Lão", "&7Ngày: &f" + tomTat(n, false) + " &8(đổi sau " + ph / 60 + "g" + ph % 60 + "p)", "&7Tuần: &f" + tomTat(n, true) + " &8(đổi vào thứ Hai)"));
        int o = 10, o2 = 28;
        for (Muc x : Muc.values()) {
            if (!n.nvDs.contains(x)) continue;
            int t = n.nvTienDo.getOrDefault(x, 0); boolean xg = xong(n, x), nhan = n.nvNhan.contains(x); double tv = tuVi(n, x);
            int slot = x.tuan ? o2 : o; if (x.tuan) o2 += 2; else o += 2;
            if (slot % 9 == 8 || slot % 9 == 0) continue; // config đặt quá nhiều nhiệm vụ
            m.dat(slot, Menu.o(nhan ? Material.MINECART : x.icon, (x.tuan ? "&d[Tuần] " : "&e[Ngày] ") + "&f" + x.ten,
                    "&7Tiến độ: " + (xg ? "&a" : "&e") + T.so(t) + "/" + T.so(x.can), "", "&6Phần thưởng:", "&7• &b" + lt(x) + " hạ phẩm LT",
                    tv > 0 ? "&7• &b" + T.so(tv) + " tu vi" : "&8• Tu vi (cần Luyện Khí)", "&7• " + x.qua.ten + " &fx" + x.slQua,
                    x.tuan ? "&7• 1 linh ngọc, cơ hội nhận pháp bảo" : "", nhan ? "&8Đã nhận thưởng" : xg ? "&a✔ Bấm để nhận thưởng!" : "&7Chưa hoàn thành"), !xg || nhan ? null : c -> {
                // Menu có thể mở qua nửa đêm: kiểm tra lại từ đầu
                lamMoi(p, n); if (n.nvDs.contains(x) && xong(n, x) && !n.nvNhan.contains(x)) { traThuong(p, n, x); HieuUng.dotPha(p); }
                menu(p);
            });
        }
        m.dat(38, Menu.o(Material.ENCHANTED_BOOK, "&d&lNhiệm Vụ Chính Tuyến",
                "&7Tiến độ: &e" + n.chinhTuyen + "/" + ChinhTuyen.values().length,
                n.chinhTuyen < ChinhTuyen.values().length ? "&7Kế tiếp: &f" + ChinhTuyen.values()[n.chinhTuyen].ten : "&aĐã hoàn thành tất cả!",
                "&eBấm để mở danh sách & nhận Bí Tịch"), t -> menuChinhTuyen(p));
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 5); p.openInventory(m.getInventory());
    }

    void menuChinhTuyen(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu("&d&l✦ NHIỆM VỤ CHÍNH TUYẾN (BÍ TỊCH) ✦", 4);
        ChinhTuyen[] all = ChinhTuyen.values();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 22};
        for (int i = 0; i < all.length && i < slots.length; i++) {
            final int idx = i;
            ChinhTuyen ct = all[i];
            boolean daNhan = idx < n.chinhTuyen;
            boolean hienTai = idx == n.chinhTuyen;
            boolean du = ct.dat(n);
            ItemStack sach = BiTich.taoTuMa(ct.maSach);
            String tenSach = sach != null && sach.hasItemMeta() ? sach.getItemMeta().getDisplayName() : ct.maSach;
            Material icon = daNhan ? Material.BOOK : (hienTai && du ? Material.ENCHANTED_BOOK : (hienTai ? Material.WRITABLE_BOOK : Material.GRAY_DYE));
            m.dat(slots[i], Menu.o(icon,
                    (daNhan ? "&a✔ " : hienTai && du ? "&e★ " : "&7") + "Chương " + (idx + 1) + ": &f" + ct.ten,
                    "&7Yêu cầu: &e" + ct.moTa,
                    "&6Phần thưởng:",
                    "&7• " + tenSach,
                    "&7• &b+" + ct.lt + " hạ phẩm LT",
                    "",
                    daNhan ? "&8Đã nhận thưởng" : (!hienTai ? "&8Hoàn thành chương trước đó" : du ? "&a✔ Bấm để nhận Bí Tịch!" : "&cChưa đạt yêu cầu")),
                    (!hienTai || !du) ? null : c -> {
                        if (n.chinhTuyen != idx || !ct.dat(n)) { menuChinhTuyen(p); return; }
                        n.chinhTuyen = idx + 1;
                        n.vi += ct.lt;
                        if (sach != null) pl.cho(p, sach);
                        pl.kho.luu(n);
                        HieuUng.dotPha(p);
                        T.gui(p, "&a✦ Hoàn thành Chính Tuyến &f" + ct.ten + "&a! Nhận " + tenSach + " &avà &b+" + ct.lt + " LT&a!");
                        menuChinhTuyen(p);
                    });
        }
        m.dat(30, Menu.o(Material.ARROW, "&7← Về Nhiệm Vụ"), t -> menu(p));
        m.dat(32, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 4);
        p.openInventory(m.getInventory());
    }
}
