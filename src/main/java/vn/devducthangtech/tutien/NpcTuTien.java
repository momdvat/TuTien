package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import java.io.*;
import java.util.*;

/**
 * NPC đặt tự do, không cần Citizens. npcs.yml là nguồn duy nhất: thực thể không lưu theo chunk
 * mà được dựng lại khi chunk đã nạp, nên không nhân đôi sau khi khởi động lại hay sập server.
 */
final class NpcTuTien implements Listener {
    enum Loai {
        THUONGNHAN("&a&lLinh Đan Thương Nhân", Villager.Profession.CLERIC), LUYENDAN("&6&lLuyện Đan Đại Sư", Villager.Profession.BUTCHER),
        PHABAO("&d&lPháp Bảo Các Chủ", Villager.Profession.TOOLSMITH), NHIEMVU("&e&lNhiệm Vụ Trưởng Lão", Villager.Profession.CARTOGRAPHER),
        CHODEN("&5&lHắc Thị Thương Nhân", Villager.Profession.NITWIT), TANGKINH("&b&lTàng Kinh Trưởng Lão", Villager.Profession.LIBRARIAN),
        DOTPHA("&c&lHộ Pháp Đột Phá", Villager.Profession.ARMORER), TUI("&3&lTrữ Vật Chấp Sự", Villager.Profession.LEATHERWORKER),
        LYHAN("&6&lLý Hàn (Vật Liệu Luyện Khí)", Villager.Profession.WEAPONSMITH),
        LUYENKHI("&e&lLuyện Khí Sư", Villager.Profession.MASON),
        LUYENPHU("&d&lPhù Sư Đại Nhân", Villager.Profession.FLETCHER),
        // v1.19.0
        BI_CANH_SU_GIA("&b&lBí Cảnh Sứ Giả", Villager.Profession.LIBRARIAN), LINH_TRUNG_SU("&6&lLinh Trùng Sư", Villager.Profession.FARMER),
        MA_DAO_AN_SI("&5&lMa Đạo Ẩn Sĩ", Villager.Profession.NITWIT), LINH_MACH_SU("&a&lĐịa Mạch Trưởng Lão", Villager.Profession.SHEPHERD),
        DAU_GIA_CHAP_SU("&e&lĐấu Giá Chấp Sự", Villager.Profession.CARTOGRAPHER), TIEP_DAN_DE_TU("&f&lTiếp Dẫn Đệ Tử", Villager.Profession.CLERIC);
        final String ten; final Villager.Profession nghe;
        Loai(String ten, Villager.Profession nghe) { this.ten = ten; this.nghe = nghe; }
        String ma() { return name().toLowerCase(Locale.ROOT); }
        static Loai tim(String s) { try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return null; } }
    }
    private static final class Ban { int id; Loai loai; String world; double x, y, z; float yaw; String loi; LivingEntity e;
        Location viTri(World w) { return new Location(w, x, y, z, yaw, 0f); } }

    private final TuTienPlugin pl; private final File f; private final NamespacedKey kLoai, kId;
    private final Map<Integer, Ban> ds = new TreeMap<>(); private int dem; private final Random r = new Random();

    NpcTuTien(TuTienPlugin pl) {
        this.pl = pl; f = new File(pl.getDataFolder(), "npcs.yml");
        kLoai = new NamespacedKey(pl, "tt_npc_type"); kId = new NamespacedKey(pl, "tt_npc_id");
        ConfigurationSection s = YamlConfiguration.loadConfiguration(f).getConfigurationSection("npc");
        if (s != null) for (String k : s.getKeys(false)) try {
            Ban b = new Ban(); b.id = Integer.parseInt(k); b.loai = Loai.valueOf(s.getString(k + ".loai", "").toUpperCase(Locale.ROOT));
            b.world = s.getString(k + ".world"); b.x = s.getDouble(k + ".x"); b.y = s.getDouble(k + ".y"); b.z = s.getDouble(k + ".z"); b.yaw = (float) s.getDouble(k + ".yaw"); b.loi = s.getString(k + ".loi");
            ds.put(b.id, b);
        } catch (IllegalArgumentException e) { pl.getLogger().warning("npcs.yml: bỏ qua NPC lỗi '" + k + "'"); }
        Bukkit.getScheduler().runTaskTimer(pl, this::nhinNguoi, 60L, 10L);
    }

    private void luu() {
        YamlConfiguration y = new YamlConfiguration();
        for (Ban b : ds.values()) {
            String k = "npc." + b.id;
            y.set(k + ".loai", b.loai.ma()); y.set(k + ".world", b.world); y.set(k + ".x", b.x); y.set(k + ".y", b.y); y.set(k + ".z", b.z); y.set(k + ".yaw", (double) b.yaw); y.set(k + ".loi", b.loi);
        }
        try { y.save(f); } catch (IOException e) { pl.getLogger().severe("Không lưu được npcs.yml: " + e.getMessage()); }
    }

    boolean laNpc(Entity e) { return e instanceof LivingEntity && e.getPersistentDataContainer().has(kLoai, PersistentDataType.STRING); }

    /** Mỗi 2 giây: dựng NPC ở chunk vừa nạp, kéo về chỗ cũ nếu bị piston hay nước đẩy. */
    void giay() { if (++dem % 2 == 0) for (Ban b : ds.values()) kiemTra(b); }

    /** Quay mặt về người gần nhất trong 5 ô; không có ai thì về hướng cũ. */
    private void nhinNguoi() {
        for (Ban b : ds.values()) {
            LivingEntity e = b.e; if (e == null || !e.isValid()) continue;
            Location l = e.getLocation(); Player gan = null; double xa = 25;
            for (Player p : e.getWorld().getPlayers()) { double d = p.getLocation().distanceSquared(l); if (d < xa && p.getGameMode() != GameMode.SPECTATOR) { xa = d; gan = p; } }
            float yaw = b.yaw, pitch = 0;
            if (gan != null && xa > 0.05) { Location h = l.clone().setDirection(gan.getEyeLocation().toVector().subtract(e.getEyeLocation().toVector())); yaw = h.getYaw(); pitch = Math.max(-40, Math.min(40, h.getPitch())); }
            if (Math.abs(yaw - l.getYaw()) > 1 || Math.abs(pitch - l.getPitch()) > 1) e.setRotation(yaw, pitch);
        }
    }

    private void kiemTra(Ban b) {
        World w = b.world == null ? null : Bukkit.getWorld(b.world);
        int cx = (int) Math.floor(b.x) >> 4, cz = (int) Math.floor(b.z) >> 4;
        if (w == null || !w.isChunkLoaded(cx, cz)) return;
        Location l = b.viTri(w);
        if (b.e != null && b.e.isValid()) {
            if (!b.e.getWorld().equals(w) || b.e.getLocation().distanceSquared(l) > 0.04) b.e.teleport(l);
            return;
        }
        if (b.e != null) b.e.remove();
        // Phù thủy biến mất ở độ khó Hòa Bình nên khi đó dùng dân làng
        Class<? extends Mob> lop = b.loai == Loai.MA_DAO_AN_SI && w.getDifficulty() != Difficulty.PEACEFUL ? Witch.class : Villager.class;
        for (Entity x : w.getChunkAt(cx, cz).getEntities()) {
            Integer id = x.getPersistentDataContainer().get(kId, PersistentDataType.INTEGER);
            if (id != null && id == b.id) x.remove();
        }
        b.e = w.spawn(l, lop, v -> {
            v.getPersistentDataContainer().set(kLoai, PersistentDataType.STRING, b.loai.ma());
            v.getPersistentDataContainer().set(kId, PersistentDataType.INTEGER, b.id);
            v.setPersistent(false); v.setAI(false); v.setInvulnerable(true); v.setSilent(true); v.setCollidable(false); v.setGravity(false);
            v.setRemoveWhenFarAway(false); v.setCanPickupItems(false);
            if (v instanceof Villager d) { d.setAdult(); d.setProfession(b.loai.nghe); d.setVillagerLevel(5); }
            v.setCustomName(T.c(b.loai.ten)); v.setCustomNameVisible(true);
        });
    }

    void dungHet() { for (Ban b : ds.values()) if (b.e != null) { b.e.remove(); b.e = null; } }

    // ---------- lệnh OP ----------
    void dat(Player p, Loai loai) {
        Location l = p.getLocation(); Ban b = new Ban();
        b.id = ds.keySet().stream().mapToInt(i -> i).max().orElse(0) + 1; b.loai = loai; b.world = l.getWorld().getName();
        b.x = l.getX(); b.y = l.getY(); b.z = l.getZ(); b.yaw = l.getYaw();
        ds.put(b.id, b); luu(); kiemTra(b);
        T.gui(p, "&aĐã đặt NPC #" + b.id + " " + loai.ten + "&a. Gỡ: &f/ttop npc remove");
    }
    void go(Player p) {
        Ban gan = null; double xa = 36;
        for (Ban b : ds.values()) {
            if (!p.getWorld().getName().equals(b.world)) continue;
            double d = b.viTri(p.getWorld()).distanceSquared(p.getLocation());
            if (d < xa) { xa = d; gan = b; }
        }
        if (gan == null) { T.gui(p, "&cKhông có NPC tự đặt nào trong 6 ô."); return; }
        if (gan.e != null) gan.e.remove();
        ds.remove(gan.id); luu(); T.gui(p, "&aĐã gỡ NPC #" + gan.id + " " + gan.loai.ten);
    }
    void diChuyen(Player p, int id) {
        Ban b = ds.get(id);
        if (b == null) { T.gui(p, "&cKhông tìm thấy NPC #" + id + ". Xem danh sách: &f/ttop npc list"); return; }
        Location l = p.getLocation();
        b.world = l.getWorld().getName();
        b.x = l.getX(); b.y = l.getY(); b.z = l.getZ(); b.yaw = l.getYaw();
        luu();
        if (b.e != null) { b.e.remove(); b.e = null; }
        kiemTra(b);
        T.gui(p, "&aĐã dời NPC #" + b.id + " " + b.loai.ten + " &avề vị trí hiện tại!");
    }
    /** Đặt cả cụm NPC quanh tâm Chủ Thành, bỏ qua loại đã có. */
    int datCaCum() {
        World w = pl.khongGian.world(); if (w == null) return 0;
        Set<Loai> co = EnumSet.noneOf(Loai.class); for (Ban b : ds.values()) if (w.getName().equals(b.world)) co.add(b.loai);
        Loai[] tat = Loai.values(); int dat = 0;
        for (int i = 0; i < tat.length; i++) {
            if (co.contains(tat[i])) continue;
            Location l = choTrong(w, i * Math.PI * 2 / tat.length); if (l == null) continue;
            Ban b = new Ban(); b.id = ds.keySet().stream().mapToInt(k -> k).max().orElse(0) + 1; b.loai = tat[i]; b.world = w.getName();
            b.x = l.getX(); b.y = l.getY(); b.z = l.getZ(); b.yaw = l.getYaw(); ds.put(b.id, b); kiemTra(b); dat++;
        }
        if (dat > 0) luu();
        return dat;
    }
    int conThieu() { World w = pl.khongGian.world(); return Loai.values().length - (int) ds.values().stream().filter(b -> w != null && w.getName().equals(b.world)).map(b -> b.loai).distinct().count(); }
    private Location choTrong(World w, double goc) {
        for (int bk = 14; bk <= 24; bk++) for (int lech = 0; lech < 5; lech++) {
            double g = goc + (lech % 2 == 0 ? 1 : -1) * (lech + 1) / 2 * 0.06; int x = TrieuKhongGian.TAM_X + (int) Math.round(Math.cos(g) * bk), z = TrieuKhongGian.TAM_Z + (int) Math.round(Math.sin(g) * bk);
            w.getChunkAt(x >> 4, z >> 4);
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                int y = TrieuKhongGian.TAM_Y + dy; if (!YeuThu.dungDuoc(w, x, y, z)) continue;
                Location l = new Location(w, x + 0.5, y, z + 0.5); boolean vuong = false;
                for (Ban b : ds.values()) if (w.getName().equals(b.world) && b.viTri(w).distanceSquared(l) < 4) { vuong = true; break; }
                if (vuong) continue;
                l.setDirection(new org.bukkit.util.Vector(TrieuKhongGian.TAM_X - x, 0, TrieuKhongGian.TAM_Z - z)); l.setPitch(0); return l;
            }
        }
        return null;
    }
    void datLoi(org.bukkit.command.CommandSender s, int id, String loi) {
        Ban b = ds.get(id); if (b == null) { T.gui(s, "&cKhông tìm thấy NPC #" + id + ". Xem danh sách: &f/ttop npc list"); return; }
        b.loi = loi.equalsIgnoreCase("xoa") ? null : loi; luu();
        T.gui(s, b.loi == null ? "&aNPC #" + id + " trở lại lời thoại mặc định." : "&aNPC #" + id + " sẽ nói: &f" + b.loi);
    }
    int xoaHet() { int x = ds.size(); dungHet(); ds.clear(); luu(); return x; }
    void lietKe(org.bukkit.command.CommandSender s) {
        T.gui(s, "NPC tự đặt: &f" + ds.size());
        for (Ban b : ds.values()) s.sendMessage(T.c("&7#" + b.id + " &f" + b.loai.ma() + " &7- " + b.world + " " + Math.round(b.x) + ", " + Math.round(b.y) + ", " + Math.round(b.z)
                + (b.e != null && b.e.isValid() ? " &a(đang hiện)" : " &8(chunk chưa nạp)")));
    }

    // ---------- tương tác và bảo vệ ----------
    @EventHandler(priority = EventPriority.LOW) public void bam(PlayerInteractEntityEvent e) {
        if (!laNpc(e.getRightClicked())) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Loai l = Loai.tim(e.getRightClicked().getPersistentDataContainer().getOrDefault(kLoai, PersistentDataType.STRING, ""));
        Player p = e.getPlayer(); if (l == null || pl.kho.lay(p.getUniqueId()) == null) return;
        Integer id = e.getRightClicked().getPersistentDataContainer().get(kId, PersistentDataType.INTEGER); Ban ban = id == null ? null : ds.get(id);
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        p.sendMessage(T.c(l.ten + "&7: &f" + (ban != null && ban.loi != null ? ban.loi : loiThoai(l, n))));
        switch (l) {
            case BI_CANH_SU_GIA -> pl.biCanh.menu(p);
            case DAU_GIA_CHAP_SU -> pl.dauGia.menu(p, 0);
            case LINH_TRUNG_SU -> menuTrung(p, n);
            case MA_DAO_AN_SI -> { if (maTu(n) || n.nghiepLuc >= 30) menuMa(p, n); else p.sendMessage(T.c("&8(Cần tu Ma Đạo hoặc nghiệp lực từ 30 trở lên)")); }
            case LINH_MACH_SU -> menuMach(p, n);
            case TIEP_DAN_DE_TU -> menuTiepDan(p, n);
            case THUONGNHAN -> pl.giaoDien.shop(p);
            case LUYENDAN -> pl.luyenDan.menu(p);
            case PHABAO -> pl.oTrangBi.menu(p);
            case NHIEMVU -> pl.nhiemVu.menu(p);
            case CHODEN -> pl.giaoDien.choDen(p);
            case TANGKINH -> pl.giaoDien.tangKinhCac(p);
            case DOTPHA -> pl.giaoDien.dotPhaMenu(p);
            case TUI -> pl.tui.mo(p);
            case LYHAN -> pl.luyenKhiMenu.moShopLyHan(p);
            case LUYENKHI -> pl.luyenKhiMenu.mo(p);
            case LUYENPHU -> pl.luyenKhiMenu.moLuyenPhu(p);
        }
    }
    private static boolean maTu(NguoiChoi n) { return n.layLuuPhai() == LuuPhai.MA_TU; }
    private String loiThoai(Loai l, NguoiChoi n) {
        List<String> d = new ArrayList<>(); boolean ma = maTu(n), nang = n.nghiepLuc >= 100;
        switch (l) {
            case DOTPHA -> { if (ma) { d.add("Ma khí quanh ngươi khiến thiên lôi thèm khát. Độ kiếp thì tự lo lấy."); d.add("Ma Tu à? Ta trấn cửa này, đừng giở trò."); } else d.add("Cửa ải tiếp theo không đợi ai. Đan dược đã đủ chưa?"); }
            case MA_DAO_AN_SI -> { if (ma) { d.add("Đồng đạo tới rồi. Phiên của ngươi còn đói lắm."); d.add("Hì hì, mùi oán khí thật thơm."); } else if (n.nghiepLuc >= 30) d.add("Tay ngươi cũng dính máu rồi, vào đây ta chỉ cho."); else d.add("Hạng tay sạch như ngươi, tới đây làm gì? Cút."); }
            case LINH_TRUNG_SU -> { d.add("Khẽ thôi, bầy trùng của ta đang ngủ."); d.add("Phệ Kim Trùng ăn cả tinh thiết, đừng để chúng đói."); }
            case LINH_MACH_SU -> { d.add("Đất cũng có mạch như người. Ngồi đúng chỗ, một ngày bằng ba."); d.add("Linh khí tụ ở đỉnh cao, bờ nước và nơi có thạch anh tím."); }
            case BI_CANH_SU_GIA -> { d.add("Không gian đang nứt. Vào được là bản lĩnh, ra được mới là cơ duyên."); d.add(n.canhGioi < 2 ? "Thảo Dược Cốc hợp với ngươi nhất, đừng ham chỗ khác." : "Năm bí cảnh, năm con đường. Ngươi chọn lối nào?"); }
            case DAU_GIA_CHAP_SU -> d.add("Của hiếm chỉ đợi người trả giá. Mời xem.");
            case TIEP_DAN_DE_TU -> d.add(n.canhGioi == 0 ? "Đạo hữu mới tới? Để ta chỉ đường nhập môn." : "Sư huynh sư tỷ có gì chưa rõ cứ hỏi ta.");
            case CHODEN -> d.add(nang || ma ? "Khách quen của bóng tối, giá này chỉ cho ngươi." : "Suỵt. Mua thì mua, đừng hỏi hàng từ đâu.");
            case LUYENDAN -> d.add("Lửa già thì cháy, lửa non thì sống. Luyện đan là luyện tâm.");
            case PHABAO -> d.add("Pháp bảo nhận chủ, cũng biết chê chủ.");
            case TANGKINH -> d.add("Sách ở đây đọc cả đời không hết. Chọn một mà tinh.");
            case LUYENKHI, LYHAN -> d.add("Thép tốt phải qua ngàn búa. Mang vật liệu tới đây.");
            case LUYENPHU -> d.add("Một nét bút sai, cả lá phù thành giấy vụn.");
            case NHIEMVU -> d.add("Tông môn đang cần người. Làm xong tự có thưởng.");
            default -> d.add("Đạo hữu cần gì cứ xem.");
        }
        if (n.canhGioi == 0 && l != Loai.MA_DAO_AN_SI) d.add("Phàm nhân thì cứ đào khoáng, trồng trọt, luyện kỹ nghệ trước đã.");
        else if (nang && !ma && l != Loai.CHODEN && l != Loai.MA_DAO_AN_SI) d.add("Nghiệp lực ngươi nặng quá, tìm Tịnh Tâm Đan mà gột bớt.");
        else if (n.canhGioi >= 4) d.add("Bái kiến tiền bối, chân quân giá lâm thật vinh hạnh.");
        return d.get(r.nextInt(d.size()));
    }

    // ---------- menu NPC v1.19.0 ----------
    private record Phi(VatPham v, int sl) {}
    private static Phi c(VatPham v, int sl) { return new Phi(v, sl); }
    /** Ô đổi đồ: đủ nguyên liệu và linh thạch mới trừ, trừ xong mới giao. */
    private void doi(Menu m, int o, Player p, NguoiChoi n, org.bukkit.inventory.ItemStack hien, String[] moTa, long lt, Phi[] phi, java.util.function.BooleanSupplier duoc, Runnable giao, Runnable moLai) {
        List<String> d = new ArrayList<>(List.of(moTa)); d.add(""); d.add("&6Cần:");
        for (Phi x : phi) { int co = pl.demVatPham(p, x.v); d.add((co >= x.sl ? "&a✔ " : "&c✘ ") + x.v.ten + " &f" + co + "/" + x.sl); }
        if (lt > 0) d.add((n.vi >= lt ? "&a✔ " : "&c✘ ") + "&b" + T.so(lt) + " LT &8(ví: " + T.so(n.vi) + ")");
        d.add("&eBấm để đổi");
        m.dat(o, Menu.themDong(hien.clone(), d.toArray(String[]::new)), t -> {
            if (duoc != null && !duoc.getAsBoolean()) return;
            for (Phi x : phi) if (pl.demVatPham(p, x.v) < x.sl) { T.gui(p, "&cThiếu " + x.v.ten + " &c(" + pl.demVatPham(p, x.v) + "/" + x.sl + ")."); return; }
            if (lt > 0 && !pl.truTien(p, n, lt, "LINH_THACH")) return;
            for (Phi x : phi) pl.truVatPham(p, x.v, x.sl);
            giao.run(); pl.kho.luu(n); p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.6f, 1.2f); moLai.run();
        });
    }
    private Menu khung(String ten) { return new Menu(ten, 4); }
    private void mo(Player p, Menu m) { pl.giaoDien.vien(m, 4); p.openInventory(m.getInventory()); }

    private void menuTrung(Player p, NguoiChoi n) {
        Menu m = khung("&8Linh Trùng Sư"); Runnable lai = () -> menuTrung(p, n);
        doi(m, 10, p, n, BiTich.taoKyThu(BoCongPhap.TRUNG), new String[0], 0, new Phi[]{c(VatPham.TRUNG_NOAN, 3)}, null, () -> pl.cho(p, BiTich.taoKyThu(BoCongPhap.TRUNG)), lai);
        doi(m, 11, p, n, PhapKhi.tao(PhapKhi.Loai.PHE_KIM_TRUNG_THUONG), new String[0], 90, new Phi[]{c(VatPham.TRUNG_NOAN, 1), c(VatPham.TINH_THIET, 8)}, null, () -> pl.cho(p, PhapKhi.tao(PhapKhi.Loai.PHE_KIM_TRUNG_THUONG)), lai);
        doi(m, 12, p, n, PhaBao.tao(PhaBao.Loai.TRUNG_HAP, PhaBao.Pham.HA), new String[]{"&7Phẩm ngẫu nhiên: &bHạ &7đến &5Thượng"}, 300, new Phi[]{c(VatPham.TRUNG_NOAN, 2), c(VatPham.HUYEN_NGOC, 3)}, null, () -> pl.cho(p, PhaBao.tao(PhaBao.Loai.TRUNG_HAP, PhaBao.Pham.quay(r, PhaBao.Pham.THUONG))), lai);
        doi(m, 14, p, n, VatPham.LINH_TRUNG_THUC.tao(1), new String[0], 40, new Phi[0], null, () -> pl.cho(p, VatPham.LINH_TRUNG_THUC.tao(1)), lai);
        doi(m, 15, p, n, VatPham.TRUNG_NOAN.tao(1), new String[0], 600, new Phi[0], null, () -> pl.cho(p, VatPham.TRUNG_NOAN.tao(1)), lai);
        m.dat(22, Menu.o(Material.BOOK, "&6Nuôi Phệ Kim Trùng", "&71. Đổi 3 trùng noãn lấy Phệ Kim Trùng Kinh rồi đọc", "&72. Đánh quái để tích Trùng Số &8(hiện: " + (int) n.trungSo + "/100)", "&73. Trùng Số càng cao, giáp trùng và phân thân càng mạnh", "&74. Trùng sợ lửa và sét, tránh giao chiến với hỏa tu lôi tu"));
        mo(p, m);
    }
    private void menuMa(Player p, NguoiChoi n) {
        Menu m = khung("&8Ma Đạo Ẩn Sĩ"); Runnable lai = () -> menuMa(p, n); PhaBao.ThongTin t = VanHonPhien.camTay(p);
        if (t == null || t.pham().ordinal() >= PhaBao.Pham.CUC.ordinal())
            doi(m, 11, p, n, PhaBao.tao(PhaBao.Loai.VAN_HON_PHIEN, PhaBao.Pham.HA), new String[]{"&7Cầm phiên trên tay để mở ô nâng phẩm"}, 200, new Phi[]{c(VatPham.U_HON_CHAU, 2), c(VatPham.HON_THACH, 3)}, null, () -> pl.cho(p, PhaBao.tao(PhaBao.Loai.VAN_HON_PHIEN, PhaBao.Pham.HA)), lai);
        else {
            int b = t.pham().ordinal(); PhaBao.Pham len = PhaBao.Pham.values()[b + 1]; int[] u = {3, 5, 8}, h = {5, 8, 12}; long[] g = {500, 1500, 5000};
            doi(m, 11, p, n, PhaBao.tao(PhaBao.Loai.VAN_HON_PHIEN, len), new String[]{"&dNâng phiên đang cầm lên " + len.mau + len.ten, "&7Giữ nguyên cấp tế luyện và linh ngọc"}, g[b], new Phi[]{c(VatPham.U_HON_CHAU, u[b]), c(VatPham.HON_THACH, h[b])},
                    () -> { PhaBao.ThongTin s = VanHonPhien.camTay(p); if (s != null && s.id().equals(t.id()) && s.pham() == t.pham()) return true; T.gui(p, "&cPhiên trên tay đã đổi, mở lại menu."); return false; },
                    () -> { if (pl.phaBao.nangPham(p, n, t)) T.gui(p, "&5Oán hồn gào thét, phiên đã lên " + len.mau + len.ten + "&5!"); }, lai);
        }
        doi(m, 13, p, n, VatPham.TA_DAN.tao(2), new String[0], 0, new Phi[]{c(VatPham.U_HON_CHAU, 1)}, null, () -> pl.cho(p, VatPham.TA_DAN.tao(2)), lai);
        doi(m, 15, p, n, VatPham.NGU_HON_DAN.tao(3), new String[0], 0, new Phi[]{c(VatPham.U_HON_CHAU, 1)}, null, () -> pl.cho(p, VatPham.NGU_HON_DAN.tao(3)), lai);
        m.dat(22, Menu.o(Material.WITHER_SKELETON_SKULL, "&5Dưỡng phiên", "&7Cầm phiên hạ quái để nạp Hồn Lực &8(hiện: " + (int) n.honLuc + ")", "&7Trái: phất phiên &8| &7Giữ phải: nhiếp hồn", "&7Shift + phải: mở Vùng Đen", "&cOán linh sợ lôi pháp và phật quang"));
        mo(p, m);
    }
    private void menuMach(Player p, NguoiChoi n) {
        Menu m = khung("&8Địa Mạch Trưởng Lão"); Runnable lai = () -> menuMach(p, n); List<String> d = new ArrayList<>(); double k = pl.tuLuyen.doNongDo(p.getLocation(), n, d);
        d.add(0, "&7Nồng độ linh khí: &bx" + T.so(k)); d.add(""); d.add("&eBấm để dò chỗ tốt quanh đây");
        m.dat(11, Menu.o(Material.COMPASS, "&aDò linh mạch", d.stream().map(x -> x.startsWith("&") || x.isEmpty() ? x : "&7• " + x).toArray(String[]::new)), t -> { p.closeInventory(); doMach(p, n); });
        doi(m, 13, p, n, VatPham.TU_LINH_TRAN_BAN.tao(1), new String[0], 250, new Phi[0], null, () -> pl.cho(p, VatPham.TU_LINH_TRAN_BAN.tao(1)), lai);
        doi(m, 14, p, n, VatPham.DON_QUANG_PHU.tao(1), new String[0], 60, new Phi[0], null, () -> pl.cho(p, VatPham.DON_QUANG_PHU.tao(1)), lai);
        doi(m, 15, p, n, PhuLuc.tao(PhuLuc.Loai.TU_LINH_PHU, 1), new String[0], 80, new Phi[0], null, () -> pl.cho(p, PhuLuc.tao(PhuLuc.Loai.TU_LINH_PHU, 1)), lai);
        mo(p, m);
    }
    /** Dò 24 điểm quanh người trong phần đã nạp (không ép sinh địa hình), rồi báo linh địa gần nhất. */
    private void doMach(Player p, NguoiChoi n) {
        World w = p.getWorld(); Location g = p.getLocation(), tot = null; double max = 0;
        if (w.getEnvironment() != World.Environment.NETHER) for (int bk = 24; bk <= 72; bk += 24) for (int i = 0; i < 8; i++) {
            int x = g.getBlockX() + (int) (Math.cos(i * Math.PI / 4) * bk), z = g.getBlockZ() + (int) (Math.sin(i * Math.PI / 4) * bk);
            if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = w.getHighestBlockYAt(x, z) + 1; if (!YeuThu.dungDuoc(w, x, y, z)) continue;
            Location l = new Location(w, x + 0.5, y, z + 0.5); double k = pl.tuLuyen.doNongDo(l, n, new ArrayList<>()); if (k > max) { max = k; tot = l; }
        }
        if (tot == null) T.gui(p, "&eQuanh đây không dò được mạch nào.");
        else T.gui(p, "&aĐịa mạch mạnh nhất gần đây: &f" + tot.getBlockX() + " " + tot.getBlockY() + " " + tot.getBlockZ() + " &7(" + (int) tot.distance(g) + " ô) &bx" + T.so(max));
        String ten = null; double xa = Double.MAX_VALUE;
        for (String t : pl.linhDia.getKeys(false)) { ConfigurationSection s = pl.linhDia.getConfigurationSection(t); if (s == null || !w.getName().equals(s.getString("world"))) continue; double k = Math.hypot(s.getDouble("x") - g.getX(), s.getDouble("z") - g.getZ()); if (k < xa) { xa = k; ten = t; } }
        if (ten != null) { ConfigurationSection s = pl.linhDia.getConfigurationSection(ten); T.gui(p, "&dLinh địa " + ten + "&7: " + s.getInt("x") + " " + s.getInt("y") + " " + s.getInt("z") + " (" + (int) xa + " ô, x" + T.so(s.getDouble("nhan")) + ")"); }
    }
    private void menuTiepDan(Player p, NguoiChoi n) {
        Menu m = khung("&8Tiếp Dẫn Đệ Tử");
        m.dat(11, Menu.o(Material.WRITABLE_BOOK, "&eNhập môn", "&71. Luyện kỹ nghệ tới Phàm Nhân Đại Thành", "&72. Dùng Quyển Trục Trắc Linh để có linh căn", "&73. &f/tuluyen &7ngồi thiền ở nơi linh khí dày", "&74. Đầy tu vi thì &f/dotpha", "&75. &f/menu &7có mọi thứ còn lại"));
        m.dat(13, Menu.o(VatPham.GIAY_LINH_CAN.mat, "&bXin lại Quyển Trục Trắc Linh", "&7Dành cho Phàm Nhân Đại Thành lỡ làm mất"), t -> {
            if (!n.daiThanh || n.linhCan != null) { T.gui(p, "&cChỉ dành cho Phàm Nhân Đại Thành chưa có linh căn."); return; }
            if (pl.demVatPham(p, VatPham.GIAY_LINH_CAN) > 0) { T.gui(p, "&eTrong túi còn một quyển kìa."); return; }
            pl.cho(p, VatPham.GIAY_LINH_CAN.tao(1));
        });
        m.dat(15, Menu.o(Material.NETHER_STAR, "&bMở menu tổng"), t -> pl.giaoDien.menuTong(p));
        mo(p, m);
    }

    @EventHandler(priority = EventPriority.LOWEST) public void dau(EntityDamageEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void chay(EntityCombustEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void thuoc(EntityPotionEffectEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void bienHinh(EntityTransformEvent e) { if (laNpc(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void nham(EntityTargetEvent e) { if (e.getTarget() != null && laNpc(e.getTarget())) e.setCancelled(true); }
    @EventHandler public void lenXe(VehicleEnterEvent e) { if (laNpc(e.getEntered())) e.setCancelled(true); }
}
