package vn.devducthangtech.tutien;

import org.bukkit.configuration.ConfigurationSection;
import java.util.List;

/** Toàn bộ công thức số liệu, không đụng tới server nên test được riêng. */
final class Luat {
    record ChiSo(double hp, double satThuong, double phongNgu, double linhLuc, double kyNang) {}

    final ConfigurationSection cf;
    final List<CanhGioi> ds;

    Luat(ConfigurationSection cf) {
        this.cf = cf;
        ds = CanhGioi.nap(cf.getMapList("canh-gioi"));
        LinhCan.nap(cf.getConfigurationSection("linh-can"));
    }

    CanhGioi cg(NguoiChoi n) { return n.canhGioi == 0 ? null : ds.get(Math.min(n.canhGioi, ds.size()) - 1); }
    double can(NguoiChoi n) { return n.canhGioi == 0 ? 0 : cg(n).can(n.tang); }
    int mocDaiThanh() { return Math.max(1, cf.getInt("pham-nhan.tong-cap-dai-thanh", 100)); }
    int xpNghe(int cap) { return Math.max(1, cf.getInt("pham-nhan.xp-ky-nghe-goc", 10) + cf.getInt("pham-nhan.xp-ky-nghe-moi-cap", 6) * cap); }

    ChiSo chiSo(NguoiChoi n) {
        double hp, st, pn, ll;
        if (n.canhGioi == 0) {
            double t = Math.min(1, n.tongNghe() / (double) mocDaiThanh());
            hp = noi("pham-nhan.mau-dau", 12, "pham-nhan.mau-dai-thanh", 20, t);
            st = noi("pham-nhan.sat-thuong-dau", 0.7, "pham-nhan.sat-thuong-dai-thanh", 1, t);
            return new ChiSo(Math.rint(hp), st, 0, 0, 0);
        }
        CanhGioi c = cg(n);
        hp = c.hp() + c.hpTang() * n.tang; st = c.st() + c.stTang() * n.tang; pn = c.pn() + c.pnTang() * n.tang; ll = c.ll() + c.llTang() * n.tang;
        double k = n.linhCan == null ? 0 : n.linhCan.congMoiHe;
        if (n.he.contains(NguHanh.MOC)) hp *= 1 + k;
        if (n.he.contains(NguHanh.KIM)) st *= 1 + k;
        if (n.he.contains(NguHanh.THUY)) ll *= 1 + k;
        if (n.he.contains(NguHanh.THO)) pn += 25 * k;
        hp *= 1 + 0.01 * n.tiemNang[0]; st *= 1 + 0.01 * n.tiemNang[1]; pn += 0.2 * n.tiemNang[2]; ll *= 1 + 0.02 * n.tiemNang[3];
        // Áp dụng hệ số Lưu Phái (Thể Tu bị giới hạn linh lực, Đạo Tu tăng mạnh linh lực, v.v.)
        LuuPhai lp = n.layLuuPhai();
        if (lp != null) {
            hp *= lp.hpMul;
            st *= lp.stMul;
            pn += lp.pnAdd;
            ll *= lp.mpMul;
        }
        // Cường độ sức mạnh giữ lại sau Chuyển Tu + nghiên cứu Công Pháp nhập môn
        double cdMul = 1.0 + Math.max(0.0, n.cuongDo) / 100.0;
        if (n.daHocCongPhap) cdMul += 0.08;
        hp *= cdMul;
        st *= cdMul;
        // Rụng Kim Đan: yếu xuống dưới mức Kim Đan tầng 1 (hồi phục khi lên lại tầng 2)
        if (n.canhGioi == 3 && n.rungKimDan) {
            hp *= 0.65;
            st *= 0.65;
            ll *= 0.60;
            pn = Math.max(0, pn - 15.0);
        }
        double kn = st * (n.he.contains(NguHanh.HOA) ? 1 + k : 1) * (lp == LuuPhai.DAO_TU ? 1.25 : 1.0);
        return new ChiSo(Math.min(2048, Math.rint(hp)), st, Math.min(85, pn), Math.rint(ll), kn);
    }
    private double noi(String a, double da, String b, double db, double t) { double x = cf.getDouble(a, da); return x + (cf.getDouble(b, db) - x) * t; }

    /** Trả về số cấp kỹ nghệ vừa lên. */
    int themNghe(NguoiChoi n, KyNghe k, int xp) {
        int i = k.ordinal(), len = 0;
        n.ngheXp[i] += xp;
        while (n.ngheXp[i] >= xpNghe(n.ngheCap[i])) { n.ngheXp[i] -= xpNghe(n.ngheCap[i]); n.ngheCap[i]++; len++; }
        return len;
    }

    /** Cộng tu vi, tự lên tầng, dừng ở bình cảnh tầng 9. Trả về số tầng vừa lên. */
    int themTuVi(NguoiChoi n, double x) {
        if (n.canhGioi == 0 || !(x > 0)) return 0;
        int len = 0;
        n.tuVi += x;
        while (n.tang < CanhGioi.TANG_MAX && n.tuVi >= can(n)) {
            n.tuVi -= can(n);
            n.tang++;
            len++;
            if (n.canhGioi == 3 && n.rungKimDan && n.tang >= 2) n.rungKimDan = false;
            thuong(n);
        }
        if (n.tang >= CanhGioi.TANG_MAX) n.tuVi = Math.min(n.tuVi, can(n));
        return len;
    }

    /** Chỉ phát điểm khi vượt đỉnh cũ, tránh rớt tầng rồi cày lại điểm. Không tự mở skill/bị động (phải mua Bí Tịch hoặc làm Nhiệm Vụ Chính Tuyến). */
    void thuong(NguoiChoi n) {
        int moc = (n.canhGioi - 1) * CanhGioi.TANG_MAX + n.tang;
        while (n.dinh < moc) { n.dinh++; n.diemKyNang += cf.getInt("diem-moi-tang.ky-nang", 1); n.diemTiemNang += cf.getInt("diem-moi-tang.tiem-nang", 2); }
    }
    static boolean moKhoa(NguoiChoi n, KyNang k) { return n.canhGioi > k.canhGioi || n.canhGioi == k.canhGioi && n.tang >= k.tang; }
    /** Từ Luyện Khí tầng 4 (trung kỳ) trở lên tiến vào Tích Cốc, bỏ thanh độ đói. */
    static boolean laTichCoc(NguoiChoi n) { return n != null && (n.canhGioi >= 2 || (n.canhGioi == 1 && n.tang >= 4)); }

    /**
     * Hệ số chênh lệch cảnh giới & tiểu cảnh giới (v1.14.0):
     * - Cách 1 đại cảnh giới là đứt: Trúc Cơ 9 đánh Kim Đan bị áp chế 92% sát thương (x0.08)!
     * - Cách 2+ đại cảnh giới gần như bất khả xâm phạm (x0.005).
     * - Cùng đại cảnh giới nhưng thua tiểu tầng: mỗi tầng giảm mạnh (~16% mỗi tầng).
     * - Cao đánh thấp: x2.5 mỗi đại cảnh giới chênh lệch.
     */
    static double heSoChenhLechCanhGioi(NguoiChoi cong, NguoiChoi thu) {
        if (cong == null || thu == null) return 1.0;
        int cgCong = UyAp.canhGioiThuc(cong);
        int cgThu = UyAp.canhGioiThuc(thu);
        int bacCong = UyAp.bacTuVi(cong);
        int bacThu = UyAp.bacTuVi(thu);
        int cgDiff = cgCong - cgThu;
        if (cgDiff <= -2) return 0.005;
        if (cgDiff == -1) return 0.08;
        if (cgDiff == 0) {
            int bacDiff = bacCong - bacThu;
            if (bacDiff < 0) return Math.max(0.22, Math.pow(0.84, -bacDiff));
            if (bacDiff > 0) return Math.min(2.6, Math.pow(1.13, bacDiff));
            return 1.0;
        }
        if (cgDiff == 1) return 2.5;
        return 8.0;
    }

    void lenCanhGioi(NguoiChoi n) { n.canhGioi++; n.tang = 1; n.tuVi = 0; n.rungKimDan = false; thuong(n); }

    boolean canDotPha(NguoiChoi n) { return n.canhGioi == 1 && n.tang >= CanhGioi.TANG_MAX && n.tuVi >= can(n); }
    double tiLeTrucCo(NguoiChoi n) { return n.linhCan == null ? 0 : Math.min(100, n.linhCan.trucCo + (n.trucCoDan ? cf.getDouble("dot-pha.truc-co-dan", 20) : 0)); }
    boolean canDoKiep(NguoiChoi n) { return n.canhGioi >= 2 && n.canhGioi < ds.size() && n.tang >= CanhGioi.TANG_MAX && cg(n).doKiep() > 0; }
    double tiLeDoKiep(NguoiChoi n) { return Math.min(100, cg(n).doKiep() + (n.trucCoDan ? cf.getDouble("do-kiep.truc-co-dan", 5) : 0)); }
    void dotPhaHong(NguoiChoi n) { if (!n.hoMachDan) n.tuVi *= 1 - Math.min(100, cf.getDouble("dot-pha.that-bai-mat-tu-vi", 30)) / 100; }
    void doKiepHong(NguoiChoi n) { n.tang = Math.max(1, n.tang - 1); n.tuVi = 0; }

    double satThuongSet(NguoiChoi n, int tia, double hpMax) {
        double pt = cf.getDouble("do-kiep.sat-thuong-dau", 30) + cf.getDouble("do-kiep.sat-thuong-tang", 5) * (tia - 1);
        pt *= 1 - Math.min(chiSo(n).phongNgu(), cf.getDouble("do-kiep.phong-ngu-giam-toi-da", 30)) / 100;
        if (n.tiLoiDan) pt *= 1 - cf.getDouble("do-kiep.ti-loi-dan-giam", 30) / 100;
        return hpMax * pt / 100;
    }

    String tag(NguoiChoi n) {
        if (n.canhGioi == 0) {
            return n.daiThanh
                    ? "&f[" + Lang.raw("realm_mortal_full", "Phàm Nhân đại thành") + "]"
                    : "&7[" + Lang.raw("realm_mortal", "Phàm Nhân") + "]";
        }
        CanhGioi c = cg(n);
        LuuPhai lp = n.layLuuPhai();
        String pBadge = lp == null ? "" : lp.tagNgan() + " ";
        String rdBadge = (n.canhGioi == 3 && n.rungKimDan) ? "&c[Rụng Đan] " : "";
        return pBadge + rdBadge + c.mau() + "&l[" + c.ten() + "·" + n.tang + "]";
    }

    String fullTag(NguoiChoi n) {
        DanhHieu dh = n.layDanhHieu();
        if (dh == DanhHieu.PHAM_NHAN && n.canhGioi == 0) return tag(n);
        return dh.tag + " " + tag(n);
    }

    ChiSo chiSoTong(org.bukkit.entity.Player p, NguoiChoi n) {
        ChiSo g = chiSo(n);
        TrangBi.ChiSoTrangBi tb = TrangBi.congDon(p);
        return new ChiSo(
                Math.min(2048, Math.rint(g.hp() + tb.hp())),
                g.satThuong(),
                Math.min(88, g.phongNgu() + tb.phongNgu()),
                Math.rint(g.linhLuc() + tb.linhLuc()),
                g.kyNang()
        );
    }
}
