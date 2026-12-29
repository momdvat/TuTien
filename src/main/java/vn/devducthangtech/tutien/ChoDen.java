package vn.devducthangtech.tutien;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.*;
import java.util.*;

/** Chợ đen: hàng đổi theo kỳ, chung kho toàn server, khởi động lại không làm đầy kho. */
final class ChoDen {
    record Hang(String vatPham, long gia, long giaGoc, String tien, int kho) {}
    private final TuTienPlugin pl; private final File f; private long ky = -1; private List<Hang> ds = List.of(); private int[] daBan = {};
    private long lanEp = 0;

    ChoDen(TuTienPlugin pl) {
        this.pl = pl; f = new File(pl.getDataFolder(), "choden.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        lamMoi();
        if (y.getLong("ky", -2) == ky) {
            List<Integer> l = y.getIntegerList("da-ban");
            for (int i = 0; i < daBan.length && i < l.size(); i++) daBan[i] = l.get(i);
        }
    }
    private long doDai() { return Math.max(1, pl.getConfig().getLong("cho-den.doi-hang-phut", 60)) * 60000; }
    long conPhut() { return (doDai() - System.currentTimeMillis() % doDai()) / 60000 + 1; }

    boolean lamMoi() {
        long k = System.currentTimeMillis() / doDai();
        if (k == ky) return false;
        boolean dau = ky < 0; ky = k;
        ds = chon(pl.getConfig().getMapList("cho-den.hang"), pl.getConfig().getInt("cho-den.so-mon", 7), new Random(k * 7919 + 13 + lanEp * 104729));
        daBan = new int[ds.size()];
        return !dau;
    }
    void taiLai() { ky = -1; lamMoi(); }
    void epLamMoi() {
        lanEp++;
        ky = -1;
        lamMoi();
        luu();
    }

    static List<Hang> chon(List<Map<?, ?>> goc, int so, Random r) {
        List<Map<?, ?>> con = new ArrayList<>(goc); List<Hang> kq = new ArrayList<>();
        while (kq.size() < so && !con.isEmpty()) {
            double tong = 0; for (Map<?, ?> m : con) tong += so(m, "trong-so", 1);
            double x = r.nextDouble() * tong; int i = 0;
            while (i < con.size() - 1 && (x -= so(con.get(i), "trong-so", 1)) >= 0) i++;
            Map<?, ?> m = con.remove(i);
            long a = so(m, "gia-tu", 1), b = Math.max(a, so(m, "gia-den", a));
            long giaGoc = so(m, "gia-goc", (a + b) / 2);
            long gia = a + (long) (r.nextDouble() * (b - a + 1));
            kq.add(new Hang(String.valueOf(m.get("vat-pham")), gia, giaGoc, String.valueOf(m.get("tien")), (int) so(m, "kho", 1)));
        }
        return kq;
    }
    static long so(Map<?, ?> m, String k, long d) { return m.get(k) instanceof Number n ? n.longValue() : d; }

    List<Hang> hang() { lamMoi(); return ds; }
    int con(int i) { return Math.max(0, ds.get(i).kho - daBan[i]); }
    boolean moCua(Player p) { long t = p.getWorld().getTime(); return !pl.getConfig().getBoolean("cho-den.chi-mo-ban-dem") || t >= 13000 && t < 23000; }

    /** true nếu mua được. */
    boolean mua(Player p, int i, long kyLucMo) {
        if (kyLucMo != ky || lamMoi()) { p.closeInventory(); T.gui(p, "&cChợ đen vừa đổi hàng, mở lại đi."); return false; }
        if (con(i) <= 0) { T.gui(p, "&cMón này bị người khác hốt hết rồi."); return false; }
        Hang h = ds.get(i);
        if (!pl.giaoDich(p, h.vatPham, 1, h.gia, h.tien)) return false;
        daBan[i]++;
        luu();
        return true;
    }
    private void luu() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("ky", ky);
        y.set("da-ban", Arrays.stream(daBan).boxed().toList());
        try { y.save(f); } catch (IOException e) { pl.getLogger().warning("Không lưu được choden.yml: " + e.getMessage()); }
    }
    long ky() { return ky; }
}
