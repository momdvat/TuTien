package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import java.util.*;

/** /tutien debug dame|chieu|phe [người]: in con số thật đang dùng, không đoán. */
final class KiemTra {
    private KiemTra() {}
    static void lenh(TuTienPlugin pl, CommandSender s, String[] a) {
        if (!s.hasPermission("tutien.admin")) { T.gui(s, "&cChỉ admin mới dùng được."); return; } String k = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
        if (k.equals("pha")) { T.gui(s, "&7Khối đã phá từ lúc mở server: &e" + pl.phaDiaHinh.daPha() + " &8| &7đang chờ phá: &e" + pl.phaDiaHinh.choPha() + " &8| &7kiếm trận đang mở: &e" + pl.truTien.dangMo() + " &7(" + pl.truTien.soVat() + " vật thể)"); return; }
        if (k.equals("duoc")) { if (!(s instanceof Player p)) { T.gui(s, "&cLệnh này chỉ dùng trong game."); return; } VatPham v = VatPham.tim(a.length > 2 ? a[2] : "LINH_THAO"); int nam = 1000; try { if (a.length > 3) nam = Math.max(10, Math.min(10_000, Integer.parseInt(a[3]))); } catch (NumberFormatException e) { T.gui(s, "&cSố năm không hợp lệ."); return; } if (v == null || !v.laLinhThao()) { T.gui(s, "&cKhông có linh dược này."); return; } T.gui(s, pl.linhDuoc.thu(p, v, nam) + " &8(đang theo dõi " + pl.linhDuoc.soCay() + " gốc)"); return; }
        Player p = a.length > 2 ? Bukkit.getPlayerExact(a[2]) : s instanceof Player q ? q : null; NguoiChoi n = p == null ? null : pl.kho.lay(p.getUniqueId()); if (n == null) { T.gui(s, "&cKhông thấy người chơi. Cú pháp: &f/tutien debug dame|chieu|phe [người]"); return; }
        List<String> l = new ArrayList<>(); l.add("&b&l=== Debug " + k + ": &f" + p.getName() + " &7" + pl.luat.tag(n));
        switch (k) { case "dame" -> dame(pl, p, n, l); case "chieu" -> chieu(pl, n, l, p); case "phe" -> phe(n, l); default -> l.add("&7Cú pháp: &f/tutien debug dame|chieu|phe [người] &7hoặc &f/tutien debug duoc <loại> <năm>"); }
        for (String x : l) s.sendMessage(T.c(x));
    }
    private static void dame(TuTienPlugin pl, Player p, NguoiChoi n, List<String> l) {
        Luat.ChiSo c = pl.luat.chiSoTong(p, n); TrangBi.ChiSoTrangBi tb = TrangBi.congDon(p); double goc = 1 + CanBang.quyenKinh(n) + tb.satThuong(), dam = goc * c.satThuong() * HoThan.nhanCanChien(n), chieu = c.kyNang() * HoThan.nhanKyNang(n);
        l.add("&7Máu thực: &c" + T.soLon(c.hp()) + " &8| &7thanh tim: &f" + T.so(pl.mauToiDa(p)) + "/2048 &8| &7bội số tu vi: &fx" + T.soLon(pl.luat.boi(n))); l.add("&7Phòng ngự: &9" + T.so(c.phongNgu()) + "% &7(trần 99.9%) &8| &7giảm nhận từ hộ thân, đan: &fx" + T.heSo(HoThan.nhanNhan(n)) + " &8| &7hộ thể: &f" + (n.hoTheDen > System.currentTimeMillis() ? T.so(n.hoTheGiam * 100) + "%" : "không"));
        l.add("&7Đòn tay: &f(1 + quyền kình " + T.so(CanBang.quyenKinh(n)) + " + đồ " + T.so(tb.satThuong()) + ") x " + T.heSo(c.satThuong()) + " x " + T.heSo(HoThan.nhanCanChien(n)) + " = &e" + T.soLon(dam)); l.add("&7Chiêu: hệ số &b" + T.heSo(chieu) + " &7(nhân với sát thương gốc của từng chiêu)"); l.add("&7Xuyên giáp cùng cảnh giới: &f" + T.so(CanBang.xuyenGiap(n, 0)) + "% &8| &7hơn 1 cảnh giới: &f" + T.so(CanBang.xuyenGiap(n, 1)) + "%, áp chế x" + T.heSo(CanBang.apChe(1)));
        l.add("&7Số đấm hạ quái thường 20 máu: &f" + (int) Math.ceil(20 / Math.max(0.01, dam)));
        for (int g = Math.max(1, n.canhGioi - 1); g <= Math.max(1, n.canhGioi); g++) { double hp = pl.luat.hpChuan(g, n.tang); double pn = pl.luat.ds.get(g - 1).pn() + pl.luat.ds.get(g - 1).pnTang() * n.tang; int lech = Math.max(0, n.canhGioi - g); double x = dam * CanBang.apChe(lech) * (1 - CanBang.sauXuyen(Luat.tiemCan(pn), n, lech) / 100); l.add("&7Tu sĩ " + pl.luat.ds.get(g - 1).mau() + pl.luat.ds.get(g - 1).ten() + " " + n.tang + " &7trơn: máu &c" + T.soLon(hp) + "&7, PN &9" + T.so(pn) + "%&7, mỗi đấm &e" + T.soLon(x) + " &7→ &f" + T.so(Math.ceil(hp / Math.max(1e-9, x))) + " đấm"); }
        if (p.getTargetEntity(20) instanceof LivingEntity e) l.add("&7Đang nhìn &f" + e.getName() + "&7: máu thực &c" + T.soLon(pl.mauThucToiDa(e) * e.getHealth() / Math.max(1, pl.mauToiDa2(e))) + " &8| &7phe " + PhePhai.cua(pl, e).nhan());
        if (!n.buff.isEmpty()) l.add("&7Dược lực: &a" + String.join(", ", n.buff.keySet()) + " &8| &7đan độc &5" + T.so(n.danDoc));
    }
    private static void chieu(TuTienPlugin pl, NguoiChoi n, List<String> l, Player p) {
        l.addAll(pl.batTat.thongKe(n)); l.add("&7Đang tắt: &c" + (n.chieuTat.isEmpty() ? "không có" : String.join(", ", n.chieuTat))); l.add("&7Tầm pháp thuật: &f" + T.so(CanBang.tamPhep(n)) + " ô &8| &7thần thông: &f" + T.so(CanBang.tamThan(n)) + " ô");
        l.add("&7Thời gian: pháp bảo &f" + T.so(CanBang.phapBao(n, 1)) + "s&7, phụ trợ &f" + T.so(CanBang.phuTro(n, 1)) + "s&7, bảo hộ &f" + T.so(CanBang.baoHo(n, 1)) + "s"); long gio = System.currentTimeMillis(); for (HieuLuc.Muc x : pl.hieuLuc.cua(p.getUniqueId())) l.add("&8- &7đang chạy: " + x.ten + " &fcòn " + Math.max(0, (x.den - gio) / 1000) + "s" + (x.giam > 0 ? " &7giảm " + T.so(x.giam * 100) + "%" : ""));
    }
    private static void phe(NguoiChoi n, List<String> l) {
        l.add("&7Phe: " + PhePhai.cua(n).nhan() + " &8| &7công đức &b" + n.congDuc + " &8| &7sát khí &4" + n.satKhi + " &8| &7nghiệp lực &c" + n.nghiepLuc); int mo = 0, tong = 0; for (PhapKhi.Loai x : PhapKhi.Loai.values()) if (x != PhapKhi.Loai.PHE_KIM_TRUNG_THUONG) { tong++; if (LuyenKhiMenu.daMo(n, x)) mo++; } l.add("&7Công thức pháp khí đã mở: &a" + mo + "&7/" + tong);
        for (BoCongPhap b : BoCongPhap.values()) if (b.co(n)) l.add(PhePhai.cua(b).nhan() + " " + b.mau + b.ten + "&7: &f" + String.join(", ", LuyenKhiMenu.congThuc(b).stream().map(x -> x.ten).toList())); n.csHoThan.dem.forEach((b, k) -> l.add("&7Bộ hộ thân " + b.mau() + b.ten + " &f" + k + "/6"));
    }
}
