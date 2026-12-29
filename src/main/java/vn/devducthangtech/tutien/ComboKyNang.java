package vn.devducthangtech.tutien;

import java.util.*;

/** Liên chiêu: thi triển đúng thứ tự trong cửa sổ thời gian thì chiêu cuối được cường hóa. Xếp chuỗi dài trước. */
enum ComboKyNang {
    THIEN_LOI_KIEM_TRAN("Thiên Lôi Kiếm Trận", 1.60, KyNang.HOA_CAU, KyNang.NGU_KIEM, KyNang.LOI_DINH),
    PHONG_HOA_LIEN_THIEN("Phong Hỏa Liên Thiên", 1.40, KyNang.NGU_PHONG, KyNang.HOA_CAU),
    TRUC_ANH_PHI_KIEM("Trục Ảnh Phi Kiếm", 1.35, KyNang.LANG_BA, KyNang.NGU_KIEM),
    LANG_BA_HOA_VU("Lăng Ba Hỏa Vũ", 1.25, KyNang.LANG_BA, KyNang.HOA_CAU),
    KIM_THAN_TRUONG_XUAN("Kim Thân Trường Xuân", 1.0, KyNang.KIM_CANG, KyNang.HOI_XUAN);

    final String ten; final double nhan; final List<KyNang> chuoi;
    ComboKyNang(String ten, double nhan, KyNang... c) { this.ten = ten; this.nhan = nhan; this.chuoi = List.of(c); }

    /** Combo hoàn thành nếu thi triển k ngay bây giờ, null nếu không có. */
    static ComboKyNang khop(List<KyNang> truoc, KyNang k) {
        List<KyNang> x = new ArrayList<>(truoc); x.add(k);
        for (ComboKyNang c : values()) {
            int d = x.size() - c.chuoi.size();
            if (d >= 0 && x.subList(d, x.size()).equals(c.chuoi)) return c;
        }
        return null;
    }

    /** Tên các chiêu nối được từ chuỗi hiện tại mà người chơi đã học. */
    static String goiY(NguoiChoi n) {
        LinkedHashSet<String> kq = new LinkedHashSet<>();
        for (KyNang k : n.kyNang.keySet()) if (khop(n.chuoiChieu, k) != null) kq.add(k.ten);
        return String.join(" / ", kq);
    }

    String moTa() {
        StringJoiner s = new StringJoiner(" → "); for (KyNang k : chuoi) s.add(k.ten);
        return s + (this == KIM_THAN_TRUONG_XUAN ? ": hồi thêm 15% máu, hoàn 10% linh lực" : ": chiêu cuối x" + String.format(Locale.US, "%.2f", nhan));
    }
}
