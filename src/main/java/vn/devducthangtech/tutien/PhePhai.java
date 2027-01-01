package vn.devducthangtech.tutien;

import org.bukkit.entity.*;

/** Phe / đạo thống. Người chơi suy ra từ lưu phái, chưa có lưu phái thì theo số kỳ thư đang tu, nên hồ sơ cũ không cần chuyển đổi. */
enum PhePhai {
    CHINH_DAO("Chính Đạo", "&b"), TA_DAO("Tà Đạo", "&4"), TRUNG_LAP("Trung Lập", "&7"), YEU_THU("Yêu Thú", "&2");
    final String ten, mau;
    PhePhai(String ten, String mau) { this.ten = ten; this.mau = mau; }
    String nhan() { return mau + "[" + ten + "]"; }
    boolean doi(PhePhai k) { return this == CHINH_DAO && k == TA_DAO || this == TA_DAO && k == CHINH_DAO; }

    static PhePhai cua(LuuPhai l) { return l == null ? TRUNG_LAP : l == LuuPhai.MA_TU ? TA_DAO : CHINH_DAO; }
    static PhePhai cua(BoCongPhap b) { return b == null ? TRUNG_LAP : switch (b) { case MA, HUYET, HON, CUUDAO, TRUNG -> TA_DAO; default -> CHINH_DAO; }; }
    static PhePhai cua(NguoiChoi n) {
        if (n == null || n.canhGioi < 1) return TRUNG_LAP;
        if (n.layLuuPhai() != null) return cua(n.layLuuPhai());
        int c = 0; for (BoCongPhap b : n.kyThu) c += cua(b) == CHINH_DAO ? 1 : -1; return c > 0 ? CHINH_DAO : c < 0 ? TA_DAO : TRUNG_LAP;
    }
    static PhePhai cua(TuTienPlugin pl, Entity e) {
        if (e instanceof Player p) return cua(pl.kho.lay(p.getUniqueId()));
        if (!(e instanceof LivingEntity l)) return TRUNG_LAP;
        if (pl.tanTu.la(l)) return pl.tanTu.phe(l);
        if (VanHonPhien.laOanLinh(l) || PhapThuat.vongLinh(l)) return TA_DAO;
        if (pl.yeuThu.laYeuThu(l)) return YEU_THU;
        String t = l.getType().name(); if (t.equals("WITCH") || l instanceof Raider || t.equals("VEX")) return TA_DAO;
        return l instanceof Enemy ? YEU_THU : TRUNG_LAP;
    }

    /** Hệ khắc chế nhẹ: Lôi, Phật, gỗ đào khắc Tà; Huyết, Ma, Hồn khắc Chính Tu. Công đức hoặc sát khí tích được cộng thêm tối đa 10%. */
    static double khac(TuTienPlugin pl, Player p, Entity e, String he) {
        PhePhai dich = cua(pl, e); if (dich != CHINH_DAO && dich != TA_DAO) return 1; NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return 1;
        double x = 1; if (dich == TA_DAO && (he.equals("LOI") || he.equals("PHAT") || he.equals("CHINH"))) x += CanBang.so("chinh-ta.khac-che", 0.15); if (dich == CHINH_DAO && he.equals("TA")) x += CanBang.so("chinh-ta.khac-che", 0.15);
        if (cua(n).doi(dich)) x += Math.min(0.10, (cua(n) == CHINH_DAO ? n.congDuc : n.satKhi) / 5000.0);
        return x;
    }
    /** Hạ kẻ khác phe: Chính tích công đức và rửa nghiệp, Tà tích sát khí. */
    static void thuong(TuTienPlugin pl, Player p, NguoiChoi n, LivingEntity mob) {
        PhePhai ta = cua(n), dich = cua(pl, mob); if (!ta.doi(dich)) return; boolean nguoi = mob instanceof Player || pl.tanTu.la(mob); int x = nguoi ? 10 : 1;
        if (ta == CHINH_DAO) { n.congDuc = Math.min(100_000, n.congDuc + x); if (nguoi && !(mob instanceof Player)) n.nghiepLuc = Math.max(0, n.nghiepLuc - 3); } else n.satKhi = Math.min(100_000, n.satKhi + x);
        if (n.canhGioi > 0 && nguoi) pl.themTuVi(p, n, 2.5 * pl.luat.tuLuyen(n));
        if (nguoi) pl.thanhNho(p, ta == CHINH_DAO ? "&bTrừ ma vệ đạo: &f+" + x + " công đức &7(" + n.congDuc + ")" : "&4Diệt sát chính đạo: &c+" + x + " sát khí &7(" + n.satKhi + ")");
    }
}
