package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import java.util.*;

/** /sit và /tuluyen: ghế là armor stand tàng hình, tu vi cộng mỗi 5 giây theo địa điểm. */
final class TuLuyen {
    static final class Phien { ArmorStand ghe; boolean tu; double nhan; int giay; double tong; long batDau; List<String> lyDo = List.of(); }
    private final TuTienPlugin pl; final Map<UUID, Phien> ds = new HashMap<>();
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
            T.gui(p, "&7Bấm &fShift &7để xuất định.");
        } else T.gui(p, "Đã ngồi. Bấm Shift để đứng dậy.");
    }

    private boolean taoGhe(Player p) {
        if (p.isInsideVehicle() || p.isGliding()) {
            T.gui(p, "&cKhông thể ngồi khi đang cưỡi hoặc lướt.");
            return false;
        }
        if (!((Entity) p).isOnGround() && p.getFallDistance() > 0.25f) {
            T.gui(p, "&cPhải đứng yên trên mặt đất.");
            return false;
        }
        Location l = p.getLocation().clone();
        // Trên Paper 1.20.4+/1.21.11, ArmorStand marker có passengerAttachment=0 và player vehicle offset=-0.6,
        // nên mặc định phải nâng +0.60 block để chân người chơi nằm đúng mặt đất (tránh thụt xuống độn thổ).
        double doCao = pl.getConfig().getDouble("tu-luyen.do-cao-ghe", 0.60);
        l.add(0, doCao, 0);
        l.setPitch(0f);
        ArmorStand a = p.getWorld().spawn(l, ArmorStand.class, st -> {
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
        Phien cu = new Phien();
        cu.ghe = a;
        cu.batDau = System.currentTimeMillis();
        // Đặt vào map TRƯỚC addPassenger để mọi event/check đồng bộ chuẩn
        ds.put(p.getUniqueId(), cu);
        if (!a.addPassenger(p)) {
            ds.remove(p.getUniqueId());
            a.remove();
            T.gui(p, "&cKhông ngồi được ở đây.");
            return false;
        }
        p.setFallDistance(0);
        return true;
    }

    boolean dangTrongThoiGianAnHan(UUID u) {
        Phien s = ds.get(u);
        return s != null && System.currentTimeMillis() - s.batDau < 1500L;
    }

    void dung(Player p, String ly) {
        Phien s = ds.remove(p.getUniqueId());
        if (s == null) return;
        if (s.ghe != null && s.ghe.isValid()) {
            s.ghe.eject();
            s.ghe.remove();
        }
        // Đảm bảo người chơi không bị kẹt trong mặt đất khi đứng dậy
        Location loc = p.getLocation();
        if (loc.getBlock().getType().isSolid() && !loc.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
            Location safe = loc.clone();
            safe.setY(loc.getBlockY() + 1.0);
            p.teleport(safe);
        }
        if (s.tu) T.gui(p, (ly == null ? "Xuất định." : ly) + " Thu được &b" + T.so(s.tong) + " tu vi&7.");
    }
    void dungHet() { for (UUID u : new ArrayList<>(ds.keySet())) { Player p = Bukkit.getPlayer(u); if (p != null) dung(p, null); else { Phien s = ds.remove(u); if (s != null && s.ghe != null) s.ghe.remove(); } } }

    double moiPhut(NguoiChoi n, Phien s) {
        LuuPhai lp = n.layLuuPhai();
        double lpMul = lp == null ? 1.0 : lp.sitMul;
        double rdMul = (n.canhGioi == 3 && n.rungKimDan) ? 0.85 : 1.0;
        return pl.luat.cg(n).tuLuyen() * (n.linhCan == null ? 1 : n.linhCan.tocDo) * s.nhan * lpMul * rdMul;
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u); Phien s = ds.get(u); NguoiChoi n = pl.kho.lay(u);
            if (p == null || n == null) { ds.remove(u); if (s != null && s.ghe != null) s.ghe.remove(); continue; }
            if (s.ghe == null || !s.ghe.isValid()) { dung(p, null); continue; }
            if (!s.ghe.getPassengers().contains(p)) {
                // Trong 1.5s đầu (đang đồng bộ packet với client / ViaVersion / Bedrock) không tự hủy ngay
                if (System.currentTimeMillis() - s.batDau < 1500L) {
                    s.ghe.addPassenger(p);
                    continue;
                }
                dung(p, null);
                continue;
            }
            if (!s.tu) continue;
            s.giay++;
            if (s.giay % 60 == 0) { tinhDiaDiem(p, n, s); pl.nhiemVu.tien(p, NhiemVu.Viec.THIEN, 1); }
            if (s.giay % 5 == 0) {
                double x = moiPhut(n, s) / 12.0, truoc = n.tuVi; int tang = n.tang;
                pl.themTuVi(p, n, x);
                if (n.tang == tang && n.tuVi <= truoc) { dung(p, "&eBình cảnh! Tu vi đã đầy."); continue; }
                s.tong += x;
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 6, 0.4, 0.5, 0.4, 0.02);
                pl.thanhNho(p, "&bNhập định... &f+" + T.so(x) + " tu vi &8(tổng: +" + T.so(s.tong) + ")");
            }
        }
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
