package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Thần Thông: Lôi Hải
 * - Mở giới vực hình tròn bán kính 200 block.
 * - Mọi sinh vật hợp lệ đi vào phạm vi sẽ bị ăn sét đánh liên tục 3 tia / 1 giây (dồn lôi).
 * - Nếu không có sinh vật nào trong phạm vi, sét sẽ đánh ngẫu nhiên trong hình tròn bán kính 200 block.
 * - Tiêu hao 50 linh lực / giây; tiểu cảnh giới càng tăng thì lực tiêu hao càng nhỏ dần.
 * - Ấn thêm 1 lần để tắt.
 */
final class LoiHai {
    static final double BAN_KINH_MAC_DINH = 100.0;

    static final class Phien {
        final UUID chuId;
        final String worldName;
        final Location tam;
        final int cap;
        int tickCounter = 0;
        int chiSoMucTieu = 0;
        int soMucTieu = 0; List<Player> xem = List.of(); List<LivingEntity> bia = List.of();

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

    /** Từ v1.22.0 lấy ở sieu-pham-vi.ban-kinh.loi-hai; tắt siêu phạm vi thì về số cũ loi-hai.ban-kinh. */
    double banKinh(int canhGioi) {
        return pl.sieuPham.bat() ? pl.sieuPham.banKinh(SieuPham.Kieu.LOI_HAI, SieuPham.theoCanhGioi(canhGioi)) : Math.max(10.0, pl.getConfig().getDouble("loi-hai.ban-kinh", BAN_KINH_MAC_DINH));
    }

    /** % linh lực tối đa mỗi giây theo đại cảnh giới (loi-hai.<canh-gioi>-moi-giay). */
    double tieuHaoGiay(Player p, NguoiChoi n, int cap) {
        double[] md = {4, 2.5, 0.62, 0.15, 0.025}; int i = Math.max(0, Math.min(4, n.canhGioi - 1));
        return Math.max(1, pl.luat.chiSoTong(p, n).linhLuc() * pl.getConfig().getDouble("loi-hai." + Luat.bac(n.canhGioi) + "-moi-giay", md[i]) / 100 * Math.max(0.70, 1.0 - 0.03 * (cap - 1)));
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
        double llGiay = tieuHaoGiay(p, n, cap);
        if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < llGiay) {
            pl.thanhNho(p, "&cThiếu linh lực để mở Lôi Hải: " + T.soLon(n.linhLuc) + "/" + T.soLon(llGiay));
            return false;
        }

        World w = p.getWorld();
        Location tam = p.getLocation().clone();
        ds.put(id, new Phien(id, w.getName(), tam, cap));
        batTask();

        double r = banKinh(n.canhGioi); Phien moi = ds.get(id); pl.sieuPham.moLau(p, SieuPham.Kieu.LOI_HAI, tam, SieuPham.theoCanhGioi(n.canhGioi), () -> ds.get(id) == moi);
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

            double r = banKinh(n.canhGioi), rSq = r * r;
            int mod = ph.tickCounter % 20;
            ph.tickCounter++;
            // Lôi vũ dày: mỗi tick vài tia rải khắp vực, mỗi giây một lượt đánh lên mọi kẻ địch bên trong
            if (mod % 10 == 0) ph.xem = DaiCanh.xem(ph.tam, r);
            int soTia = n.canhGioi >= 2 ? 4 : 1; ThreadLocalRandom rn = ThreadLocalRandom.current();
            for (int i = 0; i < soTia; i++) { double a = rn.nextDouble(0, Math.PI * 2), d = Math.sqrt(rn.nextDouble()) * r, lx = ph.tam.getX() + Math.cos(a) * d, lz = ph.tam.getZ() + Math.sin(a) * d; pl.daiCanh.tia(ph.xem, new Location(w, lx, SieuPham.dat(w, lx, lz, ph.tam.getY()), lz), 34, false, false, 5); }
            if (mod == 0) ph.bia = pl.daiCanh.dich(p, ph.tam, r, 40);
            double lucNen = ThanThong.LOI_HAI.goc * ThanThong.nhan(ph.cap) * ThanThong.nhanLuyenKhi(n, ThanThong.LOI_HAI) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(id);
            pl.thiTrien.ghiHe(p, "LOI");
            for (int i = mod; i < ph.bia.size(); i += 20) { LivingEntity e = ph.bia.get(i); if (!e.isValid() || e.isDead() || e.getWorld() != w) continue; pl.daiCanh.tia(ph.xem, e.getLocation(), 34, true, i < 6, 3); pl.thiTrien.danh(p, e, lucNen * 0.45); }
            if (mod != 0 && mod != 7 && mod != 13) continue;

            // Tìm mọi sinh vật hợp lệ trong phạm vi tròn bán kính 200 block
            List<LivingEntity> mucTieu = new ArrayList<>();
            double tx = ph.tam.getX(), tz = ph.tam.getZ();
            for (Entity e : w.getNearbyEntities(ph.tam, r, 160.0, r)) {
                if (!pl.thiTrien.trung(p, e)) continue;
                Location el = e.getLocation();
                double dx = el.getX() - tx, dz = el.getZ() - tz;
                if (dx * dx + dz * dz <= rSq && (el.distanceSquared(ph.tam) < 900 || pl.sieuPham.hopLe(p, (LivingEntity) e))) {
                    mucTieu.add((LivingEntity) e);
                }
            }
            ph.soMucTieu = mucTieu.size();

            if (!mucTieu.isEmpty()) {
                // Có sinh vật bước vào -> dồn lôi liên tục vào sinh vật
                LivingEntity target = mucTieu.get(ph.chiSoMucTieu++ % mucTieu.size());
                Location strikeLoc = target.getLocation();
                double luc = lucNen;
                w.strikeLightningEffect(strikeLoc);
                HieuUng.hat(strikeLoc.clone().add(0, 0.8, 0), "ELECTRIC_SPARK", 16, 0.6, 0.8, 0.6, 0.12);
                pl.thiTrien.danh(p, target, luc);
            } else {
                // Không có sinh vật -> đánh lung tung trong phạm vi tròn bán kính 200 block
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
            double llGiay = tieuHaoGiay(p, n, ph.cap);
            if (p.getGameMode() != GameMode.CREATIVE) {
                if (n.linhLuc < llGiay) {
                    tat(p, "&c✦ &f" + p.getName() + " &ccạn linh lực, &9Lôi Hải &ctự động tiêu tán!");
                    T.gui(p, "&cHết linh lực! Lôi Hải đã tắt.");
                    continue;
                }
                n.linhLuc = Math.max(0, n.linhLuc - llGiay);
            }
            pl.moiTruong.toiTroi(ph.tam, banKinh(n.canhGioi) + 40, 50);
            // Hiệu ứng tia điện quanh người thi triển để biểu thị giới vực đang mở
            HieuUng.vongXoan(p.getLocation().add(0, 0.3, 0), "ELECTRIC_SPARK", 2.2, 16, 1.5);
            pl.thanhNho(p, "&9&l⚡ Lôi Hải [BẬT] &7| BK: &f" + T.so(banKinh(n.canhGioi)) + "m &7| Mục tiêu: &e"
                    + ph.soMucTieu + " &7| &c" + Luat.truLl(llGiay, pl.luat.chiSoTong(p, n).linhLuc()) + "/s &8(Ấn lần 2 để tắt)");
        }
    }
}
