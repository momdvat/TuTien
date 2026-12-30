package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

enum KyNang {
    LANG_BA("Lăng Ba Vi Bộ", "Thân pháp tuyệt kỹ lướt nhanh, phàm nhân có thể dùng (0 linh lực)", Material.SUGAR, 0, 0, 0, 6, 0),
    HOA_CAU("Hỏa Cầu Thuật", "Bắn hỏa cầu thiêu đốt 1 mục tiêu", Material.FIRE_CHARGE, 1, 1, 12, 4, 5),
    NGU_KHI("Tốc Hành Ngự Phong", "Bay nhanh dần theo cảnh giới | Luyện Khí: bay siêu ngắn, tốn cực lớn (≥35% linh lực tối đa)", Material.ELYTRA, 1, 1, 20, 12, 0),
    NGU_PHONG("Ngự Phong Thuật", "Lướt gió tốc hành về phía trước", Material.FEATHER, 1, 3, 15, 6, 0),
    HOI_XUAN("Hồi Xuân Thuật", "Hồi % máu tối đa", Material.GLISTERING_MELON_SLICE, 1, 5, 30, 15, 0),
    KIM_CANG("Kim Cang Hộ Thể", "Giảm sát thương nhận vào trong 8 giây", Material.SHIELD, 1, 7, 40, 25, 0),
    NGU_KIEM("Ngự Kiếm Thuật", "Phi kiếm xuyên mục tiêu rồi đạp kiếm phi hành (Trúc Cơ+, /ngukiem)", Material.DIAMOND_SWORD, 2, 1, 60, 8, 8),
    LOI_DINH("Dương Lôi", "Sét đánh cả vùng đang nhìn, tốn ít nhất 4 thành (40%) linh lực tối đa", Material.LIGHTNING_ROD, 1, 1, 30, 20, 14);
    static final int MAX = 10;
    final String ten, moTa; final Material icon; final int canhGioi, tang, linhLuc, hoiChieu; final double goc;
    KyNang(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc) {
        this.ten = ten; this.moTa = moTa; this.icon = icon; this.canhGioi = cg; this.tang = tang; this.linhLuc = ll; this.hoiChieu = cd; this.goc = goc;
    }
    /** Hệ số uy lực: cấp 1 = 1.0, cấp 10 = 2.35. */
    static double nhan(int cap) { return 1 + 0.15 * (cap - 1); }
    /** Linh lực tiêu hao theo cấp: giảm 3% mỗi cấp (tối đa giảm 30%). Kỹ năng 0 linh lực luôn trả 0. */
    int linhLuc(int cap) { return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.70, 1 - 0.03 * (cap - 1)))); }
    /**
     * Linh lực thực tế phải trả (kiểm tra, trừ và hiển thị đều dùng chung hàm này).
     * Dương Lôi luôn tốn ít nhất 40%, Tốc Hành Ngự Phong ở Luyện Khí ít nhất 35% linh lực tối đa.
     */
    double tieuHao(int cap, int canhGioiNguoi, double maxLinhLuc, ConfigurationSection cf) {
        double tiLe = 0;
        if (this == LOI_DINH) tiLe = Math.max(40, Math.min(100, cf.getDouble("ky-nang.duong-loi-phan-tram", 40)));
        else if (this == NGU_KHI && canhGioiNguoi == 1) tiLe = Math.max(35, Math.min(100, cf.getDouble("phi-hanh.luyen-khi.phan-tram-linh-luc", 45)));
        return Math.max(linhLuc(cap), Math.ceil(maxLinhLuc * tiLe / 100 - 1e-6));
    }
    /** Hồi chiêu theo cấp (giây): giảm 5% mỗi cấp (tối đa giảm 50%). */
    double hoiChieu(int cap) { return Math.max(1.0, hoiChieu * Math.max(0.50, 1 - 0.05 * (cap - 1))); }
    /** Giá nâng cấp gốc (trước khi nhân he-so-gia trong config). */
    static long giaNang(int cap) { return 5L * cap * cap; }
}
