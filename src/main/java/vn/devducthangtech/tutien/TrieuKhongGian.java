package vn.devducthangtech.tutien;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;

/** Triều Không Gian: Tiên Vực Chủ Thành phân khu phố, tường thành cao, 4 góc tháp canh, 7 NPC bất tử. */
final class TrieuKhongGian {
    static final String TEN_WORLD = "trieu_khong_gian";
    static final int TAM_X = 0, TAM_Y = 101, TAM_Z = 0;
    static final int BAN_KINH = 44;
    static final int BAN_KINH_BAO_VE = 150;
    static NamespacedKey KEY_NPC;

    private final TuTienPlugin pl;
    private World world;

    TrieuKhongGian(TuTienPlugin pl) {
        this.pl = pl;
        KEY_NPC = new NamespacedKey(pl, "tutien_npc");
    }

    World world() { return world; }

    void khoiTao() {
        String ten = pl.getConfig().getString("trieu-khong-gian.world", TEN_WORLD);
        world = Bukkit.getWorld(ten);
        if (world == null) {
            WorldCreator wc = new WorldCreator(ten);
            wc.generator(new VoidGen());
            wc.environment(World.Environment.NORMAL);
            wc.generateStructures(false);
            world = wc.createWorld();
        }
        if (world != null) {
            world.setAutoSave(true);
            world.setTime(6000);
            world.setStorm(false);
            world.setThundering(false);
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            world.setGameRule(GameRule.KEEP_INVENTORY, true);
            world.setGameRule(GameRule.FALL_DAMAGE, false);
            world.setSpawnLocation(TAM_X, TAM_Y, TAM_Z);

            boolean mapRieng = pl.getConfig().getBoolean("trieu-khong-gian.map-rieng", true);
            if (!mapRieng && !pl.getConfig().getBoolean("trieu-khong-gian.da-xay-v3", false)) {
                xayChuThanh(true);
                pl.getConfig().set("trieu-khong-gian.da-xay-v3", true);
                pl.saveConfig();
            } else if (pl.getConfig().getBoolean("trieu-khong-gian.auto-spawn-npc", !mapRieng)) {
                Bukkit.getScheduler().runTaskLater(pl, this::spawnNpc, 40L);
            }
        }
    }

    Location viTriChuThanh() {
        if (pl.getConfig().contains("trieu-khong-gian.spawn.world")) {
            World w = Bukkit.getWorld(pl.getConfig().getString("trieu-khong-gian.spawn.world", TEN_WORLD));
            if (w != null) {
                return new Location(w,
                        pl.getConfig().getDouble("trieu-khong-gian.spawn.x", TAM_X + 0.5),
                        pl.getConfig().getDouble("trieu-khong-gian.spawn.y", TAM_Y),
                        pl.getConfig().getDouble("trieu-khong-gian.spawn.z", TAM_Z + 0.5),
                        (float) pl.getConfig().getDouble("trieu-khong-gian.spawn.yaw", 0.0),
                        (float) pl.getConfig().getDouble("trieu-khong-gian.spawn.pitch", 0.0));
            }
        }
        if (world == null) khoiTao();
        World w = world != null ? world : Bukkit.getWorlds().get(0);
        return new Location(w, TAM_X + 0.5, TAM_Y, TAM_Z + 0.5, 0f, 0f);
    }

    boolean trongVungBaoVe(Location l) {
        if (!pl.getConfig().getBoolean("trieu-khong-gian.khoa-vung", true)) return false;
        if (l == null || l.getWorld() == null || world == null) return false;
        if (!l.getWorld().equals(world)) return false;
        int bk = Math.max(5, pl.getConfig().getInt("trieu-khong-gian.ban-kinh-bao-ve", BAN_KINH_BAO_VE));
        int dx = Math.abs(l.getBlockX() - TAM_X), dz = Math.abs(l.getBlockZ() - TAM_Z);
        return dx <= bk && dz <= bk;
    }

    void denChuThanh(Player p) {
        Location l = viTriChuThanh();
        if (l.getWorld() == null) { T.gui(p, "&cTriều Không Gian chưa sẵn sàng."); return; }
        HieuUng.dichChuyen(p);
        p.teleport(l);
        HieuUng.dichChuyen(p);
        NguoiChoi n = pl.kho.lay(p.getUniqueId());
        if (n != null && n.moDanhHieu.add(DanhHieu.TIEN_THANH.name())) {
            pl.kho.luu(n);
            T.gui(p, "&d✦ Mở khóa danh hiệu &f[Tiên Thành Khách]&d! Chọn tại &f/danhhieu");
        }
        p.sendTitle(T.c("&b&l✦ " + Lang.raw("city_title", "Tiên Vực Chủ Thành") + " ✦"),
                T.c("&7" + Lang.raw("city_sub", "Phường Thị · Tàng Kinh Các · Linh Bảo Các")), 8, 50, 12);
    }

    void veTheGioi(Player p) {
        pl.randomSpawn(p, false);
    }

    /** Xây dựng Tiên Vực Chủ Thành 90x90 theo từng lát mỏng để server không giật lag. */
    void xayChuThanh(boolean thongBao) {
        if (world == null) return;
        xoaNpc();
        final int r = BAN_KINH;
        // Xây nền + tường thành theo từng dải trục X (2 hàng/tick)
        new BukkitRunnable() {
            int x = -r;
            @Override public void run() {
                int endX = Math.min(r, x + 2);
                for (; x <= endX; x++) {
                    for (int z = -r; z <= r; z++) {
                        // Dọn không gian phía trên
                        for (int y = 1; y <= 14; y++) dat(x, y, z, Material.AIR);

                        // Đáy thành vững chắc
                        dat(x, -1, z, Material.DEEPSLATE_BRICKS);
                        dat(x, -2, z, Material.POLISHED_DEEPSLATE);

                        // Đường phố chữ thập rộng + viền ngọc
                        boolean mainRoad = Math.abs(x) <= 3 || Math.abs(z) <= 3;
                        boolean roadEdge = (Math.abs(x) == 4 && Math.abs(z) > 4) || (Math.abs(z) == 4 && Math.abs(x) > 4);
                        boolean outerWall = Math.abs(x) == r || Math.abs(z) == r;
                        boolean outerWalk = Math.abs(x) >= r - 2 || Math.abs(z) >= r - 2;
                        boolean plaza = Math.sqrt(x * x + z * z) <= 10.5;

                        Material san;
                        if (outerWall || outerWalk) san = Material.POLISHED_DEEPSLATE;
                        else if (plaza) san = ((x + z) % 2 == 0) ? Material.SMOOTH_QUARTZ : Material.CALCITE;
                        else if (mainRoad) san = (Math.abs(x) == 0 || Math.abs(z) == 0) ? Material.QUARTZ_BRICKS : Material.POLISHED_ANDESITE;
                        else if (roadEdge) san = Material.DARK_PRISMARINE;
                        else if ((Math.abs(x) + Math.abs(z)) % 6 == 0) san = Material.SMOOTH_STONE;
                        else san = Material.STONE_BRICKS;
                        dat(x, 0, z, san);

                        // Tường thành cao 6 block + răng cưa bảo vệ không bao giờ rơi xuống hư không
                        if (outerWall) {
                            for (int y = 1; y <= 6; y++) {
                                dat(x, y, z, (y == 6) ? Material.DEEPSLATE_TILE_WALL : (y == 1 ? Material.POLISHED_BLACKSTONE_BRICKS : Material.DEEPSLATE_BRICKS));
                            }
                            if ((x + z) % 2 == 0) dat(x, 7, z, Material.POLISHED_DEEPSLATE_SLAB);
                            if ((Math.abs(x) % 8 == 0 && Math.abs(z) == r) || (Math.abs(z) % 8 == 0 && Math.abs(x) == r)) {
                                dat(x, 7, z, Material.LANTERN);
                            }
                        }
                    }
                }
                if (x > r) {
                    cancel();
                    xayCongTrinh(thongBao);
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
    }

    private void xayCongTrinh(boolean thongBao) {
        int r = BAN_KINH;
        // 4 Tháp canh lớn ở 4 góc thành
        int[][] corners = {{-r + 3, -r + 3}, {r - 3, -r + 3}, {-r + 3, r - 3}, {r - 3, r - 3}};
        for (int[] c : corners) xayThapCanh(c[0], c[1]);

        // 4 Cổng thành uy nghi (Nam/Bắc/Đông/Tây)
        xayCongThanh(0, r - 2, true);
        xayCongThanh(0, -r + 2, true);
        xayCongThanh(r - 2, 0, false);
        xayCongThanh(-r + 2, 0, false);

        // Quảng Trường Đạo Đài Trung Tâm (Hồ sen + Đài Ngọc 3 tầng + Amethyst tụ linh)
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 4.3 && d > 1.8) {
                    dat(x, 0, z, Material.WATER);
                    dat(x, -1, z, Material.SEA_LANTERN);
                }
            }
        }
        // Cầu bắc qua hồ 4 hướng
        for (int i = -5; i <= 5; i++) {
            if (Math.abs(i) >= 2) {
                dat(i, 0, 0, Material.QUARTZ_BRICKS);
                dat(0, 0, i, Material.QUARTZ_BRICKS);
            }
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) dat(x, 0, z, Material.DARK_PRISMARINE);
        dat(0, 1, 0, Material.QUARTZ_PILLAR);
        dat(0, 2, 0, Material.QUARTZ_PILLAR);
        dat(0, 3, 0, Material.SEA_LANTERN);
        dat(0, 4, 0, Material.AMETHYST_BLOCK);
        dat(0, 5, 0, Material.BUDDING_AMETHYST);
        dat(0, 6, 0, Material.BEACON);
        dat(0, 7, 0, Material.END_ROD);

        // 6 KHU PHỐ / ĐÌNH CÁC ĐẶC TRƯNG
        // 1. Luyện Khí Phường (Tây Bắc)
        xayKhuPho(-20, -18, Material.CRIMSON_PLANKS, Material.DARK_OAK_FENCE, Material.GOLD_BLOCK, Material.ANVIL);
        // 2. Đan Dược Phường (Đông Bắc)
        xayKhuPho(20, -18, Material.WARPED_PLANKS, Material.SPRUCE_FENCE, Material.EMERALD_BLOCK, Material.BREWING_STAND);
        // 3. Linh Bảo Các - Quay Rương Kỳ Ngộ (Tây)
        xayKhuPho(-22, 10, Material.PURPUR_BLOCK, Material.QUARTZ_PILLAR, Material.DIAMOND_BLOCK, Material.ENDER_CHEST);
        // 4. Tàng Kinh Các - Công Pháp & Chuyển Tu (Đông)
        xayKhuPho(22, 10, Material.DARK_OAK_PLANKS, Material.STRIPPED_DARK_OAK_LOG, Material.LAPIS_BLOCK, Material.LECTERN);
        // 5. Hắc Thị (Tây Nam)
        xayKhuPho(-16, 26, Material.POLISHED_BLACKSTONE_BRICKS, Material.NETHER_BRICK_FENCE, Material.AMETHYST_BLOCK, Material.CAULDRON);
        // 6. Tiền Trang (Đông Nam)
        xayKhuPho(16, 26, Material.SPRUCE_PLANKS, Material.BIRCH_FENCE, Material.GOLD_BLOCK, Material.SMITHING_TABLE);
        // 7. Dẫn Lộ Trận (Phía Bắc trung tâm)
        xayKhuPho(0, -24, Material.QUARTZ_BRICKS, Material.QUARTZ_PILLAR, Material.BEACON, Material.END_PORTAL_FRAME);

        // Đèn đường & cây anh đào linh mộc dọc đại lộ
        for (int i = -32; i <= 32; i += 8) {
            if (Math.abs(i) < 12) continue;
            dat(i, 1, 5, Material.QUARTZ_PILLAR); dat(i, 2, 5, Material.LANTERN);
            dat(i, 1, -5, Material.QUARTZ_PILLAR); dat(i, 2, -5, Material.LANTERN);
            dat(5, 1, i, Material.QUARTZ_PILLAR); dat(5, 2, i, Material.LANTERN);
            dat(-5, 1, i, Material.QUARTZ_PILLAR); dat(-5, 2, i, Material.LANTERN);
        }
        int[][] trees = {{-12, -10}, {12, -10}, {-12, 10}, {12, 10}, {-32, -28}, {32, -28}, {-32, 24}, {32, 24}, {-30, 0}, {30, 0}};
        for (int[] t : trees) xayCay(t[0], t[1]);

        spawnNpc();
        if (thongBao) pl.getLogger().info("Đã xây xong Tiên Vực Chủ Thành 90x90 và spawn 7 NPC!");
    }

    private void xayThapCanh(int cx, int cz) {
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                boolean edge = Math.abs(x - cx) == 3 || Math.abs(z - cz) == 3;
                for (int y = 1; y <= 10; y++) {
                    if (edge) dat(x, y, z, (y == 5 || y == 10) ? Material.DARK_OAK_PLANKS : Material.DEEPSLATE_BRICKS);
                }
                if (edge) dat(x, 11, z, Material.CRIMSON_SLAB);
            }
        }
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = cz - 4; z <= cz + 4; z++) dat(x, 12, z, Material.CRIMSON_SLAB);
        dat(cx, 13, cz, Material.LANTERN);
    }

    private void xayCongThanh(int cx, int cz, boolean alongX) {
        for (int i = -4; i <= 4; i++) {
            for (int y = 1; y <= 8; y++) {
                int x = alongX ? cx + i : cx;
                int z = alongX ? cz : cz + i;
                if (Math.abs(i) >= 3 || y >= 7) {
                    dat(x, y, z, y == 8 ? Material.CRIMSON_SLAB : Material.QUARTZ_PILLAR);
                }
            }
        }
        dat(cx, 6, cz, Material.SEA_LANTERN);
    }

    private void xayKhuPho(int cx, int cz, Material mai, Material cot, Material diem, Material ban) {
        // Sân rộng 9x9
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                dat(x, 0, z, Material.SMOOTH_QUARTZ);
                dat(x, 5, z, mai);
            }
        }
        // Mái hiên cong
        for (int x = cx - 5; x <= cx + 5; x++) {
            dat(x, 5, cz - 5, mai);
            dat(x, 5, cz + 5, mai);
        }
        for (int z = cz - 5; z <= cz + 5; z++) {
            dat(cx - 5, 5, z, mai);
            dat(cx + 5, 5, z, mai);
        }
        // 4 cột góc
        int[][] cols = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : cols) {
            for (int y = 1; y <= 4; y++) dat(cx + c[0], y, cz + c[1], cot);
            dat(cx + c[0], 3, cz + c[1] + (c[1] < 0 ? 1 : -1), Material.LANTERN);
        }
        // Điểm nhấn nóc mái + đèn chiếu sáng + bàn trưng bày
        dat(cx, 6, cz, diem);
        dat(cx, 4, cz, Material.SEA_LANTERN);
        dat(cx, 1, cz + 2, ban);
    }

    private void xayCay(int cx, int cz) {
        dat(cx, 0, cz, Material.MOSS_BLOCK);
        for (int y = 1; y <= 4; y++) dat(cx, y, cz, Material.CHERRY_LOG);
        for (int x = cx - 2; x <= cx + 2; x++)
            for (int z = cz - 2; z <= cz + 2; z++)
                for (int y = 4; y <= 6; y++)
                    if (Math.abs(x - cx) + Math.abs(z - cz) + Math.abs(y - 5) <= 3 && (x != cx || z != cz || y > 4))
                        dat(x, y, z, (x + z) % 3 == 0 ? Material.FLOWERING_AZALEA_LEAVES : Material.CHERRY_LEAVES);
    }

    private void dat(int ox, int oy, int oz, Material m) {
        Block b = world.getBlockAt(TAM_X + ox, TAM_Y + oy, TAM_Z + oz);
        if (b.getType() != m) b.setType(m, false);
    }

    void xoaNpc() {
        if (world == null) return;
        for (Entity e : world.getEntities()) {
            if (e.getPersistentDataContainer().has(KEY_NPC, PersistentDataType.STRING)) e.remove();
        }
    }

    void spawnNpc() {
        if (world == null) return;
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) world.getChunkAt(cx, cz);

        Map<String, Boolean> daCo = new HashMap<>();
        for (Entity e : world.getEntities()) {
            String id = e.getPersistentDataContainer().get(KEY_NPC, PersistentDataType.STRING);
            if (id != null) daCo.put(id, true);
        }

        if (!daCo.containsKey("luyenkhi")) taoNpc("luyenkhi", "&6&l" + Lang.raw("npc_forge", "Luyện Khí Tông Sư"), -20, 1, -18, 0f, Villager.Profession.WEAPONSMITH);
        if (!daCo.containsKey("danduoc")) taoNpc("danduoc", "&a&l" + Lang.raw("npc_alchemy", "Đan Dược Trưởng Lão"), 20, 1, -18, 0f, Villager.Profession.CLERIC);
        if (!daCo.containsKey("gacha")) taoNpc("gacha", "&b&l" + Lang.raw("npc_gacha", "Linh Bảo Chấp Sự"), -22, 1, 10, -90f, Villager.Profession.MASON);
        if (!daCo.containsKey("tangkinh")) taoNpc("tangkinh", "&d&l" + Lang.raw("npc_scripture", "Tàng Kinh Các Lão Giả"), 22, 1, 10, 90f, Villager.Profession.LIBRARIAN);
        if (!daCo.containsKey("choden")) taoNpc("choden", "&5&l" + Lang.raw("npc_blackmarket", "Hắc Thị Chưởng Quỹ"), -16, 1, 26, 180f, Villager.Profession.NITWIT);
        if (!daCo.containsKey("tientrang")) taoNpc("tientrang", "&e&l" + Lang.raw("npc_bank", "Tiền Trang Quản Sự"), 16, 1, 26, 180f, Villager.Profession.CARTOGRAPHER);
        if (!daCo.containsKey("danlo")) taoNpc("danlo", "&3&l" + Lang.raw("npc_guide", "Dẫn Lộ Chân Nhân"), 0, 1, -24, 0f, Villager.Profession.CLERIC);
    }

    private void taoNpc(String id, String ten, int ox, int oy, int oz, float yaw, Villager.Profession prof) {
        Location l = new Location(world, TAM_X + ox + 0.5, TAM_Y + oy, TAM_Z + oz + 0.5, yaw, 0f);
        Villager v = world.spawn(l, Villager.class);
        v.setCustomName(T.c(ten));
        v.setCustomNameVisible(true);
        v.setProfession(prof);
        v.setVillagerType(Villager.Type.PLAINS);
        v.setAI(false);
        v.setInvulnerable(true);
        v.setPersistent(true);
        v.setSilent(true);
        v.setRemoveWhenFarAway(false);
        v.setCollidable(false);
        v.getPersistentDataContainer().set(KEY_NPC, PersistentDataType.STRING, id);
    }

    String idNpc(Entity e) {
        if (e == null) return null;
        return e.getPersistentDataContainer().get(KEY_NPC, PersistentDataType.STRING);
    }

    static final class VoidGen extends ChunkGenerator {}
}
