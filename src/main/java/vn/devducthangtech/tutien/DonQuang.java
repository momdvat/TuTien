package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Độn Quang (v1.19.0): Trúc Cơ trở lên bay bằng ánh sáng thanh ngọc, Luyện Khí chỉ lướt được một đoạn 18 ô. */
final class DonQuang implements Listener {
    static final int NGOC = 0x48F5D2, TRANG = 0xE8FFF9;
    private static final double PI2 = Math.PI * 2;
    private static final class Bay { float tocCu; boolean choBayCu; float nen; long boc, bocCho; PhapTuong.Canh canh; Location cu; double toc; }
    private final TuTienPlugin pl; private final PhapTuong pt; private final Map<UUID, Bay> ds = new HashMap<>();
    DonQuang(TuTienPlugin pl) { this.pl = pl; this.pt = pl.phapThuat.pt; }

    boolean dangBay(UUID id) { return ds.containsKey(id); }
    private double muc(String k, int cg, double... md) { List<Double> l = pl.getConfig().getDoubleList("don-quang." + k); int i = Math.max(0, cg - 2); if (!l.isEmpty()) return l.get(Math.min(i, l.size() - 1)); return md[Math.min(i, md.length - 1)]; }

    /** Trả về false nếu không cất cánh được. */
    boolean bat(Player p, NguoiChoi n) {
        UUID id = p.getUniqueId();
        if (n.canhGioi < 2) return luot(p);
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) { T.gui(p, "&7Chế độ này vốn đã bay được, không cần Độn Quang."); return false; }
        if (pl.docQuyen.khoaBay(id)) { pl.thanhNho(p, "&cĐang bị trấn áp, không thể rời mặt đất!"); return false; }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp không thể độn quang!"); return false; }
        double ton = ton(p, n); if (n.linhLuc < ton * 3) { pl.thanhNho(p, "&cThiếu linh lực để độn quang."); return false; }
        pl.tuLuyen.dung(p, null); pl.phiHanh.tat(p, null); pl.thiTrien.huyNguPhong(p, null);
        Bay b = new Bay(); b.tocCu = p.getFlySpeed(); b.choBayCu = p.getAllowFlight(); b.cu = p.getLocation();
        b.nen = (float) Math.min(tran(), pl.phiHanh.tocDoTheoCanhGioi(n) * muc("nhan-toc-do", n.canhGioi, 2.2, 2.8, 3.5));
        ds.put(id, b); pl.phapThien.mienTruTam(p);
        p.setAllowFlight(true); p.setFlySpeed(b.nen); p.setFallDistance(0);
        if (((Entity) p).isOnGround()) p.setVelocity(new Vector(0, 0.6, 0));
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (ds.get(id) == b && p.isOnline()) p.setFlying(true); }, 4L);
        khoiPhat(p); b.canh = canhBay(p, b);
        T.gui(p, "&b✦ Độn Quang! &7Tiêu hao mỗi giây: " + Luat.chuLl(ton, pl.luat.chiSoTong(p, n).linhLuc()) + "&7. Shift hoặc Ctrl khi bay: bộc tốc.");
        return true;
    }
    private double tran() { return Math.max(0.1, Math.min(1, pl.getConfig().getDouble("don-quang.toc-do-toi-da", 0.95))); }
    private double ton(Player p, NguoiChoi n) { return pl.luat.chiSoTong(p, n).linhLuc() * muc("linh-luc-moi-giay", n.canhGioi, 3.5, 0.9, 0.2, 0.035) / 100 * PhiHanh.heSoTieuHao(n); }

    void tat(Player p, String lyDo, boolean roiCham) {
        Bay b = ds.remove(p.getUniqueId()); if (b == null) return;
        if (b.canh != null) b.canh.ket();
        p.setFlySpeed(b.tocCu);
        boolean tuDo = p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR;
        if (!tuDo) { p.setFlying(false); p.setAllowFlight(b.choBayCu); }
        p.setFallDistance(0);
        if (roiCham && !tuDo) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, false, false, true));
        if (p.isOnline()) pl.phapThien.mienTruTam(p);
        if (lyDo != null) T.gui(p, lyDo);
    }
    /** Bị phá chiêu hoặc trúng đòn nặng. */
    void ngat(Player p) { if (dangBay(p.getUniqueId())) { p.getWorld().playSound(p.getLocation(), "block.glass.break", 1.2f, 1.2f); tat(p, "&c✖ Độn quang bị đánh tan!", true); } }
    void tatHet() { for (UUID u : new ArrayList<>(ds.keySet())) { Player p = Bukkit.getPlayer(u); if (p != null) tat(p, null, true); } ds.clear(); }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u); NguoiChoi n = pl.kho.lay(u); if (p == null || n == null) { ds.remove(u); continue; }
            if (pl.docQuyen.khoaBay(u)) { ngat(p); continue; }
            if (!p.isFlying() && ((Entity) p).isOnGround() && ds.get(u).canh.t > 20) { tat(p, "&eĐã hạ độn quang.", false); continue; }
            double x = ton(p, n); if (n.linhLuc < x) { tat(p, "&cHết linh lực! Độn quang tan, thân thể rơi chậm 3 giây.", true); continue; }
            n.linhLuc -= x; pl.phapThien.mienTruTam(p);
            if (!n.cheDoSkill) pl.thanhNho(p, "&b✦ Độn Quang &7| " + Luat.truLl(x, pl.luat.chiSoTong(p, n).linhLuc()) + "/s &8| Linh lực " + T.soLon(n.linhLuc));
        }
    }
    private void bocToc(Player p) {
        Bay b = ds.get(p.getUniqueId()); NguoiChoi n = pl.kho.lay(p.getUniqueId()); long gio = System.currentTimeMillis();
        if (b == null || n == null || !p.isFlying() || b.bocCho > gio) return;
        double x = Luat.tonLl(8, 2, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc()); if (n.linhLuc < x) return;
        n.linhLuc -= x; b.boc = gio + 1500; b.bocCho = gio + 8000; p.setFlySpeed((float) Math.min(1, b.nen * 1.5)); khoiPhat(p);
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (ds.get(p.getUniqueId()) == b) p.setFlySpeed(b.nen); }, 30L);
    }

    // ---------- hình ảnh ----------
    /** Ba vòng sóng khí thanh ngọc mở rộng 6-9 khối. */
    private void khoiPhat(Player p) {
        Location o = p.getLocation(); List<Vat> v = new ArrayList<>();
        pt.dien(p, null, 18, c -> {
            if (c.t == 0) { for (int i = 0; i < 24; i++) v.add(c.vat(i % 2 == 0 ? Material.CYAN_STAINED_GLASS : Material.SEA_LANTERN, o)); c.tieng(o, "entity.ender_dragon.flap", 1.3, 1.4); c.tieng(o, "block.beacon.activate", 1, 1.8); }
            for (int k = 0; k < 3; k++) { double t = c.doan(k * 3, k * 3 + 12), rr = (6 + 1.5 * k) * ham(t); for (int i = 0; i < 8; i++) { double g = i * PI2 / 8 + k * 0.4 + c.t * 0.05; v.get(k * 8 + i).dat(tron(o, rr, g, 0.2 + k * 0.5), quayY(-g), 0.12, 0.12, t <= 0 || t >= 1 ? 0 : 0.5 + rr * 0.35 * (1 - t)); } if (t > 0 && t < 1 && c.t % 2 == 0) vong(cong(o, 0, 0.2 + k * 0.5, 0), rr, k == 1 ? TRANG : NGOC, 1.3f, 26, c.t * 0.1); }
        });
    }
    private PhapTuong.Canh canhBay(Player p, Bay b) {
        List<Vat> khi = new ArrayList<>(), duoi = new ArrayList<>(), tran = new ArrayList<>(); Vat[] kim = {null}; double[] pha = {0}; // 0 đứng yên .. 1 bay nhanh
        return pt.dien(p, null, Integer.MAX_VALUE, c -> {
            Location o = p.getLocation(), giua = cong(o, 0, 0.9, 0);
            if (c.t == 0) {
                for (int i = 0; i < 10; i++) khi.add(c.vat(i % 2 == 0 ? Material.SEA_LANTERN : Material.LIGHT_BLUE_STAINED_GLASS, o));
                for (int i = 0; i < 4; i++) duoi.add(c.vat(i == 0 ? Material.SEA_LANTERN : Material.CYAN_STAINED_GLASS, o));
                for (int i = 0; i < 20; i++) tran.add(c.vat(i < 12 ? Material.CYAN_STAINED_GLASS : Material.SEA_LANTERN, o));
                kim[0] = c.vat(Material.DIAMOND_BLOCK, o, TRANG);
            }
            Vector v = o.getWorld() == b.cu.getWorld() ? o.toVector().subtract(b.cu.toVector()) : new Vector(); b.cu = o; b.toc = b.toc * 0.7 + v.length() * 0.3;
            pha[0] += ((b.toc > 0.25 ? 1 : 0) - pha[0]) * 0.18; double nhanh = pha[0], dung = 1 - nhanh; boolean boc = b.boc > System.currentTimeMillis();
            Vector h = v.lengthSquared() > 0.01 ? v.clone().normalize() : o.getDirection(); Vector a = phai(h), d = a.clone().crossProduct(h).normalize(); Quaternionf q = nhin(h);
            for (int i = 0; i < 10; i++) { double g = c.t * 0.35 + i * PI2 / 10, rr = 1.15; khi.get(i).dat(cong(cong(cong(giua, h, 1.1), a, Math.cos(g) * rr), d, Math.sin(g) * rr), new Quaternionf(q).rotateZ((float) g), 0.1 * nhanh, 0.1 * nhanh, 0.55 * nhanh); }
            double dai = (boc ? 9 : 6) * nhanh, lui = 0.8;
            for (int i = 0; i < 4; i++) { double l = dai * (0.42 - i * 0.07), to = (0.42 - i * 0.09) * nhanh; duoi.get(i).dat(cong(giua, h, -(lui + l / 2)), new Quaternionf(q).rotateZ(c.t * 0.2f), to, to, l); lui += l * 0.8; }
            if (nhanh > 0.3) { for (int i = 0; i < (boc ? 8 : 4); i++) mau(cong(cong(cong(giua, h, -1 - i * 1.1), a, Math.cos(c.t + i) * 0.35), d, Math.sin(c.t + i) * 0.35), i % 2 == 0 ? NGOC : TRANG, 1.6f - i * 0.12f); if (c.t % 2 == 0) for (int s = -1; s <= 1; s += 2) HieuUng.hat(cong(cong(giua, a, s * 1.6), h, -2), "END_ROD", 1, 0.2, 0.4, 0.2, 0); }
            // Đứng yên: hai pháp trận đồng tâm quay ngược chiều dưới chân
            Location san = cong(o, 0, -0.25, 0); double[][] vongTran = {{12, 2.1, 0.02, 0.85}, {8, 1.25, -0.035, 0.72}};
            for (int k = 0, j = 0; k < 2; k++) for (int i = 0; i < vongTran[k][0]; i++, j++) { double g = c.t * vongTran[k][2] + i * PI2 / vongTran[k][0]; tran.get(j).dat(tron(san, vongTran[k][1], g, -k * 0.12), quayY(-g), 0.09 * dung, 0.05 * dung, vongTran[k][3] * dung); }
            if (dung > 0.6 && c.t % 5 == 0) tranDo(san, 2.4, 5, c.t * 0.02, NGOC, TRANG);
            kim[0].dat(tron(cong(o, 0, 2.5, 0), 0.5, c.t * 0.05, Math.sin(c.t * 0.08) * 0.1), new Quaternionf().rotateY(c.t * 0.06f).rotateX(0.785f).rotateZ(0.615f), 0.22 * dung);
        });
    }

    /** Tiểu Độn Quang: lướt tối đa 18 ô về phía đang nhìn, dừng trước vật cản. */
    boolean luot(Player p) {
        if (pl.docQuyen.khoaBay(p.getUniqueId()) || pl.doKiep.dang(p)) { pl.thanhNho(p, "&cĐang bị trấn áp, không thể độn quang!"); return false; }
        World w = p.getWorld(); Location tu = p.getLocation(), mat = p.getEyeLocation(); Vector h = mat.getDirection().normalize();
        RayTraceResult r = w.rayTraceBlocks(mat, h, 18, FluidCollisionMode.NEVER, true); double xa = r == null ? 18 : r.getHitPosition().distance(mat.toVector()) - 0.8; Location toi = null;
        // Nhìn hơi chúc xuống là chân cắm vào đất, nên mỗi điểm được nâng tối đa 2 ô để đáp trên mặt đất
        for (double d = xa; d > 1.5 && toi == null; d -= 0.5) for (int k = 0; k <= 4; k++) {
            Location l = cong(cong(tu, h, d), 0, k * 0.5, 0); if (!w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) break;
            if (l.getBlock().isPassable() && cong(l, 0, 1, 0).getBlock().isPassable() && !l.getBlock().isLiquid() && w.getWorldBorder().isInside(l)) { toi = l; break; }
        }
        if (toi == null) { pl.thanhNho(p, "&7Phía trước không có chỗ để lướt."); return false; }
        pl.tuLuyen.dung(p, null); pl.phapThien.mienTruTam(p); Location den = toi, a = cong(tu, 0, 0.9, 0), z = cong(den, 0, 0.9, 0);
        p.teleport(den, PlayerTeleportEvent.TeleportCause.PLUGIN); p.setFallDistance(0); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 30, 0, false, false, false)); khoiPhat(p);
        pt.dien(p, null, 16, c -> {
            if (c.t == 0) { c.vat(Material.SEA_LANTERN, a); c.vat(Material.CYAN_STAINED_GLASS, a); doanThang(a, z, NGOC, 1.5f, 0.45); doanThang(a, z, TRANG, 0.9f, 0.7); c.tieng(z, "entity.enderman.teleport", 0.8, 1.8); }
            double k = em(c.doan(2, 16)); Location dau = noi(a, z, k); double dai = dau.distance(z), to = 0.4 * (1 - k);
            for (int i = 0; i < 2; i++) c.vat.get(i).dat(noi(dau, z, 0.5), nhin(h), to * (0.5 + i), to * (0.5 + i), dai);
        });
        return true;
    }

    // ---------- sự kiện ----------
    @EventHandler(ignoreCancelled = true) public void shift(PlayerToggleSneakEvent e) { if (e.isSneaking()) bocToc(e.getPlayer()); }
    @EventHandler(ignoreCancelled = true) public void chay(PlayerToggleSprintEvent e) { if (e.isSprinting()) bocToc(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void trungDon(EntityDamageEvent e) { if (e.getEntity() instanceof Player p && dangBay(p.getUniqueId()) && e.getFinalDamage() > pl.mauToiDa(p) * 0.2) ngat(p); }
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true) public void vaTuong(EntityDamageEvent e) { if (e.getEntity() instanceof Player p && dangBay(p.getUniqueId()) && (e.getCause() == EntityDamageEvent.DamageCause.FLY_INTO_WALL || e.getCause() == EntityDamageEvent.DamageCause.FALL)) e.setCancelled(true); }
}
