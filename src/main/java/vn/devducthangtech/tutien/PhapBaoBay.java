package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/** Pháp bảo trong 4 ô trang bị bay sau lưng, lượn quanh người (v1.20.0). Mỗi 2 tick đặt lại vị trí, client tự nội suy cho mượt. */
final class PhapBaoBay {
    enum QuyDao { SAU_LUNG_NGHIENG, QUY_DAO_TRON, SO_TAM_HO_CHU, VONG_HAO_QUANG, LECH_VAI, DUOI_GOT, QUANH_NGUC }
    private static final class Mon { String ma; List<Phan> b = new ArrayList<>(); double hien; Location den; double phong = 1; int tu, het; }
    private static final class Bo { World w; Location cu; double yaw, nghieng; final Mon[] mon = new Mon[4]; }
    private static final class XemThu { String ma; int o, het; }

    private final TuTienPlugin pl; private final Map<UUID, Bo> ds = new HashMap<>(); private final Map<UUID, XemThu> thu = new HashMap<>();
    private BukkitTask viec; private int t, tong;
    PhapBaoBay(TuTienPlugin pl) { this.pl = pl; viec = Bukkit.getScheduler().runTaskTimer(pl, this::nhip, 2, 2); }

    static QuyDao quyDao(String ma, int o) {
        return switch (ma) {
            case "THAI_CUC_BAN", "NGU_SAC_PHIEN" -> QuyDao.VONG_HAO_QUANG;
            case "CUU_PHAM_LIEN_DAI" -> QuyDao.DUOI_GOT;
            case "HUYEN_VU_PHIEN" -> QuyDao.QUANH_NGUC;
            case "TRU_TIEN_KIEM_ANH", "TU_DIEN_PHI_LUAN", "DOAT_MENH_TIEN" -> QuyDao.SAU_LUNG_NGHIENG;
            default -> o == 0 ? QuyDao.SAU_LUNG_NGHIENG : o == 1 ? QuyDao.SO_TAM_HO_CHU : o == 2 ? QuyDao.QUY_DAO_TRON : QuyDao.LECH_VAI;
        };
    }
    private boolean bat() { return pl.getConfig().getBoolean("phap-bao-bay.bat", true); }

    // ---------- phản ứng khi tung chiêu ----------
    /** Món ở ô o bay tới den (null = trước ngực), phóng to phong lần trong nhip tick rồi lượn về. phong = 0: nhập vào pháp tướng lớn của chiêu. */
    void phanUng(Player p, String ma, Location den, double phong, int nhip) {
        Bo x = ds.get(p.getUniqueId()); if (x == null) return;
        for (Mon m : x.mon) if (m != null && m.ma.equals(ma)) { m.den = den == null ? null : den.clone(); m.phong = phong; m.tu = t; m.het = t + Math.max(20, nhip); }
    }
    void xemThu(Player p, String ma, int o, int giay) { XemThu x = new XemThu(); x.ma = ma; x.o = o; x.het = t + giay * 20; thu.put(p.getUniqueId(), x); }

    // ---------- vòng lặp ----------
    private void nhip() {
        t += 2;
        for (UUID u : new ArrayList<>(ds.keySet())) if (Bukkit.getPlayer(u) == null) xoa(u);
        for (Player p : Bukkit.getOnlinePlayers()) {
            NguoiChoi n = pl.kho.lay(p.getUniqueId());
            if (n == null || !bat() || p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.isInvisible() || p.isSleeping()) { xoa(p.getUniqueId()); continue; }
            try { mot(p, n); } catch (RuntimeException | LinkageError e) { pl.getLogger().log(java.util.logging.Level.WARNING, "Pháp bảo bay của " + p.getName() + " lỗi", e); xoa(p.getUniqueId()); }
        }
    }
    private void mot(Player p, NguoiChoi n) {
        UUID id = p.getUniqueId(); Bo x = ds.get(id); XemThu xt = thu.get(id); if (xt != null && t >= xt.het) { thu.remove(id); xt = null; }
        if (x != null && x.w != p.getWorld()) { xoa(id); x = null; }
        String[] ma = new String[4]; boolean co = false;
        for (int o = 0; o < 4; o++) {
            OTrangBi.Mon m = n.tatBay ? null : OTrangBi.monO(n, o); ma[o] = m == null || o == 1 && pl.phapKhi.dangHoChu(id) ? null : m.ma();
            if (xt != null && xt.o == o) ma[o] = xt.ma;
            co |= ma[o] != null;
        }
        if (!co) { if (x != null) xoa(id); return; }
        Location g = p.getLocation();
        if (x == null) { x = new Bo(); x.w = p.getWorld(); x.cu = g; x.yaw = g.getYaw(); ds.put(id, x); }
        double toc = Math.min(3, g.distance(x.cu)) / 2; x.cu = g; double lech = ((g.getYaw() - x.yaw) % 360 + 540) % 360 - 180; x.yaw += lech * 0.45;
        x.nghieng += (Math.min(0.75, toc * 1.5) - x.nghieng) * 0.3;
        double r = Math.toRadians(x.yaw); Vector nhin = new Vector(-Math.sin(r), 0, Math.cos(r)), sau = nhin.clone().multiply(-1), a = phai(nhin);
        for (int o = 0; o < 4; o++) {
            Mon m = x.mon[o];
            if (m != null && !m.ma.equals(ma[o])) { bo(m); m = x.mon[o] = null; }
            if (ma[o] == null) continue;
            if (m == null) { if (tong > pl.getConfig().getInt("phap-bao-bay.toi-da-vat", 900)) continue; m = x.mon[o] = tao(ma[o], g); }
            dat(p, n, x, m, o, g, nhin, sau, a, toc);
        }
    }
    private Mon tao(String ma, Location l) {
        Mon m = new Mon(); m.ma = ma; Location o = l.clone().add(0, 1, 0); o.setYaw(0); o.setPitch(0); float xa = (float) Math.max(0.3, Math.min(3, pl.getConfig().getDouble("phap-bao-bay.tam-nhin", 48) / 64));
        m.b = MoHinh.dung(ma, (mat, sang) -> {
            ItemDisplay d = o.getWorld().spawn(o, ItemDisplay.class, e -> {
                e.setItemStack(new ItemStack(mat)); e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE); e.setPersistent(false); e.setBillboard(Display.Billboard.FIXED); e.setBrightness(new Display.Brightness(15, 15)); e.setViewRange(xa);
                e.setTeleportDuration(2); e.setInterpolationDuration(2); e.addScoreboardTag("tt_phap_bao_bay"); e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
                if (sang >= 0) { e.setGlowing(true); e.setGlowColorOverride(Color.fromRGB(sang)); }
            });
            tong++; return new Vat(d, mat.name().endsWith("_SWORD") || mat.name().endsWith("_AXE"));
        });
        return m;
    }
    private void dat(Player p, NguoiChoi n, Bo x, Mon m, int o, Location g, Vector nhin, Vector sau, Vector a, double toc) {
        m.hien = Math.min(1, m.hien + 0.12); double nhun = 0.05 * Math.sin(t * 0.08 + o), thap = p.isSneaking() ? -0.25 : 0, co = 1; Quaternionf q = nhin(sau).rotateX((float) x.nghieng); Location l;
        switch (quyDao(m.ma, o)) {
            case SAU_LUNG_NGHIENG -> {
                boolean cap = m.ma.equals("TRU_TIEN_KIEM_ANH") || m.ma.equals("TU_DIEN_PHI_LUAN"); l = cong(cong(g, sau, (cap ? 0.42 : 0.62) + x.nghieng * 0.3), 0, 1.3 + nhun + thap, 0);
                if (m.ma.equals("VAN_HON_PHIEN") || m.ma.equals("VAN_KIEM_HAP")) q.rotateZ(0.3f);
            }
            case VONG_HAO_QUANG -> { l = cong(cong(g, sau, 0.5 + x.nghieng * 0.3), 0, (m.ma.equals("NGU_SAC_PHIEN") ? 1.45 : 1.85) + nhun + thap, 0); if (o == 0) co = 1.25; }
            case QUY_DAO_TRON -> { double goc = t * 0.07; l = tron(g, 1.4, goc, 1.05 + 0.12 * Math.sin(goc * 2) + thap); q = quayY(Math.PI / 2 - goc); }
            case QUANH_NGUC -> { l = cong(g, 0, 1.1 + thap, 0); q = new Quaternionf(); }
            case SO_TAM_HO_CHU -> { double goc = t * 0.06; l = cong(cong(cong(g, a, Math.sin(goc) * 1.15), sau, 0.55 + 0.22 * Math.cos(goc * 2)), 0, 1.75 + 0.25 * Math.sin(goc * 2) + thap, 0); q.rotateZ((float) (0.55 * Math.sin(goc))); }
            case DUOI_GOT -> { l = cong(g, 0, 0.08, 0); q = new Quaternionf(); co = 1.25; }
            default -> l = cong(cong(cong(g, a, -0.95), sau, 0.2), 0, 1.75 + nhun * 1.6 + thap, 0);
        }
        if (m.het > t) { // đang thi triển: lao tới đích rồi lượn về
            double kk = em(Math.min(1, Math.min((t - m.tu) / 6.0, (m.het - t) / 12.0))); Location den = m.den == null || m.den.getWorld() != g.getWorld() ? cong(cong(g, nhin, 1.7), 0, 1.4, 0) : m.den; l = noi(l, den, kk); co *= 1 + (m.phong - 1) * kk;
        }
        co *= em(m.hien) * pl.getConfig().getDouble("phap-bao-bay.ti-le", 1.0);
        MoHinh.dong(m.ma, m.b, t, n.honLuc); ghep(m.b, l, MoHinh.quayMat(q, m.ma, t), co);
        if (toc > 0.2 && t % 4 == 0) { mau(l, MoHinh.mau(m.ma), 1.3f); mau(cong(l, sau, 0.4), MoHinh.mau(m.ma), 0.9f); }
        else if (t % 20 == o * 4) mau(cong(l, 0, 0.3, 0), MoHinh.mau(m.ma), 0.8f);
    }
    private void bo(Mon m) { for (Phan f : m.b) { f.v().bo(); tong--; } m.b.clear(); }
    void xoa(UUID id) { Bo x = ds.remove(id); if (x != null) for (Mon m : x.mon) if (m != null) bo(m); }
    void ra(UUID id) { xoa(id); thu.remove(id); }
    int tongVat() { return tong; }
    void tatHet() { if (viec != null) { viec.cancel(); viec = null; } for (UUID u : new ArrayList<>(ds.keySet())) xoa(u); thu.clear(); }
}
