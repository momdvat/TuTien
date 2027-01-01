package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

/** Danh sách bật / tắt mọi chiêu. Khóa chiêu: KN:tên, TT:tên, PB:mã món:số chiêu. Chiêu tắt bị chặn ngay ở cửa thi triển nên không phím, lệnh hay cơ chế tự động nào lách được. */
final class BatTat {
    enum Nhom {
        TAN_CONG("Tấn Công", Material.IRON_SWORD), TAM_XA("Tầm Xa", Material.BOW), AOE("Diện Rộng", Material.TNT), PHU_TRO("Phụ Trợ", Material.SUGAR), BAO_HO("Bảo Hộ", Material.SHIELD),
        THAN_THONG("Thần Thông", Material.NETHER_STAR), PHAP_BAO("Pháp Bảo", Material.HEART_OF_THE_SEA), CHINH("Chính Đạo", Material.TOTEM_OF_UNDYING), TA("Tà Đạo", Material.WITHER_ROSE);
        final String ten; final Material icon; Nhom(String t, Material i) { ten = t; icon = i; }
    }
    record Muc(String khoa, String ten, String moTa, Material icon, EnumSet<Nhom> nhom) {}

    private final TuTienPlugin pl; private final Map<String, Muc> ds = new LinkedHashMap<>();
    BatTat(TuTienPlugin pl) {
        this.pl = pl;
        for (KyNang k : KyNang.values()) them(khoa(k), k.ten, k.moTa, k.icon, nhom(k));
        for (ThanThong t : ThanThong.values()) { EnumSet<Nhom> s = EnumSet.of(Nhom.THAN_THONG); s.add(switch (t) { case TINH_THAN_HO_THE -> Nhom.BAO_HO; case TAM_HOA_TU_DINH, PHA_KHONG_DON, THUAT_SU_DU_THIEN, PHAP_THIEN_TUONG_DIA -> Nhom.PHU_TRO; default -> Nhom.AOE; }); them(khoa(t), t.ten, t.moTa, t.icon, s); }
        for (String ma : OTrangBi.cacMa()) { OTrangBi.Mon m = OTrangBi.theoMa(ma); for (int i = 0; i < m.chieu().size(); i++) { OTrangBi.Chieu c = m.chieu().get(i); EnumSet<Nhom> s = EnumSet.of(Nhom.PHAP_BAO, c.hoTro() ? Nhom.PHU_TRO : Nhom.TAN_CONG);
            PhePhai p = m.pk() == null ? PhePhai.TRUNG_LAP : m.pk().phe; if (p == PhePhai.CHINH_DAO) s.add(Nhom.CHINH); if (p == PhePhai.TA_DAO) s.add(Nhom.TA); them("PB:" + ma + ":" + (i + 1), c.ten(), (m.pb() != null ? m.pb().loai().ten : m.pk().ten) + " &8- &7" + c.moTa(), m.pb() != null ? m.pb().loai().mat : m.pk().mat, s); } }
    }
    private void them(String k, String t, String m, Material i, EnumSet<Nhom> n) { ds.put(k, new Muc(k, t, m, i, n)); }
    static String khoa(KyNang k) { return "KN:" + k.name(); }
    static String khoa(ThanThong t) { return "TT:" + t.name(); }
    static String khoa(OTrangBi.Mon m, int k) { return "PB:" + m.ma() + ":" + k; }

    private static EnumSet<Nhom> nhom(KyNang k) {
        EnumSet<Nhom> s = switch (k) {
            case LANG_BA, NGU_KHI, NGU_PHONG, HOI_XUAN, HO_PHONG_HOAN_VU, THANH_MOC_HOI_SINH, MA_GIAI_THE, DON_QUANG, PK_PHAN_THAN, HU_HUYET_DON -> EnumSet.of(Nhom.PHU_TRO);
            case KIM_CANG, THUY_MAC_HO_THAN, THO_MAU_GIAP, TH_KIM_THAN, PH_KIM_CHUNG -> EnumSet.of(Nhom.BAO_HO);
            case HOA_CAU, NGU_KIEM, KIM_QUANG_KIEM, BANG_TRUI_THUAT, KK_KIEM_KHI, KK_PHAN_QUANG, PH_VAN_TU, MA_MA_TRAO, HO_QUY_HOA, LO_CHUONG_TAM, LO_LOI_LONG, CD_DOAN_THUY, PK_TRUNG_THUONG, HU_HUYET_NHAN, TH_BANG_SON -> EnumSet.of(Nhom.TAN_CONG, Nhom.TAM_XA);
            default -> EnumSet.of(Nhom.TAN_CONG, Nhom.AOE);
        };
        if (k.bo != null) s.add(PhePhai.cua(k.bo) == PhePhai.TA_DAO ? Nhom.TA : Nhom.CHINH); return s;
    }

    /** true = chiêu đang tắt, đã báo cho người chơi. */
    boolean chan(Player p, NguoiChoi n, String khoa) {
        if (n == null || !n.chieuTat.contains(khoa)) return false; Muc m = ds.get(khoa);
        pl.thanhNho(p, "&c⛔ " + (m == null ? khoa : m.ten) + " đang TẮT &7(bật lại ở /chieu)"); return true;
    }
    static boolean tat(NguoiChoi n, String khoa) { return n.chieuTat.contains(khoa); }

    private void dat(Player p, NguoiChoi n, Muc m, boolean bat) {
        if (bat) { n.chieuTat.remove(m.khoa); return; } if (n.chieuTat.contains(m.khoa)) return;
        String t = m.khoa.substring(3); UUID id = p.getUniqueId(); // đang chạy thì thu lại trước khi khóa
        if (m.khoa.startsWith("KN:")) { KyNang k = KyNang.valueOf(t); if (pl.thiTrien.dangBatCongTac(p, k)) pl.thiTrien.dung(p, k); }
        else if (m.khoa.startsWith("TT:")) { ThanThong k = ThanThong.valueOf(t); if (k.laCongTac() && k.dangBat(pl, id)) ThanThong.thiTrien(pl, p, k); }
        else if (t.startsWith("THANH_PHONG_KIEM") || t.startsWith("LUU_QUANG_KIEM")) pl.phapKhi.thuPhiKiem(id);
        n.chieuTat.add(m.khoa);
    }
    private boolean daCo(NguoiChoi n, Muc m) {
        String t = m.khoa.substring(3); if (m.khoa.startsWith("KN:")) return n.kyNang.containsKey(KyNang.valueOf(t)); if (m.khoa.startsWith("TT:")) return n.thanThong.containsKey(ThanThong.valueOf(t));
        String ma = t.substring(0, t.indexOf(':')); for (int o = 0; o < 4; o++) { OTrangBi.Mon x = OTrangBi.monO(n, o); if (x != null && x.ma().equals(ma)) return true; } return false;
    }

    void menu(Player p, Nhom nhom, int trang, boolean chiCo) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return; Menu m = new Menu("&8Bật / Tắt Chiêu: " + nhom.ten, 6); int s = 0;
        for (Nhom x : Nhom.values()) { long tat = ds.values().stream().filter(c -> c.nhom.contains(x) && n.chieuTat.contains(c.khoa)).count(); m.dat(s++, Menu.o(x.icon, (x == nhom ? "&e&l▶ " : "&7") + x.ten, "&7Đang tắt: " + (tat == 0 ? "&a0" : "&c" + tat), "&eBấm để xem nhóm này"), c -> menu(p, x, 0, chiCo)); }
        List<Muc> l = ds.values().stream().filter(c -> c.nhom.contains(nhom) && (!chiCo || daCo(n, c))).toList(); int max = Math.max(0, (l.size() - 1) / 36), t = Math.max(0, Math.min(max, trang));
        for (int i = 0; i < 36 && t * 36 + i < l.size(); i++) {
            Muc x = l.get(t * 36 + i); boolean bat = !n.chieuTat.contains(x.khoa), co = daCo(n, x); ItemStack it = Menu.o(bat ? co ? x.icon : Material.LIME_DYE : Material.RED_STAINED_GLASS_PANE, (bat ? "&a● BẬT &f" : "&c● TẮT &7") + x.ten, "&7" + x.moTa, co ? "&aĐã có chiêu này" : "&8Chưa học hoặc chưa đeo", tam(n, x), "", bat ? "&eBấm để &cTẮT" : "&eBấm để &aBẬT");
            m.dat(9 + i, it, c -> { dat(p, n, x, !bat); pl.kho.luu(n); p.playSound(p.getLocation(), "ui.button.click", 0.5f, bat ? 0.8f : 1.5f); menu(p, nhom, t, chiCo); });
        }
        if (t > 0) m.dat(45, Menu.o(Material.ARROW, "&eTrang trước"), c -> menu(p, nhom, t - 1, chiCo)); if (t < max) m.dat(53, Menu.o(Material.ARROW, "&eTrang sau"), c -> menu(p, nhom, t + 1, chiCo));
        m.dat(47, Menu.o(Material.LIME_CONCRETE, "&a&lBật tất cả", "&7Nhóm: &f" + nhom.ten), c -> { ds.values().stream().filter(x -> x.nhom.contains(nhom)).forEach(x -> dat(p, n, x, true)); pl.kho.luu(n); menu(p, nhom, t, chiCo); });
        m.dat(51, Menu.o(Material.RED_CONCRETE, "&c&lTắt tất cả", "&7Nhóm: &f" + nhom.ten), c -> { ds.values().stream().filter(x -> x.nhom.contains(nhom)).forEach(x -> dat(p, n, x, false)); pl.kho.luu(n); menu(p, nhom, t, chiCo); });
        m.dat(49, Menu.o(chiCo ? Material.ENDER_EYE : Material.ENDER_PEARL, chiCo ? "&bĐang xem: chiêu đã có" : "&bĐang xem: tất cả chiêu", "&eBấm để đổi"), c -> menu(p, nhom, 0, !chiCo)); p.openInventory(m.getInventory());
    }
    private static String tam(NguoiChoi n, Muc m) { return m.khoa.startsWith("PB:") ? "&7Tầm ngắm: &f" + T.so(CanBang.tamPhep(n)) + " ô &8| &7duy trì &f" + T.so(CanBang.phapBao(n, 1)) + "s" : m.nhom.contains(Nhom.BAO_HO) ? "&7Thời gian: &f" + T.so(CanBang.baoHo(n, 1)) + "s" : m.nhom.contains(Nhom.THAN_THONG) ? "&7Tầm ngắm: &f" + T.so(CanBang.tamThan(n)) + " ô" : m.nhom.contains(Nhom.TAN_CONG) ? "&7Tầm ngắm: &f" + T.so(CanBang.tamPhep(n)) + " ô" : "&7Phụ trợ"; }
    /** Dùng cho /tutien debug chieu. */
    List<String> thongKe(NguoiChoi n) { List<String> l = new ArrayList<>(); for (Nhom x : Nhom.values()) { long t = ds.values().stream().filter(c -> c.nhom.contains(x)).count(), o = ds.values().stream().filter(c -> c.nhom.contains(x) && n.chieuTat.contains(c.khoa)).count(); l.add("&7" + x.ten + ": &a" + (t - o) + " bật &7/ &c" + o + " tắt"); } return l; }
}
