package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import java.util.*;
import java.util.function.BiPredicate;

/**
 * Phá khối THẬT (v1.25.0), dùng chung cho đại trận và các chiêu lớn. Hố được tính sẵn thành danh sách tọa độ rồi phá dần mỗi tick
 * theo hạn mức số khối và hạn mức mili giây, nên không bao giờ dồn vào một tick. Chunk chưa tải thì bỏ qua, không ép tải.
 * Mỗi khối đều hỏi plugin bảo vệ đất trước khi phá; khối có ruột (rương, lò, biển...) luôn được chừa lại để không ai mất đồ.
 */
final class PhaDiaHinh {
    private static final double PI2 = Math.PI * 2;
    private static final int TRAN_HANG = 400_000, TRAN_MANH = 160;

    /** Một vụ phá: danh sách khối xếp từ tâm nổ ra ngoài. */
    private static final class Viec {
        Player p; World w; double x, y, z; int[] o; int n, i, moiTick, manh; boolean roi; double tiLeManh;
        void them(int a, int b, int c, int matDat) { if (n + 4 > o.length) o = Arrays.copyOf(o, o.length * 2); o[n++] = a; o[n++] = b; o[n++] = c; o[n++] = matDat; }
        int conLai() { return (o.length - i) / 4; }
    }
    private record Manh(FallingBlock f, int het) {}

    private final TuTienPlugin pl; private final Random r = new Random();
    private final List<Viec> hang = new ArrayList<>(); private final ArrayDeque<Manh> manh = new ArrayDeque<>();
    private final List<BiPredicate<Player, Block>> boLoc = new ArrayList<>();
    private BukkitTask task; private int nhip, daPha;
    PhaDiaHinh(TuTienPlugin pl) { this.pl = pl; }

    /** Điểm móc cho plugin chia đất sau này: trả về false thì khối đó không bị phá. */
    void themBoLoc(BiPredicate<Player, Block> f) { boLoc.add(f); }
    private double so(String k, double md) { return pl.getConfig().getDouble("sieu-pham.pha-khoi." + k, md); }
    boolean bat(World w) {
        if (!pl.getConfig().getBoolean("sieu-pham.pha-khoi.bat", true)) return false;
        List<String> cam = pl.getConfig().contains("sieu-pham.pha-khoi.the-gioi-cam") ? pl.getConfig().getStringList("sieu-pham.pha-khoi.the-gioi-cam") : List.of("trieu_khong_gian", "tutien_bi_canh");
        return !cam.contains(w.getName());
    }

    // ==================== mặt đất ====================
    private static boolean cay(Material m) { return Tag.LOGS.isTagged(m) || Tag.LEAVES.isTagged(m); }
    /** Y của khối đất trên cùng (bỏ qua cây). Nơi có trần như Nether hoặc đang ở trong hang thì dò xuống từ quanh yGoc. Chunk chưa tải trả về MIN_VALUE. */
    static int matDat(World w, int x, int z, int yGoc) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return Integer.MIN_VALUE;
        int day = w.getMinHeight(), y;
        if (w.hasCeiling()) {
            y = Math.min(w.getMaxHeight() - 1, yGoc + 20); while (y > day && !w.getBlockAt(x, y, z).isPassable()) y--;
            while (y > day && w.getBlockAt(x, y, z).isPassable()) y--; return y;
        }
        y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        for (int i = 0; i < 40 && y > day; i++, y--) { Block b = w.getBlockAt(x, y, z); if (!b.isPassable() && !cay(b.getType())) break; }
        return y;
    }

    // ==================== tạo hố ====================
    /**
     * Hố va chạm hình phễu.
     * @param bk      bán kính miệng hố
     * @param sau     độ sâu ở giữa, tính từ mặt đất
     * @param loiBk   bán kính phần lõi khoét sâu thêm (0 = không có)
     * @param loiSau  độ sâu phần lõi
     * @param nut     số đường nứt tỏa ra, dài nutMin..nutMax
     */
    void ho(Player p, Location tam, double bk, double sau, double loiBk, double loiSau, int nut, double nutMin, double nutMax, int moiTick, int maxSau, boolean roi) {
        World w = tam.getWorld(); if (!bat(w) || pl.khongGian.trongVungBaoVe(tam)) return;
        Viec v = new Viec(); v.p = p; v.w = w; v.x = tam.getX(); v.y = tam.getY(); v.z = tam.getZ(); v.o = new int[4096]; v.moiTick = Math.max(20, moiTick); v.roi = roi; v.tiLeManh = Math.max(0, Math.min(1, so("ti-le-manh-bay", 0.05)));
        int cx = tam.getBlockX(), cz = tam.getBlockZ(), gy = tam.getBlockY(), R = (int) Math.ceil(bk + 1), day = w.getMinHeight() + (int) Math.max(1, so("giu-day", 5));
        double p1 = r.nextDouble() * PI2, p2 = r.nextDouble() * PI2;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            double a = Math.atan2(dz, dx), mep = bk * (1 + 0.07 * Math.sin(a * 5 + p1) + 0.05 * Math.sin(a * 9 + p2)), d = Math.hypot(dx, dz); if (d > mep) continue; // miệng hố lồi lõm tự nhiên
            double s = sau * Math.pow(1 - d / mep * d / mep, 0.8) + r.nextDouble() * 1.4; if (d <= loiBk) s = Math.max(s, loiSau * (1 - 0.25 * d / Math.max(1, loiBk)));
            cot(v, cx + dx, cz + dz, gy, Math.min(s, maxSau), day, true);
        }
        for (int i = 0; i < nut; i++) { // đường nứt ngoằn ngoèo, càng xa càng hẹp và nông
            double a = (i + r.nextDouble() * 0.7) * PI2 / nut, dai = nutMin + r.nextDouble() * Math.max(0, nutMax - nutMin), x = cx + 0.5 + Math.cos(a) * bk * 0.85, z = cz + 0.5 + Math.sin(a) * bk * 0.85; Set<Long> da = new HashSet<>();
            for (double k = 0; k < dai; k += 0.7) {
                a += (r.nextDouble() - 0.5) * 0.45; x += Math.cos(a) * 0.7; z += Math.sin(a) * 0.7; double con = 1 - k / dai, rong = 0.4 + 1.3 * con;
                for (double e = -rong; e <= rong; e += 0.8) { int bx = (int) Math.floor(x - Math.sin(a) * e), bz = (int) Math.floor(z + Math.cos(a) * e); if (da.add((long) bx << 32 | bz & 0xffffffffL)) cot(v, bx, bz, gy, Math.min(maxSau, 1.5 + sau * 0.35 * con * (1 - Math.abs(e) / (rong + 1))), day, false); }
            }
        }
        xep(v);
    }
    /** Xếp cả cột đất từ mặt xuống đáy hố; trongHo thì dọn luôn cây cối mọc phía trên. */
    private void cot(Viec v, int x, int z, int gy, double sau, int day, boolean trongHo) {
        int m = matDat(v.w, x, z, gy); if (m == Integer.MIN_VALUE || Math.abs(m - gy) > 60) return;
        int tren = m + 1; if (trongHo && !v.w.hasCeiling()) tren = Math.max(tren, Math.min(m + 32, v.w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING)));
        for (int y = tren; y > m - sau && y >= day; y--) v.them(x, y, z, m);
    }
    private void xep(Viec v) {
        int n = v.n / 4; if (n == 0) return; int dang = 0; for (Viec x : hang) dang += x.conLai(); if (dang + n > TRAN_HANG) { pl.getLogger().warning("Hàng đợi phá khối đã đầy, bỏ qua một hố " + n + " khối."); return; }
        // xếp từ điểm nổ ra ngoài, thêm chút ngẫu nhiên cho vách hố không lộ hình cầu; khóa = khoảng cách, 32 bit thấp = vị trí
        long[] k = new long[n]; for (int i = 0; i < n; i++) { double a = v.o[i * 4] + 0.5 - v.x, b = (v.o[i * 4 + 1] - v.y) * 0.8, c = v.o[i * 4 + 2] + 0.5 - v.z; k[i] = (long) ((Math.sqrt(a * a + b * b + c * c) + r.nextDouble() * 2) * 1000) << 32 | i; }
        Arrays.sort(k); int[] moi = new int[n * 4]; for (int i = 0; i < n; i++) System.arraycopy(v.o, (int) k[i] * 4, moi, i * 4, 4);
        v.o = moi; v.n = moi.length; hang.add(v); if (task == null) task = Bukkit.getScheduler().runTaskTimer(pl, this::chay, 1L, 1L);
    }

    // ==================== phá dần ====================
    private void chay() {
        nhip++; while (!manh.isEmpty() && manh.peek().het <= nhip) manh.poll().f.remove();
        long han = System.nanoTime() + (long) (Math.max(1, Math.min(40, so("ms-moi-tick", 12))) * 1e6); int tong = (int) Math.max(50, so("toi-da-moi-tick", 900));
        int[] con = new int[hang.size()]; for (int i = 0; i < con.length; i++) con[i] = hang.get(i).moiTick;
        boolean lam = true; while (lam && tong > 0 && System.nanoTime() < han) { // chia đều: mỗi hố một mẻ nhỏ rồi sang hố kế
            lam = false; for (int h = 0; h < con.length; h++) { Viec v = hang.get(h); int me = Math.min(25, Math.min(con[h], tong)); if (me <= 0 || v.i >= v.o.length) continue; int da = me(v, me, han); con[h] -= Math.max(1, da); tong -= da; lam = true; }
        }
        hang.removeIf(v -> v.i >= v.o.length || !v.p.isOnline()); // người ra chiêu đã thoát thì không còn ai để hỏi quyền
        if (hang.isEmpty() && manh.isEmpty() && task != null) { task.cancel(); task = null; }
    }
    private int me(Viec v, int toiDa, long han) {
        int da = 0, xem = 0; while (da < toiDa && v.i < v.o.length) { if ((++xem & 31) == 0 && System.nanoTime() > han) break; int i = v.i; v.i += 4; if (pha(v, v.o[i], v.o[i + 1], v.o[i + 2], v.o[i + 3])) da++; } return da;
    }
    private boolean duoc(Player p, Block b) {
        Material m = b.getType(); if (!PhapThien.coThePha(m)) return false;
        if (!b.isLiquid() && b.getState(false) instanceof TileState || pl.khongGian.trongVungBaoVe(b.getLocation()) || pl.linhDuoc.tai(b) != null || pl.linhDuoc.tai(b.getRelative(0, 1, 0)) != null) return false;
        for (BiPredicate<Player, Block> f : boLoc) if (!f.test(p, b)) return false;
        return pl.phapThien.duocPha(p, b);
    }
    private boolean pha(Viec v, int x, int y, int z, int mat) {
        if (!v.w.isChunkLoaded(x >> 4, z >> 4)) return false; Block b = v.w.getBlockAt(x, y, z); if (b.isEmpty() || !duoc(v.p, b)) return false;
        boolean dac = b.getType().isOccluding(); BlockData bd = dac && y >= mat - 3 ? b.getBlockData() : null;
        if (v.roi) b.breakNaturally(); else b.setType(Material.AIR, false); daPha++;
        if (bd != null && manh.size() < TRAN_MANH && v.manh < 60 && r.nextDouble() < v.tiLeManh) { v.manh++; bay(v, x, y, z, bd); }
        return true;
    }
    /** Mảnh đất đá văng ra ngoài: không đặt lại khối, không rơi đồ, tự mất sau 4 giây. */
    private void bay(Viec v, int x, int y, int z, BlockData bd) {
        Vector h = new Vector(x + 0.5 - v.x, 0, z + 0.5 - v.z); h = h.lengthSquared() < 0.3 ? new Vector(r.nextDouble() - 0.5, 0, r.nextDouble() - 0.5) : h.normalize();
        FallingBlock f = v.w.spawnFallingBlock(new Location(v.w, x + 0.5, Math.max(y, v.y) + 1.2, z + 0.5), bd);
        f.setDropItem(false); f.setCancelDrop(true); f.setHurtEntities(false); f.setPersistent(false); f.setVelocity(h.multiply(0.35 + r.nextDouble() * 0.75).setY(0.7 + r.nextDouble() * 0.9)); manh.add(new Manh(f, nhip + 80));
    }

    // ==================== nối vào chiêu ====================
    /** Cỡ hố mặc định {bán kính, độ sâu, số vết nứt, số hố}. Số hố > 1: chiêu lấy chính mình làm tâm nên hố rải quanh, chừa chỗ đứng của chủ nhân. */
    private static double[] macDinh(SieuPham.Kieu k) {
        return switch (k) {
            case CHU_THIEN -> new double[]{14, 12, 6, 1}; case NGU_HANH -> new double[]{15, 10, 5, 1}; case BAN_CO -> new double[]{10, 9, 8, 1}; case TRAN_AP -> new double[]{14, 6, 6, 1}; case THIEN_MON -> new double[]{10, 12, 6, 1};
            case THIEN_PHAT -> new double[]{6, 5, 4, 1}; case PHUONG_HOANG -> new double[]{7, 5, 4, 1}; case THAN_LOI -> new double[]{8, 8, 5, 1}; case THAN_AN -> new double[]{7, 4, 4, 1};
            case VAN_HON -> new double[]{4, 3, 3, 6}; case TRU_TIEN_ANH -> new double[]{4, 5, 3, 8}; case VAN_KIEM_HAP -> new double[]{3, 4, 2, 8}; case LOI_DINH -> new double[]{4, 4, 3, 8};
            default -> null;
        };
    }
    /** Gọi ở nhịp chạm đất đầu tiên của chiêu. u = 0 là bản Luyện Khí (hố còn 60%), 1 là đủ cỡ. */
    void theoChieu(Player p, SieuPham.Kieu k, Location g, double u) {
        double[] md = macDinh(k); if (md == null || !bat(g.getWorld())) return; String o = "chieu." + k.khoa + "."; if (!pl.getConfig().getBoolean("sieu-pham.pha-khoi." + o + "bat", true)) return;
        double nho = 0.6 + 0.4 * Math.max(0, Math.min(1, u)), bk = Math.max(1, Math.min(40, so(o + "ban-kinh", md[0]))) * nho; int ms = (int) Math.max(1, so("max-depth", 45)); double sau = Math.max(1, Math.min(ms, so(o + "do-sau", md[1]))) * nho;
        int nut = (int) Math.max(0, Math.min(12, so(o + "vet-nut", md[2]))), n = (int) Math.max(1, Math.min(16, so(o + "so-ho", md[3]))), moi = (int) so("block-moi-tick", 300); boolean roi = pl.getConfig().getBoolean("sieu-pham.pha-khoi.roi-item", false);
        for (int i = 0; i < n; i++) {
            Location l = g.clone(); if (md[3] > 1) { double a = (i + r.nextDouble() * 0.6) * PI2 / n, d = bk + 8 + r.nextDouble() * 24; l.add(Math.cos(a) * d, 0, Math.sin(a) * d); }
            int y = matDat(l.getWorld(), l.getBlockX(), l.getBlockZ(), g.getBlockY()); if (y == Integer.MIN_VALUE || g.getY() - y > 12) continue; // nổ giữa không trung thì đất không hề hấn
            if (y - g.getY() > 12) y = g.getBlockY(); l.setY(y); ho(p, l, bk, sau, 0, 0, nut, bk * 0.7, bk * 1.5, n > 1 ? Math.max(40, moi / 3) : moi, ms, roi);
        }
    }

    int choPha() { int n = 0; for (Viec v : hang) n += v.conLai(); return n; }
    int daPha() { return daPha; }
    void tatHet() { hang.clear(); for (Manh m : manh) m.f.remove(); manh.clear(); if (task != null) { task.cancel(); task = null; } }
}
