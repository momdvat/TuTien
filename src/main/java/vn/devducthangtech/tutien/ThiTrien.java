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
    /** Người đang gây sát thương bằng chiêu (sát thương không kèm nguồn nên nơi khác hỏi ở đây). */
    Player nguoiDanh;
    String heCanh;
    private record HeCuoi(String he, long den) {}
    private final Map<UUID, HeCuoi> heCuoi = new HashMap<>();
    static String heCua(KyNang k) {
        if (k == KyNang.LOI_DINH || k.bo == BoCongPhap.LOI) return "LOI";
        if (k == KyNang.HOA_CAU || k == KyNang.HOA_XA_VU || k == KyNang.LIET_HOA_PHAN_THIEN || k.bo == BoCongPhap.PHUONG) return "HOA";
        if (k.bo == BoCongPhap.PHAT) return "PHAT"; return k.bo == null ? "" : PhePhai.cua(k.bo) == PhePhai.TA_DAO ? "TA" : k.bo == BoCongPhap.DAO ? "CHINH" : "";
    }
    /** Hệ của chiêu vừa dùng, giữ 4 giây cho đạn và nhịp sau: LOI, HOA, PHAT hoặc rỗng. */
    void ghiHe(Player p, String he) { heCuoi.put(p.getUniqueId(), new HeCuoi(he, System.currentTimeMillis() + 4000)); }
    String heDang(Player p) {
        if (heCanh != null) return heCanh;
        HeCuoi h = p == null ? null : heCuoi.get(p.getUniqueId()); return h == null || h.den < System.currentTimeMillis() ? "" : h.he;
    }
    private final Set<ItemDisplay> hoaCau = new HashSet<>();
    final Map<UUID, Long> nguPhongBat = new HashMap<>();
    final Map<UUID, HoPhongState> hoPhongBat = new HashMap<>();
    final Map<UUID, KyNang> khoaChieu = new HashMap<>();
    private final Map<UUID, BukkitRunnable> tacVuDaiKi = new HashMap<>();

    ThiTrien(TuTienPlugin pl) { this.pl = pl; }

    boolean dangHoPhong(UUID id) { return hoPhongBat.containsKey(id); }
    boolean dangNguPhong(UUID id) { return nguPhongBat.containsKey(id); }
    boolean dangKhoaChieu(UUID id, KyNang k) { return khoaChieu.get(id) == k; }

    /** Kiểm tra trạng thái BẬT/TẮT của kỹ năng thuộc nhóm công tắc. */
    boolean dangBatCongTac(Player p, KyNang k) {
        if (p == null || k == null || !k.laCongTac()) return false;
        UUID id = p.getUniqueId();
        return switch (k) {
            case NGU_PHONG -> dangNguPhong(id);
            case HO_PHONG_HOAN_VU -> dangHoPhong(id);
            case DON_QUANG -> pl.donQuang.dangBay(id);
            case KK_TRU_TIEN -> pl.truTien.dangBat(id);
            case NGU_KHI -> {
                PhiHanh.TrangThai st = pl.phiHanh.ds.get(id);
                yield st != null && st.loai == PhiHanh.Loai.NGU_KHI;
            }
            case NGU_KIEM -> {
                PhiHanh.TrangThai st = pl.phiHanh.ds.get(id);
                yield st != null && st.loai == PhiHanh.Loai.NGU_KIEM;
            }
            default -> false;
        };
    }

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
        khoaChieu.remove(id); heCuoi.remove(id);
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
            double maxLl = pl.luat.chiSoTong(p, n).linhLuc(), llGiay = Luat.tonDiem(8.0 * Math.max(0.70, 1.0 - 0.03 * (cap - 1)), 1, n.canhGioi, maxLl);
            if (n.linhLuc < llGiay) {
                huyNguPhong(p, "&cHết linh lực, đã tắt Ngự Phong Thuật!");
                T.gui(p, "&cHết linh lực, Ngự Phong Thuật tự động tắt!");
                continue;
            }
            n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, Math.min(2, 1 + cap / 4), false, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
            HieuUng.nguPhongAura(p);
            pl.thanhNho(p, "&b✦ Ngự Phong [BẬT] &7| " + Luat.truLl(llGiay, maxLl) + "/s &8(Ấn lần 2 để tắt)");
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
            double maxLl = pl.luat.chiSoTong(p, n).linhLuc(), llGiay = Luat.tonDiem((st.hoanThanh ? 14.0 : 7.0) * Math.max(0.70, 1.0 - 0.03 * (cap - 1)), 1, n.canhGioi, maxLl);
            if (n.linhLuc < llGiay) {
                huyHoPhong(p, "&e✦ &f" + p.getName() + " &ccạn linh lực, &bHô Phong Hoán Vũ &ctự động giải trừ!");
                T.gui(p, "&cHết linh lực! Hô Phong Hoán Vũ đã hủy.");
                continue;
            }
            n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            HieuUng.hoPhongHoanVu(p.getLocation(), st.hoanThanh);
            if (!st.hoanThanh) {
                pl.thanhNho(p, "&b✦ Hô Phong Hoán Vũ [Hóa vũ: " + (20 - giayDaChay) + "s] &7| " + Luat.truLl(llGiay, maxLl) + "/s &8(Ấn lần 2 để hủy)");
            } else {
                pl.thanhNho(p, "&3&l✦ Hô Phong Hoán Vũ [HOÀN THÀNH] &7| " + Luat.truLl(llGiay, maxLl) + "/s (x2) &8(Ấn lần 2 để hủy)");
            }
        }
    }

    void dung(Player p, KyNang k) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        if (k == KyNang.KK_TRU_TIEN && pl.truTien.dangBat(p.getUniqueId())) { pl.truTien.thu(p, "&eĐã thu &fTru Tiên Kiếm Trận&e, tứ kiếm rút về trời."); return; } // thu trận luôn được, kể cả khi đã cất kiếm hay bị câm lặng
        if (n.camLangDen > System.currentTimeMillis()) { pl.thanhNho(p, "&5Bị sóng âm chấn hồn, chưa thể vận chiêu!"); return; }
        Integer cap = n.kyNang.get(k);
        if (k == KyNang.TU_BAO && cap == null) {
            n.kyNang.put(KyNang.TU_BAO, 1);
            cap = 1;
        }
        if (cap == null) {
            T.gui(p, k.bo != null ? "&cChưa ngộ ra " + k.ten + ". Cần tu &f" + k.bo.ten + "&c, xem &f/congphap&c." : "&cChưa lĩnh ngộ " + k.ten + ".");
            return;
        }
        if (k.bo != null && !k.bo.co(n)) { T.gui(p, "&cKhông còn tu &f" + k.bo.ten + "&c, " + k.ten + " không thể vận chuyển."); return; }
        if (!(k.laCongTac() && dangBatCongTac(p, k)) && pl.batTat.chan(p, n, BatTat.khoa(k))) return;
        if (pl.docQuyen.bamLai(p, k)) return;
        if (pl.phapThuat.canBaKiem(k) && !pl.phapThuat.duKiem(p)) return;

        // === NHÓM 1: KỸ NĂNG CÓ BẬT/TẮT (CÔNG TẮC) ===
        // Ấn lần 2 luôn tắt/thu hồi ngay lập tức (không kiểm tra linh lực, hồi chiêu hay khóa chiêu)
        if (k.laCongTac() && dangBatCongTac(p, k)) {
            switch (k) {
                case NGU_PHONG -> {
                    huyNguPhong(p, "&e✦ Đã tắt Ngự Phong Thuật.");
                    T.gui(p, "&eĐã tắt &fNgự Phong Thuật&e.");
                }
                case HO_PHONG_HOAN_VU -> {
                    huyHoPhong(p, "&e✦ &f" + p.getName() + " &eđã thu hồi pháp thuật &bHô Phong Hoán Vũ&e, mây mưa dần tan.");
                    T.gui(p, "&eĐã hủy &bHô Phong Hoán Vũ&e.");
                }
                case DON_QUANG -> pl.donQuang.tat(p, "&eĐã thu độn quang.", true);
                case NGU_KHI -> pl.phiHanh.tat(p, "&eĐã thu hồi linh khí, hạ cánh an toàn.");
                case NGU_KIEM -> pl.phiHanh.tat(p, "&eĐã thu hồi phi kiếm, hạ cánh an toàn.");
                default -> { }
            }
            return;
        }
        // Ngự Kiếm Thuật khi bật mới bắt buộc phải cầm kiếm trên tay
        if (k == KyNang.NGU_KIEM && !PhiHanh.camKiem(p)) {
            pl.thanhNho(p, "&cNgự Kiếm Thuật bắt buộc phải cầm kiếm trên tay trước khi sử dụng!");
            return;
        }
        // Cho phép ngắt Thủy Long Quấn nếu đang tụ (không phải công tắc dài hạn)
        if (k == KyNang.THUY_LONG_QUAN && dangKhoaChieu(p.getUniqueId(), KyNang.THUY_LONG_QUAN)) {
            BukkitRunnable task = tacVuDaiKi.remove(p.getUniqueId());
            if (task != null) task.cancel();
            khoaChieu.remove(p.getUniqueId());
            T.gui(p, "&eĐã ngắt &bThủy Long Quấn&e.");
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
        // Chỉ chặn trùng chiêu tụ khi cùng nhóm tụ (không để công tắc/chiêu dài chặn các skill dùng ngay khác)
        KyNang dangKhoa = khoaChieu.get(p.getUniqueId());
        if (dangKhoa != null && dangKhoa != k && k == KyNang.THUY_LONG_QUAN) {
            pl.thanhNho(p, "&cĐang thi triển &f" + dangKhoa.ten + "&c, không thể xuất chiêu tụ khác!");
            return;
        }

        boolean xoaCd = pl.getConfig().getBoolean("ky-nang.xoa-het-cd", true);
        long gio = System.currentTimeMillis();
        boolean coCd = !xoaCd || k.luonHoiChieu();
        if (coCd) {
            long het = n.hoiChieu.getOrDefault(k, 0L);
            if (!n.boHoiChieu && het > gio) { pl.thanhNho(p, "&c" + k.ten + " còn " + T.so((het - gio) / 1000.0) + "s"); return; }
        }
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llCan = k.tieuHao(cap, n.canhGioi, n.tang, maxLl, pl.getConfig());
        String phanTram = llCan >= maxLl * 0.005 ? " (" + T.so(llCan * 100 / Math.max(1, maxLl)) + "%)" : "";
        if (llCan > 0 && n.linhLuc < llCan) { pl.thanhNho(p, "&cThiếu linh lực: " + T.soLon(n.linhLuc) + "/" + T.soLon(llCan) + phanTram); return; }
        if ((k == KyNang.LANG_BA || k == KyNang.NGU_PHONG) && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển thân pháp khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        boolean safeAc = pl.getConfig().getBoolean("ky-nang.chong-anticheat", true);
        if (gio - n.chuoiLuc > pl.getConfig().getLong("combo.cua-so-giay", 6) * 1000) n.chuoiChieu.clear();
        ComboKyNang cb = pl.getConfig().getBoolean("combo.bat", true) ? ComboKyNang.khop(n.chuoiChieu, k) : null;
        double luc = k.uyLuc(n.canhGioi, pl.getConfig()) * pl.docQuyen.heSoChieu(p, n, k) * KyNang.nhan(cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId()) * (cb == null ? 1 : cb.nhan);
        ghiHe(p, heCua(k));
        World w = p.getWorld();
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        Location tuDau = p.getLocation(), ngam = pl.phapThuat.ngam(p, 32); double tamP = CanBang.tamPhep(pl, p), hut = Math.min(tamP, 45), buocVe = Math.max(0.45, tamP / 70);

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
            case DON_QUANG -> { if (!pl.donQuang.bat(p, n)) return; }
            case HOA_CAU -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.7, tamP), e -> trung(p, e));
                Location cuoi = r == null ? mat.clone().add(huong.clone().multiply(tamP)) : r.getHitPosition().toLocation(w);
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
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.8, tamP), e -> trung(p, e));
                Location target = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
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
                pl.hieuLuc.hoThe(p, n, "KIM_CANG", "&eKim Cang Hộ Thể", Math.min(0.65, 0.2 + 0.03 * cap), CanBang.baoHo(n, cap), 0xFFD850, "WAX_ON");
                w.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 40, 0.6, 0.9, 0.6, 0.01);
                HieuUng.vongXoan(p.getLocation(), "WAX_ON", 1.2, 20, 2.0);
                w.playSound(mat, "block.anvil.land", 0.5f, 1.4f);
            }
            case NGU_KIEM -> {
                if (n.canhGioi >= 2 && !pl.phiHanh.dangBay(p.getUniqueId()) && pl.getConfig().getBoolean("phi-hanh.ngu-kiem.bay-sau-khi-thi-trien", true)) {
                    String loiBay = pl.phiHanh.batDauNguKiem(p, n);
                    if (loiBay != null) {
                        T.gui(p, loiBay);
                        return;
                    }
                }
                RayTraceResult r = w.rayTraceBlocks(mat, huong, tamP, FluidCollisionMode.NEVER, true);
                double xa = r == null ? tamP : r.getHitPosition().distance(mat.toVector());
                Location cuoiKiem = mat.clone().add(huong.clone().multiply(xa));
                phongVatThe(mat, cuoiKiem, Material.DIAMOND_SWORD, 1.35f, 2.2, "END_ROD", null);
                ve(mat, cuoiKiem, Particle.CRIT, buocVe);
                ve(mat, cuoiKiem, Particle.END_ROD, buocVe * 1.6);
                for (Entity e : w.getNearbyEntities(p.getLocation(), xa + 2, xa + 2, xa + 2)) {
                    if (trung(p, e) && e.getBoundingBox().expand(CanBang.beRong(0.7, xa)).rayTrace(mat.toVector(), huong, xa) != null) {
                        danh(p, (LivingEntity) e, luc);
                    }
                }
                w.playSound(mat, "item.trident.throw", 1.0f, 1.3f);
            }
            case LOI_DINH -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.6, tamP), e -> trung(p, e));
                Location l = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                w.strikeLightningEffect(l);
                HieuUng.vongXoan(l, "ELECTRIC_SPARK", 2.5, 24, 0.6);
                for (Entity e : w.getNearbyEntities(l, 5, 5, 5)) {
                    if (trung(p, e)) danh(p, (LivingEntity) e, luc);
                }
            }
            // === Ngũ Hành Pháp Thuật (Kim - Mộc - Thủy - Hỏa - Thổ) ===
            case KIM_QUANG_KIEM -> {
                Vector phai = new Vector(-huong.getZ(), 0, huong.getX()).normalize();
                if (phai.lengthSquared() < 0.01) phai = new Vector(1, 0, 0);
                w.playSound(mat, "entity.player.attack.crit", 0.9f, 1.6f);
                double[] lech = {-0.75, 0.0, 0.75};
                for (double off : lech) {
                    Location goc = mat.clone().add(phai.clone().multiply(off));
                    Vector dir = huong.clone().add(phai.clone().multiply(off * 0.04)).normalize();
                    RayTraceResult r = w.rayTrace(goc, dir, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.65, tamP), e -> trung(p, e));
                    Location cuoi = r == null ? goc.clone().add(dir.clone().multiply(tamP)) : r.getHitPosition().toLocation(w);
                    phongVatThe(goc, cuoi, Material.GOLDEN_SWORD, 1.25f, 2.1, "CRIT", null);
                    for (double d = 0; d <= goc.distance(cuoi); d += buocVe) {
                        Location pt = goc.clone().add(dir.clone().multiply(d));
                        HieuUng.hatMau(pt, 255, 225, 85, 1.25f, 1, 0.02, 0.02, 0.02);
                        if (((int) (d * 2)) % 3 == 0) HieuUng.hat(pt, "CRIT", 1, 0.05, 0.05, 0.05, 0.02);
                    }
                    if (r != null && r.getHitEntity() instanceof LivingEntity e) {
                        danh(p, e, luc * 0.55);
                        HieuUng.hat(e.getLocation().add(0, 1, 0), "ELECTRIC_SPARK", 10, 0.3, 0.4, 0.3, 0.08);
                    }
                }
            }
            case CANH_KIM_TRAM -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.9, tamP), e -> trung(p, e));
                Location tam = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                phongVatThe(mat, tam, Material.GOLDEN_AXE, 1.8f, 1.9, "SWEEP_ATTACK", () -> HieuUng.chuThapKim(tam, 3.2));
                ve(mat, tam, Particle.SWEEP_ATTACK, 2.2);
                w.playSound(tam, "item.trident.hit", 1.0f, 1.2f);
                for (LivingEntity e : quanh(p, tam, 4.2, null)) {
                    danh(p, e, luc);
                    e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 0, false, false, false));
                }
            }
            case MOC_DANG_TRIEU -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.8, tamP), e -> trung(p, e));
                Location tam = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                phongVatThe(mat, tam, Material.VINE, 1.35f, 1.8, "HAPPY_VILLAGER", null);
                HieuUng.vongTron(tam.clone().add(0, 0.2, 0), "HAPPY_VILLAGER", 4.0, 28);
                HieuUng.vongXoan(tam, "SLIME", 2.0, 24, 2.0);
                w.playSound(tam, "block.grass.break", 1.0f, 0.7f);
                int hit = 0;
                for (LivingEntity e : quanh(p, tam, 4.5, null)) {
                    danh(p, e, luc);
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 80 + cap * 8, 2, false, true, false));
                    e.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60 + cap * 6, 0, false, true, false));
                    HieuUng.hatMau(e.getLocation().add(0, 0.8, 0), 50, 195, 70, 1.5f, 8, 0.35, 0.5, 0.35);
                    hit++;
                }
                if (hit > 0) {
                    double maxHp = pl.mauToiDa(p);
                    p.setHealth(Math.min(maxHp, p.getHealth() + Math.min(maxHp * 0.12, hit * maxHp * 0.03)));
                }
            }
            case THANH_MOC_HOI_SINH -> {
                UUID uid = p.getUniqueId();
                w.playSound(p.getLocation(), "block.amethyst_block.chime", 1.0f, 1.2f);
                // Xua tan hiệu ứng bất lợi nhẹ
                p.removePotionEffect(PotionEffectType.POISON);
                p.removePotionEffect(PotionEffectType.WITHER);
                p.removePotionEffect(PotionEffectType.SLOW);
                p.removePotionEffect(PotionEffectType.WEAKNESS);
                int fCap = cap;
                new org.bukkit.scheduler.BukkitRunnable() {
                    int nhip = 0;
                    @Override public void run() {
                        Player plNow = Bukkit.getPlayer(uid);
                        if (plNow == null || !plNow.isOnline() || plNow.isDead() || nhip >= 10) { cancel(); return; }
                        double maxHp = pl.mauToiDa(plNow);
                        plNow.setHealth(Math.min(maxHp, plNow.getHealth() + maxHp * (0.04 + 0.006 * fCap)));
                        Location loc = plNow.getLocation();
                        HieuUng.vongTron(loc.clone().add(0, 0.15, 0), "HAPPY_VILLAGER", 2.2, 20);
                        HieuUng.hatMau(loc.clone().add(0, 1.0, 0), 80, 235, 115, 1.3f, 8, 0.6, 0.6, 0.6);
                        plNow.playSound(loc, "entity.experience_orb.pickup", 0.5f, 1.5f);
                        nhip++;
                    }
                }.runTaskTimer(pl, 0L, 20L);
            }
            case BANG_TRUI_THUAT -> {
                Vector phai = new Vector(-huong.getZ(), 0, huong.getX()).normalize();
                if (phai.lengthSquared() < 0.01) phai = new Vector(1, 0, 0);
                w.playSound(mat, "block.glass.break", 0.9f, 1.6f);
                for (int i = -2; i <= 2; i++) {
                    Vector dir = huong.clone().add(phai.clone().multiply(i * 0.14)).normalize();
                    RayTraceResult r = w.rayTrace(mat, dir, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.65, tamP), e -> trung(p, e));
                    Location cuoi = r == null ? mat.clone().add(dir.clone().multiply(tamP)) : r.getHitPosition().toLocation(w);
                    phongVatThe(mat, cuoi, Material.PACKED_ICE, 0.95f, 2.0, "SNOWFLAKE", null);
                    for (double d = 0; d <= mat.distance(cuoi); d += buocVe) {
                        Location pt = mat.clone().add(dir.clone().multiply(d));
                        HieuUng.hatMau(pt, 130, 220, 255, 1.25f, 1, 0.04, 0.04, 0.04);
                        HieuUng.hat(pt, "SNOWFLAKE", 1, 0.05, 0.05, 0.05, 0.01);
                    }
                    if (r != null && r.getHitEntity() instanceof LivingEntity e) {
                        danh(p, e, luc * 0.55);
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 70 + cap * 6, 1, false, true, false));
                        e.setFreezeTicks(Math.max(e.getFreezeTicks(), 80));
                    }
                }
            }
            case THUY_MAC_HO_THAN -> {
                pl.hieuLuc.hoThe(p, n, "THUY_MAC", "&9Thủy Mạc Hộ Thân", Math.min(0.55, 0.35 + 0.02 * cap), CanBang.baoHo(n, cap), 0x46AFFF, "SPLASH");
                UUID uid = p.getUniqueId();
                w.playSound(p.getLocation(), "entity.dolphin.splash", 1.0f, 1.2f);
                for (LivingEntity e : quanh(p, p.getLocation(), 4.5, null)) {
                    Vector push = e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0.35).normalize().multiply(0.95);
                    if (!(e instanceof Player)) e.setVelocity(push);
                }
                new org.bukkit.scheduler.BukkitRunnable() {
                    int t = 0;
                    @Override public void run() {
                        Player plNow = Bukkit.getPlayer(uid);
                        if (plNow == null || !plNow.isOnline() || plNow.isDead() || t >= 12) { cancel(); return; }
                        double goc = t * 0.6;
                        Location loc = plNow.getLocation();
                        for (int i = 0; i < 10; i++) {
                            double ang = goc + i * (2 * Math.PI / 10);
                            double y = 0.4 + Math.sin(t * 0.7 + i) * 0.55 + 0.6;
                            Location pt = loc.clone().add(Math.cos(ang) * 1.6, y, Math.sin(ang) * 1.6);
                            HieuUng.hatMau(pt, 70, 175, 255, 1.3f, 1, 0, 0, 0);
                            if (i % 2 == 0) HieuUng.hat(pt, "SPLASH", 1, 0.05, 0.05, 0.05, 0.02);
                        }
                        t++;
                    }
                }.runTaskTimer(pl, 0L, 10L);
            }
            case HOA_XA_VU -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.9, tamP), e -> trung(p, e));
                Location cuoi = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                Vector truc = cuoi.toVector().subtract(mat.toVector());
                double dai = Math.max(1.0, truc.length());
                Vector dir = truc.clone().normalize();
                Vector up = new Vector(0, 1, 0);
                Vector phai = dir.clone().crossProduct(up);
                if (phai.lengthSquared() < 0.01) phai = new Vector(1, 0, 0);
                phai.normalize();
                Vector tren = phai.clone().crossProduct(dir).normalize();
                w.playSound(mat, "entity.blaze.shoot", 1.0f, 0.85f);
                for (int xa = 0; xa < 3; xa++) {
                    double pha = xa * (2 * Math.PI / 3);
                    Location gocXa = mat.clone().add(phai.clone().multiply(Math.cos(pha) * 0.65)).add(tren.clone().multiply(Math.sin(pha) * 0.65));
                    phongVatThe(gocXa, cuoi, Material.MAGMA_CREAM, 1.05f, 2.0, "FLAME", null);
                    for (double d = 0.5; d <= dai; d += Math.max(0.45, dai / 60)) {
                        double amp = 0.65 * Math.sin((d / dai) * Math.PI);
                        Location pt = mat.clone().add(dir.clone().multiply(d))
                                .add(phai.clone().multiply(Math.cos(d * 1.1 + pha) * amp))
                                .add(tren.clone().multiply(Math.sin(d * 1.1 + pha) * amp));
                        HieuUng.hat(pt, "FLAME", 1, 0.03, 0.03, 0.03, 0.01);
                        if (xa == 0 && ((int) d) % 2 == 0) HieuUng.hatMau(pt, 255, 95, 25, 1.3f, 1, 0, 0, 0);
                    }
                }
                HieuUng.vongTron(cuoi, "FLAME", 3.2, 24);
                for (LivingEntity e : quanh(p, cuoi, 4.0, null)) {
                    danh(p, e, luc);
                    e.setFireTicks(100 + cap * 10);
                }
            }
            case LIET_HOA_PHAN_THIEN -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamP, FluidCollisionMode.NEVER, true, CanBang.beRong(0.8, tamP), e -> trung(p, e));
                Location tam = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                HieuUng.truQuang(tam, "FLAME", 2.8, 12.0, 14);
                HieuUng.vongTron(tam.clone().add(0, 0.3, 0), "LAVA", 4.5, 24);
                HieuUng.hat(tam.clone().add(0, 1.5, 0), "EXPLOSION_LARGE", 2, 1.5, 1.0, 1.5, 0.05);
                w.playSound(tam, "entity.generic.explode", 1.0f, 0.8f);
                for (LivingEntity e : quanh(p, tam, 6.0, null)) {
                    danh(p, e, luc);
                    e.setFireTicks(140 + cap * 12);
                }
            }
            case THO_MAU_GIAP -> {
                pl.hieuLuc.hoThe(p, n, "THO_MAU", "&6Thổ Mậu Giáp", Math.min(0.60, 0.45 + 0.015 * cap), CanBang.baoHo(n, cap), 0xC39146, null);
                HieuUng.vongXoan(p.getLocation(), "CRIT", 1.4, 24, 2.0);
                for (int i = 0; i < 16; i++) {
                    double a = i * (2 * Math.PI / 16);
                    HieuUng.hatMau(p.getLocation().add(Math.cos(a) * 1.4, 0.9, Math.sin(a) * 1.4), 195, 145, 70, 1.7f, 2, 0.05, 0.25, 0.05);
                }
                w.playSound(p.getLocation(), "block.stone.place", 1.0f, 0.65f);
            }
            case DIA_THICH_DOT -> {
                Vector ngang = new Vector(huong.getX(), 0, huong.getZ());
                if (ngang.lengthSquared() < 0.01) ngang = new Vector(1, 0, 0);
                ngang.normalize();
                Location base = p.getLocation();
                w.playSound(base, "block.pointed_dripstone.fall", 1.0f, 0.6f);
                Set<UUID> daTrung = new HashSet<>();
                int soGai = n.canhGioi >= 2 ? 32 : 20;
                for (int i = 1; i <= soGai; i++) {
                    int buoc = i;
                    Location diem = PhapThuat.san(base.clone().add(ngang.clone().multiply(buoc * 1.4)).add(0, 1.5, 0));
                    Bukkit.getScheduler().runTaskLater(pl, () -> {
                        try {
                            ItemDisplay gai = w.spawn(diem.clone().add(0, 0.9, 0), ItemDisplay.class, d -> {
                                d.setPersistent(false);
                                d.setItemStack(new ItemStack(Material.POINTED_DRIPSTONE));
                                d.setBillboard(Display.Billboard.FIXED);
                                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.3f, 2.2f, 1.3f), new Quaternionf()));
                            });
                            hoaCau.add(gai);
                            Bukkit.getScheduler().runTaskLater(pl, () -> { hoaCau.remove(gai); gai.remove(); }, 22L);
                        } catch (RuntimeException | LinkageError ignored) { }
                        for (double y = 0; y <= 2.4; y += 0.45) {
                            HieuUng.hatMau(diem.clone().add(0, y, 0), 175, 130, 75, 1.8f, 3, 0.25, 0.1, 0.25);
                        }
                        HieuUng.hat(diem.clone().add(0, 0.5, 0), "CLOUD", 6, 0.35, 0.25, 0.35, 0.03);
                        w.playSound(diem, "block.basalt.break", 0.6f, Math.min(1.8f, 0.7f + buoc * 0.04f));
                        for (LivingEntity e : quanh(p, diem.clone().add(0, 1.0, 0), 2.3, null)) {
                            if (daTrung.add(e.getUniqueId())) {
                                danh(p, e, luc);
                                if (!(e instanceof Player)) {
                                    e.setVelocity(e.getVelocity().setY(0.62));
                                }
                            }
                        }
                    }, i);
                }
            }
            case TU_BAO -> {
                double maxHp = pl.mauToiDa(p);
                double banKinh = Math.min(36.0, 12.0 + Math.max(0, n.canhGioi - 1) * 4.5 + Math.max(0, n.tang - 1) * 0.45);
                double stCoBan = pl.luat.chiSoTong(p, n).satThuong() * 45.0;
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
                        + "&c) đã dẫn bạo toàn thân! &7Bán kính: &e" + T.so(banKinh) + "m &7| Sát thương: &c" + T.soLon(stMax)
                        + " (300%) &7| Trúng: &f" + hitCount));
                n.linhLuc = 0;
                p.setHealth(Math.min(maxHp, p.getHealth()));
                pl.anhChieu.phapThuat(p, k, ngam, tuDau); pl.moiTruong.phapThuat(p, k, ngam, tuDau, huong, n.canhGioi, 0);
                p.setHealth(0);
                return;
            }
            default -> { if (!pl.phapThuat.thiTrien(p, k, luc, cap, n)) return; } // chiêu đặc quyền của công pháp
        }
        if (k.bo == null) pl.anhChieu.phapThuat(p, k, ngam, tuDau);
        pl.moiTruong.phapThuat(p, k, ngam, tuDau, huong, n.canhGioi, luc);
        ngoTuPhep(p, n);
        if (n.canhGioi <= 1 && k.daiChieu() && p.getGameMode() != GameMode.CREATIVE) { // Luyện Khí gượng ra đại chiêu của Trúc Cơ
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 40, 1, false, false, true)); p.setHealth(Math.max(1, p.getHealth() - pl.mauToiDa(p) * 0.05)); HieuUng.hat(p.getLocation().add(0, 1, 0), "DAMAGE_INDICATOR", 5, 0.3, 0.4, 0.3, 0.02);
        }
        n.linhLuc = Math.max(0, n.linhLuc - llCan); pl.docQuyen.ghiLinhLuc(p, llCan);
        if (coCd && !n.boHoiChieu) n.hoiChieu.put(k, gio + Math.round(k.hoiChieu(cap, n.canhGioi) * 1000.0));
        pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
        String dong = "&b✦ " + k.ten + " (Cấp " + cap + ") &7| " + Luat.truLl(llCan, maxLl) + phanTram;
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

    /** Thi triển pháp thuật là một cách ngộ đạo của Đạo Tu và Cửu Thiên Lôi Điển. */
    void ngoTuPhep(Player p, NguoiChoi n) {
        BoCongPhap.ngo(pl, p, n, BoCongPhap.DAO, 2);
        BoCongPhap.ngo(pl, p, n, BoCongPhap.LOI, p.getWorld().isThundering() ? 3 : 1);
        if (DocQuyen.gapSao(p)) BoCongPhap.ngo(pl, p, n, BoCongPhap.TINH, 2);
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

    /** Phóng vật thể 3D (ItemDisplay) bay từ điểm đầu tới điểm đích, an toàn không phá block. */
    void phongVatThe(Location tu, Location den, Material mat, float coGoc, double tocDo, String hatTrail, Runnable khiCham) {
        float scale = coGoc * 1.9f; // v1.20.0: vật thể bay lớn hẳn cho khớp quy mô chiêu
        World w = tu.getWorld();
        if (w == null) return;
        Vector duong = den.toVector().subtract(tu.toVector());
        double xa = duong.length();
        if (xa < 1.0) {
            if (khiCham != null) khiCham.run();
            return;
        }
        Vector huong = duong.multiply(1.0 / xa); double nhanh = Math.max(tocDo * 1.6, xa / 22);
        Location dau = tu.clone().add(huong.clone().multiply(0.7));
        float yaw = (float) Math.toDegrees(Math.atan2(-huong.getX(), huong.getZ()));
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, huong.getY()))));
        ItemDisplay vat;
        try {
            dau.setYaw(0f); dau.setPitch(0f);
            boolean laVuKhi = mat.name().endsWith("_SWORD") || mat.name().endsWith("_AXE");
            vat = w.spawn(dau, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(mat));
                d.setBillboard(laVuKhi ? Display.Billboard.FIXED : Display.Billboard.CENTER);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1); d.setViewRange(3f);
                Quaternionf rot = laVuKhi
                        ? new Quaternionf().rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.toRadians(pitch)).mul(PhiHanh.xoayKiem())
                        : new Quaternionf();
                d.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(scale, scale, scale), new Quaternionf()));
            });
        } catch (RuntimeException | LinkageError e) {
            if (khiCham != null) khiCham.run();
            return;
        }
        hoaCau.add(vat);
        new BukkitRunnable() {
            double di = 0.7;
            @Override public void run() {
                if (!vat.isValid()) { hoaCau.remove(vat); cancel(); return; }
                double cu = di; di = Math.min(xa, di + nhanh);
                Location toi = tu.clone().add(huong.clone().multiply(di));
                toi.setYaw(0f); toi.setPitch(0f);
                if (hatTrail != null) for (double s = cu; s < di; s += 1.2) HieuUng.hat(tu.clone().add(huong.clone().multiply(s)), hatTrail, 1, 0.06, 0.06, 0.06, 0.01);
                if (di >= xa) {
                    if (khiCham != null) khiCham.run();
                    hoaCau.remove(vat);
                    vat.remove();
                    cancel();
                } else {
                    vat.teleport(toi);
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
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
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(2.6f, 2.6f, 2.6f), new Quaternionf()));
                d.setTeleportDuration(1); d.setViewRange(3f);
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
                di = Math.min(xa, di + Math.max(2.9, xa / 22));
                for (double i = truoc; i < di; i += Math.max(0.45, xa / 90)) {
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
            if (trung(p, e) && e.getLocation().distanceSquared(l) <= r * r && (p.getLocation().distanceSquared(e.getLocation()) > 9000 || p.hasLineOfSight(e)) && (loc == null || loc.test((LivingEntity) e))) kq.add((LivingEntity) e);
        kq.sort(java.util.Comparator.comparingDouble(e -> e.getLocation().distanceSquared(l)));
        return kq;
    }

    boolean trung(Player p, Entity e) {
        if (!(e instanceof LivingEntity) || e.equals(p) || e instanceof ArmorStand || e.isDead()) return false;
        if (e instanceof Tameable t && p.equals(t.getOwner())) return false;
        if (e instanceof Player q && (q.getGameMode() == GameMode.CREATIVE || q.getGameMode() == GameMode.SPECTATOR)) return false;
        if (e instanceof Player && !e.getWorld().getPVP()) return false; // sát thương không kèm người đánh nên phải tự tôn trọng cờ PvP
        if (pl.khongGian.trongVungBaoVe(e.getLocation())) return false;
        if (pl.khongGian.idNpc(e) != null || pl.npc.laNpc(e) || pl.vanHonPhien.cuaMinh(p, e)) return false;
        return true;
    }

    boolean danh(Player p, LivingEntity e, double x) {
        boolean safeAc = pl.getConfig().getBoolean("ky-nang.chong-anticheat", true);
        double truoc = e.getHealth();
        boolean maVuc = pl.vanHonPhien.maVuc(p); String he = heDang(p);
        if (maVuc) x *= 1.2;
        if (pl.pheKimTrung.cuongTrung(p.getUniqueId())) x *= 1.25;
        if (VanHonPhien.laOanLinh(e) && (he.equals("LOI") || he.equals("PHAT"))) x *= 1.5; // oán linh sợ lôi pháp và phật quang
        x *= pl.docQuyen.apChe(p, e) * PhePhai.khac(pl, p, e, he) * HoThan.nhanKyNang(pl.kho.lay(p.getUniqueId()));
        if (e instanceof Player q && pl.docQuyen.chenh(p, q) == 0) x *= Math.max(0.05, CanBang.so("chien-dau.chieu-len-nguoi-dong-canh", 0.35)); // hai người cùng cảnh giới phải đấu vài chiêu mới phân thắng bại
        // Chiêu nhiều nhịp không bị miễn thương của Minecraft nuốt mất; trên 20 tick là lớp hộ mệnh nên phải tôn trọng
        int mien = e.getNoDamageTicks(); if (mien <= 20) e.setNoDamageTicks(0);
        Player cu = nguoiDanh; nguoiDanh = p;
        dangDanh = true; x = pl.raTim(e, x); // chiêu tính bằng sát thương thực, Minecraft chỉ nhận phần tương ứng trên thanh tim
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
            dangDanh = false; nguoiDanh = cu; if (mien <= 20 && e.getNoDamageTicks() <= 20) e.setNoDamageTicks(mien);
        }
        if (e.getHealth() < truoc) {
            pl.danhDauGiaoChien(p.getUniqueId()); if (e instanceof Player q) pl.danhDauGiaoChien(q.getUniqueId());
            if (maVuc) pl.hutMau(p, e, truoc - Math.max(0, e.getHealth()), 0.1);
            pl.pheKimTrung.hopKich(p, e);
            pl.docQuyen.trungChieu(p); return true;
        }
        return false;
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
