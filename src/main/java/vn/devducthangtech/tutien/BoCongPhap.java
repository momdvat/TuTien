package vn.devducthangtech.tutien;

import org.bukkit.Material;
import java.util.*;

/**
 * Bộ công pháp: chiêu không mua được mà phải NGỘ ra bằng chính cách tu của bộ đó.
 * Năm bộ đầu là bản mệnh của lưu phái, các bộ sau là kỳ thư ai có sách cũng luyện được.
 */
enum BoCongPhap {
    KIEM(LuuPhai.KIEM_TU, "Thanh Vân Kiếm Quyết", "&b", 0x9FE8FF, Material.DIAMOND_SWORD, "Kiếm ý", "Vung kiếm (mỗi 0.5 giây tính một lần)"),
    THE(LuuPhai.THE_TU, "Man Hoang Luyện Thể Quyết", "&6", 0xFFB030, Material.GOLDEN_CHESTPLATE, "Man lực", "Chịu đòn và đấm tay không"),
    DAO(LuuPhai.DAO_TU, "Thái Thanh Đạo Đức Kinh", "&3", 0x66E0D0, Material.AMETHYST_SHARD, "Đạo vận", "Ngồi thiền và thi triển thuật pháp"),
    PHAT(LuuPhai.PHAT_TU, "Đại Nhật Như Lai Chú", "&e", 0xFFD84A, Material.TOTEM_OF_UNDYING, "Phật tâm", "Dập đầu tụng kinh (Shift)"),
    MA(LuuPhai.MA_TU, "Cửu U Phệ Hồn Điển", "&5", 0x8A2BE2, Material.WITHER_ROSE, "Ma niệm", "Đoạt mạng sinh linh"),
    HUYET(null, "Huyết Hải Kinh", "&4", 0xC00018, Material.REDSTONE, "Huyết sát", "Chém giết: thú +1, quái +2, tu sĩ +20"),
    HON(null, "Vạn Hồn Lục", "&9", 0x35E0C0, Material.SOUL_LANTERN, "Oán hồn", "Diệt vong linh +3, giết quái ban đêm +1"),
    LOI(null, "Cửu Thiên Lôi Điển", "&d", 0xB070FF, Material.LIGHTNING_ROD, "Lôi ý", "Thi triển thuật pháp, trời giông tính gấp ba"),
    TINH(null, "Tinh Hà Nghịch Chuyển", "&b", 0x7FB8FF, Material.SEA_LANTERN, "Tinh ý", "Thi pháp hoặc ngồi thiền ban đêm hay trên cao (y từ 120)"),
    CUUDAO(null, "Thái Nhất Cửu U Đao", "&8", 0x9090A0, Material.NETHERITE_AXE, "Đao ý", "Chém trúng địch bằng kiếm hoặc rìu, máu dưới nửa tính gấp đôi"),
    LUANHOI(null, "Luân Hồi Ấn", "&6", 0xFFD84A, Material.GILDED_BLACKSTONE, "Luân hồi ý", "Tiễn quái vật vào luân hồi +1, tu sĩ +10, tự mình thân tử +20"),
    PHUONG(null, "Bất Tử Phượng Hoàng Phần Thiên Lục", "&c", 0xFF8020, Material.FIRE_CHARGE, "Hỏa chủng", "Hạ quái đang cháy hoặc quái ở Địa Ngục"),
    LIEN(null, "Cửu Kiếp Thanh Liên", "&a", 0x50F0B0, Material.LILY_PAD, "Liên ý", "Hái linh thảo +3, thu hoạch mùa màng +1"),
    TAOHOA(null, "Âm Dương Tạo Hóa Lô", "&d", 0xC090FF, Material.CAULDRON, "Đan hỏa", "Luyện đan thành công +6 mỗi lò, lấy đồ từ lò nung +1"),
    TRUNG(null, "Phệ Kim Trùng Kinh", "&6", 0xF5B700, Material.HONEYCOMB, "Trùng ý", "Giao chiến khi đã tu kỳ thư, cho trùng ăn Kim Tinh Thực +15");

    final LuuPhai phai; final String ten, mau, tenNgo, cachNgo; final int rgb; final Material icon;
    BoCongPhap(LuuPhai phai, String ten, String mau, int rgb, Material icon, String tenNgo, String cachNgo) {
        this.phai = phai; this.ten = ten; this.mau = mau; this.rgb = rgb; this.icon = icon; this.tenNgo = tenNgo; this.cachNgo = cachNgo;
    }

    /** Giá sách kỳ thư tại Tàng Kinh Các (hạ phẩm linh thạch). */
    long gia() { return switch (this) { case HUYET -> 350; case HON -> 300; case LOI -> 400; case TINH, CUUDAO, TRUNG -> 900; case LUANHOI, LIEN -> 800; case PHUONG, TAOHOA -> 700; default -> 0; }; }

    boolean co(NguoiChoi n) { return n.canhGioi > 0 && (n.moHetCongPhap || (phai != null ? n.layLuuPhai() == phai : n.kyThu.contains(this))); }

    List<KyNang> chieu() {
        List<KyNang> kq = new ArrayList<>();
        for (KyNang k : KyNang.values()) if (k.bo == this) kq.add(k);
        return kq;
    }

    static BoCongPhap tim(String s) {
        if (s == null) return null;
        try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; }
    }

    /** Cộng lĩnh ngộ rồi mở chiêu nếu đã đủ. */
    static void ngo(TuTienPlugin pl, org.bukkit.entity.Player p, NguoiChoi n, BoCongPhap bo, double x) {
        if (n == null || x <= 0 || !bo.co(n)) return;
        n.ngoDao.merge(bo, x * Math.max(0, pl.getConfig().getDouble("cong-phap.he-so-ngo", 1.0)), Double::sum);
        kiemTra(pl, p, n);
    }

    static void kiemTra(TuTienPlugin pl, org.bukkit.entity.Player p, NguoiChoi n) {
        for (KyNang k : KyNang.values()) {
            if (k.bo == null || n.kyNang.containsKey(k) || !k.bo.co(n) || !Luat.moKhoa(n, k) || n.ngoDao.getOrDefault(k.bo, 0.0) < k.mocNgo) continue;
            n.kyNang.put(k, 1);
            for (int i = 0; i < n.oKyNang.length; i++) if (n.oKyNang[i] == null) { n.oKyNang[i] = k; break; }
            pl.kho.luu(n);
            pl.phapThuat.ngoDao(p, k.bo);
            p.sendTitle(T.c(k.bo.mau + "&l" + k.ten), T.c("&7" + k.bo.ten + " &8· &fđốn ngộ"), 10, 60, 20);
            T.gui(p, k.bo.mau + "✦ " + k.bo.tenNgo + " viên dung, ngộ ra &l" + k.ten + "&7! Gán chiêu ở &f/kynang&7, xem bộ công pháp ở &f/congphap&7.");
        }
    }
}
