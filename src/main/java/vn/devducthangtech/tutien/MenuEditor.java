package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import java.io.File;
import java.io.IOException;
import java.util.*;

/** Hệ thống cấu hình & chỉnh sửa /menu trực quan cho OP (lưu tại plugins/TuTien/menus.yml). */
final class MenuEditor {
    static final class NutMenu {
        String id;
        int slot;
        Material material;
        String name;
        List<String> lore;
        String action;
        boolean enabled;

        NutMenu(String id, int slot, Material material, String name, List<String> lore, String action, boolean enabled) {
            this.id = id;
            this.slot = slot;
            this.material = material == null ? Material.PAPER : material;
            this.name = name == null ? id : name;
            this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
            this.action = action == null ? "none" : action;
            this.enabled = enabled;
        }
    }

    private final TuTienPlugin pl;
    private final File file;
    private String title = "&b&l✦ MENU TU TIÊN TỔNG HỢP ✦";
    private int rows = 6;
    private boolean fillBorder = true;
    private Material borderMaterial = Material.GRAY_STAINED_GLASS_PANE;
    private final Map<String, NutMenu> nut = new LinkedHashMap<>();
    private final Map<UUID, String> dangChon = new HashMap<>();

    MenuEditor(TuTienPlugin pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "menus.yml");
        tai();
    }

    void tai() {
        if (!file.exists()) {
            napMacDinh();
            luu();
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        title = y.getString("menu-tong.title", "&b&l✦ MENU TU TIÊN TỔNG HỢP ✦");
        rows = Math.max(3, Math.min(6, y.getInt("menu-tong.rows", 6)));
        fillBorder = y.getBoolean("menu-tong.fill-border", true);
        borderMaterial = docMat(y.getString("menu-tong.border-material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
        nut.clear();
        ConfigurationSection sec = y.getConfigurationSection("menu-tong.items");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                ConfigurationSection s = sec.getConfigurationSection(id);
                if (s == null) continue;
                int slot = Math.max(0, Math.min(rows * 9 - 1, s.getInt("slot", 0)));
                Material mat = docMat(s.getString("material", "PAPER"), Material.PAPER);
                String name = s.getString("name", "&f" + id);
                List<String> lore = s.getStringList("lore");
                String action = s.getString("action", "none");
                boolean enabled = s.getBoolean("enabled", true);
                nut.put(id, new NutMenu(id, slot, mat, name, lore, action, enabled));
            }
        }
        if (nut.isEmpty()) {
            napMacDinh();
            luu();
        }
    }

    void luu() {
        if (!pl.getDataFolder().exists()) pl.getDataFolder().mkdirs();
        YamlConfiguration y = new YamlConfiguration();
        y.set("menu-tong.title", title);
        y.set("menu-tong.rows", rows);
        y.set("menu-tong.fill-border", fillBorder);
        y.set("menu-tong.border-material", borderMaterial.name());
        for (NutMenu b : nut.values()) {
            String path = "menu-tong.items." + b.id + ".";
            y.set(path + "slot", b.slot);
            y.set(path + "material", b.material.name());
            y.set(path + "name", b.name);
            y.set(path + "lore", b.lore);
            y.set(path + "action", b.action);
            y.set(path + "enabled", b.enabled);
        }
        try {
            y.save(file);
        } catch (IOException e) {
            pl.getLogger().warning("Không lưu được menus.yml: " + e.getMessage());
        }
    }

    void reset() {
        napMacDinh();
        luu();
    }

    private void napMacDinh() {
        title = "&b&l✦ MENU TU TIÊN TỔNG HỢP ✦";
        rows = 6;
        fillBorder = true;
        borderMaterial = Material.GRAY_STAINED_GLASS_PANE;
        nut.clear();
        themMacDinh("profile", 4, Material.PLAYER_HEAD, "&b&l{player}",
                List.of("&7Danh hiệu: {danh_hieu}", "&7Cảnh giới: {canh_gioi}", "&7Linh thạch: &b{vi} hạ phẩm", "{tien_line}", "&7Máu: &c{hp} &7| PN: &9{pn}%"), "tuvi");
        themMacDinh("tuvi", 10, Material.NETHER_STAR, "&b&lThông Tin Tu Vi (/tuvi)",
                List.of("&7Xem chỉ số tổng, linh căn, trang bị", "&7Cộng điểm tiềm năng & tẩy điểm"), "tuvi");
        themMacDinh("thanthong", 11, Material.NETHER_STAR, "&d&lThần Thông (/thanthong)",
                List.of("&7Đã học: &f{than_thong} &7| Trang bị: &eZ / X / C / V / B", "&7Hoặc nhấn &eF &7rồi chọn ô &e5-9"), "thanthong");
        themMacDinh("kynang", 12, Material.BLAZE_POWDER, "&b&lPháp Thuật / Chiêu Thức (/kynang)",
                List.of("&7Đã học: &f{ky_nang} &7| Còn &e{diem_kn} &7điểm", "&7Gán sách vào ô &e1-4 &7| Nhấn &eF &7vào Chế Độ Skill"), "kynang");
        themMacDinh("noitai", 13, Material.TOTEM_OF_UNDYING, "&6&lKỹ Năng Bị Động (/noitai)",
                List.of("&7Đang bật: &e{noi_tai}/{noi_tai_max}", "&7Bật/tắt & nâng cấp tâm pháp bị động"), "noitai");
        themMacDinh("nghe", 14, Material.IRON_PICKAXE, "&a&l10 Kỹ Nghệ (/nghe)",
                List.of("&7Tiến độ Phàm Nhân: &f{tong_nghe}/{moc_dt}", "&7Luyện đủ cấp để nhận Linh Căn"), "nghe");
        themMacDinh("danhhieu", 16, Material.NAME_TAG, "&e&lDanh Hiệu (/danhhieu)",
                List.of("&7Đang đeo: {danh_hieu}", "&7Chọn danh hiệu hiển thị chat & tab"), "danhhieu");
        themMacDinh("spam", 19, Material.BEACON, "&b&lChủ Thành (/spam)",
                List.of("&7Dịch chuyển ngay tới Chủ Thành", "&7Trong &dTriều Không Gian"), "spam");
        themMacDinh("phabao", 20, Material.HEART_OF_THE_SEA, "&d&lPháp Bảo (/phabao)",
                List.of("&7Luyện chế, tế luyện, khảm linh ngọc", "&7Cầm tay chính/phụ để nhận chỉ số"), "phabao");
        themMacDinh("khonggian", 21, Material.ENDER_PEARL, "&d&lTriều Không Gian (/khonggian)",
                List.of("&7Di chuyển giữa Chủ Thành & Nhân Gian", "&7Cổng dịch chuyển bí cảnh"), "khonggian");
        themMacDinh("tui", 22, Material.CHEST, "&3&lTúi Trữ Vật (/tui)",
                List.of("&7Kho riêng &f{tui_o} ô&7, mở rộng theo cảnh giới"), "tui");
        themMacDinh("luyenkhi", 23, Material.WOODEN_SWORD, "&6&lNPC Luyện Khí Sư",
                List.of("&7Đổi đồ da & kiếm gỗ Luyện Khí siêu buff", "&7Mua bằng Linh Thạch & Vật Liệu quái rơi"), "luyenkhi");
        themMacDinh("luyendan", 24, Material.BREWING_STAND, "&6&lLuyện Đan (/luyendan)",
                List.of("&7Đan Sư cấp &f{dan_cap} &7({dan_xung})", "&7Hái linh thảo, khai lò luyện đan"), "luyendan");
        themMacDinh("nangcap", 25, Material.ENCHANTED_BOOK, "&e&lPhù Phép Nâng Cấp (/nangcap)",
                List.of("&7Dùng Phù Nâng Cấp cường hóa đồ +0 → +10", "&7Tăng mạnh Máu, ST, Chí Mạng, Hút Máu"), "nangcap");
        themMacDinh("tushop", 28, Material.EMERALD, "&a&lCửa Hàng Tu Tiên (/tushop)",
                List.of("&7Mua đan dược & linh thạch"), "tushop");
        themMacDinh("choden", 30, Material.ENDER_EYE, "&5&lChợ Đen (/choden)",
                List.of("&7Hàng hiếm đổi giá mỗi &e{choden_phut} phút"), "choden");
        themMacDinh("nhiemvu", 31, Material.WRITABLE_BOOK, "&e&lNhiệm Vụ (/nhiemvu)",
                List.of("&7Ngày: &f{nv_ngay} &7| Tuần: &f{nv_tuan}", "&7Thưởng tu vi, linh thạch, pháp bảo"), "nhiemvu");
        themMacDinh("linhthach", 32, Material.GOLD_INGOT, "&e&lVí Linh Thạch (/linhthach)",
                List.of("&7Gửi/rút đầu người chơi Linh Thạch", "&7Đổi tiền server ↔ Linh Thạch"), "linhthach");
        themMacDinh("diemdanh", 34, Material.CLOCK, "&6&lĐiểm Danh (/diemdanh)",
                List.of("&7Nhận thưởng Linh Thạch & Phù mỗi ngày", "&7Chuỗi hiện tại: &e{chuoi_dd} ngày"), "diemdanh");
        themMacDinh("tuluyen", 38, Material.AMETHYST_SHARD, "&b&lBắt Đầu Tu Luyện (/tuluyen)",
                List.of("&7Ngồi thiền hấp thu linh khí tự nhiên"), "tuluyen");
        themMacDinh("hd", 40, Material.BOOK, "&a&lHướng Dẫn Tân Thủ (/hd)",
                List.of("&7Cẩm nang đầy đủ: tu luyện, lưu phái,", "&7chuyển tu, quay rương, linh thạch..."), "hd");
        themMacDinh("bxh", 42, Material.GOLDEN_HELMET, "&6&lBảng Xếp Hạng (/bxh)",
                List.of("&7Top tu sĩ cảnh giới & tài phú cao nhất"), "bxh");
        themMacDinh("luuphai", 46, Material.NETHERITE_SWORD, "&b&lLưu Phái (/luuphai)",
                List.of("&7Hiện tại: {luu_phai}", "&75 phái: Kiếm · Thể · Đạo · Phật · Ma"), "luuphai");
        themMacDinh("tangkinh", 47, Material.ENCHANTED_BOOK, "&d&lTàng Kinh Các",
                List.of("&7Mua Công Pháp Chuyển Tu", "&7Mất tu vi, giữ căn cốt cường độ"), "tangkinh");
        themMacDinh("bangtuvi", 49, Material.PAINTING, "&7Bật/Tắt Bảng Tu Vi (/bangtuvi)",
                List.of("&7Trạng thái: {bang_tt}"), "bangtuvi");
        themMacDinh("quayruong", 51, Material.ENDER_CHEST, "&b&lLinh Bảo Các",
                List.of("&7Quay rương kỳ ngộ ngẫu nhiên", "&7Phàm · Linh · Thiên phẩm"), "quayruong");
        themMacDinh("rtp", 52, Material.COMPASS, "&a&lRandom Spawn (/rtp)",
                List.of("&7Truyền tống ngẫu nhiên ±10,000,000"), "rtp");
    }

    private void themMacDinh(String id, int slot, Material mat, String name, List<String> lore, String action) {
        nut.put(id, new NutMenu(id, slot, mat, name, lore, action, true));
    }

    private static Material docMat(String s, Material def) {
        if (s == null) return def;
        try {
            Material m = Material.valueOf(s.trim().toUpperCase(Locale.ROOT));
            return m.isItem() ? m : def;
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    // ==================== MỞ /MENU TỪ CẤU HÌNH ====================
    void moMenuTong(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Luat.ChiSo c = pl.luat.chiSoTong(p, n);
        Menu m = new Menu(title, rows);
        int maxSlot = rows * 9;
        for (NutMenu b : nut.values()) {
            if (!b.enabled || b.slot < 0 || b.slot >= maxSlot) continue;
            String ten = thayBien(b.name, p, n, c);
            String[] lore = b.lore.stream().map(s -> thayBien(s, p, n, c)).toArray(String[]::new);
            ItemStack item = taoIcon(b.material, p, ten, lore);
            String act = b.action;
            m.dat(b.slot, item, act == null || act.equalsIgnoreCase("none") ? null : t -> thucThi(p, n, act));
        }
        if (fillBorder) {
            ItemStack kinh = Menu.o(borderMaterial, " ");
            for (int i = 0; i < 9; i++) {
                if (m.getInventory().getItem(i) == null) m.dat(i, kinh, null);
                if (m.getInventory().getItem(maxSlot - 9 + i) == null) m.dat(maxSlot - 9 + i, kinh, null);
            }
            for (int r = 1; r < rows - 1; r++) {
                if (m.getInventory().getItem(r * 9) == null) m.dat(r * 9, kinh, null);
                if (m.getInventory().getItem(r * 9 + 8) == null) m.dat(r * 9 + 8, kinh, null);
            }
        }
        p.openInventory(m.getInventory());
    }

    private ItemStack taoIcon(Material mat, Player p, String ten, String[] lore) {
        ItemStack i = Menu.o(mat, ten, lore);
        if (mat == Material.PLAYER_HEAD && i.getItemMeta() instanceof SkullMeta sm) {
            sm.setOwningPlayer(p);
            i.setItemMeta(sm);
        }
        return i;
    }

    private String thayBien(String s, Player p, NguoiChoi n, Luat.ChiSo c) {
        if (s == null) return "";
        return s.replace("{player}", p.getName())
                .replace("{danh_hieu}", n.layDanhHieu().tag)
                .replace("{canh_gioi}", pl.luat.tag(n))
                .replace("{vi}", T.so(n.vi))
                .replace("{tien_line}", pl.tien.co() ? "&7Tiền server: &e" + T.so(pl.tien.du(p)) : "&8Chưa nối Vault")
                .replace("{hp}", T.so(c.hp()))
                .replace("{pn}", T.so(c.phongNgu()))
                .replace("{ky_nang}", String.valueOf(n.kyNang.size()))
                .replace("{diem_kn}", String.valueOf(n.diemKyNang))
                .replace("{tong_nghe}", String.valueOf(n.tongNghe()))
                .replace("{moc_dt}", String.valueOf(pl.luat.mocDaiThanh()))
                .replace("{than_thong}", String.valueOf(n.thanThong.size()))
                .replace("{noi_tai}", String.valueOf(n.noiTaiDeo.size()))
                .replace("{noi_tai_max}", String.valueOf(NoiTai.DEO_MAX))
                .replace("{tui_o}", String.valueOf(TuiTruVat.soO(n)))
                .replace("{dan_cap}", String.valueOf(LuyenDan.cap(n)))
                .replace("{dan_xung}", LuyenDan.danhXung(LuyenDan.cap(n)))
                .replace("{nv_ngay}", NhiemVu.tomTat(n, false))
                .replace("{nv_tuan}", NhiemVu.tomTat(n, true))
                .replace("{choden_phut}", String.valueOf(pl.choDen.conPhut()))
                .replace("{chuoi_dd}", String.valueOf(n.chuoiDiemDanh))
                .replace("{luu_phai}", n.layLuuPhai() == null ? "&8" + Lang.raw("path_none", "Chưa chọn") : n.layLuuPhai().tenMau())
                .replace("{bang_tt}", n.hienBang ? "&aĐang bật" : "&cĐang tắt");
    }

    private void thucThi(Player p, NguoiChoi n, String action) {
        String a = action.trim();
        if (a.startsWith("cmd:")) {
            p.closeInventory();
            String cmd = a.substring(4).replace("{player}", p.getName());
            Bukkit.dispatchCommand(p, cmd.startsWith("/") ? cmd.substring(1) : cmd);
            return;
        }
        if (a.startsWith("opcmd:")) {
            p.closeInventory();
            String cmd = a.substring(6).replace("{player}", p.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.startsWith("/") ? cmd.substring(1) : cmd);
            return;
        }
        switch (a.toLowerCase(Locale.ROOT)) {
            case "tuvi" -> pl.giaoDien.tuVi(p, p);
            case "kynang" -> pl.giaoDien.kyNang(p);
            case "nghe" -> pl.giaoDien.nghe(p);
            case "danhhieu" -> pl.giaoDien.danhHieu(p);
            case "thanthong" -> pl.giaoDien.thanThong(p);
            case "noitai" -> pl.giaoDien.noiTai(p);
            case "phabao" -> pl.phaBao.menu(p);
            case "tui" -> Bukkit.getScheduler().runTask(pl, () -> pl.tui.mo(p));
            case "luyendan" -> pl.luyenDan.menu(p);
            case "nhiemvu" -> pl.nhiemVu.menu(p);
            case "spam" -> { p.closeInventory(); pl.khongGian.denChuThanh(p); }
            case "khonggian" -> pl.giaoDien.khongGianMenu(p);
            case "luyenkhi" -> pl.giaoDien.npcLuyenKhi(p);
            case "nangcap" -> pl.giaoDien.nangCap(p);
            case "tushop" -> pl.giaoDien.shop(p);
            case "choden" -> pl.giaoDien.choDen(p);
            case "linhthach" -> pl.giaoDien.viLinhThach(p);
            case "diemdanh" -> pl.giaoDien.diemDanh(p);
            case "tuluyen" -> { p.closeInventory(); pl.tuLuyen.ngoi(p, true); }
            case "hd" -> pl.giaoDien.huongDan(p, 0);
            case "bxh" -> pl.giaoDien.bxh(p);
            case "luuphai" -> pl.giaoDien.luuPhaiMenu(p);
            case "tangkinh" -> pl.giaoDien.tangKinhCac(p);
            case "quayruong" -> pl.giaoDien.quayRuong(p);
            case "rtp" -> { p.closeInventory(); pl.randomSpawn(p, false); }
            case "bangtuvi" -> { n.hienBang = !n.hienBang; pl.hienThi(p, n); moMenuTong(p); }
            default -> T.gui(p, "&cHành động menu không hợp lệ: &f" + a);
        }
    }

    // ==================== GUI CHỈNH SỬA / SẮP XẾP MENU CHO OP ====================
    void moEditor(Player p) {
        String selectedId = dangChon.get(p.getUniqueId());
        Menu m = new Menu("&c&l✎ CHỈNH SỬA /menu &7(" + rows + " hàng)", rows);
        int maxSlot = rows * 9;
        for (NutMenu b : nut.values()) {
            if (b.slot < 0 || b.slot >= maxSlot) continue;
            boolean sel = b.id.equals(selectedId);
            Material icon = b.enabled ? b.material : Material.RED_STAINED_GLASS_PANE;
            ItemStack item = taoIcon(icon, p,
                    (sel ? "&e&l[ĐANG CHỌN] " : "") + (b.enabled ? b.name : "&c[ẨN] &8" + b.id),
                    new String[]{
                            "&8ID: &f" + b.id + " &8| Ô: &e" + b.slot + " &8| Action: &b" + b.action,
                            "&8Trạng thái: " + (b.enabled ? "&aĐang hiện" : "&cĐang ẩn"),
                            "&eChuột trái: &fChọn / Đổi chỗ",
                            "&eChuột phải: &fẨn / Hiện nút",
                            "&eShift+Trái: &fĐổi icon = đồ trên tay"
                    });
            if (sel) {
                ItemMeta im = item.getItemMeta();
                im.addEnchant(Enchantment.DURABILITY, 1, true);
                im.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(im);
            }
            m.getInventory().setItem(b.slot, item);
        }
        m.bamO = (slot, click) -> {
            if (slot < 0 || slot >= maxSlot) return;
            xuLyClickEditor(p, slot, click);
        };
        p.openInventory(m.getInventory());
    }

    private NutMenu timTheoSlot(int slot) {
        for (NutMenu b : nut.values()) if (b.slot == slot) return b;
        return null;
    }

    private void xuLyClickEditor(Player p, int slot, ClickType click) {
        NutMenu clicked = timTheoSlot(slot);
        String selId = dangChon.get(p.getUniqueId());
        NutMenu selected = selId == null ? null : nut.get(selId);

        if (click.isRightClick()) {
            if (clicked != null) {
                clicked.enabled = !clicked.enabled;
                luu();
                T.gui(p, "&eĐã " + (clicked.enabled ? "&aHIỆN" : "&cẨN") + " &enút &f" + clicked.id + " &e(ô " + clicked.slot + ").");
                moEditor(p);
            }
            return;
        }
        if (click.isShiftClick()) {
            if (clicked != null) {
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand == null || hand.getType() == Material.AIR) {
                    T.gui(p, "&cHãy cầm 1 vật phẩm trên tay chính để đổi icon cho nút &f" + clicked.id + "&c!");
                } else {
                    clicked.material = hand.getType();
                    luu();
                    T.gui(p, "&aĐã đổi icon nút &f" + clicked.id + " &athành &e" + hand.getType().name() + "&a!");
                    moEditor(p);
                }
            }
            return;
        }
        // Left click: chọn / bỏ chọn / đổi chỗ / di chuyển
        if (selected == null) {
            if (clicked != null) {
                dangChon.put(p.getUniqueId(), clicked.id);
                T.gui(p, "&eĐã chọn nút &f" + clicked.id + " &e(ô " + clicked.slot + "). Bấm ô khác để đổi chỗ hoặc di chuyển!");
                moEditor(p);
            }
            return;
        }
        if (clicked != null && clicked.id.equals(selected.id)) {
            dangChon.remove(p.getUniqueId());
            T.gui(p, "&7Đã bỏ chọn nút &f" + selected.id + "&7.");
            moEditor(p);
            return;
        }
        if (clicked != null) {
            int tmp = selected.slot;
            selected.slot = clicked.slot;
            clicked.slot = tmp;
            dangChon.remove(p.getUniqueId());
            luu();
            T.gui(p, "&aĐã đổi chỗ &f" + selected.id + " &a↔ &f" + clicked.id + " &a(đã lưu menus.yml)!");
        } else {
            int cu = selected.slot;
            selected.slot = slot;
            dangChon.remove(p.getUniqueId());
            luu();
            T.gui(p, "&aĐã chuyển nút &f" + selected.id + " &atừ ô &e" + cu + " &asáng ô &e" + slot + " &a(đã lưu menus.yml)!");
        }
        moEditor(p);
    }

    // ==================== LỆNH TEXT /ttop menu ... ====================
    void xuLyLenh(Player p, org.bukkit.command.CommandSender s, String[] a) {
        String sub = a.length < 2 ? "edit" : a[1].toLowerCase(Locale.ROOT);
        int maxSlot = rows * 9 - 1;
        switch (sub) {
            case "edit", "gui" -> {
                if (p == null) { T.gui(s, "&cChỉ dùng trong game."); return; }
                dangChon.remove(p.getUniqueId());
                T.gui(p, "&e&l✎ Mở trình chỉnh sửa /menu! &7(Trái: chọn/đổi chỗ | Phải: ẩn/hiện | Shift+Trái: đổi icon bằng đồ trên tay)");
                moEditor(p);
            }
            case "list" -> {
                T.gui(s, "&b&lDanh sách nút /menu &7(" + rows + " hàng, " + nut.size() + " nút):");
                List<NutMenu> sorted = new ArrayList<>(nut.values());
                sorted.sort(Comparator.comparingInt(x -> x.slot));
                for (NutMenu b : sorted) {
                    s.sendMessage(T.c("  &e[" + String.format("%2d", b.slot) + "] " + (b.enabled ? "&a✔ " : "&c✘ ") + "&f" + b.id + " &8(" + b.material.name() + " → &b" + b.action + "&8)"));
                }
            }
            case "move" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop menu move <id> <slot 0-" + maxSlot + ">"); return; }
                NutMenu b = nut.get(a[2]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                int slot = Math.max(0, Math.min(maxSlot, Integer.parseInt(a[3])));
                NutMenu occ = timTheoSlot(slot);
                if (occ != null && !occ.id.equals(b.id)) {
                    int cu = b.slot;
                    b.slot = slot;
                    occ.slot = cu;
                    luu();
                    T.gui(s, "&aĐã đổi chỗ &f" + b.id + " &a(ô " + slot + ") ↔ &f" + occ.id + " &a(ô " + cu + ").");
                } else {
                    b.slot = slot;
                    luu();
                    T.gui(s, "&aĐã chuyển nút &f" + b.id + " &avề ô &e" + slot + "&a.");
                }
            }
            case "swap" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop menu swap <id1> <id2>"); return; }
                NutMenu b1 = nut.get(a[2]), b2 = nut.get(a[3]);
                if (b1 == null || b2 == null) { T.gui(s, "&cKhông tìm thấy ID nút."); return; }
                int t = b1.slot; b1.slot = b2.slot; b2.slot = t;
                luu();
                T.gui(s, "&aĐã đổi chỗ &f" + b1.id + " &a(ô " + b1.slot + ") ↔ &f" + b2.id + " &a(ô " + b2.slot + ").");
            }
            case "hide", "show" -> {
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop menu " + sub + " <id>"); return; }
                NutMenu b = nut.get(a[2]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                b.enabled = sub.equals("show");
                luu();
                T.gui(s, "&aĐã " + (b.enabled ? "HIỆN" : "ẨN") + " nút &f" + b.id + "&a.");
            }
            case "icon" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop menu icon <id> <MATERIAL>"); return; }
                NutMenu b = nut.get(a[2]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                Material m = docMat(a[3], null);
                if (m == null) { T.gui(s, "&cMaterial không hợp lệ: &f" + a[3]); return; }
                b.material = m;
                luu();
                T.gui(s, "&aĐã đổi icon &f" + b.id + " &athành &e" + m.name() + "&a.");
            }
            case "name" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop menu name <id> <tên mới>"); return; }
                NutMenu b = nut.get(a[2]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                b.name = String.join(" ", Arrays.copyOfRange(a, 3, a.length));
                luu();
                T.gui(s, "&aĐã đổi tên &f" + b.id + " &athành: " + b.name);
            }
            case "action" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop menu action <id> <action|cmd:...|opcmd:...>"); return; }
                NutMenu b = nut.get(a[2]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                b.action = String.join(" ", Arrays.copyOfRange(a, 3, a.length));
                luu();
                T.gui(s, "&aĐã đổi hành động &f" + b.id + " &athành &b" + b.action);
            }
            case "title" -> {
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop menu title <tiêu đề mới>"); return; }
                title = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                luu();
                T.gui(s, "&aĐã đổi tiêu đề /menu thành: " + title);
            }
            case "rows" -> {
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop menu rows <3-6>"); return; }
                rows = Math.max(3, Math.min(6, Integer.parseInt(a[2])));
                luu();
                T.gui(s, "&aĐã chỉnh số hàng /menu thành &e" + rows + "&a.");
            }
            case "border" -> {
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop menu border <on|off|MATERIAL>"); return; }
                if (a[2].equalsIgnoreCase("on")) fillBorder = true;
                else if (a[2].equalsIgnoreCase("off")) fillBorder = false;
                else {
                    Material m = docMat(a[2], null);
                    if (m == null) { T.gui(s, "&cMaterial không hợp lệ: &f" + a[2]); return; }
                    borderMaterial = m;
                    fillBorder = true;
                }
                luu();
                T.gui(s, "&aĐã cập nhật viền /menu: " + (fillBorder ? "&aBẬT &f(" + borderMaterial.name() + ")" : "&cTẮT"));
            }
            case "add" -> {
                if (a.length < 6) { T.gui(s, "&cDùng: &f/ttop menu add <id> <slot> <MATERIAL> <action> <tên>"); return; }
                String id = a[2].toLowerCase(Locale.ROOT);
                int slot = Math.max(0, Math.min(maxSlot, Integer.parseInt(a[3])));
                Material m = docMat(a[4], Material.PAPER);
                String act = a[5];
                String ten = a.length > 6 ? String.join(" ", Arrays.copyOfRange(a, 6, a.length)) : "&f" + id;
                nut.put(id, new NutMenu(id, slot, m, ten, List.of(), act, true));
                luu();
                T.gui(s, "&aĐã thêm nút &f" + id + " &atại ô &e" + slot + " &a(&b" + act + "&a).");
            }
            case "remove", "delete" -> {
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop menu remove <id>"); return; }
                if (nut.remove(a[2]) == null) { T.gui(s, "&cKhông thấy nút: &f" + a[2]); return; }
                luu();
                T.gui(s, "&aĐã xóa nút &f" + a[2] + "&a.");
            }
            case "reload" -> { tai(); T.gui(s, "&aĐã tải lại menus.yml (" + nut.size() + " nút)."); }
            case "reset" -> { reset(); T.gui(s, "&aĐã khôi phục /menu về bố cục mặc định!"); }
            default -> {
                s.sendMessage(T.c("&c&l=== CHỈNH SỬA MENU (/ttop menu) ==="));
                s.sendMessage(T.c("&f/ttop menu &7- Mở GUI sắp xếp trực quan (trái: đổi chỗ, phải: ẩn/hiện, shift+trái: đổi icon)"));
                s.sendMessage(T.c("&f/ttop menu list &7- Xem danh sách ID nút & vị trí ô"));
                s.sendMessage(T.c("&f/ttop menu move <id> <slot> &7| &fswap <id1> <id2>"));
                s.sendMessage(T.c("&f/ttop menu hide|show <id> &7| &ficon <id> <MAT> &7| &fname <id> <tên>"));
                s.sendMessage(T.c("&f/ttop menu action <id> <action|cmd:...|opcmd:...>"));
                s.sendMessage(T.c("&f/ttop menu add <id> <slot> <MAT> <action> <tên> &7| &fremove <id>"));
                s.sendMessage(T.c("&f/ttop menu title <tên> &7| &frows <3-6> &7| &fborder <on|off|MAT>"));
                s.sendMessage(T.c("&f/ttop menu reload &7| &freset"));
            }
        }
    }

    Set<String> ids() { return nut.keySet(); }
}
