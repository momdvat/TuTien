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
 * V2 (v1.18.0): ba tầng kiếm trận, liên hoàn xạ kiếm khi đấm tiếp, dấu Kiếm Thương, hộ thể tầng trong và Quy Tông Hợp Nhất
 * (Shift + đấm). Luyện Khí cưỡng ép chỉ ra "Bách Kiếm Sơ Quy": 120 kiếm, bán kính 16, thu chiêu bị phản phệ.
 * Nền từ v1.14.0:
 * 1. Rút đúng thanh kiếm đang cầm trên tay (giữ nguyên loại, enchant, model, lore).
 * 2. Mở đầu: Phi kiếm bay thẳng lên trời rồi phân tán ra KHÓA CỐ ĐỊNH vị trí trên một vùng trời cực rộng & cao
 *    (bán kính 4 -> 42 block, cao +8 -> +34 block), mũi hướng thẳng xuống đất (-Y), thân xoay chậm tại chỗ.
 * 3. Đếm chính xác tới 10,000 thanh kiếm (hiển thị 3D mặc định 480, trần 1,000 qua config).
 * 4. Khi khóa mục tiêu: TỪNG THANH MỘT rời vị trí cố định BẮN TRỰC TIẾP vào kẻ thù (không xoay vòng),
 *    tốc độ phóng và tần suất bắn TĂNG DẦN.
 * 5. Kiếm đã phóng ra thì xuyên qua mục tiêu, vỡ thành kiếm quang và mất hẳn (không bay ngược).
 *    Chỉ khi thu chiêu, những thanh CÒN TREO trên trời mới hội tụ về tay người chơi.
 */
final class VanKiem {
    static final int MAX_KIEM = 10000;
    static final int MAX_HIEN_THI_MAC_DINH = 480;
    static final int MAX_HIEN_THI_TRAN = 1000;

    enum Pha {
        BAY_LEN,
        PHAN_TAN_TROI,
        BAN_TRUC_TIEP,
        HOP_NHAT,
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
        /** Trận đã đủ kiếm một lần. Chưa thành thì vẫn nhân đôi trong lúc bắn, tránh đấm sớm làm trận tan ngay. */
        boolean daThanh = false;
        String thongBaoCuoi = null;

        final Location viTriNeo;
        final float yawNeo;
        int cg = 2, maxKiem = MAX_KIEM;            // cảnh giới lúc khai trận và số kiếm tối đa
        final Map<UUID, Integer> kiemThuong = new HashMap<>(); // dấu Kiếm Thương trên từng địch, tối đa 10
        int salvo, lanSalvo = -100, hopTick;
        Location hopDich; double hopLuc;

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
        // 3 = đã đâm xuyên, đang tan thành kiếm quang | 4 = đang được chủ nhân thu hồi về tay
        // 5 = đã tiêu tán, chờ kiếm khí ngưng tụ thanh mới tại vị trí khóa
        int choNgung = 0;
        Vector huongBay = new Vector(0, -1, 0);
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

        final int tang;          // 0 = hộ thể (sát người), 1 = giữa, 2 = đại kiếm vòng ngoài
        final float scaleGoc;

        KiemBay(ItemDisplay entity, Location viTri, int seedIdx, Location neo, boolean soQuy) {
            this.entity = entity;
            this.viTri = viTri.clone();
            Random rng = new Random(seedIdx * 2654435761L + 97L);
            this.gocTan = rng.nextDouble() * Math.PI * 2.0;
            // Ba tầng: trong r 5-12 hộ chủ, giữa r 12-26, ngoài r 26-42 là đại kiếm. Bách Kiếm Sơ Quy chỉ có một tầng r 4-16
            double chon = rng.nextDouble();
            this.tang = soQuy ? 1 : chon < 0.10 ? 0 : chon < 0.62 ? 1 : 2;
            double[] v = soQuy ? new double[]{4, 16, 7, 14} : tang == 0 ? new double[]{5, 12, 2.5, 7} : tang == 1 ? new double[]{12, 26, 10, 22} : new double[]{26, 42, 18, 34};
            this.banKinhTan = Math.sqrt(v[0] * v[0] + rng.nextDouble() * (v[1] * v[1] - v[0] * v[0]));
            this.doCaoTan = v[2] + rng.nextDouble() * (v[3] - v[2]);
            this.scaleGoc = tang == 2 ? 2.5f + rng.nextFloat() : tang == 0 ? 1.5f : 1.3f;
            this.scaleHien = scaleGoc;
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
            if (cu.pha != Pha.QUAY_VE_TAY && cu.pha != Pha.HOP_NHAT) {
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
            pl.thanhNho(p, "&cThiếu linh lực cho Vạn Kiếm Quy Tông: " + T.soLon(n.linhLuc) + "/" + T.soLon(llKichHoat));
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
        boolean soQuy = n.canhGioi <= 1;
        int maxHienThi = soQuy ? Math.min(60, gioiHanHienThi()) : gioiHanHienThi();
        Phien ph = new Phien(id, kiemCam, heldSlot, cap, maxHienThi, neo, yaw);
        ph.cg = Math.max(1, n.canhGioi);
        ph.maxKiem = soQuy ? 120 : n.canhGioi == 2 ? Math.max(100, Math.min(MAX_KIEM, pl.getConfig().getInt("van-kiem.so-kiem-truc-co", 3000))) : MAX_KIEM;

        Location start = p.getEyeLocation().clone().add(p.getLocation().getDirection().multiply(0.6));
        ItemDisplay first = spawnKiem(p.getWorld(), start, kiemCam, 0f, true);
        if (first == null) {
            traKiem(p, ph);
            T.gui(p, "&cKhông thể triệu hồi phi kiếm tại khu vực này!");
            return false;
        }
        ph.dsKiem.add(new KiemBay(first, start, 1, neo, soQuy));
        ds.put(id, ph);
        batTacVu();

        p.getWorld().playSound(p.getLocation(), "item.trident.throw", 1.0f, 1.4f);
        HieuUng.vongXoan(p.getLocation().add(0, 1.0, 0), "END_ROD", 2.0, 28, 3.0);
        T.gui(p, (soQuy ? "&b&l✦ BÁCH KIẾM SƠ QUY! &7Cưỡng ép vận kiếm trận, cực hạn &f" : "&b&l✦ VẠN KIẾM QUY TÔNG! &7Ba tầng kiếm trận, cực hạn &f") + T.so(ph.maxKiem) + " thanh&7.");
        T.gui(p, "&eĐấm &7về phía địch để bắn, đấm tiếp để xả loạt 5-12 thanh. &eShift + đấm&7: Quy Tông Hợp Nhất. &8(Ấn lại để thu hồi)");
        return true;
    }

    double tinhChiPhiKichHoat(NguoiChoi n, int cap, double maxLl) { return Math.max(1, Math.ceil(maxLl * pct("kich-hoat", n.canhGioi, 40, 18, 4.5, 1.1, 0.18) / 100)); }
    /** % linh lực theo từng đại cảnh giới, ví dụ van-kiem.nguyen-anh-kich-hoat. */
    private double pct(String k, int cg, double... md) { int i = Math.max(0, Math.min(4, cg - 1)); return Math.max(0, pl.getConfig().getDouble("van-kiem." + Luat.bac(cg) + "-" + k, md[i])); }

    double tinhTieuHaoGiay(NguoiChoi n, Phien ph, double maxLl) {
        double bac = Math.min(1, Math.log10(Math.max(1, ph.soKiem)) / 4); // càng nhiều kiếm càng tốn, đủ 10.000 thanh thì gấp rưỡi
        return Math.max(1, maxLl * pct("moi-giay", n.canhGioi, 8, 3.5, 0.9, 0.2, 0.035) * (n.canhGioi >= 3 ? 1 + 0.5 * bac : 1) / 100);
    }

    /** Khóa mục tiêu khi người chơi đấm / vung tay về phía đối thủ. */
    void khoaMucTieuBangCuDam(Player p, Entity trucTiep) {
        Phien ph = ds.get(p.getUniqueId());
        if (ph == null || ph.pha == Pha.QUAY_VE_TAY || ph.pha == Pha.BAY_LEN || ph.pha == Pha.HOP_NHAT) return;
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
            // Ngắm lệch đôi chút (chúi xuống đất, mục tiêu đang chạy): kiếm ý tự khóa địch gần tâm ngắm nhất, trong ~11 độ
            if (target == null) {
                double totNhat = 0.98;
                for (Entity e : p.getNearbyEntities(70, 70, 70)) {
                    if (!pl.thiTrien.trung(p, e)) continue;
                    LivingEntity le = (LivingEntity) e;
                    Vector v = le.getLocation().add(0, le.getHeight() * 0.55, 0).toVector().subtract(mat.toVector());
                    double cos = v.lengthSquared() < 0.01 ? 1 : v.normalize().dot(dir);
                    if (cos > totNhat && p.hasLineOfSight(le)) { totNhat = cos; target = le; }
                }
            }
        }
        if (target == null) {
            if (ph.mucTieuId == null) pl.thanhNho(p, "&7Chưa có địch trong tầm ngắm, hãy nhìn về phía địch rồi vung tay.");
            return;
        }

        boolean mucTieuMoi = ph.mucTieuId == null || !ph.mucTieuId.equals(target.getUniqueId()) || ph.pha != Pha.BAN_TRUC_TIEP;
        ph.mucTieuId = target.getUniqueId();
        ph.pha = Pha.BAN_TRUC_TIEP;
        // Đấm tiếp vào mục tiêu đã khóa: xả cả loạt kiếm cùng lúc
        if (!mucTieuMoi) {
            if (ph.tuoi - ph.lanSalvo < 8) return;
            ph.lanSalvo = ph.tuoi;
            ph.salvo = ph.cg <= 1 ? 5 : 5 + (int) (Math.random() * 8);
            p.getWorld().playSound(p.getLocation(), "item.trident.riptide_1", 0.9f, 1.5f);
            return;
        }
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

            if (ph.pha == Pha.HOP_NHAT) {
                tickHopNhat(p, ph);
                continue;
            }
            hoThe(p, ph);

            // Giai đoạn thu hồi mượt tất cả kiếm về tay người chơi
            if (ph.pha == Pha.QUAY_VE_TAY) {
                tickQuayVeTay(p, ph);
                continue;
            }

            // Nhân đôi số lượng kiếm tới cực hạn 10,000 thanh khi đang phân tán
            if ((ph.pha == Pha.PHAN_TAN_TROI || (ph.pha == Pha.BAN_TRUC_TIEP && !ph.daThanh)) && ph.soKiem < ph.maxKiem) {
                ph.demNhanDoi++;
                if (ph.demNhanDoi >= ph.chuKyNhanDoi) {
                    ph.demNhanDoi = 0;
                    int truoc = ph.soKiem;
                    ph.soKiem = Math.min(ph.maxKiem, ph.soKiem * 2);
                    ph.chuKyNhanDoi = Math.max(2, (int) Math.round(ph.chuKyNhanDoi * 0.78));

                    int mucHienThi = Math.min(ph.maxHienThi, ph.soKiem);
                    int canThem = mucHienThi - ph.dsKiem.size();
                    Location tamSpawn = new Location(ph.viTriNeo.getWorld(), ph.viTriNeo.getX(), ph.viTriNeo.getY() + 18.0, ph.viTriNeo.getZ());
                    for (int i = 0; i < canThem; i++) {
                        int idx = ph.dsKiem.size();
                        KiemBay kb = new KiemBay(null, tamSpawn, idx + 1, ph.viTriNeo, ph.cg <= 1);
                        Location spawnLoc = tamSpawn.clone().add(
                                Math.cos(kb.gocTan) * 1.2,
                                (idx % 7) * 0.35,
                                Math.sin(kb.gocTan) * 1.2
                        );
                        if (ph.pha == Pha.BAN_TRUC_TIEP) spawnLoc = kb.viTriKhoa.clone();
                        kb.viTri = spawnLoc;
                        ItemDisplay d = spawnKiem(p.getWorld(), spawnLoc, ph.kiemGoc, kb.phaXoay, true);
                        if (d != null) {
                            kb.entity = d;
                            ph.dsKiem.add(kb);
                        }
                    }
                    float pitchAm = 1.0f + Math.min(1.0f, (float) Math.log10(ph.soKiem) * 0.25f);
                    p.getWorld().playSound(tamSpawn, "item.trident.return", 0.75f, pitchAm);
                    if (ph.soKiem >= ph.maxKiem) ph.daThanh = true;
                    if (ph.soKiem >= ph.maxKiem && truoc < ph.maxKiem) {
                        HieuUng.vongXoan(tamSpawn, "END_ROD", 12.0, 64, 1.2);
                        p.getWorld().playSound(ph.viTriNeo, "entity.ender_dragon.growl", 0.9f, 1.4f);
                        pl.thanhNho(p, (ph.cg <= 1 ? "&b&l✦ BÁCH KIẾM TỀ XUẤT! &e" : "&6&l✦ VẠN KIẾM ĐẠI THÀNH! &e") + T.so(ph.maxKiem) + " phi kiếm đã giăng kín bầu trời!");
                    }
                }
            }

            // Giai đoạn 2: Bay ra vị trí KHÓA CỐ ĐỊNH trên bầu trời, mũi hướng xuống đất, thân xoay chậm tại chỗ
            if (ph.pha == Pha.PHAN_TAN_TROI) {
                int total = ph.dsKiem.size();
                for (int i = 0; i < total; i++) tickTan(p, ph, ph.dsKiem.get(i), i);
                boolean capNhatLuotNay = (ph.tuoi % 2 == 0) || total <= 80;
                if (capNhatLuotNay) {
                    for (int i = 0; i < total; i++) {
                        KiemBay kb = ph.dsKiem.get(i);
                        if (kb.trangThai == 3 || kb.trangThai == 5) continue;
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
            if (ph.soKiem <= 1 && ph.daThanh) {
                batDauThuHoiVeTay(p, ph, "&e&l✦ Chỉ còn 1 thanh kiếm cuối cùng — đang bay mượt quay về tay!");
            } else {
                // Chuyển sang pha thu hồi mượt về vị trí cố định trên trời
                // Kiếm đã xuất chiêu thì không quay đầu: lao nốt một đoạn rồi tan thành kiếm quang
                for (KiemBay kb : ph.dsKiem) if (kb.trangThai == 1) batDauTan(kb);
                ph.pha = Pha.PHAN_TAN_TROI;
                pl.thanhNho(p, "&b✦ Mục tiêu đã ngã xuống! Còn &f" + ph.soKiem + " thanh&b treo trên trời.");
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
        if (ph.salvo > 0) { soPhongLuotNay += ph.salvo; ph.salvo = 0; }
        if (ph.tuoi % 40 == 0) p.getWorld().playSound(ph.viTriNeo.clone().add(0, 16, 0), "block.amethyst_block.resonate", 1.6f, 1.6f); // kiếm ngân cộng minh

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
        double lucMoiThanh = Math.max(1.0, lucCoBan * 0.14 * (ph.cg <= 1 ? 0.9 : 1.0));

        int total = ph.dsKiem.size();
        boolean capNhatTroi = (ph.tuoi % 3 == 0) || total <= 80;

        for (int i = 0; i < total; i++) {
            KiemBay kb = ph.dsKiem.get(i);
            if (tickTan(p, ph, kb, i)) continue;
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
                        int dau = ph.kiemThuong.getOrDefault(mucTieu.getUniqueId(), 0);
                        pl.thiTrien.danh(p, mucTieu, lucMoiThanh * nhanDot * (1 + 0.06 * dau));
                        ph.kiemThuong.put(mucTieu.getUniqueId(), Math.min(10, dau + 1));
                        HieuUng.hat(tamMucTieu, "SWEEP_ATTACK", 1, 0.25, 0.25, 0.25, 0);
                        p.getWorld().playSound(tamMucTieu, "entity.player.attack.crit", 0.3f, 1.35f + (float) Math.random() * 0.25f);
                    }
                    batDauTan(kb); // xuyên qua mục tiêu rồi tan biến, không giật ngược
                }
            }
        }

        if (ph.soKiem <= 1 && ph.daThanh) {
            batDauThuHoiVeTay(p, ph, "&e&l✦ Chỉ còn 1 thanh kiếm cuối cùng — đang bay mượt quay về tay!");
        }
    }

    private static void batDauTan(KiemBay kb) {
        Location tu = kb.diemXuatPhat == null ? kb.viTriKhoa : kb.diemXuatPhat;
        Vector v = kb.viTri.toVector().subtract(tu.toVector());
        kb.huongBay = v.lengthSquared() < 0.01 ? new Vector(0, -1, 0) : v.normalize();
        kb.trangThai = 3;
        kb.tienDo = 0.0;
    }

    /** Kiếm đã đâm xuyên: lao thêm một đoạn, mảnh dần rồi vỡ thành kiếm quang và MẤT HẲN. Trả về true nếu đã xử lý. */
    private boolean tickTan(Player p, Phien ph, KiemBay kb, int i) {
        if (kb.trangThai == 3) {
            kb.tienDo += 0.2;
            boolean xong = kb.tienDo >= 1.0 || kb.entity == null || !kb.entity.isValid();
            if (!xong) {
                Location toi = kb.viTri.clone().add(kb.huongBay.clone().multiply(0.9));
                xong = toi.getBlock().getType().isSolid();
                if (!xong) {
                    kb.viTri = toi;
                    float[] goc = tinhGocHuong(toi, toi.clone().add(kb.huongBay), ph.yawNeo);
                    capNhatDisplay(kb, goc[0], goc[1], (float) (kb.scaleGoc * (1.0 - kb.tienDo * 0.8)));
                }
            }
            if (xong) {
                if (kb.entity != null) kb.entity.remove();
                kb.entity = null;
                HieuUng.hat(kb.viTri, "END_ROD", 3, 0.1, 0.1, 0.1, 0.05);
                if (i % 3 == 0) HieuUng.hatMau(kb.viTri, 170, 225, 255, 1.3f, 4, 0.25, 0.25, 0.25);
                kb.trangThai = 5;
                kb.choNgung = 24 + i % 24;
            }
            return true;
        }
        if (kb.trangThai == 5) {
            if (kb.choNgung-- > 0) return true;
            // Còn đủ kiếm trong trận thì kiếm khí ngưng tụ một thanh MỚI trên trời (không phải thanh cũ bay về)
            int conHien = 0;
            for (KiemBay x : ph.dsKiem) if (x.trangThai != 5) conHien++;
            if (conHien >= Math.min(ph.maxHienThi, ph.soKiem)) { kb.choNgung = 20; return true; }
            kb.viTri = kb.viTriKhoa.clone();
            kb.scaleHien = kb.scaleGoc;
            kb.spinCu = Float.NaN;
            kb.entity = spawnKiem(p.getWorld(), kb.viTri, ph.kiemGoc, kb.phaXoay, true);
            if (kb.entity == null) { kb.choNgung = 20; return true; }
            HieuUng.hat(kb.viTri, "END_ROD", 1, 0.05, 0.05, 0.05, 0.01);
            kb.trangThai = 0;
            return true;
        }
        return false;
    }

    /** Địch độn thổ thoát thân: mọi kiếm trận đang khóa người này đều mất mục tiêu. */
    void boKhoa(UUID id) { for (Phien ph : ds.values()) if (id.equals(ph.mucTieuId)) ph.mucTieuId = null; }

    private boolean coHoThe(Player p, Phien ph) {
        return ph != null && ph.cg >= 2 && (ph.pha == Pha.PHAN_TAN_TROI || ph.pha == Pha.BAN_TRUC_TIEP) && ph.viTriNeo.getWorld() == p.getWorld() && ph.viTriNeo.distanceSquared(p.getLocation()) <= 14 * 14;
    }
    /** Một thanh ở tầng trong lao ra đỡ rồi vỡ thành kiếm quang; chỗ trống sẽ tự ngưng tụ lại. */
    private boolean xuatHoVe(Phien ph, Location l) {
        for (KiemBay kb : ph.dsKiem) {
            if (kb.tang != 0 || kb.trangThai != 0) continue;
            kb.diemXuatPhat = kb.viTri.clone(); kb.viTri = l.clone(); batDauTan(kb);
            l.getWorld().playSound(l, "item.shield.block", 0.9f, 1.6f);
            HieuUng.hat(l, "CRIT", 10, 0.2, 0.2, 0.2, 0.2);
            return true;
        }
        return false;
    }
    private void hoThe(Player p, Phien ph) {
        if (!coHoThe(p, ph)) return;
        for (Entity e : p.getNearbyEntities(5, 5, 5)) {
            if (!(e instanceof Projectile j) || j.getShooter() == p || !j.isValid() || j instanceof EnderPearl || j instanceof FishHook || j instanceof AbstractArrow a && a.isInBlock()) continue;
            if (!(j.getShooter() instanceof LivingEntity) || j.getVelocity().lengthSquared() < 0.01) continue;
            if (!xuatHoVe(ph, j.getLocation())) return;
            j.remove();
        }
    }
    /** Hệ số sát thương cận chiến nhận vào khi có kiếm hộ thể. */
    double doDon(Player p) {
        Phien ph = ds.get(p.getUniqueId());
        return coHoThe(p, ph) && xuatHoVe(ph, p.getLocation().add(0, 1.2, 0)) ? 0.8 : 1;
    }

    /** Quy Tông Hợp Nhất: toàn bộ kiếm còn treo hợp thành một cự kiếm bổ xuống rồi kết thúc chiêu. */
    void hopNhat(Player p) {
        Phien ph = ds.get(p.getUniqueId()); NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (ph == null || n == null || ph.pha != Pha.PHAN_TAN_TROI && ph.pha != Pha.BAN_TRUC_TIEP) return;
        if (ph.soKiem < 16) { pl.thanhNho(p, "&7Kiếm còn quá ít, chưa đủ để hợp nhất (cần 16)."); return; }
        Entity e = ph.mucTieuId == null ? null : Bukkit.getEntity(ph.mucTieuId);
        Location dich = e != null && e.isValid() && e.getWorld() == p.getWorld() && e.getLocation().distanceSquared(p.getLocation()) <= 70 * 70 ? e.getLocation() : pl.phapThuat.ngam(p, 60);
        if (p.getGameMode() != GameMode.CREATIVE) {
            double can = ph.cg <= 1 ? n.linhLuc : Luat.tonLl(15, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
            if (n.linhLuc < can) { pl.thanhNho(p, "&cThiếu linh lực để hợp nhất: " + T.soLon(n.linhLuc) + "/" + T.soLon(can)); return; }
            n.linhLuc = Math.max(0, n.linhLuc - can);
        }
        double coBan = ThanThong.VAN_KIEM_QUY_TONG.goc * 0.14 * ThanThong.nhan(ph.cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId());
        ph.hopLuc = coBan * (ph.cg <= 1 ? 4.5 : 10 + 4 * Math.min(1, ph.soKiem / (double) ph.maxKiem));
        ph.hopDich = PhapThuat.san(dich); ph.hopTick = 0; ph.pha = Pha.HOP_NHAT;
        for (KiemBay kb : ph.dsKiem) kb.diemXuatPhat = kb.viTri.clone();
        p.getWorld().playSound(p.getLocation(), "block.bell.resonate", 2f, 0.6f);
        pl.thanhNho(p, "&f&l✦ QUY TÔNG HỢP NHẤT ✦");
    }
    private void tickHopNhat(Player p, Phien ph) {
        Location tam = ph.hopDich.clone().add(0, ph.cg <= 1 ? 13 : 20, 0); int T0 = 6, T1 = 28; ph.hopTick++;
        double k = Math.max(0, Math.min(1, (ph.hopTick - T0) / (double) (T1 - T0))), ease = k * k * k;
        for (KiemBay kb : ph.dsKiem) {
            if (kb.entity == null || !kb.entity.isValid()) continue;
            double r = kb.diemXuatPhat.distance(tam) * (1 - ease), a = kb.gocTan + ease * 7; // xoắn ốc tụ về một điểm
            Location thang = noiSuy(kb.diemXuatPhat, tam, ease);
            kb.viTri = k <= 0 ? kb.diemXuatPhat.clone() : thang.add(Math.cos(a) * r * 0.3 * Math.sin(k * Math.PI), 0, Math.sin(a) * r * 0.3 * Math.sin(k * Math.PI));
            if ((ph.hopTick + kb.phaXoay * 10) % 2 < 1 || ph.dsKiem.size() <= 80) { float[] g = tinhGocHuong(kb.viTri, tam, ph.yawNeo); capNhatDisplay(kb, g[0], g[1], (float) (kb.scaleHien * (1 - 0.5 * ease))); }
        }
        if (ph.hopTick % 5 == 0) p.getWorld().playSound(tam, "item.trident.return", 1.4f, 0.6f + (float) k);
        if (ph.hopTick < T1) return;
        boolean lon = ph.cg >= 2; double luc = ph.hopLuc, S = lon ? 15 : 7; Location g = ph.hopDich.clone(); Material kiem = ph.kiemGoc.getType();
        Vector h = PhapTuong.phang(g.toVector().subtract(p.getLocation().toVector())), f = PhapTuong.phai(h); int dai = lon ? 25 : 10;
        dung(p, p.getUniqueId(), "&e✦ Vạn kiếm quy nhất! Thanh kiếm đã trở về trong tay.");
        pl.phapThuat.pt.dien(p, null, 64, c -> {
            if (c.t == 0) { c.vat(kiem, tam, 0xE0F4FF); c.chu("萬劍歸宗", 0xFFE9A0, tam); for (int i = 0; i < 10; i++) c.vat(Material.LIGHT_BLUE_STAINED_GLASS, g, 0xBFE8FF); HieuUng.hat(tam, "FLASH", 1, 0, 0, 0, 0); c.tieng(g, "block.beacon.activate", 2, 0.5); }
            double hien = PhapTuong.ham(c.doan(0, 6)), roi = PhapTuong.vut(c.doan(12, 17)), tan = 1 - PhapTuong.em(c.doan(26, 44)), cao = PhapTuong.noi(tam, g, roi).getY();
            Location l = g.clone(); l.setY(cao + S * 0.35 * (1 - roi) + S * 0.3 * roi);
            c.vat.get(0).dat(l, PhapTuong.doc(new Vector(0, -1, 0)), S * hien * tan, S * 1.3 * hien * tan, S * hien * tan);
            c.vat.get(1).dat(g.clone().add(0, 0.1, 0), PhapTuong.ngua(c.t * 0.03), (lon ? 16 : 8) * hien * (1 - c.doan(50, 62)));
            if (c.t < 12 && c.t % 4 == 0) for (LivingEntity e : pl.thiTrien.quanh(p, g, lon ? 9 : 5, null)) e.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW, 10, 3, false, true, false));
            if (c.t < 12 && c.t % 2 == 0) PhapTuong.vong(g, (lon ? 9 : 5) * (1 - c.t * 0.04), 0xBFE8FF, 1.8f, 40, c.t * 0.1);
            if (c.t == 17) {
                c.trung(g, lon ? 7 : 4, luc, true, null);
                for (int i = 1; i <= dai / 2; i++) for (int b = -1; b <= 1; b += 2) c.trung(PhapThuat.san(PhapTuong.cong(g, h, i * b)), 2.4, luc * 0.6, true, null);
                HieuUng.hat(g.clone().add(0, 1, 0), "EXPLOSION_HUGE", 2, 2, 0.3, 2, 0); HieuUng.hat(g.clone().add(0, 1, 0), "FLASH", 2, 1, 0, 1, 0);
                c.tieng(g, "entity.lightning_bolt.thunder", 2, 0.5); c.tieng(g, "entity.generic.explode", 2, 0.5); c.tieng(g, "block.anvil.land", 1.4, 0.45);
                pl.docQuyen.daBat(p, g, lon ? 6 : 3, lon ? 22 : 10);
            }
            // rãnh kiếm quang trên mặt đất
            double ranh = PhapTuong.ham(c.doan(17, 22)) * (1 - PhapTuong.em(c.doan(44, 63)));
            for (int i = 0; i < 10; i++) c.vat.get(2 + i).dat(PhapTuong.cong(g, h, (i - 4.5) * dai / 10.0 * ranh).add(0, 0.1, 0), PhapTuong.nhin(h), 0.6 * ranh, 0.25 * ranh, dai / 10.0 * ranh);
            if (c.t >= 17 && c.t < 32) PhapThuat.song(g, (c.t - 17) * (lon ? 1.0 : 0.6), 0xD0F0FF, 2.4f);
        });
    }

    /** Bắt đầu animation thu hồi TẤT CẢ các thanh kiếm hội tụ mượt về tay người chơi. */
    private void batDauThuHoiVeTay(Player p, Phien ph, String thongBao) {
        ph.mucTieuId = null;
        ph.pha = Pha.QUAY_VE_TAY;
        ph.thongBaoCuoi = thongBao;
        // Chỉ thu những thanh còn treo trên trời; thanh đã phóng ra thì tan tại chỗ
        ph.dsKiem.removeIf(kb -> {
            if (kb.trangThai == 0) return false;
            if (kb.entity != null && kb.entity.isValid()) {
                HieuUng.hat(kb.viTri, "END_ROD", 3, 0.15, 0.15, 0.15, 0.04);
                kb.entity.remove();
            }
            return true;
        });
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
            float scale = (i == 0) ? Math.max(0.7f, 1.3f * (1.0f - (float) t * 0.4f)) : Math.max(0.05f, k.scaleGoc * (1.0f - (float) t));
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
            if (ph.pha == Pha.QUAY_VE_TAY || ph.pha == Pha.HOP_NHAT) continue;
            String trangThai = ph.pha == Pha.BAN_TRUC_TIEP
                    ? " &c[BẮN TRỰC TIẾP TĂNG TỐC]"
                    : " &7[Khóa cố định trên trời - Đấm để bắn]";
            if (p.getGameMode() != GameMode.CREATIVE) {
                double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
                double drain = tinhTieuHaoGiay(n, ph, maxLl);
                if (n.linhLuc < drain) {
                    batDauThuHoiVeTay(p, ph, "&cHết linh lực! Vạn kiếm đang bay mượt thu hồi về tay.");
                    T.gui(p, "&cHết linh lực! Thu hồi Vạn Kiếm Quy Tông.");
                    continue;
                }
                n.linhLuc = Math.max(0, n.linhLuc - drain);
                pl.thanhNho(p, "&b✦ Vạn Kiếm: &f" + ph.soKiem + "/" + ph.maxKiem + " thanh" + trangThai + " &8| &c" + Luat.truLl(drain, maxLl) + "/s");
            } else {
                pl.thanhNho(p, "&b✦ Vạn Kiếm: &f" + ph.soKiem + "/" + ph.maxKiem + " thanh" + trangThai);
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
            kb.entity.setTransformation(taoBienDoiTang(kb, spinRad));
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

    /** Tầng trong chĩa mũi về chủ nhân, tầng giữa nghiêng 30 độ, tầng ngoài treo dọc trời. */
    private static Transformation taoBienDoiTang(KiemBay kb, float spinRad) {
        if (kb.tang == 0) return taoBienDoi((float) Math.toDegrees(Math.atan2(Math.cos(kb.gocTan), -Math.sin(kb.gocTan))), 20f, kb.scaleHien);
        if (kb.tang == 2) return taoBienDoiCamDat(spinRad, kb.scaleHien);
        Quaternionf xoay = new Quaternionf().rotateY(spinRad).rotateX((float) (Math.PI - Math.PI / 6)).rotateZ((float) (-Math.PI / 4));
        return new Transformation(new Vector3f(), xoay, new Vector3f(kb.scaleHien, kb.scaleHien, kb.scaleHien), new Quaternionf());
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
        if (p != null && lyDo != null && ph.cg <= 1 && p.getGameMode() != GameMode.CREATIVE) pl.docQuyen.phanPhe(p, 5);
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
