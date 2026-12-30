# HƯỚNG DẪN ADMIN SETUP — PLUGIN `TuTien v1.9.0`

Tài liệu riêng liệt kê đầy đủ lệnh setup **Chủ Thành**, **NPC**, **khóa vùng bảo vệ**, **Bí Tịch (Pháp Thuật / Thần Thông / Bị Động)** và **quản lý Skill Mode** để Chủ Nhân tự cấu hình theo ý muốn.

> **Quyền hạn yêu cầu:** OP hoặc permission `tutien.admin`  
> **Tiền tố lệnh chính:** `/ttop` (alias: `/ttadmin`)

---

## 1. Setup Chủ Thành & Khóa Vùng Bảo Vệ

| Lệnh | Công dụng |
|---|---|
| `/ttop city` | Dịch chuyển về Chủ Thành |
| `/ttop city info` | Xem thông tin world, tọa độ spawn, trạng thái khóa & bán kính bảo vệ |
| `/ttop city setspawn` (hoặc `/ttop setspawn`) | Đặt điểm dịch chuyển `/spam` ngay tại vị trí đang đứng (lưu cả hướng nhìn yaw/pitch) |
| `/ttop city lock on` | **Bật khóa** vùng bảo vệ Chủ Thành (chống phá/đặt block & chống PvP người thường) |
| `/ttop city lock off` | **Tắt khóa** vùng bảo vệ Chủ Thành |
| `/ttop city radius <số>` | Chỉnh bán kính vùng bảo vệ quanh tâm Chủ Thành (`5` → `500` block, mặc định `60`) |
| `/ttop rebuildcity` | Xây lại toàn bộ Tiên Vực Chủ Thành 90×90 và spawn lại NPC mặc định |

> **Mẹo:** Trong `config.yml`, mục `trieu-khong-gian`:
> ```yaml
> trieu-khong-gian:
>   bat: true
>   world: trieu_khong_gian
>   khoa-vung: true
>   ban-kinh-bao-ve: 60
> ```
> Sửa xong gõ `/ttop reload` để áp dụng ngay.

---

## 2. Tạo, Di Chuyển & Quản Lý NPC (Tự Đặt Không Cần Citizens)

NPC tự đặt được lưu trong `plugins/TuTien/npcs.yml`, **bất tử, không bị đẩy, không nhân đôi sau khi restart**.

| Lệnh | Công dụng |
|---|---|
| `/ttop npc spawn <loại>` | Đặt NPC ngay tại vị trí & hướng nhìn đang đứng |
| `/ttop npc move <id>` | **Dời NPC có sẵn (`#<id>`)** sang vị trí & hướng nhìn đang đứng |
| `/ttop npc remove` | Gỡ NPC tự đặt gần nhất trong bán kính 6 ô |
| `/ttop npc list` | Liệt kê toàn bộ NPC tự đặt (kèm ID, loại, world, tọa độ) |
| `/ttop npc clear` | Xóa toàn bộ NPC tự đặt |
| `/ttop npc spawn chuthanh` | Spawn lại đủ 7 NPC mặc định của Chủ Thành |
| `/ttop npc clear chuthanh` | Xóa toàn bộ NPC mặc định của Chủ Thành |

### Danh sách `<loại>` NPC tự đặt hỗ trợ:
| Mã `<loại>` | Tên hiển thị | Giao diện mở ra |
|---|---|---|
| `thuongnhan` | Linh Đan Thương Nhân | Cửa hàng đan dược (`/tushop`) |
| `luyendan` | Luyện Đan Đại Sư | Lò luyện đan (`/luyendan`) |
| `phabao` | Pháp Bảo Các Chủ | Pháp Bảo Các (`/phabao`) |
| `nhiemvu` | Nhiệm Vụ Trưởng Lão | Nhiệm vụ ngày/tuần & Chính Tuyến (`/nhiemvu`) |
| `choden` | Hắc Thị Thương Nhân | Chợ Đen (`/choden`) |
| `tangkinh` | Tàng Kinh Trưởng Lão | Tàng Kinh Các + Tiệm Bí Tịch (`/tangkinh`) |
| `dotpha` | Hộ Pháp Đột Phá | Menu xác nhận Đột Phá / Độ Kiếp |
| `tui` | Trữ Vật Chấp Sự | Túi Trữ Vật (`/tui`) |

---

## 3. Phát Sách Bí Tịch (Pháp Thuật, Thần Thông, Bị Động)

Từ bản **v1.9.0**, hệ thống **không tự mở khóa chiêu thức/bị động khi lên cấp nữa**. Người chơi phải:
- Mua sách Bí Tịch tại **Tàng Kinh Các** (`/tangkinh`)
- Hoặc hoàn thành **Nhiệm Vụ Chính Tuyến** (`/nhiemvu` → nút **Nhiệm Vụ Chính Tuyến**)
- Sau đó **chuột phải quyển sách** để học!

### Lệnh phát sách cho Admin:
```text
/ttop book <tên_người_chơi> <mã_sách>
```
Hoặc dùng `/ttop give <người> <mã_sách>`.

### Mã Sách Pháp Thuật / Chiêu Thức (Gán ô `1-4` tại `/kynang`):
- `KN_LANG_BA` — Lăng Ba Vi Bộ
- `KN_HOA_CAU` — Hỏa Cầu Thuật
- `KN_NGU_KHI` — Tốc Hành Ngự Phong
- `KN_NGU_PHONG` — Ngự Phong Thuật
- `KN_HOI_XUAN` — Hồi Xuân Thuật
- `KN_KIM_CANG` — Kim Cang Hộ Thể
- `KN_NGU_KIEM` — Ngự Kiếm Thuật *(bắt buộc cầm kiếm trên tay; kiếm biến mất và bay dưới chân)*
- `KN_LOI_DINH` — Dương Lôi

### Mã Sách Thần Thông (Gán ô `Z / X / C / V / B` tại `/thanthong`):
- `TT_THIEN_PHAT_LOI` — Thiên Phạt Lôi Kiếp (gợi ý ô `Z`)
- `TT_VAN_KIEM_QUY_TONG` — Vạn Kiếm Quy Tông (gợi ý ô `X`)
- `TT_PHAP_THIEN_TUONG_DIA` — Pháp Thiên Tượng Địa (gợi ý ô `C`)
- `TT_TINH_THAN_HO_THE` — Tinh Thần Hộ Thể (gợi ý ô `V`)
- `TT_PHA_KHONG_DON` — Phá Không Độn (gợi ý ô `B`)

### Mã Sách Tâm Pháp Bị Động (Bật/tắt tại `/noitai`):
- `NT_TU_HOI_LINH` — Tự Hồi Linh
- `NT_HO_THE_KHI_THUAN` — Hộ Thể Khí Thuẫn
- `NT_KIEM_Y_BOC_PHAT` — Kiếm Ý Bộc Phát
- `NT_LINH_THAN_HAP_THU` — Linh Thần Hấp Thu
- `NT_BAT_KHUAT` — Bất Khuất

---

## 4. Lệnh Quản Lý Skill, Test Nhanh & Hệ Thống

| Lệnh | Công dụng |
|---|---|
| `/ttop skill unlockall <người>` | Mở khóa toàn bộ Pháp Thuật, Thần Thông & Bị Động cho `<người>` |
| `/ttop skill clear <người>` | Xóa toàn bộ skill đã học & gỡ sạch các ô trang bị của `<người>` |
| `/ttop nocd [người] [on|off|clear]` | Xóa & bật/tắt chế độ không hồi chiêu (test cả Pháp Thuật lẫn Thần Thông) |
| `/ttop test max` | Hóa Thần 9 + Cực Phẩm + Max toàn bộ Pháp Thuật/Thần Thông/Bị Động |
| `/ttop test reset` | Reset về Phàm Nhân |
| `/ttop set <người> <cảnh_giới> <tầng>` | Set cảnh giới (`0-5`) & tầng (`1-9`) |
| `/ttop addtuvi <người> <số>` | Cộng tu vi |
| `/ttop addlt <người> <số>` | Cộng Linh Thạch vào ví |
| `/ttop title <người> <danh_hiệu>` | Cấp & đeo danh hiệu |
| `/ttop choden` | Ép làm mới hàng Chợ Đen ngay |
| `/ttop reload` | Tải lại `config.yml` |
| `/ttop sync` | Kiểm tra kết nối Vault, PlaceholderAPI, Triều Không Gian |

---

## 5. Hướng Dẫn Dùng Skill Mode (`F`) & Thần Thông (`Z/X/C/V/B`)

### A. Giao diện trang bị
- **Pháp Thuật / Chiêu Thức:** `/kynang` (mở danh sách sách đã học bên trái, **4 ô trang bị `1-4`** bên phải → bấm sách rồi bấm ô để gán, chuột phải ô để gỡ, chuột phải sách để nâng cấp).
- **Thần Thông:** `/thanthong` (danh sách sách bên trái, **5 ô trang bị `Z / X / C / V / B`** bên phải).
- **Bị Động:** `/noitai` (danh sách sách bên trái, **3 ô đang bật** bên phải).

### B. Cách tung chiêu
- **Trong game (Vanilla 100%, không cần mod):**
  1. Nhấn phím **`F`** để **Bật Chế Độ Skill** (action bar hiện danh sách các ô đã gán).
  2. Bấm phím số **`1`, `2`, `3`, `4`** để tung **Pháp Thuật** ở ô 1–4.
  3. Bấm phím số **`5`, `6`, `7`, `8`, `9`** để tung **Thần Thông** ở ô **Z, X, C, V, B**.
  4. Nhấn **`F`** lần nữa để **Thoát Chế Độ Skill** (không mất hay đè bất kỳ vật phẩm nào trên hotbar).
- **Nếu dùng mod client gắn phím (Macro / Keybind Mod):**
  - Minecraft server thuần không đọc trực tiếp phím `Z/X/C/V/B` từ client vanilla.
  - Gắn phím **`Z, X, C, V, B`** trong mod client chạy lệnh:
    - `/thanthong cast z`
    - `/thanthong cast x`
    - `/thanthong cast c`
    - `/thanthong cast v`
    - `/thanthong cast b`

### C. Ngự Kiếm Thuật
- **Bắt buộc cầm kiếm** trên tay chính trước khi thi triển (`_SWORD`).
- Khi kích hoạt: thanh kiếm **lập tức biến mất khỏi tay** và **xuất hiện dưới chân** bằng **đúng mô hình (type, tên, enchant, CustomModelData)** của thanh kiếm đó.
- Khi hạ cánh / tắt `/ngukiem` / chết / thoát game / tắt server: plugin tự trả lại đúng thanh kiếm về tay (hoặc túi đồ nếu ô cũ đã có đồ).
