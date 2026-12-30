package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Hệ thống Phù Lục (bùa giấy) cho Luyện Khí kỳ (v1.14.0):
 * - Phong Hành Phù: tăng tốc độ chạy 45s (dùng là mất luôn).
 * - Tị Thủy Phù: thở dưới nước + bơi nhanh 90s (dùng là mất luôn).
 * - Lôi Phù: triệu hoán 1 đạo lôi giáng vào kẻ thù đang nhìn/khóa (dùng là mất luôn).
 * - Bạo Phù: phóng tờ bùa bay lao vào kẻ địch rồi nổ tung gây sát thương lớn (dùng là mất luôn).
 */
final class PhuLuc {
    enum Loai {
        PHONG_HANH("Phong Hành Phù", "&a&l", Material.PAPER, 2, 10, 80,
                "Gia tăng tốc độ di chuyển (Speed II) trong 45 giây", "Dùng là tiêu hao ngay"),
        TI_THUY("Tị Thủy Phù", "&b&l", Material.PAPER, 2, 12, 78,
                "Thở dưới nước & bơi nhanh trong 90 giây", "Dùng là tiêu hao ngay"),
        LOI_PHU("Lôi Phù", "&d&l", Material.PAPER, 3, 22, 62,
                "Triệu hoán 1 đạo lôi giáng trúng kẻ thù bị khóa", "Dùng là tiêu hao ngay"),
        BAO_PHU("Bạo Phù", "&c&l", Material.PAPER, 3, 25, 58,
                "Bùa bay lao thẳng vào kẻ địch rồi phát nổ dữ dội", "Dùng là tiêu hao ngay");

        final String ten, mau;
        final Material mat;
        final int soGiayCan;
        final long giaLt;
        final double tiLeThanhCong;
        final String[] moTa;

        Loai(String ten, String mau, Material mat, int soGiayCan, long giaLt, double tiLeThanhCong, String... moTa) {
            this.ten = ten;
            this.mau = mau;
            this.mat = mat;
            this.soGiayCan = soGiayCan;
            this.giaLt = giaLt;
            this.tiLeThanhCong = tiLeThanhCong;
            this.moTa = moTa;
        }
    }

    static NamespacedKey K_LOAI;
    private final TuTienPlugin pl;

    PhuLuc(TuTienPlugin pl) {
        this.pl = pl;
        K_LOAI = new NamespacedKey(pl, "tt_phuluc");
    }

    static Loai doc(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(K_LOAI, PersistentDataType.STRING);
        if (s == null) return null;
        try { return Loai.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    static ItemStack tao(Loai l, int sl) {
        ItemStack it = new ItemStack(l.mat, Math.max(1, sl));
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.setDisplayName(T.c(l.mau + l.ten));
        List<String> lore = new ArrayList<>();
        lore.add(T.c("&8✦ Phù Lục Tu Tiên"));
        for (String s : l.moTa) lore.add(T.c("&7" + s));
        lore.add(T.c("&eChuột phải để kích hoạt"));
        m.setLore(lore);
        Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) m.addEnchant(glow, 1, true);
        m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(K_LOAI, PersistentDataType.STRING, l.name());
        it.setItemMeta(m);
        return it;
    }

    boolean suDung(Player p, ItemStack it) {
        Loai l = doc(it);
        if (l == null) return false;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.isDead()) return true;

        World w = p.getWorld();
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();

        switch (l) {
            case PHONG_HANH -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 45 * 20, 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "CLOUD", 1.5, 20, 1.2);
                w.playSound(p.getLocation(), "entity.ender_dragon.flap", 0.8f, 1.6f);
                T.gui(p, "&a&l✦ Phong Hành Phù! &7Tăng tốc trong &f45 giây&7.");
            }
            case TI_THUY -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 90 * 20, 0, false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 90 * 20, 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "SPLASH", 1.6, 22, 1.4);
                w.playSound(p.getLocation(), "entity.player.swim", 0.9f, 1.3f);
                T.gui(p, "&b&l✦ Tị Thủy Phù! &7Thở & bơi nhanh dưới nước trong &f90 giây&7.");
            }
            case LOI_PHU -> {
                if (pl.khongGian.trongVungBaoVe(p.getLocation())) {
                    T.gui(p, "&cChủ Thành cấm động thủ!");
                    return true;
                }
                RayTraceResult r = w.rayTrace(mat, huong, 38.0, FluidCollisionMode.NEVER, true, 1.2, e -> pl.thiTrien.trung(p, e));
                if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
                    T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để khóa mục tiêu bằng &dLôi Phù&c!");
                    return true;
                }
                Location loc = target.getLocation();
                w.strikeLightningEffect(loc);
                HieuUng.vongXoan(loc, "ELECTRIC_SPARK", 2.2, 24, 0.8);
                w.playSound(loc, "entity.lightning_bolt.thunder", 1.0f, 1.1f);
                double dmg = 28.0 * (1.0 + n.canhGioi * 0.45 + n.tang * 0.10);
                pl.thiTrien.danh(p, target, dmg);
                T.gui(p, "&d&l✦ Lôi Phù! &7Triệu hoán 1 đạo lôi giáng trúng mục tiêu!");
            }
            case BAO_PHU -> {
                if (pl.khongGian.trongVungBaoVe(p.getLocation())) {
                    T.gui(p, "&cChủ Thành cấm động thủ!");
                    return true;
                }
                double dmg = 34.0 * (1.0 + n.canhGioi * 0.50 + n.tang * 0.10);
                ItemDisplay disp;
                try {
                    disp = w.spawn(mat.clone().add(huong.clone().multiply(0.8)), ItemDisplay.class, d -> {
                        d.setPersistent(false);
                        d.setItemStack(new ItemStack(Material.PAPER));
                        d.setBillboard(Display.Billboard.CENTER);
                        d.setBrightness(new Display.Brightness(15, 15));
                        d.setTeleportDuration(1);
                        d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.9f, 0.9f, 0.9f), new Quaternionf()));
                    });
                } catch (RuntimeException | LinkageError e) {
                    disp = null;
                }
                ItemDisplay fDisp = disp;
                w.playSound(mat, "entity.blaze.shoot", 0.9f, 1.4f);
                new BukkitRunnable() {
                    double di = 0.8;
                    @Override public void run() {
                        di += 1.4;
                        Location cur = mat.clone().add(huong.clone().multiply(di));
                        if (fDisp != null && fDisp.isValid()) fDisp.teleport(cur);
                        HieuUng.hat(cur, "FLAME", 2, 0.08, 0.08, 0.08, 0.01);
                        boolean trungDich = false;
                        for (Entity e : w.getNearbyEntities(cur, 1.5, 1.5, 1.5)) {
                            if (pl.thiTrien.trung(p, e)) { trungDich = true; break; }
                        }
                        if (trungDich || di >= 26.0 || cur.getBlock().getType().isSolid()) {
                            if (fDisp != null) fDisp.remove();
                            w.createExplosion(cur, 0.0f, false, false, p);
                            HieuUng.hat(cur, "EXPLOSION_LARGE", 3, 0.8, 0.8, 0.8, 0.05);
                            HieuUng.hat(cur, "FLAME", 30, 1.2, 1.0, 1.2, 0.12);
                            w.playSound(cur, "entity.generic.explode", 1.2f, 0.9f);
                            for (LivingEntity le : pl.thiTrien.quanh(p, cur, 4.5, null)) {
                                pl.thiTrien.danh(p, le, dmg);
                            }
                            cancel();
                        }
                    }
                }.runTaskTimer(pl, 1L, 1L);
                T.gui(p, "&c&l✦ Bạo Phù! &7Phù giấy lao tới kẻ địch phát nổ!");
            }
        }

        // Tiêu hao ngay 1 tờ bùa (dùng là mất luôn)
        if (p.getGameMode() != GameMode.CREATIVE) {
            it.setAmount(it.getAmount() - 1);
        }
        return true;
    }
}
