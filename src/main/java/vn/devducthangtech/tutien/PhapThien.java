package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * Thần thông Pháp Thiên Tượng Địa (V2, v1.18.0):
 * - Biến thân ba nấc kèm sóng xung kích, pháp luân sau lưng, bước chân địa chấn, cự chưởng, Thần Ma Giáng Địa, thu nhỏ mượt.
 * - Luyện Khí chỉ hiện được hư ảnh 3.5x - 5x và bị tê liệt kinh mạch khi thu chiêu; Trúc Cơ 10x - 16x; Kim Đan trở lên theo cấu hình.
 * - Yêu cầu phóng to 20 lần (cấu hình phap-thien.phong-to, mặc định 20.0).
 *   Lưu ý giới hạn cứng của engine Minecraft (Attribute.SCALE): [0.0625, 16.0] -> tự kẹp an toàn ở 16.0x.
 * - Tự động cấp quyền miễn trừ anticheat TẠM THỜI qua PermissionAttachment (GrimAC, Themis,
 *   LightningAntiCheat, FoxAddition) trong suốt thời gian hóa khổng lồ và giữ thêm 1 giây khi thu nhỏ,
 *   sau đó gỡ sạch sẽ (không ghi đè cấu hình hay quyền vĩnh viễn trên ổ cứng).
 * - Tăng mạnh sức mạnh cận chiến & sát thương thuật pháp ở phía server.
 * - Phá khối phía server khi di chuyển / đấm khối (tránh bedrock, bảo vệ Chủ Thành).
 * - Hoàn trả nguyên trạng thuộc tính & gỡ miễn trừ khi hết giờ / chết / thoát / đổi thế giới / tắt plugin.
 */
final class PhapThien implements org.bukkit.event.Listener {
    static final double MIN_SCALE = 0.0625;
    static final double MAX_SCALE = 16.0;
    static final double DEFAULT_TARGET_SCALE = 20.0;

    private static final String[] BYPASS_PERMS = {
            "grim.exempt",
            "themis.bypass",
            "themis.bypass.horizontal",
            "themis.bypass.vertical",
            "themis.bypass.packet_spoof",
            "themis.bypass.reach",
            "themis.bypass.illegal_packets",
            "themis.bypass.tickrate",
            "themis.bypass.boat",
            "themis.bypass.elytra",
            "lightninganticheat.bypass",
            "foxaddition.bypass",
            "foxaddition.exempt"
    };

    static final class TrangThai {
        final long hetHan;
        final int cap;
        final double nhanSatThuong;
        double nhanCanChien = 1;
        int cg = 2, tuoi;
        boolean giangDia, treo; double caoRoi, quang; Location buocCu; long lanChuong;
        final double tiLeMongMuon;
        final double tiLePhongTo;
        final Map<Attribute, Double> giaTriGoc = new HashMap<>();
        PermissionAttachment bypassAtt;
        Location viTriCu;

        TrangThai(long hetHan, int cap, double nhanSatThuong, double tiLeMongMuon, double tiLePhongTo, Location viTriCu) {
            this.hetHan = hetHan;
            this.cap = cap;
            this.nhanSatThuong = nhanSatThuong;
            this.tiLeMongMuon = tiLeMongMuon;
            this.tiLePhongTo = tiLePhongTo;
            this.viTriCu = viTriCu == null ? null : viTriCu.clone();
        }
    }

    private final TuTienPlugin pl;
    final Map<UUID, TrangThai> ds = new HashMap<>();
    private final Map<UUID, PermissionAttachment> dangGiuGrace = new HashMap<>();
    private final Map<UUID, BukkitTask> taskGrace = new HashMap<>();
    private BukkitTask taskPhaKhoi, taskNhanh;
    /** Người đang thu nhỏ dần: {tuổi, tỉ lệ đầu, tỉ lệ gốc}. */
    private final Map<UUID, double[]> thuNho = new HashMap<>();

    private final Attribute attrScale;
    private final Attribute attrBlockReach;
    private final Attribute attrEntityReach;
    private final Attribute attrStepHeight;
    private final Attribute attrBreakSpeed;
    private final Attribute attrAttackDamage;

    PhapThien(TuTienPlugin pl) {
        this.pl = pl;
        this.attrScale = timAttr("scale", "generic.scale");
        this.attrBlockReach = timAttr("block_interaction_range", "player.block_interaction_range");
        this.attrEntityReach = timAttr("entity_interaction_range", "player.entity_interaction_range");
        this.attrStepHeight = timAttr("step_height", "generic.step_height");
        this.attrBreakSpeed = timAttr("block_break_speed", "player.block_break_speed");
        this.attrAttackDamage = timAttr("attack_damage", "generic.attack_damage");
    }

    private static Attribute timAttr(String tenMoi, String tenCu) {
        Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(tenMoi));
        if (a == null) a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(tenCu));
        return a;
    }

    private static double kepScale(double giaTri) {
        if (Double.isNaN(giaTri) || Double.isInfinite(giaTri)) return 1.0;
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, giaTri));
    }

    boolean dangBat(UUID id) {
        return ds.containsKey(id);
    }

    /** Hệ số tăng sát thương thuật pháp / thần thông / cận chiến khi đang bật Pháp Thiên Tượng Địa. */
    double heSoSatThuong(UUID id) {
        TrangThai st = ds.get(id);
        if (st == null) return 1.0;
        if (System.currentTimeMillis() > st.hetHan) return 1.0;
        return st.nhanSatThuong;
    }

    double heSoCanChien(UUID id) {
        TrangThai st = ds.get(id);
        return st == null || System.currentTimeMillis() > st.hetHan ? 1.0 : st.nhanCanChien;
    }
    /** Miễn trừ anticheat khoảng một giây cho chiêu lướt hoặc bật cao. */
    void mienTruTam(Player p) { if (!ds.containsKey(p.getUniqueId())) goMienTru(p, capMienTru(p), false); }

    private PermissionAttachment capMienTru(Player p) {
        // Nếu đang có grace attachment cũ thì hủy timer và tái sử dụng
        UUID id = p.getUniqueId();
        BukkitTask cuTask = taskGrace.remove(id);
        if (cuTask != null) cuTask.cancel();
        PermissionAttachment cu = dangGiuGrace.remove(id);
        if (cu != null) return cu;

        PermissionAttachment att = p.addAttachment(pl);
        for (String perm : BYPASS_PERMS) {
            att.setPermission(perm, true);
        }
        p.recalculatePermissions();
        return att;
    }

    private void goMienTru(Player p, PermissionAttachment att, boolean ngayLapTuc) {
        if (att == null) return;
        UUID id = p.getUniqueId();
        if (ngayLapTuc || !p.isOnline() || !pl.isEnabled()) {
            BukkitTask t = taskGrace.remove(id);
            if (t != null) t.cancel();
            dangGiuGrace.remove(id);
            try {
                p.removeAttachment(att);
                p.recalculatePermissions();
            } catch (IllegalArgumentException ignored) {
            }
            return;
        }
        // Giữ miễn trừ thêm 25 tick (~1.25s) để anticheat không bắt lỗi frame thu nhỏ từ 16x về 1x
        BukkitTask cuTask = taskGrace.remove(id);
        if (cuTask != null) cuTask.cancel();
        PermissionAttachment cuAtt = dangGiuGrace.put(id, att);
        if (cuAtt != null && cuAtt != att) {
            try {
                p.removeAttachment(cuAtt);
            } catch (IllegalArgumentException ignored) {
            }
        }
        BukkitTask task = Bukkit.getScheduler().runTaskLater(pl, () -> {
            taskGrace.remove(id);
            PermissionAttachment hold = dangGiuGrace.remove(id);
            if (hold == null) return;
            Player plOnline = Bukkit.getPlayer(id);
            if (plOnline != null && !ds.containsKey(id)) {
                try {
                    plOnline.removeAttachment(hold);
                    plOnline.recalculatePermissions();
                } catch (IllegalArgumentException ignored) {
                }
            }
        }, 25L);
        taskGrace.put(id, task);
    }

    void kichHoat(Player p, NguoiChoi n, int cap) {
        UUID id = p.getUniqueId();
        int giay = Math.max(10, 12 + cap * 2);
        int ticks = giay * 20;

        double tiLeMongMuon = pl.getConfig().getDouble("phap-thien.phong-to", DEFAULT_TARGET_SCALE);
        int cg = Math.max(1, n.canhGioi);
        if (cg == 1) tiLeMongMuon = Math.min(tiLeMongMuon, 3.5 + 1.5 * (cap - 1) / 9.0);
        else if (cg == 2) tiLeMongMuon = Math.min(tiLeMongMuon, 10 + 6.0 * (cap - 1) / 9.0);
        double tiLePhongTo = kepScale(tiLeMongMuon);
        // Uy lực nền theo cảnh giới, mỗi cấp thần thông thêm 5%
        double nhanSt = (cg == 1 ? 1.25 : 1.60) + 0.05 * (cap - 1), nhanCan = (cg == 1 ? 1.45 : 2.20) + 0.05 * (cap - 1);
        xongThuNho(p);

        TrangThai cu = ds.get(id);
        TrangThai moi = new TrangThai(System.currentTimeMillis() + giay * 1000L, cap, nhanSt, tiLeMongMuon, tiLePhongTo, p.getLocation());
        if (cu != null) {
            moi.giaTriGoc.putAll(cu.giaTriGoc);
            moi.bypassAtt = cu.bypassAtt;
        }
        moi.cg = cg; moi.nhanCanChien = nhanCan;
        // Cấp miễn trừ anticheat TRƯỚC KHI thay đổi scale / reach / step
        if (moi.bypassAtt == null) {
            moi.bypassAtt = capMienTru(p);
        }

        // Scale kẹp trong giới hạn cứng Minecraft [0.0625, 16.0]
        if (attrScale != null) moi.giaTriGoc.putIfAbsent(attrScale, getBase(p, attrScale, 1.0)); // phóng to dần trong tickNhanh
        double baseDmg = moi.giaTriGoc.getOrDefault(attrAttackDamage, getBase(p, attrAttackDamage, 1.0));
        apDungAttr(p, moi, attrAttackDamage, baseDmg + (cg == 1 ? 2.0 + cap * 0.5 : 12.0 + cap * 3.0));
        // Thuộc tính khổng lồ đi kèm miễn trừ tạm thời
        apDungAttr(p, moi, attrBlockReach, cg == 1 ? 6.5 : 10.0);
        apDungAttr(p, moi, attrEntityReach, cg == 1 ? 4.5 : 8.0);
        apDungAttr(p, moi, attrStepHeight, 2.5);
        apDungAttr(p, moi, attrBreakSpeed, 4.0);
        ds.put(id, moi);

        int ampStr = Math.min(4, 2 + cap / 4);
        int ampRes = cg == 1 ? 0 : 1; // giảm 20% / 40%
        int ampDig = Math.min(3, 1 + cap / 4);
        int ampSpd = Math.min(2, cap / 4);

        if (cg >= 2) p.addPotionEffect(new PotionEffect(PotionEffectType.INCREASE_DAMAGE, ticks, ampStr, false, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, ticks, ampRes, false, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, ticks, ampDig, false, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks, ampSpd, false, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, Math.min(160, 80 + cap * 8), 1, false, true, true));

        HieuUng.vongXoan(p.getLocation(), "TOTEM_OF_UNDYING", Math.min(4.5, 1.8 + tiLePhongTo * 0.2), 42, Math.min(8.0, 2.5 + tiLePhongTo * 0.35));
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.growl", 1.2f, 0.7f);
        p.getWorld().playSound(p.getLocation(), "entity.wither.spawn", 0.7f, 0.6f);

        String capNote = tiLeMongMuon > MAX_SCALE
                ? " &7(yêu cầu &f" + T.so(tiLeMongMuon) + "x&7, kẹp tối đa Minecraft &f" + T.so(MAX_SCALE) + "x&7)"
                : "";
        T.gui(p, "&6&l✦ PHÁP THIÊN TƯỢNG ĐỊA! &ePhóng to &f" + T.so(tiLePhongTo) + "x" + capNote
                + " &a[Miễn trừ AC tạm]"
                + " &7| Cận chiến &cx" + String.format(Locale.US, "%.2f", nhanCan) + " &7thuật pháp &cx" + String.format(Locale.US, "%.2f", nhanSt)
                + " &7trong &f" + giay + "s&7!");
        T.gui(p, "&eVung tay&7: Cự Chưởng &8| &eShift giữa không trung&7: Thần Ma Giáng Địa &8| &7Bước chân gây địa chấn.");
        batTask(); phapLuan(p, moi, ticks);
    }

    private static double getBase(Player p, Attribute attr, double macDinh) {
        if (attr == null) return macDinh;
        AttributeInstance inst = p.getAttribute(attr);
        return inst == null ? macDinh : inst.getBaseValue();
    }

    private static void apDungAttr(Player p, TrangThai st, Attribute attr, double giaTriMoi) {
        if (attr == null) return;
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        st.giaTriGoc.putIfAbsent(attr, inst.getBaseValue());
        try {
            inst.setBaseValue(giaTriMoi);
        } catch (IllegalArgumentException ignored) {
            // Tránh lỗi nếu server/fork tùy biến kẹp phạm vi thuộc tính chặt hơn
        }
    }

    private void khoiPhucAttr(Player p, TrangThai st) {
        if (p == null || st == null) return;
        for (Map.Entry<Attribute, Double> en : st.giaTriGoc.entrySet()) {
            AttributeInstance inst = p.getAttribute(en.getKey());
            if (inst != null) {
                try {
                    inst.setBaseValue(en.getValue());
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        st.giaTriGoc.clear();
    }

    void tat(Player p, String lyDo) {
        tatNoiBo(p, lyDo, false);
    }

    private void tatNoiBo(Player p, String lyDo, boolean ngayLapTuc) {
        if (p == null) return;
        TrangThai st = ds.remove(p.getUniqueId());
        if (st == null) { if (lyDo == null) xongThuNho(p); return; }
        // Thu chiêu bình thường thì thân thể nhỏ dần; chết, thoát, đổi thế giới (không có lý do) thì trả về ngay
        boolean muot = lyDo != null && !ngayLapTuc && attrScale != null && p.isOnline() && !p.isDead();
        double coCu = getBase(p, attrScale, 1.0), coGoc = attrScale == null ? 1.0 : st.giaTriGoc.getOrDefault(attrScale, 1.0);
        if (muot) st.giaTriGoc.remove(attrScale);
        khoiPhucAttr(p, st);
        if (muot) { thuNho.put(p.getUniqueId(), new double[]{0, coCu, coGoc}); p.getWorld().playSound(p.getLocation(), "block.beacon.deactivate", 1.4f, 0.6f); }
        for (PotionEffectType x : List.of(PotionEffectType.INCREASE_DAMAGE, PotionEffectType.DAMAGE_RESISTANCE, PotionEffectType.FAST_DIGGING, PotionEffectType.SPEED)) p.removePotionEffect(x);
        if (muot && st.cg == 1) { p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 100, 0, false, true, true)); pl.docQuyen.phanPhe(p, 5); }
        goMienTru(p, st.bypassAtt, ngayLapTuc);
        st.bypassAtt = null;
        if (lyDo != null && p.isOnline()) {
            T.gui(p, lyDo);
        }
        tatTaskNeuRong();
    }

    void tat(UUID id) {
        TrangThai st = ds.remove(id);
        if (st == null) return;
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            khoiPhucAttr(p, st);
            goMienTru(p, st.bypassAtt, true);
        }
        st.bypassAtt = null;
        tatTaskNeuRong();
    }

    void tatHet() {
        for (UUID id : new ArrayList<>(thuNho.keySet())) { Player p = Bukkit.getPlayer(id); if (p != null) xongThuNho(p); }
        thuNho.clear();
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) tatNoiBo(p, null, true);
            else tat(id);
        }
        for (Map.Entry<UUID, BukkitTask> en : new ArrayList<>(taskGrace.entrySet())) {
            en.getValue().cancel();
        }
        taskGrace.clear();
        for (Map.Entry<UUID, PermissionAttachment> en : new ArrayList<>(dangGiuGrace.entrySet())) {
            Player p = Bukkit.getPlayer(en.getKey());
            if (p != null) {
                try {
                    p.removeAttachment(en.getValue());
                    p.recalculatePermissions();
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        dangGiuGrace.clear();
        tatTaskNeuRong();
    }

    private void batTask() {
        if (taskPhaKhoi == null) {
            taskPhaKhoi = Bukkit.getScheduler().runTaskTimer(pl, this::tickPhaKhoi, 5L, 5L);
        }
        if (taskNhanh == null) taskNhanh = Bukkit.getScheduler().runTaskTimer(pl, this::tickNhanh, 1L, 1L);
    }

    private void tatTaskNeuRong() {
        if (ds.isEmpty() && taskPhaKhoi != null) {
            taskPhaKhoi.cancel();
            taskPhaKhoi = null;
        }
        if (ds.isEmpty() && thuNho.isEmpty() && taskNhanh != null) { taskNhanh.cancel(); taskNhanh = null; }
    }

    // ==================== V2: nấc biến thân, địa chấn, cự chưởng, giáng địa ====================
    private void datCo(Player p, double x) {
        AttributeInstance i = attrScale == null ? null : p.getAttribute(attrScale); if (i == null) return;
        try { i.setBaseValue(kepScale(x)); } catch (IllegalArgumentException ignored) { }
    }
    private void xongThuNho(Player p) { double[] x = thuNho.remove(p.getUniqueId()); if (x != null) datCo(p, x[2]); }

    private void tickNhanh() {
        for (UUID id : new ArrayList<>(thuNho.keySet())) {
            Player p = Bukkit.getPlayer(id); double[] x = thuNho.get(id);
            if (p == null) { thuNho.remove(id); continue; }
            double k = Math.min(1, ++x[0] / 16.0); datCo(p, x[1] + (x[2] - x[1]) * PhapTuong.em(k));
            for (int i = 0; i < 6; i++) PhapTuong.mau(PhapTuong.tron(p.getLocation(), 1 + x[1] * 0.25 * (1 - k), i * 1.05 + x[0] * 0.3, x[1] * 1.6 * (1 - k)), 0xFFD84A, 2f);
            if (k >= 1) thuNho.remove(id);
        }
        if (ds.isEmpty() && thuNho.isEmpty()) { tatTaskNeuRong(); return; }
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id); TrangThai st = ds.get(id); if (p == null || st == null || p.isDead()) continue;
            int t = ++st.tuoi; double S = st.tiLePhongTo; Location l = p.getLocation();
            if (t <= 30) { // 1x -> 25% -> 56% -> 100%
                double a = Math.min(1, S), b = Math.max(a, S * 0.25), c = Math.max(b, S * 0.56);
                datCo(p, t <= 8 ? a + (b - a) * PhapTuong.ham(t / 8.0) : t <= 18 ? b + (c - b) * PhapTuong.ham((t - 8) / 10.0) : c + (S - c) * PhapTuong.ham((t - 18) / 12.0));
                double co = S * t / 30; for (int i = 0; i < 3; i++) for (int j = 0; j < 6; j++) PhapTuong.mau(PhapTuong.tron(l, 0.6 + co * 0.4, t * 0.3 + i * 2.1 + j * 0.2, co * 1.8 * ((t * 0.05 + i / 3.0) % 1)), 0xFFD84A, 2f);
                if (t == 1 || t == 9 || t == 19) {
                    double r = 3 + S * t / 40.0; PhapThuat.song(l, r, 0xFFE9A0, 2.4f); PhapThuat.song(l, r * 0.6, 0xFFD040, 2f);
                    for (LivingEntity e : pl.thiTrien.quanh(p, l, r + 1, null)) { org.bukkit.util.Vector v = e.getLocation().toVector().subtract(l.toVector()).setY(0); PhapThuat.day(e, (v.lengthSquared() < 0.01 ? v : v.normalize()).setY(0.4)); }
                    p.getWorld().playSound(l, "entity.warden.heartbeat", 2f, 0.6f + t * 0.01f); pl.docQuyen.daBat(p, l, r * 0.7, 8);
                }
                st.buocCu = l; continue;
            }
            boolean dat = ((org.bukkit.entity.Entity) p).isOnGround();
            if (!dat) { st.caoRoi = st.treo ? Math.max(st.caoRoi, l.getY()) : l.getY(); st.treo = true; if (st.giangDia) p.setFallDistance(0); }
            else {
                double roi = st.treo ? st.caoRoi - l.getY() : 0; boolean dap = st.giangDia && st.treo; st.treo = false;
                if (dap) { st.giangDia = false; p.setFallDistance(0); giangDia(p, st, roi); st.buocCu = l; continue; }
                if (st.buocCu == null || st.buocCu.getWorld() != l.getWorld()) st.buocCu = l;
                if (roi > 1.5 || l.distanceSquared(st.buocCu) >= 144) { st.buocCu = l; diaChan(p, st); }
            }
        }
    }
    /** Bước chân khổng lồ: đất nảy lên, kẻ thấp cảnh giới hơn bị khựng. */
    private void diaChan(Player p, TrangThai st) {
        Location l = p.getLocation(); World w = p.getWorld();
        w.playSound(l, "entity.iron_golem.step", 2f, 0.4f); w.playSound(l, "entity.ravager.step", 2f, 0.4f);
        if (st.cg < 2) return;
        HieuUng.hat(l, "CAMPFIRE_COSY_SMOKE", 12, 2, 0.1, 2, 0.02); pl.docQuyen.daBat(p, l, 3.5, 10);
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        for (LivingEntity e : pl.thiTrien.quanh(p, l, 10, null)) {
            NguoiChoi q = e instanceof Player x ? pl.kho.lay(x.getUniqueId()) : null;
            if (q != null && UyAp.canhGioiThuc(q) >= UyAp.canhGioiThuc(n)) continue;
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 20, 1, false, true, false));
        }
    }
    private double lucNen(Player p, NguoiChoi n, TrangThai st) { return ThanThong.nhan(st.cap) * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p) * heSoSatThuong(p.getUniqueId()); }

    /** Băng Thiên Cự Chưởng: chưởng phong hình quạt 18 ô phía trước, tốn 3% linh lực. */
    void cuChuong(Player p) {
        TrangThai st = ds.get(p.getUniqueId()); NguoiChoi n = pl.kho.lay(p.getUniqueId()); long gio = System.currentTimeMillis();
        if (st == null || n == null || st.tuoi < 30 || gio - st.lanChuong < 1200 || n.cheDoSkill) return;
        double ton = Luat.tonLl(3, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc()); if (p.getGameMode() != GameMode.CREATIVE) { if (n.linhLuc < ton) return; n.linhLuc -= ton; }
        st.lanChuong = gio;
        double xa = st.cg == 1 ? 9 : 18, luc = 9 * lucNen(p, n, st), co = Math.max(1.2, st.tiLePhongTo * 0.28); Location g = p.getLocation(); org.bukkit.util.Vector h = PhapTuong.phang(p.getEyeLocation().getDirection()); List<PhapTuong.Phan> tay = new ArrayList<>();
        pl.phapThuat.pt.dien(p, null, 18, c -> {
            if (c.t == 0) { tay.addAll(PhapTuong.banTay(c, Material.GOLD_BLOCK, g, 0xFFD84A)); c.tieng(g, "entity.ender_dragon.flap", 1.6, 0.5); }
            double k = PhapTuong.ham(c.doan(0, 12)), tan = 1 - PhapTuong.em(c.doan(11, 18)); Location l = PhapTuong.cong(g, h, 2 + (xa - 3) * k).add(0, co * 1.2, 0);
            PhapTuong.ghep(tay, l, PhapTuong.nhin(h).rotateX((float) (-Math.PI / 2)), co * tan);
            if (c.t % 2 == 0) PhapTuong.bui(PhapTuong.cong(l, 0, -co, 0), 0xD8C8A0, 2.4f, 8, co, 0.3, co);
            if (c.t == 5) for (LivingEntity e : pl.thiTrien.quanh(p, g, xa, null)) {
                org.bukkit.util.Vector v = e.getLocation().toVector().subtract(g.toVector()).setY(0);
                if (v.lengthSquared() > 4 && v.normalize().dot(h) < 0.72) continue;
                c.danh(e, luc); PhapThuat.day(e, h.clone().multiply(0.7).setY(0.85));
            }
        });
    }
    @org.bukkit.event.EventHandler(ignoreCancelled = true) public void nhanShift(org.bukkit.event.player.PlayerToggleSneakEvent e) {
        TrangThai st = ds.get(e.getPlayer().getUniqueId()); Player p = e.getPlayer();
        if (st == null || !e.isSneaking() || st.cg < 2 || st.tuoi < 30 || !st.treo || st.giangDia || p.isFlying() || p.isGliding() || pl.phiHanh.dangBay(p.getUniqueId())) return;
        st.giangDia = true; p.setVelocity(new org.bukkit.util.Vector(0, -2.6, 0));
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.growl", 1.5f, 0.6f);
    }
    /** Thần Ma Giáng Địa: ba lớp chấn động lan 20 ô, càng rơi cao càng nặng. */
    private void giangDia(Player p, TrangThai st, double cao) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Location g = PhapThuat.san(p.getLocation()); double luc = (8 + Math.min(24, Math.max(0, cao))) * lucNen(p, n, st);
        pl.docQuyen.daBat(p, g, 5, 20);
        pl.phapThuat.pt.dien(p, null, 26, c -> {
            if (c.t == 0) { c.tieng(g, "entity.generic.explode", 2, 0.5); c.tieng(g, "entity.lightning_bolt.thunder", 1.6, 0.5); HieuUng.hat(g, "EXPLOSION_HUGE", 2, 2, 0.2, 2, 0); }
            for (int i = 0; i < 3; i++) { double r = (c.t - i * 4) * 1.35; if (r > 0 && r <= 20) PhapThuat.song(g, r, i == 0 ? 0xFFE9A0 : 0xB89060, 2.4f); }
            double r = c.t * 1.35; if (r <= 20) c.trung(g, r, luc * (1 - 0.5 * r / 20), true, e -> PhapThuat.day(e, new org.bukkit.util.Vector(0, 0.8, 0)));
        });
    }
    /** Pháp luân sau lưng, xoay theo nhịp tim. */
    private void phapLuan(Player p, TrangThai st, int ticks) {
        pl.phapThuat.pt.dien(p, null, ticks + 40, c -> {
            if (ds.get(p.getUniqueId()) != st) { c.ket(); return; }
            Location o = p.getLocation(); if (c.t == 0) { for (int i = 0; i < 12; i++) c.vat(i % 3 == 0 ? Material.GOLD_BLOCK : Material.YELLOW_STAINED_GLASS, o, 0xFFD84A); c.chu("法天象地", 0xFFE9A0, o); }
            double S = st.tiLePhongTo * Math.min(1, c.t / 30.0), nhip = 1 + (c.t % 20 < 4 ? 0.06 : 0), r = S * 0.75 * nhip; org.bukkit.util.Vector h = PhapTuong.phang(o.getDirection()), f = PhapTuong.phai(h); Location t = PhapTuong.cong(o, h, -S * 0.55).add(0, S * 1.65, 0);
            if (c.t % 2 != 0) return;
            for (int i = 0; i < 12; i++) { double a = c.t * 0.03 + i * Math.PI / 6; org.bukkit.util.Vector d = f.clone().multiply(Math.cos(a)).setY(Math.sin(a)); c.vat.get(i).dat(PhapTuong.cong(t, d, r), PhapTuong.doc(d), S * 0.09, S * (i % 3 == 0 ? 0.62 : 0.36), S * 0.05); }
            c.vat.get(12).dat(PhapTuong.cong(t, 0, r * 1.5, 0), PhapTuong.nhin(h.clone().multiply(-1)), S * 0.8);
        });
    }

    static boolean coThePha(Material m) {
        if (m.isAir()) return false;
        if (m.getHardness() < 0) return false;
        return switch (m) {
            case BEDROCK, BARRIER, COMMAND_BLOCK, CHAIN_COMMAND_BLOCK, REPEATING_COMMAND_BLOCK,
                    END_PORTAL, END_PORTAL_FRAME, NETHER_PORTAL, STRUCTURE_BLOCK, JIGSAW, LIGHT,
                    REINFORCED_DEEPSLATE, SPAWNER -> false;
            default -> true;
        };
    }

    /** Hỏi mọi plugin bảo vệ đất (WorldGuard, GriefPrevention...) trước khi phá; không tính kỹ nghệ hay rơi đồ thêm. */
    boolean duocPha(Player p, Block b) {
        org.bukkit.event.block.BlockBreakEvent e = new org.bukkit.event.block.BlockBreakEvent(b, p);
        boolean cu = pl.phaPhu;
        pl.phaPhu = true;
        try { Bukkit.getPluginManager().callEvent(e); } finally { pl.phaPhu = cu; }
        return !e.isCancelled();
    }

    /** Phá khối xung quanh vị trí đánh của người khổng lồ (gọi từ SuKien khi left-click/break). */
    void phaKhoiQuanh(Player p, Block tam, int banKinh) {
        if (p == null || tam == null) return;
        World w = tam.getWorld();
        if (pl.khongGian.trongVungBaoVe(tam.getLocation()) && !p.hasPermission("tutien.admin")) return;
        int phaDuoc = 0;
        int cx = tam.getX(), cy = tam.getY(), cz = tam.getZ();
        for (int dx = -banKinh; dx <= banKinh; dx++) {
            for (int dy = -banKinh; dy <= banKinh; dy++) {
                for (int dz = -banKinh; dz <= banKinh; dz++) {
                    if (dx * dx + dy * dy + dz * dz > banKinh * banKinh + 1) continue;
                    Block b = w.getBlockAt(cx + dx, cy + dy, cz + dz);
                    if (!coThePha(b.getType())) continue;
                    if (pl.khongGian.trongVungBaoVe(b.getLocation()) && !p.hasPermission("tutien.admin")) continue;
                    if (!duocPha(p, b)) continue;
                    b.breakNaturally(p.getInventory().getItemInMainHand());
                    phaDuoc++;
                }
            }
        }
        if (phaDuoc > 0) {
            HieuUng.hat(tam.getLocation().add(0.5, 0.5, 0.5), "EXPLOSION_LARGE", 3, banKinh * 0.5, banKinh * 0.5, banKinh * 0.5, 0.05);
            w.playSound(tam.getLocation(), "entity.generic.explode", 0.7f, 0.85f);
        }
    }

    private void tickPhaKhoi() {
        long now = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id);
            TrangThai st = ds.get(id);
            if (p == null || !p.isOnline() || p.isDead() || st == null) {
                tat(id);
                continue;
            }
            if (now >= st.hetHan) {
                tat(p, "&e✦ Pháp Thiên Tượng Địa đã hết hiệu lực, thân thể thu nhỏ về bình thường.");
                continue;
            }
            if (!pl.getConfig().getBoolean("phap-thien.pha-khoi", true)) continue;
            if (pl.khongGian.trongVungBaoVe(p.getLocation()) && !p.hasPermission("tutien.admin")) continue;

            Location cur = p.getLocation();
            if (st.viTriCu == null || !cur.getWorld().equals(st.viTriCu.getWorld())) {
                st.viTriCu = cur.clone();
                continue;
            }
            double dxMove = cur.getX() - st.viTriCu.getX();
            double dzMove = cur.getZ() - st.viTriCu.getZ();
            if (dxMove * dxMove + dzMove * dzMove >= 0.64) {
                int r = Math.max(2, Math.min(4, pl.getConfig().getInt("phap-thien.ban-kinh-pha-khoi", 3)));
                int maxH = Math.min(12, Math.max(4, (int) Math.ceil(st.tiLePhongTo * 1.4)));
                int cx = cur.getBlockX(), cy = cur.getBlockY(), cz = cur.getBlockZ();
                World w = cur.getWorld();
                int broken = 0;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dz * dz > r * r) continue;
                        for (int dy = 1; dy <= maxH; dy++) {
                            if (broken >= 48) break;
                            Block b = w.getBlockAt(cx + dx, cy + dy, cz + dz);
                            if (!coThePha(b.getType())) continue;
                            if (pl.khongGian.trongVungBaoVe(b.getLocation()) && !p.hasPermission("tutien.admin")) continue;
                            if (!duocPha(p, b)) continue;
                            b.breakNaturally();
                            broken++;
                        }
                    }
                }
                if (broken > 0) {
                    HieuUng.hat(cur.clone().add(0, 2.0, 0), "EXPLOSION_LARGE", 2, r * 0.5, 1.0, r * 0.5, 0.02);
                    w.playSound(cur, "entity.iron_golem.step", 1.0f, 0.5f);
                }
                st.viTriCu = cur.clone();
            }
        }
        tatTaskNeuRong();
    }

    void giay() {
        long now = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id);
            TrangThai st = ds.get(id);
            if (p == null || !p.isOnline() || p.isDead() || st == null) {
                tat(id);
                continue;
            }
            if (now >= st.hetHan) {
                tat(p, "&e✦ Pháp Thiên Tượng Địa đã hết hiệu lực, thân thể thu nhỏ về bình thường.");
                continue;
            }
            NguoiChoi n = pl.kho.lay(id);
            if (n != null && p.getGameMode() != GameMode.CREATIVE) {
                double ton = pl.luat.chiSoTong(p, n).linhLuc() * pl.getConfig().getDouble("phap-thien." + Luat.bac(st.cg) + "-moi-giay", switch (st.cg) { case 0, 1 -> 9; case 2 -> 4.5; case 3 -> 1.1; case 4 -> 0.27; default -> 0.045; }) / 100;
                if (n.linhLuc < ton) { n.linhLuc = 0; tat(p, "&cCạn linh lực, pháp thân tan rã."); continue; }
                n.linhLuc -= ton;
            }
            long con = Math.max(1L, (st.hetHan - now + 999L) / 1000L);
            pl.thanhNho(p, "&6&l✦ Pháp Thiên Tượng Địa &e(" + con + "s | " + T.so(st.tiLePhongTo) + "x) &7| ST thuật pháp x"
                    + String.format(Locale.US, "%.2f", st.nhanSatThuong));
        }
    }
}
