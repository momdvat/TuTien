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
        boolean trongTran, dong;
        final List<DaiLua> lua = new ArrayList<>();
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
            T.gui(p, "&aNhập định thành công! &7Tốc độ: &b" + T.so(mp) + " tu vi/phút &8(tắt hạt: /tuluyen hieuung)");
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

    /** Một dải linh khí Bezier đang chảy về đan điền: a -> b -> c -> d, k là vị trí đầu dải. */
    private static final class DaiLua {
        final Location a, b, c, d; final int rgb; double k;
        DaiLua(Location a, Location b, Location c, Location d, int rgb) { this.a = a; this.b = b; this.c = c; this.d = d; this.rgb = rgb; }
        Location tai(double t) {
            double u = 1 - t, x = u * u * u, y = 3 * u * u * t, z = 3 * u * t * t, v = t * t * t;
            return new Location(a.getWorld(), a.getX() * x + b.getX() * y + c.getX() * z + d.getX() * v, a.getY() * x + b.getY() * y + c.getY() * z + d.getY() * v, a.getZ() * x + b.getZ() * y + c.getZ() * z + d.getZ() * v);
        }
    }
    private static final int NGOC = 0x44F0C8, KIM = 0xFFE699;
    private static double rd(double a, double b) { return java.util.concurrent.ThreadLocalRandom.current().nextDouble(a, b); }

    private void hieuUngTuLuyen(World w, Phien s) {
        Location dan = new Location(w, s.lockX, s.groundY + 0.75, s.lockZ);
        List<Player> xem = new ArrayList<>();
        for (Player v : w.getPlayers()) {
            NguoiChoi n = pl.kho.lay(v.getUniqueId());
            if (n != null && n.hieuUngThien && v.getLocation().distanceSquared(dan) < 48 * 48) xem.add(v);
        }
        if (xem.isEmpty()) { s.lua.clear(); return; }
        double yBase = s.groundY + 0.12, goc = s.hatBuoc * 0.45;
        for (int i = 0; i < 2; i++) {
            double ang = goc + i * Math.PI, yOff = (s.hatBuoc * 0.18 + i * 0.9) % 1.9;
            HieuUng.hatCho(xem, new Location(w, s.lockX + Math.cos(ang) * 0.85, yBase + yOff, s.lockZ + Math.sin(ang) * 0.85), "END_ROD", 1, 0, 0, 0, 0);
        }
        if (s.hatBuoc % 2 == 0) for (int i = 0; i < 8; i++) {
            double ang = goc * 0.5 + Math.PI * i / 4;
            HieuUng.mauCho(xem, new Location(w, s.lockX + Math.cos(ang) * 1.25, yBase, s.lockZ + Math.sin(ang) * 1.25), i % 2 == 0 ? NGOC : KIM, 0.9f);
        }
        // Đông người ngồi gần nhau thì mỗi người chỉ còn một dải
        if (s.hatBuoc % 20 == 1) {
            int dong = 0;
            for (Phien x : ds.values()) if (x.tu && x.worldName.equals(s.worldName) && Math.hypot(x.lockX - s.lockX, x.lockZ - s.lockZ) < 24) dong++;
            s.dong = dong > 5;
        }
        int toiDa = s.dong ? 1 : 2 + (int) Math.round(2 * Math.max(0, Math.min(1, (s.nhan - 1) / 0.65))); // linh khí càng đậm càng nhiều dải
        if (s.hatBuoc % 3 == 0 && s.lua.size() < toiDa) {
            double g = rd(0, Math.PI * 2), r = rd(12, 22), cuon = rd(0, 1) < 0.5 ? 1 : -1;
            Location a = dan.clone().add(Math.cos(g) * r, rd(1.5, 8), Math.sin(g) * r);
            Location b = dan.clone().add(Math.cos(g + cuon * 0.9) * r * 0.75, rd(3, 7), Math.sin(g + cuon * 0.9) * r * 0.75);
            Location c = dan.clone().add(Math.cos(g + cuon * 2.2) * r * 0.3, rd(0.5, 3), Math.sin(g + cuon * 2.2) * r * 0.3);
            s.lua.add(new DaiLua(a, b, c, dan, s.lua.size() % 2 == 0 ? NGOC : KIM));
        }
        for (Iterator<DaiLua> it = s.lua.iterator(); it.hasNext(); ) {
            DaiLua l = it.next(); l.k += 0.09;
            for (int i = 0; i < 12; i++) {
                double t = l.k - i * 0.028;
                if (t >= 0 && t <= 1) HieuUng.mauCho(xem, l.tai(t), l.rgb, (float) (1.7 - i * 0.1)); // đầu dải dày, đuôi mảnh dần
            }
            if (l.k > 1.33) { it.remove(); HieuUng.hatCho(xem, dan, "ENCHANT", 6, 0.25, 0.25, 0.25, 0.3); }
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

    double heSoTieuCanhGioi(NguoiChoi n) {
        double giam = Math.max(0.0, cf("giam-moi-tang")), san = Math.max(0.10, Math.min(1.0, cf("giam-moi-tang-min")));
        double x = n.tang <= 1 ? 1.0 : Math.max(san, 1.0 - (n.tang - 1) * giam);
        return n.tang % 3 == 0 && n.tang > 0 ? x * (1 - Math.max(0, Math.min(0.9, cf("binh-canh")))) : x;
    }
    /** Ngồi quá lâu thì đan điền bão hòa; nghỉ tay hoặc Thanh Thần Đan sẽ giải. */
    boolean baoHoa(NguoiChoi n) { double m = cf("bao-hoa-sau-phut"); return m > 0 && n.thienLien >= m * 60; }
    /** Hệ số linh khí địa hình, cộng thêm trận bàn nếu đang bày, kẹp ở trần. */
    private double nongDo(Phien s) { return Math.min(Math.max(1, cf("tran-he-so-linh-khi")), s.nhan + (s.trongTran ? cf("tu-linh-tran") : 0)); }
    static String tenNongDo(double x) { return x <= 1.125 ? "&7Mỏng manh" : x <= 1.255 ? "&bThanh tịnh" : x <= 1.405 ? "&eSung mãn" : x <= 1.555 ? "&6Nồng đậm" : "&d&lTiên gia phúc địa"; }

    double moiPhut(NguoiChoi n, Phien s) {
        LuuPhai lp = n.layLuuPhai();
        double lpMul = lp == null ? 1.0 : lp.sitMul;
        double rdMul = (n.canhGioi == 3 && n.rungKimDan) ? 0.85 : 1.0;
        double danMul = (n.thanhThanDen > System.currentTimeMillis() ? 1.15 : 1.0) * (baoHoa(n) ? Math.max(0.05, cf("bao-hoa-he-so")) : 1.0);
        return pl.luat.tuLuyen(n) * heSoTieuCanhGioi(n) * (n.linhCan == null ? 1 : n.linhCan.tocDo) * nongDo(s) * lpMul * rdMul * danMul;
    }

    void giay() {
        // Không ngồi thì đan điền vơi dần, nhanh gấp ba lúc nạp
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId()); Phien s = ds.get(p.getUniqueId());
            if (n != null && n.thienLien > 0 && (s == null || !s.tu)) n.thienLien = Math.max(0, n.thienLien - 3);
        }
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
            boolean truocBh = baoHoa(n); n.thienLien++;
            if (!truocBh && baoHoa(n)) T.gui(p, "&e✦ Bão Hòa Đan Điền! &7Ngồi quá lâu, tốc độ chỉ còn &c" + T.so(cf("bao-hoa-he-so") * 100) + "%&7. Đi săn yêu thú, vượt bí cảnh hoặc cắn &bThanh Thần Đan&7.");
            if (s.giay % 10 == 0) s.trongTran = trongTran(p);
            if (s.giay % 60 == 0) pl.nhiemVu.tien(p, NhiemVu.Viec.THIEN, 1);
            if (s.giay % 5 == 0) {
                double mp = moiPhut(n, s), x = mp / 12.0, truoc = n.tuVi;
                int tang = n.tang;
                pl.themTuVi(p, n, x);
                BoCongPhap.ngo(pl, p, n, BoCongPhap.DAO, 1);
                if (DocQuyen.gapSao(p)) BoCongPhap.ngo(pl, p, n, BoCongPhap.TINH, 1);
                if (n.tang == tang && n.tuVi <= truoc) {
                    dung(p, "&eBình cảnh! Tu vi đã đầy.");
                    continue;
                }
                s.tong += x;
            }
            if (s.giay % 2 == 0) {
                double nd = nongDo(s);
                pl.thanhNho(p, "&a☯ Đả tọa &8| &bLinh khí: " + tenNongDo(nd) + " &7(x" + String.format(Locale.US, "%.2f", nd) + ") &8| &7+" + T.so(moiPhut(n, s)) + " tu vi/p"
                        + (baoHoa(n) ? " &8| &cBão hòa" : "") + (n.thanhThanDen > System.currentTimeMillis() ? " &8| &bThanh Thần +15%" : "") + " &8(+" + T.so(s.tong) + ")");
            }
        }
        tatLockTaskNeuRong();
    }

    private boolean trongTran(Player p) { return pl.tranBan.trong(p.getLocation()) || pl.biCanh.trongBiCanh(p.getWorld()); }

    /** Đo nồng độ linh khí một lần lúc bắt đầu ngồi, không quét khối theo tick. */
    private void tinhDiaDiem(Player p, NguoiChoi n, Phien s) {
        List<String> ly = new ArrayList<>(); s.nhan = doNongDo(p.getLocation(), n, ly);
        s.trongTran = trongTran(p); if (s.trongTran) ly.add("Tụ Linh Trận / Bí Cảnh &a+" + pt(cf("tu-linh-tran")));
        double nd = nongDo(s);
        if (nd < s.nhan + (s.trongTran ? cf("tu-linh-tran") : 0) - 1e-6) ly.add("Chạm trần linh khí &ex" + T.so(nd));
        ly.add("Nồng độ linh khí: " + tenNongDo(nd) + " &7(x" + String.format(Locale.US, "%.2f", nd) + ")");
        double tg = heSoTieuCanhGioi(n);
        if (tg < 0.999) ly.add((n.tang % 3 == 0 ? "Bình cảnh" : "Áp lực") + " tầng " + n.tang + " &c-" + T.so((1.0 - tg) * 100.0) + "%");
        if (baoHoa(n)) ly.add("Đan điền đang bão hòa &c-" + T.so((1 - cf("bao-hoa-he-so")) * 100) + "% &7(Thanh Thần Đan giải được)");
        s.lyDo = ly;
    }

    /** Điểm linh khí của một chỗ đứng (chưa kẹp trần). Địa Mạch Trưởng Lão cũng dùng hàm này để dò linh mạch. */
    double doNongDo(Location l, NguoiChoi n, List<String> ly) {
        World w = l.getWorld(); double k = 1, b; boolean ngoai = w.getEnvironment() == World.Environment.NORMAL;
        if (l.getY() >= 160 && (b = cf("dinh-nui")) > 0) { k += b; ly.add("Đỉnh núi mây mù &a+" + pt(b)); }
        else if (l.getY() >= 120 && (b = cf("nui-cao")) > 0) { k += b; ly.add("Núi cao &a+" + pt(b)); }
        if (ngoai && w.getHighestBlockYAt(l) <= l.getY() + 0.5 && (b = cf("troi-thoang")) > 0) { k += b; ly.add("Trời thoáng &a+" + pt(b)); }
        if (ngoai && w.getTime() >= 13000 && w.getTime() < 23000 && (b = cf("ban-dem")) > 0) { k += b; ly.add("Đêm khuya &a+" + pt(b)); }
        String biome = ((Keyed) l.getBlock().getBiome()).getKey().getKey(); boolean canLava = n != null && n.he.contains(NguHanh.HOA);
        int cay = 0, nuoc = 0, ngoc = 0, am = 0; boolean lava = false; Block g = l.getBlock();
        for (int x = -10; x <= 10; x += 2) for (int z = -10; z <= 10; z += 2) {
            if (!w.isChunkLoaded((g.getX() + x) >> 4, (g.getZ() + z) >> 4)) continue;
            for (int y = -4; y <= 6; y += 2) {
                Material m = g.getRelative(x, y, z).getType(); if (m.isAir()) continue;
                if (m == Material.WATER) nuoc++; else if (m == Material.LAVA) lava = true;
                else if (Math.abs(x) <= 8 && Math.abs(z) <= 8 && (Tag.LEAVES.isTagged(m) || Tag.LOGS.isTagged(m) || Tag.FLOWERS.isTagged(m))) cay++;
            }
        }
        for (int x = -4; x <= 4; x++) for (int y = -2; y <= 3; y++) for (int z = -4; z <= 4; z++) switch (g.getRelative(x, y, z).getType()) {
            case AMETHYST_BLOCK, BUDDING_AMETHYST -> am++;
            case EMERALD_BLOCK, DIAMOND_BLOCK, LAPIS_BLOCK -> ngoc++;
            case BEACON -> ngoc += 4;
            default -> {}
        }
        if (cay >= 6 && (b = cf("thuc-vat")) > 0) { k += b; ly.add("Mộc linh khí &a+" + pt(b)); }
        if (nuoc >= 4 && (b = cf("thuy-linh")) > 0) { k += b; ly.add("Thủy linh khí &a+" + pt(b)); }
        b = Math.min(cf("ngoc-thach"), ngoc * 0.02); if (b > 0) { k += b; ly.add("Linh mạch ngọc thạch &a+" + pt(b)); }
        b = Math.min(cf("toi-da-thach-anh-tim"), am * cf("moi-khoi-thach-anh-tim")); if (b > 0) { k += b; ly.add("Tụ linh thạch anh tím &a+" + pt(b)); }
        if (n != null) for (NguHanh h : n.he) if ((hop(h, biome, w) || h == NguHanh.HOA && canLava && lava) && (b = cf("cong-huong-ngu-hanh")) > 0) { k += b; ly.add("Cộng hưởng hệ " + h.mau + h.ten + " &a+" + pt(b)); break; }
        String tenMax = null; double max = 1;
        for (String t : pl.linhDia.getKeys(false)) {
            ConfigurationSection c = pl.linhDia.getConfigurationSection(t);
            if (c == null || !w.getName().equals(c.getString("world"))) continue;
            double dx = c.getDouble("x") - l.getX(), dy = c.getDouble("y") - l.getY(), dz = c.getDouble("z") - l.getZ(), r = c.getDouble("ban-kinh");
            if (dx * dx + dy * dy + dz * dz <= r * r && c.getDouble("nhan") > max) { max = c.getDouble("nhan"); tenMax = t; }
        }
        if (tenMax != null) { k *= max; ly.add("Linh địa &d" + tenMax + " &ax" + T.so(max)); }
        return k;
    }

    /** /tuluyen hieuung: mỗi người tự tắt hạt thiền trên máy mình. */
    void doiHieuUng(Player p, NguoiChoi n) {
        n.hieuUngThien = !n.hieuUngThien; pl.kho.luu(n);
        T.gui(p, n.hieuUngThien ? "&aĐã bật dải lụa linh khí." : "&eĐã tắt hiệu ứng thiền trên máy của ngươi &7(tốc độ tu luyện không đổi).");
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
