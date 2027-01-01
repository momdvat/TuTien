package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Túi trữ vật: mỗi người đúng MỘT Inventory sống trong bộ nhớ nên không thể mở hai bản sao.
 * Lưu data/bags/uuid.yml (Base64 từng ô) khi đóng túi, thoát game, tự lưu định kỳ và tắt server.
 */
final class TuiTruVat implements Listener {
    private static final class Tui implements InventoryHolder {
        final UUID id; Inventory inv; String daLuu = "";
        Tui(UUID id) { this.id = id; }
        @Override public Inventory getInventory() { return inv; }
    }
    private final TuTienPlugin pl; private final File dir; private final Map<UUID, Tui> ds = new HashMap<>();
    TuiTruVat(TuTienPlugin pl) { this.pl = pl; dir = new File(pl.getDataFolder(), "data/bags"); dir.mkdirs(); }

    static int soO(NguoiChoi n) { return n.canhGioi >= 4 ? 54 : n.canhGioi == 3 ? 45 : n.canhGioi == 2 ? 36 : 27; }

    void mo(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) return;
        Tui t = ds.get(p.getUniqueId());
        if (t == null) {
            try { t = nap(p.getUniqueId(), soO(n)); }
            catch (Exception e) {
                // Không ghi đè file hỏng: giữ nguyên để admin cứu đồ
                pl.getLogger().severe("Không đọc được túi trữ vật của " + p.getName() + " (" + p.getUniqueId() + "), giữ nguyên file: " + e);
                T.gui(p, "&cTúi trữ vật bị phong ấn do lỗi dữ liệu. Đồ vẫn còn, hãy báo admin!");
                return;
            }
            ds.put(p.getUniqueId(), t);
        }
        if (t.inv.getViewers().isEmpty()) { coGian(t, soO(n)); TuTienPlugin.lamMoiDo(t.inv); }
        p.openInventory(t.inv);
        p.playSound(p.getLocation(), "block.ender_chest.open", 0.6f, 1.3f);
    }

    /** Tụt cảnh giới vẫn thấy đủ đồ đã cất: không bao giờ nhỏ hơn ô có đồ cuối cùng. */
    private void coGian(Tui t, int muon) {
        ItemStack[] c = t.inv == null ? new ItemStack[0] : t.inv.getContents();
        int cuoi = 0;
        for (int i = 0; i < c.length; i++) if (co(c[i])) cuoi = i + 1;
        int size = Math.min(54, Math.max(muon, (cuoi + 8) / 9 * 9));
        if (t.inv != null && t.inv.getSize() == size) return;
        t.inv = Bukkit.createInventory(t, size, T.c("&8Túi Trữ Vật &7(" + size + " ô)"));
        for (int i = 0; i < cuoi; i++) t.inv.setItem(i, c[i]);
    }
    private static boolean co(ItemStack i) { return i != null && i.getType() != Material.AIR && i.getAmount() > 0; }

    private Tui nap(UUID id, int muon) throws Exception {
        Tui t = new Tui(id); File f = new File(dir, id + ".yml");
        ItemStack[] c = new ItemStack[54]; int cuoi = 0;
        if (f.exists()) {
            YamlConfiguration y = new YamlConfiguration(); y.load(f);
            for (int i = 0; i < 54; i++) {
                String s = y.getString("o." + i);
                if (s != null) { c[i] = ItemStack.deserializeBytes(Base64.getDecoder().decode(s)); cuoi = i + 1; }
            }
        }
        int size = Math.max(muon, (cuoi + 8) / 9 * 9);
        t.inv = Bukkit.createInventory(t, size, T.c("&8Túi Trữ Vật &7(" + size + " ô)"));
        for (int i = 0; i < cuoi; i++) t.inv.setItem(i, c[i]);
        t.daLuu = ma(t);
        return t;
    }

    private static String ma(Tui t) {
        YamlConfiguration y = new YamlConfiguration();
        for (int i = 0; i < t.inv.getSize(); i++) {
            ItemStack s = t.inv.getItem(i);
            if (co(s)) y.set("o." + i, Base64.getEncoder().encodeToString(s.serializeAsBytes()));
        }
        return y.saveToString();
    }

    /** true nếu trên đĩa đã khớp với bộ nhớ. */
    private boolean luu(Tui t) {
        Path tam = new File(dir, t.id + ".tmp").toPath(), that = new File(dir, t.id + ".yml").toPath();
        try {
            String s = ma(t);
            if (s.equals(t.daLuu)) return true;
            Files.writeString(tam, s);
            Files.move(tam, that, StandardCopyOption.REPLACE_EXISTING);
            t.daLuu = s;
            // Lưu túi đồ người chơi cùng lúc: sập server không thể để đồ nằm ở cả hai nơi
            Player p = Bukkit.getPlayer(t.id);
            if (p != null) p.saveData();
            return true;
        } catch (Exception e) {
            pl.getLogger().severe("Không lưu được túi trữ vật " + t.id + ", sẽ thử lại: " + e);
            return false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR) public void dong(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Tui t && ds.get(t.id) == t) luu(t);
    }
    /** Lưu lỗi thì giữ trong bộ nhớ để lần tự lưu sau thử lại. */
    void ra(Player p) { Tui t = ds.get(p.getUniqueId()); if (t != null && luu(t)) ds.remove(p.getUniqueId()); }

    void luuHet() {
        ds.values().removeIf(t -> luu(t) && Bukkit.getPlayer(t.id) == null);
    }
    /** Tắt plugin: phải đóng cửa sổ trước, nếu không /reload sẽ để lại túi mồ côi lấy đồ ra được. */
    void dongHet() {
        for (Tui t : ds.values()) {
            for (var v : new ArrayList<>(t.inv.getViewers())) v.closeInventory();
            luu(t);
        }
        ds.clear();
    }
    int dangDung(UUID id) { Tui t = ds.get(id); int x = 0; if (t != null) for (ItemStack i : t.inv.getContents()) if (co(i)) x++; return x; }
}
