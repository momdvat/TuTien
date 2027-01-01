package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.command.CommandSender;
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

/** Hệ thống cấu hình & chỉnh sửa đa menu trực quan cho OP (lưu tại plugins/TuTien/menus.yml). */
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

    static final class CauHinhMenu {
        final String key;
        final String label;
        final Material icon;
        final boolean fullCustom;
        final String defaultTitle;
        final int defaultRows;
        String title;
        int rows;
        boolean fillBorder;
        Material borderMaterial;
        final Map<String, NutMenu> nut = new LinkedHashMap<>();

        CauHinhMenu(String key, String label, Material icon, boolean fullCustom, String defaultTitle, int defaultRows) {
            this.key = key;
            this.label = label;
            this.icon = icon;
            this.fullCustom = fullCustom;
            this.defaultTitle = defaultTitle;
            this.defaultRows = defaultRows;
            this.title = defaultTitle;
            this.rows = defaultRows;
            this.fillBorder = fullCustom;
            this.borderMaterial = Material.GRAY_STAINED_GLASS_PANE;
        }
    }

    record ChucNang(String id, Material icon, String ten, String moTa) {}

    private static final List<ChucNang> DS_CHUC_NANG = List.of(
            new ChucNang("none", Material.BARRIER, "&7Không làm gì (Trang trí)", "&8Chỉ hiển thị icon, bấm không có tác dụng"),
            new ChucNang("tuvi", Material.NETHER_STAR, "&bThông Tin Tu Vi (/tuvi)", "&8Xem chỉ số tổng, linh căn, cộng điểm"),
            new ChucNang("kynang", Material.BLAZE_POWDER, "&bPháp Thuật / Chiêu Thức (/kynang)", "&8Học & gán chiêu vào ô 1-4"),
            new ChucNang("thanthong", Material.AMETHYST_CLUSTER, "&dThần Thông (/thanthong)", "&8Gán thần thông Z / X / C / V / B"),
            new ChucNang("noitai", Material.TOTEM_OF_UNDYING, "&6Kỹ Năng Bị Động (/noitai)", "&8Bật/tắt & nâng cấp tâm pháp bị động"),
            new ChucNang("nghe", Material.IRON_PICKAXE, "&a10 Kỹ Nghệ (/nghe)", "&8Xem cấp độ 10 kỹ nghệ Phàm Nhân"),
            new ChucNang("danhhieu", Material.NAME_TAG, "&eDanh Hiệu (/danhhieu)", "&8Chọn danh hiệu hiển thị chat & tab"),
            new ChucNang("spam", Material.BEACON, "&bChủ Thành (/spam)", "&8Dịch chuyển về Chủ Thành"),
            new ChucNang("phabao", Material.HEART_OF_THE_SEA, "&dPháp Bảo (/phabao)", "&8Luyện chế & tế luyện pháp bảo"),
            new ChucNang("khamngoc", Material.EMERALD, "&aKhảm Linh Ngọc (/khamngoc)", "&8Khảm ngọc tăng thuộc tính pháp bảo"),
            new ChucNang("khonggian", Material.ENDER_PEARL, "&dTriều Không Gian (/khonggian)", "&8Mở menu dịch chuyển không gian"),
            new ChucNang("tui", Material.CHEST, "&3Túi Trữ Vật (/tui)", "&8Mở kho chứa riêng theo cảnh giới"),
            new ChucNang("luyenkhi", Material.WOODEN_SWORD, "&6NPC Luyện Khí Sư", "&8Đổi trang bị Luyện Khí siêu buff"),
            new ChucNang("luyendan", Material.BREWING_STAND, "&6Luyện Đan (/luyendan)", "&8Mở lò luyện đan dược"),
            new ChucNang("nangcap", Material.ENCHANTED_BOOK, "&eCường Hóa (/nangcap)", "&8Dùng phù nâng cấp đồ +0 → +10"),
            new ChucNang("bicanh", Material.END_PORTAL_FRAME, "&bBí Cảnh (/bicanh)", "&8Năm bí cảnh và lệnh bài"),
            new ChucNang("daugia", Material.GOLD_INGOT, "&eĐấu Giá (/daugia)", "&8Nhà đấu giá giữa người chơi"),
            new ChucNang("tushop", Material.GOLD_BLOCK, "&aCửa Hàng Tu Tiên (/tushop)", "&8Mua đan dược & linh thạch"),
            new ChucNang("choden", Material.ENDER_EYE, "&5Chợ Đen (/choden)", "&8Mua vật phẩm hiếm đổi theo giờ"),
            new ChucNang("nhiemvu", Material.WRITABLE_BOOK, "&eNhiệm Vụ (/nhiemvu)", "&8Xem nhiệm vụ ngày, tuần & chính tuyến"),
            new ChucNang("linhthach", Material.GOLD_INGOT, "&eVí Linh Thạch (/linhthach)", "&8Gửi/rút/đổi tiền server ↔ linh thạch"),
            new ChucNang("diemdanh", Material.CLOCK, "&6Điểm Danh (/diemdanh)", "&8Nhận quà điểm danh hằng ngày"),
            new ChucNang("tuluyen", Material.AMETHYST_SHARD, "&bBắt Đầu Tu Luyện (/tuluyen)", "&8Ngồi thiền hấp thu linh khí"),
            new ChucNang("dotpha", Material.EXPERIENCE_BOTTLE, "&eĐột Phá Cảnh Giới (/dotpha)", "&8Tiến hành đột phá tầng/cảnh giới"),
            new ChucNang("dokiep", Material.LIGHTNING_ROD, "&cĐộ Kiếp (/dokiep)", "&8Bắt đầu vượt thiên kiếp"),
            new ChucNang("hd", Material.BOOK, "&aHướng Dẫn Tân Thủ (/hd)", "&8Mở cẩm nang hướng dẫn chi tiết"),
            new ChucNang("bxh", Material.GOLDEN_HELMET, "&6Bảng Xếp Hạng (/bxh)", "&8Top tu sĩ online theo cảnh giới"),
            new ChucNang("luuphai", Material.NETHERITE_SWORD, "&bNgũ Đại Lưu Phái (/luuphai)", "&8Chọn/xem Kiếm · Thể · Đạo · Phật · Ma"),
            new ChucNang("tangkinh", Material.BOOKSHELF, "&dTàng Kinh Các (/tangkinh)", "&8Mua công pháp chuyển tu"),
            new ChucNang("quayruong", Material.ENDER_CHEST, "&bLinh Bảo Các (/quayruong)", "&8Quay rương kỳ ngộ ngẫu nhiên"),
            new ChucNang("rtp", Material.COMPASS, "&aRandom Spawn (/rtp)", "&8Truyền tống ngẫu nhiên thế giới chính"),
            new ChucNang("bangtuvi", Material.PAINTING, "&7Bật/Tắt Bảng Tu Vi", "&8Ẩn hoặc hiện scoreboard tu vi"),
            new ChucNang("menu", Material.NETHER_STAR, "&bVề Menu Tổng (/menu)", "&8Quay lại Menu Tu Tiên Tổng Hợp"),
            new ChucNang("close", Material.DARK_OAK_DOOR, "&cĐóng Menu", "&8Đóng giao diện hiện tại")
    );

    private static final Set<String> SUB_CMDS = Set.of(
            "edit", "gui", "list", "menus", "move", "swap", "hide", "show",
            "icon", "name", "action", "add", "remove", "delete",
            "title", "rows", "border", "reload", "reset"
    );

    private final TuTienPlugin pl;
    private final File file;
    private final Map<String, CauHinhMenu> menus = new LinkedHashMap<>();
    private final Map<UUID, String> dangChon = new HashMap<>(); // "menuKey::itemId"
    private final Map<UUID, String> dangEditMenu = new HashMap<>();

    MenuEditor(TuTienPlugin pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "menus.yml");
        khoiTaoDanhSach();
        tai();
    }

    private void khoiTaoDanhSach() {
        menus.clear();
        dangKy(new CauHinhMenu("menu-tong", "Menu Tổng (/menu)", Material.NETHER_STAR, true, "&b&l✦ MENU TU TIÊN TỔNG HỢP ✦", 6));
        dangKy(new CauHinhMenu("khonggian", "Triều Không Gian (/khonggian)", Material.ENDER_PEARL, true, "&5&lTriều Không Gian - Dịch Chuyển", 4));
        dangKy(new CauHinhMenu("tuvi", "Thông Tin Tu Vi (/tuvi)", Material.EXPERIENCE_BOTTLE, false, "&b&l✦ TU VI & CHỈ SỐ ✦", 6));
        dangKy(new CauHinhMenu("kynang", "Pháp Thuật (/kynang)", Material.BLAZE_POWDER, false, "", 6));
        dangKy(new CauHinhMenu("thanthong", "Thần Thông (/thanthong)", Material.AMETHYST_CLUSTER, false, "", 6));
        dangKy(new CauHinhMenu("noitai", "Bị Động (/noitai)", Material.TOTEM_OF_UNDYING, false, "", 5));
        dangKy(new CauHinhMenu("nghe", "10 Kỹ Nghệ (/nghe)", Material.IRON_PICKAXE, false, "", 4));
        dangKy(new CauHinhMenu("danhhieu", "Danh Hiệu (/danhhieu)", Material.NAME_TAG, false, "&8Chọn Danh Hiệu Chat & Tab", 4));
        dangKy(new CauHinhMenu("tushop", "Cửa Hàng (/tushop)", Material.EMERALD, false, "&8Cửa hàng tu tiên", 5));
        dangKy(new CauHinhMenu("choden", "Chợ Đen (/choden)", Material.ENDER_EYE, false, "", 4));
        dangKy(new CauHinhMenu("nhiemvu", "Nhiệm Vụ (/nhiemvu)", Material.WRITABLE_BOOK, false, "&8Nhiệm Vụ Tu Tiên (/nhiemvu)", 5));
        dangKy(new CauHinhMenu("luyendan", "Lò Luyện Đan (/luyendan)", Material.BREWING_STAND, false, "&8Lò Luyện Đan (/luyendan)", 5));
        dangKy(new CauHinhMenu("phabao", "Pháp Bảo (/phabao)", Material.HEART_OF_THE_SEA, false, "&8Pháp Bảo Các (/phabao)", 5));
        dangKy(new CauHinhMenu("khamngoc", "Khảm Linh Ngọc (/khamngoc)", Material.DIAMOND, false, "&8Khảm Linh Ngọc (/khamngoc)", 5));
        dangKy(new CauHinhMenu("nangcap", "Lò Cường Hóa (/nangcap)", Material.ENCHANTED_BOOK, false, "&8Lò Cường Hóa Luyện Khí (/nangcap)", 4));
        dangKy(new CauHinhMenu("luyenkhi", "NPC Luyện Khí Sư", Material.WOODEN_SWORD, false, "&6&lLuyện Khí Sư - Trao Đổi Trang Bị", 6));
        dangKy(new CauHinhMenu("diemdanh", "Điểm Danh (/diemdanh)", Material.CLOCK, false, "&8Điểm Danh Hằng Ngày", 4));
        dangKy(new CauHinhMenu("bxh", "Bảng Xếp Hạng (/bxh)", Material.GOLDEN_HELMET, false, "&6&lBảng Xếp Hạng Tu Vi (Online)", 4));
        dangKy(new CauHinhMenu("linhthach", "Ví Linh Thạch (/linhthach)", Material.GOLD_INGOT, false, "&8Ví Linh Thạch & Đồng Bộ Tiền", 4));
        dangKy(new CauHinhMenu("luuphai", "Ngũ Đại Lưu Phái (/luuphai)", Material.NETHERITE_SWORD, false, "", 4));
        dangKy(new CauHinhMenu("tangkinh", "Tàng Kinh Các (/tangkinh)", Material.BOOKSHELF, false, "", 5));
        dangKy(new CauHinhMenu("quayruong", "Linh Bảo Các (/quayruong)", Material.ENDER_CHEST, false, "", 4));
        dangKy(new CauHinhMenu("hd", "Hướng Dẫn (/hd)", Material.BOOK, false, "", 5));
    }

    private void dangKy(CauHinhMenu c) {
        menus.put(c.key, c);
    }

    private String yamlPath(String key) {
        return key.equals("menu-tong") ? "menu-tong" : "menus." + key;
    }

    void tai() {
        if (!file.exists()) {
            for (CauHinhMenu c : menus.values()) napMacDinh(c);
            luu();
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        boolean dirty = false;
        for (CauHinhMenu c : menus.values()) {
            String base = yamlPath(c.key);
            if (!y.contains(base)) {
                napMacDinh(c);
                dirty = true;
                continue;
            }
            c.title = y.getString(base + ".title", c.defaultTitle);
            c.rows = Math.max(3, Math.min(6, y.getInt(base + ".rows", c.defaultRows)));
            c.fillBorder = y.getBoolean(base + ".fill-border", c.fullCustom);
            c.borderMaterial = docMat(y.getString(base + ".border-material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
            c.nut.clear();
            ConfigurationSection sec = y.getConfigurationSection(base + ".items");
            if (sec != null) {
                for (String id : sec.getKeys(false)) {
                    ConfigurationSection s = sec.getConfigurationSection(id);
                    if (s == null) continue;
                    int slot = Math.max(0, Math.min(c.rows * 9 - 1, s.getInt("slot", 0)));
                    Material mat = docMat(s.getString("material", "PAPER"), Material.PAPER);
                    String name = s.getString("name", "&f" + id);
                    List<String> lore = s.getStringList("lore");
                    String action = s.getString("action", "none");
                    boolean enabled = s.getBoolean("enabled", true);
                    c.nut.put(id, new NutMenu(id, slot, mat, name, lore, action, enabled));
                }
            }
            if (c.fullCustom && c.nut.isEmpty()) {
                napMacDinh(c);
                dirty = true;
            }
        }
        if (dirty) luu();
    }

    void luu() {
        if (!pl.getDataFolder().exists()) pl.getDataFolder().mkdirs();
        YamlConfiguration y = new YamlConfiguration();
        for (CauHinhMenu c : menus.values()) {
            String base = yamlPath(c.key);
            y.set(base + ".title", c.title);
            y.set(base + ".rows", c.rows);
            y.set(base + ".fill-border", c.fillBorder);
            y.set(base + ".border-material", c.borderMaterial.name());
            if (c.nut.isEmpty()) {
                y.createSection(base + ".items");
            } else {
                for (NutMenu b : c.nut.values()) {
                    String path = base + ".items." + b.id + ".";
                    y.set(path + "slot", b.slot);
                    y.set(path + "material", b.material.name());
                    y.set(path + "name", b.name);
                    y.set(path + "lore", b.lore);
                    y.set(path + "action", b.action);
                    y.set(path + "enabled", b.enabled);
                }
            }
        }
        try {
            y.save(file);
        } catch (IOException e) {
            pl.getLogger().warning("Không lưu được menus.yml: " + e.getMessage());
        }
    }

    void reset(String key) {
        CauHinhMenu c = menus.get(key);
        if (c == null) return;
        napMacDinh(c);
        luu();
    }

    private void napMacDinh(CauHinhMenu c) {
        c.title = c.defaultTitle;
        c.rows = c.defaultRows;
        c.fillBorder = c.fullCustom;
        c.borderMaterial = Material.GRAY_STAINED_GLASS_PANE;
        c.nut.clear();
        switch (c.key) {
            case "menu-tong" -> {
                them(c, "profile", 4, Material.PLAYER_HEAD, "&b&l{player}",
                        List.of("&7Danh hiệu: {danh_hieu}", "&7Cảnh giới: {canh_gioi}", "&7Linh thạch: &b{vi} hạ phẩm", "{tien_line}", "&7Máu: &c{hp} &7| PN: &9{pn}%"), "tuvi");
                them(c, "tuvi", 10, Material.NETHER_STAR, "&b&lThông Tin Tu Vi (/tuvi)",
                        List.of("&7Xem chỉ số tổng, linh căn, trang bị", "&7Cộng điểm tiềm năng & tẩy điểm"), "tuvi");
                them(c, "thanthong", 11, Material.NETHER_STAR, "&d&lThần Thông (/thanthong)",
                        List.of("&7Đã học: &f{than_thong} &7| Trang bị: &eZ / X / C / V / B", "&7Hoặc nhấn &eF &7rồi bấm &eShift + 5-9"), "thanthong");
                them(c, "kynang", 12, Material.BLAZE_POWDER, "&b&lPháp Thuật / Chiêu Thức (/kynang)",
                        List.of("&7Đã học: &f{ky_nang} &7| Còn &e{diem_kn} &7điểm", "&7Gán sách vào ô &e1-4 &7| Nhấn &eF &7vào Chế Độ Skill"), "kynang");
                them(c, "noitai", 13, Material.TOTEM_OF_UNDYING, "&6&lKỹ Năng Bị Động (/noitai)",
                        List.of("&7Đang bật: &e{noi_tai}/{noi_tai_max}", "&7Bật/tắt & nâng cấp tâm pháp bị động"), "noitai");
                them(c, "nghe", 14, Material.IRON_PICKAXE, "&a&l10 Kỹ Nghệ (/nghe)",
                        List.of("&7Tiến độ Phàm Nhân: &f{tong_nghe}/{moc_dt}", "&7Luyện đủ cấp để nhận Linh Căn"), "nghe");
                them(c, "danhhieu", 16, Material.NAME_TAG, "&e&lDanh Hiệu (/danhhieu)",
                        List.of("&7Đang đeo: {danh_hieu}", "&7Chọn danh hiệu hiển thị chat & tab"), "danhhieu");
                them(c, "spam", 19, Material.BEACON, "&b&lChủ Thành (/spam)",
                        List.of("&7Dịch chuyển ngay tới Chủ Thành", "&7Trong &dTriều Không Gian"), "spam");
                them(c, "phabao", 20, Material.HEART_OF_THE_SEA, "&d&lPháp Bảo (/phabao)",
                        List.of("&7Luyện chế, tế luyện, khảm linh ngọc", "&74 ô trang bị bay quanh thân, dùng chiêu bằng phím F"), "phabao");
                them(c, "khonggian", 21, Material.ENDER_PEARL, "&d&lTriều Không Gian (/khonggian)",
                        List.of("&7Di chuyển giữa Chủ Thành & Nhân Gian", "&7Cổng dịch chuyển bí cảnh"), "khonggian");
                them(c, "tui", 22, Material.CHEST, "&3&lTúi Trữ Vật (/tui)",
                        List.of("&7Kho riêng &f{tui_o} ô&7, mở rộng theo cảnh giới"), "tui");
                them(c, "luyenkhi", 23, Material.WOODEN_SWORD, "&6&lNPC Luyện Khí Sư",
                        List.of("&7Đổi đồ da & kiếm gỗ Luyện Khí siêu buff", "&7Mua bằng Linh Thạch & Vật Liệu quái rơi"), "luyenkhi");
                them(c, "luyendan", 24, Material.BREWING_STAND, "&6&lLuyện Đan (/luyendan)",
                        List.of("&7Đan Sư cấp &f{dan_cap} &7({dan_xung})", "&7Hái linh thảo, khai lò luyện đan"), "luyendan");
                them(c, "nangcap", 25, Material.ENCHANTED_BOOK, "&e&lPhù Phép Nâng Cấp (/nangcap)",
                        List.of("&7Dùng Phù Nâng Cấp cường hóa đồ +0 → +10", "&7Tăng mạnh Máu, ST, Chí Mạng, Hút Máu"), "nangcap");
                them(c, "tushop", 28, Material.EMERALD, "&a&lCửa Hàng Tu Tiên (/tushop)",
                        List.of("&7Mua đan dược & linh thạch"), "tushop");
                them(c, "choden", 30, Material.ENDER_EYE, "&5&lChợ Đen (/choden)",
                        List.of("&7Hàng hiếm đổi giá mỗi &e{choden_phut} phút"), "choden");
                them(c, "nhiemvu", 31, Material.WRITABLE_BOOK, "&e&lNhiệm Vụ (/nhiemvu)",
                        List.of("&7Ngày: &f{nv_ngay} &7| Tuần: &f{nv_tuan}", "&7Thưởng tu vi, linh thạch, pháp bảo"), "nhiemvu");
                them(c, "linhthach", 32, Material.GOLD_INGOT, "&e&lVí Linh Thạch (/linhthach)",
                        List.of("&7Gửi/rút đầu người chơi Linh Thạch", "&7Đổi tiền server ↔ Linh Thạch"), "linhthach");
                them(c, "diemdanh", 34, Material.CLOCK, "&6&lĐiểm Danh (/diemdanh)",
                        List.of("&7Nhận thưởng Linh Thạch & Phù mỗi ngày", "&7Chuỗi hiện tại: &e{chuoi_dd} ngày"), "diemdanh");
                them(c, "tuluyen", 38, Material.AMETHYST_SHARD, "&b&lBắt Đầu Tu Luyện (/tuluyen)",
                        List.of("&7Ngồi thiền hấp thu linh khí tự nhiên"), "tuluyen");
                them(c, "hd", 40, Material.BOOK, "&a&lHướng Dẫn Tân Thủ (/hd)",
                        List.of("&7Cẩm nang đầy đủ: tu luyện, lưu phái,", "&7chuyển tu, quay rương, linh thạch..."), "hd");
                them(c, "bxh", 42, Material.GOLDEN_HELMET, "&6&lBảng Xếp Hạng (/bxh)",
                        List.of("&7Top tu sĩ cảnh giới & tài phú cao nhất"), "bxh");
                them(c, "luuphai", 46, Material.NETHERITE_SWORD, "&b&lLưu Phái (/luuphai)",
                        List.of("&7Hiện tại: {luu_phai}", "&75 phái: Kiếm · Thể · Đạo · Phật · Ma"), "luuphai");
                them(c, "tangkinh", 47, Material.ENCHANTED_BOOK, "&d&lTàng Kinh Các",
                        List.of("&7Mua Công Pháp Chuyển Tu", "&7Mất tu vi, giữ căn cốt cường độ"), "tangkinh");
                them(c, "bangtuvi", 49, Material.PAINTING, "&7Bật/Tắt Bảng Tu Vi (/bangtuvi)",
                        List.of("&7Trạng thái: {bang_tt}"), "bangtuvi");
                them(c, "quayruong", 51, Material.ENDER_CHEST, "&b&lLinh Bảo Các",
                        List.of("&7Quay rương kỳ ngộ ngẫu nhiên", "&7Phàm · Linh · Thiên phẩm"), "quayruong");
                them(c, "rtp", 52, Material.COMPASS, "&a&lRandom Spawn (/rtp)",
                        List.of("&7Truyền tống ngẫu nhiên ±10,000,000"), "rtp");
            }
            case "khonggian" -> {
                them(c, "chuthanh", 11, Material.BEACON, "&b&lChủ Thành (/spam)",
                        List.of("&7Quảng trường an toàn trên tiên đảo", "&7Có 5 NPC trao đổi & cường hóa"), "spam");
                them(c, "nhangian", 13, Material.GRASS_BLOCK, "&a&lTrở Về Nhân Gian",
                        List.of("&7Dịch chuyển về điểm Spawn thế giới chính"), "cmd:spawn");
                them(c, "hd", 15, Material.BOOK, "&e&lHướng Dẫn (/hd)",
                        List.of("&7Xem cẩm nang tân thủ chi tiết"), "hd");
                them(c, "back", 31, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
            }
            case "nghe" -> {
                them(c, "back_tuvi", 30, Material.ARROW, "&7← Về Tu Vi", List.of(), "tuvi");
                them(c, "back_menu", 32, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
            }
            case "bxh", "danhhieu", "diemdanh", "linhthach", "luuphai", "quayruong", "nangcap" ->
                    them(c, "back_menu", 31, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
            case "tushop", "nhiemvu", "luyendan", "phabao", "khamngoc", "tangkinh", "hd", "noitai" ->
                    them(c, "back_menu", 40, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
            case "tuvi", "kynang", "thanthong", "luyenkhi" ->
                    them(c, "back_menu", 49, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
            case "choden" ->
                    them(c, "back_menu", 31, Material.NETHER_STAR, "&b← Về Menu", List.of(), "menu");
        }
    }

    private void them(CauHinhMenu c, String id, int slot, Material mat, String name, List<String> lore, String action) {
        c.nut.put(id, new NutMenu(id, slot, mat, name, lore, action, true));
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

    // ==================== API DÙNG CHO CÁC MENU KHÁC ====================
    String tieuDe(String key, String fallback) {
        CauHinhMenu c = menus.get(key);
        if (c == null || c.title == null || c.title.isBlank()) return fallback;
        return c.title;
    }

    void apDung(String key, Menu m, Player p) {
        CauHinhMenu c = menus.get(key);
        if (c == null || m == null || p == null) return;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Luat.ChiSo cs = pl.luat.chiSoTong(p, n);
        int maxSlot = m.getInventory().getSize();
        for (NutMenu b : c.nut.values()) {
            if (b.slot < 0 || b.slot >= maxSlot) continue;
            if (!b.enabled) {
                // Nếu là nút điều hướng đã bị ẩn thì xóa khỏi GUI
                if (b.id.startsWith("back_")) m.dat(b.slot, null, null);
                continue;
            }
            String ten = thayBien(b.name, p, n, cs);
            String[] lore = b.lore.stream().map(s -> thayBien(s, p, n, cs)).toArray(String[]::new);
            ItemStack item = taoIcon(b.material, p, ten, lore);
            String act = b.action;
            m.dat(b.slot, item, act == null || act.equalsIgnoreCase("none") ? null : t -> thucThi(p, n, act));
        }
        if (c.fillBorder) {
            int rows = Math.max(1, maxSlot / 9);
            ItemStack kinh = Menu.o(c.borderMaterial, " ");
            for (int i = 0; i < 9; i++) {
                if (m.getInventory().getItem(i) == null) m.dat(i, kinh, null);
                if (m.getInventory().getItem(maxSlot - 9 + i) == null) m.dat(maxSlot - 9 + i, kinh, null);
            }
            for (int r = 1; r < rows - 1; r++) {
                if (m.getInventory().getItem(r * 9) == null) m.dat(r * 9, kinh, null);
                if (m.getInventory().getItem(r * 9 + 8) == null) m.dat(r * 9 + 8, kinh, null);
            }
        }
    }

    // ==================== MỞ /MENU TỔNG & /KHONGGIAN TỪ CẤU HÌNH ====================
    void moMenuTong(Player p) {
        moMenuTuyBien(p, "menu-tong");
    }

    void moMenuTuyBien(Player p, String key) {
        CauHinhMenu c = menus.get(key);
        if (c == null) return;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Luat.ChiSo cs = pl.luat.chiSoTong(p, n);
        String t = (c.title == null || c.title.isBlank()) ? c.defaultTitle : c.title;
        Menu m = new Menu(t, c.rows);
        int maxSlot = c.rows * 9;
        for (NutMenu b : c.nut.values()) {
            if (!b.enabled || b.slot < 0 || b.slot >= maxSlot) continue;
            String ten = thayBien(b.name, p, n, cs);
            String[] lore = b.lore.stream().map(s -> thayBien(s, p, n, cs)).toArray(String[]::new);
            ItemStack item = taoIcon(b.material, p, ten, lore);
            String act = b.action;
            m.dat(b.slot, item, act == null || act.equalsIgnoreCase("none") ? null : cl -> thucThi(p, n, act));
        }
        if (c.fillBorder) {
            ItemStack kinh = Menu.o(c.borderMaterial, " ");
            for (int i = 0; i < 9; i++) {
                if (m.getInventory().getItem(i) == null) m.dat(i, kinh, null);
                if (m.getInventory().getItem(maxSlot - 9 + i) == null) m.dat(maxSlot - 9 + i, kinh, null);
            }
            for (int r = 1; r < c.rows - 1; r++) {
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
                .replace("{hp}", T.soLon(c.hp()))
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
            case "none" -> {}
            case "close" -> p.closeInventory();
            case "menu" -> moMenuTong(p);
            case "tuvi" -> pl.giaoDien.tuVi(p, p);
            case "kynang" -> pl.giaoDien.kyNang(p);
            case "nghe" -> pl.giaoDien.nghe(p);
            case "danhhieu" -> pl.giaoDien.danhHieu(p);
            case "thanthong" -> pl.giaoDien.thanThong(p);
            case "noitai" -> pl.giaoDien.noiTai(p);
            case "phabao" -> pl.oTrangBi.menu(p);
            case "khamngoc" -> pl.phaBao.kham(p);
            case "tui" -> Bukkit.getScheduler().runTask(pl, () -> pl.tui.mo(p));
            case "luyendan" -> pl.luyenDan.menu(p);
            case "nhiemvu" -> pl.nhiemVu.menu(p);
            case "spam" -> { p.closeInventory(); pl.khongGian.denChuThanh(p); }
            case "khonggian" -> pl.giaoDien.khongGianMenu(p);
            case "luyenkhi" -> pl.giaoDien.npcLuyenKhi(p);
            case "nangcap" -> pl.giaoDien.nangCap(p);
            case "bicanh" -> pl.biCanh.menu(p);
            case "daugia" -> pl.dauGia.menu(p, 0);
            case "tushop" -> pl.giaoDien.shop(p);
            case "choden" -> pl.giaoDien.choDen(p);
            case "linhthach" -> pl.giaoDien.viLinhThach(p);
            case "diemdanh" -> pl.giaoDien.diemDanh(p);
            case "tuluyen" -> { p.closeInventory(); pl.tuLuyen.ngoi(p, true); }
            case "dotpha" -> { p.closeInventory(); pl.dotPha(p); }
            case "dokiep" -> { p.closeInventory(); pl.doKiep.batDau(p, n); }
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

    // ==================== 1. HUB CHỌN MENU ĐỂ CHỈNH SỬA ====================
    void moDanhSachMenu(Player p) {
        dangChon.remove(p.getUniqueId());
        Menu m = new Menu("&c&l✎ CHỌN MENU CẦN CHỈNH SỬA", 5);
        int[] slots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                38, 39, 41, 42
        };
        int idx = 0;
        for (CauHinhMenu c : menus.values()) {
            if (idx >= slots.length) break;
            String k = c.key;
            ItemStack icon = Menu.o(c.icon, "&e&l" + c.label,
                    "&8Mã menu: &f" + c.key,
                    "&8Loại: " + (c.fullCustom ? "&aTùy biến toàn phần" : "&bNút tùy chỉnh & Tiêu đề"),
                    "&8Số nút đang lưu: &e" + c.nut.size() + " &8| Số hàng: &f" + c.rows,
                    "&7▸ Bấm để mở trình chỉnh sửa GUI",
                    "&7▸ Trong Editor: &fShift+Phải &7để chọn chức năng!");
            m.dat(slots[idx++], icon, t -> moEditor(p, k));
        }
        ItemStack vien = Menu.o(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 45; i++) {
            if (m.getInventory().getItem(i) == null) m.dat(i, vien, null);
        }
        m.dat(40, Menu.o(Material.BOOK, "&b&lHướng dẫn nhanh",
                "&eChuột trái: &fChọn / Đổi chỗ / Di chuyển nút",
                "&eChuột phải: &fẨn / Hiện nút",
                "&eShift + Trái: &fĐổi icon = đồ trên tay (ô trống = tạo mới)",
                "&eShift + Phải: &fChọn chức năng / Action (ô trống = tạo mới)",
                "&eChuột giữa / Q: &fQuay lại Danh sách menu"), null);
        p.openInventory(m.getInventory());
    }

    // ==================== 2. GUI CHỈNH SỬA / SẮP XẾP TỪNG MENU ====================
    void moEditor(Player p, String menuKey) {
        CauHinhMenu c = menus.get(menuKey);
        if (c == null) { moDanhSachMenu(p); return; }
        dangEditMenu.put(p.getUniqueId(), menuKey);
        String sel = dangChon.get(p.getUniqueId());
        String selectedId = (sel != null && sel.startsWith(menuKey + "::")) ? sel.substring(menuKey.length() + 2) : null;

        Menu m = new Menu("&c&l✎ " + menuKey + " &7(S+Phải: Chọn CN)", c.rows);
        int maxSlot = c.rows * 9;
        for (NutMenu b : c.nut.values()) {
            if (b.slot < 0 || b.slot >= maxSlot) continue;
            boolean isSel = b.id.equals(selectedId);
            Material icon = b.enabled ? b.material : Material.RED_STAINED_GLASS_PANE;
            ItemStack item = taoIcon(icon, p,
                    (isSel ? "&e&l[ĐANG CHỌN] " : "") + (b.enabled ? b.name : "&c[ẨN] &8" + b.id),
                    new String[]{
                            "&8ID: &f" + b.id + " &8| Ô: &e" + b.slot + " &8| CN: &b" + b.action,
                            "&8Trạng thái: " + (b.enabled ? "&aĐang hiện" : "&cĐang ẩn"),
                            "&eChuột trái: &fChọn / Đổi chỗ",
                            "&eChuột phải: &fẨn / Hiện nút",
                            "&eShift+Trái: &fĐổi icon = đồ trên tay",
                            "&eShift+Phải: &a&lChọn chức năng / Xóa nút",
                            "&8(Chuột giữa / Q: Về danh sách menu)"
                    });
            if (isSel) {
                ItemMeta im = item.getItemMeta();
                im.addEnchant(Enchantment.DURABILITY, 1, true);
                im.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(im);
            }
            m.getInventory().setItem(b.slot, item);
        }
        m.bamO = (slot, click) -> {
            if (slot < 0 || slot >= maxSlot) return;
            xuLyClickEditor(p, c, slot, click);
        };
        p.openInventory(m.getInventory());
    }

    private NutMenu timTheoSlot(CauHinhMenu c, int slot) {
        for (NutMenu b : c.nut.values()) if (b.slot == slot) return b;
        return null;
    }

    private NutMenu taoNutMoi(CauHinhMenu c, int slot, Material mat) {
        String id = "nut_" + slot;
        int i = 1;
        while (c.nut.containsKey(id)) id = "nut_" + slot + "_" + (i++);
        NutMenu b = new NutMenu(id, slot, mat == null || mat == Material.AIR ? Material.PAPER : mat,
                "&e&lNút Mới (" + slot + ")", List.of("&7Chỉnh bằng /ttop menu " + c.key + " name " + id + " <tên>"), "none", true);
        c.nut.put(id, b);
        luu();
        return b;
    }

    private void xuLyClickEditor(Player p, CauHinhMenu c, int slot, ClickType click) {
        if (click == ClickType.MIDDLE || click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            moDanhSachMenu(p);
            return;
        }
        NutMenu clicked = timTheoSlot(c, slot);
        String sel = dangChon.get(p.getUniqueId());
        String selId = (sel != null && sel.startsWith(c.key + "::")) ? sel.substring(c.key.length() + 2) : null;
        NutMenu selected = selId == null ? null : c.nut.get(selId);

        // Shift + Phải: Mở bảng Chọn Chức Năng (nếu ô trống thì tạo nút mới rồi mở luôn!)
        if (click == ClickType.SHIFT_RIGHT) {
            if (clicked == null) {
                ItemStack hand = p.getInventory().getItemInMainHand();
                Material mat = (hand != null && hand.getType() != Material.AIR) ? hand.getType() : Material.PAPER;
                clicked = taoNutMoi(c, slot, mat);
                T.gui(p, "&aĐã tạo nút mới &f" + clicked.id + " &atại ô &e" + slot + "&a. Hãy chọn chức năng!");
            }
            dangChon.remove(p.getUniqueId());
            moChonAction(p, c.key, clicked.id);
            return;
        }

        // Shift + Trái: Đổi icon = đồ trên tay (ô trống = tạo nút mới bằng đồ trên tay)
        if (click == ClickType.SHIFT_LEFT) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() == Material.AIR) {
                T.gui(p, "&cHãy cầm 1 vật phẩm trên tay chính để đổi icon / tạo nút mới!");
                return;
            }
            if (clicked == null) {
                NutMenu b = taoNutMoi(c, slot, hand.getType());
                T.gui(p, "&aĐã tạo nút &f" + b.id + " &atại ô &e" + slot + " &avới icon &e" + hand.getType().name() + "&a! Bấm &fShift+Phải &ađể chọn chức năng.");
            } else {
                clicked.material = hand.getType();
                luu();
                T.gui(p, "&aĐã đổi icon nút &f" + clicked.id + " &athành &e" + hand.getType().name() + "&a!");
            }
            moEditor(p, c.key);
            return;
        }

        // Chuột phải thường: Ẩn / Hiện nút
        if (click == ClickType.RIGHT) {
            if (clicked != null) {
                clicked.enabled = !clicked.enabled;
                luu();
                T.gui(p, "&eĐã " + (clicked.enabled ? "&aHIỆN" : "&cẨN") + " &enút &f" + clicked.id + " &e(ô " + clicked.slot + ").");
                moEditor(p, c.key);
            }
            return;
        }

        // Chuột trái thường: Chọn / Bỏ chọn / Đổi chỗ / Di chuyển
        if (selected == null) {
            if (clicked != null) {
                dangChon.put(p.getUniqueId(), c.key + "::" + clicked.id);
                T.gui(p, "&eĐã chọn nút &f" + clicked.id + " &e(ô " + clicked.slot + "). Bấm ô khác để đổi chỗ/di chuyển, hoặc &fShift+Phải &eđể chọn chức năng!");
                moEditor(p, c.key);
            } else {
                T.gui(p, "&7Ô trống &e" + slot + "&7! Bấm &fShift+Phải &7để tạo nút & chọn chức năng, hoặc &fShift+Trái &7bằng đồ trên tay.");
            }
            return;
        }
        if (clicked != null && clicked.id.equals(selected.id)) {
            dangChon.remove(p.getUniqueId());
            T.gui(p, "&7Đã bỏ chọn nút &f" + selected.id + "&7.");
            moEditor(p, c.key);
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
        moEditor(p, c.key);
    }

    // ==================== 3. GUI CHỌN CHỨC NĂNG (ACTION PICKER) ====================
    void moChonAction(Player p, String menuKey, String itemId) {
        CauHinhMenu c = menus.get(menuKey);
        if (c == null) { moDanhSachMenu(p); return; }
        NutMenu b = c.nut.get(itemId);
        if (b == null) { moEditor(p, menuKey); return; }

        Menu m = new Menu("&a&lCHỌN CHỨC NĂNG: &f" + b.id, 6);
        int slot = 0;
        for (ChucNang cn : DS_CHUC_NANG) {
            if (slot >= 36) break;
            boolean active = b.action != null && b.action.equalsIgnoreCase(cn.id);
            ItemStack item = Menu.o(cn.icon, (active ? "&a&l✔ " : "") + cn.ten,
                    "&8Action: &b" + cn.id,
                    cn.moTa,
                    active ? "&a► Đang sử dụng chức năng này" : "&eBấm để gán chức năng này!");
            if (active) {
                ItemMeta im = item.getItemMeta();
                im.addEnchant(Enchantment.DURABILITY, 1, true);
                im.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(im);
            }
            m.dat(slot++, item, t -> {
                b.action = cn.id;
                luu();
                T.gui(p, "&aĐã gán chức năng &b" + cn.id + " &acho nút &f" + b.id + " &atrong menu &e" + menuKey + "&a!");
                moEditor(p, menuKey);
            });
        }
        ItemStack kinh = Menu.o(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 36; i < 54; i++) m.dat(i, kinh, null);

        m.dat(45, Menu.o(Material.ARROW, "&7← Quay lại Editor", "&8Menu: &f" + menuKey), t -> moEditor(p, menuKey));
        m.dat(47, Menu.o(b.enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                b.enabled ? "&aĐang HIỆN nút này" : "&cĐang ẨN nút này",
                "&eBấm để đổi trạng thái ẩn/hiện"), t -> {
            b.enabled = !b.enabled;
            luu();
            moChonAction(p, menuKey, itemId);
        });
        m.dat(49, Menu.o(Material.TNT, "&c&lXóa Nút Này",
                "&8ID: &f" + b.id + " &8(ô " + b.slot + ")",
                "&cBấm để xóa khỏi menu " + menuKey), t -> {
            c.nut.remove(b.id);
            luu();
            T.gui(p, "&eĐã xóa nút &f" + b.id + " &ekhỏi menu &f" + menuKey + "&e.");
            moEditor(p, menuKey);
        });
        m.dat(51, Menu.o(Material.COMMAND_BLOCK, "&d&lLệnh Tùy Chỉnh (cmd / opcmd)",
                "&7Chạy lệnh bất kỳ khi bấm nút:",
                "&f/ttop menu " + menuKey + " action " + b.id + " cmd:<lệnh>",
                "&f/ttop menu " + menuKey + " action " + b.id + " opcmd:<lệnh>",
                "&eBấm để gửi cú pháp vào chat"), t -> {
            p.closeInventory();
            T.gui(p, "&eGán lệnh tùy chỉnh cho nút &f" + b.id + "&e:");
            p.sendMessage(T.c("  &f/ttop menu " + menuKey + " action " + b.id + " cmd:<lệnh>"));
            p.sendMessage(T.c("  &f/ttop menu " + menuKey + " action " + b.id + " opcmd:<lệnh>"));
            p.sendMessage(T.c("  &7(Hỗ trợ biến &f{player}&7)"));
        });
        m.dat(53, Menu.o(b.material, "&eĐổi icon = đồ trên tay",
                "&8Icon hiện tại: &f" + b.material.name(),
                "&7Cầm vật phẩm ở tay chính rồi bấm"), t -> {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() == Material.AIR) {
                T.gui(p, "&cHãy cầm 1 vật phẩm trên tay chính!");
            } else {
                b.material = hand.getType();
                luu();
                T.gui(p, "&aĐã đổi icon nút &f" + b.id + " &athành &e" + hand.getType().name() + "&a!");
                moChonAction(p, menuKey, itemId);
            }
        });
        p.openInventory(m.getInventory());
    }

    // ==================== 4. LỆNH TEXT /ttop menu ... ====================
    void xuLyLenh(Player p, CommandSender s, String[] a) {
        if (a.length == 1) {
            if (p == null) { lietKeMenu(s); return; }
            moDanhSachMenu(p);
            return;
        }
        String arg1 = a[1].toLowerCase(Locale.ROOT);
        if (arg1.equals("menus")) { lietKeMenu(s); return; }
        if (arg1.equals("reload")) { tai(); T.gui(s, "&aĐã tải lại menus.yml (" + menus.size() + " menu)."); return; }

        String menuKey;
        int idxSub;
        if (menus.containsKey(arg1)) {
            menuKey = arg1;
            idxSub = 2;
        } else if (SUB_CMDS.contains(arg1)) {
            menuKey = "menu-tong";
            idxSub = 1;
        } else {
            T.gui(s, "&cKhông tìm thấy menu: &f" + arg1 + "&c. Xem danh sách: &f/ttop menu menus");
            return;
        }

        CauHinhMenu c = menus.get(menuKey);
        String sub = a.length <= idxSub ? "edit" : a[idxSub].toLowerCase(Locale.ROOT);
        int maxSlot = c.rows * 9 - 1;
        String baseCmd = "/ttop menu " + menuKey;

        switch (sub) {
            case "edit", "gui" -> {
                if (p == null) { T.gui(s, "&cChỉ dùng trong game."); return; }
                dangChon.remove(p.getUniqueId());
                T.gui(p, "&e&l✎ Đang chỉnh sửa menu &f" + menuKey + "&e! &7(Trái: đổi chỗ | Phải: ẩn/hiện | Shift+Trái: đổi icon | Shift+Phải: Chọn chức năng)");
                moEditor(p, menuKey);
            }
            case "list" -> {
                T.gui(s, "&b&lDanh sách nút menu &f" + menuKey + " &7(" + c.rows + " hàng, " + c.nut.size() + " nút):");
                List<NutMenu> sorted = new ArrayList<>(c.nut.values());
                sorted.sort(Comparator.comparingInt(x -> x.slot));
                for (NutMenu b : sorted) {
                    s.sendMessage(T.c("  &e[" + String.format("%2d", b.slot) + "] " + (b.enabled ? "&a✔ " : "&c✘ ") + "&f" + b.id + " &8(" + b.material.name() + " → &b" + b.action + "&8)"));
                }
            }
            case "move" -> {
                if (a.length <= idxSub + 2) { T.gui(s, "&cDùng: &f" + baseCmd + " move <id> <slot 0-" + maxSlot + ">"); return; }
                NutMenu b = c.nut.get(a[idxSub + 1]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                int slot = Math.max(0, Math.min(maxSlot, Integer.parseInt(a[idxSub + 2])));
                NutMenu occ = timTheoSlot(c, slot);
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
                if (a.length <= idxSub + 2) { T.gui(s, "&cDùng: &f" + baseCmd + " swap <id1> <id2>"); return; }
                NutMenu b1 = c.nut.get(a[idxSub + 1]), b2 = c.nut.get(a[idxSub + 2]);
                if (b1 == null || b2 == null) { T.gui(s, "&cKhông tìm thấy ID nút."); return; }
                int t = b1.slot; b1.slot = b2.slot; b2.slot = t;
                luu();
                T.gui(s, "&aĐã đổi chỗ &f" + b1.id + " &a(ô " + b1.slot + ") ↔ &f" + b2.id + " &a(ô " + b2.slot + ").");
            }
            case "hide", "show" -> {
                if (a.length <= idxSub + 1) { T.gui(s, "&cDùng: &f" + baseCmd + " " + sub + " <id>"); return; }
                NutMenu b = c.nut.get(a[idxSub + 1]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                b.enabled = sub.equals("show");
                luu();
                T.gui(s, "&aĐã " + (b.enabled ? "HIỆN" : "ẨN") + " nút &f" + b.id + "&a.");
            }
            case "icon" -> {
                if (a.length <= idxSub + 2) { T.gui(s, "&cDùng: &f" + baseCmd + " icon <id> <MATERIAL>"); return; }
                NutMenu b = c.nut.get(a[idxSub + 1]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                Material m = docMat(a[idxSub + 2], null);
                if (m == null) { T.gui(s, "&cMaterial không hợp lệ: &f" + a[idxSub + 2]); return; }
                b.material = m;
                luu();
                T.gui(s, "&aĐã đổi icon &f" + b.id + " &athành &e" + m.name() + "&a.");
            }
            case "name" -> {
                if (a.length <= idxSub + 2) { T.gui(s, "&cDùng: &f" + baseCmd + " name <id> <tên mới>"); return; }
                NutMenu b = c.nut.get(a[idxSub + 1]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                b.name = String.join(" ", Arrays.copyOfRange(a, idxSub + 2, a.length));
                luu();
                T.gui(s, "&aĐã đổi tên &f" + b.id + " &athành: " + b.name);
            }
            case "action" -> {
                if (a.length <= idxSub + 2) { T.gui(s, "&cDùng: &f" + baseCmd + " action <id> <action|cmd:...|opcmd:...>"); return; }
                NutMenu b = c.nut.get(a[idxSub + 1]);
                if (b == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                b.action = String.join(" ", Arrays.copyOfRange(a, idxSub + 2, a.length));
                luu();
                T.gui(s, "&aĐã đổi chức năng &f" + b.id + " &athành &b" + b.action);
            }
            case "title" -> {
                if (a.length <= idxSub + 1) { T.gui(s, "&cDùng: &f" + baseCmd + " title <tiêu đề mới>"); return; }
                c.title = String.join(" ", Arrays.copyOfRange(a, idxSub + 1, a.length));
                luu();
                T.gui(s, "&aĐã đổi tiêu đề &f" + menuKey + " &athành: " + c.title);
            }
            case "rows" -> {
                if (a.length <= idxSub + 1) { T.gui(s, "&cDùng: &f" + baseCmd + " rows <3-6>"); return; }
                c.rows = Math.max(3, Math.min(6, Integer.parseInt(a[idxSub + 1])));
                luu();
                T.gui(s, "&aĐã chỉnh số hàng &f" + menuKey + " &athành &e" + c.rows + "&a.");
            }
            case "border" -> {
                if (a.length <= idxSub + 1) { T.gui(s, "&cDùng: &f" + baseCmd + " border <on|off|MATERIAL>"); return; }
                String v = a[idxSub + 1];
                if (v.equalsIgnoreCase("on")) c.fillBorder = true;
                else if (v.equalsIgnoreCase("off")) c.fillBorder = false;
                else {
                    Material m = docMat(v, null);
                    if (m == null) { T.gui(s, "&cMaterial không hợp lệ: &f" + v); return; }
                    c.borderMaterial = m;
                    c.fillBorder = true;
                }
                luu();
                T.gui(s, "&aĐã cập nhật viền &f" + menuKey + "&a: " + (c.fillBorder ? "&aBẬT &f(" + c.borderMaterial.name() + ")" : "&cTẮT"));
            }
            case "add" -> {
                if (a.length <= idxSub + 4) { T.gui(s, "&cDùng: &f" + baseCmd + " add <id> <slot> <MATERIAL> <action> [tên]"); return; }
                String id = a[idxSub + 1].toLowerCase(Locale.ROOT);
                int slot = Math.max(0, Math.min(maxSlot, Integer.parseInt(a[idxSub + 2])));
                Material m = docMat(a[idxSub + 3], Material.PAPER);
                String act = a[idxSub + 4];
                String ten = a.length > idxSub + 5 ? String.join(" ", Arrays.copyOfRange(a, idxSub + 5, a.length)) : "&f" + id;
                c.nut.put(id, new NutMenu(id, slot, m, ten, List.of(), act, true));
                luu();
                T.gui(s, "&aĐã thêm nút &f" + id + " &avào &e" + menuKey + " &atại ô &e" + slot + " &a(&b" + act + "&a).");
            }
            case "remove", "delete" -> {
                if (a.length <= idxSub + 1) { T.gui(s, "&cDùng: &f" + baseCmd + " remove <id>"); return; }
                if (c.nut.remove(a[idxSub + 1]) == null) { T.gui(s, "&cKhông thấy nút: &f" + a[idxSub + 1]); return; }
                luu();
                T.gui(s, "&aĐã xóa nút &f" + a[idxSub + 1] + " &akhỏi &e" + menuKey + "&a.");
            }
            case "reset" -> { reset(menuKey); T.gui(s, "&aĐã khôi phục menu &f" + menuKey + " &avề mặc định!"); }
            default -> {
                s.sendMessage(T.c("&c&l=== CHỈNH SỬA MENU (/ttop menu) ==="));
                s.sendMessage(T.c("&f/ttop menu &7- Mở GUI chọn menu cần chỉnh sửa (" + menus.size() + " menu)"));
                s.sendMessage(T.c("&f/ttop menu <tên_menu> &7- Mở GUI chỉnh sửa trực tiếp (Shift+Phải: Chọn CN)"));
                s.sendMessage(T.c("&f/ttop menu menus &7- Liệt kê tất cả mã menu"));
                s.sendMessage(T.c("&f/ttop menu <menu> list|move|swap|hide|show|icon|name|action|add|remove|title|rows|border|reset"));
                s.sendMessage(T.c("&f/ttop menu reload &7- Tải lại menus.yml"));
            }
        }
    }

    private void lietKeMenu(CommandSender s) {
        T.gui(s, "&b&lDanh sách menu hỗ trợ chỉnh sửa (" + menus.size() + "):");
        for (CauHinhMenu c : menus.values()) {
            s.sendMessage(T.c("  &e" + c.key + " &8— &f" + c.label + " &7(" + c.nut.size() + " nút" + (c.fullCustom ? ", toàn phần" : ", overlay") + ")"));
        }
    }

    Set<String> ids() { return ids("menu-tong"); }
    Set<String> ids(String menuKey) {
        CauHinhMenu c = menus.get(menuKey);
        return c == null ? Set.of() : c.nut.keySet();
    }
    Set<String> menuKeys() { return menus.keySet(); }
    List<String> actionIds() { return DS_CHUC_NANG.stream().map(ChucNang::id).toList(); }
}
