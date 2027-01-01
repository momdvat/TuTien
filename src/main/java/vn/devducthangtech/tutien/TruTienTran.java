package vn.devducthangtech.tutien;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Tru Tiên Kiếm Trận (v1.25.0): bốn đại kiếm cao 320 khối giáng từ trời xuống bốn phương, cắm nát mặt đất thật, rồi trấn giữ tới khi thu trận hoặc cạn linh lực.
 *
 * Client chỉ nhận vật thể ở gần mình (khoảng 128 khối) nên kiếm không neo ở chân kiếm: mỗi nhóm người xem có một bộ hình riêng neo ngay chỗ họ đứng,
 * còn vị trí nhìn thấy nằm ở phép dời hình. Nhờ vậy đứng cách trận vài trăm khối vẫn thấy kiếm mà không phải tải thêm chunk nào.
 */
final class TruTienTran {
    private static final double PI2 = Math.PI * 2;
    private static final int TU_VAN = 30, CACH = 7, ROI = 20, THU = 44;
    private static final String[] CHU = {"誅\n仙", "戮\n仙", "陷\n仙", "絕\n仙"}, TEN = {"Tru Tiên", "Lục Tiên", "Hãm Tiên", "Tuyệt Tiên"}, QUAI = {"☰", "☱", "☲", "☳", "☴", "☵", "☶", "☷"};
    private static final int[] MAU = {0xFF2A2A, 0xFF6020, 0xFFB428, 0xC81038};
    private static final double[][] HUONG = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}; // Bắc, Đông, Nam, Tây
    /** Thân, lưỡi, rãnh huyết phát sáng, ngọc. Cùng tông huyết - đen - vàng kim, mỗi kiếm lệch sắc một chút. */
    private static final Material[][] CHAT = {
        {Material.NETHERITE_BLOCK, Material.RED_CONCRETE, Material.REDSTONE_BLOCK, Material.SHROOMLIGHT},
        {Material.OBSIDIAN, Material.NETHER_WART_BLOCK, Material.MAGMA_BLOCK, Material.CRYING_OBSIDIAN},
        {Material.POLISHED_BLACKSTONE, Material.GILDED_BLACKSTONE, Material.SHROOMLIGHT, Material.OCHRE_FROGLIGHT},
        {Material.BLACK_CONCRETE, Material.CRIMSON_HYPHAE, Material.RED_CONCRETE, Material.REDSTONE_BLOCK}};

    private final TuTienPlugin pl; private final PhapTuong pt; private final Random r = new Random(); private final Map<UUID, Phien> ds = new LinkedHashMap<>();
    TruTienTran(TuTienPlugin pl) { this.pl = pl; pt = pl.phapThuat.pt; }

    // ==================== cấu hình ====================
    private double so(String k, double md, double a, double b) { return Math.max(a, Math.min(b, pl.getConfig().getDouble("sieu-pham.tru-tien-kiem-tran." + k, md))); }
    private boolean co(String k, boolean md) { return pl.getConfig().getBoolean("sieu-pham.tru-tien-kiem-tran." + k, md); }
    private int soPhiKiem() {
        String s = String.valueOf(pl.getConfig().get("sieu-pham.tru-tien-kiem-tran.phi-kiem-mat-do", "cao")).toLowerCase(Locale.ROOT);
        return switch (s) { case "thap" -> 16; case "vua" -> 30; case "cao" -> 48; default -> { try { yield Math.max(0, Math.min(120, Integer.parseInt(s))); } catch (NumberFormatException e) { yield 48; } } };
    }
    /** Linh lực duy trì mỗi giây, tính theo % linh lực tối đa của từng đại cảnh giới. */
    double tieuHaoGiay(Player p, NguoiChoi n, int cap) {
        double[] md = {6, 3.5, 0.9, 0.22, 0.04}; List<Double> l = pl.getConfig().getDoubleList("sieu-pham.tru-tien-kiem-tran.linh-luc-moi-giay"); int i = Math.max(0, Math.min(4, n.canhGioi - 1));
        double x = l.isEmpty() ? pl.getConfig().getDouble("sieu-pham.tru-tien-kiem-tran.linh-luc-moi-giay", md[i]) : l.get(Math.min(i, l.size() - 1));
        return Math.max(1, pl.luat.chiSoTong(p, n).linhLuc() * Math.max(0, x) / 100 * Math.max(0.70, 1.0 - 0.03 * (cap - 1)));
    }

    // ==================== dữ liệu một trận ====================
    /** Một mảnh của thanh kiếm: tọa độ theo trục kiếm, y = 0 ở mũi kiếm, +z là mặt quay vào tâm trận. */
    private record Manh(Material m, String chu, int mau, double x, double y, double z, double a, double b, double c, double xoayY, double xoayZ, int vong) {}
    private static final class Phi { int kiem; double R, cao, goc, toc, co; Vector cu; }
    private static final class Mua { double x, y, z; LivingEntity dich; int t0, o; }
    /** Bộ hình của một nhóm người xem. */
    private final class Nhom {
        final Location neo; final Set<Player> ng = new LinkedHashSet<>(); final List<Display> tat = new ArrayList<>(); final Display[][] kiem = new Display[4][]; final Display[] tia = new Display[8], troi = new Display[9]; Display[] phi = {}, mua = {};
        Nhom(Location l) { neo = l.clone(); neo.setYaw(0); neo.setPitch(0); }
        void xoa() { for (Display d : tat) d.remove(); tat.clear(); }
    }
    private final class Phien {
        Player p; World w; Location g; double luc, R, H, k, sau, nghieng; int cap, thu = -1; PhapTuong.Canh c; SieuPham.Vuc vuc; boolean pha;
        final Location[] chan = new Location[4]; final boolean[] chuaRo = new boolean[4]; final Vector[] truc = new Vector[4]; final Quaternionf[] q = new Quaternionf[4]; final List<List<Manh>> mau = new ArrayList<>();
        final List<Nhom> nhom = new ArrayList<>(); final List<Phi> phi = new ArrayList<>(); final List<Mua> mua = new ArrayList<>(); List<LivingEntity> dich = List.of();
        int cam(int i) { return TU_VAN + i * CACH + ROI; }
        /** Tick mọi kiếm đã cắm xong. */
        int lap() { return cam(3) + 6; }
    }

    boolean dangBat(UUID id) { Phien v = ds.get(id); return v != null && v.thu < 0; }
    int dangMo() { return ds.size(); }
    int soVat() { int n = 0; for (Phien v : ds.values()) for (Nhom x : v.nhom) n += x.tat.size(); return n; }

    // ==================== bật, tắt ====================
    /** Trả về false nếu chưa khai trận được (chưa trừ linh lực). */
    boolean mo(Player p, double luc, int cap, NguoiChoi n) {
        if (ds.containsKey(p.getUniqueId())) { pl.thanhNho(p, "&7Tứ kiếm còn đang rút về trời..."); return false; }
        if (pl.khongGian.trongVungBaoVe(p.getLocation())) { pl.thanhNho(p, "&cKhông thể bày Tru Tiên Kiếm Trận trong vùng bảo hộ."); return false; }
        if (ds.size() >= (int) so("toi-da-tran", 2, 1, 10)) { pl.thanhNho(p, "&cThiên địa đang có đủ kiếm trận, chưa thể khai thêm."); return false; }
        double giay = tieuHaoGiay(p, n, cap); if (p.getGameMode() != GameMode.CREATIVE && n.linhLuc < giay * 2) { pl.thanhNho(p, "&cThiếu linh lực để duy trì kiếm trận: " + T.soLon(n.linhLuc) + "/" + T.soLon(giay * 2)); return false; }
        Phien v = new Phien(); v.p = p; v.w = p.getWorld(); v.g = PhapThuat.san(p.getLocation()); v.luc = luc; v.cap = cap; v.R = so("khoang-cach-tu-tam", 100, 40, 200); v.H = so("chieu-cao-kiem", 320, 300, 600); v.k = v.H / 320;
        v.sau = so("do-cam-sau", 45, 5, 100); v.nghieng = Math.toRadians(so("do-nghieng-kiem", 7, 0, 25)); v.pha = co("pha-block", true);
        for (int i = 0; i < 4; i++) {
            v.chan[i] = cong(v.g, HUONG[i][0] * v.R, 0, HUONG[i][1] * v.R); doDat(v, i);
            v.truc[i] = new Vector(HUONG[i][0] * Math.sin(v.nghieng), Math.cos(v.nghieng), HUONG[i][1] * Math.sin(v.nghieng)); // mũi hướng vào tâm, chuôi ngả ra ngoài
            v.q[i] = docMat(v.truc[i], new Vector(-HUONG[i][0], 0, -HUONG[i][1])); v.mau.add(dungKiem(i, v.k));
        }
        for (int i = 0, N = soPhiKiem(); i < N; i++) { Phi f = new Phi(); f.kiem = i % 3 == 0 ? -1 : r.nextInt(4); f.R = f.kiem < 0 ? 15 + r.nextDouble() * (v.R * 0.85) : 20 + r.nextDouble() * 22; f.cao = 12 + r.nextDouble() * 83; f.goc = r.nextDouble() * PI2; f.toc = (i % 2 == 0 ? 1 : -1) * (f.kiem < 0 ? Math.min(0.55, 16 / f.R) : 0.5); f.co = 4 + r.nextDouble() * 5; v.phi.add(f); }
        ds.put(p.getUniqueId(), v);
        v.c = pt.dien(p, KyNang.KK_TRU_TIEN, Integer.MAX_VALUE / 2, c -> nhip(v, c));
        v.c.khiKet = () -> { for (Nhom x : v.nhom) x.xoa(); v.nhom.clear(); ds.remove(p.getUniqueId(), v); }; // mọi đường kết thúc (thoát game, chết, đổi thế giới, reload, lỗi) đều qua đây
        v.vuc = pl.sieuPham.moLau(p, SieuPham.Kieu.TRU_TIEN, v.g, pl.sieuPham.u(p), () -> ds.get(p.getUniqueId()) == v && v.thu < 0); v.vuc.luc = luc; v.vuc.loi = v.R;
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&4&l⚔ TRU TIÊN KIẾM TRẬN! &f" + p.getName() + " &cđã triệu Tứ Kiếm trấn bốn phương! &7(Ấn lại để thu trận)")); return true;
    }
    /** Thu trận: tứ kiếm rung rồi rút ngược lên trời. */
    void thu(Player p, String loi) {
        Phien v = ds.get(p.getUniqueId()); if (v == null || v.thu >= 0) return; v.thu = v.c.t + 1; if (loi != null) { pl.thanhNho(p, loi); T.gui(p, loi); }
    }
    /** Mỗi giây trừ linh lực duy trì; không đủ cho nhịp này thì thu trận. */
    void giay() {
        for (Phien v : new ArrayList<>(ds.values())) {
            if (v.thu >= 0) continue; Player p = v.p; NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null || p.getGameMode() == GameMode.SPECTATOR) { v.c.ket(); continue; }
            if (p.getWorld() == v.w && Math.hypot(p.getLocation().getX() - v.g.getX(), p.getLocation().getZ() - v.g.getZ()) > v.R + 300) { thu(p, "&eRời kiếm trận quá xa, tứ kiếm tự thu về."); continue; }
            double x = tieuHaoGiay(p, n, v.cap);
            if (p.getGameMode() != GameMode.CREATIVE) { if (n.linhLuc < x) { thu(p, "&cCạn linh lực, Tru Tiên Kiếm Trận tự thu về!"); continue; } n.linhLuc = Math.max(0, n.linhLuc - x); }
            pl.thanhNho(p, "&4&l⚔ Tru Tiên Kiếm Trận [BẬT] &7| Địch: &e" + v.dich.size() + " &7| &c" + Luat.truLl(x, pl.luat.chiSoTong(p, n).linhLuc()) + "/s &8(Ấn lần 2 để thu)");
        }
    }
    void tatHet() { for (Phien v : new ArrayList<>(ds.values())) v.c.ket(); ds.clear(); }

    // ==================== dựng kiếm ====================
    private static void khoi(List<Manh> l, double s, Material m, int mau, double x, double y, double z, double a, double b, double c, double xoayY, double xoayZ, int vong) { l.add(new Manh(m, null, mau, x * s, y * s, z * s, a * s, b * s, c * s, xoayY, xoayZ, vong)); }
    /** Tỉ lệ gốc cho kiếm 320 khối: mũi 36, lưỡi 194, hộ thủ 16, chuôi 56, ngọc 18. s phóng cả thanh theo chieu-cao-kiem. */
    private static List<Manh> dungKiem(int i, double s) {
        List<Manh> l = new ArrayList<>(); Material than = CHAT[i][0], luoi = CHAT[i][1], sang = CHAT[i][2], ngoc = CHAT[i][3], kim = Material.GOLD_BLOCK; double[] rong = {4, 9, 14, 18}, day = {2, 3.2, 4.4, 5.4};
        for (int t = 0; t < 4; t++) khoi(l, s, t % 2 == 0 ? luoi : than, -1, 0, 4.5 + t * 9, 0, rong[t], 9, day[t], 0, 0, 0);
        for (int t = 0; t < 4; t++) khoi(l, s, than, -1, 0, 36 + 48.5 * (t + 0.5), 0, 12, 48.5, 6, 0, 0, 0);
        for (int e = -1; e <= 1; e += 2) for (int t = 0; t < 2; t++) khoi(l, s, luoi, -1, e * 8, 36 + 97 * (t + 0.5), 0, 4, 97, 3, 0, 0, 0);
        khoi(l, s, sang, MAU[i], 0, 126, 0, 2.6, 176, 7, 0, 0, 0); // sống kiếm phát sáng, lồi ra cả hai mặt
        for (int e = -1; e <= 1; e += 2) l.add(new Manh(null, CHU[i], MAU[i], 0, 168 * s, e * 3.8 * s, 62 * s, 62 * s, 62 * s, e < 0 ? Math.PI : 0, 0, 0));
        khoi(l, s, kim, -1, 0, 238, 0, 24, 13, 14, 0, 0, 0); khoi(l, s, ngoc, MAU[i], 0, 238, 0, 9, 9, 15.5, 0, 0, 0);
        for (int e = -1; e <= 1; e += 2) { khoi(l, s, than, -1, e * 18, 238, 0, 15, 9, 10, 0, e * 0.1, 0); khoi(l, s, kim, -1, e * 25.5, 240.5, 0, 9, 11, 8, 0, e * 0.5, 0); } // hai đầu hộ thủ vươn lên
        khoi(l, s, than, -1, 0, 274, 0, 7.2, 56, 7.2, 0, 0, 0); khoi(l, s, luoi, -1, 0, 274, 0, 7, 55.6, 7, Math.PI / 4, 0, 0);
        for (int t = 0; t < 4; t++) khoi(l, s, t % 2 == 0 ? kim : sang, -1, 0, 252 + t * 14.5, 0, 10, 3, 10, t * 0.4, 0, 0);
        khoi(l, s, ngoc, MAU[i], 0, 311, 0, 12.7, 12.7, 12.7, 0, Math.PI / 4, 0); khoi(l, s, kim, -1, 0, 311, 0, 10, 10, 10, Math.PI / 4, 0, 0);
        for (int t = 0; t < 6; t++) khoi(l, s, t % 2 == 0 ? kim : sang, MAU[i], 0, 311, 16, 9, 1.6, 1.6, t * PI2 / 6, 0, 1); // vòng phù văn xoay quanh ngọc chuôi
        return l;
    }
    private Display sinh(Nhom n, Material m, String chu, int mau) {
        java.util.function.Consumer<Display> f = d -> {
            d.setVisibleByDefault(false); d.setPersistent(false); d.setBillboard(Display.Billboard.FIXED); d.setBrightness(new Display.Brightness(15, 15)); d.setViewRange(16f); d.setTeleportDuration(0); d.setInterpolationDuration(0);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
        };
        Display d = chu == null ? n.neo.getWorld().spawn(n.neo, ItemDisplay.class, x -> { f.accept(x); x.setItemStack(new ItemStack(m)); x.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE); if (mau >= 0) { x.setGlowing(true); x.setGlowColorOverride(Color.fromRGB(mau)); } })
                : n.neo.getWorld().spawn(n.neo, TextDisplay.class, x -> { f.accept(x); x.text(Component.text(chu).color(TextColor.color(mau))); x.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); x.setLineWidth(4000); });
        n.tat.add(d); return d;
    }
    /** Đặt vật tại tọa độ thế giới (x, y, z); client tự nội suy trong dai tick. */
    private static void dat(Nhom n, Display d, double x, double y, double z, Quaternionf q, double a, double b, double c, boolean kiem, int dai) {
        Vector3f o = new Vector3f((float) (x - n.neo.getX()), (float) (y - n.neo.getY()), (float) (z - n.neo.getZ())); if (d instanceof TextDisplay) o.add(new Vector3f(0, (float) (-0.14 * b), 0).rotate(q));
        d.setInterpolationDelay(0); d.setInterpolationDuration(dai); d.setTransformation(new Transformation(o, new Quaternionf(q), new Vector3f((float) a, (float) b, (float) c), new Quaternionf(kiem ? MUI_KIEM : new Quaternionf())));
    }
    /** cao: mũi kiếm cách vị trí cắm bao nhiêu khối dọc theo trục; co = 0 thì ẩn. */
    private void datKiem(Phien v, Nhom n, int i, double cao, double co, double lechX, double quay, int dai, boolean chiVong) {
        List<Manh> l = v.mau.get(i); Location o = cong(v.chan[i], v.truc[i], cao - v.sau);
        for (int j = 0; j < l.size(); j++) {
            Manh m = l.get(j); if (chiVong && m.vong == 0) continue; double xy = m.xoayY + (m.vong == 1 ? quay : 0);
            Vector3f lech = m.vong == 1 ? new Vector3f((float) (Math.sin(xy) * m.z), (float) m.y, (float) (Math.cos(xy) * m.z)) : new Vector3f((float) m.x, (float) m.y, (float) m.z); lech.x += (float) lechX; lech.mul((float) co).rotate(v.q[i]); // thu nhỏ cả khoảng cách để thân kiếm không rời khúc
            dat(n, n.kiem[i][j], o.getX() + lech.x, o.getY() + lech.y, o.getZ() + lech.z, new Quaternionf(v.q[i]).rotateY((float) xy).rotateZ((float) m.xoayZ), m.a * co, m.b * co, m.c * co, false, dai);
        }
    }

    // ==================== người xem ====================
    private double tamNhom(World w) { return Math.max(24, Math.min(80, w.getViewDistance() * 16 - 20)); }
    private void chiaNhom(Phien v) {
        double xa = so("tam-nhin", 500, 150, 1000), roi = tamNhom(v.w), vao = roi * 0.7; int tran = (int) so("toi-da-nhom-xem", 4, 1, 12); Set<Player> con = new LinkedHashSet<>();
        List<Player> xem = new ArrayList<>(); for (Player q : v.w.getPlayers()) if (ngang(q.getLocation(), v.g) <= xa) xem.add(q); xem.sort(Comparator.comparingDouble(q -> q == v.p ? -1 : ngang(q.getLocation(), v.g)));
        for (Player q : xem) {
            Nhom cu = null, moi = null; for (Nhom n : v.nhom) if (n.ng.contains(q)) cu = n; if (cu != null && ngang(q.getLocation(), cu.neo) <= roi) { con.add(q); continue; }
            for (Nhom n : v.nhom) if (n != cu && ngang(q.getLocation(), n.neo) <= vao) { moi = n; break; }
            if (moi == null && (v.nhom.size() < tran || cu != null && cu.ng.size() == 1)) { moi = dungNhom(v, q.getLocation()); v.nhom.add(moi); }
            if (moi == null) continue; moi.ng.add(q); for (Display d : moi.tat) q.showEntity(pl, d); if (cu != null) { cu.ng.remove(q); for (Display d : cu.tat) q.hideEntity(pl, d); } con.add(q);
        }
        for (Iterator<Nhom> it = v.nhom.iterator(); it.hasNext(); ) { Nhom n = it.next(); for (Iterator<Player> i2 = n.ng.iterator(); i2.hasNext(); ) { Player q = i2.next(); if (!con.contains(q)) { i2.remove(); if (q.isOnline()) for (Display d : n.tat) q.hideEntity(pl, d); } } if (n.ng.isEmpty()) { n.xoa(); it.remove(); } }
    }
    private static double ngang(Location a, Location b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }
    private Nhom dungNhom(Phien v, Location l) {
        Nhom n = new Nhom(l); int t = Math.max(0, v.c == null ? 0 : v.c.t);
        for (int i = 0; i < 4; i++) { List<Manh> m = v.mau.get(i); n.kiem[i] = new Display[m.size()]; for (int j = 0; j < m.size(); j++) n.kiem[i][j] = sinh(n, m.get(j).m, m.get(j).chu, m.get(j).mau); if (v.thu < 0 && t >= v.cam(i)) datKiem(v, n, i, 0, 1, 0, t * 0.03, 0, false); }
        for (int i = 0; i < 8; i++) n.tia[i] = sinh(n, CHAT[i % 4][2], null, MAU[i % 4]); for (int i = 0; i < 9; i++) n.troi[i] = sinh(n, null, i < 8 ? QUAI[i] : "殺", i < 8 ? 0xFFB428 : 0xFF2020);
        if (v.thu < 0 && t > v.lap()) { datTia(v, n, 1, 0); datTroi(v, n, t, 1, 0); }
        if (ngang(l, v.g) < v.R + 90) { n.phi = new Display[v.phi.size()]; for (int i = 0; i < n.phi.length; i++) n.phi[i] = sinh(n, i % 4 == 0 ? Material.NETHERITE_SWORD : i % 4 == 1 ? Material.GOLDEN_SWORD : Material.IRON_SWORD, null, i % 3 == 0 ? MAU[i % 4] : -1); n.mua = new Display[14]; for (int i = 0; i < n.mua.length; i++) n.mua[i] = sinh(n, i % 2 == 0 ? Material.NETHERITE_SWORD : Material.IRON_SWORD, null, MAU[i % 4]); }
        return n;
    }

    // ==================== nhịp chính ====================
    /** Lấy mặt đất dưới chân kiếm; chunk chưa tải thì mượn cao độ tâm trận rồi dò lại sau. */
    private void doDat(Phien v, int i) { int y = PhaDiaHinh.matDat(v.w, v.chan[i].getBlockX(), v.chan[i].getBlockZ(), v.g.getBlockY()); v.chuaRo[i] = y == Integer.MIN_VALUE; if (!v.chuaRo[i]) v.chan[i].setY(y + 1); }
    private void tieng(Phien v, Location l, String s, double to, double cao) { // ở xa vẫn nghe, nhưng nhỏ dần và đúng hướng
        for (Nhom n : v.nhom) for (Player q : n.ng) { Location e = q.getLocation(); double d = e.distance(l); Location o = d < 14 ? l : noi(e, l, 12 / d); q.playSound(o, s, (float) (to * Math.max(0.15, 1 - d / 400)), (float) cao); }
    }
    private void nhip(Phien v, PhapTuong.Canh c) {
        int t = c.t; if (t % 10 == 0) chiaNhom(v); if (v.thu >= 0) { rut(v, c); return; }
        if (t % 20 == 0) pl.moiTruong.toiTroi(v.g, v.R + 150, 50);
        if (t == 0) { tieng(v, cong(v.g, 0, 40, 0), "entity.wither.ambient", 2, 0.5); tieng(v, v.g, "block.bell.resonate", 2, 0.5); } if (t == 12 || t == 26) { tieng(v, cong(v.g, r.nextInt(80) - 40, 60, r.nextInt(80) - 40), "entity.lightning_bolt.thunder", 2, 0.5); tieng(v, v.g, "block.bell.resonate", 2, 0.5); }
        for (int i = 0; i < 4; i++) { if (t < v.cam(i) && t % 3 == 0) cotSang(v, i, t); giang(v, c, i, t); if (t > v.cam(i)) song(v, i, t - v.cam(i)); }
        int lap = v.lap(); if (t < lap) return;
        if (t == lap) { for (Nhom n : v.nhom) { datTia(v, n, 0, 0); datTroi(v, n, t, 0, 0); } tieng(v, v.g, "block.end_portal.spawn", 2, 0.5); tieng(v, v.g, "block.beacon.activate", 2, 0.5); return; }
        if (t == lap + 1) for (Nhom n : v.nhom) { datTia(v, n, 1, 20); datTroi(v, n, t, 1, 20); } else if (t > lap + 22 && t % 20 == 0) for (Nhom n : v.nhom) { datTroi(v, n, t + 20, 1, 20); for (int i = 0; i < 4; i++) datKiem(v, n, i, 0, 1, 0, (t + 20) * 0.03, 20, true); }
        duyTri(v, c, t, t - lap);
    }
    private void cotSang(Phien v, int i, int t) { // cột phù văn báo trước chỗ kiếm giáng
        Location d = v.chan[i]; for (int j = 0; j < 16; j++) bui(cong(d, 0, 4 + j * 11, 0), j % 3 == 0 ? 0xFFC040 : MAU[i], 4f, 3, 0.8, 4, 0.8); vong(cong(d, 0, 0.5, 0), 6 + t % 12, MAU[i], 4f, 26, t * 0.05);
    }
    private void giang(Phien v, PhapTuong.Canh c, int i, int t) {
        int cam = v.cam(i), dau = cam - ROI; if (t < dau || t > cam) return;
        if (t == dau) { for (Nhom n : v.nhom) datKiem(v, n, i, 420 + v.sau, 1, 0, 0, 0, false); tieng(v, cong(v.chan[i], 0, 120, 0), "item.trident.riptide_3", 2, 0.5); return; }
        double x = (t + 1 - dau) / (double) (ROI + 1), cao = t == cam ? 0 : (420 + v.sau) * (1 - x * x * x); // càng rơi càng nhanh
        for (Nhom n : v.nhom) datKiem(v, n, i, cao, 1, 0, 0, 1, false);
        for (int j = 0; j < 7; j++) { Location l = cong(v.chan[i], v.truc[i], cao - v.sau + 20 + j * 22); if (l.getY() - v.g.getY() < 260) { bui(l, j % 2 == 0 ? MAU[i] : 0x300408, 4f, 7, 6, 8, 6); HieuUng.hat(l, j % 2 == 0 ? "LARGE_SMOKE" : "FLAME", 5, 5, 6, 5, 0.05); } }
        if (t == cam) camDat(v, c, i);
    }
    /** Mũi kiếm chạm đất: hố thật, rung chấn, hất văng. */
    private void camDat(Phien v, PhapTuong.Canh c, int i) {
        if (v.chuaRo[i]) doDat(v, i); Location d = v.chan[i]; if (!v.chuaRo[i]) ho(v, i);
        tieng(v, d, "entity.generic.explode", 4, 0.5); tieng(v, d, "entity.lightning_bolt.thunder", 4, 0.5 + i * 0.06); tieng(v, d, "entity.warden.sonic_boom", 3, 0.5); tieng(v, d, "block.anvil.land", 3, 0.5);
        HieuUng.hat(cong(d, 0, 2, 0), "EXPLOSION_HUGE", 14, 14, 3, 14, 0); HieuUng.hat(cong(d, 0, 4, 0), "FLASH", 3, 3, 2, 3, 0); HieuUng.hat(cong(d, 0, 1, 0), "CAMPFIRE_COSY_SMOKE", 50, 14, 3, 14, 0.06); HieuUng.hat(cong(d, 0, 1, 0), "LAVA", 40, 10, 1, 10, 0);
        double tam = so("ban-kinh-xung-kich", 45, 5, 100); for (LivingEntity e : quanhCot(v, d, tam)) {
            double x = ngang(e.getLocation(), d), nhe = 1 - 0.6 * x / tam; c.danh(e, v.luc * 0.8 * nhe); if (e.isDead()) continue; Vector h = e.getLocation().toVector().subtract(d.toVector()).setY(0); h = h.lengthSquared() < 0.01 ? new Vector(0, 0, 0) : h.normalize(); e.setVelocity(h.multiply(2.0 * nhe).setY(0.5 + 0.7 * nhe));
        }
        if (co("rung-chan", true)) rung(v, d); vun(v, d);
    }
    /** Tảng đất đá lớn văng lên: mảnh vỡ thật (FallingBlock) ở xa quá 64 khối client không nhận được, nên người đứng giữa trận nhìn qua lớp này. */
    private void vun(Phien v, Location d) {
        Material nen = cong(d, 0, -1.5, 0).getBlock().getType(); Material[] m = {nen.isOccluding() && nen.isItem() ? nen : Material.DIRT, Material.STONE, Material.COBBLED_DEEPSLATE, Material.MAGMA_BLOCK}; final int N = 14, DAI = 42; double[][] k = new double[N][]; for (int i = 0; i < N; i++) k[i] = new double[]{i * PI2 / N + r.nextDouble() * 0.4, 14 + r.nextDouble() * 30, 16 + r.nextDouble() * 34, 2 + r.nextDouble() * 4.5};
        for (Nhom n : v.nhom) {
            List<Display> l = new ArrayList<>(); for (int i = 0; i < N; i++) { Display x = sinh(n, m[i % 4], null, -1); l.add(x); for (Player q : n.ng) q.showEntity(pl, x); }
            pt.dien(v.p, null, DAI + 2, c -> { if (c.t % 3 != 0) return; double t = Math.min(1, (c.t + 3) / (double) DAI); for (int i = 0; i < N; i++) { double[] x = k[i]; if (l.get(i).isValid()) dat(n, l.get(i), d.getX() + Math.cos(x[0]) * (6 + x[1] * t), d.getY() + 4 * x[2] * t * (1 - t) - 3 * t, d.getZ() + Math.sin(x[0]) * (6 + x[1] * t), new Quaternionf().rotateXYZ((float) (t * 7 + i), (float) (t * 5), i), x[3], x[3], x[3], false, c.t == 0 ? 0 : 3); } }).khiKet = () -> { for (Display x : l) x.remove(); n.tat.removeAll(l); };
        }
    }
    private List<LivingEntity> quanhCot(Phien v, Location d, double R) { List<LivingEntity> l = new ArrayList<>(); for (Entity e : v.w.getNearbyEntities(d, R, 60, R)) if (e instanceof LivingEntity x && ngang(e.getLocation(), d) <= R && pl.thiTrien.trung(v.p, e)) l.add(x); return l; }
    private void ho(Phien v, int i) {
        if (!v.pha) return; int ms = (int) so("max-depth", 45, 1, 120); double bk = so("ban-kinh-ho-va-cham", 22, 3, 40);
        pl.phaDiaHinh.ho(v.p, cong(v.chan[i], 0, -1, 0), bk, Math.min(ms, bk), Math.max(2, bk * 0.2), Math.min(ms, 40), 6 + r.nextInt(3), 20, 35, (int) so("block-moi-tick", 300, 20, 2000), ms, co("roi-item", false));
    }
    /** Rung màn hình bằng gói tin "giật camera khi trúng đòn": không mất máu, không đổi hướng nhìn nên không kẹt anticheat. Gần thì rung dồn và lâu, xa thì thưa. */
    private void rung(Phien v, Location d) {
        double xa = so("tam-rung", 250, 20, 500); for (Player q : v.w.getPlayers()) {
            double x = ngang(q.getLocation(), d); if (x > xa) continue; double manh = 1 - x / xa; int cach = manh > 0.7 ? 2 : manh > 0.4 ? 3 : 5, dai = (int) (8 + 16 * manh);
            for (int t = 0; t <= dai; t += cach) { float goc = (t / cach % 2 == 0 ? 90 : -90) + r.nextInt(50) - 25; Bukkit.getScheduler().runTaskLater(pl, () -> { if (q.isOnline() && !q.isDead()) q.sendHurtAnimation(goc); }, t); }
        }
    }
    private void song(Phien v, int i, int t) { if (t > 24 || t % 2 != 0) return; double R = 5 + 85 * ham(t / 24.0); PhapThuat.songLon(v.chan[i], R, MAU[i], 4f); PhapThuat.songLon(v.chan[i], R * 0.8, 0xFFC060, 3.4f); }

    // ==================== duy trì ====================
    private void datTia(Phien v, Nhom n, double mo, int dai) { // khung vuông: bốn tia sát đất, bốn tia ở ngang ngọc chuôi
        for (int i = 0; i < 8; i++) { int a = i % 4, b = (a + 1) % 4; double len = i < 4 ? v.sau + 8 : v.H - 9 * v.k; Location x = cong(v.chan[a], v.truc[a], len - v.sau), y = noi(x, cong(v.chan[b], v.truc[b], len - v.sau), Math.max(0.001, mo)), g = noi(x, y, 0.5); Vector h = y.toVector().subtract(x.toVector()); dat(n, n.tia[i], g.getX(), g.getY(), g.getZ(), doc(h), 1.6 * mo, h.length(), 1.6 * mo, false, dai); }
    }
    private void datTroi(Phien v, Nhom n, int t, double mo, int dai) { // bát quái úp xuống từ trời
        double cao = v.g.getY() + Math.min(120, v.H * 0.4), g = t * 0.008; for (int i = 0; i < 8; i++) { double a = g + i * PI2 / 8; dat(n, n.troi[i], v.g.getX() + Math.cos(a) * v.R * 0.62, cao, v.g.getZ() + Math.sin(a) * v.R * 0.62, up(-a + Math.PI / 2), 150 * mo, 150 * mo, 150 * mo, false, dai); }
        dat(n, n.troi[8], v.g.getX(), cao + 2, v.g.getZ(), up(-g), 300 * mo, 300 * mo, 300 * mo, false, dai);
    }
    private void duyTri(Phien v, PhapTuong.Canh c, int t, int s) {
        if (t % 40 == 0) for (int i = 0; i < 4; i++) if (v.chuaRo[i]) { doDat(v, i); if (!v.chuaRo[i]) { ho(v, i); for (Nhom n : v.nhom) { datKiem(v, n, i, 0, 1, 0, t * 0.03, 10, false); datTia(v, n, 1, 10); } } } // chunk vừa tải: hạ kiếm về đúng mặt đất
        if (t % 12 == 0) { daiTran(cong(v.g, 0, 0.3, 0), v.R * 0.45, 8, t * 0.008, 0xFF3030, 0xFFB428); for (int i = 0; i < 4; i++) PhapThuat.songLon(v.chan[i], 24, MAU[i], 4f); }
        if (t % 3 == 0) for (Nhom n : v.nhom) if (n.phi.length > 0) { List<Player> ng = new ArrayList<>(n.ng); Location o = ng.get(r.nextInt(ng.size())).getLocation(); for (int i = 0; i < 3; i++) { Location l = tron(o, 8 + r.nextDouble() * 40, r.nextDouble() * PI2, 2 + r.nextDouble() * 16); HieuUng.mauNhom(ng, l, i == 0 ? 0x8A0A14 : 0x3A060C, 4f, 12, 5, 2.5, 5); HieuUng.hatNhom(ng, l, i == 1 ? "CRIMSON_SPORE" : "ASH", 20, 7, 4, 7, 0.02); } }
        int N = v.phi.size(); for (int i = t % 10; i < N; i += 10) bay(v, i, s);
        if (t % 20 == 0) { v.dich = pl.daiCanh.dich(v.p, v.g, v.R, 60); for (LivingEntity e : v.dich) { c.danh(e, v.luc * 0.06); if (!e.isDead()) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 40, 1, false, true, false)); } }
        if (s % 120 == 60) v.vuc.phat(1); // kiếm khí quét ra vùng ngoài trận
        if (t % 12 == 6) goiMua(v, t); for (Iterator<Mua> it = v.mua.iterator(); it.hasNext(); ) { Mua m = it.next(); if (muaRoi(v, c, m, t)) it.remove(); }
        if (t % 60 == 0) tieng(v, cong(v.g, r.nextInt(60) - 30, 40, r.nextInt(60) - 30), r.nextBoolean() ? "entity.wither.ambient" : "item.trident.return", 1, 0.5);
    }
    private void bay(Phien v, int i, int s) { // mỗi phi kiếm một chặng cong 10 tick quanh đại kiếm hoặc quanh tâm trận
        Phi f = v.phi.get(i); f.goc += f.toc; Location o = f.kiem < 0 ? v.g : v.chan[f.kiem]; Vector m = new Vector(o.getX() + Math.cos(f.goc) * f.R, v.g.getY() + f.cao + Math.sin(f.goc * 1.7 + i) * 5, o.getZ() + Math.sin(f.goc) * f.R), h = f.cu == null ? new Vector(0, 1, 0) : m.clone().subtract(f.cu); int dai = f.cu == null ? 0 : 10; f.cu = m;
        double k = f.co * Math.min(1, s / 20.0); for (Nhom n : v.nhom) if (i < n.phi.length) dat(n, n.phi[i], m.getX(), m.getY(), m.getZ(), doc(h), k, k * 1.4, k, true, dai);
    }
    private void goiMua(Phien v, int t) {
        int so = 5; List<LivingEntity> d = new ArrayList<>(v.dich); d.removeIf(e -> !e.isValid() || e.isDead() || e.getWorld() != v.w); Collections.shuffle(d, r);
        for (int i = 0; i < so && v.mua.size() < 14; i++) { Mua m = new Mua(); m.t0 = t; while (v.mua.stream().anyMatch(x -> x.o == m.o)) m.o++; if (i < d.size()) { m.dich = d.get(i); Location l = m.dich.getLocation(); m.x = l.getX(); m.y = l.getY(); m.z = l.getZ(); } else { Location l = tron(v.g, 6 + Math.sqrt(r.nextDouble()) * (v.R - 6), r.nextDouble() * PI2, 0); m.x = l.getX(); m.z = l.getZ(); m.y = SieuPham.dat(v.w, m.x, m.z, v.g.getY()); } v.mua.add(m); }
    }
    /** true = nhát kiếm đã xong, trả chỗ trong bể vật thể. */
    private boolean muaRoi(Phien v, PhapTuong.Canh c, Mua m, int t) {
        int s = t - m.t0; Quaternionf q = doc(new Vector(0.06, -1, 0.04)); double k = 7;
        if (s == 0) { for (Nhom n : v.nhom) if (n.mua.length > 0) dat(n, n.mua[m.o], m.x - 3, m.y + 70, m.z - 2, q, k, k * 1.3, k, true, 0); return false; }
        if (s == 1) { for (Nhom n : v.nhom) if (n.mua.length > 0) dat(n, n.mua[m.o], m.x, m.y + 3, m.z, q, k, k * 1.3, k, true, 7); return false; }
        if (s == 8) {
            Location l = new Location(v.w, m.x, m.y + 0.5, m.z); bui(l, MAU[r.nextInt(4)], 3.4f, 12, 1.2, 0.6, 1.2); HieuUng.hat(l, "SWEEP_ATTACK", 2, 0.6, 0.3, 0.6, 0); HieuUng.hat(l, "CLOUD", 6, 0.8, 0.2, 0.8, 0.08); v.w.playSound(l, "item.trident.hit_ground", 1.6f, 0.6f);
            for (LivingEntity e : quanhGan(v, l)) c.danh(e, v.luc * 0.22);
            if (v.pha && co("phi-kiem-pha-khoi", true) && r.nextDouble() < so("ti-le-phi-kiem-pha", 0.25, 0, 1)) { int y = PhaDiaHinh.matDat(v.w, l.getBlockX(), l.getBlockZ(), l.getBlockY()); if (y != Integer.MIN_VALUE && Math.abs(y - m.y) < 4) { l.setY(y); pl.phaDiaHinh.ho(v.p, l, 1.8, 1.5, 0, 0, 0, 0, 0, 40, 3, co("roi-item", false)); } }
            return false;
        }
        if (s < 20) return false; for (Nhom n : v.nhom) if (n.mua.length > 0) dat(n, n.mua[m.o], m.x, m.y, m.z, q, 0, 0, 0, true, 0); return true;
    }
    private List<LivingEntity> quanhGan(Phien v, Location l) { List<LivingEntity> x = new ArrayList<>(); for (Entity e : v.w.getNearbyEntities(l, 3, 4, 3)) if (e instanceof LivingEntity k && pl.sieuPham.hopLe(v.p, k)) x.add(k); return x; }

    // ==================== thu trận ====================
    private void rut(Phien v, PhapTuong.Canh c) {
        int s = c.t - v.thu, lap = v.lap(); if (s < 0) return;
        if (s == 0) { v.mua.clear(); for (Nhom n : v.nhom) { for (Display d : n.mua) an(d, 4); for (Display d : n.phi) an(d, 12); for (Display d : n.tia) an(d, 10); for (Display d : n.troi) an(d, 10); } tieng(v, v.g, "block.beacon.deactivate", 2, 0.5); tieng(v, v.g, "block.bell.resonate", 2, 0.7); }
        for (int i = 0; i < 4; i++) {
            boolean daCam = v.thu > v.cam(i); if (!daCam) { if (s == 0) for (Nhom n : v.nhom) for (Display d : n.kiem[i]) an(d, 10); continue; } // tắt giữa chừng: kiếm chưa cắm thì tan luôn
            if (s < 12) { if (s % 2 == 0) for (Nhom n : v.nhom) datKiem(v, n, i, 0, 1, (s / 2 % 2 == 0 ? 0.7 : -0.7), c.t * 0.03, 2, false); }
            else if (s % 2 == 0 && s <= THU) { double x = (s - 12) / (double) (THU - 12), cao = 460 * x * x * x; for (Nhom n : v.nhom) datKiem(v, n, i, cao, 1 - 0.6 * x, 0, c.t * 0.03, 2, false); for (int j = 0; j < 8; j++) bui(cong(v.chan[i], v.truc[i], j * 26 + r.nextInt(20)), MAU[i], 4f, 6, 6 * (1 - x), 10, 6 * (1 - x)); }
            if (s == 12) tieng(v, v.chan[i], "item.trident.riptide_3", 2, 0.5);
        }
        if (s > THU) c.ket();
    }
    private static void an(Display d, int dai) { Transformation x = d.getTransformation(); d.setInterpolationDelay(0); d.setInterpolationDuration(dai); d.setTransformation(new Transformation(x.getTranslation(), x.getLeftRotation(), new Vector3f(), x.getRightRotation())); }
}
