package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.io.*;
import java.lang.Math;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Siêu phạm vi (v1.22.0): lớp trường vực 50-1000 khối phủ ngoài mỗi chiêu lớn. Chiêu gốc vẫn dựng mô hình và đánh phần lõi,
 * lớp này lo khói, vòng trận, vật rơi, trời tối và sóng sát thương từ mép lõi ra tới bán kính thật.
 * Mọi thứ vẽ theo cụm người xem chứ không theo diện tích, nên trận 1000 khối tốn băng thông ngang trận 100 khối và không bao giờ phải tải chunk.
 */
final class SieuPham {
    private static final double PI2 = Math.PI * 2;
    enum Mua { KHONG, KIEM, SET, KHO_LAU, HOA, LUA, DA, TRUNG, LA, SAO, BANG, AM_DUONG, NGU_HANH, LINH }
    enum Tac { TE, DOT, DONG, DAY, KEO, SUY, TRAN, HUYET, AM_DUONG, TRUNG }
    private static double[] b(double... x) { return x; }

    enum Kieu {
        // khóa cấu hình, bán kính (thấp nhất .. cao nhất), màu chính, màu phụ, màu khói, hạt khói, vật rơi, tác dụng, tối trời, hệ số sát thương mỗi sóng, tiếng nền
        TRU_TIEN("tru-tien-kiem-tran", b(500, 1000), 0xFF3030, 0xFFC0C0, 0x4A0810, "LARGE_SMOKE", Mua.KIEM, Tac.TE, true, 0.25, "entity.wither.ambient"),
        CHU_THIEN("chu-thien-tinh-dau", b(150, 500), 0x7FB8FF, 0xE0F0FF, 0x182860, "END_ROD", Mua.SAO, Tac.KEO, true, 0.6, "block.beacon.ambient"),
        LOI_HAI("loi-hai", b(100, 200), 0x9070FF, 0xE0D8FF, 0x20203A, "LARGE_SMOKE", Mua.SET, Tac.TE, true, 0, "entity.lightning_bolt.thunder"),
        NGU_HANH("ngu-hanh-diet-the", b(75, 150), 0xFFDC50, 0xFFFFFF, 0, "CLOUD", Mua.NGU_HANH, Tac.DAY, true, 0.7, "block.beacon.ambient"),
        KIEM_VUC("kiem-vuc-phong-thien", b(50, 100), 0x80D8FF, 0xFFFFFF, 0x9CC8E0, "CLOUD", Mua.KIEM, Tac.TE, false, 0.3, "item.trident.return"),
        BAN_CO("ban-co-khai-thien", b(40, 80), 0xFFBE3C, 0xFFF0C0, 0x8A6A40, "CAMPFIRE_COSY_SMOKE", Mua.DA, Tac.DAY, false, 0.6, "entity.ravager.ambient"),
        THIEN_PHAT("thien-phat-loi-kiep", b(25, 50), 0xB060FF, 0xE0C8FF, 0x2A2040, "LARGE_SMOKE", Mua.SET, Tac.TE, true, 0.3, "entity.lightning_bolt.thunder"),
        PHUONG_HOANG("huyet-ma-phuong-hoang", b(25, 50), 0xFF2828, 0xFFB040, 0x700818, "FLAME", Mua.LUA, Tac.HUYET, true, 0.6, "entity.blaze.ambient"),
        TRAN_AP("thien-dao-tran-ap", b(80, 150), 0xFFD84A, 0xFFF4C0, 0xC8A040, "END_ROD", Mua.DA, Tac.TRAN, false, 0.6, "block.bell.resonate"),
        THANH_LIEN("cuu-kiep-thanh-lien", b(80, 150), 0x40E0B0, 0xC0FFF0, 0x3A9A80, "END_ROD", Mua.HOA, Tac.TE, false, 0.6, "block.amethyst_block.resonate"),
        THIEN_MON("nhat-kiem-khai-thien-mon", b(50, 100), 0xFFE070, 0xBFF6FF, 0xE8E0C0, "CLOUD", Mua.KIEM, Tac.DAY, false, 0.6, "block.bell.resonate"),
        LOI_TRI("cuu-thien-loi-tri", b(50, 100), 0xB070FF, 0x90A0FF, 0x202040, "ELECTRIC_SPARK", Mua.SET, Tac.TE, true, 0.25, "entity.lightning_bolt.thunder"),
        BAT_QUAI("bat-quai-tran-ma", b(40, 80), 0x66E0D0, 0xFFFFFF, 0x305858, "END_ROD", Mua.AM_DUONG, Tac.SUY, false, 0.6, "block.beacon.ambient"),
        THAN_LOI("tu-tieu-than-loi", b(40, 80), 0xB040FF, 0xE0C0FF, 0x281040, "LARGE_SMOKE", Mua.SET, Tac.TE, true, 0.6, "entity.lightning_bolt.thunder"),

        VAN_HON("van-hon-phien", b(80, 110, 140, 160, 200), 0x35E0C0, 0x8040D0, 0x140A1E, "SQUID_INK", Mua.KHO_LAU, Tac.SUY, true, 0.4, "ambient.soul_sand_valley.mood"),
        VAN_KIEM_HAP("van-kiem-hap", b(120, 180), 0xFFE9A0, 0xBFF6FF, 0xB8A880, "CLOUD", Mua.KIEM, Tac.TE, false, 0.45, "item.trident.return"),
        LOI_DINH("cuu-tieu-loi-dinh", b(140, 200), 0xB070FF, 0xE8D8FF, 0x181828, "LARGE_SMOKE", Mua.SET, Tac.TE, true, 0.7, "entity.lightning_bolt.thunder"),
        DONG_HOANG("dong-hoang-chung", b(100, 160), 0xFFD040, 0xFFF4C0, 0xB08830, "END_ROD", Mua.LINH, Tac.DAY, false, 0.45, "block.bell.resonate"),
        THAI_CUC("thai-cuc-am-duong-ban", b(100, 150), 0xFFFFFF, 0x302040, 0, "END_ROD", Mua.AM_DUONG, Tac.AM_DUONG, false, 0.9, "block.beacon.ambient"),
        TRU_TIEN_ANH("tru-tien-kiem-anh", b(120, 180), 0xFF3020, 0xFFB060, 0x580810, "LARGE_SMOKE", Mua.KIEM, Tac.HUYET, true, 0.6, "entity.wither.ambient"),
        PHI_LUAN("tu-dien-phi-luan", b(80, 140), 0xB070FF, 0xE0C8FF, 0x342050, "ELECTRIC_SPARK", Mua.SET, Tac.TE, true, 0.9, "block.beehive.work"),
        HUYEN_VU("huyen-vu-than-giap-phien", b(80, 120), 0x40D0B0, 0x3C9CFF, 0x104858, "SPLASH", Mua.BANG, Tac.DAY, false, 0.6, "ambient.underwater.loop"),
        HO_LO("huyen-thien-ho-lo", b(100, 160), 0xFF5818, 0xFFE080, 0x3A1008, "FLAME", Mua.LUA, Tac.DOT, false, 0.9, "entity.blaze.ambient"),
        LIEN_DAI("cuu-pham-lien-dai", b(80, 120), 0xFFB0E0, 0xFFF0B0, 0xA0D8B8, "END_ROD", Mua.HOA, Tac.SUY, false, 0.5, "block.amethyst_block.resonate"),
        NGU_SAC("ngu-sac-phien", b(120, 180), 0xFFE060, 0xFFFFFF, 0, "CLOUD", Mua.NGU_HANH, Tac.TE, false, 0.45, "block.beacon.ambient"),
        TRUNG_HAP("phe-kim-trung-hap", b(100, 150), 0xE0A020, 0x201808, 0x181008, "SMOKE", Mua.TRUNG, Tac.TRUNG, true, 0.35, "entity.bee.loop_aggressive"),

        PHI_KIEM("phi-kiem", b(40, 80), 0xBFF6FF, 0xFFE9A0, 0xA8C8D8, "CLOUD", Mua.KIEM, Tac.TE, false, 0.6, null),
        DINH_LO("dinh-lo", b(40, 70), 0xFF5010, 0xFFD060, 0x481808, "FLAME", Mua.LUA, Tac.DOT, false, 0.5, null),
        THAN_AN("than-an", b(50, 80), 0xFFB040, 0xC8A070, 0x7A6248, "CAMPFIRE_COSY_SMOKE", Mua.DA, Tac.TRAN, false, 0.6, null),
        PHONG_PHIEN("phong-linh-phien", b(60, 100), 0x80FFC0, 0xFFFFFF, 0xD0E8E0, "CLOUD", Mua.LA, Tac.DAY, false, 0.6, null),
        PHACH_HON("phach-hon-chung", b(60, 100), 0xA080D0, 0xC8C8D0, 0x504860, "LARGE_SMOKE", Mua.LINH, Tac.SUY, false, 0.4, null),
        BAT_QUAI_KINH("bat-quai-kinh", b(30, 80), 0xFFF0A0, 0xFFFFFF, 0xC8B060, "END_ROD", Mua.LINH, Tac.DOT, false, 0.6, null),
        TRAM_TIEN("tram-tien-phien", b(30, 80), 0x60FFE0, 0xFFFFFF, 0xB0E0D8, "CLOUD", Mua.LA, Tac.DAY, false, 0.5, null),
        XICH_HOA("xich-hoa-tien", b(30, 80), 0xFF7020, 0xFFE080, 0x501808, "FLAME", Mua.LUA, Tac.DOT, false, 0.6, null),
        HAN_BANG("han-bang-thuong", b(30, 80), 0x90E0FF, 0xFFFFFF, 0xC8E8F8, "SNOWFLAKE", Mua.BANG, Tac.DONG, false, 0.6, null),
        PHU_TRAN("phu-tran-co", b(30, 80), 0xC0A0FF, 0xA0FFD0, 0x9080B0, "NOTE", Mua.LINH, Tac.SUY, false, 0.5, null),
        DOAT_MENH("doat-menh-tien", b(30, 80), 0xD8E8FF, 0xFFFFFF, 0x808890, "CLOUD", Mua.KIEM, Tac.TE, false, 0.5, null);

        final String khoa; final double[] r; final int m1, m2, khoi; final String hat; final Mua mua; final Tac tac; final boolean toi; final double heSo; final String tieng;
        Kieu(String khoa, double[] r, int m1, int m2, int khoi, String hat, Mua mua, Tac tac, boolean toi, double heSo, String tieng) { this.khoa = khoa; this.r = r; this.m1 = m1; this.m2 = m2; this.khoi = khoi; this.hat = hat; this.mua = mua; this.tac = tac; this.toi = toi; this.heSo = heSo; this.tieng = tieng; }
        boolean nguSac() { return mua == Mua.NGU_HANH; }
    }
    private static final int[] NGU = {0xFFDC50, 0x46DC5A, 0x41AFFF, 0xFF5023, 0xC39146};

    /** Người đứng gần nhau dùng chung một phần hình. */
    private record Cum(Location l, List<Player> ng) {}
    /** Nhóm vật thể bay quanh một cụm: thực thể neo tại chỗ có người, còn vị trí nhìn thấy nằm ở phép dời hình nên không bao giờ rơi vào chunk chưa tải. */
    private static final class Bo { Location neo; final List<Vat> vat = new ArrayList<>(); final List<double[]> d = new ArrayList<>(); }
    private static final class Song { int dau, dai, i; double r, luc; List<LivingEntity> ds; }
    /** Một trường vực đang mở. c = null khi tính năng tắt: mọi lệnh gọi lên nó đều vô hại. */
    final class Vuc {
        Player p; Kieu k; Location g; double R, rNo, loi, luc, u, cos = -2; Vector h; int dai; PhapTuong.Canh c; BooleanSupplier con; Location treo; String ma; double co;
        final List<Song> song = new ArrayList<>(); final List<Integer> hen = new ArrayList<>(); List<Cum> cum = List.of(); final List<Bo> bo = new ArrayList<>(); final List<Phan> bien = new ArrayList<>(); final List<Vat> co5 = new ArrayList<>();
        /** Phát thêm một sóng ngay lúc này, dùng cho chiêu người chơi tự chọn thời điểm bạo phát. */
        void phat(double nhan) { if (c != null) themSong(this, c.t, nhan); }
        /** Hình nón trước mặt; goc là nửa góc mở (radian). */
        Vuc non(Vector huong, double goc) { h = phang(huong); cos = Math.cos(goc); return this; }
        /** Hư ảnh pháp bảo khổng lồ trấn ở độ cao cố định trên tâm. */
        Vuc bien(String ma, double co, double cao) { this.ma = ma; this.co = co; treo = cong(g, 0, cao, 0); return this; }
        void ket() { if (c != null) c.ket(); }
    }

    private final TuTienPlugin pl; private final PhapTuong pt; private final Random r = new Random(); private final Set<Vuc> ds = new LinkedHashSet<>();
    SieuPham(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; boSungCauHinh(pl, "sieu-pham-vi", "# ===== Siêu phạm vi", "# ===== hết siêu phạm vi", "sieu-pham-vi (bán kính đại trận, thần thông, pháp bảo)"); }

    // ==================== cấu hình ====================
    private double so(String k, double md) { return pl.getConfig().getDouble("sieu-pham-vi." + k, md); }
    boolean bat() { return pl.getConfig().getBoolean("sieu-pham-vi.bat", true); }
    /** Mật độ thật, tự giảm khi nhiều trường vực cùng mở. */
    double mat() {
        double x = switch (String.valueOf(pl.getConfig().getString("sieu-pham-vi.mat-do-khung", "cao")).toLowerCase(Locale.ROOT)) { case "thap" -> 0.4; case "vua" -> 0.8; default -> 1.4; };
        return x * Math.min(1, Math.max(1, so("toi-da-cung-luc", 4)) / Math.max(1, ds.size()));
    }
    private static double noiSuy(double[] a, double u) { if (a.length == 1) return a[0]; double x = Math.max(0, Math.min(1, u)) * (a.length - 1); int i = (int) Math.min(a.length - 2, x); return a[i] + (a[i + 1] - a[i]) * (x - i); }
    private double doc(String nhom, Kieu k, double[] md, double u) {
        String o = "sieu-pham-vi." + nhom + "." + k.khoa; double[] a = pl.getConfig().getDoubleList(o).stream().mapToDouble(Double::doubleValue).toArray();
        if (a.length == 0) { double x = pl.getConfig().getDouble(o, 0); a = x > 0 ? b(x) : md; }
        return Math.max(5, Math.min(1000, noiSuy(a, u)));
    }
    /** u: 0 là bậc thấp nhất (Luyện Khí, Hạ phẩm), 1 là cao nhất. */
    double banKinh(Kieu k, double u) { return doc("ban-kinh", k, k.r, u); }
    /** Chiêu: Luyện Khí dùng bản thu gọn, từ Trúc Cơ đủ quy mô. */
    static double theoCanhGioi(int cg) { return cg >= 2 ? 1 : 0; }
    double u(Player p) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); return n == null ? 0 : theoCanhGioi(n.canhGioi); }

    /** Server cũ giữ config.yml riêng: chép nguyên khối cấu hình mới vào cuối file để OP có chỗ chỉnh, không đụng phần đã có. */
    static void boSungCauHinh(TuTienPlugin pl, String muc, String dau, String cuoi, String ten) {
        File f = new File(pl.getDataFolder(), "config.yml");
        try (InputStream in = pl.getResource("config.yml")) {
            String cu = Files.readString(f.toPath()); if (in == null || cu.startsWith(muc + ":") || cu.contains("\n" + muc + ":")) return;
            String moi = new String(in.readAllBytes(), StandardCharsets.UTF_8); int a = moi.indexOf(dau), z = moi.indexOf(cuoi); if (a < 0 || z < a) return;
            Files.writeString(f.toPath(), (cu.endsWith("\n") ? "\n" : "\n\n") + moi.substring(a, z), StandardOpenOption.APPEND);
            pl.getLogger().info("Đã thêm mục " + ten + " vào cuối config.yml.");
        } catch (IOException e) { pl.getLogger().warning("Không thêm được mục " + muc + " vào config.yml, dùng số mặc định: " + e.getMessage()); }
    }

    // ==================== mở trường vực ====================
    /**
     * @param u    bậc 0..1 để lấy bán kính
     * @param loi  bán kính lõi mà chiêu gốc đã tự đánh, sóng ngoài bỏ qua phần này
     * @param luc  sát thương gốc của chiêu, mỗi sóng ăn k.heSo phần
     * @param song các nhịp phát sóng xung kích
     */
    Vuc mo(Player p, Kieu k, Location tam, double u, double loi, double luc, int dai, int... song) {
        Vuc v = new Vuc(); v.p = p; v.k = k; v.g = tam.clone(); v.g.setYaw(0); v.g.setPitch(0); if (!bat() || pl.khongGian.trongVungBaoVe(tam)) return v;
        for (Vuc x : new ArrayList<>(ds)) if (x.p.equals(p) && x.k == k) x.ket(); // bấm lại thì vùng cũ tan, không chồng hai lớp
        v.R = banKinh(k, u); v.rNo = Math.min(v.R, doc("ban-kinh-sat-thuong", k, k == Kieu.CHU_THIEN ? b(80, 200) : b(v.R), u)); v.loi = loi; v.luc = luc; v.u = u; v.dai = dai; for (int s : song) v.hen.add(s);
        ds.add(v); v.c = pt.dien(p, null, dai, c -> nhip(v, c)); v.c.khiKet = () -> ds.remove(v); return v;
    }
    /** Trường vực mở tới khi con trả về false. */
    Vuc moLau(Player p, Kieu k, Location tam, double u, BooleanSupplier con) { Vuc v = mo(p, k, tam, u, 0, 0, Integer.MAX_VALUE / 2); v.con = con; return v; }
    private void themSong(Vuc v, int t, double nhan) { Song s = new Song(); s.dau = t; s.r = v.rNo; s.dai = (int) Math.max(12, Math.min(50, v.rNo / 8)); s.luc = v.luc * v.k.heSo * nhan; v.song.add(s); }

    private void nhip(Vuc v, PhapTuong.Canh c) {
        if (v.con != null && !v.con.getAsBoolean()) { c.ket(); return; }
        int t = c.t; double lan = v.R * ham(c.doan(0, v.dai < 80 ? 14 : 36)), con = v.con != null ? 1 : 1 - em(c.doan(v.dai - 18, v.dai)), m = mat() * con;
        if (t % 10 == 0) v.cum = gom(v);
        if (v.k.toi && t % 20 == 0 && v.dai - t > 10) pl.moiTruong.toiTroi(v.g, Math.max(24, lan) + 40, 45);
        if (t % 2 == 0) for (Cum q : v.cum) khoi(v, q, lan, m);
        if (t % 6 == 0 && con > 0.4) for (Cum q : v.cum) { // ba tầng vòng trận
            cung(v, q, lan, v.k.m1, 4f, b(0.4, 7, 16, 28), 34); if (v.R >= 80) cung(v, q, Math.min(lan, 36), v.k.m2, 2.6f, b(0.3), 60); if (v.R >= 300) cung(v, q, Math.min(lan, v.R / 5), v.k.m1, 3.4f, b(0.4, 9), 50);
        }
        if (t % 5 == 0 && v.cos < -1) for (int i = 0; i < 16; i++) bui(cong(v.g, 0, 4 + i * 5, 0), i % 2 == 0 ? v.k.m1 : v.k.m2, 4f, 3, 0.7, 2, 0.7); // cột quang giữa trận, đánh dấu tâm từ xa
        if (v.ma != null) treoBien(v, c, con);
        if (v.k == Kieu.NGU_SAC) namCo(v, c, con);
        if (v.k.mua != Mua.KHONG) vatBay(v, c, lan, t, con);
        if (v.k.tieng != null && t % 50 == 4) for (Cum q : v.cum) for (Player x : q.ng) x.playSound(x.getLocation().add(r.nextGaussian() * 8, 4, r.nextGaussian() * 8), v.k.tieng, 1.6f, 0.5f + r.nextFloat() * 0.3f);
        if (v.k == Kieu.THAI_CUC && t % 20 == 10 && trongVuc(v, v.p.getLocation(), lan) && duong(v, v.p.getLocation())) { // nửa dương dưỡng chủ trận
            v.p.setHealth(Math.min(pl.mauToiDa(v.p), v.p.getHealth() + pl.mauToiDa(v.p) * 0.02)); v.p.removePotionEffect(PotionEffectType.POISON); v.p.removePotionEffect(PotionEffectType.WITHER);
        }
        for (int s : v.hen) if (s == t) themSong(v, t, 1);
        if (!v.hen.isEmpty() && v.hen.get(0) == t) pl.phaDiaHinh.theoChieu(v.p, v.k, v.g, v.u); // nhịp chạm đất đầu tiên: khoét hố thật
        for (Iterator<Song> it = v.song.iterator(); it.hasNext(); ) if (!lanSong(v, it.next(), c)) it.remove();
    }

    // ==================== hình ====================
    private List<Cum> gom(Vuc v) {
        List<Cum> kq = new ArrayList<>(); double xa = v.R + 110; List<Player> ng = new ArrayList<>();
        for (Player q : v.g.getWorld().getPlayers()) if (ngang2(q.getLocation(), v.g) <= xa * xa) ng.add(q);
        ng.sort(Comparator.comparingDouble(q -> q.equals(v.p) ? -1 : ngang2(q.getLocation(), v.g)));
        for (Player q : ng) { Cum gan = null; for (Cum x : kq) if (x.l.distanceSquared(q.getLocation()) < 30 * 30) { gan = x; break; } if (gan != null) gan.ng.add(q); else if (kq.size() < (int) so("toi-da-cum-nguoi", 8)) kq.add(new Cum(q.getLocation(), new ArrayList<>(List.of(q)))); }
        return kq;
    }
    private static double ngang2(Location a, Location b) { double x = a.getX() - b.getX(), z = a.getZ() - b.getZ(); return x * x + z * z; }
    private static boolean trongVuc(Vuc v, Location l, double R) {
        double x = l.getX() - v.g.getX(), z = l.getZ() - v.g.getZ(), d = x * x + z * z; if (d > R * R) return false; if (v.cos < -1 || d < 4) return true;
        return (x * v.h.getX() + z * v.h.getZ()) / Math.sqrt(d) >= v.cos;
    }
    /** Nửa trắng của thái cực đồ. */
    private static boolean duong(Vuc v, Location l) { double x = l.getX() - v.g.getX(), z = l.getZ() - v.g.getZ(), q = v.R / 2; if (Math.hypot(x, z - q) < q) return true; if (Math.hypot(x, z + q) < q) return false; return x > 0; }
    /** Mặt đất tại (x, z); chunk chưa tải, có trần che hoặc lệch quá nhiều thì lấy cao độ y. */
    static double dat(World w, double x, double z, double y) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z); if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return y;
        double k = w.getHighestBlockYAt(bx, bz, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1; return Math.abs(k - y) > 28 ? y : k;
    }
    private int mauKhoi(Vuc v, Location l) {
        if (v.k == Kieu.THAI_CUC) return duong(v, l) ? 0xF4F4FF : 0x100818;
        if (v.k.nguSac()) return NGU[(int) Math.floorMod(Math.round(Math.atan2(l.getZ() - v.g.getZ(), l.getX() - v.g.getX()) / PI2 * 5), 5L)];
        return r.nextInt(5) == 0 ? v.k.m1 : v.k == Kieu.VAN_HON && r.nextInt(3) == 0 ? 0x3A1A5A : v.k.khoi;
    }
    /** Khói quanh người xem: gần thì hạt nhỏ, thưa cho đỡ che mắt; xa thì hạt to và dày. */
    private void khoi(Vuc v, Cum q, double R, double m) {
        int n = (int) Math.ceil(9 * m); World w = v.g.getWorld();
        for (int i = 0; i < n; i++) {
            Location l = tron(q.l, 6 + 56 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0); if (!trongVuc(v, l, R)) continue;
            double xa = Math.sqrt(ngang2(l, q.l)); l.setY(dat(w, l.getX(), l.getZ(), q.l.getY()) + (r.nextInt(4) == 0 ? 4 + r.nextDouble() * 9 : 0.3 + r.nextDouble() * 1.8)); boolean gan = xa < 16;
            HieuUng.mauNhom(q.ng, l, mauKhoi(v, l), gan ? 1.8f : 4f, gan ? 5 : v.k == Kieu.VAN_HON ? 28 : 16, gan ? 2 : 5, gan ? 0.4 : 1.4, gan ? 2 : 5);
            if (i % 2 == 0) HieuUng.hatNhom(q.ng, l, v.k.hat, gan ? 3 : v.k == Kieu.VAN_HON ? 20 : 12, gan ? 2 : 6, 0.9, gan ? 2 : 6, 0.012);
            if (i % 5 == 1 && !gan && v.k.toi) HieuUng.hatNhom(q.ng, l, "CAMPFIRE_COSY_SMOKE", 2, 5, 0.6, 5, 0.01);
            if (v.k == Kieu.VAN_HON && i % 3 == 0) HieuUng.hatNhom(q.ng, l, i % 2 == 0 ? "SOUL" : "SOUL_FIRE_FLAME", 3, 4, 0.8, 4, 0.02);
        }
    }
    /** Phần vòng tròn bán kính R nằm trong tầm mắt của cụm. */
    private void cung(Vuc v, Cum q, double R, int rgb, float co, double[] cao, int n) {
        if (R < 2) return; double x = q.l.getX() - v.g.getX(), z = q.l.getZ() - v.g.getZ(), d = Math.hypot(x, z); if (Math.abs(d - R) > 150) return;
        double nua = Math.min(Math.PI, 120 / R), a0 = d < 0.5 ? 0 : Math.atan2(z, x), buoc = 2 * nua / n, lech = r.nextDouble() * buoc, toa = Math.min(2.2, R * buoc * 0.3);
        for (int i = 0; i < n; i++) {
            double a = a0 - nua + lech + i * buoc; Location l = tron(v.g, R, a, 0); if (!trongVuc(v, l, R + 1)) continue; double y = dat(l.getWorld(), l.getX(), l.getZ(), v.g.getY()); int mau = v.k.nguSac() ? mauKhoi(v, l) : rgb;
            for (int j = 0; j < cao.length; j++) if (j == 0 || (i + j) % 2 == 0) { l.setY(y + cao[j]); HieuUng.mauNhom(q.ng, l, mau, co, 3, toa, 0.5 + j * 1.2, toa); }
        }
    }
    private void treoBien(Vuc v, PhapTuong.Canh c, double con) {
        if (c.t == 0) { v.bien.addAll(MoHinh.dung(v.ma, (m, s) -> c.vat(m, v.treo, s))); for (Vat x : c.vat) if (x.d != null) x.d.setViewRange(8f); }
        if (c.t % 2 != 0) return; double hien = em(c.doan(0, 18)); // bay vọt qua đỉnh đầu rồi khóa lại đó, chủ nhân đi đâu mặc kệ
        MoHinh.dong(v.ma, v.bien, c.t, 100); ghep(v.bien, cong(v.treo, 0, -v.treo.getY() + v.g.getY() + 2 + (v.treo.getY() - v.g.getY() - 2) * hien, 0), quayY(c.t * 0.03), v.co * (0.15 + 0.85 * hien) * con);
    }
    /** Ngũ Sắc Phiên: năm lá cờ cắm năm phương quanh tâm, mỗi lá một cột linh quang. */
    private void namCo(Vuc v, PhapTuong.Canh c, double con) {
        Material[] m = {Material.YELLOW_BANNER, Material.LIME_BANNER, Material.BLUE_BANNER, Material.RED_BANNER, Material.BROWN_BANNER};
        if (c.t == 0) for (int i = 0; i < 5; i++) { Vat x = c.vat(m[i], v.g, NGU[i]); if (x.d != null) x.d.setViewRange(8f); v.co5.add(x); } if (c.t % 2 != 0) return;
        for (int i = 0; i < 5; i++) {
            double a = i * PI2 / 5, k = ham(c.doan(0, 24)); Location l = tron(v.g, 26 * k, a, 0); l.setY(dat(l.getWorld(), l.getX(), l.getZ(), v.g.getY()));
            v.co5.get(i).dat(cong(l, 0, 7 + 8 * (1 - k), 0), quayY(Math.PI / 2 - a + 0.2 * Math.sin(c.t * 0.08 + i)), 14 * k * con);
            if (c.t % 6 == 0) { for (int j = 0; j < 6; j++) bui(cong(l, 0, 14 + j * 6, 0), NGU[i], 4f, 2, 0.4, 2, 0.4); doanThang(cong(l, 0, 1, 0), tron(v.g, 26 * k, a + 2 * PI2 / 5, 1), NGU[i], 3f, 2.4); }
        }
    }

    // ---------- vật rơi, vật bay ----------
    private static boolean roi(Mua m) { return switch (m) { case KHO_LAU, TRUNG, LA, LINH, AM_DUONG -> false; default -> true; }; }
    private static Material vatLieu(Mua m, int i) {
        Material[] a = switch (m) {
            case KIEM -> new Material[]{Material.IRON_SWORD, Material.DIAMOND_SWORD, Material.GOLDEN_SWORD, Material.NETHERITE_SWORD};
            case KHO_LAU -> new Material[]{Material.SKELETON_SKULL, Material.WITHER_SKELETON_SKULL, Material.SKELETON_SKULL};
            case HOA -> new Material[]{Material.PINK_CONCRETE, Material.WHITE_CONCRETE, Material.LIME_CONCRETE};
            case LUA -> new Material[]{Material.MAGMA_BLOCK, Material.SHROOMLIGHT, Material.ORANGE_STAINED_GLASS};
            case DA -> new Material[]{Material.STONE, Material.COARSE_DIRT, Material.COBBLED_DEEPSLATE, Material.GOLD_BLOCK};
            case TRUNG -> new Material[]{Material.RAW_GOLD_BLOCK, Material.BLACK_CONCRETE, Material.GOLD_BLOCK};
            case LA -> new Material[]{Material.CHERRY_LEAVES, Material.OAK_LEAVES, Material.AZALEA_LEAVES, Material.WHITE_STAINED_GLASS};
            case SAO -> new Material[]{Material.SEA_LANTERN, Material.LIGHT_BLUE_STAINED_GLASS, Material.WHITE_CONCRETE};
            case BANG -> new Material[]{Material.PACKED_ICE, Material.BLUE_ICE, Material.LIGHT_BLUE_STAINED_GLASS};
            case AM_DUONG -> new Material[]{Material.QUARTZ_BLOCK, Material.BLACK_CONCRETE};
            case NGU_HANH -> new Material[]{Material.GOLD_BLOCK, Material.MOSS_BLOCK, Material.PACKED_ICE, Material.MAGMA_BLOCK, Material.PACKED_MUD};
            default -> new Material[]{Material.GOLD_BLOCK, Material.SEA_LANTERN};
        };
        return a[i % a.length];
    }
    private static double[] coVat(Mua m, double x) { // rộng, dài, dày; x trong 0..1 cho kích thước không đều
        double s = 1 + x; return switch (m) {
            case KIEM -> b(2.6 * s, 3.8 * s, 3.8 * s); case KHO_LAU -> b(2.2 * s, 2.2 * s, 2.2 * s); case HOA -> b(0.35 * s, 0.7 * s, 0.05); case LUA -> b(0.9 * s, 1.8 * s, 0.9 * s); case DA -> b(1.3 * s, 1.1 * s, 1.4 * s);
            case TRUNG -> b(0.16 * s, 0.14 * s, 0.32 * s); case LA -> b(0.5 * s, 0.1, 0.6 * s); case SAO -> b(0.9 * s, 2.2 * s, 0.9 * s); case BANG -> b(0.5 * s, 2.6 * s, 0.5 * s); case AM_DUONG -> b(0.4 * s, 0.4 * s, 1.6 * s); case NGU_HANH -> b(0.9 * s, 2.0 * s, 0.9 * s); default -> b(0.12 * s, 0.12 * s, 1.5 * s); };
    }
    /** Dời hình vật tới (x, y, z) trong dai tick, thực thể vẫn đứng yên ở neo. */
    void doi(Vat v, Location neo, double x, double y, double z, Quaternionf q, double[] s, double k, int dai) {
        if (v.d == null || !v.d.isValid()) return; v.d.setInterpolationDelay(0); v.d.setInterpolationDuration(dai);
        v.d.setTransformation(new Transformation(new Vector3f((float) (x - neo.getX()), (float) (y - neo.getY()), (float) (z - neo.getZ())), q, new Vector3f((float) (s[0] * k), (float) (s[1] * k), (float) (s[2] * k)), new Quaternionf(v.kiem ? PhapTuong.MUI_KIEM : new Quaternionf())));
    }
    private void vatBay(Vuc v, PhapTuong.Canh c, double R, int t, double con) {
        Mua m = v.k.mua; World w = v.g.getWorld();
        if (m == Mua.SET) { // sét giả, không cháy, không sát thương
            if (t % Math.max(3, (int) Math.round(9 / Math.max(0.3, mat()))) == 0 && con > 0.5) for (Cum q : v.cum) { Location l = tron(q.l, 10 + 48 * r.nextDouble(), r.nextDouble() * PI2, 0); if (!trongVuc(v, l, R)) continue; l.setY(dat(w, l.getX(), l.getZ(), q.l.getY())); if (w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) w.strikeLightningEffect(l); HieuUng.hatNhom(q.ng, l, "ELECTRIC_SPARK", 24, 1.4, 1, 1.4, 0.3); HieuUng.mauNhom(q.ng, cong(l, 0, 9, 0), v.k.m1, 4f, 26, 0.3, 5, 0.3); }
            return;
        }
        boolean roi = roi(m); int N = (int) Math.round((m == Mua.TRUNG ? 46 : roi ? 26 : 30) * Math.min(1.5, mat())), P = roi ? 32 : 44, tran = (int) so("toi-da-vat-moi-chieu", 160);
        for (int i = 0; i < v.cum.size(); i++) {
            Cum q = v.cum.get(i);
            if (v.bo.size() <= i) { if ((i + 1) * N > tran && i > 0) break; Bo b = new Bo(); b.neo = cong(q.l, 0, 4, 0); for (int j = 0; j < N; j++) { Vat x = c.vat(vatLieu(m, j), b.neo, m == Mua.KHO_LAU && j % 4 == 0 ? 0x35E0C0 : j % 7 == 0 ? v.k.m1 : -1); if (x.d != null) { x.d.setViewRange(8f); x.d.setTeleportDuration(0); } b.vat.add(x); b.d.add(null); } v.bo.add(b); }
            Bo b = v.bo.get(i);
            if (b.neo.distanceSquared(q.l) > 40 * 40) { b.neo = cong(q.l, 0, 4, 0); b.neo.setYaw(0); b.neo.setPitch(0); for (int j = 0; j < b.vat.size(); j++) { Vat x = b.vat.get(j); if (x.d != null) { doi(x, b.neo, b.neo.getX(), b.neo.getY(), b.neo.getZ(), new Quaternionf(), b(0, 0, 0), 0, 0); x.d.teleport(b.neo); } b.d.set(j, null); } }
            for (int j = 0; j < b.vat.size(); j++) { int f = Math.floorMod(t - j * P / Math.max(1, b.vat.size()) * 1, P); if (roi) vatRoi(v, b, j, f, q, R, con); else vatLuon(v, b, j, f, q, R, con); }
        }
    }
    private void vatRoi(Vuc v, Bo b, int j, int f, Cum q, double R, double con) {
        Vat x = b.vat.get(j); double[] d = b.d.get(j);
        if (f == 0) {
            Location l = tron(q.l, 5 + 48 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0); if (con < 0.5 || !trongVuc(v, l, R)) { b.d.set(j, null); return; }
            d = b(l.getX(), dat(l.getWorld(), l.getX(), l.getZ(), q.l.getY()), l.getZ(), r.nextDouble(), r.nextDouble() * 9 - 4.5, r.nextDouble() * 9 - 4.5); b.d.set(j, d); doi(x, b.neo, d[0] - d[4], d[1] + 38, d[2] - d[5], huongRoi(v.k.mua, d), coVat(v.k.mua, d[3]), 0.01, 0); return;
        }
        if (d == null) return; double[] s = coVat(v.k.mua, d[3]); boolean hoa = v.k.mua == Mua.HOA;
        if (f == 1) doi(x, b.neo, d[0], d[1] + (hoa ? 0.1 : s[1] * 0.32), d[2], huongRoi(v.k.mua, d), s, 1, hoa ? 24 : 11);
        else if (f == 12 && !hoa) { Location l = new Location(v.g.getWorld(), d[0], d[1] + 0.3, d[2]); HieuUng.mauNhom(q.ng, l, v.k.nguSac() ? mauKhoi(v, l) : v.k.m1, 3f, 8, 1, 0.4, 1); HieuUng.hatNhom(q.ng, l, v.k.mua == Mua.LUA ? "LAVA" : "CLOUD", 4, 0.8, 0.2, 0.8, 0.05); if (j % 5 == 0) for (Player y : q.ng) y.playSound(l, v.k.mua == Mua.KIEM ? "item.trident.hit_ground" : v.k.mua == Mua.BANG ? "block.glass.break" : v.k.mua == Mua.SAO ? "block.amethyst_block.chime" : "block.basalt.break", 0.8f, 0.6f + r.nextFloat() * 0.4f); }
        else if (f == 25) doi(x, b.neo, d[0], d[1] - (hoa ? 0 : s[1] * 0.4), d[2], huongRoi(v.k.mua, d), s, 0.01, 6);
    }
    private static Quaternionf huongRoi(Mua m, double[] d) { return m == Mua.HOA ? new Quaternionf().rotateXYZ((float) d[4], (float) d[5], 0) : PhapTuong.doc(new Vector(d[4], -38, d[5])).rotateY((float) (d[3] * 6)); }
    /** Bầy lượn: ba chặng cong quanh người xem, đầu quay theo hướng bay. */
    private void vatLuon(Vuc v, Bo b, int j, int f, Cum q, double R, double con) {
        Vat x = b.vat.get(j); double[] d = b.d.get(j); if (f != 0 && f != 1 && f != 14 && f != 27 && f != 40) return;
        if (f == 0) {
            Location l = tron(q.l, 6 + 44 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0); if (con < 0.5 || !trongVuc(v, l, R)) { b.d.set(j, null); return; }
            d = b(l.getX(), dat(l.getWorld(), l.getX(), l.getZ(), q.l.getY()) + 2.5 + 13 * r.nextDouble() * r.nextDouble(), l.getZ(), r.nextDouble(), r.nextDouble() * PI2, (r.nextBoolean() ? 1 : -1) * (0.5 + r.nextDouble() * 0.7)); b.d.set(j, d); doi(x, b.neo, d[0], d[1], d[2], huongBay(v.k.mua, d[4]), coVat(v.k.mua, d[3]), 0.01, 0); return;
        }
        if (d == null) return; double buoc = v.k.mua == Mua.KHO_LAU ? 13 : v.k.mua == Mua.LA ? 15 : 10;
        if (f == 40) { doi(x, b.neo, d[0], d[1], d[2], huongBay(v.k.mua, d[4]), coVat(v.k.mua, d[3]), 0.01, 4); return; }
        d[0] += Math.sin(d[4]) * buoc; d[2] += Math.cos(d[4]) * buoc; d[1] += r.nextDouble() * 3 - 1.4; doi(x, b.neo, d[0], d[1], d[2], huongBay(v.k.mua, d[4]), coVat(v.k.mua, d[3]), 1, 13); d[4] += d[5];
        if (v.k.mua == Mua.KHO_LAU) HieuUng.hatNhom(q.ng, new Location(v.g.getWorld(), d[0], d[1], d[2]), "SOUL", 4, 1.5, 0.6, 1.5, 0.03);
    }
    /** Mặt đầu lâu của mô hình vật phẩm nhìn về -Z nên phải quay ngược lại. */
    static Quaternionf huongBay(Mua m, double a) { return new Quaternionf().rotateY((float) (m == Mua.KHO_LAU ? a + Math.PI : a)); }

    // ==================== sát thương ====================
    /** Vùng đồng cỏ, làng mạc nằm trong tầm 200-1000 khối: chỉ đánh kẻ địch thật, không quét sạch gia súc và dân làng. */
    boolean dichThat(Entity e) { return !pl.getConfig().getBoolean("sieu-pham-vi.tha-vat-nuoi", true) || e instanceof Enemy || e instanceof Player || pl.yeuThu.laYeuThu(e) || pl.tanTu.la(e); }
    /** Đòn từ trời xuống nên phải đứng dưới trời hoặc trong tầm nhìn; núp trong nhà, trong hang thì an toàn. */
    static boolean loThien(Player p, LivingEntity e) {
        Location l = e.getLocation(); World w = l.getWorld(); if (w.getEnvironment() != World.Environment.NETHER && l.getY() + e.getHeight() >= w.getHighestBlockYAt(l.getBlockX(), l.getBlockZ(), HeightMap.MOTION_BLOCKING_NO_LEAVES)) return true;
        return p.hasLineOfSight(e);
    }
    boolean hopLe(Player p, LivingEntity e) { return dichThat(e) && pl.thiTrien.trung(p, e) && loThien(p, e); }
    /** Kẻ địch trong hình trụ bán kính R quanh g, nằm ngoài lõi, gần trước. Chỉ xét thực thể đã tải sẵn. */
    List<LivingEntity> quet(Player p, Location g, double R, double loi) {
        World w = g.getWorld(); List<LivingEntity> kq = new ArrayList<>();
        for (Entity e : R > 128 ? w.getLivingEntities() : w.getNearbyEntities(g, R, 100, R)) {
            if (!(e instanceof LivingEntity x)) continue; Location l = e.getLocation(); if (ngang2(l, g) > R * R || Math.abs(l.getY() - g.getY()) > 100 || loi > 0 && l.distanceSquared(g) <= loi * loi) continue; if (hopLe(p, x)) kq.add(x);
        }
        kq.sort(Comparator.comparingDouble(e -> ngang2(e.getLocation(), g))); int tran = (int) so("toi-da-muc-tieu", 60); return kq.size() > tran ? new ArrayList<>(kq.subList(0, tran)) : kq;
    }
    /** Càng xa tâm càng nhẹ, ở rìa còn sieu-pham-vi.sat-thuong-ria phần. */
    double xaDan(double d, double R) { double ria = Math.max(0, Math.min(1, so("sat-thuong-ria", 0.35))); return Math.max(0, so("he-so-sat-thuong", 1)) * (1 - (1 - ria) * Math.min(1, d / Math.max(1, R))); }
    private boolean lanSong(Vuc v, Song s, PhapTuong.Canh c) {
        int t = c.t - s.dau; if (t > s.dai) return false;
        if (s.ds == null) { s.ds = s.luc > 0 ? quet(v.p, v.g, s.r, v.loi) : List.of(); for (Cum q : v.cum) for (Player x : q.ng) { x.playSound(x.getLocation(), "entity.generic.explode", 1.4f, 0.5f); if (v.k == Kieu.DONG_HOANG || v.k == Kieu.PHACH_HON || v.k == Kieu.TRAN_AP) x.playSound(x.getLocation(), "block.bell.use", 2f, 0.5f); } }
        double truoc = s.r * ham(t / (double) s.dai);
        if (t % 2 == 0) for (Cum q : v.cum) { boolean am = v.k == Kieu.DONG_HOANG || v.k == Kieu.PHACH_HON || v.k == Kieu.PHU_TRAN; cung(v, q, truoc, v.k.m2, 4f, am ? b(0.5, 5, 10, 16) : b(0.6, 3.5), 44); cung(v, q, truoc * 0.94, v.k.m1, 4f, b(1.6), 36); }
        while (s.i < s.ds.size()) {
            LivingEntity e = s.ds.get(s.i); double d = Math.sqrt(ngang2(e.getLocation(), v.g)); if (e.getWorld() == c.w && d > truoc && t < s.dai) break; s.i++;
            if (!e.isValid() || e.isDead() || e.getWorld() != c.w || !trongVuc(v, e.getLocation(), s.r + 3) || !pl.thiTrien.trung(v.p, e)) continue;
            c.danh(e, s.luc * xaDan(d, s.r) * (v.k == Kieu.THAI_CUC ? duong(v, e.getLocation()) ? 0.6 : 1.4 : 1)); if (!e.isDead()) tacDung(v, e, s.luc); Location l = cong(e.getLocation(), 0, 1, 0); bui(l, v.k.m1, 3f, 14, 0.6, 0.9, 0.6);
            if (v.k.mua == Mua.SET) { c.w.strikeLightningEffect(e.getLocation()); } else if (v.k.mua == Mua.KIEM) { doanThang(cong(l, 1.5, 9, 0.6), l, v.k.m2, 2.6f, 0.6); HieuUng.hat(l, "SWEEP_ATTACK", 2, 0.5, 0.4, 0.5, 0); }
        }
        return t < s.dai;
    }
    private static void hieu(LivingEntity e, PotionEffectType t, int tick, int cap) { e.addPotionEffect(new PotionEffect(t, tick, cap, false, true, false)); }
    private void tacDung(Vuc v, LivingEntity e, double luc) {
        Vector ra = e.getLocation().toVector().subtract(v.g.toVector()).setY(0); ra = ra.lengthSquared() < 0.01 ? new Vector(0, 0, 0) : ra.normalize();
        switch (v.k.tac) {
            case TE -> hieu(e, PotionEffectType.SLOW, 40, 1);
            case DOT -> e.setFireTicks(Math.max(e.getFireTicks(), 100));
            case DONG -> { hieu(e, PotionEffectType.SLOW, 80, 2); e.setFreezeTicks(Math.max(e.getFreezeTicks(), 160)); }
            case DAY -> { PhapThuat.day(e, ra.multiply(1.1).setY(0.6)); hieu(e, PotionEffectType.SLOW, 40, 1); }
            case KEO -> { PhapThuat.keo(e, v.g, 1.4); hieu(e, PotionEffectType.SLOW, 40, 1); }
            case SUY -> { hieu(e, PotionEffectType.WEAKNESS, 80, 0); hieu(e, PotionEffectType.SLOW, 40, 0); }
            case TRAN -> { hieu(e, PotionEffectType.SLOW, 60, 4); if (v.k == Kieu.TRAN_AP) pl.docQuyen.tranNgoai(v.p, e, 60); }
            case HUYET -> { hieu(e, PotionEffectType.WITHER, 40, 0); if (!v.p.isDead()) v.p.setHealth(Math.min(pl.mauToiDa(v.p), v.p.getHealth() + pl.mauToiDa(v.p) * 0.01)); }
            case AM_DUONG -> { if (duong(v, e.getLocation())) hieu(e, PotionEffectType.WEAKNESS, 60, 0); else { PhapThuat.keo(e, v.g, 1.0); hieu(e, PotionEffectType.WITHER, 40, 0); } }
            case TRUNG -> { hieu(e, PotionEffectType.POISON, 60, 0); if (e instanceof Player q) { NguoiChoi n = pl.kho.lay(q.getUniqueId()); if (n != null) n.linhLuc = Math.max(0, n.linhLuc * 0.97); } }
        }
    }

    // ==================== nối vào pháp bảo, pháp khí ====================
    /** Cảnh tượng bản mệnh của pháp bảo; gọi sau khi chiêu gốc đã ra. */
    void phapBao(Player p, PhaBao.ThongTin t, int k, double luc) {
        double u = t.pham().ordinal() / (double) (PhaBao.Pham.values().length - 1); Location o = PhapThuat.san(p.getLocation()); Vector h = p.getEyeLocation().getDirection(); String ma = t.loai().name();
        switch (t.loai()) {
            case VAN_KIEM_HAP -> { if (k == 3) mo(p, Kieu.VAN_KIEM_HAP, o, u, 0, luc, 180, 30, 65, 100, 135).bien(ma, 13, 24); }
            case CUU_TIEU_LOI_DINH -> { if (k == 3) mo(p, Kieu.LOI_DINH, o, u, 0, luc, 200, 24, 56, 88, 120, 152).bien(ma, 15, 28); }
            case DONG_HOANG_CHUNG -> { if (k != 2) mo(p, Kieu.DONG_HOANG, o, u, k == 1 ? 12 : 0, k == 1 ? luc : luc * 0.6, k == 1 ? 110 : 180, k == 1 ? new int[]{10, 40, 70} : new int[]{26, 66, 106, 146}).bien(ma, 14, 24); }
            case THAI_CUC_BAN -> { if (k == 3) mo(p, Kieu.THAI_CUC, o, u, 14, luc, 180, 24, 54, 84, 114, 144).bien(ma, 16, 26); }
            case TRU_TIEN_KIEM_ANH -> { if (k == 2) mo(p, Kieu.TRU_TIEN_ANH, o, u, 0, luc, 170, 26, 60, 94, 128).bien(ma, 14, 24); }
            case TU_DIEN_PHI_LUAN -> { if (k == 2) { mo(p, Kieu.PHI_LUAN, o, u, 5, luc, 160, 20, 48, 76, 104, 132); daiLuan(p, o, Math.min(60, banKinh(Kieu.PHI_LUAN, u) * 0.45)); } }
            case HUYEN_VU_PHIEN -> mo(p, Kieu.HUYEN_VU, o, u, 8, luc, 150, 40, 102).bien(ma, 13, 14);
            case HUYEN_THIEN_HO_LO -> { Vuc v = mo(p, Kieu.HO_LO, o, u, 12, luc, 160, 16, 44, 72, 100, 128).bien(ma, 14, 24); if (k == 1) v.non(h, 1.0); }
            case CUU_PHAM_LIEN_DAI -> mo(p, Kieu.LIEN_DAI, o, u, 12, luc, 170, 16, 46, 76, 106, 136).bien(ma, 30, 1.5);
            case NGU_SAC_PHIEN -> mo(p, Kieu.NGU_SAC, o, u, 0, luc, 130, 28, 68, 100);
            case TRUNG_HAP -> { NguoiChoi n = pl.kho.lay(p.getUniqueId()); double x = n == null ? 0 : 5 * t.pham().uy * (1 + 0.05 * t.cap()) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p); if (!pl.khongGian.trongVungBaoVe(o)) mo(p, Kieu.TRUNG_HAP, o, u, 0, x, 180, 20, 45, 70, 95, 120, 145).bien(ma, 12, 20); }
            case PHI_KIEM -> mo(p, Kieu.PHI_KIEM, o, u, 0, luc, 60, 14).non(h, 0.6);
            case DINH_LO -> mo(p, Kieu.DINH_LO, o, u, 6, luc, 80, 14, 34, 54);
            case THAN_AN -> mo(p, Kieu.THAN_AN, PhapThuat.san(pl.phapThuat.ngam(p, 18)), u, 6, luc, 70, 20).bien(ma, 12, 26);
            case PHONG_PHIEN -> mo(p, Kieu.PHONG_PHIEN, o, u, 14, luc, 60, 8).non(h, 0.75);
            default -> { }
        }
    }
    /** Pháp khí không có phẩm nên lớn dần theo cảnh giới người dùng. */
    void phapKhi(Player p, PhapKhi.Loai l, int k, double luc) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); double u = n == null ? 0 : (Math.max(1, Math.min(5, n.canhGioi)) - 1) / 4.0; Location o = PhapThuat.san(p.getLocation()); Vector h = p.getEyeLocation().getDirection();
        switch (l) {
            case DOAT_MENH_TIEN -> mo(p, Kieu.DOAT_MENH, o, u, 0, luc, 46, 8).non(h, k == 2 ? 0.9 : 0.35);
            case XICH_HOA_TIEN -> mo(p, Kieu.XICH_HOA, o, u, 14, luc, 50, 10).non(h, 0.5);
            case BAT_QUAI_KINH -> mo(p, Kieu.BAT_QUAI_KINH, o, u, 24, luc, 80, 14, 34).non(h, 0.3);
            case TRAM_TIEN_PHIEN -> mo(p, Kieu.TRAM_TIEN, o, u, 15, luc, 62, 10, 30).non(h, 0.7);
            case PHU_TRAN_CO -> mo(p, Kieu.PHU_TRAN, o, u, 10, luc, 56, 4, 16, 28);
            case HAN_BANG_THUONG -> mo(p, Kieu.HAN_BANG, o, u, 14, luc, 72, 12, 40).non(h, 0.8);
            case PHACH_HON_CHUNG -> mo(p, Kieu.PHACH_HON, PhapThuat.san(pl.phapThuat.ngam(p, 18)), u, 10, luc * 0.55, 64, 10, 24, 38).bien(l.name(), 11, 18);
            default -> { }
        }
    }
    /** Hai phi luân khổng lồ quay quỹ đạo rộng quanh tâm đã khóa, kéo dải hồ quang tím quét mặt đất. */
    private void daiLuan(Player p, Location g, double R) {
        if (!bat()) return; List<List<Phan>> b = new ArrayList<>(); Location neo = cong(g, 0, 4, 0);
        pt.dien(p, null, 150, c -> {
            if (c.t == 0) for (int i = 0; i < 2; i++) { b.add(ChieuPhapBao.luan(c, neo)); } double k = em(c.doan(0, 20)) * (1 - em(c.doan(132, 150)));
            for (int i = 0; i < 2; i++) { double a = c.t * 0.13 + i * Math.PI; Location l = tron(g, R * k, a, 0); if (!l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) continue; l.setY(dat(l.getWorld(), l.getX(), l.getZ(), g.getY()) + 4); ghep(b.get(i), l, quayY(-a).rotateX(c.t * 0.7f), 9 * k); for (int j = 1; j < 7; j++) bui(cong(tron(g, R * k, a - j * 0.09, 0), 0, l.getY() - g.getY() - 2, 0), j % 2 == 0 ? 0xB070FF : 0xE8D8FF, 4f, 5, 0.6, 1.6, 0.6); HieuUng.hat(l, "ELECTRIC_SPARK", 14, 2, 2, 2, 0.3); }
        });
    }
    int dangMo() { return ds.size(); }
}
