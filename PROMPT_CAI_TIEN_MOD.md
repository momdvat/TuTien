Phiên này không có công cụ đọc/ghi file, nên tôi **chưa lưu file và chưa đọc source TuTien**. Vai trò từng class dưới đây được suy từ tên file, vì vậy prompt buộc AI thực thi phải đối chiếu code trước khi sửa. Bạn hãy lưu nội dung này thành `PROMPT_CAI_TIEN.md`.

````markdown
# PROMPT CẢI TIẾN TUTIEN v1.4.0 (Paper 1.20.4)

> Cách dùng: gửi **PHẦN CHUNG + đúng 1 MODULE** mỗi lần. Thứ tự gợi ý: 8A → 7 → 6 → 1 → 4 → 2 → 3 → 5 → 8B.

## PHẦN CHUNG (luôn gửi kèm)

Bạn là lập trình viên Paper senior. Hãy sửa plugin TuTien có sẵn, không viết lại từ đầu.

**Môi trường:** Paper 1.20.4, Java 17, Adventure/MiniMessage.

**Quy tắc**
1. Đọc các file liên quan và `plugin.yml`, `config.yml`, `lang.yml` trước khi sửa. Tóm tắt luồng hiện tại trong tối đa 10 dòng.
2. Không bịa tên hàm hay field. Vai trò class ghi trong prompt là phỏng đoán theo tên; nếu khác code thì theo code và báo lại.
3. Chỉ sửa trong phạm vi module. Cần sửa ngoài phạm vi thì nêu lý do.
4. Giữ tương thích dữ liệu người chơi cũ. Đổi cấu trúc thì phải có migration và backup.
5. Số liệu cân bằng để trong `config.yml`, chữ hiển thị để trong `lang.yml`. Thiếu key thì dùng mặc định, không crash.
6. Chỉ gọi Bukkit API trên main thread, trừ API ghi rõ là an toàn async. I/O chạy async.
7. Dùng enum của 1.20.4: `Particle.REDSTONE`, `Attribute.GENERIC_MAX_HEALTH`. Không dùng tên của bản mới hơn.
8. Dọn task, entity và cache khi quit, chết, đổi world, disable.
9. Plugin ngoài là `softdepend`; thiếu thì tắt riêng tính năng đó.

**Đầu ra:** danh sách file đổi → code đầy đủ của từng file đổi → key config/lang mới → cách test → rủi ro còn lại. Chưa build hoặc chưa test thì phải nói rõ.

---

## MODULE 1: ANTICHEAT CHIÊU THỨC

**File:** `ThiTrien`, `KyNang`, `SuKien`, `Luat`, `NguoiChoi`; tạo mới `KiemTraChieu.java`.

**Mục tiêu:** server quyết định toàn bộ việc thi triển, không tin client.

**Yêu cầu**
- Mọi đường kích hoạt (phím, item, GUI, lệnh) đi qua một hàm `kiemTra(player, kyNang)` trả về enum kết quả.
- Kiểm tra theo thứ tự: còn sống/không spectator → đã học chiêu → đủ cảnh giới → đúng vũ khí → vùng cho phép → hồi chiêu → đủ linh lực.
- Trừ linh lực và đặt hồi chiêu **một lần, trước khi** gây hiệu ứng.
- Hồi chiêu tính bằng `System.nanoTime()` khi online. Lưu thời gian còn lại khi quit để relog không reset.
- Khi trúng đòn, kiểm tra lại: cùng world, tầm đánh, tầm nhìn, PvP, đồng đội. Mỗi lần cast có `castId`, mỗi mục tiêu chỉ trúng số lần quy định.
- Chặn đệ quy: damage do chiêu gây ra không được kích hoạt lại chiêu.
- Chiêu lướt/dịch chuyển: quét va chạm trên đường đi, không xuyên block, không ra ngoài world border.
- Giới hạn tần suất yêu cầu. Điểm vi phạm giảm dần theo thời gian; mặc định chỉ chặn và báo staff, **không tự ban**.
- Nới dung sai theo ping, có mức trần.
- Nếu dùng anticheat ngoài, chỉ miễn trừ đúng loại check trong thời gian ngắn, qua API chính thức.

```yaml
anticheat-chieu:
  bat: true
  yeu-cau-toi-da-moi-giay: 8
  dung-sai-tam-danh: 0.5
  bu-ping-toi-da-ms: 150
  diem-bao-staff: 10
  diem-giam-moi-giay: 0.5
```

**Nghiệm thu:** spam phím không cast đôi; relog không mất hồi chiêu; không đánh xuyên tường; hết linh lực không ra chiêu.

---

## MODULE 2: DANH HIỆU TRÊN ĐỈNH ĐẦU

**File:** `DanhHieu`, `CanhGioi`, `Papi`, `SuKien`; tạo mới `BangTen.java`.

**Giải pháp chọn:** `TextDisplay` cưỡi trên người chơi. Không dùng NMS. Scoreboard Team chỉ để ẩn tên gốc.

```
[Kiếm Tiên]              ← danh hiệu
Luyện Khí tầng 4         ← cảnh giới
TênNgườiChơi             ← tên
```

**Yêu cầu**
- Billboard `CENTER`, `setPersistent(false)`, gắn tag PDC để dọn entity mồ côi khi khởi động.
- Dùng transformation để nâng chữ, không teleport mỗi tick.
- Ẩn với chính chủ bằng `player.hideEntity(plugin, display)`.
- Chỉ cập nhật khi danh hiệu/cảnh giới/tên đổi.
- Ẩn khi tàng hình, spectator, vanish; xử lý riêng khi sneak.
- **Bẫy teleport:** người chơi có passenger có thể teleport thất bại. Gỡ display trước khi plugin mình teleport và gắn lại ở tick sau. Test cả `/tp`, `/home`, portal và plugin khác.
- Tạo lại display sau respawn và đổi world.
- Không ghi đè scoreboard của plugin khác. Có TAB thì cho chọn chế độ `papi` để TAB hiển thị.
- Placeholder: `%tutien_danhhieu%`, `%tutien_canhgioi%`, `%tutien_tang%`. Giữ placeholder cũ.

```yaml
bang-ten:
  che-do: display   # display | papi | tat
  do-cao: 0.35
  tam-nhin: 32
  an-khi-ngoi: true
```

**Nghiệm thu:** không nhân đôi sau relog/chết/reload; teleport bình thường; 2 người nhìn nhau thấy đúng.

---

## MODULE 3: GIAO DIỆN & PHÔNG CHỮ

**File:** `GiaoDien`, `Menu`, `SachHuongDan`, `Lang`, `VatPham`; tạo mới thư mục `resourcepack/`.

**Resource pack:** `pack_format: 22`.

```
resourcepack/
  pack.mcmeta
  assets/tutien/font/gui.json
  assets/tutien/textures/gui/
  assets/tutien/textures/item/
  assets/tutien/models/item/
  assets/minecraft/models/item/   # override custom_model_data
```

**Yêu cầu**
- Nền GUI là bitmap glyph trong tiêu đề, căn bằng provider `space`; glyph dùng vùng `\uE000-\uF8FF`.
- Chữ thường dùng font mặc định. Font TTF phải đủ dấu tiếng Việt và có giấy phép phân phối.
- Có bảng quản lý `CustomModelData` và glyph để không trùng ID.
- Không có pack vẫn dùng được GUI bằng item vanilla. Theo dõi `PlayerResourcePackStatusEvent`.
- Nhận diện menu bằng `InventoryHolder`, **không so sánh tiêu đề**.
- Chặn lấy item: shift-click, phím số, phím F, kéo chuột, double-click, drop.
- Kiểm tra lại điều kiện ở server lúc click và chống click đôi.
- Menu chính 54 ô: Tu luyện, Công pháp, Kỹ năng, Linh căn, Danh hiệu, Trang bị, Tông môn, Hướng dẫn.

```yaml
resource-pack:
  bat: false
  url: ""
  sha1: ""
  bat-buoc: false
```

**Test chuỗi:** `Ắ Ằ Ẳ Ẵ Ặ ế ề ể ễ ệ ơ ư đ Đ`

**Nghiệm thu:** đủ dấu ở GUI scale 2, 3, 4; không dup item; từ chối pack vẫn chơi được.

---

## MODULE 4: HIỆU ỨNG HẠT & ÂM THANH

**File:** `HieuUng`, `ThiTrien`, `NguHanh`, `DoKiep`.

**API cần có**
- `xoanOc(tam, banKinh, cao, soVong, mau, thoiGian)`
- `tia(tu, den, matDo, mau)`
- `haoQuang(player, kieu, mau)`
- `vongTron(...)`, `noTung(...)`, `loiKiep(...)`

**Công thức**
- Spiral: `x = r·cos(t)`, `z = r·sin(t)`, `y = h·t/(2π·n)`, với `t` từ 0 đến `2πn`.
- Beam: nội suy từ A đến B, bước 0.25–0.5 block, dừng khi raytrace chạm block.
- Aura: 2 vòng lệch pha π quanh người, cập nhật mỗi 4 tick.

| Hành | Màu | Hạt | Âm thanh |
|---|---|---|---|
| Kim | `#FFD700` | `REDSTONE`, `CRIT` | `BLOCK_ANVIL_LAND` (nhỏ) |
| Mộc | `#3CB371` | `VILLAGER_HAPPY` | `BLOCK_GRASS_BREAK` |
| Thủy | `#1E90FF` | `WATER_SPLASH` | `ENTITY_PLAYER_SPLASH` |
| Hỏa | `#FF4500` | `FLAME` | `ENTITY_BLAZE_SHOOT` |
| Thổ | `#A0722D` | `BLOCK_CRACK` | `BLOCK_STONE_BREAK` |

**Yêu cầu**
- Hiệu ứng tách khỏi sát thương: tắt hạt không đổi gameplay.
- Một scheduler trung tâm, không tạo một task cho mỗi hạt.
- Tính sẵn sin/cos; chỉ gửi cho người chơi trong tầm nhìn.
- Vượt ngân sách hạt thì giảm mật độ, ưu tiên chiêu hơn aura.
- Người chơi chọn mức: `tat | thap | vua | cao`.
- `REDSTONE` cần `DustOptions`, `BLOCK_CRACK` cần `BlockData`.
- Lôi kiếp dùng `strikeLightningEffect`, sát thương tính riêng.

```yaml
hieu-ung:
  tam-nhin: 32
  toi-da-hat-moi-nguoi-moi-tick: 150
  toi-da-hat-toan-server-moi-tick: 3000
  aura-chu-ky-tick: 4
```

**Nghiệm thu:** 20 aura và 5 chiêu cùng lúc, so sánh bằng `spark` trước/sau; quit giữa chiêu không sót task.

---

## MODULE 5: CHỦ THÀNH & TÔNG MÔN

**File:** `LuuPhai`, `TrieuKhongGian`, `Lenh`; tạo mới `CongTrinh.java`, thư mục `schematics/`.

**Giải pháp chọn:** dán file `.schem` qua WorldEdit API, ưu tiên FAWE. Không hardcode công trình lớn bằng `setBlock`. Không có WE/FAWE thì chỉ bật builder nhỏ, chia theo tick.

| Công trình | Kích thước gợi ý | Hạng mục |
|---|---|---|
| Chủ Thành | 200×200 | Quảng trường spawn, 4 cổng, chợ, đài phi thăng, NPC |
| Tông Môn cấp 1 | 48×48 | Sơn môn, đại điện, bồ đoàn thiền |
| Tông Môn cấp 2 | 80×80 | Thêm tàng kinh các, luyện đan phòng |
| Tông Môn cấp 3 | 120×120 | Thêm linh mạch, hộ sơn đại trận, diễn võ trường |

**Quy trình dán:** kiểm tra quyền và tài nguyên → kiểm tra vùng trống, world border, chồng lấn claim → preview viền hạt → xác nhận trong 30 giây → **snapshot vùng cũ** → dán → lưu metadata → báo kết quả.

**Yêu cầu**
- Lệnh: `/tutien congtrinh <list|preview|dan|hoantac|nangcap>`.
- Mỗi lúc chỉ chạy một job. Lỗi thì khôi phục snapshot và hoàn tài nguyên.
- Giữ cùng điểm neo và hướng giữa các cấp. Nâng cấp không được xóa rương hay block người chơi đặt; có xung đột thì dừng và báo.
- Lưu: ID, tông môn, cấp, world, gốc, góc xoay, biên vùng.
- Bảo vệ vùng qua WorldGuard nếu có.
- Chống path traversal: chỉ nhận tên schematic có trong danh sách config.
- Chỉ dùng schematic tự xây hoặc có giấy phép.

**Nghiệm thu:** dán, xoay 90°, hoàn tác đúng trên world test; restart vẫn nhận công trình; không ghi đè claim khác.

---

## MODULE 6: CÂN BẰNG TU LUYỆN

**File:** `TuLuyen`, `CanhGioi`, `LinhCan`, `CongPhap`, `NguoiChoi`, `SuKien`, `VatPham`, `TrangBi`.

### 6.1 XP thiền
**Mốc:** nhân vật mới, hệ số ×1, thiền liên tục 24 giờ thì đạt **Luyện Khí tầng 4**.

Tốc độ gốc 1 XP/giây:

| Lên tầng | XP cần | Thời gian | Cộng dồn |
|---|---:|---:|---:|
| 1 → 2 | 14.400 | 4 giờ | 4 giờ |
| 2 → 3 | 28.800 | 8 giờ | 12 giờ |
| 3 → 4 | 43.200 | 12 giờ | **24 giờ** |

- `XP = giây thực × xp-goc × min(tích hệ số, tran-he-so)`.
- Tính theo thời gian thực đã trôi qua, không theo số tick, để lag không làm sai tốc độ. Giới hạn mỗi lần cộng để tránh nhảy XP.
- Giữ phần lẻ bằng `double`.
- Mặc định chỉ tính khi online và đang thiền. Di chuyển, bị đánh, teleport thì ngắt.
- Từ tầng 4 trở đi: đề xuất bảng XP mới dựa trên bảng hiện có, không tự ý áp dụng.

### 6.2 Linh thạch 1%
- Mỗi mob hợp lệ do người chơi giết có đúng **1%** rơi 1 linh thạch: `ThreadLocalRandom.current().nextDouble() < 0.01`.
- Loại mob từ spawner, trứng, sinh sản, lệnh. Đánh dấu nguồn bằng PDC lúc spawn.
- Looting không tăng tỉ lệ. Boss có bảng rơi riêng.
- Linh thạch nhận diện bằng PDC, không theo tên/lore.

### 6.3 Chỉ số mỗi tiểu cấp
| Chỉ số | Mỗi tiểu cấp | Trần trong một đại cảnh giới (9 tầng) |
|---|---:|---:|
| Máu | +1 | +8 |
| Sát thương | +1% | +8% |
| Phòng thủ | +0,25 | +2 |
| Linh lực tối đa | +10 | +80 |
| Hồi linh lực | +0,1/giây | +0,8/giây |

- Tầng 1 là mốc gốc nên có 8 lần cộng. Thưởng đại cảnh giới tính riêng.
- Tính lại từ gốc mỗi lần, không cộng chồng. `AttributeModifier` dùng UUID cố định, gỡ cũ trước khi thêm.
- Tăng máu tối đa không tự hồi đầy máu.

```yaml
can-bang:
  thien:
    xp-goc-moi-giay: 1.0
    tran-he-so: 3.0
    toi-da-giay-moi-lan-cong: 5
    xp-luyen-khi: { 1: 14400, 2: 28800, 3: 43200 }
  linh-thach:
    ti-le: 0.01
    so-luong: 1
    chan-spawner: true
  tieu-cap: { mau: 1.0, sat-thuong: 0.01, phong-thu: 0.25, linh-luc: 10, hoi-linh-luc: 0.1 }
```

**Migration:** giữ cảnh giới và tầng; quy đổi XP hiện tại theo **phần trăm tiến độ**, không ai bị tụt tầng.

**Nghiệm thu:** unit test 86.400 giây → đúng tầng 4, dư 0 XP; mô phỏng 1 triệu lần rơi được khoảng 1%; relog 10 lần chỉ số không đổi.

---

## MODULE 7: LỆNH TEST/DEBUG OP

**File:** `Lenh`, `plugin.yml`, `lang.yml`; tạo mới `LenhDebug.java`.

**Quyền:** `tutien.debug`, mặc định `op`; lệnh nguy hiểm cần thêm `tutien.debug.nguyhiem`.

| Lệnh `/tutien debug ...` | Tác dụng |
|---|---|
| `info <người>` | Cảnh giới, XP, linh lực, hệ số, chỉ số |
| `setcanhgioi <người> <cảnh> <tầng>` | Đặt cảnh giới |
| `xp <người> <số>` | Cộng/trừ XP |
| `linhluc <người> <số>` | Đặt linh lực |
| `thien <người> <giây>` | Mô phỏng thiền, mặc định không lưu |
| `roi <số lần>` | Mô phỏng tỉ lệ rơi, không tạo item |
| `chieu <id>` | Thử chiêu, ghi lý do bị chặn |
| `hieuung <spiral\|beam\|aura> <hành>` | Xem hiệu ứng |
| `dokiep <người>` | Chạy thử độ kiếp |
| `bangten <người>` | Tạo lại bảng tên |
| `hieunang` | Số task, display, hạt/tick, cache |
| `reset <người>` | Backup rồi reset, cần xác nhận |

**Yêu cầu:** tab-complete theo quyền; kiểm tra số âm, NaN, tràn số; chạy được từ console nếu không cần vị trí; `reset` yêu cầu gõ `xacnhan` trong 15 giây; ghi `logs/debug.log` gồm ai, lúc nào, giá trị cũ → mới.

**Nghiệm thu:** người thường không chạy và không thấy gợi ý; tham số sai không ném exception.

---

## MODULE 8: KIẾN TRÚC & ĐÓNG GÓI

### 8A. Nền tảng (làm trước)
- Audit trước: vòng đời plugin, listener, task, nơi lưu dữ liệu, static state, I/O trên main thread. Xếp lỗi theo mức nặng.
- Chuyển package dần, mỗi bước vẫn build được:

```
core/       TuTienPlugin, Luat, Lang, T
nguoichoi/  NguoiChoi, Kho
tuluyen/    TuLuyen, CanhGioi, LinhCan, CongPhap, DoKiep, NguHanh
chieu/      KyNang, ThiTrien, KiemTraChieu, HieuUng
giaodien/   GiaoDien, Menu, BangTen, SachHuongDan
vatpham/    VatPham, TrangBi, KyNghe
thegioi/    ChoDen, LuuPhai, TrieuKhongGian, CongTrinh
tichhop/    Papi, Tien, TienVault
lenh/       Lenh, LenhDebug
```

- Đổi package của main class thì cập nhật `main` trong `plugin.yml`. Không đổi tên plugin, để giữ thư mục dữ liệu.
- Lưu dữ liệu: snapshot trên main → ghi async vào file tạm → đổi tên atomic. Ghi tuần tự theo UUID. Autosave 5 phút.
- `onDisable`: ngừng nhận việc, lưu đồng bộ, dọn task và entity.
- Thêm `config-version`; migration có backup.

### 8B. Phát hành (làm cuối)
- Giữ build tool hiện có; chưa có thì dùng Gradle Kotlin DSL, Java toolchain 17.
- `paper-api:1.20.4-R0.1-SNAPSHOT` và API plugin ngoài để `compileOnly`, không shade.
- `api-version: '1.20'`; `softdepend: [Vault, PlaceholderAPI, WorldEdit, FastAsyncWorldEdit, WorldGuard, TAB]`.
- JUnit cho công thức XP, chỉ số, migration.
- Sản phẩm: `TuTien-1.5.0.jar`, `TuTien-ResourcePack-1.5.0.zip`, SHA-1 của pack, `CHANGELOG.md`, hướng dẫn nâng cấp và rollback.

**Nghiệm thu:** build sạch; server khởi động khi có và không có softdepend; nâng cấp từ dữ liệu 1.4.0 không mất gì; restart 3 lần không lỗi.

---

## MẪU GIAO VIỆC

> Áp dụng PHẦN CHUNG và MODULE [số]. Đọc source đính kèm, tóm tắt hiện trạng, rồi sửa code hoàn chỉnh. Không làm module khác. Kết thúc bằng checklist nghiệm thu, ghi rõ mục nào đã test và mục nào chưa.
````

**Hai điểm ở Module 6 bạn nên xác nhận:**
- **"24/24 Luyện Khí 4"**: tôi hiểu là nhân vật mới thiền liên tục 24 giờ thì *đạt* tầng 4. Nếu ý bạn là hoàn thành tầng 4 thì cần chia lại bảng XP.
- **"Linh thạch 1%"**: tôi hiểu là mỗi mob hợp lệ bị giết có 1% cơ hội rơi 1 viên. Nếu linh thạch rơi khi thiền hoặc đào quặng thì sửa mục 6.2.

Các con số chỉ số tiểu cấp là đề xuất khởi điểm, nên so với `config.yml` hiện tại trước khi áp dụng.
