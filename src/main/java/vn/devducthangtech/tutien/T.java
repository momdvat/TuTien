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
    private static final String[] DV = {"K", "M", "B", "T"};
    /** Số gọn cho chỉ số tu tiên: 12.3K, 4.56M, 7.89B, 1.2T rồi tới 3.4e+28. */
    static String soLon(double d) {
        double a = Math.abs(d); if (Double.isNaN(d)) return "0"; if (a < 10_000) return so(d);
        if (a >= 1e15) return String.format(Locale.US, "%.2e", d);
        int i = -1; while (a >= 999.5 && i < 3) { a /= 1000; i++; }
        String s = String.format(Locale.US, a >= 100 ? "%.0f" : a >= 10 ? "%.1f" : "%.2f", a); return (d < 0 ? "-" : "") + s + DV[i];
    }
    /** Hệ số nhân: hai số lẻ khi còn nhỏ, gọn khi lớn. */
    static String heSo(double d) { return Math.abs(d) < 1000 ? String.format(Locale.US, "%.2f", d) : soLon(d); }
    static String so(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "0";
        if (Math.abs(d) >= 1e15) return soLon(d);
        return Math.abs(d - Math.rint(d)) < 0.05 ? String.format(Locale.US, "%,.0f", d) : String.format(Locale.US, "%,.1f", d);
    }
}
