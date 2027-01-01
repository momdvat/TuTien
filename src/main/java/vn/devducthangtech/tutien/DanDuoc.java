package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import java.util.*;

/** Phẩm chất đan, đan độc và dược lực của các loại đan. Buff ghi vào NguoiChoi.buff (tên -> mốc hết) nên qua đăng xuất vẫn còn. */
final class DanDuoc {
    enum Pham {
        HA("Hạ Phẩm", "&7", 1, 1), TRUNG("Trung Phẩm", "&a", 1.2, 0.8), THUONG("Thượng Phẩm", "&b", 1.45, 0.6), CUC("Cực Phẩm", "&6", 1.8, 0.35), DAN_VAN("Đan Văn", "&d&l", 2.3, 0.1);
        final String ten, mau; final double luc, doc; Pham(String t, String m, double l, double d) { ten = t; mau = m; luc = l; doc = d; }
    }
    static NamespacedKey KEY;
    private final TuTienPlugin pl;
    DanDuoc(TuTienPlugin pl) { this.pl = pl; }

    static Pham pham(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return Pham.HA; String s = i.getItemMeta().getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        try { return s == null ? Pham.HA : Pham.valueOf(s); } catch (IllegalArgumentException e) { return Pham.HA; }
    }
    /** Hạ phẩm giống hệt đan thường nên xếp chồng được với đan mua, đan nhặt. */
    static ItemStack tao(VatPham v, Pham q, int sl) {
        ItemStack i = v.tao(sl); if (q == Pham.HA) return i; ItemMeta m = i.getItemMeta();
        m.setDisplayName(T.c(v.ten + " " + q.mau + "[" + q.ten + "]")); List<String> l = new ArrayList<>(m.getLore());
        l.add(T.c("&8Phẩm chất: " + q.mau + q.ten + " &8| &7dược lực &fx" + T.heSo(q.luc) + " &8| &7đan độc &fx" + T.heSo(q.doc))); if (q == Pham.DAN_VAN) l.add(T.c("&dVân đan hiện rõ, hương bay ba dặm"));
        m.setLore(l); m.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, q.name()); i.setItemMeta(m); return i;
    }
    /** Đan độc gốc của một viên. */
    static double doc(VatPham v) {
        return switch (v) {
            case GIAI_DOC_DAN, TICH_COC_DAN, TINH_TAM_DAN, THANH_TAM_DAN, THANH_THAN_DAN, TAY_LINH_DAN -> 0;
            case HOI_XUAN_DAN, HOI_LINH_DAN, TU_KHI_DAN -> 3; case TRUNG_HOI_XUAN_DAN, TU_LINH_DAN, BOI_NGUYEN_DAN -> 5; case DAI_HOI_XUAN_DAN, TAI_SINH_DAN, HUYET_TINH_DAN, NGUNG_DAN -> 8;
            case THONG_THIEN_DAN, CUONG_BAO_DAN, HOAN_HON_DAN, TA_DAN, PHA_CANH_DAN -> 14; case CAI_MENH_DAN, TAY_TUY_DAN -> 20; default -> 8;
        };
    }
    /** Hệ số dược lực thực nhận: phẩm chất nhân với độ bão hòa đan độc (trên 50 thì giảm dần tới còn nửa). */
    static double luc(NguoiChoi n, ItemStack i) { return pham(i).luc * (n.danDoc <= 50 ? 1 : 1 - (Math.min(100, n.danDoc) - 50) / 100); }
    boolean quaDoc(Player p, NguoiChoi n, VatPham v) {
        if (doc(v) <= 0 || n.danDoc + doc(v) * 0.5 < 100) return false;
        T.gui(p, "&5Đan độc đã ngập kinh mạch &7(" + T.so(n.danDoc) + "/100)&5, nuốt thêm là nổ tan xác. Dùng &aGiải Độc Đan &5hoặc chờ độc tan."); return true;
    }
    void ngam(Player p, NguoiChoi n, VatPham v, ItemStack i) {
        double d = doc(v) * pham(i).doc; if (d <= 0) return; double cu = n.danDoc; n.danDoc = Math.min(100, n.danDoc + d);
        if (cu < 50 && n.danDoc >= 50) T.gui(p, "&5Đan độc tích quá nửa &7(" + T.so(n.danDoc) + "/100)&5: từ giờ dược lực giảm dần. Độc tự tan 3 điểm mỗi phút.");
    }

    private void buff(Player p, NguoiChoi n, String k, String ten, double giay, int rgb, String hat, boolean thanh) {
        n.buff.put(k, System.currentTimeMillis() + Math.round(giay * 1000)); if (thanh) pl.hieuLuc.dat(p, "DAN_" + k, ten, HieuLuc.Loai.PHU_TRO, giay, rgb, hat, null);
        HieuUng.vongXoan(p.getLocation(), hat, 1.1, 24, 2.1); p.playSound(p.getLocation(), "entity.generic.drink", 0.8f, 0.8f); p.playSound(p.getLocation(), "block.beacon.activate", 0.5f, 1.6f);
        T.gui(p, ten + " &7ngấm vào kinh mạch, duy trì &f" + (giay >= 120 ? T.so(giay / 60) + " phút" : T.so(giay) + " giây") + "&7.");
    }
    private boolean hoiMau(Player p, double tl) {
        double m = pl.mauToiDa(p); if (p.getHealth() >= m) { T.gui(p, "Máu đang đầy."); return false; }
        p.setHealth(Math.min(m, p.getHealth() + m * Math.min(1, tl))); HieuUng.hat(p.getLocation().add(0, 1, 0), "HEART", 8, 0.5, 0.6, 0.5, 0); return true;
    }
    private boolean tuVi(Player p, NguoiChoi n, double phut) {
        if (n.tang >= CanhGioi.TANG_MAX && n.tuVi >= pl.luat.can(n)) { T.gui(p, "&eTu vi đã đầy."); return false; }
        double x = phut * pl.luat.tuLuyen(n) * n.linhCan.tocDo; pl.themTuVi(p, n, x); HieuUng.tuLuyen(p); T.gui(p, "Dược lực tan ra: &b+" + T.so(x) + " tu vi&7."); return true;
    }
    /** Dùng đan mới của v1.24.0. Trả về true nếu đã nuốt. */
    boolean dung(Player p, NguoiChoi n, VatPham v, ItemStack i) {
        double q = luc(n, i);
        if ((v == VatPham.NGUNG_DAN || v == VatPham.THONG_THIEN_DAN || v == VatPham.KET_KIM_DAN || v == VatPham.KHANG_KIEP_DAN) && n.canhGioi < 2) { T.gui(p, "&cDược lực quá mạnh, phải Trúc Cơ mới chịu nổi."); return false; }
        switch (v) {
            case TRUNG_HOI_XUAN_DAN -> { return hoiMau(p, 0.6 * q); }
            case DAI_HOI_XUAN_DAN -> { if (!hoiMau(p, 0.85 * q)) return false; for (PotionEffectType t : List.of(PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.WEAKNESS, PotionEffectType.SLOW)) p.removePotionEffect(t); }
            case TAI_SINH_DAN -> buff(p, n, "TAI_SINH", "&aTái Sinh", 20 * q, 0x60FF90, "HAPPY_VILLAGER", true);
            case HUYET_TINH_DAN -> { hoiMau(p, 0.5 * q); if (PhePhai.cua(n) != PhePhai.TA_DAO) pl.themNghiep(p, n, 6); buff(p, n, "HUYET_TINH", "&4Huyết Tinh", 60 * q, 0xD01028, "DAMAGE_INDICATOR", true); }
            case HOAN_HON_DAN -> buff(p, n, "HOAN_HON", "&6Hoàn Hồn", 600 * q, 0xFFE070, "END_ROD", false);
            case BOI_NGUYEN_DAN -> { return tuVi(p, n, 6 * q); }
            case NGUNG_DAN -> { return tuVi(p, n, 18 * q); }
            case THONG_THIEN_DAN -> { return tuVi(p, n, 40 * q); }
            case KET_KIM_DAN -> { if (n.canhGioi != 2) { T.gui(p, "&cChỉ có ích khi kết Kim Đan từ Trúc Cơ."); return false; } buff(p, n, "KET_KIM", "&6Kết Kim", 3600 * q, 0xFFC030, "WAX_ON", false); }
            case KHANG_KIEP_DAN -> buff(p, n, "KHANG_KIEP", "&9Kháng Kiếp", 3600 * q, 0x5080FF, "ELECTRIC_SPARK", false);
            case PHA_CANH_DAN -> {
                if (n.canhGioi < 1) return false; boolean dinh = n.tang >= CanhGioi.TANG_MAX;
                if (!dinh || n.tuVi < pl.luat.can(n)) pl.themTuVi(p, n, Math.min(pl.luat.can(n) * 0.15 * q, pl.luat.can(n))); if (dinh) buff(p, n, "PHA_CANH", "&ePhá Cảnh", 3600 * q, 0xFFE060, "END_ROD", false); else HieuUng.dotPha(p);
            }
            case CUONG_BAO_DAN -> buff(p, n, "CUONG_BAO", "&cCuồng Bạo", 90 * q, 0xFF3020, "FLAME", true);
            case KIM_THAN_DAN -> buff(p, n, "KIM_THAN", "&6Kim Thân", 90 * q, 0xFFD040, "WAX_ON", true);
            case THAN_HANH_DAN -> { int t = (int) (120 * q * 20); p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, t, 1, false, false, true)); p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, t, 1, false, false, true)); buff(p, n, "THAN_HANH", "&fThần Hành", 120 * q, 0xF0FFFF, "CLOUD", true); }
            case PHA_GIAP_DAN -> buff(p, n, "PHA_GIAP", "&8Phá Giáp", 90 * q, 0x909090, "CRIT", true);
            case KIEM_Y_DAN -> buff(p, n, "KIEM_Y", "&bKiếm Ý", 90 * q, 0x9FE8FF, "END_ROD", true);
            case HAP_HUYET_DAN -> buff(p, n, "HAP_HUYET", "&4Hấp Huyết", 90 * q, 0xB00020, "DAMAGE_INDICATOR", true);
            case TAY_TUY_DAN -> {
                int c = 0; for (int x : n.tiemNang) c += x; if (c == 0) { T.gui(p, "&eChưa cộng điểm tiềm năng nào."); return false; }
                Arrays.fill(n.tiemNang, 0); n.diemTiemNang += c; pl.apDung(p, n); HieuUng.dapDau(p); T.gui(p, "&fTẩy kinh phạt tủy: &ahoàn " + c + " điểm tiềm năng&f, phân lại ở /tuvi.");
            }
            case CAI_MENH_DAN -> {
                if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp!"); return false; } Random r = new Random(); LinhCan cu = n.linhCan, moi = LinhCan.quay(r); if (q >= 1.8) { LinhCan k = LinhCan.quay(r); if (k.ordinal() < moi.ordinal()) moi = k; }
                if (moi.ordinal() > cu.ordinal()) T.gui(p, "&dThiên mệnh hiện ra " + moi.mau + moi.ten + "&d, kém hơn nên ngươi giữ lại &f" + cu.mau + cu.ten + "&d.");
                else { n.linhCan = moi; n.he = moi.quayHe(r); pl.apDung(p, n); HieuUng.dotPha(p); StringJoiner h = new StringJoiner("&7, "); for (NguHanh x : n.he) h.add(x.mau + x.ten); T.gui(p, "&dNghịch thiên cải mệnh: " + moi.mau + moi.ten + " &7(" + h + "&7)"); }
            }
            case GIAI_DOC_DAN -> { n.danDoc = Math.max(0, n.danDoc - 60 * pham(i).luc); for (PotionEffectType t : List.of(PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.HUNGER, PotionEffectType.CONFUSION)) p.removePotionEffect(t); HieuUng.vongXoan(p.getLocation(), "HAPPY_VILLAGER", 1, 20, 2); T.gui(p, "&aĐộc tố tan đi, đan độc còn &f" + T.so(n.danDoc) + "/100&a."); }
            case TICH_COC_DAN -> { p.setFoodLevel(20); p.setSaturation(20f); buff(p, n, "TICH_COC", "&eTị Cốc", 3600 * q, 0xFFF0A0, "HAPPY_VILLAGER", false); }
            default -> { return false; }
        }
        return true;
    }

    void giay(Player p, NguoiChoi n) {
        if (n.danDoc > 0) n.danDoc = Math.max(0, n.danDoc - CanBang.so("dan-duoc.doc-tan-moi-giay", 0.05));
        if (n.buff.isEmpty() || p.isDead()) return;
        if (n.coBuff("TAI_SINH")) { double m = pl.mauToiDa(p); if (p.getHealth() < m) { p.setHealth(Math.min(m, p.getHealth() + m * 0.04)); HieuUng.hat(p.getLocation().add(0, 1, 0), "HEART", 1, 0.4, 0.4, 0.4, 0); } }
        long gio = System.currentTimeMillis(); n.buff.values().removeIf(x -> x < gio);
    }
    /** Đòn kết liễu: Hoàn Hồn Đan kéo về một lần. */
    boolean hoanHon(Player p, NguoiChoi n) {
        if (!n.coBuff("HOAN_HON")) return false; n.buff.remove("HOAN_HON"); double m = pl.mauToiDa(p); p.setHealth(Math.max(1, m * 0.4)); p.setNoDamageTicks(30); p.setFireTicks(0); HieuUng.dotPha(p); T.gui(p, "&6&l✦ HOÀN HỒN ĐAN! &7Hồn phách bị kéo ngược về thân xác."); return true;
    }
}
