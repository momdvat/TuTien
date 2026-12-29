package vn.devducthangtech.tutien;

import org.bukkit.Material;

/** Nội tại bị động: tự lĩnh ngộ theo cảnh giới, vận chuyển tối đa 3 loại cùng lúc. */
enum NoiTai {
    TU_HOI_LINH("Tự Hồi Linh", "Kinh mạch tự hấp thu linh khí trời đất", Material.LAPIS_LAZULI, 1, 1),
    HO_THE_KHI_THUAN("Hộ Thể Khí Thuẫn", "Định kỳ ngưng tụ khí thuẫn đỡ bớt một đòn", Material.SHIELD, 1, 4),
    KIEM_Y_BOC_PHAT("Kiếm Ý Bộc Phát", "Chém bằng kiếm có tỉ lệ bộc phát kiếm ý", Material.IRON_SWORD, 1, 6),
    LINH_THAN_HAP_THU("Linh Thần Hấp Thu", "Hạ yêu thú hấp thu linh lực và máu", Material.ENDER_EYE, 2, 1),
    BAT_KHUAT("Bất Khuất", "Gặp đòn chí tử vẫn trụ lại và hồi máu", Material.TOTEM_OF_UNDYING, 2, 5);

    static final int MAX = 5, DEO_MAX = 3;
    final String ten, moTa; final Material icon; final int canhGioi, tang;
    NoiTai(String ten, String moTa, Material icon, int cg, int tang) { this.ten = ten; this.moTa = moTa; this.icon = icon; this.canhGioi = cg; this.tang = tang; }

    /** Cấp đang có hiệu lực, 0 nếu chưa lĩnh ngộ hoặc chưa vận chuyển. */
    static int cap(NguoiChoi n, NoiTai t) { return n.noiTaiDeo.contains(t) ? n.noiTai.getOrDefault(t, 0) : 0; }

    /** Lĩnh ngộ những nội tại đủ cảnh giới; còn chỗ thì vận chuyển luôn. */
    static void mo(NguoiChoi n) {
        for (NoiTai t : values()) {
            boolean du = n.canhGioi > t.canhGioi || n.canhGioi == t.canhGioi && n.tang >= t.tang;
            if (!du || n.noiTai.containsKey(t)) continue;
            n.noiTai.put(t, 1);
            if (n.noiTaiDeo.size() < DEO_MAX) n.noiTaiDeo.add(t);
        }
    }

    static long giaNang(int cap) { return 20L * cap * cap; }

    // ----- công thức, cấp 1 → 5 -----
    static double hoiLinh(int c) { return 0.004 * c; }                 // % linh lực tối đa mỗi giây
    static double thuanGiam(int c) { return 0.30 + 0.06 * c; }
    static long thuanCho(int c) { return (21 - c) * 1000L; }
    static double kiemTiLe(int c) { return 8 + 2 * c; }
    static double kiemNhan(int c) { return 1.40 + 0.08 * c; }
    static double hapLinh(int c) { return 0.03 + 0.01 * c; }
    static double hapMau(int c) { return 0.01 + 0.005 * c; }
    static double batKhuatHoi(int c) { return 0.15 + 0.03 * c; }
    static long batKhuatCho(int c) { return (315 - 15L * c) * 1000L; }

    String hieuQua(int c) {
        return switch (this) {
            case TU_HOI_LINH -> "+" + T.so(hoiLinh(c) * 100) + "% linh lực mỗi giây";
            case HO_THE_KHI_THUAN -> "Giảm " + T.so(thuanGiam(c) * 100) + "% một đòn, ngưng lại sau " + thuanCho(c) / 1000 + "s";
            case KIEM_Y_BOC_PHAT -> T.so(kiemTiLe(c)) + "% cơ hội gây x" + String.format(java.util.Locale.US, "%.2f", kiemNhan(c)) + " sát thương";
            case LINH_THAN_HAP_THU -> "Hồi " + T.so(hapLinh(c) * 100) + "% linh lực, " + T.so(hapMau(c) * 100) + "% máu mỗi mạng";
            case BAT_KHUAT -> "Trụ lại với " + T.so(batKhuatHoi(c) * 100) + "% máu, hồi chiêu " + batKhuatCho(c) / 1000 + "s";
        };
    }
}
