package vn.devducthangtech.tutien;

import java.util.*;

/** Một đại cảnh giới, mỗi cảnh giới 9 tầng. */
record CanhGioi(String ten, String mau, double tuVi, double heSo, double tuLuyen, double hp, double hpTang, double st, double stTang,
                double pn, double pnTang, double ll, double llTang, double doKiep) {
    static final int TANG_MAX = 9;

    double can(int tang) { return Math.rint(tuVi * Math.pow(heSo, tang - 1)); }

    static List<CanhGioi> nap(List<Map<?, ?>> ds) {
        List<CanhGioi> kq = new ArrayList<>();
        for (Map<?, ?> m : ds)
            kq.add(new CanhGioi(String.valueOf(m.get("ten")), String.valueOf(m.get("mau")), so(m, "tu-vi", 100), so(m, "he-so", 1.3),
                    so(m, "tu-luyen", 10), so(m, "hp", 20), so(m, "hp-tang", 1), so(m, "st", 1), so(m, "st-tang", 0), so(m, "pn", 0),
                    so(m, "pn-tang", 0), so(m, "ll", 50), so(m, "ll-tang", 5), so(m, "do-kiep", 0)));
        if (kq.size() < 2) throw new IllegalArgumentException("config canh-gioi cần ít nhất 2 cảnh giới");
        return List.copyOf(kq);
    }
    private static double so(Map<?, ?> m, String k, double d) { return m.get(k) instanceof Number n ? n.doubleValue() : d; }
}
