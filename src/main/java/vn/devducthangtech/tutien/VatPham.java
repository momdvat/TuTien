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
            false, "Linh thạch tinh khiết hạ phẩm (1)", "Bán cho hệ thống: 10,000 tiền game", "Hấp thu: +18 tu vi", "Chuột phải: hấp thu tu vi | Ngồi xổm: cất ví"),
    LINH_THACH_TRUNG(Material.PLAYER_HEAD, "&d&lTrung Phẩm Linh Thạch", "linh_thach_trung",
            "http://textures.minecraft.net/texture/c7a8d3f2e1b4a6c9d0e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a2b3c4",
            true, "Bằng 10 hạ phẩm linh thạch (100,000 tiền)", "Hấp thu: +180 tu vi", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),
    LINH_THACH_THUONG(Material.PLAYER_HEAD, "&5&lThượng Phẩm Linh Thạch", "linh_thach_thuong",
            "http://textures.minecraft.net/texture/3e7a9c1d5f2b4e6a8c0d2f4a6b8c0d2e4f6a8b0c2d4e6f8a0b2c4d6e8f0a2b4",
            true, "Bằng 10 trung phẩm / 100 hạ phẩm (1,000,000 tiền)", "Hấp thu: +1,800 tu vi", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),
    LINH_THACH_CUC(Material.PLAYER_HEAD, "&6&lCực Phẩm Linh Thạch", "linh_thach_cuc",
            "http://textures.minecraft.net/texture/8f1c3e5a7b9d0f2a4c6e8b0d2f4a6c8e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0",
            true, "Bằng 10 thượng phẩm / 1,000 hạ phẩm (10,000,000 tiền)", "Hấp thu: +18,000 tu vi", "Chuột phải: hấp thu | Ngồi xổm: cất ví"),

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
            "Nhận tu vi bằng 10 phút tu luyện cơ bản"),
    HOI_LINH_DAN(Material.LAPIS_LAZULI, "&bHồi Linh Đan", null, null, false,
            "Hồi 50% linh lực"),
    HOI_XUAN_DAN(Material.GHAST_TEAR, "&cHồi Xuân Đan", null, null, false,
            "Hồi 40% máu"),
    TAY_LINH_DAN(Material.DRAGON_BREATH, "&d&lTẩy Linh Đan", null, null, true,
            "Quay lại linh căn, có thể tốt hơn HOẶC tệ hơn"),
    TINH_TAM_DAN(Material.PRISMARINE_CRYSTALS, "&a&lTịnh Tâm Đan", null, null, true,
            "Phục chi khả địch đãng nghiệp lực 40 điểm", "Quy về thanh tĩnh"),
    TU_KHI_DAN(Material.SUGAR, "&aTụ Khí Đan", null, null, false,
            "Nhận tu vi bằng 3.5 phút tu luyện cơ bản", "Luyện tại /luyendan"),
    HO_TAM_DAN(Material.GOLD_NUGGET, "&6Hộ Tâm Đan", null, null, true,
            "Giảm 15% sát thương nhận vào trong 5 phút", "Không tác dụng với lôi kiếp"),
    THANH_TAM_DAN(Material.GLOW_INK_SAC, "&b&lThanh Tâm Đan", null, null, true,
            "Xóa hồi chiêu kỹ năng và pháp bảo, giảm 15 nghiệp lực", "Rút nửa thời gian chờ đột phá, độ kiếp", "Dùng lại sau 5 phút"),
    // v1.19.0
    THANH_THAN_DAN(Material.LIGHT_BLUE_DYE, "&b&lThanh Thần Đan", null, null, true,
            "Giải Bão Hòa Đan Điền khi ngồi thiền lâu", "Tăng 15% tốc độ hấp thu linh khí trong 10 phút"),
    NGU_HON_DAN(Material.FERMENTED_SPIDER_EYE, "&3&lNgũ Hồn Đan", null, null, true,
            "Nạp ngay 15 Hồn Lực cho Vạn Hồn Phiên đang cầm"),
    TA_DAN(Material.WITHER_ROSE, "&4&lTà Đan", null, null, true,
            "Đan luyện từ oán hồn: nhận tu vi bằng 12 phút tu luyện", "Phản phệ: tăng 20 nghiệp lực"),
    LINH_TRUNG_THUC(Material.GLOW_LICHEN, "&6Kim Tinh Thực", null, null, true,
            "Thức ăn của Phệ Kim Trùng: +25 Trùng Số, +15 Trùng ý", "Hồi phục Trùng Phân Thân đang hiện"),
    DON_QUANG_PHU(Material.MAP, "&b&lĐộn Quang Phù", null, null, true,
            "Dùng một lần: hóa độn quang lướt 18 ô về phía đang nhìn", "Luyện Khí cũng dùng được, không tốn linh lực"),
    TU_LINH_TRAN_BAN(Material.LODESTONE, "&a&lTụ Linh Trận Bàn", null, null, true,
            "Bày trận 30 phút: +25% nồng độ linh khí trong 50 ô", "Cả tổ đội ngồi thiền đều được hưởng"),
    BI_CANH_THAO_DUOC(Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, "&a&lLệnh Bài: Thảo Dược Cốc", null, null, true, "Mở bí cảnh Thảo Dược Cốc"),
    BI_CANH_CHIEN_TRUONG(Material.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, "&6&lLệnh Bài: Cổ Chiến Trường", null, null, true, "Mở bí cảnh Cổ Chiến Trường"),
    BI_CANH_HOA_DIEM(Material.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, "&c&lLệnh Bài: Hỏa Diễm Ma Quật", null, null, true, "Mở bí cảnh Hỏa Diễm Ma Quật"),
    BI_CANH_HON_UYEN(Material.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, "&5&lLệnh Bài: U Minh Hồn Uyên", null, null, true, "Mở bí cảnh U Minh Hồn Uyên"),
    BI_CANH_TIEN_PHU(Material.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, "&b&lLệnh Bài: Tiên Phủ Tàn Tích", null, null, true, "Mở bí cảnh Tiên Phủ Tàn Tích"),

    // v1.24.0: đan phương mở rộng, mỗi viên có thể mang phẩm chất (DanDuoc)
    TRUNG_HOI_XUAN_DAN(Material.PINK_DYE, "&cTrung Hồi Xuân Đan", null, null, false, "Hồi 60% máu"),
    DAI_HOI_XUAN_DAN(Material.MAGENTA_DYE, "&c&lĐại Hồi Xuân Đan", null, null, true, "Hồi 85% máu, xua độc và suy yếu"),
    TAI_SINH_DAN(Material.RABBIT_FOOT, "&a&lTái Sinh Đan", null, null, true, "Hồi 4% máu mỗi giây trong 20 giây"),
    HUYET_TINH_DAN(Material.RED_DYE, "&4&lHuyết Tinh Đan", null, null, true, "Hồi 50% máu, thêm 15% sát thương trong 60 giây", "Chính Đạo dùng tăng 6 nghiệp lực, Tà Đạo thì không"),
    HOAN_HON_DAN(Material.NETHER_STAR, "&6&lHoàn Hồn Đan", null, null, true, "Trong 10 phút, đòn kết liễu đầu tiên không giết được ngươi", "Sống lại với 40% máu"),
    BOI_NGUYEN_DAN(Material.GREEN_DYE, "&aBồi Nguyên Đan", null, null, false, "Nhận tu vi bằng 6 phút tu luyện"),
    NGUNG_DAN(Material.CYAN_DYE, "&3&lNgưng Đan", null, null, true, "Nhận tu vi bằng 18 phút tu luyện", "Từ Trúc Cơ"),
    THONG_THIEN_DAN(Material.PURPLE_DYE, "&5&lThông Thiên Đan", null, null, true, "Nhận tu vi bằng 40 phút tu luyện", "Từ Trúc Cơ"),
    KET_KIM_DAN(Material.GOLD_NUGGET, "&6&lKết Kim Đan", null, null, true, "Trúc Cơ: +10% tỉ lệ kết Kim Đan", "Dược lực giữ 60 phút"),
    KHANG_KIEP_DAN(Material.BLUE_DYE, "&9&lKháng Kiếp Đan", null, null, true, "Giảm 25% sát thương lôi kiếp trong 60 phút", "Cộng cùng Tị Lôi Đan"),
    PHA_CANH_DAN(Material.BLAZE_POWDER, "&e&lPhá Cảnh Đan", null, null, true, "Nhận ngay 15% tu vi của tầng hiện tại", "Đang ở bình cảnh: +8% tỉ lệ đột phá, độ kiếp trong 60 phút"),
    CUONG_BAO_DAN(Material.MAGMA_CREAM, "&c&lCuồng Bạo Đan", null, null, true, "Tăng 25% mọi sát thương trong 90 giây", "Đổi lại nhận thêm 10% sát thương"),
    KIM_THAN_DAN(Material.GOLD_INGOT, "&6&lKim Thân Đan", null, null, true, "Giảm 20% sát thương nhận trong 90 giây"),
    THAN_HANH_DAN(Material.SUGAR, "&f&lThần Hành Đan", null, null, true, "Đi nhanh và nhảy cao trong 120 giây"),
    PHA_GIAP_DAN(Material.FLINT, "&8&lPhá Giáp Đan", null, null, true, "Đòn đánh bỏ qua thêm 30% phòng ngự trong 90 giây"),
    KIEM_Y_DAN(Material.PRISMARINE_SHARD, "&b&lKiếm Ý Đan", null, null, true, "Tăng 20% uy lực pháp thuật, thần thông trong 90 giây"),
    HAP_HUYET_DAN(Material.BEETROOT, "&4&lHấp Huyết Đan", null, null, true, "Đòn đánh hút 8% máu trong 90 giây"),
    TAY_TUY_DAN(Material.WHITE_DYE, "&f&lTẩy Tủy Đan", null, null, true, "Hoàn toàn bộ điểm tiềm năng đã cộng để phân lại"),
    CAI_MENH_DAN(Material.DRAGON_BREATH, "&d&lCải Mệnh Đan", null, null, true, "Quay lại linh căn, chỉ nhận khi KHÔNG tệ hơn"),
    GIAI_DOC_DAN(Material.LIME_DYE, "&aGiải Độc Đan", null, null, false, "Giảm 60 đan độc, giải mọi độc tố"),
    TICH_COC_DAN(Material.WHEAT_SEEDS, "&eTị Cốc Đan", null, null, false, "No bụng ngay và không đói trong 60 phút"),
    // Linh dược
    HAT_LINH_DUOC(Material.MELON_SEEDS, "&aHạt Linh Dược", null, null, true, "Chuột phải lên đất cỏ hoặc cát để trồng vào Dược Viên", "Xem vườn: /duocvien"),
    DUOC_SU(Material.WOODEN_HOE, "&2&lDược Sừ", null, null, true, "Cầm khi hái linh dược để giữ nguyên năm tuổi", "35% được thêm hạt giống"),
    LIEM_NGOC(Material.GOLDEN_HOE, "&a&lLiềm Ngọc", null, null, true, "Giữ nguyên năm tuổi, luôn được hạt giống", "20% hái được hai gốc"),
    DAN_DUOC_LA_BAN(Material.COMPASS, "&b&lDẫn Dược La Bàn", null, null, true, "Chuột phải: dò linh dược từ 100 năm trong 160 ô", "Ngồi xổm + chuột phải: chỉ dò từ 1.000 năm"),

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
    TRUNG_NOAN(Material.TURTLE_EGG, "&6&lPhệ Kim Trùng Noãn", null, null, true,
            "Trứng Phệ Kim Trùng còn thoi thóp linh tính", "Đem tới Linh Trùng Sư: đổi kỳ thư, rèn Phệ Kim Trùng Thương"),
    U_HON_CHAU(Material.ECHO_SHARD, "&3&lU Hồn Châu", null, null, true,
            "Tinh hoa âm hồn ngưng tụ trăm năm", "Ma Đạo Ẩn Sĩ dùng nó luyện và nâng cấp Vạn Hồn Phiên"),
    // Vật liệu thô: 3 phần tinh luyện thành vật liệu rèn (chuột phải)
    HUYEN_THIET(Material.RAW_IRON, "&8Huyền Thiết", null, null, false, "Sắt đen nặng gấp ba sắt thường"),
    KIM_THIET(Material.RAW_COPPER, "&eKim Thiết", null, null, true, "Kim thiết sắc bén, dẫn lôi rất tốt"),
    XICH_DONG(Material.COPPER_INGOT, "&cXích Đồng", null, null, false, "Đồng đỏ thấm địa hỏa"),
    HOANG_TINH(Material.GLOWSTONE_DUST, "&eHoàng Tinh", null, null, false, "Tinh thể thổ hành ngưng tụ"),
    HAN_NGOC_TOAI_PHIEN(Material.PRISMARINE_CRYSTALS, "&bHàn Ngọc Toái Phiến", null, null, false, "Mảnh vỡ hàn ngọc, lạnh thấu xương"),
    GO_DAO_LINH(Material.CHERRY_SAPLING, "&dGỗ Đào Linh", null, null, false, "Gỗ đào trừ tà"),
    YEU_COT(Material.BONE, "&fYêu Cốt", null, null, false, "Xương yêu thú cấp thấp"),
    YEU_HUYET(Material.RED_DYE, "&cYêu Huyết", null, null, false, "Máu yêu thú còn ấm linh khí"),
    COT_CUNG(Material.BONE_MEAL, "&fCốt Cứng", null, null, false, "Xương rắn như thép"),
    HUYET_TINH(Material.REDSTONE, "&4Huyết Tinh", null, null, false, "Máu ngưng thành tinh thể"),
    GAN_YEU(Material.STRING, "&6Gân Yêu", null, null, false, "Gân dai, kéo không đứt"),
    DA_CUNG(Material.LEATHER, "&6Da Cứng", null, null, false, "Da dày chống đao kiếm"),
    TINH_COT(Material.QUARTZ, "&fTinh Cốt", null, null, true, "Xương trong như ngọc"),
    YEU_BI_THUONG_HANG(Material.PHANTOM_MEMBRANE, "&dYêu Bì Thượng Hạng", null, null, true, "Da yêu thú thượng hạng"),
    TINH_HUYET(Material.NETHERITE_SCRAP, "&4Tinh Huyết", null, null, true, "Giọt tinh huyết bản mệnh của đại yêu"),
    NOI_DAN_SO_KY(Material.CLAY_BALL, "&aNội Đan Sơ Kỳ", null, null, false, "Nội đan mới thành hình"),
    NOI_DAN_TRUNG_KY(Material.FIREWORK_STAR, "&bNội Đan Trung Kỳ", null, null, false, "Nội đan đã tròn"),
    NOI_DAN_HAU_KY(Material.ENDER_PEARL, "&dNội Đan Hậu Kỳ", null, null, true, "Nội đan sáng rực"),
    NOI_DAN_VIEN_MAN(Material.ENDER_EYE, "&6&lNội Đan Viên Mãn", null, null, true, "Nội đan viên mãn, linh lực cuồn cuộn"),

    CHU_SA(Material.REDSTONE, "&cChu Sa", null, null, false, "Bột đỏ dùng vẽ phù, thêm vào mỗi lần vẽ sẽ dễ ra phù bậc cao"),
    // v1.24.0: vật liệu theo hệ phái (DoHe)
    KIEM_COT(Material.BONE, "&b&lKiếm Cốt", null, null, true, "Xương của người cả đời ôm kiếm, gõ vào nghe tiếng thép"),
    KIEM_Y_TOAI_PHIEN(Material.PRISMARINE_SHARD, "&bKiếm Ý Toái Phiến", null, null, true, "Mảnh kiếm ý còn cứa được tay"),
    THANH_VAN_THIET(Material.IRON_INGOT, "&fThanh Vân Thiết", null, null, false, "Sắt rèn trong mây, nhẹ như gỗ"),
    CUONG_COT(Material.QUARTZ, "&6&lCương Cốt", null, null, true, "Xương rắn hơn thép, chặt chỉ tóe lửa"),
    HUYET_KHI_TINH_PHACH(Material.RED_DYE, "&cHuyết Khí Tinh Phách", null, null, true, "Khí huyết của thể tu ngưng thành châu"),
    MAN_HOANG_BI(Material.LEATHER, "&6Man Hoang Bì", null, null, false, "Da dày của loài thú thời hồng hoang"),
    DAO_VAN_NGOC(Material.EMERALD, "&3&lĐạo Vận Ngọc", null, null, true, "Trong ngọc có vân, nhìn lâu thấy như đang chảy"),
    PHU_VAN_LINH_THACH(Material.LAPIS_LAZULI, "&9Phù Văn Linh Thạch", null, null, false, "Đá khắc sẵn phù văn cổ"),
    THANH_TAM_THAO_PHACH(Material.GREEN_DYE, "&aThanh Tâm Thảo Phách", null, null, false, "Hồn cỏ thanh tâm, ngửi là hết tạp niệm"),
    BO_DE_TU(Material.COCOA_BEANS, "&eBồ Đề Tử", null, null, false, "Hạt bồ đề trăm lần tụng kinh"),
    XA_LOI_TOAI_PHIEN(Material.GLOWSTONE_DUST, "&6&lXá Lợi Toái Phiến", null, null, true, "Mảnh xá lợi, đặt trong tối vẫn sáng"),
    KIM_QUANG_TRO(Material.GUNPOWDER, "&eKim Quang Tro", null, null, false, "Tro hương trước tượng phật nghìn năm"),
    LOI_TINH(Material.AMETHYST_SHARD, "&d&lLôi Tinh", null, null, true, "Tia sét bị nhốt trong tinh thể"),
    LOI_VAN_DONG(Material.COPPER_INGOT, "&dLôi Văn Đồng", null, null, false, "Đồng bị sét đánh in thành vân"),
    LOI_KIEP_HOI(Material.GUNPOWDER, "&5Lôi Kiếp Hôi", null, null, false, "Tro còn lại sau một trận lôi kiếp"),
    DA_MAT_MA_TU(Material.RABBIT_HIDE, "&4&lDa Mặt Ma Tu", null, null, true, "Nhân bì, sờ vào vẫn thấy ấm"),
    MA_COT(Material.WITHER_SKELETON_SKULL, "&8&lMa Cốt", null, null, true, "Xương đen, đêm nghe tiếng nghiến răng"),
    U_HON_TINH(Material.ECHO_SHARD, "&5U Hồn Tinh", null, null, true, "Tinh thể kết từ u hồn"),
    MA_KHI_KET_TINH(Material.PURPLE_DYE, "&5Ma Khí Kết Tinh", null, null, false, "Ma khí đặc tới mức cầm được"),
    HUYET_TINH_THACH(Material.REDSTONE, "&4&lHuyết Tinh Thạch", null, null, true, "Đá đỏ, nắm chặt thì rỉ máu"),
    NGUNG_HUYET_DAN_PHACH(Material.NETHER_WART, "&4Ngưng Huyết Đan Phách", null, null, false, "Cặn đan luyện bằng máu"),
    HUYET_MA_NHA(Material.GHAST_TEAR, "&cHuyết Ma Nha", null, null, false, "Răng nanh của huyết ma"),
    OAN_HON_TOAI_PHIEN(Material.DISC_FRAGMENT_5, "&3&lOán Hồn Toái Phiến", null, null, true, "Mảnh oán hồn, áp tai nghe tiếng khóc"),
    BACH_COT_TINH(Material.BONE_BLOCK, "&f&lBạch Cốt Tinh", null, null, true, "Tinh túy của vạn bộ xương trắng"),
    QUY_HOA_HACH(Material.BLUE_DYE, "&3Quỷ Hỏa Hạch", null, null, false, "Lõi của đốm lửa ma, lạnh như băng"),
    U_ANH_THIET(Material.NETHERITE_SCRAP, "&8&lU Ảnh Thiết", null, null, true, "Sắt không có bóng"),
    TRUNG_XAC_VANG(Material.GOLD_NUGGET, "&6Trùng Xác Vàng", null, null, false, "Xác lột của Phệ Kim Trùng"),
    TU_KIM_DOC_TUYEN(Material.SPIDER_EYE, "&5Tử Kim Độc Tuyến", null, null, true, "Túi độc tím ánh kim"),
    YEU_DAN_NHI_GIAI(Material.SLIME_BALL, "&b&lYêu Đan Nhị Giai", null, null, true, "Nội đan của yêu thú Trúc Cơ"),
    HUYEN_TINH_THACH(Material.RAW_IRON, "&3&lHuyền Tinh Thạch", null, null, true, "Quặng tinh túy nằm sâu dưới địa mạch"),
    LINH_BI_NHI_GIAI(Material.RABBIT_HIDE, "&6&lLinh Bì Nhị Giai", null, null, true, "Da yêu thú Trúc Cơ, đao thường không rạch nổi"),
    HAN_NGOC_TINH(Material.PRISMARINE_CRYSTALS, "&b&lHàn Ngọc Tinh", null, null, true, "Lõi hàn ngọc vạn năm chưa tan"),

    // Phù phép nâng cấp trang bị
    PHU_NANG_CAP(Material.ENCHANTED_BOOK, "&e&lPhù Nâng Cấp", null, null, true,
            "Bùa chú cường hóa trang bị Luyện Khí (+0 → +10)", "Dùng tại /nangcap hoặc NPC Luyện Khí Sư"),
    PHU_BAO_HO(Material.TOTEM_OF_UNDYING, "&b&lPhù Bảo Hộ", null, null, true,
            "Ngăn trang bị rớt cấp khi cường hóa thất bại", "Tự động kích hoạt trong /nangcap"),

    // Linh thảo (luyện đan)
    LINH_THAO(Material.FERN, "&aLinh Thảo", null, null, false,
            "Cỏ cây nhiễm linh khí, nguyên liệu luyện đan cơ bản", "Mọc hoang khắp nơi, càng lâu năm càng quý"),
    HUYET_SAM(Material.NETHER_WART, "&cHuyết Sâm", null, null, false,
            "Rễ sâm đỏ như máu, bổ khí huyết"),
    BANG_TAM_LIEN(Material.BLUE_ORCHID, "&bBăng Tâm Liên", null, null, false,
            "Sen lạnh thanh tâm, dưỡng linh lực"),
    TU_DUONG_HOA(Material.SUNFLOWER, "&eTử Dương Hoa", null, null, true,
            "Hoa hấp thu tinh hoa thái dương, khá hiếm"),
    THANH_LINH_CHI(Material.RED_MUSHROOM, "&2Thanh Linh Chi", null, null, false, "Linh chi xanh dưới tán rừng già, bồi nguyên cố bản"),
    U_MINH_THAO(Material.CRIMSON_ROOTS, "&5U Minh Thảo", null, null, true, "Cỏ hút âm khí mà lớn, dược tính âm hàn"),
    TUYET_LIEN(Material.LILY_OF_THE_VALLEY, "&f&lThiên Sơn Tuyết Liên", null, null, true, "Hoa sen nở trên đỉnh tuyết, giải bách độc"),
    HOA_LONG_THAO(Material.TORCHFLOWER, "&c&lHỏa Long Thảo", null, null, true, "Cỏ mọc cạnh địa hỏa, nhai vào như nuốt than"),
    HAI_LINH_THAO(Material.SEAGRASS, "&9Hải Linh Thảo", null, null, false, "Rong linh ven sông biển, dưỡng kinh mạch"),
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
        for (String s : nguon()) l.add(T.c(s));
        for (String s : DoHe.moTa(this)) l.add(T.c(s));
        var tl = tinhLuyen(); if (tl != null) l.add(T.c("&eChuột phải: &7tinh luyện 3 phần thành " + tl.getValue() + " " + tl.getKey().ten));
        if (laLinhThach()) { l.add(T.c("&8Nguồn: &7quặng kim cương tự nhiên, bí cảnh, nhiệm vụ tuần")); l.add(T.c("&8✦ Vật phẩm định danh Tu Tiên")); }
        m.setLore(l);
        if (phatSang) {
            Enchantment glow = org.bukkit.Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
            if (glow != null) m.addEnchant(glow, 1, true);
            m.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, name()); DoHe.gan(this, m);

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

    /** Tạo lại vật phẩm theo mẫu mới nhưng giữ phẩm chất đan, năm tuổi linh dược và giống hạt đã ghi trên món cũ. */
    ItemStack taoGiu(ItemStack cu) {
        if (laDan()) return DanDuoc.tao(this, DanDuoc.pham(cu), cu.getAmount());
        if (laLinhThao()) return LinhDuoc.tao(this, LinhDuoc.nien(cu), cu.getAmount());
        if (this == HAT_LINH_DUOC) return LinhDuoc.hat(LinhDuoc.giong(cu), cu.getAmount());
        return tao(cu.getAmount());
    }
    boolean laDan() { return ordinal() < LINH_BI.ordinal() && name().endsWith("_DAN"); }
    boolean laLinhThach() { return ordinal() <= 3; }
    boolean laVatLieu() { return ordinal() >= LINH_BI.ordinal(); }
    boolean laLinhThao() { return ordinal() >= LINH_THAO.ordinal() && ordinal() <= THIEN_LINH_QUA.ordinal(); }
    boolean laNgoc() { return ordinal() >= NGOC_HOA.ordinal(); }
    /** Vật liệu thô tinh luyện được: 3 phần thô ra bao nhiêu phần nào; null nếu không phải vật liệu thô. */
    Map.Entry<VatPham, Integer> tinhLuyen() {
        return switch (this) {
            case HUYEN_THIET -> Map.entry(TINH_THIET, 2);
            case KIM_THIET -> Map.entry(TINH_THIET, 2);
            case XICH_DONG -> Map.entry(TINH_THIET, 1);
            case HOANG_TINH -> Map.entry(HUYEN_NGOC, 1);
            case HAN_NGOC_TOAI_PHIEN -> Map.entry(HUYEN_NGOC, 1);
            case GO_DAO_LINH -> Map.entry(MOC_LINH, 1);
            case YEU_COT -> Map.entry(LINH_BI, 1);
            case YEU_HUYET -> Map.entry(YEU_DAN_SO, 1);
            case COT_CUNG -> Map.entry(TINH_THIET, 1);
            case HUYET_TINH -> Map.entry(YEU_DAN_SO, 2);
            case GAN_YEU -> Map.entry(LINH_BI, 1);
            case DA_CUNG -> Map.entry(LINH_BI, 2);
            case TINH_COT -> Map.entry(HUYEN_NGOC, 1);
            case YEU_BI_THUONG_HANG -> Map.entry(LINH_BI, 4);
            case TINH_HUYET -> Map.entry(HON_THACH, 1);
            case NOI_DAN_SO_KY -> Map.entry(YEU_DAN_SO, 1);
            case NOI_DAN_TRUNG_KY -> Map.entry(YEU_DAN_SO, 3);
            case NOI_DAN_HAU_KY -> Map.entry(HUYEN_NGOC, 2);
            case NOI_DAN_VIEN_MAN -> Map.entry(HON_THACH, 2);
            default -> null;
        };
    }
    boolean laLenhBai() { return name().startsWith("BI_CANH_"); }

    private static String[] vl(String pham, String noi) { return new String[]{"&8Tầng phẩm: &f" + pham, "&8Rơi tốt nhất: &7" + noi}; }
    private static String[] tu(String noi) { return new String[]{"&8Nguồn: &7" + noi}; }
    /** Tầng phẩm và nơi kiếm tốt nhất, ghi thẳng lên vật phẩm để người chơi khỏi đoán. */
    private String[] nguon() {
        return switch (this) {
            case LINH_BI -> vl("Sơ kỳ", "đồng bằng, rừng thường (Thi Quỷ, Hắc Lang)");
            case YEU_DAN_SO -> vl("Sơ kỳ", "đầm lầy, rừng rậm (Độc Nê Yêu)");
            case TINH_THIET -> vl("Trung kỳ", "đào quặng, Cổ Chiến Trường");
            case MOC_LINH -> vl("Trung kỳ", "chặt gỗ, Thảo Dược Cốc");
            case HUYEN_NGOC -> vl("Hậu kỳ", "núi tuyết, đại dương sâu, The End");
            case HON_THACH -> vl("Viên mãn", "hang sâu, Nether, U Minh Hồn Uyên");
            case TRUNG_NOAN -> vl("Hậu kỳ", "Cổ Chiến Trường 12%, Thảo Dược Cốc 4%");
            case U_HON_CHAU -> vl("Viên mãn", "U Minh Hồn Uyên 35%, Nether, tán tu ma đạo");
            case HUYEN_THIET -> vl("Trung kỳ", "quặng sắt, Cổ Chiến Trường, Sơn Thạch Khôi Lỗi");
            case KIM_THIET -> vl("Hậu kỳ", "quặng vàng, Dạ Xoa Lôi Ưng");
            case XICH_DONG -> vl("Sơ kỳ", "quặng đồng, Cốt Xạ Sa Mạc");
            case HOANG_TINH -> vl("Trung kỳ", "quặng vàng, Sa Mạc Thi Quỷ");
            case HAN_NGOC_TOAI_PHIEN -> vl("Trung kỳ", "quặng lapis, núi tuyết, đại dương sâu");
            case GO_DAO_LINH -> vl("Sơ kỳ", "chặt anh đào và sồi");
            case YEU_COT -> vl("Sơ kỳ", "đồng bằng, rừng thường");
            case YEU_HUYET -> vl("Sơ kỳ", "yêu thú Sơ kỳ khắp nơi");
            case COT_CUNG -> vl("Trung kỳ", "hang sâu, sa mạc (loài cốt binh)");
            case HUYET_TINH -> vl("Trung kỳ", "Hắc Lang, Dung Nham Ma");
            case GAN_YEU -> vl("Trung kỳ", "đầm lầy, hang sâu (loài nhện)");
            case DA_CUNG -> vl("Trung kỳ", "sa mạc, đầm lầy");
            case TINH_COT -> vl("Hậu kỳ", "núi tuyết (Hàn Tuyết Ác Tu)");
            case YEU_BI_THUONG_HANG -> vl("Hậu kỳ", "yêu thú Hậu kỳ");
            case TINH_HUYET -> vl("Viên mãn", "boss và Yêu Vương");
            case NOI_DAN_SO_KY -> vl("Sơ kỳ", "yêu thú Luyện Khí 1-3");
            case NOI_DAN_TRUNG_KY -> vl("Trung kỳ", "yêu thú Luyện Khí 4-6");
            case NOI_DAN_HAU_KY -> vl("Hậu kỳ", "yêu thú Luyện Khí 7-9");
            case NOI_DAN_VIEN_MAN -> vl("Viên mãn", "yêu thú từ Trúc Cơ, boss");
            case CHU_SA -> tu("Lý Hàn, đào quặng đá đỏ");
            case HAT_LINH_DUOC -> tu("hái linh dược bằng Dược Sừ, Liềm Ngọc"); case DUOC_SU, LIEM_NGOC, DAN_DUOC_LA_BAN -> tu("/duocvien");
            case THANH_LINH_CHI -> tu("rừng, đồng cỏ"); case U_MINH_THAO -> tu("đầm lầy, rừng tối, Crimson"); case TUYET_LIEN -> tu("núi cao, băng tuyết"); case HOA_LONG_THAO -> tu("sa mạc, badlands, savanna"); case HAI_LINH_THAO -> tu("bờ sông, đáy biển");
            case LINH_THAO -> tu("đồng bằng, rừng sồi và bạch dương");
            case HUYET_SAM -> tu("đầm lầy, rừng tối, rừng Crimson");
            case BANG_TAM_LIEN -> tu("vùng băng tuyết, đỉnh núi tuyết, hồ lạnh");
            case TU_DUONG_HOA -> tu("savanna, sa mạc, núi cao Y từ 120");
            case THIEN_LINH_QUA -> tu("Lush Caves, Cherry Grove, Thảo Dược Cốc 18%");
            case NGOC_HOA -> tu("quái Nether, Hỏa Diễm Ma Quật 25%");
            case NGOC_THO -> tu("sa mạc, badlands, Sơn Thạch Khôi Lỗi");
            case NGOC_MOC -> tu("đầm lầy, rừng rậm");
            case NGOC_THUY -> tu("núi tuyết, đại dương");
            case NGOC_KIM -> tu("quặng quý, hang sâu, /phabao");
            case PHU_NANG_CAP, PHU_BAO_HO -> tu("hang sâu, quái hậu kỳ và boss");
            case THANH_THAN_DAN -> tu("/tushop, /luyendan");
            case NGU_HON_DAN -> tu("U Minh Hồn Uyên 30%, Ma Đạo Ẩn Sĩ");
            case TA_DAN -> tu("tán tu ma đạo, Ma Đạo Ẩn Sĩ");
            case LINH_TRUNG_THUC -> tu("Linh Trùng Sư");
            case DON_QUANG_PHU -> tu("Địa Mạch Trưởng Lão, bí cảnh");
            case TU_LINH_TRAN_BAN -> tu("Địa Mạch Trưởng Lão");
            case BI_CANH_THAO_DUOC -> new String[]{"&8Cảnh giới: &aLuyện Khí", "&8Nguồn: &7Bí Cảnh Sứ Giả, yêu thú hậu kỳ", "&eChuột phải để mở"};
            case BI_CANH_CHIEN_TRUONG -> new String[]{"&8Cảnh giới: &aLuyện Khí 5 &8đến &bTrúc Cơ 5", "&8Nguồn: &7Bí Cảnh Sứ Giả, boss Thảo Dược Cốc", "&eChuột phải để mở"};
            case BI_CANH_HOA_DIEM -> new String[]{"&8Cảnh giới: &bTrúc Cơ", "&8Nguồn: &7Bí Cảnh Sứ Giả, boss Cổ Chiến Trường", "&eChuột phải để mở"};
            case BI_CANH_HON_UYEN -> new String[]{"&8Cảnh giới: &bTrúc Cơ 4 &8đến &6Kim Đan 5", "&8Nguồn: &7Bí Cảnh Sứ Giả, boss Hỏa Diễm Ma Quật", "&eChuột phải để mở"};
            case BI_CANH_TIEN_PHU -> new String[]{"&8Cảnh giới: &6Kim Đan &8đến &dNguyên Anh", "&8Nguồn: &7Bí Cảnh Sứ Giả, boss U Minh Hồn Uyên", "&eChuột phải để mở"};
            default -> new String[0];
        };
    }

    /** Viết lại mô tả cho đồ phát hành từ bản trước, nếu không đồ cũ và đồ mới không xếp chồng được với nhau. */
    static void capNhatTui(org.bukkit.inventory.Inventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i); VatPham v = cua(it);
            if (v == null) continue;
            ItemStack moi = v.taoGiu(it);
            if (!it.isSimilar(moi)) inv.setItem(i, moi);
        }
    }

    /** Giá trị quy ra hạ phẩm, 0 nếu không phải linh thạch. Hệ số 1:10 (Hạ=1, Trung=10, Thượng=100, Cực=1000). */
    long haPham() { return ordinal() > 3 ? 0 : (long) Math.pow(10, ordinal()); }
    String pham() { return name().substring("LINH_THACH_".length()); }
}
