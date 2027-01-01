package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;

import java.util.*;

/**
 * Hệ thống Yêu Thú (sinh vật Minecraft có tu vi, sức mạnh, hệ ngũ hành, skill và tỉ lệ rơi đồ riêng).
 * - v1.19.0: loài, tu vi, đồ rơi đều theo biome và môi trường, đọc từ yeu_thu_biomes.yml. yeu-thu.max-canh-gioi chỉ còn là trần chung.
 * - Chỉ sinh vật sinh ra tự nhiên mới hóa yêu thú; lồng quái, trứng, thú nuôi gần nhà dân được để yên.
 * - Kỹ năng yêu thú:
 *   + Lôi 10.000 Khối (Thiên Lôi): dành cho Kim Đan trở lên (cg >= 3).
 *   + Biển Lửa (Hỏa Vực): dành cho hệ Hỏa, lan dần từng tầng lên tới 20 block, KHÔNG đốt phá khối,
 *     gây sát thương & tụt linh lực liên tục.
 */
final class YeuThu implements Listener {
    enum He {
        HOA("&c[Hỏa]"),
        LOI("&e[Lôi]"),
        THUY("&9[Thủy]"),
        DOC("&2[Độc]"),
        AM("&5[Âm]"),
        THO("&6[Thổ]"),
        BINH("&7");

        final String tag;
        He(String tag) { this.tag = tag; }
        static He tim(String s) {
            if (s == null) return BINH;
            try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return BINH; }
        }
    }

    record LoaiYeu(String ten, He he, String nhomDrop, boolean thuDich) {}

    static final class HoaVucState {
        final UUID mobId;
        final String worldName;
        final Location tam;
        final int maxBanKinh;
        final double satThuong;
        final double rutLinhLuc;
        int banKinh = 1;
        int tuoi = 0;

        HoaVucState(UUID mobId, String worldName, Location tam, int maxBanKinh, double satThuong, double rutLinhLuc) {
            this.mobId = mobId;
            this.worldName = worldName;
            this.tam = tam.clone();
            this.maxBanKinh = maxBanKinh;
            this.satThuong = satThuong;
            this.rutLinhLuc = rutLinhLuc;
        }
    }

    static final Map<EntityType, LoaiYeu> CHUNG_LOAI = new EnumMap<>(EntityType.class);
    static {
        // Thú hiền / Sơ kỳ
        CHUNG_LOAI.put(EntityType.COW, new LoaiYeu("Linh Ngưu", He.THO, "SO_KY", false));
        CHUNG_LOAI.put(EntityType.PIG, new LoaiYeu("Hắc Trư", He.THO, "SO_KY", false));
        CHUNG_LOAI.put(EntityType.CHICKEN, new LoaiYeu("Linh Kê", He.BINH, "SO_KY", false));
        CHUNG_LOAI.put(EntityType.SHEEP, new LoaiYeu("Bạch Dương", He.BINH, "SO_KY", false));
        CHUNG_LOAI.put(EntityType.RABBIT, new LoaiYeu("Ngọc Thỏ", He.BINH, "SO_KY", false));
        CHUNG_LOAI.put(EntityType.WOLF, new LoaiYeu("Hắc Lang", He.AM, "SO_KY", false));
        // Yêu thú trung kỳ
        CHUNG_LOAI.put(EntityType.ZOMBIE, new LoaiYeu("Thi Quỷ", He.AM, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.HUSK, new LoaiYeu("Sa Mạc Thi Quỷ", He.THO, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.DROWNED, new LoaiYeu("Thủy Quỷ", He.THUY, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.SKELETON, new LoaiYeu("Bạch Cốt Binh", He.AM, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.STRAY, new LoaiYeu("Hàn Băng Cốt Binh", He.THUY, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.SPIDER, new LoaiYeu("Độc Tri Thù", He.DOC, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.CAVE_SPIDER, new LoaiYeu("U Động Tri Thù", He.DOC, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.CREEPER, new LoaiYeu("Bạo Liệt Yêu", He.HOA, "TRUNG_KY", true));
        CHUNG_LOAI.put(EntityType.PHANTOM, new LoaiYeu("Dạ Xoa Lôi Ưng", He.LOI, "TRUNG_KY", true));
        // Hậu kỳ / Hệ Hỏa / Mạnh
        CHUNG_LOAI.put(EntityType.BLAZE, new LoaiYeu("Hỏa Viêm Yêu", He.HOA, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.MAGMA_CUBE, new LoaiYeu("Dung Nham Ma", He.HOA, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.GHAST, new LoaiYeu("U Hỏa Oan Hồn", He.HOA, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.ENDERMAN, new LoaiYeu("Hư Không Ảnh Ma", He.AM, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.WITCH, new LoaiYeu("Tà Tu Vu Nữ", He.DOC, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.PILLAGER, new LoaiYeu("Tán Tu Cuồng Đao", He.BINH, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.VINDICATOR, new LoaiYeu("Hắc Thiết Ác Tu", He.BINH, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.SLIME, new LoaiYeu("Độc Nê Yêu", He.DOC, "SO_KY", true));
        CHUNG_LOAI.put(EntityType.GUARDIAN, new LoaiYeu("Thủy Tinh Yêu", He.THUY, "HAU_KY", true));
        CHUNG_LOAI.put(EntityType.SHULKER, new LoaiYeu("Không Gian Yêu", He.AM, "BOSS", true));
        CHUNG_LOAI.put(EntityType.IRON_GOLEM, new LoaiYeu("Khôi Lỗi Đá", He.THO, "HAU_KY", false));
        // Mini-boss / Yêu Vương
        CHUNG_LOAI.put(EntityType.RAVAGER, new LoaiYeu("Huyết Cương Thiết Giáp Thú", He.HOA, "BOSS", true));
        CHUNG_LOAI.put(EntityType.EVOKER, new LoaiYeu("Âm Hồn Pháp Sư", He.LOI, "BOSS", true));
        CHUNG_LOAI.put(EntityType.WARDEN, new LoaiYeu("Cổ Hoang Yêu Vương", He.AM, "BOSS", true));
        CHUNG_LOAI.put(EntityType.WITHER_SKELETON, new LoaiYeu("U Minh Kiếm Ma", He.HOA, "BOSS", true));
        CHUNG_LOAI.put(EntityType.PIGLIN_BRUTE, new LoaiYeu("Huyết Hỏa Yêu Tướng", He.HOA, "BOSS", true));
    }

    private final TuTienPlugin pl;
    final NamespacedKey KEY_CG, KEY_TANG, KEY_TEN, KEY_HE, KEY_DROP, KEY_VUNG, KEY_THUC;
    private final Map<UUID, Long> skillCd = new HashMap<>();
    final Map<UUID, HoaVucState> hoaVuc = new HashMap<>();
    private final Attribute attrHp, attrDmg;
    private int demGiay = 0;
    private final Random rng = new Random();

    YeuThu(TuTienPlugin pl) {
        this.pl = pl;
        KEY_THUC = new NamespacedKey(pl, "yt_mau_goc");
        KEY_CG = new NamespacedKey(pl, "yt_cg");
        KEY_TANG = new NamespacedKey(pl, "yt_tang");
        KEY_TEN = new NamespacedKey(pl, "yt_ten");
        KEY_HE = new NamespacedKey(pl, "yt_he");
        KEY_DROP = new NamespacedKey(pl, "yt_drop");
        KEY_VUNG = new NamespacedKey(pl, "yt_vung");
        Attribute hp = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
        if (hp == null) hp = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
        Attribute dmg = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("attack_damage"));
        if (dmg == null) dmg = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.attack_damage"));
        attrHp = hp;
        attrDmg = dmg;
    }

    private static List<DoRoi> boThao(List<DoRoi> ds) { return CanBang.co("linh-duoc.yeu-thu-roi", false) ? ds : ds.stream().filter(d -> { VatPham v = VatPham.tim(d.ma()); return v == null || !v.laLinhThao(); }).toList(); }

    // ==================== vùng yêu thú (yeu_thu_biomes.yml) ====================
    /** tv tính theo bậc tuyến tính: (cảnh giới - 1) * 9 + tầng. */
    record MauQuai(EntityType type, String ten, He he, double nang, String drop, int tvTu, int tvDen, boolean dem, Set<String> biome, List<DoRoi> roi) {}
    record Vung(String ma, Set<String> biome, World.Environment moiTruong, int yMin, int yMax, int hangDuoiY, boolean duoiNuoc, List<MauQuai> quai, List<DoRoi> roi) {}
    private final List<Vung> vung = new ArrayList<>();
    private final Set<String> camWorld = new HashSet<>(), camLyDo = new HashSet<>();
    private ConfigurationSection chSpawn = new org.bukkit.configuration.file.YamlConfiguration();
    private int tongServer;
    private static final Set<String> TU_NHIEN = Set.of("NATURAL", "CHUNK_GEN", "REINFORCEMENTS");

    void tai() {
        java.io.File f = new java.io.File(pl.getDataFolder(), "yeu_thu_biomes.yml");
        if (!f.exists()) pl.saveResource("yeu_thu_biomes.yml", false);
        var y = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);
        chSpawn = y.getConfigurationSection("cau-hinh-spawn"); if (chSpawn == null) chSpawn = y.createSection("cau-hinh-spawn");
        camWorld.clear(); chSpawn.getStringList("world-blacklist").forEach(x -> camWorld.add(x.toLowerCase(Locale.ROOT)));
        camLyDo.clear(); chSpawn.getStringList("bo-qua-spawn-reason").forEach(x -> camLyDo.add(x.toUpperCase(Locale.ROOT)));
        vung.clear();
        ConfigurationSection b = y.getConfigurationSection("biomes"); if (b == null) return;
        for (String k : b.getKeys(false)) {
            ConfigurationSection c = b.getConfigurationSection(k); if (c == null) continue;
            World.Environment mt; try { mt = World.Environment.valueOf(c.getString("environment", "NORMAL").toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { pl.getLogger().warning("yeu_thu_biomes.yml: environment sai ở " + k); continue; }
            int[] md = {bac(c.getInt("canh-gioi-min", 1), c.getInt("tang-min", 1)), bac(c.getInt("canh-gioi-max", 1), c.getInt("tang-max", 9))};
            vung.add(new Vung(k, DoRoi.chuoi(c.getList("match")), mt, c.getInt("y-min", 32), c.getInt("y-max", 118), c.getInt("hang-duoi-y", Integer.MIN_VALUE), c.getBoolean("duoi-nuoc"),
                    docQuai(c.getMapList("mobs"), md, "yeu_thu_biomes.yml/" + k), DoRoi.doc(pl, c.getMapList("drop-them-biome"), "yeu_thu_biomes.yml/" + k)));
        }
    }
    static int bac(int cg, int tang) { return (Math.max(1, Math.min(5, cg)) - 1) * 9 + Math.max(1, Math.min(9, tang)); }
    List<MauQuai> docQuai(List<Map<?, ?>> ds, int[] macDinh, String noi) {
        List<MauQuai> kq = new ArrayList<>();
        for (Map<?, ?> m : ds) try {
            EntityType t = EntityType.valueOf(String.valueOf(m.get("type")).toUpperCase(Locale.ROOT));
            int a = macDinh[0], b = macDinh[1]; Object tv = m.get("tv");
            if (tv != null) { String[] p = String.valueOf(tv).split("-"); a = bacChu(p[0]); b = bacChu(p[p.length - 1]); }
            Object he = m.get("he"), w = m.get("weight"), ten = m.get("ten"), drop = m.get("drop");
            kq.add(new MauQuai(t, ten == null ? t.name() : ten.toString(), He.tim(he == null ? null : he.toString()), w == null ? 10 : Double.parseDouble(w.toString()), drop == null ? "TRUNG_KY" : drop.toString().toUpperCase(Locale.ROOT),
                    Math.min(a, b), Math.max(a, b), Boolean.parseBoolean(String.valueOf(m.get("chi-ban-dem"))), DoRoi.chuoi(m.get("chi-biome")), DoRoi.docGon(pl, m.get("roi"), noi)));
        } catch (RuntimeException e) { pl.getLogger().warning(noi + ": bỏ qua dòng quái lỗi " + m + " (" + e.getMessage() + ")"); }
        return kq;
    }
    private static int bacChu(String s) { String[] p = s.trim().split("\\."); return bac(Integer.parseInt(p[0]), Integer.parseInt(p[1])); }

    static String biome(Location l) { return ((Keyed) l.getBlock().getBiome()).getKey().getKey().toUpperCase(Locale.ROOT); }
    private static boolean duoiDat(Location l) { return l.getY() < l.getWorld().getHighestBlockYAt(l) - 4; }
    /** Vùng yêu thú của một vị trí; hang sâu được ưu tiên trước biome mặt đất. */
    Vung vungCua(Location l) {
        World.Environment mt = l.getWorld().getEnvironment(); String b = biome(l);
        for (Vung v : vung) if (v.moiTruong == mt && v.hangDuoiY != Integer.MIN_VALUE && l.getY() < v.hangDuoiY && duoiDat(l)) return v;
        for (Vung v : vung) if (v.moiTruong == mt && v.hangDuoiY == Integer.MIN_VALUE && v.biome.contains(b)) return v;
        for (Vung v : vung) if (v.moiTruong == mt && v.biome.contains(b)) return v;
        if (mt != World.Environment.NORMAL) for (Vung v : vung) if (v.moiTruong == mt) return v; // biome lạ của datapack ở Nether, End
        return null;
    }
    private int[] tuVi(int tu, int den) {
        int b = tu + rng.nextInt(Math.max(1, den - tu + 1)), cg = (b - 1) / 9 + 1, t = (b - 1) % 9 + 1;
        int maxCg = Math.max(1, Math.min(5, pl.getConfig().getInt("yeu-thu.max-canh-gioi", 5))), maxT = Math.max(1, Math.min(9, pl.getConfig().getInt("yeu-thu.max-tang", 9)));
        return cg > maxCg ? new int[]{maxCg, maxT} : new int[]{cg, cg == maxCg ? Math.min(t, maxT) : t};
    }
    int[] tuViMau(MauQuai m) { int b = m.tvTu + rng.nextInt(m.tvDen - m.tvTu + 1); return new int[]{(b - 1) / 9 + 1, (b - 1) % 9 + 1}; }
    private static boolean dem(World w) { return w.getEnvironment() == World.Environment.NORMAL && w.getTime() >= 13000 && w.getTime() < 23000; }
    private MauQuai chon(Vung v, Location l) {
        String b = biome(l); boolean toi = dem(l.getWorld());
        return chon(v.quai.stream().filter(m -> (!m.dem || toi) && (m.biome.isEmpty() || m.biome.contains(b))).toList());
    }
    MauQuai chon(List<MauQuai> ds) {
        double x = rng.nextDouble() * ds.stream().mapToDouble(MauQuai::nang).sum();
        for (MauQuai m : ds) if ((x -= m.nang) < 0) return m;
        return ds.isEmpty() ? null : ds.get(ds.size() - 1);
    }
    boolean hungDu(Entity e) { return laYeuThu(e) && (e instanceof Enemy || CHUNG_LOAI.containsKey(e.getType()) && (e instanceof IronGolem || e instanceof Wolf)); }

    boolean laYeuThu(Entity e) {
        return e instanceof LivingEntity && !(e instanceof Player)
                && e.getPersistentDataContainer().has(KEY_CG, PersistentDataType.INTEGER);
    }

    int canhGioi(Entity e) { return e.getPersistentDataContainer().getOrDefault(KEY_CG, PersistentDataType.INTEGER, 0); }
    /** Máu thực của yêu thú: máu gốc của loài nhân đường cong tu vi, cảnh giới cao da dày thêm một chút. */
    double mauThuc(LivingEntity e) {
        int cg = canhGioi(e); double goc = e.getPersistentDataContainer().getOrDefault(KEY_THUC, PersistentDataType.DOUBLE, 20.0);
        return Math.max(1, Luat.sach(goc * 1.2 * (1 + 0.35 * Math.max(0, cg - 1)) * pl.luat.boi(cg, tang(e)) * pl.getConfig().getDouble("suc-manh.yeu-thu-mau", 1)));
    }
    /** Đòn thường của yêu thú ra sát thương thực. Con sinh từ bản trước đã bị nhân sẵn vào thuộc tính nên kẹp lại. */
    double donThuong(Entity e, double tho, boolean canChien) {
        double x = canChien && !e.getPersistentDataContainer().has(KEY_THUC, PersistentDataType.DOUBLE) ? Math.min(7, tho) : tho;
        return Luat.sach(x * pl.luat.boi(canhGioi(e), tang(e)) * pl.getConfig().getDouble("suc-manh.yeu-thu-sat-thuong", 1));
    }
    /** Chiêu của yêu thú, tán tu, boss: tiLe phần máu của một tu sĩ trơn cùng tu vi. */
    double donChieu(int cg, int tang, double tiLe) { return Luat.sach(tiLe * pl.luat.hpChuan(cg, tang) * pl.getConfig().getDouble("suc-manh.yeu-thu-sat-thuong", 1)); }
    int tang(Entity e) { return e.getPersistentDataContainer().getOrDefault(KEY_TANG, PersistentDataType.INTEGER, 0); }
    He he(Entity e) { return He.tim(e.getPersistentDataContainer().get(KEY_HE, PersistentDataType.STRING)); }

    /** Tu vi yêu thú hợp với vùng đang đứng, dùng cho lệnh OP không ghi rõ cảnh giới. */
    int[] tinhTuViTheoViTri(Location l) {
        Vung v = vungCua(l); if (v == null || v.quai.isEmpty()) return tuVi(1, 5);
        MauQuai m = chon(v.quai); return tuVi(m.tvTu, m.tvDen);
    }

    static String tenCanhGioi(int cg) {
        return switch (cg) {
            case 1 -> "&aLuyện Khí";
            case 2 -> "&bTrúc Cơ";
            case 3 -> "&6Kim Đan";
            case 4 -> "&dNguyên Anh";
            case 5 -> "&c&lHóa Thần Lão Yêu Tổ";
            default -> "&7Phàm Thú";
        };
    }

    void ganYeuThu(LivingEntity e, int cg, int tang, He heOverride, String tenOverride, String nhomDropOverride) {
        if (e instanceof Player || e instanceof ArmorStand) return;
        if (pl.khongGian != null && (pl.khongGian.idNpc(e) != null || pl.npc.laNpc(e))) return;

        LoaiYeu loai = CHUNG_LOAI.getOrDefault(e.getType(), new LoaiYeu(e.getType().name(), He.BINH, "TRUNG_KY", e instanceof Enemy));
        String ten = tenOverride != null ? tenOverride : loai.ten();
        He he = heOverride != null ? heOverride : loai.he();
        String drop = nhomDropOverride != null ? nhomDropOverride : loai.nhomDrop();

        PersistentDataContainer pdc = e.getPersistentDataContainer();
        pdc.set(KEY_CG, PersistentDataType.INTEGER, cg);
        pdc.set(KEY_TANG, PersistentDataType.INTEGER, tang);
        pdc.set(KEY_TEN, PersistentDataType.STRING, ten);
        pdc.set(KEY_HE, PersistentDataType.STRING, he.name());
        pdc.set(KEY_DROP, PersistentDataType.STRING, drop);

        // Thanh máu Minecraft chỉ để hiển thị (tối đa 2048); máu và sát thương thực tính theo đường cong ở mauThuc()/donThuong()
        double hpMul = switch (cg) {
            case 1 -> 1.0 + 0.14 * tang;
            case 2 -> 3.0 + 0.35 * tang;
            case 3 -> 12.0 + 1.2 * tang;
            case 4 -> 32.0 + 3.0 * tang;
            default -> 70.0 + 6.0 * tang;
        };
        if (attrHp != null) {
            AttributeInstance inst = e.getAttribute(attrHp);
            if (inst != null) {
                pdc.set(KEY_THUC, PersistentDataType.DOUBLE, Math.max(8.0, inst.getBaseValue()));
                double newHp = Math.min(2048.0, Math.max(8.0, inst.getBaseValue() * hpMul));
                inst.setBaseValue(newHp);
                e.setHealth(Math.min(newHp, inst.getValue())); // server để trần máu mặc định 1024 thì không được vượt
            }
        }

        String heStr = he == He.BINH ? "" : he.tag + " ";
        e.setCustomName(T.c(tenCanhGioi(cg) + " T." + tang + "&7] " + heStr + "&f" + ten).replaceFirst("^", T.c("&7[")));
        e.setCustomNameVisible(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void khiSpawn(CreatureSpawnEvent e) {
        if (!pl.getConfig().getBoolean("yeu-thu.bat", true)) return;
        LivingEntity mob = e.getEntity();
        if (mob instanceof Player || mob instanceof ArmorStand || laYeuThu(mob)) return;
        if (!CHUNG_LOAI.containsKey(mob.getType())) return;
        if (pl.khongGian != null && pl.khongGian.trongVungBaoVe(mob.getLocation())) return;
        if (pl.khongGian != null && (pl.khongGian.idNpc(mob) != null || pl.npc.laNpc(mob))) return;
        String ly = e.getSpawnReason().name();
        if (!TU_NHIEN.contains(ly) || camLyDo.contains(ly) || camWorld.contains(mob.getWorld().getName().toLowerCase(Locale.ROOT))) return;
        if (mob.getCustomName() != null || mob instanceof Tameable t && t.isTamed()) return;
        boolean du = mob instanceof Enemy;
        if (du && tongServer >= chSpawn.getInt("gioi-han-toan-server", 80)) return; // quá đông thì để là quái thường
        if (!du && ganNhaDan(mob.getLocation())) return;
        Location l = mob.getLocation(); Vung v = vungCua(l); String b = biome(l);
        MauQuai m = null; if (v != null) for (MauQuai x : v.quai) if (x.type == mob.getType() && (x.biome.isEmpty() || x.biome.contains(b))) { m = x; break; }
        int[] tv = m != null ? tuVi(m.tvTu, m.tvDen) : tuVi(1, du ? 5 : 3);
        ganYeuThu(mob, tv[0], tv[1], m == null ? null : m.he, m == null ? null : m.ten, m == null ? null : m.drop);
        ghiVung(mob, v);
        if (du) tongServer++;
    }
    private void ghiVung(LivingEntity e, Vung v) { if (v != null) e.getPersistentDataContainer().set(KEY_VUNG, PersistentDataType.STRING, v.ma); }

    /** Có giường, cửa, chuông hay cổng rào gần đó: coi như trang trại hoặc làng, thú hiền không bị hóa yêu. */
    private boolean ganNhaDan(Location l) {
        int r = Math.max(0, Math.min(24, chSpawn.getInt("bao-ve-thu-nuoi-gan-lang-ban-kinh", 12))); World w = l.getWorld(); int bx = l.getBlockX(), by = l.getBlockY(), bz = l.getBlockZ();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (!w.isChunkLoaded((bx + x) >> 4, (bz + z) >> 4)) continue;
            for (int y = -1; y <= 2; y++) { Material m = w.getBlockAt(bx + x, by + y, bz + z).getType(); if (!m.isAir() && (Tag.BEDS.isTagged(m) || Tag.DOORS.isTagged(m) || Tag.FENCE_GATES.isTagged(m) || m == Material.BELL)) return true; }
        }
        return false;
    }

    /** Vòng lặp mỗi giây: AI kỹ năng yêu thú (Lôi 10.000 khối, Biển Lửa) + tự spawn yêu thú quanh người chơi. */
    void giay() {
        if (!pl.getConfig().getBoolean("yeu-thu.bat", true)) return;
        demGiay++;
        long now = System.currentTimeMillis();

        // 1. Duy trì Biển Lửa (Hỏa Vực) lan từng tầng lên tới 20 block, KHÔNG phá hủy block
        for (UUID id : new ArrayList<>(hoaVuc.keySet())) {
            HoaVucState hv = hoaVuc.get(id);
            Entity mob = Bukkit.getEntity(id);
            World w = Bukkit.getWorld(hv.worldName);
            if (w == null || mob == null || !mob.isValid() || mob.isDead() || hv.tuoi >= 20) {
                hoaVuc.remove(id);
                continue;
            }
            hv.tuoi++;
            if (hv.banKinh < hv.maxBanKinh) hv.banKinh = Math.min(hv.maxBanKinh, hv.banKinh + 2);
            HieuUng.hoaVuc(hv.tam, hv.banKinh);

            double rSq = (double) hv.banKinh * hv.banKinh;
            for (Player p : w.getPlayers()) {
                if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) continue;
                if (p.getLocation().distanceSquared(hv.tam) > rSq) continue;
                if (pl.khongGian != null && pl.khongGian.trongVungBaoVe(p.getLocation())) continue;
                NguoiChoi n = pl.kho.lay(p.getUniqueId());
                if (n != null) {
                    n.linhLuc = Math.max(0, n.linhLuc - Math.min(hv.rutLinhLuc, pl.luat.chiSoTong(p, n).linhLuc() * 0.08));
                }
                p.damage(pl.raTim(p, hv.satThuong));
                p.setFireTicks(40);
                pl.thanhNho(p, "&c&l🔥 Trúng Hỏa Vực! &7-" + T.soLon(hv.satThuong) + " HP | -" + T.soLon(hv.rutLinhLuc) + " LL/s");
            }
        }

        // 2. Yêu thú đang nhắm mục tiêu người chơi thi triển kỹ năng
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) continue;
            if (pl.khongGian != null && pl.khongGian.trongVungBaoVe(p.getLocation())) continue;
            for (Entity e : p.getWorld().getNearbyEntities(p.getLocation(), 24, 16, 24)) {
                if (!(e instanceof Mob m) || !laYeuThu(m)) continue;
                if (m.getTarget() == null || !m.getTarget().getUniqueId().equals(p.getUniqueId())) continue;
                long cd = skillCd.getOrDefault(m.getUniqueId(), 0L);
                if (now < cd) continue;
                int cg = canhGioi(m);
                He he = he(m);

                // Kim Đan trở lên: Lôi 10.000 Khối (Thiên Lôi)
                if (cg >= 3) {
                    skillCd.put(m.getUniqueId(), now + 12_000L);
                    Location tam = p.getLocation().clone();
                    HieuUng.loiVanKhoi(tam);
                    T.gui(p, "&e&l⚡ " + m.getCustomName() + " &e&lthi triển LÔI 10.000 KHỐI!");
                    for (int i = 0; i < 6; i++) {
                        double ox = (rng.nextDouble() - 0.5) * 14.0;
                        double oz = (rng.nextDouble() - 0.5) * 14.0;
                        Location strike = tam.clone().add(ox, 0, oz);
                        p.getWorld().strikeLightningEffect(strike);
                        HieuUng.vongXoan(strike, "ELECTRIC_SPARK", 1.8, 14, 0.4);
                    }
                    p.damage(pl.raTim(p, donChieu(cg, tang(m), 0.14)));
                } else if (he == He.HOA && !hoaVuc.containsKey(m.getUniqueId())) {
                    // Hệ Hỏa: Biển Lửa / Hỏa Vực lan từng tầng lên tới 20 block (không đốt phá block)
                    skillCd.put(m.getUniqueId(), now + 15_000L);
                    int maxR = Math.min(20, cg == 1 ? 8 + tang(m) : 14 + cg * 2);
                    double dmg = donChieu(cg, tang(m), 0.04), drain = pl.luat.llChuan(cg, tang(m)) * 0.02;
                    hoaVuc.put(m.getUniqueId(), new HoaVucState(m.getUniqueId(), m.getWorld().getName(), m.getLocation(), maxR, dmg, drain));
                    p.getWorld().playSound(m.getLocation(), "entity.blaze.shoot", 1.1f, 0.6f);
                    T.gui(p, "&c&l🔥 " + m.getCustomName() + " &c&lmở ra BIỂN LỬA (Hỏa Vực " + maxR + " block)!");
                }
            }
        }

        // 3. Tự động sinh thêm yêu thú hợp biome quanh người chơi
        if (demGiay % Math.max(5, chSpawn.getInt("chu-ky-giay", 20)) == 0) {
            tongServer = 0; for (World w : Bukkit.getWorlds()) for (LivingEntity e : w.getLivingEntities()) if (hungDu(e)) tongServer++;
            skillCd.keySet().removeIf(u -> Bukkit.getEntity(u) == null);
            if (chSpawn.getBoolean("bat", true) && pl.getConfig().getBoolean("yeu-thu.tu-dong-spawn", true)) tuDongSpawn();
        }
    }

    private static final Set<Material> DAT_XAU = EnumSet.of(Material.MAGMA_BLOCK, Material.CACTUS, Material.LAVA, Material.WATER, Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.POWDER_SNOW, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.POINTED_DRIPSTONE);
    /** Hai ô thoáng, không ngập chất lỏng hay lửa, đứng trên nền rắn an toàn. */
    static boolean dungDuoc(World w, int x, int y, int z) {
        if (y <= w.getMinHeight() + 1 || y >= w.getMaxHeight() - 2) return false;
        var duoi = w.getBlockAt(x, y - 1, z); Material d = duoi.getType();
        if (!d.isSolid() || duoi.isPassable() || DAT_XAU.contains(d) || Tag.LEAVES.isTagged(d) || d == Material.BEDROCK && w.getEnvironment() == World.Environment.NETHER) return false;
        for (int i = 0; i < 2; i++) { var b = w.getBlockAt(x, y + i, z); if (!b.isPassable() || b.isLiquid() || DAT_XAU.contains(b.getType())) return false; }
        return true;
    }
    /** Tìm chỗ sinh yêu thú quanh người chơi theo từng môi trường; null nếu không có chỗ an toàn. */
    Location timCho(Player p) {
        World w = p.getWorld(); Location g = p.getLocation(); double min = Math.max(8, chSpawn.getDouble("khoang-cach-min", 18)), max = Math.max(min + 1, chSpawn.getDouble("khoang-cach-max", 36));
        double a = rng.nextDouble() * Math.PI * 2, d = min + rng.nextDouble() * (max - min);
        int x = (int) Math.floor(g.getX() + Math.cos(a) * d), z = (int) Math.floor(g.getZ() + Math.sin(a) * d), py = g.getBlockY();
        if (!w.isChunkLoaded(x >> 4, z >> 4) || !w.getWorldBorder().isInside(new Location(w, x, py, z))) return null;
        switch (w.getEnvironment()) {
            case NETHER -> {
                Vung v = vungCua(g); int lo = v == null ? 32 : v.yMin, hi = v == null ? 118 : v.yMax, tot = Integer.MIN_VALUE;
                // Dò từ dưới lên, không dùng mặt cao nhất vì đó là nóc bedrock; lấy sàn gần độ cao người chơi nhất
                for (int y = lo; y <= hi; y++) if (dungDuoc(w, x, y, z) && (tot == Integer.MIN_VALUE || Math.abs(y - py) < Math.abs(tot - py))) tot = y;
                return tot == Integer.MIN_VALUE ? null : new Location(w, x + 0.5, tot, z + 0.5);
            }
            case THE_END -> { int y = w.getHighestBlockYAt(x, z); return y > w.getMinHeight() + 2 && w.getBlockAt(x, y, z).getType() == Material.END_STONE && dungDuoc(w, x, y + 1, z) ? new Location(w, x + 0.5, y + 1, z + 0.5) : null; }
            default -> {
                if (duoiDat(g)) { for (int k = 0; k <= 10; k++) for (int s : new int[]{-1, 1}) if (dungDuoc(w, x, py + k * s, z)) return new Location(w, x + 0.5, py + k * s, z + 0.5); return null; }
                int y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                if (w.getBlockAt(x, y, z).getType() == Material.WATER) { // chỉ loài thủy sinh mới ở đây, và phải ngập đủ sâu
                    Location l = new Location(w, x + 0.5, y - 2, z + 0.5); Vung v = vungCua(l);
                    return v != null && v.duoiNuoc && w.getBlockAt(x, y - 1, z).getType() == Material.WATER && l.getBlock().getType() == Material.WATER ? l : null;
                }
                return dungDuoc(w, x, y + 1, z) ? new Location(w, x + 0.5, y + 1, z + 0.5) : null;
            }
        }
    }
    private void tuDongSpawn() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (tongServer >= chSpawn.getInt("gioi-han-toan-server", 80)) return;
            if (p.getGameMode() == GameMode.SPECTATOR || p.isDead() || camWorld.contains(p.getWorld().getName().toLowerCase(Locale.ROOT)) || pl.khongGian.trongVungBaoVe(p.getLocation())) continue;
            if (p.getWorld().getDifficulty() == Difficulty.PEACEFUL) continue;
            if (p.getWorld().getNearbyEntities(p.getLocation(), 40, 24, 40, this::hungDu).size() >= chSpawn.getInt("gioi-han-quanh-nguoi", 4)) continue;
            for (int i = 0; i < 8; i++) if (sinhTai(p, timCho(p)) != null) break;
        }
    }
    /** Sinh một yêu thú (hoặc tán tu) hợp vùng tại l. Trả về null nếu chỗ đó không hợp. */
    LivingEntity sinhTai(Player p, Location l) {
        if (l == null || pl.khongGian.trongVungBaoVe(l)) return null;
        Vung v = vungCua(l); if (v == null) return null;
        World w = l.getWorld(); boolean nuoc = l.getBlock().getType() == Material.WATER;
        if (!nuoc && w.getEnvironment() == World.Environment.NORMAL && rng.nextDouble() * 100 < chSpawn.getDouble("ti-le-spawn-bot-tan-tu", 4) && pl.tanTu.choPhep(p, l, chSpawn)) return pl.tanTu.sinh(l, null, tinhTuViTheoViTri(l));
        MauQuai m = chon(v, l); if (m == null) return null;
        boolean bay = m.type == EntityType.PHANTOM || m.type == EntityType.GHAST;
        if (nuoc ? !(m.type == EntityType.DROWNED || m.type == EntityType.GUARDIAN || bay) : m.type == EntityType.GUARDIAN) return null;
        if (bay) l = l.clone().add(0, m.type == EntityType.GHAST ? 6 : 14, 0);
        if (m.type == EntityType.GHAST) for (int x = -2; x <= 2; x += 2) for (int y = 0; y <= 4; y += 2) for (int z = -2; z <= 2; z += 2) if (!l.clone().add(x, y, z).getBlock().getType().isAir()) return null;
        if (bay && !l.getBlock().getType().isAir()) return null;
        LivingEntity e = sinhMau(l, m, tuVi(m.tvTu, m.tvDen)); if (e == null) return null;
        ghiVung(e, v); tongServer++;
        return e;
    }
    LivingEntity sinhMau(Location l, MauQuai m, int[] tv) {
        if (!(l.getWorld().spawnEntity(l, m.type) instanceof LivingEntity e)) return null;
        if (e instanceof Slime s) s.setSize(2);
        khongChay(e);
        ganYeuThu(e, tv[0], tv[1], m.he, m.ten, m.drop);
        return e;
    }
    /** Yêu thú do plugin sinh không tự bốc cháy dưới nắng. */
    static void khongChay(LivingEntity e) {
        try { if (e instanceof Zombie z) z.setShouldBurnInDay(false); else if (e instanceof AbstractSkeleton k) k.setShouldBurnInDay(false); else if (e instanceof Phantom f) f.setShouldBurnInDay(false); } catch (LinkageError ignored) {}
    }

    /** Tỉ lệ rơi đồ riêng theo từng chủng loại / nhóm tu vi yêu thú. */
    void roiDo(LivingEntity mob, Player p) {
        if (!laYeuThu(mob)) return;
        hoaVuc.remove(mob.getUniqueId());
        skillCd.remove(mob.getUniqueId());
        String nhom = mob.getPersistentDataContainer().getOrDefault(KEY_DROP, PersistentDataType.STRING, "TRUNG_KY");
        Location loc = mob.getLocation();
        switch (nhom) {
            case "SO_KY" -> {
                roi(loc, VatPham.LINH_BI, 35.0, 1);
                roi(loc, VatPham.YEU_DAN_SO, 12.0, 1);
                roi(loc, VatPham.YEU_HUYET, 12.0, 1);
            }
            case "TRUNG_KY" -> {
                roi(loc, VatPham.LINH_BI, 28.0, 1);
                roi(loc, VatPham.YEU_DAN_SO, 22.0, 1);
                roi(loc, VatPham.TINH_THIET, 18.0, 1);
                roi(loc, VatPham.MOC_LINH, 12.0, 1);
                roi(loc, VatPham.HUYET_TINH, 8.0, 1);
            }
            case "HAU_KY" -> {
                roi(loc, VatPham.YEU_DAN_SO, 35.0, 1);
                roi(loc, VatPham.TINH_THIET, 25.0, 1);
                roi(loc, VatPham.HUYEN_NGOC, 16.0, 1);
                roi(loc, VatPham.PHU_NANG_CAP, 10.0, 1);
                roi(loc, VatPham.YEU_BI_THUONG_HANG, 8.0, 1);
                roi(loc, VatPham.BI_CANH_THAO_DUOC, 0.8, 1);
            }
            case "BOSS" -> {
                roi(loc, VatPham.YEU_DAN_SO, 70.0, 2);
                roi(loc, VatPham.HUYEN_NGOC, 45.0, 1);
                roi(loc, VatPham.HON_THACH, 30.0, 1);
                roi(loc, VatPham.PHU_BAO_HO, 12.0, 1);
                roi(loc, VatPham.TINH_HUYET, 12.0, 1);
            }
        }
        // Nội đan theo tu vi
        int cg = canhGioi(mob), t = tang(mob);
        roi(loc, cg >= 2 ? VatPham.NOI_DAN_VIEN_MAN : t >= 7 ? VatPham.NOI_DAN_HAU_KY : t >= 4 ? VatPham.NOI_DAN_TRUNG_KY : VatPham.NOI_DAN_SO_KY, 8.0, 1);
        // Mỗi hệ có đồ riêng
        switch (he(mob)) {
            case HOA -> roi(loc, VatPham.NGOC_HOA, 4.0, 1);
            case THUY -> roi(loc, VatPham.NGOC_THUY, 3.0, 1);
            case LOI -> { roi(loc, VatPham.NGOC_KIM, 3.0, 1); roi(loc, VatPham.KIM_THIET, 10.0, 1); }
            case DOC -> roi(loc, VatPham.NGOC_MOC, 3.0, 1);
            case THO -> roi(loc, VatPham.NGOC_THO, 3.0, 1);
            case AM -> roi(loc, VatPham.HON_THACH, 1.5, 1);
            default -> {}
        }
        if (!pl.tanTu.la(mob)) DoHe.roiYeuThu(pl, mob, he(mob), cg, nhom.equals("BOSS"));
        // Đồ của vùng và của riêng loài đó trong vùng
        String ma = mob.getPersistentDataContainer().get(KEY_VUNG, PersistentDataType.STRING), ten = mob.getPersistentDataContainer().get(KEY_TEN, PersistentDataType.STRING), bio = biome(loc);
        for (Vung v : vung) if (v.ma.equals(ma)) {
            // Linh thảo chỉ mọc ngoài tự nhiên: các dòng cũ còn sót trong yeu_thu_biomes.yml của server được bỏ qua
            DoRoi.roi(pl, loc, boThao(v.roi), bio);
            for (MauQuai m : v.quai) if (m.type == mob.getType() && m.ten.equals(ten)) { DoRoi.roi(pl, loc, boThao(m.roi), bio); break; }
        }
    }

    private void roi(Location loc, VatPham v, double tiLe, int sl) {
        if (rng.nextDouble() * 100.0 < tiLe) {
            loc.getWorld().dropItemNaturally(loc, v.tao(sl));
        }
    }

    void huyHet() {
        hoaVuc.clear();
        skillCd.clear();
    }

    /** Lệnh admin /ttop yeuthu ... */
    void xuLyLenh(org.bukkit.command.CommandSender s, String[] a) {
        String sub = a.length < 2 ? "info" : a[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "info" -> {
                int maxCg = pl.getConfig().getInt("yeu-thu.max-canh-gioi", 5);
                int maxT = pl.getConfig().getInt("yeu-thu.max-tang", 9);
                T.gui(s, "&b&l✦ HỆ THỐNG YÊU THÚ ✦");
                T.gui(s, "&7- Giới hạn hiện tại: " + tenCanhGioi(maxCg) + " T." + maxT);
                T.gui(s, "&7- Đang bật: " + (pl.getConfig().getBoolean("yeu-thu.bat", true) ? "&aCó" : "&cKhông"));
                T.gui(s, "&7- Hỏa vực đang hoạt động: &f" + hoaVuc.size());
                if (s instanceof Player p) {
                    Vung v = vungCua(p.getLocation());
                    T.gui(s, "&7- Biome: &f" + biome(p.getLocation()) + " &7| Vùng: &e" + (v == null ? "không có yêu thú" : v.ma) + " &7| Toàn server: &f" + tongServer + "/" + chSpawn.getInt("gioi-han-toan-server", 80));
                    if (v != null) T.gui(s, "&7- Loài: &f" + String.join(", ", v.quai.stream().map(m -> m.ten + " (" + m.type + ")").toList()));
                }
            }
            case "cap" -> {
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop yeuthu cap <max_cg 1-5> <max_tang 1-9>"); return; }
                int mc = Math.max(1, Math.min(5, Integer.parseInt(a[2])));
                int mt = Math.max(1, Math.min(9, Integer.parseInt(a[3])));
                pl.getConfig().set("yeu-thu.max-canh-gioi", mc);
                pl.getConfig().set("yeu-thu.max-tang", mt);
                pl.saveConfig();
                T.gui(s, "&aĐã đặt giới hạn Yêu Thú tối đa: " + tenCanhGioi(mc) + " T." + mt);
            }
            case "thu" -> { // sinh ngay một con đúng luật biome quanh người chơi
                if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                int sl = a.length > 2 ? Math.max(1, Math.min(50, Integer.parseInt(a[2]))) : 1; Map<String, Integer> kq = new TreeMap<>(); int hong = 0;
                for (int i = 0; i < sl; i++) { LivingEntity e = null; for (int k = 0; k < 8 && e == null; k++) e = sinhTai(p, timCho(p)); if (e == null) hong++; else { kq.merge(e.getType().name(), 1, Integer::sum); if (a.length > 3) e.remove(); } }
                T.gui(p, "&aSinh thử: &f" + kq + (hong > 0 ? " &c| không có chỗ an toàn: " + hong : ""));
            }
            case "tantu" -> { // /ttop yeuthu tantu [CHINH|MA|TRUNG|DAO_BINH] [cg] [tang]
                if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                TanTuBot.Phe phe = null; if (a.length > 2) try { phe = TanTuBot.Phe.valueOf(a[2].toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { T.gui(s, "&cPhe: CHINH, MA, TRUNG, DAO_BINH"); return; }
                int cg = a.length > 3 ? Math.max(1, Math.min(5, Integer.parseInt(a[3]))) : 1, t = a.length > 4 ? Math.max(1, Math.min(9, Integer.parseInt(a[4]))) : 5;
                Location l = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(5));
                T.gui(p, "&aĐã gọi " + pl.tanTu.sinh(l, phe, new int[]{cg, t}).getCustomName());
            }
            case "spawn" -> {
                if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop yeuthu spawn <ZOMBIE|BLAZE|SKELETON|...> [cg 1-5] [tang 1-9] [HOA|LOI|THUY|DOC|AM|THO]"); return; }
                EntityType et;
                try { et = EntityType.valueOf(a[2].toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ex) { T.gui(s, "&cKhông có loại mob: " + a[2]); return; }
                int[] tv = tinhTuViTheoViTri(p.getLocation());
                int cg = a.length >= 4 ? Math.max(1, Math.min(5, Integer.parseInt(a[3]))) : tv[0];
                int t = a.length >= 5 ? Math.max(1, Math.min(9, Integer.parseInt(a[4]))) : tv[1];
                He he = a.length >= 6 ? He.tim(a[5]) : null;
                Entity ent = p.getWorld().spawnEntity(p.getLocation().add(p.getLocation().getDirection().multiply(3)), et);
                if (ent instanceof LivingEntity le) {
                    ganYeuThu(le, cg, t, he, null, null);
                    T.gui(p, "&aĐã triệu hồi: " + le.getCustomName());
                }
            }
            case "set" -> {
                if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop yeuthu set <cg 1-5> <tang 1-9> [he]"); return; }
                RayTraceResult r = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(), 10, e -> e instanceof LivingEntity && !(e instanceof Player));
                if (r == null || !(r.getHitEntity() instanceof LivingEntity le)) { T.gui(p, "&cHãy nhìn vào một sinh vật trong vòng 10 block."); return; }
                int cg = Math.max(1, Math.min(5, Integer.parseInt(a[2])));
                int t = Math.max(1, Math.min(9, Integer.parseInt(a[3])));
                He he = a.length >= 5 ? He.tim(a[4]) : null;
                ganYeuThu(le, cg, t, he, null, null);
                T.gui(p, "&aĐã đặt tu vi: " + le.getCustomName());
            }
            default -> T.gui(s, "&cDùng: &f/ttop yeuthu <info|cap|spawn|set|thu>");
        }
    }
}
