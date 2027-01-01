package vn.devducthangtech.tutien;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import java.util.List;

/** Bộ số chung v1.24.0: xuyên giáp, áp chế, tầm xa và thời gian chiêu. Mọi nơi hỏi ở đây nên chỉ phải chỉnh một chỗ trong config. */
final class CanBang {
    private static ConfigurationSection cf;
    private CanBang() {}
    static void nap(ConfigurationSection c) { cf = c; }
    static double so(String k, double md) { return cf == null ? md : cf.getDouble(k, md); }
    static boolean co(String k, boolean md) { return cf == null ? md : cf.getBoolean(k, md); }
    private static double theoCg(String k, int cg, double... md) {
        List<Double> l = cf == null ? List.of() : cf.getDoubleList(k); int i = Math.max(0, cg - 1);
        return l.isEmpty() ? md[Math.min(i, md.length - 1)] : l.get(Math.min(i, l.size() - 1));
    }
    private static int cg(NguoiChoi n) { return n == null ? 1 : Math.max(1, UyAp.canhGioiThuc(n)); }

    // ---------- sát thương ----------
    /** Quyền kình: cộng vào sát thương gốc của mỗi cú đánh thường, để tay không ở cảnh giới cao không còn chỉ là 1 điểm của Minecraft. */
    static double quyenKinh(NguoiChoi n) { return n == null || n.canhGioi < 1 ? 0 : Math.max(0, theoCg("chien-dau.quyen-kinh", cg(n), 0.8, 1.5, 2.5, 3.0, 3.5)); }
    /** % phòng ngự bị bỏ qua: theo cảnh giới người đánh, cộng thêm cho mỗi đại cảnh giới cao hơn. */
    static double xuyenGiap(NguoiChoi cong, int chenh) {
        return Math.max(0, Math.min(95, theoCg("chien-dau.xuyen-giap", cg(cong), 10, 25, 45, 55, 65) + so("chien-dau.xuyen-giap-moi-canh-gioi", 30) * Math.max(0, chenh)));
    }
    static double sauXuyen(double pn, NguoiChoi cong, int chenh) { return pn * (1 - xuyenGiap(cong, chenh) / 100); }
    static double apChe(int chenh) { return chenh <= 0 ? 1 : Math.min(4, 1 + Math.max(0, so("chien-dau.ap-che-moi-canh-gioi", 0.35)) * chenh); }
    /** Phần sát thương tối thiểu luôn lọt qua mọi lớp giảm cộng lại. */
    static double san(int chenh) { return Math.max(0, Math.min(0.8, so("chien-dau.san-sat-thuong", 0.10) + 0.15 * Math.max(0, chenh))); }

    // ---------- tầm xa ----------
    private static double noi(String k, NguoiChoi n, double[][] md) {
        int i = Math.min(md.length, cg(n)) - 1; double a = md[i][0], b = md[i][1]; List<Double> l = cf == null ? List.of() : cf.getDoubleList("tam-xa." + k + "." + Luat.bac(i + 1)); if (l.size() >= 2) { a = l.get(0); b = l.get(1); }
        return Math.max(8, Math.min(256, a + (b - a) * (Math.max(1, Math.min(9, n == null ? 1 : n.tang)) - 1) / 8.0));
    }
    private static final double[][] PHEP = {{45, 70}, {80, 120}, {120, 140}}, THAN = {{70, 110}, {120, 180}, {180, 180}};
    static double tamPhep(NguoiChoi n) { return noi("phap-thuat", n, PHEP); }
    static double tamThan(NguoiChoi n) { return noi("than-thong", n, THAN); }
    /** Rút ngắn tầm ngắm tới mép vùng đã tải, không bao giờ ép server tải chunk. */
    static double trongTai(Location m, Vector h, double xa) {
        World w = m.getWorld(); double d = 0;
        while (d < xa) { double k = Math.min(xa, d + 8); int x = (int) Math.floor(m.getX() + h.getX() * k) >> 4, z = (int) Math.floor(m.getZ() + h.getZ() * k) >> 4; if (!w.isChunkLoaded(x, z)) return Math.max(4, d); d = k; }
        return xa;
    }
    static double tamPhep(TuTienPlugin pl, Player p) { return trongTai(p.getEyeLocation(), p.getEyeLocation().getDirection(), tamPhep(pl.kho.lay(p.getUniqueId()))); }
    static double tamThan(TuTienPlugin pl, Player p) { return trongTai(p.getEyeLocation(), p.getEyeLocation().getDirection(), tamThan(pl.kho.lay(p.getUniqueId()))); }
    /** Bán kính quét tia: nở dần theo tầm để bắn xa không trượt vì lệch nửa độ. */
    static double beRong(double goc, double xa) { return goc + Math.min(1.6, xa / 90); }

    // ---------- thời gian chiêu (giây) ----------
    private static double giay(String k, NguoiChoi n, double cap, double tran, double... md) { return Math.min(tran, theoCg("thoi-gian-chieu." + k, cg(n), md) * (1 + 0.04 * Math.max(0, cap - 1))); }
    static double baoHo(NguoiChoi n, double cap) { return giay("bao-ho", n, cap, 120, 25, 40, 60, 75, 90); }
    static double phuTro(NguoiChoi n, double cap) { return giay("phu-tro", n, cap, 180, 30, 60, 80, 100, 120); }
    /** pham 0..n: phẩm chất, tế luyện càng cao càng lâu. */
    static double phapBao(NguoiChoi n, double pham) { return giay("phap-bao", n, pham, 90, 20, 30, 40, 50, 60); }
}
