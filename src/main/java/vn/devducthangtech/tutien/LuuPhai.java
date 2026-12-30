package vn.devducthangtech.tutien;

import org.bukkit.Material;
import java.util.Locale;

/** Ngũ đại lưu phái tu luyện — mở khóa khi đạt Luyện Khí. */
enum LuuPhai {
    KIEM_TU(Material.DIAMOND_SWORD, "&b", "path_sword_name", "path_sword_short", "path_sword_desc",
            "gongfa_sword", 1.18, 1.0, 0.0, 1.0, 1.0, 8.0, 0.0, "SWEEP_ATTACK", "END_ROD"),
    THE_TU(Material.GOLDEN_CHESTPLATE, "&6", "path_body_name", "path_body_short", "path_body_desc",
            "gongfa_body", 1.10, 1.35, 12.0, 0.60, 0.90, 2.0, 0.0, "CRIT", "FLAME"),
    DAO_TU(Material.AMETHYST_SHARD, "&3", "path_dao_name", "path_dao_short", "path_dao_desc",
            "gongfa_dao", 1.0, 1.05, 4.0, 1.45, 1.25, 3.0, 0.0, "ENCHANTMENT_TABLE", "SOUL_FIRE_FLAME"),
    PHAT_TU(Material.TOTEM_OF_UNDYING, "&e", "path_buddha_name", "path_buddha_short", "path_buddha_desc",
            "gongfa_buddha", 0.95, 1.20, 18.0, 1.10, 0.0, 0.0, 0.0, "WAX_ON", "TOTEM"),
    MA_TU(Material.WITHER_ROSE, "&4", "path_demon_name", "path_demon_short", "path_demon_desc",
            "gongfa_demon", 1.25, 0.95, 0.0, 0.85, 0.85, 6.0, 6.0, "DAMAGE_INDICATOR", "PORTAL");

    final Material icon;
    final String mau;
    final String nameKey;
    final String shortKey;
    final String descKey;
    final String bookKey;
    final double stMul;       // hệ số sát thương
    final double hpMul;       // hệ số máu
    final double pnAdd;       // cộng thêm phòng ngự %
    final double mpMul;       // hệ số linh lực tối đa (Thể Tu = 0.60 bị giới hạn)
    final double sitMul;      // hệ số tốc độ ngồi thiền (Đạo Tu = 1.60, Phật Tu = 0 phải dập đầu tụng kinh)
    final double critAdd;     // cộng chí mạng %
    final double hutMauAdd;   // cộng hút máu %
    final String hat1;
    final String hat2;

    LuuPhai(Material icon, String mau, String nameKey, String shortKey, String descKey, String bookKey,
            double stMul, double hpMul, double pnAdd, double mpMul, double sitMul,
            double critAdd, double hutMauAdd, String hat1, String hat2) {
        this.icon = icon;
        this.mau = mau;
        this.nameKey = nameKey;
        this.shortKey = shortKey;
        this.descKey = descKey;
        this.bookKey = bookKey;
        this.stMul = stMul;
        this.hpMul = hpMul;
        this.pnAdd = pnAdd;
        this.mpMul = mpMul;
        this.sitMul = sitMul;
        this.critAdd = critAdd;
        this.hutMauAdd = hutMauAdd;
        this.hat1 = hat1;
        this.hat2 = hat2;
    }

    String ten() { return Lang.raw(nameKey, name()); }
    String tenMau() { return mau + ten(); }
    String tagNgan() { return mau + "[" + Lang.raw(shortKey, name().substring(0, 1)) + "]"; }
    String moTa() { return Lang.raw(descKey, ""); }
    String tenCongPhap() { return Lang.raw(bookKey, ten()); }

    static LuuPhai tim(String s) {
        if (s == null || s.isBlank()) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; }
    }
}
