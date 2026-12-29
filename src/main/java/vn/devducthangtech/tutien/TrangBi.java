package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import java.util.*;

/** Trang bị Luyện Khí: Đồ Da + Kiếm Gỗ siêu buff chỉ số bằng plugin, nâng cấp +0 -> +10. */
final class TrangBi {
    static NamespacedKey KEY_LOAI;
    static NamespacedKey KEY_PHAM;
    static NamespacedKey KEY_CAP;

    static final int CAP_MAX = 10;

    enum Loai {
        KIEM_GO(Material.WOODEN_SWORD, "Kiếm Gỗ Luyện Khí", true, 0, 8.0, 0, 10, 6.0, 3.0),
        MU_DA(Material.LEATHER_HELMET, "Mão Da Luyện Khí", false, 6.0, 0, 3.0, 15, 0, 0),
        AO_DA(Material.LEATHER_CHESTPLATE, "Đạo Bào Da Luyện Khí", false, 14.0, 0, 6.0, 30, 0, 0),
        QUAN_DA(Material.LEATHER_LEGGINGS, "Hộ Thối Da Luyện Khí", false, 10.0, 0, 4.5, 20, 0, 0),
        GIAY_DA(Material.LEATHER_BOOTS, "Linh Hài Da Luyện Khí", false, 6.0, 0, 3.0, 15, 0, 0);

        final Material mat;
        final String ten;
        final boolean vuKhi;
        final double hp, satThuong, phongNgu, linhLuc, chiMang, hutMau;

        Loai(Material mat, String ten, boolean vuKhi, double hp, double satThuong, double phongNgu, double linhLuc, double chiMang, double hutMau) {
            this.mat = mat; this.ten = ten; this.vuKhi = vuKhi;
            this.hp = hp; this.satThuong = satThuong; this.phongNgu = phongNgu;
            this.linhLuc = linhLuc; this.chiMang = chiMang; this.hutMau = hutMau;
        }
    }

    enum Pham {
        HA("Hạ Phẩm", "&b", 1.0, Color.fromRGB(80, 180, 210)),
        TRUNG("Trung Phẩm", "&d", 1.6, Color.fromRGB(165, 95, 220)),
        THUONG("Thượng Phẩm", "&5", 2.4, Color.fromRGB(115, 40, 185)),
        CUC("Cực Phẩm", "&6&l", 3.6, Color.fromRGB(245, 185, 45));

        final String ten, mau;
        final double heSo;
        final Color color;

        Pham(String ten, String mau, double heSo, Color color) {
            this.ten = ten; this.mau = mau; this.heSo = heSo; this.color = color;
        }
    }

    record ChiSoTrangBi(double hp, double satThuong, double phongNgu, double linhLuc, double chiMang, double hutMau, int soManhGiap) {
        boolean duBo() { return soManhGiap >= 4; }
    }

    private TrangBi() {}

    static ItemStack tao(Loai loai, Pham pham, int cap) {
        cap = Math.max(0, Math.min(CAP_MAX, cap));
        ItemStack i = new ItemStack(loai.mat);
        capNhatMeta(i, loai, pham, cap);
        return i;
    }

    static void capNhatMeta(ItemStack i, Loai loai, Pham pham, int cap) {
        ItemMeta m = i.getItemMeta();
        if (m == null) return;
        double hs = pham.heSo * (1.0 + cap * 0.22);
        String dauCap = cap > 0 ? " &e+" + cap : "";
        m.setDisplayName(T.c(pham.mau + loai.ten + " &7(" + pham.ten + ")" + dauCap));
        List<String> lore = new ArrayList<>();
        lore.add(T.c("&8✦ Pháp Khí Luyện Khí (Plugin Buff)"));
        lore.add(T.c("&7Phẩm cấp: " + pham.mau + pham.ten + (cap > 0 ? " &7| Cường hóa: &e+" + cap + "/" + CAP_MAX : "")));
        lore.add("");
        if (loai.satThuong > 0) lore.add(T.c("&c⚔ Sát thương cộng thêm: &f+" + T.so(loai.satThuong * hs)));
        if (loai.chiMang > 0) lore.add(T.c("&e✦ Tỉ lệ chí mạng: &f+" + T.so(Math.min(55, loai.chiMang * (1 + cap * 0.12) * Math.sqrt(pham.heSo))) + "%"));
        if (loai.hutMau > 0) lore.add(T.c("&d❤ Hút máu: &f+" + T.so(Math.min(25, loai.hutMau * (1 + cap * 0.1))) + "%"));
        if (loai.hp > 0) lore.add(T.c("&c❤ Máu tối đa: &f+" + T.so(loai.hp * hs)));
        if (loai.phongNgu > 0) lore.add(T.c("&9🛡 Phòng ngự: &f+" + T.so(loai.phongNgu * hs) + "%"));
        if (loai.linhLuc > 0) lore.add(T.c("&b✧ Linh lực tối đa: &f+" + T.so(loai.linhLuc * hs)));
        lore.add("");
        if (!loai.vuKhi) lore.add(T.c("&aBộ 4 món Giáp Da: &7+15 Máu | +8% Phòng Ngự | Hào quang"));
        lore.add(T.c("&7Nâng cấp bằng &ePhù Nâng Cấp &7tại &f/nangcap"));
        m.setLore(lore);
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        if (pham.ordinal() >= 1 || cap >= 3) {
            Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
            if (glow != null) m.addEnchant(glow, 1, true);
        }
        if (m instanceof LeatherArmorMeta lm) {
            lm.setColor(pham.color);
        }
        m.getPersistentDataContainer().set(KEY_LOAI, PersistentDataType.STRING, loai.name());
        m.getPersistentDataContainer().set(KEY_PHAM, PersistentDataType.STRING, pham.name());
        m.getPersistentDataContainer().set(KEY_CAP, PersistentDataType.INTEGER, cap);
        i.setItemMeta(m);
    }

    static boolean laTrangBi(ItemStack i) { return loai(i) != null; }

    static Loai loai(ItemStack i) {
        if (i == null || i.getType() == Material.AIR || !i.hasItemMeta()) return null;
        String s = i.getItemMeta().getPersistentDataContainer().get(KEY_LOAI, PersistentDataType.STRING);
        if (s == null) return null;
        try { return Loai.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    static Pham pham(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return Pham.HA;
        String s = i.getItemMeta().getPersistentDataContainer().get(KEY_PHAM, PersistentDataType.STRING);
        if (s == null) return Pham.HA;
        try { return Pham.valueOf(s); } catch (IllegalArgumentException e) { return Pham.HA; }
    }

    static int cap(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return 0;
        return i.getItemMeta().getPersistentDataContainer().getOrDefault(KEY_CAP, PersistentDataType.INTEGER, 0);
    }

    static ChiSoTrangBi congDon(Player p) {
        if (p == null) return new ChiSoTrangBi(0, 0, 0, 0, 0, 0, 0);
        double hp = 0, st = 0, pn = 0, ll = 0, cm = 0, hm = 0;
        int giap = 0;
        PlayerInventory inv = p.getInventory();
        ItemStack[] slots = {inv.getItemInMainHand(), inv.getHelmet(), inv.getChestplate(), inv.getLeggings(), inv.getBoots()};
        for (int idx = 0; idx < slots.length; idx++) {
            ItemStack it = slots[idx];
            Loai l = loai(it);
            if (l == null) continue;
            if (idx == 0 && !l.vuKhi) continue;
            if (idx > 0 && l.vuKhi) continue;
            Pham ph = pham(it);
            int c = cap(it);
            double hs = ph.heSo * (1.0 + c * 0.22);
            hp += l.hp * hs;
            st += l.satThuong * hs;
            pn += l.phongNgu * hs;
            ll += l.linhLuc * hs;
            if (l.chiMang > 0) cm += Math.min(55, l.chiMang * (1 + c * 0.12) * Math.sqrt(ph.heSo));
            if (l.hutMau > 0) hm += Math.min(25, l.hutMau * (1 + c * 0.1));
            if (!l.vuKhi) giap++;
        }
        if (giap >= 4) {
            hp += 15;
            pn += 8;
        }
        // Pháp bảo ở tay chính/tay phụ đi chung đường ống chỉ số với trang bị
        PhaBao.ChiSo pb = PhaBao.congDon(p);
        hp += pb.hp(); st += pb.satThuong(); pn += pb.phongNgu(); ll += pb.linhLuc(); cm += pb.chiMang(); hm += pb.hutMau();
        return new ChiSoTrangBi(hp, st, Math.min(60, pn), ll, Math.min(75, cm), Math.min(35, hm), giap);
    }
}
