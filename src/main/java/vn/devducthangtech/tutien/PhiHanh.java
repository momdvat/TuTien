package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/**
 * Hệ thống phi hành theo cảnh giới (v1.8.0):
 * - Phàm Nhân (0): chưa phi hành, dùng Lăng Ba Vi Bộ (/kynang lang_ba hoặc Shift+F).
 * - Luyện Khí (1): Tốc Hành Ngự Phong siêu ngắn (3s mặc định, tốn cực nhiều linh lực, hết giờ có Slow Falling).
 * - Trúc Cơ (2):
 *     + Ngự Phong Phi Hành (pháp thuật): bay tốn XP gốc + linh lực.
 *     + Ngự Kiếm Phi Hành: thi triển Ngự Kiếm Thuật hoặc /ngukiem, kiếm (ItemDisplay) hiện dưới chân, không đụng tới ô giày.
 *     + Mua Công Pháp Ngự Phong / Ngự Kiếm tại Tàng Kinh Các (Chủ Thành) bằng Linh Thạch để GIẢM TIÊU HAO (tối đa -75%).
 * - Tốc độ ngự phong tăng dần theo cảnh giới (phi-hanh.toc-do-canh-gioi).
 * - Kim Đan (3+): Bay tự do bằng linh lực (không tốn XP gốc), tốc độ cao.
 *     + Nếu bị Rụng Kim Đan (5% khi chết), linh lực tiêu hao tăng 1.5x và tốc độ giảm nhẹ.
 */
final class PhiHanh {
    enum Loai { NGU_KHI, TRUC_CO, NGU_KIEM, KIM_DAN }

    static final int CAP_CONG_PHAP_MAX = 5;

    static final class TrangThai {
        final Loai loai;
        int giayCon;
        int demGiay;
        double xpDu;
        final float tocDoCu;
        final boolean allowCu;
        long lanCapNhat;
        int tuoi;            // số tick từ lúc cất cánh
        boolean catCanh;     // đã thực sự rời đất
        ItemStack kiem;      // đúng thanh kiếm đang cầm (cả model/enchant/lore) được đưa xuống chân
        int oKiem = -1;      // ô hotbar gốc để trả lại đúng chỗ khi thu kiếm
        boolean layTuTay;    // true nếu đã lấy kiếm khỏi tay người chơi
        boolean kiemDaTra;   // chống trả trùng
        ItemDisplay hinhKiem;
        float yawCu = Float.NaN;
        float offsetYCu = Float.NaN;

        TrangThai(Loai loai, int giayCon, float tocDoCu, boolean allowCu) {
            this.loai = loai;
            this.giayCon = giayCon;
            this.tocDoCu = tocDoCu;
            this.allowCu = allowCu;
            this.lanCapNhat = System.currentTimeMillis();
        }
    }

    private final TuTienPlugin pl;
    final Map<UUID, TrangThai> ds = new HashMap<>();

    private BukkitTask tacVu; // chỉ chạy khi có người đang bay
    private boolean loiHinhKiem;

    PhiHanh(TuTienPlugin pl) { this.pl = pl; }

    private static final double[] TOC_DO = {0.22, 0.27, 0.34, 0.42, 0.50};

    /** Tốc độ ngự phong theo cảnh giới; cảnh giới sau luôn nhanh hơn cảnh giới trước dù config đặt sai. */
    float tocDoTheoCanhGioi(NguoiChoi n) {
        List<Double> ds = pl.getConfig().getDoubleList("phi-hanh.toc-do-canh-gioi");
        double v = 0;
        for (int i = 0; i < Math.max(1, n.canhGioi); i++) {
            double x = i < ds.size() ? ds.get(i) : i < TOC_DO.length ? TOC_DO[i] : v + 0.05;
            v = Math.max(v + 0.01, x);
        }
        if (n.canhGioi == 3 && n.rungKimDan) v *= 0.72;
        return (float) Math.max(0.08, Math.min(0.8, v));
    }

    private void batTacVu() {
        if (tacVu == null) tacVu = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 1, 1);
    }

    private void tick() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            TrangThai st = ds.get(u);
            Player p = Bukkit.getPlayer(u);
            if (st == null) continue;
            if (p == null) { boKiem(st); ds.remove(u); continue; }
            if (p.isDead()) { tat(p, null); continue; }
            if (st.loai != Loai.NGU_KIEM && st.loai != Loai.NGU_KHI) continue;
            st.tuoi++;
            boolean datDat = ((Entity) p).isOnGround();
            if (!st.catCanh) {
                // Client tự tắt bay khi chân còn chạm đất, nên phải nhấc người lên rồi mới bật bay lại.
                // Đang giữ Shift (Shift+F) thì chờ thả phím — KHÔNG được đếm timeout khi đang giữ Shift kẻo cưỡng chế thu kiếm!
                if (p.isSneaking()) {
                    st.tuoi = Math.max(0, st.tuoi - 1);
                } else {
                    if (st.tuoi > 60 || (st.tuoi > 4 && p.isFlying() && !datDat)) {
                        st.catCanh = true;
                    } else if (datDat && st.tuoi % 5 == 1) {
                        Vector v = p.getVelocity();
                        p.setVelocity(new Vector(v.getX(), 0.45, v.getZ()));
                    } else if (!datDat && !p.isFlying() && st.tuoi % 3 == 0) {
                        p.setFlying(true);
                    }
                }
            } else if (st.loai == Loai.NGU_KIEM && datDat && !p.isFlying() && !p.isSneaking()) {
                tat(p, "&eĐã hạ cánh, thu hồi phi kiếm.");
                continue;
            }
            if (st.loai == Loai.NGU_KIEM) capNhatKiem(p, st, datDat);
        }
        if (ds.isEmpty() && tacVu != null) { tacVu.cancel(); tacVu = null; }
    }

    /**
     * Gắn thanh kiếm làm passenger trực tiếp lên người chơi để client tự khóa chặt vị trí dưới chân (0ms trễ).
     * Xoay mũi kiếm theo yaw người chơi bằng Transformation.leftRotation với interpolation 1 tick.
     */
    private void capNhatKiem(Player p, TrangThai st, boolean datDat) {
        if (st.hinhKiem != null && (!st.hinhKiem.isValid() || !st.hinhKiem.getWorld().equals(p.getWorld()))) {
            boKiem(st);
        }
        float yaw = p.getLocation().getYaw();
        float offsetY = tinhOffsetY(p, datDat);

        if (st.hinhKiem == null) {
            if (loiHinhKiem && st.tuoi % 20 != 1) return;
            try {
                Location l = p.getLocation();
                l.setYaw(0f);
                l.setPitch(0f);
                ItemDisplay d = p.getWorld().spawn(l, ItemDisplay.class, entity -> {
                    entity.setPersistent(false);
                    entity.setItemStack(st.kiem);
                    entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    entity.setBillboard(Display.Billboard.FIXED);
                    entity.setBrightness(new Display.Brightness(15, 15));
                    entity.setRotation(0f, 0f);
                    entity.setTeleportDuration(0);
                    entity.setInterpolationDelay(0);
                    entity.setInterpolationDuration(1);
                    entity.setViewRange(2.0f);
                    entity.setTransformation(taoBienDoiKiem(yaw, offsetY));
                });
                st.hinhKiem = d;
                st.yawCu = yaw;
                st.offsetYCu = offsetY;
                p.addPassenger(d);
            } catch (RuntimeException | LinkageError e) {
                if (!loiHinhKiem) pl.getLogger().warning("Không hiển thị được phi kiếm dưới chân, chỉ dùng hạt: " + e);
                loiHinhKiem = true;
            }
            return;
        }

        // Nếu vì dịch chuyển / plugin khác mà kiếm bị tách khỏi người chơi thì gắn lại ngay
        if (!p.getPassengers().contains(st.hinhKiem)) {
            st.hinhKiem.setRotation(0f, 0f);
            p.addPassenger(st.hinhKiem);
        }

        float lechYaw = Float.isNaN(st.yawCu) ? 999f : Math.abs(wrapDeg(yaw - st.yawCu));
        boolean doiOffset = Float.isNaN(st.offsetYCu) || Math.abs(offsetY - st.offsetYCu) > 0.005f;
        if (lechYaw > 0.5f || doiOffset) {
            st.hinhKiem.setInterpolationDelay(0);
            st.hinhKiem.setInterpolationDuration(doiOffset ? 0 : 1);
            st.hinhKiem.setTransformation(taoBienDoiKiem(yaw, offsetY));
            st.yawCu = yaw;
            st.offsetYCu = offsetY;
        }
    }

    private float tinhOffsetY(Player p, boolean datDat) {
        float macDinh = (float) pl.getConfig().getDouble("phi-hanh.ngu-kiem.offset-y", -1.80);
        if (p.isSneaking()) return macDinh + 0.30f; // hitbox khi cúi thấp hơn ~0.3 block
        return datDat ? macDinh + 0.06f : macDinh;
    }

    private static Transformation taoBienDoiKiem(float yawDeg, float offsetY) {
        Quaternionf xoay = new Quaternionf()
                .rotateY((float) Math.toRadians(-yawDeg))
                .mul(xoayKiem());
        return new Transformation(new Vector3f(0f, offsetY, 0f), xoay, new Vector3f(1.6f, 1.6f, 1.6f), new Quaternionf());
    }

    private static float wrapDeg(float deg) {
        deg %= 360f;
        if (deg >= 180f) deg -= 360f;
        if (deg < -180f) deg += 360f;
        return deg;
    }

    /**
     * Hình kiếm vẽ chéo trong mặt phẳng XY; client xoay sẵn item 180 độ quanh Y nên mũi nằm ở (-1, 1, 0).
     * Xoay -45 độ quanh Z cho mũi dựng thẳng (+Y), rồi 90 độ quanh X cho nằm ngang, mũi về +Z (phía trước của entity).
     */
    static Quaternionf xoayKiem() {
        return new Quaternionf().rotateX((float) (Math.PI / 2)).rotateZ((float) (-Math.PI / 4));
    }

    private static void boKiem(TrangThai st) {
        if (st.hinhKiem != null) {
            Entity xe = st.hinhKiem.getVehicle();
            if (xe != null) xe.removePassenger(st.hinhKiem);
            st.hinhKiem.remove();
        }
        st.hinhKiem = null;
        st.yawCu = Float.NaN;
        st.offsetYCu = Float.NaN;
    }

    boolean dangBay(UUID id) { return ds.containsKey(id); }

    /** Hệ số tiêu hao phi hành sau khi giảm bởi Công Pháp mua ở Chủ Thành (Tàng Kinh Các). */
    static double heSoTieuHao(NguoiChoi n) {
        if (n == null) return 1.0;
        int cap = Math.max(0, Math.min(CAP_CONG_PHAP_MAX, n.capCongPhapPhiHanh));
        return Math.max(0.25, 1.0 - 0.15 * cap);
    }

    static int phanTramGiam(NguoiChoi n) {
        return (int) Math.round((1.0 - heSoTieuHao(n)) * 100.0);
    }

    static long giaCongPhapTiep(int capHienTai) {
        return switch (capHienTai) {
            case 0 -> 150;
            case 1 -> 350;
            case 2 -> 700;
            case 3 -> 1200;
            case 4 -> 2000;
            default -> 0;
        };
    }

    /** Luyện Khí ngự phong. Trả về false nếu không cất cánh được (người gọi không trừ linh lực). */
    boolean batDauNguKhi(Player p, NguoiChoi n, double llTon, double maxLl) {
        pl.donQuang.tat(p, null, false);
        if (pl.docQuyen.khoaBay(p.getUniqueId())) { pl.thanhNho(p, "&cĐang bị Thiên Đạo trấn áp, không thể rời mặt đất!"); return false; }
        if (n.canhGioi <= 0) {
            T.gui(p, "&cPhàm nhân chưa thể ngự phong. Hãy dùng &fLăng Ba Vi Bộ &c(/kynang lang_ba)!");
            return false;
        }
        if (n.canhGioi >= 2) {
            togglePhiHanh(p, n, false);
            return false;
        }
        if (ds.containsKey(p.getUniqueId())) {
            tat(p, "&eĐã thu hồi linh khí, hạ cánh an toàn.");
            return false;
        }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp không thể ngự phong!"); return false; }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) pl.tuLuyen.dung(p, null);

        int cap = n.kyNang.getOrDefault(KyNang.NGU_KHI, 1);
        // Luyện Khí: tốc hành ngự phong siêu ngắn (mặc định 3s, tối đa 6s)
        int thoiGian = Math.min(6, Math.max(2, pl.getConfig().getInt("phi-hanh.luyen-khi.thoi-gian-giay", 3) + (cap - 1) / 3));
        float tocDo = tocDoTheoCanhGioi(n);

        TrangThai st = new TrangThai(Loai.NGU_KHI, thoiGian, p.getFlySpeed(), p.getAllowFlight());
        ds.put(p.getUniqueId(), st);
        batTacVu();
        p.setAllowFlight(true);
        p.setFlySpeed(tocDo);
        p.setFlying(true);
        p.setFallDistance(0);
        // Đẩy gió tốc hành nhẹ về phía trước
        Vector dir = p.getLocation().getDirection().normalize();
        dir.setY(Math.max(0.15, Math.min(0.45, dir.getY())));
        p.setVelocity(dir.multiply(0.55));
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 18, 0.35, 0.15, 0.35, 0.06);
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.7f, 1.7f);
        T.gui(p, "&b✦ Tốc Hành Ngự Phong! &7(Siêu ngắn: &f" + thoiGian + "s&7) &cTiêu hao cực lớn: -" + T.so(llTon) + " linh lực (" + Math.round(llTon * 100 / Math.max(1, maxLl)) + "%)");
        return true;
    }

    void togglePhiHanh(Player p, NguoiChoi n, boolean nguKiem) {
        if (pl.donQuang.dangBay(p.getUniqueId())) { pl.donQuang.tat(p, "&eĐã thu độn quang.", true); return; }
        if (pl.docQuyen.khoaBay(p.getUniqueId())) { pl.thanhNho(p, "&cĐang bị Thiên Đạo trấn áp, không thể rời mặt đất!"); return; }
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        if (ds.containsKey(p.getUniqueId())) {
            tat(p, "&eĐã hạ cánh, thu hồi phi hành.");
            return;
        }
        if (nguKiem) {
            String loi = batDauNguKiem(p, n);
            if (loi != null) T.gui(p, loi);
            return;
        }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp không thể phi hành!"); return; }
        if (n.canhGioi <= 0) {
            T.gui(p, "&cPhàm nhân chưa thể phi hành. Hãy dùng &fLăng Ba Vi Bộ &c(/kynang lang_ba)!");
            return;
        }
        if (n.canhGioi == 1) {
            pl.thiTrien.dung(p, KyNang.NGU_KHI);
            return;
        }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) pl.tuLuyen.dung(p, null);

        double hsGiam = heSoTieuHao(n);
        int ptGiam = phanTramGiam(n);
        String giamStr = ptGiam > 0 ? " &a(-" + ptGiam + "%)" : "";

        if (n.canhGioi == 2) {
            double xpCan = pl.getConfig().getDouble("phi-hanh.truc-co.xp-moi-giay", 2.0) * hsGiam;
            double llCan = Luat.tonDiem(pl.getConfig().getDouble("phi-hanh.truc-co.linh-luc-moi-giay", 8.0) * hsGiam, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
            if (xpCan > 0 && layTongXp(p) < Math.ceil(xpCan)) {
                T.gui(p, "&cThiếu XP gốc để ngự phong bay (cần &f" + T.so(xpCan) + " XP/s&c)!");
                return;
            }
            if (n.linhLuc < llCan) {
                T.gui(p, "&cThiếu linh lực để ngự phong bay (&b" + T.soLon(n.linhLuc) + "/" + T.soLon(llCan) + "&c)!");
                return;
            }
            float tocDo = tocDoTheoCanhGioi(n);
            ds.put(p.getUniqueId(), new TrangThai(Loai.TRUC_CO, 0, p.getFlySpeed(), p.getAllowFlight()));
            p.setAllowFlight(true);
            p.setFlySpeed(tocDo);
            p.setFlying(true);
            p.setFallDistance(0);
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 20, 0.4, 0.15, 0.4, 0.05);
            p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.7f, 1.2f);
            T.gui(p, "&b✦ Trúc Cơ Ngự Phong!" + giamStr + " &7Tốn &f" + T.so(xpCan) + " XP/s &7+ &b" + T.soLon(llCan) + " LL/s &8(Giảm tại /tangkinh)");
            return;
        }

        // Kim Đan (canhGioi >= 3): bay bay bay tự do bằng linh lực!
        boolean rung = n.canhGioi == 3 && n.rungKimDan;
        double llCan = Luat.tonDiem(pl.getConfig().getDouble("phi-hanh.kim-dan.linh-luc-moi-giay", 2.5) * hsGiam * (rung ? 1.5 : 1.0), 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
        if (n.linhLuc < llCan) {
            T.gui(p, "&cThiếu linh lực để phi hành (&b" + T.soLon(n.linhLuc) + "/" + T.soLon(llCan) + "&c)!");
            return;
        }
        float tocDo = tocDoTheoCanhGioi(n);
        ds.put(p.getUniqueId(), new TrangThai(Loai.KIM_DAN, 0, p.getFlySpeed(), p.getAllowFlight()));
        p.setAllowFlight(true);
        p.setFlySpeed(tocDo);
        p.setFlying(true);
        p.setFallDistance(0);
        Vector dir = p.getLocation().getDirection().normalize();
        if (Math.abs(dir.getY()) > 0.6) dir.setY(Math.signum(dir.getY()) * 0.4);
        p.setVelocity(dir.multiply(0.5));
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 24, 0.5, 0.2, 0.5, 0.05);
        p.getWorld().playSound(p.getLocation(), "entity.blaze.shoot", 0.6f, 1.6f);
        T.gui(p, "&6&l✦ Kim Đan Phi Hành!" + giamStr + " &7Bay tự do bằng linh lực (&b" + T.soLon(llCan) + " LL/s&7)." + (rung ? " &c[Rụng Đan]" : ""));
    }

    private static void traKiem(Player p, TrangThai st) {
        if (st == null || !st.layTuTay || st.kiemDaTra || st.kiem == null) return;
        st.kiemDaTra = true;
        ItemStack tra = st.kiem.clone();
        if (p == null) return;
        if (st.oKiem >= 0 && st.oKiem < 9) {
            ItemStack hien = p.getInventory().getItem(st.oKiem);
            if (hien == null || hien.getType() == Material.AIR) {
                p.getInventory().setItem(st.oKiem, tra);
                return;
            }
        }
        Map<Integer, ItemStack> du = p.getInventory().addItem(tra);
        for (ItemStack d : du.values()) {
            p.getWorld().dropItem(p.getLocation(), d);
        }
    }

    /** Đạp kiếm phi hành. Bắt buộc cầm kiếm trên tay; kiếm lập tức biến khỏi tay và xuất hiện dưới chân đúng mô hình kiếm đó. */
    String batDauNguKiem(Player p, NguoiChoi n) {
        pl.donQuang.tat(p, null, false);
        if (n.canhGioi < 2) return "&cCần cảnh giới &bTrúc Cơ &cđể ngự kiếm phi hành!";
        if (n.layLuuPhai() != LuuPhai.KIEM_TU && !n.kyNang.containsKey(KyNang.NGU_KIEM)) return "&cCần lĩnh ngộ &bNgự Kiếm Thuật &cđể ngự kiếm phi hành! &7(Kiếm Tu không cần học)";
        if (pl.doKiep.dang(p)) return "&cĐang độ kiếp không thể phi hành!";
        if (!camKiem(p)) return "&cNgự kiếm phải cầm kiếm trên tay!";
        double hsGiam = heSoTieuHao(n);
        if (p.getGameMode() != GameMode.CREATIVE) {
            double xpCan = n.canhGioi >= 3 ? 0 : pl.getConfig().getDouble("phi-hanh.ngu-kiem.xp-moi-giay", 1.0) * hsGiam;
            double llCan = Luat.tonDiem(pl.getConfig().getDouble("phi-hanh.ngu-kiem.linh-luc-moi-giay", 6.0) * hsGiam, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
            if (xpCan > 0 && layTongXp(p) < Math.ceil(xpCan)) return "&cKhông đủ XP gốc để ngự kiếm (cần &f" + T.so(xpCan) + " XP/s&c)!";
            if (n.linhLuc < llCan) return "&cThiếu linh lực để ngự kiếm (&b" + T.soLon(n.linhLuc) + "/" + T.soLon(llCan) + "&c)!";
        }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) pl.tuLuyen.dung(p, null);

        // Lấy đúng thanh kiếm đang cầm (giữ nguyên loại, tên, enchant, CustomModelData)
        int heldSlot = p.getInventory().getHeldItemSlot();
        ItemStack tay = p.getInventory().getItemInMainHand();
        ItemStack kiemCam = tay.asOne();
        if (tay.getAmount() > 1) {
            tay.setAmount(tay.getAmount() - 1);
            p.getInventory().setItemInMainHand(tay);
        } else {
            p.getInventory().setItemInMainHand(null);
        }

        float tocDo = (float) Math.max(0.08, Math.min(0.5, pl.getConfig().getDouble("phi-hanh.ngu-kiem.toc-do", 0.25)));
        TrangThai st = new TrangThai(Loai.NGU_KIEM, 0, p.getFlySpeed(), p.getAllowFlight());
        st.kiem = kiemCam;
        st.oKiem = heldSlot;
        st.layTuTay = true;
        st.kiemDaTra = false;
        ds.put(p.getUniqueId(), st);
        batTacVu();
        p.setAllowFlight(true);
        p.setFlySpeed(tocDo);
        p.setFallDistance(0);
        // Nhấc người chơi lên khỏi mặt đất trước khi bật bay để client không tự hủy trạng thái flying
        if (((Entity) p).isOnGround()) {
            Vector v = p.getVelocity();
            p.setVelocity(new Vector(v.getX(), 0.45, v.getZ()));
        }
        p.setFlying(true);
        // Hiện ngay mô hình thanh kiếm dưới chân (0 tick delay)
        capNhatKiem(p, st, ((Entity) p).isOnGround());
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 18, 0.4, 0.1, 0.4, 0.04);
        p.getWorld().playSound(p.getLocation(), "item.trident.throw", 0.8f, 1.4f);
        int ptGiam = phanTramGiam(n);
        T.gui(p, "&b&l✦ Ngự Kiếm Phi Hành!" + (ptGiam > 0 ? " &a(-" + ptGiam + "%)" : "") + " &7(Phi kiếm đã xuất hiện dưới chân | Đáp đất hoặc &f/ngukiem &7để thu hồi)");
        return null;
    }

    void tat(Player p, String lyDo) {
        TrangThai st = ds.remove(p.getUniqueId());
        if (st == null) return;
        boKiem(st);
        traKiem(p, st);
        p.setFlySpeed(Math.max(0.01f, Math.min(1.0f, st.tocDoCu)));
        boolean giuBay = p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR;
        if (!giuBay) {
            p.setFallDistance(0);
            if (!((org.bukkit.entity.Entity) p).isOnGround()) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false, false));
            }
            p.setFlying(false);
            p.setAllowFlight(st.allowCu);
        }
        if (lyDo != null) pl.thanhNho(p, lyDo);
    }

    void tatHet() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) tat(p, null);
            else boKiem(ds.remove(u));
        }
        if (tacVu != null) { tacVu.cancel(); tacVu = null; }
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            NguoiChoi n = pl.kho.lay(u);
            TrangThai st = ds.get(u);
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                if (p != null) tat(p, null);
                else boKiem(ds.remove(u));
                continue;
            }
            if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) {
                // Creative ngự kiếm không tốn gì, giữ nguyên kiếm tới khi hạ cánh
                if (p.getGameMode() == GameMode.SPECTATOR || st.loai != Loai.NGU_KIEM) tat(p, null);
                continue;
            }
            if (pl.doKiep.dang(p)) { tat(p, "&cĐang độ kiếp, hủy phi hành!"); continue; }

            double hsGiam = heSoTieuHao(n);

            switch (st.loai) {
                case NGU_KHI -> {
                    st.giayCon--;
                    p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 6, 0.25, 0.1, 0.25, 0.03);
                    pl.thanhNho(p, "&b✦ Tốc Hành Ngự Phong: &f" + Math.max(0, st.giayCon) + "s");
                    if (st.giayCon <= 0) {
                        tat(p, "&eTốc Hành Ngự Phong kết thúc, hạ cánh an toàn!");
                    }
                }
                case TRUC_CO, NGU_KIEM -> {
                    if (n.canhGioi < 2) { tat(p, "&cCảnh giới không đủ!"); continue; }
                    if (!p.isFlying()) continue;
                    String key = st.loai == Loai.NGU_KIEM ? "ngu-kiem" : "truc-co";
                    double xpRate = n.canhGioi >= 3 ? 0 : pl.getConfig().getDouble("phi-hanh." + key + ".xp-moi-giay", st.loai == Loai.NGU_KIEM ? 1.0 : 2.0) * hsGiam;
                    double llCan = Luat.tonDiem(pl.getConfig().getDouble("phi-hanh." + key + ".linh-luc-moi-giay", st.loai == Loai.NGU_KIEM ? 6.0 : 8.0) * hsGiam, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());

                    st.xpDu += xpRate;
                    int xpTru = (int) Math.floor(st.xpDu + 1e-6);
                    if (xpTru > 0 && layTongXp(p) < xpTru) {
                        tat(p, "&cHết XP gốc, buộc phải hạ cánh!");
                        continue;
                    }
                    if (n.linhLuc < llCan) {
                        tat(p, "&cHết linh lực, buộc phải hạ cánh!");
                        continue;
                    }
                    if (xpTru > 0) {
                        truXp(p, xpTru);
                        st.xpDu -= xpTru;
                    }
                    n.linhLuc -= llCan;
                    int ptGiam = phanTramGiam(n);
                    String giam = ptGiam > 0 ? " &a(-" + ptGiam + "%)" : "";
                    if (st.loai == Loai.NGU_KIEM) {
                        p.getWorld().spawnParticle(Particle.CRIT, p.getLocation().add(0, -0.1, 0), 6, 0.35, 0.05, 0.35, 0.01);
                        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, -0.1, 0), 3, 0.25, 0.05, 0.25, 0.01);
                        pl.thanhNho(p, "&b✦ Ngự Kiếm" + giam + " &8| &fXP: " + layTongXp(p) + " &8| &bLL: " + T.soLon(n.linhLuc));
                    } else {
                        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, -0.1, 0), 5, 0.3, 0.05, 0.3, 0.02);
                        pl.thanhNho(p, "&b✦ Ngự Phong" + giam + " &8| &fXP: " + layTongXp(p) + " &8| &bLL: " + T.soLon(n.linhLuc));
                    }
                }
                case KIM_DAN -> {
                    if (n.canhGioi < 3) { tat(p, "&cCảnh giới không đủ!"); continue; }
                    if (!p.isFlying()) continue;
                    boolean rung = n.canhGioi == 3 && n.rungKimDan;
                    double xpRate = pl.getConfig().getDouble("phi-hanh.kim-dan.xp-moi-giay", 0.0) * hsGiam;
                    double llCan = Luat.tonDiem(pl.getConfig().getDouble("phi-hanh.kim-dan.linh-luc-moi-giay", 2.5) * hsGiam * (rung ? 1.5 : 1.0), 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
                    st.xpDu += xpRate;
                    int xpTru = (int) Math.floor(st.xpDu + 1e-6);
                    if (xpTru > 0 && layTongXp(p) < xpTru) {
                        tat(p, "&cHết XP gốc, buộc phải hạ cánh!");
                        continue;
                    }
                    if (llCan > 0 && n.linhLuc < llCan) {
                        tat(p, "&cHết linh lực, buộc phải hạ cánh!");
                        continue;
                    }
                    if (xpTru > 0) {
                        truXp(p, xpTru);
                        st.xpDu -= xpTru;
                    }
                    n.linhLuc = Math.max(0, n.linhLuc - llCan);
                    p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, -0.1, 0), 5, 0.35, 0.05, 0.35, 0.02);
                    p.getWorld().spawnParticle(Particle.WAX_ON, p.getLocation().add(0, -0.1, 0), 3, 0.3, 0.05, 0.3, 0.02);
                    pl.thanhNho(p, "&6✦ Kim Đan Phi Hành &8| &bLL: " + T.soLon(n.linhLuc) + (rung ? " &c[Rụng Đan]" : ""));
                }
            }
        }
    }

    static boolean camKiem(Player p) {
        ItemStack tay = p.getInventory().getItemInMainHand();
        return tay != null && tay.getType().name().endsWith("_SWORD");
    }

    /** Tính tổng XP gốc chính xác theo công thức vanilla Minecraft (tránh bug getTotalExperience). */
    static int layTongXp(Player p) {
        int lvl = p.getLevel();
        float prog = p.getExp();
        int total;
        if (lvl <= 16) total = lvl * lvl + 6 * lvl;
        else if (lvl <= 31) total = (int) Math.floor(2.5 * lvl * lvl - 40.5 * lvl + 360);
        else total = (int) Math.floor(4.5 * lvl * lvl - 162.5 * lvl + 2220);
        return Math.max(0, total + Math.round(prog * p.getExpToLevel()));
    }

    static void truXp(Player p, int amount) {
        int cur = layTongXp(p);
        int sau = Math.max(0, cur - amount);
        p.setExp(0);
        p.setLevel(0);
        p.setTotalExperience(0);
        if (sau > 0) p.giveExp(sau);
    }
}
