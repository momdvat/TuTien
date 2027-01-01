package vn.devducthangtech.tutien;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;

/**
 * Bộ dựng cảnh cho chiêu thức: mỗi chiêu là một "cảnh" chạy theo nhịp tick, gồm vật thể 3D (Display) chuyển động mượt
 * nhờ nội suy phía client, chữ triện bằng TextDisplay và nét vẽ bằng hạt. Không cần datapack hay resource pack.
 * Vật thể thuộc cảnh nào thì cảnh đó tự dọn, kể cả khi người chơi thoát hoặc plugin tắt giữa chừng.
 */
final class PhapTuong {
    /** Trần tổng số vật thể 3D của mọi cảnh cộng lại, vượt trần thì chỉ còn hạt. */
    private static final int TRAN_VAT = 1200;
    private static final float PI = (float) Math.PI;
    private static final Quaternionf KHONG = new Quaternionf();
    /** Mô hình kiếm nằm chéo: xoay để mũi kiếm trùng trục +Y rồi mới kéo dài. */
    static final Quaternionf MUI_KIEM = new Quaternionf().rotateZ(-PI / 4);

    private final TuTienPlugin pl;
    private final Set<Canh> ds = new LinkedHashSet<>();
    private int tongVat;

    PhapTuong(TuTienPlugin pl) { this.pl = pl; }

    /** Một vật thể 3D. Mọi thao tác an toàn cả khi vật không tạo được. */
    static final class Vat {
        final Display d; final boolean kiem;
        private boolean an;
        Vat(Display d, boolean kiem) { this.d = d; this.kiem = kiem; }

        /** Đặt vật tại l, hướng theo q, kích thước x/y/z khối (với kiếm: rộng, DÀI, dày). */
        void dat(Location l, Quaternionf q, double x, double y, double z) {
            if (d == null || !d.isValid()) return;
            boolean nho = x < 0.005 && y < 0.005 && z < 0.005;
            if (nho && an) return;
            an = nho;
            Location m = l.clone(); m.setYaw(0); m.setPitch(0);
            d.teleport(m);
            Vector3f dich = new Vector3f();
            if (d instanceof TextDisplay) dich = new Vector3f(0, (float) (-0.14 * y), 0).rotate(q); // canh giữa chữ
            d.setInterpolationDelay(0);
            d.setTransformation(new Transformation(dich, new Quaternionf(q), new Vector3f((float) x, (float) y, (float) z), new Quaternionf(kiem ? MUI_KIEM : KHONG)));
        }
        void dat(Location l, Quaternionf q, double co) { dat(l, q, co, co, co); }
        void an(Location l) { dat(l, KHONG, 0); }
        void bo() { if (d != null) d.remove(); }
    }

    /** Một khối trong mô hình ghép: lệch so với gốc và kích thước, tính theo đơn vị của mô hình. */
    record Phan(Vat v, Vector3f lech, Vector3f co, Quaternionf xoay) {}

    final class Canh extends BukkitRunnable {
        final Player p; final World w; final KyNang khoa; final int dai; final Set<UUID> daTrung = new HashSet<>();
        final List<Vat> vat = new ArrayList<>();
        private final Consumer<Canh> nhip; private boolean xong;
        Runnable khiKet; // dọn những thứ không phải vật thể 3D (oán linh...)
        int t = -1;

        Canh(Player p, KyNang khoa, int dai, Consumer<Canh> nhip) { this.p = p; this.w = p.getWorld(); this.khoa = khoa; this.dai = dai; this.nhip = nhip; }

        @Override public void run() {
            t++;
            if (t >= dai || !p.isOnline() || p.isDead() || p.getWorld() != w) { ket(); return; }
            try { nhip.accept(this); }
            catch (RuntimeException | LinkageError e) {
                pl.getLogger().log(java.util.logging.Level.WARNING, "Cảnh " + khoa + " lỗi ở nhịp " + t, e);
                ket();
            }
        }
        void ket() {
            if (xong) return;
            xong = true;
            cancel(); ds.remove(this);
            for (Vat v : vat) { if (v.d != null) tongVat--; v.bo(); }
            vat.clear();
            if (khiKet != null) khiKet.run();
        }
        /** Tiến độ 0..1 trong đoạn [a, b) của cảnh. */
        double doan(int a, int b) { return Math.max(0, Math.min(1, (t - a) / (double) Math.max(1, b - a))); }

        private Vat them(Display d, boolean kiem) {
            Vat v = new Vat(d, kiem);
            if (d != null) tongVat++;
            vat.add(v);
            return v;
        }
        Vat vat(Material m, Location l) { return vat(m, l, -1); }
        /** sang >= 0: viền phát sáng màu đó. Vật sinh ra ở kích thước 0 để không nháy hình. */
        Vat vat(Material m, Location l, int sang) {
            boolean kiem = m.name().endsWith("_SWORD") || m.name().endsWith("_AXE");
            if (tongVat >= TRAN_VAT) return them(null, kiem);
            Location o = l.clone(); o.setYaw(0); o.setPitch(0);
            return them(w.spawn(o, ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(m));
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                chung(d);
                if (sang >= 0) { d.setGlowing(true); d.setGlowColorOverride(Color.fromRGB(sang)); }
            }), kiem);
        }
        /** Chữ triện lơ lửng, mặt chữ quay về +Z của hướng đặt. */
        Vat chu(String s, int rgb, Location l) {
            if (tongVat >= TRAN_VAT) return them(null, false);
            Location o = l.clone(); o.setYaw(0); o.setPitch(0);
            return them(w.spawn(o, TextDisplay.class, d -> {
                d.text(Component.text(s).color(TextColor.color(rgb)));
                d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                d.setLineWidth(4000);
                chung(d);
            }), false);
        }
        private void chung(Display d) {
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.FIXED);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setViewRange(3f);
            d.setTeleportDuration(2);
            d.setInterpolationDuration(2);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
        }
        void tieng(Location l, String ten, double to, double cao) { w.playSound(l, ten, (float) to, (float) cao); }

        /** Gây sát thương quanh tâm. motLan = mỗi địch chỉ dính một lần trong cả cảnh. */
        int trung(Location tam, double r, double luc, boolean motLan, Consumer<LivingEntity> them) {
            int c = 0;
            for (LivingEntity e : pl.thiTrien.quanh(p, tam, r, x -> !motLan || !daTrung.contains(x.getUniqueId()))) {
                daTrung.add(e.getUniqueId());
                danh(e, luc);
                if (them != null) them.accept(e);
                c++;
            }
            return c;
        }
        void danh(LivingEntity e, double luc) {
            if (luc <= 0) return;
            pl.thiTrien.heCanh = khoa == null ? null : ThiTrien.heCua(khoa);
            try { pl.thiTrien.danh(p, e, luc); } finally { pl.thiTrien.heCanh = null; }
        }
    }

    Canh dien(Player p, KyNang khoa, int dai, Consumer<Canh> nhip) {
        Canh c = new Canh(p, khoa, dai, nhip);
        ds.add(c);
        c.runTaskTimer(pl, 0L, 1L);
        return c;
    }
    boolean dangDien(Player p, KyNang k) { for (Canh c : ds) if (c.khoa == k && c.p.equals(p)) return true; return false; }
    boolean dangDaiChieu(Player p) { for (Canh c : ds) if (c.khoa != null && DocQuyen.dai(c.khoa) && c.p.equals(p)) return true; return false; }
    boolean con(Canh c) { return ds.contains(c); }
    void huy(Player p) { for (Canh c : new ArrayList<>(ds)) if (c.p.equals(p)) c.ket(); }
    void huyHet() { for (Canh c : new ArrayList<>(ds)) c.ket(); }

    // ---------- hướng ----------
    /** Xoay trục +Y (chiều dài kiếm, cột, xích) về hướng d. */
    static Quaternionf doc(Vector d) {
        if (d.lengthSquared() < 1e-6) return new Quaternionf();
        return new Quaternionf().rotationTo(0, 1, 0, (float) d.getX(), (float) d.getY(), (float) d.getZ());
    }
    /** Như doc() nhưng bản kiếm (mặt +Z) luôn quay về hướng mat, để cự kiếm không bị nhìn cạnh mỏng dính. */
    static Quaternionf docMat(Vector d, Vector mat) {
        Vector3f y = new Vector3f((float) d.getX(), (float) d.getY(), (float) d.getZ()), z = new Vector3f((float) mat.getX(), (float) mat.getY(), (float) mat.getZ());
        if (y.lengthSquared() < 1e-6f) return new Quaternionf();
        y.normalize(); Vector3f x = new Vector3f(y).cross(z);
        if (x.lengthSquared() < 1e-6f) return doc(d);
        x.normalize(); z = new Vector3f(x).cross(y);
        return new Quaternionf().setFromNormalized(new org.joml.Matrix3f(x, y, z));
    }
    /** Xoay mặt trước +Z về hướng d, giữ đầu hướng lên trời. */
    static Quaternionf nhin(Vector d) {
        double n = Math.max(1e-6, d.length());
        return new Quaternionf().rotateY((float) Math.atan2(d.getX(), d.getZ())).rotateX((float) -Math.asin(Math.max(-1, Math.min(1, d.getY() / n))));
    }
    static Quaternionf ngua(double goc) { return new Quaternionf().rotateY((float) goc).rotateX(-PI / 2); }  // chữ nằm ngửa trên đất
    static Quaternionf up(double goc) { return new Quaternionf().rotateY((float) goc).rotateX(PI / 2); }     // chữ úp xuống từ trời
    static Quaternionf quayY(double goc) { return new Quaternionf().rotateY((float) goc); }
    static Vector phang(Vector d) { Vector v = new Vector(d.getX(), 0, d.getZ()); return v.lengthSquared() < 1e-4 ? new Vector(0, 0, 1) : v.normalize(); }
    static Vector phai(Vector d) { Vector f = phang(d); return new Vector(-f.getZ(), 0, f.getX()); }
    static Location cong(Location l, double x, double y, double z) { return l.clone().add(x, y, z); }
    static Location cong(Location l, Vector v, double k) { return l.clone().add(v.getX() * k, v.getY() * k, v.getZ() * k); }
    static Location tron(Location tam, double r, double goc, double y) { return tam.clone().add(Math.cos(goc) * r, y, Math.sin(goc) * r); }
    static Location noi(Location a, Location b, double k) { return a.clone().add((b.getX() - a.getX()) * k, (b.getY() - a.getY()) * k, (b.getZ() - a.getZ()) * k); }
    static double em(double x) { return x * x * (3 - 2 * x); }
    static double vut(double x) { return x * x * x; }
    static double ham(double x) { return 1 - Math.pow(1 - x, 3); }

    // ---------- mô hình ghép ----------
    static Phan phan(Vat v, double x, double y, double z, double a, double b, double c) {
        return new Phan(v, new Vector3f((float) x, (float) y, (float) z), new Vector3f((float) a, (float) b, (float) c), new Quaternionf());
    }
    static void ghep(List<Phan> ds, Location goc, Quaternionf q, double s) {
        for (Phan f : ds) {
            Vector3f o = new Vector3f(f.lech).mul((float) s).rotate(q);
            f.v.dat(goc.clone().add(o.x, o.y, o.z), new Quaternionf(q).mul(f.xoay), f.co.x * s, f.co.y * s, f.co.z * s);
        }
    }
    /** Bàn tay xòe: ngón về +Z, lòng bàn tay về -Y. */
    static List<Phan> banTay(Canh c, Material m, Location l, int sang) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(m, l, sang), 0, 0, 0, 1.06, 0.3, 1.0));
        double[] dai = {0.72, 0.95, 1.02, 0.88};
        for (int i = 0; i < 4; i++) {
            double x = -0.405 + i * 0.27;
            b.add(phan(c.vat(m, l, sang), x, 0, 0.52 + dai[i] * 0.28, 0.23, 0.25, dai[i] * 0.54));
            b.add(phan(c.vat(m, l, sang), x, -0.05, 0.54 + dai[i] * 0.8, 0.2, 0.22, dai[i] * 0.46));
        }
        Phan cai = phan(c.vat(m, l, sang), 0.74, -0.03, 0.08, 0.26, 0.26, 0.78);
        cai.xoay.rotateY(0.65f);
        b.add(cai);
        return b;
    }
    /** Nắm đấm hướng về +Z. */
    static List<Phan> namDam(Canh c, Material m, Location l, int sang) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(m, l, sang), 0, 0, 0, 1.05, 0.95, 0.8));
        for (int i = 0; i < 4; i++) b.add(phan(c.vat(m, l, sang), -0.4 + i * 0.267, 0.06, 0.53, 0.245, 0.8, 0.34));
        b.add(phan(c.vat(m, l, sang), 0.12, -0.42, 0.5, 0.72, 0.24, 0.4));
        b.add(phan(c.vat(m, l, sang), 0, 0, -0.75, 0.74, 0.74, 0.8));
        return b;
    }

    /** Rồng: đầu, sừng và thân thuôn dần, bò theo đường cong f(s) với s tính bằng khối. */
    final class Rong {
        final List<Vat> than = new ArrayList<>(); final List<Phan> dau = new ArrayList<>(); final int n; final double co;
        Rong(Canh c, Material mThan, Material mDau, Material mSung, Location l, int n, double co, int sang) {
            this.n = n; this.co = co;
            for (int i = 0; i < n; i++) than.add(c.vat(mThan, l, i % 3 == 0 ? sang : -1));
            dau.add(phan(c.vat(mDau, l, sang), 0, 0, 0.1, 1.15, 0.95, 1.1));
            dau.add(phan(c.vat(mDau, l, sang), 0, 0.08, 0.98, 0.78, 0.42, 0.9));
            Phan ham = phan(c.vat(mDau, l), 0, -0.36, 0.85, 0.66, 0.2, 0.85); ham.xoay.rotateX(0.35f); dau.add(ham);
            for (int s = -1; s <= 1; s += 2) {
                Phan sung = phan(c.vat(mSung, l), s * 0.42, 0.75, -0.55, 0.17, 0.17, 1.25); sung.xoay.rotateY(s * -0.3f).rotateX(0.55f); dau.add(sung);
                dau.add(phan(c.vat(Material.SEA_LANTERN, l), s * 0.48, 0.24, 0.52, 0.24, 0.2, 0.24));
            }
        }
        /** s = quãng đường đầu rồng đã đi. Phần thân chưa ra khỏi điểm xuất phát thì còn ẩn. */
        void bo(DoubleFunction<Location> f, double s, int rgb) {
            Location d = f.apply(Math.max(0, s));
            Vector h = d.toVector().subtract(f.apply(Math.max(0, s - 0.6)).toVector());
            if (h.lengthSquared() < 1e-5) h = new Vector(0, 1, 0);
            ghep(dau, d, nhin(h), co);
            for (int i = 0; i < n; i++) {
                double si = s - (i + 0.8) * co * 0.72;
                if (si <= 0) { than.get(i).an(d); continue; }
                Location l = f.apply(si); Vector v = f.apply(si + 0.3).toVector().subtract(l.toVector());
                double to = co * (1 - 0.72 * i / n) * (i == 0 ? 0.85 : 1);
                // kéo đốt dài bằng đúng khoảng cách tới đốt sau để thân không hở khi rồng tăng tốc
                double dot = Math.min(co * 2.6, Math.max(co * 0.6, l.distance(f.apply(Math.max(0, si - co * 0.72))) * 1.25));
                than.get(i).dat(l, nhin(v), to * 0.9, to * 0.9, dot);
                if ((i + (int) (s * 2)) % 3 == 0) mau(cong(l, 0, to * 0.6, 0), rgb, 1.6f);
            }
        }
    }

    // ---------- nét vẽ bằng hạt (nhìn được từ xa) ----------
    static void mau(Location l, int rgb, float co) { HieuUng.hatMau(l, rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, co, 1, 0, 0, 0); }
    static void bui(Location l, int rgb, float co, int sl, double x, double y, double z) { HieuUng.hatMau(l, rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, co, sl, x, y, z); }
    static void vong(Location tam, double r, int rgb, float co, int n, double pha) { for (int i = 0; i < n; i++) mau(tron(tam, r, pha + i * 2 * Math.PI / n, 0), rgb, co); }
    static void doanThang(Location a, Location b, int rgb, float co, double buoc) {
        int n = Math.max(1, (int) (a.distance(b) / buoc));
        for (int i = 0; i <= n; i++) mau(noi(a, b, i / (double) n), rgb, co);
    }
    /** Trận đồ: hai vòng ngoài, sao nhiều cánh và vòng trong quay ngược chiều. */
    static void tranDo(Location tam, double r, int canh, double pha, int rgb1, int rgb2) {
        vong(tam, r, rgb1, 1.3f, (int) Math.min(72, 14 + r * 6), pha);
        vong(tam, r * 0.88, rgb2, 0.9f, (int) Math.min(48, 10 + r * 4), -pha);
        vong(tam, r * 0.4, rgb2, 1.0f, (int) Math.min(30, 8 + r * 3), -pha * 1.6);
        int nhay = Math.max(1, (canh - 1) / 2);
        for (int i = 0; i < canh; i++)
            doanThang(tron(tam, r * 0.88, pha + i * 2 * Math.PI / canh, 0), tron(tam, r * 0.88, pha + (i + nhay) * 2 * Math.PI / canh, 0), rgb1, 0.9f, Math.max(0.45, r * 0.11));
    }
    /** Trận đồ cho đại trận bán kính lớn: hạt to và dày theo chu vi để nét vẫn liền; gọi thưa nhịp (6 tick trở lên). */
    static void daiTran(Location tam, double r, int canh, double pha, int rgb1, int rgb2) {
        vong(tam, r, rgb1, 2.6f, (int) Math.min(170, 14 + r * 5), pha);
        vong(tam, r * 0.88, rgb2, 1.8f, (int) Math.min(110, 10 + r * 3.5), -pha);
        vong(tam, r * 0.4, rgb2, 2f, (int) Math.min(60, 8 + r * 2.5), -pha * 1.6);
        int nhay = Math.max(1, (canh - 1) / 2);
        for (int i = 0; i < canh; i++)
            doanThang(tron(tam, r * 0.88, pha + i * 2 * Math.PI / canh, 0), tron(tam, r * 0.88, pha + (i + nhay) * 2 * Math.PI / canh, 0), rgb1, 2f, Math.max(0.6, r * 0.06));
    }
    /** Trận ấn dựng đứng trước mặt người thi pháp. */
    static void anDung(Location tam, Vector h, double r, double pha, int rgb) {
        Vector a = phai(h), b = a.clone().crossProduct(h.clone().normalize());
        for (int i = 0; i < 26; i++) {
            double g = pha + i * 2 * Math.PI / 26;
            mau(cong(cong(tam, a, Math.cos(g) * r), b, Math.sin(g) * r), rgb, 1.1f);
        }
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            double g1 = -pha + i * 2 * Math.PI / 5, g2 = g1 + 4 * Math.PI / 5, k = j / 5.0;
            mau(cong(cong(tam, a, (Math.cos(g1) * (1 - k) + Math.cos(g2) * k) * r * 0.85), b, (Math.sin(g1) * (1 - k) + Math.sin(g2) * k) * r * 0.85), rgb, 0.8f);
        }
    }
    static void cau(Location tam, double r, int rgb, float co, int n, double pha) {
        for (int i = 0; i < n; i++) {
            double y = 1 - 2 * (i + 0.5) / n, k = Math.sqrt(1 - y * y), g = i * 2.399963 + pha;
            mau(cong(tam, Math.cos(g) * k * r, y * r, Math.sin(g) * k * r), rgb, co);
        }
    }
    /** Tia sét gãy khúc, có nhánh. */
    static void set(Location a, Location b, int rgb, double lech, int nhanh) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int n = Math.max(3, (int) (a.distance(b) / 1.6));
        Location cu = a;
        for (int i = 1; i <= n; i++) {
            Location m = noi(a, b, i / (double) n);
            if (i < n) m.add(r.nextDouble(-lech, lech), r.nextDouble(-lech, lech) * 0.4, r.nextDouble(-lech, lech));
            doanThang(cu, m, rgb, 1.5f, 0.4);
            HieuUng.hat(m, "ELECTRIC_SPARK", 2, 0.1, 0.1, 0.1, 0.05);
            if (nhanh > 0 && i % 4 == 2 && i < n) set(m, cong(m, r.nextDouble(-3, 3), -2.5, r.nextDouble(-3, 3)), rgb, lech * 0.7, nhanh - 1);
            cu = m;
        }
    }
}
