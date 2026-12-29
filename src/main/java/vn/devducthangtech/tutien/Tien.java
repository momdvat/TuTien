package vn.devducthangtech.tutien;

import org.bukkit.entity.Player;

/** Tiền server. Bản mặc định dùng khi không có Vault. */
interface Tien {
    default boolean co() { return false; }
    default double du(Player p) { return 0; }
    default boolean tru(Player p, double x) { return false; }
    default boolean cong(Player p, double x) { return false; }
    default String rank(Player p) { return ""; }
    default String ten() { return "tiền"; }
    default String nguon() { return "Không có"; }
}
