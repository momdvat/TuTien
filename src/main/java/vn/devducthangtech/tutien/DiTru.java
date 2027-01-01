package vn.devducthangtech.tutien;

import org.bukkit.configuration.file.FileConfiguration;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Server cũ giữ nguyên config.yml của mình nên bộ số cân bằng v1.19.0 không tự vào được. Lớp này chỉ thay những giá trị
 * còn đúng bằng mặc định cũ; giá trị admin đã tự chỉnh thì để yên. Bản gốc được chép ra config-truoc-1.19.yml.
 */
final class DiTru {
    private DiTru() {}
    private static final int PHIEN_BAN = 120;
    private static final Object[][] DOI = {
            {"linh-can.CUC_PHAM.truc-co", 50.0, 45}, {"linh-can.CUC_PHAM.toc-do", 2.0, 1.55},
            {"linh-can.THUONG_PHAM.truc-co", 35.0, 32}, {"linh-can.THUONG_PHAM.toc-do", 1.65, 1.35},
            {"linh-can.TRUNG_PHAM.truc-co", 22.0, 20}, {"linh-can.TRUNG_PHAM.toc-do", 1.35, 1.18},
            {"linh-can.HA_PHAM.truc-co", 12.0, 11}, {"linh-can.HA_PHAM.toc-do", 1.15, 1.05},
            {"linh-can.PHE_PHAM.toc-do", 1.0, 0.90},
            {"linh-luc.hoi-moi-giay", 0.0025, 0.0018}, {"linh-luc.hoi-thien-moi-giay", 0.012, 0.008},
            {"tu-luyen.he-so-luyen-khi", 0.4, 0.30}, {"tu-luyen.cong-huong-ngu-hanh", 0.2, 0.12}, {"tu-luyen.nui-cao", 0.1, 0.08}, {"tu-luyen.ban-dem", 0.05, 0.03},
            {"tu-luyen.moi-khoi-thach-anh-tim", 0.01, 0.005}, {"tu-luyen.toi-da-thach-anh-tim", 0.25, 0.12}, {"tu-luyen.giam-moi-tang", 0.08, 0.10}, {"tu-luyen.giam-moi-tang-min", 0.30, 0.20},
            {"linh-thach.hap-thu.HA", 30.0, 18}, {"linh-thach.hap-thu.TRUNG", 300.0, 180}, {"linh-thach.hap-thu.THUONG", 3000.0, 1800}, {"linh-thach.hap-thu.CUC", 30000.0, 18000},
            {"phap-bao.roi-quai-manh", 0.4, 0.15}, {"yeu-thu.max-canh-gioi", 1.0, 5},
    };
    /** Theo thứ tự cảnh giới: tu-vi cũ, tu-vi mới, tu-luyen cũ, tu-luyen mới. */
    private static final int[][] CANH_GIOI = {{600, 900, 24, 10}, {3000, 4500, 120, 45}, {18000, 28000, 360, 140}, {120000, 180000, 1000, 380}, {800000, 1200000, 2800, 1050}};

    static void chay(TuTienPlugin pl) {
        FileConfiguration cf = pl.getConfig();
        int cu0 = cf.contains("phien-ban-can-bang", true) ? cf.getInt("phien-ban-can-bang") : 0;
        if (cu0 >= PHIEN_BAN) return;
        if (cu0 >= 119) { len120(pl, cf); return; }
        File goc = new File(pl.getDataFolder(), "config.yml"), luu = new File(pl.getDataFolder(), "config-truoc-1.19.yml");
        try { if (!luu.exists()) Files.copy(goc.toPath(), luu.toPath()); }
        catch (IOException e) { pl.getLogger().severe("Không sao lưu được config.yml nên chưa áp bộ số cân bằng v1.19.0: " + e.getMessage()); return; }
        int doi = 0; List<String> giu = new ArrayList<>();
        for (Object[] d : DOI) {
            String k = (String) d[0];
            if (!cf.contains(k, true)) continue; // file cũ không có mục này thì đã tự dùng mặc định mới trong jar
            if (Math.abs(cf.getDouble(k) - (Double) d[1]) < 1e-9) { cf.set(k, d[2]); doi++; } else giu.add(k);
        }
        if (cf.contains("canh-gioi", true)) {
            List<Map<?, ?>> cu = cf.getMapList("canh-gioi"); List<Map<String, Object>> moi = new ArrayList<>();
            for (int i = 0; i < cu.size(); i++) {
                Map<String, Object> m = new LinkedHashMap<>(); cu.get(i).forEach((a, b) -> m.put(String.valueOf(a), b));
                if (i < CANH_GIOI.length) for (int c = 0; c < 2; c++) {
                    String k = c == 0 ? "tu-vi" : "tu-luyen";
                    if (m.get(k) instanceof Number x && Math.abs(x.doubleValue() - CANH_GIOI[i][c * 2]) < 1e-9) { m.put(k, CANH_GIOI[i][c * 2 + 1]); doi++; } else giu.add("canh-gioi[" + i + "]." + k);
                }
                moi.add(m);
            }
            cf.set("canh-gioi", moi);
        }
        // Ghi các mục mới ra file để admin thấy mà chỉnh
        var md = cf.getDefaults();
        if (md != null) for (String m : new String[]{"tu-luyen", "don-quang", "van-hon-phien", "tan-tu", "dau-gia", "suc-manh", "tieu-hao"}) {
            var s = md.getConfigurationSection(m); if (s == null) continue;
            for (String k : s.getKeys(false)) { String d = m + "." + k; if (cf.contains(d, true)) continue; cf.set(d, s.get(k)); cf.setInlineComments(d, md instanceof FileConfiguration f ? f.getInlineComments(d) : List.of()); }
        }
        cf.set("phien-ban-can-bang", 119); len120(pl, cf);
        pl.getLogger().info("Đã áp " + doi + " giá trị cân bằng v1.19.0 vào config.yml (bản cũ: config-truoc-1.19.yml)." + (giu.isEmpty() ? "" : " Giữ nguyên vì admin đã tự chỉnh: " + String.join(", ", giu)));
    }

    /** v1.20.0: đường cong sức mạnh, % linh lực riêng cho Nguyên Anh và Hóa Thần. Giá trị admin tự chỉnh thì giữ. */
    private static void len120(TuTienPlugin pl, FileConfiguration cf) {
        File goc = new File(pl.getDataFolder(), "config.yml"), luu = new File(pl.getDataFolder(), "config-truoc-1.20.yml");
        try { if (!luu.exists()) Files.copy(goc.toPath(), luu.toPath()); }
        catch (IOException e) { pl.getLogger().severe("Không sao lưu được config.yml nên chưa di trú sang v1.20.0: " + e.getMessage()); return; }
        if (cf.contains("phap-thien.kim-dan-moi-giay", true) && Math.abs(cf.getDouble("phap-thien.kim-dan-moi-giay") - 3) < 1e-9) cf.set("phap-thien.kim-dan-moi-giay", 1.1);
        if (cf.contains("don-quang.linh-luc-moi-giay", true) && cf.getDoubleList("don-quang.linh-luc-moi-giay").equals(List.of(3.5, 2.2, 1.4))) cf.set("don-quang.linh-luc-moi-giay", List.of(3.5, 0.9, 0.2, 0.035));
        for (String k : new String[]{"van-kiem.phan-tram-kich-hoat-kim-dan", "van-kiem.kim-dan-pct-nen", "van-kiem.kim-dan-pct-moi-kiem", "loi-hai.tieu-hao-goc"}) if (cf.contains(k, true)) cf.set(k, null);
        var md = cf.getDefaults();
        if (md != null) for (String m : new String[]{"suc-manh", "tieu-hao", "van-kiem", "phap-thien", "loi-hai", "moi-truong-chieu", "phap-bao-bay"}) {
            var s = md.getConfigurationSection(m); if (s == null) continue;
            for (String k : s.getKeys(false)) { String d = m + "." + k; if (cf.contains(d, true)) continue; cf.set(d, s.get(k)); cf.setInlineComments(d, md instanceof FileConfiguration f ? f.getInlineComments(d) : List.of()); }
        }
        cf.set("phien-ban-can-bang", PHIEN_BAN); pl.saveConfig();
        pl.getLogger().info("Đã di trú config.yml sang v1.20.0 (bản cũ: config-truoc-1.20.yml).");
    }
}
