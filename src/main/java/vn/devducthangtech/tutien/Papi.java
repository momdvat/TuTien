package vn.devducthangtech.tutien;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import java.util.Locale;

/**
 * Placeholders:
 * %tutien_tag% %tutien_canhgioi% %tutien_tang% %tutien_tuvi% %tutien_can%
 * %tutien_linhcan% %tutien_linhthach% %tutien_linhluc% %tutien_ll_max%
 * %tutien_hp% %tutien_st% %tutien_pn% %tutien_kn_mult% %tutien_money%
 * %tutien_diem_kn% %tutien_diem_tn%
 * v1.6.0: %tutien_phapbao% %tutien_danlevel% %tutien_danhxung_dan% %tutien_nv_ngay% %tutien_nv_tuan% %tutien_tui_o% %tutien_noitai%
 */
final class Papi extends PlaceholderExpansion {
    private final TuTienPlugin pl;
    Papi(TuTienPlugin pl) { this.pl = pl; }
    @Override public String getIdentifier() { return "tutien"; }
    @Override public String getAuthor() { return "DevDucThangTech"; }
    @Override public String getVersion() { return pl.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }
    @Override public String onRequest(OfflinePlayer p, String k) {
        if (p == null) return "";
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return "";
        Luat.ChiSo c = pl.luat.chiSo(n);
        LuuPhai lp = n.layLuuPhai();
        return switch (k.toLowerCase(Locale.ROOT)) {
            case "tag" -> T.c(pl.luat.tag(n));
            case "danhhieu" -> T.c(n.layDanhHieu().tag);
            case "fulltag" -> T.c(pl.luat.fullTag(n));
            case "luuphai" -> lp == null ? T.c(Lang.raw("path_none", "Chưa chọn")) : T.c(lp.tenMau());
            case "nghiep" -> String.valueOf(n.nghiepLuc);
            case "cuongdo" -> T.so(n.cuongDo);
            case "canhgioi" -> n.canhGioi == 0 ? Lang.raw("realm_mortal", "Phàm Nhân") : pl.luat.cg(n).ten();
            case "tang" -> String.valueOf(n.tang);
            case "tuvi" -> T.so(n.tuVi);
            case "can" -> T.so(pl.luat.can(n));
            case "linhcan" -> n.linhCan == null ? "Chưa có" : n.linhCan.ten;
            case "linhthach" -> String.valueOf(n.vi);
            case "linhluc" -> T.soLon(n.linhLuc);
            case "ll_max" -> T.soLon(c.linhLuc());
            case "hp" -> T.soLon(c.hp());
            case "st" -> T.heSo(c.satThuong());
            case "pn" -> T.so(c.phongNgu());
            case "kn_mult" -> T.heSo(c.kyNang());
            case "money" -> p instanceof Player plOnline && pl.tien.co() ? T.so(pl.tien.du(plOnline)) : "0";
            case "diem_kn" -> String.valueOf(n.diemKyNang);
            case "diem_tn" -> String.valueOf(n.diemTiemNang);
            case "phapbao" -> {
                PhaBao.ThongTin t = p instanceof Player q ? PhaBao.doc(q.getInventory().getItemInMainHand()) : null;
                if (t == null && p instanceof Player q) t = PhaBao.doc(q.getInventory().getItemInOffHand());
                if (t == null) for (OTrangBi.Mon m : n.oMon) if (m != null && m.pb() != null) { t = m.pb(); break; }
                yield t == null ? "Không" : T.c(t.ten());
            }
            case "danlevel" -> String.valueOf(LuyenDan.cap(n));
            case "danhxung_dan" -> LuyenDan.danhXung(LuyenDan.cap(n));
            case "nv_ngay" -> NhiemVu.tomTat(n, false);
            case "nv_tuan" -> NhiemVu.tomTat(n, true);
            case "tui_o" -> String.valueOf(TuiTruVat.soO(n));
            case "noitai" -> n.noiTaiDeo.size() + "/" + NoiTai.DEO_MAX;
            default -> null;
        };
    }
}
