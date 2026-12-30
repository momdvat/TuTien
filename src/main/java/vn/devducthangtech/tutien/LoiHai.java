package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Thần Thông: Lôi Hải
 * - Mở giới vực hình tròn bán kính 100 block.
 * - Mọi sinh vật hợp lệ đi vào phạm vi sẽ bị ăn sét đánh liên tục 3 tia / 1 giây (dồn lôi).
 * - Nếu không có sinh vật nào trong phạm vi, sét sẽ đánh ngẫu nhiên trong hình tròn bán kính 100 block.
 * - Tiêu hao 50 linh lực / giây; tiểu cảnh giới càng tăng thì lực tiêu hao càng nhỏ dần.
 * - Ấn thêm 1 lần để tắt.
 */
final class LoiHai {
    static final double BAN_KINH_MAC_DINH = 100.0;
    static final double TIEU_HAO_GOC_MAC_DINH = 50.0;

    static final class Phien {
        final UUID chuId;
        final String worldName;
        final Location tam;
        final int cap;
        int tickCounter = 0;
        int chiSoMucTieu = 0;
        int soMucTieu = 0;

        Phien(UUID chuId, String worldName, Location tam, int cap) {
            this.chuId = chuId;
            this.worldName = worldName;
            this.tam = tam.clone();
            this.cap = cap;
        }
    }

    private final TuTienPlugin pl;
    final Map<UUID, Phien> ds = new HashMap<>();
    private BukkitTask taskSet;

    LoiHai(TuTienPlugin pl) {
        this.pl = pl;
    }

    boolean dangBat(UUID id) {
        return ds.containsKey(id);
    }

    double banKinh() {
        return Math.max(10.0, pl.getConfig().getDouble("loi-hai.ban-kinh", BAN_KINH_MAC_DINH));
    }

    double tieuHaoGiay(NguoiChoi n, int cap) {
        double goc = pl.getConfig().getDouble("loi-hai.tieu-hao-goc", TIEU_HAO_GOC_MAC_DINH);
        // Tiểu cảnh giới càng cao (Luyện Khí T1 = 0 -> tăng dần theo từng tầng & đại cảnh giới), tiêu hao càng nhỏ dần
        int bac = Math.max(0, (n.canhGioi - 1) * 9 + Math.max(0, n.tang - 1));
        double giamCanhGioi = Math.max(0.20, 1.0 - bac * 0.04);
        double giamCapSkill = Math.max(0.70, 1.0 - 0.03 * (cap - 1));
        return Math.max(5.0, Math.round(goc * giamCanhGioi * giamCapSkill * 10.0) / 10.0);
    }

    /** Bật/tắt Lôi Hải. Trả về true nếu bật hoặc tắt thành công. */
    boolean batTat(Player p, NguoiChoi n, int cap) {
        UUID id = p.getUniqueId();
        if (ds.containsKey(id)) {
            tat(p, "&e✦ &f" + p.getName() + " &eđã thu hồi giới vực &9Lôi Hải&e.");
            return true;
        }
        if (pl.doKiep.dang(p)) {
            T.gui(p, "&cĐang độ kiếp không thể mở Lôi Hải!");
            return false;
        }
        double llGiay = tieuHaoGiay(n, cap);
        if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < llGiay) {
            pl.thanhNho(p, "&cThiếu linh lực để mở Lôi Hải: " + T.so(n.linhLuc) + "/" + T.so(llGiay));
            return false;
        }

        World w = p.getWorld();
        Location tam = p.getLocation().clone();
        ds.put(id, new Phien(id, w.getName(), tam, cap));
        batTask();

        double r = banKinh();
        HieuUng.vongXoan(tam.clone().add(0, 0.5, 0), "ELECTRIC_SPARK", 4.5, 48, 3.0);
        w.playSound(tam, "entity.lightning_bolt.thunder", 1.2f, 0.6f);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&9&l⚡ LÔI HẢI GIỚI VỰC! &f" + p.getName()
                + " &bđã khai mở Lôi Hải bán kính &e" + T.so(r) + " khối&b! Tiêu hao &c" + T.so(llGiay) + " LL/s&b. &7(Ấn lại để tắt)"));
        return true;
    }

    void tat(Player p, String thongBaoChat) {
        if (p == null) return;
        Phien ph = ds.remove(p.getUniqueId());
        if (ph == null) return;
        if (thongBaoChat != null) {
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + thongBaoChat));
        }
        tatTaskNeuRong();
    }

    void tat(UUID id) {
        ds.remove(id);
        tatTaskNeuRong();
    }

    void tatHet() {
        ds.clear();
        tatTaskNeuRong();
    }

    private void batTask() {
        if (taskSet == null) {
            taskSet = Bukkit.getScheduler().runTaskTimer(pl, this::tickSet, 1L, 1L);
        }
    }

    private void tatTaskNeuRong() {
        if (ds.isEmpty() && taskSet != null) {
            taskSet.cancel();
            taskSet = null;
        }
    }

    /** Đánh đúng 3 tia sét mỗi giây (tại tick 0, 7, 13 của mỗi chu kỳ 20 tick). */
    private void tickSet() {
        if (ds.isEmpty()) {
            tatTaskNeuRong();
            return;
        }
        double r = banKinh();
        double rSq = r * r;
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Phien ph = ds.get(id);
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (ph == null) continue;
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                ds.remove(id);
                continue;
            }
            World w = Bukkit.getWorld(ph.worldName);
            if (w == null || !p.getWorld().equals(w) || p.getGameMode() == GameMode.SPECTATOR) {
                tat(p, "&e✦ &f" + p.getName() + " &eđã rời khỏi giới vực, &9Lôi Hải &etự tắt.");
                continue;
            }

            int mod = ph.tickCounter % 20;
            ph.tickCounter++;
            if (mod != 0 && mod != 7 && mod != 13) continue;

            // Tìm mọi sinh vật hợp lệ trong phạm vi tròn bán kính 100 block
            List<LivingEntity> mucTieu = new ArrayList<>();
            double tx = ph.tam.getX(), tz = ph.tam.getZ();
            for (Entity e : w.getNearbyEntities(ph.tam, r, 160.0, r)) {
                if (!pl.thiTrien.trung(p, e)) continue;
                Location el = e.getLocation();
                double dx = el.getX() - tx, dz = el.getZ() - tz;
                if (dx * dx + dz * dz <= rSq) {
                    mucTieu.add((LivingEntity) e);
                }
            }
            ph.soMucTieu = mucTieu.size();

            if (!mucTieu.isEmpty()) {
                // Có sinh vật bước vào -> dồn lôi liên tục vào sinh vật
                LivingEntity target = mucTieu.get(ph.chiSoMucTieu++ % mucTieu.size());
                Location strikeLoc = target.getLocation();
                double luc = ThanThong.LOI_HAI.goc * ThanThong.nhan(ph.cap)
                        * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(id);
                w.strikeLightningEffect(strikeLoc);
                HieuUng.hat(strikeLoc.clone().add(0, 0.8, 0), "ELECTRIC_SPARK", 16, 0.6, 0.8, 0.6, 0.12);
                pl.thiTrien.danh(p, target, luc);
            } else {
                // Không có sinh vật -> đánh lung tung trong phạm vi tròn bán kính 100 block
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                double angle = rng.nextDouble(0, Math.PI * 2.0);
                double dist = Math.sqrt(rng.nextDouble()) * r;
                int rx = (int) Math.floor(tx + Math.cos(angle) * dist);
                int rz = (int) Math.floor(tz + Math.sin(angle) * dist);
                double ry;
                if (w.isChunkLoaded(rx >> 4, rz >> 4)) {
                    ry = w.getHighestBlockYAt(rx, rz) + 1.0;
                } else {
                    ry = ph.tam.getY();
                }
                Location strikeLoc = new Location(w, rx + 0.5, ry, rz + 0.5);
                w.strikeLightningEffect(strikeLoc);
                HieuUng.hat(strikeLoc, "ELECTRIC_SPARK", 10, 0.5, 0.5, 0.5, 0.08);
            }
        }
        tatTaskNeuRong();
    }

    /** Vòng lặp mỗi giây: trừ linh lực (50 LL/s giảm dần theo tiểu cảnh giới) và hiển thị hiệu ứng viền nhẹ. */
    void giay() {
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Phien ph = ds.get(id);
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (ph == null) continue;
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                ds.remove(id);
                continue;
            }
            World w = Bukkit.getWorld(ph.worldName);
            if (w == null || !p.getWorld().equals(w)) {
                tat(p, "&e✦ &f" + p.getName() + " &eđã rời khỏi giới vực, &9Lôi Hải &etự tắt.");
                continue;
            }
            double llGiay = tieuHaoGiay(n, ph.cap);
            if (p.getGameMode() != GameMode.CREATIVE) {
                if (n.linhLuc < llGiay) {
                    tat(p, "&c✦ &f" + p.getName() + " &ccạn linh lực, &9Lôi Hải &ctự động tiêu tán!");
                    T.gui(p, "&cHết linh lực! Lôi Hải đã tắt.");
                    continue;
                }
                n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            }
            // Hiệu ứng tia điện quanh người thi triển để biểu thị giới vực đang mở
            HieuUng.vongXoan(p.getLocation().add(0, 0.3, 0), "ELECTRIC_SPARK", 2.2, 16, 1.5);
            pl.thanhNho(p, "&9&l⚡ Lôi Hải [BẬT] &7| BK: &f" + T.so(banKinh()) + "m &7| Mục tiêu: &e"
                    + ph.soMucTieu + " &7| &c-" + T.so(llGiay) + " LL/s &8(Ấn lần 2 để tắt)");
        }
    }
}
