package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.*;
import java.io.*;
import java.lang.Math;
import java.util.*;

/** Tụ Linh Trận Bàn: vùng linh khí tạm 30 phút, bán kính 50 khối (chỉnh ở config). Lưu tranban.yml để qua khởi động lại vẫn còn. */
final class TranBan {
    private static final long DAI = 30 * 60_000L;
    private static final class Tran { String world; double x, y, z; long den; final List<ItemDisplay> hinh = new ArrayList<>(); int nhip; }
    private final TuTienPlugin pl; private final File f; private final List<Tran> ds = new ArrayList<>();

    TranBan(TuTienPlugin pl) {
        this.pl = pl; f = new File(pl.getDataFolder(), "tranban.yml");
        for (Map<?, ?> m : YamlConfiguration.loadConfiguration(f).getMapList("tran")) try {
            Tran t = new Tran(); t.world = String.valueOf(m.get("world")); t.x = ((Number) m.get("x")).doubleValue(); t.y = ((Number) m.get("y")).doubleValue(); t.z = ((Number) m.get("z")).doubleValue(); t.den = ((Number) m.get("den")).longValue();
            if (t.den > System.currentTimeMillis()) ds.add(t);
        } catch (RuntimeException e) { pl.getLogger().warning("tranban.yml: bỏ qua trận lỗi " + m); }
    }
    double banKinh() { return Math.max(4, Math.min(200, pl.getConfig().getDouble("sieu-pham-vi.ban-kinh.tu-linh-tran", 50))); }
    boolean trong(Location l) {
        double r = banKinh();
        for (Tran t : ds) if (t.world.equals(l.getWorld().getName()) && sq(t.x - l.getX()) + sq(t.y - l.getY()) + sq(t.z - l.getZ()) <= r * r) return true;
        return false;
    }
    private static double sq(double x) { return x * x; }

    boolean dat(Player p) {
        Location l = p.getLocation();
        if (trong(l)) { T.gui(p, "&eNơi này đã có Tụ Linh Trận, không cộng dồn."); return false; }
        if (!((Entity) p).isOnGround()) { T.gui(p, "&cPhải đứng trên mặt đất mới bày được trận."); return false; }
        Tran t = new Tran(); t.world = l.getWorld().getName(); t.x = l.getX(); t.y = l.getY(); t.z = l.getZ(); t.den = System.currentTimeMillis() + DAI;
        ds.add(t); luu(); hien(t); l.getWorld().playSound(l, "block.beacon.activate", 1f, 1.2f); HieuUng.vongXoan(l, "ENCHANT", 3, 40, 1);
        T.gui(p, "&aTụ Linh Trận đã thành: &f+25% linh khí &7trong " + T.so(banKinh()) + " ô, kéo dài 30 phút.");
        return true;
    }
    private void hien(Tran t) {
        World w = Bukkit.getWorld(t.world); if (w == null || !w.isChunkLoaded((int) Math.floor(t.x) >> 4, (int) Math.floor(t.z) >> 4)) return;
        if (t.hinh.stream().anyMatch(d -> !d.isValid())) xoaHinh(t);
        Location o = new Location(w, t.x, t.y, t.z); t.nhip++;
        if (t.hinh.isEmpty()) for (int i = 0; i < 9; i++) { int k = i; t.hinh.add(w.spawn(o, ItemDisplay.class, d -> { d.setPersistent(false); d.setItemStack(new ItemStack(k == 0 ? Material.LODESTONE : k % 2 == 0 ? Material.EMERALD_BLOCK : Material.SEA_LANTERN)); d.setBrightness(new Display.Brightness(15, 15)); d.setTransformation(bien(t, k)); })); }
        for (int i = 0; i < 9; i++) { ItemDisplay d = t.hinh.get(i); d.setInterpolationDelay(0); d.setInterpolationDuration(20); d.setTransformation(bien(t, i)); }
        if (w.getNearbyEntities(o, banKinh() + 24, 40, banKinh() + 24, e -> e instanceof Player).isEmpty()) return;
        PhapTuong.tranDo(o.clone().add(0, 0.12, 0), 4, 8, t.nhip * 0.12, 0x7CFFB0, 0xC8FFE0); PhapTuong.vong(o.clone().add(0, 0.12, 0), 8, 0x7CFFB0, 1f, 40, t.nhip * 0.05);
        double r = banKinh(); for (int i = 0; i < 72; i++) PhapTuong.mau(PhapThuat.chanTran(o, r, i * Math.PI / 36 + t.nhip * 0.02).add(0, i % 3 * 1.2, 0), i % 2 == 0 ? 0x7CFFB0 : 0xC8FFE0, 3f); // hào quang lục bảo ở biên
    }
    /** i = 0 là trận bàn xoay giữa, 1..8 là trận kỳ quay vòng quanh. */
    private static Transformation bien(Tran t, int i) {
        float g = (float) (t.nhip * 0.35 + i * Math.PI / 4), y = i == 0 ? 1.1f + 0.1f * (float) Math.sin(t.nhip) : 0.4f + 0.12f * (float) Math.sin(t.nhip + i);
        Vector3f v = i == 0 ? new Vector3f(0, y, 0) : new Vector3f((float) Math.cos(g) * 2.2f, y, (float) Math.sin(g) * 2.2f);
        return new Transformation(v, new Quaternionf().rotateY(-g), i == 0 ? new Vector3f(0.7f) : new Vector3f(0.14f, 0.6f, 0.14f), new Quaternionf());
    }
    void giay() {
        for (Iterator<Tran> it = ds.iterator(); it.hasNext(); ) { Tran t = it.next(); if (t.den < System.currentTimeMillis()) { xoaHinh(t); it.remove(); luu(); } else hien(t); }
    }
    private static void xoaHinh(Tran t) { t.hinh.forEach(Entity::remove); t.hinh.clear(); }
    void tatHet() { ds.forEach(TranBan::xoaHinh); luu(); }
    private void luu() {
        YamlConfiguration y = new YamlConfiguration(); List<Map<String, Object>> l = new ArrayList<>();
        for (Tran t : ds) l.add(Map.of("world", t.world, "x", t.x, "y", t.y, "z", t.z, "den", t.den));
        y.set("tran", l); try { y.save(f); } catch (IOException e) { pl.getLogger().severe("Không lưu được tranban.yml: " + e.getMessage()); }
    }
}
