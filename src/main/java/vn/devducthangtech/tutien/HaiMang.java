package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/**
 * Hệ thống 2 mạng từ Nguyên Anh trở lên (v1.14.0):
 * - Nguyên Anh (cg == 4): Chết sẽ hóa thành hình thái Nguyên Anh (thu nhỏ 2 lần -> scale 0.5x).
 *   Có thể ĐOẠT XÁ người chơi khác (giết hoặc đánh khi địch < 40% HP / Sneak+chuột phải) để khôi phục nhục thân!
 *   Nếu bị giết trong lúc là Nguyên Anh -> chết hẳn.
 * - Hóa Thần trở lên (cg >= 5): Chết sẽ còn lại Thần Hồn, cần trúng 2 hit chí mạng mới chết hẳn!
 */
final class HaiMang {
    enum TrangThai {
        NGUYEN_ANH,
        THAN_HON
    }

    static final class Phien {
        final TrangThai loai;
        int soHitConLai;
        long hetHanMs;
        long mienThuongDenMs;
        final double scaleGoc;

        Phien(TrangThai loai, int soHitConLai, long hetHanMs, double scaleGoc) {
            this.loai = loai;
            this.soHitConLai = soHitConLai;
            this.hetHanMs = hetHanMs;
            this.scaleGoc = scaleGoc;
        }
    }

    private final TuTienPlugin pl;
    private final Attribute attrScale;
    final Map<UUID, Phien> ds = new HashMap<>();

    HaiMang(TuTienPlugin pl) {
        this.pl = pl;
        Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("scale"));
        if (a == null) a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.scale"));
        this.attrScale = a;
    }

    boolean dangCo(UUID id) {
        return ds.containsKey(id);
    }

    boolean laNguyenAnh(UUID id) {
        Phien ph = ds.get(id);
        return ph != null && ph.loai == TrangThai.NGUYEN_ANH;
    }

    boolean laThanHon(UUID id) {
        Phien ph = ds.get(id);
        return ph != null && ph.loai == TrangThai.THAN_HON;
    }

    private double layScale(Player p) {
        if (attrScale == null) return 1.0;
        AttributeInstance inst = p.getAttribute(attrScale);
        return inst == null ? 1.0 : inst.getBaseValue();
    }

    private void datScale(Player p, double v) {
        if (attrScale == null) return;
        AttributeInstance inst = p.getAttribute(attrScale);
        if (inst == null) return;
        try {
            inst.setBaseValue(Math.max(0.0625, Math.min(16.0, v)));
        } catch (IllegalArgumentException ignored) {}
    }

    /**
     * Gọi từ EntityDamageEvent (HIGHEST) trước khi người chơi chết hẳn.
     * Trả về true nếu đã chặn cái chết (vào trạng thái Nguyên Anh / Thần Hồn hoặc hấp thu 1 hit).
     */
    boolean xuLyTuVong(Player p, NguoiChoi n, double finalDmg) {
        if (p == null || n == null || n.canhGioi < 4) return false;
        UUID id = p.getUniqueId();
        long now = System.currentTimeMillis();
        Phien ph = ds.get(id);

        if (ph != null) {
            if (ph.loai == TrangThai.THAN_HON) {
                if (now < ph.mienThuongDenMs) return true;
                ph.soHitConLai--;
                ph.mienThuongDenMs = now + 700L;
                if (ph.soHitConLai > 0) {
                    p.setHealth(Math.max(1.0, pl.mauToiDa(p) * 0.25));
                    p.setNoDamageTicks(18);
                    HieuUng.vongXoan(p.getLocation(), "SOUL_FIRE_FLAME", 1.8, 24, 1.5);
                    p.getWorld().playSound(p.getLocation(), "entity.vex.hurt", 1.0f, 0.7f);
                    T.gui(p, "&d&l✦ THẦN HỒN CHẤN ĐỘNG! &cCòn lại &f" + ph.soHitConLai + " hit &cđể diệt tuyệt!");
                    pl.thanhNho(p, "&d&l✦ Thần Hồn: Còn " + ph.soHitConLai + " mạng hit!");
                    return true;
                }
                // Hết hit -> chết hẳn
                huy(p, false);
                return false;
            }
            // Nguyên Anh bị giết lần 2 -> chết hẳn
            huy(p, false);
            return false;
        }

        // Lần chết đầu tiên
        double scaleGoc = layScale(p);
        if (n.canhGioi == 4) {
            Phien moi = new Phien(TrangThai.NGUYEN_ANH, 1, now + 90_000L, scaleGoc);
            ds.put(id, moi);
            datScale(p, 0.5); // Thu nhỏ 2 lần!
            double hpMax = pl.mauToiDa(p);
            p.setHealth(Math.max(4.0, hpMax * 0.35));
            p.setFireTicks(0);
            p.setNoDamageTicks(30);
            p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 90 * 20, 0, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 90 * 20, 2, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, 90 * 20, 1, false, false, true));
            HieuUng.vongXoan(p.getLocation(), "PORTAL", 2.0, 36, 2.0);
            p.getWorld().playSound(p.getLocation(), "entity.enderman.teleport", 1.2f, 1.5f);
            p.sendTitle(T.c("&d&lNGUYÊN ANH XUẤT KHIẾU"), T.c("&7Thu nhỏ 2 lần | Đoạt xá địch để khôi phục nhục thân!"), 5, 60, 15);
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d&l✦ &f" + p.getName() + " &dnhục thân hủy diệt, &fNguyên Anh &dxuất khiếu độn thoát!"));
            return true;
        } else {
            // Hóa Thần trở lên: Thần Hồn cần 2 hit mới chết hẳn
            Phien moi = new Phien(TrangThai.THAN_HON, 2, now + 120_000L, scaleGoc);
            moi.mienThuongDenMs = now + 800L;
            ds.put(id, moi);
            datScale(p, 0.7);
            double hpMax = pl.mauToiDa(p);
            p.setHealth(Math.max(4.0, hpMax * 0.30));
            p.setFireTicks(0);
            p.setNoDamageTicks(30);
            p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 120 * 20, 0, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 120 * 20, 0, false, false, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 120 * 20, 2, false, false, true));
            HieuUng.vongXoan(p.getLocation(), "SOUL_FIRE_FLAME", 2.5, 40, 2.5);
            p.getWorld().playSound(p.getLocation(), "entity.wither.spawn", 0.9f, 1.4f);
            p.sendTitle(T.c("&5&lTHẦN HỒN BẤT DIỆT"), T.c("&7Kẻ địch cần đánh trúng thêm &f2 hit &7mới diệt được!"), 5, 60, 15);
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&5&l✦ &f" + p.getName() + " &5đã hóa thành &fThần Hồn&5! Cần 2 hit mới có thể trảm tuyệt!"));
            return true;
        }
    }

    /** Thực hiện ĐOẠT XÁ: Nguyên Anh chiếm lấy nhục thân của nạn nhân để hồi sinh hoàn toàn! */
    boolean thucHienDoatXa(Player nguyenAnh, Player nanNhan) {
        if (nguyenAnh == null || nanNhan == null || nguyenAnh.equals(nanNhan)) return false;
        Phien ph = ds.get(nguyenAnh.getUniqueId());
        if (ph == null || ph.loai != TrangThai.NGUYEN_ANH) return false;
        if (pl.khongGian.trongVungBaoVe(nanNhan.getLocation())) return false;
        if (nanNhan.getGameMode() == GameMode.CREATIVE || nanNhan.getGameMode() == GameMode.SPECTATOR) return false;

        Location loc = nanNhan.getLocation();
        nanNhan.setHealth(0);
        huy(nguyenAnh, true);
        nguyenAnh.teleport(loc);
        double maxHp = pl.mauToiDa(nguyenAnh);
        nguyenAnh.setHealth(maxHp);
        NguoiChoi n = pl.kho.lay(nguyenAnh.getUniqueId());
        if (n != null) {
            n.linhLuc = pl.luat.chiSoTong(nguyenAnh, n).linhLuc() * 0.6;
        }
        HieuUng.vongXoan(loc, "PORTAL", 3.0, 48, 3.0);
        loc.getWorld().playSound(loc, "entity.evoker.cast_spell", 1.2f, 0.7f);
        nguyenAnh.sendTitle(T.c("&d&lĐOẠT XÁ THÀNH CÔNG"), T.c("&aĐã khôi phục nhục thân từ &f" + nanNhan.getName()), 5, 60, 15);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d&l✦ &f" + nguyenAnh.getName() + " &dđã ĐOẠT XÁ &f" + nanNhan.getName() + " &dkhôi phục nhục thân!"));
        return true;
    }

    void huy(Player p, boolean hoiSinh) {
        if (p == null) return;
        Phien ph = ds.remove(p.getUniqueId());
        if (ph == null) return;
        datScale(p, ph.scaleGoc <= 0 ? 1.0 : ph.scaleGoc);
        p.removePotionEffect(PotionEffectType.GLOWING);
        p.removePotionEffect(PotionEffectType.INVISIBILITY);
        p.removePotionEffect(PotionEffectType.JUMP);
        if (hoiSinh) {
            p.removePotionEffect(PotionEffectType.SPEED);
        }
    }

    void huyHet() {
        for (UUID id : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) huy(p, false);
            else ds.remove(id);
        }
    }

    void giay() {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Phien> en : new ArrayList<>(ds.entrySet())) {
            UUID id = en.getKey();
            Phien ph = en.getValue();
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline() || p.isDead()) {
                if (p != null) huy(p, false);
                else ds.remove(id);
                continue;
            }
            if (now >= ph.hetHanMs) {
                huy(p, false);
                T.gui(p, "&cHồn phách tiêu tán! Đã hết thời gian duy trì " + (ph.loai == TrangThai.NGUYEN_ANH ? "Nguyên Anh." : "Thần Hồn."));
                p.setHealth(0);
                continue;
            }
            long con = Math.max(1, (ph.hetHanMs - now) / 1000L);
            if (ph.loai == TrangThai.NGUYEN_ANH) {
                HieuUng.hat(p.getLocation().add(0, 0.5, 0), "PORTAL", 4, 0.25, 0.25, 0.25, 0.02);
                pl.thanhNho(p, "&d&l✦ NGUYÊN ANH (" + con + "s) &7| Giết hoặc đánh địch <40% HP để &eĐOẠT XÁ");
            } else {
                HieuUng.hat(p.getLocation().add(0, 0.8, 0), "SOUL_FIRE_FLAME", 4, 0.25, 0.3, 0.25, 0.02);
                pl.thanhNho(p, "&5&l✦ THẦN HỒN (" + con + "s) &7| Còn lại: &f" + ph.soHitConLai + " hit");
            }
        }
    }
}
