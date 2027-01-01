package vn.devducthangtech.tutien;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Một dòng trong bảng rơi: mã vật phẩm, tỉ lệ %, số lượng. Dùng chung cho yêu thú theo biome, tán tu và bí cảnh. */
record DoRoi(String ma, double tiLe, int tu, int den, Set<String> biome) {
    private static final Random R = new Random();

    /** Đọc danh sách {vat-pham, ti-le, sl, chi-biome}. Mã sai thì bỏ qua và báo log, không làm hỏng cả file. */
    static List<DoRoi> doc(TuTienPlugin pl, List<Map<?, ?>> ds, String noi) {
        List<DoRoi> kq = new ArrayList<>();
        for (Map<?, ?> m : ds) {
            String[] sl = String.valueOf(m.containsKey("sl") ? m.get("sl") : "1").split("-");
            try {
                int a = Integer.parseInt(sl[0].trim()), b = sl.length > 1 ? Integer.parseInt(sl[1].trim()) : a;
                them(pl, kq, new DoRoi(String.valueOf(m.get("vat-pham")).toUpperCase(Locale.ROOT), Double.parseDouble(String.valueOf(m.get("ti-le"))), a, Math.max(a, b), chuoi(m.get("chi-biome"))), noi);
            } catch (NumberFormatException e) { pl.getLogger().warning(noi + ": dòng rơi đồ sai số: " + m); }
        }
        return kq;
    }
    /** Đọc dạng gọn "MA:tỉ lệ". */
    static List<DoRoi> docGon(TuTienPlugin pl, Object o, String noi) {
        List<DoRoi> kq = new ArrayList<>();
        if (o instanceof List<?> l) for (Object x : l) {
            String s = String.valueOf(x); int i = s.lastIndexOf(':');
            try { them(pl, kq, new DoRoi(s.substring(0, i).toUpperCase(Locale.ROOT), Double.parseDouble(s.substring(i + 1)), 1, 1, Set.of()), noi); }
            catch (RuntimeException e) { pl.getLogger().warning(noi + ": dòng rơi đồ sai: " + s); }
        }
        return kq;
    }
    private static void them(TuTienPlugin pl, List<DoRoi> ds, DoRoi d, String noi) {
        if (tao(pl, d.ma, 1) == null) pl.getLogger().warning(noi + ": không có vật phẩm " + d.ma); else ds.add(d);
    }
    static Set<String> chuoi(Object o) {
        Set<String> kq = new HashSet<>();
        if (o instanceof List<?> l) for (Object x : l) kq.add(String.valueOf(x).toUpperCase(Locale.ROOT));
        return kq;
    }

    /** Dựng vật phẩm từ mã: vật phẩm tu tiên, pháp khí, bí tịch, pháp bảo cố định hoặc ngẫu nhiên theo khoảng phẩm. */
    static ItemStack tao(TuTienPlugin pl, String ma, int sl) {
        VatPham v = VatPham.tim(ma); if (v != null) return v.tao(Math.max(1, Math.min(64, sl)));
        try { return PhapKhi.tao(PhapKhi.Loai.valueOf(ma)); } catch (IllegalArgumentException ignored) {}
        if (ma.startsWith("BI_TICH_")) return BiTich.taoTuMa(ma.substring(8));
        String[] p = ma.split(":");
        try {
            if (p[0].equals("VAN_HON_PHIEN") && p.length == 1) return PhaBao.tao(PhaBao.Loai.VAN_HON_PHIEN, PhaBao.Pham.quay(R, PhaBao.Pham.CUC));
            if (p.length == 3) {
                PhaBao.Pham a = PhaBao.Pham.valueOf(p[1]), b = PhaBao.Pham.valueOf(p[2]);
                PhaBao.Loai l = p[0].equals("PHAP_BAO") ? PhaBao.thuong(R) : PhaBao.Loai.valueOf(p[0]);
                return PhaBao.tao(l, PhaBao.Pham.quay(R, a, b));
            }
        } catch (IllegalArgumentException e) { return null; }
        return PhaBao.tim(ma);
    }

    boolean hop(String bio) { return biome.isEmpty() || biome.contains(bio); }
    ItemStack quay(TuTienPlugin pl) { return ThreadLocalRandom.current().nextDouble(100) < tiLe ? tao(pl, ma, ThreadLocalRandom.current().nextInt(tu, den + 1)) : null; }
    static void roi(TuTienPlugin pl, Location l, List<DoRoi> ds, String bio) {
        for (DoRoi d : ds) { if (!d.hop(bio)) continue; ItemStack i = d.quay(pl); if (i != null) l.getWorld().dropItemNaturally(l, i); }
    }
}
