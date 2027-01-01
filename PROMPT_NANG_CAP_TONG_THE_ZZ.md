# PROMPT NÂNG CẤP TỔNG THỂ ĐỢT LỚN PLUGIN `TuTien` (GỬI ZZ)

> Bạn là lập trình viên Java chuyên nghiệp đang nâng cấp đợt lớn plugin Minecraft Paper **`TuTien`** tại `/home/container/tutien_work/TuTien` (tương thích **Paper 1.21.11**, tuyệt đối không dùng API đã xóa như `Tag.TALL_FLOWERS`).
> Hãy **đọc kỹ source code thực tế** trước khi sửa, giữ nguyên hệ thống dữ liệu cũ (không làm mất save người chơi), viết code sạch, tối ưu TPS (giữ vững 20 TPS), báo cáo rõ từng thay đổi và build jar thành công (`mvn -q package -DskipTests`).

> [!IMPORTANT]
> **TƯ DUY THIẾT KẾ CỐT LÕI CHO ĐỢT LỚN NÀY**
> 1. **Phạm vi nội dung trọng tâm:** Toàn bộ hệ thống mới (Phân phe Chính/Tà, Công pháp → Công thức Luyện Khí/Pháp Bảo, Vật liệu rớt theo nhóm, Giảm ngưỡng pháp thuật/thần thông) tập trung **hoàn toàn ở 2 đại cảnh giới `LUYỆN KHÍ` và `TRÚC CƠ`** — đồng thời **giữ và sửa đầy đủ toàn bộ các hạng mục cũ** (lỗi dame `^2`/Kim Đan, bật/tắt chiêu, tầm xa, duration, đan dược, trang bị hộ thân, phù lục, dược thảo năm tuổi).
> 2. **Phong cách hình ảnh — HÙNG VĨ, TRÁNG LỆ, KHÔNG GÒ BÓ:**
>    - **HẠN CHẾ TỐI ĐA việc vẽ/ghép model 3D rườm rà trong `MoHinh.java`.**
>    - **Ưu tiên dùng hiệu ứng Minecraft thuần** để tạo khí thế rộng lớn, tự do và mượt TPS:
>      - `Particle` mật độ cao phân tầng màu/kích thước (cột sáng, vòng trận pháp mặt đất, xoáy linh khí, sóng xung kích, vệt chém, mưa lôi/kiếm).
>      - Tia sét thật/ảo (`strikeLightningEffect`), âm thanh Minecraft phân tầng (`playSound` theo khoảng cách, bass/chime/thunder/trident).
>      - Khối/vật phẩm vanilla đơn giản (kiếm, rìu, đinh ba, đèn biển, kính màu, obsidian...) bay/xoay nhẹ hoặc **chỉ giữ 1–3 mảnh Display gọn** khi thật sự cần điểm nhấn, **không** ngồi ghép hàng chục mảnh block bị cứng nhắc và tốn TPS.
>      - Quy mô lớn (bán kính rộng, cột trời cao, nhiều đợt liên tiếp) thay cho tiểu tiết model nhỏ hẹp.

---

## PHẦN A — NÂNG CẤP ĐỢT LỚN MỚI (CHÍNH / TÀ • CÔNG THỨC THEO CÔNG PHÁP • LUYỆN KHÍ & TRÚC CƠ)

### A1. Phân Chia Nhóm Chính – Tà & Hệ Phái (`LuuPhai.java`, `BoCongPhap.java`, `CongPhap.java`, `NguoiChoi.java`)

- Hiện tại có 5 lưu phái (`KIEM_TU`, `THE_TU`, `DAO_TU`, `PHAT_TU`, `MA_TU`) và 10 bộ kỳ thư (`HUYET`, `HON`, `LOI`, `TINH`, `CUUDAO`, `LUANHOI`, `PHUONG`, `LIEN`, `TAOHOA`, `TRUNG`).
- **Yêu cầu bổ sung trường `phe` (Phe / Đạo Thống) rõ ràng** (enum `PhePhai`: `CHINH_DAO`, `TA_DAO`, có thể thêm `TRUNG_LAP` cho các kỳ thư cổ/trung tính hoặc chia dứt khoát 2 phe Chính – Tà):
  - **Chính Đạo (`CHINH_DAO`)**:
    - Lưu phái: `KIEM_TU` (Thanh Vân Kiếm Quyết), `THE_TU` (Man Hoang Luyện Thể Quyết), `DAO_TU` (Thái Thanh Đạo Đức Kinh), `PHAT_TU` (Đại Nhật Như Lai Chú).
    - Kỳ thư thiên Chính: `LOI` (Cửu Thiên Lôi Điển), `LIEN` (Cửu Kiếp Thanh Liên), `LUANHOI` (Luân Hồi Ấn), `TINH` (Tinh Hà Nghịch Chuyển), `PHUONG` (Bất Tử Phượng Hoàng Phần Thiên Lục), `TAOHOA` (Âm Dương Tạo Hóa Lô).
  - **Tà Đạo (`TA_DAO`)**:
    - Lưu phái: `MA_TU` (Cửu U Phệ Hồn Điển).
    - Kỳ thư thiên Tà: `HUYET` (Huyết Hải Kinh), `HON` (Vạn Hồn Lục), `CUUDAO` (Thái Nhất Cửu U Đao), `TRUNG` (Phệ Kim Trùng Kinh).
- **Cơ chế gắn kết Chính – Tà thực tế:**
  - Hiển thị rõ nhãn phe (`&b[Chính Đạo]` / `&4[Tà Đạo]`) trong hồ sơ, bảng xếp hạng, menu `/congphap`, `/luyenkhi`, lore vật phẩm và chat tag.
  - **Tương khắc Chính – Tà**:
    - Đánh khác phe (Chính gặp Tà) được thưởng sát khí/công đức & có bonus nhẹ khi dùng pháp bảo khắc chế (ví dụ: Kiếm Gỗ Đào / Phật Tu / Lôi Điển khắc Tà; Huyết / Ma / Hồn hút huyết Chính Tu).
    - Tự động phân loại quái/tu sĩ NPC thành phe tương ứng (`CHINH_DAO` / `TA_DAO` / `YEU_THU` / `TRUNG_LAP`) để rơi đúng vật liệu phe.
  - **Học công pháp Chính/Tà**: Cho phép người chơi xem rõ công pháp thuộc phe nào, hệ phái nào trước khi lĩnh ngộ/chuyển tu. Giữ tương thích save cũ (tự suy luận `phe` từ `LuuPhai` và `kyThu` nếu player chưa có field `phe`).

### A2. Phân Chia Luyện Pháp Khí, Pháp Bảo, Đan/Phù Theo Hệ Phái & Khóa Công Thức Theo Công Pháp (`LuyenKhiMenu.java`, `PhapKhi.java`, `PhaBao.java`, `luyenkhi/luyen_khi_recipes.yml`, `CongPhap.java`, `BoCongPhap.java`)

- **Nguyên tắc bắt buộc (cốt lõi):**
  - Toàn bộ công thức luyện **Pháp Khí / Pháp Bảo / Trang Bị Đặc Thù** được phân nhóm riêng theo **Phe (Chính/Tà) → Hệ Phái / Bộ Công Pháp** tương ứng.
  - **CHỈ KHI NGƯỜI CHƠI ĐÃ HỌC CÔNG PHÁP ĐÓ** (`bo.co(n) == true` hoặc có `CongPhap` / `LuuPhai` đi kèm) thì **công thức luyện đi kèm mới được mở khóa** (trong `/luyenkhi` hiển thị rõ: đã mở / chưa mở + tên công pháp cần học).
  - Các công thức **Cơ Bản / Phổ Thông** (Kiếm Gỗ Đào, Tinh Kiếm, Linh Bì Giáp, Cốt Giáp...) vẫn cho tất cả Luyện Khí học/rèn bình thường để tân thủ không bị kẹt.
- **Giao diện `/luyenkhi` mới:**
  - Phân tab/nhóm trực quan:
    - **Phổ Thông (Luyện Khí cơ bản)**
    - **Chính Đạo** (lọc theo Kiếm Tu / Thể Tu / Đạo Tu / Phật Tu / Lôi / Liên / Tinh / Phượng / Tạo Hóa / Luân Hồi)
    - **Tà Đạo** (lọc theo Ma Tu / Huyết Hải / Vạn Hồn / Cửu U Đao / Phệ Kim Trùng)
  - Mỗi công thức ghi rõ: `Cảnh giới (Luyện Khí / Trúc Cơ)`, `Phe`, `Công pháp mở khóa`, `Nguyên liệu`, `Khí tức / Hiệu ứng` và nút lọc *"Chỉ hiện công thức đã mở"*.
  - Khi học 1 `CongPhap` / `BoCongPhap` mới, hiện thông báo rõ: *"Đã mở khóa X công thức luyện chế đi kèm công pháp..."*.

### A3. Bổ Sung Pháp Khí & Pháp Bảo Theo Từng Môn Công Pháp — Chỉ Ở Luyện Khí & Trúc Cơ (`PhapKhi.java`, `PhaBao.java`, `luyenkhi/luyen_khi_recipes.yml`)

- Mở rộng đa dạng pháp khí/pháp bảo mới, chia đúng **Phe**, **Công Pháp mở khóa**, và **chỉ nằm ở Luyện Khí (hạ/trung/thượng/cực phẩm) & Trúc Cơ (Linh Khí / Hạ-Trung-Thượng Phẩm Pháp Bảo)**:
  - **Kiếm Tu (`KIEM` — Chính):**
    - *Luyện Khí:* Thanh Vân Mộc Kiếm, Kiếm Cốt Phi Kiếm (rèn từ Kiếm Cốt).
    - *Trúc Cơ:* Thanh Liên Kiếm Hạp, Tứ Tượng Kiếm Phách.
  - **Thể Tu (`THE` — Chính):**
    - *Luyện Khí:* Man Hoang Thiết Quyền, Huyền Thạch Hộ Uyển.
    - *Trúc Cơ:* Long Tượng Trấn Ngục Chùy, Bất Diệt Đồng Chung.
  - **Đạo Tu (`DAO` — Chính):**
    - *Luyện Khí:* Thanh Mộc Phất Trần, Thái Thanh La Bàn.
    - *Trúc Cơ:* Lưỡng Nghi Bát Quái Bàn, Thái Cực Âm Dương Kính.
  - **Phật Tu (`PHAT` — Chính):**
    - *Luyện Khí:* Bồ Đề Niệm Châu, Hàng Ma Kim Cang Chử.
    - *Trúc Cơ:* Xá Lợi Phật Đăng, Đại Nhật Kim Chung.
  - **Lôi Điển (`LOI` — Chính):**
    - *Luyện Khí:* Dẫn Lôi Châm, Tử Điện Phù Ấn.
    - *Trúc Cơ:* Lôi Văn Thiên Cổ, Cửu Thiên Lôi Lệnh (Trúc Cơ bản mở rộng).
  - **Thanh Liên / Phượng / Tinh / Tạo Hóa / Luân Hồi (Chính kỳ thư):**
    - Bổ sung mỗi bộ 1–2 món đúng chất ở **Luyện Khí & Trúc Cơ** (Thanh Liên Phiến, Phượng Vũ Tiễn, Tinh Quang La Bàn, Tạo Hóa Tiểu Lô, Luân Hồi Ngọc Giản...).
  - **Ma Tu (`MA` — Tà):**
    - *Luyện Khí:* Huyết Bì Phiên (từ Da Mặt Ma Tu / Nhân Bì), Phệ Hồn Trảo.
    - *Trúc Cơ:* Thiên Ma Cốt Phiến, Cửu U Hồn Đăng.
  - **Huyết Hải (`HUYET` — Tà):**
    - *Luyện Khí:* Huyết Sát Đao, Ngưng Huyết Hồ Lô.
    - *Trúc Cơ:* Huyết Liên Bảo Tháp, Vạn Huyết Ma Phiên.
  - **Vạn Hồn (`HON` — Tà):**
    - *Luyện Khí:* Chiêu Hồn Linh, Bạch Cốt Kiếm.
    - *Trúc Cơ:* Bách Quỷ Dạ Hành Phiên, U Minh Tỏa Liên.
  - **Cửu U Đao (`CUUDAO` — Tà):**
    - *Luyện Khí:* Đoạn Thủy Đoản Đao, U Ảnh Trọng Đao.
    - *Trúc Cơ:* Cửu U Trảm Hồn Đao.
  - **Phệ Kim Trùng (`TRUNG` — Tà):**
    - *Luyện Khí:* Dưỡng Trùng Hồ Lô, Kim Trùng Châm.
    - *Trúc Cơ:* Tử Kim Trùng Hạp (nâng cấp từ Trùng Hạp cũ).
- Giữ nguyên toàn bộ **Pháp Khí cũ** trong `PhapKhi.java` và gán lại `phe` + `boCongPhap` phù hợp (những món phổ thông để `boCongPhap = null`).
- **Nhắc lại:** Không tạo pháp bảo phức tạp kiểu ghép 20–30 block trong `MoHinh.java`; dùng icon/hạt/sóng âm/cột sáng/tia sét/kiếm ảnh vanilla hùng vĩ!

### A4. Vật Liệu Rớt Phân Theo Nhóm Riêng Biệt (Chính / Tà / Hệ Phái) — Luyện Khí & Trúc Cơ (`luyenkhi/luyen_khi_items.yml`, `luyenkhi/luyen_khi_drops.yml`, `luyenkhi/luyen_khi_mobs.yml`, `DoRoi.java`, `SuKien.java`)

- Phân tách **từng nhóm vật liệu rơi riêng biệt** (có tag `nhom-vat-lieu`, `phe`, `bac: LUYEN_KHI / TRUC_CO`, hiển thị rõ trong lore):
  - **Nhóm Chính Đạo (rớt từ Tu sĩ/NPC/Boss Chính Đạo & Bí Cảnh Chính):**
    - *Kiếm Tu:* **Kiếm Cốt** (LK/TC), Kiếm Ý Toái Phiến, Thanh Vân Thiết.
    - *Thể Tu:* **Cương Cốt**, Huyết Khí Tinh Phách, Man Hoang Bì.
    - *Đạo Tu:* **Đạo Vận Ngọc**, Phù Văn Linh Thạch, Thanh Tâm Thảo Phách.
    - *Phật Tu:* **Bồ Đề Tử**, **Xá Lợi Toái Phiến** (TC), Kim Quang Tro.
    - *Lôi Hệ:* **Lôi Tinh**, Lôi Văn Đồng, Lôi Kiếp Hôi.
  - **Nhóm Tà Đạo (rớt từ Ma Tu / Tà Tu / Boss Ma Đạo):**
    - *Ma Tu:* **Da Mặt Ma Tu (Nhân Bì)** (LK/TC), **Ma Cốt**, U Hồn Tinh, Ma Khí Kết Tinh.
    - *Huyết Hải:* **Huyết Tinh Thạch**, Ngưng Huyết Đan Phách, Huyết Ma Nha.
    - *Vạn Hồn:* **Oán Hồn Toái Phiến**, **Bạch Cốt Tinh** (TC), Quỷ Hỏa Hạch.
    - *Cửu U / Trùng:* **U Ảnh Thiết**, **Trùng Xác Vàng**, Tử Kim Độc Tuyến.
  - **Nhóm Yêu Thú & Khoáng Thạch Chung (giữ & nâng cấp từ file cũ):**
    - Giữ toàn bộ `HUYEN_THIET`, `TINH_THIET`, `KIM_THIET`, `HOANG_TINH`, `XICH_DONG`, `HAN_NGOC_TOAI_PHIEN`, `GO_DAO_LINH`, `YEU_COT`, `LINH_BI`, `YEU_HUYET`, `NOI_DAN_*`...
    - Bổ sung một ít nguyên liệu **Trúc Cơ** (Yêu Đan Nhị Giai, Huyền Tinh Thạch, Linh Bì Nhị Giai, Hàn Ngọc Tinh).
- **Cân bằng drop rõ ràng:**
  - Hạ tu sĩ/NPC/quái thuộc **hệ phái nào** thì rơi ưu tiên **đúng nhóm vật liệu hệ đó** (ví dụ: giết Ma Tu rơi *Da Mặt Ma Tu / Ma Cốt*, giết Kiếm Tu rơi *Kiếm Cốt / Kiếm Ý*, giết Quỷ/Vong linh rơi *Oán Hồn / Bạch Cốt*).
  - **KHÔNG** nhồi drop dược thảo luyện đan vào quái thường (giữ đúng mục 9 bên dưới: dược thảo chủ yếu mọc tự nhiên theo năm tuổi).

### A5. Giảm Ngưỡng Cảnh Giới Pháp Thuật Xuống Luyện Khí & Nâng Tầm Thần Thông Ở Trúc Cơ (`KyNang.java`, `ThanThong.java`, `DocQuyen.java`, `Luat.java`, `PhapThuat.java`)

- **Pháp Thuật (`KyNang.java` & `DocQuyen.java`):**
  - **Hạ cảnh giới yêu cầu** phần lớn pháp thuật đang bị khóa ở Trúc Cơ (`cg=2`) / Kim Đan (`cg=3`) **xuống `LUYỆN KHÍ` (`cg=1`)** (phân tầng từ Luyện Khí tầng 1 → tầng 9).
  - Cơ chế **Luyện Khí có thể tiêu hao**: cho phép Luyện Khí thi triển bằng **tiêu hao % linh lực cao hơn** (hoặc nhẹ phản phệ/giảm quy mô nếu là đại chiêu) nhưng vẫn **cảm nhận rõ uy lực và khí thế** của pháp thuật — không bị khóa cứng chờ Trúc Cơ mới được bấm!
  - Đồng thời, khi lên **Trúc Cơ**, các pháp thuật đó giảm hao linh lực, tăng sát thương, tăng tầm xa và tăng quy mô hiệu ứng vượt trội.
- **Thần Thông (`ThanThong.java`):**
  - Hạ ngưỡng mở/thử nghiệm những thần thông cốt lõi xuống **Luyện Khí hậu kỳ (tầng 7–9)** hoặc **Trúc Cơ sơ kỳ** (bản hư ảnh/tiêu hao nặng ở Luyện Khí).
  - Ở **Trúc Cơ**: **tập trung đẩy mạnh hiệu ứng thần thông & phạm vi AoE cực lớn, hoành tráng**:
    - Tăng bán kính AoE, số đợt đánh, mật độ hạt/sét/kiếm ảnh, sóng xung kích mặt đất & bầu trời.
    - Mở đầy đủ hiệu ứng phụ (hút/đẩy, chấn động, lôi vân, vùng sáng, màn trời đổi màu/âm thanh dồn dập).
    - Ví dụ: *Lôi Hải*, *Vạn Kiếm Quy Tông*, *Ngũ Hành Diệt Thế*, *Bàn Cổ Khai Thiên*, *Huyết Ma Phượng Hoàng*, *Kiếm Vực Phong Thiên* ở Trúc Cơ phải nhìn **áp đảo, hùng vĩ, phủ kín chiến trường**.
- **Đảm bảo tính Hùng Vĩ – Ít Vẽ Model (`MoHinh.java`, `PhapTuong.java`, `HieuUng.java`, `AnhChieu.java`):**
  - Rà soát và tinh giản các mô hình ghép nhiều khối trong `MoHinh.java` (không mở rộng thêm model rườm rà cho các pháp khí/pháp bảo mới).
  - Dựng đại cảnh bằng **hiệu ứng Minecraft tự nhiên**: vòng trận particle đa tầng (cả trên trời lẫn dưới đất), trụ sáng thẳng đứng, mưa tia sét, đường chém hình quạt/trăng khuyết, sóng nổ lan tròn, vệt sáng kéo dài, âm thanh sấm/chuông/cung/gió vanilla phối hợp.
  - Tự do scale lớn theo cảnh giới **Luyện Khí → Trúc Cơ** mà không bị gò bó bởi kích thước model cứng.

---

## PHẦN B — TOÀN BỘ NÂNG CẤP & SỬA LỖI CŨ (GIỮ ĐẦY ĐỦ, ƯU TIÊN HÒA HỢP VỚI PHẦN A)

### 1. Làm Lại Lôi Kiếm — Oanh Tạc Dày Đặc Phạm Vi 100 Block
**File liên quan:** `LoiHai.java`, `VanKiem.java`, `ChieuPhapBao.java`, `ThiTrien.java`, `AnhChieu.java`, `HieuUng.java`
- Tăng **phạm vi oanh tạc lên bán kính 100 block** (scale theo Luyện Khí → Trúc Cơ, mức đầy đủ phủ trọn bán kính 100 block).
- **Mật độ cực dày**: chia nhiều **đợt (wave)** liên tiếp, mỗi đợt giáng hàng chục đến hàng trăm tia sét + kiếm ảnh (cắm xuống đất, chém chéo từ trên trời, lao thẳng vào mục tiêu).
- Phân bố đều theo ring/grid/spiral + jitter ngẫu nhiên; ưu tiên bám mục tiêu địch trong 100 block đồng thời vẫn phủ kín vùng đất trống.
- Hiệu ứng nghe nhìn **dùng Minecraft thuần** (ít model): vòng trận lôi/kiếm khổng lồ trên trời bằng particle đa tầng, tiếng sấm + tiếng kiếm rít phân tầng theo khoảng cách, tia điện nối trời–đất, khói/tia lửa tại điểm nổ (không phá block nếu chưa bật config).
- **Tối ưu TPS bắt buộc**: `BukkitRunnable` rải batch theo tick, gộp AoE damage hợp lý, tôn trọng PvP / vùng bảo vệ / config phá block, dọn sạch khi tắt plugin/reload.

### 2. Tăng Tầm Xa Cho Tất Cả Chiêu Tấn Công Tầm Xa
**File liên quan:** `KyNang.java`, `PhapThuat.java`, `ThiTrien.java`, `ChieuPhapBao.java`, `PhapBaoBay.java`, `ThanThong.java`, `DocQuyen.java`
- Kéo dài range tối thiểu **gấp 2–3 lần**:
  - Luyện Khí: **45 – 70 block**.
  - Trúc Cơ: **80 – 120 block**.
  - Thần thông / đại chiêu / phi kiếm: **120 – 180 block**.
- Tăng tốc độ đạn/kiếm khí và bán kính hitbox sweep/raycast để bắn xa không bị xuyên mục tiêu; kiểm tra `isChunkLoaded`; thêm trail kéo dài dễ nhìn từ xa; đưa range vào lore & `config.yml`.

### 3. Kéo Dài Thời Gian Tồn Tại Chiêu Pháp Bảo, Phụ Trợ & Bảo Hộ
**File liên quan:** `ChieuPhapBao.java`, `PhaBao.java`, `PhapBaoBay.java`, `KyNang.java`, `PhapThuat.java`, `NoiTai.java`, `HieuUng.java`
- **Chiêu Pháp Bảo** (Phi Kiếm hộ thân, Trấn Ấn, Đỉnh Lò, Linh Châu, Phong Linh Phiến...): tăng thời gian duy trì **x2.5 – x4** (**20s – 60s+**, scale theo phẩm chất & tế luyện).
- **Chiêu Phụ Trợ (buff)**: tăng duration **30s – 120s**, hiện thời gian còn lại trên ActionBar/BossBar.
- **Chiêu Bảo Hộ (khiên, hộ thể, kim cang, kính hộ tâm...)**: tăng duration **25s – 90s**, vòng sáng/lá chắn quanh người **hiển thị suốt thời gian tồn tại**.
- Có thông báo nhẹ khi hết hạn; đưa `duration`, `cooldown`, `linhLuc` vào `config.yml`.

### 4. Kiểm Tra Lại Phân Chiêu Theo Danh Sách Bật / Tắt
**File liên quan:** `Menu.java`, `GiaoDien.java`, `NguoiChoi.java`, `ThiTrien.java`, `KyNang.java`, `PhapThuat.java`, `ChieuPhapBao.java`, `DocQuyen.java`, `AnhChieu.java`
- Mọi chiêu đều được phân nhóm rõ (Tấn công / Tầm xa / AoE / Phụ trợ / Bảo hộ / Thần thông / Pháp bảo / Chính–Tà), không sót chiêu.
- Chiêu đã **TẮT** tuyệt đối không thi triển (kể cả hotbar, chuột phải, macro, combo, pháp bảo tự kích hoạt).
- Chiêu đang **BẬT** chạy đúng logic, hiển thị rõ xanh/đỏ trong GUI, lưu bền vững qua logout/restart.
- Rà soát xung đột phím/trigger; thêm nút **Bật tất cả / Tắt tất cả** theo từng nhóm.

### 5. Kiểm Tra & Sửa Toàn Bộ Hệ Số Sát Thương (`^2` / Kim Đan Đánh Không Chết)
**File liên quan:** `Luat.java`, `CanhGioi.java`, `SuKien.java`, `ThiTrien.java`, `KyNang.java`, `TrangBi.java`, `PhaBao.java`, `LuuPhai.java`, `UyAp.java`
- Audit toàn bộ `Math.pow`, `^`, `*` chồng tầng trong hệ thống sát thương.
- Kiểm tra:
  - Trần `Attribute.MAX_HEALTH` / `1024` so với `st` thực tế.
  - Phòng ngự % (`pn`) cộng dồn vượt ngưỡng hoặc trừ lặp 2 lần.
  - Đọc nhầm biến `st` / thiếu nhân cảnh giới / cast `int` về `0`.
  - **i-frame 10 ticks của Minecraft** nuốt mất multi-hit của Lôi Kiếm / combo (`setNoDamageTicks(0)` hợp lý).
  - Áp chế cảnh giới (`UyAp.java`) phải tạo hệ số cộng sát thương & xuyên giáp rõ khi đánh thấp hơn đại cảnh giới.
- Mục tiêu cân bằng: **Luyện Khí** có thực lực rõ; **Trúc Cơ** áp đảo Luyện Khí (1–3 chiêu); **Kim Đan** miểu sát / 1–2 đấm chết quái thường & đánh Trúc Cơ thấm máu rõ rệt, **tuyệt đối không còn cảnh Kim Đan đấm mãi không chết**.
- **Bắt buộc xuất bảng so sánh TRƯỚC / SAU** (HP, ST đánh tay, ST chiêu, PN, số đấm hạ quái thường / cảnh giới dưới).

### 6. Mở Rộng Đan Dược (`LuyenDan.java`, `VatPham.java`) — Ưu Tiên Bậc Luyện Khí & Trúc Cơ
- Mở rộng đa dạng đan dược (chính yếu Nhất–Tam phẩm cho Luyện Khí & Trúc Cơ, hỗ trợ sẵn bậc cao cũ):
  - **Hồi Phục:** Hồi Xuân Đan (tiểu/trung/đại), Tái Sinh Đan, Huyết Tinh Đan, Hoàn Hồn Đan.
  - **Tu Luyện:** Tụ Khí Đan, Bồi Nguyên Đan, Ngưng Đan, Tụ Linh Đan, Thông Thiên Đan.
  - **Đột Phá / Độ Kiếp:** Trúc Cơ Đan, Kết Kim Đan, Hộ Mạch Đan, Tị Lôi Đan, Kháng Kiếp Đan, Phá Cảnh Đan.
  - **Chiến Đấu / Buff:** Cuồng Bạo Đan, Kim Thân Đan, Thần Hành Đan, Phá Giáp Đan, Kiếm Ý Đan, Hấp Huyết Đan.
  - **Đặc Biệt:** Tẩy Tủy Đan, Cải Mệnh Đan, Giải Độc Đan, Tị Cốc Đan.
- Có phẩm chất (Hạ / Trung / Thượng / Cực / Đan Văn) và cân nhắc cơ chế **Đan Độc**.

### 7. Hệ Thống Ô Trang Bị Pháp Khí Hộ Thân (`OTrangBi.java`, `TrangBi.java`, `LuyenKhiMenu.java`, `Luat.java`)
- GUI riêng (`/trangbi` / `/hothan` hoặc tab trong `LuyenKhiMenu`) tách khỏi giáp vanilla:
  1. **Nội Giáp / Pháp Y** (HP, PN, kháng nguyên tố).
  2. **Hộ Tâm Kính** (chắn chí mạng, giảm bạo kích).
  3. **Ngọc Bội / Linh Bội** (hồi linh lực, tăng tu luyện, chống áp chế).
  4. **Linh Giới / Nhẫn** (chí mạng, hút máu, túi trữ vật).
  5. **Hộ Phù Đeo Người** (tự kích hoạt cứu mạng khi HP dưới 25%–30%).
  6. **Pháp Bảo Hộ Thân** (hộ thể quanh người, phản đòn / chặn đạn — hiển thị hiệu ứng sáng gọn, không vẽ model nặng).
- Hỗ trợ **Set Bonus** theo **Chính Đạo / Tà Đạo / Hệ Phái** (Kiếm Tu, Thể Tu, Ma Tu, Huyết Tu...).
- Mặc/tháo cập nhật chỉ số ngay trong `Luat.java`, kiểm tra cảnh giới yêu cầu.

### 8. Thêm Nhiều Phù Lục (`PhuLuc.java`) — Trọng Tâm Luyện Khí & Trúc Cơ
- Chia 4 nhóm (Sơ / Trung / Cao / Cực / Cổ Phù, chế từ giấy + chu sa + máu yêu thú / vật liệu Chính–Tà / linh thảo):
  - **Tấn Công:** Hỏa Cầu Phù, Lôi Kích Phù, Kiếm Khí Phù, Băng Phong Phù, Thiên Lôi Phù, Huyết Bạo Phù.
  - **Phòng Ngự / Hộ Thân:** Kim Cang Phù, Hộ Thể Phù, Phản Chấn Phù, Bích Ba Phù, Thế Thân Phù.
  - **Phụ Trợ / Di Chuyển:** Thần Hành Phù, Ẩn Thân Phù, Độn Địa Phù, Ngự Phong Phù, Tụ Linh Phù, Phá Ảo Phù.
  - **Đặc Biệt / Trận:** Định Thân Phù, Phong Ấn Phù, Cấm Không Phù, Khôi Lỗi Phù, Truyền Tống Phù, Tầm Dược Phù.
- Hỗ trợ tiêu hao nhanh hoặc tự kích hoạt khi gắn ô Hộ Phù.

### 9. Dược Vật / Linh Thảo Mọc Tự Nhiên Theo Năm Tuổi (`LuyenDan.java`, `VatPham.java`, `SuKien.java`, `DoRoi.java`, `TuTienPlugin.java`)
- **BỎ / GIẢM TỐI ĐA** quái thường rơi linh thảo; nguồn chính là **cỏ hoa / dược thảo mọc tự nhiên khắp thế giới**.
- Phân theo biome (Đồng bằng/Rừng, Rừng sâu/Đầm lầy, Núi cao/Băng tuyết, Sa mạc/Địa nhiệt, Ven sông/Biển) với **Niên Hạn bắt buộc**: `10`, `50`, `100`, `500`, `1,000`, `5,000`, `10,000 năm`.
- Lưu nhẹ bằng block hoa/cỏ + `PersistentDataContainer` / chunk registry; lớn dần theo thời gian; hái đúng dụng cụ (Dược Sừ / Liềm Ngọc) giữ nguyên năm tuổi + có hạt giống; nhìn gần hiện tên + số năm tuổi.
- Năm tuổi đi thẳng vào `LuyenDan.java` (tăng tỉ lệ thành công, phẩm chất đan, mở khóa đan phương).

### 10. Tính Năng Phụ & Công Cụ Kiểm Tra
1. **Dẫn Dược / Tầm Bảo Cảm Ứng**: quét & chỉ đường dược thảo 100 – 10,000 năm gần nhất.
2. **Yêu Thú Canh Dược**: dược thảo ≥ `1,000 năm` có xác suất sinh yêu thú canh giữ.
3. **Dược Viên cá nhân**: trồng hạt giống dược thảo để nuôi năm tuổi.
4. **Cứu Mạng Tự Động**: ô Hộ Phù / Hộ Tâm Kính tự kích hoạt khi HP ≤ 20%.
5. **Debug Command cho Admin**: `/tutien debug dame`, `/tutien debug chieu`, `/tutien debug phe` (in chi tiết sát thương, trần HP/PN, phe Chính/Tà, công thức đã mở khóa, trạng thái bật/tắt chiêu và duration).
6. **Tối ưu & An toàn**: tương thích **Paper 1.21.11**, giới hạn particle/entity mỗi tick để đại chiêu 100 block vẫn mượt **20 TPS**, null-safety đầy đủ, dọn sạch task khi `onDisable()`.

---

## THỨ TỰ ƯU TIÊN TRIỂN KHAI & YÊU CẦU ĐẦU RA

1. **Ưu tiên 1 (Sửa lỗi nền & cân bằng):** **(5) Audit & sửa hệ số dame `^2` / Kim Đan** → **(4) Bật/tắt phân chiêu** → **(A5) Hạ ngưỡng pháp thuật xuống Luyện Khí & đẩy mạnh AoE thần thông Trúc Cơ**.
2. **Ưu tiên 2 (Khung đợt lớn Chính/Tà & Luyện Khí/Trúc Cơ):** **(A1) Phân phe Chính – Tà** → **(A2)(A3) Phân nhóm luyện chế & mở khóa công thức theo công pháp + thêm pháp khí/pháp bảo mới (Luyện Khí & Trúc Cơ)** → **(A4) Vật liệu rớt theo nhóm (Kiếm Cốt, Da Mặt Ma Tu, Xá Lợi, Oán Hồn...)**.
3. **Ưu tiên 3 (Hiệu ứng đại cảnh & Gameplay):** **(1)(2)(3) Lôi Kiếm 100 block + Tầm xa + Duration (ít model, chủ yếu hiệu ứng Minecraft hùng vĩ)** → **(9) Dược thảo năm tuổi**.
4. **Ưu tiên 4 (Mở rộng chiều sâu):** **(6)(7)(8) Đan dược + Trang bị hộ thân + Phù lục** → **(10) Tính năng phụ & Debug**.

**Bắt buộc báo cáo khi hoàn thành:**
1. Nguyên nhân gốc lỗi dame (`^2`, Kim Đan đánh không chết) kèm bảng số **TRƯỚC / SAU**.
2. Danh sách **Phe Chính/Tà**, **công thức luyện chế theo công pháp**, **pháp khí/pháp bảo mới (chỉ Luyện Khí & Trúc Cơ)**, và **vật liệu rớt theo nhóm**.
3. Danh sách file đã sửa/thêm theo từng mục.
4. Kết quả build sạch bằng `mvn -q package -DskipTests` và xác nhận không còn API lỗi thời trên **Paper 1.21.11**.
