package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.io.*;
import java.util.*;

/** Nhà đấu giá liên người chơi (v1.19.0). Tiền cược được giữ ngay; tiền và đồ của người vắng mặt nằm trong kho chờ nhận. */
final class DauGia {
    private static final class Mon { int id; ItemStack do_; UUID ban, cao; String tenBan, tenCao; long gia, muaNgay, het; }
    private final TuTienPlugin pl; private final File f; private final Map<Integer, Mon> ds = new LinkedHashMap<>(); private final Map<UUID, List<ItemStack>> choDo = new HashMap<>(); private final Map<UUID, Long> choTien = new HashMap<>(); private int soId, dem;

    DauGia(TuTienPlugin pl) {
        this.pl = pl; f = new File(pl.getDataFolder(), "daugia.yml"); YamlConfiguration y = YamlConfiguration.loadConfiguration(f); soId = y.getInt("so-id");
        var m = y.getConfigurationSection("mon"); if (m != null) for (String k : m.getKeys(false)) try {
            Mon x = new Mon(); x.id = Integer.parseInt(k); x.do_ = m.getItemStack(k + ".do"); x.ban = UUID.fromString(m.getString(k + ".ban", "")); x.tenBan = m.getString(k + ".ten-ban"); String c = m.getString(k + ".cao"); x.cao = c == null ? null : UUID.fromString(c); x.tenCao = m.getString(k + ".ten-cao"); x.gia = m.getLong(k + ".gia"); x.muaNgay = m.getLong(k + ".mua-ngay"); x.het = m.getLong(k + ".het"); if (x.do_ != null) ds.put(x.id, x);
        } catch (IllegalArgumentException e) { pl.getLogger().warning("daugia.yml: bỏ qua món lỗi " + k); }
        var t = y.getConfigurationSection("cho-tien"); if (t != null) for (String k : t.getKeys(false)) choTien.put(UUID.fromString(k), t.getLong(k));
        var d = y.getConfigurationSection("cho-do"); if (d != null) for (String k : d.getKeys(false)) { List<ItemStack> l = new ArrayList<>(); for (Object o : d.getList(k, List.of())) if (o instanceof ItemStack i) l.add(i); choDo.put(UUID.fromString(k), l); }
    }
    private void luu() {
        YamlConfiguration y = new YamlConfiguration(); y.set("so-id", soId);
        for (Mon x : ds.values()) { String k = "mon." + x.id + "."; y.set(k + "do", x.do_); y.set(k + "ban", x.ban.toString()); y.set(k + "ten-ban", x.tenBan); y.set(k + "cao", x.cao == null ? null : x.cao.toString()); y.set(k + "ten-cao", x.tenCao); y.set(k + "gia", x.gia); y.set(k + "mua-ngay", x.muaNgay); y.set(k + "het", x.het); }
        choTien.forEach((u, v) -> y.set("cho-tien." + u, v)); choDo.forEach((u, v) -> y.set("cho-do." + u, v));
        try { y.save(f); } catch (IOException e) { pl.getLogger().severe("Không lưu được daugia.yml: " + e.getMessage()); }
    }
    private void traTien(UUID u, long x, String ly) {
        if (x <= 0) return; Player p = Bukkit.getPlayer(u); NguoiChoi n = p == null ? null : pl.kho.lay(u);
        if (n != null) { n.vi += x; pl.kho.luu(n); T.gui(p, ly + " &b+" + T.so(x) + " LT&7."); } else choTien.merge(u, x, Long::sum);
    }
    private void traDo(UUID u, ItemStack i, String ly) {
        Player p = Bukkit.getPlayer(u); if (p != null && pl.kho.lay(u) != null && !p.isDead()) { pl.cho(p, i); T.gui(p, ly); } else choDo.computeIfAbsent(u, k -> new ArrayList<>()).add(i);
    }
    /** Gọi khi vào game: trả tiền và đồ còn treo. */
    void nhan(Player p) {
        Long t = choTien.remove(p.getUniqueId()); List<ItemStack> d = choDo.remove(p.getUniqueId()); if (t == null && d == null) return;
        if (t != null) traTien(p.getUniqueId(), t, "&eĐấu Giá Các gửi trả"); if (d != null) { d.forEach(i -> pl.cho(p, i)); T.gui(p, "&eĐấu Giá Các gửi trả " + d.size() + " món đồ."); } luu();
    }
    void giay() { if (++dem % 10 != 0) return; long gio = System.currentTimeMillis(); boolean doi = false; for (Mon x : new ArrayList<>(ds.values())) if (x.het <= gio) { ket(x); doi = true; } if (doi) luu(); }
    private static String ten(ItemStack i) { return (i.getItemMeta() != null && i.getItemMeta().hasDisplayName() ? i.getItemMeta().getDisplayName() : "&f" + i.getType()) + (i.getAmount() > 1 ? " &fx" + i.getAmount() : ""); }
    private void ket(Mon x) {
        ds.remove(x.id); if (x.cao == null) { traDo(x.ban, x.do_, "&eKhông ai trả giá, nhận lại " + ten(x.do_)); return; }
        long phi = Math.round(x.gia * Math.max(0, Math.min(50, pl.getConfig().getDouble("dau-gia.phi-ban", 5))) / 100); traTien(x.ban, x.gia - phi, "&aBán được " + ten(x.do_) + " &7(phí " + phi + ")"); traDo(x.cao, x.do_, "&aThắng đấu giá " + ten(x.do_) + " &7với &b" + T.so(x.gia) + " LT");
    }
    void ban(Player p, String[] a) {
        if (!pl.getConfig().getBoolean("dau-gia.bat", true)) { T.gui(p, "&cĐấu Giá Các đang đóng cửa."); return; }
        long gia, ngay = 0; try { gia = Long.parseLong(a[1]); if (a.length > 2) ngay = Long.parseLong(a[2]); } catch (RuntimeException e) { T.gui(p, "&cDùng: &f/daugia ban <giá khởi điểm> [giá mua ngay]"); return; }
        ItemStack i = p.getInventory().getItemInMainHand(); if (i.getType() == Material.AIR) { T.gui(p, "&cCầm món muốn bán trên tay."); return; }
        if (gia < 1 || gia > 1_000_000_000L || ngay != 0 && (ngay < gia || ngay > 1_000_000_000L)) { T.gui(p, "&cGiá không hợp lệ (mua ngay phải từ giá khởi điểm trở lên)."); return; }
        VatPham v = VatPham.cua(i); if (v != null && v.laLinhThach()) { T.gui(p, "&cKhông đấu giá linh thạch."); return; }
        if (ds.values().stream().filter(x -> x.ban.equals(p.getUniqueId())).count() >= pl.getConfig().getInt("dau-gia.toi-da-moi-nguoi", 5)) { T.gui(p, "&cĐã đủ số món được bán cùng lúc."); return; }
        Mon x = new Mon(); x.id = ++soId; x.do_ = i.clone(); x.ban = p.getUniqueId(); x.tenBan = p.getName(); x.gia = gia; x.muaNgay = ngay; x.het = System.currentTimeMillis() + Math.max(1, pl.getConfig().getLong("dau-gia.thoi-gian-gio", 24)) * 3_600_000L;
        p.getInventory().setItemInMainHand(null); ds.put(x.id, x); luu(); T.gui(p, "&aĐã treo " + ten(x.do_) + " &agiá &b" + T.so(gia) + " LT&a."); Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&e✦ Đấu giá: &f" + p.getName() + " &7treo " + ten(x.do_) + " &7từ &b" + T.so(gia) + " LT&7. &f/daugia"));
    }
    private static long buoc(Mon x) { return x.cao == null ? x.gia : x.gia + Math.max(1, (long) Math.ceil(x.gia * 0.1)); }
    private void tra(Player p, int id, boolean ngay, int trang) {
        Mon x = ds.get(id); NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (x == null || n == null || x.het <= System.currentTimeMillis()) { T.gui(p, "&cMón này đã kết thúc."); menu(p, trang); return; }
        if (x.ban.equals(p.getUniqueId())) { if (x.cao != null) { T.gui(p, "&cĐã có người trả giá, không rút được nữa."); return; } ds.remove(id); traDo(x.ban, x.do_, "&eĐã rút món khỏi Đấu Giá Các."); luu(); menu(p, trang); return; }
        if (ngay && x.muaNgay <= 0) return; if (!ngay && p.getUniqueId().equals(x.cao)) { T.gui(p, "&eNgươi đang trả cao nhất rồi."); return; }
        long g = ngay ? x.muaNgay : buoc(x); if (!ngay && x.muaNgay > 0 && g >= x.muaNgay) { g = x.muaNgay; ngay = true; } if (!pl.truTien(p, n, g, "LINH_THACH")) return; pl.kho.luu(n);
        if (x.cao != null) traTien(x.cao, x.gia, "&eCó người trả cao hơn cho " + ten(x.do_) + "&e, hoàn lại"); x.cao = p.getUniqueId(); x.tenCao = p.getName(); x.gia = g;
        if (ngay) ket(x); else { x.het = Math.max(x.het, System.currentTimeMillis() + 120_000); T.gui(p, "&aĐã trả &b" + T.so(g) + " LT &acho " + ten(x.do_)); } luu(); menu(p, trang);
    }
    void menu(Player p, int trang) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; List<Mon> l = new ArrayList<>(ds.values()); int max = Math.max(0, (l.size() - 1) / 28), t = Math.max(0, Math.min(max, trang)); Menu m = new Menu("&8Đấu Giá Các (/daugia) " + (t + 1) + "/" + (max + 1), 6); int o = 10;
        for (Mon x : l.subList(t * 28, Math.min(l.size(), t * 28 + 28))) { while (o % 9 == 0 || o % 9 == 8) o++; long c = Math.max(0, x.het - System.currentTimeMillis()) / 60000; boolean cua = x.ban.equals(p.getUniqueId()); List<String> d = new ArrayList<>(List.of("&8────────────", "&7Người bán: &f" + x.tenBan, x.cao == null ? "&7Giá khởi điểm: &b" + T.so(x.gia) + " LT" : "&7Cao nhất: &b" + T.so(x.gia) + " LT &7(" + x.tenCao + ")", "&7Còn: &f" + c / 60 + "h" + c % 60 + "p")); if (x.muaNgay > 0) d.add("&7Mua ngay: &6" + T.so(x.muaNgay) + " LT"); d.add(cua ? "&eBấm để rút (khi chưa ai trả giá)" : "&eTrái: trả " + T.so(buoc(x)) + " LT" + (x.muaNgay > 0 ? " | Phải: mua ngay" : "")); m.dat(o++, Menu.themDong(x.do_.clone(), d.toArray(String[]::new)), k -> tra(p, x.id, k.isRightClick(), t)); }
        if (t > 0) m.dat(45, Menu.o(Material.ARROW, "&bTrang trước"), k -> menu(p, t - 1)); if (t < max) m.dat(53, Menu.o(Material.ARROW, "&bTrang sau"), k -> menu(p, t + 1));
        m.dat(49, Menu.o(Material.GOLD_INGOT, "&e&lCách bán", "&7Cầm đồ trên tay rồi gõ", "&f/daugia ban <giá> [giá mua ngay]", "&7Mỗi lần trả thêm 10%, tiền được giữ ngay", "&7Phí bán: &f" + pl.getConfig().getInt("dau-gia.phi-ban", 5) + "% &7| Ví: &b" + T.so(n.vi) + " LT")); pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
}
