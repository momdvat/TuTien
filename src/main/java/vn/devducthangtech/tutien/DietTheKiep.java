package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import java.util.*;

import static vn.devducthangtech.tutien.PhapTuong.*;

/**
 * Diệt Thế Lôi Kiếp (v1.23.0): thiên kiếp Trúc Cơ lên Kim Đan. Trụ đủ 60 giây trong bán kính 100 khối là thành, không tung xúc xắc.
 *
 * HÌNH và LUẬT tách hẳn nhau.
 * - Hình: 100% tia sét THẬT của Minecraft (strikeLightningEffect) giáng dày đặc trên phạm vi rộng phủ kín bầu trời
 *   (không vẽ bằng BlockDisplay/model lôi), cộng vòng xoáy hạt tím quanh thân người độ kiếp và nền đất nứt cháy xém.
 * - Luật: sát thương chỉ tính ở lôi áp mỗi giây, các đòn có báo trước (Don, Tru) và một lượt quét kẻ đứng lạc mỗi giây.
 */
final class DietTheKiep {
    private static final double PI2 = Math.PI * 2;
    private static final int TIM = 0xB060FF, TIM_DAM = 0x7A2CE0, TRANG = 0xF0E8FF, DO = 0xFF2040, VANG = 0xFFD84A;
    private static final String[] TEN = {"&d&lKHAI KIẾP — VẠN LÔI TỀ PHÁT", "&c&lCUỒNG KIẾP — DƯƠNG LÔI BẠO TẠC", "&4&lCHUNG KIẾP — DIỆT THẾ THẦN LÔI"};
    private static final BarColor[] MAU_BAR = {BarColor.PURPLE, BarColor.RED, BarColor.WHITE};

    private final TuTienPlugin pl; private final Random r = new Random(); private int dangMo;
    DietTheKiep(TuTienPlugin pl) {
        this.pl = pl;
        SieuPham.boSungCauHinh(pl, "diet-the-kiep", "# ===== Diệt Thế Lôi Kiếp", "# ===== hết diệt thế lôi kiếp", "Diệt Thế Lôi Kiếp (thiên kiếp Kim Đan)");
    }
    boolean ap(NguoiChoi n) { return n.canhGioi == 2 && pl.getConfig().getBoolean("diet-the-kiep.bat", true); }
    private double so(String k, double md, double a, double b) { return Math.max(a, Math.min(b, pl.getConfig().getDouble("diet-the-kiep." + k, md))); }
    /** Số theo ba pha. Danh sách thiếu phần tử thì phần thiếu dùng mặc định. */
    private double[] ba(String k, double a, double b, double c, double tran) {
        List<Double> v = pl.getConfig().getDoubleList("diet-the-kiep." + k); double[] x = {a, b, c};
        for (int i = 0; i < 3 && i < v.size(); i++) x[i] = Math.max(0, Math.min(tran, v.get(i))); return x;
    }
    double banKinh() { return so("ban-kinh", 100, 30, 200); }
    int giayTong() { return (int) so("thoi-gian-giay", 60, 15, 600); }

    /** Một đạo lôi có sát thương: khóa chỗ trước rồi mới giáng, di chuyển kịp thì tránh được. */
    private record Don(Location l, int luc, double r, double pt) {}
    /** Cự lôi trụ: báo vòng đỏ rồi giáng cụm sét thật cực dày. */
    private static final class Tru { Location l; int bao, no = -1; double r; }

    final class Phien extends BukkitRunnable {
        final Player p; final NguoiChoi n; final Location tam; final World w; final BossBar bar;
        final double R = banKinh(), matDo = so("mat-do", 1, 0.1, 2.5);
        final int tong = giayTong() * 20;
        final double[] ap = ba("loi-ap", 0.8, 1.4, 2.2, 100), stTia = ba("sat-thuong-tia", 4, 6, 8, 100), stTru = ba("sat-thuong-cu-loi", 18, 25, 35, 100),
                nhipTia = ba("nhip-tia", 30, 20, 12, 1200), nhipTru = ba("nhip-cu-loi", 100, 60, 36, 1200), setThat = ba("set-that-moi-giay", 80, 140, 220, 400);
        final double luc = pl.luat.hpChuan(3, 1) * so("sat-thuong-vung", 0.5, 0, 100);
        final String diaHinh = String.valueOf(pl.getConfig().getString("diet-the-kiep.pha-dia-hinh", "gia")).toLowerCase(Locale.ROOT);
        final int tranPha = (int) so("toi-da-khoi-pha", 20000, 0, 200000), phaMoiTick = (int) so("khoi-pha-moi-tick", 60, 1, 400);
        final boolean vatNuoi = pl.getConfig().getBoolean("diet-the-kiep.danh-vat-nuoi", true);
        final List<Tru> tru = new ArrayList<>();
        final List<Don> don = new ArrayList<>(); final Deque<Block> choPha = new ArrayDeque<>(); final Deque<Integer> hoa = new ArrayDeque<>();
        List<Player> xem = List.of(); int t = -1, pha = -1, daPha; double m = 1, duSet; boolean xong;

        Phien(Player p, NguoiChoi n) {
            this.p = p; this.n = n; tam = p.getLocation().clone(); tam.setYaw(0); tam.setPitch(0); w = tam.getWorld();
            bar = Bukkit.createBossBar("", BarColor.PURPLE, BarStyle.SEGMENTED_12, BarFlag.CREATE_FOG, BarFlag.DARKEN_SKY);
        }
        private int phaLuc(int t) { return Math.min(2, t * 3 / tong); }
        private boolean song() { return !xong && p.isOnline() && !p.isDead(); }

        @Override public void run() {
            try { nhip(); }
            catch (RuntimeException | LinkageError e) {
                pl.getLogger().log(java.util.logging.Level.WARNING, "Diệt Thế Lôi Kiếp lỗi ở nhịp " + t + ", hủy kiếp không phạt", e);
                pl.doKiep.huy(p); T.gui(p, "&cThiên đạo nhiễu loạn, lôi kiếp tan. Ngươi không bị phạt, hãy thử lại.");
            }
        }
        private void nhip() {
            t++; if (!song()) return; // chết và thoát game đã có DoKiep.hong() lo
            if (p.getWorld() != w || ngang(p.getLocation()) > R) { pl.doKiep.hong(p, n, "bỏ chạy khỏi Diệt Thế Lôi Kiếp"); return; }
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) { pl.doKiep.hong(p, n, "rời khỏi chế độ sinh tồn"); return; }
            if (t >= tong) { pl.doKiep.thanh(p, n); return; }
            if (t % 20 == 0) giay(); int k = phaLuc(t); if (k != pha) doiPha(k);
            bar.setProgress(Math.max(0, Math.min(1, 1 - t / (double) tong)));
            // ---- luật ----
            if (t % 20 == 10) { danhChu(ap[k]); if (!song()) return; quetVung(); if (!song()) return; }
            if (nhipTia[k] >= 1 && t % (int) nhipTia[k] == 0) don.add(new Don(chan(p.getLocation()), t + 10, 2.2, stTia[k]));
            if (nhipTru[k] >= 1 && t > 20 && t % (int) nhipTru[k] == 0 && tong - t > 30) { truMoi(chan(p.getLocation()), 4.5 + k * 0.25); for (int i = 0; i < k; i++) truMoi(ngau(R), 6 + r.nextDouble() * 4); }
            for (Iterator<Don> it = new ArrayList<>(don).iterator(); it.hasNext(); ) { Don d = it.next(); if (t < d.luc) { if (t % 3 == 0) HieuUng.mauNhom(xem, cong(d.l, 0, 0.2, 0), DO, 1.6f, 8, d.r * 0.45, 0.05, d.r * 0.45); continue; } don.remove(d); giangTia(d); if (!song()) return; }
            for (Tru x : tru) { truNhip(x, k); if (!song()) return; }
            phaThat();
            // ---- hình ----
            hinh(k);
        }

        private double ngang(Location l) { return Math.hypot(l.getX() - tam.getX(), l.getZ() - tam.getZ()); }
        private Location chan(Location l) { Location x = l.clone(); x.setYaw(0); x.setPitch(0); x.setY(SieuPham.dat(w, x.getX(), x.getZ(), l.getY())); if (Math.abs(x.getY() - l.getY()) > 6) x.setY(l.getY()); return x; }
        private Location ngau(double b) { Location l = tron(tam, b * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0); l.setY(SieuPham.dat(w, l.getX(), l.getZ(), tam.getY())); return l; }
        /** Phân bố sét thật cực dày quanh người chơi lẫn phủ rộng toàn bộ vùng kiếp. */
        private Location diemLoi() {
            int chon = r.nextInt(100);
            Location goc = xem.isEmpty() ? tam : xem.get(r.nextInt(xem.size())).getLocation();
            Location l;
            if (chon < 45) {
                // Vòng gần-trung (2..32 khối): tạo màn lôi trắng rực dày đặc vây quanh tầm nhìn
                l = tron(goc, 2 + 30 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0);
            } else if (chon < 80) {
                // Vòng rộng (24..80 khối): phủ kín chân trời
                l = tron(goc, 24 + Math.min(56, R * 0.6) * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0);
            } else {
                // Toàn bộ vùng kiếp (0..R)
                return ngau(R);
            }
            if (ngang(l) > R) return ngau(R);
            l.setY(SieuPham.dat(w, l.getX(), l.getZ(), goc.getY()));
            return l;
        }
        private void tieng(Location l, String ten, float to, float cao) { for (Player q : xem) q.playSound(l, ten, to, cao); }

        private void giay() {
            xem = new ArrayList<>(); for (Player q : w.getPlayers()) if (ngang(q.getLocation()) <= R + 80) xem.add(q);
            for (Player q : new ArrayList<>(bar.getPlayers())) if (!xem.contains(q)) bar.removePlayer(q); for (Player q : xem) bar.addPlayer(q);
            double ms = 0; try { ms = Bukkit.getServer().getAverageTickTime(); } catch (LinkageError ignored) { }
            m = matDo * (ms > 45 ? 0.35 : ms > 35 ? 0.65 : 1) / Math.sqrt(Math.max(1, dangMo)); // máy chủ đuối thì bớt hình, luật giữ nguyên
            int con = (tong - t) / 20;
            bar.setTitle(T.c("&5&l⚡ DIỆT THẾ LÔI KIẾP &8— &c&lDiệt Thế Đại Tiên &f[" + con + "s] &7" + T.so(t / 20.0 * 99999) + " đạo lôi đã giáng"));
            if (con <= 5) for (Player q : xem) q.playSound(q.getLocation(), "block.bell.use", 2f, 0.5f + (5 - con) * 0.1f);
            pl.moiTruong.toiTroi(tam, R + 60, 45);
        }
        private void doiPha(int k) {
            pha = k; bar.setColor(MAU_BAR[k]);
            String[] phu = {"&7Mỗi giây 99.999 đạo lôi, trụ đủ &e" + tong / 20 + " giây&7!", "&7Cự lôi khóa thân, thấy &cvòng đỏ&7 thì tránh!", "&7Thiên khung sụp đổ, dốc hết hộ thể!"};
            for (Player q : xem) {
                q.sendTitle(T.c(TEN[k]), T.c(phu[k]), 5, 50, 15);
                q.playSound(q.getLocation(), "entity.wither.spawn", 1.6f, 0.5f); q.playSound(q.getLocation(), "entity.lightning_bolt.thunder", 2f, 0.5f); if (k == 2) q.playSound(q.getLocation(), "entity.ender_dragon.growl", 2f, 0.5f);
            }
            if (k == 2) Bukkit.broadcastMessage(T.c(T.TIEN_TO + "&4&l⚡ CHUNG KIẾP! &fBầu trời trên đầu " + p.getName() + " &csụp xuống, Diệt Thế Thần Lôi giáng lâm!"));
            nutDat(tam, 30 + k * 8, Math.max(20, (tong - t) / 20 + 5), 10 + k * 3); rung(tam, R);
        }

        // ==================== luật ====================
        /** pt = % máu tối đa. Đi qua sự kiện sát thương nên hộ thể, thuẫn, vật tổ, nội tại đều đỡ được. */
        private void danhChu(double pt) {
            if (pt <= 0 || !song()) return; if (n.tiLoiDan) pt *= 1 - pl.getConfig().getDouble("do-kiep.ti-loi-dan-giam", 30) / 100; if (n.coBuff("KHANG_KIEP")) pt *= 0.75; if (n.trucCoDan) pt *= 1 - so("truc-co-dan-giam", 10, 0, 90) / 100;
            p.setNoDamageTicks(0); pl.doKiep.dangGiang = true; try { p.damage(pl.mauToiDa(p) * pt / 100); } finally { pl.doKiep.dangGiang = false; }
        }
        /** Kẻ đứng lạc trong vùng: gần tâm thì Luyện Khí, Trúc Cơ tan xác; ra xa thì còn vài giây để chạy. Núp dưới mái, trong hang thì thoát. */
        private void quetVung() {
            if (luc <= 0) return; int dem = 0;
            for (Entity e : w.getNearbyEntities(tam, R, 100, R)) {
                if (!(e instanceof LivingEntity x) || !pl.thiTrien.trung(p, e) || e instanceof Player && t < 100) continue; double d = ngang(e.getLocation());
                if (d > R || !vatNuoi && !pl.sieuPham.dichThat(e) || !SieuPham.loThien(p, x)) continue; if (++dem > 80) break;
                double st = luc * pl.sieuPham.xaDan(d, R); if (d > R * 0.3) st = Math.min(st, pl.mauThucToiDa(x) * 0.12);
                x.setNoDamageTicks(0); x.damage(pl.raTim(x, st)); // không ghi công cho người độ kiếp: trời giết, không tính nghiệp lực
                if (dem <= 6) { setThat(e.getLocation()); HieuUng.hatNhom(xem, cong(e.getLocation(), 0, 1, 0), "ELECTRIC_SPARK", 20, 0.6, 0.8, 0.6, 0.3); }
            }
        }
        private void giangTia(Don d) {
            for (int i = 0; i < 3; i++) setThat(tron(d.l, i == 0 ? 0 : 0.9, r.nextDouble() * PI2, 0));
            HieuUng.hatNhom(xem, cong(d.l, 0, 0.5, 0), "ELECTRIC_SPARK", 40, d.r * 0.5, 0.6, d.r * 0.5, 0.5); HieuUng.hatNhom(xem, cong(d.l, 0, 0.5, 0), "EXPLOSION_LARGE", 2, 0.8, 0.3, 0.8, 0); tieng(d.l, "entity.generic.explode", 1.2f, 1.2f);
            if (cham(d.l, d.r)) danhChu(d.pt);
        }
        private boolean cham(Location l, double b) { Location o = p.getLocation(); return Math.hypot(o.getX() - l.getX(), o.getZ() - l.getZ()) <= b && Math.abs(o.getY() - l.getY()) < 12; }

        private void truMoi(Location l, double b) {
            Tru x = null; for (Tru y : tru) if (y.l == null) { x = y; break; }
            if (x == null) { if (tru.size() >= 9) return; x = new Tru(); tru.add(x); }
            x.l = l; x.r = b; x.bao = t + 24; x.no = -1; tieng(l, "block.beacon.activate", 2f, 0.6f);
        }
        private void truNhip(Tru x, int k) {
            if (x.l == null) return;
            if (x.no < 0) {
                if (t % 3 == 0) {
                    for (int i = 0; i < 20; i++) HieuUng.mauNhom(xem, tron(x.l, x.r, i * PI2 / 20 + t * 0.05, 0.3), DO, 2f, 1, 0, 0, 0); // vòng đỏ báo chỗ giáng
                    HieuUng.hatNhom(xem, cong(x.l, 0, 1.5, 0), "ELECTRIC_SPARK", 6, 0.25, 1.5, 0.25, 0.05);
                }
                if (t < x.bao) return; x.no = t;
                // Giáng một cụm sét thật cực dày tạo cột lôi trắng chói mắt (không dùng BlockDisplay)
                int cum = 10 + k * 4;
                for (int i = 0; i < cum; i++) setThat(tron(x.l, i == 0 ? 0 : x.r * 0.55 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0));
                HieuUng.hatNhom(xem, cong(x.l, 0, 2, 0), "FLASH", 1, 0, 0, 0, 0); HieuUng.hatNhom(xem, cong(x.l, 0, 1, 0), "EXPLOSION_HUGE", 4, x.r * 0.5, 0.5, x.r * 0.5, 0); HieuUng.hatNhom(xem, cong(x.l, 0, 1, 0), "ELECTRIC_SPARK", 120, x.r * 0.6, 2, x.r * 0.6, 1.2); HieuUng.hatNhom(xem, x.l, "LAVA", 16, x.r * 0.5, 0.3, x.r * 0.5, 0);
                tieng(x.l, "entity.generic.explode", 4f, 0.5f); tieng(x.l, "entity.warden.sonic_boom", 3f, 0.6f); tieng(x.l, "entity.lightning_bolt.impact", 4f, 0.5f);
                for (int i = 0; i < 3; i++) pl.moiTruong.vangDa(cong(tron(x.l, x.r * 0.7, r.nextDouble() * PI2, 0), 0, 0.8, 0));
                rung(x.l, 28); if (hoa.size() < 9) nutDat(x.l, x.r + 3, 12, 6); hoThat(x.l, x.r * 0.75);
                if (k > 0) for (int i = 0; i < 3 + k * 2; i++) { Location l = tron(x.l, x.r + 2 + r.nextDouble() * 6, r.nextDouble() * PI2, 0); don.add(new Don(chan(l), t + 8 + i * 3, 2.4, stTia[k] * 0.7)); } // nổ dây chuyền
                if (cham(x.l, x.r)) danhChu(stTru[k]); return;
            }
            int s = t - x.no;
            if (s <= 6 && s % 2 == 0) for (int i = 0; i < 3 + k; i++) setThat(tron(x.l, x.r * 0.5 * Math.sqrt(r.nextDouble()), r.nextDouble() * PI2, 0));
            if (s <= 12) for (int i = 0; i < 18; i++) HieuUng.mauNhom(xem, tron(x.l, x.r + s * 1.4, i * PI2 / 18 + s * 0.2, 0.5), i % 2 == 0 ? TRANG : TIM, 3f, 2, 0.5, 0.3, 0.5); // sóng nổ
            if (s >= 15) x.l = null;
        }

        // ---------- địa hình ----------
        /** Nứt đất, cháy xém bằng khối GIẢ gửi riêng cho người xem: hết giờ tự liền lại, máy chủ không đổi khối nào. */
        private void nutDat(Location g, double b, int nhip, int khe) {
            if (diaHinh.equals("tat")) return; double lech = r.nextDouble() * PI2; hoa.add(t + nhip * 20);
            pl.moiTruong.hoa(p, g, b, 0, nhip, (x, z) -> {
                double d = Math.hypot(x, z), a = Math.atan2(z, x) + lech + 0.35 * Math.sin(d * 0.55), f = Math.abs(Math.sin(a * khe / 2.0)) * Math.max(1, d); // khoảng cách gần đúng tới khe nứt gần nhất
                if (d < 3.0 || f < 0.9 * khe / 2.0 * (1 - d / b)) return r.nextInt(2) == 0 ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
                return r.nextDouble() < 0.6 * (1 - d / b) ? r.nextBoolean() ? Material.BLACKSTONE : Material.BLACK_CONCRETE_POWDER : null;
            });
        }
        /** Hố nổ THẬT, chỉ chạy khi pha-dia-hinh: that. Khối xếp hàng rồi phá dần mỗi tick. */
        private void hoThat(Location g, double b) {
            if (!diaHinh.equals("that")) return; int k = (int) Math.ceil(b);
            for (int x = -k; x <= k; x++) for (int z = -k; z <= k; z++) for (int y = k; y >= -k; y--) if (x * x + z * z + y * y * 2 <= b * b && daPha + choPha.size() < tranPha) { Location l = cong(g, x, y, z); if (w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) choPha.add(l.getBlock()); }
        }
        private void phaThat() {
            for (int i = 0; i < phaMoiTick && !choPha.isEmpty(); i++) {
                Block b = choPha.poll(); if (b.isEmpty() || b.isLiquid() || !PhapThien.coThePha(b.getType()) || b.getType().getHardness() >= 50 || b.getState(false) instanceof TileState || pl.khongGian.trongVungBaoVe(b.getLocation()) || !pl.phapThien.duocPha(p, b)) continue;
                Block duoi = b.getRelative(0, -1, 0); b.setType(Material.AIR, false); daPha++;
                if (choPha.peek() != null && !choPha.peek().equals(duoi) && duoi.getType().isOccluding() && r.nextInt(3) == 0 && !(duoi.getState(false) instanceof TileState) && PhapThien.coThePha(duoi.getType()) && pl.phapThien.duocPha(p, duoi)) duoi.setType(r.nextInt(4) == 0 ? Material.CRYING_OBSIDIAN : Material.BLACKSTONE, false);
            }
        }

        // ==================== hình ====================
        /** Rung màn hình bằng động tác giật khi trúng đòn, không gây sát thương. */
        private void rung(Location l, double b) { try { for (Player q : xem) if (q.getLocation().distanceSquared(l) < b * b) q.playHurtAnimation(r.nextFloat() * 360); } catch (LinkageError ignored) { } }
        private void setThat(Location l) { if (w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) w.strikeLightningEffect(l); }
        private void hinh(int k) {
            while (!hoa.isEmpty() && hoa.peek() <= t) hoa.poll();
            // Mưa sét THẬT dày đặc phủ kín bầu trời và phạm vi rộng
            for (duSet += setThat[k] * m / 20.0; duSet >= 1; duSet--) {
                Location l = diemLoi();
                setThat(l);
                if (r.nextInt(6) == 0) HieuUng.hatNhom(xem, cong(l, 0, 0.4, 0), "ELECTRIC_SPARK", 6, 0.7, 0.4, 0.7, 0.35);
            }
            // Vòng xoáy lôi tím dày đặc quanh chân người độ kiếp + cột tử khí thẳng lên trời
            if (t % 2 == 0) {
                Location o = p.getLocation();
                for (int i = 0; i < 16; i++) {
                    double a = i * PI2 / 16 + t * 0.14;
                    HieuUng.hatNhom(xem, tron(o, 2.8 + 0.6 * Math.sin(t * 0.25 + i), a, 0.35), "SPELL_WITCH", 2, 0.25, 0.15, 0.25, 0.02);
                    HieuUng.mauNhom(xem, tron(o, 4.2 + 0.8 * Math.cos(t * 0.2 + i), -a, 0.25), i % 2 == 0 ? TIM : TIM_DAM, 2.4f, 1, 0.2, 0.1, 0.2);
                }
                HieuUng.hatNhom(xem, cong(o, 0, 4.5, 0), "SPELL_WITCH", 6, 0.35, 4.0, 0.35, 0.04);
            }
            if (t % 8 == 0) HieuUng.hatNhom(xem, ngau(R * 0.6), "CAMPFIRE_COSY_SMOKE", 3, 5, 0.6, 5, 0.02);
            if (t % 20 == 0 && !xem.isEmpty()) for (Player q : xem) { Location l = q.getLocation().add(r.nextGaussian() * 18, 10, r.nextGaussian() * 18); q.playSound(l, "entity.generic.explode", 0.9f + k * 0.3f, 0.5f + r.nextFloat() * 0.35f); }
            if (k == 2 && t % 16 == 0) rung(p.getLocation(), 40);
        }

        void tat() { if (xong) return; xong = true; dangMo--; try { cancel(); } catch (IllegalStateException ignored) { } bar.removeAll(); don.clear(); choPha.clear(); }
    }

    Phien mo(Player p, NguoiChoi n) { Phien x = new Phien(p, n); dangMo++; x.runTaskTimer(pl, 1, 1); return x; }

    /** Dị tượng khi thành: mây tan, kim quang rọi thẳng xuống, sóng vàng đẩy lùi vạn vật. */
    void diTuong(Player p) {
        Location g = PhapThuat.san(p.getLocation()); World w = g.getWorld(); List<Player> xem = new ArrayList<>(); for (Player q : w.getPlayers()) if (q.getLocation().distanceSquared(g) < 180 * 180) xem.add(q);
        for (Player q : xem) { q.playSound(q.getLocation(), "ui.toast.challenge_complete", 2f, 0.6f); q.playSound(q.getLocation(), "block.beacon.power_select", 2f, 0.5f); q.playSound(q.getLocation(), "entity.generic.explode", 2f, 0.5f); }
        for (Entity e : w.getNearbyEntities(g, 40, 30, 40)) if (e instanceof LivingEntity x && pl.thiTrien.trung(p, e)) { Vector v = e.getLocation().toVector().subtract(g.toVector()).setY(0); PhapThuat.day(x, (v.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : v.normalize()).multiply(2.4).setY(0.7)); }
        p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 160, 0, false, false, false));
        pl.phapThuat.pt.dien(p, null, 160, c -> {
            if (c.t == 0) { for (Material m : new Material[]{Material.GOLD_BLOCK, Material.SHROOMLIGHT, Material.YELLOW_STAINED_GLASS}) c.vat(m, g, m == Material.GOLD_BLOCK ? VANG : -1); c.chu("滅世大仙", VANG, g); for (Vat v : c.vat) if (v.d != null) v.d.setViewRange(8f); HieuUng.hatNhom(xem, cong(g, 0, 2, 0), "FLASH", 1, 0, 0, 0, 0); }
            double k = ham(c.doan(0, 14)) * (1 - em(c.doan(130, 156))); double[] b = {1.2, 2.6, 5.5};
            if (c.t % 2 == 0) { for (int i = 0; i < 3; i++) pl.sieuPham.doi(c.vat.get(i), g, g.getX(), g.getY() + 50, g.getZ(), quayY(c.t * 0.03 * (i - 1)), new double[]{b[i] * k, 100, b[i] * k}, 1, 2); c.vat.get(3).dat(cong(g, 0, 9, 0), nhin(phang(p.getLocation().getDirection())), 14 * k); }
            for (int i = 0; i < 3; i++) { double R = (c.t - i * 10) * 1.6; if (R > 0 && R < 70 && c.t % 2 == 0) for (int j = 0; j < 44; j++) HieuUng.mauNhom(xem, tron(g, R, j * PI2 / 44 + i, 0.6), i == 1 ? 0xFFF6C0 : VANG, 4f, 2, 0.6, 0.4, 0.6); }
            HieuUng.hatNhom(xem, cong(g, 0, 14, 0), "END_ROD", 8, 3, 9, 3, 0.03); if (c.t % 40 == 20) for (Player q : xem) q.playSound(q.getLocation(), "block.bell.use", 2f, 0.6f);
        });
    }
}
