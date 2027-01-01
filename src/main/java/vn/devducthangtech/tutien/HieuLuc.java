package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;
import java.util.*;

/** Hiệu lực đang chạy trên người (hộ thể, phụ trợ, pháp bảo): thanh đếm ngược, vòng sáng suốt thời gian tồn tại và báo khi hết hạn. */
final class HieuLuc {
    enum Loai { BAO_HO, PHU_TRO, PHAP_BAO }
    private static final int THANH_MAX = 3;
    static final class Muc { String ma, ten, hat; Loai loai; long dau, den; int rgb; double giam; BossBar thanh; Runnable khiHet; }

    private final TuTienPlugin pl; private final Map<UUID, LinkedHashMap<String, Muc>> ds = new HashMap<>(); private int nhip;
    HieuLuc(TuTienPlugin pl) { this.pl = pl; Bukkit.getScheduler().runTaskTimer(pl, this::ve, 6, 6); }

    Collection<Muc> cua(UUID id) { Map<String, Muc> m = ds.get(id); return m == null ? List.of() : m.values(); }
    boolean con(UUID id, String ma) { Map<String, Muc> m = ds.get(id); Muc x = m == null ? null : m.get(ma); return x != null && x.den > System.currentTimeMillis(); }

    void dat(Player p, String ma, String ten, Loai loai, double giay, int rgb, String hat, Runnable khiHet) {
        long gio = System.currentTimeMillis(); LinkedHashMap<String, Muc> m = ds.computeIfAbsent(p.getUniqueId(), k -> new LinkedHashMap<>());
        Muc x = m.computeIfAbsent(ma, k -> new Muc()); x.ma = ma; x.ten = ten; x.loai = loai; x.rgb = rgb; x.hat = hat; x.dau = gio; x.den = gio + Math.round(giay * 1000); x.khiHet = khiHet; x.giam = 0; thanh(p, m);
    }
    /** Lớp hộ thể giảm giam (0..1) sát thương trong giay giây. Nhiều lớp thì ăn lớp dày nhất còn hạn, không cộng dồn. */
    void hoThe(Player p, NguoiChoi n, String ma, String ten, double giam, double giay, int rgb, String hat) { dat(p, ma, ten, Loai.BAO_HO, giay, rgb, hat, null); ds.get(p.getUniqueId()).get(ma).giam = giam; tinhHoThe(p, n); }
    private void tinhHoThe(Player p, NguoiChoi n) { long gio = System.currentTimeMillis(), den = 0; double g = 0; for (Muc x : cua(p.getUniqueId())) if (x.giam > 0 && x.den > gio) { g = Math.max(g, x.giam); den = Math.max(den, x.den); } if (den > 0) { n.hoTheGiam = g; n.hoTheDen = den; } }

    void go(Player p, String ma) { Map<String, Muc> m = ds.get(p.getUniqueId()); Muc x = m == null ? null : m.remove(ma); if (x != null) { if (x.thanh != null) x.thanh.removeAll(); if (x.khiHet != null) x.khiHet.run(); if (x.giam > 0) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n != null) { n.hoTheDen = 0; tinhHoThe(p, n); } } } }
    void xoa(UUID id) { Map<String, Muc> m = ds.remove(id); if (m != null) for (Muc x : m.values()) { if (x.thanh != null) x.thanh.removeAll(); if (x.khiHet != null) x.khiHet.run(); } }
    void tatHet() { for (UUID id : new ArrayList<>(ds.keySet())) xoa(id); }

    void giay() {
        long gio = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id); NguoiChoi n = pl.kho.lay(id); if (p == null || n == null || p.isDead()) { xoa(id); continue; }
            LinkedHashMap<String, Muc> m = ds.get(id); boolean vo = false;
            for (Muc x : new ArrayList<>(m.values())) {
                boolean biPha = x.giam > 0 && n.hoTheDen <= gio && x.den > gio; if (x.den > gio && !biPha) continue; // hộ thể có thể bị chiêu phá thuẫn đánh vỡ trước hạn
                m.remove(x.ma); if (x.thanh != null) x.thanh.removeAll(); if (x.khiHet != null) x.khiHet.run(); vo |= x.giam > 0;
                pl.thanhNho(p, biPha ? "&c✖ " + x.ten + " đã bị đánh vỡ!" : "&7✧ " + x.ten + " &7đã tan."); p.playSound(p.getLocation(), biPha ? "block.glass.break" : "block.beacon.deactivate", 0.6f, 1.3f);
            }
            if (vo) tinhHoThe(p, n); if (m.isEmpty()) ds.remove(id); else thanh(p, m);
        }
    }
    private void thanh(Player p, Map<String, Muc> m) {
        long gio = System.currentTimeMillis(); int c = 0; boolean bat = CanBang.co("thoi-gian-chieu.hien-thanh", true);
        for (Muc x : m.values()) {
            if (!bat || c++ >= THANH_MAX) { if (x.thanh != null) { x.thanh.removeAll(); x.thanh = null; } continue; }
            if (x.thanh == null) { x.thanh = Bukkit.createBossBar("", x.loai == Loai.BAO_HO ? BarColor.YELLOW : x.loai == Loai.PHU_TRO ? BarColor.GREEN : BarColor.PURPLE, BarStyle.SOLID); x.thanh.addPlayer(p); }
            x.thanh.setTitle(T.c((x.loai == Loai.BAO_HO ? "&e🛡 " : x.loai == Loai.PHU_TRO ? "&a✦ " : "&d❖ ") + x.ten + " &f" + Math.max(0, (x.den - gio + 999) / 1000) + "s" + (x.giam > 0 ? " &7(-" + T.so(x.giam * 100) + "%)" : "")));
            x.thanh.setProgress(Math.max(0, Math.min(1, (x.den - gio) / (double) Math.max(1, x.den - x.dau))));
        }
    }
    /** Vòng sáng quanh người: hai vòng chéo ngược chiều, đủ thấy từ xa mà mỗi người chỉ tốn khoảng 20 hạt mỗi nhịp. */
    private void ve() {
        nhip++; long gio = System.currentTimeMillis();
        for (Map.Entry<UUID, LinkedHashMap<String, Muc>> e : ds.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey()); if (p == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) continue; int lop = 0;
            for (Muc x : e.getValue().values()) {
                if (x.loai == Loai.PHU_TRO && nhip % 3 != 0 || x.den <= gio || lop >= 3) continue; double R = 1.25 + lop * 0.3; Location l = p.getLocation(); lop++;
                int k = x.loai == Loai.PHU_TRO ? 5 : 9;
                for (int i = 0; i < k; i++) {
                    double a = nhip * 0.35 + i * Math.PI * 2 / k, y = x.loai == Loai.PHU_TRO ? 0.15 : 1.0 + 0.75 * Math.sin(a + nhip * 0.12);
                    HieuUng.hatMau(l.clone().add(Math.cos(a) * R, y, Math.sin(a) * R), x.rgb >> 16 & 255, x.rgb >> 8 & 255, x.rgb & 255, 1.1f, 1, 0, 0, 0);
                    if (x.loai != Loai.PHU_TRO) HieuUng.hatMau(l.clone().add(Math.cos(-a) * R, 1.0 - 0.75 * Math.sin(-a + nhip * 0.12), Math.sin(-a) * R), 255, 255, 235, 0.8f, 1, 0, 0, 0);
                }
                if (x.hat != null) HieuUng.hat(l.add(0, 1, 0), x.hat, 1, 0.6, 0.8, 0.6, 0.01);
            }
        }
    }
}
