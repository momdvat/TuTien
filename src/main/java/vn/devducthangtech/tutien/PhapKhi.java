package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Hệ thống Pháp Khí Luyện Khí kỳ (v1.15.0) — Animation & chiêu thức 3D RIÊNG cho từng pháp khí:
 * - Thanh Phong Kiếm: Chuột phải bật/tắt Ngự Kiếm Hộ Chủ (bay trên đỉnh đầu / quanh người tự chém địch), Shift+Chuột phải phóng boomerang xuyên địch.
 * - Lưu Quang Kiếm: Chuột phải bật/tắt Lưu Quang Hộ Thể (quỹ đạo số 8 ánh vàng tự bắn tia quang ảnh), Shift+Chuột phải Lưu Quang Độn lướt lên trời.
 * - Phá Quân Trùy: Trọng Trùy Phá Trận (trùy khổng lồ xoay ngang hất tung & đẩy lùi diện rộng).
 * - Lôi Văn Trùy: Lôi Văn Oanh Kích (bay lên tụ điện rồi đập xuống nổ 3 vòng sóng lôi).
 * - Trấn Nhạc Ấn: Sơn Nhạc Trấn Áp (ấn chương phóng to từ 1x -> 4.5x kèm vòng trận cảnh báo rồi rơi sầm xuống).
 * - Huyền Thiết Ấn: Huyền Thiết Trọng Áp (4 mảnh ấn hội tụ ép xuống hút gom địch vào tâm).
 * - Khai Sơn Rìu: Khai Sơn Liệt Địa (chém vòng cung bán nguyệt + khe nứt địa chấn chạy dài 12 block).
 * - Huyết Ảnh Rìu: Huyết Ảnh Toàn Phong (2 lưỡi huyết ảnh xoay tròn quanh thân 4s chém địch & hút máu).
 * - Hộ Thân Thuẫn / Huyền Quang Thuẫn: Bay xoay quanh thân, đỡ sát thương theo %, nháy khiên tia lửa khi chặn đòn.
 * - Lôi Lệnh: Triệu hoán ấn lệnh 3D xoay trên đỉnh đầu mục tiêu, giáng Thiên Lôi liên tục tới khi địch chết hoặc cạn linh lực.
 */
final class PhapKhi {
    enum KyNangLoai {
        HO_CHU("Ngự Kiếm Hộ Chủ", "&b"),
        LUU_QUANG("Lưu Quang Biến Ảo", "&e"),
        TRONG_TRUY("Trọng Trùy Phá Trận", "&6"),
        LOI_TRUY("Lôi Văn Oanh Kích", "&d"),
        SON_NHAC("Sơn Nhạc Trấn Áp", "&6"),
        TU_AN("Huyền Thiết Trọng Áp", "&8"),
        KHAI_SON("Khai Sơn Liệt Địa", "&f"),
        HUYET_ANH("Huyết Ảnh Toàn Phong", "&c"),
        BAO_HO("Hộ Thân Thuẫn", "&e"),
        LOI_LENH("Thiên Lôi Trảm", "&d"),
        LINH_PHIEN("Cuồng Phong Tam Sát", "&a"),
        AM_CONG("Phá Hồn Âm Ba", "&d"),
        AM_KHI("Ngũ Liên Phi Tiêu", "&f"),
        PHAP_TIEN("Xích Hỏa Triền Long", "&c"),
        BANG_THUONG("Hàn Băng Tam Đoạn", "&b"),
        LINH_CHUNG("Trấn Hồn Chung Minh", "&6"),
        PHAP_KINH("Bát Quái Phản Quang", "&e"),
        TRUNG_THUONG("Trùng Thương Xuyên Phá", "&6"),
        CONG_PHAP("Công Pháp Bảo Khí", "&d");

        final String ten, mau;
        KyNangLoai(String ten, String mau) { this.ten = ten; this.mau = mau; }
    }

    enum Loai {
        THANH_PHONG_KIEM(Material.IRON_SWORD, "Thanh Phong Kiếm", KyNangLoai.HO_CHU, 14, 14, 140, 0,
                "Chuột phải: bay lên đỉnh đầu / quanh người tự chém địch | Shift+CP: boomerang", VatPham.TINH_THIET, 4, 20),
        LUU_QUANG_KIEM(Material.GOLDEN_SWORD, "Lưu Quang Kiếm", KyNangLoai.LUU_QUANG, 12, 16, 130, 0,
                "Chuột phải: hộ chủ quỹ đạo ánh vàng | Shift+CP: lướt quang ảnh lên trời", VatPham.TINH_THIET, 5, 30),
        PHA_QUAN_TRUY(Material.IRON_SHOVEL, "Phá Quân Trùy", KyNangLoai.TRONG_TRUY, 19, 18, 135, 0,
                "Ném trùy khổng lồ xoay ngang tạo sóng xung kích đẩy lùi kẻ thù", VatPham.TINH_THIET, 6, 30),
        LOI_VAN_TRUY(Material.GOLDEN_SHOVEL, "Lôi Văn Trùy", KyNangLoai.LOI_TRUY, 22, 22, 145, 0,
                "Trùy bay lên tụ lôi rồi đập xuống nổ 3 vòng sóng điện", VatPham.TINH_THIET, 6, 45),
        TRAN_NHAC_AN(Material.BRICK, "Trấn Nhạc Ấn", KyNangLoai.SON_NHAC, 23, 22, 150, 0,
                "Ấn chương phóng to 4.5x trên không kèm vòng trận rồi rơi nghiền nát", VatPham.HON_THACH, 1, 40),
        HUYEN_THIET_AN(Material.NETHER_BRICK, "Huyền Thiết Ấn", KyNangLoai.TU_AN, 26, 24, 165, 0,
                "4 mảnh huyền thiết ấn hội tụ ép xuống hút gom địch vào tâm", VatPham.TINH_THIET, 7, 50),
        KHAI_SON_RIU(Material.IRON_AXE, "Khai Sơn Rìu", KyNangLoai.KHAI_SON, 21, 20, 140, 0,
                "Chém bổ dọc bán nguyệt tạo khe nứt địa chấn chạy dài 12 block", VatPham.TINH_THIET, 6, 35),
        HUYET_ANH_RIU(Material.DIAMOND_AXE, "Huyết Ảnh Rìu", KyNangLoai.HUYET_ANH, 16, 22, 155, 0,
                "2 lưỡi huyết ảnh xoay quanh thân 4s chém địch & hút huyết hồi HP", VatPham.LINH_BI, 5, 55),
        HO_THAN_THUAN(Material.SHIELD, "Hộ Thân Thuẫn", KyNangLoai.BAO_HO, 0, 0, 100, 35,
                "Trang bị tại /phapkhi: bay quanh thân chịu 35% ST, có độ bền & vỡ nát", VatPham.TINH_THIET, 5, 40),
        HUYEN_QUANG_THUAN(Material.SHIELD, "Huyền Quang Thuẫn", KyNangLoai.BAO_HO, 0, 0, 180, 50,
                "Trang bị tại /phapkhi: bay quanh thân chịu 50% ST, bền hơn", VatPham.HUYEN_NGOC, 2, 80),
        LOI_LENH(Material.BLAZE_ROD, "Lôi Lệnh", KyNangLoai.LOI_LENH, 24, 24, 120, 0,
                "Triệu ấn lệnh 3D trên đầu địch & giáng Thiên Lôi tới khi chết / cạn LL!", VatPham.HUYEN_NGOC, 3, 120),
        TRAM_TIEN_PHIEN(Material.FEATHER, "Trảm Tiên Phiến", KyNangLoai.LINH_PHIEN, 18, 16, 130, 0,
                "Phất linh phiến tung 3 luồng cuồng phong hình nón đẩy lùi địch 12 ô", VatPham.MOC_LINH, 6, 42),
        PHU_TRAN_CO(Material.NOTE_BLOCK, "Phụ Trận Cổ", KyNangLoai.AM_CONG, 17, 18, 125, 0,
                "Gảy cổ cầm phát 3 vòng sóng âm chấn hồn & làm chậm diện rộng", VatPham.LINH_BI, 4, 48),
        DOAT_MENH_TIEN(Material.ARROW, "Đoạt Mệnh Tiêu", KyNangLoai.AM_KHI, 15, 14, 140, 0,
                "Phóng liên hoàn 5 phi tiêu ánh bạc xuyên giáp tốc độ cao", VatPham.TINH_THIET, 5, 38),
        XICH_HOA_TIEN(Material.FISHING_ROD, "Xích Hỏa Tiên", KyNangLoai.PHAP_TIEN, 20, 18, 135, 0,
                "Quất roi lửa hình sin 14 ô gây bỏng & kéo nhẹ mục tiêu", VatPham.LINH_BI, 5, 50),
        HAN_BANG_THUONG(Material.TRIDENT, "Hàn Băng Thương", KyNangLoai.BANG_THUONG, 22, 20, 145, 0,
                "Đâm xuyên 3 đoạn băng thương 3D kèm sương giá đóng băng", VatPham.HUYEN_NGOC, 2, 60),
        PHACH_HON_CHUNG(Material.BELL, "Phách Hồn Chung", KyNangLoai.LINH_CHUNG, 21, 22, 150, 0,
                "Triệu linh chung 3D lơ lửng rung 3 hồi sóng âm chấn hồn", VatPham.HON_THACH, 1, 75),
        BAT_QUAI_KINH(Material.SPYGLASS, "Bát Quái Kính", KyNangLoai.PHAP_KINH, 19, 20, 140, 0,
                "Dựng gương bát quái giảm 60% ST (20-60s) & bắn tia quang phản chiếu", VatPham.HUYEN_NGOC, 2, 68),
        PHE_KIM_TRUNG_THUONG(Material.TRIDENT, "Phệ Kim Trùng Thương", KyNangLoai.TRUNG_THUONG, 25, 22, 160, 0,
                "Phóng thương xuyên 14 ô rồi thu về, +35% lên hộ thuẫn, gọi phân thân hợp kích", VatPham.TRUNG_NOAN, 1, 90),

        // v1.24.0: pháp khí theo công pháp, chưa tu công pháp thì công thức còn khóa
        THANH_VAN_MOC_KIEM(Material.WOODEN_SWORD, "Thanh Vân Mộc Kiếm", 17, 14, 140, PhePhai.CHINH_DAO, BoCongPhap.KIEM, 1, 25, new ChieuCongPhap.Mau("Thanh Vân Kiếm Khí", ChieuCongPhap.Kieu.PHI, null, null, 0x9FE8FF, 0xFFFFFF, "END_ROD", "&aMộc", "Kiếm gỗ mà mây xanh quấn lưỡi, nhẹ như không."), VatPham.THANH_VAN_THIET, 3, VatPham.MOC_LINH, 4),
        KIEM_COT_PHI_KIEM(Material.STONE_SWORD, "Kiếm Cốt Phi Kiếm", 22, 18, 150, PhePhai.CHINH_DAO, BoCongPhap.KIEM, 1, 55, new ChieuCongPhap.Mau("Kiếm Cốt Xuyên Tâm", ChieuCongPhap.Kieu.PHI, "Cốt Kiếm Hộ Trận", ChieuCongPhap.Kieu.HO, 0xD8F0FF, 0x70C8FF, "CRIT", "&eKim", "Mài từ xương một kiếm tu tọa hóa, kiếm ý chưa tan."), VatPham.KIEM_COT, 5, VatPham.THANH_VAN_THIET, 3),
        THANH_LIEN_KIEM_HAP(Material.LILY_PAD, "Thanh Liên Kiếm Hạp", 34, 24, 200, PhePhai.CHINH_DAO, BoCongPhap.KIEM, 2, 160, new ChieuCongPhap.Mau("Vạn Kiếm Xuất Hạp", ChieuCongPhap.Kieu.MUA, "Thanh Liên Kiếm Vực", ChieuCongPhap.Kieu.TRAN, 0x60F0C0, 0xE0FFFF, "END_ROD", "&aMộc", "Hạp mở sen nở, mỗi cánh là một thanh kiếm."), VatPham.KIEM_Y_TOAI_PHIEN, 4, VatPham.KIEM_COT, 6, VatPham.HUYEN_TINH_THACH, 2),
        TU_TUONG_KIEM_PHACH(Material.DIAMOND_SWORD, "Tứ Tượng Kiếm Phách", 36, 26, 200, PhePhai.CHINH_DAO, BoCongPhap.KIEM, 2, 190, new ChieuCongPhap.Mau("Tứ Tượng Trảm", ChieuCongPhap.Kieu.PHI, "Kiếm Phách Trấn Thiên", ChieuCongPhap.Kieu.SONG, 0x9FE8FF, 0xFFD060, "CRIT", "&eKim", "Bốn đạo kiếm phách giữ bốn phương trời."), VatPham.KIEM_Y_TOAI_PHIEN, 6, VatPham.THANH_VAN_THIET, 5, VatPham.YEU_DAN_NHI_GIAI, 1),
        MAN_HOANG_THIET_QUYEN(Material.IRON_HORSE_ARMOR, "Man Hoang Thiết Quyền", 20, 14, 170, PhePhai.CHINH_DAO, BoCongPhap.THE, 1, 25, new ChieuCongPhap.Mau("Man Hoang Băng Quyền", ChieuCongPhap.Kieu.SONG, null, null, 0xFFB030, 0x8A6A40, "CRIT", "&6Thổ", "Một quyền của người thời man hoang, núi cũng phải nghiêng."), VatPham.MAN_HOANG_BI, 4, VatPham.CUONG_COT, 3),
        HUYEN_THACH_HO_UYEN(Material.NETHERITE_INGOT, "Huyền Thạch Hộ Uyển", 15, 18, 190, PhePhai.CHINH_DAO, BoCongPhap.THE, 1, 50, new ChieuCongPhap.Mau("Huyền Thạch Bích", ChieuCongPhap.Kieu.HO, "Chấn Uyển", ChieuCongPhap.Kieu.SONG, 0xC09050, 0xFFE0A0, "WAX_ON", "&6Thổ", "Đeo vào cổ tay, đao chém không để lại vết."), VatPham.CUONG_COT, 5, VatPham.HUYEN_THIET, 4),
        LONG_TUONG_TRAN_NGUC_CHUY(Material.NETHERITE_SHOVEL, "Long Tượng Trấn Ngục Chùy", 38, 26, 220, PhePhai.CHINH_DAO, BoCongPhap.THE, 2, 180, new ChieuCongPhap.Mau("Trấn Ngục Nhất Kích", ChieuCongPhap.Kieu.GIANG, "Long Tượng Địa Chấn", ChieuCongPhap.Kieu.SONG, 0xFFB030, 0xFF6020, "LAVA", "&6Thổ", "Chùy rơi một nhịp, địa ngục dội lại chín lần."), VatPham.HUYET_KHI_TINH_PHACH, 4, VatPham.CUONG_COT, 8, VatPham.HUYEN_TINH_THACH, 2),
        BAT_DIET_DONG_CHUNG(Material.BELL, "Bất Diệt Đồng Chung", 28, 24, 240, PhePhai.CHINH_DAO, BoCongPhap.THE, 2, 170, new ChieuCongPhap.Mau("Bất Diệt Hộ Thể", ChieuCongPhap.Kieu.HO, "Đồng Chung Chấn", ChieuCongPhap.Kieu.SONG, 0xFFC040, 0xFFF0A0, "WAX_ON", "&eKim", "Chuông đồng úp thân, thân còn chuông còn."), VatPham.MAN_HOANG_BI, 6, VatPham.HUYET_KHI_TINH_PHACH, 3, VatPham.LINH_BI_NHI_GIAI, 2),
        THANH_MOC_PHAT_TRAN(Material.STICK, "Thanh Mộc Phất Trần", 16, 14, 140, PhePhai.CHINH_DAO, BoCongPhap.DAO, 1, 22, new ChieuCongPhap.Mau("Phất Trần Quyển Vân", ChieuCongPhap.Kieu.SONG, null, null, 0x80FFC0, 0xE0FFF0, "HAPPY_VILLAGER", "&aMộc", "Phất nhẹ một cái, bụi trần tự lui."), VatPham.THANH_TAM_THAO_PHACH, 3, VatPham.MOC_LINH, 3),
        THAI_THANH_LA_BAN(Material.COMPASS, "Thái Thanh La Bàn", 21, 20, 150, PhePhai.CHINH_DAO, BoCongPhap.DAO, 1, 55, new ChieuCongPhap.Mau("Thái Thanh Khốn Trận", ChieuCongPhap.Kieu.TRAN, "Thanh Khí Hồi Nguyên", ChieuCongPhap.Kieu.HOI, 0x66E0D0, 0xFFFFFF, "ENCHANTMENT_TABLE", "&9Thủy", "Kim la bàn chỉ vào đâu, chỗ đó thành trận."), VatPham.DAO_VAN_NGOC, 3, VatPham.PHU_VAN_LINH_THACH, 3),
        LUONG_NGHI_BAT_QUAI_BAN(Material.RECOVERY_COMPASS, "Lưỡng Nghi Bát Quái Bàn", 33, 26, 200, PhePhai.CHINH_DAO, BoCongPhap.DAO, 2, 170, new ChieuCongPhap.Mau("Bát Quái Phong Thiên", ChieuCongPhap.Kieu.TRAN, "Lưỡng Nghi Đạo Quang", ChieuCongPhap.Kieu.MUA, 0xFFFFFF, 0x303030, "END_ROD", "&eKim", "Lưỡng nghi xoay một vòng, sinh tử đổi chỗ."), VatPham.DAO_VAN_NGOC, 6, VatPham.PHU_VAN_LINH_THACH, 5, VatPham.HUYEN_TINH_THACH, 2),
        THAI_CUC_AM_DUONG_KINH(Material.SPYGLASS, "Thái Cực Âm Dương Kính", 30, 24, 200, PhePhai.CHINH_DAO, BoCongPhap.DAO, 2, 165, new ChieuCongPhap.Mau("Âm Dương Kính Quang", ChieuCongPhap.Kieu.PHI, "Thái Cực Hộ Tráo", ChieuCongPhap.Kieu.HO, 0xF0F0FF, 0x404060, "END_ROD", "&9Thủy", "Mặt sáng soi người, mặt tối soi mệnh."), VatPham.DAO_VAN_NGOC, 5, VatPham.THANH_TAM_THAO_PHACH, 5, VatPham.HAN_NGOC_TINH, 2),
        BO_DE_NIEM_CHAU(Material.HEART_OF_THE_SEA, "Bồ Đề Niệm Châu", 16, 14, 150, PhePhai.CHINH_DAO, BoCongPhap.PHAT, 1, 22, new ChieuCongPhap.Mau("Niệm Châu Hàng Phục", ChieuCongPhap.Kieu.PHI, "Tịnh Tâm Chú", ChieuCongPhap.Kieu.HOI, 0xFFD84A, 0xFFF4C0, "WAX_ON", "&6Thổ", "Một trăm lẻ tám hạt, lần hết thì lòng tĩnh."), VatPham.BO_DE_TU, 4, VatPham.MOC_LINH, 2),
        HANG_MA_KIM_CANG_CHU(Material.BLAZE_ROD, "Hàng Ma Kim Cang Chử", 22, 18, 160, PhePhai.CHINH_DAO, BoCongPhap.PHAT, 1, 52, new ChieuCongPhap.Mau("Kim Cang Hàng Ma", ChieuCongPhap.Kieu.GIANG, null, null, 0xFFC020, 0xFFF0A0, "TOTEM_OF_UNDYING", "&eKim", "Chử vàng cắm xuống, tà ma hiện nguyên hình."), VatPham.KIM_QUANG_TRO, 5, VatPham.BO_DE_TU, 2),
        XA_LOI_PHAT_DANG(Material.LANTERN, "Xá Lợi Phật Đăng", 29, 24, 200, PhePhai.CHINH_DAO, BoCongPhap.PHAT, 2, 170, new ChieuCongPhap.Mau("Phật Quang Phổ Độ", ChieuCongPhap.Kieu.TRAN, "Xá Lợi Hồi Quang", ChieuCongPhap.Kieu.HOI, 0xFFE070, 0xFFFFFF, "END_ROD", "&cHỏa", "Đèn thắp bằng xá lợi, soi được cả âm ty."), VatPham.XA_LOI_TOAI_PHIEN, 3, VatPham.KIM_QUANG_TRO, 5, VatPham.BO_DE_TU, 4),
        DAI_NHAT_KIM_CHUNG(Material.GOLD_BLOCK, "Đại Nhật Kim Chung", 34, 26, 230, PhePhai.CHINH_DAO, BoCongPhap.PHAT, 2, 190, new ChieuCongPhap.Mau("Đại Nhật Chung Minh", ChieuCongPhap.Kieu.SONG, "Kim Chung Bất Hoại", ChieuCongPhap.Kieu.HO, 0xFFC830, 0xFFF8D0, "WAX_ON", "&eKim", "Chuông ngân như mặt trời mọc giữa đêm."), VatPham.XA_LOI_TOAI_PHIEN, 4, VatPham.KIM_QUANG_TRO, 8, VatPham.HUYEN_TINH_THACH, 2),
        DAN_LOI_CHAM(Material.TRIPWIRE_HOOK, "Dẫn Lôi Châm", 18, 14, 140, PhePhai.CHINH_DAO, BoCongPhap.LOI, 1, 25, new ChieuCongPhap.Mau("Dẫn Lôi Nhất Châm", ChieuCongPhap.Kieu.LOI, null, null, 0xB070FF, 0xE8D8FF, "ELECTRIC_SPARK", "&dLôi", "Châm nhỏ như sợi tóc, dẫn được cả trời sấm."), VatPham.LOI_VAN_DONG, 4, VatPham.LOI_TINH, 1),
        TU_DIEN_PHU_AN(Material.AMETHYST_SHARD, "Tử Điện Phù Ấn", 23, 20, 150, PhePhai.CHINH_DAO, BoCongPhap.LOI, 1, 58, new ChieuCongPhap.Mau("Tử Điện Liên Kích", ChieuCongPhap.Kieu.LOI, "Điện Quang Hộ Thân", ChieuCongPhap.Kieu.HO, 0xC080FF, 0xFFFFFF, "ELECTRIC_SPARK", "&dLôi", "Ấn tím in xuống không trung, sét bò theo nét ấn."), VatPham.LOI_TINH, 4, VatPham.LOI_VAN_DONG, 3),
        LOI_VAN_THIEN_CO(Material.NOTE_BLOCK, "Lôi Văn Thiên Cổ", 33, 26, 210, PhePhai.CHINH_DAO, BoCongPhap.LOI, 2, 175, new ChieuCongPhap.Mau("Thiên Cổ Lôi Âm", ChieuCongPhap.Kieu.SONG, "Lôi Vực Cổ Động", ChieuCongPhap.Kieu.TRAN, 0xA060FF, 0xF0E0FF, "ELECTRIC_SPARK", "&dLôi", "Trống da lôi thú, gõ một tiếng trời đáp trăm tiếng."), VatPham.LOI_KIEP_HOI, 3, VatPham.LOI_VAN_DONG, 8, VatPham.LINH_BI_NHI_GIAI, 2),
        CUU_THIEN_LOI_LENH(Material.LIGHTNING_ROD, "Cửu Thiên Lôi Lệnh", 38, 28, 200, PhePhai.CHINH_DAO, BoCongPhap.LOI, 2, 210, new ChieuCongPhap.Mau("Cửu Thiên Lôi Phạt", ChieuCongPhap.Kieu.MUA_LOI, "Lôi Kiếm Oanh Tạc", ChieuCongPhap.Kieu.OANH, 0xB070FF, 0xFFFFFF, "ELECTRIC_SPARK", "&dLôi", "Lệnh bài của Lôi Bộ, giơ lên là chín tầng trời cùng nghe."), VatPham.LOI_KIEP_HOI, 5, VatPham.LOI_TINH, 6, VatPham.YEU_DAN_NHI_GIAI, 1),
        THANH_LIEN_PHIEN(Material.FEATHER, "Thanh Liên Phiến", 19, 16, 150, PhePhai.CHINH_DAO, BoCongPhap.LIEN, 1, 45, new ChieuCongPhap.Mau("Liên Phiến Cuồng Phong", ChieuCongPhap.Kieu.SONG, "Liên Tức", ChieuCongPhap.Kieu.HOI, 0x50F0B0, 0xE0FFF0, "HAPPY_VILLAGER", "&aMộc", "Quạt kết từ cánh sen chín kiếp."), VatPham.THANH_TAM_THAO_PHACH, 3, VatPham.LINH_THAO, 8),
        CUU_KIEP_LIEN_DANG(Material.SOUL_LANTERN, "Cửu Kiếp Liên Đăng", 32, 24, 200, PhePhai.CHINH_DAO, BoCongPhap.LIEN, 2, 165, new ChieuCongPhap.Mau("Cửu Kiếp Liên Hoa", ChieuCongPhap.Kieu.TRAN, "Liên Tâm Hộ Mệnh", ChieuCongPhap.Kieu.HO, 0x50F0B0, 0xFFFFFF, "END_ROD", "&aMộc", "Đèn sen tắt chín lần, chín lần tự cháy lại."), VatPham.THANH_TAM_THAO_PHACH, 6, VatPham.HAN_NGOC_TINH, 3, VatPham.THIEN_LINH_QUA, 1),
        PHUONG_VU_TIEN(Material.SPECTRAL_ARROW, "Phượng Vũ Tiễn", 21, 16, 140, PhePhai.CHINH_DAO, BoCongPhap.PHUONG, 1, 48, new ChieuCongPhap.Mau("Phượng Vũ Liên Xạ", ChieuCongPhap.Kieu.PHI, null, null, 0xFF8020, 0xFFE060, "FLAME", "&cHỏa", "Mỗi mũi tên là một chiếc lông phượng."), VatPham.KIM_QUANG_TRO, 3, VatPham.HUYET_KHI_TINH_PHACH, 2),
        NIET_BAN_HOA_LINH(Material.FIRE_CHARGE, "Niết Bàn Hỏa Linh", 34, 26, 200, PhePhai.CHINH_DAO, BoCongPhap.PHUONG, 2, 180, new ChieuCongPhap.Mau("Phần Thiên Hỏa Vũ", ChieuCongPhap.Kieu.MUA, "Niết Bàn Hỏa Hộ", ChieuCongPhap.Kieu.HO, 0xFF6010, 0xFFE060, "FLAME", "&cHỏa", "Lửa này đốt mãi không tắt, tắt rồi lại sinh."), VatPham.KIM_QUANG_TRO, 6, VatPham.HUYET_KHI_TINH_PHACH, 4, VatPham.YEU_DAN_NHI_GIAI, 2),
        TINH_QUANG_LA_BAN(Material.CLOCK, "Tinh Quang La Bàn", 21, 18, 150, PhePhai.CHINH_DAO, BoCongPhap.TINH, 1, 52, new ChieuCongPhap.Mau("Tinh Quang Chỉ Lộ", ChieuCongPhap.Kieu.MUA, null, null, 0x7FB8FF, 0xFFFFFF, "END_ROD", "&9Thủy", "Kim chỉ sao chứ không chỉ đường."), VatPham.PHU_VAN_LINH_THACH, 4, VatPham.HUYEN_NGOC, 2),
        CHU_THIEN_TINH_BAN(Material.ENDER_EYE, "Chu Thiên Tinh Bàn", 35, 26, 200, PhePhai.CHINH_DAO, BoCongPhap.TINH, 2, 180, new ChieuCongPhap.Mau("Tinh Thần Trụy Lạc", ChieuCongPhap.Kieu.GIANG, "Chu Thiên Tinh Vực", ChieuCongPhap.Kieu.TRAN, 0x7FB8FF, 0xE0E8FF, "END_ROD", "&9Thủy", "Ba trăm sáu mươi lăm vì sao nằm gọn trong một bàn tay."), VatPham.PHU_VAN_LINH_THACH, 6, VatPham.HUYEN_TINH_THACH, 3, VatPham.HAN_NGOC_TINH, 2),
        TAO_HOA_TIEU_LO(Material.CAULDRON, "Tạo Hóa Tiểu Lô", 19, 18, 170, PhePhai.CHINH_DAO, BoCongPhap.TAOHOA, 1, 50, new ChieuCongPhap.Mau("Lô Hỏa Phần Thân", ChieuCongPhap.Kieu.TRAN, "Đan Khí Hồi Nguyên", ChieuCongPhap.Kieu.HOI, 0xC090FF, 0xFF9040, "FLAME", "&cHỏa", "Lò nhỏ bằng nắm tay, luyện được cả âm dương."), VatPham.THANH_TAM_THAO_PHACH, 2, VatPham.HUYEN_THIET, 5),
        AM_DUONG_TAO_HOA_DINH(Material.BLAST_FURNACE, "Âm Dương Tạo Hóa Đỉnh", 34, 26, 220, PhePhai.CHINH_DAO, BoCongPhap.TAOHOA, 2, 185, new ChieuCongPhap.Mau("Tạo Hóa Trấn Áp", ChieuCongPhap.Kieu.GIANG, "Âm Dương Luyện Vực", ChieuCongPhap.Kieu.TRAN, 0xC090FF, 0xFFFFFF, "FLAME", "&cHỏa", "Đỉnh úp xuống, trời đất thu về một lò."), VatPham.HUYEN_TINH_THACH, 4, VatPham.YEU_DAN_NHI_GIAI, 2, VatPham.THANH_TAM_THAO_PHACH, 4),
        LUAN_HOI_NGOC_GIAN(Material.GILDED_BLACKSTONE, "Luân Hồi Ngọc Giản", 21, 18, 150, PhePhai.CHINH_DAO, BoCongPhap.LUANHOI, 1, 52, new ChieuCongPhap.Mau("Luân Hồi Ấn Quang", ChieuCongPhap.Kieu.GIANG, null, null, 0xFFD84A, 0x6040A0, "ENCHANTMENT_TABLE", "&6Thổ", "Trong giản khắc kiếp trước của người cầm."), VatPham.DAO_VAN_NGOC, 2, VatPham.PHU_VAN_LINH_THACH, 3),
        LUC_DAO_LUAN_BAN(Material.NETHER_STAR, "Lục Đạo Luân Bàn", 35, 26, 200, PhePhai.CHINH_DAO, BoCongPhap.LUANHOI, 2, 185, new ChieuCongPhap.Mau("Lục Đạo Trấn Hồn", ChieuCongPhap.Kieu.TRAN, "Luân Hồi Nhất Chuyển", ChieuCongPhap.Kieu.HOI, 0xFFD84A, 0x8060FF, "ENCHANTMENT_TABLE", "&6Thổ", "Bánh xe sáu nấc, nấc nào cũng là một kiếp người."), VatPham.DAO_VAN_NGOC, 5, VatPham.XA_LOI_TOAI_PHIEN, 2, VatPham.HUYEN_TINH_THACH, 3),
        HUYET_BI_PHIEN(Material.RED_BANNER, "Huyết Bì Phiên", 19, 16, 140, PhePhai.TA_DAO, BoCongPhap.MA, 1, 28, new ChieuCongPhap.Mau("Huyết Bì Nhiếp Hồn", ChieuCongPhap.Kieu.HUT, null, null, 0xA01040, 0x300010, "LARGE_SMOKE", "&5Âm", "Phướn may từ da mặt những kẻ thua trận."), VatPham.DA_MAT_MA_TU, 3, VatPham.MA_KHI_KET_TINH, 2),
        PHE_HON_TRAO(Material.IRON_NUGGET, "Phệ Hồn Trảo", 23, 18, 150, PhePhai.TA_DAO, BoCongPhap.MA, 1, 55, new ChieuCongPhap.Mau("Phệ Hồn Ngũ Trảo", ChieuCongPhap.Kieu.PHI, "Đoạt Phách", ChieuCongPhap.Kieu.HUT, 0x8A2BE2, 0x200030, "SOUL", "&5Âm", "Năm móng cào qua, da thịt còn nguyên mà hồn đã rách."), VatPham.MA_COT, 4, VatPham.U_HON_TINH, 2),
        THIEN_MA_COT_PHIEN(Material.WITHER_SKELETON_SKULL, "Thiên Ma Cốt Phiến", 35, 26, 200, PhePhai.TA_DAO, BoCongPhap.MA, 2, 180, new ChieuCongPhap.Mau("Thiên Ma Loạn Vũ", ChieuCongPhap.Kieu.SONG, "Ma Khí Hộ Thân", ChieuCongPhap.Kieu.HO, 0x8A2BE2, 0xC02060, "LARGE_SMOKE", "&5Âm", "Quạt xương thiên ma, phe phẩy là gió khóc."), VatPham.MA_COT, 8, VatPham.MA_KHI_KET_TINH, 5, VatPham.YEU_DAN_NHI_GIAI, 1),
        CUU_U_HON_DANG(Material.SOUL_TORCH, "Cửu U Hồn Đăng", 34, 26, 200, PhePhai.TA_DAO, BoCongPhap.MA, 2, 185, new ChieuCongPhap.Mau("Cửu U Ma Hỏa", ChieuCongPhap.Kieu.TRAN, "Hồn Đăng Đoạt Mệnh", ChieuCongPhap.Kieu.MUA, 0x35E0C0, 0x5A1090, "SOUL_FIRE_FLAME", "&5Âm", "Dầu đèn là hồn, tim đèn là oán."), VatPham.U_HON_TINH, 5, VatPham.MA_KHI_KET_TINH, 6, VatPham.HUYEN_TINH_THACH, 2),
        HUYET_SAT_DAO(Material.GOLDEN_SWORD, "Huyết Sát Đao", 21, 16, 150, PhePhai.TA_DAO, BoCongPhap.HUYET, 1, 28, new ChieuCongPhap.Mau("Huyết Sát Trảm", ChieuCongPhap.Kieu.PHI, null, null, 0xC00018, 0xFF5060, "DAMAGE_INDICATOR", "&5Âm", "Đao uống no máu mới chịu về vỏ."), VatPham.HUYET_TINH_THACH, 4, VatPham.HUYET_MA_NHA, 2),
        NGUNG_HUYET_HO_LO(Material.DRAGON_BREATH, "Ngưng Huyết Hồ Lô", 17, 18, 150, PhePhai.TA_DAO, BoCongPhap.HUYET, 1, 52, new ChieuCongPhap.Mau("Hồ Lô Hấp Huyết", ChieuCongPhap.Kieu.HUT, "Huyết Khí Phản Bổ", ChieuCongPhap.Kieu.HOI, 0xD01028, 0x600010, "DAMAGE_INDICATOR", "&5Âm", "Hồ lô nhỏ, chứa đủ máu một đạo quân."), VatPham.NGUNG_HUYET_DAN_PHACH, 3, VatPham.HUYET_TINH_THACH, 3),
        HUYET_LIEN_BAO_THAP(Material.REDSTONE_BLOCK, "Huyết Liên Bảo Tháp", 35, 26, 210, PhePhai.TA_DAO, BoCongPhap.HUYET, 2, 185, new ChieuCongPhap.Mau("Huyết Tháp Trấn Áp", ChieuCongPhap.Kieu.GIANG, "Huyết Liên Vực", ChieuCongPhap.Kieu.TRAN, 0xD01028, 0xFF90A0, "DAMAGE_INDICATOR", "&5Âm", "Tháp bảy tầng xây trên một đóa sen máu."), VatPham.NGUNG_HUYET_DAN_PHACH, 5, VatPham.HUYET_MA_NHA, 5, VatPham.HUYEN_TINH_THACH, 2),
        VAN_HUYET_MA_PHIEN(Material.RED_CARPET, "Vạn Huyết Ma Phiên", 36, 28, 200, PhePhai.TA_DAO, BoCongPhap.HUYET, 2, 200, new ChieuCongPhap.Mau("Vạn Huyết Quy Nguyên", ChieuCongPhap.Kieu.HUT, "Huyết Vũ Ngập Trời", ChieuCongPhap.Kieu.MUA, 0xC00018, 0x500008, "DAMAGE_INDICATOR", "&5Âm", "Phướn mở, mưa máu; phướn khép, xương trắng."), VatPham.HUYET_TINH_THACH, 8, VatPham.NGUNG_HUYET_DAN_PHACH, 4, VatPham.LINH_BI_NHI_GIAI, 3),
        CHIEU_HON_LINH(Material.AMETHYST_CLUSTER, "Chiêu Hồn Linh", 18, 14, 140, PhePhai.TA_DAO, BoCongPhap.HON, 1, 26, new ChieuCongPhap.Mau("Chiêu Hồn Linh Âm", ChieuCongPhap.Kieu.SONG, null, null, 0x35E0C0, 0x203050, "SOUL", "&5Âm", "Chuông rung khe khẽ, có người quay đầu lại."), VatPham.OAN_HON_TOAI_PHIEN, 4, VatPham.TINH_THIET, 3),
        BACH_COT_KIEM(Material.BONE, "Bạch Cốt Kiếm", 22, 18, 140, PhePhai.TA_DAO, BoCongPhap.HON, 1, 54, new ChieuCongPhap.Mau("Bạch Cốt Xuyên Hồn", ChieuCongPhap.Kieu.PHI, "Quỷ Hỏa Phần", ChieuCongPhap.Kieu.TRAN, 0xE8E8D8, 0x35E0C0, "SOUL_FIRE_FLAME", "&5Âm", "Kiếm mài từ xương sườn, chưa bao giờ thấy ấm."), VatPham.OAN_HON_TOAI_PHIEN, 3, VatPham.QUY_HOA_HACH, 2, VatPham.COT_CUNG, 6),
        BACH_QUY_DA_HANH_PHIEN(Material.BLACK_BANNER, "Bách Quỷ Dạ Hành Phiên", 35, 28, 200, PhePhai.TA_DAO, BoCongPhap.HON, 2, 195, new ChieuCongPhap.Mau("Bách Quỷ Dạ Hành", ChieuCongPhap.Kieu.MUA, "Quỷ Vực", ChieuCongPhap.Kieu.TRAN, 0x35E0C0, 0x102030, "SOUL", "&5Âm", "Phướn đen phất lên, trăm quỷ xếp hàng ra phố."), VatPham.BACH_COT_TINH, 4, VatPham.OAN_HON_TOAI_PHIEN, 8, VatPham.QUY_HOA_HACH, 4),
        U_MINH_TOA_LIEN(Material.LEAD, "U Minh Tỏa Liên", 33, 24, 200, PhePhai.TA_DAO, BoCongPhap.HON, 2, 175, new ChieuCongPhap.Mau("U Minh Khóa Hồn", ChieuCongPhap.Kieu.HUT, "Tỏa Liên Trấn Giới", ChieuCongPhap.Kieu.TRAN, 0x5080A0, 0x35E0C0, "SOUL", "&5Âm", "Xích quấn vào hồn chứ không quấn vào người."), VatPham.BACH_COT_TINH, 3, VatPham.QUY_HOA_HACH, 5, VatPham.HUYEN_TINH_THACH, 2),
        DOAN_THUY_DOAN_DAO(Material.IRON_SWORD, "Đoạn Thủy Đoản Đao", 20, 14, 150, PhePhai.TA_DAO, BoCongPhap.CUUDAO, 1, 27, new ChieuCongPhap.Mau("Đoạn Thủy Nhất Trảm", ChieuCongPhap.Kieu.PHI, null, null, 0xC0D0E0, 0x505060, "SWEEP_ATTACK", "&9Thủy", "Chém xuống sông, nước đứng lại một nhịp."), VatPham.U_ANH_THIET, 3, VatPham.TINH_THIET, 4),
        U_ANH_TRONG_DAO(Material.NETHERITE_AXE, "U Ảnh Trọng Đao", 25, 20, 170, PhePhai.TA_DAO, BoCongPhap.CUUDAO, 1, 58, new ChieuCongPhap.Mau("U Ảnh Bổ Sơn", ChieuCongPhap.Kieu.GIANG, null, null, 0x606070, 0xA0A0C0, "LARGE_SMOKE", "&5Âm", "Đao nặng nghìn cân, bóng đao còn nặng hơn."), VatPham.U_ANH_THIET, 6, VatPham.HUYEN_THIET, 4),
        CUU_U_TRAM_HON_DAO(Material.NETHERITE_SWORD, "Cửu U Trảm Hồn Đao", 39, 28, 210, PhePhai.TA_DAO, BoCongPhap.CUUDAO, 2, 215, new ChieuCongPhap.Mau("Cửu U Trảm", ChieuCongPhap.Kieu.PHI, "Trảm Hồn Liên Đao", ChieuCongPhap.Kieu.SONG, 0x9090A0, 0x8A2BE2, "SOUL", "&5Âm", "Một đao chín tầng u minh, chém người chém cả bóng."), VatPham.U_ANH_THIET, 10, VatPham.YEU_DAN_NHI_GIAI, 2, VatPham.HUYEN_TINH_THACH, 3),
        DUONG_TRUNG_HO_LO(Material.HONEY_BOTTLE, "Dưỡng Trùng Hồ Lô", 17, 16, 150, PhePhai.TA_DAO, BoCongPhap.TRUNG, 1, 28, new ChieuCongPhap.Mau("Trùng Triều Phệ Địch", ChieuCongPhap.Kieu.HUT, null, null, 0xF5B700, 0x805000, "WAX_ON", "&eKim", "Áp tai vào nghe tiếng ngàn trùng gặm vàng."), VatPham.TRUNG_XAC_VANG, 5, VatPham.MOC_LINH, 2),
        KIM_TRUNG_CHAM(Material.GOLD_NUGGET, "Kim Trùng Châm", 22, 16, 140, PhePhai.TA_DAO, BoCongPhap.TRUNG, 1, 54, new ChieuCongPhap.Mau("Kim Trùng Vạn Châm", ChieuCongPhap.Kieu.PHI, null, null, 0xFFD020, 0xA060FF, "CRIT", "&eKim", "Châm là ngòi trùng, độc là máu trùng."), VatPham.TU_KIM_DOC_TUYEN, 3, VatPham.TRUNG_XAC_VANG, 3),
        TU_KIM_TRUNG_HAP(Material.ENDER_CHEST, "Tử Kim Trùng Hạp", 35, 26, 210, PhePhai.TA_DAO, BoCongPhap.TRUNG, 2, 190, new ChieuCongPhap.Mau("Tử Kim Trùng Triều", ChieuCongPhap.Kieu.MUA, "Trùng Giáp Hộ Thể", ChieuCongPhap.Kieu.HO, 0xF5B700, 0xA060FF, "WAX_ON", "&eKim", "Hạp mở một khe, trời tối đi một nửa."), VatPham.TU_KIM_DOC_TUYEN, 6, VatPham.TRUNG_XAC_VANG, 8, VatPham.YEU_DAN_NHI_GIAI, 2);

        final Material mat;
        final String ten, moTa;
        final KyNangLoai kyNang;
        final double gocSt;
        final int linhLuc, doBenMax, giamThuongPct;
        final VatPham nguyenLieu;
        final int slNguyenLieu;
        final long giaLt;
        PhePhai phe = PhePhai.TRUNG_LAP; final BoCongPhap bo; final int cg; final ChieuCongPhap.Mau mau; final java.util.Map<VatPham, Integer> vl = new java.util.LinkedHashMap<>();

        /** Pháp khí công pháp: chiêu dựng theo mẫu ở ChieuCongPhap. */
        Loai(Material mat, String ten, double gocSt, int linhLuc, int doBenMax, PhePhai phe, BoCongPhap bo, int cg, long giaLt, ChieuCongPhap.Mau mau, Object... vl) {
            this.mat = mat; this.ten = ten; this.kyNang = KyNangLoai.CONG_PHAP; this.gocSt = gocSt; this.linhLuc = linhLuc; this.doBenMax = doBenMax; this.giamThuongPct = 0; this.moTa = mau.k1().moTa; this.giaLt = giaLt;
            this.phe = phe; this.bo = bo; this.cg = cg; this.mau = mau; for (int i = 0; i < vl.length; i += 2) this.vl.put((VatPham) vl[i], (Integer) vl[i + 1]); this.nguyenLieu = (VatPham) vl[0]; this.slNguyenLieu = (Integer) vl[1];
        }
        Loai(Material mat, String ten, KyNangLoai kyNang, double gocSt, int linhLuc, int doBenMax, int giamThuongPct,
             String moTa, VatPham nguyenLieu, int slNguyenLieu, long giaLt) {
            this.mat = mat;
            this.ten = ten;
            this.kyNang = kyNang;
            this.gocSt = gocSt;
            this.linhLuc = linhLuc;
            this.doBenMax = doBenMax;
            this.giamThuongPct = giamThuongPct;
            this.moTa = moTa;
            this.nguyenLieu = nguyenLieu;
            this.slNguyenLieu = slNguyenLieu;
            this.giaLt = giaLt; this.bo = null; this.cg = 1; this.mau = null; this.vl.put(nguyenLieu, slNguyenLieu);
            this.phe = switch (ten) { case "Thanh Phong Kiếm", "Lưu Quang Kiếm", "Lôi Văn Trùy", "Lôi Lệnh", "Phách Hồn Chung", "Bát Quái Kính" -> PhePhai.CHINH_DAO; case "Huyết Ảnh Rìu", "Phệ Kim Trùng Thương" -> PhePhai.TA_DAO; default -> PhePhai.TRUNG_LAP; };
        }
        String tenChieu() { return mau == null ? kyNang.ten : mau.ten1(); }

        boolean laThuan() { return this == HO_THAN_THUAN || this == HUYEN_QUANG_THUAN; }
        boolean laPhiKiem() { return this == THANH_PHONG_KIEM || this == LUU_QUANG_KIEM; }
    }

    static NamespacedKey K_LOAI, K_BEN, K_BEN_MAX, K_CHU_ID, K_CHU_TEN;

    static final class PhienLoiLenh {
        final UUID chuId;
        final UUID mucTieuId;
        ItemDisplay anHien;
        long lanDanhCuoi;
        PhienLoiLenh(UUID chuId, UUID mucTieuId) {
            this.chuId = chuId;
            this.mucTieuId = mucTieuId;
        }
    }

    /** Trạng thái phi kiếm hộ chủ (bay trên đỉnh đầu / quanh người, tự lao ra chém địch áp sát). */
    static final class PhienPhiKiem {
        final UUID chuId;
        final Loai loai;
        ItemDisplay hien;
        double pha; // 0..1 tiến độ phóng lên đỉnh đầu
        UUID dangTanCong;
        long lanChemCuoi;
        Location viTriHien;

        PhienPhiKiem(UUID chuId, Loai loai, Location batDau) {
            this.chuId = chuId;
            this.loai = loai;
            this.viTriHien = batDau;
        }
    }

    private final TuTienPlugin pl;
    private final Map<UUID, PhienLoiLenh> phienLoi = new HashMap<>();
    private final Map<UUID, PhienPhiKiem> phiKiemHoChu = new HashMap<>();
    private BukkitTask taskTick;
    private int tickDem = 0;

    PhapKhi(TuTienPlugin pl) {
        this.pl = pl;
        K_LOAI = new NamespacedKey(pl, "tt_pk_loai");
        K_BEN = new NamespacedKey(pl, "tt_pk_ben");
        K_BEN_MAX = new NamespacedKey(pl, "tt_pk_ben_max");
        K_CHU_ID = new NamespacedKey(pl, "tt_pk_chu_id");
        K_CHU_TEN = new NamespacedKey(pl, "tt_pk_chu_ten");
        taskTick = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 2L, 2L);
    }

    static Loai docLoai(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(K_LOAI, PersistentDataType.STRING);
        if (s == null) return null;
        try { return Loai.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    static boolean laPhapKhi(ItemStack it) { return docLoai(it) != null; }

    static int docBen(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        return it.getItemMeta().getPersistentDataContainer().getOrDefault(K_BEN, PersistentDataType.INTEGER, 0);
    }

    static int docBenMax(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        return it.getItemMeta().getPersistentDataContainer().getOrDefault(K_BEN_MAX, PersistentDataType.INTEGER, 100);
    }

    static String docChuId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(K_CHU_ID, PersistentDataType.STRING);
    }

    static String docChuTen(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(K_CHU_TEN, PersistentDataType.STRING);
    }

    static ItemStack tao(Loai l) {
        return tao(l, l.doBenMax, null, null);
    }

    static ItemStack tao(Loai l, int ben, String chuId, String chuTen) {
        ItemStack it = new ItemStack(l.mat);
        capNhatMeta(it, l, Math.max(0, Math.min(l.doBenMax, ben)), chuId, chuTen);
        return it;
    }

    /** Viết lại mô tả theo mẫu mới cho đồ phát hành từ bản trước. */
    static void lamMoi(ItemStack it) { Loai l = docLoai(it); if (l != null) capNhatMeta(it, l, docBen(it), docChuId(it), docChuTen(it)); }

    /** Ngũ hành, khí chất, nơi rơi, rồi các dòng mô tả chiêu. */
    private static String[] moTaRieng(Loai l) {
        return switch (l) {
            case THANH_PHONG_KIEM -> new String[]{"&aMộc", "Kiếm nhẹ như gió sớm, chưa thấy bóng đã nghe tiếng.", "Thảo Dược Cốc, tán tu", "Hộ chủ: bay trên đầu, tự chém địch áp sát", "Chiêu: boomerang xuyên địch, chém cả lượt đi lẫn lượt về"};
            case LUU_QUANG_KIEM -> new String[]{"&eKim", "Một vệt sáng vàng, đi rồi mới biết là kiếm.", "Tán tu", "Hộ chủ: quỹ đạo số 8, tự bắn tia quang ảnh", "Chiêu: hóa quang ảnh lướt lên trời né đòn"};
            case PHA_QUAN_TRUY -> new String[]{"&eKim", "Một trùy phá trận, ngàn quân dạt lối.", "Núi cao, băng tuyết", "Ném trùy khổng lồ xoay ngang tầm 20 ô,", "nổ sóng xung kích 5.5 ô hất tung và đẩy lùi"};
            case LOI_VAN_TRUY -> new String[]{"&dLôi", "Vân sét khắc trên thân trùy, trời quang cũng nghe sấm.", "Dạ Xoa Lôi Ưng (núi cao, ban đêm)", "Trùy tụ điện trên cao rồi giáng xuống nổ 3 vòng sóng lôi", "Khắc oán linh ma đạo (+50% sát thương)"};
            case TRAN_NHAC_AN -> new String[]{"&6Thổ", "Trong ấn giấu một ngọn núi, rơi xuống là hết đường lui.", "Cổ Chiến Trường", "Ấn phóng to 4.5 lần kèm vòng trận cảnh báo rồi nghiền nát"};
            case HUYEN_THIET_AN -> new String[]{"&6Thổ", "Bốn mảnh huyền thiết, khép lại thành nấm mồ.", "Badlands", "4 mảnh ấn hội tụ ép xuống, hút gom địch vào tâm và làm chậm"};
            case KHAI_SON_RIU -> new String[]{"&6Thổ", "Một rìu bổ xuống, đại địa nứt toác.", "Tán tu", "Chém bán nguyệt, khe nứt địa chấn chạy dài 12 ô"};
            case HUYET_ANH_RIU -> new String[]{"&5Âm", "Lưỡi rìu khát máu, càng chém càng đỏ.", "Hỏa Diễm Ma Quật, Nether", "2 lưỡi huyết ảnh xoay quanh thân 4 giây", "Chém địch áp sát và hút huyết hồi máu"};
            case HO_THAN_THUAN -> new String[]{"&eKim", "Thuẫn nhỏ lượn quanh thân, đỡ thay chủ một kiếp.", "", "Bay quanh thân, chịu thay 35% sát thương", "Hao độ bền mỗi lần đỡ, về 0 thì vỡ"};
            case HUYEN_QUANG_THUAN -> new String[]{"&9Thủy", "Huyền quang lưu chuyển, đao kiếm khó phạm.", "Hỏa Diễm Ma Quật, Tiên Phủ Tàn Tích", "Bay quanh thân, chịu thay 50% sát thương", "Bền gần gấp đôi Hộ Thân Thuẫn"};
            case LOI_LENH -> new String[]{"&dLôi", "Lệnh vừa giơ, cửu thiên có tiếng đáp.", "Tiên Phủ Tàn Tích", "Ấn lệnh xoay trên đầu địch, giáng Thiên Lôi liên tục", "tới khi địch chết hoặc cạn linh lực", "Khắc oán linh ma đạo (+50% sát thương)"};
            case TRAM_TIEN_PHIEN -> new String[]{"&aMộc", "Phiến khẽ lay, cuồng phong đã tới trước mặt.", "Rừng trúc, Thảo Dược Cốc", "3 luồng cuồng phong hình nón 12 ô, đẩy lùi địch"};
            case PHU_TRAN_CO -> new String[]{"&aMộc", "Đàn chưa dứt khúc, hồn đã lìa thân.", "", "3 vòng sóng âm chấn hồn, làm chậm diện rộng"};
            case DOAT_MENH_TIEN -> new String[]{"&eKim", "Năm đạo ngân quang, không đạo nào trượt.", "Tán tu", "Phóng liên hoàn 5 phi tiêu xuyên giáp tốc độ cao"};
            case XICH_HOA_TIEN -> new String[]{"&cHỏa", "Roi lửa uốn mình như rồng, quấn đâu cháy đó.", "Nether, Hỏa Diễm Ma Quật", "Roi lửa hình sin 14 ô, gây bỏng và kéo nhẹ mục tiêu"};
            case HAN_BANG_THUONG -> new String[]{"&9Thủy", "Mũi thương chưa chạm, sương đã đóng trên mi.", "Vùng băng tuyết", "Đâm xuyên 3 đoạn băng thương, sương giá làm chậm"};
            case PHACH_HON_CHUNG -> new String[]{"&6Thổ", "Một hồi chuông, vạn quỷ im bặt.", "Cổ Chiến Trường", "Linh chung lơ lửng rung 3 hồi sóng âm chấn hồn", "Khắc oán linh ma đạo (+50% sát thương)"};
            case BAT_QUAI_KINH -> new String[]{"&eKim", "Tám quẻ xoay vần, sát chiêu trả lại người ra chiêu.", "Tiên Phủ Tàn Tích", "Dựng gương giảm 60% sát thương 20-60 giây", "và bắn tia quang phản chiếu"};
            case PHE_KIM_TRUNG_THUONG -> new String[]{"&eKim", "Thân thương rỗng, bên trong vạn trùng đói vàng.", "", "Phóng thương xuyên 14 ô rồi thu về, +35% lên hộ thuẫn", "Tu Phệ Kim Trùng Kinh: mỗi đòn +6 Trùng Số,", "phân thân đang hiện cùng lao vào hợp kích"};
            default -> new String[]{l.mau.nguHanh(), l.mau.khiChat(), nguonRoi(l), l.mau.ten1() + ": " + l.mau.k1().moTa, l.mau.ten2() == null ? "Đeo ở /phabao để ra chiêu bằng phím" : l.mau.ten2() + ": " + l.mau.k2().moTa};
        };
    }

    private static String nguonRoi(Loai l) { return l.phe == PhePhai.TA_DAO ? "Tán tu ma đạo cùng công pháp" : "Tán tu chính đạo cùng công pháp"; }
    private static String thoLore(String s) { return s.replaceAll("&[0-9a-fk-or]", ""); }
    static String chuVl(Loai l) { StringBuilder s = new StringBuilder(); l.vl.forEach((v, k) -> s.append(s.length() == 0 ? "" : ", ").append(k).append(" ").append(thoLore(v.ten))); return s.toString(); }

    private static void capNhatMeta(ItemStack it, Loai l, int ben, String chuId, String chuTen) {
        ItemMeta m = it.getItemMeta();
        if (m == null) return;
        m.setDisplayName(T.c("&e&l" + l.ten));
        List<String> lore = new ArrayList<>();
        String[] mt = moTaRieng(l); String gach = "&8────────────────────";
        lore.add("&8✦ Phân loại: Pháp Khí " + (l.cg >= 2 ? "Trúc Cơ" : "Luyện Khí") + " " + l.phe.nhan()); if (l.bo != null) lore.add("&7Công pháp: " + l.bo.mau + l.bo.ten);
        lore.add("&7Phẩm chất: " + (l.cg >= 2 ? "&6&lCực Phẩm" : l.giaLt < 40 ? "&bHạ Phẩm" : l.giaLt < 60 ? "&dTrung Phẩm" : "&5Thượng Phẩm") + " &8| &7Ngũ hành: " + mt[0]);
        lore.add("&7&o\"" + mt[1] + "\"");
        lore.add(gach);
        if (l.gocSt > 0) lore.add("&c⚔ Uy lực: &f" + T.so(l.gocSt) + " &8(tăng theo cảnh giới)");
        if (l.giamThuongPct > 0) lore.add("&9🛡 Chịu thay sát thương: &f" + l.giamThuongPct + "%");
        lore.add("&7Độ bền: " + (ben * 5 < l.doBenMax ? "&c" : "&f") + ben + "/" + l.doBenMax);
        lore.add(gach);
        lore.add("&b✧ Chiêu thức: " + l.kyNang.mau + l.tenChieu() + (l.linhLuc > 0 ? " &8(Tốn: " + T.so(l.linhLuc / 2.0) + "% LL, cảnh giới cao giảm mạnh)" : ""));
        for (int k = 3; k < mt.length; k++) lore.add("&7" + mt[k]);
        if (chuId == null || chuId.isEmpty()) lore.add("&e[Cách dùng]: &fShift + chuột phải để nhỏ máu nhận chủ");
        else lore.add("&e[Cách dùng]: &f" + (l.laThuan() ? "Đeo tại /phapkhi" : l.laPhiKiem() ? "Chuột phải: hộ chủ | Shift + chuột phải: chiêu" : l == Loai.LOI_LENH ? "Chuột phải: gọi lôi | Shift + chuột phải: thu hồi" : "Chuột phải"));
        lore.add("&d[Đeo]: &fÔ " + (OTrangBi.oCua(l) + 1) + " ở /phabao &7để bay quanh thân, dùng chiêu bằng phím F");
        lore.add(gach);
        lore.add("&7Nguồn gốc: " + (l == Loai.PHE_KIM_TRUNG_THUONG ? "Rèn tại Linh Trùng Sư (1 Trùng Noãn, 8 Tinh Thiết)" : "Rèn tại /luyenkhi (" + chuVl(l) + ", " + l.giaLt + " LT)"));
        if (!mt[2].isEmpty()) lore.add("&7Rơi tại: " + mt[2]);
        lore.add(chuId != null && !chuId.isEmpty() ? "&a✦ Chủ nhân: &f" + (chuTen == null ? "Đã nhận chủ" : chuTen) : "&c⚠ Chưa nhận chủ!");
        lore.add("&cYêu cầu: " + (l.cg >= 2 ? "Trúc Cơ" : "Luyện Khí")); if (l.phe != PhePhai.TRUNG_LAP) lore.add("&8Kẻ khác phe dùng thì uy lực giảm 25%");
        m.setLore(lore.stream().map(T::c).toList());
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) m.addEnchant(glow, 1, true);
        PersistentDataContainer d = m.getPersistentDataContainer();
        d.set(K_LOAI, PersistentDataType.STRING, l.name());
        d.set(K_BEN, PersistentDataType.INTEGER, ben);
        d.set(K_BEN_MAX, PersistentDataType.INTEGER, l.doBenMax);
        if (chuId != null && !chuId.isEmpty()) {
            d.set(K_CHU_ID, PersistentDataType.STRING, chuId);
            d.set(K_CHU_TEN, PersistentDataType.STRING, chuTen == null ? "" : chuTen);
        }
        it.setItemMeta(m);
    }

    /** Pháp khí gốc Luyện Khí: điểm linh lực trong bảng đổi ra % rồi giảm theo mức vượt cảnh giới. */
    double ton(Player p, NguoiChoi n, Loai l) { return l.linhLuc <= 0 ? 0 : Luat.tonDiem(l.linhLuc, 1, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc()); }

    static void haoBen(ItemStack it) { Loai l = docLoai(it); if (l != null) capNhatMeta(it, l, Math.max(0, docBen(it) - 1), docChuId(it), docChuTen(it)); }
    boolean dangHoChu(UUID id) { return phiKiemHoChu.containsKey(id); }
    void thuPhiKiem(UUID id) { xoaPhiKiem(id); }

    /** Xử lý khi người chơi tương tác (Chuột phải / Shift+Chuột phải) với Pháp Khí. */
    boolean suDung(Player p, ItemStack it) {
        Loai l = docLoai(it);
        if (l == null) return false;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.isDead()) return true;

        String chuId = docChuId(it);
        String chuTen = docChuTen(it);

        // Chưa nhận chủ -> Shift + Chuột phải để nhỏ máu nhận chủ
        if (chuId == null || chuId.isEmpty()) {
            if (p.isSneaking()) {
                int ben = docBen(it);
                capNhatMeta(it, l, ben <= 0 ? l.doBenMax : ben, p.getUniqueId().toString(), p.getName());
                HieuUng.vongXoan(p.getLocation().add(0, 1.0, 0), "DAMAGE_INDICATOR", 1.2, 20, 1.0);
                p.getWorld().playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.4f);
                T.gui(p, "&a&l✦ NHẬN CHỦ THÀNH CÔNG! &f" + l.ten + " &ađã kết huyết khế với ngươi!");
            } else {
                T.gui(p, "&ePháp khí chưa nhận chủ! Hãy &fShift + Chuột phải &eđể nhỏ máu nhận chủ.");
            }
            return true;
        }

        // Đã có chủ nhưng không phải người cầm
        if (!chuId.equals(p.getUniqueId().toString())) {
            T.gui(p, "&cPháp khí này đã nhận chủ (&f" + chuTen + "&c), ngươi không thể thôi động!");
            return true;
        }

        // Lôi Lệnh: Shift+chuột phải để tắt đánh dấu
        if (l == Loai.LOI_LENH && p.isSneaking() && phienLoi.containsKey(p.getUniqueId())) {
            xoaLoiLenh(p.getUniqueId());
            T.gui(p, "&eĐã thu hồi &dLôi Lệnh&e.");
            return true;
        }

        if (l.laThuan()) {
            menuTrangBi(p);
            return true;
        }

        // Phi Kiếm: Chuột phải (không Shift) để phóng lên đỉnh đầu / thu hồi hộ chủ
        if (l.laPhiKiem() && !p.isSneaking()) {
            PhienPhiKiem cu = phiKiemHoChu.get(p.getUniqueId());
            if (cu != null && cu.loai == l) {
                xoaPhiKiem(p.getUniqueId());
                p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.7f, 1.7f);
                pl.thanhNho(p, "&e✦ Đã thu hồi &f" + l.ten + " &evề tay.");
                return true;
            }
            if (pl.batTat.chan(p, n, "PB:" + l.name() + ":2")) return true;
            int ben = docBen(it);
            if (ben <= 0) {
                T.gui(p, "&cPháp khí đã hư hại nặng! Hãy sửa tại &f/phapkhi &choặc &f/luyenkhi&c.");
                return true;
            }
            if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < ton(p, n, l)) {
                pl.thanhNho(p, "&cThiếu linh lực cho " + l.ten + ": " + T.soLon(n.linhLuc) + "/" + T.soLon(ton(p, n, l)));
                return true;
            }
            if (p.getGameMode() != GameMode.CREATIVE) {
                n.linhLuc = Math.max(0, n.linhLuc - ton(p, n, l));
                capNhatMeta(it, l, Math.max(0, ben - 1), chuId, chuTen);
            }
            batPhiKiemHoChu(p, l);
            return true;
        }

        if (pl.khongGian.trongVungBaoVe(p.getLocation())) {
            T.gui(p, "&cChủ Thành cấm động thủ!");
            return true;
        }

        if (pl.batTat.chan(p, n, "PB:" + l.name() + ":1")) return true;
        if (n.canhGioi < l.cg) { T.gui(p, "&cCảnh giới chưa đủ để thôi động &f" + l.ten + "&c."); return true; }
        int ben = docBen(it);
        if (ben <= 0) {
            T.gui(p, "&cPháp khí đã hư hại nặng! Hãy sửa tại &f/phapkhi &choặc &f/luyenkhi&c.");
            return true;
        }

        // Linh lực gần như không tốn ở cảnh giới cao nên pháp khí cầm tay cũng cần hồi chiêu
        String khoa = l.name() + ":1"; long gio = System.currentTimeMillis(), het = n.choPhaBao.getOrDefault(khoa, 0L), cho = (long) (1000 * pl.getConfig().getDouble("phap-bao-bay.phap-khi-hoi-giay", 4));
        if (n.camLangDen > gio) { pl.thanhNho(p, "&5Bị sóng âm chấn hồn, chưa thể thôi động pháp khí!"); return true; }
        if (l != Loai.LOI_LENH && !n.boHoiChieu && het > gio) { if (cho - (het - gio) > 400) pl.thanhNho(p, "&c" + l.tenChieu() + " còn " + T.so((het - gio) / 1000.0) + "s"); return true; }
        if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < ton(p, n, l)) {
            pl.thanhNho(p, "&cThiếu linh lực cho " + l.ten + ": " + T.soLon(n.linhLuc) + "/" + T.soLon(ton(p, n, l)));
            return true;
        }
        if (l != Loai.LOI_LENH && !n.boHoiChieu) n.choPhaBao.put(khoa, gio + cho);
        if (p.getGameMode() != GameMode.CREATIVE) {
            n.linhLuc = Math.max(0, n.linhLuc - ton(p, n, l));
        }

        pl.thiTrien.ghiHe(p, OTrangBi.he(l.name()));
        thiTrien(p, l, 1, l.gocSt * 1.1 * pl.luat.chiSo(n).kyNang() * PhaBao.nhanKyNang(p));

        if (p.getGameMode() != GameMode.CREATIVE && l != Loai.LOI_LENH) {
            capNhatMeta(it, l, Math.max(0, ben - 1), chuId, chuTen);
        }
        return true;
    }

    /** Tung chiêu k của pháp khí, không xét linh lực và độ bền. Dùng chung cho cầm tay, ô trang bị và bắn thử. */
    boolean thiTrien(Player p, Loai l, int k, double luc) {
        if (l.phe.doi(PhePhai.cua(pl.kho.lay(p.getUniqueId())))) luc *= 0.75;
        if (l.mau != null) { if (!pl.congPhapKhi.dung(p, l, k, luc)) return false; pl.phapBaoBay.phanUng(p, l.name(), null, 1.6, 26); return true; }
        if (l.laPhiKiem() && k == 2) { if (phiKiemHoChu.containsKey(p.getUniqueId())) xoaPhiKiem(p.getUniqueId()); else batPhiKiemHoChu(p, l); return true; }
        if (l == Loai.LOI_LENH && phienLoi.containsKey(p.getUniqueId())) { xoaLoiLenh(p.getUniqueId()); return true; }
        switch (l) {
            case THANH_PHONG_KIEM -> kichHoatThanhPhongTram(p, l, luc);
            case LUU_QUANG_KIEM -> kichHoatLuuQuangDon(p, l, luc);
            case PHA_QUAN_TRUY -> kichHoatPhaQuanTruy(p, l, luc);
            case LOI_VAN_TRUY -> kichHoatLoiVanTruy(p, l, luc);
            case TRAN_NHAC_AN -> kichHoatTranNhacAn(p, l, luc);
            case HUYEN_THIET_AN -> kichHoatHuyenThietAn(p, l, luc);
            case KHAI_SON_RIU -> kichHoatKhaiSonRiu(p, l, luc);
            case HUYET_ANH_RIU -> kichHoatHuyetAnhRiu(p, l, luc);
            case LOI_LENH -> kichHoatLoiLenh(p);
            case PHE_KIM_TRUNG_THUONG -> pl.pheKimTrung.xuyenPha(p, luc);
            case HO_THAN_THUAN, HUYEN_QUANG_THUAN -> { return false; }
            default -> { return pl.chieuPhapBao.phapKhi(p, l, k, luc); }
        }
        pl.phapBaoBay.phanUng(p, l.name(), null, 1.6, 26);
        return true;
    }

    /** Khởi động Phi Kiếm bay vọt lên đỉnh đầu rồi quay quanh thân bảo vệ chủ. */
    private void batPhiKiemHoChu(Player p, Loai l) {
        xoaPhiKiem(p.getUniqueId());
        Location start = p.getEyeLocation().clone().add(p.getLocation().getDirection().multiply(0.8));
        PhienPhiKiem pk = new PhienPhiKiem(p.getUniqueId(), l, start);
        pk.hien = taoDisplay(start, l.mat, 1.15f);
        phiKiemHoChu.put(p.getUniqueId(), pk);
        HieuUng.vongXoan(p.getLocation(), l == Loai.LUU_QUANG_KIEM ? "WAX_ON" : "CLOUD", 1.5, 22, 2.2);
        p.getWorld().playSound(p.getLocation(), "item.trident.throw", 0.9f, 1.6f);
        pl.thanhNho(p, "&b&l✦ " + l.ten + " &7đã phóng lên đỉnh đầu hộ chủ! &8(Chuột phải lần nữa để thu)");
    }

    /** 1. THANH PHONG KIẾM (Shift+CP): Phóng kiếm xoay xuyên địch rồi boomerang quay về tay chủ. */
    private void kichHoatThanhPhongTram(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        w.playSound(mat, "item.trident.throw", 1.0f, 1.45f);
        ItemDisplay fDisp = taoDisplay(mat.clone().add(huong), l.mat, 1.45f);
        Set<UUID> trungDi = new HashSet<>();
        Set<UUID> trungVe = new HashSet<>();
        new BukkitRunnable() {
            int buoc = 0;
            Location cur = mat.clone().add(huong);
            boolean dangVe = false;

            @Override public void run() {
                buoc++;
                if (!p.isOnline() || p.isDead()) { if (fDisp != null) fDisp.remove(); cancel(); return; }
                if (!dangVe) {
                    cur.add(huong.clone().multiply(1.65));
                    if (buoc >= 14 || cur.getBlock().getType().isSolid()) dangVe = true;
                } else {
                    Location dichVe = p.getEyeLocation();
                    Vector ve = dichVe.toVector().subtract(cur.toVector());
                    if (ve.length() < 1.8 || buoc >= 38) {
                        if (fDisp != null) fDisp.remove();
                        w.playSound(dichVe, "item.trident.return", 0.8f, 1.5f);
                        cancel();
                        return;
                    }
                    cur.add(ve.normalize().multiply(1.9));
                }
                if (fDisp != null && fDisp.isValid()) {
                    fDisp.teleport(cur);
                    fDisp.setTransformation(new Transformation(new Vector3f(),
                            new Quaternionf().rotateY((float) (buoc * 1.15)).rotateX((float) (Math.PI / 2)),
                            new Vector3f(1.45f, 1.45f, 1.45f), new Quaternionf()));
                }
                HieuUng.hat(cur, "CLOUD", 1, 0.08, 0.08, 0.08, 0.01);
                HieuUng.hat(cur, "END_ROD", 1, 0.06, 0.06, 0.06, 0.01);
                Set<UUID> boTrung = dangVe ? trungVe : trungDi;
                for (Entity e : w.getNearbyEntities(cur, 1.7, 1.7, 1.7)) {
                    if (pl.thiTrien.trung(p, e) && e instanceof LivingEntity le && boTrung.add(le.getUniqueId())) {
                        pl.thiTrien.danh(p, le, dangVe ? luc * 0.8 : luc);
                        HieuUng.hat(cur, "SWEEP_ATTACK", 2, 0.2, 0.2, 0.2, 0);
                        w.playSound(cur, "entity.player.attack.sweep", 0.9f, 1.4f);
                    }
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&b✦ Thanh Phong Trảm! &7(Phi kiếm boomerang xuyên mục tiêu)");
    }

    /** 2. LƯU QUANG KIẾM (Shift+CP): Phóng kiếm sáng lên trời kéo chủ lướt quang ảnh. */
    private void kichHoatLuuQuangDon(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        ItemDisplay fDisp = taoDisplay(mat.clone().add(huong), l.mat, 1.5f);
        p.setVelocity(huong.clone().multiply(1.35).setY(Math.max(0.95, huong.getY() + 0.55)));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 120, 0, false, false, false));
        HieuUng.vongXoan(p.getLocation(), "WAX_ON", 2.0, 24, 1.8);
        w.playSound(p.getLocation(), "entity.ender_dragon.flap", 0.9f, 1.7f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || p.isDead() || t > 18) { if (fDisp != null) fDisp.remove(); cancel(); return; }
                Location cur = p.getEyeLocation().clone().add(p.getLocation().getDirection().multiply(1.6));
                if (fDisp != null && fDisp.isValid()) {
                    fDisp.teleport(cur);
                    fDisp.setTransformation(new Transformation(new Vector3f(),
                            new Quaternionf().rotateY((float) (t * 0.85)).rotateZ((float) (Math.PI / 4)),
                            new Vector3f(1.5f, 1.5f, 1.5f), new Quaternionf()));
                }
                HieuUng.hat(p.getLocation().add(0, 0.5, 0), "END_ROD", 4, 0.25, 0.25, 0.25, 0.02);
                HieuUng.hat(cur, "WAX_ON", 2, 0.15, 0.15, 0.15, 0.02);
                for (LivingEntity le : pl.thiTrien.quanh(p, cur, 2.5, null)) {
                    pl.thiTrien.danh(p, le, luc * 0.6);
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&e✦ Lưu Quang Độn! &7(Hóa quang ảnh lướt lên không trung)");
    }

    /** 3. PHÁ QUÂN TRÙY: Trùy khổng lồ xoay ngang lao tới nổ sóng xung kích đẩy lùi. */
    private void kichHoatPhaQuanTruy(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        w.playSound(mat, "entity.iron_golem.attack", 1.1f, 0.7f);
        ItemDisplay fDisp = taoDisplay(mat.clone().add(huong), l.mat, 2.2f);
        new BukkitRunnable() {
            double di = 1.0;
            @Override public void run() {
                di += 1.45;
                Location cur = mat.clone().add(huong.clone().multiply(di));
                if (fDisp != null && fDisp.isValid()) {
                    fDisp.teleport(cur);
                    fDisp.setTransformation(new Transformation(new Vector3f(),
                            new Quaternionf().rotateX((float) (di * 0.95)).rotateY((float) (di * 0.4)),
                            new Vector3f(2.2f, 2.2f, 2.2f), new Quaternionf()));
                }
                HieuUng.hat(cur, "CRIT", 3, 0.25, 0.25, 0.25, 0.05);
                boolean cham = false;
                for (Entity e : w.getNearbyEntities(cur, 1.8, 1.8, 1.8)) {
                    if (pl.thiTrien.trung(p, e)) { cham = true; break; }
                }
                if (cham || di >= 20.0 || cur.getBlock().getType().isSolid()) {
                    if (fDisp != null) fDisp.remove();
                    HieuUng.vongXoan(cur, "EXPLOSION_LARGE", 3.2, 24, 0.2);
                    HieuUng.vongXoan(cur, "CLOUD", 5.2, 30, 0.35);
                    w.playSound(cur, "block.anvil.land", 1.1f, 0.55f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, cur, 5.5, null)) {
                        pl.thiTrien.danh(p, le, luc);
                        Vector day = le.getLocation().toVector().subtract(cur.toVector());
                        if (day.lengthSquared() < 0.01) day = huong.clone();
                        day.setY(0.55).normalize().multiply(1.35);
                        le.setVelocity(day);
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&6✦ Trọng Trùy Phá Trận!");
    }

    /** 4. LÔI VĂN TRÙY: Bay lên tụ điện rồi đập thẳng xuống mục tiêu nổ 3 vòng sóng lôi. */
    private void kichHoatLoiVanTruy(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        RayTraceResult r = w.rayTrace(mat, huong, 26.0, FluidCollisionMode.NEVER, true, 1.2, e -> pl.thiTrien.trung(p, e));
        Location dich = r == null ? mat.clone().add(huong.clone().multiply(16.0)) : r.getHitPosition().toLocation(w);
        Location tren = dich.clone().add(0, 9.5, 0);
        ItemDisplay fDisp = taoDisplay(tren, l.mat, 2.3f);
        w.playSound(tren, "entity.lightning_bolt.thunder", 0.9f, 1.5f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t <= 8) {
                    // Tụ điện trên cao
                    if (fDisp != null && fDisp.isValid()) {
                        fDisp.setTransformation(new Transformation(new Vector3f(),
                                new Quaternionf().rotateY((float) (t * 0.9)).rotateZ((float) (Math.PI / 6)),
                                new Vector3f(2.3f + t * 0.1f, 2.3f + t * 0.1f, 2.3f + t * 0.1f), new Quaternionf()));
                    }
                    HieuUng.vongXoan(tren, "ELECTRIC_SPARK", 2.2 - t * 0.15, 16, 0.5);
                } else if (t <= 14) {
                    double k = (t - 8) / 6.0;
                    Location cur = tren.clone().add(0, -9.5 * k * k, 0);
                    if (fDisp != null && fDisp.isValid()) fDisp.teleport(cur);
                    HieuUng.hat(cur, "ELECTRIC_SPARK", 6, 0.35, 0.35, 0.35, 0.08);
                } else {
                    if (fDisp != null) fDisp.remove();
                    w.strikeLightningEffect(dich);
                    w.playSound(dich, "block.anvil.land", 1.2f, 0.5f);
                    for (int vong = 1; vong <= 3; vong++) {
                        int fv = vong;
                        Bukkit.getScheduler().runTaskLater(pl, () -> {
                            HieuUng.vongXoan(dich, "ELECTRIC_SPARK", fv * 2.2, 22 + fv * 8, 0.3);
                            HieuUng.hat(dich, "EXPLOSION_LARGE", 1, 0.6, 0.3, 0.6, 0.05);
                        }, (long) (vong - 1) * 3L);
                    }
                    for (LivingEntity le : pl.thiTrien.quanh(p, dich, 6.0, null)) {
                        pl.thiTrien.danh(p, le, luc);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 80, 3, false, true, true));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 1, false, true, true));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&d✦ Lôi Văn Oanh Kích!");
    }

    /** 5. TRẤN NHẠC ẤN: Ấn chương phóng to 1.0x -> 4.5x kèm vòng trận cảnh báo rồi rơi sầm xuống. */
    private void kichHoatTranNhacAn(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        RayTraceResult r = w.rayTrace(mat, huong, 24.0, FluidCollisionMode.NEVER, true, 1.0, e -> pl.thiTrien.trung(p, e));
        Location dich = r == null ? mat.clone().add(huong.clone().multiply(16.0)) : r.getHitPosition().toLocation(w);
        Location tren = dich.clone().add(0, 11.0, 0);
        ItemDisplay fDisp = taoDisplay(tren, l.mat, 1.0f);
        w.playSound(dich, "block.beacon.power_select", 1.0f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t <= 10) {
                    float sc = 1.0f + 0.35f * t; // 1.0 -> 4.5
                    if (fDisp != null && fDisp.isValid()) {
                        fDisp.setTransformation(new Transformation(new Vector3f(),
                                new Quaternionf().rotateY((float) (t * 0.25)),
                                new Vector3f(sc, sc * 0.7f, sc), new Quaternionf()));
                    }
                    HieuUng.vongXoan(dich.clone().add(0, 0.15, 0), "WAX_ON", 4.5, 28, 0.1);
                    HieuUng.hat(tren, "CRIT", 4, 0.8, 0.3, 0.8, 0.02);
                } else if (t <= 18) {
                    double k = (t - 10) / 8.0;
                    Location cur = tren.clone().add(0, -11.0 * k * k, 0);
                    if (fDisp != null && fDisp.isValid()) fDisp.teleport(cur);
                    HieuUng.hat(cur, "CAMPFIRE_COSY_SMOKE", 3, 0.9, 0.2, 0.9, 0.02);
                } else {
                    if (fDisp != null) fDisp.remove();
                    HieuUng.vongXoan(dich, "EXPLOSION_LARGE", 4.5, 30, 0.4);
                    HieuUng.hat(dich, "CAMPFIRE_COSY_SMOKE", 24, 2.0, 0.6, 2.0, 0.05);
                    w.playSound(dich, "block.anvil.land", 1.3f, 0.45f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, dich, 5.8, null)) {
                        pl.thiTrien.danh(p, le, luc);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 100, 4, false, true, true));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 1, false, true, true));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&6✦ Sơn Nhạc Trấn Áp!");
    }

    /** 6. HUYỀN THIẾT ẤN: 4 mảnh huyền thiết ấn xoay hội tụ trên cao rồi ép sầm xuống hút gom địch vào tâm. */
    private void kichHoatHuyenThietAn(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        RayTraceResult r = w.rayTrace(mat, huong, 24.0, FluidCollisionMode.NEVER, true, 1.0, e -> pl.thiTrien.trung(p, e));
        Location dich = r == null ? mat.clone().add(huong.clone().multiply(16.0)) : r.getHitPosition().toLocation(w);
        List<ItemDisplay> bonManh = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double ang = i * Math.PI / 2;
            Location pLoc = dich.clone().add(Math.cos(ang) * 4.5, 7.0, Math.sin(ang) * 4.5);
            ItemDisplay d = taoDisplay(pLoc, l.mat, 1.9f);
            if (d != null) bonManh.add(d);
        }
        w.playSound(dich, "block.respawn_anchor.charge", 1.0f, 0.6f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t <= 16) {
                    double k = t / 16.0;
                    double rad = 4.5 * (1.0 - k * 0.85);
                    double y = 7.0 * (1.0 - k * k);
                    for (int i = 0; i < bonManh.size(); i++) {
                        ItemDisplay d = bonManh.get(i);
                        if (!d.isValid()) continue;
                        double ang = i * Math.PI / 2 + t * 0.35;
                        Location l2 = dich.clone().add(Math.cos(ang) * rad, Math.max(0.5, y), Math.sin(ang) * rad);
                        d.teleport(l2);
                        d.setTransformation(new Transformation(new Vector3f(),
                                new Quaternionf().rotateY((float) (-ang)),
                                new Vector3f(1.9f, 1.9f, 1.9f), new Quaternionf()));
                        HieuUng.hat(l2, "LARGE_SMOKE", 2, 0.2, 0.2, 0.2, 0.01);
                    }
                    HieuUng.vongXoan(dich.clone().add(0, 0.2, 0), "PORTAL", rad + 0.8, 16, 0.2);
                } else {
                    for (ItemDisplay d : bonManh) d.remove();
                    HieuUng.vongXoan(dich, "EXPLOSION_LARGE", 3.8, 28, 0.4);
                    HieuUng.hat(dich, "SOUL_FIRE_FLAME", 30, 1.6, 0.8, 1.6, 0.08);
                    w.playSound(dich, "entity.warden.sonic_boom", 0.9f, 0.7f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, dich, 6.5, null)) {
                        pl.thiTrien.danh(p, le, luc);
                        Vector hut = dich.toVector().subtract(le.getLocation().toVector());
                        if (hut.lengthSquared() > 0.2) le.setVelocity(hut.normalize().multiply(0.95).setY(0.25));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 90, 4, false, true, true));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, true, true));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&8✦ Huyền Thiết Trọng Áp!");
    }

    /** 7. KHAI SƠN RÌU: Chém bổ dọc bán nguyệt rồi tạo khe nứt địa chấn chạy dài 12 block. */
    private void kichHoatKhaiSonRiu(Player p, Loai l, double luc) {
        Location goc = p.getEyeLocation();
        Vector flat = goc.getDirection().setY(0);
        if (flat.lengthSquared() < 0.01) flat = new Vector(0, 0, 1);
        flat.normalize();
        World w = p.getWorld();
        ItemDisplay fDisp = taoDisplay(goc.clone().add(0, 2.2, 0), l.mat, 2.4f);
        w.playSound(goc, "entity.player.attack.sweep", 1.2f, 0.6f);
        Vector fFlat = flat;
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (t <= 7) {
                    double gocBo = -Math.PI / 2.2 + (t / 7.0) * (Math.PI * 0.9);
                    Location riuLoc = p.getLocation().add(0, 1.8, 0)
                            .add(fFlat.clone().multiply(Math.sin(gocBo) * 2.4 + 1.2))
                            .add(0, Math.cos(gocBo) * 2.0, 0);
                    if (fDisp != null && fDisp.isValid()) {
                        fDisp.teleport(riuLoc);
                        float yaw = (float) Math.atan2(-fFlat.getX(), fFlat.getZ());
                        fDisp.setTransformation(new Transformation(new Vector3f(),
                                new Quaternionf().rotateY(-yaw).rotateX((float) gocBo),
                                new Vector3f(2.4f, 2.4f, 2.4f), new Quaternionf()));
                    }
                    HieuUng.hat(riuLoc, "SWEEP_ATTACK", 1, 0.1, 0.1, 0.1, 0);
                } else {
                    if (fDisp != null) fDisp.remove();
                    // Khe nứt địa chấn chạy dài 12 block
                    Location batDau = p.getLocation().add(fFlat.clone().multiply(2.0));
                    for (int i = 0; i < 6; i++) {
                        int fi = i;
                        Bukkit.getScheduler().runTaskLater(pl, () -> {
                            Location nut = batDau.clone().add(fFlat.clone().multiply(fi * 2.0));
                            HieuUng.hat(nut.clone().add(0, 0.3, 0), "EXPLOSION_LARGE", 1, 0.3, 0.2, 0.3, 0.02);
                            HieuUng.hat(nut.clone().add(0, 0.4, 0), "CAMPFIRE_COSY_SMOKE", 8, 0.6, 0.4, 0.6, 0.04);
                            w.playSound(nut, "block.stone.break", 1.0f, 0.65f);
                            for (LivingEntity le : pl.thiTrien.quanh(p, nut, 2.8, null)) {
                                pl.thiTrien.danh(p, le, luc * 0.9);
                                le.setVelocity(new Vector(le.getVelocity().getX(), 0.55, le.getVelocity().getZ()));
                            }
                        }, (long) i * 2L);
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&f✦ Khai Sơn Liệt Địa!");
    }

    /** 8. HUYẾT ẢNH RÌU: 2 lưỡi huyết ảnh xoay tròn cực nhanh quanh thân chủ 4s, chém địch & hút máu. */
    private void kichHoatHuyetAnhRiu(Player p, Loai l, double luc) {
        World w = p.getWorld();
        ItemDisplay d1 = taoDisplay(p.getLocation().add(1.8, 1.0, 0), l.mat, 1.45f);
        ItemDisplay d2 = taoDisplay(p.getLocation().add(-1.8, 1.0, 0), l.mat, 1.45f);
        w.playSound(p.getLocation(), "entity.wither.shoot", 0.9f, 1.3f);
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                if (!p.isOnline() || p.isDead() || t > 40) { // 40 * 2 tick = 4s
                    if (d1 != null) d1.remove();
                    if (d2 != null) d2.remove();
                    cancel();
                    return;
                }
                double ang = t * 0.55;
                Location c1 = p.getLocation().add(Math.cos(ang) * 2.2, 1.1, Math.sin(ang) * 2.2);
                Location c2 = p.getLocation().add(Math.cos(ang + Math.PI) * 2.2, 1.1, Math.sin(ang + Math.PI) * 2.2);
                if (d1 != null && d1.isValid()) {
                    d1.teleport(c1);
                    d1.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) (-ang)), new Vector3f(1.45f, 1.45f, 1.45f), new Quaternionf()));
                }
                if (d2 != null && d2.isValid()) {
                    d2.teleport(c2);
                    d2.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) (-ang + Math.PI)), new Vector3f(1.45f, 1.45f, 1.45f), new Quaternionf()));
                }
                HieuUng.hat(c1, "DAMAGE_INDICATOR", 2, 0.12, 0.12, 0.12, 0.02);
                HieuUng.hat(c2, "DAMAGE_INDICATOR", 2, 0.12, 0.12, 0.12, 0.02);
                if (t % 5 == 0) {
                    int soTrung = 0;
                    for (LivingEntity le : pl.thiTrien.quanh(p, p.getLocation(), 3.6, null)) {
                        pl.thiTrien.danh(p, le, luc * 0.42);
                        HieuUng.hat(le.getLocation().add(0, 1.0, 0), "SWEEP_ATTACK", 1, 0.1, 0.1, 0.1, 0);
                        soTrung++;
                    }
                    if (soTrung > 0) {
                        double maxHp = pl.mauToiDa(p);
                        p.setHealth(Math.min(maxHp, p.getHealth() + soTrung * maxHp * 0.03));
                        w.playSound(p.getLocation(), "entity.player.attack.sweep", 0.7f, 1.5f);
                    }
                }
            }
        }.runTaskTimer(pl, 0L, 2L);
        pl.thanhNho(p, "&c✦ Huyết Ảnh Toàn Phong! &7(Huyết ảnh hộ thân & hút máu 4s)");
    }

    /** 9. LÔI LỆNH: Đánh dấu trực tiếp kẻ thù & triệu hoán ấn lệnh 3D xoay trên đỉnh đầu mục tiêu. */
    private void kichHoatLoiLenh(Player p) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        RayTraceResult r = p.getWorld().rayTrace(mat, huong, 55.0, FluidCollisionMode.NEVER, true, 1.5, e -> pl.thiTrien.trung(p, e));
        if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
            T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để đánh dấu bằng &dLôi Lệnh&c!");
            return;
        }
        xoaLoiLenh(p.getUniqueId());
        PhienLoiLenh ph = new PhienLoiLenh(p.getUniqueId(), target.getUniqueId());
        ph.anHien = taoDisplay(target.getLocation().add(0, 4.2, 0), Material.BLAZE_ROD, 1.8f);
        phienLoi.put(p.getUniqueId(), ph);
        String ten = target instanceof Player q ? q.getName() : (target.getCustomName() != null ? target.getCustomName() : target.getType().name());
        HieuUng.vongXoan(target.getLocation(), "ELECTRIC_SPARK", 2.2, 28, 2.5);
        p.getWorld().playSound(target.getLocation(), "entity.lightning_bolt.thunder", 1.0f, 1.2f);
        T.gui(p, "&d&l✦ LÔI LỆNH KHÓA MỤC TIÊU: &f" + ten + " &7| Thiên lôi bổ liên tục tới khi địch chết hoặc cạn LL! &8(Shift+Chuột phải để dừng)");
    }

    /** Chịu sát thương hộ thân từ Hộ Thân Thuẫn đang trang bị trong /phapkhi. */
    double xuLyHoThanThuan(Player p, NguoiChoi n, double dmg) {
        if (p == null || n == null || dmg <= 0 || n.thuanLoai == null || n.thuanBen <= 0) return dmg;
        Loai l;
        try { l = Loai.valueOf(n.thuanLoai); } catch (IllegalArgumentException e) { return dmg; }
        if (!l.laThuan()) return dmg;
        double giam = dmg * (l.giamThuongPct / 100.0);
        int matBen = Math.max(1, (int) Math.ceil(giam / Math.max(1, pl.mauToiDa(p)) * 12));
        n.thuanBen = Math.max(0, n.thuanBen - matBen);
        HieuUng.vongXoan(p.getLocation().add(0, 0.9, 0), l == Loai.HUYEN_QUANG_THUAN ? "END_ROD" : "ELECTRIC_SPARK", 1.35, 12, 0.4);
        p.getWorld().playSound(p.getLocation(), "item.shield.block", 0.9f, 1.2f);
        if (n.thuanBen <= 0) {
            n.thuanLoai = null;
            n.thuanBen = 0;
            n.thuanBenMax = 0;
            p.getWorld().playSound(p.getLocation(), "entity.item.break", 1.2f, 0.7f);
            T.gui(p, "&4&l⚠ HỘ THÂN THUẪN ĐÃ VỠ NÁT! &7Hãy trang bị thuẫn mới tại &f/phapkhi&7!");
            pl.kho.luu(n);
        } else if (n.thuanBen <= n.thuanBenMax * 0.2) {
            pl.thanhNho(p, "&c⚠ " + l.ten + " sắp vỡ nát! (" + n.thuanBen + "/" + n.thuanBenMax + ")");
        }
        return Math.max(0.0, dmg - giam);
    }

    /** Vòng lặp: xoay Hộ Thân Thuẫn, Phi Kiếm Hộ Chủ, và giáng Thiên Lôi của Lôi Lệnh. */
    private void tick() {
        tickDem++;
        long now = System.currentTimeMillis();

        // 1. Thuẫn ở ô 3 do PhapBaoBay vẽ

        // 2. Phi Kiếm Hộ Chủ (Thanh Phong Kiếm / Lưu Quang Kiếm bay trên đỉnh đầu & quanh người, tự chém địch)
        for (Map.Entry<UUID, PhienPhiKiem> en : new ArrayList<>(phiKiemHoChu.entrySet())) {
            PhienPhiKiem pk = en.getValue();
            Player p = Bukkit.getPlayer(pk.chuId);
            NguoiChoi n = p == null ? null : pl.kho.lay(p.getUniqueId());
            if (p == null || !p.isOnline() || n == null || p.isDead()) {
                xoaPhiKiem(en.getKey());
                continue;
            }
            if (pk.hien == null || !pk.hien.isValid() || !pk.hien.getWorld().equals(p.getWorld())) {
                xoaPhiKiem(en.getKey());
                continue;
            }
            pk.pha = Math.min(1.0, pk.pha + 0.12);
            double goc = tickDem * (pk.loai == Loai.LUU_QUANG_KIEM ? 0.22 : 0.18);
            Location mucTieuBay;
            if (pk.loai == Loai.LUU_QUANG_KIEM) {
                // Quỹ đạo số 8 ánh vàng phía trên & quanh lưng chủ
                double rx = Math.sin(goc) * 1.65;
                double rz = Math.sin(goc * 2.0) * 0.95;
                double ry = 2.15 + Math.cos(goc) * 0.35;
                mucTieuBay = p.getLocation().add(rx, ry, rz);
            } else {
                // Thanh Phong Kiếm bay lượn trên đỉnh đầu rồi quanh người
                double r = pk.pha < 0.7 ? 0.3 : 1.55;
                double ry = pk.pha < 0.7 ? 2.65 : 1.9 + Math.sin(goc * 2.0) * 0.25;
                mucTieuBay = p.getLocation().add(Math.cos(goc) * r, ry, Math.sin(goc) * r);
            }

            // Tự động lao đi chém kẻ địch áp sát (nếu ngoài vùng bảo vệ)
            if (!pl.khongGian.trongVungBaoVe(p.getLocation()) && now - pk.lanChemCuoi > 900L) {
                double tam = pk.loai == Loai.LUU_QUANG_KIEM ? 7.0 : 6.5;
                LivingEntity dichGan = null;
                double minD = tam * tam;
                for (LivingEntity le : pl.thiTrien.quanh(p, p.getLocation(), tam, null)) {
                    double d2 = le.getLocation().distanceSquared(p.getLocation());
                    if (d2 < minD) { minD = d2; dichGan = le; }
                }
                if (dichGan != null) {
                    pk.lanChemCuoi = now;
                    Location dLoc = dichGan.getEyeLocation();
                    pk.hien.teleport(dLoc);
                    double dmg = pk.loai.gocSt * 0.85 * pl.luat.chiSo(n).kyNang();
                    pl.thiTrien.danh(p, dichGan, dmg);
                    HieuUng.hat(dLoc, "SWEEP_ATTACK", 1, 0.1, 0.1, 0.1, 0);
                    HieuUng.hat(dLoc, pk.loai == Loai.LUU_QUANG_KIEM ? "WAX_ON" : "CLOUD", 5, 0.2, 0.2, 0.2, 0.03);
                    p.getWorld().playSound(dLoc, "entity.player.attack.sweep", 0.75f, 1.55f);
                    continue;
                }
            }

            pk.hien.teleport(mucTieuBay);
            pk.hien.setTransformation(new Transformation(
                    new Vector3f(),
                    new Quaternionf().rotateY((float) (-goc)).rotateX((float) (Math.PI / 2)),
                    new Vector3f(1.15f, 1.15f, 1.15f),
                    new Quaternionf()));
            if (tickDem % 2 == 0) {
                HieuUng.hat(mucTieuBay, pk.loai == Loai.LUU_QUANG_KIEM ? "WAX_ON" : "END_ROD", 1, 0.05, 0.05, 0.05, 0.0);
            }
        }

        // 3. Thiên Lôi của Lôi Lệnh bổ mỗi 0.8s + ấn lệnh 3D xoay trên đỉnh đầu mục tiêu
        for (Map.Entry<UUID, PhienLoiLenh> en : new ArrayList<>(phienLoi.entrySet())) {
            PhienLoiLenh ph = en.getValue();
            Player p = Bukkit.getPlayer(ph.chuId);
            NguoiChoi n = p == null ? null : pl.kho.lay(p.getUniqueId());
            Entity targetE = Bukkit.getEntity(ph.mucTieuId);
            if (p == null || !p.isOnline() || n == null || p.isDead()
                    || !(targetE instanceof LivingEntity target) || !target.isValid() || target.isDead()
                    || !target.getWorld().equals(p.getWorld())) {
                xoaLoiLenh(en.getKey());
                if (p != null && p.isOnline()) pl.thanhNho(p, "&d✦ Lôi Lệnh đã kết thúc (mục tiêu đã tiêu diệt / thoát).");
                continue;
            }
            if (ph.anHien != null && ph.anHien.isValid()) {
                Location trenDau = target.getLocation().add(0, 4.2, 0);
                ph.anHien.teleport(trenDau);
                ph.anHien.setTransformation(new Transformation(new Vector3f(),
                        new Quaternionf().rotateY((float) (tickDem * 0.35)).rotateZ((float) (Math.PI / 4)),
                        new Vector3f(1.8f, 1.8f, 1.8f), new Quaternionf()));
                if (tickDem % 3 == 0) HieuUng.vongXoan(trenDau, "ELECTRIC_SPARK", 1.5, 10, 0.1);
            }
            if (now - ph.lanDanhCuoi < 800L) continue;
            double drain = Luat.tonLl(6, 1, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
            if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < drain) {
                n.linhLuc = 0;
                xoaLoiLenh(en.getKey());
                T.gui(p, "&cLinh lực đã cạn sạch! &dLôi Lệnh &cdừng giáng thiên lôi.");
                continue;
            }
            if (p.getGameMode() != GameMode.CREATIVE) {
                n.linhLuc = Math.max(0, n.linhLuc - drain);
            }
            ph.lanDanhCuoi = now;
            Location loc = target.getLocation();
            loc.getWorld().strikeLightningEffect(loc);
            HieuUng.vongXoan(loc, "ELECTRIC_SPARK", 1.8, 16, 1.0);
            double dmg = Loai.LOI_LENH.gocSt * 1.1 * pl.luat.chiSo(n).kyNang();
            pl.thiTrien.danh(p, target, dmg);
            pl.thanhNho(p, "&d&l⚡ THIÊN LÔI BỔ! &7(" + Luat.truLl(drain, pl.luat.chiSoTong(p, n).linhLuc()) + ")");
        }
    }

    private ItemDisplay taoDisplay(Location loc, Material mat, float scale) {
        try {
            return loc.getWorld().spawn(loc, ItemDisplay.class, x -> {
                x.setPersistent(false);
                x.setItemStack(new ItemStack(mat));
                x.setBillboard(Display.Billboard.FIXED);
                x.setBrightness(new Display.Brightness(15, 15));
                x.setTeleportDuration(1);
                x.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
            });
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private void xoaPhiKiem(UUID id) {
        PhienPhiKiem pk = phiKiemHoChu.remove(id);
        if (pk != null && pk.hien != null) pk.hien.remove();
    }

    private void xoaLoiLenh(UUID id) {
        PhienLoiLenh ph = phienLoi.remove(id);
        if (ph != null && ph.anHien != null) ph.anHien.remove();
    }

    void tatHet() {
        if (taskTick != null) { taskTick.cancel(); taskTick = null; }
        for (PhienPhiKiem pk : phiKiemHoChu.values()) if (pk.hien != null) pk.hien.remove();
        phiKiemHoChu.clear();
        for (PhienLoiLenh ph : phienLoi.values()) if (ph.anHien != null) ph.anHien.remove();
        phienLoi.clear();
    }

    /** Menu trang bị Pháp Khí (Hộ Thân Thuẫn, v.v.) - /phapkhi */
    void menuTrangBi(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Menu m = new Menu("&8Trang Bị Pháp Khí (/phapkhi)", 3);
        if (n.thuanLoai != null && n.thuanBen > 0) {
            Loai l = Loai.valueOf(n.thuanLoai);
            m.dat(13, Menu.o(l.mat, "&e&lĐang trang bị: " + l.ten,
                    "&7Chịu sát thương: &a" + l.giamThuongPct + "%",
                    "&7Độ bền: &f" + n.thuanBen + "/" + n.thuanBenMax,
                    "&eChuột trái: &7Tháo về túi",
                    "&bChuột phải: &7Sửa chữa (20 LT)"), c -> {
                if (c.isRightClick()) {
                    if (n.thuanBen >= n.thuanBenMax) { T.gui(p, "&eThuẫn đang nguyên vẹn!"); return; }
                    if (!pl.truTien(p, n, 20, "LINH_THACH")) return;
                    n.thuanBen = n.thuanBenMax;
                    pl.kho.luu(n);
                    T.gui(p, "&aĐã sửa chữa " + l.ten + " về đầy độ bền!");
                    menuTrangBi(p);
                } else {
                    pl.cho(p, tao(l, n.thuanBen, p.getUniqueId().toString(), p.getName()));
                    n.thuanLoai = null; n.thuanBen = 0; n.thuanBenMax = 0;
                    pl.kho.luu(n);
                    T.gui(p, "&eĐã tháo " + l.ten + " về túi.");
                    menuTrangBi(p);
                }
            });
        } else {
            m.dat(13, Menu.o(Material.GRAY_STAINED_GLASS_PANE, "&7Ô Hộ Thân Thuẫn (Trống)",
                    "&7Cầm Hộ Thân Thuẫn trên tay chính rồi bấm vào đây để trang bị!"));
            m.dat(15, Menu.o(Material.SHIELD, "&a&lTrang Bị Thuẫn Đang Cầm",
                    "&7Tự động đưa thuẫn trên tay chính vào ô hộ thân"), c -> {
                ItemStack tay = p.getInventory().getItemInMainHand();
                Loai l = docLoai(tay);
                if (l == null || !l.laThuan()) { T.gui(p, "&cHãy cầm &fHộ Thân Thuẫn &ctrên tay chính!"); return; }
                String chu = docChuId(tay);
                if (chu != null && !chu.isEmpty() && !chu.equals(p.getUniqueId().toString())) {
                    T.gui(p, "&cThuẫn này đã nhận chủ người khác!");
                    return;
                }
                int ben = docBen(tay); ItemStack cu = OTrangBi.vat(p, n, 2);
                OTrangBi.ganO(n, 2, null);
                n.thuanLoai = l.name();
                n.thuanBen = ben <= 0 ? l.doBenMax : ben;
                n.thuanBenMax = l.doBenMax;
                p.getInventory().setItemInMainHand(cu); pl.apDung(p, n); // món cũ ở ô 3 (nếu có) về tay
                pl.kho.luu(n);
                T.gui(p, "&a&l✦ Đã trang bị " + l.ten + " bay hộ thân! (" + n.thuanBen + "/" + n.thuanBenMax + ")");
                menuTrangBi(p);
            });
        }
        m.dat(11, Menu.o(Material.ANVIL, "&6&lLò Luyện Khí (/luyenkhi)", "&7Rèn pháp khí Luyện Khí & nhận chủ"), c -> pl.luyenKhiMenu.mo(p));
        m.dat(22, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 3);
        p.openInventory(m.getInventory());
    }
}
