package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Hệ thống Phù Lục (bùa giấy), v1.24.0 — 35 loại, năm bậc Sơ/Trung/Cao/Cực/Cổ; vài loại tiêu biểu theo nhóm:
 * - Thân pháp: Phong Hành Phù, Thần Hành Phù, Ẩn Thân Phù, Độn Thổ Phù
 * - Phụ trợ: Tị Thủy Phù, Trị Liệu Phù, Thanh Thần Phù, Tụ Linh Phù
 * - Phòng ngự: Kim Cương Phù
 * - Khống chế: Băng Phong Phù, Định Thân Phù, Phá Giáp Phù
 * - Công kích: Lôi Phù, Bạo Phù, Hỏa Cầu Phù, Kiếm Khí Phù
 */
final class PhuLuc {
    enum Nhom {
        CONG_KICH("Công Kích", "&c"),
        PHONG_NGU("Phòng Ngự", "&e"),
        KHONG_CHE("Khống Chế", "&b"),
        THAN_PHAP("Thân Pháp", "&a"),
        PHU_TRO("Phụ Trợ", "&d");

        final String ten, mau;
        Nhom(String ten, String mau) { this.ten = ten; this.mau = mau; }
    }

    enum Loai {
        // Nhóm cũ (giữ nguyên tên enum để tương thích item cũ)
        PHONG_HANH("Phong Hành Phù", "&a&l", Nhom.THAN_PHAP, Material.PAPER, 2, 10, 82,
                "Gia tăng tốc độ di chuyển (Speed II) trong 45 giây", "Dùng là tiêu hao ngay"),
        TI_THUY("Tị Thủy Phù", "&b&l", Nhom.PHU_TRO, Material.PAPER, 2, 12, 80,
                "Thở dưới nước & bơi nhanh trong 90 giây", "Dùng là tiêu hao ngay"),
        LOI_PHU("Lôi Phù", "&d&l", Nhom.CONG_KICH, Material.PAPER, 3, 22, 62,
                "Triệu hoán 1 đạo lôi giáng trúng kẻ thù bị khóa", "Dùng là tiêu hao ngay"),
        BAO_PHU("Bạo Phù", "&c&l", Nhom.CONG_KICH, Material.PAPER, 3, 25, 58,
                "Bùa bay lao thẳng vào kẻ địch rồi phát nổ dữ dội", "Dùng là tiêu hao ngay"),

        // Nhóm mới mở rộng (12 loại)
        KIM_CUONG_PHU("Kim Cương Phù", "&6&l", Nhom.PHONG_NGU, Material.PAPER, 3, 20, 68,
                "Hộ thể kim quang: giảm ST + khiên hấp thụ trong 30 giây", "Dùng là tiêu hao ngay"),
        HOA_CAU_PHU("Hỏa Cầu Phù", "&6&l", Nhom.CONG_KICH, Material.PAPER, 3, 18, 66,
                "Phóng hỏa cầu xoáy phát nổ & thiêu đốt địch 5 giây", "Dùng là tiêu hao ngay"),
        BANG_PHONG_PHU("Băng Phong Phù", "&b&l", Nhom.KHONG_CHE, Material.PAPER, 3, 22, 64,
                "Bùng nổ hàn khí đóng băng & làm chậm mạnh quanh mục tiêu", "Dùng là tiêu hao ngay"),
        THAN_HANH_PHU("Thần Hành Phù", "&a&l", Nhom.THAN_PHAP, Material.PAPER, 2, 16, 75,
                "Hóa luồng gió lướt vọt về phía trước & giảm ST rơi", "Dùng là tiêu hao ngay"),
        TRI_LIEU_PHU("Trị Liệu Phù", "&d&l", Nhom.PHU_TRO, Material.PAPER, 2, 18, 74,
                "Hồi ngay 35% HP & hồi máu dần (Regen II) trong 10 giây", "Dùng là tiêu hao ngay"),
        THANH_THAN_PHU("Thanh Thần Phù", "&b&l", Nhom.PHU_TRO, Material.PAPER, 2, 16, 74,
                "Hồi ngay 35% Linh Lực & xóa sạch hiệu ứng bất lợi", "Dùng là tiêu hao ngay"),
        DINH_THAN_PHU("Định Thân Phù", "&e&l", Nhom.KHONG_CHE, Material.PAPER, 3, 24, 60,
                "Khóa quái và địch thấp cảnh giới 4 giây, ngang cấp 2.5 giây; phá được chiêu đang tụ thế", "Dùng là tiêu hao ngay"),
        KIEM_KHI_PHU("Kiếm Khí Phù", "&f&l", Nhom.CONG_KICH, Material.PAPER, 4, 28, 56,
                "Phóng ra 5 đạo kiếm quang rẻ quạt xuyên kẻ địch phía trước", "Dùng là tiêu hao ngay"),
        AN_THAN_PHU("Ẩn Thân Phù", "&8&l", Nhom.THAN_PHAP, Material.PAPER, 3, 20, 68,
                "Ẩn hình vào hư không (Tàng hình + Speed I) 25 giây", "Dùng là tiêu hao ngay"),
        PHA_GIAP_PHU("Phá Giáp Phù", "&4&l", Nhom.KHONG_CHE, Material.PAPER, 3, 20, 65,
                "Đánh dấu làm suy yếu & lộ diện kẻ địch trong 10 giây", "Dùng là tiêu hao ngay"),
        TU_LINH_PHU("Tụ Linh Phù", "&a&l", Nhom.PHU_TRO, Material.PAPER, 3, 26, 62,
                "Tụ linh khí quanh thân: nhận ngay tu vi & hồi linh lực", "Dùng là tiêu hao ngay"),
        DON_THO_PHU("Độn Thổ Phù", "&6&l", Nhom.THAN_PHAP, Material.PAPER, 3, 24, 64,
                "Độn thổ dịch chuyển tức thời 10 khối theo hướng nhìn", "Dùng là tiêu hao ngay"),

        // Nhóm v1.18.0: tế phù 0.25 giây rồi mới phát uy, cần chút linh lực dẫn kích
        HOA_NHA("Hỏa Nha Phù", "&6&l", Nhom.CONG_KICH, Material.PAPER, 3, 20, 66,
                "Hóa ba con quạ lửa bám địch trong 18 ô", "Trúc Cơ: giữ Shift để tế một lần 3 lá, chín con quạ"),
        NA_DI("Tiểu Na Di Phù", "&5&l", Nhom.THAN_PHAP, Material.PAPER, 5, 60, 45,
                "Xé hư không dời đi 35-60 ô, cắt đứt mọi kiếm trận đang khóa", "Chờ 15 giây giữa hai lần"),
        TRUY_HON("Truy Hồn Phù", "&c&l", Nhom.KHONG_CHE, Material.PAPER, 3, 22, 64,
                "Đánh ấn ký 30 giây: thấy hướng và khoảng cách của địch", "Tinh Vẫn Chỉ tăng 20% tầm trong lúc đó"),
        HOI_NGUYEN("Hồi Nguyên Phù", "&a&l", Nhom.PHU_TRO, Material.PAPER, 3, 30, 60,
                "Trong 5 giây hồi 30% linh lực và 15% máu", "Trúng đòn nặng (trên 12% máu) thì đứt giữa chừng"),
        NGU_LOI("Ngũ Lôi Trấn Nhạc Phù", "&d&l", Nhom.CONG_KICH, Material.PAPER, 5, 55, 46,
                "Dán trận 12 ô trong 8 giây: tử lôi đánh liên tục, làm chậm địch", "Chờ 10 giây giữa hai lần"),
        THE_THAN("Thế Thân Thảo Nhân Phù", "&e&l", Nhom.PHONG_NGU, Material.PAPER, 8, 150, 30,
                "Mang theo người: đòn kết liễu bị hình nhân gánh thay, còn 20% máu", "Tự kích hoạt, chờ 60 giây giữa hai lần"),

        // Nhóm v1.24.0: có vật liệu riêng
        LOI_KICH("Lôi Kích Phù", "&d&l", Nhom.CONG_KICH, Material.PAPER, 3, 20, 62, "Ba đạo lôi liên hoàn bổ xuống một kẻ địch ở xa", "Khắc vong linh và tà tu"),
        THIEN_LOI("Thiên Lôi Phù", "&5&l", Nhom.CONG_KICH, Material.PAPER, 6, 90, 38, "Gọi lôi kiếm oanh tạc bán kính 30 ô, bốn đợt", "Chờ 25 giây giữa hai lần"),
        HUYET_BAO("Huyết Bạo Phù", "&4&l", Nhom.CONG_KICH, Material.PAPER, 4, 34, 54, "Hiến 10% máu, nổ huyết quang bán kính 10 ô quanh điểm ngắm", "Hút lại máu theo số địch trúng"),
        HO_THE("Hộ Thể Phù", "&e&l", Nhom.PHONG_NGU, Material.PAPER, 3, 24, 64, "Linh quang hộ thể giảm 40% sát thương, 25 đến 60 giây", "Gắn được vào ô Hộ Phù"),
        PHAN_CHAN("Phản Chấn Phù", "&6&l", Nhom.PHONG_NGU, Material.PAPER, 4, 32, 56, "Giảm 25% và phản lại 30% sát thương trong 20 giây", "Gắn được vào ô Hộ Phù"),
        BICH_BA("Bích Ba Phù", "&9&l", Nhom.PHONG_NGU, Material.PAPER, 3, 26, 62, "Màn nước giảm 35%, dập lửa và đẩy lùi địch áp sát", "Gắn được vào ô Hộ Phù"),
        NGU_PHONG("Ngự Phong Phù", "&f&l", Nhom.THAN_PHAP, Material.PAPER, 3, 20, 68, "Cưỡi gió vọt cao, một phút nhảy xa và rơi nhẹ như lông", "Dùng là tiêu hao ngay"),
        PHA_AO("Phá Ảo Phù", "&b&l", Nhom.PHU_TRO, Material.PAPER, 3, 18, 66, "Soi rõ kẻ ẩn thân trong 32 ô, giải mù và choáng cho mình", "Dùng là tiêu hao ngay"),
        PHONG_AN("Phong Ấn Phù", "&8&l", Nhom.KHONG_CHE, Material.PAPER, 5, 48, 48, "Phong ấn chiêu thức, thần thông và pháp bảo của địch 4 giây", "Kẻ hơn một đại cảnh giới chỉ dính 1 giây; chờ 20 giây"),
        CAM_KHONG("Cấm Không Phù", "&8&l", Nhom.KHONG_CHE, Material.PAPER, 4, 40, 52, "Vùng 20 ô trong 15 giây: mọi kẻ địch đang bay bị kéo xuống", "Chờ 30 giây giữa hai lần"),
        KHOI_LOI("Khôi Lỗi Phù", "&7&l", Nhom.PHU_TRO, Material.PAPER, 6, 70, 44, "Gọi thiết khôi lỗi đánh thay trong 45 giây", "Chờ 60 giây giữa hai lần"),
        TRUYEN_TONG("Truyền Tống Phù", "&5&l", Nhom.THAN_PHAP, Material.PAPER, 4, 45, 58, "Tụ thế 3 giây rồi về giường hoặc điểm sinh; Shift thì về Chủ Thành", "Trúng đòn là đứt trận"),
        TAM_DUOC("Tầm Dược Phù", "&a&l", Nhom.PHU_TRO, Material.PAPER, 2, 14, 74, "Dò linh dược từ 100 năm trong 220 ô, chỉ đường tới gốc gần nhất", "Dùng là tiêu hao ngay");

        final String ten, mau;
        final Nhom nhom;
        final Material mat;
        final int soGiayCan;
        final long giaLt;
        final double tiLeThanhCong;
        final String[] moTa;

        Loai(String ten, String mau, Nhom nhom, Material mat, int soGiayCan, long giaLt, double tiLeThanhCong, String... moTa) {
            this.ten = ten;
            this.mau = mau;
            this.nhom = nhom;
            this.mat = mat;
            this.soGiayCan = soGiayCan;
            this.giaLt = giaLt;
            this.tiLeThanhCong = tiLeThanhCong;
            this.moTa = moTa;
        }
    }

    /** Bậc phù: phù cũ không ghi bậc được tính là Sơ. */
    enum Bac { SO("Sơ Phù", "&7", 1), TRUNG("Trung Phù", "&a", 1.3), CAO("Cao Phù", "&b", 1.7), CUC("Cực Phù", "&6", 2.2), CO("Cổ Phù", "&d&l", 3); final String ten, mau; final double hs; Bac(String t, String m, double h) { ten = t; mau = m; hs = h; } }
    static Bac bac(ItemStack i) { if (i == null || !i.hasItemMeta()) return Bac.SO; int k = i.getItemMeta().getPersistentDataContainer().getOrDefault(K_BAC, PersistentDataType.INTEGER, 0); return Bac.values()[Math.max(0, Math.min(4, k))]; }
    static double heBac(ItemStack i) { return bac(i).hs; }
    /** Vật liệu ngoài giấy và linh thạch; các phù cũ không cần thêm gì. */
    static Map<VatPham, Integer> vatLieu(Loai l) {
        return switch (l) {
            case LOI_KICH -> Map.of(VatPham.CHU_SA, 1, VatPham.LOI_VAN_DONG, 1); case THIEN_LOI -> Map.of(VatPham.CHU_SA, 3, VatPham.LOI_TINH, 1, VatPham.LOI_KIEP_HOI, 2); case HUYET_BAO -> Map.of(VatPham.CHU_SA, 1, VatPham.HUYET_MA_NHA, 1, VatPham.YEU_HUYET, 2);
            case HO_THE -> Map.of(VatPham.CHU_SA, 1, VatPham.MAN_HOANG_BI, 1); case PHAN_CHAN -> Map.of(VatPham.CHU_SA, 1, VatPham.HUYET_KHI_TINH_PHACH, 1); case BICH_BA -> Map.of(VatPham.CHU_SA, 1, VatPham.HAI_LINH_THAO, 2); case NGU_PHONG -> Map.of(VatPham.CHU_SA, 1, VatPham.LINH_THAO, 3);
            case PHA_AO -> Map.of(VatPham.CHU_SA, 1, VatPham.THANH_TAM_THAO_PHACH, 1); case PHONG_AN -> Map.of(VatPham.CHU_SA, 2, VatPham.PHU_VAN_LINH_THACH, 2); case CAM_KHONG -> Map.of(VatPham.CHU_SA, 2, VatPham.PHU_VAN_LINH_THACH, 1, VatPham.HUYEN_THIET, 2); case KHOI_LOI -> Map.of(VatPham.CHU_SA, 2, VatPham.TINH_THIET, 4, VatPham.YEU_COT, 2);
            case TRUYEN_TONG -> Map.of(VatPham.CHU_SA, 1, VatPham.PHU_VAN_LINH_THACH, 1, VatPham.HOANG_TINH, 1); case TAM_DUOC -> Map.of(VatPham.CHU_SA, 1, VatPham.LINH_THAO, 2); default -> Map.of();
        };
    }

    static NamespacedKey K_LOAI, K_BAC;
    private final TuTienPlugin pl;

    PhuLuc(TuTienPlugin pl) {
        this.pl = pl;
        K_LOAI = new NamespacedKey(pl, "tt_phuluc"); K_BAC = new NamespacedKey(pl, "tt_phu_bac");
    }

    static Loai doc(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(K_LOAI, PersistentDataType.STRING);
        if (s == null) return null;
        try { return Loai.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    static ItemStack tao(Loai l, int sl) { return tao(l, Bac.SO, sl); }
    static ItemStack tao(Loai l, Bac b, int sl) {
        ItemStack it = new ItemStack(l.mat, Math.max(1, sl));
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.setDisplayName(T.c(l.mau + l.ten + (b == Bac.SO ? "" : " " + b.mau + "[" + b.ten + "]")));
        List<String> lore = new ArrayList<>();
        lore.add(T.c("&8✦ Phù Lục Tu Tiên &7| " + l.nhom.mau + l.nhom.ten));
        for (String s : l.moTa) lore.add(T.c("&7" + s)); if (b != Bac.SO) lore.add(T.c("&8Bậc: " + b.mau + b.ten + " &8| &7uy lực &fx" + T.heSo(b.hs)));
        lore.add(T.c(l == Loai.THE_THAN ? "&eĐể tay phụ hoặc trong túi là có tác dụng" : "&eChuột phải để kích hoạt"));
        m.setLore(lore);
        Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) m.addEnchant(glow, 1, true);
        m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(K_LOAI, PersistentDataType.STRING, l.name()); if (b != Bac.SO) m.getPersistentDataContainer().set(K_BAC, PersistentDataType.INTEGER, b.ordinal());
        it.setItemMeta(m);
        return it;
    }

    private boolean camDongThu(Player p) {
        if (pl.khongGian.trongVungBaoVe(p.getLocation())) {
            T.gui(p, "&cChủ Thành cấm động thủ!");
            return true;
        }
        return false;
    }

    boolean suDung(Player p, ItemStack it) {
        Loai l = doc(it);
        if (l == null) return false;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.isDead()) return true;

        World w = p.getWorld(); double hb = heBac(it), kn = pl.luat.chiSo(n).kyNang() * hb, tam = CanBang.tamPhep(pl, p); if (n.canhGioi < 1) kn = 3 * hb;
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        if (l.ordinal() >= Loai.HOA_NHA.ordinal()) return phuMoi(p, n, l, it);

        switch (l) {
            case PHONG_HANH -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 45 * 20, 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "CLOUD", 1.5, 20, 1.2);
                w.playSound(p.getLocation(), "entity.ender_dragon.flap", 0.8f, 1.6f);
                T.gui(p, "&a&l✦ Phong Hành Phù! &7Tăng tốc trong &f45 giây&7.");
            }
            case TI_THUY -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 90 * 20, 0, false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 90 * 20, 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "SPLASH", 1.6, 22, 1.4);
                w.playSound(p.getLocation(), "entity.player.swim", 0.9f, 1.3f);
                T.gui(p, "&b&l✦ Tị Thủy Phù! &7Thở & bơi nhanh dưới nước trong &f90 giây&7.");
            }
            case LOI_PHU -> {
                if (camDongThu(p)) return true;
                RayTraceResult r = w.rayTrace(mat, huong, tam, FluidCollisionMode.NEVER, true, CanBang.beRong(1.2, tam), e -> pl.thiTrien.trung(p, e));
                if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
                    T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để khóa mục tiêu bằng &dLôi Phù&c!");
                    return true;
                }
                Location loc = target.getLocation();
                w.strikeLightningEffect(loc);
                HieuUng.vongXoan(loc, "ELECTRIC_SPARK", 2.2, 24, 0.8);
                w.playSound(loc, "entity.lightning_bolt.thunder", 1.0f, 1.1f);
                double dmg = 11 * kn;
                if (target instanceof Player q) pl.docQuyen.phaChieu(q);
                NguoiChoi nl = target instanceof Player q ? pl.kho.lay(q.getUniqueId()) : null;
                if (PhapThuat.vongLinh(target) || nl != null && nl.layLuuPhai() == LuuPhai.MA_TU) dmg *= 1.8; // thiên lôi khắc tà
                pl.thiTrien.danh(p, target, dmg);
                T.gui(p, "&d&l✦ Lôi Phù! &7Triệu hoán 1 đạo lôi giáng trúng mục tiêu!");
            }
            case BAO_PHU -> {
                if (camDongThu(p)) return true;
                double dmg = 12 * kn;
                phongBua(p, mat, huong, Material.PAPER, "FLAME", tam, 2.0, (cur, dich) -> {
                    w.createExplosion(cur, 0.0f, false, false, p);
                    HieuUng.hat(cur, "EXPLOSION_LARGE", 3, 0.8, 0.8, 0.8, 0.05);
                    HieuUng.hat(cur, "FLAME", 30, 1.2, 1.0, 1.2, 0.12);
                    w.playSound(cur, "entity.generic.explode", 1.2f, 0.9f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, cur, 4.5, null)) {
                        pl.thiTrien.danh(p, le, dmg);
                    }
                });
                w.playSound(mat, "entity.blaze.shoot", 0.9f, 1.4f);
                T.gui(p, "&c&l✦ Bạo Phù! &7Phù giấy lao tới kẻ địch phát nổ!");
            }
            case KIM_CUONG_PHU -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.DAMAGE_RESISTANCE, 30 * 20, 1, false, true, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 30 * 20, 2, false, true, true));
                pl.hieuLuc.hoThe(p, n, "KIM_CUONG", "&6Kim Cương Phù", Math.min(0.6, 0.35 + 0.05 * (hb - 1) * 2), 30 * Math.min(2, hb), 0xFFC030, "WAX_ON");
                HieuUng.vongXoan(p.getLocation(), "WAX_ON", 1.6, 28, 2.0);
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "END_ROD", 18, 0.6, 0.8, 0.6, 0.05);
                w.playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.5f);
                T.gui(p, "&6&l✦ Kim Cương Phù! &7Hộ thể kim quang bao bọc trong &f30 giây&7.");
            }
            case HOA_CAU_PHU -> {
                if (camDongThu(p)) return true;
                double dmg = 9 * kn;
                phongBua(p, mat, huong, Material.FIRE_CHARGE, "FLAME", tam, 2.0, (cur, dich) -> {
                    HieuUng.hoaVuc(cur, 4);
                    HieuUng.hat(cur, "LAVA", 18, 0.8, 0.5, 0.8, 0.1);
                    w.playSound(cur, "entity.dragon_fireball.explode", 1.0f, 1.0f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, cur, 4.0, null)) {
                        pl.thiTrien.danh(p, le, dmg);
                        le.setFireTicks(Math.max(le.getFireTicks(), 100));
                    }
                });
                w.playSound(mat, "item.firecharge.use", 1.0f, 1.1f);
                T.gui(p, "&6&l✦ Hỏa Cầu Phù! &7Phóng hỏa cầu thiêu đốt kẻ thù!");
            }
            case BANG_PHONG_PHU -> {
                if (camDongThu(p)) return true;
                double dmg = 7 * kn;
                phongBua(p, mat, huong, Material.PACKED_ICE, "SNOWFLAKE", tam, 2.0, (cur, dich) -> {
                    HieuUng.vongXoan(cur, "SNOWFLAKE", 4.2, 32, 1.6);
                    HieuUng.hat(cur, "CLOUD", 24, 1.5, 0.6, 1.5, 0.05);
                    w.playSound(cur, "block.glass.break", 1.1f, 1.4f);
                    for (LivingEntity le : pl.thiTrien.quanh(p, cur, 4.8, null)) {
                        pl.thiTrien.danh(p, le, dmg);
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 100, 4, false, true, true));
                        le.setFreezeTicks(Math.min(200, le.getFreezeTicks() + 140));
                    }
                });
                w.playSound(mat, "block.amethyst_block.chime", 1.0f, 1.6f);
                T.gui(p, "&b&l✦ Băng Phong Phù! &7Hàn khí đóng băng khu vực!");
            }
            case THAN_HANH_PHU -> {
                Vector dash = huong.clone().setY(Math.max(0.28, huong.getY() + 0.25)).normalize().multiply(1.85);
                p.setVelocity(dash);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 80, 0, false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 20, 2, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "CLOUD", 1.4, 24, 1.6);
                w.playSound(p.getLocation(), "entity.breeze.wind_burst", 0.9f, 1.3f);
                T.gui(p, "&a&l✦ Thần Hành Phù! &7Lướt gió nhanh như điện!");
            }
            case TRI_LIEU_PHU -> {
                double maxHp = pl.mauToiDa(p);
                p.setHealth(Math.min(maxHp, p.getHealth() + maxHp * 0.35));
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 10 * 20, 1, false, true, true));
                HieuUng.vongXoan(p.getLocation(), "HEART", 1.2, 18, 2.0);
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "HAPPY_VILLAGER", 20, 0.6, 0.8, 0.6, 0.1);
                w.playSound(p.getLocation(), "entity.player.levelup", 0.8f, 1.6f);
                T.gui(p, "&d&l✦ Trị Liệu Phù! &7Hồi ngay &f35% HP &7& tái tạo sinh lực!");
            }
            case THANH_THAN_PHU -> {
                double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
                n.linhLuc = Math.min(maxLl, n.linhLuc + maxLl * 0.35);
                for (PotionEffectType neg : List.of(
                        PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOW,
                        PotionEffectType.WEAKNESS, PotionEffectType.BLINDNESS, PotionEffectType.CONFUSION,
                        PotionEffectType.DARKNESS, PotionEffectType.HUNGER, PotionEffectType.SLOW_DIGGING)) {
                    p.removePotionEffect(neg);
                }
                p.setFireTicks(0);
                HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.5, 24, 2.1);
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "ENCHANT", 22, 0.6, 0.8, 0.6, 0.2);
                w.playSound(p.getLocation(), "block.amethyst_block.chime", 1.0f, 1.4f);
                T.gui(p, "&b&l✦ Thanh Thần Phù! &7Hồi &f35% Linh Lực &7& thanh tẩy hiệu ứng xấu!");
            }
            case DINH_THAN_PHU -> {
                if (camDongThu(p)) return true;
                RayTraceResult r = w.rayTrace(mat, huong, tam, FluidCollisionMode.NEVER, true, CanBang.beRong(1.2, tam), e -> pl.thiTrien.trung(p, e));
                if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
                    T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để khóa bằng &eĐịnh Thân Phù&c!");
                    return true;
                }
                NguoiChoi nt = target instanceof Player q ? pl.kho.lay(q.getUniqueId()) : null;
                int lech = nt == null ? 0 : UyAp.canhGioiThuc(nt) - UyAp.canhGioiThuc(n);
                if (lech >= 1) { // địch cao hơn một đại cảnh giới: chỉ khựng lại rồi phù tự cháy
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 16, 2, false, true, true));
                    HieuUng.hat(target.getLocation().add(0, 1.6, 0), "FLAME", 16, 0.2, 0.2, 0.2, 0.05);
                    T.gui(p, "&eĐịnh Thân Phù &7chạm vào uy áp cảnh giới cao hơn, bốc cháy vỡ nát!");
                    break;
                }
                int giu = nt == null || lech < 0 ? 80 : 50;
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, giu, 10, false, true, true));
                pl.docQuyen.khoaNhay(target, giu);
                if (target instanceof Player q) pl.docQuyen.phaChieu(q);
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, giu, 0, false, false, false));
                chuTrenDau(p, target, "定", 0xFFD84A, giu);
                Location tLoc = target.getLocation();
                new BukkitRunnable() {
                    int t = 0;
                    @Override public void run() {
                        if (++t > giu / 5 || !target.isValid() || target.isDead()) { cancel(); return; }
                        Location c = target.getLocation().add(0, 0.2, 0);
                        HieuUng.vongXoan(c, "WAX_ON", 1.1, 12, 0.15);
                    }
                }.runTaskTimer(pl, 0L, 5L);
                w.playSound(tLoc, "block.chain.place", 1.1f, 0.7f);
                T.gui(p, "&e&l✦ Định Thân Phù! &7Khóa chặt mục tiêu trong &f" + giu / 20.0 + " giây&7!");
            }
            case KIEM_KHI_PHU -> {
                if (camDongThu(p)) return true;
                double dmg = 4.5 * kn;
                double[] gocLech = {-0.30, -0.15, 0.0, 0.15, 0.30};
                w.playSound(mat, "entity.player.attack.sweep", 1.1f, 1.4f);
                for (double g : gocLech) {
                    Vector dir = huong.clone().rotateAroundY(g).normalize();
                    phongBua(p, mat, dir, Material.IRON_SWORD, "END_ROD", tam, 2.0, (cur, dich) -> {
                        HieuUng.hat(cur, "SWEEP_ATTACK", 1, 0.1, 0.1, 0.1, 0);
                        for (LivingEntity le : pl.thiTrien.quanh(p, cur, 2.2, null)) {
                            pl.thiTrien.danh(p, le, dmg);
                        }
                    });
                }
                T.gui(p, "&f&l✦ Kiếm Khí Phù! &7Bắn ra &f5 đạo kiếm quang &7rẻ quạt!");
            }
            case AN_THAN_PHU -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 25 * 20, 0, false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 25 * 20, 0, false, false, false));
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "LARGE_SMOKE", 22, 0.5, 0.8, 0.5, 0.04);
                w.playSound(p.getLocation(), "entity.enderman.teleport", 0.7f, 1.6f);
                T.gui(p, "&8&l✦ Ẩn Thân Phù! &7Tàng hình & ẩn khí tức trong &f25 giây&7.");
            }
            case PHA_GIAP_PHU -> {
                if (camDongThu(p)) return true;
                RayTraceResult r = w.rayTrace(mat, huong, tam, FluidCollisionMode.NEVER, true, CanBang.beRong(1.2, tam), e -> pl.thiTrien.trung(p, e));
                if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
                    T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để đánh dấu bằng &4Phá Giáp Phù&c!");
                    return true;
                }
                target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 10 * 20, 1, false, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 10 * 20, 0, false, true, true));
                double dmg = 5 * kn;
                pl.thiTrien.danh(p, target, dmg);
                HieuUng.vongXoan(target.getLocation(), "DAMAGE_INDICATOR", 1.4, 20, 1.8);
                w.playSound(target.getLocation(), "entity.item.break", 1.0f, 0.9f);
                T.gui(p, "&4&l✦ Phá Giáp Phù! &7Kẻ địch bị suy yếu & lộ diện trong &f10 giây&7!");
            }
            case TU_LINH_PHU -> {
                double them = Math.max(40.0, pl.luat.tuLuyen(n) * 3.0);
                double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
                pl.themTuVi(p, n, them);
                n.linhLuc = Math.min(maxLl, n.linhLuc + maxLl * 0.25);
                HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.7, 28, 2.2);
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "ENCHANT", 30, 0.7, 0.8, 0.7, 0.25);
                w.playSound(p.getLocation(), "block.beacon.power_select", 0.9f, 1.5f);
                T.gui(p, "&a&l✦ Tụ Linh Phù! &7Hấp thu &b+" + T.so(them) + " tu vi &7& hồi 25% Linh Lực!");
            }
            default -> { return true; }
            case DON_THO_PHU -> {
                Location target = p.getLocation().clone();
                Vector flat = huong.clone().setY(0);
                if (flat.lengthSquared() < 0.01) flat = new Vector(0, 0, 1);
                flat.normalize();
                for (double d = 10.0; d >= 2.0; d -= 1.0) {
                    Location cand = p.getLocation().clone().add(flat.clone().multiply(d));
                    if (!cand.getBlock().getType().isSolid() && !cand.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                        target = cand;
                        break;
                    }
                }
                HieuUng.hat(p.getLocation().add(0, 0.6, 0), "CAMPFIRE_COSY_SMOKE", 20, 0.5, 0.5, 0.5, 0.03);
                p.teleport(target);
                HieuUng.vongXoan(target, "PORTAL", 1.3, 20, 1.8);
                w.playSound(target, "entity.enderman.teleport", 0.9f, 0.9f);
                T.gui(p, "&6&l✦ Độn Thổ Phù! &7Thoát thân tức thời!");
            }
        }

        tePhu(p, l, 1);
        // Tiêu hao ngay 1 tờ bùa (dùng là mất luôn)
        if (p.getGameMode() != GameMode.CREATIVE) {
            it.setAmount(it.getAmount() - 1);
        }
        return true;
    }

    // ==================== phù v1.18.0 ====================
    private final Map<UUID, EnumMap<Loai, Long>> cho = new HashMap<>();
    private boolean dangCho(Player p, Loai l, int giay, boolean bao) {
        EnumMap<Loai, Long> m = cho.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Loai.class)); long gio = System.currentTimeMillis(), het = m.getOrDefault(l, 0L);
        if (het > gio) { if (bao) pl.thanhNho(p, "&c" + l.ten + " còn " + T.so((het - gio) / 1000.0) + "s"); return true; }
        m.put(l, gio + giay * 1000L); return false;
    }

    /** Tế phù: lá phù dựng đứng trước mặt, cháy dần từ dưới lên. */
    private void tePhu(Player p, Loai l, int so) {
        int rgb = switch (l.nhom) { case CONG_KICH -> 0xFF5030; case PHONG_NGU -> 0xFFD84A; case KHONG_CHE -> 0x70D0FF; case THAN_PHAP -> 0x90FFB0; case PHU_TRO -> 0xF0A0FF; };
        pl.phapThuat.pt.dien(p, null, 9, c -> {
            Location m = p.getEyeLocation(); Vector h = PhapTuong.phang(m.getDirection()), f = PhapTuong.phai(h);
            if (c.t == 0) for (int i = 0; i < so; i++) { c.vat(Material.PAPER, m, rgb); c.chu("敕", 0xE02010, m); }
            for (int i = 0; i < so; i++) {
                double x = (i - (so - 1) / 2.0) * 0.9, s = 0.8 * PhapTuong.ham(c.doan(0, 3)) * (1 - c.doan(5, 9)); Location t = PhapTuong.cong(PhapTuong.cong(m, h, 1.5), f, x).add(0, -0.1 - Math.abs(x) * 0.15, 0);
                c.vat.get(i * 2).dat(t, PhapTuong.nhin(h.clone().multiply(-1)), s); c.vat.get(i * 2 + 1).dat(PhapTuong.cong(t, h, -0.06), PhapTuong.nhin(h.clone().multiply(-1)), s * 1.6);
                HieuUng.hat(t.clone().add(0, -0.4 + c.t * 0.1, 0), "FLAME", 2, 0.15, 0.02, 0.15, 0.005);
            }
        });
        p.getWorld().playSound(p.getLocation(), "item.firecharge.use", 0.5f, 1.8f);
    }
    private void chuTrenDau(Player p, LivingEntity e, String chu, int rgb, int tick) {
        pl.phapThuat.pt.dien(p, null, tick, c -> {
            if (!e.isValid() || e.getWorld() != c.w) { c.ket(); return; }
            Location l = e.getLocation().add(0, e.getHeight() + 0.9, 0); if (c.t == 0) { c.chu(chu, rgb, l); c.chu(chu, rgb, l); }
            for (int i = 0; i < 2; i++) c.vat.get(i).dat(l, PhapTuong.quayY(c.t * 0.12 + i * Math.PI), 4 * PhapTuong.ham(c.doan(0, 5)));
        });
    }

    private boolean phuMoi(Player p, NguoiChoi n, Loai l, ItemStack it) {
        if (l == Loai.THE_THAN) { T.gui(p, "&eThế Thân Phù &7tự kích hoạt khi trúng đòn kết liễu, chỉ cần mang theo."); return true; }
        if (n.canhGioi < 1) { T.gui(p, "&cPhàm nhân không có linh lực để dẫn kích lá phù này."); return true; }
        boolean tc = n.canhGioi >= 2, tao = p.getGameMode() == GameMode.CREATIVE; double hb = heBac(it);
        if ((l == Loai.HOA_NHA || l == Loai.TRUY_HON || l == Loai.NGU_LOI || EnumSet.of(Loai.LOI_KICH, Loai.THIEN_LOI, Loai.HUYET_BAO, Loai.PHONG_AN, Loai.CAM_KHONG, Loai.KHOI_LOI).contains(l)) && camDongThu(p)) return true;
        LivingEntity dich = l == Loai.TRUY_HON || l == Loai.HOA_NHA ? pl.docQuyen.dich(p, 34) : l == Loai.LOI_KICH || l == Loai.PHONG_AN ? pl.docQuyen.dich(p, CanBang.tamPhep(pl, p)) : null;
        if (l == Loai.TRUY_HON && dich == null) { T.gui(p, "&cHãy nhìn thẳng vào kẻ cần truy tung!"); return true; }
        if ((l == Loai.LOI_KICH || l == Loai.PHONG_AN) && dich == null) { T.gui(p, "&cHãy nhìn thẳng vào kẻ địch để tế phù!"); return true; }
        if (l == Loai.TRUYEN_TONG && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p) || pl.biCanh.trongBiCanh(p.getWorld()))) { T.gui(p, "&cKhông thể truyền tống lúc này!"); return true; }
        Location den = l == Loai.NA_DI ? diemNaDi(p) : null;
        if (l == Loai.NA_DI && den == null) { T.gui(p, "&cHư không quanh đây hỗn loạn, không tìm được chỗ đặt chân."); return true; }
        if (l == Loai.NA_DI && (pl.tuLuyen.ds.containsKey(p.getUniqueId()) || pl.doKiep.dang(p))) { T.gui(p, "&cKhông thể na di lúc này!"); return true; }
        double dan = switch (l) { case HOA_NHA -> tc ? 12 : 4; case NGU_LOI -> tc ? 24 : 12; case NA_DI -> tc ? 20 : 10; case HOI_NGUYEN -> 0; default -> tc ? 12 : 5; };
        dan = dan <= 0 ? 0 : Luat.tonDiem(dan, tc ? 2 : 1, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
        if (!tao && n.linhLuc < dan) { pl.thanhNho(p, "&cThiếu linh lực dẫn kích: " + T.soLon(n.linhLuc) + "/" + T.soLon(dan)); return true; }
        int giayCho = l == Loai.NA_DI ? 15 : l == Loai.NGU_LOI ? 10 : l == Loai.HOI_NGUYEN ? 6 : l == Loai.THIEN_LOI ? 25 : l == Loai.PHONG_AN ? 20 : l == Loai.CAM_KHONG ? 30 : l == Loai.KHOI_LOI ? 60 : l == Loai.TRUYEN_TONG ? 20 : 0;
        if (giayCho > 0 && dangCho(p, l, giayCho, true)) return true;
        int so = l == Loai.HOA_NHA && tc && p.isSneaking() && (tao || it.getAmount() >= 3) ? 3 : 1;
        if (!tao) { it.setAmount(it.getAmount() - so); n.linhLuc -= dan; }
        tePhu(p, l, so);
        double kn = pl.luat.chiSo(n).kyNang() * hb;
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline() || p.isDead()) return;
            switch (l) {
                case HOA_NHA -> hoaNha(p, dich, 4.2 * kn, so * 3);
                case NA_DI -> naDi(p, den);
                case TRUY_HON -> { if (dich.isValid()) { pl.docQuyen.truyHon(p, dich); chuTrenDau(p, dich, "追", 0xFF5050, 40); p.playSound(p.getLocation(), "entity.phantom.bite", 1f, 0.6f); T.gui(p, "&c✦ Truy Hồn Phù! &7Ấn ký bám theo &f" + dich.getName() + " &7trong 30 giây."); } }
                case HOI_NGUYEN -> hoiNguyen(p, n);
                case NGU_LOI -> nguLoi(p, 5.5 * kn);
                case LOI_KICH -> pl.phapThuat.pt.dien(p, null, 26, c -> { if (!dich.isValid() || dich.getWorld() != c.w) { c.ket(); return; } if (c.t % 8 == 0) { Location x = dich.getLocation(); c.w.strikeLightningEffect(x); PhapTuong.set(PhapTuong.cong(x, 0, 18, 0), x, 0xD0A0FF, 1, 1); c.danh(dich, 4.5 * kn * (PhapThuat.vongLinh(dich) ? 1.6 : 1)); HieuUng.hat(x, "ELECTRIC_SPARK", 30, 0.6, 1, 0.6, 0.3); } });
                case THIEN_LOI -> pl.daiCanh.loiKiem(p, PhapThuat.san(pl.phapThuat.ngam(p, CanBang.tamPhep(pl, p))), 30, 5 * kn, 4, 45);
                case HUYET_BAO -> huyetBao(p, 9 * kn);
                case HO_THE -> pl.hieuLuc.hoThe(p, n, "HO_THE_PHU", "&eHộ Thể Phù", Math.min(0.6, 0.36 + 0.04 * hb), Math.min(60, 25 * hb), 0xFFE060, "END_ROD");
                case PHAN_CHAN -> { pl.hieuLuc.hoThe(p, n, "PHAN_CHAN", "&6Phản Chấn Phù", 0.25, 20 * Math.min(2, hb), 0xFFA030, "CRIT"); n.phanDen = System.currentTimeMillis() + (long) (20_000 * Math.min(2, hb)); n.phanTiLe = 0.3; }
                case BICH_BA -> { pl.hieuLuc.hoThe(p, n, "BICH_BA", "&9Bích Ba Phù", 0.35, 25 * Math.min(2, hb), 0x3090FF, "SPLASH"); p.setFireTicks(0); p.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 1200, 0, false, false, true)); for (LivingEntity e : pl.thiTrien.quanh(p, p.getLocation(), 6, null)) e.setVelocity(e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0).normalize().multiply(1.3).setY(0.4)); for (double r = 1; r < 6; r++) PhapTuong.vong(PhapTuong.cong(p.getLocation(), 0, 0.3, 0), r, 0x3090FF, 1.6f, 40, r); p.getWorld().playSound(p.getLocation(), "entity.generic.splash", 1.3f, 0.7f); }
                case NGU_PHONG -> { int t = (int) (1200 * Math.min(3, hb)); p.setVelocity(p.getLocation().getDirection().multiply(0.8).setY(1.5)); for (PotionEffectType x : List.of(PotionEffectType.JUMP, PotionEffectType.SPEED)) p.addPotionEffect(new PotionEffect(x, t, 2, false, false, true)); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, t, 0, false, false, true)); HieuUng.vongXoan(p.getLocation(), "CLOUD", 1.6, 40, 2.5); p.getWorld().playSound(p.getLocation(), "entity.breeze.wind_burst", 1f, 1f); }
                case PHA_AO -> phaAo(p);
                case PHONG_AN -> { int lech = pl.docQuyen.chenh(p, dich), ms = (int) ((lech < 0 ? 1000 : 4000) * Math.min(1.6, hb)); if (dich instanceof Player q) { NguoiChoi nq = pl.kho.lay(q.getUniqueId()); if (nq != null) nq.camLangDen = Math.max(nq.camLangDen, System.currentTimeMillis() + ms); pl.docQuyen.phaChieu(q); T.gui(q, "&8Kinh mạch bị phong ấn &f" + ms / 1000.0 + " giây&8!"); } else { dich.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, ms / 50, 3)); dich.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, ms / 50, 4)); } chuTrenDau(p, dich, "封", 0x8060FF, ms / 50); HieuUng.vongXoan(dich.getLocation(), "ENCHANTMENT_TABLE", 1.2, 40, 2.2); dich.getWorld().playSound(dich.getLocation(), "block.chain.place", 1.3f, 0.5f); }
                case CAM_KHONG -> camKhong(p, 15 * Math.min(2, hb));
                case KHOI_LOI -> khoiLoi(p, 5 * kn, (int) (45 * Math.min(2, hb)));
                case TRUYEN_TONG -> truyenTong(p, p.isSneaking());
                case TAM_DUOC -> pl.linhDuoc.doTim(p, 100, 220);
                default -> { }
            }
        }, 5L);
        return true;
    }

    private void huyetBao(Player p, double luc) {
        double max = pl.mauToiDa(p); p.setHealth(Math.max(1, p.getHealth() - max * 0.1)); Location g = PhapThuat.san(pl.phapThuat.ngam(p, CanBang.tamPhep(pl, p)));
        pl.phapThuat.pt.dien(p, null, 24, c -> {
            if (c.t == 0) c.tieng(g, "entity.warden.heartbeat", 2, 0.8); if (c.t < 12) { PhapTuong.vong(PhapTuong.cong(g, 0, 0.2, 0), 10 - c.t * 0.75, 0xC00018, 2f, 50, c.t * 0.2); return; }
            if (c.t == 12) { HieuUng.hat(g, "EXPLOSION_LARGE", 10, 3, 1, 3, 0); c.tieng(g, "entity.generic.explode", 1.6, 0.6); List<LivingEntity> l = pl.thiTrien.quanh(p, g, 10, null); for (LivingEntity e : l) c.danh(e, luc); if (!l.isEmpty()) p.setHealth(Math.min(max, p.getHealth() + max * Math.min(0.2, 0.04 * l.size()))); }
            PhapTuong.vong(PhapTuong.cong(g, 0, 0.3, 0), (c.t - 11) * 1.0, 0xFF3040, 2.4f, 60, 0); for (int i = 0; i < 6; i++) PhapTuong.mau(PhapTuong.tron(g, 3, c.t + i, (c.t - 12) * 0.8), 0x900010, 2f);
        });
    }
    private void phaAo(Player p) {
        int c = 0; for (PotionEffectType t : List.of(PotionEffectType.BLINDNESS, PotionEffectType.CONFUSION, PotionEffectType.DARKNESS)) p.removePotionEffect(t);
        for (Entity x : p.getNearbyEntities(32, 32, 32)) if (x instanceof LivingEntity e && e != p && (e.hasPotionEffect(PotionEffectType.INVISIBILITY) || e.isInvisible()) && pl.thiTrien.trung(p, e)) { e.removePotionEffect(PotionEffectType.INVISIBILITY); e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 200, 0, false, false)); c++; }
        for (int i = 1; i <= 16; i++) { int k = i; Bukkit.getScheduler().runTaskLater(pl, () -> PhapTuong.vong(PhapTuong.cong(p.getLocation(), 0, 0.4, 0), k * 2, 0x90E0FF, 1.8f, 60, k), i); } p.getWorld().playSound(p.getLocation(), "block.amethyst_block.resonate", 1.2f, 1.6f); T.gui(p, c > 0 ? "&bẢo ảnh tan vỡ: lộ ra &f" + c + " &bkẻ ẩn thân!" : "&bQuanh đây 32 ô không có kẻ nào ẩn thân.");
    }
    private void camKhong(Player p, double giay) {
        Location g = p.getLocation(); pl.phapThuat.pt.dien(p, null, (int) (giay * 20), c -> {
            if (c.t == 0) c.tieng(g, "block.beacon.activate", 1.5, 0.5); if (c.t % 5 == 0) { PhapTuong.vong(PhapTuong.cong(g, 0, 0.3, 0), 20, 0x8060FF, 2f, 90, c.t * 0.02); PhapTuong.vong(PhapTuong.cong(g, 0, 22, 0), 20, 0x503090, 2f, 60, -c.t * 0.02); } if (c.t % 10 != 0) return;
            for (Entity x : c.w.getNearbyEntities(PhapTuong.cong(g, 0, 20, 0), 20, 26, 20)) { if (!pl.thiTrien.trung(p, x) || !(x instanceof LivingEntity e)) continue; if (e instanceof Player q) { boolean b = false; if (pl.phiHanh.dangBay(q.getUniqueId())) { pl.phiHanh.tat(q, "&cCấm Không Phù kéo ngươi xuống đất!"); b = true; } if (pl.donQuang.dangBay(q.getUniqueId())) { pl.donQuang.tat(q, "&cCấm Không Phù kéo ngươi xuống đất!", true); b = true; } if (!b && q.isGliding()) { q.setGliding(false); b = true; } if (!b) continue; e.setVelocity(new Vector(0, -0.8, 0)); } else if (!e.isOnGround()) e.setVelocity(new Vector(0, -0.9, 0)); }
        });
    }
    private void khoiLoi(Player p, double luc, int giay) {
        Location l = p.getLocation(); IronGolem g = l.getWorld().spawn(l, IronGolem.class, x -> { x.setPersistent(false); x.setPlayerCreated(true); x.setInvulnerable(true); x.addScoreboardTag("tt_khoi_loi"); x.setCustomName(T.c("&7Khôi Lỗi của &f" + p.getName())); x.setCustomNameVisible(true); }); HieuUng.vongXoan(l, "ENCHANTMENT_TABLE", 1.6, 50, 3); l.getWorld().playSound(l, "entity.iron_golem.repair", 1.2f, 0.6f);
        new BukkitRunnable() { int t; public void run() {
            if (++t > giay * 2 || !g.isValid() || !p.isOnline() || p.isDead() || p.getWorld() != g.getWorld()) { if (g.isValid()) { HieuUng.hat(g.getLocation().add(0, 1, 0), "LARGE_SMOKE", 30, 0.6, 1, 0.6, 0.03); g.remove(); } cancel(); return; }
            if (g.getLocation().distanceSquared(p.getLocation()) > 30 * 30) g.teleport(p); List<LivingEntity> ds = pl.thiTrien.quanh(p, g.getLocation(), 16, e -> e instanceof Enemy || e instanceof Mob m && p.equals(m.getTarget()) || e instanceof Player); LivingEntity e = ds.isEmpty() ? null : ds.get(0);
            if (e == null) { g.setTarget(null); if (g.getLocation().distanceSquared(p.getLocation()) > 25) g.getPathfinder().moveTo(p, 1.3); return; } g.getPathfinder().moveTo(e, 1.4); if (g.getLocation().distanceSquared(e.getLocation()) < 12 && t % 2 == 0) { g.playEffect(EntityEffect.IRON_GOLEN_ATTACK); pl.thiTrien.danh(p, e, luc); e.setVelocity(e.getVelocity().add(new Vector(0, 0.35, 0))); g.getWorld().playSound(g.getLocation(), "entity.iron_golem.attack", 1f, 0.9f); }
        } }.runTaskTimer(pl, 10, 10);
    }
    private void truyenTong(Player p, boolean thanh) {
        double[] mau = {p.getHealth()}; Location dau = p.getLocation(); T.gui(p, "&5Trận văn hiện dưới chân, giữ yên 3 giây...");
        pl.phapThuat.pt.dien(p, null, 62, c -> {
            if (p.getHealth() < mau[0] - 0.01 || p.getLocation().getWorld() != dau.getWorld() || p.getLocation().distanceSquared(dau) > 2) { T.gui(p, "&cTrận truyền tống bị đứt!"); c.tieng(dau, "block.glass.break", 1, 0.8); c.ket(); return; } mau[0] = p.getHealth();
            if (c.t % 2 == 0) PhapTuong.tranDo(dau, 2.2 * c.doan(0, 40), 6, c.t * 0.05, 0xA060FF, 0xE0C0FF); PhapTuong.mau(PhapTuong.tron(dau, 1.4, c.t * 0.4, c.t % 20 * 0.12), 0xC090FF, 1.6f); if (c.t % 15 == 0) c.tieng(dau, "block.beacon.ambient", 1, 1 + c.t * 0.01); if (c.t != 60) return;
            Location den = thanh && pl.khongGian.world() != null ? pl.khongGian.viTriChuThanh() : p.getBedSpawnLocation() != null ? p.getBedSpawnLocation() : Bukkit.getWorlds().get(0).getSpawnLocation(); pl.phapThien.mienTruTam(p); c.tieng(dau, "entity.enderman.teleport", 1, 0.6); if (den != null && p.teleport(den, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN)) { p.setFallDistance(0); HieuUng.vongXoan(den, "PORTAL", 1.4, 40, 2); T.gui(p, "&5✦ Truyền tống hoàn tất."); }
        });
    }

    private void hoaNha(Player p, LivingEntity muc, double luc, int so) {
        Location m = p.getEyeLocation(); Vector h = m.getDirection().normalize(), f = PhapTuong.phai(h); Location xa = PhapTuong.cong(m, h, 18);
        List<LivingEntity> gan = muc == null ? pl.thiTrien.quanh(p, p.getLocation(), 18, null) : List.of(muc); Location[] vt = new Location[so]; boolean[] het = new boolean[so];
        pl.phapThuat.pt.dien(p, null, 50, c -> {
            if (c.t == 0) { for (int i = 0; i < so; i++) { vt[i] = PhapTuong.cong(m, f, (i - (so - 1) / 2.0) * 0.8); c.vat(Material.MAGMA_BLOCK, m, 0xFF6010); c.vat(Material.ORANGE_CONCRETE, m, 0xFF9030); c.vat(Material.ORANGE_CONCRETE, m, 0xFF9030); } c.tieng(m, "entity.phantom.flap", 1, 1.5); }
            for (int i = 0; i < so; i++) {
                if (het[i]) continue;
                LivingEntity e = gan.isEmpty() ? null : gan.get(i % gan.size()); boolean song = e != null && e.isValid() && e.getWorld() == c.w; Location d = song ? e.getLocation().add(0, e.getHeight() * 0.6, 0) : xa;
                Vector v = d.toVector().subtract(vt[i].toVector()); double con = v.length();
                if (con < 1.1 || c.t >= 46) {
                    het[i] = true; for (int j = 0; j < 3; j++) c.vat.get(i * 3 + j).an(vt[i]);
                    HieuUng.hat(vt[i], "FLAME", 18, 0.3, 0.3, 0.3, 0.08); c.tieng(vt[i], "entity.generic.explode", 0.6, 1.6);
                    if (song && con < 1.6 && pl.thiTrien.trung(p, e)) { c.danh(e, luc); e.setFireTicks(60); }
                    continue;
                }
                v.normalize(); vt[i].add(v.clone().multiply(Math.min(con, 0.85))).add(f.clone().multiply(Math.sin(c.t * 0.5 + i) * 0.16 * Math.min(1, con / 6))).add(0, Math.cos(c.t * 0.6 + i * 2) * 0.1 * Math.min(1, con / 6), 0);
                Quaternionf q = PhapTuong.nhin(v); float dap = (float) Math.sin(c.t * 1.1 + i) * 0.7f; Vector cf = PhapTuong.phai(v);
                c.vat.get(i * 3).dat(vt[i], q, 0.28, 0.28, 0.7); for (int j = 0; j < 2; j++) c.vat.get(i * 3 + 1 + j).dat(PhapTuong.cong(vt[i], cf, j == 0 ? 0.4 : -0.4).add(0, dap * 0.25, 0), new Quaternionf(q).rotateZ(j == 0 ? -dap : dap), 0.7, 0.05, 0.4);
                HieuUng.hat(vt[i], "FLAME", 1, 0.05, 0.05, 0.05, 0);
            }
        });
    }

    /** Chỗ hạ chân cách 35-60 ô: ưu tiên hướng nhìn, không được thì xoay dần quanh người. Chỉ xét chunk đã nạp. */
    private Location diemNaDi(Player p) {
        World w = p.getWorld(); Location o = p.getLocation(); Vector h = PhapTuong.phang(p.getEyeLocation().getDirection());
        for (int i = 0; i < 12; i++) {
            Vector d = h.clone().rotateAroundY((i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 6);
            for (double xa = 55; xa >= 35; xa -= 5) {
                Location l = PhapTuong.cong(o, d, xa); int x = l.getBlockX(), z = l.getBlockZ();
                if (!w.isChunkLoaded(x >> 4, z >> 4) || !w.getWorldBorder().isInside(l)) continue;
                int y = Integer.MIN_VALUE;
                if (w.getEnvironment() == World.Environment.NETHER) { for (int k = o.getBlockY() + 12; k > o.getBlockY() - 16; k--) if (w.getBlockAt(x, k, z).getType().isSolid() && w.getBlockAt(x, k + 1, z).getType().isAir() && w.getBlockAt(x, k + 2, z).getType().isAir()) { y = k; break; } }
                else y = w.getHighestBlockYAt(x, z);
                if (y == Integer.MIN_VALUE || Math.abs(y - o.getY()) > 40 || !w.getBlockAt(x, y, z).getType().isSolid() || w.getBlockAt(x, y, z).getType() == Material.MAGMA_BLOCK) continue;
                Location kq = new Location(w, x + 0.5, y + 1.0, z + 0.5, o.getYaw(), o.getPitch());
                if (kq.getBlock().isPassable() && !kq.getBlock().isLiquid() && kq.clone().add(0, 1, 0).getBlock().isPassable() && !pl.khongGian.trongVungBaoVe(kq)) return kq;
            }
        }
        return null;
    }
    private void naDi(Player p, Location den) {
        Location tu = p.getLocation();
        for (Location l : List.of(tu, den)) { for (int i = 0; i < 40; i++) PhapTuong.mau(PhapTuong.tron(l, 1.6 - i * 0.035, i * 0.5, 0.2 + i * 0.05), i % 3 == 0 ? 0xC080FF : 0x100818, 2f); HieuUng.hat(l.clone().add(0, 1, 0), "PORTAL", 40, 0.4, 0.7, 0.4, 0.6); }
        pl.phapThien.mienTruTam(p);
        if (!p.teleport(den, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN)) return;
        p.setFallDistance(0); pl.vanKiem.boKhoa(p.getUniqueId());
        for (Entity e : tu.getWorld().getNearbyEntities(tu, 48, 32, 48)) if (e instanceof Mob m && p.equals(m.getTarget())) m.setTarget(null);
        tu.getWorld().playSound(tu, "entity.enderman.teleport", 1f, 0.5f); den.getWorld().playSound(den, "entity.enderman.teleport", 1f, 0.7f);
        T.gui(p, "&5&l✦ Tiểu Na Di Phù! &7Hư không khép lại sau lưng, đã đi xa &f" + Math.round(tu.distance(den)) + " ô&7.");
    }
    private void hoiNguyen(Player p, NguoiChoi n) {
        double[] mau = {p.getHealth()};
        T.gui(p, "&a&l✦ Hồi Nguyên Phù! &7Linh quang tụ về đan điền...");
        pl.phapThuat.pt.dien(p, null, 100, c -> {
            double tran = pl.mauToiDa(p); Location o = p.getLocation();
            if (p.getHealth() < mau[0] - tran * 0.12) { T.gui(p, "&cHồi Nguyên Phù bị đánh gãy!"); c.tieng(o, "block.glass.break", 1, 1); c.ket(); return; }
            if (c.t % 10 == 9) { double ll = pl.luat.chiSoTong(p, n).linhLuc(); n.linhLuc = Math.min(ll, n.linhLuc + ll * 0.03); if (p.getHealth() < tran) p.setHealth(Math.min(tran, p.getHealth() + tran * 0.015)); c.tieng(o, "block.amethyst_block.chime", 0.6, 1.4); }
            mau[0] = p.getHealth();
            for (int i = 0; i < 3; i++) PhapTuong.mau(PhapTuong.tron(o, 0.9, c.t * 0.25 + i * 2.1, (c.t * 0.05 + i * 0.6) % 2), 0x50F0A0, 1.4f);
        });
    }
    private void nguLoi(Player p, double luc) {
        Location g = PhapThuat.san(pl.phapThuat.ngam(p, 12)); double R = 12;
        T.gui(p, "&d&l✦ Ngũ Lôi Trấn Nhạc! &7Trận đồ trấn giữ một phương trong 8 giây.");
        pl.phapThuat.pt.dien(p, null, 160, c -> {
            if (c.t == 0) { for (int i = 0; i < 5; i++) c.vat(Material.PAPER, g, 0xC070FF); c.chu("五雷鎮嶽", 0xD0A0FF, g); c.tieng(g, "block.beacon.activate", 1.4, 0.6); }
            double k = PhapTuong.ham(c.doan(0, 10)) * (1 - c.doan(150, 159));
            if (c.t % 2 == 0) for (int i = 0; i < 5; i++) c.vat.get(i).dat(PhapTuong.tron(g, R * 0.9, c.t * 0.01 + i * Math.PI * 0.4, 1.6 + Math.sin(c.t * 0.1 + i) * 0.2), PhapTuong.quayY(c.t * 0.05), 1.3 * k);
            if (c.t % 5 == 0) { c.vat.get(5).dat(PhapTuong.cong(g, 0, 0.1, 0), PhapTuong.ngua(c.t * 0.01), 14 * k); PhapTuong.tranDo(g, R * k, 5, c.t * 0.01, 0xB060FF, 0xE8D0FF); }
            if (c.t % 24 != 20) return;
            List<LivingEntity> ds = pl.thiTrien.quanh(p, g, R, null);
            for (LivingEntity e : ds) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 30, 2, false, true, false));
            for (int i = 0; i < Math.min(3, ds.size()); i++) { LivingEntity e = ds.get(i); Location l = e.getLocation(); PhapTuong.set(PhapTuong.cong(l, 0, 16, 0), l, 0xC070FF, 0.8, 1); c.danh(e, luc * (PhapThuat.vongLinh(e) ? 1.8 : 1)); c.tieng(l, "entity.lightning_bolt.impact", 1, 1.2); }
        });
    }

    /** Thế Thân Thảo Nhân: gánh một đòn kết liễu. Tìm ở tay phụ trước rồi tới túi đồ. */
    boolean theThan(Player p) {
        org.bukkit.inventory.PlayerInventory kho = p.getInventory(); int o = -1;
        if (doc(kho.getItemInOffHand()) == Loai.THE_THAN) o = 40;
        else for (int i = 0; i < 36; i++) if (doc(kho.getItem(i)) == Loai.THE_THAN) { o = i; break; }
        if (o < 0 || dangCho(p, Loai.THE_THAN, 60, false)) return false;
        ItemStack it = kho.getItem(o); it.setAmount(it.getAmount() - 1); kho.setItem(o, it.getAmount() <= 0 ? null : it);
        Location tu = p.getLocation(), toi = tu.clone(); Vector lui = PhapTuong.phang(tu.getDirection()).multiply(-1);
        for (double d = 1; d <= 12; d += 0.5) { Location x = PhapTuong.cong(tu, lui, d); if (!x.getBlock().isPassable() || !x.clone().add(0, 1, 0).getBlock().isPassable()) break; if (!x.getBlock().isLiquid()) toi = x; }
        p.setHealth(Math.max(1, pl.mauToiDa(p) * 0.2)); p.setFireTicks(0); p.setFallDistance(0); pl.docQuyen.batTuTam(p, 30);
        pl.phapThien.mienTruTam(p); p.teleport(toi, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN); p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 40, 0, false, false, false));
        pl.phapThuat.pt.dien(p, null, 24, c -> {
            if (c.t == 0) { c.vat(Material.HAY_BLOCK, tu); c.vat(Material.HAY_BLOCK, tu); c.vat(Material.HAY_BLOCK, tu); c.chu("替", 0xE02010, tu); c.tieng(tu, "item.totem.use", 1, 1.2); }
            double s = 1 - c.doan(12, 16); c.vat.get(0).dat(PhapTuong.cong(tu, 0, 0.8, 0), new Quaternionf(), 0.5 * s, 1.2 * s, 0.35 * s); c.vat.get(1).dat(PhapTuong.cong(tu, 0, 1.65, 0), new Quaternionf(), 0.45 * s); c.vat.get(2).dat(PhapTuong.cong(tu, 0, 1.15, 0), new Quaternionf(), 1.5 * s, 0.22 * s, 0.22 * s); c.vat.get(3).dat(PhapTuong.cong(tu, 0, 2.6, 0), PhapTuong.quayY(c.t * 0.2), 4 * s);
            HieuUng.hat(PhapTuong.cong(tu, 0, 1, 0), "FLAME", 6, 0.3, 0.6, 0.3, 0.02);
            if (c.t == 12) { HieuUng.hat(PhapTuong.cong(tu, 0, 1, 0), "EXPLOSION_LARGE", 2, 0.4, 0.4, 0.4, 0); PhapTuong.bui(PhapTuong.cong(tu, 0, 1, 0), 0xFFD040, 3f, 60, 1.5, 1, 1.5); c.tieng(tu, "entity.generic.explode", 1, 1.3); }
        });
        T.gui(p, "&e&l✦ THẾ THÂN! &7Hình nhân gánh thay một mạng, lá phù hóa tro.");
        return true;
    }

    @FunctionalInterface
    private interface KhiCham {
        void chay(Location cur, Entity dich);
    }

    private void phongBua(Player p, Location mat, Vector huong, Material icon, String hat, double tamXa, double tocDo, KhiCham onHit) {
        World w = p.getWorld();
        ItemDisplay disp;
        try {
            disp = w.spawn(mat.clone().add(huong.clone().multiply(0.8)), ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(icon));
                d.setBillboard(icon == Material.PAPER ? Display.Billboard.CENTER : Display.Billboard.FIXED);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                float sc = icon == Material.IRON_SWORD ? 1.1f : 0.85f;
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(sc, sc, sc), new Quaternionf()));
            });
        } catch (RuntimeException | LinkageError e) {
            disp = null;
        }
        ItemDisplay fDisp = disp;
        new BukkitRunnable() {
            double di = 0.8;
            @Override public void run() {
                di += tocDo;
                Location cur = mat.clone().add(huong.clone().multiply(di));
                if (fDisp != null && fDisp.isValid()) {
                    fDisp.teleport(cur);
                    if (icon != Material.PAPER) {
                        float yaw = (float) Math.atan2(-huong.getX(), huong.getZ());
                        fDisp.setTransformation(new Transformation(
                                new Vector3f(),
                                new Quaternionf().rotateY(-yaw).rotateZ((float) (di * 0.8)),
                                new Vector3f(1.0f, 1.0f, 1.0f),
                                new Quaternionf()));
                    }
                }
                HieuUng.hat(cur, hat, 2, 0.08, 0.08, 0.08, 0.01);
                Entity trungDich = null;
                for (Entity e : w.getNearbyEntities(cur, 1.4, 1.4, 1.4)) {
                    if (pl.thiTrien.trung(p, e)) { trungDich = e; break; }
                }
                if (trungDich != null || di >= tamXa || cur.getBlock().getType().isSolid()) {
                    if (fDisp != null) fDisp.remove();
                    onHit.chay(cur, trungDich);
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
    }
}
