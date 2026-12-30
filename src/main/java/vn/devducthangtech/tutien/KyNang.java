package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

enum KyNang {
    LANG_BA("Lăng Ba Vi Bộ", "Thân pháp tuyệt kỹ lướt nhanh, phàm nhân có thể dùng (0 linh lực)", Material.SUGAR, 0, 0, 0, 6, 0),
    HOA_CAU("Hỏa Cầu Thuật", "Bắn hỏa cầu thiêu đốt 1 mục tiêu", Material.FIRE_CHARGE, 1, 1, 25, 4, 8),
    NGU_KHI("Tốc Hành Ngự Phong", "Bay nhanh dần theo cảnh giới | Luyện Khí: bay siêu ngắn, tốn cực lớn (≥35% linh lực tối đa)", Material.ELYTRA, 1, 1, 45, 12, 0),
    NGU_PHONG("Ngự Phong Thuật", "Lướt gió tốc hành về phía trước", Material.FEATHER, 1, 3, 28, 6, 0),
    HOI_XUAN("Hồi Xuân Thuật", "Hồi % máu tối đa", Material.GLISTERING_MELON_SLICE, 1, 5, 65, 15, 0),
    KIM_CANG("Kim Cang Hộ Thể", "Giảm sát thương nhận vào trong 8 giây", Material.SHIELD, 1, 7, 85, 25, 0),
    NGU_KIEM("Ngự Kiếm Thuật", "Phi kiếm xuyên mục tiêu rồi đạp kiếm phi hành (Trúc Cơ+, /ngukiem)", Material.DIAMOND_SWORD, 2, 1, 140, 0, 14),
    LOI_DINH("Dương Lôi", "Sét đánh cả vùng đang nhìn, sát thương cao, tốn ≥40% linh lực tối đa", Material.LIGHTNING_ROD, 1, 1, 95, 0, 22),
    HO_PHONG_HOAN_VU("Hô Phong Hoán Vũ", "Công tắc: gọi mưa (20s đầu -25 LL/s, sau 20s -55 LL/s). Ấn lần 2 để hủy.", Material.WATER_BUCKET, 1, 1, 40, 0, 0),
    THUY_LONG_QUAN("Thủy Long Quấn", "Chỉ Luyện Khí | Cần Hô Phong Hoán Vũ trước: gom thủy 100 khối đập cột nước từ trời!", Material.HEART_OF_THE_SEA, 1, 1, 220, 0, 38),
    TU_BAO("Tự Bạo", "Kỹ năng có sẵn không cần thức tỉnh: dẫn bạo toàn thân, bán kính & sát thương 300% tùy tu vi!", Material.TNT, 0, 0, 0, 0, 0);

    static final int MAX = 10;
    final String ten, moTa;
    final Material icon;
    final int canhGioi, tang, linhLuc, hoiChieu;
    final double goc;

    KyNang(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc) {
        this.ten = ten;
        this.moTa = moTa;
        this.icon = icon;
        this.canhGioi = cg;
        this.tang = tang;
        this.linhLuc = ll;
        this.hoiChieu = cd;
        this.goc = goc;
    }

    boolean laCongTac() { return this == NGU_PHONG || this == HO_PHONG_HOAN_VU; }
    static double nhan(int cap) { return 1 + 0.18 * (cap - 1); }

    /** Linh lực cơ bản theo cấp: giảm nhẹ 2.5% mỗi cấp (tối đa giảm 22.5%). */
    int linhLuc(int cap) {
        return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.775, 1 - 0.025 * (cap - 1))));
    }

    /** Hệ số tiêu hao theo cảnh giới và chênh lệch tu vi (pháp thuật nhỏ tốn ít ở cảnh giới cao, pháp thuật lớn tốn mạnh). */
    double heSoGiamTuVi(int canhGioiNguoi, int tangNguoi) {
        int bacNguoi = Math.max(0, (canhGioiNguoi - 1) * 9 + tangNguoi);
        int bacSkill = Math.max(0, (canhGioi - 1) * 9 + tang);
        int vuot = Math.max(0, bacNguoi - bacSkill);
        return Math.max(0.18, 1.0 - vuot * 0.065);
    }

    double tieuHao(int cap, int canhGioiNguoi, double maxLinhLuc, ConfigurationSection cf) {
        return tieuHao(cap, canhGioiNguoi, 1, maxLinhLuc, cf);
    }

    /**
     * Tiêu hao cân bằng v1.14.0:
     * - Pháp thuật càng mạnh (goc lớn) tiêu hao % linh lực tối đa càng cao!
     * - Cảnh giới càng cao so với pháp thuật gốc thì càng nhẹ (vượt đại cảnh giới giảm mạnh).
     */
    double tieuHao(int cap, int canhGioiNguoi, int tangNguoi, double maxLinhLuc, ConfigurationSection cf) {
        if (linhLuc <= 0) return 0;
        double giam = heSoGiamTuVi(canhGioiNguoi, tangNguoi);
        double tiLe = 0;
        if (this == LOI_DINH) {
            tiLe = Math.max(40, Math.min(100, cf.getDouble("ky-nang.duong-loi-phan-tram", 40)));
            if (canhGioiNguoi >= 3) tiLe *= 0.45;
            else if (canhGioiNguoi == 2) tiLe *= 0.70;
        } else if (this == NGU_KHI && canhGioiNguoi == 1) {
            tiLe = Math.max(35, Math.min(100, cf.getDouble("phi-hanh.luyen-khi.phan-tram-linh-luc", 45)));
        } else if (this == THUY_LONG_QUAN) {
            tiLe = Math.max(45, Math.min(90, cf.getDouble("ky-nang.thuy-long-phan-tram", 65)));
        } else if (goc > 0) {
            // Pháp thuật gây sát thương: tốn % LL tỉ lệ theo mức sát thương và cảnh giới
            int cgDiff = Math.max(0, canhGioiNguoi - canhGioi);
            double pctBase = Math.min(28.0, 4.0 + goc * 0.65);
            tiLe = pctBase * Math.max(0.25, 1.0 - cgDiff * 0.35);
        }
        double base = linhLuc(cap) * giam * (1.0 + Math.max(0, canhGioiNguoi - 1) * 0.35);
        if (tiLe > 0 && maxLinhLuc > 0) {
            double mul = this == THUY_LONG_QUAN ? Math.max(0.50, 1.0 - Math.max(0, tangNguoi - 1) * 0.05) : 1.0;
            double pct = Math.ceil(maxLinhLuc * (tiLe * mul) / 100.0 - 1e-6);
            return Math.max(base, pct);
        }
        return Math.max(1, Math.round(base));
    }

    double hoiChieu(int cap) { return 0.0; }
    static long giaNang(int cap) { return 5L * cap * cap; }
}
