package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import java.util.*;

/** /sit và /tuluyen: ngồi sát mặt đất 0.1 block, khóa cứng tọa độ & độ cao, chỉ Shift mới thoát, có hiệu ứng hạt. */
final class TuLuyen {
    static final class Phien {
        ArmorStand ghe;
        boolean tu;
        double nhan;
        int giay;
        double tong;
        long batDau;
        String worldName;
        double lockX, lockY, lockZ, groundY, standY;
        float lockYaw, lockPitch;
        int hatBuoc;
        List<String> lyDo = List.of();
    }

    private final TuTienPlugin pl;
    final Map<UUID, Phien> ds = new HashMap<>();
    private BukkitTask lockTask;

    TuLuyen(TuTienPlugin pl) { this.pl = pl; }

    void ngoi(Player p, boolean tu) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Phien cu = ds.get(p.getUniqueId());
        if (cu != null && cu.tu == tu) { dung(p, "Đứng dậy."); return; }
        if (tu && n.canhGioi == 0) {
            T.gui(p, n.daiThanh ? "Ngươi chưa thức tỉnh linh căn. Chuột phải &eQuyển Trục Trắc Linh&7 (mất thì gõ &f/tutien nhangiay&7)."
                    : "Phàm nhân chưa thể tu luyện. Luyện kỹ nghệ đủ &f" + pl.luat.mocDaiThanh() + "&7 cấp trước: &f/nghe");
            return;
        }
        if (tu && n.layLuuPhai() == LuuPhai.PHAT_TU) {
            T.gui(p, "&e" + Lang.raw("path_buddha_sit_tip", "Phật tu không tu đả tọa, mời liên tục ấn Shift dập đầu tụng kinh!"));
            return;
        }
        if (pl.doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp, ngồi cái gì mà ngồi!"); return; }
        if (pl.phiHanh != null && pl.phiHanh.dangBay(p.getUniqueId())) pl.phiHanh.tat(p, null);
        if (cu == null) {
            if (!taoGhe(p)) return;
            cu = ds.get(p.getUniqueId());
        }
        cu.tu = tu;
        cu.batDau = System.currentTimeMillis();
        if (tu) {
            String sitNgoai = pl.getConfig().getString("tu-luyen.lenh-sit-ngoai", "");
            if (sitNgoai != null && !sitNgoai.isBlank()) {
                p.performCommand(sitNgoai.startsWith("/") ? sitNgoai.substring(1) : sitNgoai);
            }
            tinhDiaDiem(p, n, cu);
            double mp = moiPhut(n, cu);
            T.gui(p, "&aNhập định thành công! &7Tốc độ: &b" + T.so(mp) + " tu vi/phút &8(+" + T.so(mp / 12.0) + "/5s)");
            for (String s : cu.lyDo) T.gui(p, " &8- " + s);
            T.gui(p, "&7Đã khóa tọa độ & độ cao (cách đất 0.1 khối). Bấm &fShift &7để xuất định.");
        } else {
            T.gui(p, "Đã ngồi (khóa tọa độ). Bấm Shift để đứng dậy.");
        }
    }

    /** Tìm độ cao mặt trên thực tế của khối rắn ngay dưới chân người chơi (hỗ trợ cả slab/cầu thang). */
    private double timMatDat(Location loc) {
        World w = loc.getWorld();
        if (w == null) return loc.getY();
        int bx = loc.getBlockX();
        int bz = loc.getBlockZ();
        int startY = loc.getBlockY();
        for (int dy = 0; dy <= 2; dy++) {
            Block b = w.getBlockAt(bx, startY - dy, bz);
            if (!b.getType().isAir() && !b.isPassable()) {
                try {
                    BoundingBox bb = b.getBoundingBox();
                    if (bb.getHeight() > 0.01) {
                        double topY = bb.getMaxY();
                        if (topY <= loc.getY() + 0.6) return topY;
                    }
                } catch (Throwable ignored) {}
                return (startY - dy) + 1.0;
            }
        }
        return loc.getY();
    }

    private ArmorStand spawnGhe(World w, Location standLoc) {
        return w.spawn(standLoc, ArmorStand.class, st -> {
            st.setVisible(false);
            st.setGravity(false);
            st.setMarker(true);
            st.setSmall(false);
            st.setBasePlate(false);
            st.setInvulnerable(true);
            st.setCollidable(false);
            st.setPersistent(false);
            st.setSilent(true);
        });
    }

    private boolean taoGhe(Player p) {
        if (p.isInsideVehicle() || p.isGliding()) {
            T.gui(p, "&cKhông thể ngồi khi đang cưỡi hoặc lướt.");
            return false;
        }
        if (!((Entity) p).isOnGround() && p.getFallDistance() > 0.5f) {
            T.gui(p, "&cPhải đứng yên trên mặt đất.");
            return false;
        }
        Location pLoc = p.getLocation();
        World w = pLoc.getWorld();
        if (w == null) return false;

        double cachMatDat = pl.getConfig().getDouble("tu-luyen.cach-mat-dat", 0.10);
        // Trên Paper 1.20.4+/1.21.11, ArmorStand marker có passengerAttachment=0 và player vehicle offset ~ -0.60,
        // nâng +0.60 từ (groundY + 0.10) để chân người chơi nằm sát mặt đất đúng 0.1 khối, không bị thụt/kẹt block.
        double offsetGhe = pl.getConfig().getDouble("tu-luyen.do-cao-ghe", 0.60);

        double groundY = timMatDat(pLoc);
        double lockX = pLoc.getX();
        double lockZ = pLoc.getZ();
        double lockY = groundY + cachMatDat;
        double standY = lockY + offsetGhe;
        float yaw = pLoc.getYaw();

        Location standLoc = new Location(w, lockX, standY, lockZ, yaw, 0f);
        ArmorStand a = spawnGhe(w, standLoc);

        Phien cu = new Phien();
        cu.ghe = a;
        cu.batDau = System.currentTimeMillis();
        cu.worldName = w.getName();
        cu.lockX = lockX;
        cu.lockY = lockY;
        cu.lockZ = lockZ;
        cu.groundY = groundY;
        cu.standY = standY;
        cu.lockYaw = yaw;
        cu.lockPitch = pLoc.getPitch();

        ds.put(p.getUniqueId(), cu);
        if (!a.addPassenger(p)) {
            ds.remove(p.getUniqueId());
            a.remove();
            T.gui(p, "&cKhông ngồi được ở đây.");
            return false;
        }
        p.setFallDistance(0);
        p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
        batLockTask();
        return true;
    }

    private void batLockTask() {
        if (lockTask == null) {
            lockTask = Bukkit.getScheduler().runTaskTimer(pl, this::tickKhoa, 5L, 5L);
        }
    }

    private void tatLockTaskNeuRong() {
        if (ds.isEmpty() && lockTask != null) {
            lockTask.cancel();
            lockTask = null;
        }
    }

    /** Chạy mỗi 5 tick (0.25s) khi có người đang tu luyện: khóa cứng tọa độ, độ cao, chống rớt ghế & tạo hạt mượt. */
    private void tickKhoa() {
        if (ds.isEmpty()) {
            tatLockTaskNeuRong();
            return;
        }
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            Phien s = ds.get(u);
            if (p == null || !p.isOnline() || p.isDead() || s == null) {
                ds.remove(u);
                if (s != null && s.ghe != null) s.ghe.remove();
                continue;
            }
            World w = Bukkit.getWorld(s.worldName);
            if (w == null || !p.getWorld().equals(w)) {
                dung(p, null);
                continue;
            }

            Location standLoc = new Location(w, s.lockX, s.standY, s.lockZ, s.lockYaw, 0f);
            // Nếu ArmorStand bị xóa ngoài ý muốn (chunk unload / clear lag), tạo lại ngay để không tự hủy tu luyện
            if (s.ghe == null || !s.ghe.isValid()) {
                s.ghe = spawnGhe(w, standLoc);
                s.ghe.addPassenger(p);
            } else {
                // Khóa cứng tọa độ & độ cao của ghế
                Location cur = s.ghe.getLocation();
                if (Math.abs(cur.getX() - s.lockX) > 0.01
                        || Math.abs(cur.getY() - s.standY) > 0.01
                        || Math.abs(cur.getZ() - s.lockZ) > 0.01) {
                    s.ghe.teleport(standLoc, PlayerTeleportEvent.TeleportCause.PLUGIN);
                }
                if (!s.ghe.getPassengers().contains(p)) {
                    // Chỉ cho thoát nếu người chơi chủ động bấm Shift
                    if (p.isSneaking()) {
                        dung(p, null);
                        continue;
                    }
                    s.ghe.addPassenger(p);
                }
            }
            p.setFallDistance(0);

            // Hiệu ứng hạt mượt khi đang nhập định
            if (s.tu) {
                s.hatBuoc++;
                hieuUngTuLuyen(w, s);
            }
        }
        tatLockTaskNeuRong();
    }

    private void hieuUngTuLuyen(World w, Phien s) {
        double yBase = s.groundY + 0.12;
        double goc = s.hatBuoc * 0.45;
        // 2 tia linh khí xoáy quanh người chơi khi ngồi thiền
        for (int i = 0; i < 2; i++) {
            double ang = goc + i * Math.PI;
            double r = 0.85;
            double yOff = ((s.hatBuoc * 0.18 + i * 0.9) % 1.9);
            Location pt = new Location(w, s.lockX + Math.cos(ang) * r, yBase + yOff, s.lockZ + Math.sin(ang) * r);
            HieuUng.hat(pt, "END_ROD", 1, 0, 0, 0, 0);
        }
        // Vòng tụ linh dưới chân sát mặt đất (mỗi 2 chu kỳ = 0.5s)
        if (s.hatBuoc % 2 == 0) {
            for (int i = 0; i < 6; i++) {
                double ang = goc * 0.5 + (2.0 * Math.PI * i) / 6.0;
                Location ring = new Location(w, s.lockX + Math.cos(ang) * 1.15, yBase, s.lockZ + Math.sin(ang) * 1.15);
                HieuUng.hat(ring, "ENCHANT", 1, 0.05, 0.05, 0.05, 0.15);
            }
        }
        // Đợt hạt nhẹ phía trên đầu mỗi 1s
        if (s.hatBuoc % 4 == 0) {
            Location center = new Location(w, s.lockX, yBase + 0.8, s.lockZ);
            HieuUng.hat(center, "PORTAL", 4, 0.5, 0.4, 0.5, 0.1);
        }
    }

    boolean dangKhoa(UUID u) {
        return ds.containsKey(u);
    }

    boolean dangTrongThoiGianAnHan(UUID u) {
        Phien s = ds.get(u);
        return s != null && System.currentTimeMillis() - s.batDau < 2000L;
    }

    /** Tìm vị trí đứng dậy an toàn tại (lockX, groundY, lockZ), đảm bảo không kẹt trong block. */
    private Location viTriThoatAnToan(Player p, Phien s) {
        World w = Bukkit.getWorld(s.worldName);
        if (w == null) return p.getLocation();
        double y = s.groundY + 0.05;
        Location base = new Location(w, s.lockX, y, s.lockZ, p.getLocation().getYaw(), p.getLocation().getPitch());
        // Nếu chân hoặc đầu nằm trong block rắn thì đẩy lên mặt thoáng gần nhất
        for (int i = 0; i < 4; i++) {
            Block bFoot = base.getBlock();
            Block bHead = base.clone().add(0, 1, 0).getBlock();
            if (!bFoot.getType().isSolid() && !bHead.getType().isSolid()) {
                return base;
            }
            base.setY(Math.floor(base.getY()) + 1.0);
        }
        return base;
    }

    void dung(Player p, String ly) {
        Phien s = ds.remove(p.getUniqueId());
        if (s == null) return;
        if (s.ghe != null && s.ghe.isValid()) {
            s.ghe.eject();
            s.ghe.remove();
        }
        Location safe = viTriThoatAnToan(p, s);
        if (p.isOnline() && !p.isDead()) {
            p.teleport(safe, PlayerTeleportEvent.TeleportCause.PLUGIN);
            p.setFallDistance(0);
        }
        if (s.tu) T.gui(p, (ly == null ? "Xuất định." : ly) + " Thu được &b" + T.so(s.tong) + " tu vi&7.");
        tatLockTaskNeuRong();
    }

    void dungHet() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) dung(p, null);
            else {
                Phien s = ds.remove(u);
                if (s != null && s.ghe != null) s.ghe.remove();
            }
        }
        tatLockTaskNeuRong();
    }

    double moiPhut(NguoiChoi n, Phien s) {
        LuuPhai lp = n.layLuuPhai();
        double lpMul = lp == null ? 1.0 : lp.sitMul;
        double rdMul = (n.canhGioi == 3 && n.rungKimDan) ? 0.85 : 1.0;
        return pl.luat.cg(n).tuLuyen() * (n.linhCan == null ? 1 : n.linhCan.tocDo) * s.nhan * lpMul * rdMul;
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u);
            Phien s = ds.get(u);
            NguoiChoi n = pl.kho.lay(u);
            if (p == null || n == null || !p.isOnline()) {
                ds.remove(u);
                if (s != null && s.ghe != null) s.ghe.remove();
                continue;
            }
            if (!s.tu) continue;
            s.giay++;
            if (s.giay % 60 == 0) {
                tinhDiaDiem(p, n, s);
                pl.nhiemVu.tien(p, NhiemVu.Viec.THIEN, 1);
            }
            if (s.giay % 5 == 0) {
                double x = moiPhut(n, s) / 12.0, truoc = n.tuVi;
                int tang = n.tang;
                pl.themTuVi(p, n, x);
                if (n.tang == tang && n.tuVi <= truoc) {
                    dung(p, "&eBình cảnh! Tu vi đã đầy.");
                    continue;
                }
                s.tong += x;
                Location burst = new Location(p.getWorld(), s.lockX, s.groundY + 1.0, s.lockZ);
                HieuUng.vongXoan(new Location(p.getWorld(), s.lockX, s.groundY + 0.15, s.lockZ), "END_ROD", 1.1, 14, 1.8);
                HieuUng.hat(burst, "ENCHANT", 12, 0.5, 0.5, 0.5, 0.2);
                pl.thanhNho(p, "&bNhập định... &f+" + T.so(x) + " tu vi &8(tổng: +" + T.so(s.tong) + " | Shift để thoát)");
            }
        }
        tatLockTaskNeuRong();
    }

    private void tinhDiaDiem(Player p, NguoiChoi n, Phien s) {
        Location l = p.getLocation(); World w = l.getWorld(); double k = 1; List<String> ly = new ArrayList<>();
        double b;
        if (l.getY() >= 120 && (b = cf("nui-cao")) > 0) { k += b; ly.add("Núi cao &a+" + pt(b)); }
        if (w.getEnvironment() == World.Environment.NORMAL && w.getTime() >= 13000 && w.getTime() < 23000 && (b = cf("ban-dem")) > 0) { k += b; ly.add("Đêm khuya &a+" + pt(b)); }
        String biome = ((Keyed) l.getBlock().getBiome()).getKey().getKey();
        for (NguHanh h : n.he) if (hop(h, biome, w) && (b = cf("cong-huong-ngu-hanh")) > 0) { k += b; ly.add("Cộng hưởng hệ " + h.mau + h.ten + " &a+" + pt(b)); break; }
        int am = 0; Block g = l.getBlock();
        for (int x = -4; x <= 4; x++) for (int y = -2; y <= 3; y++) for (int z = -4; z <= 4; z++) {
            Material m = g.getRelative(x, y, z).getType();
            if (m == Material.AMETHYST_BLOCK || m == Material.BUDDING_AMETHYST) am++;
        }
        b = Math.min(cf("toi-da-thach-anh-tim"), am * cf("moi-khoi-thach-anh-tim"));
        if (b > 0) { k += b; ly.add("Tụ linh trận thạch anh tím &a+" + pt(b)); }
        ConfigurationSection ld = pl.linhDia;
        String tenMax = null; double max = 1;
        for (String t : ld.getKeys(false)) {
            ConfigurationSection c = ld.getConfigurationSection(t);
            if (c == null || !w.getName().equals(c.getString("world"))) continue;
            double dx = c.getDouble("x") - l.getX(), dy = c.getDouble("y") - l.getY(), dz = c.getDouble("z") - l.getZ(), r = c.getDouble("ban-kinh");
            if (dx * dx + dy * dy + dz * dz <= r * r && c.getDouble("nhan") > max) { max = c.getDouble("nhan"); tenMax = t; }
        }
        if (tenMax != null) { k *= max; ly.add("Linh địa &d" + tenMax + " &ax" + T.so(max)); }
        s.nhan = k; s.lyDo = ly;
    }

    private double cf(String k) { return pl.getConfig().getDouble("tu-luyen." + k); }
    private static String pt(double b) { return T.so(b * 100) + "%"; }
    private static boolean hop(NguHanh h, String b, World w) {
        String[] tu = switch (h) {
            case KIM -> new String[]{"peaks", "stony", "windswept", "dripstone"};
            case MOC -> new String[]{"forest", "jungle", "taiga", "grove", "lush", "garden"};
            case THUY -> new String[]{"ocean", "river", "beach", "swamp", "frozen", "ice"};
            case HOA -> new String[]{"desert", "savanna", "nether", "basalt", "crimson"};
            case THO -> new String[]{"badlands", "plains", "meadow", "deep_dark"};
        };
        if (h == NguHanh.HOA && w.getEnvironment() == World.Environment.NETHER) return true;
        for (String s : tu) if (b.contains(s)) return true;
        return false;
    }
}
