package vn.devducthangtech.tutien;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Hệ thống Shop toàn bộ khối & tài nguyên Minecraft.
 * Neo giá chuẩn theo Linh Thạch Hạ Phẩm (mặc định 10,000 tiền game):
 *  - 1% của 10,000 = 100 (giá shop bán Kim Cương)
 *  - 1/3 của 1% của 10,000 = 33.33 (giá người chơi bán Kim Cương)
 *  - Tất cả tài nguyên đơn lẻ khác đều có giá dưới Kim Cương theo độ khan hiếm.
 */
final class ShopKhoi {
    record Muc(Material mat, int cat, double mua, double ban, boolean bat) {}

    enum DanhMuc {
        TAT_CA("Tất Cả", Material.GRASS_BLOCK),
        KHOANG_SAN("Khoáng Sản & Quý", Material.DIAMOND),
        DA_XAY("Đá & Xây Dựng", Material.STONE_BRICKS),
        GO_TUNHIEN("Gỗ & Tự Nhiên", Material.OAK_LOG),
        NONG_SAN("Nông Sản & Vật Liệu", Material.WHEAT),
        TRANG_TRI("Trang Trí & Đèn", Material.LANTERN),
        NETHER_END("Nether & End", Material.NETHERRACK),
        REDSTONE("Redstone & Tiện Ích", Material.REDSTONE);

        final String ten;
        final Material icon;
        DanhMuc(String ten, Material icon) { this.ten = ten; this.icon = icon; }
    }

    private static final Set<String> CAM = Set.of(
            "BEDROCK", "BARRIER", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
            "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "LIGHT", "SPAWNER", "END_PORTAL_FRAME",
            "REINFORCED_DEEPSLATE", "BUDDING_AMETHYST", "PETRIFIED_OAK_SLAB", "FARMLAND", "DIRT_PATH",
            "DEBUG_STICK", "DIAMOND_ORE", "DEEPSLATE_DIAMOND_ORE", "PLAYER_HEAD", "DRAGON_EGG",
            "KNOWLEDGE_BOOK", "FROGSPAWN", "SUSPICIOUS_SAND", "SUSPICIOUS_GRAVEL", "CHORUS_PLANT",
            "AIR", "CAVE_AIR", "VOID_AIR", "WATER", "LAVA", "FIRE", "SOUL_FIRE", "NETHER_PORTAL",
            "END_PORTAL", "END_GATEWAY", "MOVING_PISTON", "PISTON_HEAD", "WALL_TORCH", "SOUL_WALL_TORCH",
            "REDSTONE_WALL_TORCH", "TRIAL_SPAWNER", "VAULT"
    );

    private static final Set<Material> VAT_PHAM_THEM = Set.of(
            Material.DIAMOND, Material.EMERALD, Material.GOLD_INGOT, Material.RAW_GOLD,
            Material.IRON_INGOT, Material.RAW_IRON, Material.COPPER_INGOT, Material.RAW_COPPER,
            Material.LAPIS_LAZULI, Material.REDSTONE, Material.COAL, Material.CHARCOAL,
            Material.QUARTZ, Material.AMETHYST_SHARD, Material.NETHERITE_SCRAP, Material.NETHERITE_INGOT,
            Material.FLINT, Material.CLAY_BALL, Material.SLIME_BALL, Material.ENDER_PEARL,
            Material.BLAZE_ROD, Material.GHAST_TEAR, Material.PRISMARINE_SHARD, Material.PRISMARINE_CRYSTALS,
            Material.GLOWSTONE_DUST, Material.STICK, Material.STRING, Material.LEATHER, Material.FEATHER,
            Material.BONE, Material.GUNPOWDER, Material.PAPER, Material.BOOK, Material.SUGAR,
            Material.WHEAT, Material.CARROT, Material.POTATO, Material.BEETROOT, Material.MELON_SLICE,
            Material.SWEET_BERRIES, Material.GLOW_BERRIES, Material.APPLE, Material.BREAD
    );

    private final TuTienPlugin pl;
    private final File file;
    private YamlConfiguration yaml;
    private final Map<Material, Muc> ds = new LinkedHashMap<>();
    private final List<List<Material>> theoDanhMuc = new ArrayList<>();

    ShopKhoi(TuTienPlugin pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "shop_khoi.yml");
        tai();
    }

    double chuanKimCuongMua() {
        double giaLtHa = Math.max(1.0, pl.getConfig().getDouble("linh-thach.gia-ban", 10000.0));
        return round2(giaLtHa * 0.01); // 1% của 10,000 = 100
    }

    double chuanKimCuongBan() {
        return round2(chuanKimCuongMua() / 3.0); // 1/3 của 1% của 10,000 = 33.33
    }

    static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    static String fmt(double v) {
        double r = round2(v);
        if (Math.abs(r - Math.rint(r)) < 0.0001) return T.so(Math.round(r));
        return String.format(Locale.US, "%,.2f", r).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    void tai() {
        if (!pl.getDataFolder().exists()) pl.getDataFolder().mkdirs();
        yaml = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        ds.clear();
        theoDanhMuc.clear();
        for (int i = 0; i < DanhMuc.values().length; i++) theoDanhMuc.add(new ArrayList<>());

        ConfigurationSection override = yaml.getConfigurationSection("gia");
        List<Material> allMats = new ArrayList<>();
        for (Material m : Material.values()) {
            if (!m.isItem() || m.isAir()) continue;
            String n = m.name();
            if (CAM.contains(n) || n.startsWith("INFESTED_") || n.endsWith("_SPAWN_EGG") || n.startsWith("LEGACY_")) continue;
            if (!m.isBlock() && !VAT_PHAM_THEM.contains(m)) continue;
            if (n.contains("COMMAND_BLOCK") || n.contains("BANNER_PATTERN") || n.contains("MUSIC_DISC")
                    || n.contains("POTTERY_SHERD") || n.contains("SMITHING_TEMPLATE")) continue;
            allMats.add(m);
        }
        allMats.sort(Comparator.comparingInt(this::phanLoai).thenComparing(Enum::name));

        for (Material m : allMats) {
            int cat = phanLoai(m);
            double[] macDinh = tinhGiaMacDinh(m);
            double mua = macDinh[0];
            double ban = macDinh[1];
            boolean bat = true;
            if (override != null && override.isConfigurationSection(m.name())) {
                ConfigurationSection s = override.getConfigurationSection(m.name());
                if (s != null) {
                    mua = Math.max(0, s.getDouble("mua", mua));
                    ban = Math.max(0, s.getDouble("ban", ban));
                    bat = s.getBoolean("bat", true);
                }
            }
            Muc muc = new Muc(m, cat, round2(mua), round2(ban), bat);
            ds.put(m, muc);
            theoDanhMuc.get(0).add(m);
            if (cat > 0 && cat < theoDanhMuc.size()) theoDanhMuc.get(cat).add(m);
        }

        if (!file.exists()) luuThongTinGoc();
        kepGia();
    }

    private void luuThongTinGoc() {
        yaml.set("ghi-chu", "Chinh gia trong game bang /ttop gia (hoac /setgia). Gia chuan Kim Cuong = 1% gia ban LT Ha Pham (10000 -> mua 100, ban 33.33).");
        yaml.set("gia.DIAMOND.mua", chuanKimCuongMua());
        yaml.set("gia.DIAMOND.ban", chuanKimCuongBan());
        yaml.set("gia.DIAMOND.bat", true);
        luuFile();
    }

    /** Món lấy được khi phá khối (số lượng nhiều nhất hoặc trung bình với Gia Tài III). */
    private static final Object[][] TACH = {
            {"CLAY", "CLAY_BALL", 4.0}, {"MELON", "MELON_SLICE", 9.0}, {"GLOWSTONE", "GLOWSTONE_DUST", 4.0},
            {"SEA_LANTERN", "PRISMARINE_CRYSTALS", 5.0}, {"BOOKSHELF", "BOOK", 3.0}, {"GRAVEL", "FLINT", 1.0},
            {"COAL_ORE", "COAL", 2.2}, {"DEEPSLATE_COAL_ORE", "COAL", 2.2}, {"EMERALD_ORE", "EMERALD", 2.2}, {"DEEPSLATE_EMERALD_ORE", "EMERALD", 2.2},
            {"LAPIS_ORE", "LAPIS_LAZULI", 14.3}, {"DEEPSLATE_LAPIS_ORE", "LAPIS_LAZULI", 14.3},
            {"REDSTONE_ORE", "REDSTONE", 6.0}, {"DEEPSLATE_REDSTONE_ORE", "REDSTONE", 6.0}, {"IRON_ORE", "RAW_IRON", 2.2}, {"DEEPSLATE_IRON_ORE", "RAW_IRON", 2.2},
            {"GOLD_ORE", "RAW_GOLD", 2.2}, {"DEEPSLATE_GOLD_ORE", "RAW_GOLD", 2.2}, {"COPPER_ORE", "RAW_COPPER", 7.7}, {"DEEPSLATE_COPPER_ORE", "RAW_COPPER", 7.7},
            {"NETHER_QUARTZ_ORE", "QUARTZ", 2.2}, {"AMETHYST_CLUSTER", "AMETHYST_SHARD", 8.8}};

    private record CachLam(List<List<Material>> vao, Material ra, double sl) {}

    private static List<Material> luaChon(org.bukkit.inventory.RecipeChoice c) {
        if (c instanceof org.bukkit.inventory.RecipeChoice.MaterialChoice m) return m.getChoices();
        if (c instanceof org.bukkit.inventory.RecipeChoice.ExactChoice x) return x.getChoices().stream().map(ItemStack::getType).toList();
        return List.of();
    }

    /**
     * Chặn vòng lặp in tiền: tính giá vốn rẻ nhất của từng món (mua thẳng, hoặc mua nguyên liệu rồi chế/nung/cắt/đập),
     * lặp tới khi ổn định, rồi hạ giá thu mua xuống dưới giá vốn. Áp dụng cả giá admin tự đặt.
     */
    void kepGia() {
        List<CachLam> cach = new ArrayList<>();
        for (Iterator<org.bukkit.inventory.Recipe> it = Bukkit.recipeIterator(); it.hasNext(); ) {
            org.bukkit.inventory.Recipe r;
            try { r = it.next(); } catch (RuntimeException e) { continue; }
            List<List<Material>> vao = new ArrayList<>();
            if (r instanceof org.bukkit.inventory.ShapedRecipe s) {
                Map<Character, org.bukkit.inventory.RecipeChoice> cm = s.getChoiceMap();
                for (String h : s.getShape()) for (char ch : h.toCharArray()) if (cm.get(ch) != null) vao.add(luaChon(cm.get(ch)));
            } else if (r instanceof org.bukkit.inventory.ShapelessRecipe s) for (var c : s.getChoiceList()) vao.add(luaChon(c));
            else if (r instanceof org.bukkit.inventory.CookingRecipe<?> c) vao.add(luaChon(c.getInputChoice()));
            else if (r instanceof org.bukkit.inventory.StonecuttingRecipe c) vao.add(luaChon(c.getInputChoice()));
            else continue;
            if (!vao.isEmpty() && r.getResult().getAmount() > 0) cach.add(new CachLam(vao, r.getResult().getType(), r.getResult().getAmount()));
        }
        for (Object[] t : TACH) {
            Material a = Material.matchMaterial((String) t[0]), b = Material.matchMaterial((String) t[1]);
            if (a != null && b != null) cach.add(new CachLam(List.of(List.of(a)), b, (double) t[2]));
        }
        for (Material m : ds.keySet()) if (m.name().endsWith("_CONCRETE_POWDER")) {
            Material b = Material.matchMaterial(m.name().replace("_POWDER", ""));
            if (b != null) cach.add(new CachLam(List.of(List.of(m)), b, 1));
        }
        Map<Material, Double> von = new HashMap<>();
        ds.forEach((m, x) -> { if (x.bat() && x.mua() > 0) von.put(m, x.mua()); });
        boolean doi = true;
        for (int vong = 0; doi && vong < 24; vong++) {
            doi = false;
            for (CachLam c : cach) {
                double tong = 0;
                for (List<Material> o : c.vao()) {
                    double re = Double.POSITIVE_INFINITY;
                    for (Material m : o) re = Math.min(re, von.getOrDefault(m, Double.POSITIVE_INFINITY));
                    tong += re;
                }
                double g = tong / c.sl();
                if (g < von.getOrDefault(c.ra(), Double.POSITIVE_INFINITY) - 1e-6) { von.put(c.ra(), g); doi = true; }
            }
        }
        int ha = 0;
        for (Material m : new ArrayList<>(ds.keySet())) {
            Muc x = ds.get(m);
            double tran = Math.floor(von.getOrDefault(m, Double.POSITIVE_INFINITY) * 0.9 * 100) / 100;
            if (x.ban() > tran) { ds.put(m, new Muc(m, x.cat(), x.mua(), tran, x.bat())); ha++; }
        }
        if (ha > 0) pl.getLogger().info("Shop: hạ giá thu mua " + ha + " món để chặn mua đi bán lại kiếm lời.");
    }

    void datGia(Material m, double mua, double ban, boolean bat) {
        mua = round2(Math.max(0, mua));
        ban = round2(Math.max(0, ban));
        Muc cu = ds.get(m);
        int cat = cu != null ? cu.cat() : phanLoai(m);
        ds.put(m, new Muc(m, cat, mua, ban, bat));
        yaml.set("gia." + m.name() + ".mua", mua);
        yaml.set("gia." + m.name() + ".ban", ban);
        yaml.set("gia." + m.name() + ".bat", bat);
        luuFile();
        kepGia();
    }

    void xoaOverride(Material m) {
        yaml.set("gia." + m.name(), null);
        luuFile();
        tai();
    }

    private void luuFile() {
        try {
            yaml.save(file);
        } catch (IOException e) {
            pl.getLogger().warning("Không lưu được shop_khoi.yml: " + e.getMessage());
        }
    }

    Muc lay(Material m) { return ds.get(m); }
    List<Material> tatCa() { return theoDanhMuc.isEmpty() ? List.of() : theoDanhMuc.get(0); }

    private int phanLoai(Material m) {
        String n = m.name();
        if (m == Material.DIAMOND || m == Material.DIAMOND_BLOCK || m == Material.EMERALD || m == Material.EMERALD_BLOCK
                || m == Material.ANCIENT_DEBRIS || m == Material.NETHERITE_SCRAP || m == Material.NETHERITE_INGOT
                || m == Material.NETHERITE_BLOCK || n.contains("GOLD") || n.contains("IRON") && !n.contains("DOOR") && !n.contains("BARS")
                || n.contains("COPPER") && !n.contains("CUT_") && !n.contains("SLAB") && !n.contains("STAIRS")
                || n.contains("LAPIS") || n.contains("COAL") || n.contains("RAW_") || n.contains("AMETHYST")
                || n.contains("QUARTZ") && !n.contains("SLAB") && !n.contains("STAIRS") && !n.contains("PILLAR")
                || m == Material.REDSTONE || m == Material.REDSTONE_BLOCK || n.endsWith("_ORE")) {
            return DanhMuc.KHOANG_SAN.ordinal();
        }
        if (n.contains("NETHER") || n.contains("SOUL_") || n.contains("BASALT") || n.contains("BLACKSTONE")
                || n.contains("CRIMSON") || n.contains("WARPED") || n.contains("END_") || n.contains("PURPUR")
                || n.contains("SHULKER") || n.contains("OBSIDIAN") || n.contains("GLOWSTONE") || n.contains("MAGMA")
                || n.contains("CHORUS") || n.contains("SHROOMLIGHT")) {
            return DanhMuc.NETHER_END.ordinal();
        }
        if (n.contains("REDSTONE") || n.contains("PISTON") || n.contains("REPEATER") || n.contains("COMPARATOR")
                || n.contains("OBSERVER") || n.contains("HOPPER") || n.contains("DROPPER") || n.contains("DISPENSER")
                || n.contains("LEVER") || n.contains("BUTTON") || n.contains("PRESSURE_PLATE") || n.contains("RAIL")
                || n.contains("TARGET") || n.contains("DAYLIGHT") || n.contains("TRIPWIRE") || n.contains("NOTE_BLOCK")
                || n.contains("CRAFTING") || n.contains("FURNACE") || n.contains("SMOKER") || n.contains("CHEST")
                || n.contains("BARREL") || n.contains("ANVIL") || n.contains("ENCHANTING") || n.contains("BREWING")
                || n.contains("GRINDSTONE") || n.contains("STONECUTTER") || n.contains("LOOM") || n.contains("SMITHING")
                || n.contains("CARTOGRAPHY") || n.contains("FLETCHING") || n.contains("LECTERN")) {
            return DanhMuc.REDSTONE.ordinal();
        }
        if (n.contains("LOG") || n.contains("WOOD") || n.contains("PLANK") || n.contains("LEAVES") || n.contains("SAPLING")
                || n.contains("GRASS") || n.contains("DIRT") || n.contains("PODZOL") || n.contains("MYCELIUM")
                || n.contains("MOSS") || n.contains("VINE") || n.contains("FLOWER") || n.contains("FERN")
                || n.contains("BAMBOO") || n.contains("SUGAR_CANE") || n.contains("CACTUS") || n.contains("KELP")
                || n.contains("MUSHROOM") || n.contains("MANGROVE") || n.contains("CHERRY") || n.contains("AZALEA")
                || n.contains("ROOTS") || n.contains("LILY") || n.contains("CORAL") || n.contains("DRIPLEAF")
                || n.contains("SPORE")) {
            return DanhMuc.GO_TUNHIEN.ordinal();
        }
        if (VAT_PHAM_THEM.contains(m) || n.contains("WHEAT") || n.contains("HAY") || n.contains("MELON")
                || n.contains("PUMPKIN") || n.contains("CARROT") || n.contains("POTATO") || n.contains("BEETROOT")
                || n.contains("BERRY") || n.contains("APPLE") || n.contains("BREAD") || n.contains("CAKE")
                || n.contains("HONEY") || n.contains("SLIME") || n.contains("EGG")) {
            return DanhMuc.NONG_SAN.ordinal();
        }
        if (n.contains("GLASS") || n.contains("WOOL") || n.contains("CARPET") || n.contains("CONCRETE")
                || n.contains("TERRACOTTA") || n.contains("BED") || n.contains("CANDLE") || n.contains("LANTERN")
                || n.contains("TORCH") || n.contains("LAMP") || n.contains("BANNER") || n.contains("SIGN")
                || n.contains("CHAIN") || n.contains("PRISMARINE") || n.contains("SEA_LANTERN") || n.contains("BOOKSHELF")
                || n.contains("PAINTING") || n.contains("POT") || n.contains("GLAZED") || n.contains("FROGLIGHT")) {
            return DanhMuc.TRANG_TRI.ordinal();
        }
        return DanhMuc.DA_XAY.ordinal();
    }

    /** Tính giá mặc định [mua, ban] theo độ khan hiếm, chuẩn Kim Cương = [100, 33.33]. */
    private double[] tinhGiaMacDinh(Material m) {
        double d = chuanKimCuongMua(); // 100.0
        double k = d / 100.0; // tỉ lệ nếu admin đổi gia-ban LT
        double mua = switch (m) {
            case DIAMOND -> d;
            case DIAMOND_BLOCK -> round2(d * 9.0);
            case NETHERITE_INGOT -> round2(99.0 * k);
            case NETHERITE_BLOCK -> round2(99.0 * 9.0 * k);
            case ANCIENT_DEBRIS, NETHERITE_SCRAP -> round2(85.0 * k);
            case EMERALD -> round2(60.0 * k);
            case EMERALD_BLOCK -> round2(60.0 * 9.0 * k);
            case BEACON -> round2(95.0 * k);
            case SHULKER_BOX -> round2(75.0 * k);
            case GHAST_TEAR -> round2(45.0 * k);
            case BLAZE_ROD -> round2(30.0 * k);
            case ENDER_PEARL -> round2(25.0 * k);
            case GOLD_INGOT -> round2(30.0 * k);
            case GOLD_BLOCK -> round2(30.0 * 9.0 * k);
            case RAW_GOLD -> round2(24.0 * k);
            case RAW_GOLD_BLOCK -> round2(24.0 * 9.0 * k);
            case IRON_INGOT -> round2(15.0 * k);
            case IRON_BLOCK -> round2(15.0 * 9.0 * k);
            case RAW_IRON -> round2(12.0 * k);
            case RAW_IRON_BLOCK -> round2(12.0 * 9.0 * k);
            case SLIME_BALL -> round2(18.0 * k);
            case SLIME_BLOCK -> round2(18.0 * 9.0 * k);
            case LAPIS_LAZULI -> round2(9.0 * k);
            case LAPIS_BLOCK -> round2(9.0 * 9.0 * k);
            case AMETHYST_SHARD -> round2(12.0 * k);
            case AMETHYST_BLOCK -> round2(12.0 * 4.0 * k);
            case QUARTZ -> round2(12.0 * k);
            case QUARTZ_BLOCK -> round2(12.0 * 4.0 * k);
            case COPPER_INGOT -> round2(6.0 * k);
            case COPPER_BLOCK -> round2(6.0 * 9.0 * k);
            case RAW_COPPER -> round2(4.5 * k);
            case RAW_COPPER_BLOCK -> round2(4.5 * 9.0 * k);
            case REDSTONE -> round2(6.0 * k);
            case REDSTONE_BLOCK -> round2(6.0 * 9.0 * k);
            case COAL, CHARCOAL -> round2(6.0 * k);
            case COAL_BLOCK -> round2(6.0 * 9.0 * k);
            // Khối nén / quặng phải đắt hơn tổng món tách ra được, nếu không mua khối về tách bán sẽ có lãi
            case HAY_BLOCK -> round2(1.5 * 9.0 * k);
            case CLAY -> round2(1.8 * 4.0 * k);
            case MELON -> round2(1.5 * 9.0 * k);
            case EMERALD_ORE, DEEPSLATE_EMERALD_ORE -> round2(140.0 * k);
            case LAPIS_ORE, DEEPSLATE_LAPIS_ORE -> round2(120.0 * k);
            case REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE -> round2(48.0 * k);
            case GOLD_ORE, DEEPSLATE_GOLD_ORE -> round2(60.0 * k);
            case OBSIDIAN -> round2(15.0 * k);
            case CRYING_OBSIDIAN -> round2(24.0 * k);
            case SEA_LANTERN, GLOWSTONE, SHROOMLIGHT -> round2(12.0 * k);
            case GLOWSTONE_DUST, PRISMARINE_CRYSTALS, PRISMARINE_SHARD -> round2(3.0 * k);
            case ENCHANTING_TABLE -> round2(60.0 * k);
            case ANVIL -> round2(45.0 * k);
            case BOOK -> round2(6.0 * k);
            case BOOKSHELF -> round2(18.0 * k);
            case LEATHER -> round2(4.5 * k);
            case GUNPOWDER -> round2(4.5 * k);
            case STRING, FEATHER, BONE, FLINT, CLAY_BALL, PAPER, SUGAR -> round2(1.8 * k);
            case STICK -> round2(0.6 * k);
            case WHEAT, CARROT, POTATO, BEETROOT, MELON_SLICE, SWEET_BERRIES, GLOW_BERRIES, APPLE -> round2(1.5 * k);
            case BREAD -> round2(4.5 * k);
            default -> {
                String n = m.name();
                if (n.endsWith("_ORE")) yield round2(24.0 * k);
                if (n.contains("SHULKER_BOX")) yield round2(75.0 * k);
                if (n.contains("FROGLIGHT")) yield round2(15.0 * k);
                if (n.contains("PRISMARINE")) yield round2(6.0 * k);
                if (n.contains("END_STONE") || n.contains("PURPUR")) yield round2(3.0 * k);
                if (n.contains("CONCRETE") || n.contains("TERRACOTTA") || n.contains("GLAZED")) yield round2(2.4 * k);
                if (n.contains("GLASS") || n.contains("WOOL") || n.contains("LANTERN")) yield round2(2.1 * k);
                if (n.contains("LOG") || n.contains("WOOD") || n.contains("STEM") || n.contains("HYPHAE")) yield round2(1.8 * k);
                if (n.contains("PLANKS") || n.contains("BRICKS")) yield round2(1.2 * k);
                if (n.equals("DIRT") || n.equals("COBBLESTONE") || n.equals("COBBLED_DEEPSLATE")
                        || n.equals("STONE") || n.equals("DEEPSLATE") || n.equals("NETHERRACK")
                        || n.equals("SAND") || n.equals("RED_SAND") || n.equals("GRAVEL")
                        || n.equals("ANDESITE") || n.equals("DIORITE") || n.equals("GRANITE")
                        || n.equals("TUFF") || n.equals("BASALT")) yield round2(0.6 * k);
                if (n.contains("LEAVES") || n.contains("GRASS") || n.contains("FERN") || n.contains("CARPET")) yield round2(0.6 * k);
                if (n.contains("SLAB")) yield round2(0.9 * k);
                yield round2(1.5 * k);
            }
        };
        double ban = round2(mua / 3.0);
        return new double[]{mua, ban};
    }

    // ==================== GIAO DIỆN NGƯỜI CHƠI (/shop) ====================
    void mo(Player p, int cat, int trang) {
        if (cat < 0 || cat >= DanhMuc.values().length) cat = 0;
        List<Material> list = theoDanhMuc.get(cat);
        List<Material> hien = new ArrayList<>();
        for (Material m : list) {
            Muc muc = ds.get(m);
            if (muc != null && muc.bat() && (muc.mua() > 0 || muc.ban() > 0)) hien.add(m);
        }

        int moiTrang = 36;
        int tongTrang = Math.max(1, (hien.size() + moiTrang - 1) / moiTrang);
        int tr = Math.max(0, Math.min(trang, tongTrang - 1));
        final int catF = cat;

        DanhMuc dm = DanhMuc.values()[cat];
        Menu m = new Menu("&8Shop Khối MC &7- " + dm.ten + " &8(" + (tr + 1) + "/" + tongTrang + ")", 6);

        // Thanh danh mục (hàng 0: ô 0..7)
        for (int i = 0; i < DanhMuc.values().length; i++) {
            final int ci = i;
            DanhMuc d = DanhMuc.values()[i];
            boolean dang = i == cat;
            m.dat(i, Menu.o(d.icon, (dang ? "&a&l► " : "&7") + d.ten,
                    dang ? "&aĐang xem danh mục này" : "&eBấm để chuyển danh mục"),
                    t -> mo(p, ci, 0));
        }
        m.dat(8, Menu.o(Material.GOLD_INGOT, "&e&lTài Khoản & Chuẩn Giá",
                pl.tien.co() ? "&7Số dư: &e" + fmt(pl.tien.du(p)) + " " + pl.tien.ten() : "&cChưa nối Vault",
                "&7Chuẩn Kim Cương (1% của " + fmt(pl.getConfig().getDouble("linh-thach.gia-ban", 10000)) + "):",
                "&7• Shop bán KC: &e" + fmt(chuanKimCuongMua()),
                "&7• Ngươi bán KC: &a" + fmt(chuanKimCuongBan()) + " &8(1/3 giá mua)",
                "&cShop KHÔNG bán Linh Thạch!"), null);

        int batDau = tr * moiTrang;
        for (int i = 0; i < moiTrang && batDau + i < hien.size(); i++) {
            Material mat = hien.get(batDau + i);
            Muc muc = ds.get(mat);
            int slot = 9 + i;
            List<String> lore = new ArrayList<>();
            lore.add("");
            if (muc.mua() > 0) lore.add("&7Mua từ shop: &e" + fmt(muc.mua()) + " " + pl.tien.ten());
            else lore.add("&8Không bán ra");
            if (muc.ban() > 0) lore.add("&7Bán cho shop: &a" + fmt(muc.ban()) + " " + pl.tien.ten());
            else lore.add("&8Không thu mua");
            lore.add("");
            if (muc.mua() > 0) lore.add("&eChuột trái: &fMua 1 &8| &eShift+Trái: &fMua 64");
            if (muc.ban() > 0) lore.add("&aChuột phải: &fBán 1 &8| &aShift+Phải: &fBán hết");
            if (p.hasPermission("tutien.admin")) lore.add("&d[OP] /ttop gia &8để chỉnh giá");

            m.dat(slot, Menu.o(mat, "&f" + tenDep(mat), lore.toArray(new String[0])), t -> {
                if (t.isLeftClick()) mua(p, muc, t.isShiftClick() ? 64 : 1);
                else if (t.isRightClick()) ban(p, muc, t.isShiftClick());
                mo(p, catF, tr);
            });
        }

        // Thanh điều hướng (hàng 5: ô 45..53)
        m.dat(45, Menu.o(Material.ARROW, tr > 0 ? "&e← Trang trước" : "&8Trang đầu"),
                tr > 0 ? t -> mo(p, catF, tr - 1) : null);
        m.dat(47, Menu.o(Material.NETHER_STAR, "&b← Về Menu Tu Tiên"), t -> pl.giaoDien.menuTong(p));
        m.dat(49, Menu.o(Material.HOPPER, "&a&lBán Tất Cả Có Trong Túi",
                "&7Bán toàn bộ khối/tài nguyên hợp lệ",
                "&8(Không bán đồ Tu Tiên / vật phẩm đặc biệt)"), t -> {
            banTatCa(p);
            mo(p, catF, tr);
        });
        m.dat(51, Menu.o(Material.EMERALD, "&dShop Tu Tiên (/tushop)"), t -> pl.giaoDien.shop(p));
        if (p.hasPermission("tutien.admin")) {
            m.dat(52, Menu.o(Material.ANVIL, "&6&lSet Giá (OP)", "&eMở menu chỉnh giá đồ Tu Tiên & MC"),
                    t -> pl.giaEditor.moChinh(p));
        }
        m.dat(53, Menu.o(Material.ARROW, tr + 1 < tongTrang ? "&eTrang sau →" : "&8Trang cuối"),
                tr + 1 < tongTrang ? t -> mo(p, catF, tr + 1) : null);

        p.openInventory(m.getInventory());
    }

    private void mua(Player p, Muc muc, int sl) {
        if (!pl.tien.co()) { T.gui(p, "&cServer chưa nối Vault/Economy!"); return; }
        if (muc.mua() <= 0 || !muc.bat()) { T.gui(p, "&cVật phẩm này không được shop bán."); return; }
        double tong = round2(muc.mua() * sl);
        if (!pl.tien.tru(p, tong)) {
            T.gui(p, "&cKhông đủ " + pl.tien.ten() + "! Cần &e" + fmt(tong) + "&c, hiện có &e" + fmt(pl.tien.du(p)) + "&c.");
            return;
        }
        pl.cho(p, new ItemStack(muc.mat(), sl));
        T.gui(p, "&aĐã mua &f" + sl + "x " + tenDep(muc.mat()) + " &abằng &e" + fmt(tong) + " " + pl.tien.ten() + "&a.");
    }

    private void ban(Player p, Muc muc, boolean het) {
        if (!pl.tien.co()) { T.gui(p, "&cServer chưa nối Vault/Economy!"); return; }
        if (muc.ban() <= 0 || !muc.bat()) { T.gui(p, "&cShop không thu mua vật phẩm này."); return; }
        int daBan = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it == null || it.getType() != muc.mat()) continue;
            if (VatPham.cua(it) != null || it.hasItemMeta()) continue; // bảo vệ đồ Tu Tiên / đồ custom
            int take = het ? it.getAmount() : 1;
            if (take >= it.getAmount()) p.getInventory().setItem(i, null);
            else it.setAmount(it.getAmount() - take);
            daBan += take;
            if (!het) break;
        }
        if (daBan == 0) { T.gui(p, "&cKhông có &f" + tenDep(muc.mat()) + " &cthường trong túi."); return; }
        double nhan = round2(muc.ban() * daBan);
        if (!pl.tien.cong(p, nhan)) {
            pl.cho(p, new ItemStack(muc.mat(), daBan));
            T.gui(p, "&cPlugin tiền tệ từ chối giao dịch!");
            return;
        }
        T.gui(p, "&aĐã bán &f" + daBan + "x " + tenDep(muc.mat()) + " &anhận &e+" + fmt(nhan) + " " + pl.tien.ten() + "&a.");
    }

    private void banTatCa(Player p) {
        if (!pl.tien.co()) { T.gui(p, "&cServer chưa nối Vault/Economy!"); return; }
        double tongTien = 0;
        int tongSl = 0;
        Map<Integer, ItemStack> daLay = new HashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it == null || it.getType().isAir() || it.hasItemMeta() || VatPham.cua(it) != null) continue;
            Muc muc = ds.get(it.getType());
            if (muc == null || !muc.bat() || muc.ban() <= 0) continue;
            int sl = it.getAmount();
            tongTien += muc.ban() * sl;
            tongSl += sl;
            daLay.put(i, it.clone());
            p.getInventory().setItem(i, null);
        }
        if (tongSl == 0) { T.gui(p, "&8Không có vật phẩm nào bán được trong túi."); return; }
        tongTien = round2(tongTien);
        if (!pl.tien.cong(p, tongTien)) {
            daLay.forEach((o, it) -> p.getInventory().setItem(o, it)); // cùng một tick nên các ô vẫn trống
            T.gui(p, "&cPlugin tiền tệ từ chối giao dịch, đã trả lại toàn bộ đồ!");
            return;
        }
        T.gui(p, "&aĐã bán nhanh &f" + tongSl + " vật phẩm &anhận &e+" + fmt(tongTien) + " " + pl.tien.ten() + "&a!");
    }

    static String tenDep(Material m) {
        String[] parts = m.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String s : parts) {
            if (s.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        return sb.toString();
    }
}
