package vn.devducthangtech.tutien;

import org.bukkit.Material;
import java.util.*;

/** Danh hiệu hiển thị ở chat và tab, có thể chọn trong /danhhieu hoặc /menu. */
enum DanhHieu {
    PHAM_NHAN(Material.GRAY_DYE, "&7[Phàm Nhân]", "Phàm Nhân", "Mở mặc định cho mọi người chơi", false),
    TAN_THU(Material.WOODEN_SWORD, "&a[Tân Thủ]", "Tân Thủ", "Mở mặc định cho tân thủ", false),
    TU_DAO(Material.AMETHYST_SHARD, "&b[Tu Đạo Giả]", "Tu Đạo Giả", "Đạt cảnh giới Luyện Khí trở lên", true),
    KIEM_TU(Material.IRON_SWORD, "&e[Kiếm Tu]", "Kiếm Tu", "Sở hữu hoặc nâng cấp vũ khí Luyện Khí +3", true),
    SAT_YEU(Material.BONE, "&c[Sát Yêu Giả]", "Sát Yêu Giả", "Săn yêu thú đạt cấp Săn Yêu >= 5", true),
    THUONG_NHAN(Material.EMERALD, "&6[Thương Nhân]", "Thương Nhân", "Tích lũy >= 500 hạ phẩm linh thạch trong ví", true),
    TIEN_THANH(Material.LANTERN, "&d[Tiên Thành Khách]", "Tiên Thành Khách", "Ghé thăm Chủ Thành Triều Không Gian", true),
    DIET_THE(Material.LIGHTNING_ROD, "&5&l[&4&lDiệt Thế Đại Tiên&5&l]", "Diệt Thế Đại Tiên", "Trụ đủ 60 giây Diệt Thế Lôi Kiếp, kết Kim Đan biến dị", true),
    CHI_TON(Material.NETHER_STAR, "&6&l[Chí Tôn]", "Chí Tôn", "Danh hiệu đặc biệt (OP / Sự kiện)", true),
    DOC_TON(Material.DRAGON_HEAD, "&c&l[Độc Tôn]", "Độc Tôn", "Danh hiệu đặc biệt (OP / Sự kiện)", true);

    final Material icon;
    final String tag;
    final String ten;
    final String moTa;
    final boolean canMo;

    DanhHieu(Material icon, String tag, String ten, String moTa, boolean canMo) {
        this.icon = icon;
        this.tag = tag;
        this.ten = ten;
        this.moTa = moTa;
        this.canMo = canMo;
    }

    static DanhHieu tim(String s) {
        if (s == null || s.isBlank()) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; }
    }

    boolean daMo(NguoiChoi n, boolean isOp) {
        if (!canMo || isOp) return true;
        if (n.moDanhHieu.contains(name())) return true;
        return switch (this) {
            case TU_DAO -> n.canhGioi >= 1;
            case SAT_YEU -> n.ngheCap[KyNghe.SAN_YEU.ordinal()] >= 5;
            case THUONG_NHAN -> n.vi >= 500;
            default -> false;
        };
    }
}
