package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import java.io.*;
import java.util.*;

/**
 * NPC đặt tự do, không cần Citizens. npcs.yml là nguồn duy nhất: thực thể không lưu theo chunk
 * mà được dựng lại khi chunk đã nạp, nên không nhân đôi sau khi khởi động lại hay sập server.
 */
final class NpcTuTien implements Listener {
    enum Loai {
        THUONGNHAN("&a&lLinh Đan Thương Nhân", Villager.Profession.CLERIC), LUYENDAN("&6&lLuyện Đan Đại Sư", Villager.Profession.BUTCHER),
        PHABAO("&d&lPháp Bảo Các Chủ", Villager.Profession.TOOLSMITH), NHIEMVU("&e&lNhiệm Vụ Trưởng Lão", Villager.Profession.CARTOGRAPHER),
        CHODEN("&5&lHắc Thị Thương Nhân", Villager.Profession.NITWIT), TANGKINH("&b&lTàng Kinh Trưởng Lão", Villager.Profession.LIBRARIAN),
        DOTPHA("&c&lHộ Pháp Đột Phá", Villager.Profession.ARMORER), TUI("&3&lTrữ Vật Chấp Sự", Villager.Profession.LEATHERWORKER),
        LYHAN("&6&lLý Hàn (Vật Liệu Luyện Khí)", Villager.Profession.WEAPONSMITH),
        LUYENKHI("&e&lLuyện Khí Sư", Villager.Profession.MASON),
        LUYENPHU("&d&lPhù Sư Đại Nhân", Villager.Profession.FLETCHER);
        final String ten; final Villager.Profession nghe;
        Loai(String ten, Villager.Profession nghe) { this.ten = ten; this.nghe = nghe; }
        String ma() { return name().toLowerCase(Locale.ROOT); }
        static Loai tim(String s) { try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; } }
    }
    private static final class Ban { int id; Loai loai; String world; double x, y, z; float yaw; Villager e;
        Location viTri(World w) { return new Location(w, x, y, z, yaw, 0f); } }

    private final TuTienPlugin pl; private final File f; private final NamespacedKey kLoai, kId;
    private final Map<Integer, Ban> ds = new TreeMap<>(); private int dem;

    NpcTuTien(TuTienPlugin pl) {
        this.pl = pl; f = new File(pl.getDataFolder(), "npcs.yml");
        kLoai = new NamespacedKey(pl, "tt_npc_type"); kId = new NamespacedKey(pl, "tt_npc_id");
        ConfigurationSection s = YamlConfiguration.loadConfiguration(f).getConfigurationSection("npc");
        if (s != null) for (String k : s.getKeys(false)) try {
            Ban b = new Ban(); b.id = Integer.parseInt(k); b.loai = Loai.valueOf(s.getString(k + ".loai", "").toUpperCase(Locale.ROOT));
            b.world = s.getString(k + ".world"); b.x = s.getDouble(k + ".x"); b.y = s.getDouble(k + ".y"); b.z = s.getDouble(k + ".z"); b.yaw = (float) s.getDouble(k + ".yaw");
            ds.put(b.id, b);
        } catch (IllegalArgumentException e) { pl.getLogger().warning("npcs.yml: bỏ qua NPC lỗi '" + k + "'"); }
    }

    private void luu() {
        YamlConfiguration y = new YamlConfiguration();
        for (Ban b : ds.values()) {
            String k = "npc." + b.id;
            y.set(k + ".loai", b.loai.ma()); y.set(k + ".world", b.world); y.set(k + ".x", b.x); y.set(k + ".y", b.y); y.set(k + ".z", b.z); y.set(k + ".yaw", (double) b.yaw);
        }
        try { y.save(f); } catch (IOException e) { pl.getLogger().severe("Không lưu được npcs.yml: " + e.getMessage()); }
    }

    boolean laNpc(Entity e) { return e instanceof Villager && e.getPersistentDataContainer().has(kLoai, PersistentDataType.STRING); }

    /** Mỗi 2 giây: dựng NPC ở chunk vừa nạp, kéo về chỗ cũ nếu bị piston hay nước đẩy. */
    void giay() { if (++dem % 2 == 0) for (Ban b : ds.values()) kiemTra(b); }

    private void kiemTra(Ban b) {
        World w = b.world == null ? null : Bukkit.getWorld(b.world);
        int cx = (int) Math.floor(b.x) >> 4, cz = (int) Math.floor(b.z) >> 4;
        if (w == null || !w.isChunkLoaded(cx, cz)) return;
        Location l = b.viTri(w);
        if (b.e != null && b.e.isValid()) {
            if (!b.e.getWorld().equals(w) || b.e.getLocation().distanceSquared(l) > 0.04) b.e.teleport(l);
            return;
        }
        if (b.e != null) b.e.remove();
        for (Entity x : w.getChunkAt(cx, cz).getEntities()) {
            Integer id = x.getPersistentDataContainer().get(kId, PersistentDataType.INTEGER);
            if (id != null && id == b.id) x.remove();
        }
        b.e = w.spawn(l, Villager.class, v -> {
            v.getPersistentDataContainer().set(kLoai, PersistentDataType.STRING, b.loai.ma());
            v.getPersistentDataContainer().set(kId, PersistentDataType.INTEGER, b.id);
            v.setPersistent(false); v.setAI(false); v.setInvulnerable(true); v.setSilent(true); v.setCollidable(false); v.setGravity(false);
            v.setRemoveWhenFarAway(false); v.setCanPickupItems(false); v.setAdult();
            v.setProfession(b.loai.nghe); v.setVillagerLevel(5);
            v.setCustomName(T.c(b.loai.ten)); v.setCustomNameVisible(true);
        });
    }

    void dungHet() { for (Ban b : ds.values()) if (b.e != null) { b.e.remove(); b.e = null; } }

    // ---------- lệnh OP ----------
    void dat(Player p, Loai loai) {
        Location l = p.getLocation(); Ban b = new Ban();
        b.id = ds.keySet().stream().mapToInt(i -> i).max().orElse(0) + 1; b.loai = loai; b.world = l.getWorld().getName();
        b.x = l.getX(); b.y = l.getY(); b.z = l.getZ(); b.yaw = l.getYaw();
        ds.put(b.id, b); luu(); kiemTra(b);
        T.gui(p, "&aĐã đặt NPC #" + b.id + " " + loai.ten + "&a. Gỡ: &f/ttop npc remove");
    }
    void go(Player p) {
        Ban gan = null; double xa = 36;
        for (Ban b : ds.values()) {
            if (!p.getWorld().getName().equals(b.world)) continue;
            double d = b.viTri(p.getWorld()).distanceSquared(p.getLocation());
            if (d < xa) { xa = d; gan = b; }
        }
        if (gan == null) { T.gui(p, "&cKhông có NPC tự đặt nào trong 6 ô."); return; }
        if (gan.e != null) gan.e.remove();
        ds.remove(gan.id); luu(); T.gui(p, "&aĐã gỡ NPC #" + gan.id + " " + gan.loai.ten);
    }
    void diChuyen(Player p, int id) {
        Ban b = ds.get(id);
        if (b == null) { T.gui(p, "&cKhông tìm thấy NPC #" + id + ". Xem danh sách: &f/ttop npc list"); return; }
        Location l = p.getLocation();
        b.world = l.getWorld().getName();
        b.x = l.getX(); b.y = l.getY(); b.z = l.getZ(); b.yaw = l.getYaw();
        luu();
        if (b.e != null) { b.e.remove(); b.e = null; }
        kiemTra(b);
        T.gui(p, "&aĐã dời NPC #" + b.id + " " + b.loai.ten + " &avề vị trí hiện tại!");
    }
    int xoaHet() { int x = ds.size(); dungHet(); ds.clear(); luu(); return x; }
    void lietKe(org.bukkit.command.CommandSender s) {
        T.gui(s, "NPC tự đặt: &f" + ds.size());
        for (Ban b : ds.values()) s.sendMessage(T.c("&7#" + b.id + " &f" + b.loai.ma() + " &7- " + b.world + " " + Math.round(b.x) + ", " + Math.round(b.y) + ", " + Math.round(b.z)
                + (b.e != null && b.e.isValid() ? " &a(đang hiện)" : " &8(chunk chưa nạp)")));
    }

    // ---------- tương tác và bảo vệ ----------
    @EventHandler(priority = EventPriority.LOW) public void bam(PlayerInteractEntityEvent e) {
        if (!laNpc(e.getRightClicked())) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Loai l = Loai.tim(e.getRightClicked().getPersistentDataContainer().getOrDefault(kLoai, PersistentDataType.STRING, ""));
        Player p = e.getPlayer(); if (l == null || pl.kho.lay(p.getUniqueId()) == null) return;
        switch (l) {
            case THUONGNHAN -> pl.giaoDien.shop(p);
            case LUYENDAN -> pl.luyenDan.menu(p);
            case PHABAO -> pl.phaBao.menu(p);
            case NHIEMVU -> pl.nhiemVu.menu(p);
            case CHODEN -> pl.giaoDien.choDen(p);
            case TANGKINH -> pl.giaoDien.tangKinhCac(p);
            case DOTPHA -> pl.giaoDien.dotPhaMenu(p);
            case TUI -> pl.tui.mo(p);
            case LYHAN -> pl.luyenKhiMenu.moShopLyHan(p);
            case LUYENKHI -> pl.luyenKhiMenu.mo(p);
            case LUYENPHU -> pl.luyenKhiMenu.moLuyenPhu(p);
        }
    }
    @EventHandler(priority = EventPriority.LOWEST) public void dau(EntityDamageEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void chay(EntityCombustEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void thuoc(EntityPotionEffectEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void bienHinh(EntityTransformEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void nham(EntityTargetEvent e) { if (e.getTarget() != null && laNpc(e.getTarget())) e.setCancelled(true); }
    @EventHandler public void lenXe(VehicleEnterEvent e) { if (laNpc(e.getEntered())) e.setCancelled(true); }
}
