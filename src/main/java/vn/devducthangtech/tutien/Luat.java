package vn.devducthangtech.tutien;

import org.bukkit.configuration.ConfigurationSection;
import java.util.List;

/** Toàn bộ công thức số liệu, không đụng tới server nên test được riêng. */
final class Luat {
    /** hp là máu tu tiên thực (có thể tới hàng chục chữ số); thanh là độ dài thanh tim Minecraft 20..2048 chỉ để hiển thị tỉ lệ. */
    record ChiSo(double hp, double satThuong, double phongNgu, double linhLuc, double kyNang, double thanh) {}
    static final String[] BAC = {"luyen-khi", "truc-co", "kim-dan", "nguyen-anh", "hoa-than"};
    static String bac(int cg) { return BAC[Math.max(0, Math.min(BAC.length - 1, cg - 1))]; }
    private static double[] vuot = {1, 0.25, 0.06, 0.01, 0.001};
    private static double nenApChe = 1;
    private final double soKy, trungKy, hauKy, muDai, logTran;

    final ConfigurationSection cf;
    final List<CanhGioi> ds;

    Luat(ConfigurationSection cf) {
        this.cf = cf; CanBang.nap(cf);
        ds = CanhGioi.nap(cf.getMapList("canh-gioi"));
        LinhCan.nap(cf.getConfigurationSection("linh-can"));
        soKy = nhanTang("he-so-so-ky", 2); trungKy = nhanTang("he-so-trung-ky", 3); hauKy = nhanTang("he-so-hau-ky", 4);
        double mu = cf.getDouble("suc-manh.mu-dai-canh-gioi", 2); muDai = mu >= 1 && mu <= 4 ? mu : 2;
        double tran = cf.getDouble("suc-manh.tran-an-toan", 1e200); logTran = tran >= 1e6 && tran <= 1e250 ? Math.log10(tran) : 200;
        double ac = cf.getDouble("suc-manh.ap-che-them", 1); nenApChe = ac >= 1 && ac <= 10 ? ac : 1;
        List<Double> v = cf.getDoubleList("tieu-hao.he-so-vuot"); double[] x = {1, 0.25, 0.06, 0.01, 0.001};
        for (int i = 0; i < x.length && i < v.size(); i++) if (v.get(i) >= 0 && v.get(i) <= 1) x[i] = v.get(i);
        vuot = x;
    }
    private double nhanTang(String k, double md) { double x = cf.getDouble("suc-manh." + k, md); return x >= 1 && x <= 100 ? x : md; }

    // ---------- đường cong sức mạnh (v1.20.0) ----------
    /** Bội số sức mạnh so với Luyện Khí tầng 1: mỗi tầng nhân 2/3/4 theo sơ-trung-hậu kỳ, sang đại cảnh giới thì lũy thừa. Tính bằng log10 nên không tràn. */
    double boi(int cg, int tang) {
        if (cg <= 0) return 1;
        double l = 0; int t = Math.max(1, Math.min(CanhGioi.TANG_MAX, tang));
        for (int c = 1; c <= cg; c++) { if (c > 1) l *= muDai; for (int k = 2; k <= (c < cg ? CanhGioi.TANG_MAX : t); k++) l += Math.log10(k <= 3 ? soKy : k <= 6 ? trungKy : hauKy); }
        return Math.pow(10, Math.min(logTran, l));
    }
    double boi(NguoiChoi n) { return n.canhGioi == 3 && n.rungKimDan ? boi(2, CanhGioi.TANG_MAX) : boi(n.canhGioi, n.tang); }
    /** Máu, linh lực của một tu sĩ trơn (không đồ, không tiềm năng) cùng cảnh giới; yêu thú và boss lấy đây làm mốc. */
    double hpChuan(int cg, int tang) { return cf.getDouble("suc-manh.hp-goc", 28) * boi(cg, tang); }
    double llChuan(int cg, int tang) { return cf.getDouble("suc-manh.ll-goc", 125) * boi(cg, tang); }
    /** Phòng ngự tiệm cận: tới 60% cộng thẳng, phần trên co dần và không bao giờ chạm 100%. */
    static double tiemCan(double x) { return x <= 0 ? 0 : x <= 60 ? x : Math.min(99.9, 60 + 39.9 * (1 - Math.exp(-(x - 60) / 39.9))); }
    static double sach(double x) { return Double.isNaN(x) || x < 0 ? 0 : Math.min(x, 1e280); }

    // ---------- tiêu hao linh lực theo mức vượt đại cảnh giới ----------
    static double nhanMana(int vuotCg) { return vuotCg <= 0 ? 1 : vuot[Math.min(vuotCg, vuot.length - 1)]; }
    /** Linh lực phải trả cho mức chuẩn pct% ở đại cảnh giới gốc cgGoc. */
    static double tonLl(double pct, int cgGoc, int cg, double maxLl) { return pct <= 0 ? 0 : Math.max(1, Math.ceil(maxLl * pct / 100 * nhanMana(cg - cgGoc))); }
    private static final double[] LL_CU = {200, 1800, 15000, 110000, 500000};
    /** Đổi điểm linh lực cố định của bản cũ ra % rồi áp mức vượt cảnh giới. */
    static double tonDiem(double diem, int cgGoc, int cg, double maxLl) { int g = Math.max(1, Math.min(5, cgGoc)); return tonLl(diem * 100 / LL_CU[g - 1], g, cg, maxLl); }
    static String chuLl(double ton, double maxLl) { return ton <= 0 ? "&a0" : ton < maxLl * 0.005 ? "&aKhông đáng kể" : "&b" + T.soLon(ton); }
    static String truLl(double ton, double maxLl) { return ton < maxLl * 0.005 ? "&aKhông đáng kể" : "-" + T.soLon(ton) + " linh lực"; }

    CanhGioi cg(NguoiChoi n) { return n.canhGioi == 0 ? null : ds.get(Math.min(n.canhGioi, ds.size()) - 1); }
    /** Tu vi gốc mỗi phút. Riêng Luyện Khí bị ghìm lại bởi tu-luyen.he-so-luyen-khi. */
    double tuLuyen(NguoiChoi n) {
        double x = cg(n).tuLuyen() * (1 + n.csHoThan.tuLuyen);
        return n.canhGioi == 1 ? x * Math.max(0.01, cf.getDouble("tu-luyen.he-so-luyen-khi", 0.4)) : x;
    }
    double can(NguoiChoi n) { return n.canhGioi == 0 ? 0 : cg(n).can(n.tang); }
    int mocDaiThanh() { return Math.max(1, cf.getInt("pham-nhan.tong-cap-dai-thanh", 100)); }
    int xpNghe(int cap) { return Math.max(1, cf.getInt("pham-nhan.xp-ky-nghe-goc", 10) + cf.getInt("pham-nhan.xp-ky-nghe-moi-cap", 6) * cap); }

    ChiSo chiSo(NguoiChoi n) { return chiSo(n, false); }
    /** tho = phòng ngự chưa qua đường tiệm cận, để cộng tiếp trang bị. */
    private ChiSo chiSo(NguoiChoi n, boolean tho) {
        double hp, st, pn, ll;
        if (n.canhGioi == 0) {
            double t = Math.min(1, n.tongNghe() / (double) mocDaiThanh());
            hp = noi("pham-nhan.mau-dau", 12, "pham-nhan.mau-dai-thanh", 20, t);
            st = noi("pham-nhan.sat-thuong-dau", 0.7, "pham-nhan.sat-thuong-dai-thanh", 1, t);
            return new ChiSo(Math.rint(hp), st, 0, 0, 0, Math.rint(hp));
        }
        CanhGioi c = cg(n);
        double thanh = c.hp() + c.hpTang() * n.tang, boi = boi(n);
        hp = cf.getDouble("suc-manh.hp-goc", 28); st = cf.getDouble("suc-manh.st-goc", 1.35); ll = cf.getDouble("suc-manh.ll-goc", 125); pn = c.pn() + c.pnTang() * n.tang;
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
        // Rụng Kim Đan: sức mạnh rơi về Trúc Cơ tầng 9 (xem boi()), hồi phục khi lên lại tầng 2
        if (n.canhGioi == 3 && n.rungKimDan) { thanh *= 0.65; pn = Math.max(0, pn - 15.0); }
        thanh *= hp / cf.getDouble("suc-manh.hp-goc", 28); hp *= boi; st *= boi; ll *= boi;
        double kn = st * (n.he.contains(NguHanh.HOA) ? 1 + k : 1) * (lp == LuuPhai.DAO_TU ? 1.25 : 1.0);
        return new ChiSo(Math.max(1, Math.rint(sach(hp))), sach(st), tho ? pn : tiemCan(pn), Math.rint(sach(ll)), sach(kn), Math.max(1, Math.min(2048, Math.rint(thanh))));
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
     * Áp chế cảnh giới (v1.20.0). Đường cong sức mạnh đã tách các cảnh giới ra hàng chục lần trở lên nên phần này chỉ cộng nhẹ chien-dau.ap-che-moi-canh-gioi;
     * admin muốn gắt hơn thì đặt suc-manh.ap-che-them > 1 (nhân/chia cho mỗi đại cảnh giới chênh lệch).
     */
    static double heSoChenhLechCanhGioi(NguoiChoi cong, NguoiChoi thu) {
        if (cong == null || thu == null) return 1.0;
        int c = UyAp.canhGioiThuc(cong) - UyAp.canhGioiThuc(thu); double x = Math.pow(nenApChe, c) * CanBang.apChe(c); return x > 1 ? 1 + (x - 1) * (1 - thu.csHoThan.apChe) : x; // ngọc bội đỡ bớt phần bị áp chế
    }

    void lenCanhGioi(NguoiChoi n) { n.canhGioi++; n.tang = 1; n.tuVi = 0; n.rungKimDan = false; thuong(n); }

    boolean canDotPha(NguoiChoi n) { return n.canhGioi == 1 && n.tang >= CanhGioi.TANG_MAX && n.tuVi >= can(n); }
    double tiLeTrucCo(NguoiChoi n) { return n.linhCan == null ? 0 : Math.min(100, n.linhCan.trucCo + (n.trucCoDan ? cf.getDouble("dot-pha.truc-co-dan", 20) : 0) + (n.coBuff("PHA_CANH") ? 8 : 0)); }
    boolean canDoKiep(NguoiChoi n) { return n.canhGioi >= 2 && n.canhGioi < ds.size() && n.tang >= CanhGioi.TANG_MAX && cg(n).doKiep() > 0; }
    double tiLeDoKiep(NguoiChoi n) { return Math.min(100, cg(n).doKiep() + (n.trucCoDan ? cf.getDouble("do-kiep.truc-co-dan", 5) : 0) + (n.coBuff("PHA_CANH") ? 8 : 0) + (n.canhGioi == 2 && n.coBuff("KET_KIM") ? 10 : 0)); }
    void dotPhaHong(NguoiChoi n) { if (!n.hoMachDan) n.tuVi *= 1 - Math.min(100, cf.getDouble("dot-pha.that-bai-mat-tu-vi", 30)) / 100; }
    void doKiepHong(NguoiChoi n) { n.tang = Math.max(1, n.tang - 1); n.tuVi = 0; }

    double satThuongSet(NguoiChoi n, int tia, double hpMax) {
        double pt = cf.getDouble("do-kiep.sat-thuong-dau", 30) + cf.getDouble("do-kiep.sat-thuong-tang", 5) * (tia - 1);
        pt *= 1 - Math.min(chiSo(n).phongNgu(), cf.getDouble("do-kiep.phong-ngu-giam-toi-da", 30)) / 100;
        if (n.tiLoiDan) pt *= 1 - cf.getDouble("do-kiep.ti-loi-dan-giam", 30) / 100;
        if (n.coBuff("KHANG_KIEP")) pt *= 0.75;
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
        ChiSo g = chiSo(n, true);
        TrangBi.ChiSoTrangBi tb = TrangBi.congDon(p);
        HoThan.ChiSo h = n.csHoThan; double boi = boi(n); // đồ mạnh theo người dùng, không thì +40 máu ở Hóa Thần chỉ là hạt cát
        return new ChiSo(Math.max(1, Math.rint(sach((g.hp() + (tb.hp() + h.hp) * boi) * (1 + h.hpPt)))), g.satThuong(), tiemCan(g.phongNgu() + tb.phongNgu() + h.pn),
                Math.rint(sach((g.linhLuc() + (tb.linhLuc() + h.ll) * boi) * (1 + h.llPt))), g.kyNang(), Math.min(2048, Math.rint((g.thanh() + tb.hp() + h.hp) * (1 + h.hpPt))));
    }
}
