package vn.devducthangtech.tutien;

import org.bukkit.Material;

enum KyNghe {
    KHAI_KHOANG("Khai Khoáng", "Đào đá, đào quặng", Material.IRON_PICKAXE), DON_MOC("Đốn Mộc", "Chặt gỗ", Material.IRON_AXE),
    THO_CONG("Thổ Công", "Xúc đất, cát, sỏi", Material.IRON_SHOVEL), LINH_THUC("Linh Thực", "Thu hoạch cây chín", Material.WHEAT),
    NGU_PHU("Ngư Phủ", "Câu cá", Material.FISHING_ROD), SAN_YEU("Săn Yêu", "Giết quái, thú", Material.IRON_SWORD),
    REN_KHI("Rèn Khí", "Nung quặng, chế công cụ, giáp", Material.ANVIL), TRU_NGHE("Trù Nghệ", "Nấu đồ ăn trong lò", Material.COOKED_BEEF),
    LUYEN_DAN("Luyện Đan", "Pha thuốc", Material.BREWING_STAND), PHU_VAN("Phù Văn", "Phù phép vật phẩm", Material.ENCHANTING_TABLE);
    final String ten, moTa; final Material icon;
    KyNghe(String ten, String moTa, Material icon) { this.ten = ten; this.moTa = moTa; this.icon = icon; }
}
