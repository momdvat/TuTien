package vn.devducthangtech.tutien;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Lưu trữ: mỗi người một file data/uuid.yml, ghi qua file tạm để không hỏng khi sập giữa chừng. */
final class Kho {
    private final TuTienPlugin pl; private final File dir;
    final Map<UUID, NguoiChoi> ds = new ConcurrentHashMap<>();
    Kho(TuTienPlugin pl) { this.pl = pl; dir = new File(pl.getDataFolder(), "data"); dir.mkdirs(); }

    NguoiChoi lay(UUID id) { return ds.get(id); }

    NguoiChoi nap(UUID id) {
        File f = new File(dir, id + ".yml");
        NguoiChoi n;
        if (!f.exists()) n = new NguoiChoi(id);
        else try {
            YamlConfiguration y = new YamlConfiguration(); y.load(f);
            n = NguoiChoi.doc(id, y);
        } catch (Exception e) {
            File hong = new File(dir, id + ".hong-" + System.currentTimeMillis() + ".yml");
            pl.getLogger().severe("File dữ liệu " + f.getName() + " bị lỗi, giữ lại ở " + hong.getName() + ": " + e.getMessage());
            f.renameTo(hong);
            n = new NguoiChoi(id);
        }
        ds.put(id, n);
        return n;
    }

    void luu(NguoiChoi n) {
        Path tam = new File(dir, n.id + ".tmp").toPath(), that = new File(dir, n.id + ".yml").toPath();
        try {
            Files.writeString(tam, n.ghi().saveToString());
            Files.move(tam, that, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { pl.getLogger().severe("Không lưu được " + that + ": " + e.getMessage()); }
    }
    void luuHet() { ds.values().forEach(this::luu); }
}
