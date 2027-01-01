package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;
import java.util.function.DoubleFunction;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Lớp hình ảnh cho pháp thuật và thần thông có từ trước. Chỉ dựng cảnh; phần nào gây sát thương thì nhận sẵn lực. */
final class AnhChieu {
    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl; private final PhapTuong pt;
    AnhChieu(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; }

    /** Ấn quyết trước lòng bàn tay: trận ấn dựng đứng kèm một chữ triện hai mặt. */
    void an(Player p, String chu, int rgb) {
        pt.dien(p, null, 18, c -> {
            Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize(); Location t = cong(cong(m, h, 1.7), 0, -0.45, 0);
            if (c.t == 0) { c.chu(chu, rgb, t); c.chu(chu, rgb, t); }
            double s = 3.4 / Math.max(1, chu.length()) * ham(c.doan(0, 5)) * (1 - c.doan(12, 18));
            c.vat.get(0).dat(t, nhin(h), s); c.vat.get(1).dat(t, nhin(h.clone().multiply(-1)), s);
            if (c.t % 2 == 0 && c.t < 14) anDung(t, h, 0.35 + 0.5 * ham(c.doan(0, 8)), c.t * 0.22, rgb);
        });
    }

    /** Gọi ngay sau khi pháp thuật cũ thi triển thành công; dich là điểm ngắm lúc ra chiêu. */
    void phapThuat(Player p, KyNang k, Location dich, Location tu) {
        Location dat = PhapThuat.san(dich);
        switch (k) {
            case LANG_BA -> { goiSen(p, tu); goiSen(p, p.getLocation()); }
            case NGU_KHI -> { an(p, "御氣", 0xA0E8FF); xoayGio(p, 0xA0E8FF, 40); }
            case NGU_PHONG -> { an(p, "風", 0xD0FFF0); xoayGio(p, 0xD0FFF0, 50); }
            case HO_PHONG_HOAN_VU -> { an(p, "雨", 0x60A8FF); thienTran(p, "呼風喚雨", 0x60A8FF, 80); }
            case THUY_LONG_QUAN -> { an(p, "水龍", 0x40A0FF); thuyLong(p, dat); }
            case HOA_CAU -> { an(p, "火", 0xFF7020); hoaCauNo(p, dich); }
            case HOI_XUAN -> { an(p, "春", 0x70F080); laXoay(p, "回春", 0x70F080, 44); }
            case THANH_MOC_HOI_SINH -> { an(p, "生", 0x50E070); laXoay(p, "長生", 0x50E070, 100); }
            case KIM_CANG -> { an(p, "金剛", 0xFFD84A); hoGiap(p, Material.GOLD_BLOCK, 0xFFD84A, 60, "金"); }
            case THO_MAU_GIAP -> { an(p, "土", 0xC89050); hoGiap(p, Material.PACKED_MUD, 0xC89050, 70, "土"); }
            case THUY_MAC_HO_THAN -> { an(p, "水", 0x46AFFF); hoGiap(p, Material.LIGHT_BLUE_STAINED_GLASS, 0x46AFFF, 120, "水"); }
            case NGU_KIEM -> { an(p, "御劍", 0xBFF0FF); kiemHoan(p); }
            case LOI_DINH -> { an(p, "雷", 0xB080FF); loiGiang(p, dat, 1, 0xB080FF, "雷"); }
            case KIM_QUANG_KIEM -> { an(p, "金", 0xFFE155); for (int i = 0; i < 2; i++) pl.phapThuat.kiemKhi(p, 0, 0xFFE155, 1.4, 22, null); }
            case CANH_KIM_TRAM -> { an(p, "庚金", 0xFFE070); phuBo(p, dat, Material.GOLDEN_AXE, 0xFFE070, 3.6, 0, 4, 1); }
            case MOC_DANG_TRIEU -> { an(p, "木", 0x40C050); dangMoc(p, dat); }
            case BANG_TRUI_THUAT -> { an(p, "冰", 0x90DCFF); bangNo(p, dat); }
            case HOA_XA_VU -> { an(p, "火蛇", 0xFF6020); hoaXa(p, dich); }
            case LIET_HOA_PHAN_THIEN -> { an(p, "焚天", 0xFF5010); hoaTru(p, dat); }
            case DIA_THICH_DOT -> { an(p, "地", 0xB08050); diaChan(p, tu); }
            case TU_BAO -> { for (int i = 1; i <= 4; i++) { int b = i; Bukkit.getScheduler().runTaskLater(pl, () -> { cau(cong(tu, 0, 1, 0), b * 3.2, b % 2 == 0 ? 0xFF3010 : 0xFFD060, 3f, 60 + b * 20, b); PhapThuat.song(tu, b * 3.6, 0xFF8020, 3f); }, i * 2L); } }
            default -> { }
        }
    }

    void thanThong(Player p, ThanThong tt, Location dich, Location tu) {
        Location dat = PhapThuat.san(dich);
        switch (tt) {
            case THIEN_PHAT_LOI -> { an(p, "天罰", 0xD0A0FF); loiGiang(p, dat, 3, 0xD0A0FF, "天罰"); }
            case VAN_KIEM_QUY_TONG -> { an(p, "萬劍歸宗", 0xBFF0FF); thienTran(p, "萬劍歸宗", 0xBFF0FF, 70); }
            case LOI_HAI -> { an(p, "雷海", 0x9070FF); thienTran(p, "雷海", 0x9070FF, 90); }
            case PHAP_THIEN_TUONG_DIA -> { an(p, "法天象地", 0xFFC850); phapThien(p); }
            case TINH_THAN_HO_THE -> { an(p, "星", 0xE0E8FF); tinhThan(p); }
            case PHA_KHONG_DON -> { lietKhong(p, tu, 0x9050FF); lietKhong(p, p.getLocation(), 0x9050FF); }
            case THUAT_SU_DU_THIEN -> { lietKhong(p, tu, 0xFFF0A0); goiSen(p, p.getLocation()); }
            case KIEM_VUC_PHONG_THIEN -> an(p, "劍域", 0xBFF0FF);
            case TAM_HOA_TU_DINH -> an(p, "三花", 0xFFD0F0);
            case BAN_CO_KAI_THIEN -> an(p, "開天", 0xFFBE3C);
            case HUYET_MA_PHUONG_HOANG -> an(p, "血凰", 0xFF3030);
            case NGU_HANH_DIET_THE -> an(p, "五行", 0xFFFFFF);
        }
    }

    // ---------- thân pháp ----------
    /** Bước chân nở sen nước, gợn lan ba vòng. */
    private void goiSen(Player p, Location l) {
        Location g = PhapThuat.san(l);
        pt.dien(p, null, 26, c -> {
            if (c.t == 0) for (int i = 0; i < 10; i++) c.vat(i % 2 == 0 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.WHITE_STAINED_GLASS, g);
            double mo = ham(c.doan(0, 10)), tan = 1 - c.doan(16, 26);
            for (int i = 0; i < 10; i++) { double a = i * PI2 / 10, ng = (i % 2 == 0 ? 1.25 : 0.7) * mo; Vector d = new Vector(Math.cos(a) * Math.sin(ng), Math.cos(ng), Math.sin(a) * Math.sin(ng)); c.vat.get(i).dat(cong(cong(g, 0, 0.05, 0), d, 0.6 * mo), doc(d), 0.32 * mo * tan, 1.0 * mo * tan, 0.09 * tan); }
            if (c.t < 18 && c.t % 2 == 0) for (int i = 0; i < 3; i++) vong(cong(g, 0, 0.06, 0), Math.max(0.1, c.t * 0.16 - i * 0.5), 0x90E0FF, 0.9f, 18, i);
        });
    }
    private void xoayGio(Player p, int rgb, int dai) {
        pt.dien(p, null, dai, c -> {
            Location g = p.getLocation(); if (c.t == 0) for (int i = 0; i < 9; i++) c.vat(Material.WHITE_STAINED_GLASS, g);
            double hien = ham(c.doan(0, 10)) * (1 - c.doan(dai - 12, dai));
            for (int i = 0; i < 9; i++) { double k = i / 9.0, a = c.t * 0.38 + i * 2.1, y = (k * 2.4 + c.t * 0.05) % 2.4; c.vat.get(i).dat(tron(g, 0.8 + y * 0.35, a, y), quayY(-a).rotateX(0.3f), 0.05 * hien, 0.07 * hien, 0.9 * hien); }
            for (int i = 0; i < 4; i++) { double y = (c.t * 0.09 + i * 0.6) % 2.4; mau(tron(g, 0.7 + y * 0.45, c.t * 0.42 + i * 1.57, y), rgb, 1f); }
        });
    }
    private void lietKhong(Player p, Location l, int rgb) {
        Location g = cong(l, 0, 1.1, 0); Vector ph = phai(l.getDirection());
        pt.dien(p, null, 24, c -> {
            if (c.t == 0) for (int i = 0; i < 9; i++) c.vat(i < 3 ? Material.BLACK_CONCRETE : Material.PURPLE_STAINED_GLASS, g, i == 0 ? rgb : -1);
            double mo = ham(c.doan(0, 6)) * (1 - em(c.doan(12, 24)));
            c.vat.get(0).dat(g, nhin(l.getDirection().setY(0.0001)), 0.7 * mo, 2.6 * mo, 0.05); c.vat.get(1).dat(cong(g, 0, 0.9 * mo, 0), nhin(l.getDirection().setY(0.0001)).rotateZ(0.4f), 0.35 * mo, 1.1 * mo, 0.06); c.vat.get(2).dat(cong(g, 0, -0.9 * mo, 0), nhin(l.getDirection().setY(0.0001)).rotateZ(-0.4f), 0.35 * mo, 1.1 * mo, 0.06);
            for (int i = 3; i < 9; i++) { double a = i * PI2 / 6, r = 0.5 + c.t * 0.08; c.vat.get(i).dat(cong(cong(g, ph, Math.cos(a) * r), 0, Math.sin(a) * r * 1.4, 0), new Quaternionf().rotateXYZ(c.t * 0.2f + i, c.t * 0.15f, i), 0.3 * mo, 0.42 * mo, 0.05); }
            for (int i = 0; i < 10; i++) { double a = i * PI2 / 10 + c.t * 0.2; mau(cong(cong(g, ph, Math.cos(a) * 0.75 * mo), 0, Math.sin(a) * 1.6 * mo, 0), rgb, 1.2f); }
        });
    }

    // ---------- trên trời ----------
    private void thienTran(Player p, String chu, int rgb, int dai) {
        Location g = cong(p.getLocation(), 0, 15, 0);
        pt.dien(p, null, dai, c -> {
            if (c.t == 0) { c.chu(chu, rgb, g); for (int i = 0; i < 12; i++) c.vat(Material.WHITE_WOOL, g); }
            double hien = ham(c.doan(0, 20)), tan = 1 - em(c.doan(dai - 16, dai));
            c.vat.get(0).dat(g, up(c.t * 0.02), 34.0 / Math.max(2, chu.length()) * 1.5 * hien * tan);
            for (int i = 0; i < 12; i++) { double a = c.t * 0.025 + i * PI2 / 12; c.vat.get(i + 1).dat(tron(g, 11 * hien, a, 0.8 + i % 3 * 0.5), quayY(-a), 2.2 * hien * tan, 0.9 * hien * tan, 4 * hien * tan); }
            if (c.t % 4 == 0) tranDo(g, 10 * hien * tan, 8, -c.t * 0.03, rgb, 0xFFFFFF);
        });
    }
    private void loiGiang(Player p, Location g, int tia, int rgb, String chu) {
        pt.dien(p, null, 34, c -> {
            Location may = cong(g, 0, 14, 0); if (c.t == 0) { for (int i = 0; i < 9; i++) c.vat(i % 2 == 0 ? Material.BLACK_WOOL : Material.GRAY_WOOL, may); c.chu(chu, rgb, g); }
            double hien = ham(c.doan(0, 5)), tan = 1 - em(c.doan(20, 34));
            for (int i = 0; i < 9; i++) c.vat.get(i).dat(tron(may, i == 0 ? 0 : 3.2, i * 0.785 + c.t * 0.04, i % 2 * 0.6), quayY(i), 3.4 * hien * tan, 1.2 * hien * tan, 3 * hien * tan);
            c.vat.get(9).dat(g, ngua(c.t * 0.05), 22.0 / chu.length() * hien * tan);
            if (c.t < 14 && c.t % 2 == 0) for (int i = 0; i < tia; i++) { Location d = tron(g, tia == 1 ? 0 : 2.2, i * PI2 / tia + c.t * 0.15, 0); set(tron(may, 1.5, i * 2, 0), d, c.t % 4 == 0 ? 0xFFFFFF : rgb, 0.7, 1); }
            if (c.t < 12) PhapThuat.song(g, c.t * 0.55, rgb, 1.8f); if (c.t % 3 == 0 && c.t < 22) tranDo(g, 4.5 * hien, 7, c.t * 0.06, rgb, 0xFFFFFF);
        });
    }
    private void thuyLong(Player p, Location g) {
        PhapTuong.Rong[] r = new PhapTuong.Rong[1]; DoubleFunction<Location> f = s -> { double k = Math.min(1, s / 34); return tron(g, 5.5 * (1 - k) + 1.2, s * 0.32, 24 * (1 - k) + 0.6); };
        pt.dien(p, null, 62, c -> {
            if (c.t == 0) r[0] = pt.new Rong(c, Material.LIGHT_BLUE_STAINED_GLASS, Material.PRISMARINE_BRICKS, Material.QUARTZ_BLOCK, cong(g, 0, 24, 0), 18, 1.4, 0x40A0FF);
            r[0].bo(f, c.t * 0.82, 0x40A0FF); if (c.t % 3 == 0) tranDo(g, 7, 8, c.t * 0.05, 0x40A0FF, 0xC0E8FF); if (c.t > 40 && c.t < 54) PhapThuat.song(g, (c.t - 40) * 0.7, 0x80D0FF, 2f);
        });
    }

    // ---------- hỏa, mộc, thủy, thổ ----------
    private void hoaCauNo(Player p, Location g) {
        int tre = Math.max(1, (int) (g.distance(p.getEyeLocation()) / 1.8));
        pt.dien(p, null, tre + 20, c -> {
            if (c.t < tre) return; int t = c.t - tre; if (t == 0) for (int i = 0; i < 12; i++) c.vat(i % 2 == 0 ? Material.MAGMA_BLOCK : Material.SHROOMLIGHT, g);
            double k = ham(t / 20.0); for (int i = 0; i < 12; i++) { double y = 1 - 2 * (i + 0.5) / 12, rr = Math.sqrt(1 - y * y), a = i * 2.4; Vector d = new Vector(Math.cos(a) * rr, y, Math.sin(a) * rr); c.vat.get(i).dat(cong(g, d, 0.3 + k * 2.6), doc(d), 0.32 * (1 - k), 0.95 * (1 - k), 0.32 * (1 - k)); }
            if (t < 9) { cau(g, 0.4 + t * 0.32, t % 2 == 0 ? 0xFF7020 : 0xFFD060, 2.2f, 28, t); PhapThuat.song(PhapThuat.san(g), t * 0.45, 0xFF7020, 1.6f); }
        });
    }
    private void hoaXa(Player p, Location dich) {
        Location m = p.getEyeLocation(); Vector d = dich.toVector().subtract(m.toVector()); double xa = Math.max(2, d.length()); Vector h = d.normalize(), ph = phai(h); PhapTuong.Rong[] r = new PhapTuong.Rong[2]; int cham = (int) (xa / 1.15);
        pt.dien(p, null, cham + 14, c -> {
            if (c.t == 0) for (int i = 0; i < 2; i++) r[i] = pt.new Rong(c, Material.MAGMA_BLOCK, Material.SHROOMLIGHT, Material.ORANGE_CONCRETE, m, 11, 0.62, 0xFF5010);
            for (int i = 0; i < 2; i++) { int b = i; double pha = b * Math.PI; if (c.t <= cham) r[i].bo(s -> cong(cong(cong(m, h, s), ph, Math.sin(s * 0.7 + pha) * Math.min(1.2, s * 0.3)), 0, Math.cos(s * 0.7 + pha) * Math.min(0.9, s * 0.25), 0), c.t * 1.15, 0xFF7020); }
            if (c.t == cham + 1) for (Vat v : c.vat) v.an(dich); if (c.t > cham) { int t = c.t - cham; cau(dich, t * 0.35, t % 2 == 0 ? 0xFF5010 : 0xFFC040, 2.2f, 30, t); }
        });
    }
    private void hoaTru(Player p, Location g) {
        pt.dien(p, null, 46, c -> {
            if (c.t == 0) { for (int i = 0; i < 30; i++) c.vat(i % 3 == 0 ? Material.SHROOMLIGHT : i % 3 == 1 ? Material.MAGMA_BLOCK : Material.ORANGE_STAINED_GLASS, g, i % 6 == 0 ? 0xFF5010 : -1); c.chu("焚", 0xFF8030, g); }
            double hien = ham(c.doan(0, 10)), tan = 1 - em(c.doan(30, 46));
            for (int i = 0; i < 30; i++) { double k = i / 30.0, a = c.t * 0.45 - k * 11, y = k * 11 * hien; c.vat.get(i).dat(tron(g, (1 + k * 3) * hien, a, y), quayY(-a).rotateX(0.35f), 0.35 * tan, (0.5 + k * 0.6) * tan, (1.1 + k * 1.5) * hien * tan); }
            c.vat.get(30).dat(g, ngua(c.t * 0.06), 26 * hien * tan);
            for (int i = 0; i < 12; i++) { double y = PhapThuat.rd(0, 11) * hien; HieuUng.hat(tron(g, 1 + y * 0.27, PhapThuat.rd(0, PI2), y), "FLAME", 1, 0.1, 0.2, 0.1, 0.03); } if (c.t < 14) PhapThuat.song(g, c.t * 0.5, 0xFF7020, 2f);
        });
    }
    private void dangMoc(Player p, Location g) {
        pt.dien(p, null, 60, c -> {
            if (c.t == 0) { for (int i = 0; i < 48; i++) c.vat(i % 8 == 7 ? Material.FLOWERING_AZALEA_LEAVES : i % 2 == 0 ? Material.OAK_WOOD : Material.MOSS_BLOCK, g); c.chu("木", 0x50E060, g); }
            double tan = 1 - em(c.doan(46, 60));
            for (int d = 0; d < 6; d++) for (int i = 0; i < 8; i++) { double moc = ham(c.doan(d + i * 2, d + i * 2 + 7)), k = i / 8.0, a = d * PI2 / 6 + k * 2.8, r = 3.8 * (1 - k * 0.75); Location l = tron(g, r, a, k * 3.4), l2 = tron(g, 3.8 * (1 - (k + 0.125) * 0.75), a + 0.35, (k + 0.125) * 3.4); Vector h = l2.toVector().subtract(l.toVector()); double s = (0.5 - k * 0.3) * tan * moc; c.vat.get(d * 8 + i).dat(cong(l, h, 0.5), doc(h), i == 7 ? s * 3 : s, h.length() * 1.15 * moc * tan, i == 7 ? s * 3 : s); if (c.t == d + i * 2 + 3) PhapTuong.bui(l, 0x40C050, 1.4f, 3, 0.2, 0.2, 0.2); }
            c.vat.get(48).dat(g, ngua(-c.t * 0.03), 20 * ham(c.doan(0, 12)) * tan); if (c.t % 5 == 0) vong(cong(g, 0, 0.1, 0), 4.4 * tan, 0x50E060, 1.4f, 30, c.t * 0.04);
        });
    }
    private void bangNo(Player p, Location g) {
        pt.dien(p, null, 44, c -> {
            if (c.t == 0) for (int i = 0; i < 22; i++) c.vat(i % 3 == 0 ? Material.BLUE_ICE : i % 3 == 1 ? Material.PACKED_ICE : Material.LIGHT_BLUE_STAINED_GLASS, g, i % 7 == 0 ? 0x90DCFF : -1);
            double tan = 1 - c.doan(32, 44); for (int i = 0; i < 22; i++) { double k = ham(c.doan(5 + i / 5, 11 + i / 5)), a = i * 2.4, r = 0.4 + (i % 5) * 0.55, L = 2.8 - (i % 5) * 0.35; Vector d = new Vector(Math.cos(a) * r * 0.35, 1, Math.sin(a) * r * 0.35).normalize(); c.vat.get(i).dat(cong(tron(g, r, a, 0), d, L * 0.45 * k), doc(d).rotateY(0.78f), 0.36 * k * tan, L * k * tan, 0.36 * k * tan); }
            HieuUng.hat(cong(g, 0, 0.8, 0), "SNOWFLAKE", 6, 1.8, 0.8, 1.8, 0.02); if (c.t > 4 && c.t < 16) PhapThuat.song(g, (c.t - 4) * 0.35, 0xB0E8FF, 1.6f);
        });
    }
    private void diaChan(Player p, Location tu) {
        Vector h = phang(tu.getDirection()); Location g = PhapThuat.san(tu);
        pt.dien(p, null, 44, c -> {
            if (c.t == 0) for (int i = 0; i < 36; i++) c.vat(i % 3 == 0 ? Material.DRIPSTONE_BLOCK : i % 3 == 1 ? Material.COARSE_DIRT : Material.STONE, g);
            for (int i = 0; i < 36; i++) { int b = i / 3 + 1; double k = c.doan(b * 2, b * 2 + 16), len = Math.sin(k * Math.PI), ben = (i % 3 - 1) * 1.1; Vector d = h.clone().multiply(0.35).add(phai(h).multiply(ben * 0.4)).setY(1).normalize(); c.vat.get(i).dat(cong(cong(cong(g, h, b), phai(h), ben), d, -1 + len * 1.7), doc(d), 0.55 * Math.min(1, len * 4), 1.7 * Math.min(1, len * 4), 0.55 * Math.min(1, len * 4)); }
        });
    }

    // ---------- hộ thân ----------
    private void hoGiap(Player p, Material m, int rgb, int dai, String chu) {
        pt.dien(p, null, dai, c -> {
            Location g = p.getLocation(); if (c.t == 0) { for (int i = 0; i < 18; i++) c.vat(m, g, i % 6 == 0 ? rgb : -1); for (int i = 0; i < 4; i++) c.chu(chu, rgb, g); }
            double ket = ham(c.doan(0, 12)), tan = 1 - c.doan(dai - 10, dai), xa = 1.35 + (1 - ket) * 4;
            for (int i = 0; i < 18; i++) { int t = i / 6; double a = c.t * 0.06 * (t % 2 == 0 ? 1 : -1) + i * PI2 / 6 + t * 0.5; c.vat.get(i).dat(tron(g, xa * (t == 2 ? 0.85 : 1), a, 0.4 + t * 0.7), quayY(Math.PI / 2 - a).rotateX(t == 2 ? -0.4f : t == 0 ? 0.2f : 0), 0.72 * tan, 0.58 * tan, 0.09); }
            for (int i = 0; i < 4; i++) { double a = -c.t * 0.05 + i * Math.PI / 2; c.vat.get(18 + i).dat(tron(g, xa + 0.45, a, 1.2), quayY(Math.PI / 2 - a), 2.8 * ket * tan); }
            if (c.t % 4 == 0) cau(cong(g, 0, 1, 0), 1.6, rgb, 0.8f, 12, c.t * 0.1); if (c.t == 11) HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 1, 0, 0, 0, 0);
        });
    }
    private void laXoay(Player p, String chu, int rgb, int dai) {
        pt.dien(p, null, dai, c -> {
            Location g = p.getLocation(); if (c.t == 0) { for (int i = 0; i < 16; i++) c.vat(i % 4 == 0 ? Material.PINK_CONCRETE : i % 2 == 0 ? Material.LIME_CONCRETE : Material.GREEN_CONCRETE, g); c.chu(chu, rgb, g); }
            double hien = ham(c.doan(0, 14)), tan = 1 - c.doan(dai - 12, dai);
            for (int i = 0; i < 16; i++) { double y = (i / 16.0 * 2.6 + c.t * 0.035) % 2.6, a = c.t * 0.11 + i * 2.4; c.vat.get(i).dat(tron(g, 1.25 - y * 0.2, a, y), new Quaternionf().rotateXYZ(c.t * 0.1f + i, -(float) a, 0.5f), 0.16 * hien * tan, 0.04, 0.34 * hien * tan); }
            c.vat.get(16).dat(cong(g, 0, 0.08, 0), ngua(c.t * 0.03), 11 * hien * tan); if (c.t % 4 == 0) tranDo(cong(g, 0, 0.1, 0), 2.6 * hien * tan, 6, -c.t * 0.04, rgb, 0xE0FFE0); if (c.t % 6 == 0) HieuUng.hat(cong(g, 0, 1, 0), "HAPPY_VILLAGER", 4, 0.6, 0.7, 0.6, 0);
        });
    }
    private void kiemHoan(Player p) {
        pt.dien(p, null, 34, c -> {
            Location g = cong(p.getLocation(), 0, 1, 0); if (c.t == 0) for (int i = 0; i < 12; i++) c.vat(i % 3 == 0 ? Material.DIAMOND_SWORD : Material.IRON_SWORD, g, i % 3 == 0 ? 0xBFF0FF : -1);
            double mo = ham(c.doan(0, 12)), ban = vut(c.doan(18, 32)); for (int i = 0; i < 12; i++) { double a = c.t * 0.12 + i * PI2 / 12; Vector d = new Vector(Math.cos(a), 0.25, Math.sin(a)); c.vat.get(i).dat(cong(g, d, 1.6 * mo + ban * 9), doc(d), 0.9 * mo * (1 - ban), 1.2 * mo * (1 - ban), 0.9 * mo * (1 - ban)); }
            if (c.t % 3 == 0) tranDo(cong(g, 0, -0.9, 0), 2.4 * mo, 6, c.t * 0.06, 0xBFF0FF, 0xFFFFFF);
        });
    }
    /** Tinh tú kết thành chòm sao quanh thân, nối nhau bằng tinh tuyến. */
    private void tinhThan(Player p) {
        pt.dien(p, null, 200, c -> {
            Location g = cong(p.getLocation(), 0, 1, 0); if (c.t == 0) { for (int i = 0; i < 14; i++) c.vat(Material.SEA_LANTERN, g, 0xE0E8FF); c.chu("星辰", 0xE0E8FF, g); }
            double ket = ham(c.doan(0, 16)), tan = 1 - c.doan(188, 200); Location[] s = new Location[14];
            for (int i = 0; i < 14; i++) { double y = 1 - 2 * (i + 0.5) / 14, r = Math.sqrt(1 - y * y) * (1.7 + (1 - ket) * 5), a = i * 2.4 + c.t * 0.04; s[i] = cong(g, Math.cos(a) * r, y * 1.5, Math.sin(a) * r); c.vat.get(i).dat(s[i], new Quaternionf().rotateXYZ(c.t * 0.1f, c.t * 0.07f, i), (0.13 + 0.05 * Math.sin(c.t * 0.3 + i)) * tan); }
            c.vat.get(14).dat(cong(g, 0, -0.92, 0), ngua(c.t * 0.02), 12 * ket * tan); if (c.t % 5 == 0) for (int i = 0; i < 12; i++) doanThang(s[i], s[i + 2], 0xA0B8FF, 0.6f, 0.45);
        });
    }
    private void phapThien(Player p) {
        List<Phan> b = new ArrayList<>();
        pt.dien(p, null, 60, c -> {
            Location g = p.getLocation(); Vector h = phang(g.getDirection()); if (c.t == 0) { b.addAll(PhapThuat.phapTuong(c, Material.RAW_GOLD_BLOCK, Material.GOLD_BLOCK, g, 0xFFC850)); c.chu("法天象地", 0xFFD870, g); }
            double lon = ham(c.doan(0, 26)), nhap = em(c.doan(34, 58)); ghep(b, cong(g, h, -2.2 * (1 - nhap)), nhin(h), 2.6 * lon * (1 - nhap * 0.95)); c.vat.get(b.size()).dat(cong(g, 0, 13, 0), nhin(h.clone().multiply(-1)), 9 * lon * (1 - nhap));
            if (c.t % 2 == 0) { PhapThuat.song(g, c.t * 0.25 % 9, 0xFFC850, 2.2f); for (int i = 0; i < 8; i++) mau(tron(g, 1.5 + (1 - nhap) * 2, c.t * 0.2 + i * PI2 / 8, i * 1.2), 0xFFE090, 2f); }
        });
    }

    // ==================== THẦN THÔNG DIỄN LẠI (có sát thương) ====================
    void kiemVuc(Player p, double luc) {
        final int[] so = {24, 18, 12}, dau = {0, 24, 42}; final double[] bk = {23, 15.5, 8}, cao = {2.4, 7, 12}, to = {4.2, 3.9, 3.5}, quay = {0.045, -0.06, 0.085}; final int N = 54;
        Location g = PhapThuat.san(p.getLocation()); Vector h = phang(p.getEyeLocation().getDirection());
        pl.sieuPham.mo(p, SieuPham.Kieu.KIEM_VUC, g, pl.sieuPham.u(p), 24, luc, 150, 18, 40, 62, 84, 106);
        pt.dien(p, null, 138, c -> {
            if (c.t == 0) {
                for (int t = 0; t < 3; t++) for (int i = 0; i < so[t]; i++) c.vat(t == 0 ? Material.DIAMOND_SWORD : t == 1 ? Material.IRON_SWORD : Material.GOLDEN_SWORD, g, i % 4 == 0 ? 0xA0E6FF : -1);
                c.chu("劍域封天", 0xBFF0FF, g); c.vat(Material.DIAMOND_SWORD, cong(g, 0, 40, 0), 0xBFF0FF); // cự kiếm treo giữa trời trấn vực
                c.tieng(g, "item.trident.return", 3, 0.7); c.tieng(g, "block.beacon.activate", 3, 0.7); c.tieng(g, "block.bell.resonate", 2.5, 0.6);
            }
            double mo = ham(c.doan(0, 22)), thu = em(c.doan(118, 136));
            for (int t = 0; t < 3; t++) for (int i = 0; i < so[t]; i++) {
                double a = c.t * quay[t] + i * PI2 / so[t], cb = Math.signum(quay[t]), s = to[t] * mo * (1 - thu);
                Location l = tron(g, bk[t] * mo * (1 + thu * 0.25), a, cao[t] * mo + Math.sin(c.t * 0.1 + i) * 0.7);
                Vector d = new Vector(-Math.sin(a) * cb, t == 1 ? 0.15 : 0, Math.cos(a) * cb);
                c.vat.get(dau[t] + i).dat(l, docMat(d, new Vector(0, 1, 0)), s * 0.85, s * 1.35, s * 1.2);
                if ((i + c.t) % 5 == 0) mau(cong(l, d, -2.4), t == 2 ? 0xFFE080 : 0xBFF0FF, 2.6f);
            }
            c.vat.get(N).dat(cong(g, 0, 0.25, 0), ngua(c.t * 0.01), 52 * mo * (1 - thu));
            double xuong = em(c.doan(4, 34)); c.vat.get(N + 1).dat(cong(g, 0, 44 - 18 * xuong + Math.sin(c.t * 0.07) * 0.6, 0), docMat(new Vector(0, -1, 0), h).rotateY(c.t * 0.02f), 9 * xuong * (1 - thu), 14 * xuong * (1 - thu), 16 * xuong * (1 - thu));
            if (c.t % 6 == 0 && c.t < 124) { daiTran(cong(g, 0, 0.15, 0), 28 * mo, 12, c.t * 0.01, 0x80D8FF, 0xFFFFFF); vong(cong(g, 0, 15, 0), 28 * mo, 0x80D8FF, 2.4f, 110, -c.t * 0.03); vong(cong(g, 0, 20, 0), 14 * mo, 0xFFFFFF, 2f, 50, c.t * 0.04); }
            if (c.t >= 18 && c.t <= 106 && (c.t - 18) % 22 == 0) {
                c.trung(g, 24, luc * 0.34, false, e -> { Location l = cong(e.getLocation(), 0, 1, 0); double x = PhapThuat.rd(-2.5, 2.5), z = PhapThuat.rd(-2.5, 2.5); doanThang(cong(l, x, 2, z), cong(l, -x, -0.8, -z), 0xFFFFFF, 2f, 0.3); HieuUng.hat(l, "SWEEP_ATTACK", 3, 0.6, 0.5, 0.6, 0); });
                c.tieng(g, "entity.player.attack.sweep", 3, 0.7); c.tieng(g, "item.trident.throw", 2.5, 0.6);
            }
            if (c.t >= 18 && c.t < 118 && (c.t - 18) % 22 < 8) PhapThuat.songLon(g, ((c.t - 18) % 22 + 1) * 3.0, 0xBFF0FF, 2.8f);
        });
    }
    void tamHoa(Player p, int dai) {
        int[] rgb = {0xFFE150, 0xFF90D0, 0x5AC3FF}; Material[] canh = {Material.YELLOW_CONCRETE, Material.PINK_CONCRETE, Material.LIGHT_BLUE_CONCRETE};
        pt.dien(p, null, dai, c -> {
            Location g = p.getLocation(), d = cong(g, 0, 2.75, 0); if (c.t == 0) { for (int h = 0; h < 3; h++) { for (int i = 0; i < 8; i++) c.vat(canh[h], g, i % 4 == 0 ? rgb[h] : -1); c.vat(Material.SHROOMLIGHT, g); } c.tieng(g, "block.beacon.power_select", 1, 1.4); }
            double len = ham(c.doan(0, 20)), tan = 1 - c.doan(dai - 14, dai);
            for (int h = 0; h < 3; h++) { double a = c.t * 0.055 + h * PI2 / 3, mo = ham(c.doan(10 + h * 5, 28 + h * 5)); Location tam = cong(tron(d, 0.95, a, Math.sin(c.t * 0.1 + h) * 0.1), 0, -1.6 * (1 - len), 0); for (int i = 0; i < 8; i++) { double b = i * PI2 / 8 - c.t * 0.05, ng = (i % 2 == 0 ? 1.15 : 0.6) * mo; Vector v = new Vector(Math.cos(b) * Math.sin(ng), Math.cos(ng), Math.sin(b) * Math.sin(ng)); c.vat.get(h * 9 + i).dat(cong(tam, v, 0.2), doc(v), 0.17 * len * tan, 0.42 * len * tan, 0.05); } c.vat.get(h * 9 + 8).dat(cong(tam, 0, 0.08, 0), quayY(c.t * 0.1), 0.15 * mo * tan); if (c.t % 3 == h) { mau(tam, rgb[h], 0.9f); mau(tron(g, 0.7, a * 2, (c.t * 0.05 + h * 0.8) % 2.4), rgb[h], 0.8f); } }
        });
    }
    /** Cự phủ (hoặc cự kiếm) từ trời bổ xuống. luc = 0 thì chỉ có hình. */
    void phuBo(Player p, Location g, Material m, int rgb, double co, double luc, double r, int kieu) {
        Vector h = phang(p.getEyeLocation().getDirection()), ph = phai(h); int bo = kieu == 0 ? 20 : 7; List<Phan> than = new ArrayList<>();
        if (kieu == 0 && luc > 0) pl.sieuPham.mo(p, SieuPham.Kieu.BAN_CO, g, pl.sieuPham.u(p), r, luc, 80, bo);
        pt.dien(p, null, bo + 32, c -> {
            if (c.t == 0) { c.vat(m, g, rgb); if (kieu == 0) { than.addAll(PhapThuat.phapTuong(c, Material.COPPER_BLOCK, Material.RAW_COPPER_BLOCK, g, rgb)); c.vat(Material.COPPER_BLOCK, g); c.vat(Material.COPPER_BLOCK, g); c.tieng(g, "entity.ender_dragon.growl", 1.5, 0.55); } }
            double hien = ham(c.doan(0, bo / 2)), vung = vut(c.doan(bo / 2, bo)), tan = 1 - em(c.doan(bo + 16, bo + 32)), go = 0.7 - vung * 2.15; // góc cán so với phương đứng
            Location truc = cong(cong(g, h, -co * 1.15), 0, co * (kieu == 0 ? 0.75 : 0.5), 0); Vector d = h.clone().multiply(-Math.sin(go)).setY(Math.cos(go)); Location tam = cong(truc, d, co * 0.72);
            c.vat.get(0).dat(tam, nhin(h).rotateX((float) -go).rotateY((float) (Math.PI / 2)), co * hien * tan, co * 1.1 * hien * tan, co * 0.8 * hien * tan);
            if (kieu == 0) { double S = 1.75 * hien * tan; Location goc = cong(cong(g, h, -co * 1.75), 0, -0.6, 0); Quaternionf q = nhin(h); ghep(than, goc, q, S); for (int i = 0; i < 2; i++) PhapThuat.khuc(c.vat.get(1 + than.size() + i), PhapThuat.diaPhuong(goc, q, (i == 0 ? -1.4 : 1.4) * S, 3.4 * S, 0), cong(truc, d, co * 0.12), 0.6 * S); }
            if (vung > 0 && vung < 1) for (int i = 0; i < 9; i++) mau(cong(truc, h.clone().multiply(-Math.sin(go + i * 0.09)).setY(Math.cos(go + i * 0.09)), co * 1.3), rgb, 2.4f);
            if (c.t == bo) { if (luc > 0) c.trung(g, r, luc, false, e -> PhapThuat.day(e, e.getLocation().toVector().subtract(g.toVector()).setY(0).add(new Vector(0.01, 0, 0)).normalize().multiply(1.2).setY(0.55))); HieuUng.hat(cong(g, 0, 1, 0), kieu == 0 ? "EXPLOSION_HUGE" : "EXPLOSION_LARGE", 1, 0.5, 0.2, 0.5, 0); c.tieng(g, "entity.generic.explode", kieu == 0 ? 1.8 : 1, 0.55); }
            if (c.t >= bo && c.t < bo + 14) { double k = c.t - bo; PhapThuat.song(g, k * r / 14, rgb, 2.4f); for (int i = -8; i <= 8; i++) mau(cong(cong(cong(g, h, i * r / 9), ph, Math.sin(i * 2.1) * 0.4), 0, 0.15 + (i % 2 == 0 ? k * 0.15 : 0), 0), i % 2 == 0 ? rgb : 0x401808, 2.2f); }
        });
    }
    void phuongHoang(Player p, Location dich, double luc, int cap) {
        Location m = cong(p.getEyeLocation(), 0, 1, 0); Location dat = PhapThuat.san(dich); PhapThuat.Dieu[] d = new PhapThuat.Dieu[1]; double xa = Math.max(3, dich.distance(m)); int lao = 14 + (int) (xa / 1.3); Vector ph = phai(p.getEyeLocation().getDirection()), h = phang(p.getEyeLocation().getDirection());
        DoubleFunction<Location> f = t -> t < 14 ? cong(cong(m, ph, Math.sin(t / 14 * Math.PI) * 2.5), 0, ham(t / 14) * 4, 0) : noi(cong(m, 0, 4, 0), cong(dich, 0, 0.8, 0), em(Math.min(1, (t - 14) / (lao - 14.0))));
        pl.sieuPham.mo(p, SieuPham.Kieu.PHUONG_HOANG, dat, pl.sieuPham.u(p), 6, luc, lao + 60, lao + 1);
        pt.dien(p, null, lao + 30, c -> {
            if (c.t == 0) { d[0] = pl.phapThuat.new Dieu(c, Material.REDSTONE_BLOCK, Material.SHROOMLIGHT, m, 0xFF2020); c.tieng(m, "entity.ender_dragon.flap", 1.4, 1); c.tieng(m, "entity.phantom.death", 1.4, 0.6); }
            if (c.t <= lao) { Location l = f.apply(c.t); Vector v = f.apply(Math.min(lao, c.t + 1)).toVector().subtract(l.toVector()); d[0].dat(l, nhin(c.t < 14 || v.lengthSquared() < 1e-4 ? h : v), 1.55 * ham(c.doan(0, 10)), c.t); HieuUng.hat(l, "FLAME", 6, 0.8, 0.4, 0.8, 0.03); bui(l, 0xFF2828, 2f, 4, 0.9, 0.4, 0.9); if (c.t == lao) for (Vat v2 : c.vat) v2.an(l); return; }
            int t = c.t - lao; if (t == 1) { double[] hut = {0}; c.trung(dat, 6, luc, false, e -> { e.setFireTicks(120 + cap * 10); hut[0] += luc * 0.2; }); if (!p.isDead() && hut[0] > 0) p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + Math.min(pl.mauToiDa(p) * 0.25, pl.raTim(p, hut[0])))); HieuUng.hat(cong(dat, 0, 1, 0), "EXPLOSION_HUGE", 1, 0, 0, 0, 0); c.tieng(dat, "entity.generic.explode", 1.4, 0.8); c.tieng(dat, "entity.blaze.death", 1.2, 0.7); }
            // niết bàn: hỏa vũ hình cánh phượng bung lên
            for (int i = -9; i <= 9; i++) { double k = Math.min(1, t / 10.0), x = i * 0.6 * k; mau(cong(cong(dat, ph, x), 0, 0.5 + k * 3 + Math.abs(x) * 0.55 - x * x * 0.03, 0), i % 2 == 0 ? 0xFF3020 : 0xFFB040, 2.4f * (float) (1 - t / 34.0)); } if (t < 13) PhapThuat.songLon(dat, t * 4.0, 0xFF4020, 2.6f);
        });
    }
    void nguHanh(Player p, Location g0, double luc) {
        final double R0 = 21; final int NO = 96; // nhịp bạo phát
        Location g = PhapThuat.san(g0), tam = cong(g, 0, 11, 0); int[] rgb = {0xFFDC50, 0x46DC5A, 0x41AFFF, 0xFF5023, 0xC39146}; String[] chu = {"金", "木", "水", "火", "土"}; Material[] ms = {Material.GOLD_BLOCK, Material.MOSS_BLOCK, Material.PACKED_ICE, Material.MAGMA_BLOCK, Material.PACKED_MUD};
        pl.sieuPham.mo(p, SieuPham.Kieu.NGU_HANH, g, pl.sieuPham.u(p), 23, luc, 150, NO);
        pt.dien(p, null, 128, c -> {
            if (c.t == 0) {
                for (int i = 0; i < 5; i++) for (int j = 0; j < 4; j++) c.vat(ms[i], g, j == 0 ? rgb[i] : -1);
                for (int i = 0; i < 5; i++) { c.chu(chu[i], rgb[i], g); c.chu(chu[i], rgb[i], g); }
                c.vat(Material.SEA_LANTERN, tam, 0xFFFFFF); c.vat(Material.WHITE_STAINED_GLASS, g, 0xFFFFFF); // 30 linh cầu, 31 cột sáng lúc nổ
                c.tieng(g, "block.end_portal.spawn", 2.5, 0.7); c.tieng(g, "block.bell.resonate", 2.5, 0.5);
            }
            double khep = em(c.doan(62, NO - 2)), a0 = c.t * 0.02 + khep * 4, R = R0 * (1 - khep * 0.78), tan = 1 - em(c.doan(NO, NO + 8));
            if (c.t <= NO + 9) for (int i = 0; i < 5; i++) {
                double a = a0 + i * PI2 / 5, len = ham(c.doan(i * 7, 20 + i * 7)); Location l = tron(g, R, a, 0);
                for (int j = 0; j < 4; j++) { double day = (4.4 - j * 0.75) * len * tan; c.vat.get(i * 4 + j).dat(cong(l, 0, (2.3 + j * 4.7) * len, 0), quayY(c.t * 0.05 * (j % 2 == 0 ? 1 : -1) + j), day, 4.7 * len * tan, day); }
                Location t = cong(l, 0, 22.5 * len, 0); c.vat.get(20 + i * 2).dat(t, quayY(-Math.PI / 2 - a), 22 * len * tan); c.vat.get(21 + i * 2).dat(t, quayY(Math.PI / 2 - a), 22 * len * tan);
                if (c.t == i * 7) { c.tieng(l, "block.beacon.power_select", 3, 0.5 + i * 0.12); c.tieng(l, "entity.generic.explode", 2, 0.5); bui(cong(l, 0, 1, 0), rgb[i], 4f, 40, 2, 1, 2); }
                if (c.t < NO && c.t % 4 == 0 && len > 0.3) { doanThang(cong(l, 0, 19 * len, 0), tam, rgb[i], 3f, 1.2); doanThang(cong(l, 0, 0.2, 0), tron(g, R, a + 2 * PI2 / 5, 0.2), rgb[i], 2.8f, 1.1); }
            }
            c.vat.get(30).dat(tam, new Quaternionf().rotateXYZ(c.t * 0.07f, c.t * 0.09f, 0), (1 + 6 * em(c.doan(30, NO - 2))) * tan);
            if (c.t % 2 == 0 && c.t < NO) cau(tam, 2 + 4.5 * c.doan(30, NO - 2), rgb[c.t / 2 % 5], 3f, 30, c.t * 0.2);
            if (c.t < NO && c.t % 8 == 0) { PhapThuat.songLon(g, R0 * ham(c.doan(0, 24)), rgb[c.t / 8 % 5], 2.8f); daiTran(g, 23 * ham(c.doan(0, 24)), 5, c.t * 0.01, rgb[c.t / 8 % 5], 0xFFFFFF); }
            if (c.t == 62) { c.tieng(g, "block.beacon.deactivate", 4, 0.5); c.tieng(g, "entity.warden.sonic_charge", 3, 0.6); }
            if (c.t == NO) {
                c.trung(g, 23, luc, false, e -> PhapThuat.day(e, new Vector(0, 1, 0)));
                HieuUng.hat(cong(g, 0, 4, 0), "EXPLOSION_HUGE", 16, 12, 3, 12, 0); HieuUng.hat(tam, "FLASH", 4, 2, 2, 2, 0);
                c.tieng(g, "entity.generic.explode", 5, 0.5); c.tieng(g, "entity.lightning_bolt.thunder", 5, 0.5); pl.docQuyen.daBat(p, g, 18, 30);
            }
            if (c.t >= NO) {
                int k = c.t - NO; double cot = 7 * ham(c.doan(NO, NO + 6)) * (1 - em(c.doan(NO + 10, NO + 30))); c.vat.get(31).dat(cong(g, 0, 30, 0), quayY(c.t * 0.1), cot, cot < 0.01 ? 0 : 60, cot);
                if (k < 24) for (int i = k % 2; i < 5; i += 2) PhapThuat.songLon(g, ham(k / 24.0) * 23 - i * 1.5, rgb[i], 3.8f);
                if (k < 14) cau(cong(g, 0, 5, 0), k * 2.5, rgb[k % 5], 4f, 80, k);
            }
        });
    }
}
