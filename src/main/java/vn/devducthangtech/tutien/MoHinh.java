package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Mô hình ghép từ khối của từng pháp bảo (v1.20.0). Mặt trước là +Z, đỉnh là +Y, cỡ 1 = vừa đeo sau lưng.
 * Dùng chung cho món bay quanh thân và pháp tướng khổng lồ lúc tung chiêu, nên hai cảnh luôn giống nhau.
 */
final class MoHinh {
    private MoHinh() {}
    interface Xuong { Vat vat(Material m, int sang); }
    private static final float PI = (float) Math.PI;
    private static final int U = 0x35E0C0;

    private static Phan k(Xuong x, Material m, int sang, double a, double b, double c, double r, double d, double s) { return phan(x.vat(m, sang), a, b, c, r, d, s); }
    private static Phan k(Xuong x, Material m, double a, double b, double c, double r, double d, double s) { return k(x, m, -1, a, b, c, r, d, s); }
    private static Phan z(Phan f, double goc) { f.xoay().rotateZ((float) goc); return f; }
    private static Phan y(Phan f, double goc) { f.xoay().rotateY((float) goc); return f; }

    static List<Phan> dung(String ma, Xuong x) {
        List<Phan> b = new ArrayList<>();
        switch (ma) {
            case "VAN_HON_PHIEN" -> { // 0-5 lụa, 6-10 cán và sọ, 11-16 ba oán linh
                for (int i = 0; i < 6; i++) b.add(k(x, i == 2 || i == 5 ? Material.PURPLE_WOOL : Material.BLACK_WOOL, 0, 0.62 - i * 0.2, 0.06, 0.78 - (i == 5 ? 0.25 : 0), 0.21, 0.03));
                b.add(k(x, Material.BLACK_CONCRETE, 0, 0.05, 0, 0.07, 1.95, 0.07)); b.add(k(x, Material.POLISHED_BLACKSTONE, 0, 0.76, 0.03, 0.98, 0.07, 0.07));
                b.add(k(x, Material.BONE_BLOCK, 0, 1.14, 0, 0.32, 0.3, 0.32)); for (int s = -1; s <= 1; s += 2) b.add(k(x, Material.SEA_LANTERN, U, s * 0.08, 1.16, 0.16, 0.08, 0.08, 0.03));
                for (int i = 0; i < 3; i++) { b.add(k(x, Material.BONE_BLOCK, U, 0, 0, 0, 0.17, 0.17, 0.17)); b.add(k(x, Material.LIGHT_BLUE_STAINED_GLASS, 0, 0, 0, 0.12, 0.12, 0.3)); }
            }
            case "TRUNG_HAP" -> {
                b.add(k(x, Material.HONEYCOMB_BLOCK, 0, 0, 0, 0.5, 0.42, 0.36)); for (int s = -1; s <= 1; s += 2) b.add(k(x, Material.GOLD_BLOCK, 0, s * 0.21, 0, 0.56, 0.07, 0.42)); b.add(k(x, Material.SHROOMLIGHT, 0, 0, 0.18, 0.16, 0.16, 0.05));
                for (int i = 0; i < 5; i++) b.add(k(x, Material.RAW_GOLD_BLOCK, 0xFFC030, 0, 0, 0, 0.07, 0.05, 0.1));
            }
            case "VAN_KIEM_HAP" -> {
                b.add(k(x, Material.DARK_OAK_PLANKS, 0, 0, 0, 0.56, 1.15, 0.24)); for (int s = -1; s <= 1; s++) b.add(k(x, Material.GOLD_BLOCK, 0, s * 0.42, 0, 0.6, 0.08, 0.28)); b.add(k(x, Material.LAPIS_BLOCK, 0, 0.2, 0.13, 0.2, 0.2, 0.03));
                Material[] m = {Material.IRON_SWORD, Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.GOLDEN_SWORD, Material.IRON_SWORD};
                for (int i = 0; i < 5; i++) { double g = (2 - i) * 0.32; b.add(z(k(x, m[i], i == 2 ? 0x80E0FF : -1, -Math.sin(g) * 0.95, 0.35 + Math.cos(g) * 0.7, 0, 0.6, 0.9, 0.6), g)); }
            }
            case "CUU_TIEU_LOI_DINH" -> dinh(b, x, Material.CRYING_OBSIDIAN, Material.WAXED_CUT_COPPER, Material.AMETHYST_BLOCK, 0xB060FF);
            case "DINH_LO" -> dinh(b, x, Material.WAXED_COPPER_BLOCK, Material.GOLD_BLOCK, Material.MAGMA_BLOCK, 0xFF7020);
            case "DONG_HOANG_CHUNG" -> chuong(b, x, Material.GOLD_BLOCK, Material.RAW_GOLD_BLOCK, 0xFFD040);
            case "PHACH_HON_CHUNG" -> chuong(b, x, Material.WAXED_CUT_COPPER, Material.GOLD_BLOCK, 0xFFB050);
            case "THAI_CUC_BAN" -> { // đĩa dựng đứng, quay quanh trục Z
                for (int i = 0; i < 16; i++) { double g = (i + 0.5) * Math.PI / 8; b.add(z(k(x, i < 8 ? Material.QUARTZ_BLOCK : Material.BLACK_CONCRETE, i % 4 == 0 ? 0xE0E8FF : -1, Math.cos(g) * 0.62, Math.sin(g) * 0.62, 0, 0.12, 0.27, 0.07), g)); }
                b.add(k(x, Material.QUARTZ_BLOCK, 0, 0.26, 0, 0.62, 0.42, 0.05)); b.add(k(x, Material.BLACK_CONCRETE, 0, -0.26, 0, 0.62, 0.42, 0.05));
                b.add(k(x, Material.BLACK_CONCRETE, 0.16, 0.22, 0.03, 0.14, 0.14, 0.04)); b.add(k(x, Material.QUARTZ_BLOCK, -0.16, -0.22, 0.03, 0.14, 0.14, 0.04));
            }
            case "THAN_AN" -> an(b, x, Material.BRICKS, Material.GOLD_BLOCK, 0xFFB040);
            case "TRAN_NHAC_AN" -> an(b, x, Material.STONE, Material.GOLD_BLOCK, 0xE0B060);
            case "HUYEN_THIET_AN" -> an(b, x, Material.NETHERITE_BLOCK, Material.CRYING_OBSIDIAN, 0x8060C0);
            case "LOI_LENH" -> { b.add(k(x, Material.GOLD_BLOCK, 0xB060FF, 0, 0, 0, 0.3, 0.72, 0.07)); b.add(k(x, Material.AMETHYST_BLOCK, 0, 0.02, 0.02, 0.18, 0.48, 0.07)); b.add(z(k(x, Material.GOLD_BLOCK, 0, 0.38, 0, 0.22, 0.22, 0.07), PI / 4)); }
            case "TRU_TIEN_KIEM_ANH" -> { for (int s = -1; s <= 1; s += 2) { b.add(z(k(x, Material.NETHERITE_SWORD, 0xFF3020, s * 0.34, 0.22, 0, 0.95, 1.5, 0.95), -s * 0.75)); b.add(z(k(x, Material.RED_STAINED_GLASS, s * 0.5, 0.37, 0.03, 0.1, 1.05, 0.03), -s * 0.75)); } }
            case "TU_DIEN_PHI_LUAN" -> { // 0-7 bánh trái, 8-15 bánh phải
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 8; i++) b.add(k(x, i % 2 == 0 ? Material.AMETHYST_BLOCK : Material.PURPLE_STAINED_GLASS, i == 0 ? 0xB060FF : -1, s * 0.75, 0, 0, 0.07, 0.24, 0.1));
            }
            case "HUYEN_VU_PHIEN" -> { for (int i = 0; i < 3; i++) { b.add(k(x, Material.DARK_PRISMARINE, i == 0 ? 0x30C0A0 : -1, 0, 0, 0, 0.62, 0.78, 0.08)); b.add(k(x, Material.PRISMARINE_BRICKS, 0, 0, 0, 0.38, 0.5, 0.13)); } }
            case "BAT_QUAI_KINH" -> {
                for (int i = 0; i < 8; i++) { double g = i * Math.PI / 4; b.add(z(k(x, i % 2 == 0 ? Material.GOLD_BLOCK : Material.BLACK_CONCRETE, i == 0 ? 0xFFF0A0 : -1, Math.cos(g) * 0.36, Math.sin(g) * 0.36, 0, 0.09, 0.26, 0.06), g)); }
                b.add(k(x, Material.LIGHT_BLUE_STAINED_GLASS, 0, 0, 0, 0.46, 0.46, 0.04)); b.add(z(k(x, Material.SEA_LANTERN, 0, 0, 0.01, 0.2, 0.2, 0.05), PI / 4));
            }
            case "HO_TAM_KINH" -> { b.add(k(x, Material.GOLD_BLOCK, 0xFFE080, 0, 0, 0, 0.56, 0.56, 0.05)); b.add(z(k(x, Material.GOLD_BLOCK, 0, 0, 0, 0.56, 0.56, 0.05), PI / 4)); b.add(k(x, Material.LIGHT_BLUE_STAINED_GLASS, 0, 0, 0.02, 0.42, 0.42, 0.06)); b.add(k(x, Material.SEA_LANTERN, 0, 0, 0.03, 0.14, 0.14, 0.06)); }
            case "LINH_CHAU" -> { b.add(k(x, Material.LIGHT_BLUE_STAINED_GLASS, 0, 0, 0, 0.4, 0.4, 0.4)); b.add(k(x, Material.SEA_LANTERN, 0x50C0FF, 0, 0, 0, 0.24, 0.24, 0.24)); b.add(k(x, Material.BLUE_STAINED_GLASS, 0, 0, 0, 0.36, 0.36, 0.36)); }
            case "PHONG_PHIEN" -> quat(b, x, Material.WHITE_CONCRETE, Material.LIME_CONCRETE, 0x80FFC0);
            case "TRAM_TIEN_PHIEN" -> quat(b, x, Material.CYAN_CONCRETE, Material.WHITE_CONCRETE, 0x60FFE0);
            case "PHU_TRAN_CO" -> { b.add(k(x, Material.SPRUCE_PLANKS, 0, 0, 0, 1.15, 0.09, 0.34)); for (int s = -1; s <= 1; s += 2) b.add(k(x, Material.GOLD_BLOCK, s * 0.55, 0.03, 0, 0.07, 0.13, 0.36)); for (int i = 0; i < 5; i++) b.add(k(x, Material.QUARTZ_BLOCK, i == 2 ? 0xE0B0FF : -1, 0, 0.09, -0.12 + i * 0.06, 1.05, 0.012, 0.012)); }
            case "HUYEN_THIEN_HO_LO" -> { b.add(k(x, Material.ORANGE_TERRACOTTA, 0xFFA040, 0, -0.16, 0, 0.44, 0.38, 0.44)); b.add(y(k(x, Material.ORANGE_TERRACOTTA, 0, -0.16, 0, 0.42, 0.34, 0.42), PI / 4)); b.add(k(x, Material.ORANGE_TERRACOTTA, 0, 0.16, 0, 0.29, 0.27, 0.29)); b.add(k(x, Material.RED_WOOL, 0, 0.02, 0, 0.31, 0.06, 0.31)); b.add(k(x, Material.STRIPPED_SPRUCE_WOOD, 0, 0.35, 0, 0.1, 0.14, 0.1)); b.add(k(x, Material.RED_CONCRETE, 0, 0.44, 0, 0.13, 0.07, 0.13)); }
            case "CUU_PHAM_LIEN_DAI" -> { b.add(k(x, Material.GOLD_BLOCK, 0xFFE080, 0, 0, 0, 0.55, 0.06, 0.55)); for (int i = 0; i < 9; i++) { double g = i * Math.PI * 2 / 9; Phan f = k(x, i % 3 == 0 ? Material.MAGENTA_CONCRETE : Material.PINK_CONCRETE, i % 3 == 0 ? 0xFF90D0 : -1, Math.cos(g) * 0.58, 0.08, Math.sin(g) * 0.58, 0.3, 0.05, 0.5); f.xoay().rotateY((float) (Math.PI / 2 - g)).rotateX(-0.5f); b.add(f); } }
            case "NGU_SAC_PHIEN" -> {
                Material[] m = {Material.GOLD_BLOCK, Material.LIME_WOOL, Material.BLUE_WOOL, Material.RED_WOOL, Material.BROWN_WOOL}; int[] s = {0xFFE060, 0x60FF60, 0x4080FF, 0xFF4030, 0xC08040};
                for (int i = 0; i < 5; i++) { double g = (2 - i) * 0.42; b.add(z(k(x, Material.DARK_OAK_PLANKS, -Math.sin(g) * 0.55, Math.cos(g) * 0.55, 0, 0.035, 0.85, 0.035), g)); b.add(z(k(x, m[i], s[i], -Math.sin(g) * 0.78 + Math.cos(g) * 0.12, Math.cos(g) * 0.78 + Math.sin(g) * 0.12, 0, 0.24, 0.3, 0.02), g)); }
            }
            case "DOAT_MENH_TIEN" -> { for (int i = 0; i < 5; i++) { double g = (2 - i) * 0.5; for (int j = 0; j < 2; j++) b.add(z(k(x, Material.IRON_BLOCK, j == 0 ? 0xD0E0FF : -1, -Math.sin(g) * 0.6, Math.cos(g) * 0.6, 0, 0.3, 0.06, 0.04), g + j * PI / 2)); } }
            case "TIEU" -> { for (int j = 0; j < 2; j++) b.add(y(k(x, Material.IRON_BLOCK, j == 0 ? 0xD0E8FF : -1, 0, 0, 0, 1, 0.07, 0.18), j * PI / 2)); b.add(y(k(x, Material.POLISHED_BLACKSTONE, 0, 0, 0, 0.3, 0.12, 0.3), PI / 4)); }
            case "XICH_HOA_TIEN" -> { for (int i = 0; i < 10; i++) { double g = i * Math.PI / 5; b.add(z(k(x, i % 2 == 0 ? Material.MAGMA_BLOCK : Material.SHROOMLIGHT, i % 5 == 0 ? 0xFF5010 : -1, Math.cos(g) * 0.38, Math.sin(g) * 0.38, i * 0.015, 0.08, 0.26, 0.08), g)); } }
            case "HAN_BANG_THUONG" -> thuong(b, x, Material.LIGHT_BLUE_CONCRETE, Material.BLUE_ICE, Material.PACKED_ICE, 0x80E0FF);
            case "PHE_KIM_TRUNG_THUONG" -> thuong(b, x, Material.RAW_GOLD_BLOCK, Material.GOLD_BLOCK, Material.HONEYCOMB_BLOCK, 0xFFC040);
            case "PHA_QUAN_TRUY" -> truy(b, x, Material.IRON_BLOCK, Material.GOLD_BLOCK, -1);
            case "LOI_VAN_TRUY" -> truy(b, x, Material.WAXED_CUT_COPPER, Material.AMETHYST_BLOCK, 0xB060FF);
            default -> { // kiếm, rìu, thuẫn: dùng thẳng hình vật phẩm
                Material m; try { m = PhapKhi.Loai.valueOf(ma).mat; } catch (IllegalArgumentException e) { m = Material.IRON_SWORD; }
                boolean khien = m == Material.SHIELD; b.add(k(x, m, ma.startsWith("HUYEN") || ma.startsWith("LUU") ? 0xFFE080 : ma.startsWith("HUYET") ? 0xFF2030 : 0x90E8FF, 0, 0, 0, khien ? 0.95 : 0.9, khien ? 0.95 : 1.3, khien ? 0.95 : 0.9));
            }
        }
        return b;
    }
    private static void dinh(List<Phan> b, Xuong x, Material than, Material vien, Material loi, int sang) {
        b.add(k(x, than, 0, 0, 0, 0.6, 0.4, 0.6)); b.add(k(x, vien, 0, 0.23, 0, 0.7, 0.08, 0.7)); b.add(k(x, loi, sang, 0, 0.25, 0, 0.48, 0.06, 0.48)); b.add(k(x, vien, 0, 0.02, 0, 0.63, 0.06, 0.63));
        for (int i = 0; i < 4; i++) b.add(k(x, vien, (i % 2 * 2 - 1) * 0.22, -0.3, (i / 2 * 2 - 1) * 0.22, 0.1, 0.24, 0.1));
        for (int s = -1; s <= 1; s += 2) b.add(k(x, vien, s * 0.35, 0.36, 0, 0.07, 0.2, 0.24));
    }
    private static void chuong(List<Phan> b, Xuong x, Material than, Material hoa, int sang) {
        double[][] t = {{0.32, 0.34, 0.14}, {0.17, 0.5, 0.2}, {-0.05, 0.58, 0.26}, {-0.25, 0.68, 0.14}};
        for (int i = 0; i < 4; i++) { b.add(k(x, i == 3 ? hoa : than, i == 3 ? sang : -1, 0, t[i][0], 0, t[i][1], t[i][2], t[i][1])); b.add(y(k(x, i == 3 ? hoa : than, 0, t[i][0], 0, t[i][1] * 0.94, t[i][2] * 0.96, t[i][1] * 0.94), PI / 4)); }
        b.add(k(x, hoa, 0, 0.45, 0, 0.2, 0.12, 0.08)); b.add(k(x, Material.POLISHED_BLACKSTONE, 0, -0.3, 0, 0.13, 0.16, 0.13));
    }
    private static void an(List<Phan> b, Xuong x, Material than, Material nap, int sang) {
        b.add(k(x, than, 0, -0.08, 0, 0.64, 0.34, 0.64)); b.add(k(x, nap, sang, 0, -0.27, 0, 0.7, 0.05, 0.7)); b.add(k(x, than, 0, 0.14, 0, 0.44, 0.12, 0.44)); b.add(k(x, nap, 0, 0.28, 0, 0.2, 0.18, 0.34)); b.add(k(x, nap, 0, 0.36, 0.17, 0.16, 0.16, 0.14));
    }
    private static void quat(List<Phan> b, Xuong x, Material m1, Material m2, int sang) {
        for (int i = 0; i < 7; i++) { double g = (3 - i) * 0.3; b.add(z(k(x, i % 2 == 0 ? m1 : m2, i == 3 ? sang : -1, -Math.sin(g) * 0.42, -0.25 + Math.cos(g) * 0.42, i * 0.004, 0.16, 0.62, 0.025), g)); }
        b.add(k(x, Material.GOLD_BLOCK, 0, -0.27, 0.01, 0.11, 0.16, 0.06));
    }
    private static void thuong(List<Phan> b, Xuong x, Material can, Material mui, Material vai, int sang) {
        b.add(k(x, can, 0, -0.1, 0, 0.06, 1.5, 0.06)); b.add(k(x, mui, sang, 0, 0.88, 0, 0.13, 0.5, 0.06)); b.add(z(k(x, mui, 0, 0.72, 0, 0.17, 0.17, 0.05), PI / 4)); for (int s = -1; s <= 1; s += 2) b.add(z(k(x, vai, s * 0.13, 0.62, 0, 0.06, 0.3, 0.05), -s * 0.5)); b.add(k(x, vai, 0, -0.85, 0, 0.1, 0.1, 0.1));
    }
    private static void truy(List<Phan> b, Xuong x, Material dau, Material vien, int sang) {
        b.add(k(x, Material.DARK_OAK_PLANKS, 0, -0.2, 0, 0.08, 1.15, 0.08)); b.add(k(x, dau, 0, 0.5, 0, 0.72, 0.4, 0.4)); for (int s = -1; s <= 1; s += 2) b.add(k(x, vien, sang, s * 0.36, 0.5, 0, 0.08, 0.46, 0.46)); b.add(k(x, vien, 0, -0.78, 0, 0.13, 0.1, 0.13));
    }

    /** Phần chuyển động riêng của từng mô hình. t tính bằng tick, hon là Hồn Lực. */
    static void dong(String ma, List<Phan> b, double t, double hon) {
        switch (ma) {
            case "VAN_HON_PHIEN" -> {
                for (int i = 0; i < 6; i++) { b.get(i).lech().z = (float) (0.06 + 0.035 * i * Math.sin(t * 0.18 - i * 0.7)); b.get(i).xoay().identity().rotateX((float) (0.09 * i * Math.cos(t * 0.18 - i * 0.7))); }
                int so = hon > 69 ? 3 : hon > 30 ? 2 : 1;
                for (int i = 0; i < 3; i++) {
                    Phan d = b.get(11 + i * 2), u = b.get(12 + i * 2); double g = t * 0.11 + i * Math.PI * 2 / 3, h = 0.35 + 0.35 * Math.sin(t * 0.07 + i * 2); boolean hien = i < so;
                    d.lech().set((float) Math.cos(g) * 0.8f, (float) h, (float) Math.sin(g) * 0.8f); u.lech().set((float) Math.cos(g - 0.3) * 0.8f, (float) h, (float) Math.sin(g - 0.3) * 0.8f);
                    d.xoay().identity().rotateY((float) -g); u.xoay().identity().rotateY((float) -g); d.co().set(hien ? 0.17f : 0); u.co().set(hien ? 0.12f : 0, hien ? 0.12f : 0, hien ? 0.3f : 0);
                }
            }
            case "TRUNG_HAP" -> { for (int i = 0; i < 5; i++) { double g = t * 0.2 + i * 1.257; Phan f = b.get(4 + i); f.lech().set((float) Math.cos(g) * 0.55f, (float) (0.3 * Math.sin(g * 1.7 + i)), (float) Math.sin(g) * 0.5f); f.xoay().identity().rotateY((float) -g); } }
            case "VAN_KIEM_HAP" -> { for (int i = 0; i < 5; i++) { double g = (2 - i) * 0.32, d = 0.7 + 0.05 * Math.sin(t * 0.1 + i); b.get(5 + i).lech().y = (float) (0.35 + Math.cos(g) * d); } }
            case "TU_DIEN_PHI_LUAN" -> { for (int s = 0; s < 2; s++) for (int i = 0; i < 8; i++) { double g = i * Math.PI / 4 + t * 0.35 * (s == 0 ? 1 : -1); Phan f = b.get(s * 8 + i); f.lech().y = (float) Math.cos(g) * 0.36f; f.lech().z = (float) Math.sin(g) * 0.36f; f.xoay().identity().rotateX((float) (g + 0.45)); } }
            case "HUYEN_VU_PHIEN" -> { for (int i = 0; i < 6; i++) { double g = t * 0.07 + i / 2 * Math.PI * 2 / 3, r = i % 2 == 0 ? 1.15 : 1.18; Phan f = b.get(i); f.lech().set((float) (Math.cos(g) * r), (float) (0.06 * Math.sin(t * 0.1 + i / 2)), (float) (Math.sin(g) * r)); f.xoay().identity().rotateY((float) (Math.PI / 2 - g)); } }
            case "LINH_CHAU" -> { b.get(0).xoay().identity().rotateXYZ((float) t * 0.03f, (float) t * 0.05f, 0); b.get(1).xoay().identity().rotateY((float) t * 0.1f); b.get(2).xoay().identity().rotateXYZ(0.7f, (float) -t * 0.06f, 0.7f); }
            default -> { }
        }
    }
    /** Món xoay tròn quanh trục nhìn (đĩa, gương, vòng roi). */
    static boolean dia(String ma) { return ma.equals("THAI_CUC_BAN") || ma.equals("BAT_QUAI_KINH") || ma.equals("XICH_HOA_TIEN"); }
    /** Món xoay tròn quanh trục đứng. */
    static boolean conQuay(String ma) { return switch (ma) { case "CUU_TIEU_LOI_DINH", "DINH_LO", "DONG_HOANG_CHUNG", "PHACH_HON_CHUNG", "THAN_AN", "TRAN_NHAC_AN", "HUYEN_THIET_AN", "HUYEN_THIEN_HO_LO", "CUU_PHAM_LIEN_DAI", "LOI_LENH" -> true; default -> false; }; }
    static int mau(String ma) {
        return switch (ma) {
            case "VAN_HON_PHIEN" -> 0x6A3AA8; case "CUU_TIEU_LOI_DINH", "TU_DIEN_PHI_LUAN", "LOI_VAN_TRUY", "LOI_LENH" -> 0xB070FF; case "DINH_LO", "XICH_HOA_TIEN", "HUYEN_THIEN_HO_LO" -> 0xFF7028; case "TRU_TIEN_KIEM_ANH", "HUYET_ANH_RIU" -> 0xFF2A28;
            case "LINH_CHAU", "HAN_BANG_THUONG" -> 0x70D0FF; case "HUYEN_VU_PHIEN" -> 0x30C0A0; case "PHONG_PHIEN", "TRAM_TIEN_PHIEN" -> 0x80FFC8; case "CUU_PHAM_LIEN_DAI" -> 0xFF9AD8; case "THANH_PHONG_KIEM" -> 0xA0FFD8; case "THAI_CUC_BAN" -> 0xE8E8F8; default -> 0xFFD468;
        };
    }
    static Quaternionf quayMat(Quaternionf q, String ma, double t) { return dia(ma) ? new Quaternionf(q).rotateZ((float) t * 0.05f) : conQuay(ma) ? new Quaternionf(q).rotateY((float) t * 0.04f) : q; }
}
