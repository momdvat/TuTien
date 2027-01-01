package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.block.*;
import org.bukkit.block.data.Ageable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import java.util.*;

final class SuKien implements Listener {
    private static final Set<Material> CAY = EnumSet.of(Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS, Material.NETHER_WART, Material.COCOA);
    private static final Set<Material> DAT = EnumSet.of(Material.DIRT, Material.GRASS_BLOCK, Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.CLAY, Material.SOUL_SAND, Material.SOUL_SOIL, Material.PODZOL, Material.MYCELIUM, Material.COARSE_DIRT, Material.MUD);
    private static final Set<Material> DA = EnumSet.of(Material.STONE, Material.DEEPSLATE, Material.GRANITE, Material.DIORITE, Material.ANDESITE, Material.TUFF, Material.NETHERRACK, Material.BASALT, Material.BLACKSTONE, Material.END_STONE, Material.SANDSTONE, Material.CALCITE);
    private final TuTienPlugin pl; private final NamespacedKey datKhoa; private final Map<Location, UUID> loPha = new HashMap<>();
    SuKien(TuTienPlugin pl) { this.pl = pl; datKhoa = new NamespacedKey(pl, "da_dat"); }

    // ---------- vào ra ----------
    @EventHandler(priority = EventPriority.LOWEST) public void vao(PlayerJoinEvent e) { pl.vao(e.getPlayer()); }
    @EventHandler public void ra(PlayerQuitEvent e) { pl.ra(e.getPlayer()); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void tichCoc(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        NguoiChoi tc = pl.kho.lay(p.getUniqueId()); if (Luat.laTichCoc(tc) || tc != null && tc.coBuff("TICH_COC")) {
            e.setCancelled(true);
            p.setFoodLevel(20);
            p.setSaturation(20f);
            p.setExhaustion(0f);
        }
    }
    @EventHandler public void hoiSinh(PlayerRespawnEvent e) {
        Bukkit.getScheduler().runTask(pl, () -> {
            Player p = e.getPlayer();
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n != null && p.isOnline()) { pl.apDung(p, n); p.setHealth(pl.mauToiDa(p)); }
        });
    }

    // ---------- bảo vệ Chủ Thành Triều Không Gian ----------
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVePha(BlockBreakEvent e) {
        if (pl.khongGian.trongVungBaoVe(e.getBlock().getLocation()) && !e.getPlayer().hasPermission("tutien.admin")) {
            e.setCancelled(true);
            pl.thanhNho(e.getPlayer(), "&cKhông thể phá hủy trong Chủ Thành!");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeDat(BlockPlaceEvent e) {
        // Không cho đặt đầu người chơi Linh Thạch hay bất kỳ vật phẩm Tu Tiên nào xuống đất
        if (VatPham.cua(e.getItemInHand()) != null || PhaBao.doc(e.getItemInHand()) != null) {
            e.setCancelled(true);
            return;
        }
        if (pl.khongGian.trongVungBaoVe(e.getBlock().getLocation()) && !e.getPlayer().hasPermission("tutien.admin")) {
            e.setCancelled(true);
            pl.thanhNho(e.getPlayer(), "&cKhông thể xây dựng trong Chủ Thành!");
        }
    }

    private boolean camTrongThanh(Player p, Location l) {
        if (!pl.khongGian.trongVungBaoVe(l) || p != null && p.hasPermission("tutien.admin")) return false;
        if (p != null) pl.thanhNho(p, "&cChủ Thành được trận pháp hộ thành bảo vệ!");
        return true;
    }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeXo(PlayerBucketEmptyEvent e) { if (camTrongThanh(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeMuc(PlayerBucketFillEvent e) { if (camTrongThanh(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeNo(EntityExplodeEvent e) { e.blockList().removeIf(b -> pl.khongGian.trongVungBaoVe(b.getLocation())); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeNoKhoi(BlockExplodeEvent e) { e.blockList().removeIf(b -> pl.khongGian.trongVungBaoVe(b.getLocation())); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeLua(BlockIgniteEvent e) { if (camTrongThanh(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeChay(BlockBurnEvent e) { if (pl.khongGian.trongVungBaoVe(e.getBlock().getLocation())) e.setCancelled(true); }
    /** Chất lỏng từ ngoài không tràn được vào thành; nước có sẵn trong thành vẫn chảy bình thường. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeTran(BlockFromToEvent e) {
        if (pl.khongGian.trongVungBaoVe(e.getToBlock().getLocation()) && !pl.khongGian.trongVungBaoVe(e.getBlock().getLocation())) e.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void baoVeTreo(org.bukkit.event.hanging.HangingBreakByEntityEvent e) {
        if (camTrongThanh(e.getRemover() instanceof Player p ? p : null, e.getEntity().getLocation())) e.setCancelled(true);
    }
    /** Cấm PvP trong Chủ Thành, kể cả đứng ngoài bắn vào hay đứng trong bắn ra. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void baoVePvp(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player nan)) return;
        Player danh = e.getDamager() instanceof Player q ? q : e.getDamager() instanceof Projectile j && j.getShooter() instanceof Player q ? q : null;
        if (danh == null || danh.equals(nan)) return;
        if (pl.khongGian.trongVungBaoVe(nan.getLocation()) || pl.khongGian.trongVungBaoVe(danh.getLocation())) {
            e.setCancelled(true);
            pl.thanhNho(danh, "&cChủ Thành cấm động thủ!");
        }
    }

    // ---------- NPC Trao Đổi ----------
    @EventHandler(ignoreCancelled = true)
    public void bamNpc(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        String id = pl.khongGian.idNpc(e.getRightClicked());
        if (id == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        switch (id) {
            case "luyenkhi" -> pl.giaoDien.npcLuyenKhi(p);
            case "danduoc" -> pl.giaoDien.shop(p);
            case "gacha" -> pl.giaoDien.quayRuong(p);
            case "tangkinh" -> pl.giaoDien.tangKinhCac(p);
            case "choden" -> pl.giaoDien.choDen(p);
            case "tientrang" -> pl.giaoDien.viLinhThach(p);
            case "danlo" -> pl.giaoDien.khongGianMenu(p);
            default -> pl.giaoDien.menuTong(p);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void baoVeNpc(EntityDamageEvent e) {
        if (pl.khongGian.idNpc(e.getEntity()) != null) e.setCancelled(true);
    }

    // ---------- kỹ nghệ ----------
    private static Object[] nghe(Material m) {
        String s = m.name();
        if (s.endsWith("_ORE") || m == Material.ANCIENT_DEBRIS) {
            int x = s.contains("DIAMOND") || s.contains("EMERALD") ? 12 : m == Material.ANCIENT_DEBRIS ? 20 : s.contains("GOLD") || s.contains("LAPIS") || s.contains("REDSTONE") ? 5 : s.contains("IRON") ? 4 : 3;
            return new Object[]{KyNghe.KHAI_KHOANG, x};
        }
        if (DA.contains(m)) return new Object[]{KyNghe.KHAI_KHOANG, 1};
        if (s.endsWith("_LOG") || s.equals("CRIMSON_STEM") || s.equals("WARPED_STEM") || s.equals("MANGROVE_ROOTS")) return new Object[]{KyNghe.DON_MOC, 3};
        if (DAT.contains(m)) return new Object[]{KyNghe.THO_CONG, 1};
        if (CAY.contains(m)) return new Object[]{KyNghe.LINH_THUC, 2};
        if (m == Material.MELON || m == Material.PUMPKIN) return new Object[]{KyNghe.LINH_THUC, 2};
        return null;
    }
    private static int goi(int x, int y, int z) { return x & 15 | (z & 15) << 4 | (y + 2048) << 8; }
    private int[] dau(Chunk c) { return c.getPersistentDataContainer().getOrDefault(datKhoa, PersistentDataType.INTEGER_ARRAY, new int[0]); }
    private void danhDau(Block b) {
        int k = goi(b.getX(), b.getY(), b.getZ()); int[] a = dau(b.getChunk());
        for (int x : a) if (x == k) return;
        int bo = a.length >= 8192 ? 1 : 0;
        int[] m = Arrays.copyOfRange(a, bo, a.length + 1); m[m.length - 1] = k;
        b.getChunk().getPersistentDataContainer().set(datKhoa, PersistentDataType.INTEGER_ARRAY, m);
    }
    private boolean goDau(Block b) {
        int k = goi(b.getX(), b.getY(), b.getZ()); int[] a = dau(b.getChunk()), m = Arrays.stream(a).filter(x -> x != k).toArray();
        if (m.length == a.length) return false;
        if (m.length == 0) b.getChunk().getPersistentDataContainer().remove(datKhoa); else b.getChunk().getPersistentDataContainer().set(datKhoa, PersistentDataType.INTEGER_ARRAY, m);
        return true;
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dat(BlockPlaceEvent e) { Material m = e.getBlockPlaced().getType(); if (!CAY.contains(m) && nghe(m) != null || laHoaCo(m)) danhDau(e.getBlockPlaced()); }
    private static final Set<String> HOA_CAO = Set.of("SUNFLOWER", "LILAC", "ROSE_BUSH", "PEONY", "PITCHER_PLANT", "TORCHFLOWER", "OPEN_EYEBLOSSOM", "CLOSED_EYEBLOSSOM");
    static boolean laHoaCo(Material m) { String s = m.name(); return Tag.FLOWERS.isTagged(m) || Tag.SMALL_FLOWERS.isTagged(m) || HOA_CAO.contains(s) || s.equals("SHORT_GRASS") || s.equals("GRASS") || s.equals("TALL_GRASS") || s.equals("FERN") || s.equals("LARGE_FERN"); }

    private void day(List<Block> ds, BlockFace f) {
        List<Block> co = new ArrayList<>();
        for (Block b : ds) if (nghe(b.getType()) != null && goDau(b)) co.add(b);
        for (Block b : co) { danhDau(b.getRelative(f)); danhDau(b.getRelative(f.getOppositeFace())); }
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void day(BlockPistonExtendEvent e) { day(e.getBlocks(), e.getDirection()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void keo(BlockPistonRetractEvent e) { day(e.getBlocks(), e.getDirection()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dao(BlockBreakEvent e) {
        if (pl.phaPhu) return; // sự kiện chỉ để hỏi quyền phá khối
        Block b = e.getBlock(); if (!e.isDropItems() && laHoaCo(b.getType())) return; // linh dược mọc tự nhiên đã tự lo phần rơi
        Object[] k = nghe(b.getType());
        Player p = e.getPlayer();
        if (k == null) {
            haiThao(e);
            if (pl.congCu != null && p.getGameMode() != GameMode.CREATIVE) pl.congCu.xuLyPha(p, b);
            return;
        }
        boolean cay = CAY.contains(b.getType()), dat = !cay && goDau(b);
        if (p.getGameMode() != GameMode.CREATIVE && pl.congCu != null) {
            pl.congCu.xuLyPha(p, b);
        }
        if (dat || p.getGameMode() == GameMode.CREATIVE) return;
        if (cay && b.getBlockData() instanceof Ageable a && a.getAge() < a.getMaximumAge()) return;
        ItemStack tay = p.getInventory().getItemInMainHand();
        if (k[0] == KyNghe.KHAI_KHOANG && b.getDrops(tay, p).isEmpty()) return;
        pl.themNghe(p, (KyNghe) k[0], (int) k[1]);
        if (k[0] == KyNghe.KHAI_KHOANG) pl.nhiemVu.tien(p, NhiemVu.Viec.KHAI_KHOANG, 1);
        if (k[0] == KyNghe.LINH_THUC) BoCongPhap.ngo(pl, p, pl.kho.lay(p.getUniqueId()), BoCongPhap.LIEN, 1);
        if (k[0] == KyNghe.LINH_THUC) pl.luyenDan.roiThao(p, b.getLocation(), pl.getConfig().getDouble("linh-thao.mua-mang", 5));
        // Quặng quý ẩn chứa linh ngọc
        if ((int) k[1] >= 12 && e.isDropItems() && !tay.containsEnchantment(Enchantment.SILK_TOUCH))
            roiThu(b.getLocation(), p, pl.phaBao.ngocNgauNhien(), pl.getConfig().getDouble("phap-bao.roi-ngoc-quang", 3), true);
        // Rơi vật liệu Tinh Thiết từ quặng sắt/vàng/kim cương
        if (b.getType().name().endsWith("_ORE") && e.isDropItems() && !tay.containsEnchantment(Enchantment.SILK_TOUCH)) {
            if (Math.random() * 100 < pl.getConfig().getDouble("quai-roi.tinh-thiet-dao-quang", 8.0)) {
                b.getWorld().dropItemNaturally(b.getLocation(), VatPham.TINH_THIET.tao(1));
            }
        }
        if (e.isDropItems() && !tay.containsEnchantment(Enchantment.SILK_TOUCH)) khoangTho(b);
        // Rơi Mộc Linh Chi khi chặt gỗ
        if (k[0] == KyNghe.DON_MOC && e.isDropItems()) {
            if (Math.random() * 100 < pl.getConfig().getDouble("quai-roi.moc-linh-chat-go", 5.0)) {
                b.getWorld().dropItemNaturally(b.getLocation(), VatPham.MOC_LINH.tao(1));
            }
        }
        // Rơi Linh Thạch CHỈ khi đào quặng kim cương tự nhiên (cố định, KHÔNG phụ thuộc Gia Tài / Fortune)
        if (b.getType().name().endsWith("DIAMOND_ORE") && e.isDropItems() && !tay.containsEnchantment(Enchantment.SILK_TOUCH)) {
            double x = Math.random() * 100.0;
            double[] macDinh = {1.0, 0.1, 0.01, 0.0};
            for (int i = 3; i >= 0; i--) {
                VatPham v = VatPham.values()[i];
                double t = pl.getConfig().getDouble("linh-thach.roi." + v.pham(), macDinh[i]);
                if (t > 0 && x < t) {
                    b.getWorld().dropItemNaturally(b.getLocation(), v.tao(1));
                    T.gui(p, "&aLinh quang lóe lên! Rơi ra " + v.ten);
                    if (i > 0) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&f" + p.getName() + " &7đào được " + v.ten + "&7!"));
                    break;
                }
                x -= Math.max(0, t);
            }
        }
    }

    /** Vật liệu thô ẩn trong quặng và gỗ. */
    private void khoangTho(Block b) {
        String s = b.getType().name(); double x = Math.random() * 100; VatPham v = null;
        if (s.endsWith("IRON_ORE")) v = x < 10 ? VatPham.HUYEN_THIET : null;
        else if (s.endsWith("COPPER_ORE")) v = x < 12 ? VatPham.XICH_DONG : null;
        else if (s.endsWith("GOLD_ORE")) v = x < 8 ? VatPham.KIM_THIET : x < 18 ? VatPham.HOANG_TINH : null;
        else if (s.endsWith("REDSTONE_ORE")) v = x < 22 ? VatPham.CHU_SA : null;
        else if (s.endsWith("LAPIS_ORE")) v = x < 6 ? VatPham.HAN_NGOC_TOAI_PHIEN : null;
        else if (s.equals("CHERRY_LOG")) v = x < 6 ? VatPham.GO_DAO_LINH : null;
        else if (s.equals("OAK_LOG")) v = x < 2 ? VatPham.GO_DAO_LINH : null;
        if (v == null && b.getY() < 0 && s.endsWith("_ORE") && Math.random() * 100 < 2.5) v = VatPham.HUYEN_TINH_THACH;
        if (v != null) b.getWorld().dropItemNaturally(b.getLocation(), v.tao(1));
    }

    /** Hoa cỏ và lá tự nhiên có tỉ lệ ra linh thảo; hoa cỏ, lá do người đặt thì không. */
    private void haiThao(BlockBreakEvent e) {
        Block b = e.getBlock(); Material m = b.getType(); String khoa; double md;
        if (b.getBlockData() instanceof org.bukkit.block.data.type.Leaves la) { if (la.isPersistent()) return; khoa = "la-cay"; md = 1.5; }
        else if (laHoaCo(m)) { if (goDau(b)) return; boolean hoa = Tag.FLOWERS.isTagged(m); khoa = hoa ? "hoa" : "co"; md = hoa ? 8 : 3; }
        else return;
        if (e.getPlayer().getGameMode() != GameMode.CREATIVE) pl.luyenDan.roiThao(e.getPlayer(), b.getLocation(), pl.getConfig().getDouble("linh-thao." + khoa, md));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void cau(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        pl.themNghe(e.getPlayer(), KyNghe.NGU_PHU, 12); pl.nhiemVu.tien(e.getPlayer(), NhiemVu.Viec.CAU_CA, 1);
    }

    @EventHandler public void giet(EntityDeathEvent e) {
        LivingEntity mob = e.getEntity();
        if (VanHonPhien.laOanLinh(mob)) { e.getDrops().clear(); e.setDroppedExp(0); return; }
        boolean tanTu = pl.tanTu.la(mob); if (tanTu) e.getDrops().clear();
        Player p = mob.getKiller();
        if (p == null && mob.hasMetadata(ThiTrien.META_CASTER) && mob.hasMetadata(ThiTrien.META_TIME)) {
            try {
                long t = mob.getMetadata(ThiTrien.META_TIME).get(0).asLong();
                if (System.currentTimeMillis() - t <= 8000L) {
                    p = Bukkit.getPlayer(UUID.fromString(mob.getMetadata(ThiTrien.META_CASTER).get(0).asString()));
                }
            } catch (Exception ignored) {}
        }
        if (p == null) return;
        NguoiChoi np = pl.kho.lay(p.getUniqueId());
        if (mob instanceof Player victim && !victim.getUniqueId().equals(p.getUniqueId())) {
            if (np != null) {
                // Cùng một nạn nhân chỉ tính ngộ đạo 10 phút một lần, tránh giết nick phụ để cày
                String cap = p.getUniqueId() + ":" + victim.getUniqueId(); long gio = System.currentTimeMillis();
                lanGiet.values().removeIf(t -> gio - t > 600_000L);
                if (lanGiet.putIfAbsent(cap, gio) == null) { BoCongPhap.ngo(pl, p, np, BoCongPhap.MA, 20); BoCongPhap.ngo(pl, p, np, BoCongPhap.HUYET, 20); BoCongPhap.ngo(pl, p, np, BoCongPhap.HON, 5); BoCongPhap.ngo(pl, p, np, BoCongPhap.LUANHOI, 10); pl.vanHonPhien.hon(p, 25); PhePhai.thuong(pl, p, np, victim); }
                int karmaAdd = pl.getConfig().getInt("nghiep-luc.giet-nguoi", 35);
                pl.themNghiep(p, np, karmaAdd);
                if (np.layLuuPhai() == LuuPhai.MA_TU && np.canhGioi > 0) {
                    double xp = 10.0 * pl.luat.tuLuyen(np);
                    pl.themTuVi(p, np, xp);
                    pl.thanhNho(p, "&4" + Lang.raw("path_demon_kill", "Sát phạt đoạt linh") + " &c+" + T.so(xp));
                }
            }
            return;
        }
        if (mob instanceof Player) return;
        if (np != null) PhePhai.thuong(pl, p, np, mob);
        boolean yeu = pl.yeuThu.laYeuThu(mob);
        if (mob instanceof Enemy || yeu) pl.vanHonPhien.hon(p, yeu ? Math.min(30, 12 + 3 * YeuThu.bac(pl.yeuThu.canhGioi(mob), pl.yeuThu.tang(mob)) / 2.0) : 4);
        if (tanTu) pl.tanTu.roi(mob);
        if (pl.yeuThu != null) pl.yeuThu.roiDo(mob, p);
        pl.themNghe(p, KyNghe.SAN_YEU, mob instanceof Enemy ? 6 : 2);
        if (np != null) {
            boolean quai = mob instanceof Enemy; long gioMc = mob.getWorld().getTime();
            BoCongPhap.ngo(pl, p, np, BoCongPhap.MA, 1);
            BoCongPhap.ngo(pl, p, np, BoCongPhap.HUYET, quai ? 2 : 1);
            BoCongPhap.ngo(pl, p, np, BoCongPhap.HON, PhapThuat.vongLinh(mob) ? 3 : quai && gioMc >= 13000 && gioMc < 23000 ? 1 : 0);
            BoCongPhap.ngo(pl, p, np, BoCongPhap.LUANHOI, quai ? 1 : 0);
            BoCongPhap.ngo(pl, p, np, BoCongPhap.PHUONG, mob.getFireTicks() > 0 || mob.getWorld().getEnvironment() == World.Environment.NETHER ? 2 : 0);
        }
        // Ma Tu săn giết động vật & yêu thú nhận tu vi giảm dần theo cảnh giới
        if (np != null && np.layLuuPhai() == LuuPhai.MA_TU && np.canhGioi > 0) {
            double base = (mob instanceof Enemy ? 0.6 : 0.2) * pl.luat.tuLuyen(np);
            pl.themTuVi(p, np, base);
            HieuUng.hat(mob.getLocation().add(0, 0.8, 0), "DAMAGE_INDICATOR", 6, 0.3, 0.3, 0.3, 0.05);
            pl.thanhNho(p, "&4" + Lang.raw("path_demon_kill", "Sát phạt đoạt linh") + " &c+" + T.so(base));
        }
        if (!(mob instanceof Enemy)) return;
        pl.nhiemVu.tien(p, NhiemVu.Viec.SAN_QUAI, 1);
        int hap = np == null ? 0 : NoiTai.cap(np, NoiTai.LINH_THAN_HAP_THU);
        if (hap > 0 && !p.isDead()) {
            double ll = pl.luat.chiSoTong(p, np).linhLuc(), hp = pl.mauToiDa(p);
            np.linhLuc = Math.min(ll, np.linhLuc + ll * NoiTai.hapLinh(hap)); p.setHealth(Math.min(hp, p.getHealth() + hp * NoiTai.hapMau(hap)));
            HieuUng.hat(mob.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 6, 0.3, 0.4, 0.3, 0.03);
        }

        // Hệ thống Quái Rơi (Vật Liệu + Phù Nâng Cấp; Linh Thạch CHỈ rơi khi đào quặng kim cương)
        ConfigurationSection qr = pl.getConfig().getConfigurationSection("quai-roi");
        if (qr == null) return;
        Location loc = mob.getLocation();
        String mobType = mob.getType().name();
        boolean quaiManh = mobType.equals("ENDERMAN") || mobType.equals("WITCH") || mobType.equals("BLAZE")
                || mobType.equals("WITHER_SKELETON") || mobType.equals("WARDEN") || mobType.equals("RAVAGER")
                || mobType.equals("PIGLIN_BRUTE") || mobType.equals("EVOKER") || mobType.equals("ELDER_GUARDIAN")
                || mobType.equals("ENDER_DRAGON") || mobType.equals("WITHER");
        double hs = quaiManh ? 2.2 : 1.0;

        roiThu(loc, p, VatPham.LINH_BI, qr.getDouble("linh-bi", 25.0) * hs, false);
        roiThu(loc, p, VatPham.YEU_DAN_SO, qr.getDouble("yeu-dan-so", 20.0) * hs, false);
        roiThu(loc, p, VatPham.TINH_THIET, qr.getDouble("tinh-thiet", 15.0) * hs, false);
        roiThu(loc, p, VatPham.MOC_LINH, qr.getDouble("moc-linh", 12.0) * hs, false);
        roiThu(loc, p, VatPham.HUYEN_NGOC, qr.getDouble("huyen-ngoc", 4.0) * hs, false);
        roiThu(loc, p, VatPham.HON_THACH, qr.getDouble("hon-thach", 1.5) * hs, true);
        roiThu(loc, p, VatPham.PHU_NANG_CAP, qr.getDouble("phu-nang-cap", 6.0) * hs, false);
        roiThu(loc, p, VatPham.PHU_BAO_HO, qr.getDouble("phu-bao-ho", 1.0) * hs, true);
        if (!yeu && !tanTu) DoHe.roiQuai(pl, mob, p, hs); // linh thảo nay chỉ mọc ngoài tự nhiên, quái không rơi nữa
        roiThu(loc, p, pl.phaBao.ngocNgauNhien(), pl.getConfig().getDouble("phap-bao.roi-ngoc-quai", 0.6) * hs, true);
        if (quaiManh && Math.random() * 100 < pl.getConfig().getDouble("phap-bao.roi-quai-manh", 0.4)) {
            ItemStack pb = pl.phaBao.ngauNhien(PhaBao.Pham.CUC); loc.getWorld().dropItemNaturally(loc, pb);
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d✦ &f" + p.getName() + " &7đoạt được " + pb.getItemMeta().getDisplayName() + "&7!"));
        }
    }

    private void roiThu(Location loc, Player p, VatPham v, double tiLe, boolean thongBaoToanServer) {
        if (tiLe <= 0) return;
        if (Math.random() * 100 < tiLe) {
            loc.getWorld().dropItemNaturally(loc, v.tao(1));
            HieuUng.hat(loc.clone().add(0, 0.8, 0), "HAPPY_VILLAGER", 6, 0.3, 0.3, 0.3, 0.05);
            if (thongBaoToanServer) {
                T.gui(p, "&a✦ Vận may! Quái rơi ra " + v.ten);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void che(CraftItemEvent e) {
        ItemStack r = e.getCurrentItem(); if (r == null || !(e.getWhoClicked() instanceof Player p)) return;
        String s = r.getType().name();
        for (String d : new String[]{"_PICKAXE", "_AXE", "_SHOVEL", "_HOE", "_SWORD", "_HELMET", "_CHESTPLATE", "_LEGGINGS", "_BOOTS", "SHIELD"})
            if (s.endsWith(d)) { pl.themNghe(p, KyNghe.REN_KHI, s.startsWith("WOODEN") || s.startsWith("STONE") ? 2 : 10); return; }
    }
    @EventHandler public void lo(FurnaceExtractEvent e) { pl.themNghe(e.getPlayer(), e.getItemType().isEdible() ? KyNghe.TRU_NGHE : KyNghe.REN_KHI, e.getItemAmount()); BoCongPhap.ngo(pl, e.getPlayer(), pl.kho.lay(e.getPlayer().getUniqueId()), BoCongPhap.TAOHOA, Math.min(4, Math.ceil(e.getItemAmount() / 16.0))); }
    @EventHandler(ignoreCancelled = true) public void moLo(InventoryOpenEvent e) {
        if (e.getInventory() instanceof BrewerInventory b && b.getLocation() != null) loPha.put(b.getLocation().getBlock().getLocation(), e.getPlayer().getUniqueId());
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void pha(BrewEvent e) {
        UUID u = loPha.get(e.getBlock().getLocation()); Player p = u == null ? null : Bukkit.getPlayer(u); if (p != null) pl.themNghe(p, KyNghe.LUYEN_DAN, 10);
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void phu(EnchantItemEvent e) { pl.themNghe(e.getEnchanter(), KyNghe.PHU_VAN, 10 * (e.whichButton() + 1)); }

    // ---------- chiến đấu (buff trang bị Luyện Khí + hạt hiệu ứng) ----------
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void danh(EntityDamageEvent e) {
        double x = e.getDamage(); Player ke = pl.thiTrien.dangDanh ? pl.thiTrien.nguoiDanh : null;
        if (e instanceof EntityDamageByEntityEvent b && !pl.thiTrien.dangDanh) {
            Player p = b.getDamager() instanceof Player q ? q : b.getDamager() instanceof Projectile j && j.getShooter() instanceof Player q ? q : null;
            NguoiChoi n = p == null ? null : pl.kho.lay(p.getUniqueId());
            if (n != null && p != null) {
                if (pl.vanKiem != null && pl.vanKiem.dangBat(p.getUniqueId()) && b.getDamager() == p && !p.isSneaking()) {
                    pl.vanKiem.khoaMucTieuBangCuDam(p, e.getEntity());
                }
                if (pl.vanHonPhien.cuaMinh(p, e.getEntity())) { e.setCancelled(true); return; }
                TrangBi.ChiSoTrangBi tb = TrangBi.congDon(p); ke = p;
                if (n.canhGioi > 0 && b.getDamager() == p && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
                    // Tu sĩ xuất chiêu bằng chân khí: không bị nhịp hồi đòn của Minecraft cắt còn 20%, và mỗi quyền đều mang quyền kình
                    AttributeInstance at = p.getAttribute(sucDanh()); if (at != null) x = Math.max(x, at.getValue());
                    x += CanBang.quyenKinh(n);
                }
                x += tb.satThuong();
                x *= pl.luat.chiSo(n).satThuong() * HoThan.nhanCanChien(n) * (pl.phapThien != null ? pl.phapThien.heSoCanChien(p.getUniqueId()) : 1.0);
                if (e.getEntity() instanceof LivingEntity le) {
                    x *= PhePhai.khac(pl, p, le, heVuKhi(p.getInventory().getItemInMainHand()));
                    pl.danhDauGiaoChien(p.getUniqueId()); pl.pheKimTrung.hopKich(p, le);
                    if (pl.pheKimTrung.cuongTrung(p.getUniqueId())) x *= 1.25;
                    if (pl.vanHonPhien.maVuc(p)) { x *= 1.2; pl.hutMau(p, le, Math.min(pl.raTim(le, x), le.getHealth()), 0.1); }
                    if (b.getDamager() == p && PhapKhi.docLoai(p.getInventory().getItemInMainHand()) == PhapKhi.Loai.PHE_KIM_TRUNG_THUONG) x *= pl.pheKimTrung.damThuong(p, le);
                }
                boolean chiMang = false;
                double tlCm = Math.min(80, tb.chiMang() + n.csHoThan.chiMang), hut = Math.min(45, tb.hutMau() + HoThan.hutMau(n));
                if (tlCm > 0 && Math.random() * 100 < tlCm) {
                    NguoiChoi bi = e.getEntity() instanceof Player q ? pl.kho.lay(q.getUniqueId()) : null; x *= 1 + 0.65 * (1 - (bi == null ? 0 : bi.csHoThan.giamChi)); // hộ tâm kính ăn bớt phần bạo kích
                    chiMang = true;
                    pl.thanhNho(p, "&6&l✦ CHÍ MẠNG! &e" + T.soLon(x));
                }
                if (hut > 0 && !p.isDead()) {
                    if (e.getEntity() instanceof LivingEntity le) pl.hutMau(p, le, Math.min(pl.raTim(le, x), le.getHealth()), hut / 100.0);
                }
                ItemStack vuKhi = p.getInventory().getItemInMainHand();
                if (b.getDamager() == p && vuKhi.getType() == Material.AIR && System.currentTimeMillis() - n.lanNgoThe >= 600L) { n.lanNgoThe = System.currentTimeMillis(); BoCongPhap.ngo(pl, p, n, BoCongPhap.THE, 1); }
                String loaiVk = vuKhi.getType().name();
                if (b.getDamager() == p && (loaiVk.endsWith("_SWORD") || loaiVk.endsWith("_AXE")) && System.currentTimeMillis() - n.lanNgoDao >= 500L) { n.lanNgoDao = System.currentTimeMillis(); BoCongPhap.ngo(pl, p, n, BoCongPhap.CUUDAO, p.getHealth() < pl.mauToiDa(p) / 2 ? 2 : 1); }
                int ky = NoiTai.cap(n, NoiTai.KIEM_Y_BOC_PHAT);
                if (ky > 0 && b.getDamager() == p && vuKhi.getType().name().endsWith("_SWORD") && Math.random() * 100 < NoiTai.kiemTiLe(ky)) {
                    x *= NoiTai.kiemNhan(ky);
                    HieuUng.danhTrung(e.getEntity().getLocation(), true, "TRUNG");
                    pl.thanhNho(p, "&b⚔ Kiếm Ý Bộc Phát! &e" + T.soLon(x));
                }
                if (TrangBi.laTrangBi(vuKhi)) {
                    HieuUng.danhTrung(e.getEntity().getLocation(), chiMang, TrangBi.pham(vuKhi).name());
                }
                if (e.getEntity() instanceof Player q) {
                    NguoiChoi nq = pl.kho.lay(q.getUniqueId());
                    if (nq != null) {
                        x *= Luat.heSoChenhLechCanhGioi(n, nq);
                        if (pl.haiMang != null && pl.haiMang.laNguyenAnh(p.getUniqueId())
                                && q.getHealth() - pl.raTim(q, x) <= pl.mauToiDa(q) * 0.40 && !p.equals(q)) {
                            if (pl.haiMang.thucHienDoatXa(p, q)) {
                                e.setCancelled(true);
                                return;
                            }
                        }
                    }
                }
                x = e.getEntity() instanceof LivingEntity le ? pl.raTim(le, x) : Math.min(1e6, x);
            } else if (e.getEntity() instanceof Player q) { // yêu thú đánh thường, bắn tên
                Entity g = b.getDamager() instanceof Projectile j && j.getShooter() instanceof Entity s ? s : b.getDamager();
                if (pl.yeuThu != null && pl.yeuThu.laYeuThu(g)) x = pl.raTim(q, pl.yeuThu.donThuong(g, x, g == b.getDamager()));
            }
        }
        if (e.getEntity() instanceof Player p) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId()); String c = e.getCause().name();
            if (n != null && !c.equals("VOID") && !c.equals("KILL") && !c.equals("SUICIDE")) {
                double giamPn = pl.docQuyen.phongNgu(p, pl.luat.chiSoTong(p, n).phongNgu()); if (pl.doKiep.dangGiang) giamPn = Math.min(giamPn, pl.getConfig().getDouble("do-kiep.phong-ngu-giam-toi-da", 30)); // thiên lôi xuyên giáp
                NguoiChoi nk = ke == null || ke.equals(p) ? null : pl.kho.lay(ke.getUniqueId()); int chenh = nk == null ? 0 : UyAp.canhGioiThuc(nk) - UyAp.canhGioiThuc(n); double x0 = x;
                if (nk != null) giamPn = CanBang.sauXuyen(giamPn * HoThan.giuPn(nk), nk, chenh);
                x *= (1 - giamPn / 100) * pl.docQuyen.nhanSatThuongNhan(p);
                if (e instanceof EntityDamageByEntityEvent && pl.vanKiem != null) x *= pl.vanKiem.doDon(p);
                long gio = System.currentTimeMillis();
                if (n.hoTheDen > gio) x *= 1 - n.hoTheGiam;
                if (n.hoTamDen > gio && !pl.doKiep.dangGiang) x *= 0.85;
                if (n.phanDen > gio && x > 0) pl.chieuPhapBao.phanDon(p, n, x, e);
                if (pl.phapKhi != null) x = pl.phapKhi.xuLyHoThanThuan(p, n, x);
                int kt = NoiTai.cap(n, NoiTai.HO_THE_KHI_THUAN);
                // Chỉ đỡ đòn đánh (kể cả kỹ năng, nguyên nhân CUSTOM), không phí vào lửa cháy hay té ngã
                if (kt > 0 && (n.boHoiChieu || gio >= n.khiThuanCho) && x > 0 && (e instanceof EntityDamageByEntityEvent || c.equals("CUSTOM"))) {
                    x *= 1 - NoiTai.thuanGiam(kt);
                    if (!n.boHoiChieu) n.khiThuanCho = gio + NoiTai.thuanCho(kt);
                    HieuUng.vongXoan(p.getLocation(), "ELECTRIC_SPARK", 0.9, 14, 1.8);
                    pl.thanhNho(p, "&b🛡 Hộ Thể Khí Thuẫn đỡ đòn! &7(-" + T.so(NoiTai.thuanGiam(kt) * 100) + "%)");
                }
                x *= HoThan.nhanNhan(n);
                if (e instanceof EntityDamageByEntityEvent b2 && pl.hoThan.trungDon(p, n, b2, x)) { e.setCancelled(true); return; }
                if (nk != null) x = Math.max(x, x0 * CanBang.san(chenh)); // nhiều lớp giảm chồng nhau cũng không xóa sạch được đòn đánh
            }
        }
        String nn = e.getCause().name(); boolean set = nn.equals("LIGHTNING");
        if (set && VanHonPhien.laOanLinh(e.getEntity())) x *= 1.5;
        if (e.getEntity() instanceof Player p && x > 0) {
            if (e instanceof EntityDamageByEntityEvent || pl.thiTrien.nguoiDanh != null) pl.danhDauGiaoChien(p.getUniqueId());
            pl.pheKimTrung.lan(p, x, set ? "LOI" : nn.startsWith("FIRE") || nn.equals("LAVA") || nn.equals("HOT_FLOOR") ? "HOA" : pl.thiTrien.nguoiDanh != null ? pl.thiTrien.heDang(pl.thiTrien.nguoiDanh) : "");
        }
        if (x != e.getDamage()) e.setDamage(x);
    }

    /** Nội tại Bất Khuất: chạy sau mọi phép giảm sát thương, nhường Vật Tổ Bất Tử nếu đang cầm. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void batKhuat(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return; double sau = p.getHealth() - e.getFinalDamage(); String nn = e.getCause().name(); NguoiChoi hm = pl.kho.lay(p.getUniqueId());
        if (hm != null && !nn.equals("VOID") && !nn.equals("KILL") && !nn.equals("SUICIDE") && (pl.haiMang == null || !pl.haiMang.dangCo(p.getUniqueId())) && pl.hoThan.cuuMang(p, hm, Math.max(0, sau)) && sau <= 0) { e.setCancelled(true); p.setNoDamageTicks(20); return; }
        if (sau > 0) return;
        String c = e.getCause().name(); if (c.equals("VOID") || c.equals("KILL") || c.equals("SUICIDE")) return;
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        // Thứ tự hộ mệnh: Niết Bàn, Thế Thân Phù, rồi mới tới hai mạng và Bất Khuất
        if (n != null && (pl.haiMang == null || !pl.haiMang.dangCo(p.getUniqueId())) && (pl.docQuyen.nietBan(p, n, 0) || pl.phuLuc.theThan(p) || pl.danDuoc.hoanHon(p, n))) { e.setCancelled(true); return; }
        if (n != null && pl.haiMang != null && pl.haiMang.xuLyTuVong(p, n, e.getFinalDamage())) {
            e.setCancelled(true);
            return;
        }
        int bk = n == null ? 0 : NoiTai.cap(n, NoiTai.BAT_KHUAT); long gio = System.currentTimeMillis();
        if (bk == 0 || (!n.boHoiChieu && gio < n.batKhuatCho) || p.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING || p.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) return;
        e.setCancelled(true);
        if (!n.boHoiChieu) n.batKhuatCho = gio + NoiTai.batKhuatCho(bk);
        double hp = pl.mauToiDa(p); p.setHealth(Math.max(1, Math.min(hp, hp * NoiTai.batKhuatHoi(bk))));
        p.setFireTicks(0); p.setNoDamageTicks(25);
        HieuUng.dotPha(p); T.gui(p, "&6&l✦ BẤT KHUẤT! &7Ý chí kéo ngươi lại từ quỷ môn quan.");
    }

    private static Attribute sucDanh; private static Attribute sucDanh() { if (sucDanh == null) { sucDanh = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("attack_damage")); if (sucDanh == null) sucDanh = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.attack_damage")); } return sucDanh; }
    /** Hệ của món trên tay: pháp khí theo phe của nó, kiếm gỗ (gỗ đào) trừ tà. */
    private static String heVuKhi(ItemStack i) { PhapKhi.Loai l = PhapKhi.docLoai(i); if (l != null) { String h = OTrangBi.he(l.name()); return !h.isEmpty() ? h : l.phe == PhePhai.TA_DAO ? "TA" : l.phe == PhePhai.CHINH_DAO ? "CHINH" : ""; } return i.getType() == Material.WOODEN_SWORD ? "CHINH" : ""; }
    /** Tích Cốc giữ thanh đói đầy nên Minecraft hồi 2 máu mỗi giây, lấp hết đòn đánh ở cảnh giới thấp: đang giao chiến thì tắt. */
    @EventHandler(ignoreCancelled = true) public void hoiNo(EntityRegainHealthEvent e) {
        if (e.getRegainReason() != EntityRegainHealthEvent.RegainReason.SATIATED || !(e.getEntity() instanceof Player p)) return; NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n != null && n.canhGioi > 0 && pl.giaoChien(p.getUniqueId(), (long) (1000 * CanBang.so("chien-dau.ngung-hoi-no-giay", 6)))) e.setCancelled(true);
    }

    private final Map<String, Long> lanGiet = new HashMap<>();
    private final Map<UUID, Long> lanTheTu = new HashMap<>(), lanPhatTu = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void biDanh(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getFinalDamage() > 0) {
            if (pl.tuLuyen.dangKhoa(p.getUniqueId())
                    && (e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION
                    || e.getCause() == EntityDamageEvent.DamageCause.FALL)) {
                return;
            }
            pl.tuLuyen.dung(p, "&cBị quấy nhiễu, tâm thần chấn động!");
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n != null && p.getHealth() - e.getFinalDamage() > 0 && (pl.haiMang == null || !pl.haiMang.dangCo(p.getUniqueId()))) pl.docQuyen.nietBan(p, n, p.getHealth() - e.getFinalDamage());
            if (n != null && n.canhGioi > 0 && n.layLuuPhai() == LuuPhai.THE_TU) {
                long now = System.currentTimeMillis();
                if (now - n.lanNgoThe >= 600L) { n.lanNgoThe = now; BoCongPhap.ngo(pl, p, n, BoCongPhap.THE, 1); }
                if (now - lanTheTu.getOrDefault(p.getUniqueId(), 0L) < 1500L) return;
                lanTheTu.put(p.getUniqueId(), now);
                double tran = Math.max(1.0, pl.luat.tuLuyen(n) * 0.15);
                double xp = Math.min(tran, Math.max(0.2, e.getFinalDamage() * 0.25));
                pl.themTuVi(p, n, xp);
                HieuUng.hat(p.getLocation().add(0, 1.0, 0), "FLAME", 4, 0.3, 0.3, 0.3, 0.03);
                pl.thanhNho(p, "&6" + Lang.raw("path_body_hurt", "Tôi thể nhận tổn thương") + " &e+" + T.so(xp));
            }
        }
    }

    // ---------- Lưu phái: Kiếm Tu vung kiếm +XP (cân bằng ~0.9x ngồi thiền, tránh spam) ----------
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void vungKiem(PlayerAnimationEvent e) {
        if (e.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player p = e.getPlayer();
        pl.vanHonPhien.phat(p);
        if (pl.vanKiem != null && pl.vanKiem.dangBat(p.getUniqueId())) {
            if (p.isSneaking()) pl.vanKiem.hopNhat(p); else pl.vanKiem.khoaMucTieuBangCuDam(p, null);
        } else if (pl.phapThien != null && pl.phapThien.dangBat(p.getUniqueId())) pl.phapThien.cuChuong(p);
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || n.canhGioi <= 0 || n.layLuuPhai() != LuuPhai.KIEM_TU) return;
        Material m = p.getInventory().getItemInMainHand().getType();
        if (!m.name().endsWith("_SWORD")) return;
        long now = System.currentTimeMillis();
        if (now - n.lanNgoKiem >= 500L) { n.lanNgoKiem = now; BoCongPhap.ngo(pl, p, n, BoCongPhap.KIEM, 1); }
        // Đã ngộ kiếm khí: mỗi nhát vung sinh một đạo kiếm khí nhỏ, tốn 1% linh lực. Không sinh khi đang đào khối.
        if (n.kiemKhiTuDong && !BatTat.tat(n, "KN:KK_KIEM_KHI") && n.kyNang.containsKey(KyNang.KK_KIEM_KHI) && now - n.lanKiemKhi >= 700L && !n.cheDoSkill
                && !pl.vanKiem.dangBat(p.getUniqueId()) && p.getGameMode() != GameMode.SPECTATOR && p.getTargetBlockExact(4) == null) {
            double ton = Luat.tonLl(1, 1, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc());
            if (n.linhLuc >= ton) {
                n.lanKiemKhi = now; n.linhLuc -= ton;
                pl.phapThuat.kiemKhi(p, 3.5 * KyNang.nhan(n.kyNang.get(KyNang.KK_KIEM_KHI)) * pl.luat.chiSo(n).kyNang(), 0x9FE8FF, 1.5, 22, null);
            }
        }
        if (now - n.lanVungKiem < 1200L) return;
        n.lanVungKiem = now;
        double xp = Math.max(0.05, pl.luat.tuLuyen(n) * 0.018);
        pl.themTuVi(p, n, xp);
        HieuUng.hat(p.getLocation().add(0, 1.1, 0), "END_ROD", 2, 0.25, 0.2, 0.25, 0.02);
        pl.thanhNho(p, "&b" + Lang.raw("path_sword_swing", "Kiếm ý lưu chuyển") + " &f+" + T.so(xp));
    }

    // ---------- Lưu phái: Phật Tu dập đầu tụng kinh (nhấn Shift, cooldown 1.2s chống macro) + Shift thoát Tu Luyện ----------
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dapDauTungKinh(PlayerToggleSneakEvent e) {
        if (!e.isSneaking()) return;
        Player p = e.getPlayer();
        if (pl.tuLuyen.dangKhoa(p.getUniqueId())) {
            pl.tuLuyen.dung(p, "Xuất định.");
            return;
        }
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || n.canhGioi <= 0 || n.layLuuPhai() != LuuPhai.PHAT_TU) return;
        long now = System.currentTimeMillis();
        if (now - lanPhatTu.getOrDefault(p.getUniqueId(), 0L) < 1200L) return;
        lanPhatTu.put(p.getUniqueId(), now);
        double xp = Math.max(0.05, (pl.luat.tuLuyen(n) * (n.linhCan == null ? 1.0 : n.linhCan.tocDo) * 1.25) / 50.0);
        pl.themTuVi(p, n, xp);
        n.demDapDau++;
        if (n.demDapDau % 50 == 0) pl.nhiemVu.tien(p, NhiemVu.Viec.THIEN, 1); // 50 lần dập đầu ngang 1 phút thiền
        BoCongPhap.ngo(pl, p, n, BoCongPhap.PHAT, 1);
        HieuUng.dapDau(p);
        if (n.demDapDau % 5 == 0 && n.nghiepLuc > 0) {
            n.nghiepLuc = Math.max(0, n.nghiepLuc - 1);
            pl.thanhNho(p, "&e" + Lang.fmt("karma_cleanse", "Nghiệp lực còn: {val}", "val", n.nghiepLuc));
        } else {
            pl.thanhNho(p, "&e" + Lang.raw("path_buddha_chant", "Dập đầu tụng kinh...") + " &f+" + T.so(xp));
        }
    }
    @EventHandler public void chet(PlayerDeathEvent e) {
        Player p = e.getEntity();
        pl.tuLuyen.dung(p, null);
        pl.phiHanh.tat(p, null);
        if (pl.vanKiem != null) pl.vanKiem.dung(p, null);
        if (pl.uyAp != null) pl.uyAp.tat(p.getUniqueId());
        if (pl.phapThien != null) pl.phapThien.tat(p, null);
        if (pl.loiHai != null) pl.loiHai.tat(p, null);
        if (pl.haiMang != null) pl.haiMang.huy(p, false);
        pl.donQuang.tat(p, null, false); pl.vanHonPhien.xoa(p.getUniqueId()); pl.pheKimTrung.xoa(p.getUniqueId()); pl.phapBaoBay.ra(p.getUniqueId());
        pl.thiTrien.huyTatCa(p); pl.phapThuat.pt.huy(p); pl.docQuyen.xoa(p.getUniqueId()); pl.hieuLuc.xoa(p.getUniqueId());
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n != null) {
            n.cheDoSkill = false;
            String khoaChet = p.getUniqueId() + ":luanhoi"; long gioChet = System.currentTimeMillis();
            lanGiet.values().removeIf(t -> gioChet - t > 600_000L);
            if (lanGiet.putIfAbsent(khoaChet, gioChet) == null) BoCongPhap.ngo(pl, p, n, BoCongPhap.LUANHOI, 20);
            pl.doKiep.hong(p, n, "thân tử dưới thiên lôi");
            // Kim Đan chết có tỉ lệ 5% rụng kim đan, yếu xuống dưới mức Kim Đan tầng 1
            if (n.canhGioi == 3) {
                double tiLeRung = pl.getConfig().getDouble("kim-dan.ti-le-rung-khi-chet", 5.0);
                if (tiLeRung > 0 && Math.random() * 100.0 < tiLeRung) {
                    n.rungKimDan = true;
                    n.tang = 1;
                    n.tuVi = 0;
                    pl.kho.luu(n);
                    T.gui(p, "&c&l✦ RỤNG KIM ĐAN! &7Kim đan nứt vỡ, tu vi tụt về tầng 1 và suy yếu dưới mức Kim Đan tầng 1!");
                    T.gui(p, "&eTu luyện lên lại &fKim Đan tầng 2 &eđể tái ngưng tụ Kim Đan.");
                    Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&c&l✦ &f" + p.getName() + " &cthân tử đạo thương, không may &4RỤNG KIM ĐAN&c!"));
                }
            }
        }
    }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void xuongGhe(org.bukkit.event.entity.EntityDismountEvent e) {
        if (e.getEntity() instanceof Player p && pl.tuLuyen.dangKhoa(p.getUniqueId())) {
            // Chỉ cho phép thoát khi người chơi chủ động bấm Shift; chặn mọi dismount giả do lag/ViaVersion/va chạm khối
            if (!p.isSneaking()) {
                e.setCancelled(true);
                return;
            }
            pl.tuLuyen.dung(p, "Xuất định.");
        }
    }
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void diChuyenTuLuyen(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (!pl.tuLuyen.dangKhoa(p.getUniqueId()) || p.isSneaking()) return;
        TuLuyen.Phien s = pl.tuLuyen.ds.get(p.getUniqueId());
        if (s == null || e.getTo() == null) return;
        if (s.ghe != null && s.ghe.isValid() && !s.ghe.getPassengers().contains(p)) {
            if (Math.abs(e.getTo().getX() - s.lockX) > 0.05
                    || Math.abs(e.getTo().getY() - s.lockY) > 0.35
                    || Math.abs(e.getTo().getZ() - s.lockZ) > 0.05) {
                e.setCancelled(true);
                s.ghe.addPassenger(p);
            }
        }
    }
    @EventHandler public void doiTheGioi(PlayerChangedWorldEvent e) {
        pl.donQuang.tat(e.getPlayer(), null, false); pl.vanHonPhien.xoa(e.getPlayer().getUniqueId()); pl.pheKimTrung.xoa(e.getPlayer().getUniqueId()); pl.phapBaoBay.xoa(e.getPlayer().getUniqueId());
        pl.phapThuat.pt.huy(e.getPlayer());
        pl.phiHanh.tat(e.getPlayer(), null);
        if (pl.vanKiem != null) pl.vanKiem.dung(e.getPlayer(), null);
        if (pl.phapThien != null) pl.phapThien.tat(e.getPlayer(), null);
        if (pl.loiHai != null) pl.loiHai.tat(e.getPlayer(), "&e✦ &f" + e.getPlayer().getName() + " &eđã rời thế giới, &9Lôi Hải &etự tắt.");
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void doiCheDo(PlayerGameModeChangeEvent e) {
        pl.donQuang.tat(e.getPlayer(), null, false);
        pl.phiHanh.tat(e.getPlayer(), null);
        if (pl.vanKiem != null) pl.vanKiem.dung(e.getPlayer(), null);
        if (pl.phapThien != null) pl.phapThien.tat(e.getPlayer(), null);
        if (pl.loiHai != null) pl.loiHai.tat(e.getPlayer(), null);
    }
    @EventHandler public void dichChuyen(PlayerTeleportEvent e) {
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.COMMAND || e.getCause() == PlayerTeleportEvent.TeleportCause.PLUGIN) {
            Player p = e.getPlayer();
            if (pl.tuLuyen.ds.containsKey(p.getUniqueId()) && e.getTo() != null && (!e.getFrom().getWorld().equals(e.getTo().getWorld()) || e.getFrom().distanceSquared(e.getTo()) > 9))
                pl.tuLuyen.dung(p, null);
        }
    }

    // ---------- vật phẩm và phím ----------
    @EventHandler public void bam(PlayerInteractEvent e) {
        if (e.getAction() == Action.LEFT_CLICK_BLOCK && e.getClickedBlock() != null) {
            if (e.getBlockFace() != null && pl.congCu != null) {
                pl.congCu.luuMat(e.getPlayer().getUniqueId(), e.getBlockFace());
            }
            if (pl.phapThien != null && pl.phapThien.dangBat(e.getPlayer().getUniqueId())) {
                pl.phapThien.phaKhoiQuanh(e.getPlayer(), e.getClickedBlock(), 2);
            }
        }
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getHand() == EquipmentSlot.HAND && e.getPlayer().isSneaking() && pl.vanKiem.dangBat(e.getPlayer().getUniqueId())) { e.setCancelled(true); pl.vanKiem.hopNhat(e.getPlayer()); return; }
        ItemStack hand = e.getItem();
        if (PhapKhi.laPhapKhi(hand) && e.getHand() == EquipmentSlot.HAND) {
            if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !e.getPlayer().isSneaking()) {
                e.setUseItemInHand(Event.Result.DENY);
                return;
            }
            e.setCancelled(true);
            pl.phapKhi.suDung(e.getPlayer(), e.getPlayer().getInventory().getItemInMainHand());
            return;
        }
        if (PhuLuc.doc(hand) != null && e.getHand() == EquipmentSlot.HAND) {
            e.setCancelled(true);
            pl.phuLuc.suDung(e.getPlayer(), e.getPlayer().getInventory().getItemInMainHand());
            return;
        }
        if (PhaBao.doc(hand) != null) {
            Player p = e.getPlayer(); ItemStack chinh = p.getInventory().getItemInMainHand();
            if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !p.isSneaking()) { e.setUseItemInHand(Event.Result.DENY); return; }
            e.setCancelled(true);
            // Tay phụ: chỉ khi Shift và tay chính trống hoặc cầm kiếm, tránh tranh chấp với đan dược, khối đặt...
            if (e.getHand() == EquipmentSlot.HAND || p.isSneaking() && PhaBao.doc(chinh) == null && (chinh.getType() == Material.AIR || chinh.getType().name().endsWith("_SWORD"))) pl.phaBao.dung(p, hand, e.getHand() == EquipmentSlot.HAND);
            return;
        }
        // Sử dụng Bí Tịch (Sách học Pháp Thuật / Thần Thông / Bị Động)
        if (BiTich.laBiTich(hand) && e.getHand() == EquipmentSlot.HAND) {
            e.setCancelled(true);
            BiTich.hoc(pl, e.getPlayer(), e.getPlayer().getInventory().getItemInMainHand());
            return;
        }
        // Sử dụng Công Pháp (Nhập môn hoặc Chuyển tu)
        LuuPhai cp = CongPhap.layPath(hand);
        if (cp != null && e.getHand() == EquipmentSlot.HAND) {
            e.setCancelled(true);
            Player p = e.getPlayer();
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n == null) return;
            if (CongPhap.laChuyenTu(hand)) {
                pl.chuyenTu(p, n, cp);
                if (n.layLuuPhai() == cp) {
                    ItemStack cur = p.getInventory().getItemInMainHand();
                    cur.setAmount(cur.getAmount() - 1);
                }
            } else {
                if (n.daHocCongPhap) {
                    T.gui(p, "&eNgươi đã lĩnh ngộ công pháp nhập môn rồi.");
                } else {
                    n.daHocCongPhap = true;
                    n.cuongDo += 5.0;
                    pl.apDung(p, n);
                    pl.kho.luu(n);
                    HieuUng.chonLuuPhai(p, cp);
                    T.gui(p, "&a" + Lang.fmt("gongfa_study_done", "Đã lĩnh ngộ {book}!", "book", cp.tenCongPhap()));
                    ItemStack cur = p.getInventory().getItemInMainHand();
                    cur.setAmount(cur.getAmount() - 1);
                }
            }
            return;
        }
        VatPham v = VatPham.cua(hand); if (v == null) return;
        Player p = e.getPlayer(); if (v == VatPham.DUOC_SU || v == VatPham.LIEM_NGOC) { e.setUseItemInHand(Event.Result.DENY); return; }
        if (v == VatPham.HAT_LINH_DUOC && e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getHand() == EquipmentSlot.HAND) { e.setCancelled(true); NguoiChoi nd = pl.kho.lay(p.getUniqueId()); if (nd != null) pl.linhDuoc.trong(p, nd, p.getInventory().getItemInMainHand(), e.getClickedBlock(), e.getBlockFace()); return; }
        e.setUseItemInHand(Event.Result.DENY);
        if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !p.isSneaking()) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) pl.dungVatPham(p, v, p.getInventory().getItemInMainHand());
    }
    @EventHandler(ignoreCancelled = true) public void phimF(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        // Nhấn F (không Shift) để bật/tắt Chế Độ Skill (chọn ô 1-4 tung Pháp Thuật, 5-9 tung chiêu pháp bảo, Shift + 5-9 tung Thần Thông Z/X/C/V/B)
        if (!p.isSneaking()) {
            e.setCancelled(true);
            n.cheDoSkill = !n.cheDoSkill;
            if (n.cheDoSkill) {
                n.oTruocSkill = p.getInventory().getHeldItemSlot();
                p.playSound(p.getLocation(), "block.note_block.chime", 0.6f, 1.4f);
                pl.hienThanhSkillMode(p, n);
            } else {
                p.playSound(p.getLocation(), "block.note_block.bass", 0.5f, 0.9f);
                pl.thanhNho(p, "&7Đã thoát Chế Độ Skill.");
            }
            return;
        }
        // Shift+F giữ tương thích nhanh: thi triển kỹ năng ở Ô 1 hoặc kỹ năng đang chọn
        e.setCancelled(true);
        KyNang kn = n.oKyNang[0] != null ? n.oKyNang[0] : n.chon;
        if (kn != null) pl.thiTrien.dung(p, kn);
    }

    @EventHandler(ignoreCancelled = true) public void chonO(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || !n.cheDoSkill) return;
        int slot = e.getNewSlot();
        e.setCancelled(true);
        if (slot >= 0 && slot <= 3) {
            KyNang k = n.oKyNang[slot];
            if (k == null) {
                pl.thanhNho(p, "&8Ô [" + (slot + 1) + "] trống! Gán tại &f/kynang");
                p.playSound(p.getLocation(), "ui.button.click", 0.4f, 0.7f);
            } else {
                pl.thiTrien.dung(p, k);
            }
        } else if (slot >= 4 && slot <= 8 && !p.isSneaking()) { // 5-7: ô 1, 8: ô 2, 9: ô 3/4; giữ Shift để dùng Thần Thông
            pl.oTrangBi.phim(p, n, slot);
        } else if (slot >= 4 && slot <= 8) {
            int ttIdx = slot - 4;
            ThanThong tt = n.oThanThong[ttIdx];
            if (tt == null) {
                pl.thanhNho(p, "&8Ô Thần Thông [" + ThanThong.PHIM[ttIdx] + "] trống! Gán tại &f/thanthong");
                p.playSound(p.getLocation(), "ui.button.click", 0.4f, 0.7f);
            } else {
                ThanThong.thiTrien(pl, p, tt);
            }
        }
    }
    @EventHandler(ignoreCancelled = true) public void phimQ(PlayerDropItemEvent e) {
        Player p = e.getPlayer(); if (!p.isSneaking() || !pl.getConfig().getBoolean("ky-nang.shift-q-doi-chieu", true)) return;
        // Chỉ xử lý phím Q trên tay (tay vừa trống nên món được trả đúng chỗ); ném từ menu khi túi đầy mà hủy sẽ mất đồ
        if (p.getInventory().getItemInMainHand().getType() != Material.AIR) return;
        ItemStack i = e.getItemDrop().getItemStack(); NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null || n.kyNang.isEmpty() || !i.getType().name().endsWith("_SWORD") && PhaBao.doc(i) == null) return;
        e.setCancelled(true); pl.thiTrien.doiChieu(p, n);
    }
    @EventHandler public void cheTao(PrepareItemCraftEvent e) {
        for (ItemStack i : e.getInventory().getMatrix())
            if (VatPham.cua(i) != null || TrangBi.laTrangBi(i) || PhaBao.doc(i) != null || CongCuPhamNhan.laCongCu(i) || PhapKhi.laPhapKhi(i) || PhuLuc.doc(i) != null) { e.getInventory().setResult(null); return; }
    }

    @EventHandler public void menu(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (m.bamO != null) {
            ClickType ct = e.getClick();
            if (e.getRawSlot() >= 0 && e.getRawSlot() < e.getInventory().getSize()
                    && (e.isLeftClick() || e.isRightClick() || ct == ClickType.MIDDLE || ct == ClickType.DROP || ct == ClickType.CONTROL_DROP)) {
                m.bamO.accept(e.getRawSlot(), ct);
            }
            return;
        }
        if (m.bamTui != null && e.getClickedInventory() == e.getWhoClicked().getInventory()) { if (e.getClick() == ClickType.LEFT || e.getClick() == ClickType.RIGHT) m.bamTui.accept(e.getSlot(), e.getClick()); return; }
        var c = m.bam.get(e.getRawSlot());
        if (c != null && (e.isLeftClick() || e.isRightClick())) c.accept(e.getClick());
    }
    @EventHandler public void keo(InventoryDragEvent e) { if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true); }

    private static String nhanPhe(NguoiChoi n) { return n.canhGioi > 0 && CanBang.co("chinh-ta.hien-chat", true) && PhePhai.cua(n) != PhePhai.TRUNG_LAP ? PhePhai.cua(n).nhan() + " " : ""; }
    // ---------- chat: Paper AsyncChatEvent (chặn EssentialsChat nuốt tag) + legacy fallback ----------
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void chatPaper(io.papermc.paper.event.player.AsyncChatEvent e) {
        Player p = e.getPlayer();
        if (pl.giaEditor != null && pl.giaEditor.dangChoNhap(p.getUniqueId())) {
            String raw = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(e.message());
            if (pl.giaEditor.xuLyChat(p, raw)) { e.setCancelled(true); return; }
        }
        if (!pl.getConfig().getBoolean("chat.bat", true)) return;
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        String rank = n.rank == null ? "" : n.rank;
        String dh = n.layDanhHieu().tag;
        String tuvi = pl.luat.tag(n);
        String prefix = T.c((rank + nhanPhe(n) + dh + " " + tuvi + " &f").replace("  ", " "));
        var ser = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection();
        net.kyori.adventure.text.Component prefixComp = ser.deserialize(prefix);
        net.kyori.adventure.text.Component sepComp = ser.deserialize(T.c("&7 » &f"));
        e.renderer((source, sourceDisplayName, message, viewer) ->
                prefixComp.append(net.kyori.adventure.text.Component.text(source.getName())).append(sepComp).append(message));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void chat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        if (pl.giaEditor != null && pl.giaEditor.dangChoNhap(p.getUniqueId())) {
            if (pl.giaEditor.xuLyChat(p, e.getMessage())) { e.setCancelled(true); return; }
        }
        if (!pl.getConfig().getBoolean("chat.bat", true)) return;
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        String rank = n.rank == null ? "" : n.rank;
        String dh = n.layDanhHieu().tag;
        String tuvi = pl.luat.tag(n);
        String dinhDang = pl.getConfig().getString("chat.dinh-dang", "{rank}{danhhieu} {tuvi} &f{ten}&7 » &f{noidung}");
        String f = T.c(dinhDang
                .replace("{rank}", rank)
                .replace("{danhhieu}", nhanPhe(n) + dh)
                .replace("{tuvi}", tuvi));
        e.setFormat(f.replace("%", "%%").replace("{ten}", "%1$s").replace("{noidung}", "%2$s"));
    }
}
