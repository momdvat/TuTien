package vn.devducthangtech.tutien;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import java.util.Locale;

/** Tiện ích chữ và số. */
final class T {
    static final String TIEN_TO = "&8[&bTu Tiên&8] &7";
    private T() {}
    static String c(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    static void gui(CommandSender p, String s) { p.sendMessage(c(TIEN_TO + s)); }
    static String so(double d) {
        return Math.abs(d - Math.rint(d)) < 0.05 ? String.format(Locale.US, "%,.0f", d) : String.format(Locale.US, "%,.1f", d);
    }
}
