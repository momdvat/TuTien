package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static vn.devducthangtech.tutien.VatPham.*;

/** Sáu ô trang bị hộ thân tách khỏi giáp Minecraft: chỉ số, bộ theo hệ phái và hộ mệnh tự động. */
final class HoThan {
    static final int SO_O = 6;
    enum O {
        NOI_GIAP("Nội Giáp", Material.CHAINMAIL_CHESTPLATE, "máu, phòng ngự"), HO_TAM_KINH("Hộ Tâm Kính", Material.CLOCK, "giảm bạo kích, tự cứu mạng khi máu dưới 20%"), NGOC_BOI("Ngọc Bội", Material.EMERALD, "linh lực, hồi linh, tu luyện, chống áp chế"),
        LINH_GIOI("Linh Giới", Material.GOLD_NUGGET, "chí mạng, hút máu"), HO_PHU("Hộ Phù", Material.PAPER, "tự kích hoạt cứu mạng khi máu dưới 25%; gắn được cả phù lục hộ thân"), PHAP_BAO("Pháp Bảo Hộ Thân", Material.HEART_OF_THE_SEA, "giảm sát thương, phản đòn, chặn đạn");
        final String ten, tac; final Material icon; O(String t, Material i, String tac) { ten = t; icon = i; this.tac = tac; }
    }
    enum Bo {
        TAN_TU("Tán Tu", null, 0xC0C0C0, "+6% máu", "+5% mọi sát thương", "Giảm 5% sát thương nhận"),
        THANH_VAN("Thanh Vân", BoCongPhap.KIEM, 0x9FE8FF, "+6% chí mạng", "+12% uy lực chiêu", "Xuyên thêm 15% phòng ngự, +10% đòn tay"),
        MAN_HOANG("Man Hoang", BoCongPhap.THE, 0xFFB030, "+10% máu", "Giảm 8% sát thương nhận", "Phản 12% sát thương, +12% đòn tay"),
        THAI_THANH("Thái Thanh", BoCongPhap.DAO, 0x66E0D0, "+12% linh lực", "Hồi linh +0.4%/giây, +8% uy lực chiêu", "+12% uy lực chiêu, giảm 6% sát thương nhận"),
        DAI_NHAT("Đại Nhật", BoCongPhap.PHAT, 0xFFD84A, "Giảm 5% sát thương nhận", "Phản 10% sát thương", "Giảm 8% sát thương nhận, hồi 0.5% máu mỗi giây"),
        THIEN_MA("Thiên Ma", BoCongPhap.MA, 0x8A2BE2, "+6% uy lực chiêu", "+4% hút máu", "+12% uy lực chiêu, +8% đòn tay"),
        HUYET_HAI("Huyết Hải", BoCongPhap.HUYET, 0xC00018, "+4% hút máu", "+10% đòn tay", "+5% hút máu, +10% mọi sát thương"),
        VAN_HON("Vạn Hồn", BoCongPhap.HON, 0x35E0C0, "+5% uy lực chiêu", "Xuyên thêm 10% phòng ngự", "+12% uy lực chiêu, +4% hút máu");
        final String ten; final BoCongPhap bo; final int rgb; final String[] moc; Bo(String t, BoCongPhap b, int rgb, String... moc) { ten = t; bo = b; this.rgb = rgb; this.moc = moc; }
        PhePhai phe() { return bo == null ? PhePhai.TRUNG_LAP : PhePhai.cua(bo); } String mau() { return bo == null ? "&f" : bo.mau; }
    }
    /** Món trong ô. phu khác null khi ô Hộ Phù đang gắn một lá phù lục. */
    record Mon(O o, Bo bo, TrangBi.Pham pham, int cg, PhuLuc.Loai phu) {}
    /** hp, pn, ll cùng đơn vị với trang bị (nhân theo tu vi người mặc); các phần còn lại là % dạng 0..1, riêng chiMang và hutMau là điểm %. */
    static final class ChiSo {
        static final ChiSo KHONG = new ChiSo(); double hp, pn, ll, hpPt, llPt, chiMang, hutMau, can, kn, giam, phan, xuyen, giamChi, apChe, hoiLinh, hoiMau, tuLuyen, chanDan;
        boolean coMon; final EnumMap<Bo, Integer> dem = new EnumMap<>(Bo.class); int rgb = 0xFFFFFF;
    }
    static NamespacedKey KEY; private static final EnumSet<PhuLuc.Loai> PHU_GAN = EnumSet.of(PhuLuc.Loai.THE_THAN, PhuLuc.Loai.KIM_CUONG_PHU, PhuLuc.Loai.TRI_LIEU_PHU, PhuLuc.Loai.HO_THE, PhuLuc.Loai.PHAN_CHAN, PhuLuc.Loai.BICH_BA, PhuLuc.Loai.DON_THO_PHU);
    private final TuTienPlugin pl; private final Random r = new Random(); private int nhip;
    HoThan(TuTienPlugin pl) { this.pl = pl; }

    // ---------- vật phẩm ----------
    static double heSo(Mon m) { return m.pham.heSo * (m.cg >= 2 ? 1.8 : 1); }
    private static void cong(ChiSo c, Mon m) {
        double h = heSo(m); c.coMon = true;
        switch (m.o) {
            case NOI_GIAP -> { c.hp += 12 * h; c.pn += 2.2 * h; } case HO_TAM_KINH -> { c.hp += 5 * h; c.pn += 0.8 * h; c.giamChi += 0.10 * h; }
            case NGOC_BOI -> { c.ll += 25 * h; c.hoiLinh += 0.0008 * h; c.tuLuyen += 0.02 * h; c.apChe += 0.05 * h; } case LINH_GIOI -> { c.chiMang += 2.2 * h; c.hutMau += 0.8 * h; c.can += 0.015 * h; c.kn += 0.015 * h; }
            case HO_PHU -> c.hp += 4 * h; case PHAP_BAO -> { c.pn += 1 * h; c.giam += 0.015 * h; c.phan += 0.015 * h; c.chanDan += 0.04 * h; }
        }
    }
    static ItemStack tao(O o, Bo b, TrangBi.Pham q, int cg) {
        ItemStack i = new ItemStack(o.icon); ItemMeta m = i.getItemMeta(); Mon x = new Mon(o, b, q, cg, null); ChiSo c = new ChiSo(); cong(c, x);
        m.setDisplayName(T.c(q.mau + b.ten + " " + o.ten + " &7(" + (cg >= 2 ? "Linh Khí " : "") + q.ten + ")")); List<String> l = new ArrayList<>();
        l.add("&8✦ Trang bị hộ thân &7| ô &f" + o.ten); l.add("&8Cảnh giới: " + (cg >= 2 ? "&bTrúc Cơ" : "&aLuyện Khí") + " &8| " + b.phe().nhan()); l.add("");
        if (c.hp > 0) l.add("&c❤ Máu: &f+" + T.so(c.hp)); if (c.pn > 0) l.add("&9🛡 Phòng ngự: &f+" + T.so(c.pn) + "%"); if (c.ll > 0) l.add("&b✧ Linh lực: &f+" + T.so(c.ll)); if (c.hoiLinh > 0) l.add("&bHồi linh: &f+" + T.heSo(c.hoiLinh * 100) + "%/giây");
        if (c.tuLuyen > 0) l.add("&aTu luyện: &f+" + T.so(c.tuLuyen * 100) + "%"); if (c.apChe > 0) l.add("&7Chống áp chế: &f" + T.so(Math.min(80, c.apChe * 100)) + "%"); if (c.giamChi > 0) l.add("&eGiảm bạo kích nhận: &f" + T.so(Math.min(90, c.giamChi * 100)) + "%");
        if (c.chiMang > 0) l.add("&e✦ Chí mạng: &f+" + T.so(c.chiMang) + "%"); if (c.hutMau > 0) l.add("&d❤ Hút máu: &f+" + T.so(c.hutMau) + "%"); if (c.can > 0) l.add("&cMọi sát thương: &f+" + T.so(c.can * 100) + "%");
        if (c.giam > 0) l.add("&9Giảm sát thương: &f" + T.so(c.giam * 100) + "%"); if (c.phan > 0) l.add("&6Phản đòn: &f" + T.so(c.phan * 100) + "%"); if (c.chanDan > 0) l.add("&fChặn đạn: &f" + T.so(Math.min(50, c.chanDan * 100)) + "%");
        if (o == O.HO_PHU) l.add("&6Máu dưới 25%: tự hồi " + T.so(hoiCuu(x) * 100) + "% máu và hộ thể 8 giây"); if (o == O.HO_TAM_KINH) l.add("&6Máu dưới 20%: tự hồi " + T.so(hoiCuu(x) * 100) + "% máu và hộ thể 8 giây");
        l.add(""); l.add("&8Bộ " + b.mau() + b.ten); for (int k = 0; k < 3; k++) l.add("&8(" + (k + 1) * 2 + " món) &7" + b.moc[k]); l.add("&eĐeo ở /hothan");
        m.setLore(l.stream().map(T::c).toList()); Enchantment g = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking")); if (g != null && q.ordinal() > 0) m.addEnchant(g, 1, true); m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, o.name() + "|" + b.name() + "|" + q.name() + "|" + cg); i.setItemMeta(m); return i;
    }
    static Mon doc(ItemStack i) {
        if (i == null || i.getType() == Material.AIR || !i.hasItemMeta()) return null; PhuLuc.Loai f = PhuLuc.doc(i); if (f != null) return PHU_GAN.contains(f) ? new Mon(O.HO_PHU, Bo.TAN_TU, TrangBi.Pham.HA, 1, f) : null;
        String s = KEY == null ? null : i.getItemMeta().getPersistentDataContainer().get(KEY, PersistentDataType.STRING); if (s == null) return null;
        try { String[] a = s.split("\\|"); return new Mon(O.valueOf(a[0]), Bo.valueOf(a[1]), TrangBi.Pham.valueOf(a[2]), Integer.parseInt(a[3]), null); } catch (RuntimeException e) { return null; }
    }
    static double hoiCuu(Mon m) { return Math.min(0.6, 0.25 + 0.05 * heSo(m)); }

    // ---------- chỉ số ----------
    static ChiSo tinh(NguoiChoi n) {
        ChiSo c = new ChiSo(); for (ItemStack i : n.oHoThan) { Mon m = doc(i); if (m == null || m.phu != null || m.cg > Math.max(1, n.canhGioi)) continue; cong(c, m); c.dem.merge(m.bo, 1, Integer::sum); }
        int max = 0; for (var e : c.dem.entrySet()) {
            Bo b = e.getKey(); int k = e.getValue(); if (k > max) { max = k; c.rgb = b.rgb; } if (PhePhai.cua(n).doi(b.phe())) continue; // khác phe thì đạo tắc không cộng hưởng
            boolean a = k >= 2, d = k >= 4, f = k >= 6;
            switch (b) {
                case TAN_TU -> { if (a) c.hpPt += 0.06; if (d) { c.can += 0.05; c.kn += 0.05; } if (f) c.giam += 0.05; }
                case THANH_VAN -> { if (a) c.chiMang += 6; if (d) c.kn += 0.12; if (f) { c.xuyen += 0.15; c.can += 0.10; } }
                case MAN_HOANG -> { if (a) c.hpPt += 0.10; if (d) c.giam += 0.08; if (f) { c.phan += 0.12; c.can += 0.12; } }
                case THAI_THANH -> { if (a) c.llPt += 0.12; if (d) { c.hoiLinh += 0.004; c.kn += 0.08; } if (f) { c.kn += 0.12; c.giam += 0.06; } }
                case DAI_NHAT -> { if (a) c.giam += 0.05; if (d) c.phan += 0.10; if (f) { c.giam += 0.08; c.hoiMau += 0.005; } }
                case THIEN_MA -> { if (a) c.kn += 0.06; if (d) c.hutMau += 4; if (f) { c.kn += 0.12; c.can += 0.08; } }
                case HUYET_HAI -> { if (a) c.hutMau += 4; if (d) c.can += 0.10; if (f) { c.hutMau += 5; c.can += 0.10; c.kn += 0.10; } }
                case VAN_HON -> { if (a) c.kn += 0.05; if (d) c.xuyen += 0.10; if (f) { c.kn += 0.12; c.hutMau += 4; } }
            }
        }
        c.giam = Math.min(0.35, c.giam); c.phan = Math.min(0.35, c.phan); c.giamChi = Math.min(0.9, c.giamChi); c.apChe = Math.min(0.8, c.apChe); c.chanDan = Math.min(0.5, c.chanDan); return c;
    }
    private static double chung(NguoiChoi n) { return (n.coBuff("CUONG_BAO") ? 1.25 : 1) * (n.coBuff("HUYET_TINH") ? 1.15 : 1); }
    static double nhanKyNang(NguoiChoi n) { return n == null ? 1 : (1 + n.csHoThan.kn) * chung(n) * (n.coBuff("KIEM_Y") ? 1.2 : 1); }
    static double nhanCanChien(NguoiChoi n) { return n == null ? 1 : (1 + n.csHoThan.can) * chung(n); }
    static double giuPn(NguoiChoi n) { return n == null ? 1 : (1 - n.csHoThan.xuyen) * (n.coBuff("PHA_GIAP") ? 0.7 : 1); }
    static double nhanNhan(NguoiChoi n) { return n == null ? 1 : (1 - n.csHoThan.giam) * (n.coBuff("KIM_THAN") ? 0.8 : 1) * (n.coBuff("CUONG_BAO") ? 1.1 : 1); }
    static double hutMau(NguoiChoi n) { return n == null ? 0 : n.csHoThan.hutMau + (n.coBuff("HAP_HUYET") ? 8 : 0); }

    // ---------- hộ mệnh ----------
    /** Chặn đạn và phản đòn; trả về true nếu đòn bị chặn hẳn. */
    boolean trungDon(Player p, NguoiChoi n, EntityDamageByEntityEvent e, double tim) {
        ChiSo c = n.csHoThan; if (!c.coMon) return false;
        if (e.getDamager() instanceof Projectile j && c.chanDan > 0 && r.nextDouble() < c.chanDan) { j.remove(); HieuUng.vongXoan(p.getLocation(), "ELECTRIC_SPARK", 1.1, 16, 1.6); p.getWorld().playSound(p.getLocation(), "item.shield.block", 0.9f, 1.4f); pl.thanhNho(p, "&fPháp bảo hộ thân chặn một mũi đạn!"); return true; }
        if (c.phan > 0 && tim > 0) pl.chieuPhapBao.phanDonTiLe(p, tim, c.phan, e); return false;
    }
    /** Gọi khi máu sắp xuống còn conLai (tim). Trả về true nếu có hộ mệnh vừa phát động. */
    boolean cuuMang(Player p, NguoiChoi n, double conLai) {
        double max = pl.mauToiDa(p), tl = conLai / Math.max(1, max); if (tl > 0.25 || pl.doKiep.dangGiang) return false; long gio = System.currentTimeMillis();
        ItemStack ip = n.oHoThan[O.HO_PHU.ordinal()]; Mon phu = doc(ip);
        if (phu != null && phu.phu != null && gio >= n.hoPhuCho) { // lá phù gắn ô: tiêu một tờ
            n.hoPhuCho = gio + 60_000; double bac = PhuLuc.heBac(ip); boolean ra = phu.phu == PhuLuc.Loai.DON_THO_PHU; if (ip.getAmount() <= 1) { n.oHoThan[O.HO_PHU.ordinal()] = null; n.csHoThan = tinh(n); } else ip.setAmount(ip.getAmount() - 1);
            hoi(p, n, phu.phu == PhuLuc.Loai.TRI_LIEU_PHU || phu.phu == PhuLuc.Loai.THE_THAN ? 0.35 * Math.min(1.7, bac) : 0.12, phu.phu == PhuLuc.Loai.TRI_LIEU_PHU ? 0.15 : Math.min(0.65, 0.4 + 0.05 * bac), 8 + 4 * bac, phu.phu.mau + phu.phu.ten);
            if (phu.phu == PhuLuc.Loai.PHAN_CHAN) { n.phanDen = gio + 12_000; n.phanTiLe = Math.max(n.phanTiLe, 0.3); } if (ra) p.setVelocity(p.getLocation().getDirection().setY(0).normalize().multiply(-1.6).setY(0.45)); pl.kho.luu(n); return true;
        }
        if (gio < n.cuuMangCho && !n.boHoiChieu) return false; Mon g = doc(n.oHoThan[O.HO_TAM_KINH.ordinal()]), m = phu != null && phu.phu == null && phu.cg <= Math.max(1, n.canhGioi) ? phu : tl <= 0.20 && g != null && g.cg <= Math.max(1, n.canhGioi) ? g : null; if (m == null) return false;
        n.cuuMangCho = gio + (long) (1000 * CanBang.so("ho-than.cuu-mang-hoi-giay", 180)); hoi(p, n, hoiCuu(m), 0.45, 8, m.pham.mau + m.bo.ten + " " + m.o.ten); return true;
    }
    private void hoi(Player p, NguoiChoi n, double tl, double giam, double giay, String ten) {
        pl.hieuLuc.hoThe(p, n, "CUU_MANG", ten, giam, giay, n.csHoThan.rgb, "TOTEM_OF_UNDYING");
        Bukkit.getScheduler().runTask(pl, () -> { if (!p.isOnline() || p.isDead()) return; double max = pl.mauToiDa(p); p.setHealth(Math.min(max, p.getHealth() + max * tl)); });
        HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.4, 30, 2.4); HieuUng.hat(p.getLocation().add(0, 1, 0), "TOTEM_OF_UNDYING", 40, 0.6, 0.9, 0.6, 0.3); p.getWorld().playSound(p.getLocation(), "item.totem.use", 0.7f, 1.3f); T.gui(p, "&6✦ " + ten + " &6tự phát động cứu mạng: &f+" + T.so(tl * 100) + "% máu&6, hộ thể " + T.so(giay) + " giây.");
    }
    void giay(Player p, NguoiChoi n) {
        ChiSo c = n.csHoThan; if (!c.coMon || p.isDead()) return; if (c.hoiMau > 0 && p.getHealth() < pl.mauToiDa(p)) p.setHealth(Math.min(pl.mauToiDa(p), p.getHealth() + pl.mauToiDa(p) * c.hoiMau));
        if (n.oHoThan[O.PHAP_BAO.ordinal()] != null && p.getGameMode() != GameMode.SPECTATOR) { nhip++; for (int i = 0; i < 3; i++) { double a = nhip * 0.9 + i * Math.PI * 2 / 3; HieuUng.hatMau(p.getLocation().add(Math.cos(a) * 0.9, 1.1, Math.sin(a) * 0.9), c.rgb >> 16 & 255, c.rgb >> 8 & 255, c.rgb & 255, 1.2f, 1, 0, 0, 0); } }
    }

    // ---------- /hothan, /trangbi ----------
    private static final int[] VI = {13, 20, 24, 29, 33, 40};
    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Trang Bị Hộ Thân (/hothan)", 6); n.csHoThan = tinh(n); ChiSo c = n.csHoThan;
        for (O o : O.values()) { int k = o.ordinal(); ItemStack i = n.oHoThan[k];
            if (i == null) m.dat(VI[k], Menu.o(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Ô " + o.ten + " &8(trống)", "&7Tác dụng: &f" + o.tac, n.oHoThanHong[k] != null ? "&cDữ liệu món cũ không đọc được, đang được giữ nguyên" : "&eBấm món trong túi đồ bên dưới để đeo"));
            else m.dat(VI[k], Menu.themDong(i.clone(), "", "&eBấm để tháo"), t -> { if (n.oHoThan[k] == null) return; ItemStack x = n.oHoThan[k]; n.oHoThan[k] = null; pl.cho(p, x); sau(p, n); });
        }
        List<String> l = new ArrayList<>(List.of("&c❤ Máu &f+" + T.so(c.hp) + " &8| &f+" + T.so(c.hpPt * 100) + "%", "&9🛡 PN &f+" + T.so(c.pn) + "% &8| &7giảm nhận &f" + T.so(c.giam * 100) + "%", "&b✧ Linh lực &f+" + T.so(c.ll) + " &8| &f+" + T.so(c.llPt * 100) + "%", "&eChí mạng &f+" + T.so(c.chiMang) + "% &8| &dHút máu &f+" + T.so(c.hutMau) + "%", "&cĐòn tay &f+" + T.so(c.can * 100) + "% &8| &bChiêu &f+" + T.so(c.kn * 100) + "%", "&6Phản &f" + T.so(c.phan * 100) + "% &8| &7Xuyên &f" + T.so(c.xuyen * 100) + "%", ""));
        c.dem.forEach((b, k) -> { l.add(b.mau() + "Bộ " + b.ten + " &f" + k + "/6" + (PhePhai.cua(n).doi(b.phe()) ? " &c(khác phe, không cộng hưởng)" : "")); for (int i = 0; i < 3; i++) l.add((k >= (i + 1) * 2 ? "&a✔ " : "&8✖ ") + "(" + (i + 1) * 2 + ") " + b.moc[i]); });
        m.dat(22, Menu.o(Material.ARMOR_STAND, "&6&lTổng chỉ số hộ thân", l.toArray(String[]::new))); m.dat(47, Menu.o(Material.ANVIL, "&e&lRèn trang bị hộ thân", "&7Rèn theo bộ của từng hệ phái"), t -> ren(p, Bo.TAN_TU, false)); m.dat(49, Menu.o(Material.ARROW, "&b← Về Menu"), t -> pl.giaoDien.menuTong(p));
        m.dat(51, Menu.o(Material.IRON_CHESTPLATE, "&fLò Luyện Khí"), t -> pl.luyenKhiMenu.mo(p));
        m.bamTui = (o, t) -> deo(p, n, o); pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
    private void deo(Player p, NguoiChoi n, int o) {
        ItemStack i = p.getInventory().getItem(o); Mon m = doc(i); if (m == null) { T.gui(p, "&cMón này không phải trang bị hộ thân."); return; }
        if (n.canhGioi < m.cg) { T.gui(p, "&cCần " + (m.cg >= 2 ? "Trúc Cơ" : "Luyện Khí") + " mới đeo được."); return; } int k = m.o.ordinal(); if (n.oHoThanHong[k] != null) { T.gui(p, "&cÔ này đang giữ dữ liệu một món không đọc được, hãy nhờ admin xem giúp."); return; }
        ItemStack cu = n.oHoThan[k]; n.oHoThan[k] = i.clone(); p.getInventory().setItem(o, null); if (cu != null) pl.cho(p, cu); p.playSound(p.getLocation(), "item.armor.equip_diamond", 1f, 1.2f); sau(p, n);
    }
    private void sau(Player p, NguoiChoi n) { n.csHoThan = tinh(n); pl.apDung(p, n); pl.kho.luu(n); menu(p); }

    static Map<VatPham, Integer> congThuc(O o, Bo b, int cg) {
        Map<VatPham, Integer> l = new LinkedHashMap<>(); DoHe.Nhom g = DoHe.cua(b.bo); boolean t = cg >= 2;
        if (b.bo == null) { l.put(t ? LINH_BI_NHI_GIAI : LINH_BI, t ? 4 : 5); l.put(t ? HUYEN_TINH_THACH : TINH_THIET, t ? 2 : 4); } else { l.put(g.thuong, t ? 6 : 4); l.put(g.vua, t ? 3 : 1); l.put(g.quy, t ? 2 : 1); }
        VatPham them = switch (o) { case NOI_GIAP -> t ? LINH_BI_NHI_GIAI : LINH_BI; case HO_TAM_KINH -> t ? HAN_NGOC_TINH : HAN_NGOC_TOAI_PHIEN; case NGOC_BOI -> t ? HUYEN_NGOC : HOANG_TINH; case LINH_GIOI -> t ? HUYEN_TINH_THACH : TINH_THIET; case HO_PHU -> CHU_SA; case PHAP_BAO -> t ? YEU_DAN_NHI_GIAI : YEU_DAN_SO; }; l.merge(them, t ? 2 : 3, Integer::sum); return l;
    }
    void ren(Player p, Bo b, boolean tc) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Rèn Hộ Thân: Bộ " + b.ten + (tc ? " (Trúc Cơ)" : " (Luyện Khí)"), 6); int s = 0;
        for (Bo x : Bo.values()) { boolean mo = x.bo == null || x.bo.co(n); m.dat(s < 4 ? s++ : 1 + s++, Menu.o(x.bo == null ? Material.IRON_NUGGET : x.bo.icon, (x == b ? "&e&l▶ " : "") + x.mau() + "Bộ " + x.ten, x.phe().nhan(), mo ? "&a✔ Đã mở công thức" : "&c✖ Cần tu " + x.bo.ten, "&7(2) " + x.moc[0], "&7(4) " + x.moc[1], "&7(6) " + x.moc[2]), t -> ren(p, x, tc)); }
        boolean mo = b.bo == null || b.bo.co(n); int cg = tc ? 2 : 1; long lt = tc ? 90 : 20; double tl = Math.min(92, (tc ? 45 : 60) + n.ngheCap[KyNghe.REN_KHI.ordinal()] * 1.5);
        for (O o : O.values()) {
            Map<VatPham, Integer> v = congThuc(o, b, cg); List<String> d = new ArrayList<>(List.of(b.phe().nhan(), "&7Công pháp: " + (b.bo == null ? "&fkhông cần" : b.bo.mau + b.bo.ten), "&7Tác dụng: &f" + o.tac, "", "&6Nguyên liệu:")); v.forEach((x, k) -> { int co = pl.demVatPham(p, x); d.add("&7• " + x.ten + " &fx" + k + (co >= k ? " &a(" : " &c(") + co + ")"); });
            d.add("&7• &b" + lt + " hạ phẩm LT"); d.add("&7Tỉ lệ: &a" + T.so(tl) + "% &8| phẩm chất ngẫu nhiên theo cấp Rèn Khí"); d.add(!mo ? "&c✖ Chưa mở công thức" : n.canhGioi < cg ? "&cCần Trúc Cơ" : "&eBấm để rèn");
            m.dat(19 + o.ordinal() + (o.ordinal() >= 3 ? 1 : 0), Menu.o(mo ? o.icon : Material.GRAY_DYE, (mo ? b.mau() : "&8") + b.ten + " " + o.ten, d.toArray(String[]::new)), t -> {
                if (!mo) { T.gui(p, "&cPhải tu &f" + b.bo.ten + " &cmới mở được công thức này."); return; } if (n.canhGioi < cg) { T.gui(p, "&cChưa đủ cảnh giới."); return; }
                for (var e : v.entrySet()) if (pl.demVatPham(p, e.getKey()) < e.getValue()) { T.gui(p, "&cThiếu " + e.getKey().ten + "&c."); return; } if (!pl.truTien(p, n, lt, "LINH_THACH")) return; v.forEach((x, k) -> pl.truVatPham(p, x, k));
                if (r.nextDouble() * 100 < tl) { double x = r.nextDouble() * 100 + n.ngheCap[KyNghe.REN_KHI.ordinal()] * 0.8; TrangBi.Pham q = x < 55 ? TrangBi.Pham.HA : x < 83 ? TrangBi.Pham.TRUNG : x < 97 ? TrangBi.Pham.THUONG : TrangBi.Pham.CUC; ItemStack i = tao(o, b, q, cg); pl.cho(p, i); HieuUng.nangCapThanh(p, 3); pl.themNghe(p, KyNghe.REN_KHI, 15); T.gui(p, "&aRèn thành &f" + i.getItemMeta().getDisplayName() + "&a!"); }
                else { HieuUng.nangCapHong(p); pl.themNghe(p, KyNghe.REN_KHI, 6); T.gui(p, "&cLinh hỏa mất kiểm soát, vật liệu hóa tro."); } pl.kho.luu(n); ren(p, b, tc);
            });
        }
        m.dat(47, Menu.o(tc ? Material.DIAMOND : Material.COAL, tc ? "&bĐang xem: Trúc Cơ" : "&aĐang xem: Luyện Khí", "&eBấm để đổi bậc"), t -> ren(p, b, !tc)); m.dat(49, Menu.o(Material.ARROW, "&b← Trang bị hộ thân"), t -> menu(p)); pl.giaoDien.vien(m, 6); p.openInventory(m.getInventory());
    }
}
