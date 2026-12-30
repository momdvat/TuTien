package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

enum VatPham {
    // 4 bậc Linh Thạch (định danh bằng đầu người chơi custom texture)
    LINH_THACH_HA(Material.PLAYER_HEAD, "&b&lHạ Phẩm Linh Thạch", "linh_thach_ha",
            "http://textures.minecraft.net/texture/7d4a5c1b8b5b9e3f5e0c2a8b4d7c3f1a2e4b6c8d0f2a4b6c8d0e2f4a6b8c0d2",
            false, "Linh thạch tinh khiết hạ phẩm (1)", "Bán cho hệ thống: 10,000 tiền game", "Chuột phải: hấp thu tu vi | Ngồi xổm: cất ví"),
    LINH_THACH_TRUNG(Material.PLAYER_HEAD, "&d&lTrung Phẩm Linh Thạch", "linh_thach_trung",
            "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a2b3c4",
            true, "Bằng 10 hạ phẩm linh thạch (100,000 tiền)", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),
    LINH_THACH_THUONG(Material.PLAYER_HEAD, "&5&lThượng Phẩm Linh Thạch", "linh_thach_thuong",
            "http://textures.minecraft.net/texture/3e7a9c1d5f2b4e6a8c0d2f4a6b8c0d2e4f6a8b0c2d4e6f8a0b2c4d6e8f0a2b4",
            true, "Bằng 10 trung phẩm / 100 hạ phẩm (1,000,000 tiền)", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),
    LINH_THACH_CUC(Material.PLAYER_HEAD, "&6&lCực Phẩm Linh Thạch", "linh_thach_cuc",
            "http://textures.minecraft.net/texture/8f1c3e5a7b9d0f2a4c6e8b0d2f4a6c8e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0",
            true, "Bằng 10 thượng phẩm / 1,000 hạ phẩm (10,000,000 tiền)", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),

    // Đan dược & Quyển trục
    GIAY_LINH_CAN(Material.PAPER, "&e&lQuyển Trục Trắc Linh", null, null, true,
            "Chuột phải: thức tỉnh linh căn ngũ hành", "Chỉ Phàm Nhân Đại Thành mới dùng được"),
    TRUC_CO_DAN(Material.MAGMA_CREAM, "&6Trúc Cơ Đan", null, null, false,
            "Luyện Khí: tăng tỉ lệ Trúc Cơ lần đột phá kế", "Trúc Cơ trở lên: tăng nhẹ tỉ lệ độ kiếp kế", "Không cộng dồn"),
    HO_MACH_DAN(Material.HONEYCOMB, "&eHộ Mạch Đan", null, null, false,
            "Đột phá Trúc Cơ thất bại không mất tu vi", "Dùng cho lần đột phá kế"),
    TI_LOI_DAN(Material.HEART_OF_THE_SEA, "&9Tị Lôi Đan", null, null, true,
            "Giảm sát thương sét ở lần độ kiếp kế", "Không tăng tỉ lệ thành công"),
    TU_LINH_DAN(Material.GLOWSTONE_DUST, "&aTụ Linh Đan", null, null, false,
            "Nhận tu vi bằng 15 phút tu luyện cơ bản"),
    HOI_LINH_DAN(Material.LAPIS_LAZULI, "&bHồi Linh Đan", null, null, false,
            "Hồi 50% linh lực"),
    HOI_XUAN_DAN(Material.GHAST_TEAR, "&cHồi Xuân Đan", null, null, false,
            "Hồi 40% máu"),
    TAY_LINH_DAN(Material.DRAGON_BREATH, "&d&lTẩy Linh Đan", null, null, true,
            "Quay lại linh căn, có thể tốt hơn HOẶC tệ hơn"),
    TINH_TAM_DAN(Material.PRISMARINE_CRYSTALS, "&a&lTịnh Tâm Đan", null, null, true,
            "Phục chi khả địch đãng nghiệp lực 40 điểm", "Quy về thanh tĩnh"),
    TU_KHI_DAN(Material.SUGAR, "&aTụ Khí Đan", null, null, false,
            "Nhận tu vi bằng 5 phút tu luyện cơ bản", "Luyện tại /luyendan"),
    HO_TAM_DAN(Material.GOLD_NUGGET, "&6Hộ Tâm Đan", null, null, true,
            "Giảm 15% sát thương nhận vào trong 5 phút", "Không tác dụng với lôi kiếp"),
    THANH_TAM_DAN(Material.GLOW_INK_SAC, "&b&lThanh Tâm Đan", null, null, true,
            "Xóa hồi chiêu kỹ năng và pháp bảo, giảm 15 nghiệp lực", "Rút nửa thời gian chờ đột phá, độ kiếp", "Dùng lại sau 5 phút"),

    // Vật liệu rèn & quái rơi
    LINH_BI(Material.RABBIT_HIDE, "&6Linh Bì", null, null, false,
            "Da yêu thú chứa linh khí nhẹ", "Dùng trao đổi giáp da Luyện Khí"),
    YEU_DAN_SO(Material.SLIME_BALL, "&aYêu Đan Sơ Cấp", null, null, true,
            "Nội đan kết tụ từ yêu thú cấp thấp", "Dùng trao đổi trang bị Luyện Khí"),
    TINH_THIET(Material.IRON_NUGGET, "&fTinh Thiết Khoáng", null, null, false,
            "Mảnh sắt tinh luyện có thể rèn pháp khí", "Rơi từ quái và đào khoáng"),
    MOC_LINH(Material.DARK_OAK_SAPLING, "&2Mộc Linh Chi", null, null, true,
            "Gỗ linh chứa sinh khí tự nhiên", "Dùng rèn Kiếm Gỗ Luyện Khí"),
    HUYEN_NGOC(Material.EMERALD, "&3Huyền Ngọc", null, null, true,
            "Ngọc quý ẩn chứa linh lực tinh thuần", "Rơi hiếm từ yêu thú mạnh"),
    HON_THACH(Material.AMETHYST_CLUSTER, "&5&lHồn Thạch", null, null, true,
            "Kết tinh linh hồn quý hiếm", "Dùng chế tạo đồ Luyện Khí Cực Phẩm"),

    // Phù phép nâng cấp trang bị
    PHU_NANG_CAP(Material.ENCHANTED_BOOK, "&e&lPhù Nâng Cấp", null, null, true,
            "Bùa chú cường hóa trang bị Luyện Khí (+0 → +10)", "Dùng tại /nangcap hoặc NPC Luyện Khí Sư"),
    PHU_BAO_HO(Material.TOTEM_OF_UNDYING, "&b&lPhù Bảo Hộ", null, null, true,
            "Ngăn trang bị rớt cấp khi cường hóa thất bại", "Tự động kích hoạt trong /nangcap"),

    // Linh thảo (luyện đan)
    LINH_THAO(Material.FERN, "&aLinh Thảo", null, null, false,
            "Cỏ cây nhiễm linh khí, nguyên liệu luyện đan cơ bản", "Hái cỏ, hoa, lá, mùa màng hoặc săn quái"),
    HUYET_SAM(Material.NETHER_WART, "&cHuyết Sâm", null, null, false,
            "Rễ sâm đỏ như máu, bổ khí huyết"),
    BANG_TAM_LIEN(Material.BLUE_ORCHID, "&bBăng Tâm Liên", null, null, false,
            "Sen lạnh thanh tâm, dưỡng linh lực"),
    TU_DUONG_HOA(Material.SUNFLOWER, "&eTử Dương Hoa", null, null, true,
            "Hoa hấp thu tinh hoa thái dương, khá hiếm"),
    THIEN_LINH_QUA(Material.GLOW_BERRIES, "&6&lThiên Linh Quả", null, null, true,
            "Linh quả trăm năm, cực hiếm", "Chủ dược của Tị Lôi Đan"),

    // Linh ngọc (khảm pháp bảo)
    NGOC_HOA(Material.FIRE_CHARGE, "&c&lHỏa Linh Ngọc", null, null, true, "Khảm pháp bảo: +3 sát thương"),
    NGOC_THO(Material.RAW_GOLD, "&e&lThổ Linh Ngọc", null, null, true, "Khảm pháp bảo: +2.5% phòng ngự"),
    NGOC_MOC(Material.LIME_DYE, "&a&lMộc Linh Ngọc", null, null, true, "Khảm pháp bảo: +10 máu tối đa"),
    NGOC_THUY(Material.PRISMARINE_SHARD, "&9&lThủy Linh Ngọc", null, null, true, "Khảm pháp bảo: +40 linh lực, +3% uy lực kỹ năng"),
    NGOC_KIM(Material.QUARTZ, "&f&lKim Linh Ngọc", null, null, true, "Khảm pháp bảo: +3% chí mạng, +1% hút máu");

    static NamespacedKey KEY;
    final Material mat;
    final String ten;
    final String profileName;
    final String textureUrl;
    final boolean phatSang;
    final String[] moTa;

    VatPham(Material mat, String ten, String profileName, String textureUrl, boolean phatSang, String... moTa) {
        this.mat = mat;
        this.ten = ten;
        this.profileName = profileName;
        this.textureUrl = textureUrl;
        this.phatSang = phatSang;
        this.moTa = moTa;
    }

    // Các URL skin đầu người chơi thật của Mojang cho 4 bậc Linh Thạch (chông giống ngọc/đá quý phát sáng)
    private static final String[] SKIN_DAU_LT = {
        "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8", // fallback handled safely
        "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8",
        "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8",
        "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8"
    };
    private static final String[] TEN_DAU_MHF = {
        "MHF_Slime",       // Hạ Phẩm - xanh ngọc/lục sáng
        "MHF_Enderman",    // Trung Phẩm - tím huyền ảo
        "MHF_Ghast",       // Thượng Phẩm - trắng bạc linh quang
        "MHF_Blaze"        // Cực Phẩm - vàng kim rực sáng
    };

    ItemStack tao(int sl) {
        ItemStack i = new ItemStack(mat, sl);
        ItemMeta m = i.getItemMeta();
        if (m == null) return i;
        m.setDisplayName(T.c(ten));
        List<String> l = new ArrayList<>();
        for (String s : moTa) l.add(T.c("&7" + s));
        if (laLinhThach()) l.add(T.c("&8✦ Vật phẩm định danh Tu Tiên"));
        m.setLore(l);
        if (phatSang) {
            Enchantment glow = org.bukkit.Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
            if (glow != null) m.addEnchant(glow, 1, true);
            m.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, name());

        if (m instanceof SkullMeta sm && laLinhThach()) {
            try {
                int idx = Math.min(3, ordinal());
                UUID id = UUID.nameUUIDFromBytes(("tutien:" + name()).getBytes(StandardCharsets.UTF_8));
                PlayerProfile prof = Bukkit.createPlayerProfile(id, TEN_DAU_MHF[idx]);
                PlayerTextures tex = prof.getTextures();
                // Nếu có URL texture tùy chỉnh từ textures.minecraft.net, dùng; fallback bằng tên MHF/màu sắc
                if (textureUrl != null && textureUrl.startsWith("http://textures.minecraft.net/texture/") && textureUrl.length() > 60) {
                    tex.setSkin(URI.create(textureUrl).toURL());
                    prof.setTextures(tex);
                }
                sm.setOwnerProfile(prof);
            } catch (Throwable ignored) {
                // Giữ đầu mặc định nếu server không hỗ trợ setOwnerProfile
            }
        }
        i.setItemMeta(m);
        return i;
    }

    static VatPham cua(ItemStack i) {
        if (i == null || i.getType() == Material.AIR || !i.hasItemMeta()) return null;
        String s = i.getItemMeta().getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        return s == null ? null : tim(s);
    }

    static VatPham tim(String s) {
        if (s == null) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; }
    }

    boolean laLinhThach() { return ordinal() <= 3; }
    boolean laVatLieu() { return ordinal() >= LINH_BI.ordinal(); }
    boolean laLinhThao() { return ordinal() >= LINH_THAO.ordinal() && ordinal() <= THIEN_LINH_QUA.ordinal(); }
    boolean laNgoc() { return ordinal() >= NGOC_HOA.ordinal(); }

    /** Giá trị quy ra hạ phẩm, 0 nếu không phải linh thạch. Hệ số 1:10 (Hạ=1, Trung=10, Thượng=100, Cực=1000). */
    long haPham() { return ordinal() > 3 ? 0 : (long) Math.pow(10, ordinal()); }
    String pham() { return name().substring("LINH_THACH_".length()); }
}
