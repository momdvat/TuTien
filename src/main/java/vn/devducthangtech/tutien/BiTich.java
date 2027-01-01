package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hệ thống Bí Tịch (Sách học Chiêu Thức / Pháp Thuật / Thần Thông / Bị Động).
 * Mua tại Tàng Kinh Các hoặc nhận thưởng Nhiệm Vụ Chính Tuyến -> Chuột phải để lĩnh ngộ!
 */
final class BiTich {
    enum Loai { KYNANG, THANTHONG, NOITAI, KYTHU }

    static NamespacedKey KEY_LOAI;
    static NamespacedKey KEY_MA;

    private BiTich() {}

    static ItemStack taoKyNang(KyNang k) {
        return tao(Loai.KYNANG, k.name(), "&b&lBí Tịch: &f" + k.ten,
                "&7Phân loại: &bPháp Thuật / Chiêu Thức",
                "&7" + k.moTa,
                "&7Linh lực gốc: &b" + k.linhLuc + " &7| Hồi chiêu: &a" + T.so(k.hoiChieu(1)) + "s",
                "&7Cảnh giới yêu cầu: &e" + tenCanhGioi(k.canhGioi, k.tang),
                "",
                "&a» Chuột phải để lĩnh ngộ!",
                "&8Sau khi học: mở /kynang để gán vào ô 1-4.");
    }

    static ItemStack taoThanThong(ThanThong t) {
        return tao(Loai.THANTHONG, t.name(), "&d&lThần Thông: &f" + t.ten,
                "&7Phân loại: &dThần Thông (Trang bị Z/X/C/V/B)",
                "&7" + t.moTa,
                "&7Linh lực gốc: &b" + t.linhLuc + " &7| Hồi chiêu: &a0s",
                "&7Cảnh giới yêu cầu: &e" + tenCanhGioi(t.canhGioi, t.tang),
                "",
                "&a» Chuột phải để lĩnh ngộ!",
                "&8Sau khi học: mở /thanthong để gán vào Z/X/C/V/B.");
    }

    static ItemStack taoNoiTai(NoiTai nt) {
        return tao(Loai.NOITAI, nt.name(), "&6&lTâm Pháp Bị Động: &f" + nt.ten,
                "&7Phân loại: &6Kỹ Năng Bị Động",
                "&7" + nt.moTa,
                "&7Cấp 1: &f" + nt.hieuQua(1),
                "&7Cảnh giới yêu cầu: &e" + tenCanhGioi(nt.canhGioi, nt.tang),
                "",
                "&a» Chuột phải để lĩnh ngộ!",
                "&8Sau khi học: mở /noitai để bật/tắt.");
    }

    /** Kỳ thư: học xong thì chém giết / thi pháp theo đúng đường của sách sẽ dần ngộ ra chiêu. */
    static ItemStack taoKyThu(BoCongPhap b) {
        List<String> l = new ArrayList<>(List.of("&8Kỳ thư công pháp · tu kèm được với mọi lưu phái", PhePhai.cua(b).nhan() + " &7mở &f" + LuyenKhiMenu.congThuc(b).size() + " &7công thức pháp khí", "", "&7Cách ngộ: &f" + b.cachNgo, "&7Chiêu ẩn trong sách:"));
        for (KyNang k : b.chieu()) l.add(" " + b.mau + "◆ " + k.ten + " &8(" + k.mocNgo + " " + b.tenNgo.toLowerCase(Locale.ROOT) + ")");
        l.add(""); l.add("&eChuột phải để tu luyện &8(yêu cầu Luyện Khí)");
        return tao(Loai.KYTHU, b.name(), b.mau + "&l《" + b.ten + "》", l.toArray(String[]::new));
    }

    private static ItemStack tao(Loai loai, String ma, String ten, String... lore) {
        ItemStack it = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(T.c(ten));
        List<String> lines = new ArrayList<>();
        for (String s : lore) lines.add(T.c(s));
        meta.setLore(lines);
        meta.addEnchant(Enchantment.DURABILITY, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(KEY_LOAI, PersistentDataType.STRING, loai.name());
        pdc.set(KEY_MA, PersistentDataType.STRING, ma);
        it.setItemMeta(meta);
        return it;
    }

    static boolean laBiTich(ItemStack it) {
        if (it == null || it.getType() != Material.ENCHANTED_BOOK || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(KEY_LOAI, PersistentDataType.STRING);
    }

    static ItemStack taoTuMa(String raw) {
        if (raw == null) return null;
        String id = raw.toUpperCase(Locale.ROOT);
        if (id.startsWith("BITICH_")) id = id.substring("BITICH_".length());
        if (id.startsWith("CP_")) { BoCongPhap b = BoCongPhap.tim(id.substring(3)); return b == null || b.phai != null ? null : taoKyThu(b); }
        if (id.startsWith("TT_")) {
            ThanThong tt = ThanThong.tim(id.substring(3));
            return tt == null ? null : taoThanThong(tt);
        }
        if (id.startsWith("NT_")) {
            try { return taoNoiTai(NoiTai.valueOf(id.substring(3))); } catch (IllegalArgumentException ignored) {}
        }
        if (id.startsWith("KN_")) {
            try { return taoKyNang(KyNang.valueOf(id.substring(3))); } catch (IllegalArgumentException ignored) {}
        }
        try { return taoKyNang(KyNang.valueOf(id)); } catch (IllegalArgumentException ignored) {}
        ThanThong tt = ThanThong.tim(id);
        if (tt != null) return taoThanThong(tt);
        try { return taoNoiTai(NoiTai.valueOf(id)); } catch (IllegalArgumentException ignored) {}
        return null;
    }

    static boolean hoc(TuTienPlugin pl, Player p, ItemStack hand) {
        if (!laBiTich(hand)) return false;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return true;
        PersistentDataContainer pdc = hand.getItemMeta().getPersistentDataContainer();
        String loaiStr = pdc.get(KEY_LOAI, PersistentDataType.STRING);
        String ma = pdc.get(KEY_MA, PersistentDataType.STRING);
        if (loaiStr == null || ma == null) return false;

        Loai loai;
        try { loai = Loai.valueOf(loaiStr); } catch (IllegalArgumentException e) { return false; }

        switch (loai) {
            case KYTHU -> {
                BoCongPhap b = BoCongPhap.tim(ma);
                if (b == null || b.phai != null) return false;
                if (n.canhGioi < 1) { T.gui(p, "&cPhàm thể không dung nạp nổi kỳ thư, cần &eLuyện Khí&c!"); return true; }
                if (!n.kyThu.add(b)) { T.gui(p, "&eNgươi đã tu &f" + b.ten + " &erồi! Xem tiến độ ở &f/congphap&e."); return true; }
                T.gui(p, PhePhai.cua(b).nhan() + " &7Kỳ thư thuộc " + PhePhai.cua(b).mau + PhePhai.cua(b).ten + "&7."); pl.luyenKhiMenu.baoMoKhoa(p, b);
                pl.kho.luu(n);
                pl.phapThuat.ngoDao(p, b);
                p.sendTitle(T.c(b.mau + "&l" + b.ten), T.c("&7Kỳ thư nhận chủ"), 8, 60, 15);
                T.gui(p, b.mau + "✦ Đã nhập môn &l" + b.ten + "&7. Cách ngộ chiêu: &f" + b.cachNgo + "&7. Tiến độ: &f/congphap&7.");
                hand.setAmount(hand.getAmount() - 1);
                BoCongPhap.kiemTra(pl, p, n);
            }
            case KYNANG -> {
                KyNang k;
                try { k = KyNang.valueOf(ma); } catch (IllegalArgumentException e) { return false; }
                if (n.kyNang.containsKey(k)) {
                    T.gui(p, "&eNgươi đã lĩnh ngộ &b" + k.ten + " &erồi! Mở &f/kynang &eđể trang bị.");
                    return true;
                }
                if (k.bo != null && !k.bo.co(n)) { T.gui(p, "&cChiêu này thuộc &f" + k.bo.ten + "&c, chưa tu bộ đó thì không lĩnh ngộ được."); return true; }
                if (!duCanhGioi(n, k.canhGioi, k.tang)) {
                    T.gui(p, "&cCảnh giới chưa đủ để học &b" + k.ten + "&c! Yêu cầu: &e" + tenCanhGioi(k.canhGioi, k.tang));
                    return true;
                }
                n.kyNang.put(k, 1);
                // Tự gán vào ô trống đầu tiên nếu còn
                for (int i = 0; i < n.oKyNang.length; i++) {
                    if (n.oKyNang[i] == null) { n.oKyNang[i] = k; break; }
                }
                pl.kho.luu(n);
                HieuUng.dotPha(p);
                p.sendTitle(T.c("&b&lLĨNH NGỘ PHÁP THUẬT"), T.c("&f" + k.ten), 8, 50, 12);
                T.gui(p, "&a✦ Đã lĩnh ngộ &b" + k.ten + "&a! Mở &f/kynang &ađể gán vào ô 1-4 (Nhấn &eF &ađể dùng).");
                hand.setAmount(hand.getAmount() - 1);
            }
            case THANTHONG -> {
                ThanThong tt = ThanThong.tim(ma);
                if (tt == null) return false;
                if (n.thanThong.containsKey(tt)) {
                    T.gui(p, "&eNgươi đã lĩnh ngộ thần thông &d" + tt.ten + " &erồi! Mở &f/thanthong &eđể trang bị.");
                    return true;
                }
                boolean soKhuy = (tt == ThanThong.VAN_KIEM_QUY_TONG || tt == ThanThong.PHAP_THIEN_TUONG_DIA) && duCanhGioi(n, 1, 7); // bản tàn khuyết cho Luyện Khí hậu kỳ
                if (!soKhuy && !duCanhGioi(n, tt.canhGioi, tt.tang)) {
                    T.gui(p, "&cCảnh giới chưa đủ để học &d" + tt.ten + "&c! Yêu cầu: &e" + tenCanhGioi(tt.canhGioi, tt.tang));
                    return true;
                }
                n.thanThong.put(tt, 1);
                for (int i = 0; i < n.oThanThong.length; i++) {
                    if (n.oThanThong[i] == null) { n.oThanThong[i] = tt; break; }
                }
                pl.kho.luu(n);
                HieuUng.dotPha(p);
                p.sendTitle(T.c("&d&lLĨNH NGỘ THẦN THÔNG"), T.c("&f" + tt.ten), 8, 50, 12);
                T.gui(p, "&a✦ Đã lĩnh ngộ thần thông &d" + tt.ten + "&a! Mở &f/thanthong &ađể gán vào nút &eZ/X/C/V/B&a.");
                hand.setAmount(hand.getAmount() - 1);
            }
            case NOITAI -> {
                NoiTai nt;
                try { nt = NoiTai.valueOf(ma); } catch (IllegalArgumentException e) { return false; }
                if (n.noiTai.containsKey(nt)) {
                    T.gui(p, "&eNgươi đã lĩnh ngộ bị động &6" + nt.ten + " &erồi! Mở &f/noitai &eđể bật/tắt.");
                    return true;
                }
                if (!duCanhGioi(n, nt.canhGioi, nt.tang)) {
                    T.gui(p, "&cCảnh giới chưa đủ để học &6" + nt.ten + "&c! Yêu cầu: &e" + tenCanhGioi(nt.canhGioi, nt.tang));
                    return true;
                }
                n.noiTai.put(nt, 1);
                if (n.noiTaiDeo.size() < NoiTai.DEO_MAX) n.noiTaiDeo.add(nt);
                pl.kho.luu(n);
                HieuUng.dotPha(p);
                p.sendTitle(T.c("&6&lLĨNH NGỘ BỊ ĐỘNG"), T.c("&f" + nt.ten), 8, 50, 12);
                T.gui(p, "&a✦ Đã lĩnh ngộ tâm pháp bị động &6" + nt.ten + "&a! Mở &f/noitai &ađể bật/tắt.");
                hand.setAmount(hand.getAmount() - 1);
            }
        }
        return true;
    }

    static boolean duCanhGioi(NguoiChoi n, int cg, int tang) {
        return n.canhGioi > cg || (n.canhGioi == cg && n.tang >= tang);
    }

    static String tenCanhGioi(int cg, int tang) {
        return switch (cg) {
            case 0 -> "Phàm Nhân";
            case 1 -> "Luyện Khí Tầng " + tang;
            case 2 -> "Trúc Cơ Tầng " + tang;
            case 3 -> "Kim Đan Tầng " + tang;
            case 4 -> "Nguyên Anh Tầng " + tang;
            case 5 -> "Hóa Thần Tầng " + tang;
            default -> "Cảnh giới " + cg + " Tầng " + tang;
        };
    }

    static long giaKyNang(KyNang k) {
        return switch (k) {
            case LANG_BA -> 40;
            case HOA_CAU -> 60;
            case NGU_KHI -> 80;
            case NGU_PHONG -> 100;
            case HOI_XUAN -> 140;
            case KIM_CANG -> 180;
            case NGU_KIEM -> 260;
            case DON_QUANG -> 1500;
            case LOI_DINH -> 320;
            case HO_PHONG_HOAN_VU -> 120;
            case THUY_LONG_QUAN -> 180;
            case TU_BAO -> 0;
            case KIM_QUANG_KIEM -> 90;
            case CANH_KIM_TRAM -> 170;
            case MOC_DANG_TRIEU -> 90;
            case THANH_MOC_HOI_SINH -> 190;
            case BANG_TRUI_THUAT -> 110;
            case THUY_MAC_HO_THAN -> 170;
            case HOA_XA_VU -> 140;
            case LIET_HOA_PHAN_THIEN -> 240;
            case THO_MAU_GIAP -> 110;
            case DIA_THICH_DOT -> 200;
            default -> 0; // chiêu đặc quyền: tự ngộ, không bán
        };
    }

    static long giaThanThong(ThanThong t) {
        return switch (t) {
            case THIEN_PHAT_LOI -> 500;
            case VAN_KIEM_QUY_TONG -> 600;
            case PHAP_THIEN_TUONG_DIA -> 750;
            case TINH_THAN_HO_THE -> 800;
            case LOI_HAI -> 950;
            case PHA_KHONG_DON -> 1200;
            case KIEM_VUC_PHONG_THIEN -> 700;
            case TAM_HOA_TU_DINH -> 650;
            case BAN_CO_KAI_THIEN -> 900;
            case THUAT_SU_DU_THIEN -> 600;
            case HUYET_MA_PHUONG_HOANG -> 1050;
            case NGU_HANH_DIET_THE -> 1300;
            case LOI_KIEM -> 680;
        };
    }

    static long giaNoiTai(NoiTai nt) {
        return switch (nt) {
            case TU_HOI_LINH -> 120;
            case HO_THE_KHI_THUAN -> 200;
            case KIEM_Y_BOC_PHAT -> 260;
            case LINH_THAN_HAP_THU -> 380;
            case BAT_KHUAT -> 550;
        };
    }
}
