package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.boss.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.*;
import java.io.*;
import java.util.*;

public final class TuTienPlugin extends JavaPlugin {
    Luat luat; Kho kho; Tien tien = new Tien() {}; TuLuyen tuLuyen; DoKiep doKiep; ThiTrien thiTrien; PhiHanh phiHanh;
    VanKiem vanKiem; UyAp uyAp; PhapThien phapThien; LoiHai loiHai;
    HaiMang haiMang; PhapKhi phapKhi; PhuLuc phuLuc; LuyenKhiMenu luyenKhiMenu;
    ChoDen choDen; GiaoDien giaoDien; MenuEditor menuEditor; TrieuKhongGian khongGian;
    ShopKhoi shopKhoi; GiaEditor giaEditor; CongCuPhamNhan congCu;
    PhaBao phaBao; TuiTruVat tui; LuyenDan luyenDan; NpcTuTien npc; NhiemVu nhiemVu; YeuThu yeuThu; YamlConfiguration linhDia;
    private Attribute mauMax; private final Map<UUID, BossBar> thanh = new HashMap<>(); private int dem;

    @Override public void onEnable() {
        VatPham.KEY = new NamespacedKey(this, "vat_pham");
        TrangBi.KEY_LOAI = new NamespacedKey(this, "tt_trang_bi");
        TrangBi.KEY_PHAM = new NamespacedKey(this, "tt_pham");
        TrangBi.KEY_CAP = new NamespacedKey(this, "tt_cap");
        CongPhap.KEY_PATH = new NamespacedKey(this, "tt_cong_phap");
        CongPhap.KEY_RESPEC = new NamespacedKey(this, "tt_chuyen_tu");
        BiTich.KEY_LOAI = new NamespacedKey(this, "tt_bitich_loai");
        BiTich.KEY_MA = new NamespacedKey(this, "tt_bitich_ma");
        CongCuPhamNhan.KEY_LOAI = new NamespacedKey(this, "tt_cong_cu_pn");
        saveDefaultConfig();
        Lang.init(this);
        luat = new Luat(getConfig());
        // tên thuộc tính đổi ở 1.21.2, thử cả hai
        mauMax = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
        if (mauMax == null) mauMax = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
        linhDia = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "linhdia.yml"));
        kho = new Kho(this); tuLuyen = new TuLuyen(this); doKiep = new DoKiep(this);
        thiTrien = new ThiTrien(this); phiHanh = new PhiHanh(this); vanKiem = new VanKiem(this); uyAp = new UyAp(this); phapThien = new PhapThien(this); loiHai = new LoiHai(this); haiMang = new HaiMang(this); phapKhi = new PhapKhi(this); phuLuc = new PhuLuc(this); luyenKhiMenu = new LuyenKhiMenu(this); choDen = new ChoDen(this); giaoDien = new GiaoDien(this);
        menuEditor = new MenuEditor(this);
        shopKhoi = new ShopKhoi(this);
        giaEditor = new GiaEditor(this);
        congCu = new CongCuPhamNhan(this);
        congCu.dangKyCongThuc();
        khongGian = new TrieuKhongGian(this);
        phaBao = new PhaBao(this); tui = new TuiTruVat(this); luyenDan = new LuyenDan(this); npc = new NpcTuTien(this); nhiemVu = new NhiemVu(this); yeuThu = new YeuThu(this);
        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            tien = new TienVault();
            getLogger().info("Đã nối Vault (" + tien.nguon() + ").");
        } else {
            try {
                Class.forName("net.milkbowl.vault.economy.Economy");
                tien = new TienVault();
                getLogger().info("Đã phát hiện Vault API (" + tien.nguon() + ").");
            } catch (ClassNotFoundException ignored) {
                getLogger().warning("Không có Vault: món bán bằng tiền server sẽ không mua được, linh thạch vẫn dùng bình thường.");
            }
        }
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) new Papi(this).register();
        getServer().getPluginManager().registerEvents(new SuKien(this), this);
        getServer().getPluginManager().registerEvents(tui, this);
        getServer().getPluginManager().registerEvents(npc, this);
        getServer().getPluginManager().registerEvents(yeuThu, this);
        Lenh l = new Lenh(this);
        for (String c : getDescription().getCommands().keySet()) {
            if (getCommand(c) != null) {
                getCommand(c).setExecutor(l);
                getCommand(c).setTabCompleter(l);
            }
        }
        // Khởi tạo Triều Không Gian + Chủ Thành + NPC sau khi server nạp xong world chính
        if (getConfig().getBoolean("trieu-khong-gian.bat", true)) {
            Bukkit.getScheduler().runTask(this, () -> khongGian.khoiTao());
        }
        for (Player p : Bukkit.getOnlinePlayers()) vao(p);
        Bukkit.getScheduler().runTaskTimer(this, this::giay, 20, 20);
        Bukkit.getScheduler().runTaskTimer(this, () -> { kho.luuHet(); tui.luuHet(); }, 6000, 6000);
        getLogger().info("TuTien v" + getDescription().getVersion() + " đã khởi động thành công (Pháp Bảo, Túi Trữ Vật, Luyện Đan, Nhiệm Vụ, NPC, Nội Tại, Liên Chiêu)!");
    }

    @Override public void onDisable() {
        if (nhiemVu == null) return; // onEnable chưa chạy xong
        // Menu còn mở sau /reload sẽ mất listener chặn lấy đồ
        for (Player p : Bukkit.getOnlinePlayers()) {
            var tren = p.getOpenInventory().getTopInventory();
            if (tren != null && tren.getHolder() instanceof Menu) p.closeInventory();
        }
        luyenDan.huyHet(); tui.dongHet(); npc.dungHet(); if (yeuThu != null) yeuThu.huyHet();
        if (congCu != null) congCu.xoaCongThucCu();
        tuLuyen.dungHet(); phiHanh.tatHet(); if (vanKiem != null) vanKiem.dungHet(); if (uyAp != null) uyAp.tatHet(); if (phapThien != null) phapThien.tatHet(); if (loiHai != null) loiHai.tatHet(); if (haiMang != null) haiMang.huyHet(); if (phapKhi != null) phapKhi.tatHet(); thiTrien.huyHetServer(); doKiep.huyHet();
        kho.luuHet(); thanh.values().forEach(BossBar::removeAll);
    }

    void vao(Player p) {
        NguoiChoi n = kho.nap(p.getUniqueId());
        n.cheDoSkill = false;
        n.dangChonGanKyNang = null;
        n.dangChonGanThanThong = null;
        n.dangChonGanNoiTai = null;
        n.kyNang.putIfAbsent(KyNang.TU_BAO, 1);
        apDung(p, n);
        n.rank = tien.rank(p);
        if (!n.daNhanSach) {
            n.daNhanSach = true;
            cho(p, SachHuongDan.tao());
            kho.luu(n);
        }
        if (!n.daRandomSpawn && getConfig().getBoolean("random-spawn.bat", true)) {
            n.daRandomSpawn = true;
            kho.luu(n);
            Bukkit.getScheduler().runTaskLater(this, () -> randomSpawn(p, true), 25L);
        }
        nhiemVu.lamMoi(p, n);
        if (congCu != null) congCu.moKhoaCongThuc(p);
        hienThi(p, n);
    }

    /** Random Spawn an toàn trong phạm vi ±10,000,000 block ở thế giới chính. */
    void randomSpawn(Player p, boolean lanDau) {
        if (!p.isOnline()) return;
        if (!lanDau) {
            NguoiChoi n = kho.lay(p.getUniqueId());
            if (n != null) {
                long cdMs = getConfig().getLong("random-spawn.hoi-chieu-giay", 30) * 1000L;
                long con = (n.lanRtp + cdMs) - System.currentTimeMillis();
                if (con > 0 && !n.boHoiChieu && !p.hasPermission("tutien.admin")) {
                    T.gui(p, "&c" + Lang.fmt("rtp_cooldown", "Chờ {sec} giây.", "sec", (con / 1000 + 1)));
                    return;
                }
                n.lanRtp = System.currentTimeMillis();
            }
        }
        World w = Bukkit.getWorlds().stream()
                .filter(x -> !x.getName().equals(khongGian.world() == null ? TrieuKhongGian.TEN_WORLD : khongGian.world().getName())
                        && x.getEnvironment() == World.Environment.NORMAL)
                .findFirst().orElse(Bukkit.getWorlds().get(0));
        int range = Math.max(1000, getConfig().getInt("random-spawn.ban-kinh", 10_000_000));
        T.gui(p, "&b" + Lang.raw("rtp_searching", "Đang tìm kiếm linh địa an toàn..."));
        timDiemAnToan(p, w, range, 0, lanDau);
    }

    private void timDiemAnToan(Player p, World w, int range, int thu, boolean lanDau) {
        if (!p.isOnline()) return;
        if (thu >= 6) {
            T.gui(p, "&c" + Lang.raw("rtp_fail", "Tạm chưa tìm được nơi an toàn, thử lại nhé."));
            return;
        }
        Random r = new Random();
        int x = r.nextInt(range * 2) - range;
        int z = r.nextInt(range * 2) - range;
        w.getChunkAtAsync(x >> 4, z >> 4, true).thenAccept(chunk -> Bukkit.getScheduler().runTask(this, () -> {
            if (!p.isOnline()) return;
            int y = w.getHighestBlockYAt(x, z);
            Material ground = w.getBlockAt(x, y, z).getType();
            if (y <= w.getMinHeight() + 5 || ground == Material.LAVA || ground == Material.WATER || ground == Material.MAGMA_BLOCK || ground == Material.CACTUS) {
                timDiemAnToan(p, w, range, thu + 1, lanDau);
                return;
            }
            Location dest = new Location(w, x + 0.5, y + 1.5, z + 0.5);
            p.teleport(dest);
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.DAMAGE_RESISTANCE, 120, 4, false, false));
            p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING, 120, 0, false, false));
            HieuUng.dichChuyen(p);
            p.sendTitle(T.c("&b&l" + Lang.raw("rtp_done_title", "Sơ nhập tiên đồ")),
                    T.c("&7" + Lang.raw("rtp_done_sub", "Đã truyền tống ngẫu nhiên!")), 10, 60, 15);
            T.gui(p, "&a✦ Tọa độ: &f" + x + ", " + (y + 1) + ", " + z);
        }));
    }

    /** Chọn lưu phái lần đầu khi lên Luyện Khí -> tặng 1 quyển Công Pháp Nhập Môn. */
    void chonLuuPhai(Player p, NguoiChoi n, LuuPhai lp) {
        if (n.canhGioi < 1) {
            T.gui(p, "&c" + Lang.raw("path_locked_realm", "Cần đạt Luyện Khí cảnh mới có thể chọn đạo!"));
            return;
        }
        if (n.layLuuPhai() != null) {
            T.gui(p, "&e" + Lang.raw("path_already_chosen", "Đạo cơ đã định, hãy tới Tàng Kinh Các mua công pháp chuyển tu."));
            return;
        }
        n.luuPhai = lp.name();
        if (!n.daNhanCongPhap) {
            n.daNhanCongPhap = true;
            cho(p, CongPhap.tao(lp, false));
        }
        apDung(p, n);
        kho.luu(n);
        HieuUng.chonLuuPhai(p, lp);
        p.sendTitle(T.c(lp.mau + "&l" + lp.ten()), T.c("&7" + lp.tenCongPhap()), 8, 60, 15);
        T.gui(p, "&a" + Lang.fmt("path_chosen_msg", "Đã bái nhập {path}!", "path", lp.tenMau()));
        hienThi(p, n);
    }

    /** Chuyển Tu: mất toàn bộ tu vi & pháp lực, NHƯNG giữ lại căn cốt cường độ sức mạnh. */
    void chuyenTu(Player p, NguoiChoi n, LuuPhai target) {
        LuuPhai cu = n.layLuuPhai();
        if (cu == target) {
            T.gui(p, "&e" + Lang.fmt("gongfa_respec_same", "Ngươi vốn là {path}.", "path", target.tenMau()));
            return;
        }
        // Tích lũy cường độ sức mạnh từ cảnh giới hiện tại trước khi tán công
        double bonus = (Math.max(1, n.canhGioi) - 1) * 18.0 + Math.max(0, n.tang - 1) * 2.0;
        n.cuongDo = Math.min(250.0, n.cuongDo + bonus);
        n.canhGioi = Math.max(1, 1);
        n.tang = 1;
        n.tuVi = 0;
        n.linhLuc = 0;
        n.luuPhai = target.name();
        n.daHocCongPhap = true;
        apDung(p, n);
        kho.luu(n);
        HieuUng.chonLuuPhai(p, target);
        p.sendTitle(T.c(target.mau + "&l" + target.ten()), T.c("&e" + Lang.raw("strength_label", "Căn cốt cường độ") + ": +" + T.so(n.cuongDo) + "%"), 10, 70, 20);
        T.gui(p, "&d" + Lang.fmt("gongfa_respec_done", "Đã chuyển tu sang {path}!", "path", target.tenMau()));
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&f" + p.getName() + " &dtán công chuyển tu, bái nhập " + target.tenMau() + "&d!"));
        hienThi(p, n);
    }

    /** Cộng nghiệp lực khi giết người; đạt ngưỡng sẽ cưỡng ép nhập ma. */
    void themNghiep(Player p, NguoiChoi n, int amount) {
        if (amount <= 0) return;
        n.nghiepLuc += amount;
        T.gui(p, "&c" + Lang.fmt("karma_up", "Nghiệp lực: {val}", "val", n.nghiepLuc));
        int nguong = getConfig().getInt("nghiep-luc.nguong-nhap-ma", 100);
        if (n.nghiepLuc >= nguong && n.layLuuPhai() != LuuPhai.MA_TU) {
            n.luuPhai = LuuPhai.MA_TU.name();
            n.daNhanCongPhap = true;
            apDung(p, n);
            HieuUng.nhapMa(p);
            p.sendTitle(T.c("&4&l" + Lang.raw("karma_force_demon_title", "Ép buộc nhập ma")),
                    T.c("&c" + Lang.raw("karma_force_demon_sub", "Nghiệp lực ngập trời!")), 10, 80, 20);
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&4&l" + Lang.fmt("karma_force_demon_bcast", "{name} đã nhập ma!", "name", p.getName())));
            hienThi(p, n);
        }
        kho.luu(n);
    }

    void ra(Player p) {
        NguoiChoi n = kho.lay(p.getUniqueId()); if (n == null) return;
        luyenDan.huy(p, n); tui.ra(p); thiTrien.huyTatCa(p);
        if (congCu != null) congCu.xoaNguoi(p.getUniqueId());
        tuLuyen.dung(p, null); phiHanh.tat(p, null); if (vanKiem != null) vanKiem.dung(p, null); if (uyAp != null) uyAp.tat(p.getUniqueId()); if (phapThien != null) phapThien.tat(p, null); if (loiHai != null) loiHai.tat(p, null); if (haiMang != null) haiMang.huy(p, false); doKiep.hong(p, n, "bỏ trốn khỏi thiên đạo"); kho.luu(n); kho.ds.remove(p.getUniqueId());
        BossBar b = thanh.remove(p.getUniqueId()); if (b != null) b.removeAll();
        xoaNametag(p);
    }

    double mauToiDa(Player p) { AttributeInstance a = mauMax == null ? null : p.getAttribute(mauMax); return a == null ? 20 : a.getValue(); }

    void apDung(Player p, NguoiChoi n) {
        Luat.ChiSo c = luat.chiSoTong(p, n);
        double hp = c.hp();
        AttributeInstance a = mauMax == null ? null : p.getAttribute(mauMax);
        if (a != null && a.getBaseValue() != hp) a.setBaseValue(hp);
        if (!p.isDead() && p.getHealth() > mauToiDa(p)) p.setHealth(mauToiDa(p));
        if (hp > 40) { p.setHealthScale(40); p.setHealthScaled(true); } else p.setHealthScaled(false);
        n.linhLuc = Math.min(n.linhLuc, c.linhLuc());
        if (Luat.laTichCoc(n)) {
            if (p.getFoodLevel() < 20) p.setFoodLevel(20);
            if (p.getSaturation() < 20f) p.setSaturation(20f);
            p.setExhaustion(0f);
        }
    }

    void themNghe(Player p, KyNghe k, int xp) {
        NguoiChoi n = kho.lay(p.getUniqueId()); if (n == null || xp <= 0) return;
        if (luat.themNghe(n, k, xp) == 0) return;
        thanhNho(p, "&a" + k.ten + " lên cấp " + n.ngheCap[k.ordinal()] + " &7(" + n.tongNghe() + "/" + luat.mocDaiThanh() + ")");
        if (n.canhGioi == 0) apDung(p, n);
        if (!n.daiThanh && n.tongNghe() >= luat.mocDaiThanh()) {
            n.daiThanh = true; cho(p, VatPham.GIAY_LINH_CAN.tao(1)); kho.luu(n);
            HieuUng.dotPha(p);
            p.sendTitle(T.c("&e&lPHÀM NHÂN ĐẠI THÀNH"), T.c("&7Nhận Quyển Trục Trắc Linh"), 10, 70, 20);
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&f" + p.getName() + " &eđã Phàm Nhân Đại Thành, sắp bước lên tiên lộ!"));
        }
    }

    void themTuVi(Player p, NguoiChoi n, double x) { if (luat.themTuVi(n, x) > 0) lenTang(p, n); }

    void lenTang(Player p, NguoiChoi n) {
        nhiemVu.tien(p, NhiemVu.Viec.DOT_PHA, 1);
        apDung(p, n); Luat.ChiSo c = luat.chiSoTong(p, n);
        HieuUng.dotPha(p);
        p.sendTitle(T.c(luat.tag(n)), T.c("&7Máu &c" + T.so(c.hp()) + " &7| ST &6x" + String.format(Locale.US, "%.2f", c.satThuong()) + " &7| PN &9" + T.so(c.phongNgu()) + "%"), 5, 50, 15);
        T.gui(p, "&aLên " + luat.tag(n) + "&a! Còn &e" + n.diemTiemNang + "&a điểm tiềm năng (/tuvi), &e" + n.diemKyNang + "&a điểm kỹ năng (/kynang).");
        if (n.canhGioi == 1 && n.tang == 4) {
            T.gui(p, "&a✦ Đã tiến vào &e&lTÍCH CỐC&a! Từ nay bỏ thanh độ đói, không cần ăn uống!");
            HieuUng.tichCoc(p);
            p.setFoodLevel(20); p.setSaturation(20f);
        }
        if (n.tang == CanhGioi.TANG_MAX) T.gui(p, n.canhGioi == 1 ? "&eBình cảnh Luyện Khí: tu đầy thanh rồi &f/dotpha&e." : luat.canDoKiep(n) ? "&eĐã đủ điều kiện &f/dokiep&e." : "&eĐã đến tầng cuối.");
        if (n.canhGioi == 1 && n.layLuuPhai() == null) {
            p.sendTitle(T.c("&b&l" + Lang.raw("path_choose_title", "Chọn đạo thời khắc")),
                    T.c("&e" + Lang.raw("path_choose_sub", "Mời chọn lưu phái /luuphai")), 8, 70, 20);
            T.gui(p, "&e✦ " + Lang.raw("path_choose_sub", "Đã nhập Luyện Khí, mời gõ /luuphai chọn bản mệnh lưu phái!"));
        }
    }

    void dotPha(Player p) {
        NguoiChoi n = kho.lay(p.getUniqueId()); if (n == null) return;
        if (n.canhGioi != 1) { T.gui(p, n.canhGioi == 0 ? "Phàm nhân chưa thể đột phá." : "Từ Trúc Cơ trở lên phải &f/dokiep&7."); return; }
        if (!luat.canDotPha(n)) { T.gui(p, "Cần Luyện Khí tầng 9 và đầy tu vi (&b" + T.so(n.tuVi) + "/" + T.so(luat.can(n)) + "&7, đang ở tầng " + n.tang + ")."); return; }
        long doi = n.choDotPha - System.currentTimeMillis();
        if (!n.boHoiChieu && doi > 0) { T.gui(p, "&cKinh mạch chưa ổn định, chờ " + (doi / 60000 + 1) + " phút."); return; }
        double t = luat.tiLeTrucCo(n);
        if (Math.random() * 100 < t) {
            luat.lenCanhGioi(n); lenTang(p, n); p.setHealth(mauToiDa(p)); n.linhLuc = luat.chiSoTong(p, n).linhLuc();
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&f" + p.getName() + " &bTrúc Cơ thành công!"));
        } else {
            luat.dotPhaHong(n); if (!n.boHoiChieu) n.choDotPha = System.currentTimeMillis() + getConfig().getLong("dot-pha.hoi-chieu-phut", 10) * 60000;
            HieuUng.nangCapHong(p);
            T.gui(p, "&cTrúc Cơ thất bại (tỉ lệ " + T.so(t) + "%)." + (n.hoMachDan ? " Hộ Mạch Đan giữ lại toàn bộ tu vi." : " Tu vi hao tổn."));
        }
        n.trucCoDan = false; n.hoMachDan = false; kho.luu(n);
    }

    void dungVatPham(Player p, VatPham v, ItemStack tay) {
        NguoiChoi n = kho.lay(p.getUniqueId()); if (n == null) return;
        if (v.haPham() > 0 && p.isSneaking()) {
            n.vi += v.haPham() * tay.getAmount();
            T.gui(p, "Cất vào ví &b" + T.so(v.haPham() * tay.getAmount()) + " hạ phẩm&7. Ví: &b" + T.so(n.vi));
            p.getInventory().setItemInMainHand(null);
            kho.luu(n);
            return;
        }
        if (v.laVatLieu()) {
            if (v == VatPham.PHU_NANG_CAP || v == VatPham.PHU_BAO_HO) {
                giaoDien.nangCap(p);
            } else if (v.laLinhThao()) {
                luyenDan.menu(p);
            } else if (v.laNgoc()) {
                phaBao.kham(p);
            } else {
                T.gui(p, "&7Vật liệu &f" + v.ten + " &7dùng để trao đổi trang bị tại &6NPC Luyện Khí Sư &7(&f/spam&7).");
            }
            return;
        }
        if (v != VatPham.GIAY_LINH_CAN && v != VatPham.HOI_XUAN_DAN && n.canhGioi == 0) {
            T.gui(p, "&cPhàm nhân không chịu nổi linh khí trong vật này."); return;
        }
        boolean day = n.canhGioi > 0 && n.tang >= CanhGioi.TANG_MAX && n.tuVi >= luat.can(n);
        switch (v) {
            case LINH_THACH_HA, LINH_THACH_TRUNG, LINH_THACH_THUONG, LINH_THACH_CUC -> {
                double maxLl = luat.chiSoTong(p, n).linhLuc();
                boolean llDay = n.linhLuc >= maxLl - 0.01;
                if (day && llDay) { T.gui(p, "&eTu vi và linh lực đều đã đầy."); return; }
                double x = day ? 0 : getConfig().getDouble("linh-thach.hap-thu." + v.pham(), 0);
                double flatLl = switch (v) {
                    case LINH_THACH_HA -> getConfig().getDouble("linh-thach.hoi-linh-luc.HA", 40);
                    case LINH_THACH_TRUNG -> getConfig().getDouble("linh-thach.hoi-linh-luc.TRUNG", 300);
                    case LINH_THACH_THUONG -> getConfig().getDouble("linh-thach.hoi-linh-luc.THUONG", 2000);
                    default -> getConfig().getDouble("linh-thach.hoi-linh-luc.CUC", 15000);
                };
                double pctLl = switch (v) {
                    case LINH_THACH_HA -> 0.18;
                    case LINH_THACH_TRUNG -> 0.45;
                    case LINH_THACH_THUONG -> 0.80;
                    default -> 1.0;
                };
                double hoiLl = llDay ? 0 : Math.min(maxLl - n.linhLuc, Math.max(flatLl, maxLl * pctLl));
                n.linhLuc = Math.min(maxLl, n.linhLuc + hoiLl);
                if (x > 0) themTuVi(p, n, x);
                HieuUng.tuLuyen(p);
                StringBuilder msg = new StringBuilder("Cắn " + v.ten + "&7: ");
                if (hoiLl > 0) msg.append("&b+").append(T.so(hoiLl)).append(" linh lực");
                if (x > 0) msg.append(hoiLl > 0 ? " &7| " : "").append("&a+").append(T.so(x)).append(" tu vi");
                T.gui(p, msg.toString());
            }
            case TU_LINH_DAN, TU_KHI_DAN -> {
                if (day) { T.gui(p, "&eTu vi đã đầy."); return; }
                double x = (v == VatPham.TU_KHI_DAN ? 5 : 15) * luat.cg(n).tuLuyen() * n.linhCan.tocDo;
                themTuVi(p, n, x);
                HieuUng.tuLuyen(p);
                T.gui(p, "Dược lực tan ra: &b+" + T.so(x) + " tu vi&7.");
            }
            case GIAY_LINH_CAN -> {
                if (!n.daiThanh) { T.gui(p, "&cChưa Phàm Nhân Đại Thành, mở không ra."); return; }
                if (n.linhCan != null) { T.gui(p, "&cNgươi đã có linh căn. Muốn đổi thì tìm Tẩy Linh Đan."); return; }
                quay(p, n); n.canhGioi = 1; n.tang = 1; n.tuVi = 0; luat.thuong(n); n.linhLuc = luat.chiSoTong(p, n).linhLuc(); lenTang(p, n);
            }
            case TAY_LINH_DAN -> { if (doKiep.dang(p)) { T.gui(p, "&cĐang độ kiếp!"); return; } quay(p, n); apDung(p, n); }
            case TINH_TAM_DAN -> {
                n.nghiepLuc = Math.max(0, n.nghiepLuc - 40);
                HieuUng.dapDau(p);
                T.gui(p, "&a" + Lang.fmt("karma_pill_done", "Nghiệp lực còn: {val}", "val", n.nghiepLuc));
            }
            case HO_TAM_DAN -> {
                long gio = System.currentTimeMillis();
                if (n.hoTamDen - gio > 60_000) { T.gui(p, "&eDược lực Hộ Tâm Đan còn " + (n.hoTamDen - gio) / 1000 + " giây."); return; }
                n.hoTamDen = gio + 300_000; HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.0, 18, 2.0);
                T.gui(p, "&6Tâm mạch được hộ trì: &fgiảm 15% sát thương trong 5 phút&6.");
            }
            case THANH_TAM_DAN -> {
                long gio = System.currentTimeMillis();
                if (!n.boHoiChieu && n.thanhTamCho > gio) { T.gui(p, "&cTâm thần chưa ổn, chờ " + (n.thanhTamCho - gio) / 1000 + " giây nữa."); return; }
                if (!n.boHoiChieu) n.thanhTamCho = gio + 300_000;
                n.hoiChieu.clear(); n.choPhaBao.clear(); n.nghiepLuc = Math.max(0, n.nghiepLuc - 15);
                if (n.choDotPha > gio) n.choDotPha = gio + (n.choDotPha - gio) / 2;
                if (n.choDoKiep > gio) n.choDoKiep = gio + (n.choDoKiep - gio) / 2;
                HieuUng.dapDau(p); T.gui(p, "&bLinh đài thanh minh: &fhồi chiêu đã xóa, tâm ma tiêu bớt &7(nghiệp lực " + n.nghiepLuc + ")&f.");
            }
            case TRUC_CO_DAN -> {
                if (n.trucCoDan) { T.gui(p, "&cDược lực lần trước còn."); return; }
                if (n.canhGioi >= 2) {
                    if (doKiep.dang(p) || luat.cg(n).doKiep() <= 0) { T.gui(p, "&cLúc này dùng cũng vô ích."); return; }
                    n.trucCoDan = true; T.gui(p, "Tỉ lệ độ kiếp kế tiếp giờ là &e" + T.so(luat.tiLeDoKiep(n)) + "%&7.");
                } else { n.trucCoDan = true; T.gui(p, "Tỉ lệ Trúc Cơ giờ là &e" + T.so(luat.tiLeTrucCo(n)) + "%&7."); }
            }
            case HO_MACH_DAN -> { if (n.canhGioi != 1 || n.hoMachDan) { T.gui(p, n.hoMachDan ? "&cDược lực lần trước còn." : "&cChỉ có tác dụng ở Luyện Khí."); return; } n.hoMachDan = true; T.gui(p, "Kinh mạch được bảo hộ cho lần đột phá kế."); }
            case TI_LOI_DAN -> { if (n.canhGioi < 2 || n.tiLoiDan) { T.gui(p, n.tiLoiDan ? "&cDược lực lần trước còn." : "&cTừ Trúc Cơ mới cần độ kiếp."); return; } n.tiLoiDan = true; T.gui(p, "Lôi kiếp kế tiếp sẽ bớt đau."); }
            case HOI_LINH_DAN -> { double m = luat.chiSoTong(p, n).linhLuc(); if (n.linhLuc >= m) { T.gui(p, "Linh lực đang đầy."); return; } n.linhLuc = Math.min(m, n.linhLuc + m * 0.5); }
            case HOI_XUAN_DAN -> { double m = mauToiDa(p); if (p.getHealth() >= m) { T.gui(p, "Máu đang đầy."); return; } p.setHealth(Math.min(m, p.getHealth() + m * 0.4)); }
            default -> { return; }
        }
        tay.setAmount(tay.getAmount() - 1);
        kho.luu(n);
    }

    private void quay(Player p, NguoiChoi n) {
        Random r = new Random(); n.linhCan = LinhCan.quay(r); n.he = n.linhCan.quayHe(r);
        StringJoiner h = new StringJoiner("&7, "); for (NguHanh x : n.he) h.add(x.mau + x.ten);
        p.sendTitle(T.c(n.linhCan.mau + n.linhCan.ten), T.c(h.toString()), 10, 80, 20);
        T.gui(p, "Linh căn: " + n.linhCan.mau + n.linhCan.ten + " &7(" + h + "&7), Trúc Cơ gốc &e" + T.so(n.linhCan.trucCo) + "%");
        if (n.linhCan == LinhCan.CUC_PHAM) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6&l✦ Thiên địa dị tượng! &f" + p.getName() + " &6thức tỉnh Cực Phẩm Đơn Hệ Linh Căn " + h + "&6!"));
    }

    // ---------- đếm / trừ vật phẩm trong túi ----------
    int demVatPham(Player p, VatPham v) {
        int t = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) { // khớp với 36 ô mà truVatPham trừ được
            if (VatPham.cua(it) == v) t += it.getAmount();
        }
        return t;
    }

    boolean truVatPham(Player p, VatPham v, int sl) {
        if (sl <= 0) return true;
        if (demVatPham(p, v) < sl) return false;
        int con = sl;
        for (int i = 0; i < 36 && con > 0; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (VatPham.cua(it) == v) {
                int lay = Math.min(con, it.getAmount());
                it.setAmount(it.getAmount() - lay);
                if (it.getAmount() <= 0) p.getInventory().setItem(i, null);
                con -= lay;
            }
        }
        return true;
    }

    // ---------- mua bán ----------
    ItemStack taoHang(String id, int sl) {
        VatPham v = VatPham.tim(id); if (v != null) return v.tao(sl);
        Material m = Material.matchMaterial(id); if (m == null || !m.isItem()) { getLogger().warning("config: không có vật phẩm " + id); return null; }
        return new ItemStack(m, sl);
    }
    String gia(long g, String loai) { return loai.equals("VAULT") ? "&e" + T.so(g) + " " + tien.ten() : "&b" + T.so(g) + " hạ phẩm linh thạch"; }
    boolean truTien(Player p, NguoiChoi n, long g, String loai) {
        if (g <= 0) return true;
        if (loai.equals("VAULT")) {
            if (!tien.co()) { T.gui(p, "&cServer chưa có Vault và plugin tiền tệ."); return false; }
            if (!tien.tru(p, g)) { T.gui(p, "&cKhông đủ " + tien.ten() + ", cần " + T.so(g) + "."); return false; }
        } else {
            if (n.vi < g) { T.gui(p, "&cVí thiếu linh thạch: cần " + T.so(g) + ", có " + T.so(n.vi) + ". Cất linh thạch: &f/linhthach gui"); return false; }
            n.vi -= g;
        }
        return true;
    }
    boolean giaoDich(Player p, String id, int sl, long g, String loai) {
        VatPham vp = VatPham.tim(id);
        if (vp != null && vp.laLinhThach()) {
            T.gui(p, "&cShop không bán lại Linh Thạch! Chỉ có thể đào quặng kim cương tự nhiên.");
            return false;
        }
        NguoiChoi n = kho.lay(p.getUniqueId()); ItemStack i = taoHang(id, sl); if (n == null || i == null || g < 0) return false;
        if (!truTien(p, n, g, loai)) return false;
        cho(p, i); kho.luu(n); T.gui(p, "&aĐã mua, trả " + gia(g, loai) + "&a."); return true;
    }
    void guiHetLinhThach(Player p, NguoiChoi n) {
        long t = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack it = p.getInventory().getItem(i);
            VatPham v = VatPham.cua(it);
            if (v != null && v.haPham() > 0) {
                t += v.haPham() * it.getAmount();
                p.getInventory().setItem(i, null);
            }
        }
        n.vi += t;
        kho.luu(n);
        T.gui(p, t == 0 ? "Trong túi không có linh thạch." : "Đã cất &b" + T.so(t) + " hạ phẩm&7. Ví: &b" + T.so(n.vi));
    }
    void rutLinhThach(Player p, NguoiChoi n, VatPham v, long sl) {
        if (v == null || v.haPham() <= 0 || sl < 1 || sl > 2304) return;
        if (n.vi < sl * v.haPham()) { T.gui(p, "&cVí không đủ linh thạch."); return; }
        long con = sl, tra = 0;
        while (con > 0) {
            int x = (int) Math.min(64, con);
            con -= x;
            for (ItemStack d : p.getInventory().addItem(v.tao(x)).values()) tra += d.getAmount();
        }
        n.vi -= (sl - tra) * v.haPham();
        kho.luu(n);
        T.gui(p, "Đã rút &b" + (sl - tra) + " " + v.ten + "&7." + (tra > 0 ? " Túi đầy, " + tra + " viên vẫn ở trong ví." : ""));
    }
    void doiLinhThach(Player p, NguoiChoi n, boolean ban, long sl) {
        if (!ban) {
            T.gui(p, "&cShop không bán lại Linh Thạch! Chỉ có thể tìm bằng cách đào quặng kim cương tự nhiên (Hạ 1% | Trung 0.1% | Thượng 0.01%).");
            return;
        }
        double g = getConfig().getDouble("linh-thach.gia-ban", 10000);
        if (!tien.co() || g <= 0) { T.gui(p, "&cServer chưa mở chức năng quy đổi này."); return; }
        if (sl < 1) return;
        if (n.vi < sl) { T.gui(p, "&cVí không đủ: cần " + T.so(sl) + ", có " + T.so(n.vi) + "."); return; }
        if (!tien.cong(p, sl * g)) { T.gui(p, "&cPlugin tiền tệ từ chối giao dịch."); return; }
        n.vi -= sl;
        T.gui(p, "&aĐã bán &b" + T.so(sl) + " hạ phẩm LT &anhận &e" + T.so(sl * g) + " " + tien.ten() + "&a.");
        kho.luu(n);
    }
    void cho(Player p, ItemStack i) { for (ItemStack d : p.getInventory().addItem(i).values()) p.getWorld().dropItem(p.getLocation(), d); }

    // ---------- hiển thị ----------
    private boolean paper = true;
    void thanhNho(Player p, String s) {
        if (paper) try { DungPaper.gui(p, T.c(s)); return; } catch (LinkageError e) { paper = false; }
        DungSpigot.gui(p, T.c(s));
    }
    private static final class DungPaper {
        static void gui(Player p, String s) { p.sendActionBar(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(s)); }
    }
    private static final class DungSpigot {
        static void gui(Player p, String s) { p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, net.md_5.bungee.api.chat.TextComponent.fromLegacyText(s)); }
    }

    private void giay() {
        dem++; tuLuyen.giay(); phiHanh.giay(); if (vanKiem != null) vanKiem.giay(); if (uyAp != null) uyAp.giay(); if (phapThien != null) phapThien.giay(); if (loiHai != null) loiHai.giay(); if (haiMang != null) haiMang.giay(); doKiep.giay(); luyenDan.giay(); npc.giay(); thiTrien.giay(); if (yeuThu != null) yeuThu.giay();
        double hoiMacDinh = getConfig().getDouble("linh-luc.hoi-moi-giay", 0.0025);
        double hoiThien = getConfig().getDouble("linh-luc.hoi-thien-moi-giay", 0.012);
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = kho.lay(p.getUniqueId()); if (n == null) continue;
            Luat.ChiSo c = luat.chiSoTong(p, n);
            double m = c.linhLuc();
            // Đã giảm tốc độ hồi linh lực thụ động để khuyến khích cắn linh thạch; không hồi khi đang bay, bật Hô Phong hoặc Lôi Hải
            if (!phiHanh.dangBay(p.getUniqueId()) && !thiTrien.dangHoPhong(p.getUniqueId()) && (loiHai == null || !loiHai.dangBat(p.getUniqueId()))) {
                n.linhLuc = Math.min(m, n.linhLuc + m * (tuLuyen.ds.containsKey(p.getUniqueId()) ? hoiThien : hoiMacDinh) + m * NoiTai.hoiLinh(NoiTai.cap(n, NoiTai.TU_HOI_LINH)));
            }
            if (dem % 10 == 0) n.rank = tien.rank(p);
            if (dem % 60 == 0) nhiemVu.lamMoi(p, n);
            if (dem % 2 == 0 && TrangBi.congDon(p).duBo()) HieuUng.haoQuangBo(p);
            if (n.cheDoSkill) hienThanhSkillMode(p, n);
            apDung(p, n);
            hienThi(p, n);
        }
        if (choDen.lamMoi()) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&8Chợ đen vừa về hàng mới... &7/choden"));
    }

    void hienThanhSkillMode(Player p, NguoiChoi n) {
        StringBuilder sb = new StringBuilder("&6&l[SKILL] ");
        for (int i = 0; i < 4; i++) {
            if (i > 0) sb.append("&8| ");
            KyNang k = n.oKyNang[i];
            sb.append(k == null ? "&8[" + (i + 1) + "]- " : "&b[" + (i + 1) + "]&f" + rutGon(k.ten) + " ");
        }
        sb.append("&8|| ");
        for (int i = 0; i < ThanThong.SO_O; i++) {
            ThanThong t = n.oThanThong[i];
            sb.append(t == null ? "&8[" + ThanThong.PHIM[i] + "] " : "&d[" + ThanThong.PHIM[i] + ":" + (5 + i) + "] ");
        }
        sb.append("&8(F thoát)");
        thanhNho(p, sb.toString());
    }

    private static String rutGon(String ten) {
        String[] p = ten.split(" ");
        return p.length >= 2 ? p[0] + " " + p[1] : ten;
    }

    void hienThi(Player p, NguoiChoi n) {
        if (getConfig().getBoolean("tab.bat", true)) {
            String t = T.c(n.rank + luat.fullTag(n) + " &f" + p.getName());
            if (!t.equals(p.getPlayerListName())) p.setPlayerListName(t);
            if (!t.equals(p.getDisplayName())) p.setDisplayName(t);
        }
        // Đồng bộ tag trên đầu nhân vật (overhead nametag)
        capNhatNametag(p, n);
        if (getConfig().getBoolean("thanh-tu-vi.bat", true)) {
            BossBar b = thanh.computeIfAbsent(p.getUniqueId(), u -> { BossBar x = Bukkit.createBossBar("", BarColor.BLUE, BarStyle.SEGMENTED_10); x.addPlayer(p); return x; });
            double co = n.canhGioi == 0 ? n.tongNghe() : n.tuVi, can = n.canhGioi == 0 ? luat.mocDaiThanh() : luat.can(n);
            LuuPhai lp = n.layLuuPhai();
            b.setColor(lp == LuuPhai.MA_TU ? BarColor.RED : lp == LuuPhai.PHAT_TU ? BarColor.YELLOW : lp == LuuPhai.THE_TU ? BarColor.PINK : lp == LuuPhai.DAO_TU ? BarColor.GREEN : BarColor.BLUE);
            b.setTitle(T.c(luat.tag(n) + " &f" + T.so(co) + "/" + T.so(can) + (n.canhGioi == 0 ? " " + Lang.raw("sb_skill_label", "Kỹ nghệ") : " " + Lang.raw("sb_cult_label", "Tu vi"))));
            b.setProgress(Math.max(0, Math.min(1, can <= 0 ? 0 : co / can)));
            b.setVisible(n.hienBang);
        }
        if (getConfig().getBoolean("bang-ben-phai.bat", true)) bang(p, n);
    }

    private String teamName(Player p) {
        String name = "nt_" + p.getName();
        return name.length() > 16 ? name.substring(0, 16) : name;
    }

    private String nametagPrefix(NguoiChoi n) {
        String dh = n.layDanhHieu().tag;
        String cg = luat.tag(n);
        String raw = (dh + " " + cg + " &f").replace("  ", " ");
        String colored = T.c(raw);
        if (colored.length() > 64) {
            // Fallback ưu tiên danh hiệu ngắn + cảnh giới nếu quá dài
            colored = T.c(cg + " &f");
            if (colored.length() > 64) colored = colored.substring(0, 64);
        }
        return colored;
    }

    private void capNhatNametagTrenBoard(Scoreboard board, Player target, String prefix) {
        if (board == null) return;
        String tName = teamName(target);
        Team tm = board.getTeam(tName);
        if (tm == null) {
            tm = board.registerNewTeam(tName);
            tm.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        }
        if (!prefix.equals(tm.getPrefix())) tm.setPrefix(prefix);
        if (!tm.hasEntry(target.getName())) tm.addEntry(target.getName());
    }

    private void capNhatNametag(Player p, NguoiChoi n) {
        String prefix = nametagPrefix(n);
        // Cập nhật trên main scoreboard (cho người tắt bảng sidebar)
        capNhatNametagTrenBoard(Bukkit.getScoreboardManager().getMainScoreboard(), p, prefix);
        // Đồng bộ lên TẤT CẢ scoreboard cá nhân của người chơi đang online (fix lỗi mất danh hiệu trên đầu!)
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard vs = viewer.getScoreboard();
            if (vs != Bukkit.getScoreboardManager().getMainScoreboard()) {
                capNhatNametagTrenBoard(vs, p, prefix);
            }
        }
    }

    private void dongBoTatCaNametagCho(Player viewer) {
        Scoreboard vs = viewer.getScoreboard();
        for (Player target : Bukkit.getOnlinePlayers()) {
            NguoiChoi tn = kho.lay(target.getUniqueId());
            if (tn != null) capNhatNametagTrenBoard(vs, target, nametagPrefix(tn));
        }
    }

    private void xoaNametag(Player p) {
        String tName = teamName(p);
        Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
        Team mt = main.getTeam(tName);
        if (mt != null) mt.removeEntry(p.getName());
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Team vt = viewer.getScoreboard().getTeam(tName);
            if (vt != null) vt.removeEntry(p.getName());
        }
    }

    private void bang(Player p, NguoiChoi n) {
        Scoreboard s = p.getScoreboard(); Objective o = s.getObjective("tutien");
        if (!n.hienBang) { if (o != null) p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); return; }
        String title = T.c("&b&l✦ " + Lang.raw("sb_title", "TU TIÊN") + " &3&l✦");
        if (o == null) {
            s = Bukkit.getScoreboardManager().getNewScoreboard();
            o = s.registerNewObjective("tutien", "dummy", title);
            o.setDisplaySlot(DisplaySlot.SIDEBAR);
            p.setScoreboard(s);
            dongBoTatCaNametagCho(p);
        } else if (!title.equals(o.getDisplayName())) {
            o.setDisplayName(title);
        }
        Luat.ChiSo c = luat.chiSoTong(p, n);
        LuuPhai lp = n.layLuuPhai();
        double co = n.canhGioi == 0 ? n.tongNghe() : n.tuVi;
        double can = n.canhGioi == 0 ? luat.mocDaiThanh() : Math.max(1, luat.can(n));
        int pct = (int) Math.max(0, Math.min(100, Math.round(co * 100.0 / can)));
        String[] d = {
                "&8&m───────────────",
                "&b★ &f" + p.getName(),
                "&7▸ " + n.layDanhHieu().tag,
                "&7▸ " + luat.tag(n),
                "&7▸ &fPhái: " + (lp == null ? "&8" + Lang.raw("path_none", "Chưa chọn") : lp.tenMau()),
                "&8&m               ",
                n.canhGioi == 0
                        ? "&a▸ &fKỹ nghệ: &e" + n.tongNghe() + "/" + luat.mocDaiThanh() + " &8(" + pct + "%)"
                        : "&b▸ &fTu vi: &b" + T.so(n.tuVi) + "&8/&3" + T.so(can) + " &8(" + pct + "%)",
                "&d▸ &fCăn: " + (n.linhCan == null ? "&8" + Lang.raw("sb_root_none", "Chưa có") : n.linhCan.mau + n.linhCan.ten),
                "&c❤ &fMáu: &c" + T.so(c.hp()) + " &8| &9🛡 " + T.so(c.phongNgu()) + "%",
                "&9⚡ &fLinh lực: &9" + T.so(n.linhLuc) + "&8/&3" + T.so(c.linhLuc()),
                "&6♦ &fLinh thạch: &e" + T.so(n.vi),
                "&4☠ &fNghiệp lực: " + (n.nghiepLuc >= 60 ? "&c" : "&f") + n.nghiepLuc,
                "&8&m───────────────",
                "&3/menu &8• &3/luuphai &8• &3/spam"
        };
        for (int i = 0; i < d.length; i++) {
            String k = ChatColor.values()[i].toString() + ChatColor.RESET;
            Team t = s.getTeam("tt" + i);
            if (t == null) { t = s.registerNewTeam("tt" + i); t.addEntry(k); o.getScore(k).setScore(d.length - i); }
            String x = T.c(d[i]);
            if (!x.equals(t.getPrefix())) t.setPrefix(x);
        }
        // Xóa dòng dư nếu phiên bản trước nhiều dòng hơn
        for (int i = d.length; i < 16; i++) {
            String k = ChatColor.values()[i].toString() + ChatColor.RESET;
            Team t = s.getTeam("tt" + i);
            if (t != null) { s.resetScores(k); t.unregister(); }
        }
    }

    void taiLai() {
        reloadConfig();
        luat = new Luat(getConfig());
        choDen.taiLai();
        if (menuEditor != null) menuEditor.tai();
        if (shopKhoi != null) shopKhoi.tai();
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = kho.lay(p.getUniqueId());
            if (n != null) apDung(p, n);
        }
    }

    void luuLinhDia() throws IOException { linhDia.save(new File(getDataFolder(), "linhdia.yml")); }
}
