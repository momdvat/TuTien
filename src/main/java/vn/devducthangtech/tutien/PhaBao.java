package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.*;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.*;

/** Pháp bảo: chỉ số bị động khi cầm tay chính/tay phụ, thần thông khi chuột phải, khảm linh ngọc và tế luyện bằng linh thạch. */
final class PhaBao {
    static final int CAP_MAX = 10;
    static NamespacedKey K_LOAI, K_PHAM, K_CAP, K_NGOC, K_ID;
    private static TuTienPlugin chu;

    enum Pham {
        HA("Hạ Phẩm", "&b", 1.0, 1.0, 1, 1, 60), TRUNG("Trung Phẩm", "&d", 1.6, 1.25, 2, 1, 27), THUONG("Thượng Phẩm", "&5", 2.4, 1.6, 3, 2, 10),
        CUC("Cực Phẩm", "&6&l", 3.6, 2.0, 4, 3, 2.7), TIEN("Tiên Phẩm", "&c&l", 5.0, 2.6, 5, 4, 0.3);
        final String ten, mau; final double heSo, uy, trongSo; final int oKham, canhGioi;
        Pham(String ten, String mau, double heSo, double uy, int oKham, int canhGioi, double trongSo) {
            this.ten = ten; this.mau = mau; this.heSo = heSo; this.uy = uy; this.oKham = oKham; this.canhGioi = canhGioi; this.trongSo = trongSo;
        }
        static Pham quay(Random r, Pham toiDa) {
            double tong = 0; for (Pham p : values()) if (p.ordinal() <= toiDa.ordinal()) tong += p.trongSo;
            double x = r.nextDouble() * tong;
            for (Pham p : values()) if (p.ordinal() <= toiDa.ordinal() && (x -= p.trongSo) < 0) return p;
            return HA;
        }
    }

    enum Loai {
        PHI_KIEM(Material.IRON_SWORD, "Phi Kiếm", "Vạn Kiếm Quy Tông", "Phi kiếm lần lượt chém 3 kẻ địch trước mặt (12 ô)", VatPham.TINH_THIET, 12, new ChiSo(0, 6, 0, 0, 4, 0, 0), 5, 35, 12),
        HO_TAM_KINH(Material.CLOCK, "Hộ Tâm Kính", "Kính Quang Hộ Thể", "Giảm sát thương nhận vào 6 giây, tẩy hiệu ứng xấu", VatPham.LINH_BI, 12, new ChiSo(12, 0, 4, 0, 0, 0, 0), 0, 40, 30),
        DINH_LO(Material.CAULDRON, "Đỉnh Lò", "Đan Hỏa Phần Thiên", "Đan hỏa thiêu quanh thân 5 ô, 3 đợt | Cầm khi luyện đan: tăng tỉ lệ", VatPham.YEU_DAN_SO, 10, new ChiSo(6, 3, 0, 15, 0, 0, 0), 3, 45, 18),
        LINH_CHAU(Material.HEART_OF_THE_SEA, "Linh Châu", "Linh Châu Hồi Nguyên", "Hồi linh lực và máu", VatPham.HUYEN_NGOC, 2, new ChiSo(0, 0, 0, 40, 0, 0, 5), 0, 0, 45),
        THAN_AN(Material.BRICK, "Thần Ấn", "Trấn Sơn Ấn", "Ấn trấn áp vùng 4 ô đang nhìn: sát thương, làm chậm, suy yếu", VatPham.HON_THACH, 2, new ChiSo(0, 4, 2, 0, 0, 0, 3), 7, 50, 18),
        PHONG_PHIEN(Material.FEATHER, "Phong Linh Phiến", "Cuồng Phong Phiến", "Quạt gió hình nón 8 ô đẩy lùi yêu thú, bản thân tăng tốc", VatPham.MOC_LINH, 10, new ChiSo(0, 3, 0, 0, 3, 0, 0), 3, 30, 14);
        final Material mat; final String ten, chieu, moTa; final VatPham vatLieu; final int slVatLieu, linhLuc, hoiChieu; final ChiSo cs; final double goc;
        Loai(Material mat, String ten, String chieu, String moTa, VatPham vl, int sl, ChiSo cs, double goc, int ll, int cd) {
            this.mat = mat; this.ten = ten; this.chieu = chieu; this.moTa = moTa; this.vatLieu = vl; this.slVatLieu = sl; this.cs = cs; this.goc = goc; this.linhLuc = ll; this.hoiChieu = cd;
        }
    }

    /** chiMang, hutMau, kyNang tính theo %. */
    record ChiSo(double hp, double satThuong, double phongNgu, double linhLuc, double chiMang, double hutMau, double kyNang) {
        static final ChiSo KHONG = new ChiSo(0, 0, 0, 0, 0, 0, 0);
        ChiSo nhan(double k) { return new ChiSo(hp * k, satThuong * k, phongNgu * k, linhLuc * k, chiMang * Math.sqrt(k), hutMau * Math.sqrt(k), kyNang * k); }
        ChiSo cong(ChiSo o) { return new ChiSo(hp + o.hp, satThuong + o.satThuong, phongNgu + o.phongNgu, linhLuc + o.linhLuc, chiMang + o.chiMang, hutMau + o.hutMau, kyNang + o.kyNang); }
    }
    record ThongTin(Loai loai, Pham pham, int cap, List<VatPham> ngoc, String id) {
        String ten() { return pham.mau + loai.ten + " &7(" + pham.ten + ")" + (cap > 0 ? " &e+" + cap : ""); }
        ChiSo chiSo() {
            ChiSo c = loai.cs.nhan(pham.heSo * (1 + 0.08 * cap));
            for (VatPham v : ngoc) c = c.cong(cuaNgoc(v));
            return c;
        }
    }
    private static final Set<Material> LOC = EnumSet.noneOf(Material.class);
    static { for (Loai l : Loai.values()) LOC.add(l.mat); }

    private final TuTienPlugin pl; private final Random r = new Random();
    PhaBao(TuTienPlugin pl) {
        this.pl = pl; chu = pl;
        K_LOAI = new NamespacedKey(pl, "tt_pb_loai"); K_PHAM = new NamespacedKey(pl, "tt_pb_pham"); K_CAP = new NamespacedKey(pl, "tt_pb_cap");
        K_NGOC = new NamespacedKey(pl, "tt_pb_ngoc"); K_ID = new NamespacedKey(pl, "tt_pb_id");
    }

    static ChiSo cuaNgoc(VatPham v) {
        return switch (v) {
            case NGOC_HOA -> new ChiSo(0, 3, 0, 0, 0, 0, 0);
            case NGOC_THO -> new ChiSo(0, 0, 2.5, 0, 0, 0, 0);
            case NGOC_MOC -> new ChiSo(10, 0, 0, 0, 0, 0, 0);
            case NGOC_THUY -> new ChiSo(0, 0, 0, 40, 0, 0, 3);
            case NGOC_KIM -> new ChiSo(0, 0, 0, 0, 3, 1, 0);
            default -> ChiSo.KHONG;
        };
    }

    // ---------- vật phẩm ----------
    static ItemStack tao(Loai l, Pham p) {
        ItemStack i = new ItemStack(l.mat);
        // Mã riêng từng món: không xếp chồng, menu nhận ra món bị đổi
        ghi(i, new ThongTin(l, p, 0, List.of(), UUID.randomUUID().toString()));
        return i;
    }
    ItemStack ngauNhien(Pham toiDa) { return tao(Loai.values()[r.nextInt(Loai.values().length)], Pham.quay(r, toiDa)); }

    /** Đọc mã dạng PHI_KIEM_HA cho lệnh give. */
    static ItemStack tim(String s) {
        for (Loai l : Loai.values()) if (s.startsWith(l.name() + "_"))
            try { return tao(l, Pham.valueOf(s.substring(l.name().length() + 1))); } catch (IllegalArgumentException ignored) { return null; }
        return null;
    }

    static ThongTin doc(ItemStack i) {
        if (i == null || !LOC.contains(i.getType()) || !i.hasItemMeta()) return null;
        PersistentDataContainer d = i.getItemMeta().getPersistentDataContainer();
        String s = d.get(K_LOAI, PersistentDataType.STRING); if (s == null) return null;
        try {
            List<VatPham> ng = new ArrayList<>();
            for (String x : d.getOrDefault(K_NGOC, PersistentDataType.STRING, "").split(",")) { VatPham v = VatPham.tim(x); if (v != null && v.laNgoc()) ng.add(v); }
            return new ThongTin(Loai.valueOf(s), Pham.valueOf(d.getOrDefault(K_PHAM, PersistentDataType.STRING, "HA")),
                    d.getOrDefault(K_CAP, PersistentDataType.INTEGER, 0), ng, d.getOrDefault(K_ID, PersistentDataType.STRING, ""));
        } catch (IllegalArgumentException e) { return null; }
    }

    private static void ghi(ItemStack i, ThongTin t) {
        ItemMeta m = i.getItemMeta(); if (m == null) return;
        m.setDisplayName(T.c(t.ten()));
        List<String> l = new ArrayList<>();
        l.add("&8✦ Pháp Bảo Tu Tiên");
        l.add("&7Phẩm chất: " + t.pham.mau + t.pham.ten + (t.cap > 0 ? " &7| Tế luyện: &e+" + t.cap + "/" + CAP_MAX : ""));
        l.add("");
        dongChiSo(t.chiSo(), l);
        l.add("");
        l.add("&b✧ " + t.loai.chieu + " &8(" + t.loai.hoiChieu + "s" + (t.loai.linhLuc > 0 ? ", " + t.loai.linhLuc + " linh lực" : "") + ")");
        l.add("&7" + t.loai.moTa);
        l.add("&eChuột phải &7(tay phụ: &eShift + chuột phải&7)");
        l.add("");
        StringBuilder o = new StringBuilder("&7Linh ngọc: ");
        for (int k = 0; k < t.pham.oKham; k++) o.append(k < t.ngoc.size() ? t.ngoc.get(k).ten.substring(0, 2) + "◆ " : "&8◇ ");
        l.add(o + "&8(/khamngoc)");
        if (t.pham.canhGioi > 1 && chu != null) l.add("&cYêu cầu: " + chu.luat.ds.get(Math.min(t.pham.canhGioi, chu.luat.ds.size()) - 1).ten());
        m.setLore(l.stream().map(T::c).toList());
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        Enchantment sang = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (sang != null) m.addEnchant(sang, 1, true);
        PersistentDataContainer d = m.getPersistentDataContainer();
        d.set(K_LOAI, PersistentDataType.STRING, t.loai.name()); d.set(K_PHAM, PersistentDataType.STRING, t.pham.name()); d.set(K_CAP, PersistentDataType.INTEGER, t.cap);
        d.set(K_NGOC, PersistentDataType.STRING, String.join(",", t.ngoc.stream().map(Enum::name).toList())); d.set(K_ID, PersistentDataType.STRING, t.id);
        i.setItemMeta(m);
    }
    private static void dongChiSo(ChiSo c, List<String> l) {
        if (c.satThuong > 0) l.add("&c⚔ Sát thương: &f+" + T.so(c.satThuong));
        if (c.hp > 0) l.add("&c❤ Máu tối đa: &f+" + T.so(c.hp));
        if (c.phongNgu > 0) l.add("&9🛡 Phòng ngự: &f+" + T.so(c.phongNgu) + "%");
        if (c.linhLuc > 0) l.add("&b✧ Linh lực: &f+" + T.so(c.linhLuc));
        if (c.kyNang > 0) l.add("&d✹ Uy lực kỹ năng: &f+" + T.so(c.kyNang) + "%");
        if (c.chiMang > 0) l.add("&e✦ Chí mạng: &f+" + T.so(c.chiMang) + "%");
        if (c.hutMau > 0) l.add("&d❤ Hút máu: &f+" + T.so(c.hutMau) + "%");
    }

    /** Tổng chỉ số từ tay chính + tay phụ. Hai món cùng loại không cộng dồn; chưa đủ cảnh giới thì vô hiệu. */
    static ChiSo congDon(Player p) {
        NguoiChoi n = chu == null || p == null ? null : chu.kho.lay(p.getUniqueId()); if (n == null) return ChiSo.KHONG;
        ThongTin a = doc(p.getInventory().getItemInMainHand()), b = doc(p.getInventory().getItemInOffHand());
        if (a != null && n.canhGioi < a.pham.canhGioi) a = null;
        if (b != null && (n.canhGioi < b.pham.canhGioi || a != null && a.loai == b.loai)) b = null;
        ChiSo c = ChiSo.KHONG;
        if (a != null) c = c.cong(a.chiSo());
        if (b != null) c = c.cong(b.chiSo());
        return c;
    }
    static double nhanKyNang(Player p) { return 1 + Math.min(60, congDon(p).kyNang) / 100; }

    /** % cộng vào tỉ lệ luyện đan khi cầm Đỉnh Lò. */
    static double congLuyenDan(Player p) {
        double x = 0;
        for (ItemStack i : new ItemStack[]{p.getInventory().getItemInMainHand(), p.getInventory().getItemInOffHand()}) {
            ThongTin t = doc(i); if (t != null && t.loai == Loai.DINH_LO) x = Math.max(x, 3 * (t.pham.ordinal() + 1));
        }
        return x;
    }

    // ---------- thần thông ----------
    void dung(Player p, ItemStack it) {
        ThongTin t = doc(it); NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (t == null || n == null || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) return;
        if (n.canhGioi < t.pham.canhGioi) { pl.thanhNho(p, "&cCảnh giới chưa đủ để thôi động pháp bảo " + t.pham.ten + "!"); return; }
        if (t.loai.goc > 0 && pl.khongGian.trongVungBaoVe(p.getLocation())) { pl.thanhNho(p, "&cChủ Thành cấm động thủ!"); return; }
        if (pl.tuLuyen.ds.containsKey(p.getUniqueId())) { pl.thanhNho(p, "&cĐang nhập định, không thể thôi động pháp bảo."); return; }
        long gio = System.currentTimeMillis(), het = n.choPhaBao.getOrDefault(t.loai, 0L), cd = t.loai.hoiChieu * 1000L;
        if (!n.boHoiChieu && het > gio) {
            // Một cú bấm có thể sinh 2 sự kiện, đừng báo hồi chiêu ngay sau khi vừa thi triển
            if (cd - (het - gio) > 400) pl.thanhNho(p, "&c" + t.loai.chieu + " còn " + T.so((het - gio) / 1000.0) + "s");
            return;
        }
        if (n.linhLuc < t.loai.linhLuc) { pl.thanhNho(p, "&cThiếu linh lực: " + T.so(n.linhLuc) + "/" + t.loai.linhLuc); return; }

        double uy = t.pham.uy * (1 + 0.05 * t.cap), luc = t.loai.goc * uy * pl.luat.chiSo(n).kyNang() * nhanKyNang(p);
        World w = p.getWorld(); Location mat = p.getEyeLocation(); Vector huong = mat.getDirection().normalize();
        switch (t.loai) {
            case PHI_KIEM -> {
                List<LivingEntity> ds = pl.thiTrien.quanh(p, p.getLocation(), 12, e -> huong.dot(tam(e).toVector().subtract(mat.toVector()).normalize()) > 0.5);
                if (ds.isEmpty()) { pl.thanhNho(p, "&7Không có kẻ địch trước mặt."); return; }
                for (int k = 0; k < Math.min(3, ds.size()); k++) {
                    LivingEntity e = ds.get(k);
                    Bukkit.getScheduler().runTaskLater(pl, () -> {
                        if (!p.isOnline() || !e.isValid() || !e.getWorld().equals(p.getWorld()) || !pl.thiTrien.trung(p, e)) return;
                        ThiTrien.ve(p.getEyeLocation(), tam(e), Particle.CRIT, 0.4); ThiTrien.ve(p.getEyeLocation(), tam(e), Particle.END_ROD, 0.8);
                        pl.thiTrien.danh(p, e, luc);
                        e.getWorld().playSound(e.getLocation(), "item.trident.hit", 0.8f, 1.4f);
                    }, 1L + k * 4L);
                }
                w.playSound(mat, "item.trident.throw", 1f, 1.4f);
            }
            case HO_TAM_KINH -> {
                n.hoTheGiam = Math.max(n.hoTheDen > gio ? n.hoTheGiam : 0, Math.min(0.65, 0.25 + 0.07 * t.pham.ordinal() + 0.01 * t.cap));
                n.hoTheDen = Math.max(n.hoTheDen, gio + 6000);
                for (PotionEffectType x : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.BLINDNESS, PotionEffectType.WEAKNESS, PotionEffectType.SLOW}) p.removePotionEffect(x);
                HieuUng.vongXoan(p.getLocation(), "END_ROD", 1.2, 24, 2.0);
                w.playSound(mat, "block.amethyst_block.chime", 1f, 0.8f);
            }
            case DINH_LO -> new BukkitRunnable() {
                int dot = 0;
                @Override public void run() {
                    if (dot++ >= 3 || !p.isOnline() || p.isDead() || pl.khongGian.trongVungBaoVe(p.getLocation())) { cancel(); return; }
                    HieuUng.vongXoan(p.getLocation().add(0, 0.2, 0), "FLAME", 3.5, 30, 0.6);
                    for (LivingEntity e : gioiHan(pl.thiTrien.quanh(p, p.getLocation(), 5, null), 8)) if (pl.thiTrien.danh(p, e, luc)) e.setFireTicks(Math.max(e.getFireTicks(), 60));
                    p.getWorld().playSound(p.getLocation(), "item.firecharge.use", 0.7f, 0.8f);
                }
            }.runTaskTimer(pl, 0L, 20L);
            case LINH_CHAU -> {
                double ll = pl.luat.chiSoTong(p, n).linhLuc(), hp = pl.mauToiDa(p);
                if (n.linhLuc >= ll && p.getHealth() >= hp) { pl.thanhNho(p, "&7Linh lực và máu đều đang đầy."); return; }
                n.linhLuc = Math.min(ll, n.linhLuc + ll * Math.min(0.6, 0.15 * uy));
                p.setHealth(Math.min(hp, p.getHealth() + hp * Math.min(0.4, 0.08 * uy)));
                HieuUng.vongXoan(p.getLocation(), "HAPPY_VILLAGER", 1.1, 20, 2.0);
                w.playSound(mat, "block.beacon.activate", 0.7f, 1.6f);
            }
            case THAN_AN -> {
                var trung = w.rayTrace(mat, huong, 16, FluidCollisionMode.NEVER, true, 0.6, e -> pl.thiTrien.trung(p, e));
                Location l = trung == null ? mat.clone().add(huong.clone().multiply(16)) : trung.getHitPosition().toLocation(w);
                List<LivingEntity> ds = gioiHan(pl.thiTrien.quanh(p, l, 4, null), 8);
                if (ds.isEmpty()) { pl.thanhNho(p, "&7Vùng đang nhìn không có kẻ địch."); return; }
                HieuUng.vongXoan(l, "ELECTRIC_SPARK", 3, 28, 0.4); HieuUng.vongXoan(l.clone().add(0, 3, 0), "END_ROD", 1.5, 16, 0);
                for (LivingEntity e : ds) {
                    pl.thiTrien.danh(p, e, luc);
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 60, 2)); e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 0));
                }
                w.playSound(l, "block.anvil.land", 0.8f, 0.6f);
            }
            case PHONG_PHIEN -> {
                for (LivingEntity e : gioiHan(pl.thiTrien.quanh(p, p.getLocation(), 8, e -> huong.dot(tam(e).toVector().subtract(mat.toVector()).normalize()) > 0.6), 8)) {
                    pl.thiTrien.danh(p, e, luc);
                    // Chỉ đẩy quái: đẩy người chơi dễ bị anticheat kéo giật
                    if (e instanceof Player) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 40, 1));
                    else e.setVelocity(e.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0).add(new Vector(0.01, 0, 0)).normalize().multiply(0.9).setY(0.35));
                }
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 1, false, false, true));
                for (double d = 1.5; d <= 8; d += 1.5) HieuUng.hat(mat.clone().add(huong.clone().multiply(d)), "CLOUD", 5, d * 0.18, 0.25, d * 0.18, 0.02);
                w.playSound(mat, "entity.ender_dragon.flap", 0.8f, 1.4f);
            }
        }
        n.linhLuc -= t.loai.linhLuc;
        if (!n.boHoiChieu) n.choPhaBao.put(t.loai, gio + cd);
        pl.thanhNho(p, t.pham.mau + "✦ " + t.loai.chieu + (t.loai.linhLuc > 0 ? " &7| -" + t.loai.linhLuc + " linh lực" : ""));
    }
    private static Location tam(LivingEntity e) { return e.getLocation().add(0, e.getHeight() * 0.6, 0); }
    private static <X> List<X> gioiHan(List<X> l, int k) { return l.size() <= k ? l : l.subList(0, k); }

    // ---------- /phabao ----------
    void menu(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("phabao", "&8Pháp Bảo Các (/phabao)") : "&8Pháp Bảo Các (/phabao)", 5);
        ItemStack tay = p.getInventory().getItemInMainHand(); ThongTin t = doc(tay);
        m.dat(4, t == null ? Menu.o(Material.BARRIER, "&cTay chính chưa cầm pháp bảo", "&7Cầm pháp bảo rồi mở lại để khảm và tế luyện") : tay.clone());
        long phi = pl.getConfig().getLong("phap-bao.gia-luyen", 120); int o = 19;
        for (Loai l : Loai.values()) {
            List<String> d = new ArrayList<>(); d.add("&7" + l.moTa); d.add(""); d.add("&7Chỉ số Hạ Phẩm:"); dongChiSo(l.cs, d);
            d.add(""); d.add("&6Chi phí luyện chế:"); d.add("&7• &b" + T.so(phi) + " hạ phẩm LT &8(ví: " + T.so(n.vi) + ")");
            d.add("&7• " + VatPham.HUYEN_NGOC.ten + " &fx" + canHuyen(l) + " &8(có: " + pl.demVatPham(p, VatPham.HUYEN_NGOC) + ")");
            if (l.vatLieu != VatPham.HUYEN_NGOC) d.add("&7• " + l.vatLieu.ten + " &fx" + l.slVatLieu + " &8(có: " + pl.demVatPham(p, l.vatLieu) + ")");
            d.add("&7Phẩm chất ngẫu nhiên: &b60% &d27% &510% &62.7% &c0.3%"); d.add("&eBấm để luyện chế");
            m.dat(o++, Menu.o(l.mat, "&e&l" + l.ten + " &7- " + l.chieu, d.toArray(String[]::new)), c -> luyenChe(p, n, l, phi));
        }
        m.dat(25, Menu.o(Material.QUARTZ, "&a&lNgưng Tụ Linh Ngọc", "&7Nhận 1 linh ngọc ngẫu nhiên", "&7• &b" + giaNgoc() + " hạ phẩm LT", "&7• " + VatPham.HUYEN_NGOC.ten + " &fx2", "&eBấm để ngưng tụ"), c -> {
            if (pl.demVatPham(p, VatPham.HUYEN_NGOC) < 2) { T.gui(p, "&cThiếu Huyền Ngọc (cần 2)."); return; }
            if (!pl.truTien(p, n, giaNgoc(), "LINH_THACH")) return;
            pl.truVatPham(p, VatPham.HUYEN_NGOC, 2); VatPham v = ngocNgauNhien(); pl.cho(p, v.tao(1)); pl.kho.luu(n);
            HieuUng.nangCapThanh(p, 2); T.gui(p, "&aNgưng tụ được " + v.ten + "&a!"); menu(p);
        });
        m.dat(39, Menu.o(Material.AMETHYST_SHARD, "&d&lKhảm Linh Ngọc (/khamngoc)", "&7Khảm hoặc tháo ngọc trên pháp bảo đang cầm"), c -> kham(p));
        if (t != null) {
            if (t.cap >= CAP_MAX) m.dat(41, Menu.o(Material.NETHER_STAR, "&6&lTế Luyện viên mãn (+10)"));
            else m.dat(41, Menu.o(Material.BLAST_FURNACE, "&6&lTế Luyện +" + t.cap + " → +" + (t.cap + 1), "&7Mỗi cấp: +8% chỉ số gốc, +5% uy lực thần thông",
                    "&7Phí: &b" + T.so(phiTe(t)) + " hạ phẩm LT", "&7Tỉ lệ: &e" + T.so(tiLeTe(t)) + "%", "&7Thất bại chỉ mất linh thạch", "&eBấm để tế luyện"), c -> teLuyen(p, n, t));
        }
        m.dat(40, Menu.o(Material.ARROW, "&b← Về Menu"), c -> pl.giaoDien.menuTong(p));
        pl.giaoDien.vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("phabao", m, p);
        p.openInventory(m.getInventory());
    }
    private int canHuyen(Loai l) { return 3 + (l.vatLieu == VatPham.HUYEN_NGOC ? l.slVatLieu : 0); }
    private long giaNgoc() { return pl.getConfig().getLong("phap-bao.gia-ngoc", 40); }
    VatPham ngocNgauNhien() { VatPham[] v = {VatPham.NGOC_HOA, VatPham.NGOC_THO, VatPham.NGOC_MOC, VatPham.NGOC_THUY, VatPham.NGOC_KIM}; return v[r.nextInt(v.length)]; }
    private long phiTe(ThongTin t) { return Math.round(pl.getConfig().getLong("phap-bao.gia-te-luyen", 30) * Math.pow(1.4, t.cap) * t.pham.heSo); }
    private static double tiLeTe(ThongTin t) { return Math.max(30, 95 - 7.0 * t.cap); }

    private void luyenChe(Player p, NguoiChoi n, Loai l, long phi) {
        if (n.canhGioi < 1) { T.gui(p, "&cCần đạt Luyện Khí mới luyện được pháp bảo."); return; }
        boolean rieng = l.vatLieu != VatPham.HUYEN_NGOC;
        if (pl.demVatPham(p, VatPham.HUYEN_NGOC) < canHuyen(l) || rieng && pl.demVatPham(p, l.vatLieu) < l.slVatLieu) { T.gui(p, "&cThiếu vật liệu! Săn quái mạnh hoặc đào khoáng để kiếm thêm."); return; }
        if (!pl.truTien(p, n, phi, "LINH_THACH")) return;
        pl.truVatPham(p, VatPham.HUYEN_NGOC, canHuyen(l)); if (rieng) pl.truVatPham(p, l.vatLieu, l.slVatLieu);
        Pham ph = Pham.quay(r, Pham.TIEN); pl.cho(p, tao(l, ph)); pl.kho.luu(n);
        HieuUng.nangCapThanh(p, 2 + ph.ordinal() * 2); T.gui(p, "&aLuyện thành " + ph.mau + l.ten + " (" + ph.ten + ")&a!");
        if (ph.ordinal() >= Pham.CUC.ordinal()) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&6✦ Bảo quang ngút trời! &f" + p.getName() + " &6luyện ra " + ph.mau + l.ten + " " + ph.ten + "&6!"));
        menu(p);
    }

    /** Lấy lại món trên tay nếu vẫn đúng món lúc mở menu và chưa bị sửa. */
    private ItemStack dungMon(Player p, ThongTin t) {
        ItemStack i = p.getInventory().getItemInMainHand();
        if (i.getAmount() == 1 && t.equals(doc(i))) return i;
        T.gui(p, "&cPháp bảo trên tay đã thay đổi, mở lại menu."); p.closeInventory(); return null;
    }
    private void thay(Player p, NguoiChoi n, ItemStack i, ThongTin moi) { ghi(i, moi); p.getInventory().setItemInMainHand(i); pl.apDung(p, n); pl.kho.luu(n); }

    private void teLuyen(Player p, NguoiChoi n, ThongTin t) {
        ItemStack i = dungMon(p, t); if (i == null || !pl.truTien(p, n, phiTe(t), "LINH_THACH")) return;
        if (r.nextDouble() * 100 < tiLeTe(t)) {
            ThongTin moi = new ThongTin(t.loai, t.pham, t.cap + 1, t.ngoc, t.id); thay(p, n, i, moi);
            HieuUng.nangCapThanh(p, moi.cap); T.gui(p, "&aTế luyện thành công: " + moi.ten());
        } else { pl.kho.luu(n); HieuUng.nangCapHong(p); T.gui(p, "&cTế luyện thất bại, pháp bảo giữ nguyên +" + t.cap + "."); }
        menu(p);
    }

    // ---------- /khamngoc ----------
    void kham(Player p) {
        NguoiChoi n = pl.kho.lay(p.getUniqueId()); if (n == null) return;
        ItemStack tay = p.getInventory().getItemInMainHand(); ThongTin t = doc(tay);
        Menu m = new Menu(pl.menuEditor != null ? pl.menuEditor.tieuDe("khamngoc", "&8Khảm Linh Ngọc (/khamngoc)") : "&8Khảm Linh Ngọc (/khamngoc)", 5);
        if (t == null) m.dat(13, Menu.o(Material.BARRIER, "&cTay chính chưa cầm pháp bảo!", "&7Cầm pháp bảo rồi mở lại &f/khamngoc", "&7Chưa có? Luyện chế tại &f/phabao"));
        else {
            m.dat(4, tay.clone());
            long phi = pl.getConfig().getLong("phap-bao.phi-thao-ngoc", 20);
            for (int k = 0; k < Pham.TIEN.oKham; k++) {
                int vt = k;
                if (k >= t.pham.oKham) m.dat(11 + k, Menu.o(Material.BLACK_STAINED_GLASS_PANE, "&8Ô bị phong ấn", "&7Phẩm chất cao hơn có nhiều ô hơn"));
                else if (k >= t.ngoc.size()) m.dat(11 + k, Menu.o(Material.LIME_STAINED_GLASS_PANE, "&aÔ trống", "&7Chọn linh ngọc bên dưới để khảm"));
                else m.dat(11 + k, Menu.themDong(t.ngoc.get(k).tao(1), "", "&7Phí tháo: &b" + phi + " hạ phẩm LT", "&eBấm để tháo, nhận lại ngọc"), c -> {
                    ItemStack i = dungMon(p, t); if (i == null || !pl.truTien(p, n, phi, "LINH_THACH")) return;
                    List<VatPham> ng = new ArrayList<>(t.ngoc); VatPham v = ng.remove(vt);
                    thay(p, n, i, new ThongTin(t.loai, t.pham, t.cap, ng, t.id)); pl.cho(p, v.tao(1));
                    T.gui(p, "&aĐã tháo " + v.ten + "&a."); kham(p);
                });
            }
            int o = 29;
            for (VatPham v : VatPham.values()) {
                if (!v.laNgoc()) continue;
                int co = pl.demVatPham(p, v);
                m.dat(o++, Menu.themDong(v.tao(1), "", "&7Đang có: &f" + co, co > 0 ? "&eBấm để khảm" : "&8Rơi từ quái, quặng quý hoặc ngưng tụ ở /phabao"), c -> {
                    ItemStack i = dungMon(p, t); if (i == null) return;
                    if (t.ngoc.size() >= t.pham.oKham) { T.gui(p, "&cHết ô khảm, hãy tháo bớt ngọc."); return; }
                    if (!pl.truVatPham(p, v, 1)) { T.gui(p, "&cKhông có " + v.ten + "&c."); return; }
                    List<VatPham> ng = new ArrayList<>(t.ngoc); ng.add(v);
                    thay(p, n, i, new ThongTin(t.loai, t.pham, t.cap, ng, t.id));
                    HieuUng.nangCapThanh(p, 3); T.gui(p, "&aĐã khảm " + v.ten + "&a."); kham(p);
                });
            }
        }
        m.dat(40, Menu.o(Material.ARROW, "&b← Pháp Bảo Các"), c -> menu(p));
        pl.giaoDien.vien(m, 5);
        if (pl.menuEditor != null) pl.menuEditor.apDung("khamngoc", m, p);
        p.openInventory(m.getInventory());
    }
}
