package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import java.util.ArrayList;
import java.util.List;

/** Công pháp nhập môn (nhận khi xong nhiệm vụ chọn lưu phái) và Công pháp chuyển tu (mua tại Tàng Kinh Các). */
final class CongPhap {
    static NamespacedKey KEY_PATH;
    static NamespacedKey KEY_RESPEC;

    private CongPhap() {}

    static ItemStack tao(LuuPhai path, boolean chuyenTu) {
        ItemStack it = new ItemStack(chuyenTu ? Material.ENCHANTED_BOOK : Material.BOOK, 1);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        String prefix = Lang.raw(chuyenTu ? "gongfa_respec_prefix" : "gongfa_prefix", chuyenTu ? "Chuyển tu" : "Nhập môn");
        m.setDisplayName(T.c(path.mau + "&l[" + prefix + "] " + path.tenCongPhap()));
        List<String> lore = new ArrayList<>();
        lore.add(T.c("&7" + Lang.raw("sb_path_label", "Lưu phái") + ": " + path.tenMau() + " " + PhePhai.cua(path).nhan()));
        lore.add(T.c("&7" + path.moTa()));
        lore.add("");
        if (chuyenTu) {
            lore.add(T.c("&e" + Lang.raw("gongfa_lore_respec", "Dùng để chuyển tu sang lưu phái này.")));
            lore.add(T.c("&c" + Lang.raw("gongfa_lore_warn", "Mất toàn bộ tu vi & linh lực, giữ nguyên căn cốt cường độ!")));
        } else {
            lore.add(T.c("&a" + Lang.raw("gongfa_lore_starter", "Công pháp nhập môn: chuột phải để lĩnh ngộ.")));
        }
        BoCongPhap bo = LuyenKhiMenu.boCua(path); lore.add(T.c("&7Mở khóa &f" + LuyenKhiMenu.congThuc(bo).size() + " &7pháp khí và bộ hộ thân cùng hệ"));
        lore.add(T.c("&8Chuột phải để sử dụng"));
        m.setLore(lore);
        Enchantment glow = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) m.addEnchant(glow, 1, true);
        m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        m.getPersistentDataContainer().set(KEY_PATH, PersistentDataType.STRING, path.name());
        m.getPersistentDataContainer().set(KEY_RESPEC, PersistentDataType.BYTE, (byte) (chuyenTu ? 1 : 0));
        it.setItemMeta(m);
        return it;
    }

    static LuuPhai layPath(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String s = it.getItemMeta().getPersistentDataContainer().get(KEY_PATH, PersistentDataType.STRING);
        return LuuPhai.tim(s);
    }

    static boolean laChuyenTu(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        Byte b = it.getItemMeta().getPersistentDataContainer().get(KEY_RESPEC, PersistentDataType.BYTE);
        return b != null && b == 1;
    }
}
