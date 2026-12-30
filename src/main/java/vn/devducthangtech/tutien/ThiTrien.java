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
import java.util.*;

/**
 * Thi triển kỹ năng tối ưu chống Anticheat (GrimAC, Vulcan, Matrix, Spartan, Paper).
 * - Đã xóa toàn bộ CD kỹ năng (mặc định).
 * - Tu vi càng cao, pháp thuật nhỏ càng ít tiêu hao linh lực.
 * - Cơ chế khóa chiêu (khoaChieu) cho chiêu dùng lâu & công tắc bật/tắt (ấn 2 lần để hủy/ngắt).
 * - Ngự Phong: công tắc bật/tắt.
 * - Hô Phong Hoán Vũ: công tắc gọi mưa (20s đầu hóa vũ -20 LL/s, sau 20s hoàn thành -40 LL/s).
 * - Thủy Long Quấn: chỉ Luyện Khí + phải kích hoạt Hô Phong Hoán Vũ trước.
 */
final class ThiTrien {
    static final String META_CASTER = "tt_last_caster";
    static final String META_TIME = "tt_last_caster_time";

    static final class HoPhongState {
        final String worldName;
        final boolean wasStorm;
        final long startMs;
        boolean hoanThanh;
        HoPhongState(String worldName, boolean wasStorm, long startMs) {
            this.worldName = worldName;
            this.wasStorm = wasStorm;
            this.startMs = startMs;
        }
    }

    private final TuTienPlugin pl;
    boolean dangDanh;
    private final Set<ItemDisplay> hoaCau = new HashSet<>();
    final Map<UUID, Long> nguPhongBat = new HashMap<>();
    final Map<UUID, HoPhongState> hoPhongBat = new HashMap<>();
    final Map<UUID, KyNang> khoaChieu = new HashMap<>();
    private final Map<UUID, BukkitRunnable> tacVuDaiKi = new HashMap<>();

    ThiTrien(TuTienPlugin pl) { this.pl = pl; }

    boolean dangHoPhong(UUID id) { return hoPhongBat.containsKey(id); }
    boolean dangNguPhong(UUID id) { return nguPhongBat.containsKey(id); }
    boolean dangKhoaChieu(UUID id, KyNang k) { return khoaChieu.get(id) == k; }

    void huyNguPhong(Player p, String lyDo) {
        if (p == null) return;
        if (nguPhongBat.remove(p.getUniqueId()) != null) {
            p.removePotionEffect(PotionEffectType.SPEED);
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            if (lyDo != null) pl.thanhNho(p, lyDo);
        }
    }

    void huyHoPhong(Player p, String thongBaoChat) {
        if (p == null) return;
        HoPhongState st = hoPhongBat.remove(p.getUniqueId());
        if (st == null) return;
        World w = Bukkit.getWorld(st.worldName);
        if (w != null) {
            boolean conNguoiKhac = hoPhongBat.values().stream().anyMatch(x -> x.worldName.equals(st.worldName));
            if (!conNguoiKhac) {
                w.setStorm(st.wasStorm);
                if (!st.wasStorm) w.setThundering(false);
            }
        }
        if (thongBaoChat != null) {
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + thongBaoChat));
        }
    }

    void huyTatCa(Player p) {
        if (p == null) return;
        UUID id = p.getUniqueId();
        huyNguPhong(p, null);
        huyHoPhong(p, null);
        BukkitRunnable task = tacVuDaiKi.remove(id);
        if (task != null) task.cancel();
        khoaChieu.remove(id);
    }

    void huyHetServer() {
        for (UUID id : new ArrayList<>(hoPhongBat.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) huyHoPhong(p, null);
            else hoPhongBat.remove(id);
        }
        nguPhongBat.clear();
        khoaChieu.clear();
        for (BukkitRunnable r : tacVuDaiKi.values()) r.cancel();
        tacVuDaiKi.clear();
        xoaHoaCau();
    }

    /** Vòng lặp mỗi giây duy trì các chiêu công tắc dài kì (Ngự Phong, Hô Phong Hoán Vũ). */
    void giay() {
        long now = System.currentTimeMillis();
        // 1. Duy trì Ngự Phong (công tắc bật/tắt)
        for (UUID id : new ArrayList<>(nguPhongBat.keySet())) {
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                nguPhongBat.remove(id);
                continue;
            }
            if (pl.tuLuyen.ds.containsKey(id) || pl.doKiep.dang(p)) {
                huyNguPhong(p, "&eĐã tự tắt Ngự Phong Thuật.");
                continue;
            }
            int cap = n.kyNang.getOrDefault(KyNang.NGU_PHONG, 1);
            double giam = KyNang.NGU_PHONG.heSoGiamTuVi(n.canhGioi, n.tang);
            double llGiay = Math.max(1.0, Math.round(8.0 * Math.max(0.70, 1.0 - 0.03 * (cap - 1)) * giam));
            if (n.linhLuc < llGiay) {
                huyNguPhong(p, "&cHết linh lực, đã tắt Ngự Phong Thuật!");
                T.gui(p, "&cHết linh lực, Ngự Phong Thuật tự động tắt!");
                continue;
            }
            n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, Math.min(2, 1 + cap / 4), false, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
            HieuUng.nguPhongAura(p);
            pl.thanhNho(p, "&b✦ Ngự Phong [BẬT] &7| -" + T.so(llGiay) + " LL/s &8(Ấn lần 2 để tắt)");
        }

        // 2. Duy trì Hô Phong Hoán Vũ (20s đầu hóa vũ -20 LL/s, sau 20s hoàn thành -40 LL/s)
        for (UUID id : new ArrayList<>(hoPhongBat.keySet())) {
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            HoPhongState st = hoPhongBat.get(id);
            if (p == null || !p.isOnline() || n == null || p.isDead() || st == null) {
                if (p != null) huyHoPhong(p, null);
                else hoPhongBat.remove(id);
                continue;
            }
            long giayDaChay = (now - st.startMs) / 1000L;
            if (!st.hoanThanh && giayDaChay >= 20) {
                st.hoanThanh = true;
                World w = Bukkit.getWorld(st.worldName);
                if (w != null) {
                    w.setStorm(true);
                    w.setThundering(true);
                    w.setWeatherDuration(12000);
                }
                Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&3&l✦ Hô Phong Hoán Vũ hoàn thành! &f" + p.getName()
                        + " &bđã tụ mây gọi mưa! Tiêu hao linh lực x2/s. &7(Mở khóa Thủy Long Quấn)"));
                HieuUng.vongXoan(p.getLocation(), "SPLASH", 3.5, 36, 3.0);
                p.getWorld().playSound(p.getLocation(), "entity.lightning_bolt.thunder", 0.7f, 0.9f);
            }
            int cap = n.kyNang.getOrDefault(KyNang.HO_PHONG_HOAN_VU, 1);
            double giam = KyNang.HO_PHONG_HOAN_VU.heSoGiamTuVi(n.canhGioi, n.tang);
            double baseDrain = st.hoanThanh ? 40.0 : 20.0;
            double llGiay = Math.max(2.0, Math.round(baseDrain * Math.max(0.70, 1.0 - 0.03 * (cap - 1)) * giam));
            if (n.linhLuc < llGiay) {
                huyHoPhong(p, "&e✦ &f" + p.getName() + " &ccạn linh lực, &bHô Phong Hoán Vũ &ctự động giải trừ!");
                T.gui(p, "&cHết linh lực! Hô Phong Hoán Vũ đã hủy.");
                continue;
            }
            n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            HieuUng.hoPhongHoanVu(p.getLocation(), st.hoanThanh);
            if (!st.hoanThanh) {
                pl.thanhNho(p, "&b✦ Hô Phong Hoán Vũ [Hóa vũ: " + (20 - giayDaChay) + "s] &7| -" + T.so(llGiay) + " LL/s &8(Ấn lần 2 để hủy)");
            } else {
                pl.thanhNho(p, "&3&l✦ Hô Phong Hoán Vũ [HOÀN THÀNH] &7| -" + T.so(llGiay) + " LL/s (x2) &8(Ấn lần 2 để hủy)");
            }
        }
    }

    void dung(Player p, KyNang k) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        Integer cap = n.kyNang.get(k);
        if (k == KyNang.TU_BAO && cap == null) {
            n.kyNang.put(KyNang.TU_BAO, 1);
            cap = 1;
        }
        if (cap == null) { T.gui(p, "&cChưa lĩnh ngộ " + k.ten + "."); return; }

        // Công tắc / Chiêu dài kì: ấn lần 2 để ngắt/tắt ngay lập tức (không cần kiểm tra linh lực hay CD)
        if (k == KyNang.NGU_PHONG && dangNguPhong(p.getUniqueId())) {
            huyNguPhong(p, "&e✦ Đã tắt Ngự Phong Thuật.");
            T.gui(p, "&eĐã tắt &fNgự Phong Thuật&e.");
            return;
        }
        if (k == KyNang.HO_PHONG_HOAN_VU && dangHoPhong(p.getUniqueId())) {
            huyHoPhong(p, "&e✦ &f" + p.getName() + " &eđã thu hồi pháp thuật &bHô Phong Hoán Vũ&e, mây mưa dần tan.");
            T.gui(p, "&eĐã hủy &bHô Phong Hoán Vũ&e.");
            return;
        }
        if (k == KyNang.THUY_LONG_QUAN && dangKhoaChieu(p.getUniqueId(), KyNang.THUY_LONG_QUAN)) {
            BukkitRunnable task = tacVuDaiKi.remove(p.getUniqueId());
            if (task != null) task.cancel();
            khoaChieu.remove(p.getUniqueId());
            T.gui(p, "&eĐã ngắt &bThủy Long Quấn&e.");
            return;
        }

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
        // Điều kiện đặc biệt cho Thủy Long Quấn: chỉ Luyện Khí + phải kích hoạt Hô Phong Hoán Vũ trước
        if (k == KyNang.THUY_LONG_QUAN) {
            if (n.canhGioi != 1) {
                T.gui(p, "&cThủy Long Quấn chỉ dành riêng cho tu sĩ &aLuyện Khí&c!");
                return;
            }
            if (!dangHoPhong(p.getUniqueId())) {
                T.gui(p, "&cPhải kích hoạt &bHô Phong Hoán Vũ &cgọi mưa trước mới dùng được Thủy Long Quấn!");
                return;
            }
        }
        // Khóa chiêu cho chiêu dùng lâu khác đang chạy
        KyNang dangKhoa = khoaChieu.get(p.getUniqueId());
        if (dangKhoa != null && dangKhoa != k) {
            pl.thanhNho(p, "&cĐang thi triển &f" + dangKhoa.ten + "&c, không thể xuất chiêu dài kì khác!");
            return;
        }

        boolean xoaCd = pl.getConfig().getBoolean("ky-nang.xoa-het-cd", true);
        long gio = System.currentTimeMillis();
        if (!xoaCd) {
            long het = n.hoiChieu.getOrDefault(k, 0L);
            if (!n.boHoiChieu && het > gio) { pl.thanhNho(p, "&c" + k.ten + " còn " + T.so((het - gio) / 1000.0) + "s"); return; }
        }
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llCan = k.tieuHao(cap, n.canhGioi, n.tang, maxLl, pl.getConfig());
        String phanTram = llCan > k.linhLuc(cap) ? " (" + Math.round(llCan * 100 / Math.max(1, maxLl)) + "% tối đa)" : "";
        if (llCan > 0 && n.linhLuc < llCan) { pl.thanhNho(p, "&cThiếu linh lực: " + T.so(n.linhLuc) + "/" + T.so(llCan) + phanTram); return; }
        if ((k == KyNang.LANG_BA || k == KyNang.NGU_PHONG) && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển thân pháp khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        boolean safeAc = pl.getConfig().getBoolean("ky-nang.chong-anticheat", true);
        if (gio - n.chuoiLuc > pl.getConfig().getLong("combo.cua-so-giay", 6) * 1000) n.chuoiChieu.clear();
        ComboKyNang cb = pl.getConfig().getBoolean("combo.bat", true) ? ComboKyNang.khop(n.chuoiChieu, k) : null;
        double luc = k.goc * KyNang.nhan(cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId()) * (cb == null ? 1 : cb.nhan);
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
                if (!pl.phiHanh.batDauNguKhi(p, n, llCan, maxLl)) return;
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
                // Đã chuyển sang loại CÔNG TẮC BẬT/TẮT (ấn lần 1 bật, ấn lần 2 tắt)
                nguPhongBat.put(p.getUniqueId(), gio);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, Math.min(2, 1 + cap / 4), false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, false, false, false));
                w.spawnParticle(Particle.CLOUD, p.getLocation(), 24, 0.5, 0.25, 0.5, 0.06);
                w.playSound(mat, "entity.ender_dragon.flap", 0.75f, 1.4f);
                T.gui(p, "&b✦ Đã bật &fNgự Phong Thuật &7(Ấn lần 2 để tắt).");
            }
            case HO_PHONG_HOAN_VU -> {
                boolean wasStorm = w.hasStorm();
                hoPhongBat.put(p.getUniqueId(), new HoPhongState(w.getName(), wasStorm, gio));
                w.setStorm(true);
                w.setWeatherDuration(6000);
                w.spawnParticle(Particle.CLOUD, p.getLocation().add(0, 3, 0), 30, 3.0, 0.5, 3.0, 0.05);
                w.playSound(mat, "weather.rain", 0.8f, 0.85f);
                Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&b&l✦ Hô Phong Hoán Vũ! &f" + p.getName()
                        + " &bđang thi pháp gọi mưa (20s đầu hóa vũ -20 LL/s, sau 20s hoàn thành -40 LL/s). &7Ấn lại để hủy!"));
            }
            case THUY_LONG_QUAN -> {
                RayTraceResult r = w.rayTrace(mat, huong, 35, FluidCollisionMode.NEVER, true, 0.8, e -> trung(p, e));
                Location target = r == null ? mat.clone().add(huong.clone().multiply(35)) : r.getHitPosition().toLocation(w);
                thiTrienThuyLongQuan(p, target, luc, cap);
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
                if (!pl.phiHanh.dangBay(p.getUniqueId()) && pl.getConfig().getBoolean("phi-hanh.ngu-kiem.bay-sau-khi-thi-trien", true)) {
                    String loiBay = pl.phiHanh.batDauNguKiem(p, n);
                    if (loiBay != null) {
                        T.gui(p, loiBay);
                        return;
                    }
                }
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
            case TU_BAO -> {
                double maxHp = pl.mauToiDa(p);
                double banKinh = Math.min(36.0, 12.0 + Math.max(0, n.canhGioi - 1) * 4.5 + Math.max(0, n.tang - 1) * 0.45);
                double stCoBan = pl.luat.chiSoTong(p, n).satThuong() * 20.0 + n.canhGioi * 35.0 + n.tang * 8.0;
                double stMax = stCoBan * 3.0 * (1.0 + 0.10 * (cap - 1));
                Location tamNo = p.getLocation();
                boolean phaBlock = pl.getConfig().getBoolean("tu-bao.pha-block", false);
                if (phaBlock) {
                    w.createExplosion(tamNo, (float) Math.min(18.0, banKinh * 0.5), false, true, p);
                } else {
                    w.createExplosion(tamNo, 0.0f, false, false, p);
                }
                HieuUng.hat(tamNo.clone().add(0, 1.0, 0), "EXPLOSION_HUGE", 4, banKinh * 0.2, 1.2, banKinh * 0.2, 0.0);
                HieuUng.hat(tamNo.clone().add(0, 1.0, 0), "EXPLOSION_EMITTER", 3, banKinh * 0.15, 1.0, banKinh * 0.15, 0.0);
                HieuUng.hat(tamNo.clone().add(0, 1.0, 0), "FLAME", 120, banKinh * 0.35, 1.5, banKinh * 0.35, 0.25);
                HieuUng.hat(tamNo.clone().add(0, 1.0, 0), "LAVA", 45, banKinh * 0.3, 1.2, banKinh * 0.3, 0.1);
                HieuUng.hat(tamNo.clone().add(0, 1.0, 0), "LARGE_SMOKE", 80, banKinh * 0.35, 1.5, banKinh * 0.35, 0.1);
                HieuUng.vongXoan(tamNo.clone().add(0, 0.3, 0), "FLAME", banKinh * 0.5, 48, 0.2);
                HieuUng.vongXoan(tamNo.clone().add(0, 0.5, 0), "END_ROD", banKinh * 0.8, 60, 0.2);
                w.playSound(tamNo, "entity.generic.explode", 2.0f, 0.5f);
                w.playSound(tamNo, "entity.wither.spawn", 1.5f, 0.6f);
                int hitCount = 0;
                for (Entity e : w.getNearbyEntities(tamNo, banKinh, banKinh, banKinh)) {
                    if (trung(p, e) && e instanceof LivingEntity le) {
                        double d = e.getLocation().distance(tamNo);
                        if (d <= banKinh) {
                            double falloff = Math.max(0.35, 1.0 - 0.65 * (d / banKinh));
                            danh(p, le, stMax * falloff);
                            Vector day = e.getLocation().toVector().subtract(tamNo.toVector());
                            if (day.lengthSquared() < 0.01) day = new Vector(0, 1, 0);
                            day.normalize().multiply(2.2 * falloff).setY(Math.max(0.45, 0.9 * falloff));
                            le.setVelocity(day);
                            hitCount++;
                        }
                    }
                }
                Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&4&l💥 TỰ BẠO! &f" + p.getName() + " &c(" + pl.luat.tag(n)
                        + "&c) đã dẫn bạo toàn thân! &7Bán kính: &e" + T.so(banKinh) + "m &7| Sát thương: &c" + T.so(stMax)
                        + " (300%) &7| Trúng: &f" + hitCount));
                n.linhLuc = 0;
                p.setHealth(Math.min(maxHp, p.getHealth()));
                p.setHealth(0);
                return;
            }
        }
        n.linhLuc = Math.max(0, n.linhLuc - llCan);
        if (!xoaCd && !n.boHoiChieu) n.hoiChieu.put(k, gio + Math.round(k.hoiChieu(cap) * 1000.0));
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
        pl.thanhNho(p, dong);
    }

    /** Thủy Long Quấn: gom thủy trong phạm vi 100 khối thành cột nước khổng lồ trên trời đập xuống. */
    private void thiTrienThuyLongQuan(Player p, Location target, double luc, int cap) {
        UUID id = p.getUniqueId();
        World w = target.getWorld();
        if (w == null) return;
        khoaChieu.put(id, KyNang.THUY_LONG_QUAN);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&9&l✦ THỦY LONG QUẤN! &f" + p.getName()
                + " &bcắt đứt thủy mạch trong phạm vi 100 khối, ngưng tụ cột nước giáng xuống!"));
        w.playSound(target, "entity.elder_guardian.curse", 0.9f, 0.8f);

        BukkitRunnable task = new BukkitRunnable() {
            int tick = 0;
            @Override public void run() {
                if (!p.isOnline() || p.isDead()) {
                    khoaChieu.remove(id);
                    tacVuDaiKi.remove(id);
                    cancel();
                    return;
                }
                tick += 2;
                if (tick <= 26) {
                    // Giai đoạn 1: rút thủy từ 100 khối xung quanh xoáy tụ lên đỉnh cột nước
                    HieuUng.thuyLongQuan(target, 1, tick / 26.0);
                } else if (tick <= 42) {
                    // Giai đoạn 2: cột nước / thủy long từ trên trời giáng mạnh xuống mặt đất!
                    HieuUng.thuyLongQuan(target, 2, (tick - 26) / 16.0);
                } else {
                    // Giai đoạn 3: va chạm diện rộng, gây sát thương lớn + khóa chân (quấn)
                    HieuUng.thuyLongQuan(target, 3, 1.0);
                    w.playSound(target, "entity.generic.explode", 1.1f, 0.6f);
                    for (Entity e : w.getNearbyEntities(target, 7.5, 7.5, 7.5)) {
                        if (trung(p, e) && e instanceof LivingEntity le) {
                            danh(p, le, luc);
                            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 100 + cap * 10, 2, false, true, true));
                        }
                    }
                    khoaChieu.remove(id);
                    tacVuDaiKi.remove(id);
                    cancel();
                }
            }
        };
        tacVuDaiKi.put(id, task);
        task.runTaskTimer(pl, 0L, 2L);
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
