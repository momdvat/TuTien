package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleFunction;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Chiêu đặc quyền của tám bộ công pháp. Mỗi chiêu là một cảnh có mở màn, cao trào và thu thế. */
final class PhapThuat {
    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl;
    final PhapTuong pt;

    PhapThuat(TuTienPlugin pl) { this.pl = pl; this.pt = new PhapTuong(pl); }

    // ==================== tiện ích ====================
    static double rd(double a, double b) { return b <= a ? a : ThreadLocalRandom.current().nextDouble(a, b); }

    /** Điểm đang ngắm: chân kẻ địch nếu trúng, nếu không thì mặt khối hoặc cuối tầm. */
    Location ngam(Player p, double xa) {
        Location m = p.getEyeLocation(); double dai = Math.max(xa, CanBang.tamPhep(pl, p));
        RayTraceResult r = p.getWorld().rayTrace(m, m.getDirection(), dai, FluidCollisionMode.NEVER, true, CanBang.beRong(1.0, dai), e -> pl.thiTrien.trung(p, e));
        if (r == null) return cong(m, m.getDirection(), Math.min(dai, xa * 1.6));
        if (r.getHitEntity() != null) return r.getHitEntity().getLocation();
        return cong(r.getHitPosition().toLocation(p.getWorld()), m.getDirection(), -0.3);
    }
    /** Hạ điểm xuống mặt đất (tối đa 24 khối), không có đất thì giữ nguyên. */
    static Location san(Location l) {
        RayTraceResult r = l.getWorld().rayTraceBlocks(cong(l, 0, 1.2, 0), new Vector(0, -1, 0), 25, FluidCollisionMode.NEVER, true);
        Location k = r == null ? l.clone() : r.getHitPosition().toLocation(l.getWorld());
        k.setYaw(0); k.setPitch(0);
        return k.add(0, 0.06, 0);
    }
    /** Đẩy quái; người chơi thật thì không đẩy để không gây cờ anticheat. */
    static void day(LivingEntity e, Vector v) { if (!(e instanceof Player)) e.setVelocity(v); }
    static void keo(LivingEntity e, Location tam, double luc) {
        Vector v = tam.toVector().subtract(e.getLocation().toVector()).setY(0);
        if (v.lengthSquared() > 1) day(e, v.normalize().multiply(luc).setY(0.08));
    }
    private void hoiMau(Player p, double x) { if (!p.isDead() && x > 0) p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + x)); }
    private static void hieu(LivingEntity e, PotionEffectType t, int tick, int cap) { e.addPotionEffect(new PotionEffect(t, tick, cap, false, true, false)); }
    static boolean vongLinh(Entity e) { return e instanceof Zombie || e instanceof AbstractSkeleton || e instanceof Phantom || e instanceof Wither || e instanceof Zoglin || e instanceof SkeletonHorse || e instanceof ZombieHorse; }
    static double goc(Vector h) { return Math.atan2(h.getX(), h.getZ()); }

    /** Nối hai điểm bằng một khối kéo dài: tay, xích, cột sáng. */
    static void khuc(Vat v, Location a, Location b, double day) {
        Vector d = b.toVector().subtract(a.toVector());
        v.dat(noi(a, b, 0.5), doc(d), day, Math.max(0.01, d.length()), day);
    }
    /** Sóng xung kích lan trên mặt đất. */
    static void song(Location tam, double r, int rgb, float co) { vong(cong(tam, 0, 0.15, 0), r, rgb, co, (int) Math.min(80, 12 + r * 6), r); }

    /** Sóng xung kích cho bán kính lớn: hạt dày theo chu vi nên không đứt nét. */
    static void songLon(Location tam, double r, int rgb, float co) { if (r > 0.2) vong(cong(tam, 0, 0.25, 0), r, rgb, co, (int) Math.min(170, 12 + r * 5), r); }
    /** Chân đất tại một điểm trên vòng trận; chưa load chunk hoặc địa hình lệch quá 8 khối thì lấy cao độ tâm trận. */
    static Location chanTran(Location g, double r, double a) {
        Location t = tron(g, r, a, 8);
        if (!t.getWorld().isChunkLoaded(t.getBlockX() >> 4, t.getBlockZ() >> 4)) {
            t.setY(g.getY());
            return t;
        }
        Location l = san(t);
        if (Math.abs(l.getY() - g.getY()) > 7.9) l.setY(g.getY());
        return l;
    }

    // ==================== điều kiện ba thanh kiếm ====================
    static final int KIEM_CAN = 3;
    /** Đếm kiếm mang theo: thanh nóng, túi đồ và tay trái. */
    static int demKiem(Player p) {
        int n = 0;
        for (org.bukkit.inventory.ItemStack i : p.getInventory().getContents()) if (i != null && i.getType().name().endsWith("_SWORD")) n += i.getAmount();
        return n;
    }
    boolean canBaKiem(KyNang k) { return k == KyNang.KK_TRU_TIEN || k == KyNang.KK_THIEN_MON && pl.getConfig().getBoolean("ky-nang.thien-mon-can-ba-kiem", false); }
    /** Thiếu kiếm thì báo và trả về false; phải gọi trước khi trừ linh lực, hồi chiêu hay phản phệ. */
    boolean duKiem(Player p) {
        int n = demKiem(p); if (n >= KIEM_CAN) return true;
        pl.thanhNho(p, "&cCần mang theo ít nhất " + KIEM_CAN + " thanh kiếm trong người để khai mở kiếm trận! &7(Hiện có " + n + "/" + KIEM_CAN + ")");
        p.playSound(p.getLocation(), "block.anvil.land", 0.4f, 1.8f);
        return false;
    }

    private Location dau(Player p) { return p.getEyeLocation(); }

    // ==================== vào chiêu ====================
    /** Trả về false nếu chiêu này của người chơi vẫn đang diễn (chưa trừ linh lực). */
    boolean thiTrien(Player p, KyNang k, double luc, int cap, NguoiChoi n) {
        if (pt.dangDien(p, k)) { pl.thanhNho(p, "&7" + k.ten + " vẫn còn đang vận chuyển..."); return false; }
        switch (k) {
            case KK_KIEM_KHI -> kiemKhi(p, luc, 0x9FE8FF, 2.6 + 0.5 * Math.max(0, n.canhGioi - 1), CanBang.tamPhep(pl, p), k);
            case KK_PHAN_QUANG -> phanQuang(p, luc);
            case KK_THANH_LIEN -> thanhLien(p, luc);
            case KK_THIEN_MON -> thienMon(p, luc);
            case KK_KIEM_HA -> kiemHa(p, luc);
            case KK_TRU_TIEN -> { return pl.truTien.mo(p, luc, cap, n); }
            case TH_BANG_SON -> bangSon(p, luc);
            case TH_LONG_TUONG -> longTuong(p, luc);
            case TH_KIM_THAN -> kimThan(p, n, cap);
            case TH_CU_LINH -> cuLinh(p, luc);
            case DA_THAI_CUC -> thaiCuc(p, luc);
            case DA_BAT_QUAI -> batQuai(p, luc);
            case DA_TU_TUONG -> tuTuong(p, luc);
            case DA_TAM_THANH -> tamThanh(p, luc);
            case PH_VAN_TU -> vanTu(p, luc);
            case PH_KIM_CHUNG -> kimChung(p, n, cap);
            case PH_NHU_LAI -> nhuLai(p, luc);
            case PH_DAI_NHAT -> daiNhat(p, luc);
            case MA_MA_TRAO -> maTrao(p, luc);
            case MA_TOA_LIEN -> toaLien(p, luc, cap);
            case MA_GIAI_THE -> { return giaiThe(p, cap); }
            case MA_MA_VUC -> maVuc(p, luc);
            case HU_HUYET_NHAN -> huyetNhan(p, luc);
            case HU_HUYET_DON -> { return huyetDon(p, luc); }
            case HU_HUYET_LIEN -> huyetLien(p, luc);
            case HU_HUYET_LONG -> huyetLong(p, luc);
            case HU_HUYET_HAI -> huyetHai(p, luc);
            case HO_QUY_HOA -> quyHoa(p, luc);
            case HO_BACH_COT -> bachCot(p, luc);
            case HO_HON_PHIEN -> honPhien(p, luc);
            case HO_QUY_MON -> quyMon(p, luc);
            case LO_CHUONG_TAM -> chuongTam(p, luc);
            case LO_LOI_LONG -> loiLong(p, luc);
            case LO_LOI_TRI -> loiTri(p, luc);
            case LO_THAN_LOI -> thanLoi(p, luc);
            default -> { return pl.docQuyen.thiTrien(p, k, luc, cap, n); }
        }
        return true;
    }

    /** Đốn ngộ: trận đồ mở dưới chân, chữ NGỘ bay lên. */
    void ngoDao(Player p, BoCongPhap bo) {
        pt.dien(p, null, 60, c -> {
            Location g = cong(p.getLocation(), 0, 0.1, 0);
            if (c.t == 0) { c.chu("悟", bo.rgb, g); c.chu("悟", bo.rgb, g); c.tieng(g, "block.beacon.power_select", 1, 1.3); c.tieng(g, "block.amethyst_block.chime", 1, 0.7); }
            double k = ham(c.doan(0, 40)), a = c.t * 0.1;
            c.vat.get(0).dat(cong(g, 0, 2.4 + k * 1.6, 0), quayY(a), 7 * k * (1 - c.doan(50, 60)));
            c.vat.get(1).dat(cong(g, 0, 2.4 + k * 1.6, 0), quayY(a + Math.PI), 7 * k * (1 - c.doan(50, 60)));
            if (c.t % 3 == 0) tranDo(g, 3.2 * k + 0.3, 8, a, bo.rgb, 0xFFFFFF);
            for (int i = 0; i < 4; i++) mau(tron(g, 1.4, a * 3 + i * PI2 / 4, (c.t % 30) * 0.12), bo.rgb, 1.3f);
        });
    }

    // ==================== KIẾM TU ====================
    /** Kiếm khí trăng khuyết: cung lưỡi liềm nghiêng theo đường chém, bay thẳng và xuyên địch. */
    void kiemKhi(Player p, double luc, int rgb, double R, double tam, KyNang khoa) {
        Location m = cong(dau(p), 0, -0.35, 0); Vector h = m.getDirection().normalize();
        Quaternionf q = nhin(h).rotateZ((float) rd(-0.9, 0.9));
        RayTraceResult r = p.getWorld().rayTraceBlocks(m, h, tam, FluidCollisionMode.NEVER, true);
        double xa = r == null ? tam : r.getHitPosition().distance(m.toVector());
        int n = khoa == null ? 7 : 13; double tocDo = Math.max(2.4, xa / 30);
        m.getWorld().playSound(m, "entity.player.attack.sweep", khoa == null ? 0.5f : 1.2f, khoa == null ? 1.5f : 0.7f);
        if (khoa != null) m.getWorld().playSound(m, "item.trident.riptide_2", 0.8f, 1.6f);
        pt.dien(p, khoa, (int) (xa / tocDo) + 6, c -> {
            if (c.t == 0) for (int i = 0; i < n; i++) c.vat(i % 3 == 1 ? Material.WHITE_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS, m, rgb);
            double di = Math.min(xa, 1 + c.t * tocDo), lon = Math.min(1, 0.45 + c.t * 0.14), tan = 1 - c.doan(c.dai - 5, c.dai);
            Location g = cong(m, h, di);
            for (int i = 0; i < n; i++) {
                double a = (i / (n - 1.0) - 0.5) * 2.7;
                org.joml.Vector3f o = new org.joml.Vector3f((float) (Math.sin(a) * R * lon), 0, (float) ((Math.cos(a) - 1) * R * lon)).rotate(q);
                Quaternionf qi = new Quaternionf(q).rotateY((float) a);
                Location l = cong(g, o.x, o.y, o.z);
                c.vat.get(i).dat(l, qi, R * lon * 2.9 / n, 0.07 * tan, R * 0.32 * Math.cos(a * 0.55) * tan);
                if (i % 2 == c.t % 2) mau(l, rgb, 1.2f);
            }
            if (di < xa || c.t < 2) c.trung(g, R * 0.95, luc, true, e -> HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "SWEEP_ATTACK", 2, 0.3, 0.3, 0.3, 0));
            else if (khoa != null && !c.daTrung.contains(p.getUniqueId())) { c.daTrung.add(p.getUniqueId()); HieuUng.hat(g, "FLASH", 1, 0, 0, 0, 0); bui(g, rgb, 1.5f, 24, 0.8, 0.8, 0.8); }
        });
    }

    private void phanQuang(Player p, double luc) {
        int n = 7; Location[] tu = new Location[n]; LivingEntity[] dich = new LivingEntity[n]; Location[] diem = new Location[n];
        pt.dien(p, KyNang.KK_PHAN_QUANG, 74, c -> {
            Location m = dau(p); Vector h = phang(m.getDirection()), ph = phai(h);
            if (c.t == 0) { for (int i = 0; i < n; i++) c.vat(Material.GOLDEN_SWORD, m, 0xFFE9A0); c.tieng(m, "item.trident.return", 1, 1.4); }
            for (int i = 0; i < n; i++) {
                int ban = 24 + i * 5, bay = 9; Vat v = c.vat.get(i); double k = ham(c.doan(i * 2, 14 + i * 2));
                double a = (i - 3) * 0.34;
                Location cho = cong(cong(m, h, -0.9), ph, Math.sin(a) * 2.2 * k).add(0, 0.2 + Math.cos(a) * 1.5 * k + Math.sin(c.t * 0.2 + i) * 0.06, 0);
                if (c.t < ban) { v.dat(cho, doc(ph.clone().multiply(Math.sin(a) * 0.7).setY(1)), 1.1 * k, 1.35 * k, 1.1 * k); if (c.t % 4 == 0) mau(cho, 0xFFE9A0, 0.8f); continue; }
                if (c.t == ban) {
                    tu[i] = cho; Location g = ngam(p, 26);
                    List<LivingEntity> ds = pl.thiTrien.quanh(p, g, 9, null);
                    dich[i] = ds.isEmpty() ? null : ds.get(i % ds.size()); diem[i] = g;
                    c.tieng(cho, "item.trident.throw", 0.8, 1.5 + i * 0.05);
                }
                if (c.t > ban + bay) { v.an(cho); continue; }
                if (dich[i] != null && dich[i].isValid() && dich[i].getWorld() == c.w) diem[i] = cong(dich[i].getLocation(), 0, dich[i].getHeight() * 0.6, 0);
                double t = c.doan(ban, ban + bay); Vector cung = ph.clone().multiply((i - 3) * 1.1 * Math.sin(t * Math.PI)).setY(Math.sin(t * Math.PI) * 1.6);
                Location l = noi(tu[i], diem[i], vut(t) * 0.6 + t * 0.4).add(cung);
                double t2 = Math.min(1, t + 0.05); Vector c2 = ph.clone().multiply((i - 3) * 1.1 * Math.sin(t2 * Math.PI)).setY(Math.sin(t2 * Math.PI) * 1.6);
                Vector hd = noi(tu[i], diem[i], vut(t2) * 0.6 + t2 * 0.4).add(c2).toVector().subtract(l.toVector());
                v.dat(l, doc(hd.lengthSquared() < 1e-4 ? diem[i].toVector().subtract(tu[i].toVector()) : hd), 1.1, 1.7, 1.1);
                mau(l, 0xFFE9A0, 1.3f); HieuUng.hat(l, "END_ROD", 1, 0, 0, 0, 0.01);
                if (c.t == ban + bay) { c.trung(diem[i], 1.8, luc * 0.24, false, null); bui(diem[i], 0xFFE9A0, 1.4f, 12, 0.4, 0.4, 0.4); HieuUng.hat(diem[i], "CRIT", 10, 0.3, 0.3, 0.3, 0.3); c.tieng(diem[i], "entity.player.attack.crit", 0.7, 1.3); }
            }
        });
    }

    private void thanhLien(Player p, double luc) {
        Location g = san(ngam(p, 24));
        pt.dien(p, KyNang.KK_THANH_LIEN, 70, c -> {
            if (c.t == 0) { for (int i = 0; i < 24; i++) c.vat(i < 16 ? Material.DIAMOND_SWORD : Material.IRON_SWORD, g, i < 16 ? 0x50F0C0 : 0xE0FFFF); c.chu("蓮", 0x70FFD8, g); c.tieng(g, "block.amethyst_block.resonate", 1.2, 0.8); }
            double mo = ham(c.doan(0, 26)), khep = em(c.doan(34, 44)), no = ham(c.doan(46, 58)), tan = 1 - c.doan(56, 68), xoay = c.t * 0.05 + khep * 2.2;
            for (int i = 0; i < 24; i++) {
                boolean ngoai = i < 16; int m = ngoai ? 16 : 8; double a = xoay * (ngoai ? 1 : -1.4) + i * PI2 / m;
                double nga = (ngoai ? (i % 2 == 0 ? 1.15 : 0.8) : 0.4) * mo * (1 - khep) + no * 1.25, r = (ngoai ? 1.5 : 0.6) * mo + no * 9;
                Vector d = new Vector(Math.cos(a) * Math.sin(nga), Math.cos(nga), Math.sin(a) * Math.sin(nga));
                double dai = (ngoai ? 2.3 : 1.7) * mo;
                Location l = cong(cong(g, Math.cos(a) * r, 0.2 + no * 1.2, Math.sin(a) * r), d, dai * 0.6);
                c.vat.get(i).dat(l, doc(d), dai * 0.75 * tan, dai * tan, dai * tan);
                if ((i + c.t) % 6 == 0) mau(cong(l, d, dai * 0.6), 0x70FFD8, 1.1f);
            }
            c.vat.get(24).dat(g, ngua(xoay), 22 * mo * tan);
            if (c.t % 3 == 0 && c.t < 46) tranDo(g, 4.6 * mo, 8, -xoay, 0x40E0B0, 0xC0FFF0);
            if (c.t == 14 || c.t == 26) { c.trung(g, 4.8, luc * 0.22, false, e -> keo(e, g, 0.35)); c.tieng(g, "entity.player.attack.sweep", 1, 1.4); }
            if (c.t == 46) { c.trung(g, 7, luc * 0.75, false, e -> day(e, e.getLocation().toVector().subtract(g.toVector()).setY(0).add(new Vector(0.01, 0, 0)).normalize().multiply(0.9).setY(0.5))); c.tieng(g, "block.glass.break", 1.4, 0.6); c.tieng(g, "entity.generic.explode", 0.8, 1.5); HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 1, 0, 0, 0, 0); }
            if (c.t >= 46 && c.t < 58) song(g, no * 9, 0x70FFD8, 1.6f);
        });
    }

    /** Số vật thể của một cổng; chữ và cự kiếm của chiêu xếp ngay sau đó. */
    private static final int SO_CONG = 16;
    private static double dayTru(double rong) { return Math.max(0.9, rong * 0.13); }
    private static double caoXa(double cao) { return Math.max(0.8, cao * 0.085); }
    /** Độ cao tâm tấm biển đề chữ, tính từ chân cổng. */
    private static double caoBien(double rong, double cao) { return cao + caoXa(cao) + dayTru(rong) * 0.45 + rong * 0.13; }
    private static double tongCao(double rong, double cao) { return caoBien(rong, cao) + rong * 0.13 + dayTru(rong) * 2.4; }

    /** Thứ tự: trụ 0-1, xà 2, mái dưới 3, cánh 4-5, biển 6, mái trên 7, chóp 8, bệ 9-10, đầu đao 11-14, màn linh quang 15. */
    private static void taoCong(PhapTuong.Canh c, Location l, Material tru, Material xa, Material mai, Material canh, Material man, int sang) {
        Material[] m = {tru, tru, xa, mai, canh, canh, xa, mai, mai, xa, xa, mai, mai, mai, mai, man};
        for (int i = 0; i < SO_CONG; i++) c.vat(m[i], l, i == 3 || i == 7 ? sang : -1);
    }
    /** Cổng đứng hai tầng mái, mọi độ dày tính theo rong/cao. mo: 0 khép kín, 1 hai cánh quay quanh bản lề vào trong. */
    private static void dungCong(PhapTuong.Canh c, int tu, Location chan, Quaternionf q, double rong, double cao, double hien, double mo) {
        double T = dayTru(rong), D = Math.max(0.25, T * 0.36), hx = caoXa(cao), hm = T * 0.45, hb = rong * 0.26, long_ = rong - T;
        double m1 = cao + hx + hm / 2, bien = caoBien(rong, cao), m2 = bien + hb / 2 + hm * 0.45, r1 = rong + T * 3.2, r2 = rong * 0.9 + T;
        for (int s = -1; s <= 1; s += 2) {
            int k = s < 0 ? 0 : 1; double goc = -s * mo * 1.5, nua = long_ / 2;
            khoiCong(c, tu + k, chan, q, 0, s * rong / 2, cao / 2, 0, T, cao, T, hien);
            khoiCong(c, tu + 9 + k, chan, q, 0, s * rong / 2, T * 0.3, 0, T * 1.5, T * 0.6, T * 1.5, hien);
            // tâm cánh quay quanh bản lề đặt sát mép trong của trụ nên không hở khe ở mọi góc mở
            Quaternionf qc = new Quaternionf(q).rotateY((float) goc);
            org.joml.Vector3f o = new org.joml.Vector3f((float) (s * nua), (float) (cao / 2), 0).add(new org.joml.Vector3f((float) (-s * nua / 2), 0, 0).rotateY((float) goc)).mul((float) hien).rotate(q);
            c.vat.get(tu + 4 + k).dat(cong(chan, o.x, o.y, o.z), qc, nua * hien, cao * hien, D * hien);
            khoiCong(c, tu + 11 + k, chan, q, s * 0.5, s * (r1 / 2 + T * 0.45), m1 + T * 0.4, 0, T * 1.6, hm * 0.9, T * 2, hien);
            khoiCong(c, tu + 13 + k, chan, q, s * 0.5, s * (r2 / 2 + T * 0.4), m2 + T * 0.36, 0, T * 1.4, hm * 0.8, T * 1.7, hien);
        }
        khoiCong(c, tu + 2, chan, q, 0, 0, cao + hx / 2, 0, rong + T * 1.7, hx, T * 1.2, hien);
        khoiCong(c, tu + 3, chan, q, 0, 0, m1, 0, r1, hm, T * 2.3, hien);
        khoiCong(c, tu + 6, chan, q, 0, 0, bien, 0, rong * 0.76, hb, T * 0.9, hien);
        khoiCong(c, tu + 7, chan, q, 0, 0, m2, 0, r2, hm * 0.9, T * 1.9, hien);
        khoiCong(c, tu + 8, chan, q, 0, 0, m2 + hm * 0.45 + T * 0.7, 0, T * 0.8, T * 1.4, T * 0.8, hien);
        khoiCong(c, tu + 15, chan, q, 0, 0, cao / 2, T * 0.3, long_ * mo, mo < 0.03 ? 0 : cao, mo < 0.03 ? 0 : 0.08, hien);
    }
    private static void khoiCong(PhapTuong.Canh c, int i, Location chan, Quaternionf q, double nghieng, double x, double y, double z, double a, double b, double d, double hien) {
        c.vat.get(i).dat(diaPhuong(chan, q, x * hien, y * hien, z * hien), nghieng == 0 ? q : new Quaternionf(q).rotateZ((float) nghieng), a * hien, b * hien, d * hien);
    }

    private void thienMon(Player p, double luc) {
        final double W = 18, H = 25, NO = 18; final int CAM = 68; // nhịp cự kiếm cắm đất
        Location g = san(ngam(p, 32)); Vector h = phang(dau(p).getDirection()), nguoc = h.clone().multiply(-1), ph = phai(h);
        Location cua = cong(g, h, 23).add(0, 14, 0); Quaternionf q = nhin(nguoc); Location tamCua = cong(cua, 0, H * 0.45, 0);
        Vector bay = g.toVector().subtract(tamCua.toVector()); double xa = bay.length(), dai = 19, nuaKiem = dai * 0.7;
        Vector mat = nguoc.clone().setY(0.6); double cuoi = 1 - (nuaKiem - 3.5) / xa; // mũi kiếm lún 3.5 khối dưới đất
        pl.sieuPham.mo(p, SieuPham.Kieu.THIEN_MON, g, pl.sieuPham.u(p), NO, luc, 140, CAM);
        pt.dien(p, KyNang.KK_THIEN_MON, 140, c -> {
            if (c.t == 0) {
                taoCong(c, cua, Material.QUARTZ_PILLAR, Material.GOLD_BLOCK, Material.GOLD_BLOCK, Material.QUARTZ_BLOCK, Material.WHITE_STAINED_GLASS, 0xFFF3C0);
                c.chu("天門", 0xB02000, cua); c.vat(Material.DIAMOND_SWORD, cua, 0xBFF6FF);
                c.tieng(p.getLocation(), "block.end_portal.spawn", 1.2, 0.8); c.tieng(g, "block.bell.resonate", 3, 0.5);
            }
            if (c.t == 12 || c.t == 24) c.tieng(g, "block.bell.use", 3, 0.5);
            if (c.t == 26) { c.tieng(g, "block.iron_door.open", 3, 0.5); c.tieng(g, "block.beacon.activate", 3, 0.6); }
            double hien = ham(c.doan(0, 26)) * (1 - em(c.doan(114, 138))), mo = em(c.doan(26, 50)) * (1 - em(c.doan(84, 114)));
            dungCong(c, 0, cua, q, W, H, hien, mo);
            c.vat.get(SO_CONG).dat(diaPhuong(cua, q, 0, caoBien(W, H) * hien, (dayTru(W) * 0.45 + 0.15) * hien), q, 20 * hien);
            Vat kiem = c.vat.get(SO_CONG + 1);
            if (c.t >= 42) {
                double lo = em(c.doan(42, 58)), roi = vut(c.doan(56, CAM)), tan = 1 - em(c.doan(104, 124)), rung = c.t >= CAM && c.t < CAM + 10 ? Math.sin(c.t * 2.4) * 0.25 * (1 - c.doan(CAM, CAM + 10)) : 0;
                double k = -nuaKiem / xa * (1 - lo) + roi * cuoi; Location l = cong(cong(tamCua, bay, k), ph, rung);
                kiem.dat(l, docMat(bay, mat), 12 * lo * tan, dai * lo, 22 * lo * tan);
                if (roi > 0 && roi < 1) for (int i = 0; i < 8; i++) bui(cong(l, bay, -0.06 * i), i % 2 == 0 ? 0xBFF6FF : 0xFFFFFF, 3.6f, 4, 1.4, 1.4, 1.4);
            }
            if (c.t % 2 == 0 && hien > 0.5) for (int i = 0; i < 5; i++) HieuUng.hat(cong(cong(cua, ph, rd(-13, 13)), h, rd(-3, 3)), "CLOUD", 1, 0.6, 0.2, 0.6, 0.01); // mây dưới chân cổng
            if (mo > 0.1 && c.t % 2 == 0) for (int i = 0; i < 18; i++) mau(cong(cong(cong(tamCua, ph, rd(-7, 7) * mo), nguoc, rd(1, 9)), 0, rd(-11, 11), 0), 0xFFF6D0, 3f);
            if (c.t < CAM && c.t % 6 == 0) daiTran(g, NO * ham(c.doan(0, 44)), 8, c.t * 0.03, 0xFFE070, 0xBFF6FF);
            if (c.t == 56) { c.tieng(g, "item.trident.riptide_3", 3, 0.5); c.tieng(g, "entity.ender_dragon.flap", 3, 0.5); }
            if (c.t == CAM) {
                c.trung(g, NO, luc, false, e -> day(e, new Vector(0, 0.9, 0)));
                HieuUng.hat(cong(g, 0, 1.5, 0), "EXPLOSION_HUGE", 6, 5, 1.5, 5, 0); HieuUng.hat(cong(g, 0, 2, 0), "FLASH", 3, 1, 1, 1, 0);
                c.tieng(g, "entity.generic.explode", 4, 0.5); c.tieng(g, "block.anvil.land", 3, 0.5); c.tieng(g, "entity.lightning_bolt.thunder", 4, 0.6);
                pl.docQuyen.daBat(p, g, 9, 26);
            }
            if (c.t >= CAM && c.t < CAM + 22) { double k = ham(c.doan(CAM, CAM + 22)) * (NO + 4); songLon(g, k, 0xBFF6FF, 3.4f); songLon(g, k * 0.7, 0xFFE070, 2.8f); }
        });
    }

    private void kiemHa(Player p, double luc) {
        Location m = dau(p); Vector h = m.getDirection().normalize(), ph = phai(h); Location g = ngam(p, 26); double xa = Math.max(10, g.distance(m)), toc = Math.max(0.95, (xa + 22) / 74); int n = 72;
        Vector dh = cong(g, 0, 1, 0).toVector().subtract(m.toVector()).normalize();
        double[][] lech = new double[n][3]; for (double[] x : lech) for (int j = 0; j < 3; j++) x[j] = rd(-1, 1);
        // từ sau lưng cuộn lên, uốn chữ S qua mục tiêu rồi vút lên trời
        DoubleFunction<Location> f = s -> {
            double t = (s - 8) / xa;
            return cong(cong(m, dh, s - 8), ph, Math.sin(s * 0.33) * (2.6 - 1.8 * Math.min(1, Math.max(0, t)))).add(0, s < 8 ? (8 - s) * 0.45 : t > 1 ? (t - 1) * (t - 1) * xa * 1.6 : 0.3, 0);
        };
        pt.dien(p, KyNang.KK_KIEM_HA, 96, c -> {
            if (c.t == 0) { Material[] ms = {Material.DIAMOND_SWORD, Material.IRON_SWORD, Material.DIAMOND_SWORD, Material.GOLDEN_SWORD}; for (int i = 0; i < n; i++) c.vat(ms[i % 4], f.apply(0), i % 6 == 0 ? 0x80D8FF : -1); c.tieng(m, "entity.elder_guardian.curse", 0.7, 1.7); c.tieng(m, "item.trident.riptide_3", 1.4, 0.8); }
            double s = c.t * toc, het = xa + 16;
            for (int i = c.t % 2; i < n; i += 2) { // so le hai nhịp cho nhẹ mạng, nội suy phía client lấp phần còn lại
                double si = s - i * 0.52; Vat v = c.vat.get(i);
                if (si <= 0 || si >= het) { v.an(f.apply(Math.max(0, Math.min(het, si)))); continue; }
                Location l = f.apply(si); Vector d = f.apply(si + 0.4).toVector().subtract(l.toVector());
                double a = si * 0.5 + lech[i][0] * 3, r = 0.55 + Math.abs(lech[i][1]) * 1.0;
                l = cong(l, ph, Math.cos(a) * r).add(0, Math.sin(a) * r, 0); double hien = Math.min(1, Math.min(si, het - si) / 3);
                v.dat(l, doc(d).rotateY((float) (lech[i][2] * 3)), 1.5 * hien, 2.1 * hien, 1.5 * hien);
                if (i % 4 < 2) mau(l, i % 3 == 0 ? 0xFFFFFF : 0x70C8FF, 1.5f);
            }
            if (c.t % 9 == 8) {
                c.daTrung.clear();
                for (double x = 9; x < Math.min(het, s); x += 3) if (x > s - n * 0.52) c.trung(f.apply(x), 3.2, luc * 0.21, true, e -> HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "SWEEP_ATTACK", 1, 0.3, 0.3, 0.3, 0));
                c.tieng(f.apply(Math.min(het, Math.max(8, s - 6))), "entity.player.attack.sweep", 1.2, 0.8 + c.t * 0.006);
            }
        });
    }

    // ==================== THỂ TU ====================
    private void bangSon(Player p, double luc) {
        Location m = cong(dau(p), 0, -0.3, 0); Vector h = m.getDirection().normalize(); Quaternionf q = nhin(h);
        RayTraceResult r = p.getWorld().rayTraceBlocks(m, h, Math.min(48, CanBang.tamPhep(pl, p)), FluidCollisionMode.NEVER, true); double xa = r == null ? Math.min(48, CanBang.tamPhep(pl, p)) : r.getHitPosition().distance(m.toVector());
        List<Phan> tay = new ArrayList<>();
        pt.dien(p, KyNang.TH_BANG_SON, 32, c -> {
            if (c.t == 0) { tay.addAll(namDam(c, Material.CRACKED_STONE_BRICKS, m, 0xFFB030)); for (int i = 0; i < 14; i++) c.vat(i % 2 == 0 ? Material.COBBLESTONE : Material.DIRT, m); c.tieng(m, "entity.ravager.roar", 0.8, 1.4); c.tieng(m, "entity.iron_golem.attack", 1.4, 0.5); }
            double nap = ham(c.doan(0, 6)), di = 1.5 + (xa - 1.5) * em(c.doan(6, 19)), tan = 1 - c.doan(22, 30); Location g = cong(m, h, c.t < 6 ? 1.5 - nap * 0.6 : di);
            ghep(tay, g, new Quaternionf(q).rotateZ(c.t * 0.05f), (0.7 + 1.5 * c.doan(4, 14)) * nap * tan);
            if (c.t >= 6 && c.t < 20) {
                c.trung(g, 2.9, luc, true, e -> { day(e, h.clone().multiply(1.3).setY(0.5)); c.tieng(e.getLocation(), "entity.iron_golem.damage", 1, 0.6); });
                for (int i = 0; i < 10; i++) mau(cong(cong(g, h, -1), rd(-1.4, 1.4), rd(-1.4, 1.4), rd(-1.4, 1.4)), i % 2 == 0 ? 0xFFB030 : 0x8A7A6A, 2f);
                HieuUng.hat(cong(g, h, -1.5), "CLOUD", 4, 0.8, 0.8, 0.8, 0.05);
            }
            // đất đá hất lên hai bên đường quyền
            for (int i = 0; i < 14; i++) {
                double x = 2 + i * xa / 15, k = c.doan(7 + (int) (i * 0.85), 19 + (int) (i * 0.85)); Vat v = c.vat.get(tay.size() + i);
                if (k <= 0 || k >= 1) { v.an(m); continue; }
                double ben = (i % 2 == 0 ? 1 : -1) * (0.9 + k * 1.6);
                v.dat(cong(cong(m, h, x), phai(h), ben).add(0, -1.2 + Math.sin(k * Math.PI) * 2.4, 0), new Quaternionf().rotateXYZ((float) k * 5, i, (float) k * 3), 0.55 * (1 - k * 0.5));
            }
            if (c.t == 19) { c.tieng(g, "entity.generic.explode", 1.2, 0.7); HieuUng.hat(g, "EXPLOSION_LARGE", 3, 1, 1, 1, 0); }
        });
    }

    private void longTuong(Player p, double luc) {
        Location g = san(ngam(p, 20)); double[] R = {4.5, 7.5, 10.5}; int[] moc = {22, 28, 34}; int[] so = {10, 16, 22};
        pt.dien(p, KyNang.TH_LONG_TUONG, 62, c -> {
            if (c.t == 0) { for (int i = 0; i < 4; i++) c.vat(i == 3 ? Material.GOLD_BLOCK : Material.POLISHED_ANDESITE, g, i == 0 ? 0xFFB030 : -1); for (int i = 0; i < 4; i++) c.vat(Material.QUARTZ_BLOCK, g); for (int i = 0; i < 48; i++) c.vat(i % 3 == 0 ? Material.STONE : i % 3 == 1 ? Material.COARSE_DIRT : Material.COBBLED_DEEPSLATE, g); c.chu("鎮獄", 0xFFB030, g); c.tieng(g, "entity.ravager.roar", 1.5, 0.5); }
            double hien = ham(c.doan(0, 8)), roi = vut(c.doan(8, 22)), nhac = em(c.doan(38, 56)), tan = 1 - c.doan(46, 58); Location ch = cong(g, 0, 16 * (1 - roi) + nhac * 8, 0);
            Quaternionf q = quayY(goc(phang(dau(p).getDirection())));
            double s = hien * tan;
            c.vat.get(0).dat(cong(ch, 0, 1.0 * s, 0), q, 5 * s, 2.0 * s, 5 * s); c.vat.get(1).dat(cong(ch, 0, 4.4 * s, 0), q, 4.0 * s, 5 * s, 4.0 * s); c.vat.get(2).dat(cong(ch, 0, 9.2 * s, 0), q, 4.6 * s, 5 * s, 4.6 * s); c.vat.get(3).dat(cong(ch, 0, 6.8 * s, 0), q, 4.9 * s, 0.7 * s, 4.9 * s);
            for (int i = 0; i < 4; i++) { org.joml.Vector3f o = new org.joml.Vector3f(-1.8f + i * 1.2f, 0.6f, 2.6f).mul((float) s).rotate(q); c.vat.get(4 + i).dat(cong(ch, o.x, o.y, o.z), q, 0.9 * s, 1.2 * s, 0.7 * s); }
            c.vat.get(56).dat(cong(g, 0, 0.05, 0), ngua(0), 26 * hien * tan);
            if (c.t < 22 && c.t % 3 == 0) tranDo(g, 4.5 * hien, 6, c.t * 0.05, 0xFFB030, 0xFFE0A0);
            int dem = 8;
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < so[k]; i++) {
                    double t = c.doan(moc[k], moc[k] + 16), a = i * PI2 / so[k] + k; Vat v = c.vat.get(dem++);
                    if (t <= 0 || t >= 1) { v.an(g); continue; }
                    v.dat(tron(g, R[k] + t, a, Math.sin(t * Math.PI) * 2.0 - 0.6), new Quaternionf().rotateY((float) -a).rotateZ((float) (-0.7 * Math.sin(t * Math.PI))), 0.9, 1.5, 1.1);
                }
                if (c.t == moc[k]) { double r = R[k] + 1; c.trung(g, r, luc * 0.42, false, e -> day(e, new Vector(0, 0.55, 0))); c.tieng(g, "entity.generic.explode", 1.5 - k * 0.3, 0.5 + k * 0.12); bui(g, 0x9A8060, 2.5f, 40, r * 0.5, 0.4, r * 0.5); HieuUng.hat(g, "CLOUD", 30, r * 0.5, 0.2, r * 0.5, 0.06); }
            }
        });
    }

    private void kimThan(Player p, NguoiChoi n, int cap) {
        boolean cu = pl.hieuLuc.con(p.getUniqueId(), "KIM_THAN"); double giay = CanBang.baoHo(n, cap); pl.hieuLuc.hoThe(p, n, "KIM_THAN", "&6Bất Diệt Kim Thân", 0.60, giay, 0xFFD040, "WAX_ON"); p.setFireTicks(0);
        if (!cu) pt.dien(p, null, 20 * 130, c -> { if (!pl.hieuLuc.con(p.getUniqueId(), "KIM_THAN")) { c.ket(); return; } if (c.t % 20 == 19) hoiMau(p, pl.mauToiDa(p) * (0.01 + 0.001 * cap)); });
        pt.dien(p, KyNang.TH_KIM_THAN, 200, c -> {
            Location g = p.getLocation();
            if (c.t == 0) { for (int i = 0; i < 12; i++) c.vat(Material.GOLD_BLOCK, g, i % 4 == 0 ? 0xFFD040 : -1); for (int i = 0; i < 6; i++) c.chu(new String[]{"金", "剛", "不", "壞", "之", "身"}[i], 0xFFE070, g); c.tieng(g, "block.anvil.land", 1.2, 0.7); c.tieng(g, "block.beacon.activate", 1.2, 0.8); }
            double ket = ham(c.doan(0, 16)), tan = 1 - c.doan(188, 200), xa = 1.25 + (1 - ket) * 5;
            for (int i = 0; i < 12; i++) { int tang = i / 4; double a = c.t * 0.045 * (tang % 2 == 0 ? 1 : -1) + i * Math.PI / 2 + tang * 0.5; c.vat.get(i).dat(tron(g, xa, a, 0.35 + tang * 0.62), quayY(Math.PI / 2 - a), 0.62 * tan, 0.5 * tan, 0.07); }
            for (int i = 0; i < 6; i++) { double a = -c.t * 0.05 + i * PI2 / 6; c.vat.get(12 + i).dat(tron(g, xa + 0.5, a, 1.1 + Math.sin(c.t * 0.1 + i) * 0.25), quayY(Math.PI / 2 - a), 2.6 * ket * tan); }
            if (c.t % 5 == 0) cau(cong(g, 0, 1, 0), 1.7, 0xFFD040, 0.8f, 14, c.t * 0.1);
            if (c.t == 14) { HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 1, 0, 0, 0, 0); c.tieng(g, "block.bell.use", 1.5, 0.7); }
        });
    }

    /** Pháp tướng ngồi/đứng sau lưng: đầu, thân, vai, hông. Trả về các khối theo đơn vị ~ 1/6 chiều cao. */
    static List<Phan> phapTuong(PhapTuong.Canh c, Material than, Material nhan, Location l, int sang) {
        List<Phan> b = new ArrayList<>();
        b.add(phan(c.vat(than, l, sang), 0, 3.0, 0, 1.9, 1.5, 1.0)); b.add(phan(c.vat(than, l), 0, 1.9, 0, 1.45, 0.9, 0.85));
        b.add(phan(c.vat(than, l, sang), 0, 4.45, 0.05, 0.95, 1.05, 0.95)); b.add(phan(c.vat(nhan, l), 0, 5.1, 0, 0.6, 0.4, 0.6));
        b.add(phan(c.vat(nhan, l), 0, 3.82, 0, 2.3, 0.22, 1.1)); b.add(phan(c.vat(nhan, l), 0, 1.45, 0, 1.6, 0.25, 1.0));
        for (int s = -1; s <= 1; s += 2) { b.add(phan(c.vat(than, l), s * 1.2, 3.45, 0, 0.75, 0.75, 0.85)); b.add(phan(c.vat(Material.SEA_LANTERN, l), s * 0.22, 4.55, 0.5, 0.2, 0.09, 0.08)); b.add(phan(c.vat(than, l), s * 0.6, 4.4, 0, 0.18, 0.55, 0.3)); }
        return b;
    }
    static Location diaPhuong(Location g, Quaternionf q, double x, double y, double z) { org.joml.Vector3f o = new org.joml.Vector3f((float) x, (float) y, (float) z).rotate(q); return cong(g, o.x, o.y, o.z); }

    private void cuLinh(Player p, double luc) {
        List<Phan> than = new ArrayList<>(), t1 = new ArrayList<>(), t2 = new ArrayList<>(); int[] dam = {30, 44, 60}; Location dich = san(ngam(p, 24)); int[] a0 = new int[1];
        pt.dien(p, KyNang.TH_CU_LINH, 92, c -> {
            Location g = p.getLocation(); Vector h = phang(dich.toVector().subtract(g.toVector()));
            if (c.t == 0) { than.addAll(phapTuong(c, Material.GOLD_BLOCK, Material.RAW_GOLD_BLOCK, g, 0xFFC040)); t1.addAll(namDam(c, Material.GOLD_BLOCK, g, 0xFFC040)); t2.addAll(namDam(c, Material.GOLD_BLOCK, g, 0xFFC040)); a0[0] = c.vat.size(); for (int i = 0; i < 4; i++) c.vat(Material.GOLD_BLOCK, g); c.tieng(g, "entity.ender_dragon.growl", 0.9, 0.6); c.tieng(g, "block.bell.use", 1.6, 0.5); }
            double hien = ham(c.doan(0, 20)) * (1 - em(c.doan(78, 92))), S = 1.9 * hien; Quaternionf q = nhin(h); Location goc = cong(g, h, -3.2).add(0, -0.5 + Math.sin(c.t * 0.12) * 0.12, 0);
            ghep(than, goc, q, S);
            for (int k = 0; k < 2; k++) {
                int s = k == 0 ? -1 : 1; Location vai = diaPhuong(goc, q, s * 1.45 * S, 3.4 * S, 0), nghi = diaPhuong(goc, q, s * 1.9 * S, 2.1 * S, 1.0 * S), quyen = nghi;
                for (int i = 0; i < 3; i++) {
                    boolean caHai = i == 2; if (!caHai && i % 2 != k) continue;
                    double v = c.t < dam[i] ? -0.35 * em(c.doan(dam[i] - 10, dam[i] - 5)) + 1.35 * vut(c.doan(dam[i] - 5, dam[i])) : 1 - em(c.doan(dam[i] + 3, dam[i] + 11));
                    if (c.t >= dam[i] - 10 && c.t <= dam[i] + 11) quyen = noi(nghi, cong(dich, 0, 1.4, 0), v);
                }
                Vector hq = quyen.toVector().subtract(vai.toVector()); Location khuyu = noi(vai, quyen, 0.5).add(0, -0.5 * S, 0);
                ghep(k == 0 ? t1 : t2, quyen, nhin(hq), 1.05 * S);
                khuc(c.vat.get(a0[0] + k * 2), vai, khuyu, 0.62 * S); khuc(c.vat.get(a0[0] + k * 2 + 1), khuyu, quyen, 0.68 * S);
            }
            if (c.t % 3 == 0) { vong(diaPhuong(goc, q, 0, 4.5 * S, -0.8), 0.1, 0xFFE080, 1, 1, 0); Vector ph = phai(h); Location d = diaPhuong(goc, q, 0, 4.5 * S, -0.6 * S); for (int i = 0; i < 24; i++) { double a = i * PI2 / 24 + c.t * 0.03; mau(cong(d, ph, Math.cos(a) * 1.5 * S).add(0, Math.sin(a) * 1.5 * S, 0), 0xFFE080, 1.6f); } }
            for (int i = 0; i < 3; i++) {
                if (c.t == dam[i]) { c.trung(dich, i == 2 ? 7 : 5, luc * (i == 2 ? 0.7 : 0.4), false, e -> day(e, h.clone().multiply(0.7).setY(0.6))); HieuUng.hat(cong(dich, 0, 1, 0), i == 2 ? "EXPLOSION_HUGE" : "EXPLOSION_LARGE", i == 2 ? 1 : 3, 0.6, 0.4, 0.6, 0); c.tieng(dich, "entity.generic.explode", 1.5, 0.6 - i * 0.05); c.tieng(dich, "entity.iron_golem.attack", 1.5, 0.5); }
                double r = c.t - dam[i]; if (r >= 0 && r < 9) song(dich, r * (i == 2 ? 1.1 : 0.7), 0xFFC040, 2f);
            }
        });
    }

    // ==================== ĐẠO TU ====================
    private void thaiCuc(Player p, double luc) {
        Location g = san(ngam(p, 22)); double R = 6;
        pt.dien(p, KyNang.DA_THAI_CUC, 80, c -> {
            if (c.t == 0) { c.vat(Material.WHITE_CONCRETE, g, 0xFFFFFF); c.vat(Material.BLACK_CONCRETE, g, 0x303040); for (int i = 0; i < 24; i++) c.vat(i < 12 ? Material.WHITE_CONCRETE : Material.BLACK_CONCRETE, g, i % 12 == 0 ? 0x66E0D0 : -1); c.chu("☯", 0xFFFFFF, g); c.tieng(g, "block.beacon.activate", 1.2, 1.5); }
            double hien = ham(c.doan(0, 16)), thu = em(c.doan(58, 68)), r = R * hien * (1 - thu * 0.85), a = c.t * 0.07 + thu * 5;
            double bung = em(c.doan(68, 79));
            for (int i = 0; i < 24; i++) { double b = a + i * PI2 / 24, rr = r + 0.5 + bung * 9; c.vat.get(2 + i).dat(tron(g, rr, b, 0.12 + Math.sin(c.t * 0.2 + i * 0.52) * 0.18 * hien + bung), quayY(Math.PI / 2 - b), rr * 0.27 * hien * (1 - bung), 0.16 + 0.5 * thu * (1 - bung), 0.5 * hien * (1 - bung)); }
            c.vat.get(26).dat(cong(g, 0, 4.6 * hien, 0), up(-a), 30 * hien * (1 - thu));
            // thân đồ: tô hai nửa âm dương bằng hạt, biên là đường chữ S
            if (c.t % 3 == 0) {
                for (int i = 0; i < 95; i++) {
                    double t = i / 95.0, rr = Math.sqrt(t) * r, b = i * 2.399963 + c.t * 0.35; double x = Math.cos(b) * rr, z = Math.sin(b) * rr;
                    boolean trang = x * x + (z - r / 2) * (z - r / 2) < r * r / 4 || x > 0 && x * x + (z + r / 2) * (z + r / 2) >= r * r / 4;
                    mau(cong(g, x * Math.cos(a) - z * Math.sin(a), 0.08, x * Math.sin(a) + z * Math.cos(a)), trang ? 0xFFFFFF : 0x101018, 2.0f);
                }
                vong(cong(g, 0, 0.1, 0), r, 0x66E0D0, 1.6f, 40, a);
            }
            for (int i = 0; i < 2; i++) {
                double b = a + Math.PI / 2 + i * Math.PI, cao = 1.2 + Math.sin(c.t * 0.15 + i * Math.PI) * 0.5; Location l = tron(g, r / 2, b, cao);
                c.vat.get(i).dat(l, new Quaternionf().rotateXYZ(c.t * 0.1f, c.t * 0.13f, 0), 1.1 * hien * (1 - c.doan(70, 78)));
                for (int j = 0; j < 4; j++) mau(tron(g, r / 2 + j * 0.15, b - j * 0.2, cao - j * 0.1), i == 0 ? 0xFFFFFF : 0x202030, 1.6f);
            }
            if (c.t % 12 == 10 && c.t < 60) { c.trung(g, R, luc * 0.16, false, e -> { keo(e, g, 0.5); hieu(e, PotionEffectType.SLOW, 30, 1); }); c.tieng(g, "block.beacon.ambient", 1.4, 1.6); }
            if (c.t == 68) { c.trung(g, R, luc * 0.65, false, e -> day(e, new Vector(0, 0.7, 0))); HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 1, 0, 0, 0, 0); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_LARGE", 3, 1, 0.5, 1, 0); c.tieng(g, "entity.generic.explode", 1.2, 1.0); }
            if (c.t >= 68) { song(g, (c.t - 68) * 0.7, 0xFFFFFF, 1.8f); song(g, (c.t - 68) * 0.55, 0x202030, 1.8f); }
        });
    }

    private void batQuai(Player p, double luc) {
        Location g = san(ngam(p, 24)); String[] que = {"☰", "☱", "☲", "☳", "☴", "☵", "☶", "☷"}; int[] m = {0xFFF0B0, 0xB0E8FF, 0xFF7040, 0xC080FF, 0x90F0C0, 0x5090FF, 0xC8A070, 0xE0C060};
        pl.sieuPham.mo(p, SieuPham.Kieu.BAT_QUAI, g, pl.sieuPham.u(p), 8, luc, 104, 66);
        pt.dien(p, KyNang.DA_BAT_QUAI, 84, c -> {
            if (c.t == 0) { for (int i = 0; i < 8; i++) { c.chu(que[i], m[i], g); c.chu(que[i], m[i], g); } c.chu("鎮", 0x66E0D0, g); }
            double khep = em(c.doan(50, 64)), R = 7 - khep * 5.4, tan = 1 - c.doan(66, 76), a = c.t * 0.03 + khep * 3;
            for (int i = 0; i < 8; i++) {
                double hien = ham(c.doan(i * 2, 8 + i * 2)), b = a + i * PI2 / 8; Location l = tron(g, R, b, 1.8 + Math.sin(c.t * 0.1 + i) * 0.2 + (1 - hien) * 7);
                c.vat.get(i * 2).dat(l, quayY(-Math.PI / 2 - b), 11 * hien * tan); c.vat.get(i * 2 + 1).dat(l, quayY(Math.PI / 2 - b), 11 * hien * tan);
                if (c.t == i * 2) c.tieng(l, "block.note_block.chime", 1.2, 0.6 + i * 0.12);
                if (c.t % 4 == i % 4 && c.t < 66) { doanThang(tron(g, R, b, 0), tron(g, R, b, 5), m[i], 1.1f, 0.55); doanThang(tron(g, R, b, 0.1), g, m[i], 0.9f, 0.9); }
            }
            c.vat.get(16).dat(g, ngua(-a), 30 * ham(c.doan(16, 30)) * tan);
            if (c.t % 4 == 0 && c.t < 66) { tranDo(g, R + 0.8, 8, a, 0x66E0D0, 0xFFFFFF);  }
            if (c.t % 12 == 0 && c.t >= 24 && c.t < 60) c.trung(g, 7.5, luc * 0.14, false, e -> { hieu(e, PotionEffectType.SLOW, 30, 4); keo(e, g, 0.3); });
            if (c.t == 66) { c.trung(g, 8, luc * 0.75, false, null); for (int i = 0; i < 8; i++) bui(tron(g, 2, i * PI2 / 8, 1.5), m[i], 2.4f, 12, 0.8, 1, 0.8); HieuUng.hat(cong(g, 0, 1.5, 0), "EXPLOSION_HUGE", 1, 0, 0, 0, 0); c.tieng(g, "entity.generic.explode", 1.5, 0.8); }
            if (c.t >= 66 && c.t < 78) songLon(g, (c.t - 66) * 7.0, m[c.t % 8], 2.6f);
        });
    }

    /** Linh điểu: thân, đầu, đuôi và đôi cánh nhiều lông. vo = góc vỗ cánh. */
    final class Dieu {
        final List<Phan> than = new ArrayList<>(); final List<Vat> long1 = new ArrayList<>(), duoi = new ArrayList<>(); final int rgb;
        Dieu(PhapTuong.Canh c, Material chinh, Material phu, Location l, int rgb) {
            this.rgb = rgb;
            than.add(phan(c.vat(chinh, l, rgb), 0, 0, 0, 0.7, 0.65, 1.5)); than.add(phan(c.vat(chinh, l), 0, 0.4, 0.95, 0.35, 0.4, 0.75)); than.add(phan(c.vat(chinh, l, rgb), 0, 0.62, 1.42, 0.48, 0.45, 0.5));
            than.add(phan(c.vat(Material.GOLD_BLOCK, l), 0, 0.56, 1.82, 0.16, 0.16, 0.4)); than.add(phan(c.vat(phu, l), 0, 1.0, 1.25, 0.08, 0.45, 0.4));
            for (int i = 0; i < 14; i++) long1.add(c.vat(i % 2 == 0 ? chinh : phu, l, i % 7 == 6 ? rgb : -1));
            for (int i = 0; i < 5; i++) duoi.add(c.vat(i % 2 == 0 ? phu : chinh, l, i == 2 ? rgb : -1));
        }
        void dat(Location g, Quaternionf q, double s, double t) {
            ghep(than, g, q, s);
            double vo = Math.sin(t * 0.55) * 0.55 + 0.15;
            for (int b = 0; b < 2; b++) for (int i = 0; i < 7; i++) {
                int ben = b == 0 ? -1 : 1; double xa = 0.5 + i * 0.52, cong2 = vo + i * 0.035 * Math.sin(t * 0.55 - 0.6), dai = 1.7 - Math.abs(i - 3) * 0.16;
                Quaternionf qi = new Quaternionf(q).rotateZ((float) (ben * cong2)).rotateY((float) (ben * i * 0.09));
                Location l = diaPhuong(g, new Quaternionf(q), ben * Math.cos(cong2) * xa * s, (0.15 + Math.sin(cong2) * xa) * s, (0.1 - i * 0.16) * s);
                long1.get(b * 7 + i).dat(l, qi, 0.5 * s, 0.09 * s, dai * s);
                if (i == 6 || i == 3) mau(cong(l, 0, 0, 0), rgb, 1.5f);
            }
            for (int i = 0; i < 5; i++) { double x = (i - 2) * 0.24; duoi.get(i).dat(diaPhuong(g, q, x * 1.6 * s, (-0.1 + Math.sin(t * 0.3 + i) * 0.12) * s, (-1.8 - Math.abs(2 - i) * -0.15) * s), new Quaternionf(q).rotateY((float) (-x * 0.7)), 0.2 * s, 0.07 * s, 2.1 * s); }
        }
    }
    private static List<Phan> hoThu(PhapTuong.Canh c, Location l) {
        List<Phan> b = new ArrayList<>(); Material t = Material.QUARTZ_BLOCK, d = Material.BLACK_CONCRETE;
        b.add(phan(c.vat(t, l, 0xF0F8FF), 0, 0, 0, 0.95, 0.9, 2.1)); b.add(phan(c.vat(t, l, 0xF0F8FF), 0, 0.42, 1.35, 0.9, 0.85, 0.8)); b.add(phan(c.vat(t, l), 0, 0.22, 1.85, 0.5, 0.4, 0.4));
        for (int s = -1; s <= 1; s += 2) {
            b.add(phan(c.vat(t, l), s * 0.33, 0.95, 1.25, 0.24, 0.26, 0.14)); b.add(phan(c.vat(Material.SEA_LANTERN, l), s * 0.22, 0.55, 1.77, 0.18, 0.1, 0.06));
            Phan tr = phan(c.vat(t, l), s * 0.36, -0.5, 1.15, 0.3, 0.3, 1.1); tr.xoay().rotateX(0.35f); b.add(tr); Phan sau = phan(c.vat(t, l), s * 0.36, -0.55, -1.15, 0.3, 0.3, 1.1); sau.xoay().rotateX(-0.4f); b.add(sau);
        }
        for (int i = 0; i < 4; i++) b.add(phan(c.vat(d, l), 0, 0.02, -0.75 + i * 0.5, 0.99, 0.94, 0.12));
        Phan du = phan(c.vat(t, l), 0, 0.5, -1.55, 0.18, 0.18, 1.3); du.xoay().rotateX(0.7f); b.add(du);
        return b;
    }
    private static List<Phan> quyThu(PhapTuong.Canh c, Location l) {
        List<Phan> b = new ArrayList<>(); Material m = Material.DARK_PRISMARINE, x = Material.OBSIDIAN;
        b.add(phan(c.vat(x, l, 0x305070), 0, 0.1, 0, 1.9, 0.45, 2.3)); b.add(phan(c.vat(m, l, 0x3080A0), 0, 0.48, 0, 1.6, 0.45, 1.9)); b.add(phan(c.vat(x, l), 0, 0.82, 0, 1.05, 0.3, 1.3));
        b.add(phan(c.vat(m, l), 0, 0.15, 1.5, 0.5, 0.45, 0.8));
        for (int s = -1; s <= 1; s += 2) for (int z = -1; z <= 1; z += 2) b.add(phan(c.vat(m, l), s * 0.95, -0.25, z * 0.8, 0.5, 0.4, 0.6));
        return b;
    }

    private void tuTuong(Player p, double luc) {
        Location g = san(ngam(p, 26)); List<Phan> ho = new ArrayList<>(), quy = new ArrayList<>(); PhapTuong.Rong[] rong = new PhapTuong.Rong[1]; Dieu[] tuoc = new Dieu[1];
        DoubleFunction<Location> duong = s -> { double t = Math.min(1, s / 22); return cong(g, 15 * (1 - t), 1 + (1 - t) * 9 + Math.sin(s * 0.6) * 1.1, Math.cos(s * 0.45) * 2.4 * (1 - t)); };
        pt.dien(p, KyNang.DA_TU_TUONG, 92, c -> {
            if (c.t == 0) {
                rong[0] = pt.new Rong(c, Material.WARPED_WART_BLOCK, Material.PRISMARINE_BRICKS, Material.GOLD_BLOCK, g, 16, 1.15, 0x40E0A0); tuoc[0] = new Dieu(c, Material.REDSTONE_BLOCK, Material.ORANGE_CONCRETE, g, 0xFF6020); ho.addAll(hoThu(c, g)); quy.addAll(quyThu(c, g));
                String[] t = {"青龍", "白虎", "朱雀", "玄武"}; int[] m = {0x40E0A0, 0xF0F8FF, 0xFF6020, 0x5080C0}; for (int i = 0; i < 4; i++) c.chu(t[i], m[i], g);
                c.tieng(g, "entity.ender_dragon.growl", 1.2, 1.3); c.tieng(g, "entity.ravager.roar", 1, 1.5);
            }
            double hien = ham(c.doan(0, 16)), lao = vut(c.doan(22, 52)), tan = 1 - c.doan(54, 62);
            if (c.t < 54) rong[0].bo(duong, c.t * 0.42, 0x40E0A0); else { rong[0].than.forEach(v -> v.an(g)); rong[0].dau.forEach(f -> f.v().an(g)); }
            Location lh = cong(g, -14 * (1 - lao), 1.4 + Math.abs(Math.sin(c.t * 0.3)) * 1.2 * (1 - lao) + 0.4, 0); ghep(ho, lh, nhin(new Vector(1, 0, 0)), 1.9 * hien * tan);
            Location lt = cong(g, 0, 2 + 11 * (1 - lao), 15 * (1 - lao)); tuoc[0].dat(lt, nhin(new Vector(0, -0.55, -1)), 1.5 * hien * Math.max(0.001, tan), c.t);
            Location lq = cong(g, 0, 1.2, -12 * (1 - lao)); ghep(quy, lq, nhin(new Vector(0, 0, 1)), 2.0 * hien * tan);
            Location[] cho = {cong(g, 13, 6, 0), cong(g, -13, 5, 0), cong(g, 0, 8, 13), cong(g, 0, 5, -12)}; int nChu = c.vat.size() - 4; double an = 1 - em(c.doan(26, 36));
            for (int i = 0; i < 4; i++) c.vat.get(nChu + i).dat(cho[i], nhin(phang(dau(p).toVector().subtract(cho[i].toVector()))), 10 * hien * an);
            if (c.t % 4 == 0 && c.t < 54) tranDo(g, 7 * hien, 4, c.t * 0.03, 0x66E0D0, 0xFFFFFF);
            bui(lh, 0xF0F8FF, 1.5f, 2, 0.8, 0.5, 0.8); bui(lq, 0x3080A0, 1.8f, 3, 1.2, 0.5, 1.2);
            if (c.t == 30) c.trung(g, 7, luc * 0.2, false, e -> hieu(e, PotionEffectType.SLOW, 40, 4));
            if (c.t == 52) { c.trung(g, 8.5, luc, false, e -> { e.setFireTicks(80); day(e, new Vector(0, 0.8, 0)); }); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", 2, 1.5, 0.5, 1.5, 0); HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 2, 1, 1, 1, 0); c.tieng(g, "entity.generic.explode", 1.8, 0.6); c.tieng(g, "entity.lightning_bolt.thunder", 1.2, 1); }
            if (c.t >= 52 && c.t < 88) { double k = c.t - 52; int[] m = {0x40E0A0, 0xF0F8FF, 0xFF6020, 0x5080C0}; if (k < 14) for (int i = 0; i < 4; i++) song(g, k * 0.9 - i * 0.7, m[i], 2.2f); for (int i = 0; i < 8; i++) mau(tron(g, 1.6 * (1 - k / 40), k * 0.35 + i * PI2 / 8, k * 0.4), m[i % 4], 2f); }
        });
    }

    private void tamThanh(Player p, double luc) {
        Location dich = ngam(p, 28); String[] ten = {"上清", "玉清", "太清"}; int[] m = {0x70B0FF, 0x90F0C0, 0xFFE080}; Material[] ao = {Material.LIGHT_BLUE_CONCRETE, Material.LIME_TERRACOTTA, Material.YELLOW_CONCRETE};
        List<List<Phan>> nguoi = new ArrayList<>();
        pt.dien(p, KyNang.DA_TAM_THANH, 112, c -> {
            Location g = p.getLocation(); Vector h = phang(dich.toVector().subtract(g.toVector())), ph = phai(h);
            if (c.t == 0) {
                for (int i = 0; i < 3; i++) {
                    List<Phan> b = new ArrayList<>();
                    b.add(phan(c.vat(ao[i], g, m[i]), 0, 0.75, 0, 1.15, 1.5, 0.85)); b.add(phan(c.vat(Material.WHITE_CONCRETE, g), 0, 1.75, 0, 0.9, 0.75, 0.6)); b.add(phan(c.vat(Material.SMOOTH_QUARTZ, g, m[i]), 0, 2.42, 0, 0.52, 0.55, 0.52)); b.add(phan(c.vat(Material.BLACK_CONCRETE, g), 0, 2.78, -0.05, 0.4, 0.28, 0.4)); b.add(phan(c.vat(Material.WHITE_WOOL, g), 0, 2.02, 0.29, 0.26, 0.55, 0.1));
                    for (int s = -1; s <= 1; s += 2) { Phan t = phan(c.vat(ao[i], g), s * 0.42, 1.65, 0.48, 0.36, 0.42, 0.95); t.xoay().rotateY(s * -0.35f); b.add(t); }
                    nguoi.add(b); c.chu(ten[i], m[i], g);
                }
                c.tieng(g, "block.beacon.power_select", 1.3, 0.8); c.tieng(g, "block.amethyst_block.resonate", 1.3, 0.6);
            }
            double tach = ham(c.doan(0, 24)), tan = 1 - em(c.doan(98, 112)); Location dt = cong(dich, 0, 0.8, 0);
            for (int i = 0; i < 3; i++) {
                double x = (i - 1) * 3.6 * tach; Location l = cong(cong(g, ph, x), h, -1.4 * tach + (i == 1 ? -1 : 0)).add(0, (i == 1 ? 2.6 : 1.4) * tach + Math.sin(c.t * 0.1 + i * 2) * 0.15, 0);
                ghep(nguoi.get(i), l, nhin(h), 1.35 * tach * tan); c.vat.get(i * 8 + 7).dat(cong(l, 0, 4.9, 0), nhin(h.clone().multiply(-1)), 5 * tach * tan);
                if (c.t % 4 == i) { vong(cong(l, 0, -0.1, 0), 1.2 * tach, m[i], 1.2f, 14, c.t * 0.1); }
                Location tay = cong(cong(l, h, 1.7), 0, 2.1, 0);
                for (int d = 0; d < 3; d++) {
                    int ban = 32 + d * 21 + i * 6;
                    if (c.t >= ban - 8 && c.t < ban) anDung(tay, dt.toVector().subtract(tay.toVector()).normalize(), 0.9, c.t * 0.3, m[i]);
                    if (c.t >= ban && c.t < ban + 4) { doanThang(tay, dt, m[i], 2.4f, 0.45); doanThang(tay, dt, 0xFFFFFF, 1.1f, 0.6); }
                    if (c.t == ban) { c.trung(dich, 4.5, luc * 0.19, false, null); bui(dt, m[i], 2.2f, 20, 1, 1, 1); c.tieng(tay, "entity.illusioner.cast_spell", 1.2, 1 + i * 0.2); c.tieng(dich, "entity.generic.explode", 0.7, 1.4); }
                }
            }
        });
    }

    // ==================== PHẬT TU ====================
    private void vanTu(Player p, double luc) {
        Location m = dau(p); Vector h = m.getDirection().normalize(); Location g = ngam(p, 26); double xa = Math.max(2, g.distance(m)); int bay = Math.max(6, (int) (xa / Math.max(1.3, xa / 24))); Location dat = san(g);
        pt.dien(p, KyNang.PH_VAN_TU, bay + 44, c -> {
            if (c.t == 0) { for (int i = 0; i < 4; i++) c.chu("卍", i < 2 ? 0xFFD84A : 0xFFF4C0, m); c.chu("卍", 0xFFC020, m); c.chu("卍", 0xFFC020, m); c.tieng(m, "block.bell.use", 1.4, 1.2); }
            if (c.t < bay) {
                Location l = noi(m, cong(g, 0, 1, 0), c.t / (double) bay); double s = 5 + c.t * 0.5; Quaternionf q = nhin(h);
                for (int i = 0; i < 4; i++) { Quaternionf qi = new Quaternionf(q); if (i % 2 == 1) qi.rotateY((float) Math.PI); qi.rotateZ((float) ((i % 2 == 1 ? 1 : -1) * c.t * (i < 2 ? 0.28 : -0.2))); c.vat.get(i).dat(cong(l, h, i < 2 ? 0 : -0.5), qi, i < 2 ? s : s * 1.5); }
                anDung(l, h, 0.9 + c.t * 0.05, c.t * 0.3, 0xFFD84A); HieuUng.hat(l, "WAX_ON", 3, 0.4, 0.4, 0.4, 0.1); c.trung(l, 2, luc * 0.45, true, null); return;
            }
            int t = c.t - bay; double an = vut(Math.min(1, t / 7.0)), tan = 1 - c.doan(c.dai - 10, c.dai);
            for (int i = 0; i < 4; i++) c.vat.get(i).an(g);
            c.vat.get(4).dat(cong(dat, 0, 7 * (1 - an) + 0.1, 0), ngua(t * 0.03), 34 * Math.min(1, t / 5.0) * tan); c.vat.get(5).dat(cong(dat, 0, 7 * (1 - an) + 0.05, 0), up(t * 0.03), 34 * Math.min(1, t / 5.0) * tan);
            if (t == 7) { c.trung(dat, 5, luc * 0.65, false, e -> hieu(e, PotionEffectType.SLOW, 50, 4)); c.tieng(dat, "block.bell.use", 1.8, 0.5); c.tieng(dat, "entity.generic.explode", 0.9, 1); HieuUng.hat(cong(dat, 0, 1, 0), "TOTEM_OF_UNDYING", 40, 1.5, 0.6, 1.5, 0.3); }
            if (t >= 7 && t < 17) song(dat, (t - 7) * 0.6, 0xFFD84A, 2f); if (t % 4 == 0) vong(cong(dat, 0, 0.1, 0), 4.2, 0xFFD84A, 1.4f, 34, t * 0.05);
        });
    }

    private void kimChung(Player p, NguoiChoi n, int cap) {
        double giam = Math.min(0.6, 0.45 + 0.012 * cap), giay = CanBang.baoHo(n, cap);
        for (Entity e : p.getNearbyEntities(8, 5, 8)) if (e instanceof Player q && q.getGameMode() != GameMode.SPECTATOR) { NguoiChoi nq = pl.kho.lay(q.getUniqueId()); if (nq != null) { pl.hieuLuc.hoThe(q, nq, "KIM_CHUNG_DM", "&eKim Chung của " + p.getName(), giam * 0.6, giay * 0.6, 0xFFD84A, null); T.gui(q, "&eĐược Kim Chung Tráo của &f" + p.getName() + " &ehộ thể."); } }
        pl.hieuLuc.hoThe(p, n, "KIM_CHUNG", "&eKim Chung Tráo", giam, giay, 0xFFD84A, "WAX_ON"); String kinh = "唵嘛呢叭咪吽";
        pt.dien(p, KyNang.PH_KIM_CHUNG, 160, c -> {
            Location g = p.getLocation();
            if (c.t == 0) { for (int i = 0; i < 36; i++) c.vat(i < 24 ? Material.YELLOW_STAINED_GLASS : Material.GOLD_BLOCK, g, i >= 24 && i % 3 == 0 ? 0xFFD84A : -1); c.vat(Material.GOLD_BLOCK, g, 0xFFD84A); for (int i = 0; i < 12; i++) c.chu("" + kinh.charAt(i % 6), 0xFFE890, g); }
            double up = vut(c.doan(0, 12)), tan = 1 - c.doan(150, 160), cao = 9 * (1 - up), rung = c.t < 12 ? 0 : Math.sin(c.t * 1.4) * 0.12 * Math.exp(-(c.t - 12) * 0.12);
            double[] r = {2.55, 2.15, 2.75}, y = {1.2, 2.75, 0.2}, dai = {1.9, 1.5, 0.35};
            for (int t = 0; t < 3; t++) for (int i = 0; i < 12; i++) { double a = i * PI2 / 12 + c.t * 0.006; c.vat.get(t * 12 + i).dat(tron(g, r[t], a, y[t] + cao + rung), quayY(Math.PI / 2 - a).rotateX(t == 1 ? -0.35f : 0), (t == 1 ? 1.16 : 1.4) * tan, dai[t] * tan, t == 2 ? 0.25 : 0.06); }
            c.vat.get(36).dat(cong(g, 0, 3.8 + cao + rung, 0), quayY(c.t * 0.02), 1.4 * tan, 0.45 * tan, 1.4 * tan);
            for (int i = 0; i < 12; i++) { double a = -c.t * 0.035 + i * PI2 / 12; c.vat.get(37 + i).dat(tron(g, 3.0, a, 1.3 + cao + (i % 2) * 0.8), quayY(Math.PI / 2 - a), 3.6 * tan); }
            if (c.t == 12) { c.tieng(g, "block.bell.use", 2, 0.5); c.tieng(g, "block.bell.resonate", 1.6, 0.8); for (LivingEntity e : pl.thiTrien.quanh(p, g, 6, null)) day(e, e.getLocation().toVector().subtract(g.toVector()).setY(0).add(new Vector(0.01, 0, 0)).normalize().multiply(1.2).setY(0.4)); }
            if (c.t >= 12 && c.t < 24) song(g, 2.6 + (c.t - 12) * 0.5, 0xFFD84A, 1.8f);
            if (c.t % 40 == 39) { c.tieng(g, "block.bell.use", 0.6, 0.6); hoiMau(p, pl.mauToiDa(p) * 0.03); }
        });
    }

    private void nhuLai(Player p, double luc) {
        Location g = san(ngam(p, 32)); double S = 5.2; Vector h = phang(dau(p).getDirection()); Quaternionf q = quayY(goc(h)); List<Phan> tay = new ArrayList<>();
        pt.dien(p, KyNang.PH_NHU_LAI, 88, c -> {
            if (c.t == 0) { tay.addAll(banTay(c, Material.GOLD_BLOCK, g, 0xFFE060)); c.chu("卍", 0xFFFFE0, g); c.chu("如來神掌", 0xFFE070, g); c.tieng(g, "block.bell.use", 2, 0.5); c.tieng(g, "block.beacon.activate", 1.5, 0.5); }
            double hien = ham(c.doan(0, 22)), roi = vut(c.doan(24, 38)), tan = 1 - em(c.doan(62, 80)); Location l = cong(g, 0, 21 - 20.1 * roi, 0);
            ghep(tay, cong(l, h, -S * 0.35), q, S * hien * tan);
            c.vat.get(tay.size()).dat(cong(cong(l, h, -S * 0.35), 0, -0.9, 0), up(goc(h)), 20 * hien * tan * (roi < 1 ? 1 : 0));
            c.vat.get(tay.size() + 1).dat(cong(cong(g, h, 9), 0, 13, 0), nhin(h.clone().multiply(-1)), 14 * hien * (1 - em(c.doan(50, 62))));
            if (c.t < 38) { if (c.t % 3 == 0) { vong(cong(l, 0, 1.5, 0), 7 * hien, 0xFFF0B0, 2.4f, 40, c.t * 0.06); tranDo(g, 6.5 * hien, 8, c.t * 0.04, 0xFFD84A, 0xFFF8D0); } for (int i = 0; i < 8; i++) mau(cong(l, rd(-5, 5), rd(-3, 0) , rd(-5, 5)), 0xFFE890, 2f); HieuUng.hat(cong(l, 0, 2, 0), "CLOUD", 5, 4, 0.5, 4, 0.02); }
            if (c.t == 24) c.tieng(g, "entity.ender_dragon.flap", 1.8, 0.5);
            if (c.t == 38) { c.trung(g, 8.5, luc, false, e -> hieu(e, PotionEffectType.SLOW, 60, 3)); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", 2, 2, 0.3, 2, 0); HieuUng.hat(cong(g, 0, 1, 0), "FLASH", 2, 1, 0, 1, 0); c.tieng(g, "entity.generic.explode", 2, 0.5); c.tieng(g, "block.bell.resonate", 2, 0.5); HieuUng.hat(g, "CLOUD", 60, 5, 0.2, 5, 0.12); }
            if (c.t >= 38 && c.t < 54) { song(g, (c.t - 38) * 0.85, 0xFFD84A, 2.4f); song(g, (c.t - 38) * 0.6, 0xFFFFFF, 1.6f); }
            if (c.t > 60 && c.t % 4 == 0) { // dấu tay in trên đất
                for (int i = 0; i < 26; i++) { org.joml.Vector3f o = i < 12 ? new org.joml.Vector3f((float) rd(-2.6, 2.6), 0.1f, (float) rd(-4.4, 0.4)) : new org.joml.Vector3f((i % 4 - 1.5f) * 1.4f, 0.1f, (float) rd(0.6, 5)); o.rotate(q); mau(cong(g, o.x, o.y, o.z), 0xFFC020, 2f); }
            }
        });
    }

    private void daiNhat(Player p, double luc) {
        List<Phan> phat = new ArrayList<>(); int[] so = new int[1];
        pt.dien(p, KyNang.PH_DAI_NHAT, 140, c -> {
            Location g = p.getLocation(); Vector h = phang(dau(p).getDirection()); Quaternionf q = nhin(h);
            if (c.t == 0) {
                phat.addAll(phapTuong(c, Material.GOLD_BLOCK, Material.YELLOW_TERRACOTTA, g, 0xFFE060));
                phat.add(phan(c.vat(Material.GOLD_BLOCK, g), 0, 1.05, 0.45, 2.9, 0.6, 1.5)); for (int s = -1; s <= 1; s += 2) { Phan t = phan(c.vat(Material.GOLD_BLOCK, g), s * 0.95, 2.35, 0.5, 0.5, 1.5, 0.5); t.xoay().rotateZ(s * -0.45f).rotateX(-0.45f); phat.add(t); }
                phat.add(phan(c.vat(Material.GOLD_BLOCK, g), 0, 1.75, 1.0, 0.8, 0.35, 0.5));
                so[0] = c.vat.size(); for (int i = 0; i < 16; i++) c.vat(i % 2 == 0 ? Material.PINK_CONCRETE : Material.WHITE_CONCRETE, g); for (int i = 0; i < 16; i++) c.vat(Material.SHROOMLIGHT, g, 0xFFC040); c.chu("卍", 0xFFF8D0, g);
                c.tieng(g, "block.bell.use", 2, 0.6); c.tieng(g, "block.beacon.activate", 1.5, 0.7);
            }
            double hien = ham(c.doan(0, 26)), tan = 1 - em(c.doan(122, 140)), S = 1.55 * hien * tan; Location goc = cong(g, h, -4).add(0, 0.6 + Math.sin(c.t * 0.06) * 0.15, 0); ghep(phat, goc, q, S);
            for (int i = 0; i < 16; i++) { double a = i * PI2 / 16, nga = i % 2 == 0 ? 0.9 : 0.45; Vector d = new Vector(Math.cos(a) * Math.sin(nga), Math.cos(nga), Math.sin(a) * Math.sin(nga)); c.vat.get(so[0] + i).dat(cong(cong(goc, Math.cos(a) * 1.7 * S, 0.2 * S, Math.sin(a) * 1.7 * S), d, 0.7 * S), doc(d), 0.75 * S, 1.5 * S, 0.2 * S); }
            Location nhat = diaPhuong(goc, q, 0, 4.3 * S, -1.1 * S); Vector ph = phai(h);
            for (int i = 0; i < 16; i++) { double a = i * PI2 / 16 + c.t * 0.02, r = (i % 2 == 0 ? 2.5 : 2.2) * S; Location l = cong(nhat, ph, Math.cos(a) * r).add(0, Math.sin(a) * r, 0); Vector d = ph.clone().multiply(Math.cos(a)).setY(Math.sin(a)); c.vat.get(so[0] + 16 + i).dat(l, doc(d), 0.22 * S, (i % 2 == 0 ? 1.5 : 0.8) * S, 0.14 * S); }
            c.vat.get(so[0] + 32).dat(diaPhuong(goc, q, 0, 3.05 * S, 0.62 * S), q, 4.5 * S);
            if (c.t % 3 == 0) { vong(cong(g, 0, 0.1, 0), 10 * hien * tan, 0xFFD84A, 1.6f, 56, c.t * 0.02); for (int i = 0; i < 10; i++) mau(tron(g, rd(1, 10), rd(0, PI2), rd(0, 4)), 0xFFF0A0, 1.2f); }
            if (c.t >= 28 && c.t % 15 == 0 && c.t < 122) {
                c.trung(g, 10.5, luc * (1.0 / 5), false, e -> { boolean ta = vongLinh(e); if (ta) e.setFireTicks(80); doanThang(cong(nhat, 0, 0, 0), cong(e.getLocation(), 0, 1, 0), 0xFFE070, 1.6f, 0.6); });
                hoiMau(p, pl.mauToiDa(p) * 0.03); for (Entity e : p.getNearbyEntities(8, 5, 8)) if (e instanceof Player q2 && !q2.isDead()) hoiMau(q2, pl.mauToiDa(q2) * 0.02);
                c.tieng(g, "block.bell.use", 0.9, 0.9); song(g, 5, 0xFFF0A0, 2f); song(g, 9, 0xFFD84A, 2f);
            }
        });
    }

    // ==================== MA TU ====================
    private void maTrao(Player p, double luc) {
        Location g = san(ngam(p, 24)); Vector h = phang(dau(p).getDirection()); List<Phan> tay = new ArrayList<>(); Quaternionf q = quayY(goc(h));
        pt.dien(p, KyNang.MA_MA_TRAO, 54, c -> {
            if (c.t == 0) { tay.addAll(banTay(c, Material.BLACK_CONCRETE, g, 0x8A2BE2)); c.vat(Material.CRYING_OBSIDIAN, g, 0x8A2BE2); c.tieng(g, "entity.wither.ambient", 1, 0.6); }
            double nut = ham(c.doan(0, 10)), vo = vut(c.doan(8, 20)), keoVe = em(c.doan(26, 44)), tan = 1 - c.doan(44, 54); Location khe = cong(cong(g, h, 5), 0, 7, 0), l = noi(noi(khe, cong(g, 0, 1.6, 0), vo), khe, keoVe);
            // khe nứt hư không
            for (int i = 0; i < 12; i++) { double x = rd(-1, 1); mau(cong(cong(khe, phai(h), x * 2.6 * nut), 0, (1 - Math.abs(x)) * rd(-1.6, 1.6), 0), i % 2 == 0 ? 0x8A2BE2 : 0x100018, 2.2f); }
            ghep(tay, l, new Quaternionf(q).rotateY((float) Math.PI).rotateX((float) (0.6 + 0.35 * vo)), 2.5 * nut * tan);
            khuc(c.vat.get(tay.size()), khe, cong(l, h, 1.2), 1.3 * nut * tan);
            for (int i = 0; i < 5; i++) mau(cong(l, rd(-1.8, 1.8), rd(-1, 1), rd(-1.8, 1.8)), 0x5A1090, 1.8f);
            if (c.t == 20) { double[] hut = {0}; c.trung(g, 4, luc, false, e -> { hieu(e, PotionEffectType.WITHER, 60, 1); keo(e, p.getLocation(), 0.9); hut[0] += luc * 0.2; }); hoiMau(p, Math.min(pl.mauToiDa(p) * 0.15, pl.raTim(p, hut[0]))); c.tieng(g, "entity.wither.break_block", 1, 0.7); c.tieng(g, "entity.vex.charge", 1, 0.5); HieuUng.hat(cong(g, 0, 1, 0), "SOUL", 20, 1.2, 0.8, 1.2, 0.08); if (hut[0] > 0) c.daTrung.add(p.getUniqueId()); }
            if (c.t > 20 && c.t < 40 && c.daTrung.contains(p.getUniqueId())) for (int i = 0; i < 4; i++) mau(noi(cong(g, 0, 1, 0), cong(p.getLocation(), 0, 1, 0), (c.t - 20 + i * 0.25) / 20.0), 0xD01040, 1.8f);
        });
    }

    private void toaLien(Player p, double luc, int cap) {
        Location g = san(ngam(p, 24)); int n = 9;
        pt.dien(p, KyNang.MA_TOA_LIEN, 82, c -> {
            if (c.t == 0) { for (int i = 0; i < n * 9; i++) c.vat(i % 9 == 8 ? Material.NETHERITE_BLOCK : Material.POLISHED_BLACKSTONE, g, i % 9 == 8 ? 0x8A2BE2 : -1); c.chu("封", 0xA040FF, g); c.tieng(g, "block.portal.trigger", 0.6, 1.7); }
            double thu = em(c.doan(66, 80)); Location tim = cong(g, 0, 1.4, 0);
            for (int i = 0; i < n; i++) {
                double a = i * PI2 / n, bat = ham(c.doan(6 + i * 2, 16 + i * 2)) * (1 - thu); Location dat = tron(g, 6.5, a, 0), dau = noi(dat, tim, bat).add(0, Math.sin(bat * Math.PI) * 2.6, 0); Vector d = dau.toVector().subtract(dat.toVector());
                if (c.t == 6 + i * 2) { c.tieng(dat, "block.anvil.place", 0.7, 1.3); bui(dat, 0x5A1090, 2f, 8, 0.4, 0.2, 0.4); }
                for (int j = 0; j < 9; j++) { double k = (j + 0.5) / 9 * bat; Location l = noi(dat, tim, k).add(0, Math.sin(k * Math.PI) * 2.6 + (bat > 0.95 ? Math.sin(c.t * 0.9 + j) * 0.05 : 0), 0); double k2 = k + 0.03; Vector td = noi(dat, tim, k2).add(0, Math.sin(k2 * Math.PI) * 2.6, 0).toVector().subtract(l.toVector()); boolean mui = j == 8; c.vat.get(i * 9 + j).dat(l, doc(td).rotateY(j % 2 * 1.57f), bat < 0.02 ? 0 : mui ? 0.4 : 0.42, bat < 0.02 ? 0 : mui ? 0.8 : 0.72 * d.length() / 6, bat < 0.02 ? 0 : mui ? 0.4 : 0.13); }
            }
            c.vat.get(n * 9).dat(g, ngua(c.t * 0.04), 24 * ham(c.doan(0, 14)) * (1 - thu)); if (c.t % 3 == 0) tranDo(g, 6.5 * (1 - thu), 9, -c.t * 0.03, 0x8A2BE2, 0x300050);
            if (c.t == 26 || c.t == 40 || c.t == 54) { c.trung(g, 6.5, luc * 0.3, false, e -> { hieu(e, PotionEffectType.SLOW, 40 + cap * 3, 5); hieu(e, PotionEffectType.WEAKNESS, 60, 0); keo(e, g, 0.6); }); c.tieng(g, "block.anvil.land", 1, 0.6); HieuUng.hat(tim, "SOUL_FIRE_FLAME", 16, 0.6, 0.8, 0.6, 0.06); }
        });
    }

    /** Đôi cánh mở sau lưng. */
    static void canh(List<Vat> v, Location lung, Vector h, double s, double vo, double hien) {
        Vector ph = phai(h); int m = v.size() / 2;
        for (int b = 0; b < 2; b++) for (int i = 0; i < m; i++) {
            int ben = b == 0 ? -1 : 1; double g = 1.15 - i * 0.33 + vo; Vector d = ph.clone().multiply(ben * Math.cos(g)).add(h.clone().multiply(-0.35)).setY(Math.sin(g)).normalize(); double dai = (2.5 - i * 0.22) * s * hien;
            v.get(b * m + i).dat(cong(cong(lung, ph, ben * 0.25), d, dai * 0.55), doc(d), 0.5 * s * hien, dai, 0.07 * hien);
        }
    }
    private boolean giaiThe(Player p, int cap) {
        double mat = pl.mauToiDa(p) * 0.15; if (p.getHealth() <= mat + 1) { pl.thanhNho(p, "&cKhí huyết không đủ để giải thể!"); return false; }
        p.setHealth(p.getHealth() - mat); int dai = (int) (CanBang.phuTro(pl.kho.lay(p.getUniqueId()), cap) * 20), hinh = Math.min(dai, 260); pl.hieuLuc.dat(p, "GIAI_THE", "&5Thiên Ma Giải Thể", HieuLuc.Loai.PHU_TRO, dai / 20.0, 0xA01040, "LARGE_SMOKE", null);
        p.addPotionEffect(new PotionEffect(PotionEffectType.INCREASE_DAMAGE, dai, 1 + cap / 5, false, false, true)); p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, dai, 1, false, false, true)); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, dai, 0, false, false, true));
        pt.dien(p, KyNang.MA_GIAI_THE, hinh, c -> {
            Location g = p.getLocation(); double y = Math.toRadians(g.getYaw()); Vector h = new Vector(-Math.sin(y), 0, Math.cos(y));
            if (c.t == 0) { for (int i = 0; i < 12; i++) c.vat(i % 2 == 0 ? Material.BLACK_CONCRETE : Material.CRIMSON_HYPHAE, g, i % 3 == 0 ? 0xA01040 : -1); c.chu("魔", 0xC02050, g); c.tieng(g, "entity.wither.spawn", 0.8, 1.2); }
            double hien = ham(c.doan(0, 14)) * (1 - em(c.doan(hinh - 14, hinh))); canh(c.vat.subList(0, 12), cong(cong(g, h, -0.4), 0, 1.25, 0), h, 1, Math.sin(c.t * 0.16) * 0.22, hien);
            c.vat.get(12).dat(cong(cong(g, h, -0.7), 0, 3.3, 0), nhin(h.clone().multiply(-1)), 6 * hien * (1 - c.doan(40, 60)));
            if (c.t < 16) { cau(cong(g, 0, 1, 0), 0.5 + c.t * 0.3, 0xA01040, 2f, 26, c.t); if (c.t == 6) HieuUng.hat(cong(g, 0, 1, 0), "LARGE_SMOKE", 30, 1, 1, 1, 0.08); }
            if (c.t % 3 == 0) { bui(cong(g, 0, 0.9, 0), c.t % 2 == 0 ? 0x400010 : 0x8A2BE2, 1.4f, 3, 0.4, 0.6, 0.4); mau(tron(g, 0.8, c.t * 0.3, 0.1), 0xC02050, 1.3f); }
        });
        return true;
    }

    private void maVuc(Player p, double luc) {
        Location g = san(ngam(p, 18)); double R = 11; int n = 12;
        pt.dien(p, KyNang.MA_MA_VUC, 150, c -> {
            if (c.t == 0) { for (int i = 0; i < n; i++) c.vat(i % 3 == 0 ? Material.SKELETON_SKULL : Material.WITHER_SKELETON_SKULL, g, i % 3 == 0 ? 0x8A2BE2 : -1); for (int i = 0; i < 8; i++) c.vat(Material.CRYING_OBSIDIAN, g, 0x5A1090); c.chu("九幽", 0x9A40FF, g); c.tieng(g, "entity.wither.spawn", 1, 0.5); c.tieng(g, "ambient.cave", 1.5, 0.6); }
            double mo = ham(c.doan(0, 26)), tan = 1 - em(c.doan(136, 150)), r = R * mo * tan;
            if (c.t % 2 == 0) cau(g, r, c.t % 4 == 0 ? 0x180028 : 0x5A1090, 2.6f, 70, c.t * 0.03);
            if (c.t % 5 == 0) tranDo(g, r, 9, c.t * 0.015, 0x8A2BE2, 0x401060);
            for (int i = 0; i < n; i++) { double a = c.t * (0.05 + i % 4 * 0.012) + i * PI2 / n, rr = r * (0.45 + 0.35 * Math.sin(c.t * 0.03 + i * 1.7)); Location l = tron(g, rr, a, 1.6 + Math.sin(c.t * 0.07 + i) * 1.1 + i % 3 * 1.3); Location l2 = tron(g, rr, a + 0.1, 1.6); c.vat.get(i).dat(l, nhin(l2.toVector().subtract(l.toVector()).setY(0)), 1.5 * mo * tan); if (c.t % 2 == i % 2) { mau(l, 0x35206A, 1.8f); HieuUng.hat(l, "SOUL_FIRE_FLAME", 1, 0.1, 0.1, 0.1, 0.01); } }
            for (int i = 0; i < 8; i++) { double a = i * PI2 / 8, k = ham(c.doan(4 + i, 20 + i)) * tan; Vector d = new Vector(-Math.cos(a) * 0.35, 1, -Math.sin(a) * 0.35); c.vat.get(n + i).dat(cong(tron(g, R * 0.97, a, 0), d, 2.4 * k), doc(d), 0.8 * k, 5 * k, 0.8 * k); }
            c.vat.get(n + 8).dat(g, ngua(c.t * 0.01), 30 * mo * tan);
            if (c.t >= 28 && c.t % 14 == 0 && c.t < 136) { double[] hut = {0}; c.trung(g, R, luc * 0.2, false, e -> { hieu(e, PotionEffectType.WITHER, 40, 0); hieu(e, PotionEffectType.SLOW, 30, 1); if (e instanceof Player) hieu(e, PotionEffectType.BLINDNESS, 40, 0); HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "SOUL", 6, 0.3, 0.5, 0.3, 0.05); hut[0] += luc * 0.02; }); hoiMau(p, Math.min(pl.mauToiDa(p) * 0.03, pl.raTim(p, hut[0]))); c.tieng(g, "entity.vex.ambient", 1.4, 0.5); }
        });
    }

    // ==================== HUYẾT HẢI KINH ====================
    private void huyetNhan(Player p, double luc) {
        Vector h = phang(dau(p).getDirection()); double go = Math.atan2(h.getZ(), h.getX());
        pt.dien(p, KyNang.HU_HUYET_NHAN, 42, c -> {
            Location g = cong(p.getLocation(), 0, 1.0, 0); if (c.t == 0) { for (int i = 0; i < 21; i++) c.vat(i % 2 == 0 ? Material.RED_STAINED_GLASS : Material.REDSTONE_BLOCK, g, i % 7 == 3 ? 0xFF1030 : -1); c.tieng(g, "item.trident.throw", 1.2, 0.7); }
            double t = c.t / 40.0, xa = Math.sin(Math.min(1, t) * Math.PI) * 26; if (c.t == 20) c.daTrung.clear();
            for (int b = 0; b < 3; b++) {
                double a = go + (b - 1) * 0.5 + (t - 0.5) * 0.9 * (b == 0 ? -1 : b == 1 ? 0.4 : 1); Location l = tron(g, xa, a, Math.sin(t * PI2 + b) * 0.4); double xoay = c.t * 0.9 + b * 2;
                for (int i = 0; i < 7; i++) { double k = (i / 6.0 - 0.5) * 2.6, gx = xoay + k; Location m = tron(l, 1.7, gx, 0); c.vat.get(b * 7 + i).dat(m, quayY(-gx), 0.5 * Math.cos(k * 0.6), 0.09, 0.85); if (i == c.t % 7) mau(m, 0xD00020, 1.6f); }
                bui(l, 0x900010, 1.5f, 3, 0.8, 0.1, 0.8); c.trung(l, 2.5, luc * 0.55, true, e -> { bui(cong(e.getLocation(), 0, 1, 0), 0xC00018, 1.8f, 14, 0.4, 0.6, 0.4); hoiMau(p, Math.min(pl.mauToiDa(p) * 0.02, pl.raTim(p, luc * 0.08))); });
            }
            if (c.t % 6 == 0) c.tieng(g, "entity.player.attack.sweep", 0.8, 0.7);
        });
    }

    private boolean huyetDon(Player p, double luc) {
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p)) { T.gui(p, "&cKhông thể thi triển độn pháp lúc này!"); return false; }
        Location tu = p.getLocation(), m = dau(p); Vector h = m.getDirection().normalize(); World w = p.getWorld();
        RayTraceResult r = w.rayTraceBlocks(m, h, 14, FluidCollisionMode.NEVER, true); double xa = r == null ? 14 : Math.max(0, r.getHitPosition().distance(m.toVector()) - 0.9); Location toi = tu.clone();
        for (double d = xa; d > 0.5; d -= 0.5) { Location thu = cong(tu, h, d); if (thu.getBlock().isPassable() && cong(thu, 0, 1, 0).getBlock().isPassable() && !thu.getBlock().isLiquid()) { toi = thu; break; } }
        toi.setYaw(tu.getYaw()); toi.setPitch(tu.getPitch()); if (!p.teleport(toi, PlayerTeleportEvent.TeleportCause.PLUGIN)) return false; p.setFallDistance(0); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 30, 0, false, false, false));
        Location den = toi.clone(); Quaternionf q = nhin(phang(h)); List<Phan> than = new ArrayList<>();
        pt.dien(p, KyNang.HU_HUYET_DON, 40, c -> {
            if (c.t == 0) {
                Material d = Material.REDSTONE_BLOCK; than.add(phan(c.vat(d, tu, 0xFF1030), 0, 1.1, 0, 0.5, 0.75, 0.28)); than.add(phan(c.vat(d, tu, 0xFF1030), 0, 1.72, 0, 0.48, 0.48, 0.48)); for (int s = -1; s <= 1; s += 2) { than.add(phan(c.vat(d, tu), s * 0.37, 1.1, 0, 0.23, 0.72, 0.24)); than.add(phan(c.vat(d, tu), s * 0.13, 0.37, 0, 0.24, 0.74, 0.25)); }
                c.tieng(tu, "entity.enderman.teleport", 1, 0.6); for (int i = 0; i < 26; i++) bui(noi(cong(tu, 0, 1, 0), cong(den, 0, 1, 0), i / 25.0), i % 2 == 0 ? 0xC00018 : 0x500008, 2.2f, 3, 0.25, 0.5, 0.25);
            }
            if (c.t < 16) { ghep(than, tu, q, 1 + c.t * 0.03 * Math.abs(Math.sin(c.t))); cau(cong(tu, 0, 1, 0), 2.5 - c.t * 0.13, 0xC00018, 1.4f, 14, c.t * 0.4); }
            if (c.t == 16) { than.forEach(f -> f.v().an(tu)); c.trung(tu, 5, luc, false, e -> hoiMau(p, Math.min(pl.mauToiDa(p) * 0.03, pl.raTim(p, luc * 0.1)))); for (int i = 0; i < 2; i++) cau(cong(tu, 0, 1, 0), 2 + i * 1.5, 0xC00018, 2.5f, 40, i); HieuUng.hat(cong(tu, 0, 1, 0), "EXPLOSION_LARGE", 2, 0.5, 0.5, 0.5, 0); c.tieng(tu, "entity.generic.explode", 1, 1); c.tieng(tu, "entity.slime.squish", 1.5, 0.5); }
            if (c.t >= 16 && c.t < 28) song(tu, (c.t - 16) * 0.5, 0xC00018, 2f);
        });
        return true;
    }

    private void huyetLien(Player p, double luc) {
        Location g = san(ngam(p, 22));
        pt.dien(p, KyNang.HU_HUYET_LIEN, 90, c -> {
            if (c.t == 0) { for (int i = 0; i < 36; i++) c.vat(i < 14 ? Material.REDSTONE_BLOCK : i < 26 ? Material.RED_CONCRETE : Material.CRIMSON_HYPHAE, g, i % 4 == 0 ? 0xFF2040 : -1); c.vat(Material.SHROOMLIGHT, g, 0xFF4060); c.tieng(g, "block.sculk_shrieker.shriek", 0.6, 1.6); }
            double tan = 1 - em(c.doan(76, 90)), xoay = c.t * 0.025; int[] sl = {14, 12, 10}; double[] nga = {1.25, 0.85, 0.45}, dai = {4.2, 3.4, 2.5}, r0 = {1.5, 1.0, 0.5}; int k = 0;
            for (int t = 0; t < 3; t++) { double mo = ham(c.doan(t * 5, 22 + t * 6)), dap = Math.sin(c.t * 0.35) * 0.05; for (int i = 0; i < sl[t]; i++) { double a = xoay * (t % 2 == 0 ? 1 : -1) + i * PI2 / sl[t], ng = nga[t] * mo + dap; Vector d = new Vector(Math.cos(a) * Math.sin(ng), Math.cos(ng), Math.sin(a) * Math.sin(ng)); double L = dai[t] * mo * tan; c.vat.get(k++).dat(cong(tron(g, r0[t] * mo, a, 0.2), d, L * 0.5), doc(d).rotateY((float) 0), 0.95 * mo * tan, L, 0.95 * mo * tan * 0.35); if ((i + c.t) % 7 == 0) mau(cong(tron(g, r0[t], a, 0.2), d, L), 0xFF3050, 1.6f); } }
            double tim = ham(c.doan(16, 30)) * tan; c.vat.get(36).dat(cong(g, 0, 1.4 + Math.sin(c.t * 0.2) * 0.2, 0), new Quaternionf().rotateXYZ(c.t * 0.05f, c.t * 0.08f, 0), 0.9 * tim);
            if (c.t % 4 == 0) tranDo(g, 5.6 * ham(c.doan(0, 20)) * tan, 7, -xoay * 2, 0xC00018, 0x600010);
            if (c.t >= 20 && c.t % 11 == 0 && c.t < 77) { double[] hut = {0}; c.trung(g, 6, luc * 0.23, false, e -> { hut[0] += luc * 0.05; keo(e, g, 0.4); doanThang(cong(e.getLocation(), 0, 1, 0), cong(g, 0, 1.4, 0), 0xD00020, 1.5f, 0.4); }); if (hut[0] > 0) { hoiMau(p, Math.min(pl.mauToiDa(p) * 0.05, pl.raTim(p, hut[0]))); doanThang(cong(g, 0, 1.4, 0), cong(p.getLocation(), 0, 1, 0), 0xFF4060, 1.1f, 0.7); } c.tieng(g, "entity.warden.heartbeat", 1.6, 0.8); }
        });
    }

    private void huyetLong(Player p, double luc) {
        Location s0 = p.getLocation(), g = san(ngam(p, 32)); PhapTuong.Rong[] r = new PhapTuong.Rong[1]; double A = 20, B = 40; Location dinh = tron(s0, 4.5, 20 * 0.42 + 6, 11); // xoáy quanh thân 20 khối, sau đó vòng lên cao rồi bổ xuống
        DoubleFunction<Location> f = s -> {
            if (s < A) { double k = s / A; return tron(s0, 2.6 + k * 1.9, s * 0.42 + 6, 0.6 + k * 10.4); }
            double t = Math.min(1.35, (s - A) / (B - A)); Location a = noi(dinh, cong(g, 0, 24, 0), t), b = noi(cong(g, 0, 24, 0), g, t); return noi(a, b, t);
        };
        pt.dien(p, KyNang.HU_HUYET_LONG, 104, c -> {
            if (c.t == 0) { r[0] = pt.new Rong(c, Material.RED_CONCRETE, Material.REDSTONE_BLOCK, Material.BONE_BLOCK, s0, 24, 1.5, 0xFF1030); c.tieng(s0, "entity.ender_dragon.growl", 1.5, 0.7); }
            double s = c.t < 52 ? c.t * 0.5 : 26 + (c.t - 52) * 1.0; if (s > B - 1 && s < B + 0.1) s = B; r[0].bo(f, Math.min(s, B + 4), 0xC00018);
            if (c.t % 2 == 0) bui(f.apply(Math.min(B, s)), 0xFF2040, 2.4f, 6, 0.6, 0.6, 0.6); if (c.t < 40 && c.t % 4 == 0) tranDo(cong(s0, 0, 0.1, 0), 4.5, 7, c.t * 0.06, 0xC00018, 0x600010); if (c.t > 24 && c.t < 66 && c.t % 4 == 0) tranDo(g, 7, 9, -c.t * 0.05, 0xFF1030, 0x800010);
            if (c.t == 50) c.tieng(g, "entity.ender_dragon.growl", 1.8, 0.9);
            if (c.t == 66) { double[] hut = {0}; c.trung(g, 8, luc, false, e -> { hut[0] += luc * 0.12; day(e, new Vector(0, 0.9, 0)); hieu(e, PotionEffectType.WITHER, 60, 1); }); hoiMau(p, Math.min(pl.mauToiDa(p) * 0.2, pl.raTim(p, hut[0]))); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", 2, 1.5, 0.5, 1.5, 0); bui(cong(g, 0, 1.5, 0), 0xC00018, 3f, 80, 3.5, 1.5, 3.5); c.tieng(g, "entity.generic.explode", 1.8, 0.5); }
            if (c.t >= 66 && c.t < 82) { song(g, (c.t - 66) * 0.8, 0xFF1030, 2.4f); for (int i = 0; i < 10; i++) mau(tron(g, 2.5, c.t + i * PI2 / 10, (c.t - 66) * 0.5), 0xC00018, 2.2f); }
        });
    }

    private void huyetHai(Player p, double luc) {
        Location g = san(p.getLocation()); double R = 16; int o = 9; double co = 2 * R / o; List<List<Phan>> tay = new ArrayList<>(); Location[] cho = new Location[6]; List<Integer> oTron = new ArrayList<>();
        for (int i = 0; i < o * o; i++) { double x = (i % o - o / 2) * co, z = (i / o - o / 2) * co; if (x * x + z * z <= (R + 0.5) * (R + 0.5)) oTron.add(i); }
        pt.dien(p, KyNang.HU_HUYET_HAI, 200, c -> {
            int m = oTron.size();
            if (c.t == 0) { for (int i = 0; i < m; i++) c.vat(i % 3 == 0 ? Material.RED_CONCRETE : Material.RED_STAINED_GLASS, g); for (int i = 0; i < 6; i++) { tay.add(banTay(c, Material.REDSTONE_BLOCK, g, i % 2 == 0 ? 0xFF1030 : -1)); c.vat(Material.REDSTONE_BLOCK, g); } c.chu("血海", 0xFF2040, g); c.tieng(g, "entity.elder_guardian.curse", 1, 0.5); c.tieng(g, "entity.wither.spawn", 0.8, 0.6); }
            double dang = em(c.doan(0, 40)), tan = 1 - em(c.doan(180, 200)), lan = R * ham(c.doan(0, 40));
            if (c.t % 2 == 0) for (int j = 0; j < m; j++) { int i = oTron.get(j); double x = (i % o - o / 2) * co, z = (i / o - o / 2) * co, d = Math.sqrt(x * x + z * z), hien = Math.max(0, Math.min(1, (lan - d) / 3 + 0.3)) * tan; if (c.t == 0) hien = 0; double song = Math.sin(d * 0.55 - c.t * 0.14) * 0.32 + Math.sin(x * 0.4 + c.t * 0.09) * 0.2; c.vat.get(j).dat(cong(g, x, -0.35 + dang * 0.55 + song, z), new Quaternionf().rotateZ((float) (Math.cos(x * 0.4 + c.t * 0.09) * 0.07)), co * 1.02 * hien, 0.16, co * 1.02 * hien); }
            for (int i = 0; i < 6; i++) {
                int ky = (c.t - 30 + i * 9) % 46; List<Phan> b = tay.get(i); Vat cang = c.vat.get(m + i * (b.size() + 1) + b.size());
                if (c.t < 40 || c.t > 184) { b.forEach(f -> f.v().an(g)); cang.an(g); continue; }
                if (ky == 0 || cho[i] == null) { List<LivingEntity> ds = pl.thiTrien.quanh(p, g, R, null); cho[i] = ds.isEmpty() ? tron(g, rd(4, 14), rd(0, PI2), 0) : san(ds.get(ThreadLocalRandom.current().nextInt(ds.size())).getLocation()); }
                double len = Math.sin(Math.min(1, ky / 40.0) * Math.PI), s = 1.9; Quaternionf q = quayY(goc(phang(g.toVector().subtract(cho[i].toVector())))).rotateX((float) (-Math.PI / 2 + 0.25 + 0.5 * Math.max(0, len - 0.6))); Location l = cong(cho[i], 0, -2.4 + len * 5, 0);
                ghep(b, l, q, len < 0.05 ? 0 : s); khuc(cang, cong(cho[i], 0, -0.3, 0), cong(l, 0, -0.8, 0), len < 0.4 ? 0 : 1.1);
                if (ky % 3 == 0) bui(cong(cho[i], 0, 0.4, 0), 0xC00018, 2f, 5, 0.8, 0.3, 0.8);
            }
            c.vat.get(c.vat.size() - 1).dat(cong(g, 0, 7, 0), quayY(goc(phang(dau(p).getDirection())) + Math.PI), 18 * dang * (1 - c.doan(60, 80)));
            for (int i = 0; i < 7; i++) mau(tron(g, rd(0, lan), rd(0, PI2), rd(0.3, 1.6)), i % 2 == 0 ? 0xFF2040 : 0x800010, 1.8f); if (c.t % 5 == 0) vong(cong(g, 0, 0.6, 0), lan, 0xC00018, 2.2f, 60, c.t * 0.03);
            if (c.t >= 40 && c.t % 16 == 0 && c.t < 184) { double[] hut = {0}; c.trung(g, R, luc * 0.17, false, e -> { hieu(e, PotionEffectType.SLOW, 30, 2); hieu(e, PotionEffectType.WITHER, 30, 0); hut[0] += luc * 0.02; }); hoiMau(p, Math.min(pl.mauToiDa(p) * 0.04, pl.raTim(p, hut[0]))); c.tieng(g, "entity.player.splash.high_speed", 1, 0.5); c.tieng(g, "entity.warden.heartbeat", 1.6, 0.6); }
        });
    }

    // ==================== VẠN HỒN LỤC ====================
    private void quyHoa(Player p, double luc) {
        int n = 9; Location[] vt = new Location[n]; LivingEntity[] dich = new LivingEntity[n]; boolean[] het = new boolean[n];
        pt.dien(p, KyNang.HO_QUY_HOA, 100, c -> {
            Location g = cong(p.getLocation(), 0, 1.2, 0); if (c.t == 0) { for (int i = 0; i < n; i++) c.vat(Material.SEA_LANTERN, g, 0x35E0C0); c.tieng(g, "entity.vex.ambient", 1, 0.6); }
            for (int i = 0; i < n; i++) {
                Vat v = c.vat.get(i); if (het[i]) { v.an(g); continue; }
                Location cho = tron(g, 1.9 * ham(c.doan(0, 14)), c.t * 0.13 + i * PI2 / n, Math.sin(c.t * 0.2 + i * 2) * 0.5); int di = 20 + i * 4;
                if (c.t < di) vt[i] = cho; else {
                    if (dich[i] == null || !dich[i].isValid() || dich[i].isDead()) { List<LivingEntity> ds = pl.thiTrien.quanh(p, vt[i], 18, null); dich[i] = ds.isEmpty() ? null : ds.get(i % Math.min(3, ds.size())); if (c.t == di) c.tieng(vt[i], "entity.blaze.shoot", 0.5, 1.6); }
                    if (dich[i] == null) vt[i] = noi(vt[i], cho, 0.3); else {
                        Location d = cong(dich[i].getLocation(), 0, 1, 0); if (d.getWorld() != c.w) { dich[i] = null; continue; }
                        double xa = d.distance(vt[i]); if (xa < 1.1) { het[i] = true; c.trung(d, 1.8, luc * 0.2, false, e -> hieu(e, PotionEffectType.WITHER, 50, 0)); HieuUng.hat(d, "SOUL_FIRE_FLAME", 24, 0.3, 0.4, 0.3, 0.09); bui(d, 0x35E0C0, 2f, 10, 0.5, 0.5, 0.5); c.tieng(d, "entity.generic.burn", 0.8, 1.2); continue; }
                        vt[i] = noi(vt[i], d, Math.min(1, 0.95 / xa)).add(Math.sin(c.t * 0.5 + i) * 0.15, Math.cos(c.t * 0.6 + i) * 0.15, 0);
                    }
                }
                v.dat(vt[i], new Quaternionf().rotateXYZ(c.t * 0.2f, c.t * 0.15f, 0), 0.26); HieuUng.hat(vt[i], "SOUL_FIRE_FLAME", 2, 0.05, 0.08, 0.05, 0.012); mau(vt[i], 0x35E0C0, 1.2f);
            }
        });
    }

    private void bachCot(Player p, double luc) {
        Location g = san(ngam(p, 24)); int n = 40; double[][] x = new double[n][4]; for (int i = 0; i < n; i++) { int t = i < 6 ? 0 : i < 18 ? 1 : 2; x[i][0] = new double[]{1.2, 3.6, 6.2}[t] + rd(-0.5, 0.5); x[i][1] = i * 2.399 + rd(-0.2, 0.2); x[i][2] = rd(2.4, 4.8) - t * 0.4; x[i][3] = 6 + t * 7 + rd(0, 4); }
        pt.dien(p, KyNang.HO_BACH_COT, 78, c -> {
            if (c.t == 0) { for (int i = 0; i < n; i++) { c.vat(Material.BONE_BLOCK, g, i % 6 == 0 ? 0xE0FFF0 : -1); c.vat(Material.QUARTZ_BLOCK, g); } for (int i = 0; i < 4; i++) c.vat(Material.SKELETON_SKULL, g, 0x35E0C0); }
            double vo = c.doan(58, 70);
            for (int i = 0; i < n; i++) { double k = ham(c.doan((int) x[i][3], (int) x[i][3] + 5)), a = x[i][1], L = x[i][2]; Vector d = new Vector(Math.cos(a) * 0.3, 1, Math.sin(a) * 0.3).normalize(); Location ch = tron(g, x[i][0] + vo * 3, a, vo * 1.5 - vo * vo * 3); double s = 1 - vo; if (k <= 0) { c.vat.get(i * 2).an(g); c.vat.get(i * 2 + 1).an(g); continue; }
                Quaternionf q = doc(d).rotateX((float) (vo * i % 5)); c.vat.get(i * 2).dat(cong(ch, d, L * 0.32 * k), q, 0.55 * s, L * 0.65 * k * s, 0.55 * s); c.vat.get(i * 2 + 1).dat(cong(ch, d, L * 0.8 * k), q, 0.28 * s, L * 0.42 * k * s, 0.28 * s);
                if (c.t == (int) x[i][3] + 1) { bui(ch, 0xE8E8D8, 1.8f, 5, 0.3, 0.3, 0.3); if (i % 4 == 0) c.tieng(ch, "entity.skeleton.hurt", 1, 0.5); } }
            for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2 + 0.4; Location l = tron(g, 7.2, a, -0.6 + ham(c.doan(10, 24)) * 1.8); c.vat.get(n * 2 + i).dat(l, nhin(phang(g.toVector().subtract(l.toVector()))), 2.4 * ham(c.doan(10, 24)) * (1 - vo)); if (c.t > 20 && c.t % 3 == 0) HieuUng.hat(l, "SOUL_FIRE_FLAME", 2, 0.3, 0.3, 0.3, 0.01); }
            if (c.t % 4 == 0 && c.t < 58) tranDo(g, 7 * ham(c.doan(0, 16)), 5, c.t * 0.03, 0x35E0C0, 0xE8E8D8);
            for (int t = 0; t < 3; t++) if (c.t == 8 + t * 7) { c.trung(g, 2.6 + t * 2.4, luc * 0.24, false, e -> { day(e, new Vector(0, 0.45, 0)); hieu(e, PotionEffectType.SLOW, 50, 2); }); c.tieng(g, "block.bone_block.break", 1.6, 0.5 + t * 0.1); }
            if (c.t == 58) { c.trung(g, 7.5, luc * 0.45, false, null); c.tieng(g, "entity.wither_skeleton.death", 1.4, 0.6); c.tieng(g, "block.bone_block.break", 2, 0.5); bui(cong(g, 0, 1.5, 0), 0xF0F0E0, 2.4f, 60, 3.5, 1.2, 3.5); }
        });
    }

    private void honPhien(Player p, double luc) {
        Location g = san(ngam(p, 10)); Vector h = phang(dau(p).getDirection()), ph = phai(h); int n = 8; Location[] hon = new Location[n]; LivingEntity[] dich = new LivingEntity[n]; int vai = 14;
        pt.dien(p, KyNang.HO_HON_PHIEN, 190, c -> {
            if (c.t == 0) { c.vat(Material.DARK_OAK_LOG, g); c.vat(Material.DARK_OAK_LOG, g); c.vat(Material.SKELETON_SKULL, g, 0x35E0C0); for (int i = 0; i < vai; i++) c.vat(i % 7 == 0 ? Material.CRIMSON_HYPHAE : Material.BLACK_CONCRETE, g, i % 7 == 6 ? 0x35E0C0 : -1); c.chu("萬魂", 0x50FFD8, g); c.chu("萬魂", 0x50FFD8, g); for (int i = 0; i < n; i++) c.vat(Material.SKELETON_SKULL, g, 0x35E0C0); c.tieng(g, "entity.evoker.prepare_summon", 1.4, 0.6); }
            double cam = vut(c.doan(0, 12)), mo = ham(c.doan(12, 26)), tan = 1 - em(c.doan(174, 190)); Location ch = cong(g, 0, 9 * (1 - cam), 0);
            c.vat.get(0).dat(cong(ch, 0, 3.4, 0), new Quaternionf(), 0.28 * tan, 6.8 * tan, 0.28 * tan); khuc(c.vat.get(1), cong(cong(ch, 0, 6.2, 0), ph, -1.5), cong(cong(ch, 0, 6.2, 0), ph, 1.5), 0.2 * tan); c.vat.get(2).dat(cong(ch, 0, 7.2, 0), nhin(h.clone().multiply(-1)), 1.6 * tan);
            for (int i = 0; i < vai; i++) { int cot = i / 7, hang = i % 7; double gio = Math.sin(c.t * 0.18 - hang * 0.6) * 0.09 * hang; Location l = cong(cong(cong(ch, 0, 5.85 - hang * 0.62 * mo, 0), ph, cot == 0 ? -0.66 : 0.66), h, -0.25 - gio); c.vat.get(3 + i).dat(l, nhin(h).rotateX((float) (Math.cos(c.t * 0.18 - hang * 0.6) * 0.16)), 1.33 * tan, 0.66 * mo * tan, 0.06); }
            Location cc = cong(cong(ch, 0, 4.0, 0), h, -0.5 - Math.sin(c.t * 0.18 - 1.8) * 0.27); c.vat.get(3 + vai).dat(cc, nhin(h.clone().multiply(-1)), 7 * mo * tan); c.vat.get(4 + vai).dat(cong(cc, h, 0.6), nhin(h), 7 * mo * tan);
            if (c.t == 12) { c.trung(g, 4, luc * 0.3, false, null); bui(g, 0x204040, 2.5f, 30, 1.5, 0.3, 1.5); c.tieng(g, "block.anvil.land", 1, 0.5); } if (c.t % 5 == 0) tranDo(g, 4 * mo * tan, 6, c.t * 0.03, 0x35E0C0, 0x105050);
            for (int i = 0; i < n; i++) {
                Vat v = c.vat.get(5 + vai + i); int ky = c.t - 28 - i * 5; if (ky < 0 || c.t > 174) { v.an(cc); continue; }
                if (hon[i] == null || ky % 40 == 0) { hon[i] = cc.clone(); List<LivingEntity> ds = pl.thiTrien.quanh(p, g, 15, null); dich[i] = ds.isEmpty() ? null : ds.get(i % ds.size()); }
                Location d = dich[i] != null && dich[i].isValid() && dich[i].getWorld() == c.w ? cong(dich[i].getLocation(), 0, 1.2, 0) : tron(g, 6 + i % 3, c.t * 0.06 + i, 3 + Math.sin(c.t * 0.1 + i)); Vector bay = d.toVector().subtract(hon[i].toVector()); double xa = bay.length();
                if (xa < 1 && dich[i] != null) { if (dich[i].isValid()) c.danh(dich[i], luc * 0.05); HieuUng.hat(d, "SOUL", 8, 0.3, 0.4, 0.3, 0.06); c.tieng(d, "entity.vex.hurt", 0.6, 0.6); hon[i] = cc.clone(); continue; }
                hon[i] = noi(hon[i], d, Math.min(1, 0.75 / Math.max(0.01, xa))).add(0, Math.sin(c.t * 0.4 + i) * 0.12, 0); v.dat(hon[i], nhin(bay), 0.95); HieuUng.hat(hon[i], "SOUL_FIRE_FLAME", 1, 0.08, 0.08, 0.08, 0.01); mau(cong(hon[i], bay.clone().normalize(), -0.6), 0x70FFE0, 1.6f);
            }
        });
    }

    private void quyMon(Player p, double luc) {
        final double W = 16, H = 21; final int TAY = 5, DONG = 182; // nhịp cổng đóng sập
        Location g = san(ngam(p, 24)); Vector h = phang(dau(p).getDirection()), ph = phai(h), nguoc = h.clone().multiply(-1); Location ch = san(cong(g, h, 8.5)); if (Math.abs(ch.getY() - g.getY()) > 5) ch.setY(g.getY());
        Quaternionf q = nhin(nguoc); Location tim = cong(ch, 0, H * 0.45, 0); double T = dayTru(W), sau = tongCao(W, H) + 1; List<List<Phan>> tay = new ArrayList<>(); int[] so = new int[1];
        pt.dien(p, KyNang.HO_QUY_MON, 206, c -> {
            if (c.t == 0) {
                Location duoi = cong(ch, 0, -sau, 0);
                taoCong(c, duoi, Material.POLISHED_BLACKSTONE_BRICKS, Material.CRYING_OBSIDIAN, Material.OBSIDIAN, Material.NETHERITE_BLOCK, Material.CYAN_STAINED_GLASS, 0x35E0C0);
                c.chu("鬼門關", 0x50FFD8, duoi); for (int i = 0; i < 2; i++) c.vat(Material.WITHER_SKELETON_SKULL, duoi, 0x35E0C0);
                so[0] = c.vat.size(); for (int i = 0; i < TAY; i++) { tay.add(banTay(c, Material.SOUL_SOIL, tim, 0x35E0C0)); c.vat(Material.SOUL_SOIL, tim); }
                c.tieng(g, "block.end_portal.spawn", 2.5, 0.5); c.tieng(g, "entity.ghast.scream", 2, 0.5); c.tieng(ch, "entity.warden.emerge", 3, 0.6);
            }
            double troi = em(c.doan(0, 34)) * (1 - em(c.doan(188, 205))), mo = em(c.doan(34, 60)) * (1 - vut(c.doan(170, DONG)));
            double rung = c.t < 34 ? Math.sin(c.t * 2.1) * 0.12 : c.t >= DONG && c.t < DONG + 6 ? Math.sin(c.t * 2.6) * 0.2 : 0; Location chan = cong(cong(ch, ph, rung), 0, -sau * (1 - troi), 0);
            dungCong(c, 0, chan, q, W, H, 1, mo);
            c.vat.get(SO_CONG).dat(diaPhuong(chan, q, 0, caoBien(W, H), T * 0.45 + 0.15), q, 15);
            for (int i = 0; i < 2; i++) c.vat.get(SO_CONG + 1 + i).dat(diaPhuong(chan, q, (i == 0 ? -1 : 1) * (W / 2 + T * 1.5), 3.6 + Math.sin(c.t * 0.1 + i * 3) * 0.3, T), q, 6.6);
            if (c.t < 34 && c.t % 3 == 0) { for (int i = -8; i <= 8; i++) bui(cong(ch, ph, i * 1.3), i % 2 == 0 ? 0x20A090 : 0x302838, 3.6f, 2, 0.4, 0.5, 1.2); if (c.t % 9 == 0) { c.tieng(ch, "entity.generic.explode", 1.5, 0.5); pl.docQuyen.daBat(p, ch, 8, 10); } }
            if (c.t == 34) c.tieng(ch, "block.iron_door.open", 3, 0.5);
            if (mo > 0.05) {
                if (c.t % 2 == 0) for (int i = 0; i < 36; i++) { double k = i / 36.0, a = k * 14 + c.t * 0.22, r = k * 6.6 * mo; mau(cong(cong(cong(tim, ph, Math.cos(a) * r), 0, Math.sin(a) * r * 1.35, 0), nguoc, 1.2), i % 3 == 0 ? 0xB0FFF0 : 0x20A090, 3.4f); }
                for (int i = 0; i < 14; i++) { double k = (c.t * 0.04 + i / 14.0) % 1; mau(noi(tron(g, 19, i * PI2 / 14 + c.t * 0.02, 0.8), tim, k * k), 0x70E0D0, 2.8f); }
                if (c.t % 10 == 0) songLon(g, 19 - c.t % 40 * 0.35, 0x35E0C0, 2.4f);
            }
            for (int i = 0; i < TAY; i++) {
                double vuon = Math.max(0, Math.sin((c.t - 60) * 0.075 + i * 1.7)) * mo; boolean an = vuon < 0.08; List<Phan> b = tay.get(i);
                Location goc = cong(cong(tim, ph, (i - 2) * 2.7), 0, (i % 2) * 4 - 2, 0), l = cong(cong(goc, nguoc, vuon * 12), 0, -vuon * (3 + i % 2 * 4), 0);
                ghep(b, l, new Quaternionf(q).rotateX(0.45f), an ? 0 : 3.2); khuc(c.vat.get(so[0] + i * (b.size() + 1) + b.size()), goc, l, an ? 0 : 1.7);
            }
            if (c.t >= 58 && c.t < 170 && c.t % 4 == 0) for (LivingEntity e : pl.thiTrien.quanh(p, g, 20, null)) keo(e, ch, 0.55);
            if (c.t >= 60 && c.t <= 165 && c.t % 15 == 0) { c.trung(g, 18, luc * 0.17, false, e -> { hieu(e, PotionEffectType.SLOW, 25, 1); hieu(e, PotionEffectType.WITHER, 40, 1); HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "SOUL", 5, 0.3, 0.4, 0.3, 0.05); }); c.tieng(ch, "entity.vex.charge", 2.5, 0.5); c.tieng(ch, "entity.warden.heartbeat", 3, 0.6); }
            if (c.t == DONG) {
                c.trung(g, 18, luc * 0.4, false, null); c.tieng(ch, "block.iron_door.close", 4, 0.5); c.tieng(ch, "entity.generic.explode", 4, 0.5); c.tieng(ch, "block.anvil.land", 3, 0.5);
                HieuUng.hat(cong(tim, nguoc, 3), "EXPLOSION_HUGE", 6, 5, 3, 5, 0); pl.docQuyen.daBat(p, ch, 10, 24);
            }
            if (c.t >= DONG && c.t < DONG + 16) { double k = ham(c.doan(DONG, DONG + 16)) * 20; songLon(ch, k, 0x35E0C0, 3.6f); songLon(ch, k * 0.7, 0x8040C0, 3f); }
        });
    }

    // ==================== CỬU THIÊN LÔI ĐIỂN ====================
    private void chuongTam(Player p, double luc) {
        Location m = dau(p); Location dich = ngam(p, 24); Set<UUID> qua = new HashSet<>(); Location[] tu = {null}; List<Location> diem = new ArrayList<>();
        pt.dien(p, KyNang.LO_CHUONG_TAM, 30, c -> {
            Location tay = cong(cong(dau(p), dau(p).getDirection(), 0.9), 0, -0.4, 0); if (c.t == 0) { c.chu("雷", 0xE0C0FF, tay); c.chu("雷", 0xE0C0FF, tay); c.tieng(m, "item.trident.thunder", 0.7, 1.7); }
            double s = 3.6 * ham(c.doan(0, 5)) * (1 - c.doan(20, 28)); Vector h = dau(p).getDirection(); c.vat.get(0).dat(cong(tay, h, 0.4), nhin(h), s); c.vat.get(1).dat(cong(tay, h, 0.4), nhin(h.clone().multiply(-1)), s); if (c.t % 2 == 0 && c.t < 20) anDung(cong(tay, h, 0.4), h, 0.8, c.t * 0.3, 0xB070FF);
            if (c.t >= 4 && c.t <= 16 && c.t % 2 == 0) {
                Location goc = tu[0] == null ? dich : tu[0]; List<LivingEntity> ds = pl.thiTrien.quanh(p, goc, tu[0] == null ? 4 : 8, e -> !qua.contains(e.getUniqueId()));
                if (!ds.isEmpty() && qua.size() < 6) { LivingEntity e = ds.get(0); qua.add(e.getUniqueId()); Location d = cong(e.getLocation(), 0, 1, 0); set(tu[0] == null ? tay : tu[0], d, 0xC090FF, 0.5, 1); c.danh(e, luc * Math.pow(0.88, qua.size() - 1)); bui(d, 0xE0C0FF, 1.8f, 10, 0.4, 0.5, 0.4); c.tieng(d, "entity.lightning_bolt.impact", 0.7, 1.5); diem.add(d); tu[0] = d; }
                else if (qua.isEmpty() && c.t == 4) { set(tay, dich, 0xC090FF, 0.6, 1); diem.add(dich); bui(dich, 0xE0C0FF, 1.6f, 14, 0.4, 0.4, 0.4); }
            }
            if (c.t % 3 == 1) for (int i = 0; i < diem.size(); i++) set(i == 0 ? tay : diem.get(i - 1), diem.get(i), 0x9060FF, 0.4, 0);
        });
    }

    private void loiLong(Player p, double luc) {
        Location m = dau(p); Vector h = m.getDirection().normalize(), ph = phai(h); RayTraceResult rr = p.getWorld().rayTraceBlocks(m, h, CanBang.tamPhep(pl, p), FluidCollisionMode.NEVER, true); double xa = rr == null ? CanBang.tamPhep(pl, p) : Math.max(4, rr.getHitPosition().distance(m.toVector())); PhapTuong.Rong[] r = new PhapTuong.Rong[1];
        DoubleFunction<Location> f = s -> { double k = Math.min(1, s / 6); double vuot = Math.max(0, s - xa); return cong(cong(m, h, Math.min(s, xa) + vuot * 0.15), ph, Math.sin(s * 0.42) * 1.5 * k).add(0, Math.cos(s * 0.42) * 0.9 * k + 0.2 + vuot * 0.95, 0); }; double tocDo = Math.max(1.05, xa / 42); int cham = (int) (xa / tocDo);
        pt.dien(p, KyNang.LO_LOI_LONG, cham + 34, c -> {
            if (c.t == 0) { r[0] = pt.new Rong(c, Material.LAPIS_BLOCK, Material.AMETHYST_BLOCK, Material.SEA_LANTERN, m, 15, 1.2, 0xB070FF); c.tieng(m, "entity.ender_dragon.growl", 1.2, 1.4); c.tieng(m, "item.trident.thunder", 1, 1.3); }
            double s = Math.min(xa, c.t * tocDo); if (c.t < 10) anDung(cong(m, h, 1.6), h, 0.6 + c.t * 0.14, c.t * 0.25, 0xB070FF);
            if (c.t <= cham) { r[0].bo(f, c.t * tocDo, 0x9060FF); Location l = f.apply(s); c.trung(l, 2.9, luc * 0.6, true, e -> set(l, cong(e.getLocation(), 0, 1, 0), 0xE0C0FF, 0.4, 0)); if (c.t % 3 == 0) { Location a = f.apply(Math.max(0, s - rd(0, 10))); set(a, cong(a, rd(-3, 3), rd(-2.5, 2), rd(-3, 3)), 0xC090FF, 0.4, 0); } }
            else { int t = c.t - cham; if (t < 26) r[0].bo(f, c.t * tocDo, 0x9060FF); else for (Vat v : c.vat) v.an(m); Location l = f.apply(xa); if (t == 1) { c.trung(l, 5.5, luc * 0.6, false, null); for (int i = 0; i < 6; i++) set(l, cong(l, rd(-5, 5), rd(0, 4), rd(-5, 5)), 0xE0C0FF, 0.6, 1); HieuUng.hat(l, "EXPLOSION_LARGE", 4, 1, 1, 1, 0); HieuUng.hat(l, "FLASH", 1, 0, 0, 0, 0); c.tieng(l, "entity.lightning_bolt.impact", 1.6, 0.8); c.tieng(l, "entity.generic.explode", 1.2, 1); } if (t < 9) cau(l, t * 0.7, 0xB070FF, 2f, 34, t); }
        });
    }

    private void loiTri(Player p, double luc) {
        Location g = san(ngam(p, 26)); double R = 8, VR = 8;
        pl.sieuPham.mo(p, SieuPham.Kieu.LOI_TRI, g, pl.sieuPham.u(p), 18, luc, 130, 20, 44, 68);
        pt.dien(p, KyNang.LO_LOI_TRI, 104, c -> {
            if (c.t == 0) { for (int i = 0; i < 20; i++) c.vat(i % 3 == 0 ? Material.GRAY_WOOL : Material.BLACK_WOOL, g); c.chu("雷池", 0xC090FF, g); c.tieng(g, "entity.lightning_bolt.thunder", 1.5, 0.7); }
            double hien = ham(c.doan(0, 18)), tan = 1 - em(c.doan(90, 104)); Location may = cong(g, 0, 11.5, 0);
            for (int i = 0; i < 20; i++) { double a = c.t * 0.02 + i * 2.4, rr = Math.sqrt((i + 0.5) / 20) * 14.0; c.vat.get(i).dat(tron(may, rr * hien, a, Math.sin(i * 1.7) * 0.8), quayY(i + c.t * 0.01), (3.4 + i % 3) * hien * tan, 1.1 * hien * tan, (2.8 + i % 4 * 0.6) * hien * tan); }
            c.vat.get(20).dat(g, ngua(c.t * 0.015), 34 * hien * tan);
            if (c.t % 6 == 0) { tranDo(g, VR * hien * tan, 9, -c.t * 0.03, 0xB070FF, 0x6080FF); for (int i = 0; i < 14; i++) mau(tron(g, rd(0, VR), rd(0, PI2), rd(0, 0.5)), 0x90A0FF, 1.6f); HieuUng.hat(cong(g, 0, 0.4, 0), "ELECTRIC_SPARK", 10, VR * 0.6, 0.2, VR * 0.6, 0.1); Location x = tron(may, rd(0, 10), rd(0, PI2), 0); set(x, cong(x, rd(-3, 3), rd(-2, 0.5), rd(-3, 3)), 0xD0C0FF, 0.4, 0); }
            for (int i = 0; i < 9; i++) if (c.t == 20 + i * 6 || c.t == 21 + i * 6) {
                double rr = i == 8 ? 0 : i < 5 ? 10.0 : 5.0, a = i * PI2 * 0.4; Location d = tron(g, rr, a, 0); set(tron(may, rr * 0.6, a, 0), d, i == 8 ? 0xFFFFFF : 0xC090FF, 0.9, 1);
                if (c.t % 2 == 0) { boolean cuoi = i == 8; c.trung(cuoi ? g : d, cuoi ? R : 18, luc * (cuoi ? 0.7 : 0.3), false, null); c.w.strikeLightningEffect(d); HieuUng.hat(d, "FLASH", 1, 0, 0, 0, 0); if (cuoi) HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", 1, 0, 0, 0, 0); }
            }
            if (c.t >= 24 && c.t < 88 && c.t % 16 == 0) c.trung(g, R, luc * 0.06, false, e -> hieu(e, PotionEffectType.SLOW, 25, 1)); if (c.t >= 68 && c.t < 80) song(g, (c.t - 68) * 0.95, 0xE0C0FF, 2.4f);
        });
    }

    private void thanLoi(Player p, double luc) {
        Location g = san(ngam(p, 32)); Vector nh = phang(dau(p).toVector().subtract(g.toVector()));
        pl.sieuPham.mo(p, SieuPham.Kieu.THAN_LOI, g, pl.sieuPham.u(p), 7.5, luc, 120, 48);
        pt.dien(p, KyNang.LO_THAN_LOI, 116, c -> {
            Location mat = cong(g, 0, 14.5, 0);
            if (c.t == 0) { for (int i = 0; i < 24; i++) c.vat(i % 4 == 0 ? Material.PURPLE_CONCRETE : Material.BLACK_WOOL, g, i % 8 == 0 ? 0x9040FF : -1); c.vat(Material.WHITE_CONCRETE, g, 0xE0C0FF); c.vat(Material.AMETHYST_BLOCK, g, 0xB040FF); c.vat(Material.BLACK_CONCRETE, g); c.vat(Material.SEA_LANTERN, g, 0xFFFFFF); c.vat(Material.PURPLE_STAINED_GLASS, g, 0xB040FF); c.vat(Material.MAGENTA_STAINED_GLASS, g); c.chu("紫霄", 0xD090FF, g); c.tieng(g, "entity.wither.spawn", 0.8, 0.5); c.tieng(g, "entity.lightning_bolt.thunder", 1.6, 0.5); }
            double hien = ham(c.doan(0, 24)), mo = em(c.doan(22, 34)) * (1 - em(c.doan(84, 94))), tan = 1 - em(c.doan(98, 114));
            for (int i = 0; i < 24; i++) { double a = c.t * 0.03 + i * PI2 / 12, rr = i < 12 ? 9 : 6.2; c.vat.get(i).dat(tron(mat, rr * (2 - hien), a, i < 12 ? 0.6 : 0), quayY(-a), 2.2 * hien * tan, 1.2 * hien * tan, 4.6 * hien * tan); }
            // thiên nhãn nhìn thẳng xuống mặt đất
            c.vat.get(24).dat(mat, new Quaternionf(), 7.5 * hien * tan, 0.5, 4.4 * mo * tan); c.vat.get(25).dat(cong(mat, 0, -0.3, 0), quayY(c.t * 0.05), 3.0 * mo * tan, 0.4, 3.0 * mo * tan); c.vat.get(26).dat(cong(mat, 0, -0.55, 0), new Quaternionf(), 0.8 * mo * tan, 0.35, 2.2 * mo * tan);
            double no = c.doan(48, 52), tat = 1 - em(c.doan(72, 84)), day = no * tat * (1 + Math.sin(c.t * 1.3) * 0.12); Location gi = cong(g, 0, 7.05, 0); c.vat.get(27).dat(gi, quayY(c.t * 0.2), 1.4 * day, day > 0 ? 14.1 : 0, 1.4 * day); c.vat.get(28).dat(gi, quayY(-c.t * 0.13), 3.0 * day, day > 0 ? 14.1 : 0, 3.0 * day); c.vat.get(29).dat(gi, quayY(c.t * 0.09), 4.4 * day, day > 0 ? 14.1 : 0, 4.4 * day);
            c.vat.get(30).dat(cong(cong(g, nh, 5), 0, 18.5, 0), nhin(nh), 16 * hien * tan);
            if (c.t < 48 && c.t % 6 == 0) { tranDo(g, 12 * hien, 7, -c.t * 0.05, 0xB040FF, 0xE0C0FF); if (c.t > 30) set(mat, tron(g, rd(0, 7), rd(0, PI2), rd(3, 9)), 0xC090FF, 0.8, 0); }
            if (c.t == 48) { c.trung(g, 7.5, luc * 0.7, false, null); c.w.strikeLightningEffect(g); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", 2, 1, 0.5, 1, 0); HieuUng.hat(cong(g, 0, 2, 0), "FLASH", 3, 1, 1, 1, 0); c.tieng(g, "entity.generic.explode", 2, 0.5); c.tieng(g, "item.trident.thunder", 2, 0.6); }
            if (c.t > 48 && c.t < 76) { if (c.t % 9 == 0) c.trung(g, 6, luc * 0.2, false, null); if (c.t % 2 == 0) for (int i = 0; i < 2; i++) set(cong(g, 0, rd(0.5, 8), 0), tron(g, rd(4, 12), rd(0, PI2), 0), 0xD090FF, 0.6, 0); song(g, (c.t - 48) % 12 * 0.8, 0xB040FF, 2.2f); }
        });
    }
}
