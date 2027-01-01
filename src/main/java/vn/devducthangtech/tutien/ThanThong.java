package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Locale;

/**
 * Hệ thống Thần Thông riêng biệt (trang bị vào 5 ô Z, X, C, V, B).
 * v1.14.0: Cân bằng lại chỉ số sát thương & tiêu hao linh lực mạnh theo cảnh giới và mức sát thương.
 */
enum ThanThong {
    THIEN_PHAT_LOI("Thiên Phạt Lôi Kiếp", "Giáng 3 đạo thiên lôi oanh tạc mục tiêu đang nhìn, lôi vân lan 25-50 ô", Material.TRIDENT, 1, 7, 20, 18, 36, 0),
    VAN_KIEM_QUY_TONG("Vạn Kiếm Quy Tông", "Ba tầng kiếm trận kín trời. Đấm để bắn, đấm tiếp xả loạt, Shift + đấm hợp nhất thành cự kiếm. Luyện Khí tầng 7 học được bản Bách Kiếm.", Material.NETHERITE_SWORD, 1, 7, 12, 16, 28, 1),
    PHAP_THIEN_TUONG_DIA("Pháp Thiên Tượng Địa", "Hóa pháp thân khổng lồ: bước đi địa chấn, vung tay cự chưởng, Shift giữa không trung giáng địa. Luyện Khí tầng 7 học được bản hư ảnh.", Material.TOTEM_OF_UNDYING, 1, 7, 24, 30, 0, 2),
    TINH_THAN_HO_THE("Tinh Thần Hộ Thể", "Ngưng tụ tinh quang hộ thuẫn giảm 57-75% sát thương trong 25-90 giây", Material.NETHER_STAR, 1, 8, 18, 28, 0, 3),
    PHA_KHONG_DON("Phá Không Độn", "Xé rách không gian lướt tới 16-32 ô, chém xuyên kẻ địch trên đường", Material.ENDER_PEARL, 2, 1, 20, 14, 24, 4),
    LOI_HAI("Lôi Hải", "Mở giới vực bán kính 100-200 ô: sét giáng dày đặc khắp vực, mọi kẻ địch bên trong đều trúng. Ấn lại để tắt.", Material.LIGHTNING_ROD, 1, 9, 8, 0, 26, 4),
    KIEM_VUC_PHONG_THIEN("Kiếm Vực Phong Thiên", "Mở kiếm vực 50-100 ô: vòng kiếm quang quay trên không chém liên hoàn 4s", Material.DIAMOND_SWORD, 1, 7, 18, 0, 16, 0),
    TAM_HOA_TU_DINH("Tam Hoa Tụ Đỉnh", "3 đóa linh hoa tụ đỉnh: hồi 35% HP, tăng uy lực 30-120 giây, hộ thể 45%", Material.FLOWERING_AZALEA, 1, 5, 16, 0, 0, 2),
    BAN_CO_KAI_THIEN("Bàn Cổ Khai Thiên", "Hư ảnh cự phủ khổng lồ bổ xuống tạo sóng xung kích 40-80 ô", Material.NETHERITE_AXE, 1, 8, 24, 0, 42, 1),
    THUAT_SU_DU_THIEN("Súc Địa Thành Thốn", "Co rút không gian lướt siêu tốc 24-40 ô, để lại tàn ảnh ánh sao", Material.FEATHER, 1, 6, 16, 0, 18, 4),
    HUYET_MA_PHUONG_HOANG("Huyết Ma Phượng Hoàng", "Triệu hư ảnh phượng hoàng huyết hỏa bay 70-180 ô rồi nổ lan 25-50 ô & hút 20% HP", Material.FIRE_CHARGE, 1, 8, 24, 0, 38, 0),
    NGU_HANH_DIET_THE("Ngũ Hành Diệt Thế", "5 trụ quang Kim-Mộc-Thủy-Hỏa-Thổ hội tụ rồi nổ ngũ sắc 75-150 ô", Material.NETHER_STAR, 1, 9, 26, 0, 46, 3),
    LOI_KIEM("Lôi Kiếm Oanh Thiên", "Vạn đạo lôi kiếm oanh tạc: Trúc Cơ phủ kín 100 ô, 8 đợt dày đặc theo vành, lưới, xoắn ốc. Luyện Khí 60 ô, 5 đợt", Material.LIGHTNING_ROD, 1, 8, 28, 0, 44, 1);

    static final int MAX = 10;
    /** Bản đủ thuộc về Trúc Cơ; Luyện Khí gượng ra thì tốn hơn, yếu hơn và phản phệ nhẹ. */
    boolean banDuTrucCo() { return switch (this) { case THIEN_PHAT_LOI, TINH_THAN_HO_THE, LOI_HAI, BAN_CO_KAI_THIEN, HUYET_MA_PHUONG_HOANG, NGU_HANH_DIET_THE, LOI_KIEM -> true; default -> false; }; }
    static double nhanLuyenKhi(NguoiChoi n, ThanThong t) { return n.canhGioi <= 1 && t.banDuTrucCo() ? CanBang.so("than-thong.luyen-khi-uy-luc", 0.6) : 1; }
    static final int SO_O = 5;
    static final String[] PHIM = {"Z", "X", "C", "V", "B"};

    final String ten, moTa;
    final Material icon;
    final int canhGioi, tang, linhLuc, hoiChieu, oGoiY;
    final double goc;

    ThanThong(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc, int oGoiY) {
        this.ten = ten;
        this.moTa = moTa;
        this.icon = icon;
        this.canhGioi = cg;
        this.tang = tang;
        this.linhLuc = ll;
        this.hoiChieu = cd;
        this.goc = goc;
        this.oGoiY = oGoiY;
    }

    /** Phân loại 2 dạng thần thông rõ ràng: Bật/Tắt (công tắc) và Dùng Ngay (không bật/tắt). */
    boolean laCongTac() {
        return this == VAN_KIEM_QUY_TONG || this == PHAP_THIEN_TUONG_DIA || this == LOI_HAI;
    }

    String tenPhanLoai() {
        return laCongTac() ? "&a[BẬT/TẮT]" : "&e[DÙNG NGAY]";
    }

    boolean dangBat(TuTienPlugin pl, java.util.UUID id) {
        if (pl == null || id == null || !laCongTac()) return false;
        return switch (this) {
            case VAN_KIEM_QUY_TONG -> pl.vanKiem != null && pl.vanKiem.dangBat(id);
            case PHAP_THIEN_TUONG_DIA -> pl.phapThien != null && pl.phapThien.dangBat(id);
            case LOI_HAI -> pl.loiHai != null && pl.loiHai.dangBat(id);
            default -> false;
        };
    }

    static double nhan(int cap) { return 1.0 + 0.22 * (cap - 1); }

    int linhLuc(int cap) {
        return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.75, 1.0 - 0.025 * (cap - 1))));
    }

    /** % linh lực tối đa, mốc chuẩn đặt ở Trúc Cơ (hoặc cảnh giới gốc nếu cao hơn); càng vượt cảnh giới càng nhẹ, xem Luat.nhanMana. */
    double tinhTieuHao(int cap, int canhGioiNguoi, int tangNguoi, double maxLl) {
        double pct = switch (this) { case PHAP_THIEN_TUONG_DIA -> canhGioiNguoi <= 1 ? 45 : 24; case THIEN_PHAT_LOI -> 26; case PHA_KHONG_DON -> 24; case TINH_THAN_HO_THE -> 22; case LOI_KIEM -> 28; default -> 15; };
        if (canhGioiNguoi <= 1 && banDuTrucCo()) pct = Math.min(75, pct * CanBang.so("than-thong.luyen-khi-ton-them", 2));
        return Luat.tonLl(pct * Math.max(0.775, 1 - 0.025 * (cap - 1)), Math.max(2, canhGioi), canhGioiNguoi, maxLl);
    }

    double hoiChieu(int cap) { return 0.0; }
    static long giaNang(int cap) { return 15L * cap * cap; }

    static int chiSoPhim(String s) {
        if (s == null) return -1;
        return switch (s.toUpperCase(Locale.ROOT)) {
            case "Z", "1", "5" -> 0;
            case "X", "2", "6" -> 1;
            case "C", "3", "7" -> 2;
            case "V", "4", "8" -> 3;
            case "B", "9" -> 4;
            default -> -1;
        };
    }

    static ThanThong tim(String s) {
        if (s == null) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return null; }
    }

    private static void w0(Player p) { p.getWorld().playSound(p.getLocation(), "entity.generic.explode", 1f, 0.7f); }

    static void thiTrien(TuTienPlugin pl, Player p, ThanThong tt) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return;
        if (n.camLangDen > System.currentTimeMillis()) { pl.thanhNho(p, "&5Bị sóng âm chấn hồn, chưa thể vận thần thông!"); return; }
        Integer cap = n.thanThong.get(tt);
        if (cap == null) {
            T.gui(p, "&cChưa lĩnh ngộ thần thông &f" + tt.ten + "&c!");
            return;
        }
        if (!(tt.laCongTac() && tt.dangBat(pl, p.getUniqueId())) && pl.batTat.chan(p, n, BatTat.khoa(tt))) return;
        if (tt == KIEM_VUC_PHONG_THIEN && !pl.phapThuat.duKiem(p)) return; // chặn trước cả phản phệ vượt cảnh giới
        long gio = System.currentTimeMillis();
        boolean xoaCd = pl.getConfig().getBoolean("ky-nang.xoa-het-cd", true);
        if (!xoaCd) {
            long het = n.hoiChieuThanThong.getOrDefault(tt, 0L);
            if (!n.boHoiChieu && het > gio) {
                pl.thanhNho(p, "&d" + tt.ten + " còn " + T.so((het - gio) / 1000.0) + "s");
                return;
            }
        }
        // Nghịch thiên thi triển: hơn một đại cảnh giới thì gượng được, hơn hai thì thân thể không chứa nổi đạo vận
        int lech = p.getGameMode() == GameMode.CREATIVE || n.canhGioi == 0 ? 0 : tt.canhGioi - UyAp.canhGioiThuc(n);
        if (lech >= 2 && !(tt.laCongTac() && tt.dangBat(pl, p.getUniqueId()))) {
            if (!n.hoMachDan) {
                p.setHealth(Math.max(1, p.getHealth() - pl.mauToiDa(p) * 0.30));
                HieuUng.nangCapHong(p); w0(p);
                T.gui(p, "&4✖ " + tt.ten + " vượt quá hai đại cảnh giới! &cĐạo vận nổ ngược, mất 30% máu. &7(Hộ Mạch Đan có thể gánh thay một lần)");
                return;
            }
            n.hoMachDan = false; T.gui(p, "&eHộ Mạch Đan tan ra, gánh thay một lần nghịch thiên thi triển.");
        }
        if (tt == VAN_KIEM_QUY_TONG) {
            if (pl.vanKiem.kichHoatHoacTat(p, n, cap)) {
                if (pl.vanKiem.dangBat(p.getUniqueId())) pl.anhChieu.thanThong(p, tt, p.getLocation(), p.getLocation());
                pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
            }
            return;
        }
        if (tt == LOI_HAI) {
            if (pl.loiHai.batTat(p, n, cap)) {
                if (pl.loiHai.dangBat(p.getUniqueId())) pl.anhChieu.thanThong(p, tt, p.getLocation(), p.getLocation());
                pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
            }
            return;
        }
        if (tt == PHAP_THIEN_TUONG_DIA && pl.phapThien.dangBat(p.getUniqueId())) {
            pl.phapThien.tat(p, "&e✦ Đã thu hồi Pháp Thiên Tượng Địa, thân thể trở về bình thường.");
            return;
        }
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        double llCan = tt.tinhTieuHao(cap, n.canhGioi, n.tang, maxLl);
        boolean cuongEp = lech >= 1 && tt != PHAP_THIEN_TUONG_DIA; // Pháp Thiên có bản hư ảnh riêng cho Luyện Khí
        double rutMau = 0;
        if (cuongEp) {
            llCan = Math.ceil(llCan * 1.8);
            rutMau = Math.max(0, llCan - n.linhLuc) / Math.max(1, maxLl) * pl.mauToiDa(p); // thiếu bao nhiêu % linh lực thì đốt bấy nhiêu % máu
            if (rutMau >= p.getHealth() - 1) { pl.thanhNho(p, "&cLinh lực lẫn khí huyết đều không đủ để cưỡng ép " + tt.ten + "!"); return; }
        }
        if (!cuongEp && p.getGameMode() != GameMode.CREATIVE && llCan > 0 && n.linhLuc < llCan) {
            pl.thanhNho(p, "&cThiếu linh lực cho " + tt.ten + ": " + T.soLon(n.linhLuc) + "/" + T.soLon(llCan));
            return;
        }
        if (tt == PHA_KHONG_DON && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) {
            T.gui(p, "&cKhông thể thi triển Phá Không Độn khi đang ngồi thiền hoặc độ kiếp!");
            return;
        }

        double luc = tt.goc * nhan(cap) * nhanLuyenKhi(n, tt) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * pl.phapThien.heSoSatThuong(p.getUniqueId());
        World w = p.getWorld();
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        Location tuDau = p.getLocation(), ngam = pl.phapThuat.ngam(p, 32); double tamT = CanBang.tamThan(pl, p), hut = Math.min(tamT, 50); int bacCg = Math.max(1, n.canhGioi);

        switch (tt) {
            case THIEN_PHAT_LOI -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamT, FluidCollisionMode.NEVER, true, CanBang.beRong(0.8, tamT), e -> pl.thiTrien.trung(p, e));
                Location target = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                for (int i = 0; i < 3; i++) {
                    Location strike = target.clone().add((i - 1) * 1.4, 0, (i == 1 ? 0 : (i == 0 ? -1.0 : 1.0)));
                    w.strikeLightningEffect(strike);
                }
                pl.sieuPham.mo(p, SieuPham.Kieu.THIEN_PHAT, PhapThuat.san(target), pl.sieuPham.u(p), 6, luc, 80, 2, 16, 30);
                HieuUng.vongXoan(target, "ELECTRIC_SPARK", 3.5, 28, 0.8);
                w.playSound(target, "entity.lightning_bolt.thunder", 1.0f, 0.85f);
                for (LivingEntity e : pl.thiTrien.quanh(p, target, 6.0, null)) {
                    pl.thiTrien.danh(p, e, luc);
                }
            }
            case VAN_KIEM_QUY_TONG, LOI_HAI -> { }
            case PHAP_THIEN_TUONG_DIA -> pl.phapThien.kichHoat(p, n, cap);
            case TINH_THAN_HO_THE -> {
                pl.hieuLuc.hoThe(p, n, "TINH_THAN", "&bTinh Thần Hộ Thể", Math.min(0.75, 0.55 + 0.02 * cap), CanBang.baoHo(n, cap), 0x9FD8FF, "END_ROD");
                double maxHp = pl.mauToiDa(p);
                p.setHealth(Math.min(maxHp, p.getHealth() + maxHp * 0.12));
                HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.6, 28, 2.0);
                w.playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.5f);
            }
            case PHA_KHONG_DON -> {
                double dist = Math.min(40, Math.min(16.0, 9.0 + 0.7 * cap) * (1 + 0.5 * (bacCg - 1)));
                RayTraceResult r = w.rayTraceBlocks(mat, huong, dist, FluidCollisionMode.NEVER, true);
                double travel = r == null ? dist : Math.max(0.0, r.getHitPosition().distance(mat.toVector()) - 0.9);
                Location tu = p.getLocation();
                Location toi = tu.clone();
                for (double d = travel; d > 0.5; d -= 0.5) {
                    Location thu = tu.clone().add(huong.clone().multiply(d));
                    if (!thu.getBlock().getType().isSolid() && !thu.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                        toi = thu;
                        break;
                    }
                }
                ThiTrien.ve(tu.clone().add(0, 1.0, 0), toi.clone().add(0, 1.0, 0), Particle.PORTAL, 0.35);
                ThiTrien.ve(tu.clone().add(0, 1.0, 0), toi.clone().add(0, 1.0, 0), Particle.END_ROD, 0.65);
                for (Entity e : w.getNearbyEntities(tu, dist + 2, dist + 2, dist + 2)) {
                    if (pl.thiTrien.trung(p, e) && e.getBoundingBox().expand(1.1).rayTrace(mat.toVector(), huong, travel) != null) {
                        pl.thiTrien.danh(p, (LivingEntity) e, luc);
                    }
                }
                toi.setYaw(tu.getYaw());
                toi.setPitch(tu.getPitch());
                p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
                w.playSound(toi, "entity.enderman.teleport", 0.9f, 0.9f);
            }
            case KIEM_VUC_PHONG_THIEN -> pl.anhChieu.kiemVuc(p, luc);
            case TAM_HOA_TU_DINH -> {
                double maxHp = pl.mauToiDa(p);
                p.setHealth(Math.min(maxHp, p.getHealth() + maxHp * 0.35));
                p.addPotionEffect(new PotionEffect(PotionEffectType.INCREASE_DAMAGE, (int) (CanBang.phuTro(n, cap) * 20), 1, false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200 + cap * 10, 1, false, false, false));
                pl.hieuLuc.hoThe(p, n, "TAM_HOA", "&dTam Hoa Tụ Đỉnh", 0.45, CanBang.baoHo(n, cap), 0xFF90D0, "END_ROD");
                pl.anhChieu.tamHoa(p, 200 + cap * 10);
            }
            case LOI_KIEM -> {
                boolean du = n.canhGioi >= 2;
                pl.daiCanh.loiKiem(p, PhapThuat.san(ngam), CanBang.so("loi-kiem.ban-kinh." + (du ? "truc-co" : "luyen-khi"), du ? 100 : 60), luc, (int) CanBang.so("loi-kiem.so-dot." + (du ? "truc-co" : "luyen-khi"), du ? 8 : 5), (int) CanBang.so("loi-kiem.moi-dot." + (du ? "truc-co" : "luyen-khi"), du ? 120 : 60));
            }
            case BAN_CO_KAI_THIEN -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamT, FluidCollisionMode.NEVER, true, CanBang.beRong(1.2, tamT), e -> pl.thiTrien.trung(p, e));
                Location tam = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                pl.anhChieu.phuBo(p, PhapThuat.san(tam), Material.NETHERITE_AXE, 0xFFBE3C, 8.5, luc, 16.0, 0);
            }
            case THUAT_SU_DU_THIEN -> {
                double dist = Math.min(48, Math.min(24.0, 14.0 + cap) * (1 + 0.35 * (bacCg - 1)));
                RayTraceResult r = w.rayTraceBlocks(mat, huong, dist, FluidCollisionMode.NEVER, true);
                double travel = r == null ? dist : Math.max(0.0, r.getHitPosition().distance(mat.toVector()) - 0.9);
                Location tu = p.getLocation();
                Location toi = tu.clone();
                for (double d = travel; d > 0.5; d -= 0.5) {
                    Location thu = tu.clone().add(huong.clone().multiply(d));
                    if (!thu.getBlock().getType().isSolid() && !thu.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                        toi = thu;
                        break;
                    }
                }
                ThiTrien.ve(tu.clone().add(0, 1.0, 0), toi.clone().add(0, 1.0, 0), Particle.END_ROD, 0.4);
                HieuUng.vongTron(tu.clone().add(0, 0.4, 0), "PORTAL", 2.2, 24);
                HieuUng.vongTron(toi.clone().add(0, 0.4, 0), "END_ROD", 2.2, 24);
                for (Entity e : w.getNearbyEntities(tu, dist + 2, dist + 2, dist + 2)) {
                    if (pl.thiTrien.trung(p, e) && e.getBoundingBox().expand(1.5).rayTrace(mat.toVector(), huong, travel) != null) {
                        LivingEntity le = (LivingEntity) e;
                        pl.thiTrien.danh(p, le, luc);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0, false, true, false));
                    }
                }
                toi.setYaw(tu.getYaw());
                toi.setPitch(tu.getPitch());
                p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
                w.playSound(toi, "entity.enderman.teleport", 1.0f, 1.3f);
            }
            case HUYET_MA_PHUONG_HOANG -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamT, FluidCollisionMode.NEVER, true, CanBang.beRong(1.1, tamT), e -> pl.thiTrien.trung(p, e));
                Location cuoi = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                pl.anhChieu.phuongHoang(p, cuoi, luc, cap);
            }
            case NGU_HANH_DIET_THE -> {
                RayTraceResult r = w.rayTrace(mat, huong, tamT, FluidCollisionMode.NEVER, true, CanBang.beRong(1.0, tamT), e -> pl.thiTrien.trung(p, e));
                Location tam = r == null ? mat.clone().add(huong.clone().multiply(hut)) : r.getHitPosition().toLocation(w);
                pl.anhChieu.nguHanh(p, tam, luc);
            }
        }
        pl.daiCanh.chieu(p, tt, ngam, n, luc);
        pl.anhChieu.thanThong(p, tt, ngam, tuDau); pl.moiTruong.thanThong(p, tt, ngam, tuDau, huong, n.canhGioi, luc);

        if (p.getGameMode() != GameMode.CREATIVE) {
            n.linhLuc = Math.max(0, n.linhLuc - llCan);
        }
        if (n.canhGioi <= 1 && tt.banDuTrucCo() && p.getGameMode() != GameMode.CREATIVE) { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 50, 1, false, false, true)); p.setHealth(Math.max(1, p.getHealth() - pl.mauToiDa(p) * 0.05)); }
        if (cuongEp) { if (rutMau > 0) p.setHealth(Math.max(1, p.getHealth() - rutMau)); pl.docQuyen.phanPhe(p, 6); }
        if (!xoaCd && !n.boHoiChieu) {
            n.hoiChieuThanThong.put(tt, gio + Math.round(tt.hoiChieu(cap) * 1000.0));
        }
        pl.nhiemVu.tien(p, NhiemVu.Viec.KY_NANG, 1);
        pl.thiTrien.ngoTuPhep(p, n);
        pl.thanhNho(p, "&d&l✦ THẦN THÔNG: " + tt.ten + " (Cấp " + cap + ") &7| " + Luat.truLl(llCan, maxLl));
    }
}
