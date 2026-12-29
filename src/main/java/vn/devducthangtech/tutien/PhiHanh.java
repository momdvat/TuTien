package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import java.util.*;

/**
 * Hệ thống phi hành theo cảnh giới (v1.5.0):
 * - Phàm Nhân (0): chưa phi hành, dùng Lăng Ba Vi Bộ (/kynang lang_ba hoặc Shift+F).
 * - Luyện Khí (1): Ngự Khí thời gian ngắn (tốn linh lực, hết giờ có Slow Falling).
 * - Trúc Cơ (2):
 *     + Phi hành dài tốn XP gốc của game + linh khí bản thân.
 *     + Hoặc học Ngự Kiếm: cầm kiếm + chuột giữa (PlayerPickItemEvent) để Ngự Kiếm bay.
 * - Kim Đan (3+): Trực tiếp phi hành tự do (miễn phí XP gốc mặc định, tốc độ cao).
 */
final class PhiHanh {
    enum Loai { NGU_KHI, TRUC_CO, NGU_KIEM, KIM_DAN }

    static final class TrangThai {
        final Loai loai;
        int giayCon;
        final float tocDoCu;
        final boolean allowCu;
        long lanCapNhat;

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

    PhiHanh(TuTienPlugin pl) { this.pl = pl; }

    boolean dangBay(UUID id) { return ds.containsKey(id); }

    void batDauNguKhi(Player p, NguoiChoi n) {
        if (n.canhGioi <= 0) {
            T.gui(p, "&cPhàm nhân chưa thể ngự khí. Hãy dùng &fLăng Ba Vi Bộ &c(/kynang lang_ba)!");
            return;
        }
        if (n.canhGioi >= 2) {
            togglePhiHanh(p, n, false);
            return;
        }
        if (ds.containsKey(p.getUniqueId())) {
            tat(p, "&eĐã thu hồi linh khí, hạ cánh an toàn.");
            return;
        }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp không thể ngự khí!"); return; }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) pl.tuLuyen.dung(p, null);

        int cap = n.kyNang.getOrDefault(KyNang.NGU_KHI, 1);
        int thoiGian = Math.min(15, pl.getConfig().getInt("phi-hanh.luyen-khi.thoi-gian-giay", 6) + (cap - 1) / 2);
        float tocDo = (float) Math.max(0.05, Math.min(0.4, pl.getConfig().getDouble("phi-hanh.luyen-khi.toc-do", 0.12)));

        TrangThai st = new TrangThai(Loai.NGU_KHI, thoiGian, p.getFlySpeed(), p.getAllowFlight());
        ds.put(p.getUniqueId(), st);
        p.setAllowFlight(true);
        p.setFlySpeed(tocDo);
        p.setFlying(true);
        p.setFallDistance(0);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 16, 0.35, 0.15, 0.35, 0.04);
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.6f, 1.5f);
        T.gui(p, "&b✦ Ngự Khí khởi động! &7Thời gian tối đa: &f" + thoiGian + "s");
    }

    void togglePhiHanh(Player p, NguoiChoi n, boolean nguKiem) {
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        if (ds.containsKey(p.getUniqueId())) {
            tat(p, "&eĐã hạ cánh, thu hồi phi hành.");
            return;
        }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp không thể phi hành!"); return; }
        if (n.canhGioi <= 0) {
            T.gui(p, "&cPhàm nhân chưa thể phi hành. Hãy dùng &fLăng Ba Vi Bộ &c(/kynang lang_ba)!");
            return;
        }
        if (n.canhGioi == 1) {
            // Ở Luyện Khí dùng kỹ năng Ngự Khí (qua ThiTrien để kiểm tra hồi chiêu & linh lực)
            pl.thiTrien.dung(p, KyNang.NGU_KHI);
            return;
        }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) pl.tuLuyen.dung(p, null);

        if (nguKiem) {
            if (!n.kyNang.containsKey(KyNang.NGU_KIEM)) {
                T.gui(p, "&cCần lĩnh ngộ &bNgự Kiếm Thuật &cđể ngự kiếm phi hành!");
                return;
            }
            if (!camKiem(p)) {
                T.gui(p, "&cHãy cầm một thanh &fKiếm &ctrên tay chính để ngự kiếm phi hành!");
                return;
            }
            int xpCan = pl.getConfig().getInt("phi-hanh.ngu-kiem.xp-moi-giay", 1);
            double llCan = pl.getConfig().getDouble("phi-hanh.ngu-kiem.linh-luc-moi-giay", 6.0);
            if (n.canhGioi < 3 && layTongXp(p) < xpCan) {
                T.gui(p, "&cKhông đủ XP gốc để ngự kiếm (cần &f" + xpCan + " XP/s&c)!");
                return;
            }
            if (n.linhLuc < llCan) {
                T.gui(p, "&cThiếu linh lực để ngự kiếm (&b" + T.so(n.linhLuc) + "/" + T.so(llCan) + "&c)!");
                return;
            }
            float tocDo = (float) Math.max(0.08, Math.min(0.5, pl.getConfig().getDouble("phi-hanh.ngu-kiem.toc-do", 0.24)));
            ds.put(p.getUniqueId(), new TrangThai(Loai.NGU_KIEM, 0, p.getFlySpeed(), p.getAllowFlight()));
            p.setAllowFlight(true);
            p.setFlySpeed(tocDo);
            p.setFlying(true);
            p.setFallDistance(0);
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 18, 0.4, 0.1, 0.4, 0.04);
            p.getWorld().playSound(p.getLocation(), "item.trident.throw", 0.8f, 1.4f);
            T.gui(p, "&b&l✦ Ngự Kiếm Phi Hành! &7(Chuột giữa cầm kiếm hoặc &f/phihanh &7để hạ cánh)");
            return;
        }

        if (n.canhGioi == 2) {
            int xpCan = pl.getConfig().getInt("phi-hanh.truc-co.xp-moi-giay", 2);
            double llCan = pl.getConfig().getDouble("phi-hanh.truc-co.linh-luc-moi-giay", 8.0);
            if (layTongXp(p) < xpCan) {
                T.gui(p, "&cThiếu XP gốc để phi hành (cần &f" + xpCan + " XP/s&c)!");
                return;
            }
            if (n.linhLuc < llCan) {
                T.gui(p, "&cThiếu linh lực để phi hành (&b" + T.so(n.linhLuc) + "/" + T.so(llCan) + "&c)!");
                return;
            }
            float tocDo = (float) Math.max(0.08, Math.min(0.45, pl.getConfig().getDouble("phi-hanh.truc-co.toc-do", 0.20)));
            ds.put(p.getUniqueId(), new TrangThai(Loai.TRUC_CO, 0, p.getFlySpeed(), p.getAllowFlight()));
            p.setAllowFlight(true);
            p.setFlySpeed(tocDo);
            p.setFlying(true);
            p.setFallDistance(0);
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 20, 0.4, 0.15, 0.4, 0.05);
            p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.7f, 1.2f);
            T.gui(p, "&b✦ Trúc Cơ Phi Hành! &7Tốn &f" + xpCan + " XP gốc &7+ &b" + T.so(llCan) + " linh lực/s");
            return;
        }

        // Kim Đan (canhGioi >= 3): trực tiếp phi hành tới
        float tocDo = (float) Math.max(0.10, Math.min(0.6, pl.getConfig().getDouble("phi-hanh.kim-dan.toc-do", 0.30)));
        ds.put(p.getUniqueId(), new TrangThai(Loai.KIM_DAN, 0, p.getFlySpeed(), p.getAllowFlight()));
        p.setAllowFlight(true);
        p.setFlySpeed(tocDo);
        p.setFlying(true);
        p.setFallDistance(0);
        // Nhẹ nhàng đẩy tiến về phía trước theo hướng nhìn (phi hành tới)
        Vector dir = p.getLocation().getDirection().normalize();
        if (Math.abs(dir.getY()) > 0.6) dir.setY(Math.signum(dir.getY()) * 0.4);
        p.setVelocity(dir.multiply(0.45));
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 24, 0.5, 0.2, 0.5, 0.05);
        p.getWorld().playSound(p.getLocation(), "entity.blaze.shoot", 0.6f, 1.6f);
        T.gui(p, "&6&l✦ Kim Đan Phi Hành! &7Ngự không trực tiếp tới trước.");
    }

    void tat(Player p, String lyDo) {
        TrangThai st = ds.remove(p.getUniqueId());
        if (st == null) return;
        boolean giuBay = p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR;
        if (!giuBay) {
            // Thêm Slow Falling TRƯỚC khi tắt quyền bay để tránh mất máu rơi oan
            p.setFallDistance(0);
            if (!((org.bukkit.entity.Entity) p).isOnGround()) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0, false, false, false));
            }
            p.setFlying(false);
            p.setAllowFlight(st.allowCu);
            p.setFlySpeed(Math.max(0.01f, Math.min(1.0f, st.tocDoCu)));
        }
        if (lyDo != null) pl.thanhNho(p, lyDo);
    }

    void tatHet() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) tat(p, null);
            else ds.remove(u);
        }
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            NguoiChoi n = pl.kho.lay(u);
            TrangThai st = ds.get(u);
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                if (p != null) tat(p, null);
                else ds.remove(u);
                continue;
            }
            if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) {
                ds.remove(u);
                continue;
            }
            if (pl.doKiep.dang(p)) { tat(p, "&cĐang độ kiếp, hủy phi hành!"); continue; }

            switch (st.loai) {
                case NGU_KHI -> {
                    st.giayCon--;
                    p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 5, 0.25, 0.1, 0.25, 0.02);
                    pl.thanhNho(p, "&b✦ Ngự Khí còn: &f" + Math.max(0, st.giayCon) + "s");
                    if (st.giayCon <= 0) {
                        tat(p, "&eNgự Khí hết thời gian, hạ cánh an toàn!");
                    }
                }
                case TRUC_CO, NGU_KIEM -> {
                    if (n.canhGioi < 2) { tat(p, "&cCảnh giới không đủ!"); continue; }
                    if (st.loai == Loai.NGU_KIEM && !camKiem(p)) {
                        tat(p, "&eĐã cất kiếm, kết thúc Ngự Kiếm!");
                        continue;
                    }
                    if (!p.isFlying()) continue;
                    String key = st.loai == Loai.NGU_KIEM ? "ngu-kiem" : "truc-co";
                    int xpCan = n.canhGioi >= 3 ? 0 : pl.getConfig().getInt("phi-hanh." + key + ".xp-moi-giay", st.loai == Loai.NGU_KIEM ? 1 : 2);
                    double llCan = pl.getConfig().getDouble("phi-hanh." + key + ".linh-luc-moi-giay", st.loai == Loai.NGU_KIEM ? 6.0 : 8.0);
                    if (xpCan > 0 && layTongXp(p) < xpCan) {
                        tat(p, "&cHết XP gốc, buộc phải hạ cánh!");
                        continue;
                    }
                    if (n.linhLuc < llCan) {
                        tat(p, "&cHết linh lực, buộc phải hạ cánh!");
                        continue;
                    }
                    if (xpCan > 0) truXp(p, xpCan);
                    n.linhLuc -= llCan;
                    if (st.loai == Loai.NGU_KIEM) {
                        p.getWorld().spawnParticle(Particle.CRIT, p.getLocation().add(0, -0.1, 0), 6, 0.35, 0.05, 0.35, 0.01);
                        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, -0.1, 0), 3, 0.25, 0.05, 0.25, 0.01);
                        pl.thanhNho(p, "&b✦ Ngự Kiếm &8| &fXP: " + layTongXp(p) + " &8| &bLL: " + T.so(n.linhLuc));
                    } else {
                        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, -0.1, 0), 5, 0.3, 0.05, 0.3, 0.02);
                        pl.thanhNho(p, "&b✦ Phi Hành &8| &fXP: " + layTongXp(p) + " &8| &bLL: " + T.so(n.linhLuc));
                    }
                }
                case KIM_DAN -> {
                    if (n.canhGioi < 3) { tat(p, "&cCảnh giới không đủ!"); continue; }
                    if (!p.isFlying()) continue;
                    int xpCan = pl.getConfig().getInt("phi-hanh.kim-dan.xp-moi-giay", 0);
                    double llCan = pl.getConfig().getDouble("phi-hanh.kim-dan.linh-luc-moi-giay", 2.0);
                    if (xpCan > 0 && layTongXp(p) < xpCan) {
                        tat(p, "&cHết XP gốc, buộc phải hạ cánh!");
                        continue;
                    }
                    if (llCan > 0 && n.linhLuc < llCan) {
                        tat(p, "&cHết linh lực, buộc phải hạ cánh!");
                        continue;
                    }
                    if (xpCan > 0) truXp(p, xpCan);
                    n.linhLuc = Math.max(0, n.linhLuc - llCan);
                    p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, -0.1, 0), 5, 0.35, 0.05, 0.35, 0.02);
                    p.getWorld().spawnParticle(Particle.WAX_ON, p.getLocation().add(0, -0.1, 0), 3, 0.3, 0.05, 0.3, 0.02);
                    pl.thanhNho(p, "&6✦ Kim Đan Phi Hành &8| &bLL: " + T.so(n.linhLuc));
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
