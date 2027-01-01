package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Snow;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Môi trường của chiêu thức (v1.20.0): khối GIẢ gửi riêng cho người đứng gần, bầu trời và mưa giông cục bộ.
 * Máy chủ không hề đổi khối nào, nên hết giờ chỉ cần gửi lại khối thật là địa hình về nguyên trạng.
 */
final class MoiTruongChieu implements Listener {
    enum He {
        BANG(new int[]{6, 10, 16, 24}), HOA(new int[]{6, 11, 17, 26}), THO(new int[]{6, 10, 16, 24}), LOI(new int[]{8, 14, 22, 32}), THUY(new int[]{7, 12, 18, 26}),
        AM(new int[]{8, 13, 20, 28}), HUYET(new int[]{8, 13, 20, 28}), MOC(new int[]{6, 10, 15, 22}), PHAT(new int[]{6, 10, 15, 22}), TINH(new int[]{6, 10, 16, 24}), KIM(new int[]{14, 22, 32, 44});
        /** Bán kính theo Luyện Khí, Trúc Cơ, Kim Đan, Nguyên Anh trở lên. Riêng KIM là chiều dài đường kiếm. */
        final int[] r; He(int[] r) { this.r = r; }
        double tam(int cg) { return r[Math.max(0, Math.min(3, cg - 1))]; }
        boolean toi() { return this == LOI || this == AM || this == HUYET || this == TINH; }
    }
    private record O(UUID w, int x, int y, int z) {}
    private record Cho(int nhip, O o, BlockData d) {}
    private static final class Vung {
        World w; Location tam; int tuoi, het; final Deque<Cho> cho = new ArrayDeque<>(); final Set<O> da = new HashSet<>(); final Set<UUID> xem = new HashSet<>();
    }
    private static final class Troi { UUID w; Location tam; double r; long het; WeatherType muaCu; long gioCu; boolean tuongDoi; }
    private static final int TRAN_VUNG = 24, TRAN_TONG = 9000;
    private static final double PI2 = Math.PI * 2;
    private static final String THE_DA = "tt_da_bay";

    private final TuTienPlugin pl; private final Random r = new Random();
    private final List<Vung> vung = new ArrayList<>();
    /** Khối giả nào đang thuộc vùng nào: hai chiêu chồng nhau thì vùng đặt sau giữ, vùng trước hết giờ không xóa nhầm. */
    private final Map<O, Vung> chu = new HashMap<>();
    private final Map<UUID, Troi> troi = new HashMap<>();
    private final Set<FallingBlock> daBay = new HashSet<>();
    private BukkitTask viec; private int dem;

    MoiTruongChieu(TuTienPlugin pl) { this.pl = pl; viec = Bukkit.getScheduler().runTaskTimer(pl, this::nhip, 1, 1); }
    private boolean bat() { return pl.getConfig().getBoolean("moi-truong-chieu.bat", true); }
    private double cf(String k, double md, double a, double b) { return Math.max(a, Math.min(b, pl.getConfig().getDouble("moi-truong-chieu." + k, md))); }

    // ==================== bảng chiêu -> hệ ====================
    static He heCua(KyNang k) {
        return switch (k) {
            case LOI_DINH, LO_CHUONG_TAM, LO_LOI_LONG, LO_LOI_TRI, LO_THAN_LOI -> He.LOI;
            case THUY_LONG_QUAN, THUY_MAC_HO_THAN -> He.THUY;
            case HOA_CAU, HOA_XA_VU, LIET_HOA_PHAN_THIEN, PH_PHUONG_DUC, TH_TAO_HOA_LO, TU_BAO -> He.HOA;
            case BANG_TRUI_THUAT -> He.BANG;
            case KIM_QUANG_KIEM, CANH_KIM_TRAM, NGU_KIEM, KK_KIEM_KHI, KK_THIEN_MON, KK_KIEM_HA, KK_TRU_TIEN, CD_DOAN_THUY, CD_DOAN_THIEN, PK_TRUNG_VUONG -> He.KIM;
            case MOC_DANG_TRIEU, THANH_MOC_HOI_SINH, HOI_XUAN, KK_THANH_LIEN, CL_CUU_KIEP -> He.MOC;
            case DIA_THICH_DOT, THO_MAU_GIAP, TH_BANG_SON, TH_LONG_TUONG, TH_CU_LINH -> He.THO;
            case DA_THAI_CUC, DA_BAT_QUAI, DA_TU_TUONG, DA_TAM_THANH, PH_VAN_TU, PH_KIM_CHUNG, PH_NHU_LAI, PH_DAI_NHAT, LH_TRAN_AP, LH_LUC_DAO -> He.PHAT;
            case MA_MA_TRAO, MA_TOA_LIEN, MA_GIAI_THE, MA_MA_VUC, HO_QUY_HOA, HO_BACH_COT, HO_HON_PHIEN, HO_QUY_MON -> He.AM;
            case HU_HUYET_NHAN, HU_HUYET_DON, HU_HUYET_LIEN, HU_HUYET_LONG, HU_HUYET_HAI -> He.HUYET;
            case TI_TINH_VAN, TI_CHU_THIEN -> He.TINH;
            default -> null;
        };
    }
    /** Chiêu tự thi triển lên mình: môi trường nở quanh thân, nhỏ hơn và không gây sát thương. */
    private static boolean quanhThan(KyNang k) { return switch (k) { case THUY_MAC_HO_THAN, THANH_MOC_HOI_SINH, HOI_XUAN, THO_MAU_GIAP, PH_KIM_CHUNG, PH_DAI_NHAT, MA_GIAI_THE, TU_BAO -> true; default -> false; }; }

    void phapThuat(Player p, KyNang k, Location dich, Location tu, Vector huong, int cg, double luc) {
        He he = heCua(k); if (he == null) return;
        if (quanhThan(k)) { double rr = k == KyNang.TU_BAO ? he.tam(cg) : he.tam(cg) * 0.55; canh(p, he, tu, rr, cg, 0, 2); return; }
        if (he == He.KIM) { rach(p, tu, huong, he.tam(cg), cg, luc, k.bo == null ? 3 : 10); return; }
        Location g = k == KyNang.DIA_THICH_DOT ? cong(tu, phang(huong), Math.min(9, he.tam(cg) * 0.7)) : dich;
        canh(p, he, g, he.tam(cg), cg, luc, k.bo == null ? 3 : 12);
    }
    void thanThong(Player p, ThanThong tt, Location dich, Location tu, Vector huong, int cg, double luc) {
        switch (tt) {
            case THIEN_PHAT_LOI -> canh(p, He.LOI, dich, He.LOI.tam(cg), cg, luc, 4);
            case VAN_KIEM_QUY_TONG -> toiTroi(tu, 40, 100);
            case LOI_HAI -> toiTroi(tu, pl.loiHai.banKinh(cg) + 40, 80);
            case PHAP_THIEN_TUONG_DIA -> canh(p, He.THO, tu, He.THO.tam(cg) * 0.7, cg, 0, 4);
            case KIEM_VUC_PHONG_THIEN -> { for (int i = 0; i < 4; i++) rach(p, tu, new Vector(Math.cos(i * PI2 / 4 + 0.4), 0, Math.sin(i * PI2 / 4 + 0.4)), 24, cg, 0, 4 + i * 4); }
            case TAM_HOA_TU_DINH -> canh(p, He.MOC, tu, He.MOC.tam(cg) * 0.55, cg, 0, 3);
            case BAN_CO_KAI_THIEN -> rach(p, tu, dich.toVector().subtract(tu.toVector()), He.KIM.tam(cg), cg, luc, 14);
            case HUYET_MA_PHUONG_HOANG -> canh(p, He.HUYET, dich, He.HUYET.tam(cg), cg, luc, 12);
            case NGU_HANH_DIET_THE -> {
                He[] nam = {He.MOC, He.HOA, He.THO, He.BANG, He.THUY}; double rr = He.THO.tam(cg);
                for (int i = 0; i < 5; i++) canh(p, nam[i], tron(dich, rr * 0.55, i * PI2 / 5, 0), rr * 0.45, cg, 0, 3 + i * 4);
                Bukkit.getScheduler().runTaskLater(pl, () -> song(p, He.THO, PhapThuat.san(dich), rr, luc), 26L);
            }
            default -> { }
        }
    }

    // ==================== dựng cảnh ====================
    private static BlockData bd(Material m) { return m.createBlockData(); }
    private Material mot(Material... m) { return m[r.nextInt(m.length)]; }
    private Material nen(He h) {
        return switch (h) {
            case BANG -> mot(Material.SNOW_BLOCK, Material.SNOW_BLOCK, Material.PACKED_ICE, Material.PACKED_ICE, Material.BLUE_ICE);
            case HOA -> mot(Material.MAGMA_BLOCK, Material.MAGMA_BLOCK, Material.NETHERRACK, Material.BLACKSTONE);
            case THO -> mot(Material.COARSE_DIRT, Material.CRACKED_STONE_BRICKS, Material.COBBLESTONE, Material.DRIPSTONE_BLOCK);
            case LOI -> mot(Material.BLACKSTONE, Material.OBSIDIAN, Material.COAL_BLOCK, Material.CRYING_OBSIDIAN);
            case THUY -> mot(Material.PRISMARINE, Material.DARK_PRISMARINE, Material.PRISMARINE_BRICKS, Material.LAPIS_BLOCK);
            case AM -> mot(Material.SOUL_SOIL, Material.SOUL_SOIL, Material.SCULK, Material.BLACKSTONE);
            case HUYET -> mot(Material.CRIMSON_NYLIUM, Material.NETHER_WART_BLOCK, Material.RED_CONCRETE_POWDER, Material.RED_NETHER_BRICKS);
            case MOC -> mot(Material.MOSS_BLOCK, Material.MOSS_BLOCK, Material.GRASS_BLOCK, Material.ROOTED_DIRT);
            case PHAT -> mot(Material.SMOOTH_QUARTZ, Material.GOLD_BLOCK, Material.CHISELED_QUARTZ_BLOCK, Material.HONEYCOMB_BLOCK);
            case TINH -> mot(Material.AMETHYST_BLOCK, Material.CALCITE, Material.PURPLE_CONCRETE, Material.SMOOTH_BASALT);
            case KIM -> mot(Material.POLISHED_DEEPSLATE, Material.CRACKED_DEEPSLATE_BRICKS, Material.BLACKSTONE);
        };
    }
    /** Lớp phủ trên mặt nền; chỉ dùng khối đi xuyên được để không chặn chân người chơi. */
    private BlockData phu(He h) {
        return switch (h) {
            case BANG -> { Snow s = (Snow) bd(Material.SNOW); s.setLayers(1 + r.nextInt(3)); yield s; }
            case HOA -> r.nextInt(3) == 0 ? bd(Material.FIRE) : null;
            case AM -> r.nextInt(7) == 0 ? bd(Material.SOUL_FIRE) : null;
            case MOC -> r.nextInt(3) == 0 ? bd(mot(Material.POPPY, Material.AZURE_BLUET, Material.FERN, Material.PINK_PETALS, Material.LILY_OF_THE_VALLEY)) : null;
            case PHAT -> r.nextInt(5) == 0 ? bd(Material.PINK_PETALS) : null;
            case HUYET -> r.nextInt(5) == 0 ? bd(mot(Material.CRIMSON_ROOTS, Material.CRIMSON_FUNGUS)) : null;
            case TINH -> r.nextInt(6) == 0 ? bd(Material.AMETHYST_CLUSTER) : null;
            default -> null;
        };
    }
    private Material cot(He h) {
        return switch (h) {
            case BANG -> mot(Material.PACKED_ICE, Material.PACKED_ICE, Material.BLUE_ICE);
            case HOA -> mot(Material.MAGMA_BLOCK, Material.BASALT, Material.SHROOMLIGHT);
            case THO -> mot(Material.STONE, Material.COBBLED_DEEPSLATE, Material.DRIPSTONE_BLOCK);
            case THUY -> mot(Material.BLUE_STAINED_GLASS, Material.LIGHT_BLUE_STAINED_GLASS, Material.LIGHT_BLUE_STAINED_GLASS);
            case AM -> mot(Material.BLACKSTONE, Material.CRYING_OBSIDIAN, Material.BONE_BLOCK);
            case HUYET -> mot(Material.CRIMSON_HYPHAE, Material.NETHER_WART_BLOCK, Material.REDSTONE_BLOCK);
            case MOC -> mot(Material.MOSS_BLOCK, Material.FLOWERING_AZALEA_LEAVES, Material.AZALEA_LEAVES);
            case PHAT -> mot(Material.QUARTZ_PILLAR, Material.GOLD_BLOCK);
            case TINH -> mot(Material.AMETHYST_BLOCK, Material.BUDDING_AMETHYST, Material.PURPLE_STAINED_GLASS);
            default -> mot(Material.IRON_BLOCK, Material.LIGHT_GRAY_STAINED_GLASS);
        };
    }
    private static BlockData dinh(He h) { return switch (h) { case THO -> bd(Material.POINTED_DRIPSTONE); case HOA -> bd(Material.FIRE); case TINH -> bd(Material.AMETHYST_CLUSTER); case AM -> bd(Material.SOUL_LANTERN); case PHAT -> bd(Material.LANTERN); case BANG -> bd(Material.ICE); default -> null; }; }
    private static int mauHe(He h) { return switch (h) { case BANG -> 0x90DCFF; case HOA -> 0xFF6020; case THO -> 0xC09050; case LOI -> 0xB8A0FF; case THUY -> 0x3C9CFF; case AM -> 0x7A40C8; case HUYET -> 0xC00018; case MOC -> 0x50D060; case PHAT -> 0xFFD84A; case TINH -> 0xC080FF; case KIM -> 0xFFE9A0; }; }

    /** Mặt đất tại cột (x, z), tìm từ cao xuống quanh độ cao y. null nếu không có mặt phẳng hợp lệ. */
    private static Block mat(World w, int x, int y, int z) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) return null;
        for (int k = 4; k >= -7; k--) { Block b = w.getBlockAt(x, y + k, z); if (b.getType().isOccluding() && !b.getRelative(0, 1, 0).getType().isOccluding()) return b; }
        return null;
    }
    private boolean ganNguoi(Location l, double cach) { for (Player q : l.getWorld().getPlayers()) if (Math.pow(q.getLocation().getX() - l.getX(), 2) + Math.pow(q.getLocation().getZ() - l.getZ(), 2) < cach * cach && Math.abs(q.getLocation().getY() - l.getY()) < 14) return true; return false; }

    /** Cảnh hình tròn: nền đổi khối lan từ tâm ra, cột mọc lên, trời đổi màu; hết nhịp chờ thì sóng sát thương quét đúng bán kính đó. */
    void canh(Player p, He he, Location dich, double R, int cg, double luc, int cho) {
        Location g = PhapThuat.san(dich); if (pl.khongGian.trongVungBaoVe(g)) return; int muc = Math.max(0, Math.min(3, cg - 1));
        if (he.toi()) toiTroi(g, R + 24, cho + 20 * (int) cf("giay-ton-tai", 5, 3, 8));
        if (bat() && vung.size() < TRAN_VUNG && chu.size() < TRAN_TONG) {
            Vung v = moi(g); int han = (int) cf("toi-da-khoi", 480, 60, 600), nenToiDa = he == He.LOI ? han / 2 : (int) (han * 0.55); List<Cho> c = new ArrayList<>();
            // Diện rộng thì rải thưa dần ra rìa để không vượt số khối cho phép
            double dien = Math.PI * R * R, day = Math.min(0.92, nenToiDa / dien * 1.25); int ri = (int) Math.ceil(R), bx = g.getBlockX(), by = g.getBlockY(), bz = g.getBlockZ(), da = 0;
            List<int[]> o = new ArrayList<>(); for (int x = -ri; x <= ri; x++) for (int z = -ri; z <= ri; z++) if (x * x + z * z <= R * R) o.add(new int[]{x, z});
            Collections.shuffle(o, r);
            for (int[] q : o) {
                if (da >= nenToiDa) break; double d = Math.sqrt(q[0] * q[0] + q[1] * q[1]); if (r.nextDouble() > day * (1.35 - 0.7 * d / R)) continue;
                Block b = mat(v.w, bx + q[0], by, bz + q[1]); if (b == null) continue;
                int nh = cho + (int) (d / R * 12); dat(c, nh, b.getX(), b.getY(), b.getZ(), v.w, bd(nen(he))); da++;
                BlockData ph = phu(he); if (ph != null && b.getRelative(0, 1, 0).getType().isAir()) { dat(c, nh + 1, b.getX(), b.getY() + 1, b.getZ(), v.w, ph); da++; }
            }
            if (he != He.LOI) {
                int so = new int[]{5, 7, 10, 14}[muc]; double thu = R < 6 ? 0.6 : 1; so = (int) Math.max(3, so * thu);
                for (int i = 0; i < so && c.size() < han; i++) {
                    double a = i * PI2 / so + r.nextDouble() * 0.5, d = R * (0.3 + 0.62 * r.nextDouble()); int x = bx + (int) Math.round(Math.cos(a) * d), z = bz + (int) Math.round(Math.sin(a) * d);
                    Block b = mat(v.w, x, by, z); if (b == null) continue;
                    int[] h = he == He.BANG ? new int[]{4, 12} : he == He.THUY ? new int[]{4, 10} : new int[]{3, 10};
                    cotKhoi(c, v.w, he, b, h[0] + r.nextInt(Math.max(1, (int) ((h[1] - h[0]) * (0.35 + 0.65 * muc / 3.0)) + 1)), cho + 4 + (int) (d / R * 10), han);
                }
            }
            nap(v, c);
        }
        rieng(p, he, g, R, muc, cho);
        Bukkit.getScheduler().runTaskLater(pl, () -> song(p, he, g, R, luc), cho + 12L);
    }
    /** Đường kiếm khí: rãnh đen viền kim quang chạy dài trước mặt, hai bên dựng kiếm bia. */
    void rach(Player p, Location tu, Vector huong, double L, int cg, double luc, int cho) {
        Location g = tu.clone(); Vector h = phang(huong), a = phai(h); if (pl.khongGian.trongVungBaoVe(g)) return; int muc = Math.max(0, Math.min(3, cg - 1)); double rong = 1 + muc * 0.6;
        if (bat() && vung.size() < TRAN_VUNG && chu.size() < TRAN_TONG) {
            Vung v = moi(cong(g, h, L / 2)); int han = (int) cf("toi-da-khoi", 480, 60, 600); List<Cho> c = new ArrayList<>(); Set<Long> qua = new HashSet<>(); int y = g.getBlockY();
            for (double d = 2; d <= L && c.size() < han * 0.7; d += 0.7) for (double n = -rong; n <= rong; n += 0.8) {
                Location l = cong(cong(g, h, d), a, n + 0.5 * Math.sin(d * 0.35)); long kh = (long) l.getBlockX() << 32 ^ l.getBlockZ() & 0xffffffffL; if (!qua.add(kh)) continue;
                Block b = mat(v.w, l.getBlockX(), y, l.getBlockZ()); if (b == null) continue; y = b.getY() + 1;
                boolean vien = Math.abs(n) > rong - 0.5; dat(c, cho + (int) (d / L * 12), b.getX(), b.getY(), b.getZ(), v.w, bd(vien ? mot(Material.GILDED_BLACKSTONE, Material.GOLD_BLOCK, Material.RAW_GOLD_BLOCK) : nen(He.KIM)));
            }
            y = g.getBlockY();
            for (double d = 5; d <= L && c.size() < han; d += 5) for (int s = -1; s <= 1; s += 2) { Location l = cong(cong(g, h, d), a, s * (rong + 1.6)); Block b = mat(v.w, l.getBlockX(), y, l.getBlockZ()); if (b != null) { y = b.getY() + 1; cotKhoi(c, v.w, He.KIM, b, 2 + r.nextInt(2 + muc), cho + 2 + (int) (d / L * 12), han); } }
            nap(v, c);
        }
        pl.phapThuat.pt.dien(p, null, cho + 22, c -> { // sóng kiếm khí chạy theo rãnh
            double t = c.doan(cho, cho + 12); if (t <= 0 || t >= 1) return; Location l = cong(cong(g, h, L * t), 0, 0.6, 0);
            for (int i = 0; i < 9; i++) { double y = i * 0.45 * (1 + muc * 0.3); mau(cong(l, 0, y, 0), i % 2 == 0 ? 0xFFE9A0 : 0xBFF6FF, 2.2f); } HieuUng.hat(l, "SWEEP_ATTACK", 3, rong, 0.4, rong, 0); if (c.t % 3 == 0) c.tieng(l, "entity.player.attack.sweep", 1, 0.6);
        });
        if (luc > 0) Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline() || p.isDead() || p.getWorld() != g.getWorld()) return;
            for (LivingEntity e : pl.thiTrien.quanh(p, g, L + 2, x -> { Vector q = x.getLocation().toVector().subtract(g.toVector()).setY(0); double doc = q.dot(h), ngang = Math.abs(q.dot(a)); return doc > 0 && doc <= L && ngang <= rong + 1.2; })) { pl.thiTrien.danh(p, e, luc * tiLe()); }
        }, cho + 10L);
    }
    /** Nhuộm một dải đất thẳng trước mặt theo hệ, không gây sát thương. */
    void vet(Player p, Location tu, Vector huong, double L, double rong, He he, int cho, int giay) {
        Vector h = phang(huong), a = phai(h);
        hoa(p, cong(tu, h, L / 2), L / 2 + rong, cho, giay, (x, z) -> { double doc = x * h.getX() + z * h.getZ() + L / 2, ngang = Math.abs(x * a.getX() + z * a.getZ()); return doc < 1 || doc > L || ngang > rong * (0.75 + 0.35 * r.nextDouble()) ? null : nen(he); });
    }
    /** Vẽ hoa văn lên mặt đất: hoaTiet nhận độ lệch x, z so với tâm và trả khối cần hiện (null = bỏ qua). */
    void hoa(Player p, Location tam, double R, int cho, int giay, java.util.function.BiFunction<Double, Double, Material> hoaTiet) {
        Location g = tam.clone(); if (!bat() || pl.khongGian.trongVungBaoVe(g) || vung.size() >= TRAN_VUNG || chu.size() >= TRAN_TONG) return;
        Vung v = moi(g); int han = (int) Math.max(cf("toi-da-khoi", 480, 60, 600), 60), ri = (int) Math.ceil(R), bx = g.getBlockX(), bz = g.getBlockZ(); List<Cho> c = new ArrayList<>(); List<int[]> o = new ArrayList<>();
        for (int x = -ri; x <= ri; x++) for (int z = -ri; z <= ri; z++) if (x * x + z * z <= R * R) o.add(new int[]{x, z}); Collections.shuffle(o, r);
        for (int[] q : o) { if (c.size() >= han) break; Material m = hoaTiet.apply((double) q[0], (double) q[1]); if (m == null) continue; Block b = mat(v.w, bx + q[0], g.getBlockY(), bz + q[1]); if (b != null) dat(c, cho + (int) (Math.hypot(q[0], q[1]) / R * 10), b.getX(), b.getY(), b.getZ(), v.w, bd(m)); }
        nap(v, c); if (!c.isEmpty()) v.het = cho + 10 + giay * 20;
    }
    private double tiLe() { return cf("song-sat-thuong", 0.35, 0, 2); }

    private void song(Player p, He he, Location g, double R, double luc) {
        if (!p.isOnline() || p.isDead() || p.getWorld() != g.getWorld()) return;
        vong(cong(g, 0, 0.4, 0), R, mauHe(he), 2.6f, (int) Math.min(90, 20 + R * 4), 0); vong(cong(g, 0, 0.4, 0), R * 0.6, mauHe(he), 2f, (int) Math.min(60, 14 + R * 3), 0.3);
        if (luc <= 0) return;
        for (LivingEntity e : pl.thiTrien.quanh(p, g, R, null)) {
            pl.thiTrien.danh(p, e, luc * tiLe());
            switch (he) {
                case BANG -> { e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 60, 2, false, true, false)); e.setFreezeTicks(Math.max(e.getFreezeTicks(), 140)); }
                case HOA -> e.setFireTicks(Math.max(e.getFireTicks(), 80));
                case THO -> PhapThuat.day(e, new Vector(0, 0.55, 0));
                case THUY, MOC -> e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 40, 1, false, true, false));
                case AM, HUYET -> e.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 40, 0, false, true, false));
                case PHAT, TINH -> e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0, false, true, false));
                default -> { }
            }
        }
    }

    /** Phần riêng của từng hệ mà khối giả không diễn tả được: sét, mưa lửa, đá văng, cột nước, hồn khí. */
    private void rieng(Player p, He he, Location g, double R, int muc, int cho) {
        World w = g.getWorld();
        if (he == He.THO) Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline() && p.getWorld() == w) for (int i = 0; i < 8 + muc * 3; i++) vangDa(tron(g, R * 0.7 * r.nextDouble(), r.nextDouble() * PI2, 0.8)); }, cho + 6L);
        int tia = he == He.LOI ? new int[]{6, 9, 13, 18}[muc] : 0;
        pl.phapThuat.pt.dien(p, null, cho + 50, c -> {
            if (c.t < cho) return; int t = c.t - cho;
            if (t == 0) switch (he) {
                case BANG -> { c.tieng(g, "block.glass.break", 1.6, 0.5); c.tieng(g, "block.powder_snow.place", 1.6, 0.5); }
                case HOA -> { c.tieng(g, "entity.generic.explode", 1.2, 0.7); c.tieng(g, "item.firecharge.use", 1.4, 0.5); }
                case THO -> { c.tieng(g, "entity.generic.explode", 1.3, 0.5); c.tieng(g, "block.basalt.break", 1.8, 0.5); }
                case LOI -> c.tieng(g, "entity.lightning_bolt.thunder", 2, 0.7);
                case THUY -> { c.tieng(g, "entity.generic.splash", 1.6, 0.5); c.tieng(g, "ambient.underwater.enter", 1.4, 0.6); }
                case AM, HUYET -> { c.tieng(g, "entity.wither.ambient", 1.1, 0.5); c.tieng(g, "particle.soul_escape", 2, 0.6); }
                case MOC -> c.tieng(g, "block.azalea_leaves.break", 1.8, 0.6);
                case PHAT -> { c.tieng(g, "block.bell.use", 1.4, 0.6); c.tieng(g, "block.amethyst_block.resonate", 1.4, 0.7); }
                default -> c.tieng(g, "block.amethyst_block.chime", 1.6, 0.5);
            }
            if (he == He.LOI) { // sét trải đều trong đúng bán kính của chiêu
                int tu = tia * t / 30, den = tia * (t + 1) / 30;
                if (t < 30) for (int i = tu; i < den; i++) { Location l = PhapThuat.san(tron(g, R * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0)); w.strikeLightningEffect(l); HieuUng.hat(l, "ELECTRIC_SPARK", 24, 1.2, 1, 1.2, 0.2); }
                return;
            }
            if (t > 44) return; int n = 3 + muc * 2;
            for (int i = 0; i < n; i++) {
                Location l = tron(g, R * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0);
                switch (he) {
                    case HOA -> { HieuUng.hat(cong(l, 0, 6 + r.nextDouble() * 5, 0), "LAVA", 1, 0.5, 0.5, 0.5, 0); HieuUng.hat(cong(l, 0, 0.4, 0), "FLAME", 6, 0.3, 1.2, 0.3, 0.05); }
                    case BANG -> { HieuUng.hat(cong(l, 0, 3, 0), "SNOWFLAKE", 6, 1, 2, 1, 0.02); if (t % 4 == 0) HieuUng.hat(cong(l, 0, 0.6, 0), "CLOUD", 3, 0.8, 0.2, 0.8, 0.01); }
                    case THO -> HieuUng.hat(cong(l, 0, 0.5, 0), "CAMPFIRE_COSY_SMOKE", 1, 0.6, 0.3, 0.6, 0.02);
                    case THUY -> { HieuUng.hat(cong(l, 0, 1.5, 0), "SPLASH", 14, 0.6, 1.5, 0.6, 0.2); HieuUng.hat(cong(l, 0, 4, 0), "FALLING_WATER", 6, 0.8, 1.5, 0.8, 0); }
                    case AM -> { HieuUng.hat(cong(l, 0, 0.6, 0), "SOUL", 2, 0.4, 0.4, 0.4, 0.05); HieuUng.hat(cong(l, 0, 0.8, 0), "LARGE_SMOKE", 3, 1, 0.5, 1, 0.01); }
                    case HUYET -> bui(cong(l, 0, 1, 0), 0xA00014, 2.4f, 6, 0.8, 1, 0.8);
                    case MOC -> { HieuUng.hat(cong(l, 0, 1, 0), "HAPPY_VILLAGER", 3, 0.7, 0.8, 0.7, 0); HieuUng.hat(cong(l, 0, 5, 0), "CHERRY_LEAVES", 2, 1, 1, 1, 0); }
                    case PHAT -> { HieuUng.hat(cong(l, 0, 0.5, 0), "END_ROD", 2, 0.4, 0.2, 0.4, 0.06); mau(cong(l, 0, 1.5, 0), 0xFFD84A, 2.2f); }
                    case TINH -> { HieuUng.hat(cong(l, 0, 8 * (1 - (t % 10) / 10.0), 0), "END_ROD", 3, 0.1, 0.6, 0.1, 0.01); mau(cong(l, 0, 1, 0), 0xC080FF, 2f); }
                    default -> { }
                }
            }
        });
    }
    void vangDa(Location l) {
        if (daBay.size() > 60 || !l.getChunk().isLoaded()) return;
        FallingBlock f = l.getWorld().spawn(l, FallingBlock.class, x -> { x.setBlockData(bd(mot(Material.STONE, Material.COARSE_DIRT, Material.COBBLESTONE, Material.DRIPSTONE_BLOCK))); x.setDropItem(false); x.setCancelDrop(true); x.setHurtEntities(false); x.setPersistent(false); x.addScoreboardTag(THE_DA); });
        f.setVelocity(new Vector(r.nextGaussian() * 0.22, 0.55 + r.nextDouble() * 0.35, r.nextGaussian() * 0.22)); daBay.add(f);
        Bukkit.getScheduler().runTaskLater(pl, () -> { daBay.remove(f); f.remove(); }, 34L);
    }

    // ==================== khối giả ====================
    private Vung moi(Location g) { Vung v = new Vung(); v.w = g.getWorld(); v.tam = g.clone(); return v; }
    private static void dat(List<Cho> c, int nhip, int x, int y, int z, World w, BlockData d) { if (y > w.getMinHeight() && y < w.getMaxHeight()) c.add(new Cho(nhip, new O(w.getUID(), x, y, z), d)); }
    /** Cột thuôn dần: chân dày hình chữ thập, ngọn một khối. Không mọc sát người chơi kẻo client bị kẹt trong khối. */
    private void cotKhoi(List<Cho> c, World w, He he, Block chan, int cao, int nhip, int han) {
        if (ganNguoi(chan.getLocation().add(0.5, 1, 0.5), 2.6)) return; int x = chan.getX(), y = chan.getY() + 1, z = chan.getZ(); boolean dayChan = cao >= 5 && he != He.KIM;
        for (int k = 0; k < cao && c.size() < han; k++) {
            if (!w.getBlockAt(x, y + k, z).isPassable()) return; int nh = nhip + k;
            dat(c, nh, x, y + k, z, w, bd(cot(he)));
            if (dayChan && k < cao * 0.45) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if ((k < cao * 0.25 || r.nextBoolean()) && w.getBlockAt(x + d[0], y + k, z + d[1]).isPassable()) dat(c, nh, x + d[0], y + k, z + d[1], w, bd(cot(he)));
        }
        BlockData t = dinh(he); if (t != null && w.getBlockAt(x, y + cao, z).getType().isAir()) dat(c, nhip + cao, x, y + cao, z, w, t);
    }
    private void nap(Vung v, List<Cho> c) {
        if (c.isEmpty()) return; c.sort(Comparator.comparingInt(Cho::nhip)); v.cho.addAll(c);
        double nhin = cf("tam-nhin", 56, 24, 64); for (Player q : v.w.getPlayers()) if (q.getLocation().distanceSquared(v.tam) <= nhin * nhin) v.xem.add(q.getUniqueId());
        v.het = c.get(c.size() - 1).nhip + (int) (20 * cf("giay-ton-tai", 5, 3, 8)); vung.add(v);
    }
    private void gui(World w, Collection<UUID> xem, Map<Location, BlockData> m) {
        if (m.isEmpty()) return;
        for (UUID u : xem) { Player q = Bukkit.getPlayer(u); if (q != null && q.getWorld() == w) for (var e : m.entrySet()) q.sendBlockChange(e.getKey(), e.getValue()); }
    }
    private void nhip() {
        dem++; int han = (int) cf("khoi-moi-nhip", 60, 10, 200);
        for (Vung v : new ArrayList<>(vung)) {
            v.tuoi++; Map<Location, BlockData> m = new LinkedHashMap<>();
            while (!v.cho.isEmpty() && v.cho.peek().nhip <= v.tuoi && m.size() < han) {
                Cho c = v.cho.poll(); O o = c.o; if (!v.w.isChunkLoaded(o.x >> 4, o.z >> 4)) continue; Location l = new Location(v.w, o.x, o.y, o.z);
                // Người vừa bước vào chỗ sắp mọc khối cứng thì bỏ khối đó
                if (c.d.getMaterial().isSolid() && !l.getBlock().getType().isSolid() && ganNguoi(cong(l, 0.5, 0, 0.5), 1.6)) continue;
                m.put(l, c.d); v.da.add(o); chu.put(o, v);
            }
            gui(v.w, v.xem, m);
            if (v.tuoi >= v.het) hoan(v);
        }
        if (dem % 10 == 0) troiNhip();
    }
    private void hoan(Vung v) {
        vung.remove(v); v.cho.clear(); Map<Location, BlockData> m = new HashMap<>();
        for (O o : v.da) if (chu.remove(o, v) && v.w.isChunkLoaded(o.x >> 4, o.z >> 4)) { Location l = new Location(v.w, o.x, o.y, o.z); m.put(l, l.getBlock().getBlockData()); }
        gui(v.w, v.xem, m); v.da.clear();
    }

    // ==================== trời và mưa riêng từng người ====================
    /** Trời tối sầm và mưa giông với người đứng trong bán kính r; nhiều chiêu chồng nhau thì lấy mốc hết hạn xa nhất. */
    void toiTroi(Location tam, double r, int nhip) {
        if (!bat() || !pl.getConfig().getBoolean("moi-truong-chieu.doi-troi", true)) return; long het = System.currentTimeMillis() + nhip * 50L;
        for (Player q : tam.getWorld().getPlayers()) {
            if (q.getLocation().distanceSquared(tam) > r * r) continue; Troi x = troi.get(q.getUniqueId());
            if (x == null) { x = new Troi(); x.muaCu = q.getPlayerWeather(); x.gioCu = q.getPlayerTimeOffset(); x.tuongDoi = q.isPlayerTimeRelative(); troi.put(q.getUniqueId(), x); q.setPlayerWeather(WeatherType.DOWNFALL); q.setPlayerTime(18000L, false); }
            if (het >= x.het) { x.het = het; x.tam = tam.clone(); x.r = r; x.w = tam.getWorld().getUID(); }
        }
    }
    private void troiNhip() {
        long gio = System.currentTimeMillis();
        for (UUID u : new ArrayList<>(troi.keySet())) { Player q = Bukkit.getPlayer(u); Troi x = troi.get(u); if (q == null) troi.remove(u); else if (gio >= x.het || q.isDead() || !q.getWorld().getUID().equals(x.w) || q.getLocation().distanceSquared(x.tam) > (x.r + 12) * (x.r + 12)) traTroi(q); }
    }
    private void traTroi(Player q) {
        Troi x = troi.remove(q.getUniqueId()); if (x == null) return;
        if (x.muaCu == null) q.resetPlayerWeather(); else q.setPlayerWeather(x.muaCu);
        if (x.tuongDoi && x.gioCu == 0) q.resetPlayerTime(); else q.setPlayerTime(x.gioCu, x.tuongDoi);
    }

    @EventHandler public void thoat(PlayerQuitEvent e) { traTroi(e.getPlayer()); for (Vung v : vung) v.xem.remove(e.getPlayer().getUniqueId()); }
    @EventHandler(priority = EventPriority.MONITOR) public void chet(PlayerDeathEvent e) { traTroi(e.getEntity()); }
    @EventHandler public void doiWorld(PlayerChangedWorldEvent e) { traTroi(e.getPlayer()); }
    @EventHandler(ignoreCancelled = true) public void daRoi(EntityChangeBlockEvent e) { if (e.getEntity() instanceof FallingBlock f && f.getScoreboardTags().contains(THE_DA)) { e.setCancelled(true); f.remove(); daBay.remove(f); } }
    void tatHet() {
        if (viec != null) { viec.cancel(); viec = null; }
        for (Vung v : new ArrayList<>(vung)) hoan(v); chu.clear();
        for (UUID u : new ArrayList<>(troi.keySet())) { Player q = Bukkit.getPlayer(u); if (q != null) traTroi(q); } troi.clear();
        daBay.forEach(Entity::remove); daBay.clear();
    }
    int soVung() { return vung.size(); } int soKhoi() { return chu.size(); } int soTroi() { return troi.size(); }
}
