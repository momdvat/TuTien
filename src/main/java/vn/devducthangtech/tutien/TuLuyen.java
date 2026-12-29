package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import java.util.*;

/** /sit và /tuluyen: ghế là armor stand tàng hình, tu vi cộng mỗi 5 giây theo địa điểm. */
final class TuLuyen {
    static final class Phien { ArmorStand ghe; boolean tu; double nhan; int giay; double tong; List<String> lyDo = List.of(); }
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
        // /tuluyen luôn dùng kèm /sit để ngồi cứng trên ghế ArmorStand marker (không bị đẩy/trôi)
        if (cu == null) {
            if (!taoGhe(p)) return;
            cu = ds.get(p.getUniqueId());
        }
        cu.tu = tu;
        if (tu) {
            String sitNgoai = pl.getConfig().getString("tu-luyen.lenh-sit-ngoai", "");
            if (sitNgoai != null && !sitNgoai.isBlank()) {
                p.performCommand(sitNgoai.startsWith("/") ? sitNgoai.substring(1) : sitNgoai);
            }
            tinhDiaDiem(p, n, cu);
            T.gui(p, "&aNhập định (đã kèm /sit ngồi cứng). &7Tốc độ: &b" + T.so(moiPhut(n, cu)) + " tu vi/phút");
            for (String s : cu.lyDo) T.gui(p, " &8- " + s);
            T.gui(p, "Bấm Shift để xuất định.");
        } else T.gui(p, "Đã ngồi. Bấm Shift để đứng dậy.");
    }

    private boolean taoGhe(Player p) {
        if (p.isInsideVehicle() || !((Entity) p).isOnGround() || p.isGliding()) {
            T.gui(p, "&cPhải đứng yên trên mặt đất.");
            return false;
        }
        Location l = p.getLocation();
        l.add(0, pl.getConfig().getDouble("tu-luyen.do-cao-ghe"), 0);
        ArmorStand a = p.getWorld().spawn(l, ArmorStand.class);
        a.setVisible(false);
        a.setGravity(false);
        a.setMarker(true);
        a.setSmall(true);
        a.setInvulnerable(true);
        a.setCollidable(false);
        a.setPersistent(false);
        if (!a.addPassenger(p)) {
            a.remove();
            T.gui(p, "&cKhông ngồi được ở đây.");
            return false;
        }
        Phien cu = new Phien();
        cu.ghe = a;
        ds.put(p.getUniqueId(), cu);
        return true;
    }

    void dung(Player p, String ly) {
        Phien s = ds.remove(p.getUniqueId());
        if (s == null) return;
        s.ghe.eject(); s.ghe.remove();
        if (s.tu) T.gui(p, (ly == null ? "Xuất định." : ly) + " Thu được &b" + T.so(s.tong) + " tu vi&7.");
    }
    void dungHet() { for (UUID u : new ArrayList<>(ds.keySet())) { Player p = Bukkit.getPlayer(u); if (p != null) dung(p, null); else ds.remove(u).ghe.remove(); } }

    double moiPhut(NguoiChoi n, Phien s) {
        LuuPhai lp = n.layLuuPhai();
        double lpMul = lp == null ? 1.0 : lp.sitMul;
        return pl.luat.cg(n).tuLuyen() * (n.linhCan == null ? 1 : n.linhCan.tocDo) * s.nhan * lpMul;
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u); Phien s = ds.get(u); NguoiChoi n = pl.kho.lay(u);
            if (p == null || n == null) { ds.remove(u).ghe.remove(); continue; }
            if (!s.ghe.isValid() || !s.ghe.getPassengers().contains(p)) { dung(p, null); continue; }
            if (!s.tu) continue;
            s.giay++;
            if (s.giay % 60 == 0) { tinhDiaDiem(p, n, s); pl.nhiemVu.tien(p, NhiemVu.Viec.THIEN, 1); }
            if (s.giay % 5 == 0) {
                double x = moiPhut(n, s) / 12, truoc = n.tuVi; int tang = n.tang;
                pl.themTuVi(p, n, x);
                if (n.tang == tang && n.tuVi <= truoc) { dung(p, "&eBình cảnh! Tu vi đã đầy."); continue; }
                s.tong += x;
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 6, 0.4, 0.5, 0.4, 0.02);
                pl.thanhNho(p, "&bNhập định... &f+" + T.so(x) + " tu vi");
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
