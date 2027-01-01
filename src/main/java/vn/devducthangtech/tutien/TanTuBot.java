package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Tán tu lang thang (v1.19.0): có phe, lưu phái, pháp khí, ra chiêu, cắn đan và biết rút lui. Mất theo plugin khi tắt server. */
final class TanTuBot implements Listener {
    enum Phe { CHINH("&a", 0x2E8B7A, "Chính Đạo"), MA("&c", 0x4A0E14, "Ma Đạo"), TRUNG("&e", 0x6B5B3A, "Trung Lập"), DAO_BINH("&7", 0x3C4654, "Đạo Binh");
        final String mau, ten; final int ao; Phe(String m, int ao, String t) { mau = m; this.ao = ao; ten = t; } }
    enum Kieu { KIEM("Kiếm Tu"), PHAP("Pháp Tu"), THE("Thể Tu"); final String ten; Kieu(String t) { ten = t; } }
    private static final String[] HO = {"Lâm", "Hàn", "Tiêu", "Mộ Dung", "Tư Đồ", "Diệp", "Cố", "Bạch", "Âu Dương", "Lục", "Tần", "Nam Cung"}, TEN = {"Vô Trần", "Phong", "Thanh Hư", "Tử Hàn", "Vân Hạc", "Trường Sinh", "Huyền", "Nhược Trần", "Tinh Hà", "Bất Hối", "Dạ", "Cửu"};
    private static final class Bot { Mob e; Phe phe; Kieu kieu; BoCongPhap bo; long choChieu; boolean daCan; final Map<UUID, Long> thu = new HashMap<>(); }
    private final TuTienPlugin pl; private final NamespacedKey kPhe, kBo; private final Map<UUID, Bot> ds = new HashMap<>(); private final Random r = new Random();
    TanTuBot(TuTienPlugin pl) { this.pl = pl; kPhe = new NamespacedKey(pl, "tt_tan_tu"); kBo = new NamespacedKey(pl, "tt_tan_tu_bo"); }

    boolean la(Entity e) { return e.getPersistentDataContainer().has(kPhe, PersistentDataType.STRING); }
    PhePhai phe(LivingEntity e) { String s = e.getPersistentDataContainer().get(kPhe, PersistentDataType.STRING); return s == null || s.equals("TRUNG") ? PhePhai.TRUNG_LAP : s.equals("CHINH") ? PhePhai.CHINH_DAO : PhePhai.TA_DAO; }
    BoCongPhap bo(LivingEntity e) { return BoCongPhap.tim(e.getPersistentDataContainer().get(kBo, PersistentDataType.STRING)); }
    /** Môn phái của tán tu theo phe và lối đánh; Trung Lập và Đạo Binh không có môn phái. */
    private BoCongPhap chonBo(Phe p, Kieu k) {
        BoCongPhap[] a = p == Phe.CHINH ? switch (k) { case KIEM -> new BoCongPhap[]{BoCongPhap.KIEM}; case PHAP -> new BoCongPhap[]{BoCongPhap.DAO, BoCongPhap.LOI, BoCongPhap.PHAT}; case THE -> new BoCongPhap[]{BoCongPhap.THE, BoCongPhap.PHAT}; }
            : p == Phe.MA ? switch (k) { case KIEM -> new BoCongPhap[]{BoCongPhap.CUUDAO, BoCongPhap.HUYET}; case PHAP -> new BoCongPhap[]{BoCongPhap.MA, BoCongPhap.HON, BoCongPhap.TRUNG}; case THE -> new BoCongPhap[]{BoCongPhap.HUYET, BoCongPhap.MA}; } : new BoCongPhap[]{null}; return a[r.nextInt(a.length)];
    }
    private static String tenMon(BoCongPhap b) { return switch (b) { case KIEM -> "Thanh Vân Kiếm Tu"; case THE -> "Man Hoang Thể Tu"; case DAO -> "Thái Thanh Đạo Tu"; case PHAT -> "Đại Nhật Phật Tu"; case LOI -> "Lôi Tu"; case MA -> "Cửu U Ma Tu"; case HUYET -> "Huyết Hải Tà Tu"; case HON -> "Vạn Hồn Quỷ Tu"; case CUUDAO -> "Cửu U Đao Tu"; case TRUNG -> "Phệ Kim Trùng Tu"; default -> b.ten; }; }
    boolean choPhep(Player p, Location l, ConfigurationSection c) {
        if (!pl.getConfig().getBoolean("tan-tu.bat", true)) return false;
        double cach = c.getDouble("bot-cach-tam-toi-thieu", 200); Location s = l.getWorld().getSpawnLocation();
        if (Math.pow(s.getX() - l.getX(), 2) + Math.pow(s.getZ() - l.getZ(), 2) < cach * cach) return false;
        return ds.values().stream().filter(b -> b.e.isValid() && b.e.getWorld() == p.getWorld() && b.e.getLocation().distanceSquared(p.getLocation()) < 48 * 48).count() < c.getInt("gioi-han-bot-quanh-nguoi", 1);
    }
    /** phe null: tự chọn ngẫu nhiên. */
    LivingEntity sinh(Location l, Phe chon, int[] tv) {
        int x = r.nextInt(100); Phe phe = chon != null ? chon : x < 40 ? Phe.MA : x < 70 ? Phe.CHINH : Phe.TRUNG; Kieu k = Kieu.values()[r.nextInt(3)]; BoCongPhap bo = chonBo(phe, k);
        Skeleton e = l.getWorld().spawn(l, Skeleton.class, s -> { s.setPersistent(false); s.setCanPickupItems(false); s.getPersistentDataContainer().set(kPhe, PersistentDataType.STRING, phe.name()); if (bo != null) s.getPersistentDataContainer().set(kBo, PersistentDataType.STRING, bo.name()); });
        YeuThu.khongChay(e); EntityEquipment q = e.getEquipment();
        q.setHelmet(new ItemStack(phe == Phe.DAO_BINH ? Material.CARVED_PUMPKIN : Material.PLAYER_HEAD)); q.setChestplate(ao(Material.LEATHER_CHESTPLATE, phe.ao)); q.setLeggings(ao(Material.LEATHER_LEGGINGS, phe.ao)); q.setBoots(ao(Material.LEATHER_BOOTS, 0x1C1C1C));
        q.setItemInMainHand(PhapKhi.tao(switch (k) { case KIEM -> phe == Phe.MA ? PhapKhi.Loai.LUU_QUANG_KIEM : PhapKhi.Loai.THANH_PHONG_KIEM; case PHAP -> PhapKhi.Loai.LOI_LENH; case THE -> phe == Phe.MA ? PhapKhi.Loai.HUYET_ANH_RIU : PhapKhi.Loai.KHAI_SON_RIU; }));
        q.setHelmetDropChance(0); q.setChestplateDropChance(0); q.setLeggingsDropChance(0); q.setBootsDropChance(0); q.setItemInMainHandDropChance(0); q.setItemInOffHandDropChance(0);
        String ten = phe == Phe.DAO_BINH ? "Cổ Mộ Đạo Binh" : (bo != null ? (phe == Phe.MA ? "&4[Tà] " : "&b[Chính] ") + bo.mau + tenMon(bo) : phe.mau + k.ten) + " " + HO[r.nextInt(HO.length)] + " " + TEN[r.nextInt(TEN.length)];
        pl.yeuThu.ganYeuThu(e, tv[0], tv[1], phe == Phe.MA ? YeuThu.He.AM : YeuThu.He.BINH, ten, tv[0] >= 2 ? "HAU_KY" : tv[1] >= 5 ? "TRUNG_KY" : "SO_KY");
        Bot b = new Bot(); b.e = e; b.phe = phe; b.kieu = k; b.bo = bo; b.choChieu = System.currentTimeMillis() + 4000; ds.put(e.getUniqueId(), b); return e;
    }
    private static ItemStack ao(Material m, int rgb) { ItemStack i = new ItemStack(m); LeatherArmorMeta t = (LeatherArmorMeta) i.getItemMeta(); t.setColor(Color.fromRGB(rgb)); i.setItemMeta(t); return i; }

    private boolean duocDanh(Bot b, Player p) {
        if (b.phe == Phe.MA || b.phe == Phe.DAO_BINH) return true;
        if (b.thu.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis()) return true;
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); return b.phe == Phe.CHINH && n != null && n.layLuuPhai() == LuuPhai.MA_TU && n.nghiepLuc >= 50;
    }
    void giay() {
        long gio = System.currentTimeMillis();
        for (Bot b : new ArrayList<>(ds.values())) {
            Mob e = b.e; if (!e.isValid() || e.isDead()) { ds.remove(e.getUniqueId()); continue; }
            if (e.getTarget() instanceof Player p && !duocDanh(b, p)) e.setTarget(null);
            if (e.getTarget() == null) for (Entity x : e.getNearbyEntities(18, 8, 18)) if (x instanceof Player p && p.getGameMode() == GameMode.SURVIVAL && !p.isDead() && duocDanh(b, p) && e.hasLineOfSight(p)) { e.setTarget(p); break; }
            if (!(e.getTarget() instanceof Player p) || p.getWorld() != e.getWorld()) continue;
            double max = pl.mauToiDa2(e), xa = p.getLocation().distance(e.getLocation()); Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0); if (v.lengthSquared() > 0.01) v.normalize();
            if (e.getHealth() < max * 0.25 && !b.daCan) {
                b.daCan = true;
                if (r.nextInt(100) < 30) { e.setHealth(Math.min(max, e.getHealth() + max * 0.4)); HieuUng.hat(cong(e.getLocation(), 0, 1.6, 0), "HEART", 8, 0.4, 0.3, 0.4, 0); e.getWorld().playSound(e.getLocation(), "entity.generic.eat", 1f, 1f); }
                else if (b.phe == Phe.TRUNG) { b.thu.clear(); e.setTarget(null); e.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 2)); e.setVelocity(v.clone().multiply(1.1).setY(0.4)); HieuUng.hat(e.getLocation(), "LARGE_SMOKE", 30, 0.4, 0.8, 0.4, 0.03); continue; }
            }
            // Kiếm tu, pháp tu giữ khoảng cách; thể tu áp sát
            if (b.kieu != Kieu.THE && xa < 5) e.setVelocity(v.clone().multiply(0.55).setY(0.25)); else if (b.kieu == Kieu.THE && xa > 4) e.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 30, 1, false, false));
            if (gio >= b.choChieu && xa < 18 && e.hasLineOfSight(p)) { b.choChieu = gio + 8000 + r.nextInt(4001); chieu(b, p); }
        }
    }
    private double satThuong(Mob e) { int cg = pl.yeuThu.canhGioi(e), t = pl.yeuThu.tang(e); return pl.yeuThu.donChieu(cg, t, 0.12); }
    private void trungDon(Mob e, Player p, double x) { if (e.isValid() && !p.isDead() && !pl.khongGian.trongVungBaoVe(p.getLocation())) p.damage(pl.raTim(p, x), e); }
    private void chieu(Bot b, Player p) {
        Mob e = b.e; double st = satThuong(e); Location tu = cong(e.getLocation(), 0, 1.4, 0), den = cong(p.getLocation(), 0, 1, 0); Vector h = den.toVector().subtract(tu.toVector()).normalize(); e.swingMainHand(); double dai = tu.distance(den) + 4; boolean ma = b.phe == Phe.MA; boolean[] xong = {false};
        switch (b.kieu) {
            case KIEM -> pl.phapThuat.pt.dien(p, null, 22, c -> { // kiếm khí bay thẳng, né ngang là trượt
                if (c.t == 0) { c.vat(ma ? Material.GOLDEN_SWORD : Material.DIAMOND_SWORD, tu, ma ? 0xFF3040 : 0x9FE8FF); c.tieng(tu, "item.trident.throw", 1, 1.4); }
                Location l = cong(tu, h, dai * c.doan(4, 22)); c.vat.get(0).dat(l, doc(h).rotateY(c.t * 0.4f), 1.7, 2.3, 1.7); mau(l, ma ? 0xC00018 : 0x9FE8FF, 1.6f);
                if (!xong[0] && c.t > 4 && l.distanceSquared(cong(p.getLocation(), 0, 1, 0)) < 1.7) { xong[0] = true; trungDon(e, p, st); }
            });
            case PHAP -> pl.phapThuat.pt.dien(p, null, 30, c -> {
                if (c.t == 0) { c.vat(ma ? Material.CRYING_OBSIDIAN : Material.MAGMA_BLOCK, tu); c.vat(ma ? Material.PURPLE_STAINED_GLASS : Material.ORANGE_STAINED_GLASS, tu); c.tieng(tu, "entity.blaze.shoot", 1, 0.8); }
                Location l = cong(tu, h, dai * c.doan(8, 30)); double s = 0.55 * em(c.doan(0, 8)); c.vat.get(0).dat(l, new Quaternionf4(c.t).q, s); c.vat.get(1).dat(l, new Quaternionf4(-c.t).q, s * 1.6); HieuUng.hat(l, ma ? "SOUL_FIRE_FLAME" : "FLAME", 2, 0.15, 0.15, 0.15, 0.02);
                if (!xong[0] && c.t > 8 && l.distanceSquared(cong(p.getLocation(), 0, 1, 0)) < 2.3) { xong[0] = true; trungDon(e, p, st * 1.1); p.setFireTicks(40); HieuUng.hat(l, "EXPLOSION_LARGE", 1, 0, 0, 0, 0); }
            });
            case THE -> { Location o = e.getLocation(); pl.phapThuat.pt.dien(p, null, 24, c -> { // dậm đất: vòng cảnh báo rồi chấn
                if (c.t < 14 && c.t % 2 == 0) vong(cong(o, 0, 0.15, 0), 4.5, 0xFFB030, 1.5f, 30, c.t * 0.1);
                if (c.t == 14) { c.tieng(o, "entity.iron_golem.attack", 1.2, 0.5); HieuUng.hat(o, "EXPLOSION_LARGE", 5, 2, 0.2, 2, 0); if (p.getLocation().distanceSquared(o) < 4.5 * 4.5) { trungDon(e, p, st * 1.2); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 50, 1)); } }
                if (c.t > 14) vong(cong(o, 0, 0.2, 0), 1 + (c.t - 14) * 0.45, 0xC08040, 1.8f, 28, 0);
            }); }
        }
    }
    /** Xoay tự do theo nhịp cho quả cầu pháp thuật. */
    private record Quaternionf4(org.joml.Quaternionf q) { Quaternionf4(int t) { this(new org.joml.Quaternionf().rotateXYZ(t * 0.2f, t * 0.3f, 0)); } }

    /** Đồ riêng của tán tu, cộng thêm bảng rơi yêu thú theo tu vi. */
    void roi(LivingEntity m) {
        Bot b = ds.remove(m.getUniqueId()); String s = m.getPersistentDataContainer().get(kPhe, PersistentDataType.STRING); if (s == null) return;
        Location l = m.getLocation(); int cg = pl.yeuThu.canhGioi(m); List<DoRoi> d = new ArrayList<>();
        for (String x : new String[]{"HOI_XUAN_DAN:25", "HOI_LINH_DAN:20", "TINH_THIET:40", "TU_KHI_DAN:12", cg >= 2 ? "HUYEN_NGOC:25" : "LINH_BI:30"}) d.add(don(x));
        if (s.equals("MA")) { d.add(don("U_HON_CHAU:" + (cg >= 2 ? 6 : 3))); d.add(don("TA_DAN:5")); }
        DoRoi.roi(pl, l, d, ""); BoCongPhap bo = bo(m); if (s.equals("DAO_BINH")) bo = BoCongPhap.HON;
        if (bo != null) { DoHe.roiNhom(l, DoHe.cua(bo), 3.2, cg >= 2); BoCongPhap b2 = bo; List<PhapKhi.Loai> pk = Arrays.stream(PhapKhi.Loai.values()).filter(x -> x.bo == b2 && x.cg <= Math.max(1, cg)).toList(); if (!pk.isEmpty() && r.nextInt(100) < 2) l.getWorld().dropItemNaturally(l, PhapKhi.tao(pk.get(r.nextInt(pk.size())))); }
        if (r.nextInt(100) < (cg >= 2 ? 8 : 3)) { ItemStack i = biTich(); if (i != null) l.getWorld().dropItemNaturally(l, i); }
        if (r.nextInt(100) < (cg >= 2 ? 3 : 1)) { PhapKhi.Loai[] v = {PhapKhi.Loai.LUU_QUANG_KIEM, PhapKhi.Loai.KHAI_SON_RIU, PhapKhi.Loai.THANH_PHONG_KIEM, PhapKhi.Loai.DOAT_MENH_TIEN}; l.getWorld().dropItemNaturally(l, PhapKhi.tao(v[r.nextInt(v.length)])); }
    }
    private static DoRoi don(String s) { int i = s.indexOf(':'); return new DoRoi(s.substring(0, i), Double.parseDouble(s.substring(i + 1)), 1, 1, Set.of()); }
    private ItemStack biTich() { List<KyNang> k = Arrays.stream(KyNang.values()).filter(x -> BiTich.giaKyNang(x) > 0).toList(); return BiTich.taoKyNang(k.get(r.nextInt(k.size()))); }
    void tatHet() { ds.values().forEach(b -> b.e.remove()); ds.clear(); }

    @EventHandler(ignoreCancelled = true) public void nham(EntityTargetLivingEntityEvent e) {
        Bot b = ds.get(e.getEntity().getUniqueId()); if (b == null || e.getTarget() == null) return;
        if (!(e.getTarget() instanceof Player p) || !duocDanh(b, p)) e.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void biChoc(EntityDamageEvent e) {
        Bot b = ds.get(e.getEntity().getUniqueId()); if (b == null) return;
        Player p = pl.thiTrien.nguoiDanh; if (p == null && e instanceof EntityDamageByEntityEvent d) p = d.getDamager() instanceof Player q ? q : d.getDamager() instanceof Projectile j && j.getShooter() instanceof Player q ? q : null;
        if (p != null && p.getGameMode() == GameMode.SURVIVAL) { b.thu.put(p.getUniqueId(), System.currentTimeMillis() + 60_000); b.e.setTarget(p); }
    }
}
