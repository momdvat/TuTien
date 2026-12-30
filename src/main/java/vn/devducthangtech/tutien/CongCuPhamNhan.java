package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Hệ thống Công Cụ Phàm Nhân (chế tạo ở bàn chế tạo bằng kim cương & quặng thường).
 * Gồm: Siêu Cúp 3x3, 4x4, 5x5 và Siêu Rìu Đốn Mộc chặt cả cây.
 * Thiết kế sát thương thấp để chỉ hỗ trợ khai thác ở giai đoạn Phàm Nhân.
 */
final class CongCuPhamNhan {
    static NamespacedKey KEY_LOAI;
    static final List<NamespacedKey> RECIPE_KEYS = new ArrayList<>();

    private final TuTienPlugin pl;
    private final Set<UUID> dangDao = new HashSet<>();
    private final Map<UUID, BlockFace> matCuoi = new HashMap<>();

    enum Loai {
        CUP_3X3(
                "cup_3x3",
                Material.DIAMOND_PICKAXE,
                "&b&lSiêu Cúp Phàm Nhân &f(3x3)",
                3,
                false,
                2.0,
                "Đào vùng &e3x3 &7theo mặt khối",
                "Sát thương thấp — chuyên dụng cho Phàm Nhân"
        ),
        CUP_4X4(
                "cup_4x4",
                Material.DIAMOND_PICKAXE,
                "&3&lSiêu Cúp Phàm Nhân &f(4x4)",
                4,
                false,
                2.0,
                "Đào vùng &e4x4 &7theo mặt khối",
                "Sát thương thấp — chuyên dụng cho Phàm Nhân"
        ),
        CUP_5X5(
                "cup_5x5",
                Material.DIAMOND_PICKAXE,
                "&6&lSiêu Cúp Phàm Nhân &f(5x5)",
                5,
                false,
                2.0,
                "Đào vùng &e5x5 &7theo mặt khối",
                "Sát thương thấp — chuyên dụng cho Phàm Nhân"
        ),
        RIU_DON_MOC(
                "riu_don_moc",
                Material.DIAMOND_AXE,
                "&a&lSiêu Rìu Đốn Mộc &f(Chặt Cả Cây)",
                1,
                true,
                2.5,
                "Chặt &e1 gốc cây &7→ hạ cả thân cây liên thông",
                "Sát thương thấp — chuyên dụng cho Phàm Nhân"
        );

        final String id;
        final Material mat;
        final String ten;
        final int co;
        final boolean laRiu;
        final double tongSatThuong;
        final String[] moTa;

        Loai(String id, Material mat, String ten, int co, boolean laRiu, double tongSatThuong, String... moTa) {
            this.id = id;
            this.mat = mat;
            this.ten = ten;
            this.co = co;
            this.laRiu = laRiu;
            this.tongSatThuong = tongSatThuong;
            this.moTa = moTa;
        }

        static Loai tim(String id) {
            if (id == null) return null;
            for (Loai l : values()) {
                if (l.id.equalsIgnoreCase(id) || l.name().equalsIgnoreCase(id)) return l;
            }
            return null;
        }
    }

    private static final Set<Material> CAM_PHA = EnumSet.of(
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR,
            Material.WATER, Material.LAVA,
            Material.BEDROCK, Material.BARRIER, Material.END_PORTAL_FRAME,
            Material.END_PORTAL, Material.NETHER_PORTAL, Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK, Material.JIGSAW, Material.SPAWNER
    );

    CongCuPhamNhan(TuTienPlugin pl) {
        this.pl = pl;
    }

    /** Tạo vật phẩm công cụ Phàm Nhân với sát thương được hạ thấp. */
    static ItemStack tao(Loai loai) {
        ItemStack it = new ItemStack(loai.mat, 1);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;

        m.setDisplayName(T.c(loai.ten));
        List<String> lore = new ArrayList<>();
        lore.add(T.c("&8✦ Công Cụ Phàm Nhân"));
        for (String s : loai.moTa) lore.add(T.c("&7" + s));
        lore.add(T.c("&7Giữ &fShift &7khi đào/chặt: chế độ &f1x1"));
        lore.add(T.c("&c⚔ Sát thương cơ bản: &f" + T.so(loai.tongSatThuong) + " &8(đã giảm)"));
        lore.add(T.c("&8Chế tạo tại Bàn Chế Tạo bằng Kim Cương & quặng thường"));
        m.setLore(lore);

        Enchantment eff = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("efficiency"));
        Enchantment unb = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (eff != null) m.addEnchant(eff, loai.laRiu ? 2 : Math.min(4, loai.co - 1), true);
        if (unb != null) m.addEnchant(unb, 2, true);

        // Giảm sát thương về mức thấp (tổng ~2.0–2.5 thay vì 5–9 của đồ kim cương)
        Attribute atk = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("attack_damage"));
        if (atk == null) atk = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.attack_damage"));
        if (atk != null) {
            double bonus = loai.tongSatThuong - 1.0; // tay không = 1.0
            AttributeModifier mod = new AttributeModifier(
                    UUID.nameUUIDFromBytes(("tutien:ccpn:" + loai.id).getBytes()),
                    "tutien_cong_cu_st_thap",
                    bonus,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlot.HAND
            );
            m.addAttributeModifier(atk, mod);
        }

        // Đặt lại tốc độ đánh mặc định của cúp/rìu để không mất cảm giác sử dụng
        Attribute spd = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("attack_speed"));
        if (spd == null) spd = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.attack_speed"));
        if (spd != null) {
            AttributeModifier modSpd = new AttributeModifier(
                    UUID.nameUUIDFromBytes(("tutien:ccpn_spd:" + loai.id).getBytes()),
                    "tutien_cong_cu_spd",
                    loai.laRiu ? -3.0 : -2.8,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlot.HAND
            );
            m.addAttributeModifier(spd, modSpd);
        }

        m.getPersistentDataContainer().set(KEY_LOAI, PersistentDataType.STRING, loai.id);
        it.setItemMeta(m);
        return it;
    }

    static Loai doc(ItemStack it) {
        if (it == null || it.getType() == Material.AIR || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(KEY_LOAI, PersistentDataType.STRING);
        return Loai.tim(id);
    }

    static boolean laCongCu(ItemStack it) {
        return doc(it) != null;
    }

    /** Đăng ký 4 công thức chế tạo vào Bàn Chế Tạo (dùng kim cương & quặng thường). */
    void dangKyCongThuc() {
        xoaCongThucCu();
        RECIPE_KEYS.clear();

        // 1. Siêu Cúp 3x3: DDD / ISI / _S_ (3 Kim Cương, 2 Phôi Sắt, 2 Que)
        themShaped(Loai.CUP_3X3,
                new String[]{"DDD", "ISI", " S "},
                Map.of('D', Material.DIAMOND, 'I', Material.IRON_INGOT, 'S', Material.STICK));

        // 2. Siêu Cúp 4x4: DDD / DSD / _S_ (5 Kim Cương, 2 Que)
        themShaped(Loai.CUP_4X4,
                new String[]{"DDD", "DSD", " S "},
                Map.of('D', Material.DIAMOND, 'S', Material.STICK));

        // 3. Siêu Cúp 5x5: DBD / DSD / _S_ (4 Kim Cương, 1 Khối Kim Cương, 2 Que)
        themShaped(Loai.CUP_5X5,
                new String[]{"DBD", "DSD", " S "},
                Map.of('D', Material.DIAMOND, 'B', Material.DIAMOND_BLOCK, 'S', Material.STICK));

        // 4. Siêu Rìu Đốn Mộc: DD_ / DS_ / IS_ (3 Kim Cương, 1 Phôi Sắt, 2 Que)
        themShaped(Loai.RIU_DON_MOC,
                new String[]{"DD ", "DS ", "IS "},
                Map.of('D', Material.DIAMOND, 'I', Material.IRON_INGOT, 'S', Material.STICK));
    }

    private void themShaped(Loai loai, String[] hinh, Map<Character, Material> nl) {
        NamespacedKey key = new NamespacedKey(pl, "ccpn_" + loai.id);
        ShapedRecipe r = new ShapedRecipe(key, tao(loai));
        r.shape(hinh[0], hinh[1], hinh[2]);
        for (var e : nl.entrySet()) {
            r.setIngredient(e.getKey(), e.getValue());
        }
        Bukkit.addRecipe(r);
        RECIPE_KEYS.add(key);
    }

    void xoaCongThucCu() {
        for (Loai l : Loai.values()) {
            NamespacedKey key = new NamespacedKey(pl, "ccpn_" + l.id);
            Bukkit.removeRecipe(key);
        }
    }

    void moKhoaCongThuc(Player p) {
        if (!RECIPE_KEYS.isEmpty()) p.discoverRecipes(RECIPE_KEYS);
    }

    void luuMat(UUID id, BlockFace face) {
        if (face != null) matCuoi.put(id, face);
    }

    void xoaNguoi(UUID id) {
        matCuoi.remove(id);
        dangDao.remove(id);
    }

    /** Xử lý khi người chơi phá block bằng Công Cụ Phàm Nhân. */
    void xuLyPha(Player p, Block b) {
        if (p == null || b == null) return;
        UUID uid = p.getUniqueId();
        if (dangDao.contains(uid)) return;
        if (p.isSneaking()) return; // Giữ Shift để đào 1x1 bình thường

        ItemStack tay = p.getInventory().getItemInMainHand();
        Loai loai = doc(tay);
        if (loai == null) return;

        dangDao.add(uid);
        try {
            if (loai.laRiu) {
                chatCaCay(p, b);
            } else {
                daoVung(p, b, loai.co);
            }
        } finally {
            dangDao.remove(uid);
        }
    }

    private void daoVung(Player p, Block goc, int co) {
        BlockFace face = p.getTargetBlockFace(7);
        if (face == null) face = matCuoi.get(p.getUniqueId());
        if (face == null) face = BlockFace.NORTH;

        int min, max;
        if (co == 3) { min = -1; max = 1; }
        else if (co == 4) { min = -1; max = 2; }
        else { min = -2; max = 2; }

        int dem = 0;
        for (int a = min; a <= max; a++) {
            for (int c = min; c <= max; c++) {
                if (a == 0 && c == 0) continue;
                Block phu = switch (face) {
                    case UP, DOWN -> goc.getRelative(a, 0, c);
                    case EAST, WEST -> goc.getRelative(0, a, c);
                    default -> goc.getRelative(a, c, 0);
                };
                if (!coThePha(p, phu)) continue;
                ItemStack tay = p.getInventory().getItemInMainHand();
                if (doc(tay) == null) return; // Cúp vừa hỏng hoặc đổi tay
                if (p.breakBlock(phu)) dem++;
            }
        }
        if (dem > 0 && Math.random() < 0.35) {
            HieuUng.hat(goc.getLocation().add(0.5, 0.5, 0.5), "CRIT", 6, 0.4, 0.4, 0.4, 0.05);
        }
    }

    private boolean coThePha(Player p, Block b) {
        Material m = b.getType();
        if (CAM_PHA.contains(m)) return false;
        if (pl.khongGian.trongVungBaoVe(b.getLocation()) && !p.hasPermission("tutien.admin")) return false;
        float hardness = m.getHardness();
        // Không tự phá obsidian / reinforced deepslate ngoài ý muốn
        return hardness >= 0f && hardness < 40f;
    }

    private static boolean laGo(Material m) {
        String s = m.name();
        return s.endsWith("_LOG") || s.endsWith("_WOOD")
                || s.equals("CRIMSON_STEM") || s.equals("WARPED_STEM")
                || s.equals("CRIMSON_HYPHAE") || s.equals("WARPED_HYPHAE")
                || s.equals("MANGROVE_ROOTS") || s.equals("MUDDY_MANGROVE_ROOTS");
    }

    private static boolean laGoNether(Material m) {
        return m == Material.CRIMSON_STEM || m == Material.WARPED_STEM
                || m == Material.CRIMSON_HYPHAE || m == Material.WARPED_HYPHAE;
    }

    private void chatCaCay(Player p, Block goc) {
        Material mGoc = goc.getType();
        if (!laGo(mGoc)) return;

        int maxGo = 128;
        int banKinhNgang = 5;
        int chieuCaoMax = 32;

        List<Block> ds = new ArrayList<>();
        Set<Block> daTham = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        queue.add(goc);
        daTham.add(goc);
        boolean coLaTuNhien = laGoNether(mGoc);

        while (!queue.isEmpty() && ds.size() < maxGo) {
            Block cur = queue.poll();
            if (!cur.equals(goc)) ds.add(cur);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block nb = cur.getRelative(dx, dy, dz);
                        if (daTham.contains(nb)) continue;
                        if (Math.abs(nb.getX() - goc.getX()) > banKinhNgang
                                || Math.abs(nb.getZ() - goc.getZ()) > banKinhNgang
                                || nb.getY() - goc.getY() > chieuCaoMax) continue;

                        Material nm = nb.getType();
                        if (!coLaTuNhien && nb.getBlockData() instanceof Leaves la && !la.isPersistent()) {
                            coLaTuNhien = true;
                        }
                        if (laGo(nm)) {
                            if (pl.khongGian.trongVungBaoVe(nb.getLocation()) && !p.hasPermission("tutien.admin")) continue;
                            daTham.add(nb);
                            queue.add(nb);
                        }
                    }
                }
            }
        }

        // Chỉ hạ cả cây nếu phát hiện là cây tự nhiên (có lá tự nhiên gần thân hoặc cây nấm Nether)
        if (!coLaTuNhien || ds.isEmpty()) return;

        int ha = 0;
        for (Block nb : ds) {
            ItemStack tay = p.getInventory().getItemInMainHand();
            if (doc(tay) == null) break;
            if (p.breakBlock(nb)) ha++;
        }
        if (ha > 0) {
            pl.thanhNho(p, "&a✦ Siêu Rìu hạ &e" + (ha + 1) + " &akhối gỗ!");
            HieuUng.hat(goc.getLocation().add(0.5, 0.5, 0.5), "HAPPY_VILLAGER", 8, 0.4, 0.4, 0.4, 0.05);
        }
    }
}
