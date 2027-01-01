package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.boss.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import java.io.*;
import java.nio.file.*;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Năm bí cảnh (v1.19.0). Mỗi lượt là một đấu trường riêng, dựng lúc mở trong world trống tutien_bi_canh.
 * World này là vùng tạm của plugin: dữ liệu khối bị xóa mỗi lần khởi động nên không ai nên xây hay cất đồ ở đây.
 */
final class BiCanh implements Listener {
    private static final int R = 26, Y = 80, CACH = 512;
    record Boss(EntityType type, String ten, int cg, int tang, YeuThu.He he, double to) {}
    record Canh(String ma, String ten, String khu, int min, int max, int phut, int choPhut, VatPham lenh, long gia, double tiLeBot, List<YeuThu.MauQuai> quai, Boss boss, List<DoRoi> roi) {}
    private enum Pha { XAY, CHO, DOT, BOSS, XONG }
    private static final class Phong { int so; Canh c; Location tam; Pha pha = Pha.XAY; final Set<UUID> nguoi = new LinkedHashSet<>(); String chu; long mo, het, moc, batDau, choChieu; int dot; final Set<LivingEntity> quai = new HashSet<>(); LivingEntity boss; double heSoDon = 1; boolean goiThem; BossBar thanh; }
    private final TuTienPlugin pl; private final Map<String, Canh> ds = new LinkedHashMap<>(); private final List<Phong> phong = new ArrayList<>(); private final Map<UUID, Location> hoiSinh = new HashMap<>();
    private final Random r = new Random(); private ConfigurationSection ch = new YamlConfiguration(); private World world; private int soPhong; private final File fBxh; private final YamlConfiguration bxh;

    BiCanh(TuTienPlugin pl) { this.pl = pl; fBxh = new File(pl.getDataFolder(), "bi_canh_bxh.yml"); bxh = YamlConfiguration.loadConfiguration(fBxh); }
    void tai() {
        File f = new File(pl.getDataFolder(), "bi_canh.yml"); if (!f.exists()) pl.saveResource("bi_canh.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f); ch = y.getConfigurationSection("chung"); if (ch == null) ch = y.createSection("chung");
        ds.clear(); ConfigurationSection b = y.getConfigurationSection("bi-canh"); if (b == null) return;
        for (String k : b.getKeys(false)) try {
            ConfigurationSection c = b.getConfigurationSection(k), s = c.getConfigurationSection("boss"); String noi = "bi_canh.yml/" + k; int[] md = {YeuThu.bac(c.getInt("canh-gioi-min", 1), c.getInt("tang-min", 1)), YeuThu.bac(c.getInt("canh-gioi-max", 1), c.getInt("tang-max", 9))};
            VatPham l = VatPham.tim(c.getString("lenh-bai")); if (l == null) throw new IllegalArgumentException("lenh-bai sai");
            Map<String, Object> bs = s != null ? s.getValues(false) : Map.of(); if (bs.isEmpty()) throw new IllegalArgumentException("thiếu boss");
            Boss boss = new Boss(EntityType.valueOf(bs.get("type").toString()), String.valueOf(bs.get("ten")), s.getInt("cg", 1), s.getInt("tang", 9), YeuThu.He.tim(s.getString("he")), s.getDouble("to", 1.5));
            List<YeuThu.MauQuai> q = pl.yeuThu.docQuai(c.getMapList("quai"), md, noi); if (q.isEmpty()) throw new IllegalArgumentException("thiếu quái");
            ds.put(k, new Canh(k, c.getString("ten", k), c.getString("khu", "TIEN_PHU"), md[0], md[1], c.getInt("thoi-gian-phut", 20), c.getInt("hoi-chieu-vao-phut", 60), l, c.getLong("gia-lenh-bai", 100), c.getDouble("ti-le-bot", 25), q, boss, DoRoi.doc(pl, c.getMapList("drop-doc-quyen"), noi)));
        } catch (RuntimeException e) { pl.getLogger().warning("bi_canh.yml: bỏ qua " + k + ": " + e.getMessage()); }
    }
    boolean trongBiCanh(World w) { return w != null && w == world; }
    private String tenWorld() { String s = ch.getString("world", "tutien_bi_canh"); return s.matches("[a-z0-9_]{3,40}") && !s.equals("world") ? s : "tutien_bi_canh"; }
    /** World trống có điểm sinh cố định: thiếu nó server phải dò cả trăm chunk tìm chỗ đứng và đơ hơn 10 giây. */
    private static final class Rong extends ChunkGenerator { @Override public Location getFixedSpawnLocation(World w, Random r) { return new Location(w, 0.5, Y + 1, 0.5); } }
    /** Dựng sẵn world lúc server vừa bật để người mở bí cảnh đầu tiên không làm giật server. */
    void chuanBi() { if (!ds.isEmpty()) { long t = System.currentTimeMillis(); if (moWorld() != null) pl.getLogger().info("World bí cảnh sẵn sàng (" + (System.currentTimeMillis() - t) + " ms)."); } }
    private World moWorld() {
        if (world != null) return world; String ten = tenWorld(); if (Bukkit.getWorld(ten) != null) { pl.getLogger().severe("World " + ten + " đang được dùng, đổi chung.world trong bi_canh.yml."); return null; }
        File thu = new File(Bukkit.getWorldContainer(), ten), dau = new File(thu, ".tutien-tam");
        if (thu.exists() && !dau.exists()) { pl.getLogger().severe("Thư mục " + ten + " không phải do TuTien tạo, không đụng vào. Đổi chung.world trong bi_canh.yml."); return null; }
        for (String s : new String[]{"region", "entities", "poi"}) xoaThuMuc(new File(thu, s).toPath());
        World w = new WorldCreator(ten).generator(new Rong()).environment(World.Environment.NORMAL).generateStructures(false).createWorld(); if (w == null) return null;
        try { dau.createNewFile(); } catch (IOException ignored) {}
        w.setAutoSave(false); w.setTime(18000); w.setStorm(false); w.setDifficulty(Difficulty.HARD);
        w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false); w.setGameRule(GameRule.DO_WEATHER_CYCLE, false); w.setGameRule(GameRule.DO_MOB_SPAWNING, false); w.setGameRule(GameRule.MOB_GRIEFING, false); w.setGameRule(GameRule.KEEP_INVENTORY, ch.getBoolean("giu-do-khi-chet", true)); w.setGameRule(GameRule.DO_FIRE_TICK, false);
        return world = w;
    }
    private static void xoaThuMuc(Path p) { if (!Files.isDirectory(p)) return; try (var s = Files.walk(p)) { for (Path x : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(x); } catch (IOException ignored) {} }

    // ---------- vào ra ----------
    private Phong cua(UUID id) { for (Phong x : phong) if (x.nguoi.contains(id)) return x; return null; }
    private boolean moTuDo() { return ch.getIntegerList("gio-mo-tu-do").contains(java.time.LocalTime.now().getHour()); }
    private String khongVaoDuoc(Player p, NguoiChoi n, Canh c) {
        if (n == null || n.canhGioi < 1) return "&cPhàm nhân bước vào bí cảnh chỉ có chết."; int b = YeuThu.bac(n.canhGioi, n.tang);
        if (b < c.min || b > c.max) return "&cCảnh giới không hợp: " + c.ten + " &cchỉ nhận " + khoang(c) + "&c.";
        if (cua(p.getUniqueId()) != null) return "&cĐang ở trong bí cảnh rồi."; if (pl.doKiep.dang(p)) return "&cĐang độ kiếp!";
        long con = n.biCanhCho.getOrDefault(c.ma, 0L) - System.currentTimeMillis(); return !n.boHoiChieu && con > 0 ? "&cKhí tức bí cảnh còn bài xích ngươi " + (con / 60000 + 1) + " phút." : null;
    }
    private static String khoang(Canh c) { return BiTich.tenCanhGioi((c.min - 1) / 9 + 1, (c.min - 1) % 9 + 1) + " - " + BiTich.tenCanhGioi((c.max - 1) / 9 + 1, (c.max - 1) % 9 + 1); }

    void mo(Player p, String ma) {
        Canh c = ds.get(ma); NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (c == null) { T.gui(p, "&cBí cảnh này chưa mở trên server."); return; }
        String loi = khongVaoDuoc(p, n, c); if (loi != null) { T.gui(p, loi); return; }
        for (Phong x : phong) if (x.c == c && x.pha != Pha.XONG && x.nguoi.size() < ch.getInt("toi-da-nguoi", 4) && System.currentTimeMillis() - x.mo < ch.getLong("cho-vao-giay", 60) * 1000) { vao(p, n, x); return; }
        if (moWorld() == null) { T.gui(p, "&cKhông dựng được bí cảnh, báo OP xem log."); return; }
        if (!moTuDo() && !pl.truVatPham(p, c.lenh, 1)) { T.gui(p, "&cCần 1 " + c.lenh.ten + "&c, mua ở Bí Cảnh Sứ Giả hoặc chờ giờ mở cửa."); return; }
        Phong x = new Phong(); x.so = soPhong++; x.c = c; x.chu = p.getName(); x.mo = System.currentTimeMillis(); x.het = x.mo + c.phut * 60_000L; x.tam = new Location(world, x.so * CACH + 0.5, Y + 1, 0.5);
        x.thanh = Bukkit.createBossBar(T.c(c.ten), BarColor.PURPLE, BarStyle.SEGMENTED_10); phong.add(x); T.gui(p, "&dKhông gian vặn xoắn, " + c.ten + " &dđang mở..."); xay(x, () -> { x.pha = Pha.CHO; x.moc = System.currentTimeMillis() + 8000; x.batDau = x.moc; for (UUID u : x.nguoi) { Player q = Bukkit.getPlayer(u); if (q != null) dua(q, x); } });
        vao(p, n, x);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d✦ &f" + p.getName() + " &7mở " + c.ten + "&7! Đủ cảnh giới thì vào theo trong " + ch.getLong("cho-vao-giay", 60) + " giây: &f/bicanh"));
    }
    private void vao(Player p, NguoiChoi n, Phong x) {
        x.nguoi.add(p.getUniqueId()); if (!n.boHoiChieu) n.biCanhCho.put(x.c.ma, System.currentTimeMillis() + x.c.choPhut * 60_000L);
        Location l = p.getLocation(); if (!trongBiCanh(l.getWorld())) n.veTuBiCanh = l.getWorld().getName() + "," + l.getX() + "," + l.getY() + "," + l.getZ() + "," + l.getYaw() + "," + l.getPitch();
        pl.kho.luu(n); if (x.pha != Pha.XAY) dua(p, x);
    }
    private void dua(Player p, Phong x) {
        pl.tuLuyen.dung(p, null); pl.phiHanh.tat(p, null); pl.donQuang.tat(p, null, false); double g = r.nextDouble() * Math.PI * 2;
        p.teleport(tron(x.tam, 4, g, 0)); x.thanh.addPlayer(p); p.sendTitle(T.c(x.c.ten), T.c("&7" + x.c.phut + " phút · chết là bị đẩy ra"), 10, 60, 15); p.playSound(p.getLocation(), "block.end_portal.spawn", 0.6f, 1.3f);
    }
    private Location choVe(NguoiChoi n) {
        if (n != null && n.veTuBiCanh != null) try { String[] s = n.veTuBiCanh.split(","); World w = Bukkit.getWorld(s[0]); if (w != null) return new Location(w, Double.parseDouble(s[1]), Double.parseDouble(s[2]), Double.parseDouble(s[3]), Float.parseFloat(s[4]), Float.parseFloat(s[5])); } catch (RuntimeException ignored) {}
        return Bukkit.getWorlds().get(0).getSpawnLocation();
    }
    /** Rời bí cảnh, về đúng chỗ đứng trước khi vào. */
    boolean ve(Player p) {
        Phong x = cua(p.getUniqueId()); NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (x == null && !trongBiCanh(p.getWorld())) return false;
        roi(p, x); Location l = choVe(n); if (n != null) { n.veTuBiCanh = null; pl.kho.luu(n); } p.setFallDistance(0); p.teleport(l); return true;
    }
    private void roi(Player p, Phong x) { if (x == null) return; x.nguoi.remove(p.getUniqueId()); x.thanh.removePlayer(p); }
    /** Vào game mà lần trước thoát giữa bí cảnh: đưa về chỗ cũ. */
    void vaoGame(Player p, NguoiChoi n) { if (n.veTuBiCanh == null) return; Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline() && cua(p.getUniqueId()) == null && n.veTuBiCanh != null) { p.teleport(choVe(n)); n.veTuBiCanh = null; pl.kho.luu(n); } }, 5L); }
    void thoatGame(Player p) { roi(p, cua(p.getUniqueId())); }

    // ---------- đấu trường ----------
    private record Bo(Material[] san, Material tuong, Material tuong2, Material den, Material cot) {}
    private static Bo bo(String khu) {
        return switch (khu) {
            case "THAO_DUOC" -> new Bo(new Material[]{Material.GRASS_BLOCK, Material.GRASS_BLOCK, Material.MOSS_BLOCK, Material.PODZOL}, Material.MOSSY_COBBLESTONE, Material.OAK_LEAVES, Material.SHROOMLIGHT, Material.OAK_LOG);
            case "CHIEN_TRUONG" -> new Bo(new Material[]{Material.COARSE_DIRT, Material.GRAVEL, Material.COARSE_DIRT, Material.CRACKED_STONE_BRICKS}, Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.GLOWSTONE, Material.BONE_BLOCK);
            case "HOA_DIEM" -> new Bo(new Material[]{Material.BLACKSTONE, Material.NETHERRACK, Material.BLACKSTONE, Material.BASALT}, Material.POLISHED_BLACKSTONE_BRICKS, Material.NETHER_BRICKS, Material.SHROOMLIGHT, Material.CRYING_OBSIDIAN);
            case "HON_UYEN" -> new Bo(new Material[]{Material.SOUL_SOIL, Material.SCULK, Material.DEEPSLATE_TILES, Material.SOUL_SOIL}, Material.DEEPSLATE_BRICKS, Material.SCULK, Material.VERDANT_FROGLIGHT, Material.CHISELED_DEEPSLATE);
            default -> new Bo(new Material[]{Material.SMOOTH_QUARTZ, Material.CALCITE, Material.QUARTZ_BRICKS, Material.SMOOTH_QUARTZ}, Material.QUARTZ_BRICKS, Material.CHISELED_QUARTZ_BLOCK, Material.SEA_LANTERN, Material.QUARTZ_PILLAR);
        };
    }
    /** Dựng rải theo tick: sàn tròn, tường vây, cột và cảnh trí theo từng khu. */
    private void xay(Phong x, Runnable xong) {
        Bo b = bo(x.c.khu); Random q = new Random(x.c.khu.hashCode()); int ox = x.so * CACH; List<int[]> cot = new ArrayList<>(); for (int i = 0; i < 8; i++) { double g = i * Math.PI / 4 + 0.2; cot.add(new int[]{(int) Math.round(Math.cos(g) * 17), (int) Math.round(Math.sin(g) * 17), 5 + q.nextInt(5)}); }
        new BukkitRunnable() { int i = -R - 1; @Override public void run() {
            for (int k = 0; k < 4 && i <= R + 1; k++, i++) for (int z = -R - 1; z <= R + 1; z++) {
                double d = Math.sqrt(i * i + z * z); if (d > R + 1.2) continue; boolean vien = d > R - 0.6;
                dat(ox + i, Y, z, b.san[q.nextInt(4)]); dat(ox + i, Y - 1, z, b.tuong); if (d < R * 0.7) dat(ox + i, Y - 2, z, b.tuong); if (d < R * 0.4) dat(ox + i, Y - 3, z, b.tuong2);
                if (vien) { int cao = 5 + (int) (2 * Math.sin(Math.atan2(z, i) * 9)); for (int y = 1; y <= cao; y++) dat(ox + i, Y + y, z, q.nextInt(4) == 0 ? b.tuong2 : b.tuong); for (int y = cao + 1; y <= 16; y++) dat(ox + i, Y + y, z, Material.BARRIER); }
                else if (Math.abs(i % 7) == 3 && Math.abs(z % 7) == 3) dat(ox + i, Y, z, b.den);
                else if (d > 6 && q.nextInt(100) < 7) canhTri(x.c.khu, ox + i, z, q);
            }
            if (i <= R + 1) return; cancel();
            for (int[] c : cot) { for (int y = 1; y <= c[2]; y++) dat(ox + c[0], Y + y, c[1], b.cot); dat(ox + c[0], Y + c[2] + 1, c[1], b.den); if (x.c.khu.equals("THAO_DUOC")) for (int a = -2; a <= 2; a++) for (int e = -2; e <= 2; e++) for (int y = 0; y < 3; y++) if (Math.abs(a) + Math.abs(e) + y < 4 && (a != 0 || e != 0)) dat(ox + c[0] + a, Y + c[2] + y, c[1] + e, Material.OAK_LEAVES); }
            xong.run();
        } }.runTaskTimer(pl, 1, 1);
    }
    private void canhTri(String khu, int x, int z, Random q) {
        Material m = switch (khu) {
            case "THAO_DUOC" -> new Material[]{Material.BLUE_ORCHID, Material.FERN, Material.ALLIUM, Material.AZALEA, Material.POPPY}[q.nextInt(5)];
            case "CHIEN_TRUONG" -> new Material[]{Material.IRON_BARS, Material.BONE_BLOCK, Material.DEAD_BUSH, Material.COBBLESTONE_WALL}[q.nextInt(4)];
            case "HOA_DIEM" -> q.nextInt(3) == 0 ? Material.POLISHED_BLACKSTONE_WALL : null;
            case "HON_UYEN" -> q.nextInt(2) == 0 ? Material.SOUL_LANTERN : Material.DEEPSLATE_BRICK_WALL;
            default -> q.nextInt(3) == 0 ? Material.QUARTZ_SLAB : null;
        };
        if (m == null) return; if (m == Material.DEAD_BUSH) dat(x, Y, z, Material.COARSE_DIRT); if (khu.equals("THAO_DUOC")) dat(x, Y, z, Material.GRASS_BLOCK); dat(x, Y + 1, z, m);
    }
    private void dat(int x, int y, int z, Material m) { var b = world.getBlockAt(x, y, z); b.setType(m, false); if (b.getBlockData() instanceof Leaves l) { l.setPersistent(true); b.setBlockData(l, false); } }

    // ---------- nhịp từng giây ----------
    private List<Player> trong(Phong x) { List<Player> l = new ArrayList<>(); for (UUID u : x.nguoi) { Player p = Bukkit.getPlayer(u); if (p != null && !p.isDead() && trongBiCanh(p.getWorld())) l.add(p); } return l; }
    void giay() {
        long gio = System.currentTimeMillis();
        for (Phong x : new ArrayList<>(phong)) {
            if (x.pha == Pha.XAY) continue; List<Player> ng = trong(x); if (x.nguoi.isEmpty()) { dong(x); continue; }
            if (gio >= x.het) { if (x.pha != Pha.XONG) for (Player p : ng) T.gui(p, "&cHết thời gian, bí cảnh khép lại!"); dong(x); continue; }
            for (Player p : ng) { Location l = p.getLocation(); if (l.getY() < Y - 6 || Math.pow(l.getX() - x.tam.getX(), 2) + Math.pow(l.getZ() - x.tam.getZ(), 2) > (R + 1.5) * (R + 1.5) || l.getY() > Y + 40) { p.setFallDistance(0); p.teleport(x.tam); } }
            x.quai.removeIf(e -> !e.isValid() || e.isDead());
            for (LivingEntity e : x.quai) { if (e.getLocation().getY() < Y - 5 || e.getLocation().distanceSquared(x.tam) > 40 * 40) e.teleport(x.tam); if (e instanceof Mob m && (!(m.getTarget() instanceof Player) || m.getTarget().isDead()) && !ng.isEmpty()) m.setTarget(ng.get(r.nextInt(ng.size()))); }
            String con = " &8| &7" + (x.het - gio) / 60000 + ":" + String.format("%02d", (x.het - gio) / 1000 % 60); int dotMax = Math.max(1, ch.getInt("so-dot", 4));
            switch (x.pha) {
                case CHO -> { x.thanh.setTitle(T.c(x.c.ten + " &7bắt đầu sau &f" + Math.max(0, (x.moc - gio) / 1000) + "s")); if (gio >= x.moc) { x.pha = Pha.DOT; dot(x, ng); } }
                case DOT -> { x.thanh.setTitle(T.c(x.c.ten + " &7| Đợt &f" + x.dot + "/" + dotMax + " &7| Còn &c" + x.quai.size() + con)); x.thanh.setProgress(Math.min(1, x.dot / (double) dotMax));
                    if (x.quai.isEmpty() || gio - x.moc > 90_000 && x.dot < dotMax) { if (x.dot >= dotMax) goiBoss(x, ng); else dot(x, ng); } }
                case BOSS -> { if (x.boss == null || x.boss.isDead() || !x.boss.isValid()) { if (x.boss != null && !x.boss.isDead()) goiBoss(x, ng); break; } double max = pl.mauToiDa2(x.boss); x.thanh.setColor(BarColor.RED); x.thanh.setTitle(T.c(x.c.boss.ten + con)); x.thanh.setProgress(Math.max(0, Math.min(1, x.boss.getHealth() / max))); if (!ng.isEmpty()) bossDanh(x, ng, gio, max); }
                case XONG -> { x.thanh.setTitle(T.c("&aVượt ải! &7Rời bí cảnh sau &f" + Math.max(0, (x.moc - gio) / 1000) + "s")); if (gio >= x.moc) dong(x); }
                default -> {}
            }
        }
    }
    private Location cho(Phong x) { for (int i = 0; i < 30; i++) { Location l = tron(x.tam, 9 + r.nextDouble() * 12, r.nextDouble() * Math.PI * 2, 0); if (YeuThu.dungDuoc(world, l.getBlockX(), l.getBlockY(), l.getBlockZ())) return l; } return x.tam.clone(); }
    private void dot(Phong x, List<Player> ng) {
        x.dot++; x.moc = System.currentTimeMillis(); int so = 4 + x.dot + 2 * Math.max(0, ng.size() - 1);
        for (int i = 0; i < so; i++) { YeuThu.MauQuai m = pl.yeuThu.chon(x.c.quai); them(x, r.nextDouble() * 100 < x.c.tiLeBot ? pl.tanTu.sinh(cho(x), x.c.khu.equals("HON_UYEN") ? TanTuBot.Phe.MA : TanTuBot.Phe.DAO_BINH, pl.yeuThu.tuViMau(m)) : pl.yeuThu.sinhMau(cho(x), m, pl.yeuThu.tuViMau(m))); }
        for (Player p : ng) { p.sendTitle("", T.c("&7Đợt &c" + x.dot), 5, 25, 5); p.playSound(p.getLocation(), "event.raid.horn", 3f, 1f); }
    }
    private void them(Phong x, LivingEntity e) { if (e == null) return; e.setPersistent(false); e.setRemoveWhenFarAway(false); e.addScoreboardTag("tt_bi_canh"); x.quai.add(e); HieuUng.hat(cong(e.getLocation(), 0, 1, 0), "PORTAL", 30, 0.4, 0.8, 0.4, 0.3); }
    private void goiBoss(Phong x, List<Player> ng) {
        x.pha = Pha.BOSS; x.choChieu = System.currentTimeMillis() + 6000; Boss b = x.c.boss; Location l = cong(x.tam, 0, 0.2, 8); if (!(world.spawnEntity(l, b.type) instanceof LivingEntity e)) return;
        YeuThu.khongChay(e); pl.yeuThu.ganYeuThu(e, b.cg, b.tang, b.he, ChatColor.stripColor(T.c(b.ten)), "BOSS"); e.setCustomName(T.c(b.ten)); them(x, e); x.boss = e; if (e instanceof Mob m) m.setAware(true);
        thuocTinh(e, "scale", b.to, false); double muon = pl.mauToiDa2(e) * ch.getDouble("mau-boss-nhan", 4) * (1 + ch.getDouble("mau-boss-moi-nguoi", 0.6) * Math.max(0, ng.size() - 1));
        pl.datMauThuc(e, pl.yeuThu.mauThuc(e) * muon / Math.max(1, pl.mauToiDa2(e))); thuocTinh(e, "max_health", Math.min(2048, muon), false); e.setHealth(pl.mauToiDa2(e)); x.heSoDon = 1; // máu thực đã nằm ở datMauThuc
        thuocTinh(e, "knockback_resistance", 0.9, false); world.strikeLightningEffect(l); for (Player p : ng) { p.sendTitle(T.c(b.ten), T.c("&7thức tỉnh"), 8, 45, 10); p.playSound(p.getLocation(), "entity.wither.spawn", 0.8f, 0.8f); }
    }
    private static void thuocTinh(LivingEntity e, String k, double v, boolean nhan) { var a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(k)); if (a == null) a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic." + k)); var i = a == null ? null : e.getAttribute(a); if (i != null) i.setBaseValue(nhan ? i.getBaseValue() * v : v); }
    private double stBoss(Phong x) { int cg = x.c.boss.cg, t = x.c.boss.tang; return pl.yeuThu.donChieu(cg, t, ch.getDouble("boss-don-phan-tram", 22) / 100); }
    /** Boss luân phiên thiên giáng theo từng người và sóng chấn quanh thân; dưới nửa máu gọi thêm quân một lần. */
    private void bossDanh(Phong x, List<Player> ng, long gio, double max) {
        LivingEntity b = x.boss; if (!x.goiThem && b.getHealth() < max / 2) { x.goiThem = true; for (int i = 0; i < 3 + ng.size(); i++) { YeuThu.MauQuai m = pl.yeuThu.chon(x.c.quai); them(x, pl.yeuThu.sinhMau(cho(x), m, pl.yeuThu.tuViMau(m))); } for (Player p : ng) T.gui(p, x.c.boss.ten + " &cgầm lên, gọi thêm thuộc hạ!"); }
        if (gio < x.choChieu) return; x.choChieu = gio + (b.getHealth() < max / 2 ? 5000 : 7000); double st = stBoss(x); int mau = switch (x.c.boss.he) { case HOA -> 0xFF5020; case DOC -> 0x40D040; case AM -> 0x9040FF; case LOI -> 0x70C8FF; default -> 0xE0A040; }; PhapTuong pt = pl.phapThuat.pt;
        if (r.nextBoolean()) for (Player p : ng) { Location l = PhapThuat.san(p.getLocation()); pt.dien(p, null, 40, c -> {
            if (c.t == 0) { for (int i = 0; i < 3; i++) c.vat(switch (x.c.boss.he) { case HOA -> Material.MAGMA_BLOCK; case DOC -> Material.SLIME_BLOCK; case AM -> Material.CRYING_OBSIDIAN; case LOI -> Material.SEA_LANTERN; default -> Material.GOLD_BLOCK; }, l, mau); c.tieng(l, "block.note_block.bell", 1.4, 0.6); }
            if (c.t < 28 && c.t % 3 == 0) { vong(cong(l, 0, 0.15, 0), 3.4, mau, 1.7f, 30, c.t * 0.05); vong(cong(l, 0, 0.15, 0), 3.4 * c.doan(0, 28), 0xFFFFFF, 1.1f, 20, 0); }
            double k = vut(c.doan(14, 28)), s = 1.5 * em(c.doan(6, 14)) * (1 - em(c.doan(32, 40))); for (int i = 0; i < 3; i++) c.vat.get(i).dat(cong(l, 0, 13 * (1 - k) + 0.6 + i * 1.1, 0), new org.joml.Quaternionf().rotateY(c.t * 0.2f + i).rotateX(i * 0.3f), s * (1 - i * 0.22));
            if (c.t == 28 && b.isValid()) { c.tieng(l, "entity.generic.explode", 1.2, 0.8); HieuUng.hat(l, "EXPLOSION_LARGE", 5, 1.4, 0.3, 1.4, 0); for (Player q : trong(x)) if (q.getLocation().distanceSquared(l) < 3.4 * 3.4) q.damage(pl.raTim(q, st), b); }
        }); }
        else { Location l = PhapThuat.san(b.getLocation()); Player p = ng.get(0); pt.dien(p, null, 46, c -> { // chấn quanh thân: đứng xa hơn 8 ô thì an toàn
            if (c.t == 0) c.tieng(l, "entity.ravager.roar", 1.5, 0.7); if (c.t < 30 && c.t % 3 == 0) tranDo(cong(l, 0, 0.15, 0), 8, 6, c.t * 0.04, mau, 0xFFFFFF);
            if (c.t == 30 && b.isValid()) { c.tieng(l, "entity.warden.sonic_boom", 1.2, 0.8); for (Player q : trong(x)) if (q.getLocation().distanceSquared(l) < 64) q.damage(pl.raTim(q, st * 1.3), b); } if (c.t >= 30) vong(cong(l, 0, 0.3, 0), 1 + (c.t - 30) * 0.5, mau, 2.2f, 44, 0);
        }); }
    }
    /** Boss ngã: mỗi người trong phòng quay bảng rơi độc quyền riêng, đồ vào thẳng túi. */
    private void thang(Phong x) {
        long gio = System.currentTimeMillis(), giay = Math.max(1, (gio - x.batDau) / 1000); x.pha = Pha.XONG; x.moc = gio + 60_000; x.het = Math.max(x.het, x.moc + 5000); x.boss = null; x.quai.forEach(Entity::remove); x.quai.clear(); x.thanh.setColor(BarColor.GREEN); x.thanh.setProgress(1); List<String> ten = new ArrayList<>();
        for (UUID u : x.nguoi) { Player p = Bukkit.getPlayer(u); if (p == null || !trongBiCanh(p.getWorld())) continue; ten.add(p.getName()); List<String> qua = new ArrayList<>();
            for (DoRoi d : x.c.roi) { ItemStack i = d.quay(pl); if (i == null) continue; String t = i.getItemMeta() != null && i.getItemMeta().hasDisplayName() ? i.getItemMeta().getDisplayName() : d.ma(); qua.add(t + (i.getAmount() > 1 ? " &fx" + i.getAmount() : "")); pl.cho(p, i); if (d.tiLe() <= 5) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&d✦ &f" + p.getName() + " &7đoạt được " + t + " &7trong " + x.c.ten + "&7!")); }
            HieuUng.dotPha(p); p.sendTitle(T.c("&6&lVƯỢT ẢI"), T.c(x.c.ten + " &f" + giay / 60 + ":" + String.format("%02d", giay % 60)), 8, 60, 15); T.gui(p, "&aChiến lợi phẩm: " + (qua.isEmpty() ? "&7không có gì" : String.join("&7, ", qua))); }
        if (ten.isEmpty()) return; List<Map<?, ?>> l = new ArrayList<>(bxh.getMapList(x.c.ma)); l.add(Map.of("giay", giay, "ten", String.join(", ", ten))); l.sort(Comparator.comparingLong(m -> ((Number) m.get("giay")).longValue())); bxh.set(x.c.ma, l.subList(0, Math.min(5, l.size()))); try { bxh.save(fBxh); } catch (IOException e) { pl.getLogger().warning("Không lưu được bi_canh_bxh.yml: " + e.getMessage()); }
    }
    private void dong(Phong x) {
        phong.remove(x); x.quai.forEach(Entity::remove); for (UUID u : new ArrayList<>(x.nguoi)) { Player p = Bukkit.getPlayer(u); if (p != null && !p.isDead()) ve(p); } x.thanh.removeAll();
        if (world != null) for (Entity e : world.getNearbyEntities(x.tam, 60, 60, 60)) if (!(e instanceof Player)) e.remove();
    }
    void tatHet() { for (Phong x : new ArrayList<>(phong)) dong(x); if (world != null) { for (Player p : world.getPlayers()) ve(p); Bukkit.unloadWorld(world, false); world = null; } }

    // ---------- /bicanh ----------
    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Bí Cảnh (/bicanh)", 5); int o = 11; boolean free = moTuDo(); if (cua(p.getUniqueId()) != null) m.dat(31, Menu.o(Material.BARRIER, "&cRời bí cảnh", "&7Về chỗ cũ, không vào lại được lượt này"), t -> { p.closeInventory(); ve(p); });
        for (Canh c : ds.values()) {
            if (o > 15) break; String loi = khongVaoDuoc(p, n, c); int co = pl.demVatPham(p, c.lenh); Phong ds = phong.stream().filter(x -> x.c == c && x.pha != Pha.XONG && System.currentTimeMillis() - x.mo < ch.getLong("cho-vao-giay", 60) * 1000).findFirst().orElse(null); List<String> d = new ArrayList<>(List.of("&7Cảnh giới: &f" + khoang(c), "&7Thời hạn: &f" + c.phut + " phút &7| Hồi: &f" + c.choPhut + " phút", "&7Boss: " + c.boss.ten, "", "&6Đồ độc quyền:"));
            for (DoRoi x : c.roi) if (d.size() < 14) { VatPham v = VatPham.tim(x.ma()); String t = v != null ? v.ten : tenDo(x.ma()); d.add("&7• " + t + " &8" + T.so(x.tiLe()) + "%"); }
            d.add(""); List<Map<?, ?>> top = bxh.getMapList(c.ma); if (!top.isEmpty()) { long s = ((Number) top.get(0).get("giay")).longValue(); d.add("&eNhanh nhất: &f" + s / 60 + ":" + String.format("%02d", s % 60) + " &7" + top.get(0).get("ten")); }
            d.add(ds != null ? "&a" + ds.chu + " đang mở, vào theo miễn phí" : free ? "&aGiờ mở cửa: vào miễn phí" : "&7Lệnh bài: &f" + co + " &8(mua " + c.gia + " LT)"); d.add(loi != null ? loi : "&eTrái: vào bí cảnh"); d.add("&ePhải: mua lệnh bài");
            m.dat(o++, Menu.o(c.lenh.mat, c.ten, d.toArray(String[]::new)), t -> { if (t.isRightClick()) { if (pl.truTien(p, n, c.gia, "LINH_THACH")) { pl.cho(p, c.lenh.tao(1)); pl.kho.luu(n); T.gui(p, "&aĐã mua " + c.lenh.ten); menu(p); } } else { p.closeInventory(); mo(p, c.ma); } });
        }
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p)); m.dat(4, Menu.o(Material.CLOCK, "&dGiờ mở cửa tự do", "&7Mỗi ngày: &f" + String.join(", ", ch.getIntegerList("gio-mo-tu-do").stream().map(x -> x + "h").toList()), "&7Kéo dài 60 phút, không cần lệnh bài", "&7Tối đa " + ch.getInt("toi-da-nguoi", 4) + " người một lượt")); pl.giaoDien.vien(m, 5); p.openInventory(m.getInventory());
    }
    private static String tenDo(String ma) { try { return "&e" + PhapKhi.Loai.valueOf(ma).ten; } catch (IllegalArgumentException e) { return ma.startsWith("PHAP_BAO") ? "&dPháp Bảo " + PhaBao.Pham.valueOf(ma.split(":")[1]).ten + " trở lên" : ma.startsWith("VAN_HON") ? "&5Hồn Phiên" : ma.startsWith("TRUNG_HAP") ? "&6Phệ Kim Trùng Hạp" : ma.startsWith("BI_TICH") ? "&bBí Tịch Độn Quang" : ma; } }
    String theoLenhBai(VatPham v) { for (Canh c : ds.values()) if (c.lenh == v) return c.ma; return null; }
    /** Lệnh OP: nhảy tới đợt kế hoặc boss để thử nhanh. */
    void boQua(Player p) { Phong x = cua(p.getUniqueId()); if (x == null) { T.gui(p, "&cKhông ở trong bí cảnh."); return; } for (LivingEntity e : new ArrayList<>(x.quai)) if (e != x.boss) e.remove(); if (x.pha == Pha.CHO) x.moc = 0; if (x.pha == Pha.DOT) x.dot = Math.max(x.dot, ch.getInt("so-dot", 4)); }

    // ---------- sự kiện ----------
    private boolean cam(Player p, World w) { return trongBiCanh(w) && (p == null || p.getGameMode() != GameMode.CREATIVE); }
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true) public void pha(BlockBreakEvent e) { if (cam(e.getPlayer(), e.getBlock().getWorld())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true) public void datKhoi(BlockPlaceEvent e) { if (cam(e.getPlayer(), e.getBlock().getWorld())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true) public void xo(PlayerBucketEmptyEvent e) { if (cam(e.getPlayer(), e.getBlock().getWorld())) e.setCancelled(true); }
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true) public void no(EntityExplodeEvent e) { if (trongBiCanh(e.getLocation().getWorld())) e.blockList().clear(); }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void donBoss(EntityDamageEvent e) { if (e.getEntity() instanceof Player) return; for (Phong x : phong) if (x.boss == e.getEntity()) { if (e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION || e.getCause() == EntityDamageEvent.DamageCause.FALL) e.setCancelled(true); else e.setDamage(e.getDamage() * x.heSoDon); } }
    @EventHandler(priority = EventPriority.MONITOR) public void quaiChet(EntityDeathEvent e) { for (Phong x : new ArrayList<>(phong)) if (x.boss == e.getEntity()) Bukkit.getScheduler().runTask(pl, () -> thang(x)); }
    @EventHandler(priority = EventPriority.MONITOR) public void nguoiChet(PlayerDeathEvent e) { Player p = e.getEntity(); Phong x = cua(p.getUniqueId()); if (x == null) return; hoiSinh.put(p.getUniqueId(), choVe(pl.kho.lay(p.getUniqueId()))); roi(p, x); }
    @EventHandler(priority = EventPriority.HIGHEST) public void hoiSinh(PlayerRespawnEvent e) { Location l = hoiSinh.remove(e.getPlayer().getUniqueId()); if (l == null) return; e.setRespawnLocation(l); NguoiChoi n = pl.kho.lay(e.getPlayer().getUniqueId()); if (n != null) { n.veTuBiCanh = null; pl.kho.luu(n); } }
    @EventHandler public void doiWorld(PlayerChangedWorldEvent e) { Player p = e.getPlayer(); Phong x = cua(p.getUniqueId()); if (x != null && trongBiCanh(e.getFrom())) { roi(p, x); NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n != null) n.veTuBiCanh = null; } }
}
