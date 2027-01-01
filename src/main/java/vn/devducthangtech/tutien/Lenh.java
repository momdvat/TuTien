package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

final class Lenh implements TabExecutor {
    private final TuTienPlugin pl;
    Lenh(TuTienPlugin pl) { this.pl = pl; }

    @Override public boolean onCommand(CommandSender s, Command c, String nhan, String[] a) {
        String cmd = c.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("ttop")) { opCommand(s, a); return true; }
        if (cmd.equals("tutien")) { if (a.length > 0 && a[0].equalsIgnoreCase("debug")) KiemTra.lenh(pl, s, a); else tuTien(s, a); return true; }
        if (!(s instanceof Player p)) { s.sendMessage("Lệnh này chỉ dùng trong game."); return true; }
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return true;
        switch (cmd) {
            case "menu" -> pl.giaoDien.menuTong(p);
            case "hd" -> pl.giaoDien.huongDan(p, 0);
            case "sachhd" -> { pl.cho(p, SachHuongDan.tao()); T.gui(p, "&aĐã nhận " + Lang.raw("book_title", "Tu tiên nhập môn bảo điển") + "!"); }
            case "luuphai" -> pl.giaoDien.luuPhaiMenu(p);
            case "tangkinh" -> pl.giaoDien.tangKinhCac(p);
            case "congphap" -> pl.giaoDien.congPhap(p, a.length > 0 ? BoCongPhap.tim(a[0]) : null);
            case "quayruong" -> pl.giaoDien.quayRuong(p);
            case "rtp" -> pl.randomSpawn(p, false);
            case "spam" -> pl.khongGian.denChuThanh(p);
            case "khonggian" -> pl.giaoDien.khongGianMenu(p);
            case "danhhieu" -> pl.giaoDien.danhHieu(p);
            case "nangcap" -> pl.giaoDien.nangCap(p);
            case "diemdanh" -> pl.giaoDien.diemDanh(p);
            case "bxh" -> pl.giaoDien.bxh(p);
            case "tuvi" -> {
                Player q = a.length > 0 ? Bukkit.getPlayerExact(a[0]) : p;
                if (q == null) T.gui(p, "&cKhông thấy người chơi đó."); else pl.giaoDien.tuVi(p, q);
            }
            case "tuluyen" -> { if (a.length > 0 && a[0].equalsIgnoreCase("hieuung")) pl.tuLuyen.doiHieuUng(p, n); else pl.tuLuyen.ngoi(p, true); }
            case "donquang" -> pl.thiTrien.dung(p, KyNang.DON_QUANG);
            case "bicanh" -> {
                String x = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
                if (x.equals("roi")) { if (!pl.biCanh.ve(p)) T.gui(p, "&cNgươi không ở trong bí cảnh."); }
                else if (x.equals("boqua") && p.hasPermission("tutien.admin")) pl.biCanh.boQua(p);
                else pl.biCanh.menu(p);
            }
            case "daugia" -> { if (a.length > 0 && a[0].equalsIgnoreCase("ban")) pl.dauGia.ban(p, a); else pl.dauGia.menu(p, 0); }
            case "sit" -> pl.tuLuyen.ngoi(p, false);
            case "phihanh" -> {
                String loai = nhan.toLowerCase(Locale.ROOT);
                if (a.length > 0 && a[0].equalsIgnoreCase("donquang")) { pl.thiTrien.dung(p, KyNang.DON_QUANG); return true; }
                boolean nguKiem = loai.equals("ngukiem") || (a.length > 0 && a[0].equalsIgnoreCase("kiem"));
                if (loai.equals("ngukhi") && n.canhGioi == 1) {
                    if (pl.phiHanh.dangBay(p.getUniqueId())) pl.phiHanh.tat(p, "&eĐã thu hồi linh khí, hạ cánh an toàn.");
                    else pl.thiTrien.dung(p, KyNang.NGU_KHI);
                } else pl.phiHanh.togglePhiHanh(p, n, nguKiem);
            }
            case "dotpha" -> pl.dotPha(p);
            case "dokiep" -> pl.doKiep.batDau(p, n);
            case "kynang" -> {
                if (a.length == 0) pl.giaoDien.kyNang(p);
                else try { pl.thiTrien.dung(p, KyNang.valueOf(a[0].toUpperCase(Locale.ROOT))); }
                catch (IllegalArgumentException e) { T.gui(p, "&cKhông có kỹ năng đó."); }
            }
            case "tubao" -> pl.thiTrien.dung(p, KyNang.TU_BAO);
            case "uyap" -> pl.uyAp.xuLyLenh(p, n, a);
            case "thanthong" -> {
                if (a.length == 0) pl.giaoDien.thanThong(p);
                else {
                    String arg = a[0].equalsIgnoreCase("cast") && a.length > 1 ? a[1] : a[0];
                    int idx = ThanThong.chiSoPhim(arg);
                    if (idx >= 0 && idx < ThanThong.SO_O) {
                        ThanThong tt = n.oThanThong[idx];
                        if (tt == null) T.gui(p, "&8Ô Thần Thông [" + ThanThong.PHIM[idx] + "] đang trống! Mở &f/thanthong &8để gán.");
                        else ThanThong.thiTrien(pl, p, tt);
                    } else {
                        ThanThong tt = ThanThong.tim(arg);
                        if (tt != null) ThanThong.thiTrien(pl, p, tt);
                        else T.gui(p, "&cDùng: &f/thanthong &choặc &f/thanthong cast <z|x|c|v|b>");
                    }
                }
            }
            case "nghe" -> pl.giaoDien.nghe(p);
            case "tushop" -> pl.giaoDien.shop(p);
            case "shop" -> pl.shopKhoi.mo(p, 0, 0);
            case "ttgia" -> pl.giaEditor.moChinh(p);
            case "choden" -> pl.giaoDien.choDen(p);
            case "bangtuvi" -> { n.hienBang = !n.hienBang; pl.hienThi(p, n); T.gui(p, n.hienBang ? "Đã bật bảng tu vi." : "Đã tắt bảng tu vi."); }
            case "linhthach" -> linhThach(p, n, a);
            case "phabao" -> pl.oTrangBi.lenh(p, a);
            case "phapkhi" -> pl.phapKhi.menuTrangBi(p);
            case "luyenkhi" -> pl.luyenKhiMenu.mo(p);
            case "chieu" -> pl.batTat.menu(p, BatTat.Nhom.TAN_CONG, 0, true);
            case "hothan" -> pl.hoThan.menu(p);
            case "duocvien" -> pl.linhDuoc.menu(p);
            case "luyenphu" -> pl.luyenKhiMenu.moLuyenPhu(p);
            case "khamngoc" -> pl.phaBao.kham(p);
            case "tui" -> pl.tui.mo(p);
            case "luyendan" -> pl.luyenDan.menu(p);
            case "nhiemvu" -> pl.nhiemVu.menu(p);
            case "noitai" -> pl.giaoDien.noiTai(p);
        }
        return true;
    }

    // ---------- LỆNH OP RIÊNG (/ttop) ----------
    private void opCommand(CommandSender s, String[] a) {
        if (!s.hasPermission("tutien.admin")) { T.gui(s, "&cChỉ OP mới được dùng lệnh này!"); return; }
        String k = a.length == 0 ? "help" : a[0].toLowerCase(Locale.ROOT);
        try {
            switch (k) {
                case "help" -> {
                    s.sendMessage(T.c("&c&l=== LỆNH OP TU TIÊN (/ttop) ==="));
                    s.sendMessage(T.c("&f/ttop reload &7- Tải lại config.yml & menus.yml"));
                    s.sendMessage(T.c("&f/ttop menu [tên_menu|menus|reload] &7- &eGUI chỉnh sửa 23 menu + Chọn chức năng (Shift+Phải)"));
                    s.sendMessage(T.c("&f/ttop gia &7(hoặc &f/setgia&7) - &aMenu đồ vật Tu Tiên & Khối MC để set giá"));
                    s.sendMessage(T.c("&f/ttop sync &7- Xem trạng thái Vault, PAPI, Triều Không Gian"));
                    s.sendMessage(T.c("&f/ttop items &7(hoặc &f/ttop kho&7) - &aMenu OP lấy toàn bộ vật phẩm, pháp khí, phù lục, bí tịch, pháp bảo để test"));
                    s.sendMessage(T.c("&f/ttop test &7- &eBộ lệnh TEST nhanh cảnh giới/chỉ số/chiêu thức/danh hiệu"));
                    s.sendMessage(T.c("&f/ttop nocd [người] [on|off|clear] &7- Xóa & bật/tắt bỏ hồi chiêu (test đột phá/độ kiếp/kỹ năng)"));
                    s.sendMessage(T.c("&f/ttop give <người> <vật phẩm|KIEM_GO_HA|PHI_KIEM_TIEN...> [sl] &7- Trao vật phẩm/trang bị"));
                    s.sendMessage(T.c("&f/ttop set <người> <cảnh giới 0-" + pl.luat.ds.size() + "> <tầng>"));
                    s.sendMessage(T.c("&f/ttop addtuvi <người> <số> &7| &f/ttop addlt <người> <số>"));
                    s.sendMessage(T.c("&f/ttop setlc <người> <linh căn> &7| &f/ttop title <người> <danh hiệu>"));
                    s.sendMessage(T.c("&f/ttop city &7| &f/ttop city setspawn | lock <on|off> | radius <số> | info"));
                    s.sendMessage(T.c("&f/ttop rebuildcity &7| &f/ttop setspawn"));
                    s.sendMessage(T.c("&f/ttop npc spawn <loại> &7| &f/ttop npc move <id> | remove | list | clear"));
                    s.sendMessage(T.c("&f/ttop book <người> <mã_sách> &7| &f/ttop skill unlockall|clear <người>"));
                    s.sendMessage(T.c("&f/ttop npc spawn|clear chuthanh &7- NPC Chủ Thành &7| &f/ttop choden"));
                    s.sendMessage(T.c("&f/ttop npc spawnall_main &7- Đặt cả cụm NPC quanh Chủ Thành &7| &f/ttop npc dialog <id> <lời thoại|xoa>"));
                    s.sendMessage(T.c("&f/ttop yeuthu <info|cap|spawn|set|thu|tantu> &7- Quản lý Yêu Thú (cấu hình theo biome: yeu_thu_biomes.yml)"));
                    s.sendMessage(T.c("&f/bicanh boqua &7- OP: hạ hết quái đang có trong bí cảnh để test nhanh"));
                }
                case "items", "kho", "testitem", "opitems" -> {
                    if (s instanceof Player p) pl.opItemMenu.mo(p, 0, 0);
                    else T.gui(s, "Chỉ dùng trong game.");
                }
                case "yeuthu", "yt" -> pl.yeuThu.xuLyLenh(s, a);
                case "test" -> testCommand(s, a);
                case "nocd", "clearcd" -> nocdCommand(s, a);
                case "menu" -> pl.menuEditor.xuLyLenh(s instanceof Player p ? p : null, s, a);
                case "gia", "setgia", "shopgia" -> {
                    if (s instanceof Player p) pl.giaEditor.moChinh(p);
                    else T.gui(s, "Chỉ dùng trong game.");
                }
                case "reload" -> { pl.taiLai(); T.gui(s, "&aĐã tải lại config v" + pl.getDescription().getVersion() + "."); }
                case "sync" -> {
                    T.gui(s, "&bTrạng thái TuTien v" + pl.getDescription().getVersion() + ":");
                    T.gui(s, "&7- Vault: " + (pl.tien.co() ? "&aOK &f(" + pl.tien.nguon() + ")" : "&cKhông có"));
                    T.gui(s, "&7- PAPI: " + (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null ? "&aOK (%tutien_*%)" : "&cKhông có"));
                    T.gui(s, "&7- Triều Không Gian: " + (pl.khongGian.world() != null ? "&a" + pl.khongGian.world().getName() : "&cChưa tạo"));
                    T.gui(s, "&7- Chợ đen: &f" + pl.choDen.hang().size() + " món, đổi sau " + pl.choDen.conPhut() + "p");
                }
                case "choden" -> {
                    pl.choDen.epLamMoi();
                    Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&8Chợ đen vừa được làm mới đột xuất! &7/choden"));
                    T.gui(s, "&aĐã làm mới hàng chợ đen.");
                }
                case "city" -> {
                    if (a.length < 2) {
                        if (s instanceof Player p) pl.khongGian.denChuThanh(p);
                        else T.gui(s, "Chỉ dùng trong game.");
                        break;
                    }
                    String csub = a[1].toLowerCase(Locale.ROOT);
                    switch (csub) {
                        case "setspawn" -> opCommand(s, new String[]{"setspawn"});
                        case "lock" -> {
                            boolean on = a.length < 3 || !a[2].equalsIgnoreCase("off");
                            pl.getConfig().set("trieu-khong-gian.khoa-vung", on);
                            pl.saveConfig();
                            T.gui(s, "&aĐã " + (on ? "&lBẬT KHÓA" : "&c&lTẮT KHÓA") + " &avùng bảo vệ Chủ Thành (chống phá/đặt/PvP)!");
                        }
                        case "radius" -> {
                            int r = Math.max(5, Math.min(500, Integer.parseInt(a[2])));
                            pl.getConfig().set("trieu-khong-gian.ban-kinh-bao-ve", r);
                            pl.saveConfig();
                            T.gui(s, "&aĐã chỉnh bán kính bảo vệ Chủ Thành thành &f" + r + " block&a!");
                        }
                        case "info" -> {
                            boolean lock = pl.getConfig().getBoolean("trieu-khong-gian.khoa-vung", true);
                            int r = pl.getConfig().getInt("trieu-khong-gian.ban-kinh-bao-ve", TrieuKhongGian.BAN_KINH_BAO_VE);
                            Location sp = pl.khongGian.viTriChuThanh();
                            T.gui(s, "&b&lThông Tin Chủ Thành:");
                            T.gui(s, "&7- World: &f" + (sp.getWorld() == null ? "chưa tạo" : sp.getWorld().getName()));
                            T.gui(s, "&7- Spawn: &f" + Math.round(sp.getX()) + ", " + Math.round(sp.getY()) + ", " + Math.round(sp.getZ()));
                            T.gui(s, "&7- Khóa bảo vệ: " + (lock ? "&aBẬT" : "&cTẮT") + " &7| Bán kính: &f" + r + " block");
                        }
                        default -> T.gui(s, "&cDùng: &f/ttop city [setspawn|lock <on|off>|radius <số>|info]");
                    }
                }
                case "book" -> {
                    Player q = Bukkit.getPlayerExact(a[1]);
                    if (q == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    ItemStack sach = BiTich.taoTuMa(a[2]);
                    if (sach == null) {
                        T.gui(s, "&cKhông tìm thấy Bí Tịch: " + a[2] + ". Dùng tiền tố &fKN_&c, &fTT_&c, &fNT_ &cvd: &fKN_NGU_KIEM, TT_THIEN_PHAT_LOI, NT_TU_HOI_LINH");
                        return;
                    }
                    pl.cho(q, sach);
                    T.gui(s, "&aĐã phát Bí Tịch " + sach.getItemMeta().getDisplayName() + " &acho &f" + q.getName());
                }
                case "ngo" -> {
                    if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop ngo <người> <" + String.join("|", Arrays.stream(BoCongPhap.values()).map(Enum::name).toList()) + "> <số>"); return; }
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId()); BoCongPhap b = BoCongPhap.tim(a[2]);
                    if (n == null || b == null) { T.gui(s, "&cSai người chơi hoặc tên công pháp."); return; }
                    if (!b.co(n)) { T.gui(s, "&c" + q.getName() + " chưa tu " + b.ten + "."); return; }
                    n.ngoDao.merge(b, Math.max(0, Double.parseDouble(a[3])), Double::sum);
                    BoCongPhap.kiemTra(pl, q, n); pl.kho.luu(n);
                    T.gui(s, "&a" + b.tenNgo + " của &f" + q.getName() + "&a: &e" + T.so(n.ngoDao.get(b)));
                }
                case "skill" -> {
                    if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop skill <unlockall|clear> <người>"); return; }
                    Player q = Bukkit.getPlayerExact(a[2]);
                    NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    if (a[1].equalsIgnoreCase("unlockall")) {
                        n.moHetCongPhap = true;
                        for (KyNang kn : KyNang.values()) n.kyNang.putIfAbsent(kn, 1);
                        for (ThanThong tt : ThanThong.values()) n.thanThong.putIfAbsent(tt, 1);
                        for (NoiTai nt : NoiTai.values()) n.noiTai.putIfAbsent(nt, 1);
                        pl.kho.luu(n);
                        T.gui(s, "&aĐã mở khóa toàn bộ Pháp Thuật, Thần Thông & Bị Động cho &f" + q.getName());
                    } else if (a[1].equalsIgnoreCase("clear")) {
                        n.kyNang.clear(); Arrays.fill(n.oKyNang, null);
                        n.moHetCongPhap = false; n.ngoDao.clear(); n.kyThu.clear();
                        n.thanThong.clear(); Arrays.fill(n.oThanThong, null);
                        n.noiTai.clear(); n.noiTaiDeo.clear();
                        pl.kho.luu(n);
                        T.gui(s, "&eĐã xóa toàn bộ skill đã học của &f" + q.getName());
                    } else {
                        T.gui(s, "&cDùng: &f/ttop skill <unlockall|clear> <người>");
                    }
                }
                case "rebuildcity" -> {
                    pl.khongGian.xayChuThanh(true);
                    T.gui(s, "&aĐã xây lại Chủ Thành và spawn đủ 7 NPC!");
                }
                case "setspawn" -> {
                    if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                    Location l = p.getLocation();
                    pl.getConfig().set("trieu-khong-gian.spawn.world", l.getWorld().getName());
                    pl.getConfig().set("trieu-khong-gian.spawn.x", l.getX());
                    pl.getConfig().set("trieu-khong-gian.spawn.y", l.getY());
                    pl.getConfig().set("trieu-khong-gian.spawn.z", l.getZ());
                    pl.getConfig().set("trieu-khong-gian.spawn.yaw", (double) l.getYaw());
                    pl.getConfig().set("trieu-khong-gian.spawn.pitch", (double) l.getPitch());
                    pl.saveConfig();
                    T.gui(s, "&aĐã đặt điểm dịch chuyển &f/spam &atại vị trí hiện tại!");
                }
                case "npc" -> {
                    String sub = a.length < 2 ? "spawn" : a[1].toLowerCase(Locale.ROOT);
                    boolean thanh = a.length > 2 && a[2].equalsIgnoreCase("chuthanh");
                    if (sub.equals("list")) pl.npc.lietKe(s);
                    else if (sub.equals("move")) {
                        if (!(s instanceof Player p)) { T.gui(s, "Chỉ dùng trong game."); return; }
                        if (a.length < 3) { T.gui(s, "&cDùng: &f/ttop npc move <id>"); return; }
                        pl.npc.diChuyen(p, Integer.parseInt(a[2]));
                    }
                    else if (sub.equals("spawnall_main")) {
                        int x = pl.npc.datCaCum(), thieu = pl.npc.conThieu();
                        T.gui(s, "&aĐã đặt thêm &f" + x + " &aNPC quanh Chủ Thành &7(loại đã có thì bỏ qua). Gỡ hết: &f/ttop npc clear");
                        if (thieu > 0) T.gui(s, "&eCòn " + thieu + " NPC không tìm được chỗ đứng trong vòng 14-24 ô quanh tâm thành (map chưa có nền?). Đặt tay bằng &f/ttop npc spawn <loại>&e.");
                    }
                    else if (sub.equals("dialog")) {
                        if (a.length < 4) { T.gui(s, "&cDùng: &f/ttop npc dialog <id> <lời thoại> &7hoặc &f/ttop npc dialog <id> xoa"); return; }
                        pl.npc.datLoi(s, Integer.parseInt(a[2]), String.join(" ", Arrays.copyOfRange(a, 3, a.length)));
                    }
                    else if (sub.equals("clear") && !thanh) T.gui(s, "&aĐã xóa " + pl.npc.xoaHet() + " NPC tự đặt. &7NPC Chủ Thành: &f/ttop npc clear chuthanh");
                    else if (sub.equals("clear")) { pl.khongGian.xoaNpc(); T.gui(s, "&aĐã xóa toàn bộ NPC Chủ Thành."); }
                    else if (sub.equals("remove")) { if (s instanceof Player p) pl.npc.go(p); else T.gui(s, "Chỉ dùng trong game."); }
                    else if (!sub.equals("spawn")) T.gui(s, "&cDùng: &f/ttop npc spawn <loại> | spawnall_main | dialog | move | remove | list | clear");
                    else if (a.length > 2 && !thanh) {
                        NpcTuTien.Loai l = NpcTuTien.Loai.tim(a[2]);
                        if (l == null) T.gui(s, "&cLoại NPC: &f" + String.join(", ", Arrays.stream(NpcTuTien.Loai.values()).map(NpcTuTien.Loai::ma).toList()));
                        else if (s instanceof Player p) pl.npc.dat(p, l); else T.gui(s, "Chỉ dùng trong game.");
                    }
                    else { pl.khongGian.spawnNpc(); T.gui(s, "&aĐã spawn đủ 7 NPC trao đổi tại Chủ Thành."); }
                }
                case "give" -> {
                    Player q = Bukkit.getPlayerExact(a[1]);
                    if (q == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    String item = a[2].toUpperCase(Locale.ROOT);
                    int sl = a.length > 3 ? Math.max(1, Math.min(64, Integer.parseInt(a[3]))) : 1;
                    ItemStack it = taoItemAdmin(item, sl);
                    if (it == null) { T.gui(s, "&cKhông tìm thấy vật phẩm: " + item); return; }
                    pl.cho(q, it);
                    T.gui(s, "&aĐã trao &f" + sl + "x " + item + " &acho &f" + q.getName());
                }
                case "set" -> {
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    int cg = Integer.parseInt(a[2]), tang = Integer.parseInt(a[3]);
                    if (cg < 0 || cg > pl.luat.ds.size() || cg > 0 && (tang < 1 || tang > 9)) { T.gui(s, "&cCảnh giới 0-" + pl.luat.ds.size() + ", tầng 1-9."); return; }
                    pl.tuLuyen.dung(q, null); n.canhGioi = cg; n.tang = cg == 0 ? 0 : tang; n.tuVi = 0; n.rungKimDan = false;
                    if (cg > 0) { n.daiThanh = true; if (n.linhCan == null) { n.linhCan = LinhCan.PHE_PHAM; n.he = n.linhCan.quayHe(new Random()); } pl.luat.thuong(n); }
                    pl.apDung(q, n); pl.kho.luu(n); T.gui(s, "&aXong.");
                }
                case "addtuvi" -> {
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    pl.themTuVi(q, n, Double.parseDouble(a[2])); pl.apDung(q, n); pl.kho.luu(n); T.gui(s, "&aXong.");
                }
                case "addlt" -> {
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    n.vi += Long.parseLong(a[2]); pl.kho.luu(n); T.gui(s, "&aĐã cộng LT. Ví của " + q.getName() + ": " + T.so(n.vi));
                }
                case "setlc" -> {
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    n.linhCan = LinhCan.valueOf(a[2].toUpperCase(Locale.ROOT)); n.he = n.linhCan.quayHe(new Random());
                    pl.apDung(q, n); pl.kho.luu(n); T.gui(s, "&aXong.");
                }
                case "title" -> {
                    Player q = Bukkit.getPlayerExact(a[1]); NguoiChoi n = q == null ? null : pl.kho.lay(q.getUniqueId());
                    if (n == null) { T.gui(s, "&cNgười chơi không online."); return; }
                    DanhHieu dh = DanhHieu.tim(a[2]);
                    if (dh == null) { T.gui(s, "&cDanh hiệu: " + Arrays.toString(DanhHieu.values())); return; }
                    n.moDanhHieu.add(dh.name()); n.danhHieu = dh.name();
                    pl.kho.luu(n); pl.hienThi(q, n);
                    T.gui(s, "&aĐã cấp danh hiệu " + dh.tag + " &acho " + q.getName());
                }
                default -> opCommand(s, new String[]{"help"});
            }
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException e) {
            T.gui(s, "&cSai cú pháp. Gõ &f/ttop help &cđể xem.");
        }
    }

    private ItemStack taoItemAdmin(String id, int sl) {
        ItemStack bt = BiTich.taoTuMa(id);
        if (bt != null && (id.startsWith("BITICH_") || id.startsWith("KN_") || id.startsWith("TT_") || id.startsWith("NT_"))) return bt;
        VatPham v = VatPham.tim(id);
        if (v != null) return v.tao(sl);
        ItemStack pb = PhaBao.tim(id);
        if (pb != null) return pb;
        try {
            return PhapKhi.tao(PhapKhi.Loai.valueOf(id));
        } catch (IllegalArgumentException ignored) {}
        try {
            return PhuLuc.tao(PhuLuc.Loai.valueOf(id), sl);
        } catch (IllegalArgumentException ignored) {}
        for (TrangBi.Loai l : TrangBi.Loai.values()) {
            if (id.startsWith(l.name() + "_")) {
                String pName = id.substring(l.name().length() + 1);
                try {
                    return TrangBi.tao(l, TrangBi.Pham.valueOf(pName), 0);
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return null;
    }

    private void linhThach(Player p, NguoiChoi n, String[] a) {
        if (a.length == 0) { pl.giaoDien.viLinhThach(p); return; }
        String k = a[0].toLowerCase(Locale.ROOT);
        switch (k) {
            case "gui" -> pl.guiHetLinhThach(p, n);
            case "rut" -> {
                VatPham v = a.length < 3 ? null : VatPham.tim("LINH_THACH_" + a[1]);
                long sl = a.length < 3 ? 0 : so(a[2]);
                if (v == null || sl < 1 || sl > 2304) { T.gui(p, "Dùng: &f/linhthach rut <ha|trung|thuong|cuc> <1-2304>"); return; }
                pl.rutLinhThach(p, n, v, sl);
            }
            case "ban" -> {
                long sl = a.length < 2 ? 0 : so(a[1]);
                if (sl < 1) { T.gui(p, "Dùng: &f/linhthach ban <số hạ phẩm>"); return; }
                pl.doiLinhThach(p, n, true, sl);
            }
            case "mua" -> T.gui(p, "&cShop không bán lại Linh Thạch! Chỉ có thể đào quặng kim cương tự nhiên (Hạ 1% | Trung 0.1% | Thượng 0.01%).");
            case "chuyen" -> {
                Player q = a.length < 3 ? null : Bukkit.getPlayerExact(a[1]); long sl = a.length < 3 ? 0 : so(a[2]); NguoiChoi m = q == null ? null : pl.kho.lay(q.getUniqueId());
                if (m == null || sl < 1 || m == n) { T.gui(p, "Dùng: &f/linhthach chuyen <người chơi> <số>"); return; }
                if (n.vi < sl) { T.gui(p, "&cVí không đủ."); return; }
                n.vi -= sl; m.vi += sl; pl.kho.luu(n); pl.kho.luu(m);
                T.gui(p, "Đã chuyển " + T.so(sl) + " cho " + q.getName());
                T.gui(q, "Nhận &b" + T.so(sl) + " hạ phẩm&7 từ " + p.getName());
            }
            default -> pl.giaoDien.viLinhThach(p);
        }
    }
    private static long so(String s) { try { long x = Long.parseLong(s); return x > 1_000_000_000L ? 0 : x; } catch (NumberFormatException e) { return 0; } }

    private void tuTien(CommandSender s, String[] a) {
        String k = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        if (k.equals("nhangiay") && s instanceof Player p) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
            if (!n.daiThanh || n.linhCan != null) { T.gui(p, "&cChỉ dành cho Phàm Nhân Đại Thành chưa có linh căn."); return; }
            for (ItemStack i : p.getInventory().getContents()) if (VatPham.cua(i) == VatPham.GIAY_LINH_CAN) { T.gui(p, "Trong túi còn một quyển kìa."); return; }
            pl.cho(p, VatPham.GIAY_LINH_CAN.tao(1)); return;
        }
        if (k.isEmpty() || !s.hasPermission("tutien.admin")) {
            for (String d : new String[]{
                    "&b&l✦ TU TIÊN v" + pl.getDescription().getVersion() + " ✦",
                    "&f/menu &7mở bảng tổng hợp | &f/hd &7hướng dẫn tân thủ",
                    "&f/spam &7về Chủ Thành (Triều Không Gian, 7 NPC)",
                    "&f/tuvi &7thông tin cá nhân, chỉ số, tiềm năng",
                    "&f/danhhieu &7chọn danh hiệu chat & tab",
                    "&f/nangcap &7cường hóa đồ Luyện Khí (+0 → +10)",
                    "&f/kynang &7kỹ năng | &f/phihanh &7phi hành | &f/uyap &7bật/tắt uy áp (0 LL) | &f/tubao &7tự bạo 300%",
                    "&f/nghe &710 kỹ nghệ | &f/tuluyen &7ngồi thiền cứng kèm /sit",
                    "&f/tushop &7cửa hàng | &f/choden &7chợ đen | &f/linhthach &7ví linh thạch",
                    "&f/phabao &7pháp bảo | &f/khamngoc &7khảm linh ngọc | &f/tui &7túi trữ vật",
                    "&f/hothan &76 ô hộ thân | &f/duocvien &7vườn linh dược | &f/chieu &7bật/tắt từng chiêu | &f/luyenkhi &7| &f/luyenphu",
                    "&f/luyendan &7luyện đan | &f/nhiemvu &7nhiệm vụ ngày/tuần | &f/noitai &7nội tại",
                    "&f/bicanh &7bí cảnh | &f/daugia &7đấu giá | &f/donquang &7độn quang | &f/tuluyen hieuung &7bật/tắt dải lụa",
                    "&f/diemdanh &7quà hằng ngày | &f/bxh &7bảng xếp hạng"
            }) s.sendMessage(T.c(d));
            if (s.hasPermission("tutien.admin")) s.sendMessage(T.c("&cOP: &f/ttop help"));
            return;
        }
        // Chuyển tiếp tương thích ngược sang /ttop
        String[] mapped = a.clone();
        if (k.equals("dat")) mapped[0] = "set";
        else if (k.equals("cong")) mapped[0] = "addtuvi";
        else if (k.equals("cho")) mapped[0] = "give";
        else if (k.equals("linhcan")) mapped[0] = "setlc";
        else if (k.equals("chodenlammoi")) mapped[0] = "choden";
        else if (k.equals("linhdia")) { linhDia(s, a); return; }
        opCommand(s, mapped);
    }

    private void linhDia(CommandSender s, String[] a) {
        String k = a.length < 2 ? "ds" : a[1];
        try {
            if (k.equals("them") && s instanceof Player p) {
                String t = a[2].replace('.', '_'); double r = Double.parseDouble(a[3]), x = Double.parseDouble(a[4]); Location l = p.getLocation();
                pl.linhDia.set(t + ".world", l.getWorld().getName()); pl.linhDia.set(t + ".x", l.getX()); pl.linhDia.set(t + ".y", l.getY()); pl.linhDia.set(t + ".z", l.getZ()); pl.linhDia.set(t + ".ban-kinh", r); pl.linhDia.set(t + ".nhan", x);
                pl.luuLinhDia(); T.gui(s, "&aLinh địa " + t + ": bán kính " + T.so(r) + ", x" + T.so(x));
            } else if (k.equals("xoa")) { pl.linhDia.set(a[2], null); pl.luuLinhDia(); T.gui(s, "&aĐã xóa."); }
            else T.gui(s, "Linh địa: " + pl.linhDia.getKeys(false) + " | &f/tutien linhdia them <tên> <bán kính> <nhân tốc độ>");
        } catch (java.io.IOException e) { T.gui(s, "&cKhông lưu được: " + e.getMessage()); }
    }

    private void nocdCommand(CommandSender s, String[] a) {
        Player q = null;
        String mode = null;
        if (a.length >= 2) {
            String x1 = a[1].toLowerCase(Locale.ROOT);
            if (x1.equals("on") || x1.equals("off") || x1.equals("clear")) {
                mode = x1;
                if (a.length >= 3) q = Bukkit.getPlayerExact(a[2]);
            } else {
                q = Bukkit.getPlayerExact(a[1]);
                if (q == null) { T.gui(s, "&cNgười chơi không online: " + a[1]); return; }
                if (a.length >= 3) mode = a[2].toLowerCase(Locale.ROOT);
            }
        }
        if (q == null) {
            if (s instanceof Player p) q = p;
            else { T.gui(s, "&cDùng: &f/ttop nocd <người chơi> [on|off|clear]"); return; }
        }
        NguoiChoi n = pl.kho.lay(q.getUniqueId());
        if (n == null) { T.gui(s, "&cKhông có dữ liệu người chơi."); return; }
        n.xoaHoiChieu();
        n.linhLuc = pl.luat.chiSoTong(q, n).linhLuc();
        if ("clear".equals(mode)) {
            pl.kho.luu(n); pl.hienThi(q, n);
            T.gui(s, "&a[NOCD] Đã xóa toàn bộ hồi chiêu (đột phá, độ kiếp, kỹ năng, pháp bảo, nội tại, đan dược, /rtp) & hồi đầy linh lực cho &f" + q.getName() + "&a.");
            if (q != s) T.gui(q, "&a[NOCD] Toàn bộ hồi chiêu của bạn đã được xóa.");
            return;
        }
        if ("on".equals(mode)) n.boHoiChieu = true;
        else if ("off".equals(mode)) n.boHoiChieu = false;
        else n.boHoiChieu = !n.boHoiChieu;
        pl.kho.luu(n); pl.hienThi(q, n);
        String tt = n.boHoiChieu ? "&a&lBẬT" : "&c&lTẮT";
        T.gui(s, "&e[NOCD] Đã xóa hết hồi chiêu & " + tt + " &echế độ không hồi chiêu cho &f" + q.getName() + "&e (đột phá, độ kiếp, kỹ năng, pháp bảo, nội tại, đan dược, /rtp).");
        if (q != s) T.gui(q, "&e[NOCD] Chế độ không hồi chiêu: " + tt + " &e(đã xóa hết hồi chiêu hiện tại).");
    }

    private void testCommand(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) { T.gui(s, "&cLệnh test chỉ dùng trong game."); return; }
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n == null) return;
        if (a.length < 2) {
            p.sendMessage(T.c("&e&l✦ BỘ LỆNH TEST TU TIÊN (/ttop test) ✦"));
            p.sendMessage(T.c("&f/ttop test <0-5> [1-9] &7- Đổi nhanh cảnh giới & tầng"));
            p.sendMessage(T.c("&f/ttop test full &7- Luyện Khí 9 đầy tu vi (test /dotpha)"));
            p.sendMessage(T.c("&f/ttop test kiep &7- Trúc Cơ 9 đầy tu vi (test /dokiep)"));
            p.sendMessage(T.c("&f/ttop test nocd [on|off|clear] &7- Xóa & bật/tắt bỏ mọi hồi chiêu"));
            p.sendMessage(T.c("&f/ttop test max &7- Hóa Thần 9 + Cực Phẩm + Full skill + Chí Tôn"));
            p.sendMessage(T.c("&f/ttop test reset &7- Về lại Phàm Nhân"));
            p.sendMessage(T.c("&f/ttop test xp <số> &7| &f/ttop test lt <số>"));
            p.sendMessage(T.c("&f/ttop test skill [tên] &7| &f/ttop test title <tên>"));
            p.sendMessage(T.c("&f/ttop test stats &7- In chi tiết chỉ số & thời gian AFK"));
            return;
        }
        String sub = a[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "nocd", "clearcd", "cd" -> {
                String[] na = a.length > 2 ? new String[]{"nocd", a[2]} : new String[]{"nocd"};
                nocdCommand(p, na);
            }
            case "full" -> {
                pl.tuLuyen.dung(p, null);
                n.daiThanh = true; n.canhGioi = 1; n.tang = CanhGioi.TANG_MAX;
                if (n.linhCan == null) { n.linhCan = LinhCan.THUONG_PHAM; n.he = n.linhCan.quayHe(new Random()); }
                pl.luat.thuong(n); n.tuVi = pl.luat.can(n); n.choDotPha = 0;
                n.linhLuc = pl.luat.chiSoTong(p, n).linhLuc();
                pl.apDung(p, n); pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&a[TEST] Đã set &bLuyện Khí 9 đầy tu vi&a! Gõ &f/dotpha &ađể test.");
            }
            case "kiep" -> {
                pl.tuLuyen.dung(p, null);
                n.daiThanh = true; n.canhGioi = 2; n.tang = CanhGioi.TANG_MAX;
                if (n.linhCan == null) { n.linhCan = LinhCan.THUONG_PHAM; n.he = n.linhCan.quayHe(new Random()); }
                pl.luat.thuong(n); n.tuVi = pl.luat.can(n); n.choDoKiep = 0;
                n.linhLuc = pl.luat.chiSoTong(p, n).linhLuc();
                pl.apDung(p, n); pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&a[TEST] Đã set &bTrúc Cơ 9 đầy tu vi&a! Gõ &f/dokiep &ađể test.");
            }
            case "max" -> {
                pl.tuLuyen.dung(p, null);
                n.daiThanh = true; n.canhGioi = pl.luat.ds.size(); n.tang = CanhGioi.TANG_MAX;
                n.linhCan = LinhCan.CUC_PHAM; n.he = n.linhCan.quayHe(new Random());
                pl.luat.thuong(n); n.tuVi = pl.luat.can(n);
                n.moHetCongPhap = true;
                for (KyNang kn : KyNang.values()) n.kyNang.put(kn, KyNang.MAX);
                for (ThanThong tt : ThanThong.values()) n.thanThong.put(tt, ThanThong.MAX);
                for (NoiTai nt : NoiTai.values()) n.noiTai.put(nt, NoiTai.MAX);
                n.chon = KyNang.LOI_DINH;
                n.moDanhHieu.add(DanhHieu.CHI_TON.name()); n.danhHieu = DanhHieu.CHI_TON.name();
                n.linhLuc = pl.luat.chiSoTong(p, n).linhLuc();
                pl.apDung(p, n); p.setHealth(pl.mauToiDa(p)); pl.kho.luu(n); pl.hienThi(p, n);
                HieuUng.dotPha(p);
                T.gui(p, "&6[TEST] Đã bật FULL Hóa Thần 9 + Cực Phẩm + Max kỹ năng + [Chí Tôn]!");
            }
            case "reset" -> {
                pl.tuLuyen.dung(p, null);
                n.canhGioi = 0; n.tang = 0; n.tuVi = 0; n.daiThanh = false; n.dinh = 0;
                n.linhCan = null; n.he = EnumSet.noneOf(NguHanh.class);
                n.moHetCongPhap = false; n.ngoDao.clear(); n.kyThu.clear(); Arrays.fill(n.oKyNang, null);
                n.kyNang.clear(); n.noiTai.clear(); n.noiTaiDeo.clear(); n.diemKyNang = 0; n.diemTiemNang = 0;
                Arrays.fill(n.tiemNang, 0); n.luuPhai = null; n.nghiepLuc = 0; n.cuongDo = 0;
                n.danhHieu = DanhHieu.PHAM_NHAN.name();
                pl.apDung(p, n); p.setHealth(Math.min(p.getHealth(), pl.mauToiDa(p))); pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&e[TEST] Đã reset về Phàm Nhân.");
            }
            case "xp" -> {
                double xp = a.length > 2 ? Double.parseDouble(a[2]) : 5000;
                pl.themTuVi(p, n, xp); pl.apDung(p, n); pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&a[TEST] Đã cộng &b+" + T.so(xp) + " tu vi&a. Hiện tại: " + pl.luat.tag(n));
            }
            case "lt" -> {
                long lt = a.length > 2 ? Long.parseLong(a[2]) : 1000;
                n.vi += lt; pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&a[TEST] Đã cộng &e+" + T.so(lt) + " LT&a. Ví: &e" + T.so(n.vi));
            }
            case "skill" -> {
                if (a.length > 2) {
                    KyNang kn = KyNang.valueOf(a[2].toUpperCase(Locale.ROOT));
                    n.kyNang.put(kn, KyNang.MAX); n.chon = kn;
                    if (kn.bo != null) n.moHetCongPhap = true;
                    T.gui(p, "&a[TEST] Đã max kỹ năng &b" + kn.ten + " (Cấp " + KyNang.MAX + ")&a!");
                } else {
                    n.moHetCongPhap = true;
                    for (KyNang kn : KyNang.values()) n.kyNang.put(kn, Math.max(5, n.kyNang.getOrDefault(kn, 0)));
                    T.gui(p, "&a[TEST] Đã mở toàn bộ kỹ năng cấp 5! Dùng Shift+F hoặc &f/kynang <tên>&a.");
                }
                n.hoiChieu.clear();
                n.linhLuc = pl.luat.chiSoTong(p, n).linhLuc();
                pl.kho.luu(n); pl.hienThi(p, n);
            }
            case "title" -> {
                if (a.length < 3) { T.gui(p, "&eDanh hiệu: " + Arrays.toString(DanhHieu.values())); return; }
                DanhHieu dh = DanhHieu.tim(a[2]);
                if (dh == null) { T.gui(p, "&cKhông có danh hiệu đó."); return; }
                n.moDanhHieu.add(dh.name()); n.danhHieu = dh.name();
                pl.kho.luu(n); pl.hienThi(p, n);
                T.gui(p, "&a[TEST] Đã đeo danh hiệu trên đầu: " + dh.tag);
            }
            case "stats" -> {
                Luat.ChiSo c = pl.luat.chiSoTong(p, n);
                double need1to4 = pl.luat.ds.get(0).can(1) + pl.luat.ds.get(0).can(2) + pl.luat.ds.get(0).can(3);
                double sitBase = pl.luat.ds.get(0).tuLuyen() * pl.getConfig().getDouble("tu-luyen.he-so-luyen-khi", 0.4);
                p.sendMessage(T.c("&b&l✦ CHỈ SỐ HIỆN TẠI (" + p.getName() + ") ✦"));
                p.sendMessage(T.c("&7▸ Cảnh giới: " + pl.luat.tag(n) + " &7| Danh hiệu: " + n.layDanhHieu().tag));
                p.sendMessage(T.c("&7▸ Máu: &c" + T.soLon(c.hp()) + " &7| ST: &6x" + T.heSo(c.satThuong()) + " &7| PN: &9" + T.so(c.phongNgu()) + "% &7| LL: &b" + T.soLon(c.linhLuc())));
                p.sendMessage(T.c("&7▸ Cân bằng LK 1→4: cần &e" + T.so(need1to4) + " XP &7| Thiền gốc: &b" + T.so(sitBase) + " XP/phút &7(~&a" + T.so(need1to4 / sitBase / 60.0) + " giờ AFK&7)"));
                p.sendMessage(T.c("&7▸ Rơi LT (chỉ kim cương): &e" + pl.getConfig().getDouble("linh-thach.roi.HA", 1.0) + "% Hạ | " + pl.getConfig().getDouble("linh-thach.roi.TRUNG", 0.1) + "% Trung | " + pl.getConfig().getDouble("linh-thach.roi.THUONG", 0.01) + "% Thượng"));
            }
            default -> {
                int cg = Integer.parseInt(sub);
                int tang = a.length > 2 ? Integer.parseInt(a[2]) : 1;
                if (cg < 0 || cg > pl.luat.ds.size() || (cg > 0 && (tang < 1 || tang > 9))) {
                    T.gui(p, "&cCảnh giới 0-" + pl.luat.ds.size() + ", tầng 1-9."); return;
                }
                pl.tuLuyen.dung(p, null);
                n.canhGioi = cg; n.tang = cg == 0 ? 0 : tang; n.tuVi = 0;
                if (cg > 0) {
                    n.daiThanh = true;
                    if (n.linhCan == null) { n.linhCan = LinhCan.TRUNG_PHAM; n.he = n.linhCan.quayHe(new Random()); }
                    pl.luat.thuong(n);
                }
                pl.apDung(p, n); n.linhLuc = pl.luat.chiSoTong(p, n).linhLuc();
                p.setHealth(pl.mauToiDa(p)); pl.kho.luu(n); pl.hienThi(p, n);
                HieuUng.dotPha(p);
                Luat.ChiSo c = pl.luat.chiSoTong(p, n);
                T.gui(p, "&a[TEST] Đã set " + pl.luat.tag(n) + "&a! HP &c" + T.soLon(c.hp()) + " &7| ST &6x" + T.heSo(c.satThuong()) + " &7| PN &9" + T.so(c.phongNgu()) + "% &7| LL &b" + T.soLon(c.linhLuc()));
            }
        }
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> d = null; boolean ad = s.hasPermission("tutien.admin");
        String cmd = c.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("kynang") && a.length == 1) d = Arrays.stream(KyNang.values()).map(x -> x.name().toLowerCase(Locale.ROOT)).toList();
        else if (cmd.equals("phabao")) {
            if (a.length == 1) { d = new ArrayList<>(List.of("deo", "thao", "skill", "bay", "luyen", "thuvien")); if (ad) d.add("test"); }
            else if (a[0].equalsIgnoreCase("skill")) d = a.length == 2 ? List.of("1", "2", "3", "4") : a.length == 3 ? List.of("1", "2", "3") : List.of();
            else if (a[0].equalsIgnoreCase("thao")) d = a.length == 2 ? List.of("1", "2", "3", "4") : List.of();
            else if (a[0].equalsIgnoreCase("test") && ad) d = a.length == 2 ? OTrangBi.cacMa() : a.length == 3 ? List.of("1", "2", "3") : List.of();
            else d = List.of();
        }
        else if (cmd.equals("tutien") && ad && a.length > 1 && a[0].equalsIgnoreCase("debug")) d = a.length == 2 ? List.of("dame", "chieu", "phe", "duoc", "pha") : a.length == 3 && !a[1].equalsIgnoreCase("duoc") ? null : List.of();
        else if (cmd.equals("tuluyen") && a.length == 1) d = List.of("hieuung");
        else if (cmd.equals("phihanh") && a.length == 1) d = List.of("kiem", "donquang");
        else if (cmd.equals("bicanh") && a.length == 1) d = ad ? List.of("roi", "boqua") : List.of("roi");
        else if (cmd.equals("daugia") && a.length == 1) d = List.of("ban");
        else if (cmd.equals("uyap") && a.length == 1) d = List.of("1", "2", "3", "4", "toanluc", "off");
        else if (cmd.equals("thanthong")) d = a.length == 1 ? List.of("cast", "z", "x", "c", "v", "b") : a.length == 2 && a[0].equalsIgnoreCase("cast") ? List.of("z", "x", "c", "v", "b") : List.of();
        else if (cmd.equals("linhthach")) d = a.length == 1 ? List.of("gui", "rut", "ban", "mua", "chuyen") : a.length == 2 && a[0].equals("rut") ? List.of("ha", "trung", "thuong", "cuc") : a.length == 2 && a[0].equals("chuyen") ? null : List.of();
        else if (cmd.equals("ttop") && ad) {
            if (a.length == 1) d = List.of("help", "items", "kho", "menu", "test", "nocd", "clearcd", "reload", "sync", "give", "book", "skill", "yeuthu", "set", "addtuvi", "addlt", "setlc", "title", "city", "rebuildcity", "setspawn", "npc", "choden");
            else if (a[0].equalsIgnoreCase("menu")) {
                List<String> subs = List.of("edit", "list", "menus", "move", "swap", "hide", "show", "icon", "name", "action", "add", "remove", "title", "rows", "border", "reload", "reset");
                if (a.length == 2) {
                    List<String> ds = new ArrayList<>(pl.menuEditor.menuKeys());
                    ds.addAll(subs);
                    d = ds;
                } else if (a.length == 3) {
                    String a1 = a[1].toLowerCase(Locale.ROOT);
                    if (pl.menuEditor.menuKeys().contains(a1)) d = List.of("edit", "list", "move", "swap", "hide", "show", "icon", "name", "action", "add", "remove", "title", "rows", "border", "reset");
                    else if (List.of("move", "swap", "hide", "show", "icon", "name", "action", "remove").contains(a1)) d = new ArrayList<>(pl.menuEditor.ids("menu-tong"));
                } else if (a.length == 4) {
                    String a1 = a[1].toLowerCase(Locale.ROOT), a2 = a[2].toLowerCase(Locale.ROOT);
                    if (pl.menuEditor.menuKeys().contains(a1) && List.of("move", "swap", "hide", "show", "icon", "name", "action", "remove").contains(a2)) d = new ArrayList<>(pl.menuEditor.ids(a1));
                    else if (a1.equals("action")) d = pl.menuEditor.actionIds();
                    else if (a1.equals("swap")) d = new ArrayList<>(pl.menuEditor.ids("menu-tong"));
                } else if (a.length == 5 && pl.menuEditor.menuKeys().contains(a[1].toLowerCase(Locale.ROOT))) {
                    String a2 = a[2].toLowerCase(Locale.ROOT);
                    if (a2.equals("action")) d = pl.menuEditor.actionIds();
                    else if (a2.equals("swap")) d = new ArrayList<>(pl.menuEditor.ids(a[1].toLowerCase(Locale.ROOT)));
                }
            }
            else if (a[0].equals("yeuthu") || a[0].equals("yt")) {
                if (a.length == 2) d = List.of("info", "cap", "spawn", "set", "thu", "tantu");
                else if (a.length == 3 && a[1].equalsIgnoreCase("tantu")) d = List.of("CHINH", "MA", "TRUNG", "DAO_BINH");
                else if (a.length == 3 && a[1].equalsIgnoreCase("spawn")) d = new ArrayList<>(YeuThu.CHUNG_LOAI.keySet().stream().map(Enum::name).toList());
                else if ((a.length == 6 && a[1].equalsIgnoreCase("spawn")) || (a.length == 5 && a[1].equalsIgnoreCase("set"))) d = Arrays.stream(YeuThu.He.values()).map(Enum::name).toList();
                else d = List.of();
            }
            else if (a[0].equals("city") && a.length == 2) d = List.of("setspawn", "lock", "radius", "info");
            else if (a[0].equals("city") && a.length == 3 && a[1].equalsIgnoreCase("lock")) d = List.of("on", "off");
            else if (a[0].equals("ngo") && a.length == 3) d = Arrays.stream(BoCongPhap.values()).map(Enum::name).toList();
            else if (a[0].equals("skill") && a.length == 2) d = List.of("unlockall", "clear");
            else if (a[0].equals("book") && a.length == 3) {
                List<String> bs = new ArrayList<>();
                for (KyNang kn : KyNang.values()) bs.add("KN_" + kn.name());
                for (BoCongPhap b : BoCongPhap.values()) if (b.phai == null) bs.add("CP_" + b.name());
                for (ThanThong tt : ThanThong.values()) bs.add("TT_" + tt.name());
                for (NoiTai nt : NoiTai.values()) bs.add("NT_" + nt.name());
                d = bs;
            }
            else if (a[0].equals("test") && a.length == 2) d = List.of("0", "1", "2", "3", "4", "5", "full", "kiep", "nocd", "max", "reset", "xp", "lt", "skill", "title", "stats");
            else if (a[0].equals("test") && a.length == 3 && (a[1].equalsIgnoreCase("nocd") || a[1].equalsIgnoreCase("clearcd") || a[1].equalsIgnoreCase("cd"))) d = List.of("on", "off", "clear");
            else if ((a[0].equals("nocd") || a[0].equals("clearcd")) && a.length == 2) {
                List<String> ds = new ArrayList<>(List.of("on", "off", "clear"));
                for (Player pl2 : Bukkit.getOnlinePlayers()) ds.add(pl2.getName());
                d = ds;
            }
            else if ((a[0].equals("nocd") || a[0].equals("clearcd")) && a.length == 3) d = List.of("on", "off", "clear");
            else if (a[0].equals("test") && a.length == 3 && a[1].equalsIgnoreCase("skill")) d = Arrays.stream(KyNang.values()).map(x -> x.name().toLowerCase(Locale.ROOT)).toList();
            else if (a[0].equals("test") && a.length == 3 && a[1].equalsIgnoreCase("title")) d = Arrays.stream(DanhHieu.values()).map(Enum::name).toList();
            else if (a[0].equals("npc") && a.length == 2) d = List.of("spawn", "spawnall_main", "dialog", "move", "remove", "list", "clear");
            else if (a[0].equals("npc") && a.length == 3 && a[1].equalsIgnoreCase("spawn")) { d = new ArrayList<>(Arrays.stream(NpcTuTien.Loai.values()).map(NpcTuTien.Loai::ma).toList()); d.add("chuthanh"); }
            else if (a[0].equals("npc") && a.length == 3) d = List.of("chuthanh");
            else if (a[0].equals("give") && a.length == 3) {
                List<String> items = new ArrayList<>();
                for (VatPham v : VatPham.values()) items.add(v.name());
                for (TrangBi.Loai lo : TrangBi.Loai.values()) for (TrangBi.Pham ph : TrangBi.Pham.values()) items.add(lo.name() + "_" + ph.name());
                for (PhaBao.Loai lo : PhaBao.Loai.values()) for (PhaBao.Pham ph : PhaBao.Pham.values()) items.add(lo.name() + "_" + ph.name());
                for (PhapKhi.Loai lo : PhapKhi.Loai.values()) items.add(lo.name());
                for (PhuLuc.Loai lo : PhuLuc.Loai.values()) items.add(lo.name());
                d = items;
            }
            else if (a[0].equals("setlc") && a.length == 3) d = Arrays.stream(LinhCan.values()).map(Enum::name).toList();
            else if (a[0].equals("title") && a.length == 3) d = Arrays.stream(DanhHieu.values()).map(Enum::name).toList();
            else if (a.length == 2) d = null;
            else d = List.of();
        } else if (cmd.equals("tutien")) {
            if (a.length == 1) d = ad ? List.of("nhangiay", "reload", "sync", "chodenlammoi", "dat", "cong", "cho", "linhcan", "linhdia") : List.of("nhangiay");
            else if (!ad) d = List.of();
            else if (a[0].equals("linhdia")) d = a.length == 2 ? List.of("them", "xoa", "ds") : List.of();
            else if (a.length > 2) d = List.of();
        } else if (!cmd.equals("tuvi")) d = List.of();
        if (d == null) return null;
        String x = a[a.length - 1].toLowerCase(Locale.ROOT);
        return d.stream().filter(y -> y.toLowerCase(Locale.ROOT).startsWith(x)).toList();
    }
}
