package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import java.util.*;

/** 4 ô trang bị pháp bảo (v1.20.0): đeo và tháo, chiêu của từng món, menu /phabao và thư viện thử. */
final class OTrangBi {
    static final String[] TEN_O = {"Chủ Pháp Bảo", "Phi Kiếm / Vũ Khí Hộ Chủ", "Hộ Thân Pháp Khí", "Phụ Pháp Bảo / Linh Vật"};
    /** nhan: hệ số sát thương. pct: % linh lực ở cảnh giới gốc của món, âm = lấy theo bảng cũ của món. */
    record Chieu(String ten, String moTa, double nhan, double pct, int cd, boolean hoTro) {}
    private static Chieu c(String ten, String moTa, double nhan, double pct, int cd) { return new Chieu(ten, moTa, nhan, pct, cd, nhan <= 0); }
    private static Chieu c(String ten, String moTa, double nhan, double pct, int cd, boolean hoTro) { return new Chieu(ten, moTa, nhan, pct, cd, hoTro); }

    /** Một món đeo được: pháp bảo (có phẩm, cấp, ngọc) hoặc pháp khí (có độ bền, chủ). */
    record Mon(PhaBao.ThongTin pb, PhapKhi.Loai pk) {
        String ma() { return pb != null ? pb.loai().name() : pk.name(); }
        String ten() { return pb != null ? pb.ten() : "&e" + pk.ten; }
        int o() { return pb != null ? oCua(pb.loai()) : oCua(pk); }
        List<Chieu> chieu() { return pb != null ? chieuCua(pb.loai()) : chieuCua(pk); }
    }
    static Mon doc(ItemStack i) { PhaBao.ThongTin t = PhaBao.doc(i); if (t != null) return new Mon(t, null); PhapKhi.Loai l = PhapKhi.docLoai(i); return l == null ? null : new Mon(null, l); }

    static int oCua(PhaBao.Loai l) {
        return switch (l) {
            case VAN_HON_PHIEN, TRUNG_HAP, THAN_AN, VAN_KIEM_HAP, CUU_TIEU_LOI_DINH, DONG_HOANG_CHUNG, THAI_CUC_BAN -> 0;
            case PHI_KIEM, TRU_TIEN_KIEM_ANH, TU_DIEN_PHI_LUAN -> 1;
            case HO_TAM_KINH, HUYEN_VU_PHIEN -> 2;
            case LINH_CHAU, DINH_LO, PHONG_PHIEN, HUYEN_THIEN_HO_LO, CUU_PHAM_LIEN_DAI, NGU_SAC_PHIEN -> 3;
        };
    }
    static int oCua(PhapKhi.Loai l) {
        return switch (l) {
            case TRAN_NHAC_AN, HUYEN_THIET_AN, PHACH_HON_CHUNG, LOI_LENH -> 0;
            case HO_THAN_THUAN, HUYEN_QUANG_THUAN, BAT_QUAI_KINH -> 2;
            case PHU_TRAN_CO, TRAM_TIEN_PHIEN -> 3;
            default -> l.mau == null ? 1 : switch (l.mau.k1()) { case PHI, LOI, GIANG -> 1; case HO -> 2; case TRAN, MUA, MUA_LOI, OANH -> 0; case SONG, HUT, HOI -> 3; };
        };
    }
    static List<Chieu> chieuCua(PhaBao.Loai l) {
        return switch (l) {
            case VAN_HON_PHIEN -> List.of(c("Phất Phiên Tụ Quỷ Hồn", "Ba mảnh oán hồn bay 14-18 ô, trúng +2 Hồn Lực", 1, 4, 2), c("Huyền Âm Nhiếp Hồn", "Hút hồn hình nón 12-16 ô, hồi máu và Hồn Lực", 1, 9, 7), c("Vạn Hồn Hắc Triều", "Cắm đại kỳ, quỷ vực 80-200 ô, 6-14 oán linh săn địch (60 Hồn Lực)", 1, 15, 30));
            case VAN_KIEM_HAP -> List.of(c("Ngũ Kiếm Phi Quạt", "Hộp kiếm phóng 5 kiếm xòe quạt, xuyên địch 20 ô", 0.9, 8, 6), c("Kiếm Hạp Hộ Trận", "8 kiếm xoay quanh thân 6 giây, chém địch áp sát, giảm 25% sát thương nhận", 0.35, 12, 18), c("Kiếm Vũ Cửu Thiên", "Kiếm từ trời phủ kín 120-180 ô, rạch nát mặt đất", 1.1, 22, 32));
            case CUU_TIEU_LOI_DINH -> List.of(c("Lôi Đỉnh Oanh Kích", "Đỉnh bay lên đầu địch, giáng 3 đạo lôi trụ", 0.8, 9, 7), c("Lôi Cương Hộ Tráo", "Lôi cương nổ quanh thân 3 nhịp, tầm 8 ô", 0.6, 11, 14), c("Thiên Phạt Lôi Vực", "Trời tối sầm mưa giông, sét đánh liên hoàn 140-200 ô", 0.55, 24, 36));
            case DONG_HOANG_CHUNG -> List.of(c("Hoàng Chung Đại Lữ", "3 hồi chuông chấn 100-160 ô, làm chậm và ngắt chiêu", 0.55, 9, 9), c("Kim Chung Hộ Thể", "Chuông vàng úp quanh thân 6 giây, giảm 50% sát thương nhận, phản 20%", 0, 13, 24), c("Đông Hoàng Trấn Thế", "Đại chung khổng lồ úp xuống, đất nứt toác, địch bị trấn áp", 2.6, 24, 34));
            case THAI_CUC_BAN -> List.of(c("Âm Dương Song Ngư", "Hai luồng âm dương xoắn nhau xuyên 22 ô", 1.4, 9, 7), c("Lưỡng Nghi Hóa Sinh", "Hồi máu và linh lực, tẩy hiệu ứng xấu, đẩy lùi quái", 0, 0, 28), c("Thái Cực Đồ", "Đất hóa trận đen trắng 100-150 ô, hút địch vào tâm", 0.5, 24, 34));
            case PHI_KIEM -> List.of(c("Vạn Kiếm Quy Tông", "5 đại kiếm lần lượt lao xuyên địch, kiếm khí lan 40-80 ô", 0.7, -1, l.hoiChieu));
            case THAN_AN -> List.of(c("Trấn Sơn Ấn", "Đại ấn rơi như núi đổ, đất đá dựng lên quanh vùng", 1.5, -1, l.hoiChieu));
            case HO_TAM_KINH -> List.of(c("Kính Quang Hộ Thể", "Giảm sát thương nhận (20-60 giây), tẩy hiệu ứng xấu, phật quang trải đất", 0, -1, l.hoiChieu));
            case DINH_LO -> List.of(c("Đan Hỏa Phần Thiên", "Lò lớn treo trên đầu trút đan hỏa 3 đợt, đất quanh hóa dung nham", 0.9, -1, l.hoiChieu));
            case LINH_CHAU -> List.of(c("Linh Châu Hồi Nguyên", "Hồi linh lực và máu, thủy triều dâng quanh thân", 0, -1, l.hoiChieu));
            case PHONG_PHIEN -> List.of(c("Cuồng Phong Phiến", "Quạt gió hình nón 60-100 ô hất tung yêu thú, bản thân tăng tốc", 1.2, -1, l.hoiChieu));
            case TRUNG_HAP -> List.of(c("Khai Hạp Dưỡng Trùng", "Nhận ngay 20 Trùng Số, chữa lành phân thân", 0, -1, l.hoiChieu));
            case TRU_TIEN_KIEM_ANH -> List.of(c("Tru Tiên Song Trảm", "Hai kiếm ảnh khổng lồ chém chữ X bay xa 22 ô", 1.9, 10, 8), c("Tuyệt Tiên Truy Ảnh", "Song kiếm tự truy địch, chém 6 nhát, kiếm trận lan 120-180 ô", 0.55, 14, 16));
            case TU_DIEN_PHI_LUAN -> List.of(c("Tử Điện Giáp Kích", "Hai phi luân vòng hai bên kẹp nát mục tiêu", 1.0, 9, 8), c("Lôi Luân Cuồng Vũ", "Phi luân cuốn quanh thân 4 giây, giật điện lan 80-140 ô", 0.35, 13, 16));
            case HUYEN_VU_PHIEN -> List.of(c("Huyền Vũ Trấn Hải", "Mai rùa giảm 45% sát thương nhận (20-60 giây) rồi vỡ thành sóng nước lan 80-120 ô", 1.3, 12, 20));
            case HUYEN_THIEN_HO_LO -> List.of(c("Tam Muội Chân Hỏa", "Phun chân hỏa hình nón 100-160 ô, đất hóa dung nham", 0.4, 11, 10), c("Hồ Lô Thôn Vụ", "Hút linh vụ và kéo địch lại gần, hồi linh lực", 0.5, 0, 26));
            case CUU_PHAM_LIEN_DAI -> List.of(c("Cửu Phẩm Tịnh Thế", "Đài sen nở lớn: hồi máu, thanh tẩy, phật quang thiêu tà (oán linh +50%)", 1.1, 14, 22));
            case NGU_SAC_PHIEN -> List.of(c("Ngũ Hành Luân Chuyển", "Mỗi lần phất đổi một hành: Kim, Mộc, Thủy, Hỏa, Thổ", 1.4, 11, 7));
        };
    }
    static List<Chieu> chieuCua(PhapKhi.Loai l) {
        if (l.laThuan()) return List.of();
        if (l.mau != null) { Chieu a = c(l.mau.ten1(), l.mau.k1().moTa, 1, -1, l.mau.k1().hoi, l.mau.k1().hoTro()); return l.mau.ten2() == null ? List.of(a) : List.of(a, c(l.mau.ten2(), l.mau.k2().moTa, 1, -1, l.mau.k2().hoi, l.mau.k2().hoTro())); }
        Chieu m = c(l.kyNang.ten, l.moTa, 1, -1, 6);
        return switch (l) {
            case DOAT_MENH_TIEN -> List.of(m, c("Cửu Tiêu Khai Phiến", "Xòe quạt 9 phi tiêu xuyên địch 20 ô", 0.6, -1, 8));
            case THANH_PHONG_KIEM -> List.of(c("Thanh Phong Trảm", "Phi kiếm boomerang xuyên địch cả đi lẫn về", 1, -1, 5), c("Ngự Kiếm Hộ Chủ", "Bật hoặc thu phi kiếm tự chém địch áp sát", 0, -1, 2));
            case LUU_QUANG_KIEM -> List.of(c("Lưu Quang Độn", "Lướt theo kiếm quang", 1, -1, 5), c("Lưu Quang Hộ Thể", "Bật hoặc thu kiếm quang tự bắn địch áp sát", 0, -1, 2));
            case LOI_LENH -> List.of(c("Thiên Lôi Trảm", "Gọi thiên lôi bám mục tiêu, bấm lần nữa để thu", 1, -1, 2));
            default -> List.of(m);
        };
    }

    private final TuTienPlugin pl; private final Map<UUID, Integer> thuTu = new HashMap<>();
    OTrangBi(TuTienPlugin pl) { this.pl = pl; }

    // ==================== dữ liệu ô ====================
    static Mon monO(NguoiChoi n, int o) {
        if (o == 2 && n.thuanLoai != null && n.thuanBen > 0) try { return new Mon(null, PhapKhi.Loai.valueOf(n.thuanLoai)); } catch (IllegalArgumentException ignored) { }
        return n.oMon[o];
    }
    /** Vật phẩm thật trong ô (thuẫn lưu theo thuan.loai của bản cũ nên dựng lại từ đó). */
    static ItemStack vat(Player p, NguoiChoi n, int o) {
        Mon m = monO(n, o); if (m == null) return null;
        return m.pk != null && m.pk.laThuan() ? PhapKhi.tao(m.pk, n.thuanBen, p.getUniqueId().toString(), p.getName()) : n.oPhapBao[o];
    }
    static void ganO(NguoiChoi n, int o, ItemStack i) { n.oPhapBao[o] = i; n.oMon[o] = i == null ? null : doc(i); }

    /** Đeo món ở ô túi slot. Món cũ trong ô trang bị trả về đúng chỗ đó. */
    boolean deo(Player p, int slot) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); ItemStack i = p.getInventory().getItem(slot); Mon m = doc(i); if (n == null || m == null || i.getAmount() != 1) return false;
        if (m.pb != null && n.canhGioi < m.pb.pham().canhGioi) { T.gui(p, "&cCảnh giới chưa đủ để đeo " + m.ten() + "&c."); return false; }
        if (n.canhGioi < 1) { T.gui(p, "&cCần đạt Luyện Khí mới đeo được pháp bảo."); return false; }
        ItemStack moi = i.clone(); String ta = p.getUniqueId().toString();
        if (m.pk != null) {
            String chu = PhapKhi.docChuId(i); if (chu != null && !chu.isEmpty() && !chu.equals(ta)) { T.gui(p, "&cPháp khí này đã nhận chủ người khác!"); return false; }
            moi = PhapKhi.tao(m.pk, chu == null || chu.isEmpty() ? Math.max(1, PhapKhi.docBen(i)) : PhapKhi.docBen(i), ta, p.getName()); // đeo lần đầu là tự nhận chủ
            if (m.pk.laThuan() && PhapKhi.docBen(moi) <= 0) { T.gui(p, "&cThuẫn đã vỡ, sửa tại &f/phapkhi &ctrước đã."); return false; }
        }
        int o = m.o(); ItemStack cu = vat(p, n, o); n.thuanLoaiNeuO(o); ganO(n, o, null);
        if (m.pk != null && m.pk.laThuan()) { n.thuanLoai = m.pk.name(); n.thuanBen = PhapKhi.docBen(moi); n.thuanBenMax = m.pk.doBenMax; } else ganO(n, o, moi);
        p.getInventory().setItem(slot, cu); pl.apDung(p, n); pl.kho.luu(n);
        p.playSound(p.getLocation(), "item.armor.equip_netherite", 0.8f, 1.3f); HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.1, 18, 1.8);
        T.gui(p, "&aĐã đeo " + m.ten() + " &avào ô " + (o + 1) + " &7(" + TEN_O[o] + ")&a."); return true;
    }
    void thao(Player p, int o) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; ItemStack i = vat(p, n, o); if (i == null) return;
        if (o == 1) pl.phapKhi.thuPhiKiem(p.getUniqueId());
        n.thuanLoaiNeuO(o); ganO(n, o, null); pl.cho(p, i); pl.apDung(p, n); pl.kho.luu(n); T.gui(p, "&eĐã tháo món ở ô " + (o + 1) + " về túi.");
    }

    // ==================== thi triển ====================
    private double tonLl(Player p, NguoiChoi n, Mon m, Chieu c, int k) {
        double max = pl.luat.chiSoTong(p, n).linhLuc();
        if (m.pk != null) return pl.phapKhi.ton(p, n, m.pk);
        int g = Math.max(1, m.pb.pham().canhGioi); return c.pct < 0 ? Luat.tonDiem(m.pb.loai().linhLuc, g, n.canhGioi, max) : Luat.tonLl(c.pct, g, n.canhGioi, max);
    }
    private long con(Player p, NguoiChoi n, Mon m, int k) {
        if (n.boHoiChieu) return 0;
        if (m.pb != null && m.pb.loai() == PhaBao.Loai.VAN_HON_PHIEN) return pl.vanHonPhien.conCho(p.getUniqueId(), k);
        return Math.max(0, n.choPhaBao.getOrDefault(m.ma() + ":" + k, 0L) - System.currentTimeMillis());
    }
    /** Thi triển chiêu k của món ở ô o. */
    boolean dungO(Player p, int o, int k) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); Mon m = n == null ? null : monO(n, o);
        if (m == null) { bao(p, "&8Ô " + (o + 1) + " (" + TEN_O[o] + ") đang trống! Đeo tại &f/phabao"); return false; }
        if (m.chieu().size() < k) { bao(p, m.chieu().isEmpty() ? "&7" + (m.pk != null ? m.pk.ten : m.ten()) + " là món bị động, không có chiêu." : "&8" + m.ten() + " &8không có chiêu " + k + "."); return false; }
        return dung(p, m, k, false);
    }
    private void bao(Player p, String s) { pl.thanhNho(p, s); p.playSound(p.getLocation(), "ui.button.click", 0.4f, 0.7f); }

    /** thu = bắn thử của admin: bỏ qua hồi chiêu, cảnh giới, linh lực, Hồn Lực và độ bền. */
    boolean dung(Player p, Mon m, int k, boolean thu) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR || k < 1 || k > m.chieu().size()) return false; Chieu c = m.chieu().get(k - 1); long gio = System.currentTimeMillis();
        if (!thu && !(m.pk != null && m.pk.laPhiKiem() && k == 2 && pl.phapKhi.dangHoChu(p.getUniqueId())) && pl.batTat.chan(p, n, BatTat.khoa(m, k))) return false;
        if (m.pb != null && m.pb.loai() == PhaBao.Loai.VAN_HON_PHIEN) return pl.vanHonPhien.chieu(p, m.pb, k, thu);
        if (n.camLangDen > gio && !thu) { bao(p, "&5Bị sóng âm chấn hồn, chưa thể thôi động pháp bảo!"); return false; }
        if (!thu && (m.pb != null ? n.canhGioi < m.pb.pham().canhGioi : n.canhGioi < 1)) { bao(p, "&cCảnh giới chưa đủ để thôi động " + m.ten() + "&c!"); return false; }
        if (!c.hoTro && pl.khongGian.trongVungBaoVe(p.getLocation())) { bao(p, "&cChủ Thành cấm động thủ!"); return false; }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) { bao(p, "&cĐang nhập định, không thể thôi động pháp bảo."); return false; }
        long con = thu ? 0 : con(p, n, m, k);
        if (con > 0) { if (c.cd * 1000L - con > 400) pl.thanhNho(p, "&c" + c.ten + " còn " + T.so(con / 1000.0) + "s"); return false; } // một cú bấm có thể sinh 2 sự kiện
        boolean mienPhi = thu || p.getGameMode() == GameMode.CREATIVE && m.pk != null; double ton = mienPhi ? 0 : tonLl(p, n, m, c, k);
        if (n.linhLuc < ton) { bao(p, "&cThiếu linh lực cho " + c.ten + ": " + T.soLon(n.linhLuc) + "/" + T.soLon(ton)); return false; }
        ItemStack mon = null;
        if (m.pk != null && !thu) { mon = n.oPhapBao[m.o()]; if (PhapKhi.docLoai(mon) != m.pk) mon = null; if (mon != null && PhapKhi.docBen(mon) <= 0) { T.gui(p, "&cPháp khí đã hư hại nặng! Tháo ra rồi sửa tại &f/phapkhi &choặc &f/luyenkhi&c."); return false; } }
        double ky = pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p), uy = m.pb == null ? 1 : m.pb.pham().uy * (1 + 0.05 * m.pb.cap());
        double luc = (m.pb == null ? m.pk.gocSt * 1.1 : m.pb.loai().goc * uy) * ky * c.nhan;
        pl.thiTrien.ghiHe(p, he(m.ma()));
        boolean xong = m.pk != null ? pl.phapKhi.thiTrien(p, m.pk, k, luc) : pl.chieuPhapBao.dung(p, n, m.pb, k, luc, uy);
        if (!xong) return false;
        if (!thu) {
            n.linhLuc = Math.max(0, n.linhLuc - ton); if (!n.boHoiChieu) n.choPhaBao.put(m.ma() + ":" + k, gio + c.cd * 1000L);
            if (mon != null && !mienPhi) PhapKhi.haoBen(mon);
        }
        double max = pl.luat.chiSoTong(p, n).linhLuc(); pl.thanhNho(p, "&d✦ " + c.ten + (thu ? " &8(bắn thử)" : ton > 0 ? " &7| " + Luat.truLl(ton, max) : "")); return true;
    }
    static String he(String ma) {
        PhapKhi.Loai k = null; try { k = PhapKhi.Loai.valueOf(ma); } catch (IllegalArgumentException ignored) { }
        if (k != null && k.bo != null) return switch (k.bo) { case LOI -> "LOI"; case PHAT -> "PHAT"; case PHUONG, TAOHOA -> "HOA"; case MA, HUYET, HON, CUUDAO, TRUNG -> "TA"; case DAO, LUANHOI -> "CHINH"; default -> ""; };
        return switch (ma) { case "DINH_LO", "XICH_HOA_TIEN", "HUYEN_THIEN_HO_LO" -> "HOA"; case "LOI_LENH", "LOI_VAN_TRUY", "CUU_TIEU_LOI_DINH", "TU_DIEN_PHI_LUAN" -> "LOI"; case "PHACH_HON_CHUNG", "DONG_HOANG_CHUNG", "CUU_PHAM_LIEN_DAI", "BAT_QUAI_KINH", "HO_TAM_KINH" -> "PHAT"; default -> ""; };
    }

    // ==================== chế độ Skill ====================
    /** Phím 9: ưu tiên ô 3, đang hồi thì dùng ô 4. */
    private int oPhim9(Player p, NguoiChoi n) {
        Mon a = monO(n, 2), b = monO(n, 3); boolean ca = a != null && !a.chieu().isEmpty(), cb = b != null && !b.chieu().isEmpty();
        return ca && (con(p, n, a, 1) <= 0 || !cb) ? 2 : cb ? 3 : 2;
    }
    void phim(Player p, NguoiChoi n, int slot) { if (slot <= 6) dungO(p, 0, slot - 3); else if (slot == 7) dungO(p, 1, 1); else dungO(p, oPhim9(p, n), 1); }
    String thanh(Player p, NguoiChoi n) {
        StringBuilder s = new StringBuilder();
        for (int i = 5; i <= 9; i++) {
            int o = i <= 7 ? 0 : i == 8 ? 1 : oPhim9(p, n), k = i <= 7 ? i - 4 : 1; Mon m = monO(n, o);
            if (m == null || m.chieu().size() < k) { s.append("&8[").append(i).append("]- "); continue; }
            long c = con(p, n, m, k); String[] t = m.chieu().get(k - 1).ten().split(" ");
            s.append(c > 0 ? "&8[" : "&d[").append(i).append(c > 0 ? "]&7" : "]&f").append(t[0]).append(t.length > 1 ? " " + t[1] : "").append(c > 0 ? " &c" + (c + 999) / 1000 + "s " : " ");
        }
        return s.toString();
    }

    // ==================== /phabao ====================
    void lenh(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) { s.sendMessage(T.c("&cChỉ dùng được trong game.")); return; }
        if (a.length == 0) { menu(p); return; }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "skill" -> {
                int o = so(a, 1), k = a.length > 2 ? so(a, 2) : 1; if (o < 1 || o > 4 || k < 1 || k > 3) { T.gui(p, "&cDùng: &f/phabao skill <ô 1-4> <chiêu 1-3>"); return; }
                dungO(p, o - 1, k);
            }
            case "test" -> {
                if (!p.hasPermission("tutien.admin")) { T.gui(p, "&cChỉ admin mới được bắn thử."); return; }
                Mon m = a.length < 2 ? null : theoMa(a[1]); if (m == null) { T.gui(p, "&cDùng: &f/phabao test <loại> [chiêu 1-3]"); return; }
                int k = a.length > 2 ? so(a, 2) : 1; if (k < 1 || k > m.chieu().size()) { T.gui(p, "&7" + m.ten() + " &7có " + m.chieu().size() + " chiêu."); return; }
                thuChieu(p, m, k);
            }
            case "bay" -> batTatBay(p);
            case "deo" -> { if (!deo(p, p.getInventory().getHeldItemSlot())) T.gui(p, "&7Cầm pháp bảo hoặc pháp khí trên tay chính rồi gõ &f/phabao deo&7."); }
            case "thao" -> { int o = so(a, 1); if (o < 1 || o > 4) T.gui(p, "&cDùng: &f/phabao thao <ô 1-4>"); else thao(p, o - 1); }
            case "luyen" -> pl.phaBao.menuLuyen(p);
            case "thuvien" -> thuVien(p);
            default -> T.gui(p, "&7/phabao &8| &7deo &8| &7thao <ô> &8| &7skill <ô> <chiêu> &8| &7bay &8| &7luyen &8| &7thuvien" + (p.hasPermission("tutien.admin") ? " &8| &ctest <loại> [chiêu]" : ""));
        }
    }
    private static int so(String[] a, int i) { try { return Integer.parseInt(a[i]); } catch (RuntimeException e) { return -1; } }
    static List<String> cacMa() { List<String> l = new ArrayList<>(); for (PhaBao.Loai x : PhaBao.Loai.values()) l.add(x.name()); for (PhapKhi.Loai x : PhapKhi.Loai.values()) l.add(x.name()); return l; }
    static Mon theoMa(String s) {
        String m = s.toUpperCase(Locale.ROOT);
        try { return new Mon(new PhaBao.ThongTin(PhaBao.Loai.valueOf(m), PhaBao.Pham.THUONG, 0, List.of(), "thu"), null); } catch (IllegalArgumentException ignored) { }
        try { return new Mon(null, PhapKhi.Loai.valueOf(m)); } catch (IllegalArgumentException e) { return null; }
    }
    /** Hiện mô hình bay thử rồi tung chiêu, để thấy cả đoạn món lao ra và thu về. */
    private void thuChieu(Player p, Mon m, int k) { pl.phapBaoBay.xemThu(p, m.ma(), m.o(), 12); Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline()) dung(p, m, k, true); }, 12L); }
    private void batTatBay(Player p) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; n.tatBay = !n.tatBay; if (n.tatBay) pl.phapBaoBay.xoa(p.getUniqueId()); T.gui(p, n.tatBay ? "&eĐã ẩn pháp bảo bay quanh thân &7(chỉ số và chiêu vẫn như cũ)." : "&aĐã bật pháp bảo bay quanh thân."); }

    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Pháp Bảo Tùy Thân (/phabao)", 6);
        Material[] kinh = {Material.PURPLE_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE};
        String[] goi = {"Vạn Hồn Phiên, Vạn Kiếm Hạp, Đông Hoàng Chung, các loại Ấn...", "Phi Kiếm, Thanh Phong Kiếm, Tru Tiên Kiếm Ảnh, thương, rìu, trùy...", "Hộ Thân Thuẫn, Hộ Tâm Kính, Bát Quái Kính, Huyền Vũ Phiến...", "Linh Châu, Đỉnh Lò, Hồ Lô, Liên Đài, Phụ Trận Cổ, quạt..."};
        m.dat(4, Menu.o(Material.ENDER_EYE, "&d&l4 Ô Pháp Bảo", "&7Bấm vào pháp bảo hoặc pháp khí &ftrong túi đồ &7để đeo", "&7Đeo vào là tự bay quanh thân và cộng chỉ số", "&7Món cùng loại trên tay không cộng thêm lần nữa", "", "&eF &7bật Chế Độ Skill: phím &f5 6 7 &7= ô 1, &f8 &7= ô 2, &f9 &7= ô 3/4", "&eShift + 5-9 &7trong Chế Độ Skill: Thần Thông Z X C V B"));
        for (int o = 0; o < 4; o++) {
            int vt = o; ItemStack i = vat(p, n, o);
            if (i == null) m.dat(10 + o * 2, Menu.o(kinh[o], "&7Ô " + (o + 1) + " — &f" + TEN_O[o] + " &8(trống)", "&7" + goi[o], n.oHong[o] != null ? "&cDữ liệu cũ của ô này không đọc được, vẫn giữ trong hồ sơ" : "&eBấm món trong túi đồ để đeo"));
            else m.dat(10 + o * 2, Menu.themDong(i.clone(), "", "&dÔ " + (o + 1) + " — " + TEN_O[o], "&eBấm để tháo về túi"), c -> { thao(p, vt); menu(p); });
        }
        int[] nut = {28, 29, 30, 32, 33, 34}; int[][] ck = {{0, 1}, {0, 2}, {0, 3}, {1, 1}, {2, 1}, {3, 1}};
        for (int i = 0; i < 6; i++) nutChieu(m, p, n, nut[i], ck[i][0], ck[i][1]);
        m.dat(46, Menu.o(n.tatBay ? Material.GRAY_DYE : Material.LIME_DYE, "&b&lBay Quanh Thân: " + (n.tatBay ? "&cTẮT" : "&aBẬT"), "&7Ẩn mô hình để tăng FPS, chỉ số và chiêu không đổi", "&eBấm để đổi"), c -> { batTatBay(p); menu(p); });
        m.dat(48, Menu.o(Material.BLAST_FURNACE, "&6&lLuyện Chế & Tế Luyện", "&7Luyện pháp bảo, ngưng tụ linh ngọc, tế luyện món đang cầm"), c -> pl.phaBao.menuLuyen(p));
        m.dat(49, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        m.dat(50, Menu.o(Material.AMETHYST_SHARD, "&d&lKhảm Linh Ngọc", "&7Khảm hoặc tháo ngọc trên món đang cầm"), c -> pl.phaBao.kham(p));
        m.dat(52, Menu.o(Material.BOOKSHELF, "&e&lThử Chiêu / Thư Viện", "&7Xem mọi pháp bảo bay thử sau lưng"), c -> thuVien(p));
        m.bamTui = (slot, ct) -> { if (deo(p, slot)) menu(p); };
        pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
    private void nutChieu(Menu m, Player p, NguoiChoi n, int slot, int o, int k) {
        Mon x = monO(n, o); if (x == null || x.chieu().size() < k) { m.dat(slot, Menu.o(Material.BLACK_STAINED_GLASS_PANE, "&8Ô " + (o + 1) + " chiêu " + k + ": chưa có")); return; }
        Chieu c = x.chieu().get(k - 1); List<String> d = new ArrayList<>(List.of("&7" + c.moTa, "&7Hồi chiêu: &f" + c.cd + "s", "&7Tốn: " + (x.pb != null && x.pb.loai() == PhaBao.Loai.VAN_HON_PHIEN ? "&bxem mô tả trên phiên" : Luat.chuLl(tonLl(p, n, x, c, k), pl.luat.chiSoTong(p, n).linhLuc())), "&7Lệnh: &f/phabao skill " + (o + 1) + " " + k, "&eBấm để thi triển"));
        if (x.chieu().size() > 1 && o > 0) d.add(4, "&7Chuột phải: &f" + x.chieu().get(1).ten);
        m.dat(slot, Menu.o(k == 1 ? Material.BLAZE_POWDER : k == 2 ? Material.ENDER_PEARL : Material.NETHER_STAR, "&d&l" + c.ten + " &8(ô " + (o + 1) + ")", d.toArray(String[]::new)), ct -> { p.closeInventory(); dungO(p, o, ct.isRightClick() && o > 0 && x.chieu().size() > 1 ? 2 : k); });
    }
    void thuVien(Player p) { thuVien(p, 0); }
    private void thuVien(Player p, int trang) {
        int tong = cacMa().size(), cuoi = (tong - 1) / 45, tr = Math.max(0, Math.min(cuoi, trang));
        Menu m = new Menu("&8Thư Viện Pháp Bảo &7(" + (tr + 1) + "/" + (cuoi + 1) + ")", 6); boolean ad = p.hasPermission("tutien.admin"); int slot = 0, dem = 0;
        for (int o = 0; o < 4; o++) for (String ma : cacMa()) {
            Mon x = theoMa(ma); if (x.o() != o) continue; int vt = dem++; if (vt < tr * 45 || slot >= 45) continue; List<String> d = new ArrayList<>(); d.add("&7Ô " + (o + 1) + ": &f" + TEN_O[o]);
            for (int k = 0; k < x.chieu().size(); k++) d.add("&b✧ " + x.chieu().get(k).ten + "&7: " + x.chieu().get(k).moTa); if (x.chieu().isEmpty()) d.add("&7Bị động: đỡ thay " + x.pk.giamThuongPct + "% sát thương");
            d.add(""); d.add("&eChuột trái: &fxem bay thử 15 giây"); d.add(ad ? "&eChuột phải: &fbắn thử, bấm tiếp để đổi chiêu &8(không tốn gì)" : "&8Chuột phải: bắn thử (chỉ admin)");
            m.dat(slot++, Menu.o(x.pb != null ? x.pb.loai().mat : x.pk.mat, "&e&l" + (x.pb != null ? x.pb.loai().ten : x.pk.ten), d.toArray(String[]::new)), ct -> {
                if (!ct.isRightClick()) { p.closeInventory(); pl.phapBaoBay.xemThu(p, ma, x.o(), 15); T.gui(p, "&aĐang xem thử " + x.ten() + "&a. &7Nhấn F5 để nhìn phía sau."); return; }
                if (!ad) { T.gui(p, "&cChỉ admin mới được bắn thử chiêu miễn phí."); return; }
                if (x.chieu().isEmpty()) { T.gui(p, "&7Món này không có chiêu chủ động."); return; }
                p.closeInventory(); int k = thuTu.merge(new UUID(p.getUniqueId().getMostSignificantBits(), ma.hashCode()), 1, Integer::sum); thuChieu(p, x, (k - 1) % x.chieu().size() + 1);
            });
        }
        if (tr > 0) m.dat(45, Menu.o(Material.ARROW, "&e← Trang trước"), c -> thuVien(p, tr - 1)); if (tr < cuoi) m.dat(53, Menu.o(Material.ARROW, "&eTrang sau →"), c -> thuVien(p, tr + 1));
        m.dat(49, Menu.o(Material.BARRIER, "&b← Pháp Bảo Tùy Thân"), c -> menu(p)); p.openInventory(m.getInventory());
    }
}
