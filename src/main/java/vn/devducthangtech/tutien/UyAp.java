package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Hệ thống Uy Áp (/apche | /uyap) - v1.14.0:
 * - CHỈ chênh nhau ít nhất 1 ĐẠI CẢNH GIỚI (cgPhat - cgDich >= 1) mới áp chế được!
 * - Có các mức 1, 2, 3, 4 và toàn lực (toanluc / 5):
 *   + Mức 1 (Khí Thế): Không gây sát thương, làm chậm nhẹ.
 *   + Mức 2 (Trấn Áp Cứng): Không gây sát thương, khống chế cứng (Slow/Weakness/Mining Fatigue).
 *   + Mức 3 (Từ Từ Nhỏ Giọt): Áp chế từ từ, sát thương nhỏ giọt 2% HP/s.
 *   + Mức 4 (Cấm Cố Nặng): Áp chế cứng cực mạnh, sát thương nhỏ giọt 5% HP/s + ghim xuống đất.
 *   + Toàn Lực (5): Phóng thích toàn bộ uy áp đại cảnh giới, sát thương nghiền nát cực lớn.
 */
final class UyAp {
    private final TuTienPlugin pl;
    /** UUID -> mức uy áp (1..5; 5 = toàn lực). Không có trong map = tắt. */
    final Map<UUID, Integer> dangBat = new HashMap<>();

    UyAp(TuTienPlugin pl) {
        this.pl = pl;
    }

    boolean bat(UUID id) {
        return dangBat.containsKey(id);
    }

    int muc(UUID id) {
        return dangBat.getOrDefault(id, 0);
    }

    static String tenMuc(int muc) {
        return switch (muc) {
            case 1 -> "&aMức 1 (Khí Thế - 0 ST)";
            case 2 -> "&bMức 2 (Áp Chế Cứng - 0 ST)";
            case 3 -> "&eMức 3 (Áp Chế Từ Từ - Nhỏ giọt)";
            case 4 -> "&6Mức 4 (Cấm Cố Nặng - Nhỏ giọt mạnh)";
            case 5 -> "&4&lTOÀN LỰC (Nghiền Nát)";
            default -> "&cTẮT";
        };
    }

    static int docMuc(String s) {
        if (s == null) return -1;
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "0", "off", "tat", "tắt", "dung" -> 0;
            case "1", "nhe", "khithe" -> 1;
            case "2", "cung", "tranap", "hard" -> 2;
            case "3", "tutu", "nhogiot", "dot" -> 3;
            case "4", "camco", "nang" -> 4;
            case "5", "toanluc", "toànlực", "full", "max" -> 5;
            default -> -1;
        };
    }

    static int bacTuVi(NguoiChoi n) {
        if (n == null || n.canhGioi <= 0) return 0;
        if (n.canhGioi == 3 && n.rungKimDan) {
            return 2 * CanhGioi.TANG_MAX;
        }
        return (n.canhGioi - 1) * CanhGioi.TANG_MAX + Math.max(1, n.tang);
    }

    static int canhGioiThuc(NguoiChoi n) {
        if (n == null || n.canhGioi <= 0) return 0;
        if (n.canhGioi == 3 && n.rungKimDan) return 2;
        return n.canhGioi;
    }

    double banKinh(NguoiChoi n, int muc) {
        double base = 8.0 + n.canhGioi * 4.5 + Math.max(0, n.tang) * 0.5;
        double scale = 0.75 + muc * 0.15;
        return Math.min(40.0, base * scale);
    }

    void toggle(Player p, NguoiChoi n) {
        if (dangBat.containsKey(p.getUniqueId())) {
            datMuc(p, n, 0);
        } else {
            datMuc(p, n, 5);
        }
    }

    void xuLyLenh(Player p, NguoiChoi n, String[] args) {
        if (args.length == 0) {
            toggle(p, n);
            return;
        }
        int m = docMuc(args[0]);
        if (m < 0) {
            T.gui(p, "&cDùng: &f/apche [1|2|3|4|toanluc|off]");
            T.gui(p, "&7• &a1&7: Khí thế nhẹ (0 ST) | &b2&7: Áp chế cứng (0 ST)");
            T.gui(p, "&7• &e3&7: Áp chế từ từ nhỏ giọt (2%/s) | &64&7: Cấm cố nặng (5%/s)");
            T.gui(p, "&7• &4toanluc&7: Toàn lực nghiền nát &8(Chỉ chênh ≥1 đại cảnh giới mới áp chế được)");
            return;
        }
        datMuc(p, n, m);
    }

    void datMuc(Player p, NguoiChoi n, int muc) {
        if (n == null) return;
        UUID id = p.getUniqueId();
        if (muc <= 0) {
            dangBat.remove(id);
            T.gui(p, "&eĐã thu liễm Uy Áp.");
            pl.thanhNho(p, "&7Uy Áp: &cTẮT");
            return;
        }
        if (n.canhGioi < 1) {
            T.gui(p, "&cPhàm nhân chưa có linh khí, cần đạt tối thiểu &aLuyện Khí &cđể phóng thích Uy Áp!");
            return;
        }
        dangBat.put(id, muc);
        double r = banKinh(n, muc);
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.growl", 0.35f + muc * 0.08f, Math.max(0.5f, 1.35f - n.canhGioi * 0.14f));
        T.gui(p, "&6&l✦ Uy Áp " + pl.luat.tag(n) + " &7→ " + tenMuc(muc) + " &7(Bán kính: &f" + T.so(r) + "m&7 | Chỉ áp chế kẻ kém ≥1 đại cảnh giới)");
        pl.thanhNho(p, "&6&l✦ Uy Áp: " + tenMuc(muc));
    }

    void tat(UUID id) {
        dangBat.remove(id);
    }

    void tatHet() {
        dangBat.clear();
    }

    void giay() {
        for (Map.Entry<UUID, Integer> en : new ArrayList<>(dangBat.entrySet())) {
            UUID id = en.getKey();
            int muc = en.getValue();
            Player p = Bukkit.getPlayer(id);
            NguoiChoi n = pl.kho.lay(id);
            if (p == null || !p.isOnline() || n == null || p.isDead() || n.canhGioi < 1) {
                dangBat.remove(id);
                continue;
            }
            if (p.getGameMode() == GameMode.SPECTATOR) continue;

            double r = banKinh(n, muc);
            int cgPhat = canhGioiThuc(n);
            Location tam = p.getLocation();

            String hat = switch (n.canhGioi) {
                case 1 -> "HAPPY_VILLAGER";
                case 2 -> "END_ROD";
                case 3 -> "FLAME";
                case 4 -> "PORTAL";
                default -> "SOUL_FIRE_FLAME";
            };
            HieuUng.vongXoan(tam.clone().add(0, 0.25, 0), hat, Math.min(r * 0.35, 6.5), 14 + muc * 4, 0.2);

            for (Entity e : p.getWorld().getNearbyEntities(tam, r, r, r)) {
                if (e.equals(p) || !(e instanceof LivingEntity le) || le.isDead()) continue;
                if (e instanceof ArmorStand) continue;
                if (pl.khongGian.trongVungBaoVe(e.getLocation())) continue;
                if (pl.khongGian.idNpc(e) != null || pl.npc.laNpc(e)) continue;

                if (e instanceof Player victim) {
                    if (victim.getGameMode() == GameMode.CREATIVE || victim.getGameMode() == GameMode.SPECTATOR) continue;
                    if (!p.getWorld().getPVP()) continue;
                    NguoiChoi nv = pl.kho.lay(victim.getUniqueId());
                    int cgDich = canhGioiThuc(nv);
                    int cgDiff = cgPhat - cgDich;
                    // LUẬT MỚI: Chỉ chênh nhau ít nhất 1 ĐẠI CẢNH GIỚI mới áp chế được!
                    if (cgDiff < 1) continue;

                    double maxHp = pl.mauToiDa(victim);
                    int slowAmp = switch (muc) {
                        case 1 -> 0;
                        case 2 -> 2;
                        case 3 -> 3;
                        case 4 -> 5;
                        default -> 6;
                    };
                    victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 35, slowAmp, false, false, true));

                    if (muc >= 2) {
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 35, Math.min(4, muc - 1), false, false, true));
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_DIGGING, 35, Math.min(3, muc - 1), false, false, true));
                    }
                    if (muc >= 4) {
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 40, 0, false, false, true));
                        Vector v = victim.getVelocity();
                        victim.setVelocity(new Vector(v.getX() * 0.25, Math.min(v.getY(), -0.25), v.getZ() * 0.25));
                    } else if (muc >= 2) {
                        Vector v = victim.getVelocity();
                        victim.setVelocity(new Vector(v.getX() * 0.55, Math.min(v.getY(), -0.10), v.getZ() * 0.55));
                    }

                    double satThuong = 0.0;
                    if (muc == 3) {
                        satThuong = Math.max(1.0, maxHp * (0.02 + Math.max(0, cgDiff - 1) * 0.015));
                        pl.thanhNho(victim, "&e⚠ Chịu Uy Áp từ từ của " + pl.luat.tag(n) + " &7(-" + T.so(satThuong) + " HP/s)");
                    } else if (muc == 4) {
                        satThuong = Math.max(2.0, maxHp * (0.05 + Math.max(0, cgDiff - 1) * 0.04));
                        pl.thanhNho(victim, "&6⚠ Bị Cấm Cố Uy Áp từ " + pl.luat.tag(n) + " &7(-" + T.so(satThuong) + " HP/s)");
                    } else if (muc >= 5) {
                        double pct;
                        if (cgDich == 0) pct = 1.0;
                        else if (cgDiff >= 2) pct = 0.65 + n.tang * 0.05;
                        else pct = 0.22 + Math.max(0, n.tang - 1) * 0.03;
                        satThuong = Math.max(12.0, maxHp * Math.min(1.0, pct));
                        pl.thanhNho(victim, "&4&l⚠ BỊ UY ÁP TOÀN LỰC " + pl.luat.tag(n) + " &4&lĐÈ ÉP! &7(-" + T.so(satThuong) + " HP/s)");
                    } else {
                        pl.thanhNho(victim, "&b⚠ Bị Uy Áp cứng (" + muc + ") từ " + pl.luat.tag(n) + " &7(Không gây ST)");
                    }

                    if (satThuong > 0) {
                        double hpSau = victim.getHealth() - satThuong;
                        if (hpSau <= 0) {
                            pl.thiTrien.danh(p, victim, pl.mauThucToiDa(victim) * 1000);
                        } else {
                            victim.setHealth(Math.max(0.0, hpSau));
                            HieuUng.hat(victim.getLocation().add(0, 1.0, 0), "DAMAGE_INDICATOR", 2, 0.2, 0.3, 0.2, 0.02);
                        }
                    }
                } else if (pl.thiTrien.trung(p, le)) {
                    le.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 35, Math.min(4, muc), false, false, false));
                    if (muc >= 3) {
                        double dmg = (muc == 3 ? 1.5 : muc == 4 ? 4.0 : 9.0) * pl.luat.chiSo(n).satThuong();
                        pl.thiTrien.danh(p, le, dmg);
                    }
                }
            }
        }
    }
}
