package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Hệ thống Pháp Khí Luyện Khí kỳ (v1.14.0):
 * - Các loại: Kiếm, Trùy, Ấn, Rìu, Hộ Thân Thuẫn, Lôi Lệnh (+ biến thể phong phú).
 * - Cơ chế Nhận Chủ (Shift + Chuột phải để nhỏ máu nhận chủ).
 * - Kỹ năng đặc trưng: Phóng, Trấn Áp, Bay Lên, Bảo Hộ, Thiên Lôi Trảm (Lôi Lệnh).
 * - Hộ Thân Thuẫn trang bị trong /phapkhi: bay lượn xung quanh, chịu sát thương theo %,
 *   mất độ bền khi đỡ đòn, có khả năng hư hại và vỡ nát!
 */
final class PhapKhi {
    enum KyNangLoai {
        PHONG("Phóng", "&b"),
        TRAN_AP("Trấn Áp", "&6"),
        BAY_LEN("Bay Lên", "&a"),
        BAO_HO("Bảo Hộ", "&e"),
        LOI_LENH("Thiên Lôi Trảm", "&d");
        final String ten, mau;
        KyNangLoai(String ten, String mau) { this.ten = ten; this.mau = mau; }
    }

    enum Loai {
        THANH_PHONG_KIEM(Material.IRON_SWORD, "Thanh Phong Kiếm", KyNangLoai.PHONG, 14, 18, 120, 0,
                "Phóng phi kiếm xoay xuyên mục tiêu rồi bay về", VatPham.TINH_THIET, 4, 20),
        LUU_QUANG_KIEM(Material.GOLDEN_SWORD, "Lưu Quang Kiếm", KyNangLoai.BAY_LEN, 8, 22, 100, 0,
                "Thôi động kiếm quang bay vọt lên không trung", VatPham.TINH_THIET, 5, 30),
        PHA_QUAN_TRUY(Material.IRON_SHOVEL, "Phá Quân Trùy", KyNangLoai.PHONG, 18, 24, 130, 0,
                "Phóng nặng nề trùy ảnh chấn địa đẩy lùi kẻ thù", VatPham.TINH_THIET, 6, 30),
        LOI_VAN_TRUY(Material.GOLDEN_SHOVEL, "Lôi Văn Trùy", KyNangLoai.TRAN_AP, 20, 30, 140, 0,
                "Trùy mang lôi văn nện xuống tạo xung kích lôi điện", VatPham.TINH_THIET, 6, 45),
        TRAN_NHAC_AN(Material.BRICK, "Trấn Nhạc Ấn", KyNangLoai.TRAN_AP, 22, 28, 150, 0,
                "Hóa lớn ấn chương từ trên trời trấn áp mục tiêu", VatPham.HON_THACH, 1, 40),
        HUYEN_THIET_AN(Material.NETHER_BRICK, "Huyền Thiết Ấn", KyNangLoai.TRAN_AP, 26, 34, 160, 0,
                "Huyền thiết trọng ấn áp chế khiến địch khó nhúc nhích", VatPham.TINH_THIET, 7, 50),
        KHAI_SON_RIU(Material.IRON_AXE, "Khai Sơn Rìu", KyNangLoai.PHONG, 20, 26, 135, 0,
                "Chém văng lưỡi rìu bán nguyệt phá hộ thể đối thủ", VatPham.TINH_THIET, 6, 35),
        HUYET_ANH_RIU(Material.DIAMOND_AXE, "Huyết Ảnh Rìu", KyNangLoai.BAO_HO, 18, 30, 150, 0,
                "Huyết quang hộ thân, phản chấn kẻ địch áp sát", VatPham.LINH_BI, 5, 55),
        HO_THAN_THUAN(Material.SHIELD, "Hộ Thân Thuẫn", KyNangLoai.BAO_HO, 0, 0, 100, 35,
                "Trang bị tại /phapkhi: bay quanh thân chịu 35% ST, có độ bền & vỡ nát", VatPham.TINH_THIET, 5, 40),
        HUYEN_QUANG_THUAN(Material.SHIELD, "Huyền Quang Thuẫn", KyNangLoai.BAO_HO, 0, 0, 180, 50,
                "Trang bị tại /phapkhi: bay quanh thân chịu 50% ST, bền hơn", VatPham.HUYEN_NGOC, 2, 80),
        LOI_LENH(Material.BLAZE_ROD, "Lôi Lệnh", KyNangLoai.LOI_LENH, 24, 32, 120, 0,
                "Đánh dấu kẻ thù & liên tục giáng Thiên Lôi tới khi địch chết hoặc cạn linh lực!", VatPham.HUYEN_NGOC, 3, 120);

        final Material mat;
        final String ten, moTa;
        final KyNangLoai kyNang;
        final double gocSt;
        final int linhLuc, doBenMax, giamThuongPct;
        final VatPham nguyenLieu;
        final int slNguyenLieu;
        final long giaLt;

        Loai(Material mat, String ten, KyNangLoai kyNang, double gocSt, int linhLuc, int doBenMax, int giamThuongPct,
             String moTa, VatPham nguyenLieu, int slNguyenLieu, long giaLt) {
            this.mat = mat;
            this.ten = ten;
            this.kyNang = kyNang;
            this.gocSt = gocSt;
            this.linhLuc = linhLuc;
            this.doBenMax = doBenMax;
            this.giamThuongPct = giamThuongPct;
            this.moTa = moTa;
            this.nguyenLieu = nguyenLieu;
            this.slNguyenLieu = slNguyenLieu;
            this.giaLt = giaLt;
        }

        boolean laThuan() { return this == HO_THAN_THUAN || this == HUYEN_QUANG_THUAN; }
    }

    static NamespacedKey K_LOAI, K_BEN, K_BEN_MAX, K_CHU_ID, K_CHU_TEN;

    static final class PhienLoiLenh {
        final UUID chuId;
        final UUID mucTieuId;
        long lanDanhCuoi;
        PhienLoiLenh(UUID chuId, UUID mucTieuId) {
            this.chuId = chuId;
            this.mucTieuId = mucTieuId;
        }
    }

    private final TuTienPlugin pl;
    private final Map<UUID, PhienLoiLenh> phienLoi = new HashMap<>();
    private final Map<UUID, ItemDisplay> thuAnHien = new HashMap<>();
    private BukkitTask taskTick;
    private int tickDem = 0;

    PhapKhi(TuTienPlugin pl) {
        this.pl = pl;
        K_LOAI = new NamespacedKey(pl, "tt_pk_loai");
        K_BEN = new NamespacedKey(pl, "tt_pk_ben");
        K_BEN_MAX = new NamespacedKey(pl, "tt_pk_ben_max");
        K_CHU_ID = new NamespacedKey(pl, "tt_pk_chu_id");
        K_CHU_TEN = new NamespacedKey(pl, "tt_pk_chu_ten");
        taskTick = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 2L, 2L);
    }

    static Loai docLoai(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(K_LOAI, PersistentDataType.STRING);
        if (s == null) return null;
        try { return Loai.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    static boolean laPhapKhi(ItemStack it) { return docLoai(it) != null; }

    static int docBen(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        return it.getItemMeta().getPersistentDataContainer().getOrDefault(K_BEN, PersistentDataType.INTEGER, 0);
    }

    static int docBenMax(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return 0;
        return it.getItemMeta().getPersistentDataContainer().getOrDefault(K_BEN_MAX, PersistentDataType.INTEGER, 100);
    }

    static String docChuId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(K_CHU_ID, PersistentDataType.STRING);
    }

    static String docChuTen(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(K_CHU_TEN, PersistentDataType.STRING);
    }

    static ItemStack tao(Loai l) {
        return tao(l, l.doBenMax, null, null);
    }

    static ItemStack tao(Loai l, int ben, String chuId, String chuTen) {
        ItemStack it = new ItemStack(l.mat);
        capNhatMeta(it, l, Math.max(0, Math.min(l.doBenMax, ben)), chuId, chuTen);
        return it;
    }

    private static void capNhatMeta(ItemStack it, Loai l, int ben, String chuId, String chuTen) {
        ItemMeta m = it.getItemMeta();
        if (m == null) return;
        m.setDisplayName(T.c("&e&l" + l.ten));
        List<String> lore = new ArrayList<>();
        lore.add("&8✦ Pháp Khí Luyện Khí Kỳ");
        lore.add("&7Kỹ năng: " + l.kyNang.mau + l.kyNang.ten);
        lore.add("&7" + l.moTa);
        lore.add("");
        if (l.gocSt > 0) lore.add("&c⚔ Uy lực: &f" + T.so(l.gocSt));
        if (l.giamThuongPct > 0) lore.add("&9🛡 Chịu sát thương: &f" + l.giamThuongPct + "%");
        if (l.linhLuc > 0) lore.add("&b✧ Tiêu hao: &f" + l.linhLuc + " linh lực");
        lore.add("&7Độ bền: &f" + ben + "/" + l.doBenMax);
        lore.add("");
        if (chuId != null && !chuId.isEmpty()) {
            lore.add("&a✦ Chủ nhân: &f" + (chuTen == null ? "Đã nhận chủ" : chuTen));
            lore.add("&eChuột phải: &7Thôi động kỹ năng");
        } else {
            lore.add("&c⚠ Chưa nhận chủ!");
            lore.add("&eShift + Chuột phải: &7Nhỏ máu nhận chủ");
        }
        m.setLore(lore.stream().map(T::c).toList());
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) m.addEnchant(glow, 1, true);
        PersistentDataContainer d = m.getPersistentDataContainer();
        d.set(K_LOAI, PersistentDataType.STRING, l.name());
        d.set(K_BEN, PersistentDataType.INTEGER, ben);
        d.set(K_BEN_MAX, PersistentDataType.INTEGER, l.doBenMax);
        if (chuId != null && !chuId.isEmpty()) {
            d.set(K_CHU_ID, PersistentDataType.STRING, chuId);
            d.set(K_CHU_TEN, PersistentDataType.STRING, chuTen == null ? "" : chuTen);
        }
        it.setItemMeta(m);
    }

    /** Xử lý khi người chơi tương tác (Chuột phải / Shift+Chuột phải) với Pháp Khí. */
    boolean suDung(Player p, ItemStack it) {
        Loai l = docLoai(it);
        if (l == null) return false;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || p.isDead()) return true;

        String chuId = docChuId(it);
        String chuTen = docChuTen(it);

        // Chưa nhận chủ -> Shift + Chuột phải để nhỏ máu nhận chủ
        if (chuId == null || chuId.isEmpty()) {
            if (p.isSneaking()) {
                int ben = docBen(it);
                capNhatMeta(it, l, ben <= 0 ? l.doBenMax : ben, p.getUniqueId().toString(), p.getName());
                HieuUng.vongXoan(p.getLocation().add(0, 1.0, 0), "DAMAGE_INDICATOR", 1.2, 20, 1.0);
                p.getWorld().playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.4f);
                T.gui(p, "&a&l✦ NHẬN CHỦ THÀNH CÔNG! &f" + l.ten + " &ađã kết huyết khế với ngươi!");
            } else {
                T.gui(p, "&ePháp khí chưa nhận chủ! Hãy &fShift + Chuột phải &eđể nhỏ máu nhận chủ.");
            }
            return true;
        }

        // Đã có chủ nhưng không phải người cầm
        if (!chuId.equals(p.getUniqueId().toString())) {
            T.gui(p, "&cPháp khí này đã nhận chủ (&f" + chuTen + "&c), ngươi không thể thôi động!");
            return true;
        }

        // Lôi Lệnh: Shift+chuột phải để tắt đánh dấu
        if (l == Loai.LOI_LENH && p.isSneaking() && phienLoi.containsKey(p.getUniqueId())) {
            phienLoi.remove(p.getUniqueId());
            T.gui(p, "&eĐã thu hồi &dLôi Lệnh&e.");
            return true;
        }

        if (l.laThuan()) {
            menuTrangBi(p);
            return true;
        }

        if (pl.khongGian.trongVungBaoVe(p.getLocation())) {
            T.gui(p, "&cChủ Thành cấm động thủ!");
            return true;
        }

        int ben = docBen(it);
        if (ben <= 0) {
            T.gui(p, "&cPháp khí đã hư hại nặng! Hãy sửa tại &f/phapkhi &choặc &f/luyenkhi&c.");
            return true;
        }

        if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < l.linhLuc) {
            pl.thanhNho(p, "&cThiếu linh lực cho " + l.ten + ": " + T.so(n.linhLuc) + "/" + l.linhLuc);
            return true;
        }
        if (p.getGameMode() != GameMode.CREATIVE) {
            n.linhLuc = Math.max(0, n.linhLuc - l.linhLuc);
        }

        double luc = l.gocSt * (1.0 + n.canhGioi * 0.45 + n.tang * 0.08);
        switch (l.kyNang) {
            case PHONG -> kichHoatPhong(p, l, luc);
            case TRAN_AP -> kichHoatTranAp(p, l, luc);
            case BAY_LEN -> kichHoatBayLen(p, l);
            case BAO_HO -> kichHoatBaoHo(p, n, l);
            case LOI_LENH -> kichHoatLoiLenh(p);
        }

        // Trừ nhẹ 1 độ bền mỗi lần thi triển
        if (p.getGameMode() != GameMode.CREATIVE && l != Loai.LOI_LENH) {
            capNhatMeta(it, l, Math.max(0, ben - 1), chuId, chuTen);
        }
        return true;
    }

    /** Animation PHÓNG: ItemDisplay bay thẳng tới kẻ thù rồi biến mất với hạt chém. */
    private void kichHoatPhong(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        w.playSound(mat, "item.trident.throw", 1.0f, 1.3f);

        ItemDisplay disp;
        try {
            disp = w.spawn(mat.clone().add(huong.clone().multiply(1.0)), ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(l.mat));
                d.setBillboard(Display.Billboard.FIXED);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.4f, 1.4f, 1.4f), new Quaternionf()));
            });
        } catch (RuntimeException | LinkageError e) {
            disp = null;
        }
        ItemDisplay fDisp = disp;
        Set<UUID> daTrung = new HashSet<>();
        new BukkitRunnable() {
            double di = 1.0;
            @Override public void run() {
                di += 1.6;
                Location cur = mat.clone().add(huong.clone().multiply(di));
                if (fDisp != null && fDisp.isValid()) {
                    fDisp.teleport(cur);
                    fDisp.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) (di * 0.9f)), new Vector3f(1.4f, 1.4f, 1.4f), new Quaternionf()));
                }
                HieuUng.hat(cur, "END_ROD", 2, 0.1, 0.1, 0.1, 0.01);
                for (Entity e : w.getNearbyEntities(cur, 1.6, 1.6, 1.6)) {
                    if (pl.thiTrien.trung(p, e) && e instanceof LivingEntity le && daTrung.add(le.getUniqueId())) {
                        pl.thiTrien.danh(p, le, luc);
                        HieuUng.hat(cur, "SWEEP_ATTACK", 2, 0.2, 0.2, 0.2, 0);
                        w.playSound(cur, "item.trident.hit", 0.9f, 1.2f);
                    }
                }
                if (di >= 22.0 || cur.getBlock().getType().isSolid()) {
                    if (fDisp != null) fDisp.remove();
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&b✦ " + l.ten + " — PHÓNG!");
    }

    /** Animation TRẤN ÁP: Ấn/Trùy phóng to từ trên trời rơi sầm xuống mục tiêu. */
    private void kichHoatTranAp(Player p, Loai l, double luc) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        World w = p.getWorld();
        RayTraceResult r = w.rayTrace(mat, huong, 24.0, FluidCollisionMode.NEVER, true, 1.0, e -> pl.thiTrien.trung(p, e));
        Location dich = r == null ? mat.clone().add(huong.clone().multiply(18.0)) : r.getHitPosition().toLocation(w);
        Location tren = dich.clone().add(0, 10.0, 0);

        ItemDisplay disp;
        try {
            disp = w.spawn(tren, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(new ItemStack(l.mat));
                d.setBillboard(Display.Billboard.FIXED);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(1);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(3.2f, 3.2f, 3.2f), new Quaternionf()));
            });
        } catch (RuntimeException | LinkageError e) {
            disp = null;
        }
        ItemDisplay fDisp = disp;
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() {
                t++;
                double k = Math.min(1.0, t / 10.0);
                Location cur = tren.clone().add(0, -10.0 * k * k, 0);
                if (fDisp != null && fDisp.isValid()) fDisp.teleport(cur);
                HieuUng.hat(cur, "CRIT", 3, 0.5, 0.3, 0.5, 0.02);
                if (t >= 10) {
                    if (fDisp != null) fDisp.remove();
                    HieuUng.vongXoan(dich, "EXPLOSION_LARGE", 3.5, 28, 0.3);
                    w.playSound(dich, "block.anvil.land", 1.1f, 0.6f);
                    for (LivingEntity e : pl.thiTrien.quanh(p, dich, 5.0, null)) {
                        pl.thiTrien.danh(p, e, luc);
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 80, 3, false, true, true));
                        e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 1, false, true, true));
                    }
                    cancel();
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
        pl.thanhNho(p, "&6✦ " + l.ten + " — TRẤN ÁP!");
    }

    /** Animation BAY LÊN: vọt lên trời kèm gió xoáy + chậm rơi an toàn. */
    private void kichHoatBayLen(Player p, Loai l) {
        p.setVelocity(p.getLocation().getDirection().multiply(0.6).setY(1.35));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 120, 0, false, false, false));
        HieuUng.vongXoan(p.getLocation(), "CLOUD", 2.0, 24, 1.5);
        p.getWorld().playSound(p.getLocation(), "entity.ender_dragon.flap", 0.9f, 1.5f);
        pl.thanhNho(p, "&a✦ " + l.ten + " — BAY LÊN!");
    }

    /** Animation BẢO HỘ: vòng sáng hộ thể giảm sát thương tạm thời. */
    private void kichHoatBaoHo(Player p, NguoiChoi n, Loai l) {
        long now = System.currentTimeMillis();
        n.hoTheDen = Math.max(n.hoTheDen, now + 8000L);
        n.hoTheGiam = Math.max(n.hoTheGiam, 0.45);
        HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.8, 28, 2.0);
        p.getWorld().playSound(p.getLocation(), "block.beacon.activate", 0.9f, 1.6f);
        pl.thanhNho(p, "&e✦ " + l.ten + " — BẢO HỘ! (Giảm 45% ST trong 8s)");
    }

    /** LÔI LỆNH: Đánh dấu trực tiếp kẻ thù và gọi Thiên Lôi bổ đến chết hoặc cạn sạch linh lực! */
    private void kichHoatLoiLenh(Player p) {
        Location mat = p.getEyeLocation();
        Vector huong = mat.getDirection().normalize();
        RayTraceResult r = p.getWorld().rayTrace(mat, huong, 55.0, FluidCollisionMode.NEVER, true, 1.5, e -> pl.thiTrien.trung(p, e));
        if (r == null || !(r.getHitEntity() instanceof LivingEntity target)) {
            T.gui(p, "&cHãy nhìn thẳng vào kẻ thù để đánh dấu bằng &dLôi Lệnh&c!");
            return;
        }
        phienLoi.put(p.getUniqueId(), new PhienLoiLenh(p.getUniqueId(), target.getUniqueId()));
        String ten = target instanceof Player q ? q.getName() : (target.getCustomName() != null ? target.getCustomName() : target.getType().name());
        HieuUng.vongXoan(target.getLocation(), "ELECTRIC_SPARK", 2.2, 28, 2.5);
        p.getWorld().playSound(target.getLocation(), "entity.lightning_bolt.thunder", 1.0f, 1.2f);
        T.gui(p, "&d&l✦ LÔI LỆNH KHÓA MỤC TIÊU: &f" + ten + " &7| Thiên lôi sẽ bổ liên tục tới khi địch chết hoặc cạn linh lực! &8(Shift+Chuột phải để dừng)");
    }

    /** Chịu sát thương hộ thân từ Hộ Thân Thuẫn đang trang bị trong /phapkhi. */
    double xuLyHoThanThuan(Player p, NguoiChoi n, double dmg) {
        if (p == null || n == null || dmg <= 0 || n.thuanLoai == null || n.thuanBen <= 0) return dmg;
        Loai l;
        try { l = Loai.valueOf(n.thuanLoai); } catch (IllegalArgumentException e) { return dmg; }
        if (!l.laThuan()) return dmg;
        double giam = dmg * (l.giamThuongPct / 100.0);
        int matBen = Math.max(1, (int) Math.ceil(giam / 6.0));
        n.thuanBen = Math.max(0, n.thuanBen - matBen);
        HieuUng.hat(p.getLocation().add(0, 1.1, 0), "ELECTRIC_SPARK", 6, 0.4, 0.4, 0.4, 0.05);
        if (n.thuanBen <= 0) {
            n.thuanLoai = null;
            n.thuanBen = 0;
            n.thuanBenMax = 0;
            xoaThuanHien(p.getUniqueId());
            p.getWorld().playSound(p.getLocation(), "entity.item.break", 1.2f, 0.7f);
            T.gui(p, "&4&l⚠ HỘ THÂN THUẪN ĐÃ VỠ NÁT! &7Hãy trang bị thuẫn mới tại &f/phapkhi&7!");
            pl.kho.luu(n);
        } else if (n.thuanBen <= n.thuanBenMax * 0.2) {
            pl.thanhNho(p, "&c⚠ " + l.ten + " sắp vỡ nát! (" + n.thuanBen + "/" + n.thuanBenMax + ")");
        }
        return Math.max(0.0, dmg - giam);
    }

    /** Vòng lặp: xoay Hộ Thân Thuẫn quanh người chơi + giáng Thiên Lôi của Lôi Lệnh. */
    private void tick() {
        tickDem++;
        long now = System.currentTimeMillis();

        // 1. Hộ Thân Thuẫn bay xoay quanh người chơi
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            NguoiChoi n = pl.kho.lay(id);
            if (n == null || p.isDead() || n.thuanLoai == null || n.thuanBen <= 0) {
                xoaThuanHien(id);
                continue;
            }
            Loai l;
            try { l = Loai.valueOf(n.thuanLoai); } catch (IllegalArgumentException e) { xoaThuanHien(id); continue; }
            double goc = tickDem * 0.14;
            Location orbit = p.getLocation().add(Math.cos(goc) * 1.45, 1.05 + Math.sin(goc * 2.0) * 0.12, Math.sin(goc) * 1.45);
            ItemDisplay d = thuAnHien.get(id);
            if (d == null || !d.isValid() || !d.getWorld().equals(p.getWorld())) {
                xoaThuanHien(id);
                try {
                    d = p.getWorld().spawn(orbit, ItemDisplay.class, x -> {
                        x.setPersistent(false);
                        x.setItemStack(new ItemStack(l.mat));
                        x.setBillboard(Display.Billboard.FIXED);
                        x.setBrightness(new Display.Brightness(15, 15));
                        x.setTeleportDuration(2);
                        x.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.95f, 0.95f, 0.95f), new Quaternionf()));
                    });
                    thuAnHien.put(id, d);
                } catch (RuntimeException | LinkageError ignored) {}
            } else {
                d.teleport(orbit);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) (-goc + Math.PI / 2)), new Vector3f(0.95f, 0.95f, 0.95f), new Quaternionf()));
            }
        }

        // 2. Thiên Lôi của Lôi Lệnh bổ mỗi 0.8s (16 tick -> ~8 lần gọi tick)
        for (Map.Entry<UUID, PhienLoiLenh> en : new ArrayList<>(phienLoi.entrySet())) {
            PhienLoiLenh ph = en.getValue();
            if (now - ph.lanDanhCuoi < 800L) continue;
            Player p = Bukkit.getPlayer(ph.chuId);
            NguoiChoi n = p == null ? null : pl.kho.lay(p.getUniqueId());
            Entity targetE = Bukkit.getEntity(ph.mucTieuId);
            if (p == null || !p.isOnline() || n == null || p.isDead()
                    || !(targetE instanceof LivingEntity target) || !target.isValid() || target.isDead()
                    || !target.getWorld().equals(p.getWorld())) {
                phienLoi.remove(en.getKey());
                if (p != null && p.isOnline()) pl.thanhNho(p, "&d✦ Lôi Lệnh đã kết thúc (mục tiêu đã tiêu diệt / thoát).");
                continue;
            }
            double drain = Math.max(18.0, pl.luat.chiSoTong(p, n).linhLuc() * 0.08);
            if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < drain) {
                n.linhLuc = 0;
                phienLoi.remove(en.getKey());
                T.gui(p, "&cLinh lực đã cạn sạch! &dLôi Lệnh &cdừng giáng thiên lôi.");
                continue;
            }
            if (p.getGameMode() != GameMode.CREATIVE) {
                n.linhLuc = Math.max(0, n.linhLuc - drain);
            }
            ph.lanDanhCuoi = now;
            Location loc = target.getLocation();
            loc.getWorld().strikeLightningEffect(loc);
            HieuUng.vongXoan(loc, "ELECTRIC_SPARK", 1.8, 16, 1.0);
            double dmg = Loai.LOI_LENH.gocSt * (1.0 + n.canhGioi * 0.55 + n.tang * 0.12);
            pl.thiTrien.danh(p, target, dmg);
            pl.thanhNho(p, "&d&l⚡ THIÊN LÔI BỔ! &7(-" + T.so(drain) + " LL)");
        }
    }

    private void xoaThuanHien(UUID id) {
        ItemDisplay d = thuAnHien.remove(id);
        if (d != null) d.remove();
    }

    void tatHet() {
        if (taskTick != null) { taskTick.cancel(); taskTick = null; }
        for (ItemDisplay d : thuAnHien.values()) d.remove();
        thuAnHien.clear();
        phienLoi.clear();
    }

    /** Menu trang bị Pháp Khí (Hộ Thân Thuẫn, v.v.) - /phapkhi */
    void menuTrangBi(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        Menu m = new Menu("&8Trang Bị Pháp Khí (/phapkhi)", 3);
        if (n.thuanLoai != null && n.thuanBen > 0) {
            Loai l = Loai.valueOf(n.thuanLoai);
            m.dat(13, Menu.o(l.mat, "&e&lĐang trang bị: " + l.ten,
                    "&7Chịu sát thương: &a" + l.giamThuongPct + "%",
                    "&7Độ bền: &f" + n.thuanBen + "/" + n.thuanBenMax,
                    "&eChuột trái: &7Tháo về túi",
                    "&bChuột phải: &7Sửa chữa (20 LT)"), c -> {
                if (c.isRightClick()) {
                    if (n.thuanBen >= n.thuanBenMax) { T.gui(p, "&eThuẫn đang nguyên vẹn!"); return; }
                    if (!pl.truTien(p, n, 20, "LINH_THACH")) return;
                    n.thuanBen = n.thuanBenMax;
                    pl.kho.luu(n);
                    T.gui(p, "&aĐã sửa chữa " + l.ten + " về đầy độ bền!");
                    menuTrangBi(p);
                } else {
                    pl.cho(p, tao(l, n.thuanBen, p.getUniqueId().toString(), p.getName()));
                    n.thuanLoai = null; n.thuanBen = 0; n.thuanBenMax = 0;
                    xoaThuanHien(p.getUniqueId());
                    pl.kho.luu(n);
                    T.gui(p, "&eĐã tháo " + l.ten + " về túi.");
                    menuTrangBi(p);
                }
            });
        } else {
            m.dat(13, Menu.o(Material.GRAY_STAINED_GLASS_PANE, "&7Ô Hộ Thân Thuẫn (Trống)",
                    "&7Cầm Hộ Thân Thuẫn trên tay chính rồi bấm vào đây để trang bị!"));
            m.dat(15, Menu.o(Material.SHIELD, "&a&lTrang Bị Thuẫn Đang Cầm",
                    "&7Tự động đưa thuẫn trên tay chính vào ô hộ thân"), c -> {
                ItemStack tay = p.getInventory().getItemInMainHand();
                Loai l = docLoai(tay);
                if (l == null || !l.laThuan()) { T.gui(p, "&cHãy cầm &fHộ Thân Thuẫn &ctrên tay chính!"); return; }
                String chu = docChuId(tay);
                if (chu != null && !chu.isEmpty() && !chu.equals(p.getUniqueId().toString())) {
                    T.gui(p, "&cThuẫn này đã nhận chủ người khác!");
                    return;
                }
                int ben = docBen(tay);
                n.thuanLoai = l.name();
                n.thuanBen = ben <= 0 ? l.doBenMax : ben;
                n.thuanBenMax = l.doBenMax;
                p.getInventory().setItemInMainHand(null);
                pl.kho.luu(n);
                T.gui(p, "&a&l✦ Đã trang bị " + l.ten + " bay hộ thân! (" + n.thuanBen + "/" + n.thuanBenMax + ")");
                menuTrangBi(p);
            });
        }
        m.dat(11, Menu.o(Material.ANVIL, "&6&lLò Luyện Khí (/luyenkhi)", "&7Rèn pháp khí Luyện Khí & nhận chủ"), c -> pl.luyenKhiMenu.mo(p));
        m.dat(22, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 3);
        p.openInventory(m.getInventory());
    }
}
