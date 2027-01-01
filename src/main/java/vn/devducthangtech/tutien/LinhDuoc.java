package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.world.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static vn.devducthangtech.tutien.VatPham.*;

/**
 * Linh dược mọc tự nhiên theo năm tuổi. Mỗi chunk giữ danh sách cây trong PersistentDataContainer của chính nó: "x,y,z,loại,năm gốc,mốc gieo,chủ,đã canh;".
 * Tuổi tính từ mốc gieo khi cần xem nên không có tác vụ nào phải chạy qua từng cây.
 */
final class LinhDuoc implements Listener {
    static final int[] MOC = {10, 50, 100, 500, 1000, 5000, 10000};
    private static final String[] MAU = {"&7", "&a", "&2", "&b", "&d", "&6", "&c&l"};
    static NamespacedKey K_NIEN, K_GIONG;
    static final class Cay { int x, y, z, goc; VatPham v; long luc; UUID chu; boolean canh; }
    private record O(UUID w, int x, int z) {}

    private final TuTienPlugin pl; private final NamespacedKey kDs, kGieo; private final Map<O, List<Cay>> nho = new HashMap<>(); private final ArrayDeque<O> cho = new ArrayDeque<>(); private final Map<UUID, Long> choLaBan = new HashMap<>(); private int nhip;
    LinhDuoc(TuTienPlugin pl) {
        this.pl = pl; kDs = new NamespacedKey(pl, "linh_duoc"); kGieo = new NamespacedKey(pl, "linh_duoc_gieo");
        for (World w : Bukkit.getWorlds()) for (Chunk c : w.getLoadedChunks()) cho.add(new O(w.getUID(), c.getX(), c.getZ()));
        Bukkit.getScheduler().runTaskTimer(pl, this::nap, 20, 1);
    }

    // ---------- vật phẩm ----------
    static int bac(int nam) { int k = 0; while (k < MOC.length - 1 && nam >= MOC[k + 1]) k++; return k; }
    static String chuNam(int nam) { return MAU[bac(nam)] + T.so(MOC[bac(nam)]) + " năm"; }
    static int nien(ItemStack i) { return i == null || !i.hasItemMeta() ? 10 : i.getItemMeta().getPersistentDataContainer().getOrDefault(K_NIEN, PersistentDataType.INTEGER, 10); }
    /** Tuổi trên vật phẩm làm tròn xuống mốc để xếp chồng được; dược 10 năm giống hệt linh thảo thường. */
    static ItemStack tao(VatPham v, int nam, int sl) {
        ItemStack i = v.tao(sl); int k = bac(nam); if (k == 0) return i; ItemMeta m = i.getItemMeta(); m.setDisplayName(T.c(v.ten + " " + chuNam(nam)));
        List<String> l = new ArrayList<>(m.getLore()); l.add(T.c("&8Niên hạn: " + chuNam(nam))); l.add(T.c("&7Luyện đan: &a+" + 3 * k + "% tỉ lệ&7, dễ ra phẩm chất cao")); m.setLore(l); m.getPersistentDataContainer().set(K_NIEN, PersistentDataType.INTEGER, MOC[k]); i.setItemMeta(m); return i;
    }
    static VatPham giong(ItemStack i) { VatPham v = i == null || !i.hasItemMeta() ? null : VatPham.tim(i.getItemMeta().getPersistentDataContainer().get(K_GIONG, PersistentDataType.STRING)); return v == null || !v.laLinhThao() ? LINH_THAO : v; }
    static ItemStack hat(VatPham v, int sl) { ItemStack i = HAT_LINH_DUOC.tao(sl); ItemMeta m = i.getItemMeta(); m.setDisplayName(T.c("&aHạt " + v.ten)); m.getPersistentDataContainer().set(K_GIONG, PersistentDataType.STRING, v.name()); i.setItemMeta(m); return i; }

    // ---------- lưu trữ theo chunk ----------
    private static O o(Block b) { return new O(b.getWorld().getUID(), b.getX() >> 4, b.getZ() >> 4); }
    private static O o(Chunk c) { return new O(c.getWorld().getUID(), c.getX(), c.getZ()); }
    int tuoi(Cay c) {
        double gio = Math.max(0, System.currentTimeMillis() - c.luc) / 3_600_000.0; return (int) Math.min(10_000, c.goc + gio * CanBang.so(c.chu != null ? "linh-duoc.nam-moi-gio-duoc-vien" : "linh-duoc.nam-moi-gio", c.chu != null ? 60 : 10));
    }
    private void luu(Chunk c, List<Cay> l) {
        var d = c.getPersistentDataContainer(); if (l == null || l.isEmpty()) { d.remove(kDs); nho.remove(o(c)); return; }
        StringBuilder s = new StringBuilder(); for (Cay x : l) s.append(x.x).append(',').append(x.y).append(',').append(x.z).append(',').append(x.v.name()).append(',').append(x.goc).append(',').append(x.luc).append(',').append(x.chu == null ? "-" : x.chu).append(',').append(x.canh ? 1 : 0).append(';');
        d.set(kDs, PersistentDataType.STRING, s.toString()); nho.put(o(c), l);
    }
    private List<Cay> doc(Chunk c) {
        List<Cay> l = new ArrayList<>(); String s = c.getPersistentDataContainer().get(kDs, PersistentDataType.STRING); if (s == null) return l;
        for (String t : s.split(";")) try { String[] a = t.split(","); Cay x = new Cay(); x.x = Integer.parseInt(a[0]); x.y = Integer.parseInt(a[1]); x.z = Integer.parseInt(a[2]); x.v = VatPham.valueOf(a[3]); x.goc = Integer.parseInt(a[4]); x.luc = Long.parseLong(a[5]); x.chu = a[6].equals("-") ? null : UUID.fromString(a[6]); x.canh = a[7].equals("1"); l.add(x); } catch (RuntimeException ignored) {}
        return l;
    }
    @EventHandler public void tai(ChunkLoadEvent e) { if (cho.size() < 20_000) cho.add(o(e.getChunk())); }
    @EventHandler public void go(ChunkUnloadEvent e) { nho.remove(o(e.getChunk())); }
    /** Mỗi tick xử lý vài chunk vừa tải: đọc cây cũ, chunk chưa từng gieo thì gieo. */
    private void nap() {
        for (int i = 0; i < 4 && !cho.isEmpty(); i++) {
            O k = cho.poll(); World w = Bukkit.getWorld(k.w); if (w == null || !w.isChunkLoaded(k.x, k.z)) continue; Chunk c = w.getChunkAt(k.x, k.z); var d = c.getPersistentDataContainer();
            List<Cay> l = doc(c); if (!l.isEmpty()) nho.put(k, l); Long g = d.get(kGieo, PersistentDataType.LONG); long gio = System.currentTimeMillis();
            if (g != null && (!l.isEmpty() || gio - g < CanBang.so("linh-duoc.tai-sinh-gio", 24) * 3_600_000)) continue;
            if (!CanBang.co("linh-duoc.bat", true) || cam(w)) continue; d.set(kGieo, PersistentDataType.LONG, gio); if (ThreadLocalRandom.current().nextDouble(100) < CanBang.so("linh-duoc.ti-le-chunk", 30)) gieo(c, l);
        }
    }
    private boolean cam(World w) { return w.getEnvironment() == World.Environment.THE_END || pl.khongGian.world() == w || w.getName().startsWith("bi_canh") || w.getName().startsWith("tutien_"); }
    private void gieo(Chunk c, List<Cay> l) {
        ThreadLocalRandom r = ThreadLocalRandom.current(); World w = c.getWorld(); int so = r.nextInt(100) < 25 ? 2 : 1;
        for (int t = 0; t < 8 && so > 0; t++) {
            int x = r.nextInt(16), z = r.nextInt(16); Block dat; if (w.getEnvironment() == World.Environment.NETHER) { dat = null; for (int y = 100; y > 32; y--) { Block b = c.getBlock(x, y, z); if (b.getType().isSolid() && b.getRelative(BlockFace.UP).getType().isAir() && b.getRelative(0, 2, 0).getType().isAir()) { dat = b; break; } } if (dat == null) continue; }
            else dat = w.getHighestBlockAt(c.getX() * 16 + x, c.getZ() * 16 + z, HeightMap.MOTION_BLOCKING_NO_LEAVES); if (dat.getY() < w.getMinHeight() + 4 || pl.khongGian.trongVungBaoVe(dat.getLocation())) continue;
            Block b = dat.getRelative(BlockFace.UP); VatPham v; BlockData bd; String bio = YeuThu.biome(dat.getLocation());
            if (dat.getType() == Material.WATER) { Block day = w.getHighestBlockAt(dat.getX(), dat.getZ(), HeightMap.OCEAN_FLOOR); b = day.getRelative(BlockFace.UP); if (b.getType() != Material.WATER || dat.getY() - b.getY() > 24) continue; v = HAI_LINH_THAO; bd = Material.SEAGRASS.createBlockData(); if (!bd.isSupported(b)) continue; }
            else { if (!b.getType().isAir() && !SuKien.laHoaCo(b.getType())) continue; v = theoVung(bio, dat, r); bd = khoi(v, b); if (bd == null) continue; }
            Cay k = new Cay(); k.x = b.getX(); k.y = b.getY(); k.z = b.getZ(); k.v = v; k.luc = System.currentTimeMillis(); double q = r.nextDouble(100); k.goc = q < 45 ? 10 + r.nextInt(30) : q < 71 ? 50 + r.nextInt(40) : q < 86 ? 100 + r.nextInt(300) : q < 94 ? 500 + r.nextInt(400) : q < 98 ? 1000 + r.nextInt(3000) : q < 99.6 ? 5000 + r.nextInt(3000) : 10000;
            b.setBlockData(bd, false); l.add(k); so--;
        }
        if (!l.isEmpty()) luu(c, l);
    }
    private static VatPham theoVung(String b, Block dat, ThreadLocalRandom r) {
        VatPham[] v; if (b.contains("LUSH") || b.contains("CHERRY")) v = new VatPham[]{THIEN_LINH_QUA, LINH_THAO, THANH_LINH_CHI, LINH_THAO}; else if (b.contains("SWAMP") || b.contains("DARK_FOREST") || b.contains("PALE") || b.contains("CRIMSON") || b.contains("SOUL") || b.contains("WARPED")) v = new VatPham[]{HUYET_SAM, U_MINH_THAO, HUYET_SAM, THANH_LINH_CHI};
        else if (b.contains("SNOW") || b.contains("ICE") || b.contains("FROZEN") || b.contains("PEAKS") || b.contains("GROVE") || b.contains("WINDSWEPT") || b.contains("COLD")) v = new VatPham[]{BANG_TAM_LIEN, TUYET_LIEN, BANG_TAM_LIEN}; else if (b.contains("DESERT") || b.contains("SAVANNA") || b.contains("BADLANDS") || b.contains("NETHER") || b.contains("BASALT")) v = new VatPham[]{TU_DUONG_HOA, HOA_LONG_THAO, TU_DUONG_HOA};
        else if (b.contains("RIVER") || b.contains("BEACH") || b.contains("OCEAN") || b.contains("SHORE")) v = new VatPham[]{HAI_LINH_THAO}; else if (b.contains("JUNGLE") || b.contains("TAIGA") || b.contains("OLD_GROWTH")) v = new VatPham[]{THANH_LINH_CHI, HUYET_SAM, LINH_THAO}; else v = new VatPham[]{LINH_THAO, THANH_LINH_CHI, LINH_THAO, LINH_THAO, TU_DUONG_HOA};
        if (r.nextInt(100) == 0) return THIEN_LINH_QUA; return v[r.nextInt(v.length)];
    }
    /** Hình cây ngoài thế giới: thử lần lượt tới khối sống được trên nền đó. */
    private static BlockData khoi(VatPham v, Block b) {
        Material[] m = switch (v) { case HUYET_SAM -> new Material[]{Material.RED_TULIP, Material.CRIMSON_ROOTS}; case BANG_TAM_LIEN -> new Material[]{Material.BLUE_ORCHID}; case TU_DUONG_HOA -> new Material[]{Material.ORANGE_TULIP, Material.DEAD_BUSH, Material.CRIMSON_ROOTS}; case THANH_LINH_CHI -> new Material[]{Material.AZURE_BLUET};
            case U_MINH_THAO -> new Material[]{Material.ALLIUM, Material.WARPED_ROOTS}; case TUYET_LIEN -> new Material[]{Material.LILY_OF_THE_VALLEY}; case HOA_LONG_THAO -> new Material[]{Material.TORCHFLOWER, Material.DEAD_BUSH, Material.CRIMSON_ROOTS}; case HAI_LINH_THAO -> new Material[]{Material.CORNFLOWER, Material.DEAD_BUSH}; case THIEN_LINH_QUA -> new Material[]{Material.PINK_TULIP}; default -> new Material[]{Material.FERN, Material.DEAD_BUSH}; };
        for (Material x : m) { BlockData d = x.createBlockData(); if (d.isSupported(b)) return d; } return null;
    }
    private static boolean laKhoi(Material m) { return m == Material.SEAGRASS || m == Material.CRIMSON_ROOTS || m == Material.WARPED_ROOTS || m == Material.DEAD_BUSH || m == Material.FERN || Tag.FLOWERS.isTagged(m); }

    /** Cây tại khối này; khối đã bị thay bằng thứ khác thì xóa luôn khỏi sổ. */
    Cay tai(Block b) {
        List<Cay> l = nho.get(o(b)); if (l == null) return null;
        for (Cay c : l) if (c.x == b.getX() && c.y == b.getY() && c.z == b.getZ()) { if (laKhoi(b.getType())) return c; l.remove(c); luu(b.getChunk(), l); return null; } return null;
    }

    // ---------- hái ----------
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void hai(BlockBreakEvent e) {
        if (pl.phaPhu) return; Block b = e.getBlock(); Cay c = tai(b); Player p = e.getPlayer(); if (c == null) { c = tai(b.getRelative(BlockFace.UP)); if (c == null) return; b = b.getRelative(BlockFace.UP); }
        if (c.chu != null && !c.chu.equals(p.getUniqueId()) && !p.hasPermission("tutien.admin")) { e.setCancelled(true); pl.thanhNho(p, "&cGốc dược này có chủ, trộm dược là kết thù!"); return; }
        if (b.equals(e.getBlock())) e.setDropItems(false); else b.setType(b.getType() == Material.SEAGRASS ? Material.WATER : Material.AIR, false); List<Cay> l = nho.get(o(b)); l.remove(c); luu(b.getChunk(), l);
        ItemStack tay = p.getInventory().getItemInMainHand(); VatPham cu = VatPham.cua(tay); int nam = tuoi(c), k = bac(nam); ThreadLocalRandom r = ThreadLocalRandom.current(); Location at = b.getLocation().add(0.5, 0.3, 0.5); if (c.chu != null) xoaVuon(c.chu, b);
        if (cu != DUOC_SU && cu != LIEM_NGOC) { if (k > 0) { k--; pl.thanhNho(p, "&eHái tay không, rễ đứt mất dược khí: tụt còn " + chuNam(MOC[k]) + " &7(cầm Dược Sừ để giữ nguyên)"); } }
        else { if (cu == LIEM_NGOC || r.nextInt(100) < 35) b.getWorld().dropItemNaturally(at, hat(c.v, 1)); if (tay.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable) p.playSound(at, "item.hoe.till", 0.8f, 1.4f); }
        b.getWorld().dropItemNaturally(at, tao(c.v, MOC[k], cu == LIEM_NGOC && r.nextInt(100) < 20 ? 2 : 1)); HieuUng.hat(at, "HAPPY_VILLAGER", 10 + 6 * k, 0.4, 0.4, 0.4, 0.05);
        if (k >= 3) { HieuUng.vongXoan(at, "END_ROD", 1.2, 24, 2.2); at.getWorld().playSound(at, "block.amethyst_block.chime", 1.2f, 0.8f); T.gui(p, "&a✦ Hái được " + c.v.ten + " " + chuNam(MOC[k]) + "&a!"); }
        if (k >= 5) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6✦ &f" + p.getName() + " &7hái được " + c.v.ten + " " + chuNam(MOC[k]) + "&7!"));
        pl.themNghe(p, KyNghe.LINH_THUC, 4 + 4 * k); pl.nhiemVu.tien(p, NhiemVu.Viec.LINH_THAO, 1); BoCongPhap.ngo(pl, p, pl.kho.lay(p.getUniqueId()), BoCongPhap.LIEN, 3 + k);
    }
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH) public void tran(BlockFromToEvent e) { if (!nho.isEmpty() && laKhoi(e.getToBlock().getType()) && tai(e.getToBlock()) != null) e.setCancelled(true); }

    // ---------- Dược Viên ----------
    private static String ma(Block b) { return b.getWorld().getName() + ";" + b.getX() + ";" + b.getY() + ";" + b.getZ(); }
    private void xoaVuon(UUID chu, Block b) { NguoiChoi n = pl.kho.lay(chu); if (n != null && n.duocVien.remove(ma(b))) pl.kho.luu(n); }
    void trong(Player p, NguoiChoi n, ItemStack tay, Block nen, BlockFace mat) {
        if (nen == null || mat != BlockFace.UP) { T.gui(p, "&7Chuột phải lên mặt trên của khối đất để trồng."); return; } Block b = nen.getRelative(BlockFace.UP); VatPham v = giong(tay); if (!b.getType().isAir() || pl.khongGian.trongVungBaoVe(b.getLocation()) || cam(b.getWorld())) { T.gui(p, "&cChỗ này không trồng được."); return; }
        n.duocVien.removeIf(s -> { Block x = khoiCua(s); if (x == null || !x.getWorld().isChunkLoaded(x.getX() >> 4, x.getZ() >> 4)) return x == null; Cay c = tai(x); return nho.containsKey(o(x)) && c == null; });
        int max = (int) CanBang.so("linh-duoc.duoc-vien-toi-da", 27); if (n.duocVien.size() >= max) { T.gui(p, "&cDược Viên đã đủ &f" + max + " &cgốc, hái bớt rồi trồng tiếp."); return; } BlockData d = khoi(v, b); if (d == null) { T.gui(p, "&cĐất này không nuôi nổi " + v.ten + "&c."); return; }
        BlockPlaceEvent e = new BlockPlaceEvent(b, b.getState(), nen, new ItemStack(d.getMaterial()), p, true, EquipmentSlot.HAND); Bukkit.getPluginManager().callEvent(e); if (e.isCancelled() || !e.canBuild()) { T.gui(p, "&cNgươi không có quyền trồng ở đây."); return; }
        b.setBlockData(d, false); Cay c = new Cay(); c.x = b.getX(); c.y = b.getY(); c.z = b.getZ(); c.v = v; c.goc = 10; c.luc = System.currentTimeMillis(); c.chu = p.getUniqueId(); c.canh = true; List<Cay> l = nho.computeIfAbsent(o(b), k -> new ArrayList<>()); l.add(c); luu(b.getChunk(), l);
        n.duocVien.add(ma(b)); if (p.getGameMode() != GameMode.CREATIVE) tay.setAmount(tay.getAmount() - 1); pl.kho.luu(n); HieuUng.hat(b.getLocation().add(0.5, 0.4, 0.5), "HAPPY_VILLAGER", 12, 0.3, 0.3, 0.3, 0.02); p.playSound(b.getLocation(), "item.crop.plant", 1f, 1f); pl.thanhNho(p, "&aGieo xong " + v.ten + " &7(" + n.duocVien.size() + "/" + max + ")");
    }
    private static Block khoiCua(String s) { try { String[] a = s.split(";"); World w = Bukkit.getWorld(a[0]); return w == null ? null : w.getBlockAt(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3])); } catch (RuntimeException e) { return null; } }
    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Dược Viên (/duocvien)", 6); int o = 9;
        m.dat(4, Menu.o(Material.FLOWERING_AZALEA, "&a&lDược Viên của " + p.getName(), "&7Đang trồng: &f" + n.duocVien.size() + "/" + (int) CanBang.so("linh-duoc.duoc-vien-toi-da", 27), "&7Gốc trồng lớn nhanh gấp sáu lần ngoài hoang dã:", "&f" + T.so(CanBang.so("linh-duoc.nam-moi-gio-duoc-vien", 60)) + " năm mỗi giờ", "&7Người khác không hái được dược của ngươi"));
        for (String s : new ArrayList<>(n.duocVien)) {
            if (o >= 45) break; Block b = khoiCua(s); if (b == null) continue; boolean tai = b.getWorld().isChunkLoaded(b.getX() >> 4, b.getZ() >> 4) && nho.containsKey(new O(b.getWorld().getUID(), b.getX() >> 4, b.getZ() >> 4)); Cay c = tai ? tai(b) : null; String vt = "&8" + b.getWorld().getName() + " " + b.getX() + ", " + b.getY() + ", " + b.getZ();
            if (c == null) { m.dat(o++, Menu.o(Material.GRAY_DYE, "&7Gốc dược ở xa", vt, "&7Tới gần để xem và chăm")); continue; } int nam = tuoi(c); long gia = 5 + bac(nam) * 15L;
            m.dat(o++, Menu.o(c.v.mat, c.v.ten + " " + chuNam(nam), vt, "&7Tuổi thật: &f" + T.so(nam) + " năm", "&7Dưỡng dịch: &b" + gia + " hạ phẩm LT &7thêm &f" + T.so(them(nam)) + " năm", "&eBấm để tưới"), t -> { if (tuoi(c) >= 10_000) { T.gui(p, "&6Gốc dược đã vạn năm."); return; } if (!pl.truTien(p, n, gia, "LINH_THACH")) return; c.goc += them(nam); luu(b.getChunk(), nho.get(o(b))); pl.kho.luu(n); HieuUng.hat(b.getLocation().add(0.5, 0.5, 0.5), "HAPPY_VILLAGER", 14, 0.3, 0.4, 0.3, 0.05); menu(p); });
        }
        mua(m, p, n, 46, DUOC_SU, 40); mua(m, p, n, 47, LIEM_NGOC, 260); mua(m, p, n, 48, DAN_DUOC_LA_BAN, 120); mua(m, p, n, 50, HAT_LINH_DUOC, 12);
        m.dat(52, Menu.o(Material.BREWING_STAND, "&6Lò Luyện Đan"), t -> pl.luyenDan.menu(p)); pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
    private static int them(int nam) { return Math.max(10, nam / 20); }
    private void mua(Menu m, Player p, NguoiChoi n, int o, VatPham v, long gia) { m.dat(o, Menu.themDong(v == HAT_LINH_DUOC ? hat(LINH_THAO, 1) : v.tao(1), "", "&7Giá: &b" + gia + " hạ phẩm LT", "&eBấm để mua"), t -> { if (!pl.truTien(p, n, gia, "LINH_THACH")) return; pl.cho(p, v == HAT_LINH_DUOC ? hat(LINH_THAO, 1) : v.tao(1)); pl.kho.luu(n); p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.6f, 1.2f); }); }

    // ---------- la bàn dẫn dược ----------
    void doTim(Player p, int tuNam, double xa) {
        long gio = System.currentTimeMillis(); if (choLaBan.getOrDefault(p.getUniqueId(), 0L) > gio) { pl.thanhNho(p, "&7La bàn đang lặng kim, chờ " + (choLaBan.get(p.getUniqueId()) - gio + 999) / 1000 + "s"); return; } choLaBan.put(p.getUniqueId(), gio + 8000); Location l = p.getLocation(); record Thay(Cay c, double d) {} List<Thay> t = new ArrayList<>();
        nho.forEach((k, ds) -> { if (!k.w.equals(p.getWorld().getUID())) return; for (Cay c : ds) { double d = Math.sqrt(Math.pow(c.x + 0.5 - l.getX(), 2) + Math.pow(c.z + 0.5 - l.getZ(), 2)); if (d <= xa && tuoi(c) >= tuNam && c.chu == null) t.add(new Thay(c, d)); } });
        if (t.isEmpty()) { T.gui(p, "&7Kim la bàn quay loạn: trong " + T.so(xa) + " ô không có linh dược từ " + T.so(tuNam) + " năm."); p.playSound(l, "block.note_block.bass", 1f, 0.7f); return; } t.sort(Comparator.comparingDouble(Thay::d)); T.gui(p, "&b✦ La bàn cảm ứng &f" + t.size() + " &bgốc linh dược:");
        for (int i = 0; i < Math.min(3, t.size()); i++) { Cay c = t.get(i).c; T.gui(p, "&8" + (i + 1) + ". " + c.v.ten + " " + chuNam(tuoi(c)) + " &7cách &f" + T.so(t.get(i).d) + " ô &7hướng &e" + huong(c.x + 0.5 - l.getX(), c.z + 0.5 - l.getZ()) + " &8(" + c.x + ", " + c.y + ", " + c.z + ")"); }
        Cay c = t.get(0).c; p.playSound(l, "block.amethyst_block.resonate", 1f, 1.4f); new org.bukkit.scheduler.BukkitRunnable() { int k; public void run() {
            if (!p.isOnline() || ++k > 40 || p.getWorld() != l.getWorld()) { cancel(); return; } Location m = p.getEyeLocation(); Vector v = new Vector(c.x + 0.5 - m.getX(), c.y + 0.5 - m.getY(), c.z + 0.5 - m.getZ()); double d = v.length(); if (d < 2) { cancel(); return; } v.normalize(); for (double s = 1.5; s < Math.min(d, 9); s += 0.6) p.spawnParticle(Particle.END_ROD, m.clone().add(v.clone().multiply(s)).add(0, -0.4, 0), 1, 0, 0, 0, 0); } }.runTaskTimer(pl, 0, 5);
    }
    static String huong(double x, double z) { String[] h = {"Nam", "Tây Nam", "Tây", "Tây Bắc", "Bắc", "Đông Bắc", "Đông", "Đông Nam"}; return h[(int) Math.round(((Math.toDegrees(Math.atan2(-x, z)) % 360) + 360) % 360 / 45) % 8]; }

    // ---------- mỗi giây ----------
    void giay() {
        nhip++; for (Player p : Bukkit.getOnlinePlayers()) {
            Location l = p.getLocation(); UUID w = p.getWorld().getUID(); int cx = l.getBlockX() >> 4, cz = l.getBlockZ() >> 4; Block nhin = p.getTargetBlockExact(6, FluidCollisionMode.NEVER);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) { List<Cay> ds = nho.get(new O(w, cx + x, cz + z)); if (ds == null) continue; for (Cay c : new ArrayList<>(ds)) {
                double d2 = l.distanceSquared(new Location(l.getWorld(), c.x + 0.5, c.y, c.z + 0.5)); if (d2 > 40 * 40) continue; int nam = tuoi(c), k = bac(nam); Location g = new Location(l.getWorld(), c.x + 0.5, c.y + 0.5, c.z + 0.5);
                if (nhin != null && nhin.getX() == c.x && nhin.getY() == c.y && nhin.getZ() == c.z && tai(nhin) != null) pl.thanhNho(p, "&a❀ " + c.v.ten + " " + chuNam(nam) + " &8(" + T.so(nam) + ")" + (c.chu != null ? c.chu.equals(p.getUniqueId()) ? " &a[dược viên của ngươi]" : " &c[có chủ]" : ""));
                p.spawnParticle(Particle.VILLAGER_HAPPY, g, 1 + k, 0.3, 0.3, 0.3, 0); if (k >= 4) for (double y = 0; y < 3 + k; y += 0.5) p.spawnParticle(Particle.END_ROD, g.clone().add(0, y, 0), 1, 0.03, 0, 0.03, 0);
                if (k >= 4 && !c.canh && d2 < 24 * 24 && p.getGameMode() == GameMode.SURVIVAL) { c.canh = true; luu(g.getChunk(), ds); if (ThreadLocalRandom.current().nextDouble(100) < CanBang.so("linh-duoc.ti-le-yeu-thu-canh", 65)) canh(p, c, k, g); }
            } }
        }
    }
    private void canh(Player p, Cay c, int k, Location g) {
        EntityType t = switch (c.v) { case BANG_TAM_LIEN, TUYET_LIEN -> EntityType.STRAY; case TU_DUONG_HOA, HOA_LONG_THAO -> EntityType.HUSK; case HAI_LINH_THAO -> EntityType.DROWNED; case U_MINH_THAO, HUYET_SAM -> EntityType.CAVE_SPIDER; default -> EntityType.RAVAGER; }; YeuThu.He h = switch (c.v) { case BANG_TAM_LIEN, TUYET_LIEN, HAI_LINH_THAO -> YeuThu.He.THUY; case TU_DUONG_HOA, HOA_LONG_THAO -> YeuThu.He.HOA; case U_MINH_THAO, HUYET_SAM -> YeuThu.He.DOC; default -> YeuThu.He.THO; };
        if (!(g.getWorld().spawnEntity(g.clone().add(1, 0.2, 1), t) instanceof LivingEntity e)) return; e.setPersistent(false); e.setRemoveWhenFarAway(true); YeuThu.khongChay(e); int cg = k == 4 ? 1 : 2, ta = k == 4 ? 8 : k == 5 ? 2 : 6; pl.yeuThu.ganYeuThu(e, cg, ta, h, "&6Hộ Dược Yêu Thú", k >= 6 ? "BOSS" : "HAU_KY"); if (e instanceof Mob m) m.setTarget(p);
        g.getWorld().playSound(g, "entity.ravager.roar", 1.4f, 0.8f); HieuUng.hat(g, "EXPLOSION_LARGE", 4, 1, 0.5, 1, 0); T.gui(p, "&c⚠ Linh dược " + chuNam(MOC[k]) + " &cnào cũng có yêu thú canh giữ. Nó đã đánh hơi thấy ngươi!");
    }
    void quen(UUID id) { choLaBan.remove(id); }
    /** Cho lệnh kiểm tra: gieo ngay một gốc dưới chân. */
    String thu(Player p, VatPham v, int nam) { Block b = p.getLocation().getBlock(); BlockData d = khoi(v, b); if (d == null) return "Nền này không đỡ được cây"; b.setBlockData(d, false); Cay c = new Cay(); c.x = b.getX(); c.y = b.getY(); c.z = b.getZ(); c.v = v; c.goc = nam; c.luc = System.currentTimeMillis(); List<Cay> l = nho.computeIfAbsent(o(b), k -> new ArrayList<>()); l.add(c); luu(b.getChunk(), l); return "Đã gieo " + v.ten + " " + chuNam(nam); }
    int soCay() { return nho.values().stream().mapToInt(List::size).sum(); }
}
