package vn.devducthangtech.tutien;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Nạp bản dịch VietPhrase (sinh từ tools/zh_source.json qua tools/gen_vp.js). */
final class Lang {
    private static YamlConfiguration yml = new YamlConfiguration();

    private Lang() {}

    static void init(JavaPlugin pl) {
        try (InputStream in = pl.getResource("lang.yml")) {
            if (in != null) {
                yml = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Throwable t) {
            pl.getLogger().warning("Không nạp được lang.yml: " + t.getMessage());
        }
    }

    static String raw(String key, String fallback) {
        return yml.getString(key, fallback);
    }

    static String get(String key, String fallback) {
        return T.c(raw(key, fallback));
    }

    static String fmt(String key, String fallback, Object... kv) {
        String s = raw(key, fallback);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", String.valueOf(kv[i + 1]));
        }
        return s;
    }
}
