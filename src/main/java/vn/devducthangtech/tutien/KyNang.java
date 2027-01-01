package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

enum KyNang {
    LANG_BA("Lăng Ba Vi Bộ", "Thân pháp tuyệt kỹ lướt nhanh, phàm nhân có thể dùng (0 linh lực)", Material.SUGAR, 0, 0, 0, 6, 0),
    HOA_CAU("Hỏa Cầu Thuật", "Bắn hỏa cầu thiêu đốt 1 mục tiêu", Material.FIRE_CHARGE, 1, 1, 16, 4, 8),
    NGU_KHI("Tốc Hành Ngự Phong", "Bay nhanh dần theo cảnh giới | Luyện Khí: tối đa 30% LL mỗi lần", Material.ELYTRA, 1, 1, 22, 12, 0),
    NGU_PHONG("Ngự Phong Thuật", "Lướt gió tốc hành về phía trước", Material.FEATHER, 1, 3, 18, 6, 0),
    HOI_XUAN("Hồi Xuân Thuật", "Hồi % máu tối đa", Material.GLISTERING_MELON_SLICE, 1, 5, 22, 15, 0),
    KIM_CANG("Kim Cang Hộ Thể", "Giảm sát thương nhận vào theo cảnh giới (25-90 giây)", Material.SHIELD, 1, 7, 24, 25, 0),
    NGU_KIEM("Ngự Kiếm Thuật", "Phi kiếm xuyên mục tiêu rồi đạp kiếm phi hành (bay được từ Trúc Cơ, /ngukiem)", Material.DIAMOND_SWORD, 1, 8, 50, 0, 14),
    LOI_DINH("Dương Lôi", "Sét đánh cả vùng đang nhìn, sát thương cao (tối đa 30% LL ở Luyện Khí)", Material.LIGHTNING_ROD, 1, 1, 24, 0, 22),
    HO_PHONG_HOAN_VU("Hô Phong Hoán Vũ", "Công tắc: gọi mưa (20s đầu -10 LL/s, sau 20s -22 LL/s). Ấn lần 2 để hủy.", Material.WATER_BUCKET, 1, 1, 20, 0, 0),
    THUY_LONG_QUAN("Thủy Long Quấn", "Chỉ Luyện Khí | Cần Hô Phong Hoán Vũ trước: gom thủy 100 khối đập cột nước từ trời!", Material.HEART_OF_THE_SEA, 1, 1, 26, 0, 38),
    TU_BAO("Tự Bạo", "Kỹ năng có sẵn không cần thức tỉnh: dẫn bạo toàn thân, bán kính & sát thương 300% tùy tu vi!", Material.TNT, 0, 0, 0, 0, 0),

    // === Ngũ Hành Pháp Thuật (Kim - Mộc - Thủy - Hỏa - Thổ) ===
    KIM_QUANG_KIEM("Kim Quang Kiếm Khí", "[Kim] Phóng 3 luồng kiếm khí vàng xuyên giáp mục tiêu", Material.GOLD_INGOT, 1, 1, 14, 0, 14),
    CANH_KIM_TRAM("Canh Kim Trảm", "[Kim] Chém chữ thập canh kim phá khiên, bạo kích cao", Material.GOLDEN_AXE, 1, 4, 20, 0, 22),
    MOC_DANG_TRIEU("Mộc Đằng Triền", "[Mộc] Dây leo linh mộc trói chân, đầu độc & hút nhẹ sinh khí", Material.VINE, 1, 1, 14, 0, 11),
    THANH_MOC_HOI_SINH("Thanh Mộc Hồi Sinh", "[Mộc] Trận đồ thanh mộc hồi máu theo nhịp 10s & thanh tẩy", Material.OAK_SAPLING, 1, 5, 22, 0, 0),
    BANG_TRUI_THUAT("Băng Trùy Thuật", "[Thủy] Phóng 5 mũi băng trùy tỏa hình quạt gây chậm sâu", Material.PACKED_ICE, 1, 2, 16, 0, 16),
    THUY_MAC_HO_THAN("Thủy Mạc Hộ Thân", "[Thủy] Màn nước xoáy giảm 40% sát thương & đẩy địch, giữ 25-90 giây", Material.PRISMARINE_CRYSTALS, 1, 4, 20, 0, 0),
    HOA_XA_VU("Hỏa Xà Vũ", "[Hỏa] 3 đạo hỏa xà xoắn ốc lao tới thiêu đốt diện rộng", Material.BLAZE_POWDER, 1, 3, 18, 0, 19),
    LIET_HOA_PHAN_THIEN("Liệt Hỏa Phần Thiên", "[Hỏa] Hỏa trụ bùng nổ từ đất thiêu rụi vùng đang nhìn", Material.MAGMA_CREAM, 1, 6, 26, 0, 28),
    THO_MAU_GIAP("Thổ Mậu Giáp", "[Thổ] Khoác giáp đá giảm 45% sát thương & kháng đẩy lùi 25-90 giây", Material.TERRACOTTA, 1, 2, 18, 0, 0),
    DIA_THICH_DOT("Địa Thích Đột", "[Thổ] Hàng gai thạch trồi lên dọc 12 ô hất tung kẻ địch", Material.POINTED_DRIPSTONE, 1, 5, 22, 0, 21),

    // === Thanh Vân Kiếm Quyết (Kiếm Tu) ===
    KK_KIEM_KHI("Thanh Vân Kiếm Khí", "Chém ra kiếm khí hình trăng khuyết xuyên thấu 45-140 ô. Ngộ xong, vung kiếm cũng tự sinh kiếm khí", Material.IRON_SWORD, 1, 1, 10, 14, BoCongPhap.KIEM, 80),
    KK_PHAN_QUANG("Phân Quang Hóa Ảnh", "Một kiếm hóa bảy đạo kiếm ảnh, lơ lửng sau lưng rồi lần lượt truy sát địch", Material.GOLDEN_SWORD, 1, 3, 14, 20, BoCongPhap.KIEM, 300),
    KK_THANH_LIEN("Thanh Liên Kiếm Ca", "Đóa sen xanh kết từ mười sáu thanh kiếm nở dưới chân địch, cánh sen khép lại rồi bung ra", Material.LILY_PAD, 1, 5, 18, 26, BoCongPhap.KIEM, 900),
    KK_THIEN_MON("Nhất Kiếm Khai Thiên Môn", "Thiên Môn mở giữa trời, cự kiếm ngàn trượng từ trong cửa giáng thẳng xuống", Material.DIAMOND_SWORD, 1, 7, 40, 38, BoCongPhap.KIEM, 1250),
    KK_KIEM_HA("Kiếm Khí Trường Hà", "Kiếm khí tụ thành trường hà cuồn cuộn, uốn lượn cuốn qua mọi kẻ địch", Material.PRISMARINE_SHARD, 1, 8, 48, 42, BoCongPhap.KIEM, 3000),
    KK_TRU_TIEN("Tru Tiên Kiếm Trận", "Bật/tắt: tứ kiếm cao 320 khối giáng trời cắm nát bốn phương, mây kiếm mù trời mưa xuống kẻ địch, tốn linh lực mỗi giây", Material.NETHERITE_SWORD, 1, 9, 60, 50, BoCongPhap.KIEM, 7000),

    // === Man Hoang Luyện Thể Quyết (Thể Tu) ===
    TH_BANG_SON("Băng Sơn Kình", "Quyền kình hóa nham quyền khổng lồ lao thẳng, đất đá nứt tung theo đường quyền", Material.STONE, 1, 1, 10, 18, BoCongPhap.THE, 60),
    TH_LONG_TUONG("Long Tượng Trấn Ngục", "Mượn sức long tượng, cự túc giẫm xuống làm đại địa dậy sóng ba lớp", Material.CRACKED_STONE_BRICKS, 1, 5, 18, 28, BoCongPhap.THE, 250),
    TH_KIM_THAN("Bất Diệt Kim Thân", "Kim giáp kết quanh thân: giảm 60% sát thương, tái sinh huyết nhục 25-90 giây", Material.GOLD_BLOCK, 1, 6, 30, 0, BoCongPhap.THE, 400),
    TH_CU_LINH("Cự Linh Pháp Tướng", "Kim thân pháp tướng cao mười trượng hiện sau lưng, tung liên hoàn tam quyền", Material.RAW_GOLD_BLOCK, 1, 8, 48, 46, BoCongPhap.THE, 1250),

    // === Thái Thanh Đạo Đức Kinh (Đạo Tu) ===
    DA_THAI_CUC("Thái Cực Lưỡng Nghi Đồ", "Thái Cực đồ xoay trên mặt đất, âm dương nhị khí kéo địch vào tâm mà nghiền", Material.QUARTZ, 1, 1, 14, 22, BoCongPhap.DAO, 100),
    DA_BAT_QUAI("Bát Quái Trấn Ma", "Tám quẻ Càn Khảm Cấn Chấn Tốn Ly Khôn Đoài vây khốn, khép trận thì nổ", Material.ENDER_EYE, 1, 5, 20, 28, BoCongPhap.DAO, 400),
    DA_TU_TUONG("Tứ Tượng Thánh Linh", "Thanh Long, Bạch Hổ, Chu Tước, Huyền Vũ từ bốn phương hội tụ một điểm", Material.HEART_OF_THE_SEA, 1, 7, 36, 38, BoCongPhap.DAO, 600),
    DA_TAM_THANH("Nhất Khí Hóa Tam Thanh", "Một khí hóa ba đạo thân Thượng Thanh, Ngọc Thanh, Thái Thanh cùng phóng đạo quang", Material.NETHER_STAR, 1, 9, 50, 44, BoCongPhap.DAO, 1750),

    // === Đại Nhật Như Lai Chú (Phật Tu) ===
    PH_VAN_TU("Vạn Tự Chú Ấn", "Chữ Vạn vàng ròng xoay tròn bay tới, chạm địch thì hóa ấn trấn áp", Material.GOLD_INGOT, 1, 1, 10, 16, BoCongPhap.PHAT, 60),
    PH_KIM_CHUNG("Kim Chung Tráo", "Chuông vàng úp xuống, kinh văn chạy quanh thân: hộ thể bản thân và đồng đạo, đẩy lùi kẻ địch", Material.BELL, 1, 5, 18, 0, BoCongPhap.PHAT, 250),
    PH_NHU_LAI("Như Lai Thần Chưởng", "Kim chưởng che trời từ mây hạ xuống, in một dấu tay khổng lồ lên mặt đất", Material.GLOWSTONE, 1, 7, 40, 40, BoCongPhap.PHAT, 400),
    PH_DAI_NHAT("Đại Nhật Phổ Chiếu", "Phật tọa đài sen, đại nhật mọc sau lưng: phật quang chữa lành đồng đạo, thiêu đốt tà ma", Material.SUNFLOWER, 1, 9, 50, 40, BoCongPhap.PHAT, 1250),

    // === Cửu U Phệ Hồn Điển (Ma Tu) ===
    MA_MA_TRAO("Phệ Hồn Ma Trảo", "Hư không nứt ra, ma trảo khổng lồ vồ lấy địch, đoạt tinh huyết về thân", Material.BLACK_DYE, 1, 1, 12, 18, BoCongPhap.MA, 30),
    MA_TOA_LIEN("Cửu U Tỏa Liên", "Chín sợi xích từ cửu u phóng lên, xuyên qua và khóa chặt kẻ địch", Material.IRON_BARS, 1, 5, 18, 26, BoCongPhap.MA, 120),
    MA_GIAI_THE("Thiên Ma Giải Thể", "Đốt 15% khí huyết, giương ma dực: tăng sức mạnh và thân pháp 30-120 giây", Material.WITHER_SKELETON_SKULL, 1, 6, 30, 0, BoCongPhap.MA, 200),
    MA_MA_VUC("Cửu U Ma Vực", "Ma vực che trời, đầu lâu bay lượn gặm nhấm thần hồn mọi kẻ bên trong", Material.CRYING_OBSIDIAN, 1, 9, 50, 44, BoCongPhap.MA, 600),

    // === Huyết Hải Kinh (kỳ thư) ===
    HU_HUYET_NHAN("Huyết Nhận Hồi Toàn", "Ba lưỡi huyết nhận xoáy ra rồi quay về, chém hai lượt", Material.RED_DYE, 1, 1, 10, 16, BoCongPhap.HUYET, 40),
    HU_HUYET_DON("Huyết Ảnh Độn", "Hóa huyết ảnh lướt tới 14 ô, để lại huyết thân nổ tung", Material.NETHER_WART, 1, 3, 14, 18, BoCongPhap.HUYET, 150),
    HU_HUYET_LIEN("Huyết Liên Nở Rộ", "Huyết liên nở dưới chân địch, hút khí huyết nuôi chủ nhân", Material.CRIMSON_FUNGUS, 1, 6, 18, 26, BoCongPhap.HUYET, 500),
    HU_HUYET_LONG("Huyết Long Phệ Thiên", "Huyết long cuộn quanh thân, vút lên trời cao rồi bổ xuống nuốt chửng địch", Material.REDSTONE_BLOCK, 1, 7, 42, 40, BoCongPhap.HUYET, 750),
    HU_HUYET_HAI("Huyết Hải Vô Nhai", "Biển máu dâng ngập 16 ô, sóng cuộn và huyết thủ trồi lên kéo địch xuống đáy", Material.CRIMSON_HYPHAE, 1, 9, 56, 48, BoCongPhap.HUYET, 2000),

    // === Vạn Hồn Lục (kỳ thư) ===
    HO_QUY_HOA("U Minh Quỷ Hỏa", "Chín đốm quỷ hỏa xoay quanh thân rồi tự tìm người sống mà thiêu", Material.SOUL_TORCH, 1, 1, 12, 18, BoCongPhap.HON, 40),
    HO_BACH_COT("Bạch Cốt Lâm", "Rừng xương trắng trồi lên từng lớp quanh địch rồi vỡ vụn", Material.BONE, 1, 5, 18, 26, BoCongPhap.HON, 200),
    HO_HON_PHIEN("Vạn Hồn Phiên", "Cắm hồn phiên xuống đất, oan hồn từ lá phướn liên tục bay ra cắn xé", Material.BLACK_BANNER, 1, 7, 38, 38, BoCongPhap.HON, 350),
    HO_QUY_MON("Quỷ Môn Quan", "Cổng quỷ môn trồi lên giữa dương gian, âm phong hút người trong 20 ô vào cửa", Material.SCULK_SHRIEKER, 1, 9, 52, 46, BoCongPhap.HON, 1000),

    // === Cửu Thiên Lôi Điển (kỳ thư) ===
    LO_CHUONG_TAM("Chưởng Tâm Lôi", "Lôi quang từ lòng bàn tay, nhảy qua tối đa sáu kẻ địch", Material.GLOWSTONE_DUST, 1, 2, 12, 18, BoCongPhap.LOI, 50),
    LO_LOI_LONG("Lôi Long Xuất Hải", "Lôi long gầm thét lao tới, thân quấn điện quang", Material.LIGHT_BLUE_DYE, 1, 6, 20, 28, BoCongPhap.LOI, 200),
    LO_LOI_TRI("Cửu Thiên Lôi Trì", "Chín đạo thiên lôi đánh dồn từ vành ngoài vào tâm, mặt đất hóa lôi trì", Material.LAPIS_LAZULI, 1, 7, 40, 38, BoCongPhap.LOI, 350),
    LO_THAN_LOI("Tử Tiêu Thần Lôi", "Thiên nhãn mở giữa tầng mây, thần lôi tím giáng thẳng một cột diệt thế", Material.AMETHYST_CLUSTER, 1, 9, 54, 50, BoCongPhap.LOI, 1000),

    // === Sáu bộ công pháp độc quyền (v1.18.0): uy lực và % linh lực thật nằm ở DocQuyen, chỉnh được trong config ===
    TI_TINH_VAN("Tinh Vẫn Chỉ", "Một ngón chỉ trời, tinh thạch từ tầng mây rơi xuyên giáp. Đủ 3 Tinh Huy thì tách mảnh truy địch", Material.AMETHYST_SHARD, 1, 1, 32, 16, BoCongPhap.TINH, 60),
    TI_CHU_THIEN("Chu Thiên Tinh Đấu Trận", "Kéo tinh hà xuống nhốt địch rồi đảo quỹ đạo nghiền nát. Luyện Khí 3 sao, Trúc Cơ đủ 7 sao", Material.END_CRYSTAL, 1, 5, 100, 30, BoCongPhap.TINH, 600),
    CD_DOAN_THUY("Đoạn Thủy Trảm", "Đao quang trăng khuyết lướt sát đất, gây gấp đôi lên hộ thuẫn", Material.IRON_SWORD, 1, 1, 28, 20, BoCongPhap.CUUDAO, 60),
    CD_DOAN_THIEN("Nhất Đao Đoạn Thiên Nhai", "Tụ đao rồi bấm lại để trảm; Trúc Cơ chờ tiếng keng ra Tuyệt Đao. Luyện Khí tự tổn 8% máu", Material.NETHERITE_SWORD, 1, 5, 105, 42, BoCongPhap.CUUDAO, 700),
    LH_TRAN_AP("Thiên Đạo Trấn Áp", "Cự ấn vàng ròng giáng xuống: trọng lực gấp năm, không thể nhảy hay bay", Material.GILDED_BLACKSTONE, 1, 1, 36, 17, BoCongPhap.LUANHOI, 60),
    LH_LUC_DAO("Lục Đạo Luân Hồi Bàn", "Luân bàn sau lưng lần lượt mở sáu đạo. Luyện Khí chỉ mở được Thiên Đạo và Nhân Đạo", Material.RECOVERY_COMPASS, 1, 6, 115, 26, BoCongPhap.LUANHOI, 700),
    PH_PHUONG_DUC("Phượng Dực Cửu Thiên", "Giương cánh lửa vút lên rồi giáng hỏa cầu. Bị động Niết Bàn: máu dưới 15% thì trùng sinh", Material.BLAZE_POWDER, 1, 5, 91, 28, BoCongPhap.PHUONG, 300),
    CL_CUU_KIEP("Cửu Kiếp Thanh Liên", "Kiếm vực hoa sen nở từng cánh, bấm lại để khép sớm. Luyện Khí 3 cánh, Trúc Cơ 9 cánh", Material.LILY_PAD, 1, 5, 96, 32, BoCongPhap.LIEN, 400),
    TH_TAO_HOA_LO("Âm Dương Tạo Hóa Lô", "Úp cổ đỉnh nhốt địch mà luyện. Luyện chết địch có thể kết thành Huyết Linh Đan", Material.CAULDRON, 1, 5, 100, 30, BoCongPhap.TAOHOA, 300),

    // === Phệ Kim Trùng Kinh (v1.19.0) ===
    PK_QUAN_CONG("Phệ Kim Quần Công", "Bầy trùng vàng vây kín địch, cắn 5 nhịp và gặm linh lực. Bầy quay về hoàn 10 Trùng Số", Material.HONEYCOMB, 1, 1, 34, 9, 24, BoCongPhap.TRUNG, 60),
    PK_PHAN_THAN("Trùng Phân Thân", "Gọi phân thân giáp đồng đen đâm theo mỗi đòn của chủ (Luyện Khí 1, Trúc Cơ 2, Kim Đan 4). Bấm lại để tự bạo", Material.GOLDEN_HELMET, 1, 4, 43, 20, 7, BoCongPhap.TRUNG, 300),
    PK_TRUNG_THUONG("Phệ Kim Trùng Thương", "Lao tới 7-10 ô xuyên phá, mọi phân thân cùng phóng thương hội tụ", Material.TRIDENT, 1, 6, 26, 6, 22, BoCongPhap.TRUNG, 900),
    PK_TRUNG_VUONG("Tử Kim Trùng Vương", "Tốn 50 Trùng Số: giương trùng dực quét sạch phía trước. Trúc Cơ vào Cuồng Trùng 6 giây, Luyện Khí bị phản phệ 12% máu", Material.GOLDEN_APPLE, 1, 8, 108, 45, 45, BoCongPhap.TRUNG, 2000),

    DON_QUANG("Độn Quang", "Hóa quang phi độn, nhanh hơn phi hành thường 2.2-3.5 lần. Luyện Khí chỉ lướt được 18 ô (35% linh lực)", Material.SEA_LANTERN, 1, 1, 35, 15, 0);


    static final int MAX = 10;
    /** Chiêu vốn của Trúc Cơ, Kim Đan được hạ về Luyện Khí ở v1.24.0: Luyện Khí gượng dùng thì tốn hơn, yếu hơn và phản phệ nhẹ; Trúc Cơ mới là bản đủ. */
    private static final java.util.Set<String> HA_NGUONG = java.util.Set.of("NGU_KIEM", "KK_THIEN_MON", "KK_KIEM_HA", "KK_TRU_TIEN", "TH_KIM_THAN", "TH_CU_LINH", "DA_TU_TUONG", "DA_TAM_THANH", "PH_NHU_LAI", "PH_DAI_NHAT", "MA_GIAI_THE", "MA_MA_VUC", "HU_HUYET_LONG", "HU_HUYET_HAI", "HO_HON_PHIEN", "HO_QUY_MON", "LO_LOI_TRI", "LO_THAN_LOI");
    boolean haNguong() { return HA_NGUONG.contains(name()); }
    boolean daiChieu() { return haNguong() && tang >= 7 && this != NGU_KIEM; }
    final String ten, moTa;
    final Material icon;
    final int canhGioi, tang, linhLuc, hoiChieu;
    final double goc;
    final BoCongPhap bo; // null = thuật pháp thường, học bằng Bí Tịch
    final int mocNgo;    // mức lĩnh ngộ cần có để tự ngộ ra

    KyNang(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc) { this(ten, moTa, icon, cg, tang, ll, cd, goc, null, 0); }
    KyNang(String ten, String moTa, Material icon, int cg, int tang, int ll, double goc, BoCongPhap bo, int moc) { this(ten, moTa, icon, cg, tang, ll, 0, goc, bo, moc); }
    KyNang(String ten, String moTa, Material icon, int cg, int tang, int ll, int cd, double goc, BoCongPhap bo, int moc) {
        this.bo = bo;
        this.mocNgo = moc;
        this.ten = ten;
        this.moTa = moTa;
        this.icon = icon;
        this.canhGioi = cg;
        this.tang = tang;
        this.linhLuc = ll;
        this.hoiChieu = cd;
        this.goc = goc;
    }

    /** Phân loại 2 dạng kỹ năng rõ ràng: Bật/Tắt (công tắc) và Dùng Ngay (không bật/tắt). */
    boolean laCongTac() {
        return this == NGU_KHI || this == NGU_PHONG || this == NGU_KIEM || this == HO_PHONG_HOAN_VU || this == DON_QUANG || this == KK_TRU_TIEN;
    }

    String tenPhanLoai() {
        return laCongTac() ? "&a[BẬT/TẮT]" : "&e[DÙNG NGAY]";
    }
    static double nhan(int cap) { return 1 + 0.18 * (cap - 1); }

    /** Linh lực cơ bản theo cấp: giảm nhẹ 2.5% mỗi cấp (tối đa giảm 22.5%). */
    int linhLuc(int cap) {
        return linhLuc <= 0 ? 0 : Math.max(1, (int) Math.round(linhLuc * Math.max(0.775, 1 - 0.025 * (cap - 1))));
    }

    double tieuHao(int cap, int canhGioiNguoi, double maxLinhLuc, ConfigurationSection cf) {
        return tieuHao(cap, canhGioiNguoi, 1, maxLinhLuc, cf);
    }

    /**
     * Tiêu hao v1.20.0: % linh lực tối đa chuẩn ở đúng đại cảnh giới gốc của chiêu, vượt 1/2/3/4 đại cảnh giới còn 25%/6%/1%/0.1%
     * (tieu-hao.he-so-vuot trong config), thấp nhất 1 điểm tượng trưng.
     */
    double tieuHao(int cap, int canhGioiNguoi, int tangNguoi, double maxLinhLuc, ConfigurationSection cf) {
        if (linhLuc <= 0) return 0;
        if (this == DON_QUANG) return canhGioiNguoi >= 2 ? 0 : Math.ceil(maxLinhLuc * 0.35); // từ Trúc Cơ tính theo giây khi đang bay
        double giamCap = Math.max(0.775, 1 - 0.025 * (cap - 1));
        if (DocQuyen.co(this)) return Math.max(1, Math.ceil(maxLinhLuc * DocQuyen.phanTramLl(this, canhGioiNguoi, cf) / 100 * giamCap));
        int cg = Math.max(1, canhGioi);
        if (this == LOI_DINH) return Luat.tonLl(Math.max(5, Math.min(100, cf.getDouble("ky-nang.duong-loi-phan-tram", 30))), cg, canhGioiNguoi, maxLinhLuc);
        if (this == NGU_KHI && canhGioiNguoi == 1) return Luat.tonLl(Math.max(5, Math.min(100, cf.getDouble("phi-hanh.luyen-khi.phan-tram-linh-luc", 30))), 1, 1, maxLinhLuc);
        if (this == THUY_LONG_QUAN) return Luat.tonLl(Math.max(5, Math.min(90, cf.getDouble("ky-nang.thuy-long-phan-tram", 32))) * Math.max(0.5, 1 - Math.max(0, tangNguoi - 1) * 0.05), cg, canhGioiNguoi, maxLinhLuc);
        if (haNguong()) return Luat.tonLl((goc > 0 ? Math.min(26, 4 + goc * 0.55) : 18) * giamCap * (canhGioiNguoi <= 1 ? Math.max(1, cf.getDouble("ky-nang.luyen-khi-ton-them", 1.6)) : 1), 2, canhGioiNguoi, maxLinhLuc); // mốc chuẩn vẫn là Trúc Cơ
        if (goc > 0) return Luat.tonLl(Math.min(26, 4 + goc * 0.55) * giamCap, cg, canhGioiNguoi, maxLinhLuc);
        return Luat.tonDiem(linhLuc(cap), cg, canhGioiNguoi, maxLinhLuc);
    }

    /** Hệ số sát thương theo cảnh giới người dùng (chiêu độc quyền mạnh lên hẳn từ Trúc Cơ). */
    double uyLuc(int canhGioiNguoi, ConfigurationSection cf) { return DocQuyen.co(this) ? DocQuyen.uyLuc(this, canhGioiNguoi, cf) : goc * (canhGioiNguoi >= 2 ? Math.max(1, cf.getDouble("ky-nang.truc-co-manh-them", 1.35)) : haNguong() ? 0.7 : 1); }

    /** Chiêu v1.19.0 cân bằng theo hồi chiêu nên vẫn phải chờ dù ky-nang.xoa-het-cd đang bật. */
    boolean luonHoiChieu() { return bo == BoCongPhap.TRUNG || this == DON_QUANG; }
    double hoiChieu(int cap) { return luonHoiChieu() ? hoiChieu : 0.0; }
    double hoiChieu(int cap, int canhGioiNguoi) { return this == DON_QUANG && canhGioiNguoi >= 2 ? 2 : hoiChieu(cap); }
    static long giaNang(int cap) { return 5L * cap * cap; }
}
