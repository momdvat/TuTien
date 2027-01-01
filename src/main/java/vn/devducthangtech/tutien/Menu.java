package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;
import java.util.function.Consumer;

/** Khung GUI: mỗi ô gắn một hành động, listener chặn mọi thao tác lấy đồ. */
final class Menu implements InventoryHolder {
    private final Inventory inv;
    final Map<Integer, Consumer<ClickType>> bam = new HashMap<>();
    java.util.function.BiConsumer<Integer, ClickType> bamO;
    /** Bấm vào túi đồ bên dưới menu: số ô túi và kiểu bấm. */
    java.util.function.BiConsumer<Integer, ClickType> bamTui;
    Menu(String ten, int hang) { inv = Bukkit.createInventory(this, hang * 9, T.c(ten)); }
    @Override public Inventory getInventory() { return inv; }
    void dat(int o, ItemStack i) { dat(o, i, null); }
    void dat(int o, ItemStack i, Consumer<ClickType> c) { inv.setItem(o, i); if (c == null) bam.remove(o); else bam.put(o, c); }
    static ItemStack o(Material m, String ten, String... dong) {
        ItemStack i = new ItemStack(m); ItemMeta t = i.getItemMeta();
        t.setDisplayName(T.c(ten));
        List<String> l = new ArrayList<>(); for (String s : dong) l.add(T.c(s));
        t.setLore(l); t.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        i.setItemMeta(t);
        return i;
    }
    static ItemStack themDong(ItemStack i, String... dong) {
        ItemMeta t = i.getItemMeta(); List<String> l = t.hasLore() ? new ArrayList<>(t.getLore()) : new ArrayList<>();
        for (String s : dong) l.add(T.c(s));
        t.setLore(l); i.setItemMeta(t);
        return i;
    }
}
