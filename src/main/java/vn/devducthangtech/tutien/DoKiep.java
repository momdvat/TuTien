package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;

/** Lôi kiếp: ngạnh kháng từng tia, tia cuối mới tung xúc xắc thành bại. */
final class DoKiep {
    private static final class Kiep { Location tam; int giay, tia; DietTheKiep.Phien diet; }
    private final TuTienPlugin pl; private final Map<UUID, Kiep> ds = new HashMap<>();
    final DietTheKiep dietThe; boolean dangGiang; // dangGiang: đòn đang xử lý là thiên lôi
    DoKiep(TuTienPlugin pl) { this.pl = pl; dietThe = new DietTheKiep(pl); }
    /** Lần độ kiếp kế của n có phải Diệt Thế Lôi Kiếp (trụ đủ giờ là thành) không. */
    boolean laDietThe(NguoiChoi n) { return dietThe.ap(n); }
    boolean dang(Player p) { return ds.containsKey(p.getUniqueId()); }
    private int soTia() { return Math.max(1, pl.getConfig().getInt("do-kiep.so-tia-set", 9)); }
    private int nhip() { return Math.max(1, pl.getConfig().getInt("do-kiep.giay-moi-tia", 20)); }

    void batDau(Player p, NguoiChoi n) {
        if (dang(p)) { T.gui(p, "&cLôi kiếp đang giáng rồi!"); return; }
        if (!pl.luat.canDoKiep(n)) {
            if (n.canhGioi == pl.luat.ds.size()) T.gui(p, "Đã ở cảnh giới tối cao của thế giới này.");
            else if (n.canhGioi == 1) T.gui(p, "Luyện Khí lên Trúc Cơ dùng &f/dotpha&7, chưa cần độ kiếp.");
            else T.gui(p, "Cần đạt &fTrúc Cơ tầng 9&7 trở lên (tầng 9 của cảnh giới hiện tại).");
            return;
        }
        long cho = n.choDoKiep - System.currentTimeMillis();
        if (!n.boHoiChieu && cho > 0) { T.gui(p, "&cThiên đạo chưa chú ý lại, chờ " + (cho / 60000 + 1) + " phút."); return; }
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) { T.gui(p, "&cPhải ở chế độ sinh tồn."); return; }
        if (p.getWorld().getEnvironment() != World.Environment.NORMAL || p.getWorld().getHighestBlockYAt(p.getLocation()) > p.getLocation().getY()) {
            T.gui(p, "&cPhải đứng dưới trời trống ở thế giới thường."); return;
        }
        boolean diet = dietThe.ap(n);
        if (diet && pl.khongGian.trongVungBaoVe(p.getLocation())) { T.gui(p, "&cKhông thể dẫn Diệt Thế Lôi Kiếp trong Chủ Thành."); return; }
        pl.tuLuyen.dung(p, null);
        Kiep k = new Kiep(); k.tam = p.getLocation(); ds.put(p.getUniqueId(), k);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&5⚡ &f" + p.getName() + " &7dẫn động lôi kiếp tại &f" + k.tam.getBlockX() + ", " + k.tam.getBlockZ() + "&7!"));
        if (diet) {
            int R = (int) dietThe.banKinh();
            Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&4&l⚠ DIỆT THẾ LÔI KIẾP! &cAi đứng trong " + R + " khối mau rời đi hoặc núp dưới mái che, sau 5 giây thiên lôi không phân địch ta!"));
            T.gui(p, "&eTrụ đủ " + dietThe.giayTong() + " giây là thành, không cần may rủi. &7Thấy &cvòng đỏ &7dưới chân thì tránh. Đừng rời quá " + R + " khối, đừng thoát game.");
            k.diet = dietThe.mo(p, n); return;
        }
        T.gui(p, soTia() + " tia sét, mỗi tia cách " + nhip() + " giây. Tia cuối thành công &e" + T.so(pl.luat.tiLeDoKiep(n)) + "%&7. Đừng rời quá " + pl.getConfig().getInt("do-kiep.ban-kinh") + " ô, đừng thoát game.");
    }

    void giay() {
        for (UUID u : new ArrayList<>(ds.keySet())) {
            Player p = Bukkit.getPlayer(u); NguoiChoi n = pl.kho.lay(u); Kiep k = ds.get(u);
            if (p == null || n == null) { ds.remove(u); if (k.diet != null) k.diet.tat(); continue; }
            if (k.diet != null) continue; // Diệt Thế Lôi Kiếp tự chạy theo tick
            double r = pl.getConfig().getDouble("do-kiep.ban-kinh", 30);
            if (!p.getWorld().equals(k.tam.getWorld()) || p.getLocation().distanceSquared(k.tam) > r * r) { hong(p, n, "bỏ chạy khỏi lôi kiếp"); continue; }
            int con = nhip() - ++k.giay % nhip();
            pl.thanhNho(p, "&5⚡ Tia " + (k.tia + 1) + "/" + soTia() + " &7giáng sau &e" + (con == nhip() ? 0 : con) + "s");
            if (k.giay % nhip() != 0) continue;
            k.tia++;
            p.getWorld().strikeLightningEffect(p.getLocation());
            boolean cuoi = k.tia >= soTia();
            if (cuoi && Math.random() * 100 < pl.luat.tiLeDoKiep(n)) { thanh(p, n); continue; }
            double st = pl.luat.satThuongSet(n, k.tia, pl.mauToiDa(p)), con2 = p.getHealth() - st;
            if (cuoi) { p.setHealth(Math.max(1, con2)); hong(p, n, "gục trước tia sét cuối cùng"); }
            else {
                p.setHealth(Math.max(0, con2)); // về 0 thì sự kiện chết sẽ gọi hong()
                if (con2 > 0) T.gui(p, "Kháng được tia &e" + k.tia + "&7, mất &c" + T.so(st) + " máu&7.");
            }
        }
    }

    void thanh(Player p, NguoiChoi n) {
        Kiep k = ds.remove(p.getUniqueId()); boolean diet = k != null && k.diet != null; if (diet) k.diet.tat();
        if (diet) { n.moDanhHieu.add(DanhHieu.DIET_THE.name()); n.danhHieu = DanhHieu.DIET_THE.name(); } n.tiLoiDan = false; n.trucCoDan = false;
        pl.luat.lenCanhGioi(n); pl.apDung(p, n); p.setHealth(pl.mauToiDa(p)); n.linhLuc = pl.luat.chiSo(n).linhLuc(); pl.kho.luu(n);
        pl.nhiemVu.tien(p, NhiemVu.Viec.DOT_PHA, 1);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6&l✦ &f" + p.getName() + " &eđộ kiếp thành công, bước vào " + pl.luat.tag(n) + "&e!"));
        p.sendTitle(T.c("&6&lĐỘ KIẾP THÀNH CÔNG"), T.c(diet ? DanhHieu.DIET_THE.tag + " " + pl.luat.tag(n) : pl.luat.tag(n)), 10, 70, 20);
        if (diet) { pl.hienThi(p, n); dietThe.diTuong(p); Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&5&l⚡ &f" + p.getName() + " &6nghịch thiên sống sót, kết Kim Đan biến dị: " + DanhHieu.DIET_THE.tag + "&6!")); }
    }

    void hong(Player p, NguoiChoi n, String ly) {
        Kiep k = ds.remove(p.getUniqueId()); if (k == null) return; if (k.diet != null) k.diet.tat();
        n.tiLoiDan = false; n.trucCoDan = false; pl.luat.doKiepHong(n);
        if (!n.boHoiChieu) n.choDoKiep = System.currentTimeMillis() + pl.getConfig().getLong("do-kiep.hoi-chieu-phut", 30) * 60000;
        if (!p.isDead()) pl.apDung(p, n);
        pl.kho.luu(n);
        Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&c" + p.getName() + " độ kiếp thất bại: " + ly + "."));
        T.gui(p, "&cRớt xuống " + pl.luat.tag(n) + "&c, tu vi tầng này về 0.");
    }
    /** Hủy không phạt, dùng khi lỗi. */
    void huy(Player p) { Kiep k = ds.remove(p.getUniqueId()); if (k != null && k.diet != null) k.diet.tat(); }
    void huyHet() { for (Kiep k : ds.values()) if (k.diet != null) k.diet.tat(); ds.clear(); }
}
