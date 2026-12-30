package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Thần Thông Vạn Kiếm Quy Tông (v1.14.0):
 * 1. Rút đúng thanh kiếm đang cầm trên tay (giữ nguyên loại, enchant, model, lore).
 * 2. Mở đầu: Phi kiếm bay thẳng lên trời rồi phân tán ra KHÓA CỐ ĐỊNH vị trí trên một vùng trời cực rộng & cao
 *    (bán kính 4 -> 42 block, cao +8 -> +34 block), mũi hướng thẳng xuống đất (-Y), thân xoay chậm tại chỗ.
 * 3. Đếm chính xác tới 10,000 thanh kiếm (hiển thị 3D mặc định 480, trần 1,000 qua config).
 * 4. Khi khóa mục tiêu: TỪNG THANH MỘT rời vị trí cố định BẮN TRỰC TIẾP vào kẻ thù (không xoay vòng),
 *    tốc độ phóng và tần suất bắn TĂNG DẦN.
 * 5. Khi mục tiêu ngã, tắt chiêu, hoặc hết linh lực: TẤT CẢ các thanh kiếm có animation bay mượt quay trở lại
 *    vị trí cố định hoặc hội tụ về tay người chơi (không biến mất đột ngột / không giật lùi).
 */
final class VanKiem {
    static final int MAX_KIEM = 10000;
    static final int MAX_HIEN_THI_MAC_DINH = 480;
    static final int MAX_HIEN_THI_TRAN = 1000;

    enum Pha {
        BAY_LEN,
        PHAN_TAN_TROI,
        BAN_TRUC_TIEP,
        THU_HOI_VE_TROI,
        QUAY_VE_TAY
    }

    static final class Phien {
        final UUID chuId;
        final ItemStack kiemGoc;
        final int oKiem;
        boolean kiemDaTra;

        final int cap;
        final int maxHienThi;
        final List<KiemBay> dsKiem = new ArrayList<>();
        final List<Integer> thuTuXuatChien = new ArrayList<>();
        int chiSoXuatChien = 0;

        Pha pha = Pha.BAY_LEN;
        int soKiem = 1;
        int tuoi = 0;
        int demNhanDoi = 0;
        int chuKyNhanDoi = 10;
        int demXuatChien = 0;
        int soLanDaBan = 0;
        UUID mucTieuId = null;
        boolean tatSauKhiThuHoi = false;
        String thongBaoCuoi = null;

        final Location viTriNeo;
        final float yawNeo;

        Phien(UUID chuId, ItemStack kiemGoc, int oKiem, int cap, int maxHienThi, Location viTriNeo, float yawNeo) {
            this.chuId = chuId;
            this.kiemGoc = kiemGoc;
            this.oKiem = oKiem;
            this.cap = cap;
            this.maxHienThi = maxHienThi;
            this.viTriNeo = viTriNeo.clone();
            this.yawNeo = yawNeo;
        }
    }

    static final class KiemBay {
        ItemDisplay entity;
        Location viTri;
        // 0 = khóa cố định trên trời (mũi hướng xuống đất)
        // 1 = đang bắn trực tiếp vào mục tiêu (tốc độ tăng dần)
        // 4 = đang bay mượt quay trở lại vị trí cố định trên trời
        int trangThai = 0;
        double tienDo = 0.0;
        double tocDo = 0.03;
        int luongKiem = 1;
        Location diemXuatPhat;
        float scaleHien = 1.3f;

        // Tọa độ cố định (deterministic) trên bầu trời rộng & cao
        final double gocTan;
        final double banKinhTan;
        final double doCaoTan;
        final float phaXoay;
        final float tocDoXoay;
        final Location viTriKhoa;

        float yawCu = Float.NaN;
        float pitchCu = Float.NaN;
        float spinCu = Float.NaN;

        KiemBay(ItemDisplay entity, Location viTri, int seedIdx, Location neo) {
            this.entity = entity;
            this.viTri = viTri.clone();
            Random rng = new Random(seedIdx * 2654435761L + 97L);
            this.gocTan = rng.nextDouble() * Math.PI * 2.0;
            // Mở rộng cực đại chiều rộng (4.0 -> 42.0 block) và chiều cao (+8.0 -> +34.0 block)
            this.banKinhTan = 4.0 + Math.sqrt(rng.nextDouble()) * 38.0;
            this.doCaoTan = 8.0 + rng.nextDouble() * 26.0;
            this.phaXoay = (float) (rng.nextDouble() * Math.PI * 2.0);
            this.tocDoXoay = (rng.nextBoolean() ? 1f : -1f) * (0.035f + rng.nextFloat() * 0.025f);
            this.viTriKhoa = new Location(
                    neo.getWorld(),
                    neo.getX() + Math.cos(this.gocTan) * this.banKinhTan,
                    neo.getY() + this.doCaoTan,
                    neo.getZ() + Math.sin(this.gocTan) * this.banKinhTan
            );
        }
    }

    private final TuTienPlugin pl;
    final Map<UUID, Phien> ds = new HashMap<>();
    private BukkitTask tacVu;

    VanKiem(TuTienPlugin pl) {
        this.pl = pl;
    }

    boolean dangBat(UUID id) {
        return ds.containsKey(id);
    }

    private int gioiHanHienThi() {
        return Math.max(48, Math.min(MAX_HIEN_THI_TRAN, pl.getConfig().getInt("van-kiem.so-kiem-hien-thi", MAX_HIEN_THI_MAC_DINH)));
    }

    private static Location tinhNeoTrenTroi(Player p) {
        Location base = p.getLocation();
        return new Location(base.getWorld(), base.getX(), base.getY(), base.getZ());
    }

    /** Bật/tắt Vạn Kiếm Quy Tông. */
    boolean kichHoatHoacTat(Player p, NguoiChoi n, int cap) {
        UUID id = p.getUniqueId();
        Phien cu = ds.get(id);
        if (cu != null) {
            if (cu.pha != Pha.QUAY_VE_TAY) {
                batDauThuHoiVeTay(p, cu, "&e✦ Đã thu hồi Vạn Kiếm Quy Tông, vạn kiếm đang hội tụ quy vị...");
            }
            return true;
        }
        if (pl.doKiep.dang(p)) {
            T.gui(p, "&cĐang độ kiếp không thể thi triển Vạn Kiếm Quy Tông!");
            return false;
        }
        if (!PhiHanh.camKiem(p)) {
            T.gui(p, "&cVạn Kiếm Quy Tông bắt buộc phải cầm kiếm trên tay trước khi thi triển!");
            return false;
        }

        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llKichHoat = tinhChiPhiKichHoat(n, cap, maxLl);
        if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < llKichHoat) {
            pl.thanhNho(p, "&cThiếu linh lực cho Vạn Kiếm Quy Tông: " + T.so(n.linhLuc) + "/" + T.so(llKichHoat));
            return false;
        }
        if (p.getGameMode() != GameMode.CREATIVE) {
            n.linhLuc = Math.max(0, n.linhLuc - llKichHoat);
        }

        int heldSlot = p.getInventory().getHeldItemSlot();
        ItemStack tay = p.getInventory().getItemInMainHand();
        ItemStack kiemCam = tay.asOne();
        if (tay.getAmount() > 1) {
            tay.setAmount(tay.getAmount() - 1);
            p.getInventory().setItemInMainHand(tay);
        } else {
            p.getInventory().setItemInMainHand(null);
        }

        Location neo = tinhNeoTrenTroi(p);
        float yaw = p.getLocation().getYaw();
        int maxHienThi = gioiHanHienThi();
        Phien ph = new Phien(id, kiemCam, heldSlot, cap, maxHienThi, neo, yaw);

        Location start = p.getEyeLocation().clone().add(p.getLocation().getDirection().multiply(0.6));
        ItemDisplay first = spawnKiem(p.getWorld(), start, kiemCam, 0f, true);
        if (first == null) {
            traKiem(p, ph);
            T.gui(p, "&cKhông thể triệu hồi phi kiếm tại khu vực này!");
            return false;
        }
        ph.dsKiem.add(new KiemBay(first, start, 1, neo));
        ds.put(id, ph);
        batTacVu();

        p.getWorld().playSound(p.getLocation(), "item.trident.throw", 1.0f, 1.4f);
        HieuUng.vongXoan(p.getLocation().add(0, 1.0, 0), "END_ROD", 2.0, 28, 3.0);
        T.gui(p, "&b&l✦ VẠN KIẾM QUY TÔNG! &7Kiếm trận khóa cố định trên bầu trời cực rộng & cao (cực hạn &f10,000 thanh&7, hiển thị 3D &f" + maxHienThi + "&7)! &eĐấm về phía địch để bắn trực tiếp tăng tốc! &8(Ấn lại để thu hồi)");
        return true;
    }

    double tinhChiPhiKichHoat(NguoiChoi n, int cap, double maxLl) {
        double coBan = ThanThong.VAN_KIEM_QUY_TONG.linhLuc(cap);
        if (n.canhGioi >= 3) {
            double pct = pl.getConfig().getDouble("van-kiem.phan-tram-kich-hoat-kim-dan", 18.0);
            return Math.max(coBan, Math.ceil(maxLl * pct / 100.0));
        }
        return Math.max(coBan, Math.ceil(maxLl * 0.12));
    }

    double tinhTieuHaoGiay(NguoiChoi n, Phien ph, double maxLl) {
        int soKiem = ph.soKiem;
        double bac = Math.min(100.0, Math.max(1.0, (Math.log10(Math.max(1, soKiem)) / 4.0) * 100.0));
        if (n.canhGioi >= 3) {
            double pctBase = pl.getConfig().getDouble("van-kiem.kim-dan-pct-nen", 1.5);
            double pctMoiKiem = pl.getConfig().getDouble("van-kiem.kim-dan-pct-moi-kiem", 0.08);
            double pct = pctBase + pctMoiKiem * bac;
            return Math.max(25.0 + bac * 2.5, Math.ceil(maxLl * pct / 100.0));
        }
        return Math.max(10.0, 10.0 + bac * 0.85);
    }

    /** Khóa mục tiêu khi người chơi đấm / vung tay về phía đối thủ. */
    void khoaMucTieuBangCuDam(Player p, Entity trucTiep) {
        Phien ph = ds.get(p.getUniqueId());
        if (ph == null || ph.pha == Pha.QUAY_VE_TAY || ph.pha == Pha.BAY_LEN) return;
        LivingEntity target = null;
        if (trucTiep instanceof LivingEntity le && pl.thiTrien.trung(p, le)) {
            target = le;
        } else {
            Location mat = p.getEyeLocation();
            Vector dir = mat.getDirection().normalize();
            RayTraceResult r = p.getWorld().rayTrace(mat, dir, 70.0, FluidCollisionMode.NEVER, true, 1.5, e -> pl.thiTrien.trung(p, e));
            if (r != null && r.getHitEntity() instanceof LivingEntity le) {
                target = le;
            }
        }
        if (target == null) return;

        boolean mucTieuMoi = ph.mucTieuId == null || !ph.mucTieuId.equals(target.getUniqueId()) || ph.pha != Pha.BAN_TRUC_TIEP;
        ph.mucTieuId = target.getUniqueId();
        ph.pha = Pha.BAN_TRUC_TIEP;
        if (mucTieuMoi) {
            ph.demXuatChien = 0;
            ph.soLanDaBan = 0;
            ph.thuTuXuatChien.clear();
            for (int i = 0; i < ph.dsKiem.size(); i++) {
                if (ph.dsKiem.get(i).trangThai == 0) {
                    ph.thuTuXuatChien.add(i);
                }
            }
            Collections.shuffle(ph.thuTuXuatChien);
            ph.chiSoXuatChien = 0;
        }

        String ten = target instanceof Player q ? q.getName() : (target.getCustomName() != null ? target.getCustomName() : target.getType().name());
        HieuUng.vongXoan(target.getLocation().add(0, 0.2, 0), "CRIT", 2.4, 24, 1.8);
        p.playSound(p.getLocation(), "block.note_block.pling", 0.85f, 1.8f);
        p.getWorld().playSound(target.getLocation(), "item.trident.return", 1.0f, 1.25f);
        pl.thanhNho(p, "&c&l⚔ KHÓA MỤC TIÊU: &f" + ten + " &7(" + ph.soKiem + " thanh bắn trực tiếp, tốc độ tăng dần!)");
    }

    private void batTacVu() {
        if (tacVu == null) tacVu = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 1L, 1L);
    }

    private void tick() {
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Phien ph = ds.get(id);
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (ph == null) continue;
            if (p == null || !p.isOnline() || n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) {
                dung(p, id, null);
                continue;
            }
            if (ph.viTriNeo.getWorld() != p.getWorld()) {
                dung(p, "&eĐã đổi thế giới, thu hồi Vạn Kiếm Quy Tông.");
                continue;
            }

            ph.tuoi++;

            // Giai đoạn 1: Thanh kiếm gốc bay thẳng lên đỉnh trời
            if (ph.pha == Pha.BAY_LEN) {
                KiemBay k0 = ph.dsKiem.get(0);
                Location dinhTroi = new Location(ph.viTriNeo.getWorld(), ph.viTriNeo.getX(), ph.viTriNeo.getY() + 18.0, ph.viTriNeo.getZ());
                if (k0.entity == null || !k0.entity.isValid()) {
                    k0.entity = spawnKiem(p.getWorld(), k0.viTri, ph.kiemGoc, ph.tuoi * 0.08f, true);
                }
                double t = Math.min(1.0, ph.tuoi / 18.0);
                k0.viTri = noiSuy(k0.viTri, dinhTroi, 0.20 + t * 0.30);
                capNhatDisplayTroi(k0, ph.tuoi);
                HieuUng.hat(k0.viTri, "END_ROD", 2, 0.08, 0.08, 0.08, 0.01);
                if (ph.tuoi >= 18) {
                    ph.pha = Pha.PHAN_TAN_TROI;
                    ph.demNhanDoi = 0;
                    p.getWorld().playSound(dinhTroi, "block.beacon.activate", 1.0f, 1.8f);
                    HieuUng.vongXoan(dinhTroi, "END_ROD", 4.5, 36, 0.5);
                }
                continue;
            }

            // Giai đoạn thu hồi mượt tất cả kiếm về tay người chơi
            if (ph.pha == Pha.QUAY_VE_TAY) {
                tickQuayVeTay(p, ph);
                continue;
            }

            // Giai đoạn thu hồi mượt các kiếm đang bay về lại vị trí cố định trên trời
            if (ph.pha == Pha.THU_HOI_VE_TROI) {
                tickThuHoiVeTroi(p, ph);
                continue;
            }

            // Nhân đôi số lượng kiếm tới cực hạn 10,000 thanh khi đang phân tán
            if (ph.pha == Pha.PHAN_TAN_TROI && ph.soKiem < MAX_KIEM) {
                ph.demNhanDoi++;
                if (ph.demNhanDoi >= ph.chuKyNhanDoi) {
                    ph.demNhanDoi = 0;
                    int truoc = ph.soKiem;
                    ph.soKiem = Math.min(MAX_KIEM, ph.soKiem * 2);
                    ph.chuKyNhanDoi = Math.max(2, (int) Math.round(ph.chuKyNhanDoi * 0.78));

                    int mucHienThi = Math.min(ph.maxHienThi, ph.soKiem);
                    int canThem = mucHienThi - ph.dsKiem.size();
                    Location tamSpawn = new Location(ph.viTriNeo.getWorld(), ph.viTriNeo.getX(), ph.viTriNeo.getY() + 18.0, ph.viTriNeo.getZ());
                    for (int i = 0; i < canThem; i++) {
                        int idx = ph.dsKiem.size();
                        KiemBay kb = new KiemBay(null, tamSpawn, idx + 1, ph.viTriNeo);
                        Location spawnLoc = tamSpawn.clone().add(
                                Math.cos(kb.gocTan) * 1.2,
                                (idx % 7) * 0.35,
                                Math.sin(kb.gocTan) * 1.2
                        );
                        kb.viTri = spawnLoc;
                        ItemDisplay d = spawnKiem(p.getWorld(), spawnLoc, ph.kiemGoc, kb.phaXoay, true);
                        if (d != null) {
                            kb.entity = d;
                            ph.dsKiem.add(kb);
                        }
                    }
                    float pitchAm = 1.0f + Math.min(1.0f, (float) Math.log10(ph.soKiem) * 0.25f);
                    p.getWorld().playSound(tamSpawn, "item.trident.return", 0.75f, pitchAm);
                    if (ph.soKiem >= MAX_KIEM && truoc < MAX_KIEM) {
                        HieuUng.vongXoan(tamSpawn, "END_ROD", 12.0, 64, 1.2);
                        p.getWorld().playSound(ph.viTriNeo, "entity.ender_dragon.growl", 0.9f, 1.4f);
                        pl.thanhNho(p, "&6&l✦ VẠN KIẾM ĐẠI THÀNH! &e10,000/10,000 phi kiếm đã khóa cố định kín bầu trời!");
                    }
                }
            }

            // Giai đoạn 2: Bay ra vị trí KHÓA CỐ ĐỊNH trên bầu trời, mũi hướng xuống đất, thân xoay chậm tại chỗ
            if (ph.pha == Pha.PHAN_TAN_TROI) {
                int total = ph.dsKiem.size();
                boolean capNhatLuotNay = (ph.tuoi % 2 == 0) || total <= 80;
                if (capNhatLuotNay) {
                    for (int i = 0; i < total; i++) {
                        KiemBay kb = ph.dsKiem.get(i);
                        Location dich = kb.viTriKhoa;
                        if (kb.entity == null || !kb.entity.isValid()) {
                            kb.entity = spawnKiem(p.getWorld(), dich, ph.kiemGoc, kb.phaXoay + ph.tuoi * kb.tocDoXoay, true);
                            if (kb.entity == null) continue;
                        }
                        kb.trangThai = 0;
                        double distSq = kb.viTri.distanceSquared(dich);
                        if (distSq > 0.04) {
                            // Ease-out mượt mà về vị trí khóa cố định
                            kb.viTri = noiSuy(kb.viTri, dich, distSq > 16.0 ? 0.16 : 0.24);
                        } else {
                            kb.viTri = dich.clone();
                        }
                        capNhatDisplayTroi(kb, ph.tuoi);
                    }
                }
                if (ph.tuoi % 4 == 0 && ph.soKiem >= 32) {
                    int hat = Math.min(36, 6 + ph.soKiem / 300);
                    Location tamTroi = ph.viTriNeo.clone().add(0, 20.0, 0);
                    HieuUng.hat(tamTroi, "END_ROD", hat, 24.0, 8.0, 24.0, 0.015);
                }
                continue;
            }

            // Giai đoạn 3: BẮN TRỰC TIẾP từng thanh từ vị trí cố định tới mục tiêu (tốc độ tăng dần)
            if (ph.pha == Pha.BAN_TRUC_TIEP) {
                tickBanTrucTiep(p, n, ph);
            }
        }
        if (ds.isEmpty() && tacVu != null) {
            tacVu.cancel();
            tacVu = null;
        }
    }

    private void tickBanTrucTiep(Player p, NguoiChoi n, Phien ph) {
        LivingEntity mucTieu = null;
        if (ph.mucTieuId != null) {
            Entity e = Bukkit.getEntity(ph.mucTieuId);
            if (e instanceof LivingEntity le && le.isValid() && !le.isDead()
                    && le.getWorld().equals(p.getWorld())
                    && le.getLocation().distanceSquared(ph.viTriNeo) <= 95.0 * 95.0
                    && pl.thiTrien.trung(p, le)) {
                mucTieu = le;
            }
        }

        if (mucTieu == null) {
            ph.mucTieuId = null;
            if (ph.soKiem <= 1) {
                batDauThuHoiVeTay(p, ph, "&e&l✦ Chỉ còn 1 thanh kiếm cuối cùng — đang bay mượt quay về tay!");
            } else {
                // Chuyển sang pha thu hồi mượt về vị trí cố định trên trời
                for (KiemBay kb : ph.dsKiem) {
                    if (kb.trangThai != 0) {
                        kb.trangThai = 4;
                        kb.diemXuatPhat = kb.viTri.clone();
                        kb.tienDo = 0.0;
                    }
                }
                ph.pha = Pha.THU_HOI_VE_TROI;
                pl.thanhNho(p, "&b✦ Mục tiêu đã ngã xuống! Còn &f" + ph.soKiem + " thanh&b, đang bay mượt trở về vị trí cố định.");
            }
            return;
        }

        Location tamMucTieu = mucTieu.getLocation().add(0, mucTieu.getHeight() * 0.55, 0);

        // Tần suất phóng TĂNG DẦN theo số lần đã bắn (1 thanh / 2 tick -> 1 -> 2 -> 3 -> 5 thanh / tick)
        int soPhongLuotNay = 0;
        if (ph.soLanDaBan < 10) {
            ph.demXuatChien++;
            if (ph.demXuatChien >= 2) {
                ph.demXuatChien = 0;
                soPhongLuotNay = 1;
            }
        } else if (ph.soLanDaBan < 30) {
            soPhongLuotNay = 1;
        } else if (ph.soLanDaBan < 70) {
            soPhongLuotNay = 2;
        } else if (ph.soLanDaBan < 140) {
            soPhongLuotNay = 3;
        } else {
            soPhongLuotNay = 5;
        }

        // Bắn từng thanh trực tiếp từ vị trí cố định trên trời lao thẳng tới mục tiêu
        int daPhong = 0;
        while (daPhong < soPhongLuotNay && ph.chiSoXuatChien < ph.thuTuXuatChien.size()) {
            int idx = ph.thuTuXuatChien.get(ph.chiSoXuatChien++);
            if (idx >= 0 && idx < ph.dsKiem.size()) {
                KiemBay kb = ph.dsKiem.get(idx);
                if (kb.trangThai == 0) {
                    kb.trangThai = 1;
                    kb.tienDo = 0.0;
                    kb.tocDo = 0.028 + Math.min(0.06, ph.soLanDaBan * 0.0005); // khởi đầu càng lúc càng nhanh
                    kb.diemXuatPhat = kb.viTri.clone();
                    int moiTia;
                    if (ph.soKiem > 3000) moiTia = 45;
                    else if (ph.soKiem > 1000) moiTia = 22;
                    else if (ph.soKiem > 300) moiTia = 8;
                    else if (ph.soKiem > ph.dsKiem.size()) moiTia = 3;
                    else moiTia = 1;
                    kb.luongKiem = Math.min(moiTia, Math.max(1, ph.soKiem - 1));
                    ph.soLanDaBan++;
                    daPhong++;
                    if (ph.soLanDaBan % 4 == 1) {
                        p.getWorld().playSound(kb.viTri, "item.trident.throw", 0.35f, 1.5f + Math.min(0.5f, ph.soLanDaBan * 0.005f));
                    }
                }
            }
        }

        // Nếu đã bắn hết vòng 1 mà vẫn còn >1 thanh kiếm, nạp lại các thanh đang khóa (0) để tiếp tục bắn
        if (ph.chiSoXuatChien >= ph.thuTuXuatChien.size() && ph.soKiem > 1) {
            ph.thuTuXuatChien.clear();
            for (int i = 0; i < ph.dsKiem.size(); i++) {
                if (ph.dsKiem.get(i).trangThai == 0) ph.thuTuXuatChien.add(i);
            }
            Collections.shuffle(ph.thuTuXuatChien);
            ph.chiSoXuatChien = 0;
        }

        double lucCoBan = ThanThong.VAN_KIEM_QUY_TONG.goc * ThanThong.nhan(ph.cap)
                * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId());
        double lucMoiThanh = Math.max(2.0, lucCoBan * 0.14);

        int total = ph.dsKiem.size();
        boolean capNhatTroi = (ph.tuoi % 3 == 0) || total <= 80;

        for (int i = 0; i < total; i++) {
            KiemBay kb = ph.dsKiem.get(i);
            if (kb.entity == null || !kb.entity.isValid()) {
                kb.entity = spawnKiem(p.getWorld(), kb.viTri, ph.kiemGoc, kb.phaXoay, kb.trangThai == 0);
                if (kb.entity == null) continue;
            }

            if (kb.trangThai == 0) {
                // Giữ khóa cố định trên trời, xoay chậm tại chỗ
                if (capNhatTroi) {
                    kb.viTri = kb.viTriKhoa.clone();
                    capNhatDisplayTroi(kb, ph.tuoi);
                }
            } else if (kb.trangThai == 1) {
                // Bay trực tiếp vào mục tiêu với GIA TỐC TĂNG DẦN
                kb.tocDo = Math.min(0.32, kb.tocDo * 1.13 + 0.004);
                kb.tienDo += kb.tocDo;
                double easeIn = Math.min(1.0, kb.tienDo);
                kb.viTri = noiSuy(kb.diemXuatPhat, tamMucTieu, easeIn);
                float[] goc = tinhGocHuong(kb.diemXuatPhat, tamMucTieu, ph.yawNeo);
                capNhatDisplay(kb, goc[0], goc[1], kb.scaleHien);
                if (i % 2 == 0) HieuUng.hat(kb.viTri, "END_ROD", 1, 0, 0, 0, 0);

                if (kb.tienDo >= 1.0) {
                    int tieuHao = Math.min(kb.luongKiem, Math.max(0, ph.soKiem - 1));
                    if (tieuHao > 0) {
                        ph.soKiem -= tieuHao;
                        double nhanDot = 1.0 + Math.log10(tieuHao) * 0.45;
                        pl.thiTrien.danh(p, mucTieu, lucMoiThanh * nhanDot);
                        HieuUng.hat(tamMucTieu, "SWEEP_ATTACK", 1, 0.25, 0.25, 0.25, 0);
                        p.getWorld().playSound(tamMucTieu, "entity.player.attack.crit", 0.3f, 1.35f + (float) Math.random() * 0.25f);
                    }
                    // Sau khi đâm trúng: bay mượt quay về vị trí cố định trên trời (animation!)
                    kb.trangThai = 4;
                    kb.tienDo = 0.0;
                    kb.diemXuatPhat = kb.viTri.clone();
                }
            } else if (kb.trangThai == 4) {
                // Animation quay trở lại vị trí cố định trên trời (smooth arc + easing)
                kb.tienDo += 0.065;
                double t = Math.min(1.0, kb.tienDo);
                double easeOut = 1.0 - Math.pow(1.0 - t, 3.0);
                Location moi = noiSuy(kb.diemXuatPhat, kb.viTriKhoa, easeOut);
                // Thêm độ cong nhẹ hướng lên trời để đường quay về tự nhiên
                moi.add(0, Math.sin(t * Math.PI) * 2.5, 0);
                kb.viTri = moi;
                if (t < 0.7) {
                    float[] goc = tinhGocHuong(kb.diemXuatPhat, kb.viTriKhoa, ph.yawNeo);
                    capNhatDisplay(kb, goc[0], goc[1], kb.scaleHien);
                } else {
                    capNhatDisplayTroi(kb, ph.tuoi);
                }
                if (i % 4 == 0) HieuUng.hat(kb.viTri, "END_ROD", 1, 0, 0, 0, 0);
                if (t >= 1.0) {
                    kb.trangThai = 0;
                    kb.tienDo = 0.0;
                    kb.viTri = kb.viTriKhoa.clone();
                    capNhatDisplayTroi(kb, ph.tuoi);
                }
            }
        }

        if (ph.soKiem <= 1) {
            batDauThuHoiVeTay(p, ph, "&e&l✦ Chỉ còn 1 thanh kiếm cuối cùng — đang bay mượt quay về tay!");
        }
    }

    /** Animation mượt đưa mọi thanh kiếm đang bay trở về đúng vị trí khóa cố định trên trời. */
    private void tickThuHoiVeTroi(Player p, Phien ph) {
        boolean conDangBay = false;
        for (int i = 0; i < ph.dsKiem.size(); i++) {
            KiemBay kb = ph.dsKiem.get(i);
            if (kb.entity == null || !kb.entity.isValid()) continue;
            if (kb.trangThai == 4) {
                kb.tienDo += 0.06;
                double t = Math.min(1.0, kb.tienDo);
                double easeOut = 1.0 - Math.pow(1.0 - t, 3.0);
                Location moi = noiSuy(kb.diemXuatPhat, kb.viTriKhoa, easeOut);
                moi.add(0, Math.sin(t * Math.PI) * 2.2, 0);
                kb.viTri = moi;
                if (t < 0.7) {
                    float[] goc = tinhGocHuong(kb.diemXuatPhat, kb.viTriKhoa, ph.yawNeo);
                    capNhatDisplay(kb, goc[0], goc[1], kb.scaleHien);
                } else {
                    capNhatDisplayTroi(kb, ph.tuoi);
                }
                if (t >= 1.0) {
                    kb.trangThai = 0;
                    kb.viTri = kb.viTriKhoa.clone();
                    capNhatDisplayTroi(kb, ph.tuoi);
                } else {
                    conDangBay = true;
                }
            } else if (ph.tuoi % 3 == 0) {
                capNhatDisplayTroi(kb, ph.tuoi);
            }
        }
        if (!conDangBay) {
            ph.pha = Pha.PHAN_TAN_TROI;
        }
    }

    /** Bắt đầu animation thu hồi TẤT CẢ các thanh kiếm hội tụ mượt về tay người chơi. */
    private void batDauThuHoiVeTay(Player p, Phien ph, String thongBao) {
        ph.mucTieuId = null;
        ph.pha = Pha.QUAY_VE_TAY;
        ph.thongBaoCuoi = thongBao;
        for (KiemBay kb : ph.dsKiem) {
            kb.trangThai = 4;
            kb.tienDo = 0.0;
            kb.diemXuatPhat = kb.viTri.clone();
        }
        if (p != null) {
            p.playSound(p.getLocation(), "item.trident.return", 1.0f, 1.5f);
            if (thongBao != null) pl.thanhNho(p, thongBao);
        }
    }

    /** Animation mượt đưa toàn bộ các thanh kiếm hội tụ dần về tay người chơi rồi mới biến mất. */
    private void tickQuayVeTay(Player p, Phien ph) {
        if (ph.dsKiem.isEmpty()) {
            dung(p, p.getUniqueId(), "&e✦ Vạn Kiếm quy vị! Thanh kiếm đã trở về trong tay.");
            return;
        }
        Location tay = p.getEyeLocation().clone().add(0, -0.35, 0);
        int conLai = 0;
        List<KiemBay> xong = new ArrayList<>();
        for (int i = 0; i < ph.dsKiem.size(); i++) {
            KiemBay k = ph.dsKiem.get(i);
            if (k.entity == null || !k.entity.isValid()) {
                xong.add(k);
                continue;
            }
            // Kiếm càng xa bay càng đều, tạo cảm giác cả trời kiếm cuốn vào tay
            double step = (i == 0) ? 0.048 : 0.065 + (i % 5) * 0.008;
            k.tienDo += step;
            double t = Math.min(1.0, k.tienDo);
            double ease = t * t * (3.0 - 2.0 * t); // smoothstep
            Location moi = noiSuy(k.diemXuatPhat, tay, ease);
            // Đường cong nhẹ hội tụ
            moi.add(Math.cos(k.gocTan) * Math.sin(t * Math.PI) * 1.4, Math.sin(t * Math.PI) * 1.2, Math.sin(k.gocTan) * Math.sin(t * Math.PI) * 1.4);
            float[] goc = tinhGocHuong(moi, tay, p.getLocation().getYaw());
            k.viTri = moi;
            float scale = (i == 0) ? Math.max(0.7f, 1.3f * (1.0f - (float) t * 0.4f)) : Math.max(0.05f, 1.3f * (1.0f - (float) t));
            k.scaleHien = scale;
            capNhatDisplay(k, goc[0], goc[1], scale);
            if (i % 8 == 0) HieuUng.hat(moi, "END_ROD", 1, 0.05, 0.05, 0.05, 0.0);

            if (t >= 1.0 || moi.distanceSquared(tay) <= 1.1 * 1.1) {
                xong.add(k);
            } else {
                conLai++;
            }
        }
        if (!xong.isEmpty()) {
            for (KiemBay k : xong) {
                if (k.entity != null) k.entity.remove();
            }
            ph.dsKiem.removeAll(xong);
        }
        if (conLai == 0 || ph.dsKiem.isEmpty()) {
            p.getWorld().playSound(p.getLocation(), "item.trident.return", 1.0f, 1.7f);
            HieuUng.vongXoan(p.getLocation().add(0, 1.0, 0), "END_ROD", 1.4, 20, 0.3);
            dung(p, p.getUniqueId(), "&e&l✦ Vạn Kiếm quy vị! Thanh kiếm đã trở về trong tay.");
        }
    }

    void giay() {
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Phien ph = ds.get(id);
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (ph == null) continue;
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                dung(p, id, null);
                continue;
            }
            if (ph.pha == Pha.QUAY_VE_TAY) continue;
            String trangThai = ph.pha == Pha.BAN_TRUC_TIEP
                    ? " &c[BẮN TRỰC TIẾP TĂNG TỐC]"
                    : ph.pha == Pha.THU_HOI_VE_TROI ? " &b[ĐANG QUAY TRỞ LẠI]" : " &7[Khóa cố định trên trời - Đấm để bắn]";
            if (p.getGameMode() != GameMode.CREATIVE) {
                double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
                double drain = tinhTieuHaoGiay(n, ph, maxLl);
                if (n.linhLuc < drain) {
                    batDauThuHoiVeTay(p, ph, "&cHết linh lực! Vạn kiếm đang bay mượt thu hồi về tay.");
                    T.gui(p, "&cHết linh lực! Thu hồi Vạn Kiếm Quy Tông.");
                    continue;
                }
                n.linhLuc = Math.max(0, n.linhLuc - drain);
                pl.thanhNho(p, "&b✦ Vạn Kiếm: &f" + ph.soKiem + "/" + MAX_KIEM + " thanh" + trangThai + " &8| &c-" + T.so(drain) + " LL/s");
            } else {
                pl.thanhNho(p, "&b✦ Vạn Kiếm: &f" + ph.soKiem + "/" + MAX_KIEM + " thanh" + trangThai);
            }
        }
    }

    private static float[] tinhGocHuong(Location tu, Location den, float yawMacDinh) {
        Vector dir = den.toVector().subtract(tu.toVector());
        if (dir.lengthSquared() < 0.0004) return new float[]{yawMacDinh, 0f};
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.getX(), dir.getZ()));
        Vector norm = dir.normalize();
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, norm.getY()))));
        return new float[]{yaw, pitch};
    }

    private static void capNhatDisplayTroi(KiemBay kb, int tuoi) {
        if (kb.entity == null || !kb.entity.isValid()) return;
        kb.entity.teleport(kb.viTri);
        float spinRad = kb.phaXoay + tuoi * kb.tocDoXoay;
        if (Float.isNaN(kb.spinCu) || Math.abs(spinRad - kb.spinCu) > 0.05f) {
            kb.entity.setTransformation(taoBienDoiCamDat(spinRad, kb.scaleHien));
            kb.spinCu = spinRad;
            kb.yawCu = Float.NaN;
            kb.pitchCu = Float.NaN;
        }
    }

    private static void capNhatDisplay(KiemBay kb, float yaw, float pitch, float scale) {
        if (kb.entity == null || !kb.entity.isValid()) return;
        kb.entity.teleport(kb.viTri);
        kb.entity.setTransformation(taoBienDoi(yaw, pitch, scale));
        kb.yawCu = yaw;
        kb.pitchCu = pitch;
        kb.spinCu = Float.NaN;
    }

    private static Location noiSuy(Location a, Location b, double t) {
        double k = Math.max(0.0, Math.min(1.0, t));
        return new Location(b.getWorld(),
                a.getX() + (b.getX() - a.getX()) * k,
                a.getY() + (b.getY() - a.getY()) * k,
                a.getZ() + (b.getZ() - a.getZ()) * k);
    }

    private ItemDisplay spawnKiem(World w, Location l, ItemStack item, float gocRadHoacYaw, boolean camDat) {
        try {
            Location loc = l.clone();
            loc.setYaw(0f);
            loc.setPitch(0f);
            return w.spawn(loc, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(item);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBillboard(Display.Billboard.FIXED);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(2);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(2);
                d.setViewRange(3.5f);
                d.setTransformation(camDat ? taoBienDoiCamDat(gocRadHoacYaw, 1.3f) : taoBienDoi(gocRadHoacYaw, 0f, 1.3f));
            });
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static Transformation taoBienDoiCamDat(float spinRad, float scale) {
        Quaternionf xoay = new Quaternionf()
                .rotateY(spinRad)
                .rotateX((float) Math.PI)
                .rotateZ((float) (-Math.PI / 4));
        return new Transformation(new Vector3f(0f, 0f, 0f), xoay, new Vector3f(scale, scale, scale), new Quaternionf());
    }

    private static Transformation taoBienDoi(float yawDeg, float pitchDeg, float scale) {
        Quaternionf xoay = new Quaternionf()
                .rotateY((float) Math.toRadians(-yawDeg))
                .rotateX((float) Math.toRadians(pitchDeg))
                .mul(PhiHanh.xoayKiem());
        return new Transformation(new Vector3f(0f, 0f, 0f), xoay, new Vector3f(scale, scale, scale), new Quaternionf());
    }

    private void traKiem(Player p, Phien ph) {
        if (ph == null || ph.kiemDaTra || ph.kiemGoc == null) return;
        ph.kiemDaTra = true;
        if (p == null) return;
        ItemStack tra = ph.kiemGoc.clone();
        if (ph.oKiem >= 0 && ph.oKiem < 9) {
            ItemStack hien = p.getInventory().getItem(ph.oKiem);
            if (hien == null || hien.getType() == Material.AIR) {
                p.getInventory().setItem(ph.oKiem, tra);
                return;
            }
        }
        for (ItemStack d : p.getInventory().addItem(tra).values()) {
            p.getWorld().dropItem(p.getLocation(), d);
        }
    }

    void dung(Player p, String lyDo) {
        if (p == null) return;
        dung(p, p.getUniqueId(), lyDo);
    }

    private void dung(Player p, UUID id, String lyDo) {
        Phien ph = ds.remove(id);
        if (ph == null) return;
        for (KiemBay kb : ph.dsKiem) {
            if (kb.entity != null) kb.entity.remove();
        }
        ph.dsKiem.clear();
        traKiem(p, ph);
        if (p != null && lyDo != null) {
            T.gui(p, lyDo);
        }
    }

    void dungHet() {
        for (UUID id : new ArrayList<>(ds.keySet())) {
            dung(Bukkit.getPlayer(id), id, null);
        }
        if (tacVu != null) {
            tacVu.cancel();
            tacVu = null;
        }
    }
}
