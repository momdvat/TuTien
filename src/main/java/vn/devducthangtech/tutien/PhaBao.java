package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.*;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.*;

/** Pháp bảo: chỉ số bị động khi cầm tay chính/tay phụ, thần thông khi chuột phải, khảm linh ngọc và tế luyện bằng linh thạch. */
final class PhaBao {
    static final int CAP_MAX = 10;
    static NamespacedKey K_LOAI, K_PHAM, K_CAP, K_NGOC, K_ID;
    private static TuTienPlugin chu;

    enum Pham {
        HA("Hạ Phẩm", "&b", 1.0, 1.0, 1, 1, 60), TRUNG("Trung Phẩm", "&d", 1.6, 1.25, 2, 1, 27), THUONG("Thượng Phẩm", "&5", 2.4, 1.6, 3, 2, 10),
        CUC("Cực Phẩm", "&6&l", 3.6, 2.0, 4, 3, 2.7), TIEN("Tiên Phẩm", "&c&l", 5.0, 2.6, 5, 4, 0.3);
        final String ten, mau; final double heSo, uy, trongSo; final int oKham, canhGioi;
        Pham(String ten, String mau, double heSo, double uy, int oKham, int canhGioi, double trongSo) {
            this.ten = ten; this.mau = mau; this.heSo = heSo; this.uy = uy; this.oKham = oKham; this.canhGioi = canhGioi; this.trongSo = trongSo;
        }
        static Pham quay(Random r, Pham toiDa) { return quay(r, HA, toiDa); }
        static Pham quay(Random r, Pham tu, Pham den) {
            double tong = 0; for (Pham p : values()) if (p.ordinal() >= tu.ordinal() && p.ordinal() <= den.ordinal()) tong += p.trongSo;
            double x = r.nextDouble() * tong;
            for (Pham p : values()) if (p.ordinal() >= tu.ordinal() && p.ordinal() <= den.ordinal() && (x -= p.trongSo) < 0) return p;
            return tu;
        }
    }

    enum Loai {
        PHI_KIEM(Material.IRON_SWORD, "Phi Kiếm", "Vạn Kiếm Quy Tông", "Phi kiếm lần lượt chém 3 kẻ địch trước mặt, kiếm khí lan 40-80 ô", VatPham.TINH_THIET, 12, new ChiSo(0, 6, 0, 0, 4, 0, 0), 5, 35, 12),
        HO_TAM_KINH(Material.CLOCK, "Hộ Tâm Kính", "Kính Quang Hộ Thể", "Giảm sát thương nhận vào (20-60 giây), tẩy hiệu ứng xấu", VatPham.LINH_BI, 12, new ChiSo(12, 0, 4, 0, 0, 0, 0), 0, 40, 30),
        DINH_LO(Material.CAULDRON, "Đỉnh Lò", "Đan Hỏa Phần Thiên", "Đan hỏa thiêu quanh thân 40-70 ô, 3 đợt | Cầm khi luyện đan: tăng tỉ lệ", VatPham.YEU_DAN_SO, 10, new ChiSo(6, 3, 0, 15, 0, 0, 0), 3, 45, 18),
        LINH_CHAU(Material.HEART_OF_THE_SEA, "Linh Châu", "Linh Châu Hồi Nguyên", "Hồi linh lực và máu", VatPham.HUYEN_NGOC, 2, new ChiSo(0, 0, 0, 40, 0, 0, 5), 0, 0, 45),
        THAN_AN(Material.BRICK, "Thần Ấn", "Trấn Sơn Ấn", "Ấn trấn áp vùng 50-80 ô quanh điểm nhìn: sát thương, làm chậm, suy yếu", VatPham.HON_THACH, 2, new ChiSo(0, 4, 2, 0, 0, 0, 3), 7, 50, 18),
        PHONG_PHIEN(Material.FEATHER, "Phong Linh Phiến", "Cuồng Phong Phiến", "Quạt gió hình nón 60-100 ô đẩy lùi yêu thú, bản thân tăng tốc", VatPham.MOC_LINH, 10, new ChiSo(0, 3, 0, 0, 3, 0, 0), 3, 30, 14),
        // v1.19.0: không luyện được ở /phabao, chỉ có ở bí cảnh và NPC riêng
        VAN_HON_PHIEN(Material.BLACK_BANNER, "Vạn Hồn Phiên", "Vạn Hồn Hắc Triều", "Cắm phiên mở Vùng Đen, oán linh trồi lên săn địch", VatPham.HON_THACH, 3, new ChiSo(0, 4, 0, 25, 0, 3, 0), 0, 0, 30),
        TRUNG_HAP(Material.HONEY_BOTTLE, "Phệ Kim Trùng Hạp", "Khai Hạp Dưỡng Trùng", "Nhận ngay 20 Trùng Số, chữa lành phân thân đang hiện", VatPham.HUYEN_NGOC, 3, new ChiSo(0, 3, 0, 20, 0, 0, 3), 0, 0, 45),
        // v1.20.0: luyện ở /phabao luyen từ Trúc Cơ, đeo vào ô để bay quanh thân
        VAN_KIEM_HAP(Material.CHISELED_BOOKSHELF, "Vạn Kiếm Hạp", "", "Hộp kiếm sau lưng, mở nắp là kiếm rợp trời", VatPham.TINH_THIET, 24, new ChiSo(0, 7, 0, 0, 5, 0, 2), 6.5, 0, 0),
        CUU_TIEU_LOI_DINH(Material.LIGHTNING_ROD, "Cửu Tiêu Lôi Đỉnh", "", "Đỉnh đồng tím dẫn lôi, đứng dưới trời quang cũng có sấm", VatPham.YEU_DAN_SO, 20, new ChiSo(0, 5, 0, 20, 0, 0, 5), 7, 0, 0),
        DONG_HOANG_CHUNG(Material.BELL, "Đông Hoàng Chung", "", "Chuông cổ hoàng kim, vừa hộ thể vừa trấn thế", VatPham.HON_THACH, 5, new ChiSo(20, 2, 5, 0, 0, 0, 2), 6, 0, 0),
        THAI_CUC_BAN(Material.RECOVERY_COMPASS, "Thái Cực Âm Dương Bàn", "", "Đĩa trận đen trắng xoay sau gáy, âm dương sinh diệt", VatPham.HUYEN_NGOC, 6, new ChiSo(8, 3, 2, 25, 0, 0, 5), 6.5, 0, 0),
        TRU_TIEN_KIEM_ANH(Material.NETHERITE_SWORD, "Tru Tiên Kiếm Ảnh", "", "Song kiếm bắt chéo sau vai như đôi cánh máu", VatPham.TINH_THIET, 26, new ChiSo(0, 9, 0, 0, 6, 2, 0), 7, 0, 0),
        TU_DIEN_PHI_LUAN(Material.MUSIC_DISC_5, "Tử Điện Phi Luân", "", "Hai bánh xe sét tím quay hai bên vai", VatPham.YEU_DAN_SO, 16, new ChiSo(0, 7, 0, 0, 5, 0, 2), 6.5, 0, 0),
        HUYEN_VU_PHIEN(Material.NAUTILUS_SHELL, "Huyền Vũ Thần Giáp Phiến", "", "Ba mảnh mai rùa cổ quay quanh ngực", VatPham.LINH_BI, 20, new ChiSo(22, 0, 7, 0, 0, 0, 0), 5, 0, 0),
        HUYEN_THIEN_HO_LO(Material.HONEY_BOTTLE, "Huyền Thiên Hồ Lô", "", "Bầu nhỏ chứa biển lửa, nuốt cả mây mù", VatPham.MOC_LINH, 20, new ChiSo(0, 4, 0, 30, 0, 0, 3), 6, 0, 0),
        CUU_PHAM_LIEN_DAI(Material.PINK_PETALS, "Cửu Phẩm Liên Đài", "", "Đài sen chín cánh nở dưới gót, tà ma không dám lại gần", VatPham.MOC_LINH, 24, new ChiSo(18, 0, 3, 20, 0, 0, 3), 6, 0, 0),
        NGU_SAC_PHIEN(Material.WHITE_BANNER, "Ngũ Sắc Phiên", "", "Năm lá cờ ngũ hành xoay vần sau gáy", VatPham.HON_THACH, 4, new ChiSo(4, 4, 2, 15, 2, 0, 3), 6.5, 0, 0);
        final Material mat; final String ten, chieu, moTa; final VatPham vatLieu; final int slVatLieu, linhLuc, hoiChieu; final ChiSo cs; final double goc;
        Loai(Material mat, String ten, String chieu, String moTa, VatPham vl, int sl, ChiSo cs, double goc, int ll, int cd) {
            this.mat = mat; this.ten = ten; this.chieu = chieu; this.moTa = moTa; this.vatLieu = vl; this.slVatLieu = sl; this.cs = cs; this.goc = goc; this.linhLuc = ll; this.hoiChieu = cd;
        }
    }

    /** chiMang, hutMau, kyNang tính theo %. */
    record ChiSo(double hp, double satThuong, double phongNgu, double linhLuc, double chiMang, double hutMau, double kyNang) {
        static final ChiSo KHONG = new ChiSo(0, 0, 0, 0, 0, 0, 0);
        ChiSo nhan(double k) { return new ChiSo(hp * k, satThuong * k, phongNgu * k, linhLuc * k, chiMang * Math.sqrt(k), hutMau * Math.sqrt(k), kyNang * k); }
        ChiSo cong(ChiSo o) { return new ChiSo(hp + o.hp, satThuong + o.satThuong, phongNgu + o.phongNgu, linhLuc + o.linhLuc, chiMang + o.chiMang, hutMau + o.hutMau, kyNang + o.kyNang); }
    }
    record ThongTin(Loai loai, Pham pham, int cap, List<VatPham> ngoc, String id) {
        String ten() { return pham.mau + tenGoc() + " &7(" + pham.ten + ")" + (cap > 0 ? " &e+" + cap : ""); }
        /** Phiên đổi tên theo phẩm: Bách Hồn, Thiên Hồn, Vạn Hồn. */
        String tenGoc() { return loai != Loai.VAN_HON_PHIEN ? loai.ten : pham.ordinal() >= Pham.CUC.ordinal() ? "Vạn Hồn Phiên" : pham == Pham.HA ? "Bách Hồn Phiên" : "Thiên Hồn Phiên"; }
        ChiSo chiSo() {
            ChiSo c = loai.cs.nhan(pham.heSo * (1 + 0.08 * cap));
            for (VatPham v : ngoc) c = c.cong(cuaNgoc(v));
            return c;
        }
    }
    private static final Set<Material> LOC = EnumSet.noneOf(Material.class);
    static { for (Loai l : Loai.values()) LOC.add(l.mat); }

    private final TuTienPlugin pl; private final Random r = new Random();
    PhaBao(TuTienPlugin pl) {
        this.pl = pl; chu = pl;
        K_LOAI = new NamespacedKey(pl, "tt_pb_loai"); K_PHAM = new NamespacedKey(pl, "tt_pb_pham"); K_CAP = new NamespacedKey(pl, "tt_pb_cap");
        K_NGOC = new NamespacedKey(pl, "tt_pb_ngoc"); K_ID = new NamespacedKey(pl, "tt_pb_id");
    }

    static ChiSo cuaNgoc(VatPham v) {
        return switch (v) {
            case NGOC_HOA -> new ChiSo(0, 3, 0, 0, 0, 0, 0);
            case NGOC_THO -> new ChiSo(0, 0, 2.5, 0, 0, 0, 0);
            case NGOC_MOC -> new ChiSo(10, 0, 0, 0, 0, 0, 0);
            case NGOC_THUY -> new ChiSo(0, 0, 0, 40, 0, 0, 3);
            case NGOC_KIM -> new ChiSo(0, 0, 0, 0, 3, 1, 0);
            default -> ChiSo.KHONG;
        };
    }

    // ---------- vật phẩm ----------
    static ItemStack tao(Loai l, Pham p) {
        ItemStack i = new ItemStack(l.mat);
        // Mã riêng từng món: không xếp chồng, menu nhận ra món bị đổi
        ghi(i, new ThongTin(l, p, 0, List.of(), UUID.randomUUID().toString()));
        return i;
    }
    /** Nhóm luyện chế v1.20.0. */
    static boolean moi(Loai l) { return l.ordinal() > Loai.TRUNG_HAP.ordinal(); }
    static final int SO_THUONG = 6; // 6 loại đầu luyện được ở /phabao và rơi ngẫu nhiên
    static Loai thuong(Random r) { return Loai.values()[r.nextInt(SO_THUONG)]; }
    ItemStack ngauNhien(Pham toiDa) { return tao(thuong(r), Pham.quay(r, toiDa)); }
    /** Viết lại mô tả theo mẫu mới cho đồ phát hành từ bản trước. */
    static void lamMoi(ItemStack i) { ThongTin t = doc(i); if (t != null) ghi(i, t); }
    /** Nâng Vạn Hồn Phiên đang cầm lên một phẩm, giữ nguyên cấp tế luyện và ngọc. */
    boolean nangPham(Player p, NguoiChoi n, ThongTin t) {
        ItemStack i = dungMon(p, t); if (i == null || t.pham.ordinal() >= Pham.CUC.ordinal()) return false;
        thay(p, n, i, new ThongTin(t.loai, Pham.values()[t.pham.ordinal() + 1], t.cap, t.ngoc, t.id)); return true;
    }

    /** Đọc mã dạng PHI_KIEM_HA cho lệnh give. */
    static ItemStack tim(String s) {
        for (Loai l : Loai.values()) if (s.startsWith(l.name() + "_"))
            try { return tao(l, Pham.valueOf(s.substring(l.name().length() + 1))); } catch (IllegalArgumentException ignored) { return null; }
        return null;
    }

    static ThongTin doc(ItemStack i) {
        if (i == null || !LOC.contains(i.getType()) || !i.hasItemMeta()) return null;
        PersistentDataContainer d = i.getItemMeta().getPersistentDataContainer();
        String s = d.get(K_LOAI, PersistentDataType.STRING); if (s == null) return null;
        try {
            List<VatPham> ng = new ArrayList<>();
            for (String x : d.getOrDefault(K_NGOC, PersistentDataType.STRING, "").split(",")) { VatPham v = VatPham.tim(x); if (v != null && v.laNgoc()) ng.add(v); }
            return new ThongTin(Loai.valueOf(s), Pham.valueOf(d.getOrDefault(K_PHAM, PersistentDataType.STRING, "HA")),
                    d.getOrDefault(K_CAP, PersistentDataType.INTEGER, 0), ng, d.getOrDefault(K_ID, PersistentDataType.STRING, ""));
        } catch (IllegalArgumentException e) { return null; }
    }

    private static void ghi(ItemStack i, ThongTin t) {
        ItemMeta m = i.getItemMeta(); if (m == null) return;
        m.setDisplayName(T.c(t.ten()));
        List<String> l = new ArrayList<>();
        String[] mt = moTaRieng(t.loai); String gach = "&8────────────────────";
        l.add("&8✦ Phân loại: " + (t.loai == Loai.VAN_HON_PHIEN ? "Ma Đạo Pháp Bảo" : "Pháp Bảo Bản Mệnh"));
        l.add("&7Phẩm chất: " + t.pham.mau + t.pham.ten + " &8| &7Ngũ hành: " + mt[0]);
        if (t.cap > 0) l.add("&7Tế luyện: &e+" + t.cap + "/" + CAP_MAX);
        l.add("&7&o\"" + mt[1] + "\"");
        l.add(gach);
        dongChiSo(t.chiSo(), l);
        if (t.loai == Loai.DINH_LO) l.add("&6✦ Cầm khi luyện đan: &f+" + 3 * (t.pham.ordinal() + 1) + "% tỉ lệ");
        l.add(gach);
        if (t.loai == Loai.VAN_HON_PHIEN) {
            l.add("&b✧ Phất Phiên Tụ Quỷ Hồn &8(CD: 1.2s | Tốn: 4% LL)"); l.add("&7Ba mảnh oán hồn bay 14-18 ô, trúng +2 Hồn Lực"); l.add("&e[Cầm tay]: &fChuột trái");
            l.add("&b✧ Huyền Âm Nhiếp Hồn &8(CD: 7s | Tốn: 16% LL, Trúc Cơ 9%)"); l.add("&7Hút hồn hình nón 12-16 ô, hồi máu bằng 20% sát thương, Suy Nhược và Chậm 2.5s"); l.add("&e[Cầm tay]: &fGiữ rồi thả chuột phải");
            l.add("&b✧ Vạn Hồn Hắc Triều &8(CD: 30s | Tốn: 60 Hồn Lực + 15% LL)"); l.add("&7Đại kỳ cắm đất, vùng đen " + (t.pham.ordinal() >= 3 ? 14 : t.pham.ordinal() >= 1 ? 11 : 8) + " ô, tối đa " + (t.pham.ordinal() >= 3 ? 10 : t.pham.ordinal() >= 1 ? 7 : 4) + " oán linh truy sát địch"); l.add("&7Oán linh sợ lôi pháp và phật quang (+50% sát thương)"); l.add("&e[Cầm tay]: &fShift + chuột phải");
            l.add("&3Hồn Lực tối đa: &b" + (int) VanHonPhien.toiDa(t.pham));
        } else {
            for (OTrangBi.Chieu c : OTrangBi.chieuCua(t.loai)) {
                l.add("&b✧ " + c.ten() + " &8(CD: " + c.cd() + "s" + (c.pct() > 0 ? " | Tốn: " + T.so(c.pct()) + "% LL" : c.pct() < 0 && t.loai.linhLuc > 0 ? " | Tốn: " + T.so(t.loai.linhLuc * 100.0 / 200) + "% LL ở Luyện Khí" : "") + ")"); l.add("&7" + c.moTa());
            }
            if (!moi(t.loai) && t.loai.linhLuc > 0 || moi(t.loai)) l.add("&8Cảnh giới vượt phẩm càng xa, linh lực tốn càng ít");
            if (t.loai == Loai.TRUNG_HAP) { l.add("&7Bị động khi cầm: tích Trùng Số nhanh hơn 20%, thêm 10% sát thương"); l.add("&7lên hộ thuẫn, Trúc Cơ gọi được đủ 4 phân thân"); }
            l.add("&e[Cầm tay]: &fChuột phải" + (OTrangBi.chieuCua(t.loai).size() > 1 ? ", Shift + chuột phải: chiêu 2" : "") + " &7(tay phụ: Shift + chuột phải)");
        }
        l.add("&d[Đeo]: &fÔ " + (OTrangBi.oCua(t.loai) + 1) + " ở /phabao &7để bay quanh thân, dùng chiêu bằng phím F");
        l.add(gach);
        StringBuilder o = new StringBuilder("&7Linh ngọc: ");
        for (int k = 0; k < t.pham.oKham; k++) o.append(k < t.ngoc.size() ? t.ngoc.get(k).ten.substring(0, 2) + "◆ " : "&8◇ ");
        l.add(o + "&8(/khamngoc)");
        l.add("&7Nguồn gốc: " + mt[2]);
        if (chu != null) l.add("&cYêu cầu: " + chu.luat.ds.get(Math.min(t.pham.canhGioi, chu.luat.ds.size()) - 1).ten());
        m.setLore(l.stream().map(T::c).toList());
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        Enchantment sang = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (sang != null) m.addEnchant(sang, 1, true);
        PersistentDataContainer d = m.getPersistentDataContainer();
        d.set(K_LOAI, PersistentDataType.STRING, t.loai.name()); d.set(K_PHAM, PersistentDataType.STRING, t.pham.name()); d.set(K_CAP, PersistentDataType.INTEGER, t.cap);
        d.set(K_NGOC, PersistentDataType.STRING, String.join(",", t.ngoc.stream().map(Enum::name).toList())); d.set(K_ID, PersistentDataType.STRING, t.id);
        i.setItemMeta(m);
    }
    private static final String LUYEN = "Luyện tại /phabao luyen (từ Trúc Cơ)";
    /** Ngũ hành, khí chất, nguồn gốc. */
    private static String[] moTaRieng(Loai l) {
        return switch (l) {
            case PHI_KIEM -> new String[]{"&eKim", "Kiếm rời vỏ, ba tấc hàn quang đã kề cổ địch.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case HO_TAM_KINH -> new String[]{"&6Thổ", "Gương cổ soi tâm, tà khí chạm vào liền tan.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case DINH_LO -> new String[]{"&cHỏa", "Một lò đan hỏa, luyện được đan cũng thiêu được người.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case LINH_CHAU -> new String[]{"&9Thủy", "Giọt lệ biển sâu, linh triều cuộn mãi không cạn.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case THAN_AN -> new String[]{"&6Thổ", "Ấn rơi như núi đổ, vạn quân cúi đầu.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case PHONG_PHIEN -> new String[]{"&aMộc", "Quạt khẽ phẩy, gió cuốn ngàn cây.", "Luyện tại /phabao, bí cảnh, quái mạnh (hiếm)"};
            case VAN_HON_PHIEN -> new String[]{"&5Âm", "Lụa đen phủ xuống, trăm quỷ đồng thanh gào khóc.", "Ma Đạo Ẩn Sĩ, bí cảnh U Minh Hồn Uyên"};
            case TRUNG_HAP -> new String[]{"&eKim", "Hạp nhỏ bằng nắm tay, bên trong vạn trùng gặm vàng.", "Linh Trùng Sư, bí cảnh Tiên Phủ Tàn Tích"};
            case VAN_KIEM_HAP -> new String[]{"&eKim", "Hạp chưa mở, vạn kiếm đã cùng ngân.", LUYEN};
            case CUU_TIEU_LOI_DINH -> new String[]{"&dLôi", "Đỉnh nặng ngàn cân, chứa trọn một trời sấm.", LUYEN};
            case DONG_HOANG_CHUNG -> new String[]{"&eKim", "Chuông ngân một tiếng, thời gian cũng chậm bước.", LUYEN};
            case THAI_CUC_BAN -> new String[]{"&fÂm Dương", "Trắng tận sinh đen, đen tận sinh trắng.", LUYEN};
            case TRU_TIEN_KIEM_ANH -> new String[]{"&cHỏa &7/ &eKim", "Không phải đồng, không phải sắt, chỉ có sát ý.", LUYEN};
            case TU_DIEN_PHI_LUAN -> new String[]{"&dLôi", "Song luân kẹp tới, tiếng sét còn ở sau.", LUYEN};
            case HUYEN_VU_PHIEN -> new String[]{"&9Thủy &7/ &6Thổ", "Mai rùa bắc hải, ba vạn năm chưa nứt.", LUYEN};
            case HUYEN_THIEN_HO_LO -> new String[]{"&9Thủy &7/ &cHỏa", "Trong bầu có trời đất riêng.", LUYEN};
            case CUU_PHAM_LIEN_DAI -> new String[]{"&aMộc &7/ &6Phật", "Sen nở chín tầng, bụi trần không bén.", LUYEN};
            case NGU_SAC_PHIEN -> new String[]{"&fNgũ Hành", "Năm sắc luân chuyển, tương sinh không dứt.", LUYEN};
        };
    }
    private static void dongChiSo(ChiSo c, List<String> l) {
        if (c.satThuong > 0) l.add("&c⚔ Sát thương: &f+" + T.so(c.satThuong));
        if (c.hp > 0) l.add("&c❤ Máu tối đa: &f+" + T.so(c.hp));
        if (c.phongNgu > 0) l.add("&9🛡 Phòng ngự: &f+" + T.so(c.phongNgu) + "%");
        if (c.linhLuc > 0) l.add("&b✧ Linh lực: &f+" + T.so(c.linhLuc));
        if (c.kyNang > 0) l.add("&d✹ Uy lực kỹ năng: &f+" + T.so(c.kyNang) + "%");
        if (c.chiMang > 0) l.add("&e✦ Chí mạng: &f+" + T.so(c.chiMang) + "%");
        if (c.hutMau > 0) l.add("&d❤ Hút máu: &f+" + T.so(c.hutMau) + "%");
    }

    /** Tổng chỉ số từ 4 ô trang bị rồi tới tay chính, tay phụ. Hai món cùng loại không cộng dồn; chưa đủ cảnh giới thì vô hiệu. */
    static ChiSo congDon(Player p) {
        NguoiChoi n = chu == null || p == null ? null : chu.kho.lay(p.getUniqueId()); if (n == null) return ChiSo.KHONG;
        ChiSo c = ChiSo.KHONG; EnumSet<Loai> da = EnumSet.noneOf(Loai.class);
        for (int o = 0; o < 4; o++) {
            OTrangBi.Mon m = OTrangBi.monO(n, o); if (m == null) continue;
            if (m.pk() != null) { if (n.canhGioi >= 1) c = c.cong(cuaPhapKhi(m.pk())); }
            else if (n.canhGioi >= m.pb().pham.canhGioi && da.add(m.pb().loai)) c = c.cong(m.pb().chiSo());
        }
        for (ItemStack i : new ItemStack[]{p.getInventory().getItemInMainHand(), p.getInventory().getItemInOffHand()}) { ThongTin t = doc(i); if (t != null && n.canhGioi >= t.pham.canhGioi && da.add(t.loai)) c = c.cong(t.chiSo()); }
        return c;
    }
    /** Pháp khí không có phẩm: đeo vào ô chỉ cho chỉ số nhỏ. */
    static ChiSo cuaPhapKhi(PhapKhi.Loai l) { return new ChiSo(0, l.gocSt * 0.2, l.giamThuongPct * 0.1, l.linhLuc, 0, 0, 0); }
    static double nhanKyNang(Player p) { return 1 + Math.min(60, congDon(p).kyNang) / 100; }

    /** % cộng vào tỉ lệ luyện đan khi cầm Đỉnh Lò. */
    static double congLuyenDan(Player p) {
        double x = 0;
        for (ItemStack i : new ItemStack[]{p.getInventory().getItemInMainHand(), p.getInventory().getItemInOffHand()}) {
            ThongTin t = doc(i); if (t != null && t.loai == Loai.DINH_LO) x = Math.max(x, 3 * (t.pham.ordinal() + 1));
        }
        NguoiChoi n = chu.kho.lay(p.getUniqueId()); if (n != null && n.oMon[3] != null && n.oMon[3].pb() != null && n.oMon[3].pb().loai == Loai.DINH_LO) x = Math.max(x, 3 * (n.oMon[3].pb().pham.ordinal() + 1));
        return x;
    }

    // ---------- thần thông ----------
    /** Dùng khi cầm trên tay: chuột phải là chiêu 1, Shift + chuột phải (tay chính) là chiêu 2 nếu có. */
    void dung(Player p, ItemStack it, boolean tayChinh) {
        ThongTin t = doc(it); NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (t == null || n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) return;
        if (t.loai == Loai.VAN_HON_PHIEN) { pl.vanHonPhien.bam(p, t); return; }
        OTrangBi.Mon m = new OTrangBi.Mon(t, null); pl.oTrangBi.dung(p, m, tayChinh && p.isSneaking() && m.chieu().size() > 1 ? 2 : 1, false);
    }

    // ---------- /phabao ----------
    void menuLuyen(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("phabao", "&8Pháp Bảo Các (/phabao luyen)") : "&8Pháp Bảo Các (/phabao luyen)", 5);
        ItemStack tay = p.getInventory().getItemInMainHand(); ThongTin t = doc(tay);
        m.dat(4, t == null ? Menu.o(Material.BARRIER, "&cTay chính chưa cầm pháp bảo", "&7Cầm pháp bảo rồi mở lại để khảm và tế luyện") : tay.clone());
        long phi = pl.getConfig().getLong("phap-bao.gia-luyen", 120); int o = 10; long goc = phi;
        for (Loai l : Loai.values()) {
            if (l.ordinal() >= SO_THUONG && !moi(l)) continue;
            phi = moi(l) ? goc * 3 : goc; if (o == 16) o = 19; else if (o == 26) o = 29; long gia = phi;
            List<String> d = new ArrayList<>(); d.add("&7" + l.moTa); d.add("&dĐeo ở ô " + (OTrangBi.oCua(l) + 1)); for (OTrangBi.Chieu c : OTrangBi.chieuCua(l)) d.add("&b✧ " + c.ten() + "&7: " + c.moTa()); d.add(""); d.add("&7Chỉ số Hạ Phẩm:"); dongChiSo(l.cs, d);
            d.add(""); d.add("&6Chi phí luyện chế:"); d.add("&7• &b" + T.so(phi) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")");
            d.add("&7• " + VatPham.HUYEN_NGOC.ten + " &fx" + canHuyen(l) + " &8(có: " + pl.demVatPham(p, VatPham.HUYEN_NGOC) + ")");
            if (l.vatLieu != VatPham.HUYEN_NGOC) d.add("&7• " + l.vatLieu.ten + " &fx" + l.slVatLieu + " &8(có: " + pl.demVatPham(p, l.vatLieu) + ")");
            d.add("&7Phẩm chất ngẫu nhiên: &b60% &d27% &510% &62.7% &c0.3%"); if (moi(l)) d.add("&cYêu cầu: Trúc Cơ"); d.add("&eBấm để luyện chế");
            m.dat(o++, Menu.o(l.mat, "&e&l" + l.ten, d.toArray(String[]::new)), c -> luyenChe(p, n, l, gia));
        }
        m.dat(16, Menu.o(Material.QUARTZ, "&a&lNgưng Tụ Linh Ngọc", "&7Nhận 1 linh ngọc ngẫu nhiên", "&7• &b" + giaNgoc() + " hạ phẩm LT", "&7• " + VatPham.HUYEN_NGOC.ten + " &fx2", "&eBấm để ngưng tụ"), c -> {
            if (pl.demVatPham(p, VatPham.HUYEN_NGOC) < 2) { T.gui(p, "&cThiếu Huyền Ngọc (cần 2)."); return; }
            if (!pl.truTien(p, n, giaNgoc(), "LINH_THACH")) return;
            pl.truVatPham(p, VatPham.HUYEN_NGOC, 2); VatPham v = ngocNgauNhien(); pl.cho(p, v.tao(1)); pl.kho.luu(n);
            HieuUng.nangCapThanh(p, 2); T.gui(p, "&aNgưng tụ được " + v.ten + "&a!"); menuLuyen(p);
        });
        m.dat(39, Menu.o(Material.AMETHYST_SHARD, "&d&lKhảm Linh Ngọc (/khamngoc)", "&7Khảm hoặc tháo ngọc trên pháp bảo đang cầm"), c -> kham(p));
        if (t != null) {
            if (t.cap >= CAP_MAX) m.dat(41, Menu.o(Material.NETHER_STAR, "&6&lTế Luyện viên mãn (+10)"));
            else m.dat(41, Menu.o(Material.BLAST_FURNACE, "&6&lTế Luyện +" + t.cap + " → +" + (t.cap + 1), "&7Mỗi cấp: +8% chỉ số gốc, +5% uy lực thần thông",
                    "&7Phí: &b" + T.so(phiTe(t)) + " hạ phẩm LT", "&7Tỉ lệ: &e" + T.so(tiLeTe(t)) + "%", "&7Thất bại chỉ mất linh thạch", "&eBấm để tế luyện"), c -> teLuyen(p, n, t));
        }
        m.dat(33, Menu.o(Material.BLACK_BANNER, "&5&lPháp bảo đặc biệt", "&5Vạn Hồn Phiên&7: luyện và nâng phẩm tại Ma Đạo Ẩn Sĩ,", "&7hoặc rơi ở bí cảnh U Minh Hồn Uyên", "&6Phệ Kim Trùng Hạp&7: Linh Trùng Sư, Tiên Phủ Tàn Tích"));
        m.dat(43, Menu.o(Material.ENDER_EYE, "&b← Pháp Bảo Tùy Thân", "&7Tế luyện và khảm chỉ làm với món cầm trên tay,", "&7món đang đeo thì tháo ra trước"), c -> pl.oTrangBi.menu(p));
        m.dat(40, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("phabao", m, p);
        p.openInventory(m.getInventory());
    }
    private int canHuyen(Loai l) { return 3 + (l.vatLieu == VatPham.HUYEN_NGOC ? l.slVatLieu : 0); }
    private long giaNgoc() { return pl.getConfig().getLong("phap-bao.gia-ngoc", 40); }
    VatPham ngocNgauNhien() { VatPham[] v = {VatPham.NGOC_HOA, VatPham.NGOC_THO, VatPham.NGOC_MOC, VatPham.NGOC_THUY, VatPham.NGOC_KIM}; return v[r.nextInt(v.length)]; }
    private long phiTe(ThongTin t) { return Math.round(pl.getConfig().getLong("phap-bao.gia-te-luyen", 30) * Math.pow(1.4, t.cap) * t.pham.heSo); }
    private static double tiLeTe(ThongTin t) { return Math.max(30, 95 - 7.0 * t.cap); }

    private void luyenChe(Player p, NguoiChoi n, Loai l, long phi) {
        if (n.canhGioi < 1) { T.gui(p, "&cCần đạt Luyện Khí mới luyện được pháp bảo."); return; }
        if (moi(l) && n.canhGioi < 2) { T.gui(p, "&cCần đạt Trúc Cơ mới luyện được " + l.ten + "."); return; }
        boolean rieng = l.vatLieu != VatPham.HUYEN_NGOC;
        if (pl.demVatPham(p, VatPham.HUYEN_NGOC) < canHuyen(l) || rieng && pl.demVatPham(p, l.vatLieu) < l.slVatLieu) { T.gui(p, "&cThiếu vật liệu! Săn quái mạnh hoặc đào khoáng để kiếm thêm."); return; }
        if (!pl.truTien(p, n, phi, "LINH_THACH")) return;
        pl.truVatPham(p, VatPham.HUYEN_NGOC, canHuyen(l)); if (rieng) pl.truVatPham(p, l.vatLieu, l.slVatLieu);
        Pham ph = Pham.quay(r, Pham.TIEN); pl.cho(p, tao(l, ph)); pl.kho.luu(n);
        HieuUng.nangCapThanh(p, 2 + ph.ordinal() * 2); T.gui(p, "&aLuyện thành " + ph.mau + l.ten + " (" + ph.ten + ")&a!");
        if (ph.ordinal() >= Pham.CUC.ordinal()) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6✦ Bảo quang ngút trời! &f" + p.getName() + " &6luyện ra " + ph.mau + l.ten + " " + ph.ten + "&6!"));
        menuLuyen(p);
    }

    /** Lấy lại món trên tay nếu vẫn đúng món lúc mở menu và chưa bị sửa. */
    private ItemStack dungMon(Player p, ThongTin t) {
        ItemStack i = p.getInventory().getItemInMainHand();
        if (i.getAmount() == 1 && t.equals(doc(i))) return i;
        T.gui(p, "&cPháp bảo trên tay đã thay đổi, mở lại menu."); p.closeInventory(); return null;
    }
    private void thay(Player p, NguoiChoi n, ItemStack i, ThongTin moi) { ghi(i, moi); p.getInventory().setItemInMainHand(i); pl.apDung(p, n); pl.kho.luu(n); }

    private void teLuyen(Player p, NguoiChoi n, ThongTin t) {
        ItemStack i = dungMon(p, t); if (i == null || !pl.truTien(p, n, phiTe(t), "LINH_THACH")) return;
        if (r.nextDouble() * 100 < tiLeTe(t)) {
            ThongTin moi = new ThongTin(t.loai, t.pham, t.cap + 1, t.ngoc, t.id); thay(p, n, i, moi);
            HieuUng.nangCapThanh(p, moi.cap); T.gui(p, "&aTế luyện thành công: " + moi.ten());
        } else { pl.kho.luu(n); HieuUng.nangCapHong(p); T.gui(p, "&cTế luyện thất bại, pháp bảo giữ nguyên +" + t.cap + "."); }
        menuLuyen(p);
    }

    // ---------- /khamngoc ----------
    void kham(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        ItemStack tay = p.getInventory().getItemInMainHand(); ThongTin t = doc(tay);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("khamngoc", "&8Khảm Linh Ngọc (/khamngoc)") : "&8Khảm Linh Ngọc (/khamngoc)", 5);
        if (t == null) m.dat(13, Menu.o(Material.BARRIER, "&cTay chính chưa cầm pháp bảo!", "&7Cầm pháp bảo rồi mở lại &f/khamngoc", "&7Chưa có? Luyện chế tại &f/phabao"));
        else {
            m.dat(4, tay.clone());
            long phi = pl.getConfig().getLong("phap-bao.phi-thao-ngoc", 20);
            for (int k = 0; k < Pham.TIEN.oKham; k++) {
                int vt = k;
                if (k >= t.pham.oKham) m.dat(11 + k, Menu.o(Material.BLACK_STAINED_GLASS_PANE, "&8Ô bị phong ấn", "&7Phẩm chất cao hơn có nhiều ô hơn"));
                else if (k >= t.ngoc.size()) m.dat(11 + k, Menu.o(Material.LIME_STAINED_GLASS_PANE, "&aÔ trống", "&7Chọn linh ngọc bên dưới để khảm"));
                else m.dat(11 + k, Menu.themDong(t.ngoc.get(k).tao(1), "", "&7Phí tháo: &b" + phi + " hạ phẩm LT", "&eBấm để tháo, nhận lại ngọc"), c -> {
                    ItemStack i = dungMon(p, t); if (i == null || !pl.truTien(p, n, phi, "LINH_THACH")) return;
                    List<VatPham> ng = new ArrayList<>(t.ngoc); VatPham v = ng.remove(vt);
                    thay(p, n, i, new ThongTin(t.loai, t.pham, t.cap, ng, t.id)); pl.cho(p, v.tao(1));
                    T.gui(p, "&aĐã tháo " + v.ten + "&a."); kham(p);
                });
            }
            int o = 29;
            for (VatPham v : VatPham.values()) {
                if (!v.laNgoc()) continue;
                int co = pl.demVatPham(p, v);
                m.dat(o++, Menu.themDong(v.tao(1), "", "&7Đang có: &f" + co, co > 0 ? "&eBấm để khảm" : "&8Rơi từ quái, quặng quý hoặc ngưng tụ ở /phabao"), c -> {
                    ItemStack i = dungMon(p, t); if (i == null) return;
                    if (t.ngoc.size() >= t.pham.oKham) { T.gui(p, "&cHết ô khảm, hãy tháo bớt ngọc."); return; }
                    if (!pl.truVatPham(p, v, 1)) { T.gui(p, "&cKhông có " + v.ten + "&c."); return; }
                    List<VatPham> ng = new ArrayList<>(t.ngoc); ng.add(v);
                    thay(p, n, i, new ThongTin(t.loai, t.pham, t.cap, ng, t.id));
                    HieuUng.nangCapThanh(p, 3); T.gui(p, "&aĐã khảm " + v.ten + "&a."); kham(p);
                });
            }
        }
        m.dat(40, Menu.o(Material.ARROW, "&b← Pháp Bảo Các"), c -> menuLuyen(p));
        pl.giaoDien.vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("khamngoc", m, p);
        p.openInventory(m.getInventory());
    }
}
