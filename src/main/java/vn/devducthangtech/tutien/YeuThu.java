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
 * - Càng gần trung tâm thế giới (tam-x, tam-z) tu vi càng cao, lên đến Hóa Thần Lão Yêu Tổ.
 * - Có thể giới hạn cảnh giới/tầng tối đa trong config (mặc định hiện tại: Luyện Khí tầng 9).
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
        CHUNG_LOAI.put(EntityType.IRON_GOLEM, new LoaiYeu("Khôi Lỗi Đá", He.THO, "HAU_KY", false));
        // Mini-boss / Yêu Vương
        CHUNG_LOAI.put(EntityType.RAVAGER, new LoaiYeu("Huyết Cương Thiết Giáp Thú", He.HOA, "BOSS", true));
        CHUNG_LOAI.put(EntityType.EVOKER, new LoaiYeu("Âm Hồn Pháp Sư", He.LOI, "BOSS", true));
        CHUNG_LOAI.put(EntityType.WARDEN, new LoaiYeu("Cổ Hoang Yêu Vương", He.AM, "BOSS", true));
        CHUNG_LOAI.put(EntityType.WITHER_SKELETON, new LoaiYeu("U Minh Kiếm Ma", He.HOA, "BOSS", true));
        CHUNG_LOAI.put(EntityType.PIGLIN_BRUTE, new LoaiYeu("Huyết Hỏa Yêu Tướng", He.HOA, "BOSS", true));
    }

    private final TuTienPlugin pl;
    final NamespacedKey KEY_CG, KEY_TANG, KEY_TEN, KEY_HE, KEY_DROP;
    private final Map<UUID, Long> skillCd = new HashMap<>();
    final Map<UUID, HoaVucState> hoaVuc = new HashMap<>();
    private final Attribute attrHp, attrDmg;
    private int demGiay = 0;
    private final Random rng = new Random();

    YeuThu(TuTienPlugin pl) {
        this.pl = pl;
        KEY_CG = new NamespacedKey(pl, "yt_cg");
        KEY_TANG = new NamespacedKey(pl, "yt_tang");
        KEY_TEN = new NamespacedKey(pl, "yt_ten");
        KEY_HE = new NamespacedKey(pl, "yt_he");
        KEY_DROP = new NamespacedKey(pl, "yt_drop");
        Attribute hp = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
        if (hp == null) hp = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
        Attribute dmg = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("attack_damage"));
        if (dmg == null) dmg = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.attack_damage"));
        attrHp = hp;
        attrDmg = dmg;
    }

    boolean laYeuThu(Entity e) {
        return e instanceof LivingEntity && !(e instanceof Player)
                && e.getPersistentDataContainer().has(KEY_CG, PersistentDataType.INTEGER);
    }

    int canhGioi(Entity e) { return e.getPersistentDataContainer().getOrDefault(KEY_CG, PersistentDataType.INTEGER, 0); }
    int tang(Entity e) { return e.getPersistentDataContainer().getOrDefault(KEY_TANG, PersistentDataType.INTEGER, 0); }
    He he(Entity e) { return He.tim(e.getPersistentDataContainer().get(KEY_HE, PersistentDataType.STRING)); }

    /** Tính cảnh giới & tầng theo khoảng cách tới tâm thế giới (càng gần càng cao, có giới hạn cap trong config). */
    int[] tinhTuViTheoViTri(Location l) {
        double tx = pl.getConfig().getDouble("yeu-thu.tam-x", 0.0);
        double tz = pl.getConfig().getDouble("yeu-thu.tam-z", 0.0);
        double dist = Math.hypot(l.getX() - tx, l.getZ() - tz);
        int cg, t;
        if (dist < 1200) { cg = 5; t = 1 + rng.nextInt(9); }       // Hóa Thần Lão Yêu Tổ
        else if (dist < 3500) { cg = 4; t = 1 + rng.nextInt(9); }  // Nguyên Anh
        else if (dist < 8000) { cg = 3; t = 1 + rng.nextInt(9); }  // Kim Đan
        else if (dist < 15000) { cg = 2; t = 1 + rng.nextInt(9); } // Trúc Cơ
        else { cg = 1; t = 1 + rng.nextInt(9); }                   // Luyện Khí

        int maxCg = Math.max(1, Math.min(5, pl.getConfig().getInt("yeu-thu.max-canh-gioi", 1)));
        int maxTang = Math.max(1, Math.min(9, pl.getConfig().getInt("yeu-thu.max-tang", 9)));
        if (cg > maxCg) {
            cg = maxCg;
            t = Math.min(maxTang, Math.max(1, rng.nextInt(maxTang) + 1));
        } else if (cg == maxCg && t > maxTang) {
            t = maxTang;
        }
        return new int[]{cg, t};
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

        // Nhân chỉ số HP và Sát thương theo cảnh giới + tầng
        double hpMul = switch (cg) {
            case 1 -> 1.0 + 0.14 * tang;
            case 2 -> 3.0 + 0.35 * tang;
            case 3 -> 12.0 + 1.2 * tang;
            case 4 -> 32.0 + 3.0 * tang;
            default -> 70.0 + 6.0 * tang;
        };
        double dmgMul = switch (cg) {
            case 1 -> 1.0 + 0.08 * tang;
            case 2 -> 2.0 + 0.20 * tang;
            case 3 -> 5.0 + 0.45 * tang;
            case 4 -> 10.0 + 0.90 * tang;
            default -> 18.0 + 1.60 * tang;
        };
        if (attrHp != null) {
            AttributeInstance inst = e.getAttribute(attrHp);
            if (inst != null) {
                double newHp = Math.min(2048.0, Math.max(8.0, inst.getBaseValue() * hpMul));
                inst.setBaseValue(newHp);
                e.setHealth(newHp);
            }
        }
        if (attrDmg != null) {
            AttributeInstance inst = e.getAttribute(attrDmg);
            if (inst != null) {
                inst.setBaseValue(Math.min(200.0, inst.getBaseValue() * dmgMul));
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
        int[] tv = tinhTuViTheoViTri(mob.getLocation());
        ganYeuThu(mob, tv[0], tv[1], null, null, null);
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
                    n.linhLuc = Math.max(0, n.linhLuc - hv.rutLinhLuc);
                }
                p.damage(hv.satThuong);
                p.setFireTicks(40);
                pl.thanhNho(p, "&c&l🔥 Trúng Hỏa Vực! &7-" + T.so(hv.satThuong) + " HP | -" + T.so(hv.rutLinhLuc) + " LL/s");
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
                    double dmg = 10.0 + cg * 8.0;
                    p.damage(dmg);
                } else if (he == He.HOA && !hoaVuc.containsKey(m.getUniqueId())) {
                    // Hệ Hỏa: Biển Lửa / Hỏa Vực lan từng tầng lên tới 20 block (không đốt phá block)
                    skillCd.put(m.getUniqueId(), now + 15_000L);
                    int maxR = Math.min(20, cg == 1 ? 8 + tang(m) : 14 + cg * 2);
                    double dmg = 1.5 + cg * 1.5 + tang(m) * 0.2;
                    double drain = 4.0 + cg * 4.0 + tang(m) * 0.6;
                    hoaVuc.put(m.getUniqueId(), new HoaVucState(m.getUniqueId(), m.getWorld().getName(), m.getLocation(), maxR, dmg, drain));
                    p.getWorld().playSound(m.getLocation(), "entity.blaze.shoot", 1.1f, 0.6f);
                    T.gui(p, "&c&l🔥 " + m.getCustomName() + " &c&lmở ra BIỂN LỬA (Hỏa Vực " + maxR + " block)!");
                }
            }
        }

        // 3. Tự động spawn thêm Yêu Thú gần người chơi mỗi 18s (để người chơi thực sự gặp yêu thú!)
        if (demGiay % 18 == 0 && pl.getConfig().getBoolean("yeu-thu.tu-dong-spawn", true)) {
            tuDongSpawn();
        }
    }

    private void tuDongSpawn() {
        EntityType[] pool = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER, EntityType.BLAZE, EntityType.WOLF};
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR || p.isDead()) continue;
            if (pl.khongGian != null && pl.khongGian.trongVungBaoVe(p.getLocation())) continue;
            World w = p.getWorld();
            long nearbyCount = w.getNearbyEntities(p.getLocation(), 40, 20, 40).stream().filter(this::laYeuThu).count();
            if (nearbyCount >= pl.getConfig().getInt("yeu-thu.gioi-han-quanh-nguoi", 5)) continue;

            double ang = rng.nextDouble() * Math.PI * 2;
            double dist = 14 + rng.nextDouble() * 14;
            int x = (int) Math.floor(p.getLocation().getX() + Math.cos(ang) * dist);
            int z = (int) Math.floor(p.getLocation().getZ() + Math.sin(ang) * dist);
            int y = w.getHighestBlockYAt(x, z) + 1;
            if (y <= w.getMinHeight() + 2 || w.getBlockAt(x, y - 1, z).getType() == Material.LAVA) continue;
            Location loc = new Location(w, x + 0.5, y, z + 0.5);
            if (pl.khongGian != null && pl.khongGian.trongVungBaoVe(loc)) continue;

            EntityType type = pool[rng.nextInt(pool.length)];
            Entity ent = w.spawnEntity(loc, type);
            if (ent instanceof LivingEntity le && !laYeuThu(le)) {
                int[] tv = tinhTuViTheoViTri(loc);
                ganYeuThu(le, tv[0], tv[1], null, null, null);
            }
        }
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
            }
            case "TRUNG_KY" -> {
                roi(loc, VatPham.LINH_BI, 28.0, 1);
                roi(loc, VatPham.YEU_DAN_SO, 22.0, 1);
                roi(loc, VatPham.TINH_THIET, 18.0, 1);
                roi(loc, VatPham.MOC_LINH, 12.0, 1);
            }
            case "HAU_KY" -> {
                roi(loc, VatPham.YEU_DAN_SO, 35.0, 1);
                roi(loc, VatPham.TINH_THIET, 25.0, 1);
                roi(loc, VatPham.HUYEN_NGOC, 16.0, 1);
                roi(loc, VatPham.PHU_NANG_CAP, 10.0, 1);
            }
            case "BOSS" -> {
                roi(loc, VatPham.YEU_DAN_SO, 70.0, 2);
                roi(loc, VatPham.HUYEN_NGOC, 45.0, 1);
                roi(loc, VatPham.HON_THACH, 30.0, 1);
                roi(loc, VatPham.PHU_BAO_HO, 12.0, 1);
            }
        }
        // Yêu thú hệ Hỏa có cơ hội rơi thêm Hỏa Linh Ngọc
        if (he(mob) == He.HOA) roi(loc, VatPham.NGOC_HOA, 4.0, 1);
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
                int maxCg = pl.getConfig().getInt("yeu-thu.max-canh-gioi", 1);
                int maxT = pl.getConfig().getInt("yeu-thu.max-tang", 9);
                T.gui(s, "&b&l✦ HỆ THỐNG YÊU THÚ ✦");
                T.gui(s, "&7- Giới hạn hiện tại: " + tenCanhGioi(maxCg) + " T." + maxT);
                T.gui(s, "&7- Đang bật: " + (pl.getConfig().getBoolean("yeu-thu.bat", true) ? "&aCó" : "&cKhông"));
                T.gui(s, "&7- Hỏa vực đang hoạt động: &f" + hoaVuc.size());
                if (s instanceof Player p) {
                    double tx = pl.getConfig().getDouble("yeu-thu.tam-x", 0.0);
                    double tz = pl.getConfig().getDouble("yeu-thu.tam-z", 0.0);
                    double dist = Math.hypot(p.getLocation().getX() - tx, p.getLocation().getZ() - tz);
                    T.gui(s, "&7- Khoảng cách tới tâm thế giới: &e" + T.so(dist) + " block");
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
            default -> T.gui(s, "&cDùng: &f/ttop yeuthu <info|cap|spawn|set>");
        }
    }
}
