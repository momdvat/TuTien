package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.*;
import org.bukkit.util.Vector;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.HashSet;
import java.util.Set;

/**
 * Thi triển kỹ năng tối ưu chống Anticheat (GrimAC, Vulcan, Matrix, Spartan, Paper).
 * - Di chuyển (Ngự Phong): dùng blink raytrace an toàn + Slow Falling/Speed thay vì velocity cao.
 * - Sát thương tầm xa: tránh gắn Player melee Attack từ xa (tránh flag Reach/KillAura),
 *   lưu metadata tt_last_caster để vẫn tính kill/drop/XP cho người thi triển.
 */
final class ThiTrien {
    static final String META_CASTER = "tt_last_caster";
    static final String META_TIME = "tt_last_caster_time";

    private final TuTienPlugin pl;
    boolean dangDanh;
    private final Set<ItemDisplay> hoaCau = new HashSet<>();

    ThiTrien(TuTienPlugin pl) { this.pl = pl; }

    void dung(Player p, KyNang k) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        Integer cap = n.kyNang.get(k);
        if (cap == null) { T.gui(p, "&cChưa lĩnh ngộ " + k.ten + "."); return; }
        // Ngự Kiếm Thuật bắt buộc phải cầm kiếm trên tay trước khi sử dụng
        if (k == KyNang.NGU_KIEM && !pl.phiHanh.dangBay(p.getUniqueId()) && !PhiHanh.camKiem(p)) {
            pl.thanhNho(p, "&cNgự Kiếm Thuật bắt buộc phải cầm kiếm trên tay trước khi sử dụng!");
            return;
        }
        // Thu hồi phi hành không cần chờ hồi chiêu hay đủ linh lực
        if (k == KyNang.NGU_KHI && pl.phiHanh.dangBay(p.getUniqueId())) {
            pl.phiHanh.tat(p, "&eĐã thu hồi linh khí, hạ cánh an toàn.");
            return;
        }
        long gio = System.currentTimeMillis(), het = n.hoiChieu.getOrDefault(k, 0L);
        if (!n.boHoiChieu && het > gio) { pl.thanhNho(p, "&c" + k.ten + " còn " + T.so((het - gio) / 1000.0) + "s"); return; }
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llCan = k.tieuHao(cap, n.canhGioi, maxLl, pl.getConfig());
        String phanTram = llCan > k.linhLuc(cap) ? " (" + Math.round(llCan * 100 / Math.max(1, maxLl)) + "% tối đa)" : "";
        if (llCan > 0 && n.linhLuc < llCan) { pl.thanhNho(p, "&cThiếu linh lực: " + T.so(n.linhLuc) + "/" + T.so(llCan) + phanTram); return; }
        if ((k == KyNang.LANG_BA || k == KyNang.NGU_PHONG) && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển thân pháp khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        boolean safeAc = pl.getConfig().getBoolean("ky-nang.chong-anticheat", true);
        if (gio - n.chuoiLuc > pl.getConfig().getLong("combo.cua-so-giay", 6) * 1000) n.chuoiChieu.clear();
        ComboKyNang cb = pl.getConfig().getBoolean("combo.bat", true) ? ComboKyNang.khop(n.chuoiChieu, k) : null;
        double luc = k.goc * KyNang.nhan(cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * (cb == null ? 1 : cb.nhan);
        World w = p.getWorld();
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();

        switch (k) {
            case LANG_BA -> {
                double dist = Math.min(8.5, 4.0 + 0.45 * cap);
                Vector ngang = huong.clone();
                ngang.setY(Math.max(-0.2, Math.min(0.25, ngang.getY())));
                ngang.normalize();
                if (safeAc) {
                    RayTraceResult r = w.rayTraceBlocks(mat, ngang, dist, FluidCollisionMode.NEVER, true);
                    double travel = r == null ? dist : Math.max(0.0, r.getHitPosition().distance(mat.toVector()) - 0.8);
                    Location tu = p.getLocation();
                    Location toi = tu.clone().add(ngang.clone().multiply(travel));
                    toi.setYaw(tu.getYaw());
                    toi.setPitch(tu.getPitch());
                    // Kiểm tra hitbox chân & đầu an toàn, tránh chui vào tường
                    if (toi.getBlock().getType().isSolid() || toi.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                        toi = tu.clone();
                    }
                    ve(tu.clone().add(0, 0.25, 0), toi.clone().add(0, 0.25, 0), Particle.CLOUD, 0.3);
                    ve(tu.clone().add(0, 0.9, 0), toi.clone().add(0, 0.9, 0), Particle.END_ROD, 0.65);
                    if (travel > 0.4 && toi.distanceSquared(tu) > 0.16) {
                        p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                    }
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50 + cap * 4, Math.min(2, cap / 4), false, false, false));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 30, 0, false, false, false));
                } else {
                    Vector v = ngang.clone().multiply(1.0 + 0.06 * cap);
                    v.setY(Math.min(0.45, Math.max(0.2, v.getY())));
                    p.setVelocity(v);
                    p.setFallDistance(0);
                }
                w.spawnParticle(Particle.CLOUD, p.getLocation(), 14, 0.3, 0.1, 0.3, 0.04);
                w.playSound(mat, "entity.enderman.teleport", 0.55f, 1.5f);
            }
            case NGU_KHI -> {
                if (n.canhGioi >= 2) {
                    pl.phiHanh.togglePhiHanh(p, n, false);
                    return;
                }
                if (!pl.phiHanh.batDauNguKhi(p, n, llCan, maxLl)) return; // không bay được thì không trừ linh lực
            }
            case HOA_CAU -> {
                RayTraceResult r = w.rayTrace(mat, huong, 25, FluidCollisionMode.NEVER, true, 0.7, e -> trung(p, e));
                Location cuoi = r == null ? mat.clone().add(huong.clone().multiply(25)) : r.getHitPosition().toLocation(w);
                banHoaCau(mat, cuoi);
                if (r != null && r.getHitEntity() instanceof LivingEntity e && danh(p, e, luc)) {
                    e.setFireTicks(80 + cap * 10);
                }
                w.playSound(mat, "entity.blaze.shoot", 0.9f, 1.0f);
            }
            case NGU_PHONG -> {
                if (safeAc) {
                    // Blink raytrace an toàn theo server teleport -> không bao giờ trigger Fly/Speed/Simulation
                    double dist = Math.min(12.0, 5.5 + 0.65 * cap);
                    Vector ngang = huong.clone();
                    if (ngang.getY() > 0.35) ngang.setY(0.35);
                    if (ngang.getY() < -0.25) ngang.setY(-0.25);
                    ngang.normalize();
                    RayTraceResult r = w.rayTraceBlocks(mat, ngang, dist, FluidCollisionMode.NEVER, true);
                    double travel = r == null ? dist : Math.max(0.0, r.getHitPosition().distance(mat.toVector()) - 0.8);
                    Location tu = p.getLocation();
                    // Lùi dần từ điểm xa nhất tới chỗ đủ khoảng trống cho cả chân lẫn đầu, tránh kẹt trong khối đặc
                    Location toi = tu.clone();
                    for (double d = travel; d > 0.4; d -= 0.5) {
                        Location thu = tu.clone().add(ngang.clone().multiply(d));
                        if (!trong(thu)) thu.add(0, 1.0, 0);
                        if (trong(thu)) { toi = thu; break; }
                    }
                    ve(tu.clone().add(0, 0.9, 0), toi.clone().add(0, 0.9, 0), Particle.CLOUD, 0.35);
                    ve(tu.clone().add(0, 0.9, 0), toi.clone().add(0, 0.9, 0), Particle.END_ROD, 0.7);
                    p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 35, 0, false, false, false));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, Math.min(2, cap / 4), false, false, false));
                } else {
                    Vector v = huong.clone().multiply(1.3 + 0.08 * cap);
                    v.setY(Math.min(0.8, Math.max(0.25, v.getY())));
                    p.setVelocity(v);
                    p.setFallDistance(0);
                }
                w.spawnParticle(Particle.CLOUD, p.getLocation(), 20, 0.3, 0.15, 0.3, 0.05);
                w.playSound(mat, "entity.ender_dragon.flap", 0.7f, 1.5f);
            }
            case HOI_XUAN -> {
                double max = pl.mauToiDa(p);
                p.setHealth(Math.min(max, p.getHealth() + max * (0.2 + 0.03 * cap)));
                w.spawnParticle(Particle.HEART, p.getLocation().add(0, 1.5, 0), 8, 0.5, 0.4, 0.5, 0);
                HieuUng.vongXoan(p.getLocation(), "HAPPY_VILLAGER", 1.1, 16, 1.8);
                w.playSound(mat, "entity.player.levelup", 0.7f, 1.6f);
            }
            case KIM_CANG -> {
                n.hoTheDen = gio + 8000L + cap * 400L;
                n.hoTheGiam = Math.min(0.65, 0.2 + 0.03 * cap);
                w.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 40, 0.6, 0.9, 0.6, 0.01);
                HieuUng.vongXoan(p.getLocation(), "WAX_ON", 1.2, 20, 2.0);
                w.playSound(mat, "block.anvil.land", 0.5f, 1.4f);
            }
            case NGU_KIEM -> {
                RayTraceResult r = w.rayTraceBlocks(mat, huong, 20, FluidCollisionMode.NEVER, true);
                double xa = r == null ? 20 : r.getHitPosition().distance(mat.toVector());
                ve(mat, mat.clone().add(huong.clone().multiply(xa)), Particle.CRIT, 0.4);
                ve(mat, mat.clone().add(huong.clone().multiply(xa)), Particle.END_ROD, 0.8);
                for (Entity e : w.getNearbyEntities(p.getLocation(), xa + 2, xa + 2, xa + 2)) {
                    if (trung(p, e) && e.getBoundingBox().expand(0.7).rayTrace(mat.toVector(), huong, xa) != null) {
                        danh(p, (LivingEntity) e, luc);
                    }
                }
                w.playSound(mat, "item.trident.throw", 1.0f, 1.3f);
            }
            case LOI_DINH -> {
                RayTraceResult r = w.rayTrace(mat, huong, 30, FluidCollisionMode.NEVER, true, 0.6, e -> trung(p, e));
                Location l = r == null ? mat.clone().add(huong.clone().multiply(30)) : r.getHitPosition().toLocation(w);
                w.strikeLightningEffect(l);
                HieuUng.vongXoan(l, "ELECTRIC_SPARK", 2.5, 24, 0.6);
                for (Entity e : w.getNearbyEntities(l, 5, 5, 5)) {
                    if (trung(p, e)) danh(p, (LivingEntity) e, luc);
                }
            }
        }
        n.linhLuc = Math.max(0, n.linhLuc - llCan);
        if (!n.boHoiChieu) n.hoiChieu.put(k, gio + Math.round(k.hoiChieu(cap) * 1000.0));
        pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
        String dong = "&b✦ " + k.ten + " (Cấp " + cap + ") &7| -" + T.so(llCan) + " linh lực" + phanTram;
        if (cb != null) {
            n.chuoiChieu.clear();
            if (cb == ComboKyNang.KIM_THAN_TRUONG_XUAN) {
                double max = pl.mauToiDa(p), ll = pl.luat.chiSoTong(p, n).linhLuc();
                p.setHealth(Math.min(max, p.getHealth() + max * 0.15)); n.linhLuc = Math.min(ll, n.linhLuc + ll * 0.10);
            }
            dong = "&6&l⚡ LIÊN CHIÊU: " + cb.ten + (cb.nhan > 1 ? " &ex" + String.format(java.util.Locale.US, "%.2f", cb.nhan) : "");
            HieuUng.vongXoan(p.getLocation(), "ELECTRIC_SPARK", 1.3, 24, 2.0);
            HieuUng.hat(p.getLocation().add(0, 1.1, 0), "TOTEM_OF_UNDYING", 14, 0.4, 0.5, 0.4, 0.1);
            w.playSound(p.getLocation(), "entity.player.attack.crit", 1f, 0.8f);
        } else {
            n.chuoiChieu.add(k); if (n.chuoiChieu.size() > 3) n.chuoiChieu.remove(0);
            n.chuoiLuc = gio;
            String tiep = ComboKyNang.goiY(n);
            if (!tiep.isEmpty()) dong += " &8| &6Liên chiêu → &e" + tiep;
        }
        // Ngự Kiếm Thuật: xuất chiêu xong kiếm hạ xuống dưới chân, đạp kiếm phi hành
        if (k == KyNang.NGU_KIEM && !pl.phiHanh.dangBay(p.getUniqueId()) && pl.getConfig().getBoolean("phi-hanh.ngu-kiem.bay-sau-khi-thi-trien", true)) {
            String loi = pl.phiHanh.batDauNguKiem(p, n);
            if (loi != null) dong += " &8| " + loi;
        }
        pl.thanhNho(p, dong);
    }

    private static boolean trong(Location l) {
        return !l.getBlock().getType().isSolid() && !l.clone().add(0, 1, 0).getBlock().getType().isSolid();
    }

    /** Quả hỏa cầu thuần hình ảnh bay từ mắt tới điểm raytrace: không va chạm, không gây cháy, không phá block. */
    private void banHoaCau(Location mat, Location cuoi) {
        Vector duong = cuoi.toVector().subtract(mat.toVector());
        double xa = duong.length();
        if (xa < 1.2) { noHoaCau(cuoi); return; }
        Vector huong = duong.multiply(1 / xa);
        Location dau = mat.clone().add(huong.clone().multiply(0.8));
        dau.setYaw(0); dau.setPitch(0);
        ItemDisplay cau;
        try {
            cau = mat.getWorld().spawn(dau, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(Material.FIRE_CHARGE));
                d.setBillboard(Display.Billboard.CENTER);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.1f, 1.1f, 1.1f), new Quaternionf()));
                d.setTeleportDuration(1);
            });
        } catch (RuntimeException | LinkageError e) { // plugin khác chặn spawn hoặc server không hỗ trợ: vẽ hạt thay thế
            ve(mat, cuoi, Particle.FLAME, 0.45);
            noHoaCau(cuoi);
            return;
        }
        hoaCau.add(cau);
        new BukkitRunnable() {
            double di = 0.8;
            @Override public void run() {
                if (!cau.isValid()) { hoaCau.remove(cau); cancel(); return; }
                double truoc = di;
                di = Math.min(xa, di + 1.8);
                for (double i = truoc; i < di; i += 0.45) {
                    Location l = mat.clone().add(huong.clone().multiply(i));
                    HieuUng.hat(l, "FLAME", 2, 0.07, 0.07, 0.07, 0.01);
                    HieuUng.hat(l, "SMOKE", 1, 0.05, 0.05, 0.05, 0.01);
                }
                Location toi = mat.clone().add(huong.clone().multiply(di));
                toi.setYaw(0); toi.setPitch(0);
                HieuUng.hat(toi, "LAVA", 1, 0, 0, 0, 0);
                if (di >= xa) {
                    noHoaCau(cuoi);
                    hoaCau.remove(cau); cau.remove(); cancel();
                } else cau.teleport(toi);
            }
        }.runTaskTimer(pl, 1, 1);
    }

    private static void noHoaCau(Location l) {
        HieuUng.hat(l, "FLAME", 24, 0.45, 0.45, 0.45, 0.06);
        HieuUng.hat(l, "LAVA", 6, 0.3, 0.3, 0.3, 0);
        HieuUng.hat(l, "LARGE_SMOKE", 8, 0.3, 0.3, 0.3, 0.02);
        l.getWorld().playSound(l, "entity.generic.explode", 0.5f, 1.6f);
    }

    void xoaHoaCau() { hoaCau.forEach(Entity::remove); hoaCau.clear(); }

    /** Đổi sang kỹ năng đã học kế tiếp (Shift + Q) để nối liên chiêu nhanh. */
    void doiChieu(Player p, NguoiChoi n) {
        KyNang[] v = KyNang.values(); int i = n.chon.ordinal();
        for (int b = 1; b <= v.length; b++) {
            KyNang k = v[(i + b) % v.length];
            if (n.kyNang.containsKey(k)) { n.chon = k; break; }
        }
        pl.thanhNho(p, "&7Đã chọn: &b" + n.chon.ten + " &8(Shift+F thi triển)");
        p.playSound(p.getLocation(), "ui.button.click", 0.4f, 1.6f);
    }

    /** Kẻ địch hợp lệ quanh một điểm, gần trước, không xuyên tường. */
    java.util.List<LivingEntity> quanh(Player p, Location l, double r, java.util.function.Predicate<LivingEntity> loc) {
        java.util.List<LivingEntity> kq = new java.util.ArrayList<>();
        for (Entity e : l.getWorld().getNearbyEntities(l, r, r, r))
            if (trung(p, e) && e.getLocation().distanceSquared(l) <= r * r && p.hasLineOfSight(e) && (loc == null || loc.test((LivingEntity) e))) kq.add((LivingEntity) e);
        kq.sort(java.util.Comparator.comparingDouble(e -> e.getLocation().distanceSquared(l)));
        return kq;
    }

    boolean trung(Player p, Entity e) {
        if (!(e instanceof LivingEntity) || e.equals(p) || e instanceof ArmorStand || e.isDead()) return false;
        if (e instanceof Tameable t && p.equals(t.getOwner())) return false;
        if (e instanceof Player q && (q.getGameMode() == GameMode.CREATIVE || q.getGameMode() == GameMode.SPECTATOR)) return false;
        if (e instanceof Player && !e.getWorld().getPVP()) return false; // sát thương không kèm người đánh nên phải tự tôn trọng cờ PvP
        if (pl.khongGian.trongVungBaoVe(e.getLocation())) return false;
        if (pl.khongGian.idNpc(e) != null || pl.npc.laNpc(e)) return false;
        return true;
    }

    boolean danh(Player p, LivingEntity e, double x) {
        boolean safeAc = pl.getConfig().getBoolean("ky-nang.chong-anticheat", true);
        double truoc = e.getHealth();
        dangDanh = true;
        try {
            if (safeAc) {
                // Ghi nhận người thi triển để SuKien.giet() vẫn tính drop/XP/Ma Tu nhưng tránh melee Reach flag
                e.setMetadata(META_CASTER, new FixedMetadataValue(pl, p.getUniqueId().toString()));
                e.setMetadata(META_TIME, new FixedMetadataValue(pl, System.currentTimeMillis()));
                e.damage(x);
            } else {
                e.damage(x, p);
            }
        } finally {
            dangDanh = false;
        }
        return e.getHealth() < truoc;
    }

    static void ve(Location a, Location b, Particle pt, double buoc) {
        Vector v = b.toVector().subtract(a.toVector());
        double d = v.length();
        if (d < 0.1) return;
        v.normalize();
        for (double i = 0.6; i < d; i += buoc) {
            a.getWorld().spawnParticle(pt, a.clone().add(v.clone().multiply(i)), 1, 0, 0, 0, 0);
        }
    }
}
