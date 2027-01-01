package vn.devducthangtech.tutien;

import org.bukkit.configuration.file.YamlConfiguration;
import java.util.*;

/** Dữ liệu tu vi của một người chơi. canhGioi 0 = phàm nhân, 1 = Luyện Khí... */
final class NguoiChoi {
    static final String[] TIEM_NANG = {"Thể Lực", "Công Kích", "Phòng Ngự", "Linh Lực"};
    final UUID id;
    final int[] ngheCap = new int[KyNghe.values().length], ngheXp = new int[KyNghe.values().length], tiemNang = new int[4];
    final EnumMap<KyNang, Integer> kyNang = new EnumMap<>(KyNang.class);
    volatile int canhGioi = 0, tang = 0;
    double tuVi, linhLuc;
    volatile LinhCan linhCan;
    EnumSet<NguHanh> he = EnumSet.noneOf(NguHanh.class);
    boolean daiThanh, trucCoDan, hoMachDan, tiLoiDan, hienBang = true;
    int diemKyNang, diemTiemNang, dinh;
    long vi, choDotPha, choDoKiep;
    KyNang chon = KyNang.LANG_BA;
    // v1.2.0: Danh hiệu & điểm danh
    String danhHieu = DanhHieu.TAN_THU.name();
    Set<String> moDanhHieu = new HashSet<>();
    long ngayDiemDanh = 0;
    int chuoiDiemDanh = 0;
    // v1.3.0: Lưu phái, Công pháp, Nghiệp lực, Cường độ (giữ lại khi Chuyển Tu), Random spawn, Sách tân thủ
    String luuPhai = null;
    boolean daNhanCongPhap = false;
    boolean daHocCongPhap = false;
    int nghiepLuc = 0;
    double cuongDo = 0.0; // phần trăm cường độ sức mạnh tích lũy, giữ lại khi Chuyển Tu
    boolean daRandomSpawn = false;
    boolean daNhanSach = false;
    int demDapDau = 0;
    long lanVungKiem = 0;
    long lanRtp = 0;
    // v1.7.0: Công pháp Ngự Phong/Phi Hành giảm tiêu hao (0-5) + Trạng thái rụng Kim Đan
    int capCongPhapPhiHanh = 0;
    boolean rungKimDan = false;
    // v1.6.0: Nội tại, nhiệm vụ, đan dược
    final EnumMap<NoiTai, Integer> noiTai = new EnumMap<>(NoiTai.class);
    final EnumSet<NoiTai> noiTaiDeo = EnumSet.noneOf(NoiTai.class);
    long batKhuatCho, hoTamDen, thanhTamCho;
    long nvNgay, nvTuan;
    final EnumSet<NhiemVu.Muc> nvDs = EnumSet.noneOf(NhiemVu.Muc.class), nvNhan = EnumSet.noneOf(NhiemVu.Muc.class);
    final EnumMap<NhiemVu.Muc, Integer> nvTienDo = new EnumMap<>(NhiemVu.Muc.class);
    // v1.9.0: Trang bị skill (ô 1-4), Thần Thông (ô Z/X/C/V/B), Nhiệm vụ chính tuyến
    final KyNang[] oKyNang = new KyNang[4];
    final EnumMap<ThanThong, Integer> thanThong = new EnumMap<>(ThanThong.class);
    final ThanThong[] oThanThong = new ThanThong[ThanThong.SO_O];
    int chinhTuyen = 0;
    // v1.14.0: Ô trang bị Hộ Thân Thuẫn (pháp khí bay quanh thân)
    String thuanLoai = null;
    int thuanBen = 0;
    int thuanBenMax = 0;
    // v1.17.0: lĩnh ngộ từng bộ công pháp, kỳ thư đã học, tự sinh kiếm khí khi vung kiếm
    final EnumMap<BoCongPhap, Double> ngoDao = new EnumMap<>(BoCongPhap.class);
    final EnumSet<BoCongPhap> kyThu = EnumSet.noneOf(BoCongPhap.class);
    boolean kiemKhiTuDong = true;
    long nietBanCho; // v1.18.0: Niết Bàn hồi lại
    // v1.19.0: Trùng Số, Hồn Lực, hiệu ứng thiền, Thanh Thần Đan, bí cảnh
    double trungSo, honLuc;
    boolean hieuUngThien = true;
    long thanhThanDen;
    int thienLien; // số giây thiền dồn lại, đủ mốc thì đan điền bão hòa; nghỉ thì vơi dần
    final Map<String, Long> biCanhCho = new HashMap<>();
    String veTuBiCanh; // chỗ đứng trước khi vào bí cảnh, để thoát game giữa chừng vẫn về được
    // chỉ dùng trong phiên
    boolean moHetCongPhap; // OP mở hết mọi bộ công pháp
    long lanNgoKiem, lanKiemKhi, lanNgoThe, lanNgoDao;
    int trangKyNang;
    final Map<String, Long> choPhaBao = new HashMap<>(); // "LOAI:chiêu" -> mốc hết hồi
    // v1.20.0: 4 ô pháp bảo bay quanh thân. Thuẫn ở ô 3 vẫn lưu bằng thuanLoai/thuanBen như bản cũ.
    final org.bukkit.inventory.ItemStack[] oPhapBao = new org.bukkit.inventory.ItemStack[4]; final OTrangBi.Mon[] oMon = new OTrangBi.Mon[4]; final String[] oHong = new String[4];
    boolean tatBay; int nguSac;
    long phanDen, camLangDen; double phanTiLe;
    void thuanLoaiNeuO(int o) { if (o == 2) { thuanLoai = null; thuanBen = 0; thuanBenMax = 0; } }
    final List<KyNang> chuoiChieu = new ArrayList<>(); long chuoiLuc, khiThuanCho;
    volatile String rank = "";
    final EnumMap<KyNang, Long> hoiChieu = new EnumMap<>(KyNang.class);
    final EnumMap<ThanThong, Long> hoiChieuThanThong = new EnumMap<>(ThanThong.class);
    long hoTheDen; double hoTheGiam;
    boolean boHoiChieu;
    boolean cheDoSkill = false;
    int oTruocSkill = 0;
    KyNang dangChonGanKyNang = null;
    ThanThong dangChonGanThanThong = null;
    NoiTai dangChonGanNoiTai = null;

    // v1.24.0: chiêu bị tắt, công đức / sát khí, đan độc, 6 ô hộ thân
    final Set<String> chieuTat = new HashSet<>(); int congDuc, satKhi;
    double danDoc; final org.bukkit.inventory.ItemStack[] oHoThan = new org.bukkit.inventory.ItemStack[HoThan.SO_O]; final String[] oHoThanHong = new String[HoThan.SO_O]; HoThan.ChiSo csHoThan = HoThan.ChiSo.KHONG;
    final Set<String> duocVien = new LinkedHashSet<>(); // "world;x;y;z" các gốc tự trồng
    long hoPhuCho, cuuMangCho; final Map<String, Long> buff = new HashMap<>(); // buff đan, phù: tên -> mốc hết

    NguoiChoi(UUID id) { this.id = id; }
    boolean coBuff(String k) { return buff.getOrDefault(k, 0L) > System.currentTimeMillis(); }

    void xoaHoiChieu() {
        choDotPha = 0; choDoKiep = 0;
        batKhuatCho = 0; nietBanCho = 0; thanhTamCho = 0; khiThuanCho = 0;
        lanRtp = 0; lanVungKiem = 0;
        hoiChieu.clear(); hoiChieuThanThong.clear(); choPhaBao.clear(); biCanhCho.clear();
    }

    int tongNghe() { int t = 0; for (int c : ngheCap) t += c; return t; }

    LuuPhai layLuuPhai() { return LuuPhai.tim(luuPhai); }

    DanhHieu layDanhHieu() {
        DanhHieu d = DanhHieu.tim(danhHieu);
        return d == null ? DanhHieu.TAN_THU : d;
    }

    YamlConfiguration ghi() {
        YamlConfiguration y = new YamlConfiguration();
        for (KyNghe k : KyNghe.values()) { y.set("nghe." + k + ".cap", ngheCap[k.ordinal()]); y.set("nghe." + k + ".xp", ngheXp[k.ordinal()]); }
        kyNang.forEach((k, v) -> y.set("ky-nang." + k, v));
        for (int i = 0; i < 4; i++) y.set("tiem-nang." + i, tiemNang[i]);
        y.set("canh-gioi", canhGioi); y.set("tang", tang); y.set("tu-vi", tuVi); y.set("linh-luc", linhLuc); y.set("ban-chi-so", 120);
        y.set("linh-can", linhCan == null ? null : linhCan.name());
        y.set("he", he.stream().map(Enum::name).toList());
        y.set("dai-thanh", daiThanh); y.set("truc-co-dan", trucCoDan); y.set("ho-mach-dan", hoMachDan); y.set("ti-loi-dan", tiLoiDan);
        y.set("hien-bang", hienBang); y.set("diem-ky-nang", diemKyNang); y.set("diem-tiem-nang", diemTiemNang); y.set("dinh", dinh);
        y.set("vi", vi); y.set("cho-dot-pha", choDotPha); y.set("cho-do-kiep", choDoKiep); y.set("chon", chon.name());
        y.set("danh-hieu", danhHieu);
        y.set("mo-danh-hieu", new ArrayList<>(moDanhHieu));
        y.set("ngay-diem-danh", ngayDiemDanh);
        y.set("chuoi-diem-danh", chuoiDiemDanh);
        y.set("luu-phai", luuPhai);
        y.set("da-nhan-cong-phap", daNhanCongPhap);
        y.set("da-hoc-cong-phap", daHocCongPhap);
        y.set("nghiep-luc", nghiepLuc);
        y.set("cuong-do", cuongDo);
        y.set("da-random-spawn", daRandomSpawn);
        y.set("da-nhan-sach", daNhanSach);
        y.set("cong-phap-phi-hanh", capCongPhapPhiHanh);
        y.set("rung-kim-dan", rungKimDan);
        noiTai.forEach((k, v) -> y.set("noi-tai." + k.name(), v));
        y.set("noi-tai-deo", noiTaiDeo.stream().map(Enum::name).toList());
        y.set("bat-khuat-cho", batKhuatCho); y.set("ho-tam-den", hoTamDen); y.set("thanh-tam-cho", thanhTamCho);
        y.set("nhiem-vu.ngay", nvNgay); y.set("nhiem-vu.tuan", nvTuan);
        y.set("nhiem-vu.ds", nvDs.stream().map(Enum::name).toList());
        y.set("nhiem-vu.da-nhan", nvNhan.stream().map(Enum::name).toList());
        nvTienDo.forEach((k, v) -> y.set("nhiem-vu.tien-do." + k.name(), v));
        List<String> okn = new ArrayList<>();
        for (KyNang k : oKyNang) okn.add(k == null ? "" : k.name());
        y.set("o-ky-nang", okn);
        thanThong.forEach((k, v) -> y.set("than-thong." + k.name(), v));
        List<String> ott = new ArrayList<>();
        for (ThanThong t : oThanThong) ott.add(t == null ? "" : t.name());
        y.set("o-than-thong", ott);
        ngoDao.forEach((k, v) -> y.set("ngo-dao." + k.name(), v));
        y.set("ky-thu", kyThu.stream().map(Enum::name).toList());
        y.set("kiem-khi-tu-dong", kiemKhiTuDong);
        y.set("niet-ban-cho", nietBanCho);
        y.set("mo-het-cong-phap", moHetCongPhap);
        y.set("trung-so", trungSo); y.set("hon-luc", honLuc); y.set("hieu-ung-thien", hieuUngThien); y.set("thanh-than-den", thanhThanDen); y.set("thien-lien", thienLien);
        biCanhCho.forEach((k, v) -> { if (v > System.currentTimeMillis()) y.set("bi-canh-cho." + k, v); });
        y.set("ve-tu-bi-canh", veTuBiCanh);
        y.set("chinh-tuyen", chinhTuyen);
        for (int i = 0; i < 4; i++) // món đọc hỏng thì ghi lại đúng chuỗi cũ, không làm mất đồ
            y.set("o-phap-bao." + (i + 1), oPhapBao[i] != null ? Base64.getEncoder().encodeToString(oPhapBao[i].serializeAsBytes()) : oHong[i]);
        y.set("tat-bay", tatBay); y.set("ngu-sac", nguSac);
        y.set("chieu-tat", new ArrayList<>(chieuTat)); y.set("phe", PhePhai.cua(this).name()); y.set("cong-duc", congDuc); y.set("sat-khi", satKhi); y.set("dan-doc", danDoc); y.set("cuu-mang-cho", cuuMangCho); y.set("duoc-vien", new ArrayList<>(duocVien));
        for (int i = 0; i < oHoThan.length; i++) y.set("ho-than." + (i + 1), oHoThan[i] != null ? Base64.getEncoder().encodeToString(oHoThan[i].serializeAsBytes()) : oHoThanHong[i]);
        buff.forEach((k, v) -> { if (v > System.currentTimeMillis()) y.set("buff." + k, v); });
        y.set("thuan.loai", thuanLoai);
        y.set("thuan.ben", thuanBen);
        y.set("thuan.ben-max", thuanBenMax);
        return y;
    }

    static NguoiChoi doc(UUID id, YamlConfiguration y) {
        NguoiChoi n = new NguoiChoi(id);
        for (KyNghe k : KyNghe.values()) { n.ngheCap[k.ordinal()] = y.getInt("nghe." + k + ".cap"); n.ngheXp[k.ordinal()] = y.getInt("nghe." + k + ".xp"); }
        for (KyNang k : KyNang.values()) if (y.contains("ky-nang." + k)) n.kyNang.put(k, y.getInt("ky-nang." + k));
        for (int i = 0; i < 4; i++) n.tiemNang[i] = y.getInt("tiem-nang." + i);
        n.canhGioi = y.getInt("canh-gioi"); n.tang = y.getInt("tang"); n.tuVi = y.getDouble("tu-vi"); n.linhLuc = y.getInt("ban-chi-so") >= 120 ? soThuc(y.get("linh-luc")) : Double.MAX_VALUE / 1e30; // hồ sơ trước v1.20 dùng thang cũ: cho đầy, apDung sẽ kẹp về trần
        String lc = y.getString("linh-can"); if (lc != null) n.linhCan = LinhCan.valueOf(lc);
        for (String s : y.getStringList("he")) n.he.add(NguHanh.valueOf(s));
        n.daiThanh = y.getBoolean("dai-thanh"); n.trucCoDan = y.getBoolean("truc-co-dan"); n.hoMachDan = y.getBoolean("ho-mach-dan"); n.tiLoiDan = y.getBoolean("ti-loi-dan");
        n.hienBang = y.getBoolean("hien-bang", true); n.diemKyNang = y.getInt("diem-ky-nang"); n.diemTiemNang = y.getInt("diem-tiem-nang"); n.dinh = y.getInt("dinh");
        n.vi = y.getLong("vi"); n.choDotPha = y.getLong("cho-dot-pha"); n.choDoKiep = y.getLong("cho-do-kiep");
        try { n.chon = KyNang.valueOf(y.getString("chon", "LANG_BA")); } catch (IllegalArgumentException e) { n.chon = KyNang.LANG_BA; } // đổi tên chiêu không được làm hỏng cả file
        n.danhHieu = y.getString("danh-hieu", DanhHieu.TAN_THU.name());
        n.moDanhHieu.addAll(y.getStringList("mo-danh-hieu"));
        n.ngayDiemDanh = y.getLong("ngay-diem-danh", 0);
        n.chuoiDiemDanh = y.getInt("chuoi-diem-danh", 0);
        n.luuPhai = y.getString("luu-phai", null);
        n.daNhanCongPhap = y.getBoolean("da-nhan-cong-phap", false);
        n.daHocCongPhap = y.getBoolean("da-hoc-cong-phap", false);
        n.nghiepLuc = y.getInt("nghiep-luc", 0);
        n.cuongDo = y.getDouble("cuong-do", 0.0);
        n.daRandomSpawn = y.getBoolean("da-random-spawn", false);
        n.daNhanSach = y.getBoolean("da-nhan-sach", false);
        n.capCongPhapPhiHanh = Math.max(0, Math.min(5, y.getInt("cong-phap-phi-hanh", 0)));
        n.rungKimDan = y.getBoolean("rung-kim-dan", false);
        for (NoiTai k : NoiTai.values()) if (y.contains("noi-tai." + k.name())) n.noiTai.put(k, Math.max(1, Math.min(NoiTai.MAX, y.getInt("noi-tai." + k.name()))));
        List<String> deo = y.getStringList("noi-tai-deo");
        for (NoiTai k : NoiTai.values()) if (deo.contains(k.name()) && n.noiTai.containsKey(k) && n.noiTaiDeo.size() < NoiTai.DEO_MAX) n.noiTaiDeo.add(k);
        n.batKhuatCho = y.getLong("bat-khuat-cho"); n.hoTamDen = y.getLong("ho-tam-den"); n.thanhTamCho = y.getLong("thanh-tam-cho");
        n.nvNgay = y.getLong("nhiem-vu.ngay"); n.nvTuan = y.getLong("nhiem-vu.tuan");
        List<String> ds = y.getStringList("nhiem-vu.ds"), nhan = y.getStringList("nhiem-vu.da-nhan");
        for (NhiemVu.Muc m : NhiemVu.Muc.values()) {
            if (!ds.contains(m.name())) continue;
            n.nvDs.add(m); n.nvTienDo.put(m, y.getInt("nhiem-vu.tien-do." + m.name()));
            if (nhan.contains(m.name())) n.nvNhan.add(m);
        }
        List<String> okn = y.getStringList("o-ky-nang");
        for (int i = 0; i < Math.min(okn.size(), n.oKyNang.length); i++) {
            String s = okn.get(i);
            if (s != null && !s.isEmpty()) try {
                KyNang k = KyNang.valueOf(s);
                if (n.kyNang.containsKey(k)) n.oKyNang[i] = k;
            } catch (IllegalArgumentException ignored) {}
        }
        for (ThanThong t : ThanThong.values()) {
            if (y.contains("than-thong." + t.name())) n.thanThong.put(t, Math.max(1, Math.min(ThanThong.MAX, y.getInt("than-thong." + t.name()))));
        }
        List<String> ott = y.getStringList("o-than-thong");
        for (int i = 0; i < Math.min(ott.size(), n.oThanThong.length); i++) {
            String s = ott.get(i);
            if (s != null && !s.isEmpty()) {
                ThanThong t = ThanThong.tim(s);
                if (t != null && n.thanThong.containsKey(t)) n.oThanThong[i] = t;
            }
        }
        for (BoCongPhap b : BoCongPhap.values()) if (y.contains("ngo-dao." + b.name())) n.ngoDao.put(b, y.getDouble("ngo-dao." + b.name()));
        for (String s : y.getStringList("ky-thu")) { BoCongPhap b = BoCongPhap.tim(s); if (b != null) n.kyThu.add(b); }
        n.kiemKhiTuDong = y.getBoolean("kiem-khi-tu-dong", true);
        n.nietBanCho = y.getLong("niet-ban-cho");
        n.moHetCongPhap = y.getBoolean("mo-het-cong-phap", false);
        n.trungSo = Math.max(0, Math.min(100, y.getDouble("trung-so"))); n.honLuc = Math.max(0, Math.min(100, y.getDouble("hon-luc")));
        n.hieuUngThien = y.getBoolean("hieu-ung-thien", true); n.thanhThanDen = y.getLong("thanh-than-den"); n.thienLien = y.getInt("thien-lien");
        var bcc = y.getConfigurationSection("bi-canh-cho"); if (bcc != null) for (String s : bcc.getKeys(false)) n.biCanhCho.put(s, bcc.getLong(s));
        n.veTuBiCanh = y.getString("ve-tu-bi-canh");
        n.chinhTuyen = y.getInt("chinh-tuyen", 0);
        for (int i = 0; i < 4; i++) {
            String s = y.getString("o-phap-bao." + (i + 1)); if (s == null || s.isEmpty()) continue;
            try { OTrangBi.ganO(n, i, org.bukkit.inventory.ItemStack.deserializeBytes(Base64.getDecoder().decode(s))); if (n.oMon[i] == null) throw new IllegalStateException("không còn là pháp bảo"); }
            catch (RuntimeException | LinkageError e) { n.oPhapBao[i] = null; n.oMon[i] = null; n.oHong[i] = s; org.bukkit.Bukkit.getLogger().warning("[TuTien] Ô pháp bảo " + (i + 1) + " của " + id + " không đọc được, giữ nguyên dữ liệu: " + e.getMessage()); }
        }
        n.chieuTat.addAll(y.getStringList("chieu-tat")); n.congDuc = y.getInt("cong-duc"); n.satKhi = y.getInt("sat-khi"); n.danDoc = Math.max(0, Math.min(100, y.getDouble("dan-doc"))); n.cuuMangCho = y.getLong("cuu-mang-cho"); n.duocVien.addAll(y.getStringList("duoc-vien"));
        for (int i = 0; i < n.oHoThan.length; i++) {
            String s = y.getString("ho-than." + (i + 1)); if (s == null || s.isEmpty()) continue;
            try { n.oHoThan[i] = org.bukkit.inventory.ItemStack.deserializeBytes(Base64.getDecoder().decode(s)); if (HoThan.doc(n.oHoThan[i]) == null) throw new IllegalStateException("không còn là trang bị hộ thân"); }
            catch (RuntimeException | LinkageError e) { n.oHoThan[i] = null; n.oHoThanHong[i] = s; org.bukkit.Bukkit.getLogger().warning("[TuTien] Ô hộ thân " + (i + 1) + " của " + id + " không đọc được, giữ nguyên dữ liệu: " + e.getMessage()); }
        }
        n.csHoThan = HoThan.tinh(n);
        var bf = y.getConfigurationSection("buff"); if (bf != null) for (String s : bf.getKeys(false)) n.buff.put(s, bf.getLong(s));
        n.tatBay = y.getBoolean("tat-bay"); n.nguSac = y.getInt("ngu-sac");
        n.thuanLoai = y.getString("thuan.loai", null);
        n.thuanBen = y.getInt("thuan.ben", 0);
        n.thuanBenMax = y.getInt("thuan.ben-max", 0);
        return n;
    }
    /** Số rất lớn dạng 1.2E57 có bộ đọc YAML hiểu là chữ. */
    private static double soThuc(Object o) {
        if (o instanceof Number x) return Luat.sach(x.doubleValue());
        try { return o == null ? 0 : Luat.sach(Double.parseDouble(o.toString())); } catch (NumberFormatException e) { return 0; }
    }
}
