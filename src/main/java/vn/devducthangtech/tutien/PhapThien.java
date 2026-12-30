package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

/**
 * Thần thông Pháp Thiên Tượng Địa:
 * - Yêu cầu phóng to 20 lần (cấu hình phap-thien.phong-to, mặc định 20.0).
 *   Lưu ý giới hạn cứng của engine Minecraft (Attribute.SCALE): [0.0625, 16.0] -> tự kẹp an toàn ở 16.0x.
 * - Tự động cấp quyền miễn trừ anticheat TẠM THỜI qua PermissionAttachment (GrimAC, Themis,
 *   LightningAntiCheat, FoxAddition) trong suốt thời gian hóa khổng lồ và giữ thêm 1 giây khi thu nhỏ,
 *   sau đó gỡ sạch sẽ (không ghi đè cấu hình hay quyền vĩnh viễn trên ổ cứng).
 * - Tăng mạnh sức mạnh cận chiến & sát thương thuật pháp ở phía server.
 * - Phá khối phía server khi di chuyển / đấm khối (tránh bedrock, bảo vệ Chủ Thành).
 * - Hoàn trả nguyên trạng thuộc tính & gỡ miễn trừ khi hết giờ / chết / thoát / đổi thế giới / tắt plugin.
 */
final class PhapThien {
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
    private BukkitTask taskPhaKhoi;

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
        double tiLePhongTo = kepScale(tiLeMongMuon);
        double nhanSt = 1.65 + 0.15 * cap; // cấp 1: x1.8, cấp 10: x3.15 sát thương thuật pháp & sức mạnh

        TrangThai cu = ds.get(id);
        TrangThai moi = new TrangThai(System.currentTimeMillis() + giay * 1000L, cap, nhanSt, tiLeMongMuon, tiLePhongTo, p.getLocation());
        if (cu != null) {
            moi.giaTriGoc.putAll(cu.giaTriGoc);
            moi.bypassAtt = cu.bypassAtt;
        }
        // Cấp miễn trừ anticheat TRƯỚC KHI thay đổi scale / reach / step
        if (moi.bypassAtt == null) {
            moi.bypassAtt = capMienTru(p);
        }

        // Scale kẹp trong giới hạn cứng Minecraft [0.0625, 16.0]
        apDungAttr(p, moi, attrScale, tiLePhongTo);
        double baseDmg = moi.giaTriGoc.getOrDefault(attrAttackDamage, getBase(p, attrAttackDamage, 1.0));
        apDungAttr(p, moi, attrAttackDamage, baseDmg + 12.0 + cap * 3.0);
        // Thuộc tính khổng lồ đi kèm miễn trừ tạm thời
        apDungAttr(p, moi, attrBlockReach, 10.0);
        apDungAttr(p, moi, attrEntityReach, 8.0);
        apDungAttr(p, moi, attrStepHeight, 2.5);
        apDungAttr(p, moi, attrBreakSpeed, 4.0);
        ds.put(id, moi);

        int ampStr = Math.min(4, 2 + cap / 4);
        int ampRes = Math.min(3, 1 + cap / 4);
        int ampDig = Math.min(3, 1 + cap / 4);
        int ampSpd = Math.min(2, cap / 4);

        p.addPotionEffect(new PotionEffect(PotionEffectType.INCREASE_DAMAGE, ticks, ampStr, false, true, true));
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
                + " &7| Sát thương thuật pháp & sức mạnh &cx" + String.format(Locale.US, "%.2f", nhanSt)
                + " &7| Phá khối trong &f" + giay + "s&7!");
        batTask();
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
        if (st == null) return;
        khoiPhucAttr(p, st);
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
    }

    private void tatTaskNeuRong() {
        if (ds.isEmpty() && taskPhaKhoi != null) {
            taskPhaKhoi.cancel();
            taskPhaKhoi = null;
        }
    }

    private static boolean coThePha(Material m) {
        if (m.isAir()) return false;
        if (m.getHardness() < 0) return false;
        return switch (m) {
            case BEDROCK, BARRIER, COMMAND_BLOCK, CHAIN_COMMAND_BLOCK, REPEATING_COMMAND_BLOCK,
                    END_PORTAL, END_PORTAL_FRAME, NETHER_PORTAL, STRUCTURE_BLOCK, JIGSAW, LIGHT,
                    REINFORCED_DEEPSLATE, SPAWNER -> false;
            default -> true;
        };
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
            long con = Math.max(1L, (st.hetHan - now + 999L) / 1000L);
            pl.thanhNho(p, "&6&l✦ Pháp Thiên Tượng Địa &e(" + con + "s | " + T.so(st.tiLePhongTo) + "x) &7| ST thuật pháp x"
                    + String.format(Locale.US, "%.2f", st.nhanSatThuong));
        }
    }
}
