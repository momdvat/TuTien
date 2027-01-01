package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;
import static vn.devducthangtech.tutien.PhapThuat.*;

/**
 * Sáu bộ công pháp độc quyền (v1.18.0) cùng luật đối kháng đi kèm: tụ thế có thể bị phá, cưỡng ép vượt cấp bị phản phệ,
 * áp chế cảnh giới. Cùng một chiêu nhưng Luyện Khí chỉ ra được bản tàn khuyết, từ Trúc Cơ mới là bản hoàn chỉnh.
 */
final class DocQuyen implements Listener {
    /** Uy lực và % linh lực theo cảnh giới (Luyện Khí / Trúc Cơ); tuThe = số nhịp đầu có thể bị địch đánh ngắt. */
    record So(double stLk, double stTc, double llLk, double llTc, int tuThe, boolean dai) {}
    private static final Map<KyNang, So> SO = new EnumMap<>(KyNang.class);
    static {
        SO.put(KyNang.TI_TINH_VAN,    new So(16, 24, 13,  5,  10, false));
        SO.put(KyNang.TI_CHU_THIEN,   new So(30, 48, 42, 22,  20, true));
        SO.put(KyNang.CD_DOAN_THUY,   new So(20, 28, 12, 5.5,  4, false));
        SO.put(KyNang.CD_DOAN_THIEN,  new So(42, 62, 44, 24,  36, true));
        SO.put(KyNang.LH_TRAN_AP,     new So(17, 26, 15,  6,   8, false));
        SO.put(KyNang.LH_LUC_DAO,     new So(26, 56, 48, 28,  14, true));
        SO.put(KyNang.PH_PHUONG_DUC,  new So(28, 46, 38, 20,  16, true));
        SO.put(KyNang.CL_CUU_KIEP,    new So(32, 54, 40, 23,  12, true));
        SO.put(KyNang.TH_TAO_HOA_LO,  new So(30, 48, 42, 24,  18, true));
        SO.put(KyNang.PK_QUAN_CONG,   new So(24.5, 35, 28, 14,  8, false));
        SO.put(KyNang.PK_PHAN_THAN,   new So(7, 7, 36, 20,  0, false));
        SO.put(KyNang.PK_TRUNG_THUONG,new So(22.4, 33.6, 22, 11,  0, false));
        SO.put(KyNang.PK_TRUNG_VUONG, new So(45.5, 80.5, 45, 28,  25, true));
    }
    static boolean co(KyNang k) { return SO.containsKey(k); }
    static boolean dai(KyNang k) { So s = SO.get(k); return s != null && s.dai; }
    private static double so(ConfigurationSection cf, KyNang k, String muc, double md) { return Math.max(0, cf.getDouble("chieu-doc-quyen." + k.name() + "." + muc, md)); }
    /** Từ Kim Đan trở lên dùng bản Trúc Cơ, mỗi đại cảnh giới thêm 10% uy lực. */
    static double uyLuc(KyNang k, int cg, ConfigurationSection cf) {
        So s = SO.get(k);
        return cg <= 1 ? so(cf, k, "st-luyen-khi", s.stLk) : so(cf, k, "st-truc-co", s.stTc) * (1 + 0.1 * (cg - 2));
    }
    static double phanTramLl(KyNang k, int cg, ConfigurationSection cf) {
        So s = SO.get(k);
        return Math.min(100, cg <= 1 ? so(cf, k, "ll-luyen-khi", s.llLk) : so(cf, k, "ll-truc-co", s.llTc) * Luat.nhanMana(cg - 2)); // mốc chuẩn là Trúc Cơ
    }

    private static final double PI2 = Math.PI * 2;
    private final TuTienPlugin pl;
    private final PhapTuong pt;

    DocQuyen(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; }

    // ==================== trạng thái chiến đấu ====================
    /** Các mốc thời gian (ms) của hiệu ứng đang dính. Chỉ sống trong phiên. */
    private static final class TrangThai { long phanPhe, khoaHoi, tinhAp, doanMach, phuongViem, moiMet, batTu, khoaBay, tinhHuyDen, lanTinhHuy, truyHonDen; int tinhHuy; UUID truyHon; }
    private record Tu(PhapTuong.Canh canh, int den, double[] ll) {}
    private final Map<UUID, TrangThai> tt = new HashMap<>();
    private final Map<UUID, Tu> dangTu = new HashMap<>();
    private final Set<UUID> tha = new HashSet<>();
    private double xuyen;

    private TrangThai t(UUID id) { return tt.computeIfAbsent(id, x -> new TrangThai()); }
    private static long den(int tick) { return System.currentTimeMillis() + tick * 50L; }
    private boolean con(UUID id, java.util.function.ToLongFunction<TrangThai> f) { TrangThai x = tt.get(id); return x != null && f.applyAsLong(x) > System.currentTimeMillis(); }
    boolean batTu(UUID id) { return con(id, x -> x.batTu); }
    void batTuTam(Player p, int tick) { t(p.getUniqueId()).batTu = den(tick); }
    void khoaHoiTam(Player p, int tick) { TrangThai x = t(p.getUniqueId()); x.khoaHoi = Math.max(x.khoaHoi, den(tick)); }
    void moiMetTam(Player p, int tick) { TrangThai x = t(p.getUniqueId()); x.moiMet = Math.max(x.moiMet, den(tick)); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_DIGGING, tick, 1, false, true, true)); }
    boolean khoaBay(UUID id) { return con(id, x -> x.khoaBay); }

    void xoa(UUID id) { dangTu.remove(id); tha.remove(id); TrangThai x = tt.get(id); if (x != null) { x.tinhHuy = 0; x.batTu = 0; x.khoaBay = 0; x.truyHon = null; } }

    /** Phản phệ sau khi cưỡng ép vận dụng thần thông vượt cảnh giới. */
    void phanPhe(Player p, int giay) {
        TrangThai x = t(p.getUniqueId());
        x.phanPhe = Math.max(x.phanPhe, den(giay * 20)); x.khoaHoi = Math.max(x.khoaHoi, den(80));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, giay * 20, 1, false, true, true));
        p.getWorld().playSound(p.getLocation(), "entity.player.breath", 1f, 0.6f);
        HieuUng.hat(cong(p.getLocation(), 0, 1.2, 0), "DAMAGE_INDICATOR", 10, 0.3, 0.3, 0.3, 0.05);
        T.gui(p, "&4✦ PHẢN PHỆ! &7Kinh mạch chấn thương &f" + giay + "s&7: chậm, giảm phòng ngự, linh lực không tự hồi trong 4s.");
    }
    /** Hệ số hồi linh lực tự nhiên. */
    double heSoHoi(Player p, NguoiChoi n) {
        UUID id = p.getUniqueId();
        if (con(id, x -> x.khoaHoi)) return 0;
        return pl.vanHonPhien.heSoHoi(p) * (con(id, x -> x.tinhAp) ? 0.8 : 1) * (BoCongPhap.TINH.co(n) && gapSao(p) ? 1.25 : 1);
    }
    double phongNgu(Player p, double pn) { return pn * (1 - xuyen) * (con(p.getUniqueId(), x -> x.phuongViem) ? 0.85 : 1); }
    double nhanSatThuongNhan(Player p) { return con(p.getUniqueId(), x -> x.phanPhe) ? 1.2 : 1; }
    static boolean gapSao(Player p) {
        World w = p.getWorld();
        return p.getLocation().getY() >= 120 || w.getEnvironment() == World.Environment.NORMAL && w.getTime() >= 13000 && w.getTime() < 23000;
    }
    /** Hệ số uy lực theo tâm pháp và trạng thái của người ra chiêu. */
    double heSoChieu(Player p, NguoiChoi n, KyNang k) {
        double x = con(p.getUniqueId(), s -> s.moiMet) ? 0.85 : 1;
        if (k.bo == BoCongPhap.TINH && gapSao(p)) x *= 1.2;
        if (k.bo == BoCongPhap.CUUDAO) x *= 1 + Math.min(0.35, 0.5 * Math.max(0, 1 - p.getHealth() / Math.max(1, pl.mauToiDa(p))));
        return x;
    }
    int chenh(Player a, LivingEntity b) {
        if (!(b instanceof Player q)) return 0;
        NguoiChoi x = pl.kho.lay(a.getUniqueId()), y = pl.kho.lay(q.getUniqueId());
        return x == null || y == null ? 0 : UyAp.canhGioiThuc(x) - UyAp.canhGioiThuc(y);
    }
    /** Áp chế cảnh giới lên sát thương của chiêu công pháp. */
    double apChe(Player p, LivingEntity e) { return e instanceof Player q ? Luat.heSoChenhLechCanhGioi(pl.kho.lay(p.getUniqueId()), pl.kho.lay(q.getUniqueId())) : 1; }
    int khongChe(Player p, LivingEntity e, int tick) { int c = chenh(p, e); return (int) Math.max(1, tick * (c > 0 ? 1.3 : c < 0 ? 0.65 : 1)); }

    /** Chiêu trúng địch: tích Tinh Huy cho người tu Tinh Hà. */
    void trungChieu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || !BoCongPhap.TINH.co(n)) return;
        TrangThai x = t(p.getUniqueId()); long gio = System.currentTimeMillis();
        if (gio - x.lanTinhHuy < 400) return;
        if (gio > x.tinhHuyDen) x.tinhHuy = 0;
        x.lanTinhHuy = gio; x.tinhHuyDen = gio + 20_000; x.tinhHuy = Math.min(5, x.tinhHuy + 1);
    }
    void truyHon(Player p, LivingEntity e) { TrangThai x = t(p.getUniqueId()); x.truyHon = e.getUniqueId(); x.truyHonDen = den(600); }
    private double tam(Player p, double xa) { return con(p.getUniqueId(), x -> x.truyHonDen) ? xa * 1.2 : xa; }

    void giay() {
        long gio = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            TrangThai x = tt.get(p.getUniqueId()); if (x == null) continue;
            if (x.phanPhe > gio) HieuUng.hat(cong(p.getLocation(), 0, 1.2, 0), "DAMAGE_INDICATOR", 3, 0.3, 0.3, 0.3, 0.02);
            if (x.truyHon != null) {
                Entity e = Bukkit.getEntity(x.truyHon);
                if (x.truyHonDen <= gio || e == null || !e.isValid()) { x.truyHon = null; x.truyHonDen = 0; continue; }
                if (e.getWorld() != p.getWorld()) { pl.thanhNho(p, "&c◎ Truy Hồn: &7ấn ký đã sang giới khác"); continue; }
                Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector());
                double lech = Math.toDegrees(Math.atan2(-v.getX(), v.getZ())) - p.getLocation().getYaw();
                String[] mui = {"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"};
                pl.thanhNho(p, "&c◎ Truy Hồn: &f" + e.getName() + " &e" + mui[(int) Math.floorMod(Math.round(lech / 45), 8L)] + " &7" + Math.round(v.length()) + " ô &8(" + (x.truyHonDen - gio) / 1000 + "s)");
                mau(cong(e.getLocation(), 0, e.getHeight() + 0.6, 0), 0xFF4040, 1.8f);
            }
        }
        // Trạng thái của quái và người đã thoát: hết hiệu lực thì bỏ
        tt.entrySet().removeIf(en -> { TrangThai x = en.getValue(); return Bukkit.getPlayer(en.getKey()) == null && Math.max(Math.max(x.phanPhe, x.khoaHoi), Math.max(x.doanMach, Math.max(x.phuongViem, x.tinhAp))) < gio; });
        dangTu.values().removeIf(d -> d.canh.t > d.den || !pt.con(d.canh));
    }

    // ==================== phá chiêu ====================
    private void ghiTu(Player p, KyNang k, PhapTuong.Canh c) { dangTu.put(p.getUniqueId(), new Tu(c, SO.get(k).tuThe, new double[1])); }
    void ghiLinhLuc(Player p, double ll) { Tu d = dangTu.get(p.getUniqueId()); if (d != null && d.ll[0] == 0) d.ll[0] = ll; }
    /** Đang tụ thế mà trúng khống chế hoặc đòn nặng: chiêu tan, mất nửa linh lực đã dồn. */
    boolean phaChieu(Player p) {
        pl.donQuang.ngat(p);
        Tu d = dangTu.remove(p.getUniqueId());
        if (d == null || d.canh.t > d.den || !pt.con(d.canh)) return false;
        d.canh.ket(); tha.remove(p.getUniqueId());
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n != null) n.linhLuc = Math.min(pl.luat.chiSoTong(p, n).linhLuc(), n.linhLuc + d.ll[0] * 0.5);
        p.getWorld().playSound(p.getLocation(), "block.glass.break", 1.4f, 0.6f);
        HieuUng.hat(cong(p.getLocation(), 0, 1.2, 0), "CRIT", 30, 0.5, 0.6, 0.5, 0.3);
        T.gui(p, "&c✖ Thế chưa thành đã bị phá! &7Mất một nửa linh lực đã dồn.");
        return true;
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void donNang(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && dangTu.containsKey(p.getUniqueId()) && e.getFinalDamage() > pl.mauToiDa(p) * 0.25) phaChieu(p);
    }
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true) public void khongNhanDon(EntityDamageEvent e) {
        String c = e.getCause().name();
        if (e.getEntity() instanceof Player p && batTu(p.getUniqueId()) && !c.equals("VOID") && !c.equals("KILL") && !c.equals("SUICIDE")) e.setCancelled(true);
    }
    /** Đoạn Mạch: máu không tự hồi. */
    @EventHandler(ignoreCancelled = true) public void camHoiMau(EntityRegainHealthEvent e) { if (con(e.getEntity().getUniqueId(), x -> x.doanMach)) e.setCancelled(true); }

    /** Lần bấm thứ hai của chiêu đang tụ đao hoặc đang nở sen: xuất chiêu ngay, không tính linh lực. */
    boolean bamLai(Player p, KyNang k) {
        if (k == KyNang.PK_PHAN_THAN) return pl.pheKimTrung.tuBao(p);
        if (k != KyNang.CD_DOAN_THIEN && k != KyNang.CL_CUU_KIEP || !pt.dangDien(p, k)) return false;
        tha.add(p.getUniqueId());
        return true;
    }

    // ==================== tiện ích ====================
    private static void hieu(LivingEntity e, PotionEffectType l, int tick, int cap) { e.addPotionEffect(new PotionEffect(l, tick, cap, false, true, false)); }
    private void hoi(Player p, double x) { if (!p.isDead() && x > 0 && !con(p.getUniqueId(), s -> s.doanMach)) p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + x)); }
    private void hoiLl(Player p, double x) { NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n != null && x > 0) n.linhLuc = Math.min(pl.luat.chiSoTong(p, n).linhLuc(), n.linhLuc + x); }
    private double rutLl(LivingEntity e, double tiLe) {
        NguoiChoi n = e instanceof Player q ? pl.kho.lay(q.getUniqueId()) : null; if (n == null) return 0;
        double x = n.linhLuc * tiLe; n.linhLuc -= x; return x;
    }
    LivingEntity dich(Player p, double xa) {
        Location m = p.getEyeLocation(); double dai = Math.max(xa, CanBang.tamPhep(pl, p));
        RayTraceResult r = p.getWorld().rayTrace(m, m.getDirection(), dai, FluidCollisionMode.NEVER, true, CanBang.beRong(1.0, dai), e -> pl.thiTrien.trung(p, e));
        return r != null && r.getHitEntity() instanceof LivingEntity e ? e : null;
    }
    private void danhXuyen(PhapTuong.Canh c, LivingEntity e, double luc, double tiLe) { xuyen = tiLe; try { c.danh(e, luc); } finally { xuyen = 0; } }
    private static void no(PhapTuong.Canh c, Location l, double to, float cao) {
        HieuUng.hat(cong(l, 0, 1, 0), "FLASH", 1, 0, 0, 0, 0); HieuUng.hat(cong(l, 0, 1, 0), "EXPLOSION_LARGE", 4, to * 0.3, 0.4, to * 0.3, 0);
        c.tieng(l, "entity.lightning_bolt.thunder", 1.2, cao); c.tieng(l, "entity.generic.explode", 1.4, cao);
    }
    /** Khựng đòn: quái đứng sững vài nhịp rồi mới bị hất. */
    private void khung(LivingEntity e, Vector hat) {
        if (e instanceof Player) return;
        e.setVelocity(new Vector());
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (e.isValid()) e.setVelocity(hat); }, 4L);
    }
    private static Vector ra(LivingEntity e, Location tam, double ngang, double len) {
        Vector v = e.getLocation().toVector().subtract(tam.toVector()).setY(0);
        return (v.lengthSquared() < 0.01 ? new Vector() : v.normalize().multiply(ngang)).setY(len);
    }
    /** Mảnh đất đá bật lên theo hình parabol. Lấy đúng khối dưới chân, không phá khối thật. */
    void daBat(Player p, Location tam, double r, int n) {
        List<double[]> m = new ArrayList<>();
        pt.dien(p, null, 16, c -> {
            if (c.t == 0) for (int i = 0; i < n; i++) {
                double a = i * PI2 / n + rd(-0.2, 0.2), k = Math.min(r, 36) * rd(0.7, 1.1); Location l = tron(tam, k, a, 1.5);
                if (!l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) continue;
                l = san(l); Material v = cong(l, 0, -0.5, 0).getBlock().getType();
                c.vat(v.isSolid() && v.isItem() ? v : Material.STONE, l); m.add(new double[]{l.getX(), l.getY(), l.getZ(), a, rd(0.35, 0.8), rd(1.2, 2.6)});
            }
            double k = c.t / 15.0;
            for (int i = 0; i < m.size(); i++) { double[] d = m.get(i); c.vat.get(i).dat(new Location(c.w, d[0] + Math.cos(d[3]) * k * 1.6, d[1] + 4 * d[5] * k * (1 - k), d[2] + Math.sin(d[3]) * k * 1.6), new Quaternionf().rotateXYZ(c.t * 0.3f, (float) d[3], c.t * 0.2f), d[4] * (1 - vut(k))); }
        });
    }
    /** Khóa nhảy bằng thuộc tính tạm; bản cũ không có thuộc tính này thì dựa vào làm chậm. */
    void khoaNhay(LivingEntity e, int tick) {
        Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("jump_strength")); if (a == null) a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.jump_strength"));
        AttributeInstance i = a == null ? null : e.getAttribute(a); if (i == null) return;
        AttributeModifier m = new AttributeModifier(UUID.randomUUID(), "tutien_khoa_nhay", -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        try { i.addTransientModifier(m); } catch (IllegalArgumentException | LinkageError x) { return; }
        Bukkit.getScheduler().runTaskLater(pl, () -> i.removeModifier(m), tick);
    }

    // ==================== vào chiêu ====================
    boolean thiTrien(Player p, KyNang k, double luc, int cap, NguoiChoi n) {
        if (dai(k) && pt.dangDaiChieu(p)) { pl.thanhNho(p, "&7Đại chiêu trước còn chưa thu thế."); return false; }
        boolean tc = n.canhGioi >= 2;
        PhapTuong.Canh c = switch (k) {
            case TI_TINH_VAN -> tinhVan(p, luc, tc);
            case TI_CHU_THIEN -> chuThien(p, luc, tc);
            case CD_DOAN_THUY -> doanThuy(p, luc, tc);
            case CD_DOAN_THIEN -> doanThien(p, luc, tc);
            case LH_TRAN_AP -> tranAp(p, luc, tc);
            case LH_LUC_DAO -> lucDao(p, luc, tc);
            case PH_PHUONG_DUC -> phuongDuc(p, luc, tc);
            case CL_CUU_KIEP -> cuuKiep(p, luc, tc);
            case TH_TAO_HOA_LO -> taoHoaLo(p, luc, tc);
            case PK_QUAN_CONG -> pl.pheKimTrung.quanCong(p, luc, n.canhGioi);
            case PK_PHAN_THAN -> pl.pheKimTrung.phanThan(p, luc, n.canhGioi);
            case PK_TRUNG_THUONG -> pl.pheKimTrung.trungThuong(p, luc, n.canhGioi);
            case PK_TRUNG_VUONG -> pl.pheKimTrung.trungVuong(p, luc, n.canhGioi);
            default -> null;
        };
        if (c == null) return false;
        tha.remove(p.getUniqueId());
        ghiTu(p, k, c);
        return true;
    }

    // ==================== TINH HÀ NGHỊCH CHUYỂN ====================
    private PhapTuong.Canh tinhVan(Player p, double luc, boolean tc) {
        double xa = tam(p, 32); LivingEntity muc = dich(p, xa); Location[] dich = {muc != null ? muc.getLocation() : san(pl.phapThuat.ngam(p, xa))};
        TrangThai x = t(p.getUniqueId()); boolean huy = x.tinhHuy >= 3 && x.tinhHuyDen > System.currentTimeMillis();
        if (huy) x.tinhHuy -= 3;
        Location goc = cong(dich[0], rd(-9, 9), 24, rd(-9, 9));
        return pt.dien(p, KyNang.TI_TINH_VAN, 46, c -> {
            if (c.t == 0) { c.vat(Material.SEA_LANTERN, goc, 0xA0D0FF); c.vat(Material.AMETHYST_BLOCK, goc, 0x7FB8FF); c.vat(Material.AMETHYST_BLOCK, goc, 0x7FB8FF); c.chu("星", 0xD0E8FF, goc); c.tieng(p.getLocation(), "block.amethyst_block.chime", 1.2, 0.6); }
            if (muc != null && muc.isValid() && muc.getWorld() == c.w && c.t < 18) dich[0] = muc.getLocation();
            Location d = cong(dich[0], 0, 0.8, 0);
            if (c.t < 10) { Location tay = cong(cong(p.getEyeLocation(), p.getEyeLocation().getDirection(), 0.8), 0, 0.3, 0); mau(tay, 0xE0F0FF, 1.6f); HieuUng.hat(tay, "END_ROD", 1, 0.02, 0.02, 0.02, 0); doanThang(noi(goc, d, Math.max(0, c.doan(3, 9) - 0.3)), noi(goc, d, c.doan(3, 9)), 0xBFDFFF, 0.9f, 0.6); }
            c.vat.get(3).dat(cong(goc, 0, 1.5, 0), up(c.t * 0.1), 9 * ham(c.doan(0, 8)) * (1 - c.doan(20, 28)));
            double roi = vut(c.doan(10, 18)); Location l = noi(goc, d, roi); double s = 1.7 * ham(c.doan(6, 11)) * (c.t < 18 ? 1 : 0);
            c.vat.get(0).dat(l, new Quaternionf().rotateXYZ(c.t * 0.7f, c.t * 0.9f, 0), s);
            if (c.t < 18) { c.vat.get(1).dat(l, new Quaternionf().rotateXYZ(c.t * 0.5f, 0.6f, c.t * 0.8f), s * 1.25, s * 0.5, s * 1.25); if (c.t > 10) for (int i = 0; i < 6; i++) bui(noi(l, goc, i * 0.05), i % 2 == 0 ? 0xE0F0FF : 0x5F9FFF, 1.8f, 2, 0.15, 0.15, 0.15); }
            if (c.t == 18) {
                double st = luc * (!tc && huy ? 1.5 : 1);
                for (LivingEntity e : pl.thiTrien.quanh(p, dich[0], 3.2, null)) { danhXuyen(c, e, st, tc ? 0.35 : 0.15); khung(e, ra(e, dich[0], 0.5, 0.35)); }
                HieuUng.hat(d, "FLASH", 1, 0, 0, 0, 0); HieuUng.hat(d, "END_ROD", 40, 0.4, 0.4, 0.4, 0.25); c.tieng(d, "block.amethyst_cluster.break", 1.6, 0.6); c.tieng(d, "entity.generic.explode", 0.9, 1.5);
            }
            if (c.t >= 18 && c.t < 28) song(dich[0], (c.t - 18) * 0.5, 0x9FCFFF, 1.6f);
            // Ba tầng Tinh Huy: tách hai mảnh đuổi địch gần nhất
            if (tc && huy && c.t >= 18 && c.t <= 32) {
                List<LivingEntity> gan = pl.thiTrien.quanh(p, dich[0], 14, null); double k = c.doan(18, 32);
                for (int i = 0; i < 2; i++) {
                    if (gan.isEmpty()) { c.vat.get(1 + i).an(d); continue; }
                    LivingEntity e = gan.get(Math.min(i, gan.size() - 1)); Location to = cong(e.getLocation(), 0, 1, 0), g = noi(d, to, k).add(0, Math.sin(k * Math.PI) * 5, 0);
                    c.vat.get(1 + i).dat(g, new Quaternionf().rotateXYZ(c.t * 0.8f, c.t * 0.6f, 0), c.t < 32 ? 0.6 : 0); mau(g, 0xD0E8FF, 1.8f);
                    if (c.t == 32) { danhXuyen(c, e, luc * 0.3, 0.35); HieuUng.hat(to, "END_ROD", 12, 0.2, 0.2, 0.2, 0.12); }
                }
            } else if (c.t >= 18) { c.vat.get(1).an(d); c.vat.get(2).an(d); }
        });
    }

    private PhapTuong.Canh chuThien(Player p, double luc, boolean tc) {
        Location g = san(pl.phapThuat.ngam(p, 26)); int N = tc ? 7 : 3; double R = tc ? 18 : 8, VR = tc ? 18 : 8, H = tc ? 13 : 8; double[] lech = {0, 0.12, -0.1, 0.08, -0.14, 0.1, -0.06};
        String[] ten = {"天樞", "天璇", "天璣", "天權", "玉衡", "開陽", "搖光"};
        pl.sieuPham.mo(p, SieuPham.Kieu.CHU_THIEN, g, tc ? 1 : 0, tc ? 9 : 5, luc, 150, 55);
        return pt.dien(p, KyNang.TI_CHU_THIEN, 128, c -> {
            if (c.t == 0) { for (int i = 0; i < N; i++) c.vat(Material.SEA_LANTERN, g, 0xBFE0FF); for (int i = 0; i < N; i++) c.vat(Material.LIGHT_BLUE_STAINED_GLASS, g); for (int i = 0; i < N; i++) c.vat(Material.WHITE_STAINED_GLASS, g, 0x9FD0FF); for (int i = 0; i < N; i++) c.chu(ten[i], 0xE0F0FF, g); c.vat(Material.SEA_LANTERN, g, 0xFFFFFF); c.vat(Material.LIGHT_BLUE_STAINED_GLASS, g, 0x80C0FF); c.chu(tc ? "周天星斗" : "三星殘陣", 0xCFE6FF, g); c.tieng(g, "block.beacon.activate", 2, 0.5); c.tieng(g, "block.amethyst_block.resonate", 2, 0.5); }
            double ha = ham(c.doan(0, 16)), thu = vut(c.doan(20, 46)), tan = 1 - c.doan(50, 54), a0 = c.t < 46 ? 0.02 * c.t + 5 * thu : 0.92 + 5, r = VR * (1 - 0.9 * thu), y = 28 - (28 - H) * ha - (H - 3) * thu;
            Location[] sao = new Location[N];
            for (int i = 0; i < N; i++) { double a = a0 + i * PI2 / N; sao[i] = tron(g, r * (1 + lech[i] * (1 - thu)), a, y + Math.sin(i * 1.7) * 1.6 * (1 - thu)); }
            for (int i = 0; i < N; i++) {
                double s = (tc ? 1.8 : 1.2) * ha * (1 + 0.5 * thu) * tan; c.vat.get(i).dat(sao[i], new Quaternionf().rotateXYZ(c.t * 0.2f, c.t * 0.25f, 0), s);
                Location chan = sao[i].clone(); chan.setY(g.getY()); double day = 0.35 * ha * (1 - thu) * (c.t < 46 ? 1 : 0); if (day > 0.01) khuc(c.vat.get(N + i), sao[i], chan, day); else c.vat.get(N + i).an(g);
                double nhanh = c.t >= 14 && c.t < 46 ? 0.14 : 0; if (nhanh > 0) khuc(c.vat.get(2 * N + i), sao[i], noi(sao[i], sao[(i + 1) % N], c.doan(14, 18)), nhanh); else c.vat.get(2 * N + i).an(g);
                c.vat.get(3 * N + i).dat(cong(sao[i], 0, 1.8, 0), nhin(p.getLocation().toVector().subtract(sao[i].toVector()).setY(0).add(new Vector(0.01, 0, 0))), 4 * ha * (1 - thu));
                if (c.t % 2 == 0 && c.t < 46) mau(sao[i], 0xE0F0FF, 2f);
            }
            c.vat.get(4 * N + 2).dat(cong(g, 0, 0.1, 0), ngua(-a0), (tc ? 28 : 14) * ha * (1 - c.doan(110, 126)));
            if (c.t % 6 == 0 && c.t < 46) { tranDo(g, r, N, a0, 0x7FB8FF, 0xE0F0FF);  }
            if (c.t == 16) c.tieng(g, "block.bell.resonate", 2, 0.6);
            if (c.t == 22 || c.t == 30 || c.t == 38) c.trung(g, R, luc * 0.1, false, e -> { keo(e, g, 0.6); hieu(e, PotionEffectType.SLOW, khongChe(p, e, 30), 2); });
            // 46-50: tinh tú dừng hẳn, không một tiếng động
            if (c.t == 50) { c.trung(g, R, luc * 0.15, false, e -> keo(e, g, 1.6)); c.tieng(g, "entity.warden.sonic_boom", 1.2, 0.6); }
            double cot = c.doan(52, 55) * (1 - em(c.doan(64, 76)));
            if (cot > 0.01) { khuc(c.vat.get(4 * N), cong(g, 0, 40, 0), noi(cong(g, 0, 40, 0), g, c.doan(52, 55)), (tc ? 2.4 : 1.4) * cot); khuc(c.vat.get(4 * N + 1), cong(g, 0, 40, 0), g, (tc ? 5.5 : 3.0) * cot); } else { c.vat.get(4 * N).an(g); c.vat.get(4 * N + 1).an(g); }
            if (c.t == 55) { c.trung(g, tc ? 9 : 5, luc * 0.55, false, e -> { khung(e, ra(e, g, 1.1, 0.6)); t(e.getUniqueId()).tinhAp = den(80); hieu(e, PotionEffectType.SLOW, khongChe(p, e, 80), 1); }); no(c, g, 5, 0.5f); daBat(p, g, tc ? 16 : 10, tc ? 22 : 12); }
            if (c.t >= 55 && c.t < 72) { songLon(g, (c.t - 55) * R / 15, 0xBFE0FF, 3.0f); songLon(g, (c.t - 55) * VR / 10, 0xFFFFFF, 2.0f); }
            if (c.t > 55 && c.t % 2 == 0) for (int i = 0; i < 8; i++) HieuUng.hat(tron(g, VR * Math.sqrt(rd(0, 1)), rd(0, PI2), rd(0.1, 1.2)), "END_ROD", 1, 0, 0, 0, 0.01);
        });
    }

    // ==================== THÁI NHẤT CỬU U ĐAO ====================
    private boolean coKhien(LivingEntity e) {
        NguoiChoi n = e instanceof Player q ? pl.kho.lay(q.getUniqueId()) : null;
        return e.hasPotionEffect(PotionEffectType.ABSORPTION) || n != null && (n.hoTheDen > System.currentTimeMillis() || n.thuanBen > 0) || e instanceof Player q && q.isBlocking();
    }
    private PhapTuong.Canh doanThuy(Player p, double luc, boolean tc) {
        Vector h = phang(p.getEyeLocation().getDirection()), f = phai(h); Location tu = p.getLocation(); double xa = tc ? 22 : 13; List<Location> vet = new ArrayList<>(); boolean[] chan = {false};
        return pt.dien(p, KyNang.CD_DOAN_THUY, (int) (xa / 1.6) + 18, c -> {
            if (c.t == 0) { for (int i = 0; i < 9; i++) c.vat(i % 2 == 0 ? Material.BLACK_CONCRETE : Material.WHITE_STAINED_GLASS, tu, i % 2 == 0 ? 0x303038 : 0xFFFFFF); c.tieng(tu, "entity.player.attack.sweep", 1.5, 0.5); c.tieng(tu, "item.trident.riptide_3", 1, 0.7); }
            double di = 1.5 + c.t * 1.6;
            if (di <= xa && !chan[0]) {
                Location g = san(cong(tu, h, di)); if (Math.abs(g.getY() - (vet.isEmpty() ? tu.getY() : vet.get(vet.size() - 1).getY())) > 2.2) chan[0] = true;
                else {
                    vet.add(g); double L = (tc ? 3.4 : 2.3) * Math.min(1, 0.5 + c.t * 0.15);
                    for (int i = 0; i < 9; i++) { double a = (i - 4) / 4.0 * 1.35; Vector v = f.clone().multiply(Math.sin(a) * 0.55).add(new Vector(0, Math.cos(a), 0)); Location l = cong(cong(g, v, L), h, -Math.abs(Math.sin(a)) * L * 0.5); c.vat.get(i).dat(l, nhin(h).rotateZ((float) -a), L * 0.36, 0.55, 0.14); }
                    bui(g, 0x8A7A68, 2f, 6, 0.6, 0.1, 0.6); HieuUng.hat(g, "SWEEP_ATTACK", 1, 0.5, 0.5, 0.5, 0);
                    c.trung(cong(g, 0, 1, 0), tc ? 3.4 : 2.5, 0, true, e -> { boolean k = coKhien(e); c.danh(e, luc * (k ? 2 : 1)); if (k) { c.tieng(e.getLocation(), "item.shield.break", 1.2, 0.7); if (e instanceof Player q) pl.thanhNho(q, "&c✖ Hộ thuẫn bị Đoạn Thủy Trảm chém vỡ!"); } khung(e, h.clone().multiply(0.8).setY(0.3)); });
                }
            } else for (int i = 0; i < 9; i++) c.vat.get(i).an(tu);
            // vết rách không gian đen trắng khép dần
            if (c.t % 2 == 0) for (int i = Math.max(0, vet.size() - 12); i < vet.size(); i++) { mau(cong(vet.get(i), 0, 0.3, 0), 0x08080C, 2f); mau(cong(vet.get(i), 0, 0.9, 0), i % 2 == 0 ? 0xFFFFFF : 0x101018, 1.2f); }
        });
    }

    private PhapTuong.Canh doanThien(Player p, double luc, boolean tc) {
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p)) { T.gui(p, "&cKhông thể rút đao lúc này!"); return null; }
        int max = tc ? 36 : 20, chuan = tc ? 30 : 99; double tamChem = tc ? 26 : 10; int[] ra = {-1}; double[] he = {0}; Location[] ab = new Location[2]; List<LivingEntity> nan = new ArrayList<>(); UUID id = p.getUniqueId();
        pl.thanhNho(p, "&8✦ Đang tụ đao... &7bấm lại để trảm" + (tc ? ", chờ tiếng &fkeng &7để ra Tuyệt Đao" : ""));
        return pt.dien(p, KyNang.CD_DOAN_THIEN, max + 46, c -> {
            if (c.t == 0) { c.vat(Material.NETHERITE_SWORD, p.getLocation(), 0x9090A0); c.chu("斬", 0xFFFFFF, p.getLocation()); for (int i = 0; i < 12; i++) c.vat(i % 2 == 0 ? Material.BLACK_STAINED_GLASS : Material.WHITE_STAINED_GLASS, p.getLocation(), i % 2 == 0 ? 0x202028 : 0xFFFFFF); }
            if (ra[0] < 0) {
                double k = c.t / (double) max; Location m = p.getEyeLocation(); Vector h = m.getDirection(), f = phai(h);
                hieu(p, PotionEffectType.SLOW, 6, 3);
                c.vat.get(0).dat(cong(cong(p.getLocation(), f, 0.9), 0, 1.6 + k, 0), doc(new Vector(h.getX() * -0.5, 1, h.getZ() * -0.5)), 1.4 + 1.6 * k, 1.8 + 3.4 * k, 1.4 + 1.6 * k);
                for (int i = 0; i < 6; i++) { double a = c.t * 0.35 + i * PI2 / 6, r = 4.5 * (1 - (c.t * 0.07 + i * 0.16) % 1); mau(tron(p.getLocation(), r, a, 0.3 + r * 0.3), i % 2 == 0 ? 0x101014 : 0xE8E8F0, 1.5f); }
                if (c.t % 6 == 0) c.tieng(m, "block.beacon.ambient", 1.2, 1.3 - 0.8 * k);
                if (c.t == chuan) { c.tieng(m, "block.anvil.place", 0.9, 1.9); HieuUng.hat(m, "FLASH", 1, 0, 0, 0, 0); pl.thanhNho(p, "&f&l✦ TUYỆT ĐAO ✦"); }
                if (!(tha.remove(id) && c.t >= 5) && c.t < max) return;
                // Rút đao: người đã ở cuối đường chém, thiên địa còn chưa kịp có tiếng động
                boolean tuyet = c.t >= chuan; he[0] = tuyet ? 1.15 : 0.45 + 0.5 * Math.min(1, c.t / (tc ? 30.0 : 20.0)); ra[0] = c.t; dangTu.remove(id);
                Vector d = phang(h).setY(((Entity) p).isOnGround() ? Math.max(0, Math.min(0.35, h.getY())) : Math.max(-0.35, Math.min(0.35, h.getY()))).normalize(); Location tu = p.getLocation(), toi = tu.clone();
                RayTraceResult r = c.w.rayTraceBlocks(cong(tu, 0, 1, 0), d, tamChem, FluidCollisionMode.NEVER, true); double xa = r == null ? tamChem : Math.max(0, r.getHitPosition().distance(cong(tu, 0, 1, 0).toVector()) - 0.9);
                for (double q = xa; q > 0.5; q -= 0.5) { Location thu = cong(tu, d, q); if (thu.getBlock().isPassable() && cong(thu, 0, 1, 0).getBlock().isPassable() && !thu.getBlock().isLiquid()) { toi = thu; break; } }
                ab[0] = cong(tu, 0, 1, 0); ab[1] = cong(toi, 0, 1, 0); Vector duong = ab[1].toVector().subtract(ab[0].toVector()); double L = duong.length();
                for (Entity e : c.w.getNearbyEntities(noi(ab[0], ab[1], 0.5), L / 2 + 3, 5 + Math.abs(duong.getY()), L / 2 + 3)) {
                    if (!pl.thiTrien.trung(p, e)) continue;
                    Vector v = cong(e.getLocation(), 0, e.getHeight() / 2, 0).toVector().subtract(ab[0].toVector()); double k2 = L < 0.1 ? 0 : Math.max(0, Math.min(1, v.dot(duong) / (L * L)));
                    if (v.subtract(duong.clone().multiply(k2)).length() <= 2.4 + e.getWidth() / 2) { nan.add((LivingEntity) e); hieu((LivingEntity) e, PotionEffectType.SLOW, 8, 6); }
                }
                pl.phapThien.mienTruTam(p);
                p.teleport(toi, PlayerTeleportEvent.TeleportCause.PLUGIN); p.setFallDistance(0); hieu(p, PotionEffectType.SLOW_FALLING, 30, 0); p.removePotionEffect(PotionEffectType.SLOW);
                if (!tc) p.setHealth(Math.max(1, p.getHealth() - pl.mauToiDa(p) * 0.08)); // đao khí cắt ngược kinh mạch
                c.vat.get(0).an(toi); c.tieng(toi, "item.trident.throw", 0.7, 2);
                return;
            }
            int s = c.t - ra[0]; double L = ab[0].distance(ab[1]); Vector d = ab[1].toVector().subtract(ab[0].toVector());
            if (s >= 44) { c.ket(); return; }
            if (s <= 7) { if (L > 0.5) doanThang(ab[0], ab[1], 0xFFFFFF, 0.6f, 1.2); return; }
            if (s == 8) {
                for (LivingEntity e : nan) if (e.isValid() && e.getWorld() == c.w && pl.thiTrien.trung(p, e)) { danhXuyen(c, e, luc * he[0], he[0] > 1 ? 0.3 : 0.001); t(e.getUniqueId()).doanMach = den(khongChe(p, e, 80)); khung(e, new Vector(0, 0.55, 0)); HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "DAMAGE_INDICATOR", 8, 0.3, 0.4, 0.3, 0.1); }
                c.tieng(ab[1], "block.glass.break", 2, 0.5); c.tieng(noi(ab[0], ab[1], 0.5), "entity.lightning_bolt.thunder", 1.6, 0.55); c.tieng(ab[1], "block.anvil.land", 1, 0.45);
            }
            double lan = c.doan(ra[0] + 8, ra[0] + 13), tan = 1 - em(c.doan(ra[0] + 18, ra[0] + 40));
            for (int i = 0; i < 12; i++) { double k = (i + 0.5) / 12; if (k > lan || L < 0.5) { c.vat.get(2 + i).an(ab[0]); continue; } c.vat.get(2 + i).dat(noi(ab[0], ab[1], k), nhin(d).rotateZ((float) (Math.sin(i * 2.3) * 0.6)), 0.12 * tan, (2.2 + Math.sin(i * 1.9)) * tan, L / 12 * 1.1); if (s < 14) { Location l = noi(ab[0], ab[1], k); HieuUng.hat(l, "SQUID_INK", 2, 0.3, 0.6, 0.3, 0.05); HieuUng.hat(l, "END_ROD", 2, 0.3, 0.6, 0.3, 0.1); } }
            c.vat.get(1).dat(cong(noi(ab[0], ab[1], 0.5), 0, 3.4, 0), nhin(phai(d.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : d)), 12 * ham(lan) * tan);
        });
    }

    // ==================== LUÂN HỒI ẤN ====================
    /** Thiên Đạo Trấn Áp ngoài lõi: khóa nhảy, khóa bay như trong lõi. */
    void tranNgoai(Player p, LivingEntity e, int tick) {
        int k = khongChe(p, e, tick); khoaNhay(e, k); t(e.getUniqueId()).khoaBay = den(k);
        if (e instanceof Player q) { pl.phiHanh.tat(q, "&cThiên Đạo Trấn Áp: thân nặng ngàn cân, rơi khỏi không trung!"); q.setGliding(false); }
    }
    private PhapTuong.Canh tranAp(Player p, double luc, boolean tc) {
        final int DAP = 28; // nhịp cự ấn chạm đất
        Location g = san(pl.phapThuat.ngam(p, 28)); double R = tc ? 18 : 10, S = tc ? 12 : 7; int khoa = tc ? 60 : 30; Set<LivingEntity> bi = new HashSet<>();
        pl.sieuPham.mo(p, SieuPham.Kieu.TRAN_AP, g, tc ? 1 : 0, R, luc, 130, DAP);
        return pt.dien(p, KyNang.LH_TRAN_AP, 118, c -> {
            if (c.t == 0) { Location cao = cong(g, 0, 30, 0); c.vat(Material.GOLD_BLOCK, cao, 0xFFD84A); c.vat(Material.GILDED_BLACKSTONE, cao); c.vat(Material.GOLD_BLOCK, cao, 0xFFD84A); c.chu("輪迴", 0xFFE9A0, cao); c.chu("鎮", 0xFFD040, g); c.tieng(g, "block.bell.use", 3, 0.5); c.tieng(g, "block.bell.resonate", 3, 0.5); }
            double hien = ham(c.doan(2, 14)), roi = vut(c.doan(18, DAP)), tan = 1 - em(c.doan(78, 100)); Quaternionf q = quayY(c.t < 18 ? c.t * 0.055 : 0.99); double s = S * hien * tan; Location l = cong(g, 0, 30 - 30 * roi, 0);
            if (c.t >= DAP && c.t < DAP + 8) l = cong(l, 0, Math.abs(Math.sin((c.t - DAP) * 1.6)) * 0.35 * (1 - c.doan(DAP, DAP + 8)), 0);
            c.vat.get(0).dat(cong(l, 0, s * 0.2, 0), q, s, s * 0.4, s); c.vat.get(1).dat(cong(l, 0, s * 0.5, 0), q, s * 0.8, s * 0.25, s * 0.8); c.vat.get(2).dat(cong(l, 0, s * 0.85, 0), q, s * 0.35, s * 0.5, s * 0.35);
            c.vat.get(3).dat(cong(l, 0, -0.1, 0), up(0.99), S * 1.8 * hien * (roi < 1 ? 1 : 0)); c.vat.get(4).dat(cong(g, 0, 0.12, 0), ngua(0), R * 5 * ham(c.doan(DAP, DAP + 8)) * (1 - em(c.doan(98, 117))));
            if (c.t < DAP && c.t % 6 == 0) daiTran(g, R * ham(c.doan(0, 14)), 6, c.t * 0.04, 0xFFD84A, 0xFFF4C0);
            if (roi > 0 && roi < 1) bui(cong(l, 0, S, 0), 0xFFE9A0, 4f, 14, S * 0.4, 2, S * 0.4);
            if (c.t == 18) c.tieng(g, "entity.ender_dragon.flap", 3, 0.5);
            if (c.t == DAP) {
                c.trung(g, R, luc, true, e -> { bi.add(e); int k = khongChe(p, e, khoa); hieu(e, PotionEffectType.SLOW, k, 4); khoaNhay(e, k); t(e.getUniqueId()).khoaBay = den(k); if (e instanceof Player q2) { phaChieu(q2); pl.phiHanh.tat(q2, "&cThiên Đạo Trấn Áp: thân nặng ngàn cân, rơi khỏi không trung!"); q2.setGliding(false); } });
                no(c, g, Math.min(R * 0.4, 20), 0.5f); c.tieng(g, "entity.generic.explode", 4, 0.5); c.tieng(g, "block.anvil.land", 4, 0.5); daBat(p, g, Math.min(R * 0.6, 20), tc ? 30 : 16); HieuUng.hat(cong(g, 0, 1, 0), "EXPLOSION_HUGE", tc ? 8 : 3, 12, 0.5, 12, 0); HieuUng.hat(g, "CLOUD", 60, 14, 0.1, 14, 0.1);
            }
            if (c.t >= DAP && c.t < DAP + 16) { double k = ham(c.doan(DAP, DAP + 16)) * R; PhapThuat.songLon(g, k, 0xFFD84A, 3.6f); PhapThuat.songLon(g, k * 0.7, 0xFFF4C0, 2.8f); }
            if (c.t >= DAP + 16 && c.t < 98 && c.t % 8 == 0) daiTran(g, R, 6, 1.12, 0xFFD84A, 0xFFF4C0); // dư uy còn đọng trên mặt đất
            if (c.t > DAP && c.t < DAP + khoa) for (LivingEntity e : bi) if (e.isValid() && !(e instanceof Player) && khoaBay(e.getUniqueId()) && e.getVelocity().getY() > -0.5) e.setVelocity(new Vector(0, -0.6, 0));
        });
    }

    private PhapTuong.Canh lucDao(Player p, double luc, boolean tc) {
        String[] chu = {"天", "修羅", "人", "畜生", "餓鬼", "地獄"}, ten = {"Thiên Đạo", "Tu La Đạo", "Nhân Đạo", "Súc Sinh Đạo", "Ngạ Quỷ Đạo", "Địa Ngục Đạo"}; int[] m = {0xFFE070, 0xFF3040, 0x80FFB0, 0xC89050, 0x90A040, 0x8030C0};
        int[] thuTu = tc ? new int[]{0, 1, 2, 3, 4, 5} : new int[]{0, 2}; int moi = 14, dai = 16 + thuTu.length * moi + 14; double[] tang = {1}; Location[] dich = {null};
        return pt.dien(p, KyNang.LH_LUC_DAO, dai, c -> {
            Location o = p.getLocation(); Vector h = phang(p.getEyeLocation().getDirection()), f = phai(h); Quaternionf q = nhin(h.clone().multiply(-1)); Location tam = cong(cong(o, h, -2.5), 0, 5, 0);
            if (c.t == 0) { for (int i = 0; i < 6; i++) c.chu(chu[i], m[i], tam); c.chu("輪迴", 0xFFF0C0, tam); for (int i = 0; i < 18; i++) c.vat(i % 3 == 0 ? Material.GOLD_BLOCK : Material.GILDED_BLACKSTONE, tam, i % 3 == 0 ? 0xFFD84A : -1); for (int i = 0; i < 3; i++) c.vat(Material.BONE_BLOCK, tam, 0xC89050); c.vat(Material.GOLD_BLOCK, tam, 0xFFF0A0); c.tieng(o, "block.bell.resonate", 2, 0.5); }
            int buoc = c.t < 16 ? -1 : (c.t - 16) / moi, nh = c.t < 16 ? 0 : (c.t - 16) % moi, dao = buoc >= 0 && buoc < thuTu.length ? thuTu[buoc] : -1;
            double hien = ham(c.doan(0, 14)) * (1 - em(c.doan(dai - 12, dai))), quay = c.t * 0.05;
            for (int i = 0; i < 6; i++) { double a = quay + i * PI2 / 6; boolean sang = i == dao; double bay = sang ? Math.sin(Math.PI * nh / moi) : 0; Location l = cong(cong(tam, f, Math.cos(a) * 4.6), h, bay * 3).add(0, Math.sin(a) * 4.6, 0); c.vat.get(i).dat(l, q, (sang ? 5 + 5 * bay : tc || i == 0 || i == 2 ? 4 : 1.8) * hien / Math.sqrt(chu[i].length())); }
            c.vat.get(6).dat(tam, q, 6 * hien);
            for (int i = 0; i < 18; i++) { double a = -quay * 0.7 + i * PI2 / 18; c.vat.get(7 + i).dat(cong(tam, f, Math.cos(a) * 6).add(0, Math.sin(a) * 6, 0), nhin(h).rotateZ((float) -a), 0.35 * hien, 1.9 * hien, 0.35 * hien); }
            if (dao < 0) { for (int i = 25; i < 29; i++) c.vat.get(i).an(tam); return; }
            if (nh == 0) { dich[0] = san(pl.phapThuat.ngam(p, 24)); pl.thanhNho(p, "&6&l輪迴 &f" + ten[dao]); c.tieng(o, "block.note_block.bell", 1.4, 0.6 + buoc * 0.15); }
            Location g = dich[0]; double S = luc * tang[0];
            if (dao != 0) c.vat.get(28).an(tam); if (dao != 3) for (int i = 25; i < 28; i++) c.vat.get(i).an(tam);
            switch (dao) {
                case 0 -> { double k = c.doan(16 + buoc * moi + 3, 16 + buoc * moi + 6); khuc(c.vat.get(28), cong(g, 0, 26, 0), noi(cong(g, 0, 26, 0), g, k), 1.4 * (k > 0 ? 1 - c.doan(16 + buoc * moi + 9, 16 + buoc * moi + 14) : 0)); if (nh == 6) { for (LivingEntity e : pl.thiTrien.quanh(p, g, 4.5, null)) { danhXuyen(c, e, S * (tc ? 0.24 : 1), 0.4); hieu(e, PotionEffectType.SLOW, khongChe(p, e, 30), 2); } no(c, g, 2, 0.8f); } if (nh > 6) song(g, (nh - 6) * 0.7, m[0], 1.8f); }
                case 1 -> { song(o, nh * 0.9, m[1], 2.4f); song(o, nh * 0.7, 0x800010, 2f); if (nh == 7) { c.trung(o, 11, S * 0.18, false, e -> khung(e, ra(e, o, 0.9, 0.35))); tang[0] = 1.25; c.tieng(o, "entity.ravager.roar", 1.2, 0.7); } }
                case 2 -> { if (nh == 5) { hoi(p, pl.mauToiDa(p) * 0.12); thanhTay(p); c.tieng(o, "block.beacon.power_select", 1, 1.6); } cau(cong(o, 0, 1, 0), 2.2 - nh * 0.1, m[2], 1.4f, 18, nh * 0.3); }
                case 3 -> { for (int i = 0; i < 3; i++) { double k = c.doan(16 + buoc * moi + i, 16 + buoc * moi + 9 + i); Location l = noi(cong(o, f, (i - 1) * 2.5), g, k).add(0, 0.8 + Math.abs(Math.sin(k * 9)) * 0.9, 0); c.vat.get(25 + i).dat(l, nhin(g.toVector().subtract(o.toVector()).setY(0).add(new Vector(0.01, 0, 0))), k < 1 ? 0.8 : 0, k < 1 ? 0.8 : 0, k < 1 ? 1.7 : 0); bui(l, m[3], 1.8f, 3, 0.2, 0.2, 0.4); if (nh == 9 + i) { c.trung(g, 4, S * 0.07, false, e -> khung(e, ra(e, o, 1, 0.3))); c.tieng(g, "entity.evoker_fangs.attack", 1, 0.7); } } }
                case 4 -> { if (nh == 4) c.trung(g, 9, S * 0.08, false, e -> { hoiLl(p, rutLl(e, 0.1)); doanThang(cong(e.getLocation(), 0, 1, 0), cong(o, 0, 1.2, 0), 0x80B040, 1.4f, 0.5); hieu(e, PotionEffectType.HUNGER, 60, 1); }); }
                default -> { tranDo(g, 6 * ham(nh / 13.0), 6, nh * 0.1, m[5], 0x201028); for (int i = 0; i < 10; i++) HieuUng.hat(tron(g, rd(0, 6), rd(0, PI2), 0.1), "SOUL_FIRE_FLAME", 1, 0.05, 0.3, 0.05, 0.06); if (nh == 5 || nh == 11) c.trung(g, 6.5, S * 0.13, false, e -> { c.danh(e, Math.min(luc * 0.08, pl.mauToiDa2(e) * 0.03)); e.setFireTicks(80); }); }
            }
            if (!tc && c.t == dai - 14) { t(p.getUniqueId()).moiMet = den(120); T.gui(p, "&7Linh hồn mỏi mệt: uy lực thuật pháp giảm 15% trong 6 giây."); }
        });
    }
    static void thanhTay(Player p) {
        for (PotionEffectType x : List.of(PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOW, PotionEffectType.WEAKNESS, PotionEffectType.BLINDNESS, PotionEffectType.CONFUSION, PotionEffectType.DARKNESS, PotionEffectType.HUNGER)) p.removePotionEffect(x);
        p.setFireTicks(0);
    }

    // ==================== BẤT TỬ PHƯỢNG HOÀNG ====================
    private static final Material[] LONG_VU = {Material.YELLOW_CONCRETE, Material.ORANGE_CONCRETE, Material.RED_CONCRETE, Material.WHITE_CONCRETE};
    /** Đôi cánh lửa, mỗi bên bảy lông vũ. tu = chỉ số vật đầu tiên. */
    private static void canh(PhapTuong.Canh c, int tu, Location g, Vector h, double xoe, double dap, double s) {
        Vector f = phai(h);
        for (int ben = -1; ben <= 1; ben += 2) for (int i = 0; i < 7; i++) {
            double a = -0.35 + i * 0.27 * xoe + dap; Vector d = f.clone().multiply(ben * Math.cos(a)).add(new Vector(0, Math.sin(a), 0)).add(h.clone().multiply(-0.25)); double L = (5.2 - Math.abs(i - 4) * 0.45) * s * (0.3 + 0.7 * xoe);
            Location vai = cong(cong(g, h, -0.4), 0, 1.4, 0), l = cong(vai, d, L * 0.5 + 0.3);
            c.vat.get(tu + (ben > 0 ? 7 : 0) + i).dat(l, doc(d), 0.5 * s, L, 0.1 * s);
            if ((i + c.t) % 3 == 0) HieuUng.hat(cong(vai, d, L), "FLAME", 1, 0.1, 0.1, 0.1, 0.01);
        }
    }
    private static void taoCanh(PhapTuong.Canh c, Location g) { for (int i = 0; i < 14; i++) c.vat(LONG_VU[(i % 7) * 4 / 7], g, 0xFF8020); }

    private PhapTuong.Canh phuongDuc(Player p, double luc, boolean tc) {
        double R = tc ? 14 : 6; Location[] g = {null};
        return pt.dien(p, KyNang.PH_PHUONG_DUC, 74, c -> {
            Location o = p.getLocation(); Vector h = phang(p.getEyeLocation().getDirection());
            if (c.t == 0) { taoCanh(c, o); c.vat(Material.SHROOMLIGHT, o, 0xFFA030); c.vat(Material.MAGMA_BLOCK, o, 0xFF5010); c.chu("焚", 0xFFF0C0, o); c.tieng(o, "entity.blaze.ambient", 1.5, 0.5); c.tieng(o, "item.firecharge.use", 1.2, 0.6); }
            canh(c, 0, o, h, ham(c.doan(0, 12)), Math.sin(c.t * 0.45) * 0.35, (tc ? 1.0 : 0.65) * (1 - em(c.doan(44, 60))));
            if (c.t == 14) { pl.phapThien.mienTruTam(p); if (!pl.tuLuyen.ds.containsKey(p.getUniqueId())) p.setVelocity(new Vector(h.getX() * 0.3, tc ? 1.25 : 0.85, h.getZ() * 0.3)); hieu(p, PotionEffectType.SLOW_FALLING, 90, 0); c.tieng(o, "entity.ender_dragon.flap", 1.8, 0.7); }
            if (c.t > 14 && c.t < 44) for (int i = 0; i < 4; i++) bui(cong(o, rd(-3, 3), rd(-1, 2), rd(-3, 3)), i % 2 == 0 ? 0xFF7010 : 0xFFD040, 1.6f, 1, 0, 0, 0);
            if (c.t == 26) { g[0] = san(pl.phapThuat.ngam(p, 36)); c.tieng(o, "entity.ender_dragon.growl", 0.8, 1.7); }
            if (c.t < 26) { for (int i = 14; i < 17; i++) c.vat.get(i).an(o); return; }
            Location d = g[0]; double bay = vut(c.doan(26, 36)), tan = 1 - em(c.doan(48, 62)), no = ham(c.doan(36, 42)); Location l = c.t < 36 ? noi(cong(o, 0, 1, 0), cong(d, 0, 1, 0), bay) : cong(d, 0, R * 0.12, 0); double s = (c.t < 36 ? 1.6 : 1.6 + R * 0.22 * no) * tan;
            c.vat.get(14).dat(l, new Quaternionf().rotateXYZ(c.t * 0.3f, c.t * 0.2f, 0), s * 0.8); c.vat.get(15).dat(l, new Quaternionf().rotateXYZ(-c.t * 0.2f, 0.7f, c.t * 0.25f), s); c.vat.get(16).dat(cong(l, 0, s + 0.8, 0), quayY(c.t * 0.15), 10 * no * tan * (tc ? 1.4 : 0.8));
            if (c.t < 36) cau(l, 1.6, 0xFF8020, 2f, 16, c.t);
            if (c.t == 36) { c.trung(d, R, luc, true, e -> { e.setFireTicks(100); t(e.getUniqueId()).phuongViem = den(80); khung(e, ra(e, d, 1, 0.5)); }); no(c, d, R * 0.4, 0.7f); c.tieng(d, "entity.blaze.death", 1.5, 0.5); daBat(p, d, R * 0.5, tc ? 20 : 10); HieuUng.hat(cong(d, 0, 1, 0), "LAVA", 40, R * 0.3, 0.5, R * 0.3, 0.1); }
            if (c.t >= 36 && c.t < 52) { double r = (c.t - 36) * R / 14; song(d, r, 0xFF6010, 2.6f); song(d, r * 0.75, 0xFFE060, 2f); for (int i = 0; i < 12; i++) HieuUng.hat(tron(d, r, i * PI2 / 12 + c.t, 0.4), "FLAME", 2, 0.2, 0.3, 0.2, 0.04); }
        });
    }

    /** Niết Bàn: máu dưới 15% hoặc trúng đòn kết liễu thì hóa kén lửa 1,5 giây rồi trùng sinh. Trả về true nếu đã cứu. */
    boolean nietBan(Player p, NguoiChoi n, double sauDon) {
        if (n == null || p.isDead() || !BoCongPhap.PHUONG.co(n) || !n.kyNang.containsKey(KyNang.PH_PHUONG_DUC) || sauDon > pl.mauToiDa(p) * 0.15) return false;
        long gio = System.currentTimeMillis(); if (!n.boHoiChieu && n.nietBanCho > gio) return false;
        boolean tc = n.canhGioi >= 2; UUID id = p.getUniqueId();
        n.nietBanCho = gio + (tc ? 180_000L : 300_000L);
        t(id).batTu = den(34); if (sauDon <= 0) p.setHealth(Math.max(1, Math.min(p.getHealth(), pl.mauToiDa(p) * 0.15))); p.setFireTicks(0); hieu(p, PotionEffectType.SLOW, 30, 4);
        T.gui(p, "&6&l✦ NIẾT BÀN! &eHỏa chủng bừng lên, thân hóa kén lửa...");
        pt.dien(p, null, 56, c -> {
            Location o = p.getLocation();
            if (c.t == 0) { taoCanh(c, o); c.chu("涅槃", 0xFFE0A0, o); c.tieng(o, "item.totem.use", 1, 0.7); for (LivingEntity e : pl.thiTrien.quanh(p, o, 6, null)) day(e, ra(e, o, 1.3, 0.4)); }
            if (c.t < 30) { cau(cong(o, 0, 1.1, 0), 1.7 - 0.4 * c.doan(20, 30), c.t % 2 == 0 ? 0xFF7010 : 0xFFD050, 2f, 34, c.t * 0.3); HieuUng.hat(cong(o, 0, 1, 0), "FLAME", 6, 0.5, 0.8, 0.5, 0.02); for (int i = 0; i < 14; i++) c.vat.get(i).an(o); }
            if (c.t == 30) { p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + pl.mauToiDa(p) * (tc ? 0.45 : 0.30))); for (LivingEntity e : pl.thiTrien.quanh(p, o, 6, null)) { day(e, ra(e, o, 1.4, 0.5)); e.setFireTicks(80); } no(c, o, 2, 0.9f); c.tieng(o, "entity.ender_dragon.flap", 2, 0.6); }
            if (c.t >= 30) { canh(c, 0, o, phang(p.getEyeLocation().getDirection()), ham(c.doan(30, 38)), Math.sin(c.t * 0.4) * 0.3, 1.1 * (1 - em(c.doan(44, 56)))); song(o, (c.t - 30) * 0.5, 0xFF9030, 2f); }
            c.vat.get(14).dat(cong(o, 0, 3.6, 0), quayY(c.t * 0.12), 6 * ham(c.doan(0, 10)) * (1 - c.doan(46, 56)));
        });
        return true;
    }

    // ==================== CỬU KIẾP THANH LIÊN ====================
    private PhapTuong.Canh cuuKiep(Player p, double luc, boolean tc) {
        Location g = san(pl.phapThuat.ngam(p, 14)); int N = tc ? 9 : 3, moi = 10; double R = tc ? 15 : 7, VR = tc ? 15 : 7; int[] khep = {-1}, no = {0}; UUID id = p.getUniqueId();
        SieuPham.Vuc vuc = pl.sieuPham.mo(p, SieuPham.Kieu.THANH_LIEN, g, tc ? 1 : 0, R, luc, 12 + N * moi + 70);
        return pt.dien(p, KyNang.CL_CUU_KIEP, 12 + N * moi + 60, c -> {
            if (c.t == 0) { for (int i = 0; i < N; i++) { c.vat(i % 2 == 0 ? Material.CYAN_STAINED_GLASS : Material.LIME_STAINED_GLASS, g, 0x50F0B0); c.vat(Material.DIAMOND_SWORD, g, 0xA0FFE0); } c.vat(Material.SEA_LANTERN, g, 0x80FFD0); c.vat(Material.LIME_STAINED_GLASS, g, 0x50F0B0); c.chu(tc ? "九劫青蓮" : "三葉青蓮", 0x90FFD8, g); c.tieng(g, "block.amethyst_block.resonate", 1.6, 0.6); }
            if (khep[0] < 0) no[0] = Math.max(0, Math.min(N, (c.t - 2) / moi));
            if (khep[0] < 0 && c.t > 12 && (tha.remove(id) || c.t >= 8 + N * moi + 4)) { khep[0] = c.t; dangTu.remove(id); }
            int s = khep[0] < 0 ? -1 : c.t - khep[0]; if (s >= 46) { c.ket(); return; }
            double thu = s < 0 ? 0 : em(Math.min(1, s / 10.0)), bung = s < 12 ? 0 : ham(Math.min(1, (s - 12) / 12.0)), tan = s < 24 ? 1 : 1 - (s - 24) / 22.0, xoay = c.t * 0.015 + thu * 2.5;
            for (int i = 0; i < N; i++) {
                double mo = i <= no[0] ? ham(Math.max(0, Math.min(1, (c.t - 2 - i * moi) / 9.0))) : 0, a = xoay + i * PI2 / N, nga = 1.25 * mo * (1 - thu) + 0.12 + bung * 1.3, L = VR * 0.62 * mo * tan; Vector d = new Vector(Math.cos(a) * Math.sin(nga), Math.cos(nga), Math.sin(a) * Math.sin(nga)); Location chan = tron(g, VR * 0.12 + bung * VR * 0.5, a, 0.2);
                c.vat.get(i * 2).dat(cong(chan, d, L * 0.5), doc(d), L * 0.42, L, 0.12 * mo * tan); c.vat.get(i * 2 + 1).dat(cong(chan, d, L * 0.62), doc(d), L * 0.42, L * 0.6, L * 0.42);
                if (s < 0 && c.t == 2 + i * moi + 1) { c.tieng(g, "block.amethyst_block.chime", 1.6, 0.6 + i * 0.12); song(g, VR * 0.5, 0x70FFD0, 1.6f); }
            }
            double tim = ham(c.doan(0, 12)) * tan; c.vat.get(2 * N).dat(cong(g, 0, 1.2, 0), new Quaternionf().rotateXYZ(c.t * 0.06f, c.t * 0.09f, 0), 0.9 * tim * (1 + thu));
            // đủ chín kiếp: kiếm khí từ tâm sen xuyên trời
            boolean du = tc && no[0] >= N && s >= 12 && s < 30; if (du) khuc(c.vat.get(2 * N + 1), g, cong(g, 0, 40 * ham(Math.min(1, (s - 12) / 5.0)), 0), 2.4 * (1 - em(Math.max(0, (s - 20) / 10.0)))); else c.vat.get(2 * N + 1).an(g);
            c.vat.get(2 * N + 2).dat(cong(g, 0, 0.08, 0), ngua(-xoay), VR * 1.2 * tim);
            if (c.t % 6 == 0 && s < 12) { tranDo(g, VR * ham(c.doan(0, 14)), N, -xoay, 0x40E0B0, 0xC0FFF0);  }
            if (s < 0 && c.t > 10 && c.t % 10 == 0) {
                double[] hut = {0}; c.trung(g, R, luc * 0.04, false, e -> { hut[0] += rutLl(e, 0.02); hieu(e, PotionEffectType.SLOW, 14, 1); if (c.t % 20 == 0) doanThang(cong(e.getLocation(), 0, 1, 0), cong(g, 0, 1.2, 0), 0x70FFD0, 1.1f, 0.7); }); hoiLl(p, hut[0]);
                if (p.getLocation().distanceSquared(g) <= R * R) { hieu(p, PotionEffectType.FAST_DIGGING, 24, 2); hoi(p, pl.mauToiDa(p) * 0.01); }
            }
            if (s == 2) { c.trung(g, R, 0, false, e -> keo(e, g, 1.4)); c.tieng(g, "block.beacon.deactivate", 1.6, 0.6); }
            if (s == 12) { double ph = (no[0] + (no[0] < N ? 1 : 0)) / (double) N; vuc.phat(Math.min(1, ph)); c.trung(g, R, luc * (tc ? 0.68 : 0.88) * Math.min(1, ph), false, e -> khung(e, ra(e, g, 1.2, 0.55))); no(c, g, 4, 0.8f); c.tieng(g, "block.glass.break", 2, 0.5); daBat(p, g, Math.min(R * 0.4, 16), 14); }
            if (s >= 12 && s < 28) { song(g, (s - 12) * R / 13, 0x70FFD8, 2f); for (int i = 0; i < 14; i++) mau(cong(g, rd(-VR, VR) * 0.8, rd(0.5, 6), rd(-VR, VR) * 0.8), i % 2 == 0 ? 0xA0FFE0 : 0x40D0A0, 1.4f); }
        });
    }

    // ==================== ÂM DƯƠNG TẠO HÓA LÔ ====================
    private PhapTuong.Canh taoHoaLo(Player p, double luc, boolean tc) {
        Location g = san(pl.phapThuat.ngam(p, 24)); double R = tc ? 9 : 3, H = tc ? 11 : 5; int thieu = tc ? 80 : 60, mo = 20 + thieu; Set<LivingEntity> trong = new LinkedHashSet<>(); boolean[] dan = {false}; int V = 20;
        return pt.dien(p, KyNang.TH_TAO_HOA_LO, mo + 40, c -> {
            if (c.t == 0) { for (int i = 0; i < V; i++) c.vat(i % 5 == 0 ? Material.GOLD_BLOCK : Material.OXIDIZED_COPPER, g, i % 5 == 0 ? 0xFFD84A : -1); for (int i = 0; i < V; i++) c.vat(Material.GOLD_BLOCK, g); for (int i = 0; i < 8; i++) c.vat(Material.OXIDIZED_COPPER, g); c.vat(Material.GOLD_BLOCK, g, 0xFFD84A); for (int i = 0; i < 4; i++) c.chu(new String[]{"陰", "陽", "造", "化"}[i], i % 2 == 0 ? 0xC090FF : 0xFFF4D0, g); c.tieng(g, "block.beacon.activate", 1.6, 0.5); }
            double hien = ham(c.doan(0, 10)), roi = vut(c.doan(8, 18)), tan = 1 - em(c.doan(mo + 22, mo + 40)), nap = ham(c.doan(mo, mo + 8)), rung = c.t > 20 && c.t < mo ? Math.sin(c.t * 1.7) * 0.05 : 0; Location day = cong(g, rung, 20 * (1 - roi), 0); double k = hien * tan, w = PI2 * R / V * 1.08;
            for (int i = 0; i < V; i++) { double a = i * PI2 / V; Quaternionf q = quayY(Math.PI / 2 - a); c.vat.get(i).dat(tron(day, R * k, a, H * 0.36 * k), q, w * k, H * 0.72 * k, 0.4 * k); c.vat.get(V + i).dat(tron(day, R * 1.04 * k, a, H * (i % 2 == 0 ? 0.74 : 0.7) * k), q, w * k, H * 0.07 * k, 0.6 * k); }
            for (int i = 0; i < 8; i++) { double a = i * PI2 / 8; Vector d = new Vector(Math.cos(a), -0.35, Math.sin(a)); c.vat.get(2 * V + i).dat(cong(tron(day, R * 0.5 * k, a, H * (0.88 + 0.5 * nap) * k), new Vector(0, 1, 0), 0), nhin(d), R * 0.8 * k, 0.35 * k, R * 1.1 * k); }
            c.vat.get(2 * V + 8).dat(cong(day, 0, H * (1.06 + 0.5 * nap) * k, 0), quayY(c.t * 0.05), R * 0.3 * k);
            for (int i = 0; i < 4; i++) { double a = c.t * 0.04 + i * PI2 / 4, nhip = 1 + (c.t % 10 < 3 ? 0.25 : 0); c.vat.get(2 * V + 9 + i).dat(tron(day, (R + 1.2) * k, a, H * 0.4 * k), quayY(Math.PI / 2 - a), (tc ? 9 : 5) * k * nhip); }
            if (c.t < 18) { if (c.t % 3 == 0) tranDo(g, R * hien, 8, c.t * 0.05, 0xFFFFFF, 0x8040C0); return; }
            if (c.t == 18) { List<LivingEntity> ds = pl.thiTrien.quanh(p, g, R + 0.5, null); trong.addAll(tc ? ds : ds.subList(0, Math.min(2, ds.size()))); c.tieng(g, "block.anvil.land", 2, 0.45); c.tieng(g, "block.bell.use", 2, 0.5); daBat(p, g, R + 1, tc ? 20 : 10); song(g, R + 2, 0xFFD84A, 2f); }
            if (c.t > 18 && c.t < mo) {
                for (int i = 0; i < 10; i++) { double a = c.t * 0.25 + i * PI2 / 10; Location l = tron(g, (R + 0.5), a, (i * 0.7 + c.t * 0.15) % (H * 0.8)); mau(l, i % 2 == 0 ? 0xFFFFFF : 0x6020A0, 2f); HieuUng.hat(l, i % 2 == 0 ? "FLAME" : "SOUL_FIRE_FLAME", 1, 0.05, 0.1, 0.05, 0.02); }
                if ((c.t - 20) % 10 == 0) {
                    c.tieng(g, "block.note_block.basedrum", 1.6, 0.5); double phan = 0.78 / (thieu / 10.0);
                    for (LivingEntity e : new ArrayList<>(trong)) { if (!hopLe(p, e, g, R + 4)) continue; hieu(e, PotionEffectType.BLINDNESS, 30, 0); hieu(e, PotionEffectType.SLOW, 14, 3); c.danh(e, luc * phan); e.setFireTicks(30); keo(e, g, 0.3); dan[0] |= e.isDead(); }
                }
            }
            if (c.t == mo) {
                for (LivingEntity e : trong) if (hopLe(p, e, g, R + 4)) { c.danh(e, luc * 0.22); khung(e, new Vector(0, 0.8, 0)); dan[0] |= e.isDead(); }
                no(c, g, 3, 0.7f);
                if (dan[0] && Math.random() < (tc ? 0.8 : 0.6)) {
                    NguoiChoi n = pl.kho.lay(p.getUniqueId());
                    if (n != null) { double x = pl.luat.tuLuyen(n) * 0.5; hoi(p, pl.mauToiDa(p) * 0.15); hoiLl(p, pl.luat.chiSoTong(p, n).linhLuc() * 0.25); pl.themTuVi(p, n, x); T.gui(p, "&c&l✦ HUYẾT LINH ĐAN! &7Lò luyện thành đan khí: &b+25% linh lực&7, &c+15% máu&7, &a+" + T.so(x) + " tu vi&7."); }
                }
            }
            if (c.t >= mo && c.t < mo + 20) { double r = c.t - mo; for (int i = 0; i < 12; i++) bui(cong(g, 0, H * 0.6 + r * 0.9 + i * 0.3, 0), i % 2 == 0 ? 0xFFF8D0 : 0xA060E0, 2.4f, 2, 0.6, 0.3, 0.6); }
        });
    }
    private boolean hopLe(Player p, LivingEntity e, Location g, double r) { return e.isValid() && e.getWorld() == g.getWorld() && e.getLocation().distanceSquared(g) <= r * r && pl.thiTrien.trung(p, e); }
}
