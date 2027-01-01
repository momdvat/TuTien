package vn.devducthangtech.tutien;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static vn.devducthangtech.tutien.VatPham.*;

/** Vật liệu rơi chia theo hệ phái: hạ kẻ thuộc hệ nào thì rơi đồ của hệ đó. */
final class DoHe {
    enum Nhom {
        KIEM("Kiếm Tu", PhePhai.CHINH_DAO, KIEM_COT, KIEM_Y_TOAI_PHIEN, THANH_VAN_THIET, "kiếm tu, Khô Lâu, Vindicator"),
        THE("Thể Tu", PhePhai.CHINH_DAO, CUONG_COT, HUYET_KHI_TINH_PHACH, MAN_HOANG_BI, "thể tu, Thi Quỷ, Hoglin, Ravager"),
        DAO("Đạo Tu", PhePhai.CHINH_DAO, DAO_VAN_NGOC, PHU_VAN_LINH_THACH, THANH_TAM_THAO_PHACH, "đạo tu, Enderman, yêu thú hệ Thủy"),
        PHAT("Phật Tu", PhePhai.CHINH_DAO, XA_LOI_TOAI_PHIEN, BO_DE_TU, KIM_QUANG_TRO, "phật tu, Husk, Blaze"),
        LOI("Lôi Hệ", PhePhai.CHINH_DAO, LOI_TINH, LOI_VAN_DONG, LOI_KIEP_HOI, "lôi tu, Creeper, Phantom, yêu thú hệ Lôi"),
        MA("Ma Tu", PhePhai.TA_DAO, DA_MAT_MA_TU, MA_COT, MA_KHI_KET_TINH, "ma tu, Phù Thủy, Khô Lâu Wither, Pillager"),
        HUYET("Huyết Hải", PhePhai.TA_DAO, HUYET_TINH_THACH, NGUNG_HUYET_DAN_PHACH, HUYET_MA_NHA, "huyết tu, Piglin, Zoglin"),
        HON("Vạn Hồn", PhePhai.TA_DAO, OAN_HON_TOAI_PHIEN, BACH_COT_TINH, QUY_HOA_HACH, "hồn tu, Vex, Stray, thây ma ban đêm"),
        CUU_TRUNG("Cửu U / Phệ Trùng", PhePhai.TA_DAO, U_ANH_THIET, TRUNG_XAC_VANG, TU_KIM_DOC_TUYEN, "đao tu, trùng tu, nhện, Silverfish"),
        CHUNG("Yêu Thú và Khoáng Thạch", PhePhai.TRUNG_LAP, YEU_DAN_NHI_GIAI, LINH_BI_NHI_GIAI, HUYEN_TINH_THACH, "yêu thú từ Trúc Cơ");
        final String ten, noi; final PhePhai phe; final VatPham quy, vua, thuong;
        Nhom(String t, PhePhai p, VatPham a, VatPham b, VatPham c, String noi) { ten = t; phe = p; quy = a; vua = b; thuong = c; this.noi = noi; }
        VatPham[] ba() { return new VatPham[]{quy, vua, thuong}; }
    }
    private static final EnumSet<VatPham> TRUC_CO = EnumSet.of(XA_LOI_TOAI_PHIEN, BACH_COT_TINH, U_HON_TINH, YEU_DAN_NHI_GIAI, HUYEN_TINH_THACH, LINH_BI_NHI_GIAI, HAN_NGOC_TINH, TU_KIM_DOC_TUYEN);
    private static final EnumSet<VatPham> CA_HAI = EnumSet.of(KIEM_COT, DA_MAT_MA_TU, CUONG_COT, DAO_VAN_NGOC, LOI_TINH, HUYET_TINH_THACH, OAN_HON_TOAI_PHIEN, U_ANH_THIET, MA_COT);
    private DoHe() {}

    static Nhom nhom(VatPham v) {
        if (v == U_HON_TINH) return Nhom.MA; if (v == HAN_NGOC_TINH) return Nhom.CHUNG;
        for (Nhom n : Nhom.values()) if (v == n.quy || v == n.vua || v == n.thuong) return n;
        return null;
    }
    static Nhom cua(BoCongPhap b) { return b == null ? Nhom.CHUNG : switch (b) { case KIEM -> Nhom.KIEM; case THE -> Nhom.THE; case PHAT, LUANHOI -> Nhom.PHAT; case LOI -> Nhom.LOI; case MA -> Nhom.MA; case HUYET, PHUONG -> b == BoCongPhap.HUYET ? Nhom.HUYET : Nhom.LOI; case HON -> Nhom.HON; case CUUDAO, TRUNG -> Nhom.CUU_TRUNG; default -> Nhom.DAO; }; }
    static String bac(VatPham v) { return TRUC_CO.contains(v) ? "Trúc Cơ" : CA_HAI.contains(v) ? "Luyện Khí / Trúc Cơ" : "Luyện Khí"; }
    static List<String> moTa(VatPham v) {
        Nhom n = nhom(v); if (n == null) return List.of();
        return List.of("&8Nhóm vật liệu: " + n.phe.mau + n.ten + (n.phe == PhePhai.TRUNG_LAP ? "" : " " + n.phe.nhan()), "&8Bậc: &f" + bac(v), "&8Rơi từ: &7" + (v == HAN_NGOC_TINH ? "Guardian, yêu thú hệ Thủy từ Trúc Cơ" : v == U_HON_TINH ? "ma tu Trúc Cơ, Warden" : v == HUYEN_TINH_THACH ? "yêu thú hệ Thổ, quặng sâu dưới Y 0" : n.noi));
    }
    static void gan(VatPham v, ItemMeta m) {
        Nhom n = nhom(v); if (n == null) return; var c = m.getPersistentDataContainer(); String ns = VatPham.KEY.getNamespace();
        c.set(new NamespacedKey(ns, "nhom-vat-lieu"), PersistentDataType.STRING, n.name()); c.set(new NamespacedKey(ns, "phe"), PersistentDataType.STRING, n.phe.name()); c.set(new NamespacedKey(ns, "bac"), PersistentDataType.STRING, TRUC_CO.contains(v) ? "TRUC_CO" : "LUYEN_KHI");
    }

    private static void roi(Location l, VatPham v, double tl) { if (ThreadLocalRandom.current().nextDouble(100) < tl * CanBang.so("chinh-ta.he-so-roi", 1)) l.getWorld().dropItemNaturally(l, v.tao(1)); }
    /** hs nhân vào cả ba món: món thường 12%, món vừa 6%, món quý 2.5%. */
    static void roiNhom(Location l, Nhom n, double hs, boolean trucCo) {
        roi(l, n.thuong, 12 * hs); roi(l, n.vua, (TRUC_CO.contains(n.vua) && !trucCo ? 1 : 6) * hs); roi(l, n.quy, (TRUC_CO.contains(n.quy) && !trucCo ? 0.5 : 2.5) * hs);
        if (n == Nhom.MA && trucCo) roi(l, U_HON_TINH, 3 * hs);
    }
    private static List<Nhom> theoLoai(LivingEntity e) {
        return switch (e.getType().name()) {
            case "SKELETON" -> List.of(Nhom.KIEM, Nhom.HON); case "VINDICATOR" -> List.of(Nhom.KIEM); case "ZOMBIE" -> List.of(Nhom.THE, Nhom.HON);
            case "HOGLIN", "RAVAGER", "IRON_GOLEM", "POLAR_BEAR" -> List.of(Nhom.THE); case "ENDERMAN" -> List.of(Nhom.DAO, Nhom.CUU_TRUNG); case "WITCH" -> List.of(Nhom.DAO, Nhom.MA);
            case "BLAZE", "HUSK" -> List.of(Nhom.PHAT); case "CREEPER", "BREEZE", "PHANTOM" -> List.of(Nhom.LOI); case "WITHER_SKELETON", "PILLAGER", "EVOKER", "WARDEN" -> List.of(Nhom.MA);
            case "PIGLIN", "PIGLIN_BRUTE", "ZOMBIFIED_PIGLIN", "ZOGLIN" -> List.of(Nhom.HUYET); case "STRAY", "VEX", "DROWNED", "BOGGED", "ZOMBIE_VILLAGER" -> List.of(Nhom.HON);
            case "SPIDER", "CAVE_SPIDER", "SILVERFISH", "ENDERMITE" -> List.of(Nhom.CUU_TRUNG); default -> List.of();
        };
    }
    static void roiQuai(TuTienPlugin pl, LivingEntity mob, Player p, double hs) {
        Location l = mob.getLocation(); List<Nhom> ds = theoLoai(mob); String t = mob.getType().name();
        if (!ds.isEmpty()) roiNhom(l, ds.get(ThreadLocalRandom.current().nextInt(ds.size())), hs * 0.6, false);
        if (t.endsWith("GUARDIAN")) roi(l, HAN_NGOC_TINH, t.startsWith("ELDER") ? 100 : 5); if (t.equals("WARDEN")) { roi(l, U_HON_TINH, 100); roi(l, HUYEN_TINH_THACH, 60); }
    }
    static void roiYeuThu(TuTienPlugin pl, LivingEntity mob, YeuThu.He he, int cg, boolean boss) {
        Location l = mob.getLocation(); List<Nhom> ds = theoLoai(mob); double hs = (cg >= 2 ? 1.6 : 1.1) * (boss ? 3 : 1); boolean tc = cg >= 2;
        Nhom n = he == YeuThu.He.LOI ? Nhom.LOI : he == YeuThu.He.THUY ? Nhom.DAO : he == YeuThu.He.DOC ? Nhom.CUU_TRUNG : ds.isEmpty() ? he == YeuThu.He.AM ? Nhom.HON : he == YeuThu.He.HOA ? Nhom.HUYET : Nhom.THE : ds.get(ThreadLocalRandom.current().nextInt(ds.size()));
        roiNhom(l, n, hs, tc);
        if (tc) { roi(l, YEU_DAN_NHI_GIAI, 14 * (boss ? 4 : 1)); roi(l, LINH_BI_NHI_GIAI, 18 * (boss ? 3 : 1)); if (he == YeuThu.He.THO || boss) roi(l, HUYEN_TINH_THACH, 14 * (boss ? 3 : 1)); if (he == YeuThu.He.THUY) roi(l, HAN_NGOC_TINH, 12); }
    }
}
