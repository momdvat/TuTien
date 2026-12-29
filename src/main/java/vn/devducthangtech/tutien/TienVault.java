package vn.devducthangtech.tutien;

import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Cầu nối Vault / VaultUnlocked. Luôn hỏi lại provider vì plugin kinh tế (EssentialsX...) có thể đăng ký muộn. */
final class TienVault implements Tien {
    private RegisteredServiceProvider<Economy> reg() {
        return Bukkit.getServicesManager().getRegistration(Economy.class);
    }
    private Economy eco() {
        RegisteredServiceProvider<Economy> r = reg();
        return r == null ? null : r.getProvider();
    }
    public boolean co() { return eco() != null; }
    public double du(Player p) { Economy e = eco(); return e == null ? 0 : Math.max(0, e.getBalance(p)); }
    public boolean tru(Player p, double x) {
        if (x <= 0) return true;
        Economy e = eco();
        return e != null && e.has(p, x) && e.withdrawPlayer(p, x).transactionSuccess();
    }
    public boolean cong(Player p, double x) {
        if (x <= 0) return true;
        Economy e = eco();
        return e != null && e.depositPlayer(p, x).transactionSuccess();
    }
    public String rank(Player p) {
        RegisteredServiceProvider<Chat> r = Bukkit.getServicesManager().getRegistration(Chat.class);
        if (r == null || r.getProvider() == null) return "";
        String s = r.getProvider().getPlayerPrefix(p);
        return s == null ? "" : s;
    }
    public String ten() {
        Economy e = eco();
        if (e == null) return "tiền";
        String n = e.currencyNamePlural();
        return (n == null || n.isBlank()) ? "tiền" : n;
    }
    public String nguon() {
        Economy e = eco();
        return e == null ? "Vault (chưa có Economy provider)" : e.getName();
    }
}
