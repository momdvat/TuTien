package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import java.time.LocalDate;
import java.util.*;

final class GiaoDien {
    private final TuTienPlugin pl;
    GiaoDien(TuTienPlugin pl) { this.pl = pl; }

    void vien(Menu m, int hang) {
        ItemStack kinh = Menu.o(Material.GRAY_STAINED_GLASS_PANE, " ");
        int tong = hang * 9;
        for (int i = 0; i < 9; i++) {
            if (m.getInventory().getItem(i) == null) m.dat(i, kinh, null);
            if (m.getInventory().getItem(tong - 9 + i) == null) m.dat(tong - 9 + i, kinh, null);
        }
        for (int r = 1; r < hang - 1; r++) {
            if (m.getInventory().getItem(r * 9) == null) m.dat(r * 9, kinh, null);
            if (m.getInventory().getItem(r * 9 + 8) == null) m.dat(r * 9 + 8, kinh, null);
        }
    }

    private ItemStack dauNguoi(Player p, String ten, String... lore) {
        ItemStack i = Menu.o(Material.PLAYER_HEAD, ten, lore);
        if (i.getItemMeta() instanceof SkullMeta sm) {
            sm.setOwningPlayer(p);
            i.setItemMeta(sm);
        }
        return i;
    }

    // ==================== /MENU TỔNG ====================
    void menuTong(Player p) {
        if (pl.menuEditor != null) { pl.menuEditor.moMenuTong(p); return; }
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Luat.ChiSo c = pl.luat.chiSoTong(p, n);
        Menu m = new Menu("&b&l✦ MENU TU TIÊN TỔNG HỢP ✦", 6);

        m.dat(4, dauNguoi(p, "&b&l" + p.getName(),
                "&7Danh hiệu: " + n.layDanhHieu().tag,
                "&7Cảnh giới: " + pl.luat.tag(n),
                "&7Linh thạch: &b" + T.so(n.vi) + " hạ phẩm",
                pl.tien.co() ? "&7Tiền server: &e" + T.so(pl.tien.du(p)) : "&8Chưa nối Vault",
                "&7Máu: &c" + T.soLon(c.hp()) + " &7| PN: &9" + T.so(c.phongNgu()) + "%"), t -> tuVi(p, p));

        m.dat(10, Menu.o(Material.NETHER_STAR, "&b&lThông Tin Tu Vi (/tuvi)",
                "&7Xem chỉ số tổng, linh căn, trang bị",
                "&7Cộng điểm tiềm năng & tẩy điểm"), t -> tuVi(p, p));
        m.dat(12, Menu.o(Material.BLAZE_POWDER, "&b&lPháp Thuật / Chiêu Thức (/kynang)",
                "&7Đã học: &f" + n.kyNang.size() + " &7| Còn &e" + n.diemKyNang + " &7điểm",
                "&7Gán sách vào ô &e1-4 &7| Nhấn &eF &7vào Chế Độ Skill"), t -> kyNang(p));
        m.dat(14, Menu.o(Material.IRON_PICKAXE, "&a&l10 Kỹ Nghệ (/nghe)",
                "&7Tiến độ Phàm Nhân: &f" + n.tongNghe() + "/" + pl.luat.mocDaiThanh(),
                "&7Luyện đủ cấp để nhận Linh Căn"), t -> nghe(p));
        m.dat(16, Menu.o(Material.NAME_TAG, "&e&lDanh Hiệu (/danhhieu)",
                "&7Đang đeo: " + n.layDanhHieu().tag,
                "&7Chọn danh hiệu hiển thị chat & tab"), t -> danhHieu(p));

        m.dat(11, Menu.o(Material.NETHER_STAR, "&d&lThần Thông (/thanthong)",
                "&7Đã học: &f" + n.thanThong.size() + " &7| Trang bị: &eZ / X / C / V / B",
                "&7Hoặc nhấn &eF &7rồi bấm &eShift + 5-9"), t -> thanThong(p));
        m.dat(13, Menu.o(Material.TOTEM_OF_UNDYING, "&6&lKỹ Năng Bị Động (/noitai)",
                "&7Đang bật: &e" + n.noiTaiDeo.size() + "/" + NoiTai.DEO_MAX,
                "&7Bật/tắt & nâng cấp tâm pháp bị động"), t -> noiTai(p));
        m.dat(20, Menu.o(Material.HEART_OF_THE_SEA, "&d&lPháp Bảo (/phabao)",
                "&7Luyện chế, tế luyện, khảm linh ngọc",
                "&74 ô trang bị bay quanh thân, dùng chiêu bằng phím F"), t -> pl.oTrangBi.menu(p));
        m.dat(22, Menu.o(Material.CHEST, "&3&lTúi Trữ Vật (/tui)",
                "&7Kho riêng &f" + TuiTruVat.soO(n) + " ô&7, mở rộng theo cảnh giới"), t -> Bukkit.getScheduler().runTask(pl, () -> pl.tui.mo(p)));
        m.dat(24, Menu.o(Material.BREWING_STAND, "&6&lLuyện Đan (/luyendan)",
                "&7Đan Sư cấp &f" + LuyenDan.cap(n) + " &7(" + LuyenDan.danhXung(LuyenDan.cap(n)) + ")",
                "&7Hái linh thảo, khai lò luyện đan"), t -> pl.luyenDan.menu(p));
        m.dat(31, Menu.o(Material.WRITABLE_BOOK, "&e&lNhiệm Vụ (/nhiemvu)",
                "&7Ngày: &f" + NhiemVu.tomTat(n, false) + " &7| Tuần: &f" + NhiemVu.tomTat(n, true),
                "&7Thưởng tu vi, linh thạch, pháp bảo"), t -> pl.nhiemVu.menu(p));

        m.dat(19, Menu.o(Material.BEACON, "&b&lChủ Thành (/spam)",
                "&7Dịch chuyển ngay tới Chủ Thành",
                "&7Trong &dTriều Không Gian &7(7 NPC trao đổi)"), t -> { p.closeInventory(); pl.khongGian.denChuThanh(p); });
        m.dat(21, Menu.o(Material.ENDER_PEARL, "&d&lTriều Không Gian (/khonggian)",
                "&7Di chuyển giữa Chủ Thành & Nhân Gian",
                "&7Cổng dịch chuyển bí cảnh"), t -> khongGianMenu(p));
        m.dat(23, Menu.o(Material.WOODEN_SWORD, "&6&lNPC Luyện Khí Sư",
                "&7Đổi đồ da & kiếm gỗ Luyện Khí siêu buff",
                "&7Mua bằng Linh Thạch & Vật Liệu quái rơi"), t -> npcLuyenKhi(p));
        m.dat(25, Menu.o(Material.ENCHANTED_BOOK, "&e&lPhù Phép Nâng Cấp (/nangcap)",
                "&7Dùng Phù Nâng Cấp cường hóa đồ +0 → +10",
                "&7Tăng mạnh Máu, ST, Chí Mạng, Hút Máu"), t -> nangCap(p));

        m.dat(28, Menu.o(Material.EMERALD, "&a&lCửa Hàng Tu Tiên (/tushop)",
                "&7Mua đan dược & linh thạch"), t -> shop(p));
        m.dat(30, Menu.o(Material.ENDER_EYE, "&5&lChợ Đen (/choden)",
                "&7Hàng hiếm đổi giá mỗi &e" + pl.choDen.conPhut() + " phút"), t -> choDen(p));
        m.dat(32, Menu.o(Material.GOLD_INGOT, "&e&lVí Linh Thạch (/linhthach)",
                "&7Gửi/rút đầu người chơi Linh Thạch",
                "&7Đổi tiền server ↔ Linh Thạch"), t -> viLinhThach(p));
        m.dat(34, Menu.o(Material.CLOCK, "&6&lĐiểm Danh (/diemdanh)",
                "&7Nhận thưởng Linh Thạch & Phù mỗi ngày",
                "&7Chuỗi hiện tại: &e" + n.chuoiDiemDanh + " ngày"), t -> diemDanh(p));

        m.dat(38, Menu.o(Material.AMETHYST_SHARD, "&b&lBắt Đầu Tu Luyện (/tuluyen)",
                "&7Ngồi thiền hấp thu linh khí tự nhiên"), t -> { p.closeInventory(); pl.tuLuyen.ngoi(p, true); });
        m.dat(40, Menu.o(Material.BOOK, "&a&lHướng Dẫn Tân Thủ (/hd)",
                "&7Cẩm nang đầy đủ: tu luyện, lưu phái,",
                "&7chuyển tu, quay rương, linh thạch..."), t -> huongDan(p, 0));
        m.dat(42, Menu.o(Material.GOLDEN_HELMET, "&6&lBảng Xếp Hạng (/bxh)",
                "&7Top tu sĩ cảnh giới & tài phú cao nhất"), t -> bxh(p));
        m.dat(29, Menu.o(Material.CHAINMAIL_CHESTPLATE, "&6&lHộ Thân (/hothan)", "&76 ô nội giáp, hộ tâm kính, ngọc bội...", "&7Đủ 2/4/6 món cùng bộ có thêm công dụng"), t -> pl.hoThan.menu(p));
        m.dat(33, Menu.o(Material.MOSS_BLOCK, "&a&lDược Viên (/duocvien)", "&7Trồng linh dược, càng già càng quý"), t -> pl.linhDuoc.menu(p));
        m.dat(39, Menu.o(Material.ANVIL, "&6&lLò Luyện Khí (/luyenkhi)", "&7Rèn pháp khí theo công pháp đang tu"), t -> pl.luyenKhiMenu.mo(p));
        m.dat(41, Menu.o(Material.LEVER, "&a&lBật / Tắt Chiêu (/chieu)", "&7Chọn từng chiêu được phép tự kích hoạt"), t -> pl.batTat.menu(p, BatTat.Nhom.TAN_CONG, 0, true));
        m.dat(46, Menu.o(Material.NETHERITE_SWORD, "&b&lLưu Phái (/luuphai)",
                "&7Hiện tại: " + (n.layLuuPhai() == null ? "&8" + Lang.raw("path_none", "Chưa chọn") : n.layLuuPhai().tenMau()),
                "&75 phái: Kiếm · Thể · Đạo · Phật · Ma"), t -> luuPhaiMenu(p));
        m.dat(47, Menu.o(Material.ENCHANTED_BOOK, "&d&l" + Lang.raw("city_district_scripture", "Tàng Kinh Các"),
                "&7Mua Công Pháp Chuyển Tu",
                "&7Mất tu vi, giữ căn cốt cường độ"), t -> tangKinhCac(p));
        m.dat(51, Menu.o(Material.ENDER_CHEST, "&b&l" + Lang.raw("gacha_title", "Linh Bảo Các"),
                "&7Quay rương kỳ ngộ ngẫu nhiên",
                "&7Phàm · Linh · Thiên phẩm"), t -> quayRuong(p));
        m.dat(52, Menu.o(Material.COMPASS, "&a&lRandom Spawn (/rtp)",
                "&7Truyền tống ngẫu nhiên ±10,000,000"), t -> { p.closeInventory(); pl.randomSpawn(p, false); });

        m.dat(49, Menu.o(Material.PAINTING, "&7Bật/Tắt Bảng Tu Vi (/bangtuvi)",
                "&7Trạng thái: " + (n.hienBang ? "&aĐang bật" : "&cĐang tắt")), t -> {
            n.hienBang = !n.hienBang; pl.hienThi(p, n); menuTong(p);
        });
        vien(m, 6);
        p.openInventory(m.getInventory());
    }

    // ==================== /HD HƯỚNG DẪN ====================
    void huongDan(Player p, int trang) {
        final int TONG_TRANG = 5;
        final int trangHienTai = Math.max(0, Math.min(TONG_TRANG - 1, trang));
        String[] tenTrang = {
                "Nhập Môn & Tu Luyện",
                "Chiến Đấu & Thần Thông",
                "Trang Bị & Luyện Khí",
                "Kinh Tế & Chủ Thành",
                "Tổng Hợp Lệnh & OP"
        };
        String tieuDeMacDinh = "&8Hướng Dẫn Tu Tiên [" + (trangHienTai + 1) + "/" + TONG_TRANG + "] - " + tenTrang[trangHienTai];
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("hd", tieuDeMacDinh) : tieuDeMacDinh, 5);

        // Thanh tab điều hướng nhanh 5 trang trên hàng đầu
        Material[] iconTab = {Material.AMETHYST_CLUSTER, Material.TRIDENT, Material.ANVIL, Material.BEACON, Material.COMMAND_BLOCK};
        String[] mauTab = {"&a&l", "&b&l", "&6&l", "&d&l", "&e&l"};
        String[] laMa = {"I", "II", "III", "IV", "V"};
        for (int i = 0; i < TONG_TRANG; i++) {
            final int dich = i;
            boolean dangXem = (i == trangHienTai);
            m.dat(2 + i, Menu.o(dangXem ? Material.ENCHANTED_BOOK : iconTab[i],
                    mauTab[i] + laMa[i] + ". " + tenTrang[i] + (dangXem ? " &a✔" : ""),
                    dangXem ? "&aĐang xem trang " + (i + 1) + "/" + TONG_TRANG : "&7Bấm để chuyển tới trang " + (i + 1)),
                    dangXem ? null : t -> huongDan(p, dich));
        }

        if (trangHienTai == 0) {
            m.dat(10, Menu.o(Material.WOODEN_PICKAXE, "&a&l1. Phàm Nhân & Linh Căn",
                    "&8&m────────────────────",
                    "&7• Mới vào là &f[Phàm Nhân]&7, luyện 10 kỹ nghệ (&f/nghe&7).",
                    "&7• Đạt đủ &e100 cấp tổng &7→ nhận &eQuyển Trục Trắc Linh&7.",
                    "&7• Chuột phải để thức tỉnh &bLinh Căn Ngũ Hành&7.",
                    "&7• Bước vào cảnh giới &aLuyện Khí Tầng 1&7!",
                    "",
                    "&e▸ Bấm để mở /nghe"), t -> nghe(p));
            m.dat(12, Menu.o(Material.AMETHYST_CLUSTER, "&b&l2. Ngồi Thiền Tu Luyện (/tuluyen)",
                    "&8&m────────────────────",
                    "&7• Gõ &f/tuluyen &7ngồi thiền nhận tu vi (&f/sit &7để ngồi nghỉ).",
                    "&7• Định vị theo &emặt đỉnh khối thực tế &7(kể cả bậc thang,",
                    "&7  nửa gạch), khóa cứng tọa độ & độ cao kèm hiệu ứng hạt.",
                    "&7• Chỉ nhấn &fShift &7mới đứng dậy thoát tư thế ngồi.",
                    "&7• Ngồi gần &dThạch Anh Tím&7, núi cao, ban đêm hoặc",
                    "&7  địa hình hợp hệ sẽ tăng tốc hấp thu tu vi!",
                    "",
                    "&e▸ Bấm để ngồi thiền ngay"), t -> { p.closeInventory(); pl.tuLuyen.ngoi(p, true); });
            m.dat(14, Menu.o(Material.LIGHTNING_ROD, "&d&l3. Đột Phá & Độ Kiếp",
                    "&8&m────────────────────",
                    "&7• &aLuyện Khí 9 &7đầy tu vi → gõ &f/dotpha &7lên Trúc Cơ.",
                    "&7• Dùng &eTrúc Cơ Đan &7/ &bHộ Mạch Đan &7tăng tỷ lệ thành công.",
                    "&7• Từ &dTrúc Cơ 9 &7trở lên → gõ &f/dokiep &7chống Thiên Lôi.",
                    "&7• Nên chuẩn bị &bTị Lôi Đan &7giảm sát thương sét đánh!",
                    "",
                    "&e▸ Bấm để thử /dotpha"), t -> { p.closeInventory(); pl.dotPha(p); });
            m.dat(16, Menu.o(Material.NETHER_STAR, "&5&l4. Ngũ Đại Lưu Phái (/luuphai)",
                    "&8&m────────────────────",
                    "&7• 5 lưu phái: &bKiếm&7, &6Thể&7, &aĐạo&7, &ePhật&7, &cMa&7.",
                    "&7• Công pháp & Chuyển tu mua tại &dTàng Kinh Các &7(&f/tangkinh&7).",
                    "&7• Lưu ý: &cNghiệp lực quá cao sẽ bị ép buộc nhập ma!",
                    "",
                    "&e▸ Bấm để mở /luuphai"), t -> luuPhaiMenu(p));
            m.dat(20, Menu.o(Material.PLAYER_HEAD, "&e&l5. Linh Thạch (Đầu Người Chơi)",
                    "&8&m────────────────────",
                    "&7• 4 bậc định danh riêng:",
                    "&7  &bHạ &7(1) | &dTrung &7(100) | &5Thượng &7(10k) | &6Cực &7(1M).",
                    "&7• &fChuột phải: &7hấp thu tu vi ngay lập tức.",
                    "&7• &fShift + Chuột phải: &7cất cả xấp vào ví &f/linhthach&7.",
                    "&7• Rơi khi đào quặng kim cương & săn quái thù địch.",
                    "",
                    "&e▸ Bấm để mở Ví Linh Thạch"), t -> viLinhThach(p));
            m.dat(22, Menu.o(Material.NAME_TAG, "&d&l6. Danh Hiệu Chat & Tab",
                    "&8&m────────────────────",
                    "&7• Hiển thị cạnh cảnh giới trên khung chat & tablist.",
                    "&7• Mở &f/danhhieu &7để xem điều kiện và trang bị.",
                    "&7• Ghé Chủ Thành (&f/spam&7) mở khóa &d[Tiên Thành Khách]&7!",
                    "",
                    "&e▸ Bấm để mở /danhhieu"), t -> danhHieu(p));
            m.dat(24, Menu.o(Material.WRITTEN_BOOK, "&a&l7. Sách Nhập Môn & Bảng Tu Vi",
                    "&8&m────────────────────",
                    "&7• &f/sachhd &7- Nhận quyển &aTu tiên nhập môn bảo điển&7.",
                    "&7• &f/tuvi &7- Xem chỉ số, linh căn, máu, giáp, điểm tiềm năng.",
                    "&7• &f/bangtuvi &7- Bật/tắt bảng thông tin bên phải màn hình.",
                    "",
                    "&e▸ Bấm để nhận Sách Hướng Dẫn"), t -> {
                pl.cho(p, SachHuongDan.tao());
                T.gui(p, "&aĐã nhận " + Lang.raw("book_title", "Tu tiên nhập môn bảo điển") + "!");
            });
        } else if (trangHienTai == 1) {
            m.dat(10, Menu.o(Material.BLAZE_POWDER, "&b&l1. Pháp Thuật (/kynang)",
                    "&8&m────────────────────",
                    "&7• Có &e4 ô Pháp Thuật (1–4)&7, học từ &dBí Tịch &7ở &f/tangkinh&7.",
                    "&7• &aJava: &7bấm &fF &7(hoặc Shift+F) vào Chế Độ Skill,",
                    "&7  rồi nhấn phím &f1–4 &7để thi triển.",
                    "&7• &fShift + Q &7khi cầm kiếm/pháp bảo: đổi kỹ năng nhanh.",
                    "&7• &bBedrock: &7dùng lệnh &f/kynang <tên>&7.",
                    "",
                    "&e▸ Bấm để mở /kynang"), t -> kyNang(p));
            m.dat(12, Menu.o(Material.TRIDENT, "&d&l2. Thần Thông (/thanthong)",
                    "&8&m────────────────────",
                    "&7• Có &e5 ô Thần Thông riêng: &fZ / X / C / V / B&7.",
                    "&7• &aCó mod client: &7gắn phím lệnh &f/thanthong cast <z|x|c|v|b>&7.",
                    "&7• &bVanilla không mod: &7nhấn &fF &7vào Chế Độ Skill,",
                    "&7  sau đó giữ &fShift &7và nhấn &f5, 6, 7, 8, 9 &7ứng với &fZ, X, C, V, B&7.",
                    "&7• Học từ Bí Tịch Thần Thông tại Tàng Kinh Các / Nhiệm Vụ.",
                    "",
                    "&e▸ Bấm để mở /thanthong"), t -> thanThong(p));
            m.dat(14, Menu.o(Material.TOTEM_OF_UNDYING, "&6&l3. Các Thần Thông Nổi Bật (v1.13.0)",
                    "&8&m────────────────────",
                    "&e• Lôi Hải: &7Giới vực &b100-200 ô&7, &c3 tia sét/s&7 dồn sinh vật.",
                    "&7  Tốn 50 LL/s (giảm theo tiểu cảnh giới), ấn lại để tắt.",
                    "&e• Pháp Thiên Tượng Địa: &7Phóng to &c20 lần&7, tăng mạnh",
                    "&7  tầm đánh, sát thương & phá khối trực tiếp.",
                    "&e• Vạn Kiếm Quy Tông: &7Triệu hồi tối đa &b100 thanh kiếm&7.",
                    "&e• Thiên Phạt Lôi Kiếp: &7Giáng 3 đạo thiên lôi mục tiêu.",
                    "&e• Tinh Thần Hộ Thể: &7Hộ thuẫn giảm 65% sát thương (10s).",
                    "&e• Phá Không Độn: &7Lướt 16 ô chém xuyên kẻ địch."));
            m.dat(16, Menu.o(Material.FEATHER, "&e&l4. Phi Hành & Ngự Kiếm",
                    "&8&m────────────────────",
                    "&7• Lệnh: &f/phihanh&7, &f/ngukhi&7, &f/ngukiem &7hoặc &f/bay&7.",
                    "&7• &aLuyện Khí: &7dùng Ngự Khí lướt gió.",
                    "&7• &bTrúc Cơ / Kim Đan: &7mở Phi Hành & Ngự Kiếm.",
                    "&7• Gõ lại lệnh để thu hồi linh khí, hạ cánh an toàn.",
                    "",
                    "&e▸ Bấm để bật/tắt Phi Hành"), t -> {
                NguoiChoi n = pl.kho.lay(p.getUniqueId());
                p.closeInventory();
                if (n != null) pl.phiHanh.togglePhiHanh(p, n, false);
            });
            m.dat(20, Menu.o(Material.SKELETON_SKULL, "&c&l5. Uy Áp Cảnh Giới (/uyap)",
                    "&8&m────────────────────",
                    "&7• Mở từ &aLuyện Khí &7trở lên, áp chế Phàm Nhân & kẻ yếu hơn.",
                    "&7• Bật Uy Áp tiêu hao &a0 Linh Khí &7(miễn phí!).",
                    "&7• Cảnh giới & tầng càng cao uy áp càng khủng khiếp.",
                    "&7• &6Kim Đan &7mở uy áp có thể đè chết Luyện Khí & Trúc Cơ!",
                    "",
                    "&e▸ Bấm để bật/tắt Uy Áp"), t -> {
                NguoiChoi n = pl.kho.lay(p.getUniqueId());
                p.closeInventory();
                if (n != null) pl.uyAp.toggle(p, n);
            });
            m.dat(22, Menu.o(Material.TNT, "&4&l6. Tự Bạo (/tubao)",
                    "&8&m────────────────────",
                    "&7• Kỹ năng có sẵn cho tu sĩ khi lâm vào tuyệt cảnh.",
                    "&7• Bộc phát &c300% bán kính & sát thương &7tùy tu vi!",
                    "&7• Cân nhắc kỹ trước khi sử dụng để đồng quy vu tận."));
            m.dat(24, Menu.o(Material.BOOK, "&a&l7. Nội Tại & Liên Chiêu (/noitai)",
                    "&8&m────────────────────",
                    "&7• Hệ thống bị động tự động kích hoạt khi tu luyện/chiến đấu.",
                    "&7• Phối hợp đúng thứ tự kỹ năng để tung &eCombo Liên Chiêu&7.",
                    "",
                    "&e▸ Bấm để mở /noitai"), t -> noiTai(p));
        } else if (trangHienTai == 2) {
            m.dat(10, Menu.o(Material.WOODEN_SWORD, "&6&l1. Trang Bị Luyện Khí",
                    "&8&m────────────────────",
                    "&7• Giai đoạn Luyện Khí dùng &eKiếm Gỗ &7và &eGiáp Da&7",
                    "&7  nhưng được plugin siêu buff chỉ số!",
                    "&7• 4 bậc: &bHạ &7→ &dTrung &7→ &5Thượng &7→ &6Cực Phẩm&7.",
                    "&7• Mặc đủ 4 món Giáp Da kích hoạt &aSet Bonus&7:",
                    "&7  +15 Máu, +8% Phòng Ngự & hào quang dưới chân!"));
            m.dat(12, Menu.o(Material.ENCHANTED_BOOK, "&e&l2. Cường Hóa (/nangcap)",
                    "&8&m────────────────────",
                    "&7• Cầm trang bị Luyện Khí trên tay chính.",
                    "&7• Mở &f/nangcap &7hoặc gặp &6Luyện Khí Sư &7tại Chủ Thành.",
                    "&7• Dùng &ePhù Nâng Cấp &7cường hóa từ &f+0 → +10&7.",
                    "&7• Mỗi cấp tăng &a+22% chỉ số cơ bản&7!",
                    "&7• Mang &bPhù Bảo Hộ &7để tránh rớt cấp khi thất bại.",
                    "",
                    "&e▸ Bấm để mở /nangcap"), t -> nangCap(p));
            m.dat(14, Menu.o(Material.HEART_OF_THE_SEA, "&b&l3. Pháp Bảo & Khảm Ngọc",
                    "&8&m────────────────────",
                    "&7• &f/phabao &7- Đeo 4 ô pháp bảo bay quanh thân, dùng chiêu.",
                    "&7• &f/phabao luyen &7- Luyện chế & tế luyện pháp bảo.",
                    "&7• &f/khamngoc &7- Khảm hoặc tháo linh ngọc trên pháp bảo",
                    "&7  để tăng mạnh sát thương, thủ, chí mạng, linh lực.",
                    "",
                    "&e▸ Bấm để mở /phabao"), t -> { p.closeInventory(); pl.oTrangBi.menu(p); });
            m.dat(16, Menu.o(Material.BREWING_STAND, "&a&l4. Lò Luyện Đan (/luyendan)",
                    "&8&m────────────────────",
                    "&7• Hái linh thảo, thu thập dược liệu trong thế giới.",
                    "&7• Luyện đan tăng tu vi, &eTrúc Cơ Đan&7, &bHộ Mạch Đan&7,",
                    "&7  &bTị Lôi Đan &7và nhiều linh đan quý hiếm khác.",
                    "",
                    "&e▸ Bấm để mở /luyendan"), t -> { p.closeInventory(); pl.luyenDan.menu(p); });
            m.dat(20, Menu.o(Material.CHEST, "&d&l5. Túi Trữ Vật (/tui)",
                    "&8&m────────────────────",
                    "&7• Kho đồ di động riêng từ &e27 → 54 ô &7tùy cảnh giới.",
                    "&7• Mang theo vật liệu, đan dược, phù nâng cấp an toàn.",
                    "",
                    "&e▸ Bấm để mở /tui"), t -> { p.closeInventory(); pl.tui.mo(p); });
            m.dat(22, Menu.o(Material.SLIME_BALL, "&c&l6. Vật Liệu & Yêu Thú",
                    "&8&m────────────────────",
                    "&7• Săn quái rơi: &6Linh Bì&7, &aYêu Đan&7, &fTinh Thiết&7,",
                    "&7  &2Mộc Linh&7, &3Huyền Ngọc&7, &5Hồn Thạch&7, &ePhù Nâng Cấp&7.",
                    "&7• Quái mạnh (Enderman, Blaze, Boss...) tăng &ax2.2 tỉ lệ&7!",
                    "&7• Đào quặng rơi Tinh Thiết, chặt gỗ rơi Mộc Linh."));
            m.dat(24, Menu.o(Material.ENDER_CHEST, "&5&l7. Linh Bảo Các (/quayruong)",
                    "&8&m────────────────────",
                    "&7• Quay rương kỳ ngộ săn vật phẩm quý hiếm,",
                    "&7  bí tịch công pháp, phù & lượng lớn linh thạch.",
                    "",
                    "&e▸ Bấm để mở /quayruong"), t -> quayRuong(p));
        } else if (trangHienTai == 3) {
            m.dat(10, Menu.o(Material.BEACON, "&b&l1. Chủ Thành Oriental Dragon (/spam)",
                    "&8&m────────────────────",
                    "&7• Gõ &f/spam &7để dịch chuyển về Chủ Thành an toàn.",
                    "&7• Gặp 7 NPC bất tử: &6Luyện Khí Sư&7, &aĐan Dược Sư&7,",
                    "&7  &5Chợ Đen&7, &eTiền Trang&7, &bDẫn Lộ Nhân&7.",
                    "&7• Ghé lần đầu mở khóa danh hiệu &d[Tiên Thành Khách]&7.",
                    "",
                    "&e▸ Bấm để về Chủ Thành"), t -> { p.closeInventory(); pl.khongGian.denChuThanh(p); });
            m.dat(12, Menu.o(Material.COMPASS, "&a&l2. Triều Không Gian & RTP",
                    "&8&m────────────────────",
                    "&7• &f/khonggian &7- Menu dịch chuyển các khu vực Tu Tiên.",
                    "&7• &f/rtp &7- Random spawn thế giới chính phạm vi &e10M block&7.",
                    "",
                    "&e▸ Bấm để mở /khonggian"), t -> khongGianMenu(p));
            m.dat(14, Menu.o(Material.GOLD_INGOT, "&e&l3. Cửa Hàng & Chợ Đen",
                    "&8&m────────────────────",
                    "&7• &f/shop &7- Mua bán toàn bộ khối & tài nguyên Minecraft.",
                    "&7• &f/tushop &7- Cửa hàng đan dược & vật phẩm Tu Tiên.",
                    "&7• &f/choden &7- Chợ đen đổi giá biến động mỗi giờ.",
                    "",
                    "&e▸ Bấm để mở /shop"), t -> { p.closeInventory(); pl.shopKhoi.mo(p, 0, 0); });
            m.dat(16, Menu.o(Material.EMERALD, "&2&l4. Ví Linh Thạch (/linhthach)",
                    "&8&m────────────────────",
                    "&7• Cất giữ Linh Thạch an toàn tránh rơi mất khi chết.",
                    "&7• Đồng bộ & quy đổi tiền server (Vault) nhanh chóng.",
                    "",
                    "&e▸ Bấm để mở /linhthach"), t -> viLinhThach(p));
            m.dat(20, Menu.o(Material.WRITABLE_BOOK, "&d&l5. Nhiệm Vụ & Điểm Danh",
                    "&8&m────────────────────",
                    "&7• &f/nhiemvu &7- Nhiệm vụ ngày, tuần & chính tuyến",
                    "&7  (có thể thưởng &dBí Tịch Thần Thông&7!).",
                    "&7• &f/diemdanh &7- Quà hằng ngày: Linh Thạch & Phù miễn phí.",
                    "",
                    "&e▸ Bấm để mở /nhiemvu"), t -> { p.closeInventory(); pl.nhiemVu.menu(p); });
            m.dat(22, Menu.o(Material.GOLDEN_HELMET, "&6&l6. Bảng Xếp Hạng (/bxh)",
                    "&8&m────────────────────",
                    "&7• Xem top cảnh giới & tu vi các đạo hữu đang online.",
                    "",
                    "&e▸ Bấm để mở /bxh"), t -> bxh(p));
            m.dat(24, Menu.o(Material.BOOKSHELF, "&5&l7. Tàng Kinh Các (/tangkinh)",
                    "&8&m────────────────────",
                    "&7• Mua công pháp chuyển tu, &bBí Tịch Pháp Thuật",
                    "&7  và &dBí Tịch Thần Thông &7để xây dựng lưu phái riêng.",
                    "",
                    "&e▸ Bấm để mở /tangkinh"), t -> tangKinhCac(p));
        } else {
            m.dat(10, Menu.o(Material.COMMAND_BLOCK, "&b&lLệnh Cơ Bản & Tu Luyện",
                    "&8&m────────────────────",
                    "&f/menu &7- Bảng tổng hợp | &f/hd &7- Hướng dẫn này",
                    "&f/sachhd &7- Nhận sách nhập môn",
                    "&f/tuvi &7- Thông tin & chỉ số | &f/bangtuvi &7- Bảng phải",
                    "&f/tuluyen &7- Ngồi thiền | &f/sit &7- Ngồi nghỉ",
                    "&f/dotpha &7- Đột phá | &f/dokiep &7- Độ kiếp",
                    "&f/nghe &7- 10 kỹ nghệ | &f/danhhieu &7- Danh hiệu"));
            m.dat(12, Menu.o(Material.IRON_SWORD, "&6&lLệnh Chiến Đấu & Kỹ Năng",
                    "&8&m────────────────────",
                    "&f/kynang &7- Pháp thuật (1–4) | &f/thanthong &7- Thần thông",
                    "&f/noitai &7- Nội tại bị động & liên chiêu",
                    "&f/chieu &7- Bật/tắt từng chiêu",
                    "&f/phihanh &7| &f/ngukhi &7| &f/ngukiem &7| &f/bay",
                    "&f/uyap &7- Uy áp (0 LL) | &f/tubao &7- Tự bạo 300%",
                    "&f/luuphai &7- Lưu phái | &f/tangkinh &7- Tàng Kinh Các"));
            m.dat(14, Menu.o(Material.CHEST_MINECART, "&a&lLệnh Trang Bị & Vật Phẩm",
                    "&8&m────────────────────",
                    "&f/nangcap &7- Cường hóa trang bị (+0 → +10)",
                    "&f/phabao &7- Đeo pháp bảo, dùng chiêu, luyện chế",
                    "&f/khamngoc &7- Khảm & tháo linh ngọc",
                    "&f/luyendan &7| &f/luyenkhi &7| &f/luyenphu &7- Đan, khí, phù",
                    "&f/hothan &7- 6 ô hộ thân | &f/duocvien &7- Vườn thuốc",
                    "&f/tui &7- Túi trữ vật | &f/quayruong &7- Quay rương"));
            m.dat(16, Menu.o(Material.ENDER_PEARL, "&e&lLệnh Di Chuyển, Shop & XH",
                    "&8&m────────────────────",
                    "&f/spam &7- Chủ Thành | &f/khonggian &7- Triều Không Gian",
                    "&f/rtp &7- Dịch chuyển ngẫu nhiên 10M block",
                    "&f/shop &7- Shop khối | &f/tushop &7- Shop tu tiên",
                    "&f/choden &7- Chợ đen | &f/linhthach &7- Ví linh thạch",
                    "&f/nhiemvu &7- Nhiệm vụ | &f/diemdanh &7- Điểm danh | &f/bxh"));
            m.dat(20, Menu.o(Material.REDSTONE, "&c&lLệnh OP: Quản Trị & Chỉnh Sửa",
                    "&8&m────────────────────",
                    "&f/ttop reload &7- Tải lại config.yml & menus.yml",
                    "&f/ttop menu &7- GUI chỉnh sửa 23 menu",
                    "&f/ttop gia &7(hoặc &f/ttgia&7) - Set giá đồ & khối",
                    "&f/ttop sync &7- Kiểm tra Vault, PAPI, Triều Không Gian",
                    "&f/ttop test &7| &f/ttop nocd &7- Test & xóa hồi chiêu",
                    "&f/ttop yeuthu &7- Quản lý yêu thú & giới hạn cảnh giới"));
            m.dat(22, Menu.o(Material.NETHERITE_INGOT, "&4&lLệnh OP: Người Chơi & Chủ Thành",
                    "&8&m────────────────────",
                    "&f/ttop give <người> <vật phẩm> [sl]",
                    "&f/ttop set <người> <cảnh giới> <tầng>",
                    "&f/ttop addtuvi | addlt | setlc | title | book | skill",
                    "&f/ttop city &7| &f/ttop rebuildcity &7| &f/ttop setspawn",
                    "&f/ttop npc spawn <loại>|move|remove|list|clear",
                    "&f/ttop choden &7- Quản lý chợ đen"));
            m.dat(24, Menu.o(Material.SUNFLOWER, "&e&lLộ Trình Tân Thủ Nhanh",
                    "&8&m────────────────────",
                    "&71. &f/diemdanh &7nhận quà & cất vào &f/linhthach&7.",
                    "&72. &f/spam &7gặp Luyện Khí Sư đổi Kiếm Gỗ buff.",
                    "&73. Luyện &f/nghe &7đủ 100 cấp → mở Linh Căn.",
                    "&74. &f/tuluyen &7gần Thạch Anh Tím (Shift để đứng dậy).",
                    "&75. Mở &f/kynang &7& &f/thanthong &7phối chiêu săn quái!"));
        }

        if (trangHienTai > 0) m.dat(38, Menu.o(Material.ARROW, "&e← Trang trước (" + trangHienTai + "/" + TONG_TRANG + ")"), t -> huongDan(p, trangHienTai - 1));
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b&lVề /menu &8(" + (trangHienTai + 1) + "/" + TONG_TRANG + ")"), t -> menuTong(p));
        if (trangHienTai < TONG_TRANG - 1) m.dat(42, Menu.o(Material.ARROW, "&eTrang sau (" + (trangHienTai + 2) + "/" + TONG_TRANG + ") →"), t -> huongDan(p, trangHienTai + 1));
        vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("hd", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /DANHHIEU ====================
    void danhHieu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        boolean op = p.hasPermission("tutien.admin");
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("danhhieu", "&8Chọn Danh Hiệu Chat & Tab") : "&8Chọn Danh Hiệu Chat & Tab", 4);
        int slot = 10;
        for (DanhHieu d : DanhHieu.values()) {
            while (slot % 9 == 0 || slot % 9 == 8) slot++;
            boolean mo = d.daMo(n, op);
            boolean dangDeo = n.layDanhHieu() == d;
            m.dat(slot++, Menu.o(mo ? d.icon : Material.GRAY_DYE,
                    (mo ? "" : "&8") + d.tag + (dangDeo ? " &a✔" : ""),
                    "&7Tên: &f" + d.ten,
                    "&7Điều kiện: &7" + d.moTa,
                    "",
                    dangDeo ? "&aĐang trang bị" : (mo ? "&eBấm để trang bị" : "&cChưa mở khóa")),
                    !mo ? null : t -> {
                        n.danhHieu = d.name();
                        pl.kho.luu(n);
                        pl.hienThi(p, n);
                        HieuUng.hat(p.getLocation().add(0, 1.5, 0), "HAPPY_VILLAGER", 10, 0.4, 0.4, 0.4, 0.05);
                        T.gui(p, "&aĐã trang bị danh hiệu: " + d.tag);
                        danhHieu(p);
                    });
        }
        m.dat(30, Menu.o(Material.ARROW, "&7← Về Tu Vi"), t -> tuVi(p, p));
        m.dat(32, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("danhhieu", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /TUVI ====================
    void tuVi(Player xem, Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Luat l = pl.luat; Luat.ChiSo c = l.chiSoTong(p, n);
        TrangBi.ChiSoTrangBi tb = TrangBi.congDon(p);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("tuvi", "&b&l✦ TU VI & CHỈ SỐ: &f" + p.getName() + " &b&l✦") : "&b&l✦ TU VI & CHỈ SỐ: &f" + p.getName() + " &b&l✦", 6); boolean minh = xem.equals(p);
        List<String> d = new ArrayList<>();
        d.add("&8&m────────────────────");
        d.add("&7▸ Danh hiệu: " + n.layDanhHieu().tag);
        d.add("&7▸ Cảnh giới: " + l.tag(n)); PhePhai phe = PhePhai.cua(n);
        d.add("&7▸ Phe: " + phe.nhan() + (phe == PhePhai.CHINH_DAO ? " &7công đức &b" + n.congDuc : phe == PhePhai.TA_DAO ? " &7sát khí &4" + n.satKhi : "")); if (n.danDoc >= 1) d.add("&7▸ Đan độc: &5" + T.so(n.danDoc) + "/100");
        if (n.canhGioi == 0) d.add("&7▸ Kỹ nghệ: &f" + n.tongNghe() + "/" + l.mocDaiThanh() + " cấp");
        else d.add("&7▸ Tu vi: &b" + T.so(n.tuVi) + "&8/&3" + T.so(l.can(n)));
        d.add("&6♦ &7Linh thạch: &e" + T.so(n.vi) + " hạ phẩm");
        if (pl.tien.co()) d.add("&e● &7Tiền (" + pl.tien.ten() + "): &e" + T.so(pl.tien.du(p)));
        d.add("&a★ &7Điểm KN: &e" + n.diemKyNang + " &8| &7Tiềm năng: &e" + n.diemTiemNang);
        d.add("&8&m────────────────────");
        m.dat(4, dauNguoi(p, "&b&l✦ " + p.getName() + " ✦", d.toArray(String[]::new)), null);

        if (n.linhCan == null) m.dat(11, Menu.o(Material.GRAY_DYE, "&7Linh căn: chưa thức tỉnh", n.daiThanh ? "&7Mở Quyển Trục Trắc Linh" : "&7Đạt Phàm Nhân Đại Thành trước"), null);
        else {
            List<String> h = new ArrayList<>();
            for (NguHanh x : n.he) h.add(x.mau + x.ten + "&7: +" + T.so((x == NguHanh.THO ? 25 : 100) * n.linhCan.congMoiHe) + "% " + x.cong);
            h.add("&7Tốc độ tu luyện: &ax" + T.so(n.linhCan.tocDo));
            h.add("&7Trúc Cơ gốc: &e" + T.so(n.linhCan.trucCo) + "%");
            m.dat(11, Menu.o(Material.EMERALD, n.linhCan.mau + n.linhCan.ten + " Linh Căn", h.toArray(String[]::new)), null);
        }

        double toc = n.linhCan == null ? 1.0 : n.linhCan.tocDo;
        m.dat(13, Menu.o(Material.BOOK, "&e&l✦ CHỈ SỐ TỔNG HỢP ✦",
                "&8&m────────────────────",
                "&c❤ &7Máu tối đa: &c" + T.soLon(c.hp()) + (tb.hp() > 0 ? " &8(+" + T.so(tb.hp()) + " từ đồ)" : ""),
                "&6⚔ &7Sát thương: &6x" + T.heSo(c.satThuong()) + (tb.satThuong() > 0 ? " &8(+" + T.so(tb.satThuong()) + " ST)" : ""),
                "&9🛡 &7Phòng ngự: &9giảm " + T.so(c.phongNgu()) + "%" + (tb.phongNgu() > 0 ? " &8(+" + T.so(tb.phongNgu()) + "% đồ)" : ""),
                "&b⚡ &7Linh lực: &b" + T.soLon(n.linhLuc) + "&8/&3" + T.soLon(c.linhLuc()),
                "&e✦ &7Chí mạng (đồ): &e" + T.so(tb.chiMang()) + "% &8| &dHút máu: &d" + T.so(tb.hutMau()) + "%",
                "&a▸ &7Bộ Giáp Da: " + (tb.duBo() ? "&a4/4 (ĐÃ KÍCH HOẠT)" : "&7" + tb.soManhGiap() + "/4"),
                "&b▸ &7Tốc độ tu luyện: &ax" + T.so(toc),
                "&8&m────────────────────"), null);

        List<String> b = new ArrayList<>();
        if (n.canhGioi == 0) b.add("&7Luyện 10 kỹ nghệ: &f/nghe");
        else if (n.canhGioi == 1) {
            b.add("&7Trúc Cơ: &e" + T.so(l.tiLeTrucCo(n)) + "% &7(&f/dotpha&7)");
            b.add("&7Trúc Cơ Đan: " + co(n.trucCoDan));
            b.add("&7Hộ Mạch Đan: " + co(n.hoMachDan));
        } else if (l.cg(n).doKiep() > 0 && n.canhGioi < l.ds.size()) {
            b.add(pl.doKiep.laDietThe(n) ? "&7Độ kiếp ở tầng 9: &etrụ đủ " + pl.doKiep.dietThe.giayTong() + " giây &7(&f/dokiep&7)" : "&7Độ kiếp ở tầng 9: &e" + T.so(l.tiLeDoKiep(n)) + "% &7(&f/dokiep&7)");
            b.add("&7Trúc Cơ Đan: " + co(n.trucCoDan));
            b.add("&7Tị Lôi Đan: " + co(n.tiLoiDan));
        } else b.add("&6Cảnh giới tối cao");
        m.dat(15, Menu.o(Material.LIGHTNING_ROD, "&5&lĐột Phá & Độ Kiếp", b.toArray(String[]::new)), null);

        Material[] ic = {Material.APPLE, Material.IRON_SWORD, Material.IRON_CHESTPLATE, Material.LAPIS_LAZULI};
        String[] cong = {"+1% máu", "+1% sát thương", "+0.2% phòng ngự", "+2% linh lực"};
        for (int i = 0; i < 4; i++) {
            int k = i;
            m.dat(28 + i * 2, Menu.o(ic[i], "&a" + NguoiChoi.TIEM_NANG[i] + ": &f" + n.tiemNang[i],
                    "&7Mỗi điểm " + cong[i],
                    "&7Điểm tiềm năng còn: &e" + n.diemTiemNang,
                    minh ? "&eChuột trái: +1 | Shift: +10" : "&8(Chỉ xem)"), !minh ? null : t -> {
                int x = Math.min(t.isShiftClick() ? 10 : 1, n.diemTiemNang);
                if (x <= 0) { T.gui(p, "&cHết điểm tiềm năng."); return; }
                n.diemTiemNang -= x; n.tiemNang[k] += x; pl.apDung(p, n); pl.kho.luu(n); tuVi(p, p);
            });
        }

        if (minh) {
            long giaTay = pl.getConfig().getLong("tiem-nang.gia-tay", 50);
            String tienTay = pl.getConfig().getString("tiem-nang.tien-tay", "LINH_THACH");
            int daCong = n.tiemNang[0] + n.tiemNang[1] + n.tiemNang[2] + n.tiemNang[3];
            m.dat(37, Menu.o(Material.BLAZE_POWDER, "&bKỹ Năng (/kynang)", "&7Nâng cấp & chọn kỹ năng"), t -> kyNang(p));
            m.dat(39, Menu.o(Material.NAME_TAG, "&eDanh Hiệu (/danhhieu)", "&7Đang đeo: " + n.layDanhHieu().tag), t -> danhHieu(p));
            m.dat(41, Menu.o(Material.ENCHANTED_BOOK, "&6Nâng Cấp Đồ (/nangcap)", "&7Cường hóa trang bị Luyện Khí"), t -> nangCap(p));
            m.dat(43, Menu.o(Material.MILK_BUCKET, "&cTẩy Điểm Tiềm Năng",
                    "&7Hoàn lại &e" + daCong + " &7điểm đã cộng",
                    "&7Phí: " + pl.gia(giaTay, tienTay),
                    daCong > 0 ? "&eBấm để tẩy toàn bộ" : "&8Chưa có điểm nào để tẩy"), t -> {
                if (daCong <= 0) { T.gui(p, "&cChưa cộng điểm tiềm năng nào."); return; }
                if (!pl.truTien(p, n, giaTay, tienTay)) return;
                Arrays.fill(n.tiemNang, 0);
                n.diemTiemNang += daCong;
                pl.apDung(p, n);
                pl.kho.luu(n);
                T.gui(p, "&aĐã tẩy điểm tiềm năng, hoàn lại &e" + daCong + " &ađiểm!");
                tuVi(p, p);
            });
            m.dat(46, Menu.o(Material.BEACON, "&bChủ Thành (/spam)", "&7Tới gặp 7 NPC trao đổi"), t -> { p.closeInventory(); pl.khongGian.denChuThanh(p); });
            m.dat(48, Menu.o(Material.GOLD_INGOT, "&eVí Linh Thạch (/linhthach)", "&7Gửi/rút & đổi tiền"), t -> viLinhThach(p));
            m.dat(49, Menu.o(Material.NETHER_STAR, "&b&l← Về /menu"), t -> menuTong(p));
            m.dat(50, Menu.o(Material.BOOK, "&aHướng Dẫn (/hd)"), t -> huongDan(p, 0));
            m.dat(52, Menu.o(Material.ENDER_EYE, "&5Chợ Đen (/choden)", "&7Đổi sau &e" + pl.choDen.conPhut() + " phút"), t -> choDen(p));
        }
        vien(m, 6);
        if (pl.menuEditor != null) pl.menuEditor.apDung("tuvi", m, xem);
        xem.openInventory(m.getInventory());
    }
    private static String co(boolean b) { return b ? "&asẵn sàng" : "&8chưa dùng"; }

    // ==================== /NANGCAP (PHÙ PHÉP NÂNG CẤP TRANG BỊ) ====================
    void nangCap(Player p) {
        ItemStack tay = p.getInventory().getItemInMainHand();
        TrangBi.Loai loai = TrangBi.loai(tay);
        int soPhu = pl.demVatPham(p, VatPham.PHU_NANG_CAP);
        int soBaoHo = pl.demVatPham(p, VatPham.PHU_BAO_HO);
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;

        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("nangcap", "&8Lò Cường Hóa Luyện Khí (/nangcap)") : "&8Lò Cường Hóa Luyện Khí (/nangcap)", 4);
        if (loai == null) {
            m.dat(13, Menu.o(Material.BARRIER, "&cChưa cầm trang bị Luyện Khí!",
                    "&7Hãy cầm &eKiếm Gỗ &7hoặc &eGiáp Da Luyện Khí",
                    "&7trên tay chính rồi mở lại &f/nangcap&7.",
                    "&7Chưa có? Tới &6NPC Luyện Khí Sư &7(&f/spam&7)!"));
        } else {
            TrangBi.Pham pham = TrangBi.pham(tay);
            int cap = TrangBi.cap(tay);
            int canPhu = Math.max(1, 1 + cap / 3);
            long canLt = Math.round(pl.getConfig().getLong("nang-cap.gia-lt-goc", 10) * Math.pow(1.45, cap) * pham.heSo);
            double tiLe = Math.max(15.0, pl.getConfig().getDouble("nang-cap.ti-le-goc", 95.0) - cap * pl.getConfig().getDouble("nang-cap.giam-moi-cap", 7.5));

            m.dat(11, tay.clone(), null);
            m.dat(13, Menu.o(Material.ANVIL, "&e&lThông Tin Cường Hóa",
                    "&7Hiện tại: &e+" + cap + " &8→ &a+" + Math.min(TrangBi.CAP_MAX, cap + 1),
                    "&7Tỉ lệ thành công: &e" + T.so(tiLe) + "%",
                    "&7Cần: &e" + canPhu + " Phù Nâng Cấp &7(có &f" + soPhu + "&7)",
                    "&7Cần: &b" + T.so(canLt) + " hạ phẩm LT &7(ví &f" + T.so(n.vi) + "&7)",
                    "&7Phù Bảo Hộ: " + (soBaoHo > 0 ? "&aCó " + soBaoHo + " (tự bảo vệ nếu xịt)" : "&cKhông có (có thể rớt 1 cấp nếu >= +4)")), null);

            if (cap >= TrangBi.CAP_MAX) {
                m.dat(15, Menu.o(Material.NETHER_STAR, "&6&lĐÃ VIÊN MÃN (+10)", "&7Trang bị đã đạt giới hạn tối đa!"));
            } else {
                m.dat(15, Menu.o(Material.ENCHANTED_BOOK, "&a&lBẤM ĐỂ CƯỜNG HÓA",
                        "&7Tiêu hao: &e" + canPhu + " Phù &7+ &b" + T.so(canLt) + " LT",
                        "&7Tỉ lệ: &e" + T.so(tiLe) + "%"), t -> {
                    ItemStack hienTai = p.getInventory().getItemInMainHand();
                    if (TrangBi.loai(hienTai) != loai || TrangBi.cap(hienTai) != cap) {
                        T.gui(p, "&cTrang bị trên tay đã thay đổi!"); nangCap(p); return;
                    }
                    if (pl.demVatPham(p, VatPham.PHU_NANG_CAP) < canPhu) {
                        T.gui(p, "&cThiếu Phù Nâng Cấp! Cần &e" + canPhu + "&c."); return;
                    }
                    if (!pl.truTien(p, n, canLt, "LINH_THACH")) return;
                    pl.truVatPham(p, VatPham.PHU_NANG_CAP, canPhu);
                    if (Math.random() * 100 < tiLe) {
                        int capMoi = cap + 1;
                        TrangBi.capNhatMeta(hienTai, loai, pham, capMoi);
                        p.getInventory().setItemInMainHand(hienTai);
                        HieuUng.nangCapThanh(p, capMoi);
                        T.gui(p, "&a✦ Cường hóa thành công! " + pham.mau + loai.ten + " &e+" + capMoi + "&a!");
                        if (capMoi >= 7) {
                            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6&l✦ " + p.getName() + " &eđã cường hóa thành công " + pham.mau + loai.ten + " +" + capMoi + "&e!"));
                        }
                        if (capMoi >= 3 && n.moDanhHieu.add(DanhHieu.KIEM_TU.name())) {
                            T.gui(p, "&e✦ Mở khóa danh hiệu &f[Kiếm Tu]&e! Xem tại &f/danhhieu");
                        }
                    } else {
                        boolean baoHo = pl.demVatPham(p, VatPham.PHU_BAO_HO) > 0 && cap >= 4;
                        if (baoHo) {
                            pl.truVatPham(p, VatPham.PHU_BAO_HO, 1);
                            HieuUng.nangCapHong(p);
                            T.gui(p, "&c✘ Cường hóa thất bại! &bPhù Bảo Hộ &7đã giữ nguyên cấp &e+" + cap + "&7.");
                        } else if (cap >= 4) {
                            int capMoi = cap - 1;
                            TrangBi.capNhatMeta(hienTai, loai, pham, capMoi);
                            p.getInventory().setItemInMainHand(hienTai);
                            HieuUng.nangCapHong(p);
                            T.gui(p, "&c✘ Cường hóa thất bại! Trang bị rớt xuống &e+" + capMoi + "&c.");
                        } else {
                            HieuUng.nangCapHong(p);
                            T.gui(p, "&c✘ Cường hóa thất bại! Giữ nguyên cấp &e+" + cap + "&c.");
                        }
                    }
                    pl.apDung(p, n);
                    pl.kho.luu(n);
                    nangCap(p);
                });
            }
        }
        m.dat(29, Menu.o(Material.WOODEN_SWORD, "&6← NPC Luyện Khí Sư"), t -> npcLuyenKhi(p));
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        m.dat(33, Menu.o(Material.CHEST, "&eVật Liệu Đang Có",
                "&7Phù Nâng Cấp: &e" + soPhu,
                "&7Phù Bảo Hộ: &b" + soBaoHo,
                "&7Linh Thạch ví: &b" + T.so(n.vi)));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("nangcap", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== NPC LUYỆN KHÍ SƯ (TRAO ĐỔI TRANG BỊ SIÊU BUFF) ====================
    void npcLuyenKhi(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("luyenkhi", "&6&lLuyện Khí Sư - Trao Đổi Trang Bị") : "&6&lLuyện Khí Sư - Trao Đổi Trang Bị", 6);

        // Hàng 1: Kiếm Gỗ Luyện Khí (4 phẩm cấp)
        themGoi(m, p, n, 10, TrangBi.Loai.KIEM_GO, TrangBi.Pham.HA, 20, VatPham.MOC_LINH, 3, VatPham.TINH_THIET, 2);
        themGoi(m, p, n, 12, TrangBi.Loai.KIEM_GO, TrangBi.Pham.TRUNG, 80, VatPham.MOC_LINH, 6, VatPham.YEU_DAN_SO, 5);
        themGoi(m, p, n, 14, TrangBi.Loai.KIEM_GO, TrangBi.Pham.THUONG, 250, VatPham.HUYEN_NGOC, 4, VatPham.YEU_DAN_SO, 10);
        themGoi(m, p, n, 16, TrangBi.Loai.KIEM_GO, TrangBi.Pham.CUC, 800, VatPham.HON_THACH, 3, VatPham.HUYEN_NGOC, 8);

        // Hàng 2: Bộ Giáp Da Hạ Phẩm
        themGoi(m, p, n, 19, TrangBi.Loai.MU_DA, TrangBi.Pham.HA, 15, VatPham.LINH_BI, 4, VatPham.YEU_DAN_SO, 2);
        themGoi(m, p, n, 20, TrangBi.Loai.AO_DA, TrangBi.Pham.HA, 25, VatPham.LINH_BI, 6, VatPham.YEU_DAN_SO, 3);
        themGoi(m, p, n, 21, TrangBi.Loai.QUAN_DA, TrangBi.Pham.HA, 20, VatPham.LINH_BI, 5, VatPham.YEU_DAN_SO, 2);
        themGoi(m, p, n, 22, TrangBi.Loai.GIAY_DA, TrangBi.Pham.HA, 15, VatPham.LINH_BI, 4, VatPham.YEU_DAN_SO, 2);

        // Bộ Giáp Da Trung Phẩm
        themGoi(m, p, n, 24, TrangBi.Loai.AO_DA, TrangBi.Pham.TRUNG, 100, VatPham.LINH_BI, 10, VatPham.TINH_THIET, 6);
        themGoi(m, p, n, 25, TrangBi.Loai.MU_DA, TrangBi.Pham.TRUNG, 60, VatPham.LINH_BI, 6, VatPham.TINH_THIET, 4);
        themGoi(m, p, n, 33, TrangBi.Loai.QUAN_DA, TrangBi.Pham.TRUNG, 80, VatPham.LINH_BI, 8, VatPham.TINH_THIET, 5);
        themGoi(m, p, n, 34, TrangBi.Loai.GIAY_DA, TrangBi.Pham.TRUNG, 60, VatPham.LINH_BI, 6, VatPham.TINH_THIET, 4);

        // Hàng 3: Mua Phù Nâng Cấp & Phù Bảo Hộ
        themPhu(m, p, n, 28, VatPham.PHU_NANG_CAP, 15, VatPham.YEU_DAN_SO, 3);
        themPhu(m, p, n, 30, VatPham.PHU_BAO_HO, 60, VatPham.HUYEN_NGOC, 2);

        // Đổi đồ Thượng Phẩm / Cực Phẩm (mở nhanh)
        themGoi(m, p, n, 37, TrangBi.Loai.AO_DA, TrangBi.Pham.THUONG, 300, VatPham.HUYEN_NGOC, 5, VatPham.LINH_BI, 16);
        themGoi(m, p, n, 38, TrangBi.Loai.AO_DA, TrangBi.Pham.CUC, 900, VatPham.HON_THACH, 4, VatPham.HUYEN_NGOC, 10);

        m.dat(40, Menu.o(Material.ANVIL, "&e&lMở Lò Cường Hóa (/nangcap)", "&7Dùng Phù Nâng Cấp để cộng +1 → +10"), t -> nangCap(p));
        m.dat(49, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 6);
        if (pl.menuEditor != null) pl.menuEditor.apDung("luyenkhi", m, p);
        p.openInventory(m.getInventory());
    }

    private void themGoi(Menu m, Player p, NguoiChoi n, int slot, TrangBi.Loai loai, TrangBi.Pham pham,
                         long giaLt, VatPham vl1, int sl1, VatPham vl2, int sl2) {
        ItemStack icon = TrangBi.tao(loai, pham, 0);
        int co1 = pl.demVatPham(p, vl1), co2 = pl.demVatPham(p, vl2);
        boolean du = n.vi >= giaLt && co1 >= sl1 && co2 >= sl2;
        m.dat(slot, Menu.themDong(icon, "",
                "&6Chi phí trao đổi:",
                "&7• &b" + T.so(giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                "&7• " + vl1.ten + " &fx" + sl1 + " &8(có: " + co1 + ")",
                "&7• " + vl2.ten + " &fx" + sl2 + " &8(có: " + co2 + ")",
                du ? "&a✔ Bấm để trao đổi ngay!" : "&c✘ Chưa đủ linh thạch / vật liệu"), t -> {
            if (pl.demVatPham(p, vl1) < sl1 || pl.demVatPham(p, vl2) < sl2) {
                T.gui(p, "&cThiếu vật liệu! Hãy săn quái để nhặt thêm."); return;
            }
            if (!pl.truTien(p, n, giaLt, "LINH_THACH")) return;
            pl.truVatPham(p, vl1, sl1);
            pl.truVatPham(p, vl2, sl2);
            pl.cho(p, TrangBi.tao(loai, pham, 0));
            pl.kho.luu(n);
            HieuUng.nangCapThanh(p, pham.ordinal() + 1);
            T.gui(p, "&a✦ Trao đổi thành công: " + pham.mau + loai.ten + "&a!");
            npcLuyenKhi(p);
        });
    }

    private void themPhu(Menu m, Player p, NguoiChoi n, int slot, VatPham phu, long giaLt, VatPham vl, int slVl) {
        ItemStack icon = phu.tao(1);
        int co = pl.demVatPham(p, vl);
        boolean du = n.vi >= giaLt && co >= slVl;
        m.dat(slot, Menu.themDong(icon, "",
                "&6Chi phí:",
                "&7• &b" + T.so(giaLt) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                "&7• " + vl.ten + " &fx" + slVl + " &8(có: " + co + ")",
                du ? "&a✔ Bấm để đổi 1" : "&c✘ Chưa đủ nguyên liệu"), t -> {
            if (pl.demVatPham(p, vl) < slVl) { T.gui(p, "&cThiếu " + vl.ten + "&c!"); return; }
            if (!pl.truTien(p, n, giaLt, "LINH_THACH")) return;
            pl.truVatPham(p, vl, slVl);
            pl.cho(p, phu.tao(1));
            pl.kho.luu(n);
            HieuUng.nangCapThanh(p, 2);
            T.gui(p, "&aĐã đổi 1 " + phu.ten + "&a!");
            npcLuyenKhi(p);
        });
    }

    // ==================== /DIEMDANH ====================
    void diemDanh(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        long homNay = LocalDate.now().toEpochDay();
        boolean daNhan = n.ngayDiemDanh == homNay;
        int chuoi = daNhan ? n.chuoiDiemDanh : (n.ngayDiemDanh == homNay - 1 ? n.chuoiDiemDanh + 1 : 1);
        if (chuoi > 7) chuoi = 1;
        final int chuoiF = chuoi;

        int thuongPhu = chuoiF >= 5 ? 2 : 1;

        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("diemdanh", "&8Điểm Danh Hằng Ngày") : "&8Điểm Danh Hằng Ngày", 4);
        m.dat(13, Menu.o(daNhan ? Material.MINECART : Material.CHEST_MINECART,
                daNhan ? "&a✔ Hôm nay đã điểm danh!" : "&e&lBấm Nhận Quà Ngày " + chuoiF + "/7",
                "&7Phần thưởng:",
                "&7• &e+" + thuongPhu + " Phù Nâng Cấp",
                chuoiF == 7 ? "&6• +1 Phù Bảo Hộ (Thưởng ngày 7!)" : "&7• Ngày 7 tặng thêm &bPhù Bảo Hộ",
                "",
                daNhan ? "&8Quay lại vào ngày mai" : "&eBấm để nhận ngay!"),
                daNhan ? null : t -> {
                    n.ngayDiemDanh = homNay;
                    n.chuoiDiemDanh = chuoiF;
                    pl.cho(p, VatPham.PHU_NANG_CAP.tao(thuongPhu));
                    if (chuoiF == 7) pl.cho(p, VatPham.PHU_BAO_HO.tao(1));
                    pl.kho.luu(n);
                    HieuUng.dotPha(p);
                    T.gui(p, "&a✦ Điểm danh ngày " + chuoiF + "/7! Nhận &e+" + thuongPhu + " Phù Nâng Cấp&a!");
                    diemDanh(p);
                });
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("diemdanh", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /BXH ====================
    void bxh(Player p) {
        List<Map.Entry<String, NguoiChoi>> ds = new ArrayList<>();
        for (Player on : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = pl.kho.lay(on.getUniqueId());
            if (n != null) ds.add(Map.entry(on.getName(), n));
        }
        ds.sort((a, b) -> {
            int c = Integer.compare(b.getValue().canhGioi, a.getValue().canhGioi);
            if (c != 0) return c;
            int t = Integer.compare(b.getValue().tang, a.getValue().tang);
            if (t != 0) return t;
            return Double.compare(b.getValue().tuVi, a.getValue().tuVi);
        });
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("bxh", "&6&lBảng Xếp Hạng Tu Vi (Online)") : "&6&lBảng Xếp Hạng Tu Vi (Online)", 4);
        int slot = 10;
        for (int i = 0; i < Math.min(ds.size(), 14); i++) {
            while (slot % 9 == 0 || slot % 9 == 8) slot++;
            var e = ds.get(i);
            NguoiChoi n = e.getValue();
            m.dat(slot++, Menu.o(i == 0 ? Material.GOLDEN_HELMET : (i == 1 ? Material.IRON_HELMET : Material.PAPER),
                    "&e#" + (i + 1) + " &f" + e.getKey(),
                    "&7Danh hiệu: " + n.layDanhHieu().tag,
                    "&7Cảnh giới: " + pl.luat.tag(n), "&7Phe: " + PhePhai.cua(n).nhan(),
                    "&7Tu vi: &b" + T.so(n.tuVi),
                    "&7Linh thạch ví: &b" + T.so(n.vi)));
        }
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("bxh", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /KHONGGIAN ====================
    void khongGianMenu(Player p) {
        if (pl.menuEditor != null) { pl.menuEditor.moMenuTuyBien(p, "khonggian"); return; }
        Menu m = new Menu("&5&lTriều Không Gian - Dịch Chuyển", 4);
        m.dat(11, Menu.o(Material.BEACON, "&b&lChủ Thành (/spam)",
                "&7Quảng trường an toàn trên tiên đảo",
                "&7Có 7 NPC trao đổi & cường hóa"), t -> { p.closeInventory(); pl.khongGian.denChuThanh(p); });
        m.dat(13, Menu.o(Material.GRASS_BLOCK, "&a&lTrở Về Nhân Gian",
                "&7Dịch chuyển về điểm Spawn thế giới chính"), t -> { p.closeInventory(); pl.khongGian.veTheGioi(p); });
        m.dat(15, Menu.o(Material.BOOK, "&e&lHướng Dẫn (/hd)",
                "&7Xem cẩm nang tân thủ chi tiết"), t -> huongDan(p, 0));
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 4);
        p.openInventory(m.getInventory());
    }

    // ==================== CÁC MENU GỐC (GIỮ NGUYÊN & LIÊN KẾT /MENU) ====================
    void nghe(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("nghe", "&8Kỹ nghệ: " + n.tongNghe() + "/" + pl.luat.mocDaiThanh() + " cấp") : "&8Kỹ nghệ: " + n.tongNghe() + "/" + pl.luat.mocDaiThanh() + " cấp", 4);
        int[] o = {10, 11, 12, 13, 14, 19, 20, 21, 22, 23};
        for (KyNghe k : KyNghe.values()) {
            int i = k.ordinal();
            m.dat(o[i], Menu.o(k.icon, "&a" + k.ten + " &7- cấp &f" + n.ngheCap[i], "&7" + k.moTa, "&7Kinh nghiệm: &b" + n.ngheXp[i] + "/" + pl.luat.xpNghe(n.ngheCap[i])), null);
        }
        m.dat(16, Menu.o(Material.PAPER, "&eNhiệm vụ: Phàm Nhân Đại Thành", "&7Tổng &f" + n.tongNghe() + "/" + pl.luat.mocDaiThanh() + " cấp", n.daiThanh ? "&aĐã hoàn thành" : "&7Thưởng: Quyển Trục Trắc Linh"), null);
        m.dat(30, Menu.o(Material.ARROW, "&7← Về Tu Vi"), t -> tuVi(p, p));
        m.dat(32, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("nghe", m, p);
        p.openInventory(m.getInventory());
    }

    void kyNang(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        String tienNang = pl.getConfig().getString("ky-nang.tien-nang", "LINH_THACH");
        long heSo = Math.max(1, pl.getConfig().getLong("ky-nang.he-so-gia", 1));
        double maxLl = pl.luat.chiSoTong(p, n).linhLuc();
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("kynang", "&b&l✦ GÁN PHÁP THUẬT (1-4) · &e" + n.diemKyNang + " ĐIỂM &b&l✦") : "&b&l✦ GÁN PHÁP THUẬT (1-4) · &e" + n.diemKyNang + " ĐIỂM &b&l✦", 6);

        // Danh sách sách đã học (cột 1..6, hàng 1..4 — tối đa 24 pháp thuật)
        List<KyNang> tatCa = new ArrayList<>(n.kyNang.keySet());
        int[] oSach = {10, 11, 12, 13, 14, 15, 19, 20, 21, 22, 23, 24, 28, 29, 30, 31, 32, 33, 37, 38, 39, 40, 41, 42};
        int soTrang = Math.max(1, (tatCa.size() + oSach.length - 1) / oSach.length);
        n.trangKyNang = Math.floorMod(n.trangKyNang, soTrang);
        List<KyNang> daHoc = tatCa.subList(Math.min(tatCa.size(), n.trangKyNang * oSach.length), Math.min(tatCa.size(), (n.trangKyNang + 1) * oSach.length));
        if (daHoc.isEmpty()) {
            m.dat(21, Menu.o(Material.BOOK, "&cChưa học Pháp Thuật nào!",
                    "&7Mua Sách Bí Tịch tại &dTàng Kinh Các (/tangkinh)",
                    "&7hoặc hoàn thành &eNhiệm Vụ Chính Tuyến (/nhiemvu)&7."));
        } else {
            for (int i = 0; i < daHoc.size() && i < oSach.length; i++) {
                KyNang k = daHoc.get(i);
                int cap = n.kyNang.get(k);
                boolean dangChon = n.dangChonGanKyNang == k;
                double uyLuc = KyNang.nhan(cap) * pl.luat.chiSo(n).kyNang();
                double ton = k.tieuHao(cap, n.canhGioi, n.tang, maxLl, pl.getConfig());
                boolean bat = pl.thiTrien.dangBatCongTac(p, k);
                List<String> d = new ArrayList<>();
                d.add("&7" + k.moTa);
                if (k.bo != null) d.add("&7Đặc quyền: " + k.bo.mau + k.bo.ten + (k.bo.co(n) ? "" : " &c(không còn tu)"));
                d.add("&7Phân loại: " + k.tenPhanLoai() + (k.laCongTac() ? (bat ? " &a● ĐANG BẬT" : " &7○ Đang tắt") : ""));
                d.add("&7Cấp: &e" + cap + "/" + KyNang.MAX + (cap >= KyNang.MAX ? " &6(VIÊN MÃN)" : ""));
                d.add("&7Uy lực: &dx" + T.heSo(uyLuc) + " &7| LL: " + Luat.chuLl(ton, maxLl));
                d.add("&7Hồi chiêu: &f" + T.so(k.hoiChieu(cap)) + "s");
                if (cap < KyNang.MAX) {
                    long gia = KyNang.giaNang(cap) * heSo;
                    d.add("&7Nâng cấp: &f1 điểm + " + pl.gia(gia, tienNang));
                }
                d.add("");
                d.add(dangChon ? "&a✔ ĐANG CHỌN → Hãy bấm vào Ô 1-4 ở cột phải!" : "&eChuột trái: chọn sách để trang bị");
                if (cap < KyNang.MAX) d.add("&eChuột phải: nâng cấp chiêu thức");
                ItemStack icon = Menu.o(k.bo == null ? Material.ENCHANTED_BOOK : k.icon, (dangChon ? "&a&l✔ " : k.bo == null ? "&b&l" : k.bo.mau + "&l") + k.ten, d.toArray(String[]::new));
                m.dat(oSach[i], icon, t -> {
                    if (t.isRightClick()) {
                        nang(p, n, k, tienNang, heSo);
                    } else {
                        n.dangChonGanKyNang = (n.dangChonGanKyNang == k) ? null : k;
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 1.4f);
                    }
                    kyNang(p);
                });
            }
        }

        // Cột trang bị Ô 1..4 (cột 7: slots 16, 25, 34, 43)
        int[] oTrangBi = {16, 25, 34, 43};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            KyNang cur = n.oKyNang[i];
            boolean chon = n.dangChonGanKyNang != null;
            if (cur == null) {
                m.dat(oTrangBi[i], Menu.o(chon ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                        "&e&lÔ [" + (i + 1) + "] &8(Trống)",
                        "&7Phím dùng: &fNhấn F → bấm phím " + (i + 1),
                        "",
                        chon ? "&a» Bấm để gán &b" + n.dangChonGanKyNang.ten + " &avào ô này!" : "&7Chọn 1 quyển sách bên trái rồi bấm vào đây"), t -> {
                    if (n.dangChonGanKyNang != null) {
                        KyNang k = n.dangChonGanKyNang;
                        // Bỏ trùng nếu đang gắn ở ô khác
                        for (int j = 0; j < n.oKyNang.length; j++) if (n.oKyNang[j] == k) n.oKyNang[j] = null;
                        n.oKyNang[idx] = k;
                        n.dangChonGanKyNang = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.2f);
                        T.gui(p, "&aĐã trang bị &b" + k.ten + " &avào &eÔ [" + (idx + 1) + "]&a! (Nhấn &fF &a→ &f" + (idx + 1) + "&a)");
                        kyNang(p);
                    }
                });
            } else {
                int cap = n.kyNang.getOrDefault(cur, 1);
                m.dat(oTrangBi[i], Menu.o(cur.icon,
                        "&e&lÔ [" + (i + 1) + "]: &b" + cur.ten + " &7(Cấp " + cap + ")",
                        "&7Phím dùng: &fNhấn F → bấm phím " + (i + 1),
                        "&7Hồi chiêu: &f" + T.so(cur.hoiChieu(cap)) + "s",
                        "",
                        chon ? "&aChuột trái: thay bằng &b" + n.dangChonGanKyNang.ten : "&7Chuột trái: chọn sách khác để thay",
                        "&cChuột phải: gỡ khỏi ô này"), t -> {
                    if (t.isRightClick()) {
                        n.oKyNang[idx] = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 0.8f);
                        kyNang(p);
                    } else if (n.dangChonGanKyNang != null) {
                        KyNang k = n.dangChonGanKyNang;
                        for (int j = 0; j < n.oKyNang.length; j++) if (n.oKyNang[j] == k) n.oKyNang[j] = null;
                        n.oKyNang[idx] = k;
                        n.dangChonGanKyNang = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.2f);
                        T.gui(p, "&aĐã trang bị &b" + k.ten + " &avào &eÔ [" + (idx + 1) + "]&a!");
                        kyNang(p);
                    }
                });
            }
        }

        m.dat(4, Menu.o(Material.PAPER, "&b&lHướng Dẫn Chế Độ Skill",
                "&71. Mua Bí Tịch tại &d/tangkinh &7hoặc làm &eChính Tuyến",
                "&72. Chuột phải sách để học",
                "&73. Bấm sách bên trái → bấm &eÔ 1-4 &7bên phải",
                "&74. Trong game nhấn &e&lF &7vào Chế Độ Skill",
                "&7   → Bấm phím &e1-4 &7tung Pháp Thuật, &d5-9 &7chiêu pháp bảo, &dShift + 5-9 &7Thần Thông!"));
        m.dat(45, Menu.o(Material.NETHER_STAR, "&d&lThần Thông (Z/X/C/V/B)"), t -> thanThong(p));
        m.dat(46, Menu.o(Material.TOTEM_OF_UNDYING, "&6&lBị Động (/noitai)"), t -> noiTai(p));
        m.dat(47, Menu.o(Material.KNOWLEDGE_BOOK, "&e&lCông Pháp (/congphap)", "&7Tiến độ ngộ đạo và chiêu đặc quyền"), t -> congPhap(p, null));
        m.dat(48, Menu.o(Material.BOOKSHELF, "&dMua Bí Tịch (/tangkinh)"), t -> shopBiTich(p, BiTich.Loai.KYNANG));
        if (soTrang > 1) m.dat(52, Menu.o(Material.ARROW, "&eTrang " + (n.trangKyNang + 1) + "/" + soTrang, "&7Trái: trang sau · Phải: trang trước"), t -> { n.trangKyNang += t.isRightClick() ? -1 : 1; kyNang(p); });
        vi(p, m, 49);
        m.dat(51, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 6);
        if (pl.menuEditor != null) pl.menuEditor.apDung("kynang", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /THANTHONG (GÁN Ô Z / X / C / V / B) ====================
    void thanThong(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("thanthong", "&d&l✦ GÁN THẦN THÔNG (Z/X/C/V/B) · &e" + n.diemKyNang + "Đ &d&l✦") : "&d&l✦ GÁN THẦN THÔNG (Z/X/C/V/B) · &e" + n.diemKyNang + "Đ &d&l✦", 6);

        ItemStack vach = Menu.o(Material.MAGENTA_STAINED_GLASS_PANE, "&d| &7Cột Trang Bị Z/X/C/V/B →");
        for (int r = 0; r <= 4; r++) m.dat(r * 9 + 6, vach, null);

        List<ThanThong> daHoc = new ArrayList<>(n.thanThong.keySet());
        int[] oSach = {10, 11, 12, 13, 14, 19, 20, 21, 22, 23, 28, 29, 30, 31, 32, 37, 38, 39, 40, 41};
        if (daHoc.isEmpty()) {
            m.dat(21, Menu.o(Material.BOOK, "&cChưa học Thần Thông nào!",
                    "&7Mua Sách Thần Thông tại &dTàng Kinh Các (/tangkinh)",
                    "&7hoặc hoàn thành &eNhiệm Vụ Chính Tuyến (/nhiemvu)&7."));
        } else {
            for (int i = 0; i < daHoc.size() && i < oSach.length; i++) {
                ThanThong tt = daHoc.get(i);
                int cap = n.thanThong.get(tt);
                boolean dangChon = n.dangChonGanThanThong == tt;
                boolean bat = tt.dangBat(pl, p.getUniqueId());
                List<String> d = new ArrayList<>();
                d.add("&7" + tt.moTa);
                d.add("&7Phân loại: " + tt.tenPhanLoai() + (tt.laCongTac() ? (bat ? " &a● ĐANG BẬT" : " &7○ Đang tắt") : ""));
                d.add("&7Cấp: &e" + cap + "/" + ThanThong.MAX + (cap >= ThanThong.MAX ? " &6(VIÊN MÃN)" : ""));
                d.add("&7Uy lực: &dx" + T.heSo(ThanThong.nhan(cap) * pl.luat.chiSo(n).kyNang()));
                d.add("&7Linh lực: " + Luat.chuLl(tt.tinhTieuHao(cap, n.canhGioi, n.tang, pl.luat.chiSoTong(p, n).linhLuc()), pl.luat.chiSoTong(p, n).linhLuc()) + " &7| Hồi chiêu: &f" + T.so(tt.hoiChieu(cap)) + "s");
                if (cap < ThanThong.MAX) d.add("&7Nâng cấp: &f1 điểm + &b" + ThanThong.giaNang(cap) + " LT");
                d.add("");
                d.add(dangChon ? "&a✔ ĐANG CHỌN → Hãy bấm vào Ô Z/X/C/V/B bên phải!" : "&eChuột trái: chọn sách để trang bị");
                if (cap < ThanThong.MAX) d.add("&eChuột phải: nâng cấp thần thông");
                m.dat(oSach[i], Menu.o(Material.ENCHANTED_BOOK, (dangChon ? "&a&l✔ " : "&d&l") + tt.ten, d.toArray(String[]::new)), t -> {
                    if (t.isRightClick()) {
                        int c = n.thanThong.get(tt);
                        if (c >= ThanThong.MAX) { T.gui(p, "&cThần thông đã viên mãn."); return; }
                        if (n.diemKyNang < 1) { T.gui(p, "&cHết điểm kỹ năng."); return; }
                        if (!pl.truTien(p, n, ThanThong.giaNang(c), "LINH_THACH")) return;
                        n.diemKyNang--; n.thanThong.put(tt, c + 1);
                        pl.kho.luu(n); HieuUng.nangCapThanh(p, c);
                        T.gui(p, "&d✦ Thần thông " + tt.ten + " lên cấp " + (c + 1) + "!");
                    } else {
                        n.dangChonGanThanThong = (n.dangChonGanThanThong == tt) ? null : tt;
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 1.4f);
                    }
                    thanThong(p);
                });
            }
        }

        // Cột trang bị 5 ô Z, X, C, V, B (cột 7: slots 7, 16, 25, 34, 43)
        int[] oTrangBi = {7, 16, 25, 34, 43};
        for (int i = 0; i < ThanThong.SO_O; i++) {
            final int idx = i;
            String phim = ThanThong.PHIM[i];
            int phimVanilla = 5 + i;
            ThanThong cur = n.oThanThong[i];
            boolean chon = n.dangChonGanThanThong != null;
            if (cur == null) {
                m.dat(oTrangBi[i], Menu.o(chon ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                        "&d&lÔ [" + phim + "] &8(Trống)",
                        "&7Mod phím tắt: &e" + phim + " &8(/thanthong cast " + phim.toLowerCase(Locale.ROOT) + ")",
                        "&7Vanilla: &fNhấn F → bấm phím " + phimVanilla,
                        "",
                        chon ? "&a» Bấm để gán &d" + n.dangChonGanThanThong.ten + " &avào ô [" + phim + "]!" : "&7Chọn 1 sách bên trái rồi bấm vào đây"), t -> {
                    if (n.dangChonGanThanThong != null) {
                        ThanThong tt = n.dangChonGanThanThong;
                        for (int j = 0; j < n.oThanThong.length; j++) if (n.oThanThong[j] == tt) n.oThanThong[j] = null;
                        n.oThanThong[idx] = tt;
                        n.dangChonGanThanThong = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.3f);
                        T.gui(p, "&aĐã trang bị thần thông &d" + tt.ten + " &avào &eÔ [" + phim + "]&a!");
                        thanThong(p);
                    }
                });
            } else {
                int cap = n.thanThong.getOrDefault(cur, 1);
                m.dat(oTrangBi[i], Menu.o(cur.icon,
                        "&d&lÔ [" + phim + "]: &f" + cur.ten + " &7(Cấp " + cap + ")",
                        "&7Mod phím tắt: &e" + phim + " &8(/thanthong cast " + phim.toLowerCase(Locale.ROOT) + ")",
                        "&7Vanilla: &fNhấn F → bấm phím " + phimVanilla,
                        "&7Hồi chiêu: &f" + T.so(cur.hoiChieu(cap)) + "s",
                        "",
                        chon ? "&aChuột trái: thay bằng &d" + n.dangChonGanThanThong.ten : "&7Chuột trái: chọn sách khác để thay",
                        "&cChuột phải: gỡ khỏi ô này"), t -> {
                    if (t.isRightClick()) {
                        n.oThanThong[idx] = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 0.8f);
                        thanThong(p);
                    } else if (n.dangChonGanThanThong != null) {
                        ThanThong tt = n.dangChonGanThanThong;
                        for (int j = 0; j < n.oThanThong.length; j++) if (n.oThanThong[j] == tt) n.oThanThong[j] = null;
                        n.oThanThong[idx] = tt;
                        n.dangChonGanThanThong = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.3f);
                        T.gui(p, "&aĐã trang bị thần thông &d" + tt.ten + " &avào &eÔ [" + phim + "]&a!");
                        thanThong(p);
                    }
                });
            }
        }

        m.dat(4, Menu.o(Material.PAPER, "&d&lCách Dùng Thần Thông (Z/X/C/V/B)",
                "&7• Vanilla không mod: nhấn &eF &7rồi bấm phím &e5/6/7/8/9",
                "&7• Dùng client keybind/macro: gán phím &eZ/X/C/V/B",
                "&7  chạy lệnh &f/thanthong cast z|x|c|v|b"));
        m.dat(45, Menu.o(Material.BLAZE_POWDER, "&b&lPháp Thuật (1-4)"), t -> kyNang(p));
        m.dat(46, Menu.o(Material.TOTEM_OF_UNDYING, "&6&lBị Động (/noitai)"), t -> noiTai(p));
        m.dat(48, Menu.o(Material.BOOKSHELF, "&dMua Bí Tịch Thần Thông"), t -> shopBiTich(p, BiTich.Loai.THANTHONG));
        vi(p, m, 49);
        m.dat(51, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 6);
        if (pl.menuEditor != null) pl.menuEditor.apDung("thanthong", m, p);
        p.openInventory(m.getInventory());
    }

    private void nang(Player p, NguoiChoi n, KyNang k, String tienNang, long heSo) {
        int cap = n.kyNang.get(k);
        long gia = KyNang.giaNang(cap) * heSo;
        if (cap >= KyNang.MAX) { T.gui(p, "&cKỹ năng đã viên mãn."); return; }
        if (n.diemKyNang < 1) { T.gui(p, "&cHết điểm kỹ năng, lên tầng để có thêm."); return; }
        if (!pl.truTien(p, n, gia, tienNang)) return;
        n.diemKyNang--;
        n.kyNang.put(k, cap + 1);
        pl.kho.luu(n);
        HieuUng.nangCapThanh(p, cap);
        T.gui(p, "&a✦ " + k.ten + " lên cấp " + (cap + 1) + "! &7(Hồi chiêu &f" + T.so(k.hoiChieu(cap + 1)) + "s&7, Linh lực " + Luat.chuLl(k.tieuHao(cap + 1, n.canhGioi, pl.luat.chiSoTong(p, n).linhLuc(), pl.getConfig()), pl.luat.chiSoTong(p, n).linhLuc()) + "&7)");
    }

    // ==================== /NOITAI (BẬT/TẮT KỸ NĂNG BỊ ĐỘNG) ====================
    void noiTai(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("noitai", "&6&l✦ BẬT/TẮT BỊ ĐỘNG " + n.noiTaiDeo.size() + "/" + NoiTai.DEO_MAX + " · &e" + n.diemKyNang + "Đ &6&l✦") : "&6&l✦ BẬT/TẮT BỊ ĐỘNG " + n.noiTaiDeo.size() + "/" + NoiTai.DEO_MAX + " · &e" + n.diemKyNang + "Đ &6&l✦", 5);

        ItemStack vach = Menu.o(Material.ORANGE_STAINED_GLASS_PANE, "&6| &7Ô Đang Bật →");
        for (int r = 1; r <= 3; r++) m.dat(r * 9 + 6, vach, null);

        List<NoiTai> daHoc = new ArrayList<>(n.noiTai.keySet());
        int[] oSach = {10, 11, 12, 13, 14, 19, 20, 21, 22, 23, 28, 29, 30, 31, 32};
        if (daHoc.isEmpty()) {
            m.dat(21, Menu.o(Material.BOOK, "&cChưa học Kỹ Năng Bị Động nào!",
                    "&7Mua Tâm Pháp Bị Động tại &dTàng Kinh Các (/tangkinh)",
                    "&7hoặc hoàn thành &eNhiệm Vụ Chính Tuyến (/nhiemvu)&7."));
        } else {
            for (int i = 0; i < daHoc.size() && i < oSach.length; i++) {
                NoiTai k = daHoc.get(i);
                int cap = n.noiTai.get(k);
                boolean deo = n.noiTaiDeo.contains(k);
                boolean dangChon = n.dangChonGanNoiTai == k;
                m.dat(oSach[i], Menu.o(Material.ENCHANTED_BOOK,
                        (dangChon ? "&a&l✔ " : (deo ? "&e★ " : "&6&l")) + k.ten + " &7(" + cap + "/" + NoiTai.MAX + ")",
                        "&7" + k.moTa,
                        "&7Hiện tại: &f" + k.hieuQua(cap),
                        cap < NoiTai.MAX ? "&7Cấp sau: &a" + k.hieuQua(cap + 1) : "&6VIÊN MÃN",
                        cap < NoiTai.MAX ? "&7Nâng cấp: &f1 điểm + &b" + NoiTai.giaNang(cap) + " LT" : "",
                        "",
                        deo ? "&a● Trạng thái: ĐANG BẬT" : "&8○ Trạng thái: Đang tắt",
                        dangChon ? "&a✔ ĐANG CHỌN → Bấm ô bên phải để bật!" : "&eChuột trái: chọn sách để gắn/bật",
                        cap < NoiTai.MAX ? "&eChuột phải: nâng cấp" : ""), t -> {
                    if (t.isRightClick()) {
                        int c = n.noiTai.get(k);
                        if (c >= NoiTai.MAX) return;
                        if (n.diemKyNang < 1) { T.gui(p, "&cHết điểm kỹ năng, lên tầng để có thêm."); return; }
                        if (!pl.truTien(p, n, NoiTai.giaNang(c), "LINH_THACH")) return;
                        n.diemKyNang--; n.noiTai.put(k, c + 1); HieuUng.nangCapThanh(p, c); T.gui(p, "&a✦ " + k.ten + " lên cấp " + (c + 1) + "!");
                    } else {
                        n.dangChonGanNoiTai = (n.dangChonGanNoiTai == k) ? null : k;
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 1.4f);
                    }
                    pl.kho.luu(n); noiTai(p);
                });
            }
        }

        // Cột phải: 3 ô Bị Động đang bật (slots 16, 25, 34)
        List<NoiTai> deoList = new ArrayList<>(n.noiTaiDeo);
        int[] oDeo = {16, 25, 34};
        for (int i = 0; i < NoiTai.DEO_MAX; i++) {
            NoiTai cur = i < deoList.size() ? deoList.get(i) : null;
            boolean chon = n.dangChonGanNoiTai != null;
            if (cur == null) {
                m.dat(oDeo[i], Menu.o(chon ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                        "&6&lÔ Bị Động " + (i + 1) + " &8(Trống)",
                        chon ? "&a» Bấm để bật &6" + n.dangChonGanNoiTai.ten + "&a!" : "&7Chọn 1 sách bên trái rồi bấm vào đây"), t -> {
                    if (n.dangChonGanNoiTai != null) {
                        NoiTai k = n.dangChonGanNoiTai;
                        n.noiTaiDeo.add(k);
                        n.dangChonGanNoiTai = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.2f);
                        T.gui(p, "&aĐã bật bị động &6" + k.ten + "&a!");
                        noiTai(p);
                    }
                });
            } else {
                int cap = n.noiTai.getOrDefault(cur, 1);
                m.dat(oDeo[i], Menu.o(cur.icon,
                        "&a&l✔ Ô " + (i + 1) + ": &6" + cur.ten + " &7(" + cap + "/" + NoiTai.MAX + ")",
                        "&7" + cur.hieuQua(cap),
                        "",
                        chon ? "&aChuột trái: thay bằng &6" + n.dangChonGanNoiTai.ten : "&7Chọn sách khác bên trái để thay",
                        "&cChuột phải: tắt bị động này"), t -> {
                    if (t.isRightClick()) {
                        n.noiTaiDeo.remove(cur);
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "ui.button.click", 0.5f, 0.8f);
                        noiTai(p);
                    } else if (n.dangChonGanNoiTai != null) {
                        n.noiTaiDeo.remove(cur);
                        n.noiTaiDeo.add(n.dangChonGanNoiTai);
                        n.dangChonGanNoiTai = null;
                        pl.kho.luu(n);
                        p.playSound(p.getLocation(), "item.book.put", 0.8f, 1.2f);
                        noiTai(p);
                    }
                });
            }
        }

        m.dat(36, Menu.o(Material.BLAZE_POWDER, "&b&lPháp Thuật (1-4)"), t -> kyNang(p));
        m.dat(37, Menu.o(Material.NETHER_STAR, "&d&lThần Thông (Z/X/C/V/B)"), t -> thanThong(p));
        m.dat(39, Menu.o(Material.BOOKSHELF, "&dMua Tâm Pháp Bị Động"), t -> shopBiTich(p, BiTich.Loai.NOITAI));
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("noitai", m, p);
        p.openInventory(m.getInventory());
    }

    /** NPC Hộ Pháp: xác nhận trước, vì bấm nhầm có thể mất tu vi. */
    void dotPhaMenu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        boolean kiep = n.canhGioi >= 2;
        Menu m = new Menu("&8Hộ Pháp Đột Phá", 3);
        m.dat(11, Menu.o(Material.BOOK, "&eTình trạng", "&7Cảnh giới: " + pl.luat.tag(n),
                n.canhGioi == 0 ? "&7Kỹ nghệ: &f" + n.tongNghe() + "/" + pl.luat.mocDaiThanh() : "&7Tu vi: &b" + T.so(n.tuVi) + "/" + T.so(pl.luat.can(n)),
                n.canhGioi == 0 ? "&8Phàm nhân chưa thể đột phá" : pl.doKiep.laDietThe(n) ? "&4Diệt Thế Lôi Kiếp: &etrụ đủ " + pl.doKiep.dietThe.giayTong() + " giây là thành" : "&7Tỉ lệ: &e" + T.so(kiep ? pl.luat.tiLeDoKiep(n) : pl.luat.tiLeTrucCo(n)) + "%",
                "&7Trúc Cơ Đan: " + co(n.trucCoDan), kiep ? "&7Tị Lôi Đan: " + co(n.tiLoiDan) : "&7Hộ Mạch Đan: " + co(n.hoMachDan)));
        m.dat(15, Menu.o(kiep ? Material.LIGHTNING_ROD : Material.NETHER_STAR, kiep ? "&5&lĐộ Kiếp (/dokiep)" : "&b&lĐột Phá (/dotpha)", "&cThất bại sẽ tổn hao tu vi!", "&eBấm để bắt đầu"), t -> {
            p.closeInventory(); if (kiep) pl.doKiep.batDau(p, n); else pl.dotPha(p);
        });
        vien(m, 3);
        p.openInventory(m.getInventory());
    }

    void shop(Player p) {
        List<Map<?, ?>> ds = pl.getConfig().getMapList("shop");
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("tushop", "&8Cửa hàng tu tiên") : "&8Cửa hàng tu tiên", 5);
        int slot = 10;
        for (int i = 0; i < Math.min(ds.size(), 21); i++) {
            String vp = String.valueOf(ds.get(i).get("vat-pham"));
            String tien = String.valueOf(ds.get(i).get("tien"));
            long gia = ChoDen.so(ds.get(i), "gia", 1);
            var it = pl.taoHang(vp, 1); if (it == null) continue;
            boolean du = tien.equals("VAULT") ? (pl.tien.co() && pl.tien.du(p) >= gia) : (n != null && n.vi >= gia);
            while (slot % 9 == 0 || slot % 9 == 8) slot++;
            if (slot >= 35) break;
            m.dat(slot++, Menu.themDong(it, "",
                    "&7Giá: " + pl.gia(gia, tien),
                    du ? "&a✔ Đủ khả năng mua" : "&c✘ Chưa đủ " + (tien.equals("VAULT") ? pl.tien.ten() : "linh thạch"),
                    "&eChuột trái: mua 1 | Shift: mua 8"), t -> {
                int sl = t.isShiftClick() ? 8 : 1;
                if (pl.giaoDich(p, vp, sl, gia * sl, tien)) shop(p);
            });
        }
        m.dat(37, Menu.o(Material.GRASS_BLOCK, "&aShop Khối MC (/shop)", "&7Mua bán toàn bộ khối & tài nguyên"), t -> pl.shopKhoi.mo(p, 0, 0));
        m.dat(38, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vi(p, m, 40);
        m.dat(42, Menu.o(Material.ENDER_EYE, "&5Chợ Đen (/choden)", "&7Hàng hiếm đổi giá mỗi &e" + pl.choDen.conPhut() + " phút"), t -> choDen(p));
        if (p.hasPermission("tutien.admin")) {
            m.dat(43, Menu.o(Material.ANVIL, "&6&lSet Giá (OP)", "&eMở menu chỉnh giá đồ Tu Tiên & MC"), t -> pl.giaEditor.moChinh(p));
        }
        vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("tushop", m, p);
        p.openInventory(m.getInventory());
    }

    void choDen(Player p) {
        if (!pl.choDen.moCua(p)) { T.gui(p, "&8Chợ đen chỉ mở khi trời tối..."); return; }
        List<ChoDen.Hang> ds = pl.choDen.hang();
        long ky = pl.choDen.ky();
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("choden", "&0Chợ đen - đổi hàng sau " + pl.choDen.conPhut() + "p") : "&0Chợ đen - đổi hàng sau " + pl.choDen.conPhut() + "p", 4);
        for (int i = 0; i < Math.min(ds.size(), 21); i++) {
            ChoDen.Hang h = ds.get(i);
            int k = i;
            int con = pl.choDen.con(i);
            var it = pl.taoHang(h.vatPham(), 1); if (it == null) continue;
            long goc = Math.max(1, h.giaGoc());
            long pt = Math.round((h.gia() - goc) * 100.0 / goc);
            String badge = pt < 0 ? "&a▼ Rẻ hơn " + (-pt) + "% (HỜI)" : pt > 0 ? "&c▲ Cao hơn " + pt + "%" : "&e● Giá gốc";
            boolean du = h.tien().equals("VAULT") ? (pl.tien.co() && pl.tien.du(p) >= h.gia()) : (n != null && n.vi >= h.gia());
            int o = ds.size() <= 7 ? 10 + i : i;
            m.dat(o, Menu.themDong(it, "",
                    "&7Giá: " + pl.gia(h.gia(), h.tien()) + " " + badge,
                    con > 0 ? ("&7Tồn kho: " + (con <= 1 ? "&c" : "&a") + con + "/" + h.kho()) : "&c&lHẾT HÀNG",
                    con <= 0 ? "&8Chờ đợt hàng tiếp theo" : (du ? "&eBấm để mua ngay" : "&c✘ Chưa đủ tiền")), t -> {
                if (pl.choDen.mua(p, k, ky)) choDen(p);
            });
        }
        m.dat(29, Menu.o(Material.EMERALD, "&a← Cửa Hàng"), t -> shop(p));
        vi(p, m, 31);
        m.dat(33, Menu.o(Material.CLOCK, "&eThời Gian Đổi Hàng", "&7Còn &f" + pl.choDen.conPhut() + " phút", "&7Kho hàng dùng chung toàn server"), null);
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("choden", m, p);
        p.openInventory(m.getInventory());
    }

    void viLinhThach(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        double giaBan = pl.getConfig().getDouble("linh-thach.gia-ban", 10000);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("linhthach", "&8Ví Linh Thạch & Đồng Bộ Tiền") : "&8Ví Linh Thạch & Đồng Bộ Tiền", 4);
        m.dat(4, Menu.o(Material.GOLD_INGOT, "&e&lTổng Quan Tài Sản",
                "&7Linh thạch trong ví: &b" + T.so(n.vi) + " hạ phẩm",
                pl.tien.co() ? "&7Tiền server (" + pl.tien.ten() + "): &e" + T.so(pl.tien.du(p)) : "&cChưa kết nối Vault/Economy",
                "&7Nguồn tiền tệ: &f" + pl.tien.nguon(),
                "&7Quy đổi: &f1 Thượng = 10 Trung = 100 Hạ",
                giaBan > 0 ? "&7Bán: &b1 Hạ Phẩm &7→ &e" + T.so(giaBan) + " " + pl.tien.ten() : "&8Đang tắt bán LT",
                "&cShop KHÔNG bán lại Linh Thạch",
                "&8Nguồn duy nhất: đào quặng kim cương (1%/0.1%/0.01%)"), null);

        m.dat(10, Menu.o(Material.HOPPER, "&bGửi Hết Linh Thạch", "&7Cất toàn bộ linh thạch trong túi vào ví"), t -> {
            pl.guiHetLinhThach(p, n); viLinhThach(p);
        });
        m.dat(11, VatPham.LINH_THACH_HA.tao(1), t -> {
            int sl = t.isRightClick() ? 64 : (t.isShiftClick() ? 16 : 1);
            pl.rutLinhThach(p, n, VatPham.LINH_THACH_HA, sl); viLinhThach(p);
        });
        m.dat(12, VatPham.LINH_THACH_TRUNG.tao(1), t -> {
            int sl = t.isRightClick() ? 16 : 1;
            pl.rutLinhThach(p, n, VatPham.LINH_THACH_TRUNG, sl); viLinhThach(p);
        });
        m.dat(13, VatPham.LINH_THACH_THUONG.tao(1), t -> {
            int sl = t.isRightClick() ? 16 : 1;
            pl.rutLinhThach(p, n, VatPham.LINH_THACH_THUONG, sl); viLinhThach(p);
        });

        m.dat(15, Menu.o(Material.SUNFLOWER, "&aBán LT → Tiền Server",
                giaBan > 0 ? "&7Tỉ giá: &b1 Hạ Phẩm &7→ &e" + T.so(giaBan) + " " + pl.tien.ten() : "&cĐã tắt",
                "&71 Trung Phẩm (10 hạ) → &e" + T.so(giaBan * 10),
                "&71 Thượng Phẩm (100 hạ) → &e" + T.so(giaBan * 100),
                "&7Chuột trái: bán 1 Hạ Phẩm", "&7Shift: bán 10 Hạ Phẩm", "&7Chuột phải: bán 64 Hạ Phẩm"), t -> {
            int sl = t.isRightClick() ? 64 : (t.isShiftClick() ? 10 : 1);
            pl.doiLinhThach(p, n, true, sl); viLinhThach(p);
        });
        m.dat(16, Menu.o(Material.BARRIER, "&cShop Không Bán Linh Thạch",
                "&7Linh thạch cực kỳ khan hiếm!",
                "&7Chỉ kiếm được khi đào quặng kim cương tự nhiên:",
                "&7• Hạ phẩm: &b1% &8(không phụ thuộc Gia Tài)",
                "&7• Trung phẩm: &d0.1% &8(= 10 Hạ phẩm)",
                "&7• Thượng phẩm: &50.01% &8(= 10 Trung phẩm)"), null);

        m.dat(28, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        m.dat(30, Menu.o(Material.GRASS_BLOCK, "&aShop Khối Minecraft (/shop)", "&7Mua bán toàn bộ khối & tài nguyên"), t -> pl.shopKhoi.mo(p, 0, 0));
        m.dat(32, Menu.o(Material.EMERALD, "&aCửa Hàng Tu Tiên (/tushop)"), t -> shop(p));
        m.dat(34, Menu.o(Material.ENDER_EYE, "&5Chợ Đen (/choden)"), t -> choDen(p));
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("linhthach", m, p);
        p.openInventory(m.getInventory());
    }

    private void vi(Player p, Menu m, int o) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        m.dat(o, Menu.o(Material.CHEST, "&eVí của ngươi &7(Bấm để mở)",
                "&7Linh thạch: &b" + T.so(n == null ? 0 : n.vi) + " hạ phẩm",
                pl.tien.co() ? "&7Tiền (" + pl.tien.ten() + "): &e" + T.so(pl.tien.du(p)) : "&8Server chưa có Vault",
                "&eBấm: mở giao diện đổi tiền & rút/gửi"), t -> viLinhThach(p));
    }

    // ==================== /LUUPHAI (NGŨ ĐẠI LƯU PHÁI) ====================
    void luuPhaiMenu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        LuuPhai cur = n.layLuuPhai();
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("luuphai", "&b&l✦ " + Lang.raw("path_choose_title", "Ngũ Đại Lưu Phái") + " ✦") : "&b&l✦ " + Lang.raw("path_choose_title", "Ngũ Đại Lưu Phái") + " ✦", 4);
        int[] slots = {10, 12, 14, 16, 22};
        LuuPhai[] all = LuuPhai.values();
        for (int i = 0; i < all.length; i++) {
            LuuPhai lp = all[i];
            boolean dang = cur == lp;
            m.dat(slots[i], Menu.o(lp.icon, lp.mau + "&l" + lp.ten() + (dang ? " &a✔" : ""), PhePhai.cua(lp).nhan(),
                    "&7" + lp.moTa(),
                    "",
                    "&7ATK: &f" + Math.round(lp.stMul * 100) + "% &7| HP: &f" + Math.round(lp.hpMul * 100) + "%",
                    "&7MP: &f" + Math.round(lp.mpMul * 100) + "% &7| PN: &f+" + T.so(lp.pnAdd) + "%",
                    "&7" + Lang.raw("gongfa_prefix", "Nhập môn") + ": " + lp.mau + lp.tenCongPhap(),
                    "",
                    dang ? "&a✔ Đang tu luyện" : (cur == null ? "&eBấm để bái nhập & nhận công pháp!" : "&8Muốn đổi hãy mua tại /tangkinh")),
                    t -> {
                        pl.chonLuuPhai(p, n, lp);
                        luuPhaiMenu(p);
                    });
        }
        m.dat(29, Menu.o(Material.ENCHANTED_BOOK, "&dTàng Kinh Các (/tangkinh)", "&7Mua công pháp Chuyển Tu"), t -> tangKinhCac(p));
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        m.dat(27, Menu.o(Material.KNOWLEDGE_BOOK, "&eCông Pháp (/congphap)", "&7Chiêu đặc quyền của từng lưu phái"), t -> congPhap(p, null));
        m.dat(33, Menu.o(Material.WRITTEN_BOOK, "&aSách Hướng Dẫn (/sachhd)", "&7Nhận quyển sách nhập môn"), t -> {
            pl.cho(p, SachHuongDan.tao());
            T.gui(p, "&aĐã nhận " + Lang.raw("book_title", "Tu tiên nhập môn bảo điển") + "!");
        });
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("luuphai", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /TANGKINH (CÔNG PHÁP & CHUYỂN TU) ====================
    void tangKinhCac(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("tangkinh", "&d&l✦ " + Lang.raw("city_district_scripture", "Tàng Kinh Các") + " ✦") : "&d&l✦ " + Lang.raw("city_district_scripture", "Tàng Kinh Các") + " ✦", 5);
        long gia = pl.getConfig().getLong("chuyen-tu.gia-lt", 200);
        int[] slots = {10, 12, 14, 16, 22};
        LuuPhai[] all = LuuPhai.values();
        for (int i = 0; i < all.length; i++) {
            LuuPhai lp = all[i];
            ItemStack book = CongPhap.tao(lp, true);
            m.dat(slots[i], Menu.themDong(book, "",
                    "&7Giá: &b" + T.so(gia) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                    "&eBấm để mua quyển Chuyển Tu!"), t -> {
                if (!pl.truTien(p, n, gia, "LINH_THACH")) return;
                pl.cho(p, CongPhap.tao(lp, true));
                pl.kho.luu(n);
                HieuUng.nangCapThanh(p, 5);
                T.gui(p, "&aĐã mua " + lp.mau + Lang.raw("gongfa_respec_prefix", "Chuyển tu") + ": " + lp.tenCongPhap());
                tangKinhCac(p);
            });
        }
        m.dat(28, Menu.o(Material.ENCHANTED_BOOK, "&b&lMua Bí Tịch Pháp Thuật",
                "&7Mua sách chiêu thức chuột phải để học",
                "&7Gán vào ô &e1-4 &7(/kynang)"), t -> shopBiTich(p, BiTich.Loai.KYNANG));
        m.dat(24, Menu.o(Material.KNOWLEDGE_BOOK, "&4&lKỳ Thư Công Pháp",
                "&7Huyết Hải Kinh, Vạn Hồn Lục, Cửu Thiên Lôi Điển.",
                "&7Tu kèm được với mọi lưu phái, chém giết",
                "&7hoặc thi pháp để dần ngộ ra chiêu."), t -> shopBiTich(p, BiTich.Loai.KYTHU));
        m.dat(20, Menu.o(Material.WRITABLE_BOOK, "&e&lTiến Độ Công Pháp (/congphap)", "&7Xem lĩnh ngộ và chiêu đặc quyền"), t -> congPhap(p, null));
        m.dat(30, Menu.o(Material.ENCHANTED_BOOK, "&d&lMua Bí Tịch Thần Thông",
                "&7Mua sách thần thông chuột phải để học",
                "&7Gán vào ô &eZ/X/C/V/B &7(/thanthong)"), t -> shopBiTich(p, BiTich.Loai.THANTHONG));
        m.dat(32, Menu.o(Material.ENCHANTED_BOOK, "&6&lMua Tâm Pháp Bị Động",
                "&7Mua sách bị động chuột phải để học",
                "&7Bật/tắt tại &e/noitai"), t -> shopBiTich(p, BiTich.Loai.NOITAI));
        m.dat(34, Menu.o(Material.PRISMARINE_CRYSTALS, "&a" + Lang.raw("karma_pill_name", "Tịnh Tâm Đan"),
                "&7" + Lang.raw("karma_pill_lore", "Giảm 40 điểm nghiệp lực."),
                "&7Giá: &b60 hạ phẩm LT"), t -> {
            if (!pl.truTien(p, n, 60, "LINH_THACH")) return;
            pl.cho(p, VatPham.TINH_TAM_DAN.tao(1));
            pl.kho.luu(n);
            T.gui(p, "&aĐã mua 1 " + Lang.raw("karma_pill_name", "Tịnh Tâm Đan") + "!");
        });
        int capPh = n.capCongPhapPhiHanh;
        long giaPh = PhiHanh.giaCongPhapTiep(capPh);
        boolean maxPh = capPh >= PhiHanh.CAP_CONG_PHAP_MAX;
        m.dat(38, Menu.o(Material.FEATHER, "&b&lCông Pháp Ngự Phong &7(" + capPh + "/" + PhiHanh.CAP_CONG_PHAP_MAX + ")",
                "&7Giảm tiêu hao XP & Linh Lực khi",
                "&7Ngự Phong / Ngự Kiếm / Kim Đan bay.",
                "&7Hiện tại giảm: &a-" + PhiHanh.phanTramGiam(n) + "%",
                maxPh ? "&6&lĐÃ VIÊN MÃN (-75% tiêu hao)" : "&7Cấp sau giảm: &a-" + ((capPh + 1) * 15) + "%",
                maxPh ? "&8Đã đạt tầng cao nhất" : "&7Giá: &b" + T.so(giaPh) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                maxPh ? "" : "&eBấm để lĩnh ngộ tầng tiếp!"), maxPh ? null : t -> {
            if (!pl.truTien(p, n, giaPh, "LINH_THACH")) return;
            n.capCongPhapPhiHanh = Math.min(PhiHanh.CAP_CONG_PHAP_MAX, n.capCongPhapPhiHanh + 1);
            pl.kho.luu(n);
            HieuUng.nangCapThanh(p, n.capCongPhapPhiHanh + 2);
            T.gui(p, "&b✦ Công Pháp Ngự Phong lên tầng &e" + n.capCongPhapPhiHanh + "/" + PhiHanh.CAP_CONG_PHAP_MAX
                    + "&b! Giảm &a-" + PhiHanh.phanTramGiam(n) + "% &btiêu hao khi bay.");
            tangKinhCac(p);
        });
        m.dat(40, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vi(p, m, 42);
        vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("tangkinh", m, p);
        p.openInventory(m.getInventory());
    }

    // ==================== /CONGPHAP (NGỘ ĐẠO & CHIÊU ĐẶC QUYỀN) ====================
    private static String thanhNgo(double x, double max) {
        int d = (int) Math.max(0, Math.min(20, x * 20 / Math.max(1, max)));
        return "&a" + "▮".repeat(d) + "&8" + "▮".repeat(20 - d);
    }

    void congPhap(Player p, BoCongPhap chon) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        if (chon == null) for (BoCongPhap b : BoCongPhap.values()) if (b.co(n)) { chon = b; break; }
        if (chon == null) chon = BoCongPhap.KIEM;
        final BoCongPhap bo = chon;
        Menu m = new Menu("&0&l✦ CÔNG PHÁP · NGỘ ĐẠO ✦", 6);
        int[] oBo = {1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 17}; int i = 0;
        for (BoCongPhap b : BoCongPhap.values()) {
            double ngo = n.ngoDao.getOrDefault(b, 0.0); long da = b.chieu().stream().filter(n.kyNang::containsKey).count(); boolean co = b.co(n);
            m.dat(oBo[i++], Menu.o(b.icon, (b == bo ? "&f▶ " : "") + b.mau + "&l" + b.ten, PhePhai.cua(b).nhan() + " &7mở &f" + LuyenKhiMenu.congThuc(b).size() + " &7công thức pháp khí", b.phai != null ? "&7Bản mệnh của " + b.phai.tenMau() : "&7Kỳ thư, ai có sách cũng tu được",
                    "&7Cách ngộ: &f" + b.cachNgo, "&7" + b.tenNgo + ": &e" + T.so(ngo) + " &7| Đã ngộ: &a" + da + "/" + b.chieu().size() + " chiêu", "",
                    co ? "&a✔ Đang tu luyện" : b.phai != null ? "&8Cần bái nhập lưu phái này" : "&8Thỉnh kỳ thư ở /tangkinh", "&eBấm để xem chiêu"), t -> congPhap(p, b));
        }
        double ngo = n.ngoDao.getOrDefault(bo, 0.0); int[] o = {28, 29, 30, 31, 32, 33}; i = 0;
        for (KyNang k : bo.chieu()) {
            boolean biet = n.kyNang.containsKey(k), duCg = Luat.moKhoa(n, k);
            m.dat(o[i], Menu.o(k.icon, (biet ? bo.mau + "&l" : "&7&l") + k.ten, "&7" + k.moTa, "",
                    thanhNgo(ngo, k.mocNgo) + " &f" + T.so(Math.min(ngo, k.mocNgo)) + "/" + k.mocNgo + " " + bo.tenNgo,
                    "&7Cảnh giới: " + (duCg ? "&a" : "&c") + BiTich.tenCanhGioi(k.canhGioi, k.tang), "",
                    biet ? "&a✔ Đã ngộ. Bấm để chọn rồi gán ô 1-4" : "&8Chưa ngộ"), !biet ? null : t -> { n.dangChonGanKyNang = k; n.trangKyNang = new ArrayList<>(n.kyNang.keySet()).indexOf(k) / 24; kyNang(p); });
            m.dat(o[i] + 9, Menu.o(biet ? Material.LIME_STAINED_GLASS_PANE : ngo >= k.mocNgo ? Material.YELLOW_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE, biet ? "&aĐã ngộ" : ngo >= k.mocNgo ? "&eĐủ lĩnh ngộ, chờ cảnh giới" : "&cCòn thiếu " + T.so(k.mocNgo - ngo)));
            i++;
        }
        if (bo == BoCongPhap.KIEM) m.dat(46, Menu.o(n.kiemKhiTuDong ? Material.DIAMOND_SWORD : Material.WOODEN_SWORD, "&bVung kiếm sinh kiếm khí: " + (n.kiemKhiTuDong ? "&aBẬT" : "&cTẮT"), "&7Cần ngộ Thanh Vân Kiếm Khí.", "&7Mỗi đạo tốn 1% linh lực (cảnh giới cao gần như miễn phí). Bấm để đổi."), t -> { n.kiemKhiTuDong = !n.kiemKhiTuDong; pl.kho.luu(n); congPhap(p, bo); });
        m.dat(48, Menu.o(Material.ENCHANTED_BOOK, "&bGán chiêu (/kynang)"), t -> kyNang(p));
        m.dat(50, Menu.o(Material.BOOKSHELF, "&dTàng Kinh Các (/tangkinh)"), t -> tangKinhCac(p));
        m.dat(47, Menu.o(Material.LEVER, "&aBật / Tắt Chiêu (/chieu)"), t -> pl.batTat.menu(p, BatTat.Nhom.TAN_CONG, 0, true)); m.dat(51, Menu.o(Material.ANVIL, "&eCông thức luyện khí (/luyenkhi)"), t -> pl.luyenKhiMenu.mo(p));
        m.dat(52, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vien(m, 6);
        p.openInventory(m.getInventory());
    }

    // ==================== CỬA HÀNG BÍ TỊCH (MUA SÁCH HỌC SKILL) ====================
    void shopBiTich(Player p, BiTich.Loai loai) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        String tieuDe = switch (loai) {
            case KYNANG -> "&b&l✦ TIỆM BÍ TỊCH PHÁP THUẬT ✦";
            case THANTHONG -> "&d&l✦ TIỆM BÍ TỊCH THẦN THÔNG ✦";
            case NOITAI -> "&6&l✦ TIỆM TÂM PHÁP BỊ ĐỘNG ✦";
            case KYTHU -> "&4&l✦ KỲ THƯ CÔNG PHÁP ✦";
        };
        Menu m = new Menu(tieuDe, 6);
        int slot = 10;
        if (loai == BiTich.Loai.KYNANG) {
            for (KyNang k : KyNang.values()) {
                if (k.bo != null || k == KyNang.TU_BAO) continue; // chiêu đặc quyền phải tự ngộ, Tự Bạo ai cũng có sẵn
                while (slot % 9 == 0 || slot % 9 == 8) slot++;
                long gia = BiTich.giaKyNang(k);
                boolean daHoc = n.kyNang.containsKey(k);
                ItemStack sach = BiTich.taoKyNang(k);
                m.dat(slot++, Menu.themDong(sach, "",
                        "&7Giá: &b" + T.so(gia) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                        daHoc ? "&a✔ Đã lĩnh ngộ" : "&eBấm để mua quyển Bí Tịch!"), t -> {
                    if (daHoc) { T.gui(p, "&eNgươi đã học &b" + k.ten + " &erồi!"); return; }
                    if (!pl.truTien(p, n, gia, "LINH_THACH")) return;
                    pl.cho(p, BiTich.taoKyNang(k));
                    pl.kho.luu(n);
                    p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.8f, 1.3f);
                    T.gui(p, "&aĐã mua Bí Tịch &b" + k.ten + "&a! Chuột phải quyển sách để học.");
                    shopBiTich(p, loai);
                });
            }
        } else if (loai == BiTich.Loai.KYTHU) {
            int[] o = {11, 13, 15, 20, 22, 24, 29, 31, 33, 40}; int i = 0;
            for (BoCongPhap b : BoCongPhap.values()) {
                if (b.phai != null) continue;
                boolean daHoc = n.kyThu.contains(b);
                m.dat(o[i++], Menu.themDong(BiTich.taoKyThu(b), "", "&7Giá: &b" + T.so(b.gia()) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                        daHoc ? "&a✔ Đã tu luyện" : "&eBấm để thỉnh kỳ thư!"), t -> {
                    if (daHoc) { T.gui(p, "&eNgươi đã tu &f" + b.ten + " &erồi!"); return; }
                    if (!pl.truTien(p, n, b.gia(), "LINH_THACH")) return;
                    pl.cho(p, BiTich.taoKyThu(b));
                    pl.kho.luu(n);
                    p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.8f, 1.3f);
                    T.gui(p, "&aĐã thỉnh " + b.mau + b.ten + "&a! Chuột phải quyển sách để tu luyện.");
                    shopBiTich(p, loai);
                });
            }
        } else if (loai == BiTich.Loai.THANTHONG) {
            for (ThanThong tt : ThanThong.values()) {
                while (slot % 9 == 0 || slot % 9 == 8) slot++;
                long gia = BiTich.giaThanThong(tt);
                boolean daHoc = n.thanThong.containsKey(tt);
                ItemStack sach = BiTich.taoThanThong(tt);
                m.dat(slot++, Menu.themDong(sach, "",
                        "&7Giá: &b" + T.so(gia) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                        daHoc ? "&a✔ Đã lĩnh ngộ" : "&eBấm để mua quyển Thần Thông!"), t -> {
                    if (daHoc) { T.gui(p, "&eNgươi đã học &d" + tt.ten + " &erồi!"); return; }
                    if (!pl.truTien(p, n, gia, "LINH_THACH")) return;
                    pl.cho(p, BiTich.taoThanThong(tt));
                    pl.kho.luu(n);
                    p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.8f, 1.3f);
                    T.gui(p, "&aĐã mua Thần Thông &d" + tt.ten + "&a! Chuột phải quyển sách để học.");
                    shopBiTich(p, loai);
                });
            }
        } else {
            for (NoiTai nt : NoiTai.values()) {
                while (slot % 9 == 0 || slot % 9 == 8) slot++;
                long gia = BiTich.giaNoiTai(nt);
                boolean daHoc = n.noiTai.containsKey(nt);
                ItemStack sach = BiTich.taoNoiTai(nt);
                m.dat(slot++, Menu.themDong(sach, "",
                        "&7Giá: &b" + T.so(gia) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")",
                        daHoc ? "&a✔ Đã lĩnh ngộ" : "&eBấm để mua quyển Tâm Pháp!"), t -> {
                    if (daHoc) { T.gui(p, "&eNgươi đã học &6" + nt.ten + " &erồi!"); return; }
                    if (!pl.truTien(p, n, gia, "LINH_THACH")) return;
                    pl.cho(p, BiTich.taoNoiTai(nt));
                    pl.kho.luu(n);
                    p.playSound(p.getLocation(), "entity.experience_orb.pickup", 0.8f, 1.3f);
                    T.gui(p, "&aĐã mua Tâm Pháp &6" + nt.ten + "&a! Chuột phải quyển sách để học.");
                    shopBiTich(p, loai);
                });
            }
        }
        m.dat(46, Menu.o(Material.BLAZE_POWDER, "&bPháp Thuật"), t -> shopBiTich(p, BiTich.Loai.KYNANG));
        m.dat(47, Menu.o(Material.NETHER_STAR, "&dThần Thông"), t -> shopBiTich(p, BiTich.Loai.THANTHONG));
        m.dat(48, Menu.o(Material.TOTEM_OF_UNDYING, "&6Bị Động"), t -> shopBiTich(p, BiTich.Loai.NOITAI));
        m.dat(49, Menu.o(Material.KNOWLEDGE_BOOK, "&4Kỳ Thư"), t -> shopBiTich(p, BiTich.Loai.KYTHU));
        m.dat(51, Menu.o(Material.ARROW, "&7← Về Tàng Kinh Các"), t -> tangKinhCac(p));
        vi(p, m, 52);
        vien(m, 6);
        p.openInventory(m.getInventory());
    }

    // ==================== /QUAYRUONG (LINH BẢO CÁC - GACHA) ====================
    void quayRuong(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("quayruong", "&b&l✦ " + Lang.raw("gacha_title", "Linh Bảo Các · Kỳ Ngộ") + " ✦") : "&b&l✦ " + Lang.raw("gacha_title", "Linh Bảo Các · Kỳ Ngộ") + " ✦", 4);
        m.dat(11, Menu.o(Material.CHEST, "&a&l" + Lang.raw("gacha_tier_1", "Phàm phẩm bảo rương"),
                "&7Giá: &b15 hạ phẩm LT",
                "&7Rơi: Đan dược, vật liệu, Phù Nâng Cấp",
                "&eBấm để mở ngay!"), t -> moRuong(p, n, 1, 15));
        m.dat(13, Menu.o(Material.ENDER_CHEST, "&b&l" + Lang.raw("gacha_tier_2", "Linh phẩm bảo rương"),
                "&7Giá: &b80 hạ phẩm LT",
                "&7Rơi: Đồ Luyện Khí Trung/Thượng, Phù Bảo Hộ, Đan hiếm",
                "&eBấm để mở ngay!"), t -> moRuong(p, n, 2, 80));
        m.dat(15, Menu.o(Material.SHULKER_BOX, "&6&l" + Lang.raw("gacha_tier_3", "Thiên phẩm bảo rương"),
                "&7Giá: &b300 hạ phẩm LT",
                "&7Rơi: Đồ Cực Phẩm, Công Pháp Chuyển Tu, Tẩy Linh Đan!",
                "&eBấm để mở ngay!"), t -> moRuong(p, n, 3, 300));
        m.dat(31, Menu.o(Material.NETHER_STAR, "&b← Về Menu"), t -> menuTong(p));
        vi(p, m, 33);
        vien(m, 4);
        if (pl.menuEditor != null) pl.menuEditor.apDung("quayruong", m, p);
        p.openInventory(m.getInventory());
    }

    private void moRuong(Player p, NguoiChoi n, int tier, long cost) {
        if (!pl.truTien(p, n, cost, "LINH_THACH")) return;
        Random r = new Random();
        ItemStack reward;
        String rewardName;
        boolean rare = false;
        int roll = r.nextInt(100);
        if (tier == 1) {
            if (roll < 30) reward = VatPham.TU_LINH_DAN.tao(2);
            else if (roll < 55) reward = VatPham.PHU_NANG_CAP.tao(1);
            else if (roll < 75) reward = VatPham.TINH_THIET.tao(4);
            else if (roll < 90) reward = VatPham.YEU_DAN_SO.tao(3);
            else { reward = TrangBi.tao(TrangBi.Loai.KIEM_GO, TrangBi.Pham.HA, 1); rare = true; }
        } else if (tier == 2) {
            if (roll < 25) reward = VatPham.TRUC_CO_DAN.tao(1);
            else if (roll < 45) reward = VatPham.PHU_BAO_HO.tao(1);
            else if (roll < 65) reward = VatPham.TINH_TAM_DAN.tao(1);
            else if (roll < 85) reward = TrangBi.tao(TrangBi.Loai.AO_DA, TrangBi.Pham.TRUNG, 1);
            else { reward = TrangBi.tao(TrangBi.Loai.KIEM_GO, TrangBi.Pham.THUONG, 2); rare = true; }
        } else {
            if (roll < 25) { reward = TrangBi.tao(TrangBi.Loai.KIEM_GO, TrangBi.Pham.CUC, 2); rare = true; }
            else if (roll < 45) { reward = TrangBi.tao(TrangBi.Loai.AO_DA, TrangBi.Pham.CUC, 2); rare = true; }
            else if (roll < 70) { reward = CongPhap.tao(LuuPhai.values()[r.nextInt(LuuPhai.values().length)], true); rare = true; }
            else if (roll < 88) { reward = VatPham.TAY_LINH_DAN.tao(1); rare = true; }
            else { reward = VatPham.PHU_BAO_HO.tao(2); }
        }
        rewardName = reward.hasItemMeta() && reward.getItemMeta().hasDisplayName() ? reward.getItemMeta().getDisplayName() : reward.getType().name();
        pl.cho(p, reward);
        pl.kho.luu(n);
        HieuUng.nangCapThanh(p, rare ? 9 : 3);
        T.gui(p, "&a" + Lang.fmt("gacha_win", "Mở rương nhận: {item}", "item", rewardName));
        if (rare) {
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6&l" + Lang.fmt("gacha_bcast", "{name} trúng {item}!", "name", p.getName(), "item", rewardName)));
        }
        quayRuong(p);
    }
}
