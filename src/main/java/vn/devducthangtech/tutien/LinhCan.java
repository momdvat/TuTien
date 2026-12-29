package vn.devducthangtech.tutien;

import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

/** Phẩm linh căn: càng ít hệ càng thuần, càng mạnh. */
enum LinhCan {
    CUC_PHAM("Cực Phẩm Đơn Hệ", "&6&l", 1, 0.40), THUONG_PHAM("Thượng Phẩm Song Hệ", "&d", 2, 0.15),
    TRUNG_PHAM("Trung Phẩm Tam Hệ", "&b", 3, 0.08), HA_PHAM("Hạ Phẩm Tứ Hệ", "&a", 4, 0.05),
    PHE_PHAM("Phế Phẩm Ngũ Hệ", "&7", 5, 0.03);

    final String ten, mau; final int soHe; final double congMoiHe;
    double tiLe = 1, trucCo = 5, tocDo = 1;

    LinhCan(String ten, String mau, int soHe, double cong) { this.ten = ten; this.mau = mau; this.soHe = soHe; this.congMoiHe = cong; }

    static void nap(ConfigurationSection s) {
        if (s == null) return;
        for (LinhCan l : values()) {
            l.tiLe = Math.max(0, s.getDouble(l.name() + ".ti-le", l.tiLe));
            l.trucCo = s.getDouble(l.name() + ".truc-co", l.trucCo);
            l.tocDo = s.getDouble(l.name() + ".toc-do", l.tocDo);
        }
    }

    static LinhCan quay(Random r) {
        double tong = 0;
        for (LinhCan l : values()) tong += l.tiLe;
        double x = r.nextDouble() * tong;
        for (LinhCan l : values()) { x -= l.tiLe; if (x < 0) return l; }
        return PHE_PHAM;
    }

    EnumSet<NguHanh> quayHe(Random r) {
        List<NguHanh> ds = new ArrayList<>(Arrays.asList(NguHanh.values()));
        Collections.shuffle(ds, r);
        return EnumSet.copyOf(ds.subList(0, soHe));
    }
}
