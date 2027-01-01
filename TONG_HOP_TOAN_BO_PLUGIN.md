# 📘 TỔNG HỢP TOÀN BỘ PLUGIN TuTien (v1.25.0)

> Tài liệu tổng hợp đầy đủ hệ thống, vật phẩm, chiêu thức, pháp thuật, thần thông, công pháp, pháp bảo, pháp khí, phù lục, đan dược, trang bị, bí cảnh và lệnh của plugin **`TuTien`** (`vn.devducthangtech.tutien.TuTienPlugin`).
> Được trích xuất tự động từ mã nguồn phiên bản **`1.25.0`** (Paper API `1.20.4`, tương thích `1.21.11`, Java 17+).

## 📑 Mục lục & Thống kê tổng quan

| Hạng mục | Số lượng | File nguồn chính |
|---|---:|---|
| Đại Cảnh Giới (9 tầng/cảnh) | **5** | `config.yml`, `CanhGioi.java` |
| Phẩm Linh Căn / Ngũ Hành | **5** / **5** | `LinhCan.java`, `NguHanh.java` |
| Ngũ Đại Lưu Phái | **5** | `LuuPhai.java` |
| Bộ Công Pháp & Kỳ Thư | **15** | `BoCongPhap.java` |
| Kỹ Năng & Pháp Thuật (ô 1-4) | **70** | `KyNang.java`, `PhapThuat.java` |
| Liên Chiêu (Combo) | **5** | `ComboKyNang.java` |
| Thần Thông (phím Z/X/C/V/B) | **13** | `ThanThong.java` |
| Nội Tại Bị Động | **5** | `NoiTai.java` |
| Vật Phẩm (`VatPham`) | **129** | `VatPham.java` |
| Đan Phương (`/luyendan`) | **31** | `LuyenDan.java`, `DanDuoc.java` |
| Pháp Bảo (`PhaBao`) | **18** | `PhaBao.java`, `OTrangBi.java` |
| Pháp Khí (`PhapKhi`) | **67** (19 phổ thông + 48 công pháp) | `PhapKhi.java`, `ChieuCongPhap.java` |
| Phù Lục (`/luyenphu`) | **35** (5 bậc) | `PhuLuc.java` |
| Trang Bị Luyện Khí / Hộ Thân | **5** / **6 ô (8 bộ)** | `TrangBi.java`, `HoThan.java` |
| Công Cụ Phàm Nhân | **4** | `CongCuPhamNhan.java` |
| Kỹ Nghệ Nghề Nghiệp | **10** | `KyNghe.java` |
| Bí Cảnh (Dungeon) | **5** | `bi_canh.yml`, `BiCanh.java` |
| Danh Hiệu | **10** | `DanhHieu.java` |
| Lệnh (Commands) | **48** | `plugin.yml`, `Lenh.java` |

## 1. Hệ thống Cảnh Giới, Linh Căn & Ngũ Hành

### 1.1 Đại Cảnh Giới (mỗi cảnh giới 9 tầng)

| Bậc | Tên | Tu vi tầng 1 | Hệ số/tầng | Tu luyện/phút | HP thanh tim | Phòng ngự (gốc / +tầng) | Tỉ lệ Độ Kiếp gốc |
|---:|---|---:|---:|---:|---:|---|---:|
| 1 | **Luyện Khí** | 900 | x1.35 | 10 | 20 (+8/tầng) | 0% (+2.5%/tầng) | 0% |
| 2 | **Trúc Cơ** | 4,500 | x1.38 | 45 | 160 (+45/tầng) | 25% (+3.0%/tầng) | 15% |
| 3 | **Kim Đan** | 28,000 | x1.4 | 140 | 1100 (+240/tầng) | 68% (+2.0%/tầng) | 12% |
| 4 | **Nguyên Anh** | 180,000 | x1.42 | 380 | 2048 (+0/tầng) | 82% (+1.2%/tầng) | 9% |
| 5 | **Hóa Thần** | 1,200,000 | x1.45 | 1,050 | 2048 (+0/tầng) | 90% (+0.6%/tầng) | 0% |

> **Đường cong sức mạnh (v1.20.0+):** HP gốc `28`, sát thương gốc `1.35`, linh lực gốc `125`. Mỗi tầng sơ kỳ x2, trung kỳ x3, hậu kỳ x4; sang đại cảnh giới mới lũy thừa `mũ = 2.0`.

### 1.2 Phẩm Linh Căn

| Mã | Tên | Số hệ | Cộng mỗi hệ | Tỉ lệ quay | % Trúc Cơ | Hệ số tốc độ tu luyện |
|---|---|---:|---:|---:|---:|---:|
| `CUC_PHAM` | **Cực Phẩm Đơn Hệ** | 1 | +40% | 1 | 45% | x1.55 |
| `THUONG_PHAM` | **Thượng Phẩm Song Hệ** | 2 | +15% | 7 | 32% | x1.35 |
| `TRUNG_PHAM` | **Trung Phẩm Tam Hệ** | 3 | +8% | 22 | 20% | x1.18 |
| `HA_PHAM` | **Hạ Phẩm Tứ Hệ** | 4 | +5% | 35 | 11% | x1.05 |
| `PHE_PHAM` | **Phế Phẩm Ngũ Hệ** | 5 | +3% | 35 | 5% | x0.90 |

### 1.3 Ngũ Hành

| Hệ | Thuộc tính cộng thêm |
|---|---|
| **Kim** (`KIM`) | sát thương |
| **Mộc** (`MOC`) | máu |
| **Thủy** (`THUY`) | linh lực |
| **Hỏa** (`HOA`) | uy lực kỹ năng |
| **Thổ** (`THO`) | phòng ngự |

## 2. Ngũ Đại Lưu Phái & Bộ Công Pháp / Kỳ Thư

### 2.1 Ngũ Đại Lưu Phái (`/luuphai`)

| Lưu phái | Hệ số ST | Hệ số HP | Phòng ngự cộng | Hệ số Linh Lực | Tốc độ ngồi thiền | Chí mạng | Hút máu |
|---|---:|---:|---:|---:|---:|---:|---:|
| **Kiếm tu** (`KIEM_TU`) | x1.18 | x1.0 | +0.0% | x1.0 | x1.0 | +8.0% | +0.0% |
| **Thể tu** (`THE_TU`) | x1.10 | x1.35 | +12.0% | x0.60 | x0.90 | +2.0% | +0.0% |
| **Đạo tu** (`DAO_TU`) | x1.0 | x1.05 | +4.0% | x1.45 | x1.25 | +3.0% | +0.0% |
| **Phật tu** (`PHAT_TU`) | x0.95 | x1.20 | +18.0% | x1.10 | x0.0 | +0.0% | +0.0% |
| **Ma tu** (`MA_TU`) | x1.25 | x0.95 | +0.0% | x0.85 | x0.85 | +6.0% | +6.0% |

### 2.2 Toàn bộ Bộ Công Pháp & Kỳ Thư (`/congphap`, `/tangkinh`)

| Mã | Tên bộ công pháp | Phân loại | Phe | Điểm ngộ | Giá kỳ thư (LT) | Cách lĩnh ngộ |
|---|---|---|---|---|---:|---|
| `KIEM` | **Thanh Vân Kiếm Quyết** | Bản mệnh (KIEM_TU) | Chính Đạo | Kiếm ý | 0 | Vung kiếm (mỗi 0.5 giây tính một lần) |
| `THE` | **Man Hoang Luyện Thể Quyết** | Bản mệnh (THE_TU) | Chính Đạo | Man lực | 0 | Chịu đòn và đấm tay không |
| `DAO` | **Thái Thanh Đạo Đức Kinh** | Bản mệnh (DAO_TU) | Chính Đạo | Đạo vận | 0 | Ngồi thiền và thi triển thuật pháp |
| `PHAT` | **Đại Nhật Như Lai Chú** | Bản mệnh (PHAT_TU) | Chính Đạo | Phật tâm | 0 | Dập đầu tụng kinh (Shift) |
| `MA` | **Cửu U Phệ Hồn Điển** | Bản mệnh (MA_TU) | Tà Đạo | Ma niệm | 0 | Đoạt mạng sinh linh |
| `HUYET` | **Huyết Hải Kinh** | Kỳ thư | Tà Đạo | Huyết sát | 350 | Chém giết: thú +1, quái +2, tu sĩ +20 |
| `HON` | **Vạn Hồn Lục** | Kỳ thư | Tà Đạo | Oán hồn | 300 | Diệt vong linh +3, giết quái ban đêm +1 |
| `LOI` | **Cửu Thiên Lôi Điển** | Kỳ thư | Chính Đạo | Lôi ý | 400 | Thi triển thuật pháp, trời giông tính gấp ba |
| `TINH` | **Tinh Hà Nghịch Chuyển** | Kỳ thư | Chính Đạo | Tinh ý | 900 | Thi pháp hoặc ngồi thiền ban đêm hay trên cao (y từ 120) |
| `CUUDAO` | **Thái Nhất Cửu U Đao** | Kỳ thư | Tà Đạo | Đao ý | 900 | Chém trúng địch bằng kiếm hoặc rìu, máu dưới nửa tính gấp đôi |
| `LUANHOI` | **Luân Hồi Ấn** | Kỳ thư | Chính Đạo | Luân hồi ý | 800 | Tiễn quái vật vào luân hồi +1, tu sĩ +10, tự mình thân tử +20 |
| `PHUONG` | **Bất Tử Phượng Hoàng Phần Thiên Lục** | Kỳ thư | Chính Đạo | Hỏa chủng | 700 | Hạ quái đang cháy hoặc quái ở Địa Ngục |
| `LIEN` | **Cửu Kiếp Thanh Liên** | Kỳ thư | Chính Đạo | Liên ý | 800 | Hái linh thảo +3, thu hoạch mùa màng +1 |
| `TAOHOA` | **Âm Dương Tạo Hóa Lô** | Kỳ thư | Chính Đạo | Đan hỏa | 700 | Luyện đan thành công +6 mỗi lò, lấy đồ từ lò nung +1 |
| `TRUNG` | **Phệ Kim Trùng Kinh** | Kỳ thư | Tà Đạo | Trùng ý | 900 | Giao chiến khi đã tu kỳ thư, cho trùng ăn Kim Tinh Thực +15 |

## 3. Toàn bộ Kỹ Năng & Pháp Thuật (`KyNang` — ô 1-4, phím `F`)

Tổng cộng **70** chiêu thức (gồm kỹ năng cơ bản, Ngũ Hành pháp thuật, chiêu thuộc 15 bộ công pháp/kỳ thư, và Độn Quang).

### 3.1 Cơ bản & Ngũ Hành Pháp Thuật (học qua Bí Tịch / mặc định) (22 chiêu)

| Mã | Tên chiêu | Cảnh giới YC | LL gốc | Hồi chiêu gốc | Uy lực gốc | Miêu tả |
|---|---|---|---:|---:|---:|---|
| `LANG_BA` | **Lăng Ba Vi Bộ** | Phàm Nhân | 0 | 6s | 0 | Thân pháp tuyệt kỹ lướt nhanh, phàm nhân có thể dùng (0 linh lực) |
| `HOA_CAU` | **Hỏa Cầu Thuật** | Luyện Khí tầng 1 | 16 | 4s | 8 | Bắn hỏa cầu thiêu đốt 1 mục tiêu |
| `NGU_KHI` | **Tốc Hành Ngự Phong** | Luyện Khí tầng 1 | 22 | 12s | 0 | Bay nhanh dần theo cảnh giới \| Luyện Khí: tối đa 30% LL mỗi lần |
| `NGU_PHONG` | **Ngự Phong Thuật** | Luyện Khí tầng 3 | 18 | 6s | 0 | Lướt gió tốc hành về phía trước |
| `HOI_XUAN` | **Hồi Xuân Thuật** | Luyện Khí tầng 5 | 22 | 15s | 0 | Hồi % máu tối đa |
| `KIM_CANG` | **Kim Cang Hộ Thể** | Luyện Khí tầng 7 | 24 | 25s | 0 | Giảm sát thương nhận vào theo cảnh giới (25-90 giây) |
| `NGU_KIEM` | **Ngự Kiếm Thuật** | Luyện Khí tầng 8 | 50 | 0s | 14 | Phi kiếm xuyên mục tiêu rồi đạp kiếm phi hành (bay được từ Trúc Cơ, /ngukiem) |
| `LOI_DINH` | **Dương Lôi** | Luyện Khí tầng 1 | 24 | 0s | 22 | Sét đánh cả vùng đang nhìn, sát thương cao (tối đa 30% LL ở Luyện Khí) |
| `HO_PHONG_HOAN_VU` | **Hô Phong Hoán Vũ** | Luyện Khí tầng 1 | 20 | 0s | 0 | Công tắc: gọi mưa (20s đầu -10 LL/s, sau 20s -22 LL/s). Ấn lần 2 để hủy. |
| `THUY_LONG_QUAN` | **Thủy Long Quấn** | Luyện Khí tầng 1 | 26 | 0s | 38 | Chỉ Luyện Khí \| Cần Hô Phong Hoán Vũ trước: gom thủy 100 khối đập cột nước từ trời! |
| `TU_BAO` | **Tự Bạo** | Phàm Nhân | 0 | 0s | 0 | Kỹ năng có sẵn không cần thức tỉnh: dẫn bạo toàn thân, bán kính & sát thương 300% tùy tu vi! |
| `KIM_QUANG_KIEM` | **Kim Quang Kiếm Khí** | Luyện Khí tầng 1 | 14 | 0s | 14 | [Kim] Phóng 3 luồng kiếm khí vàng xuyên giáp mục tiêu |
| `CANH_KIM_TRAM` | **Canh Kim Trảm** | Luyện Khí tầng 4 | 20 | 0s | 22 | [Kim] Chém chữ thập canh kim phá khiên, bạo kích cao |
| `MOC_DANG_TRIEU` | **Mộc Đằng Triền** | Luyện Khí tầng 1 | 14 | 0s | 11 | [Mộc] Dây leo linh mộc trói chân, đầu độc & hút nhẹ sinh khí |
| `THANH_MOC_HOI_SINH` | **Thanh Mộc Hồi Sinh** | Luyện Khí tầng 5 | 22 | 0s | 0 | [Mộc] Trận đồ thanh mộc hồi máu theo nhịp 10s & thanh tẩy |
| `BANG_TRUI_THUAT` | **Băng Trùy Thuật** | Luyện Khí tầng 2 | 16 | 0s | 16 | [Thủy] Phóng 5 mũi băng trùy tỏa hình quạt gây chậm sâu |
| `THUY_MAC_HO_THAN` | **Thủy Mạc Hộ Thân** | Luyện Khí tầng 4 | 20 | 0s | 0 | [Thủy] Màn nước xoáy giảm 40% sát thương & đẩy địch, giữ 25-90 giây |
| `HOA_XA_VU` | **Hỏa Xà Vũ** | Luyện Khí tầng 3 | 18 | 0s | 19 | [Hỏa] 3 đạo hỏa xà xoắn ốc lao tới thiêu đốt diện rộng |
| `LIET_HOA_PHAN_THIEN` | **Liệt Hỏa Phần Thiên** | Luyện Khí tầng 6 | 26 | 0s | 28 | [Hỏa] Hỏa trụ bùng nổ từ đất thiêu rụi vùng đang nhìn |
| `THO_MAU_GIAP` | **Thổ Mậu Giáp** | Luyện Khí tầng 2 | 18 | 0s | 0 | [Thổ] Khoác giáp đá giảm 45% sát thương & kháng đẩy lùi 25-90 giây |
| `DIA_THICH_DOT` | **Địa Thích Đột** | Luyện Khí tầng 5 | 22 | 0s | 21 | [Thổ] Hàng gai thạch trồi lên dọc 12 ô hất tung kẻ địch |
| `DON_QUANG` | **Độn Quang** | Luyện Khí tầng 1 | 35 | 15s | 0 | Hóa quang phi độn, nhanh hơn phi hành thường 2.2-3.5 lần. Luyện Khí chỉ lướt được 18 ô (35% linh lực) |

### 3.2 Chiêu thức Công Pháp & Kỳ Thư (tự đốn ngộ khi tích đủ điểm ngộ) (48 chiêu)

| Mã | Tên chiêu | Bộ công pháp | Cảnh giới YC | Mốc ngộ | LL gốc | Uy lực gốc | Miêu tả |
|---|---|---|---|---:|---:|---:|---|
| `KK_KIEM_KHI` | **Thanh Vân Kiếm Khí** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 1 | 80 | 10 | 14 | Chém ra kiếm khí hình trăng khuyết xuyên thấu 45-140 ô. Ngộ xong, vung kiếm cũng tự sinh kiếm khí |
| `KK_PHAN_QUANG` | **Phân Quang Hóa Ảnh** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 3 | 300 | 14 | 20 | Một kiếm hóa bảy đạo kiếm ảnh, lơ lửng sau lưng rồi lần lượt truy sát địch |
| `KK_THANH_LIEN` | **Thanh Liên Kiếm Ca** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 5 | 900 | 18 | 26 | Đóa sen xanh kết từ mười sáu thanh kiếm nở dưới chân địch, cánh sen khép lại rồi bung ra |
| `KK_THIEN_MON` | **Nhất Kiếm Khai Thiên Môn** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 7 | 1250 | 40 | 38 | Thiên Môn mở giữa trời, cự kiếm ngàn trượng từ trong cửa giáng thẳng xuống |
| `KK_KIEM_HA` | **Kiếm Khí Trường Hà** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 8 | 3000 | 48 | 42 | Kiếm khí tụ thành trường hà cuồn cuộn, uốn lượn cuốn qua mọi kẻ địch |
| `KK_TRU_TIEN` | **Tru Tiên Kiếm Trận** | Thanh Vân Kiếm Quyết | Luyện Khí tầng 9 | 7000 | 60 | 50 | Bật/tắt: tứ kiếm cao 320 khối giáng trời cắm nát bốn phương, mây kiếm mù trời mưa xuống kẻ địch, tốn linh lực mỗi giây |
| `TH_BANG_SON` | **Băng Sơn Kình** | Man Hoang Luyện Thể Quyết | Luyện Khí tầng 1 | 60 | 10 | 18 | Quyền kình hóa nham quyền khổng lồ lao thẳng, đất đá nứt tung theo đường quyền |
| `TH_LONG_TUONG` | **Long Tượng Trấn Ngục** | Man Hoang Luyện Thể Quyết | Luyện Khí tầng 5 | 250 | 18 | 28 | Mượn sức long tượng, cự túc giẫm xuống làm đại địa dậy sóng ba lớp |
| `TH_KIM_THAN` | **Bất Diệt Kim Thân** | Man Hoang Luyện Thể Quyết | Luyện Khí tầng 6 | 400 | 30 | 0 | Kim giáp kết quanh thân: giảm 60% sát thương, tái sinh huyết nhục 25-90 giây |
| `TH_CU_LINH` | **Cự Linh Pháp Tướng** | Man Hoang Luyện Thể Quyết | Luyện Khí tầng 8 | 1250 | 48 | 46 | Kim thân pháp tướng cao mười trượng hiện sau lưng, tung liên hoàn tam quyền |
| `DA_THAI_CUC` | **Thái Cực Lưỡng Nghi Đồ** | Thái Thanh Đạo Đức Kinh | Luyện Khí tầng 1 | 100 | 14 | 22 | Thái Cực đồ xoay trên mặt đất, âm dương nhị khí kéo địch vào tâm mà nghiền |
| `DA_BAT_QUAI` | **Bát Quái Trấn Ma** | Thái Thanh Đạo Đức Kinh | Luyện Khí tầng 5 | 400 | 20 | 28 | Tám quẻ Càn Khảm Cấn Chấn Tốn Ly Khôn Đoài vây khốn, khép trận thì nổ |
| `DA_TU_TUONG` | **Tứ Tượng Thánh Linh** | Thái Thanh Đạo Đức Kinh | Luyện Khí tầng 7 | 600 | 36 | 38 | Thanh Long, Bạch Hổ, Chu Tước, Huyền Vũ từ bốn phương hội tụ một điểm |
| `DA_TAM_THANH` | **Nhất Khí Hóa Tam Thanh** | Thái Thanh Đạo Đức Kinh | Luyện Khí tầng 9 | 1750 | 50 | 44 | Một khí hóa ba đạo thân Thượng Thanh, Ngọc Thanh, Thái Thanh cùng phóng đạo quang |
| `PH_VAN_TU` | **Vạn Tự Chú Ấn** | Đại Nhật Như Lai Chú | Luyện Khí tầng 1 | 60 | 10 | 16 | Chữ Vạn vàng ròng xoay tròn bay tới, chạm địch thì hóa ấn trấn áp |
| `PH_KIM_CHUNG` | **Kim Chung Tráo** | Đại Nhật Như Lai Chú | Luyện Khí tầng 5 | 250 | 18 | 0 | Chuông vàng úp xuống, kinh văn chạy quanh thân: hộ thể bản thân và đồng đạo, đẩy lùi kẻ địch |
| `PH_NHU_LAI` | **Như Lai Thần Chưởng** | Đại Nhật Như Lai Chú | Luyện Khí tầng 7 | 400 | 40 | 40 | Kim chưởng che trời từ mây hạ xuống, in một dấu tay khổng lồ lên mặt đất |
| `PH_DAI_NHAT` | **Đại Nhật Phổ Chiếu** | Đại Nhật Như Lai Chú | Luyện Khí tầng 9 | 1250 | 50 | 40 | Phật tọa đài sen, đại nhật mọc sau lưng: phật quang chữa lành đồng đạo, thiêu đốt tà ma |
| `MA_MA_TRAO` | **Phệ Hồn Ma Trảo** | Cửu U Phệ Hồn Điển | Luyện Khí tầng 1 | 30 | 12 | 18 | Hư không nứt ra, ma trảo khổng lồ vồ lấy địch, đoạt tinh huyết về thân |
| `MA_TOA_LIEN` | **Cửu U Tỏa Liên** | Cửu U Phệ Hồn Điển | Luyện Khí tầng 5 | 120 | 18 | 26 | Chín sợi xích từ cửu u phóng lên, xuyên qua và khóa chặt kẻ địch |
| `MA_GIAI_THE` | **Thiên Ma Giải Thể** | Cửu U Phệ Hồn Điển | Luyện Khí tầng 6 | 200 | 30 | 0 | Đốt 15% khí huyết, giương ma dực: tăng sức mạnh và thân pháp 30-120 giây |
| `MA_MA_VUC` | **Cửu U Ma Vực** | Cửu U Phệ Hồn Điển | Luyện Khí tầng 9 | 600 | 50 | 44 | Ma vực che trời, đầu lâu bay lượn gặm nhấm thần hồn mọi kẻ bên trong |
| `HU_HUYET_NHAN` | **Huyết Nhận Hồi Toàn** | Huyết Hải Kinh | Luyện Khí tầng 1 | 40 | 10 | 16 | Ba lưỡi huyết nhận xoáy ra rồi quay về, chém hai lượt |
| `HU_HUYET_DON` | **Huyết Ảnh Độn** | Huyết Hải Kinh | Luyện Khí tầng 3 | 150 | 14 | 18 | Hóa huyết ảnh lướt tới 14 ô, để lại huyết thân nổ tung |
| `HU_HUYET_LIEN` | **Huyết Liên Nở Rộ** | Huyết Hải Kinh | Luyện Khí tầng 6 | 500 | 18 | 26 | Huyết liên nở dưới chân địch, hút khí huyết nuôi chủ nhân |
| `HU_HUYET_LONG` | **Huyết Long Phệ Thiên** | Huyết Hải Kinh | Luyện Khí tầng 7 | 750 | 42 | 40 | Huyết long cuộn quanh thân, vút lên trời cao rồi bổ xuống nuốt chửng địch |
| `HU_HUYET_HAI` | **Huyết Hải Vô Nhai** | Huyết Hải Kinh | Luyện Khí tầng 9 | 2000 | 56 | 48 | Biển máu dâng ngập 16 ô, sóng cuộn và huyết thủ trồi lên kéo địch xuống đáy |
| `HO_QUY_HOA` | **U Minh Quỷ Hỏa** | Vạn Hồn Lục | Luyện Khí tầng 1 | 40 | 12 | 18 | Chín đốm quỷ hỏa xoay quanh thân rồi tự tìm người sống mà thiêu |
| `HO_BACH_COT` | **Bạch Cốt Lâm** | Vạn Hồn Lục | Luyện Khí tầng 5 | 200 | 18 | 26 | Rừng xương trắng trồi lên từng lớp quanh địch rồi vỡ vụn |
| `HO_HON_PHIEN` | **Vạn Hồn Phiên** | Vạn Hồn Lục | Luyện Khí tầng 7 | 350 | 38 | 38 | Cắm hồn phiên xuống đất, oan hồn từ lá phướn liên tục bay ra cắn xé |
| `HO_QUY_MON` | **Quỷ Môn Quan** | Vạn Hồn Lục | Luyện Khí tầng 9 | 1000 | 52 | 46 | Cổng quỷ môn trồi lên giữa dương gian, âm phong hút người trong 20 ô vào cửa |
| `LO_CHUONG_TAM` | **Chưởng Tâm Lôi** | Cửu Thiên Lôi Điển | Luyện Khí tầng 2 | 50 | 12 | 18 | Lôi quang từ lòng bàn tay, nhảy qua tối đa sáu kẻ địch |
| `LO_LOI_LONG` | **Lôi Long Xuất Hải** | Cửu Thiên Lôi Điển | Luyện Khí tầng 6 | 200 | 20 | 28 | Lôi long gầm thét lao tới, thân quấn điện quang |
| `LO_LOI_TRI` | **Cửu Thiên Lôi Trì** | Cửu Thiên Lôi Điển | Luyện Khí tầng 7 | 350 | 40 | 38 | Chín đạo thiên lôi đánh dồn từ vành ngoài vào tâm, mặt đất hóa lôi trì |
| `LO_THAN_LOI` | **Tử Tiêu Thần Lôi** | Cửu Thiên Lôi Điển | Luyện Khí tầng 9 | 1000 | 54 | 50 | Thiên nhãn mở giữa tầng mây, thần lôi tím giáng thẳng một cột diệt thế |
| `TI_TINH_VAN` | **Tinh Vẫn Chỉ** | Tinh Hà Nghịch Chuyển | Luyện Khí tầng 1 | 60 | 32 | 16 | Một ngón chỉ trời, tinh thạch từ tầng mây rơi xuyên giáp. Đủ 3 Tinh Huy thì tách mảnh truy địch |
| `TI_CHU_THIEN` | **Chu Thiên Tinh Đấu Trận** | Tinh Hà Nghịch Chuyển | Luyện Khí tầng 5 | 600 | 100 | 30 | Kéo tinh hà xuống nhốt địch rồi đảo quỹ đạo nghiền nát. Luyện Khí 3 sao, Trúc Cơ đủ 7 sao |
| `CD_DOAN_THUY` | **Đoạn Thủy Trảm** | Thái Nhất Cửu U Đao | Luyện Khí tầng 1 | 60 | 28 | 20 | Đao quang trăng khuyết lướt sát đất, gây gấp đôi lên hộ thuẫn |
| `CD_DOAN_THIEN` | **Nhất Đao Đoạn Thiên Nhai** | Thái Nhất Cửu U Đao | Luyện Khí tầng 5 | 700 | 105 | 42 | Tụ đao rồi bấm lại để trảm; Trúc Cơ chờ tiếng keng ra Tuyệt Đao. Luyện Khí tự tổn 8% máu |
| `LH_TRAN_AP` | **Thiên Đạo Trấn Áp** | Luân Hồi Ấn | Luyện Khí tầng 1 | 60 | 36 | 17 | Cự ấn vàng ròng giáng xuống: trọng lực gấp năm, không thể nhảy hay bay |
| `LH_LUC_DAO` | **Lục Đạo Luân Hồi Bàn** | Luân Hồi Ấn | Luyện Khí tầng 6 | 700 | 115 | 26 | Luân bàn sau lưng lần lượt mở sáu đạo. Luyện Khí chỉ mở được Thiên Đạo và Nhân Đạo |
| `PH_PHUONG_DUC` | **Phượng Dực Cửu Thiên** | Bất Tử Phượng Hoàng Phần Thiên Lục | Luyện Khí tầng 5 | 300 | 91 | 28 | Giương cánh lửa vút lên rồi giáng hỏa cầu. Bị động Niết Bàn: máu dưới 15% thì trùng sinh |
| `CL_CUU_KIEP` | **Cửu Kiếp Thanh Liên** | Cửu Kiếp Thanh Liên | Luyện Khí tầng 5 | 400 | 96 | 32 | Kiếm vực hoa sen nở từng cánh, bấm lại để khép sớm. Luyện Khí 3 cánh, Trúc Cơ 9 cánh |
| `TH_TAO_HOA_LO` | **Âm Dương Tạo Hóa Lô** | Âm Dương Tạo Hóa Lô | Luyện Khí tầng 5 | 300 | 100 | 30 | Úp cổ đỉnh nhốt địch mà luyện. Luyện chết địch có thể kết thành Huyết Linh Đan |
| `PK_QUAN_CONG` | **Phệ Kim Quần Công** | Phệ Kim Trùng Kinh | Luyện Khí tầng 1 | 60 | 34 | 24 | Bầy trùng vàng vây kín địch, cắn 5 nhịp và gặm linh lực. Bầy quay về hoàn 10 Trùng Số |
| `PK_PHAN_THAN` | **Trùng Phân Thân** | Phệ Kim Trùng Kinh | Luyện Khí tầng 4 | 300 | 43 | 7 | Gọi phân thân giáp đồng đen đâm theo mỗi đòn của chủ (Luyện Khí 1, Trúc Cơ 2, Kim Đan 4). Bấm lại để tự bạo |
| `PK_TRUNG_THUONG` | **Phệ Kim Trùng Thương** | Phệ Kim Trùng Kinh | Luyện Khí tầng 6 | 900 | 26 | 22 | Lao tới 7-10 ô xuyên phá, mọi phân thân cùng phóng thương hội tụ |
| `PK_TRUNG_VUONG` | **Tử Kim Trùng Vương** | Phệ Kim Trùng Kinh | Luyện Khí tầng 8 | 2000 | 108 | 45 | Tốn 50 Trùng Số: giương trùng dực quét sạch phía trước. Trúc Cơ vào Cuồng Trùng 6 giây, Luyện Khí bị phản phệ 12% máu |

> **Ghi chú:** Một số chiêu vốn của Trúc Cơ / Kim Đan đã được **hạ ngưỡng về Luyện Khí** ở v1.24.0 (gượng dùng tốn linh lực hơn, uy lực 0.7x và phản phệ nhẹ; từ Trúc Cơ trở lên phát huy bản đầy đủ). Các chiêu công tắc `[BẬT/TẮT]`: `NGU_KHI`, `NGU_PHONG`, `NGU_KIEM`, `HO_PHONG_HOAN_VU`, `DON_QUANG`, `KK_TRU_TIEN`.

### 3.3 Liên Chiêu (Combo Kỹ Năng)

| Tên liên chiêu | Chuỗi kỹ năng | Hệ số / Hiệu ứng |
|---|---|---|
| **Thiên Lôi Kiếm Trận** | Hỏa Cầu Thuật → Ngự Kiếm Thuật → Dương Lôi | Chiêu cuối **x1.60** sát thương |
| **Phong Hỏa Liên Thiên** | Ngự Phong Thuật → Hỏa Cầu Thuật | Chiêu cuối **x1.40** sát thương |
| **Trục Ảnh Phi Kiếm** | Lăng Ba Vi Bộ → Ngự Kiếm Thuật | Chiêu cuối **x1.35** sát thương |
| **Lăng Ba Hỏa Vũ** | Lăng Ba Vi Bộ → Hỏa Cầu Thuật | Chiêu cuối **x1.25** sát thương |
| **Kim Thân Trường Xuân** | Kim Cang Hộ Thể → Hồi Xuân Thuật | Hồi thêm 15% máu, hoàn 10% linh lực |

## 4. Toàn bộ Thần Thông (`ThanThong` — phím `Z / X / C / V / B`)

| Mã | Tên thần thông | Phân loại | Cảnh giới YC | LL gốc | Uy lực gốc | Phím gợi ý | Miêu tả |
|---|---|---|---|---:|---:|---:|---|
| `THIEN_PHAT_LOI` | **Thiên Phạt Lôi Kiếp** | DÙNG NGAY | Luyện Khí tầng 7 | 20 | 36 | `Z` | Giáng 3 đạo thiên lôi oanh tạc mục tiêu đang nhìn, lôi vân lan 25-50 ô |
| `VAN_KIEM_QUY_TONG` | **Vạn Kiếm Quy Tông** | BẬT/TẮT | Luyện Khí tầng 7 | 12 | 28 | `X` | Ba tầng kiếm trận kín trời. Đấm để bắn, đấm tiếp xả loạt, Shift + đấm hợp nhất thành cự kiếm. Luyện Khí tầng 7 học được bản Bách Kiếm. |
| `PHAP_THIEN_TUONG_DIA` | **Pháp Thiên Tượng Địa** | BẬT/TẮT | Luyện Khí tầng 7 | 24 | 0 | `C` | Hóa pháp thân khổng lồ: bước đi địa chấn, vung tay cự chưởng, Shift giữa không trung giáng địa. Luyện Khí tầng 7 học được bản hư ảnh. |
| `TINH_THAN_HO_THE` | **Tinh Thần Hộ Thể** | DÙNG NGAY | Luyện Khí tầng 8 | 18 | 0 | `V` | Ngưng tụ tinh quang hộ thuẫn giảm 57-75% sát thương trong 25-90 giây |
| `PHA_KHONG_DON` | **Phá Không Độn** | DÙNG NGAY | Trúc Cơ tầng 1 | 20 | 24 | `B` | Xé rách không gian lướt tới 16-32 ô, chém xuyên kẻ địch trên đường |
| `LOI_HAI` | **Lôi Hải** | BẬT/TẮT | Luyện Khí tầng 9 | 8 | 26 | `B` | Mở giới vực bán kính 100-200 ô: sét giáng dày đặc khắp vực, mọi kẻ địch bên trong đều trúng. Ấn lại để tắt. |
| `KIEM_VUC_PHONG_THIEN` | **Kiếm Vực Phong Thiên** | DÙNG NGAY | Luyện Khí tầng 7 | 18 | 16 | `Z` | Mở kiếm vực 50-100 ô: vòng kiếm quang quay trên không chém liên hoàn 4s |
| `TAM_HOA_TU_DINH` | **Tam Hoa Tụ Đỉnh** | DÙNG NGAY | Luyện Khí tầng 5 | 16 | 0 | `C` | 3 đóa linh hoa tụ đỉnh: hồi 35% HP, tăng uy lực 30-120 giây, hộ thể 45% |
| `BAN_CO_KAI_THIEN` | **Bàn Cổ Khai Thiên** | DÙNG NGAY | Luyện Khí tầng 8 | 24 | 42 | `X` | Hư ảnh cự phủ khổng lồ bổ xuống tạo sóng xung kích 40-80 ô |
| `THUAT_SU_DU_THIEN` | **Súc Địa Thành Thốn** | DÙNG NGAY | Luyện Khí tầng 6 | 16 | 18 | `B` | Co rút không gian lướt siêu tốc 24-40 ô, để lại tàn ảnh ánh sao |
| `HUYET_MA_PHUONG_HOANG` | **Huyết Ma Phượng Hoàng** | DÙNG NGAY | Luyện Khí tầng 8 | 24 | 38 | `Z` | Triệu hư ảnh phượng hoàng huyết hỏa bay 70-180 ô rồi nổ lan 25-50 ô & hút 20% HP |
| `NGU_HANH_DIET_THE` | **Ngũ Hành Diệt Thế** | DÙNG NGAY | Luyện Khí tầng 9 | 26 | 46 | `V` | 5 trụ quang Kim-Mộc-Thủy-Hỏa-Thổ hội tụ rồi nổ ngũ sắc 75-150 ô |
| `LOI_KIEM` | **Lôi Kiếm Oanh Thiên** | DÙNG NGAY | Luyện Khí tầng 8 | 28 | 44 | `X` | Vạn đạo lôi kiếm oanh tạc: Trúc Cơ phủ kín 100 ô, 8 đợt dày đặc theo vành, lưới, xoắn ốc. Luyện Khí 60 ô, 5 đợt |

## 5. Nội Tại Bị Động (`/noitai` — tối đa 3 ô vận chuyển, nâng đến cấp 5)

| Mã | Tên nội tại | Mở khóa | Miêu tả |
|---|---|---|---|
| `TU_HOI_LINH` | **Tự Hồi Linh** | Luyện Khí tầng 1 | Kinh mạch tự hấp thu linh khí trời đất |
| `HO_THE_KHI_THUAN` | **Hộ Thể Khí Thuẫn** | Luyện Khí tầng 4 | Định kỳ ngưng tụ khí thuẫn đỡ bớt một đòn |
| `KIEM_Y_BOC_PHAT` | **Kiếm Ý Bộc Phát** | Luyện Khí tầng 6 | Chém bằng kiếm có tỉ lệ bộc phát kiếm ý |
| `LINH_THAN_HAP_THU` | **Linh Thần Hấp Thu** | Trúc Cơ tầng 1 | Hạ yêu thú hấp thu linh lực và máu |
| `BAT_KHUAT` | **Bất Khuất** | Trúc Cơ tầng 5 | Gặp đòn chí tử vẫn trụ lại và hồi máu |

## 6. Pháp Bảo Tùy Thân (`PhaBao` — 4 ô `/phabao`)

### 6.1 Phẩm chất Pháp Bảo

| Phẩm | Hệ số chỉ số | Hệ số uy lực | Ô khảm ngọc | Cảnh giới YC | Trọng số rơi |
|---|---:|---:|---:|---|---:|
| **Hạ Phẩm** (`HA`) | x1.0 | x1.0 | 1 | Luyện Khí | 60 |
| **Trung Phẩm** (`TRUNG`) | x1.6 | x1.25 | 2 | Luyện Khí | 27 |
| **Thượng Phẩm** (`THUONG`) | x2.4 | x1.6 | 3 | Trúc Cơ | 10 |
| **Cực Phẩm** (`CUC`) | x3.6 | x2.0 | 4 | Kim Đan | 2.7 |
| **Tiên Phẩm** (`TIEN`) | x5.0 | x2.6 | 5 | Nguyên Anh | 0.3 |

### 6.2 Toàn bộ 18 loại Pháp Bảo & Chiêu thức riêng

| Mã | Tên pháp bảo | Nguyên liệu rèn | Uy lực gốc | Chiêu thức & Miêu tả |
|---|---|---|---:|---|
| `PHI_KIEM` | **Phi Kiếm** | Tinh Thiết Khoáng x12 | 5 | Phi kiếm lần lượt chém 3 kẻ địch trước mặt, kiếm khí lan 40-80 ô — *Chiêu:* **Vạn Kiếm Quy Tông** (CD 12s): 5 đại kiếm lần lượt lao xuyên địch, kiếm khí lan 40-80 ô |
| `HO_TAM_KINH` | **Hộ Tâm Kính** | Linh Bì x12 | 0 | Giảm sát thương nhận vào (20-60 giây), tẩy hiệu ứng xấu — *Chiêu:* **Kính Quang Hộ Thể** (CD 30s): Giảm sát thương nhận (20-60 giây), tẩy hiệu ứng xấu, phật quang trải đất |
| `DINH_LO` | **Đỉnh Lò** | Yêu Đan Sơ Cấp x10 | 3 | Đan hỏa thiêu quanh thân 40-70 ô, 3 đợt \| Cầm khi luyện đan: tăng tỉ lệ — *Chiêu:* **Đan Hỏa Phần Thiên** (CD 18s): Lò lớn treo trên đầu trút đan hỏa 3 đợt, đất quanh hóa dung nham |
| `LINH_CHAU` | **Linh Châu** | Huyền Ngọc x2 | 0 | Hồi linh lực và máu — *Chiêu:* **Linh Châu Hồi Nguyên** (CD 45s): Hồi linh lực và máu, thủy triều dâng quanh thân |
| `THAN_AN` | **Thần Ấn** | Hồn Thạch x2 | 7 | Ấn trấn áp vùng 50-80 ô quanh điểm nhìn: sát thương, làm chậm, suy yếu — *Chiêu:* **Trấn Sơn Ấn** (CD 18s): Đại ấn rơi như núi đổ, đất đá dựng lên quanh vùng |
| `PHONG_PHIEN` | **Phong Linh Phiến** | Mộc Linh Chi x10 | 3 | Quạt gió hình nón 60-100 ô đẩy lùi yêu thú, bản thân tăng tốc — *Chiêu:* **Cuồng Phong Phiến** (CD 14s): Quạt gió hình nón 60-100 ô hất tung yêu thú, bản thân tăng tốc |
| `VAN_HON_PHIEN` | **Vạn Hồn Phiên** | Hồn Thạch x3 | 0 | Cắm phiên mở Vùng Đen, oán linh trồi lên săn địch — *Chiêu:* **Phất Phiên Tụ Quỷ Hồn** (CD 2s): Ba mảnh oán hồn bay 14-18 ô, trúng +2 Hồn Lực; **Huyền Âm Nhiếp Hồn** (CD 7s): Hút hồn hình nón 12-16 ô, hồi máu và Hồn Lực; **Vạn Hồn Hắc Triều** (CD 30s): Cắm đại kỳ, quỷ vực 80-200 ô, 6-14 oán linh săn địch (60 Hồn Lực) |
| `TRUNG_HAP` | **Phệ Kim Trùng Hạp** | Huyền Ngọc x3 | 0 | Nhận ngay 20 Trùng Số, chữa lành phân thân đang hiện — *Chiêu:* **Khai Hạp Dưỡng Trùng** (CD 45s): Nhận ngay 20 Trùng Số, chữa lành phân thân |
| `VAN_KIEM_HAP` | **Vạn Kiếm Hạp** | Tinh Thiết Khoáng x24 | 6.5 | Hộp kiếm sau lưng, mở nắp là kiếm rợp trời — *Chiêu:* **Ngũ Kiếm Phi Quạt** (CD 6s): Hộp kiếm phóng 5 kiếm xòe quạt, xuyên địch 20 ô; **Kiếm Hạp Hộ Trận** (CD 18s): 8 kiếm xoay quanh thân 6 giây, chém địch áp sát, giảm 25% sát thương nhận; **Kiếm Vũ Cửu Thiên** (CD 32s): Kiếm từ trời phủ kín 120-180 ô, rạch nát mặt đất |
| `CUU_TIEU_LOI_DINH` | **Cửu Tiêu Lôi Đỉnh** | Yêu Đan Sơ Cấp x20 | 7 | Đỉnh đồng tím dẫn lôi, đứng dưới trời quang cũng có sấm — *Chiêu:* **Lôi Đỉnh Oanh Kích** (CD 7s): Đỉnh bay lên đầu địch, giáng 3 đạo lôi trụ; **Lôi Cương Hộ Tráo** (CD 14s): Lôi cương nổ quanh thân 3 nhịp, tầm 8 ô; **Thiên Phạt Lôi Vực** (CD 36s): Trời tối sầm mưa giông, sét đánh liên hoàn 140-200 ô |
| `DONG_HOANG_CHUNG` | **Đông Hoàng Chung** | Hồn Thạch x5 | 6 | Chuông cổ hoàng kim, vừa hộ thể vừa trấn thế — *Chiêu:* **Hoàng Chung Đại Lữ** (CD 9s): 3 hồi chuông chấn 100-160 ô, làm chậm và ngắt chiêu; **Kim Chung Hộ Thể** (CD 24s): Chuông vàng úp quanh thân 6 giây, giảm 50% sát thương nhận, phản 20%; **Đông Hoàng Trấn Thế** (CD 34s): Đại chung khổng lồ úp xuống, đất nứt toác, địch bị trấn áp |
| `THAI_CUC_BAN` | **Thái Cực Âm Dương Bàn** | Huyền Ngọc x6 | 6.5 | Đĩa trận đen trắng xoay sau gáy, âm dương sinh diệt — *Chiêu:* **Âm Dương Song Ngư** (CD 7s): Hai luồng âm dương xoắn nhau xuyên 22 ô; **Lưỡng Nghi Hóa Sinh** (CD 28s): Hồi máu và linh lực, tẩy hiệu ứng xấu, đẩy lùi quái; **Thái Cực Đồ** (CD 34s): Đất hóa trận đen trắng 100-150 ô, hút địch vào tâm |
| `TRU_TIEN_KIEM_ANH` | **Tru Tiên Kiếm Ảnh** | Tinh Thiết Khoáng x26 | 7 | Song kiếm bắt chéo sau vai như đôi cánh máu — *Chiêu:* **Tru Tiên Song Trảm** (CD 8s): Hai kiếm ảnh khổng lồ chém chữ X bay xa 22 ô; **Tuyệt Tiên Truy Ảnh** (CD 16s): Song kiếm tự truy địch, chém 6 nhát, kiếm trận lan 120-180 ô |
| `TU_DIEN_PHI_LUAN` | **Tử Điện Phi Luân** | Yêu Đan Sơ Cấp x16 | 6.5 | Hai bánh xe sét tím quay hai bên vai — *Chiêu:* **Tử Điện Giáp Kích** (CD 8s): Hai phi luân vòng hai bên kẹp nát mục tiêu; **Lôi Luân Cuồng Vũ** (CD 16s): Phi luân cuốn quanh thân 4 giây, giật điện lan 80-140 ô |
| `HUYEN_VU_PHIEN` | **Huyền Vũ Thần Giáp Phiến** | Linh Bì x20 | 5 | Ba mảnh mai rùa cổ quay quanh ngực — *Chiêu:* **Huyền Vũ Trấn Hải** (CD 20s): Mai rùa giảm 45% sát thương nhận (20-60 giây) rồi vỡ thành sóng nước lan 80-120 ô |
| `HUYEN_THIEN_HO_LO` | **Huyền Thiên Hồ Lô** | Mộc Linh Chi x20 | 6 | Bầu nhỏ chứa biển lửa, nuốt cả mây mù — *Chiêu:* **Tam Muội Chân Hỏa** (CD 10s): Phun chân hỏa hình nón 100-160 ô, đất hóa dung nham; **Hồ Lô Thôn Vụ** (CD 26s): Hút linh vụ và kéo địch lại gần, hồi linh lực |
| `CUU_PHAM_LIEN_DAI` | **Cửu Phẩm Liên Đài** | Mộc Linh Chi x24 | 6 | Đài sen chín cánh nở dưới gót, tà ma không dám lại gần — *Chiêu:* **Cửu Phẩm Tịnh Thế** (CD 22s): Đài sen nở lớn: hồi máu, thanh tẩy, phật quang thiêu tà (oán linh +50%) |
| `NGU_SAC_PHIEN` | **Ngũ Sắc Phiên** | Hồn Thạch x4 | 6.5 | Năm lá cờ ngũ hành xoay vần sau gáy — *Chiêu:* **Ngũ Hành Luân Chuyển** (CD 7s): Mỗi lần phất đổi một hành: Kim, Mộc, Thủy, Hỏa, Thổ |

## 7. Pháp Khí (`PhapKhi` — 67 món)

### 7.1 Pháp Khí Phổ Thông (19 món — mở cho mọi người)

| Mã | Tên pháp khí | ST gốc | LL gốc | Độ bền | Đỡ ST (%) | Nguyên liệu | Giá (LT) | Miêu tả |
|---|---|---:|---:|---:|---:|---|---:|---|
| `THANH_PHONG_KIEM` | **Thanh Phong Kiếm** | 14 | 14 | 140 | 0% | Tinh Thiết Khoáng x4 | 20 | Chuột phải: bay lên đỉnh đầu / quanh người tự chém địch \| Shift+CP: boomerang |
| `LUU_QUANG_KIEM` | **Lưu Quang Kiếm** | 12 | 16 | 130 | 0% | Tinh Thiết Khoáng x5 | 30 | Chuột phải: hộ chủ quỹ đạo ánh vàng \| Shift+CP: lướt quang ảnh lên trời |
| `PHA_QUAN_TRUY` | **Phá Quân Trùy** | 19 | 18 | 135 | 0% | Tinh Thiết Khoáng x6 | 30 | Ném trùy khổng lồ xoay ngang tạo sóng xung kích đẩy lùi kẻ thù |
| `LOI_VAN_TRUY` | **Lôi Văn Trùy** | 22 | 22 | 145 | 0% | Tinh Thiết Khoáng x6 | 45 | Trùy bay lên tụ lôi rồi đập xuống nổ 3 vòng sóng điện |
| `TRAN_NHAC_AN` | **Trấn Nhạc Ấn** | 23 | 22 | 150 | 0% | Hồn Thạch x1 | 40 | Ấn chương phóng to 4.5x trên không kèm vòng trận rồi rơi nghiền nát |
| `HUYEN_THIET_AN` | **Huyền Thiết Ấn** | 26 | 24 | 165 | 0% | Tinh Thiết Khoáng x7 | 50 | 4 mảnh huyền thiết ấn hội tụ ép xuống hút gom địch vào tâm |
| `KHAI_SON_RIU` | **Khai Sơn Rìu** | 21 | 20 | 140 | 0% | Tinh Thiết Khoáng x6 | 35 | Chém bổ dọc bán nguyệt tạo khe nứt địa chấn chạy dài 12 block |
| `HUYET_ANH_RIU` | **Huyết Ảnh Rìu** | 16 | 22 | 155 | 0% | Linh Bì x5 | 55 | 2 lưỡi huyết ảnh xoay quanh thân 4s chém địch & hút huyết hồi HP |
| `HO_THAN_THUAN` | **Hộ Thân Thuẫn** | 0 | 0 | 100 | 35% | Tinh Thiết Khoáng x5 | 40 | Trang bị tại /phapkhi: bay quanh thân chịu 35% ST, có độ bền & vỡ nát |
| `HUYEN_QUANG_THUAN` | **Huyền Quang Thuẫn** | 0 | 0 | 180 | 50% | Huyền Ngọc x2 | 80 | Trang bị tại /phapkhi: bay quanh thân chịu 50% ST, bền hơn |
| `LOI_LENH` | **Lôi Lệnh** | 24 | 24 | 120 | 0% | Huyền Ngọc x3 | 120 | Triệu ấn lệnh 3D trên đầu địch & giáng Thiên Lôi tới khi chết / cạn LL! |
| `TRAM_TIEN_PHIEN` | **Trảm Tiên Phiến** | 18 | 16 | 130 | 0% | Mộc Linh Chi x6 | 42 | Phất linh phiến tung 3 luồng cuồng phong hình nón đẩy lùi địch 12 ô |
| `PHU_TRAN_CO` | **Phụ Trận Cổ** | 17 | 18 | 125 | 0% | Linh Bì x4 | 48 | Gảy cổ cầm phát 3 vòng sóng âm chấn hồn & làm chậm diện rộng |
| `DOAT_MENH_TIEN` | **Đoạt Mệnh Tiêu** | 15 | 14 | 140 | 0% | Tinh Thiết Khoáng x5 | 38 | Phóng liên hoàn 5 phi tiêu ánh bạc xuyên giáp tốc độ cao |
| `XICH_HOA_TIEN` | **Xích Hỏa Tiên** | 20 | 18 | 135 | 0% | Linh Bì x5 | 50 | Quất roi lửa hình sin 14 ô gây bỏng & kéo nhẹ mục tiêu |
| `HAN_BANG_THUONG` | **Hàn Băng Thương** | 22 | 20 | 145 | 0% | Huyền Ngọc x2 | 60 | Đâm xuyên 3 đoạn băng thương 3D kèm sương giá đóng băng |
| `PHACH_HON_CHUNG` | **Phách Hồn Chung** | 21 | 22 | 150 | 0% | Hồn Thạch x1 | 75 | Triệu linh chung 3D lơ lửng rung 3 hồi sóng âm chấn hồn |
| `BAT_QUAI_KINH` | **Bát Quái Kính** | 19 | 20 | 140 | 0% | Huyền Ngọc x2 | 68 | Dựng gương bát quái giảm 60% ST (20-60s) & bắn tia quang phản chiếu |
| `PHE_KIM_TRUNG_THUONG` | **Phệ Kim Trùng Thương** | 25 | 22 | 160 | 0% | Phệ Kim Trùng Noãn x1 | 90 | Phóng thương xuyên 14 ô rồi thu về, +35% lên hộ thuẫn, gọi phân thân hợp kích |

### 7.2 Pháp Khí Theo Công Pháp (48 món — mở khóa khi tu đúng công pháp)

| Mã | Tên pháp khí | Phe | Bộ công pháp | Bậc | ST gốc | LL gốc | Độ bền | Giá (LT) | Chiêu thức & Miêu tả |
|---|---|---|---|---|---:|---:|---:|---:|---|
| `THANH_VAN_MOC_KIEM` | **Thanh Vân Mộc Kiếm** | Chính Đạo | Thanh Vân Kiếm Quyết | Luyện Khí | 17 | 14 | 140 | 25 | Chiêu: **Thanh Vân Kiếm Khí** — *Kiếm gỗ mà mây xanh quấn lưỡi, nhẹ như không.* |
| `KIEM_COT_PHI_KIEM` | **Kiếm Cốt Phi Kiếm** | Chính Đạo | Thanh Vân Kiếm Quyết | Luyện Khí | 22 | 18 | 150 | 55 | Chiêu: **Kiếm Cốt Xuyên Tâm** / **Cốt Kiếm Hộ Trận** — *Mài từ xương một kiếm tu tọa hóa, kiếm ý chưa tan.* |
| `THANH_LIEN_KIEM_HAP` | **Thanh Liên Kiếm Hạp** | Chính Đạo | Thanh Vân Kiếm Quyết | Trúc Cơ | 34 | 24 | 200 | 160 | Chiêu: **Vạn Kiếm Xuất Hạp** / **Thanh Liên Kiếm Vực** — *Hạp mở sen nở, mỗi cánh là một thanh kiếm.* |
| `TU_TUONG_KIEM_PHACH` | **Tứ Tượng Kiếm Phách** | Chính Đạo | Thanh Vân Kiếm Quyết | Trúc Cơ | 36 | 26 | 200 | 190 | Chiêu: **Tứ Tượng Trảm** / **Kiếm Phách Trấn Thiên** — *Bốn đạo kiếm phách giữ bốn phương trời.* |
| `MAN_HOANG_THIET_QUYEN` | **Man Hoang Thiết Quyền** | Chính Đạo | Man Hoang Luyện Thể Quyết | Luyện Khí | 20 | 14 | 170 | 25 | Chiêu: **Man Hoang Băng Quyền** — *Một quyền của người thời man hoang, núi cũng phải nghiêng.* |
| `HUYEN_THACH_HO_UYEN` | **Huyền Thạch Hộ Uyển** | Chính Đạo | Man Hoang Luyện Thể Quyết | Luyện Khí | 15 | 18 | 190 | 50 | Chiêu: **Huyền Thạch Bích** / **Chấn Uyển** — *Đeo vào cổ tay, đao chém không để lại vết.* |
| `LONG_TUONG_TRAN_NGUC_CHUY` | **Long Tượng Trấn Ngục Chùy** | Chính Đạo | Man Hoang Luyện Thể Quyết | Trúc Cơ | 38 | 26 | 220 | 180 | Chiêu: **Trấn Ngục Nhất Kích** / **Long Tượng Địa Chấn** — *Chùy rơi một nhịp, địa ngục dội lại chín lần.* |
| `BAT_DIET_DONG_CHUNG` | **Bất Diệt Đồng Chung** | Chính Đạo | Man Hoang Luyện Thể Quyết | Trúc Cơ | 28 | 24 | 240 | 170 | Chiêu: **Bất Diệt Hộ Thể** / **Đồng Chung Chấn** — *Chuông đồng úp thân, thân còn chuông còn.* |
| `THANH_MOC_PHAT_TRAN` | **Thanh Mộc Phất Trần** | Chính Đạo | Thái Thanh Đạo Đức Kinh | Luyện Khí | 16 | 14 | 140 | 22 | Chiêu: **Phất Trần Quyển Vân** — *Phất nhẹ một cái, bụi trần tự lui.* |
| `THAI_THANH_LA_BAN` | **Thái Thanh La Bàn** | Chính Đạo | Thái Thanh Đạo Đức Kinh | Luyện Khí | 21 | 20 | 150 | 55 | Chiêu: **Thái Thanh Khốn Trận** / **Thanh Khí Hồi Nguyên** — *Kim la bàn chỉ vào đâu, chỗ đó thành trận.* |
| `LUONG_NGHI_BAT_QUAI_BAN` | **Lưỡng Nghi Bát Quái Bàn** | Chính Đạo | Thái Thanh Đạo Đức Kinh | Trúc Cơ | 33 | 26 | 200 | 170 | Chiêu: **Bát Quái Phong Thiên** / **Lưỡng Nghi Đạo Quang** — *Lưỡng nghi xoay một vòng, sinh tử đổi chỗ.* |
| `THAI_CUC_AM_DUONG_KINH` | **Thái Cực Âm Dương Kính** | Chính Đạo | Thái Thanh Đạo Đức Kinh | Trúc Cơ | 30 | 24 | 200 | 165 | Chiêu: **Âm Dương Kính Quang** / **Thái Cực Hộ Tráo** — *Mặt sáng soi người, mặt tối soi mệnh.* |
| `BO_DE_NIEM_CHAU` | **Bồ Đề Niệm Châu** | Chính Đạo | Đại Nhật Như Lai Chú | Luyện Khí | 16 | 14 | 150 | 22 | Chiêu: **Niệm Châu Hàng Phục** / **Tịnh Tâm Chú** — *Một trăm lẻ tám hạt, lần hết thì lòng tĩnh.* |
| `HANG_MA_KIM_CANG_CHU` | **Hàng Ma Kim Cang Chử** | Chính Đạo | Đại Nhật Như Lai Chú | Luyện Khí | 22 | 18 | 160 | 52 | Chiêu: **Kim Cang Hàng Ma** — *Chử vàng cắm xuống, tà ma hiện nguyên hình.* |
| `XA_LOI_PHAT_DANG` | **Xá Lợi Phật Đăng** | Chính Đạo | Đại Nhật Như Lai Chú | Trúc Cơ | 29 | 24 | 200 | 170 | Chiêu: **Phật Quang Phổ Độ** / **Xá Lợi Hồi Quang** — *Đèn thắp bằng xá lợi, soi được cả âm ty.* |
| `DAI_NHAT_KIM_CHUNG` | **Đại Nhật Kim Chung** | Chính Đạo | Đại Nhật Như Lai Chú | Trúc Cơ | 34 | 26 | 230 | 190 | Chiêu: **Đại Nhật Chung Minh** / **Kim Chung Bất Hoại** — *Chuông ngân như mặt trời mọc giữa đêm.* |
| `DAN_LOI_CHAM` | **Dẫn Lôi Châm** | Chính Đạo | Cửu Thiên Lôi Điển | Luyện Khí | 18 | 14 | 140 | 25 | Chiêu: **Dẫn Lôi Nhất Châm** — *Châm nhỏ như sợi tóc, dẫn được cả trời sấm.* |
| `TU_DIEN_PHU_AN` | **Tử Điện Phù Ấn** | Chính Đạo | Cửu Thiên Lôi Điển | Luyện Khí | 23 | 20 | 150 | 58 | Chiêu: **Tử Điện Liên Kích** / **Điện Quang Hộ Thân** — *Ấn tím in xuống không trung, sét bò theo nét ấn.* |
| `LOI_VAN_THIEN_CO` | **Lôi Văn Thiên Cổ** | Chính Đạo | Cửu Thiên Lôi Điển | Trúc Cơ | 33 | 26 | 210 | 175 | Chiêu: **Thiên Cổ Lôi Âm** / **Lôi Vực Cổ Động** — *Trống da lôi thú, gõ một tiếng trời đáp trăm tiếng.* |
| `CUU_THIEN_LOI_LENH` | **Cửu Thiên Lôi Lệnh** | Chính Đạo | Cửu Thiên Lôi Điển | Trúc Cơ | 38 | 28 | 200 | 210 | Chiêu: **Cửu Thiên Lôi Phạt** / **Lôi Kiếm Oanh Tạc** — *Lệnh bài của Lôi Bộ, giơ lên là chín tầng trời cùng nghe.* |
| `THANH_LIEN_PHIEN` | **Thanh Liên Phiến** | Chính Đạo | Cửu Kiếp Thanh Liên | Luyện Khí | 19 | 16 | 150 | 45 | Chiêu: **Liên Phiến Cuồng Phong** / **Liên Tức** — *Quạt kết từ cánh sen chín kiếp.* |
| `CUU_KIEP_LIEN_DANG` | **Cửu Kiếp Liên Đăng** | Chính Đạo | Cửu Kiếp Thanh Liên | Trúc Cơ | 32 | 24 | 200 | 165 | Chiêu: **Cửu Kiếp Liên Hoa** / **Liên Tâm Hộ Mệnh** — *Đèn sen tắt chín lần, chín lần tự cháy lại.* |
| `PHUONG_VU_TIEN` | **Phượng Vũ Tiễn** | Chính Đạo | Bất Tử Phượng Hoàng Phần Thiên Lục | Luyện Khí | 21 | 16 | 140 | 48 | Chiêu: **Phượng Vũ Liên Xạ** — *Mỗi mũi tên là một chiếc lông phượng.* |
| `NIET_BAN_HOA_LINH` | **Niết Bàn Hỏa Linh** | Chính Đạo | Bất Tử Phượng Hoàng Phần Thiên Lục | Trúc Cơ | 34 | 26 | 200 | 180 | Chiêu: **Phần Thiên Hỏa Vũ** / **Niết Bàn Hỏa Hộ** — *Lửa này đốt mãi không tắt, tắt rồi lại sinh.* |
| `TINH_QUANG_LA_BAN` | **Tinh Quang La Bàn** | Chính Đạo | Tinh Hà Nghịch Chuyển | Luyện Khí | 21 | 18 | 150 | 52 | Chiêu: **Tinh Quang Chỉ Lộ** — *Kim chỉ sao chứ không chỉ đường.* |
| `CHU_THIEN_TINH_BAN` | **Chu Thiên Tinh Bàn** | Chính Đạo | Tinh Hà Nghịch Chuyển | Trúc Cơ | 35 | 26 | 200 | 180 | Chiêu: **Tinh Thần Trụy Lạc** / **Chu Thiên Tinh Vực** — *Ba trăm sáu mươi lăm vì sao nằm gọn trong một bàn tay.* |
| `TAO_HOA_TIEU_LO` | **Tạo Hóa Tiểu Lô** | Chính Đạo | Âm Dương Tạo Hóa Lô | Luyện Khí | 19 | 18 | 170 | 50 | Chiêu: **Lô Hỏa Phần Thân** / **Đan Khí Hồi Nguyên** — *Lò nhỏ bằng nắm tay, luyện được cả âm dương.* |
| `AM_DUONG_TAO_HOA_DINH` | **Âm Dương Tạo Hóa Đỉnh** | Chính Đạo | Âm Dương Tạo Hóa Lô | Trúc Cơ | 34 | 26 | 220 | 185 | Chiêu: **Tạo Hóa Trấn Áp** / **Âm Dương Luyện Vực** — *Đỉnh úp xuống, trời đất thu về một lò.* |
| `LUAN_HOI_NGOC_GIAN` | **Luân Hồi Ngọc Giản** | Chính Đạo | Luân Hồi Ấn | Luyện Khí | 21 | 18 | 150 | 52 | Chiêu: **Luân Hồi Ấn Quang** — *Trong giản khắc kiếp trước của người cầm.* |
| `LUC_DAO_LUAN_BAN` | **Lục Đạo Luân Bàn** | Chính Đạo | Luân Hồi Ấn | Trúc Cơ | 35 | 26 | 200 | 185 | Chiêu: **Lục Đạo Trấn Hồn** / **Luân Hồi Nhất Chuyển** — *Bánh xe sáu nấc, nấc nào cũng là một kiếp người.* |
| `HUYET_BI_PHIEN` | **Huyết Bì Phiên** | Tà Đạo | Cửu U Phệ Hồn Điển | Luyện Khí | 19 | 16 | 140 | 28 | Chiêu: **Huyết Bì Nhiếp Hồn** — *Phướn may từ da mặt những kẻ thua trận.* |
| `PHE_HON_TRAO` | **Phệ Hồn Trảo** | Tà Đạo | Cửu U Phệ Hồn Điển | Luyện Khí | 23 | 18 | 150 | 55 | Chiêu: **Phệ Hồn Ngũ Trảo** / **Đoạt Phách** — *Năm móng cào qua, da thịt còn nguyên mà hồn đã rách.* |
| `THIEN_MA_COT_PHIEN` | **Thiên Ma Cốt Phiến** | Tà Đạo | Cửu U Phệ Hồn Điển | Trúc Cơ | 35 | 26 | 200 | 180 | Chiêu: **Thiên Ma Loạn Vũ** / **Ma Khí Hộ Thân** — *Quạt xương thiên ma, phe phẩy là gió khóc.* |
| `CUU_U_HON_DANG` | **Cửu U Hồn Đăng** | Tà Đạo | Cửu U Phệ Hồn Điển | Trúc Cơ | 34 | 26 | 200 | 185 | Chiêu: **Cửu U Ma Hỏa** / **Hồn Đăng Đoạt Mệnh** — *Dầu đèn là hồn, tim đèn là oán.* |
| `HUYET_SAT_DAO` | **Huyết Sát Đao** | Tà Đạo | Huyết Hải Kinh | Luyện Khí | 21 | 16 | 150 | 28 | Chiêu: **Huyết Sát Trảm** — *Đao uống no máu mới chịu về vỏ.* |
| `NGUNG_HUYET_HO_LO` | **Ngưng Huyết Hồ Lô** | Tà Đạo | Huyết Hải Kinh | Luyện Khí | 17 | 18 | 150 | 52 | Chiêu: **Hồ Lô Hấp Huyết** / **Huyết Khí Phản Bổ** — *Hồ lô nhỏ, chứa đủ máu một đạo quân.* |
| `HUYET_LIEN_BAO_THAP` | **Huyết Liên Bảo Tháp** | Tà Đạo | Huyết Hải Kinh | Trúc Cơ | 35 | 26 | 210 | 185 | Chiêu: **Huyết Tháp Trấn Áp** / **Huyết Liên Vực** — *Tháp bảy tầng xây trên một đóa sen máu.* |
| `VAN_HUYET_MA_PHIEN` | **Vạn Huyết Ma Phiên** | Tà Đạo | Huyết Hải Kinh | Trúc Cơ | 36 | 28 | 200 | 200 | Chiêu: **Vạn Huyết Quy Nguyên** / **Huyết Vũ Ngập Trời** — *Phướn mở, mưa máu; phướn khép, xương trắng.* |
| `CHIEU_HON_LINH` | **Chiêu Hồn Linh** | Tà Đạo | Vạn Hồn Lục | Luyện Khí | 18 | 14 | 140 | 26 | Chiêu: **Chiêu Hồn Linh Âm** — *Chuông rung khe khẽ, có người quay đầu lại.* |
| `BACH_COT_KIEM` | **Bạch Cốt Kiếm** | Tà Đạo | Vạn Hồn Lục | Luyện Khí | 22 | 18 | 140 | 54 | Chiêu: **Bạch Cốt Xuyên Hồn** / **Quỷ Hỏa Phần** — *Kiếm mài từ xương sườn, chưa bao giờ thấy ấm.* |
| `BACH_QUY_DA_HANH_PHIEN` | **Bách Quỷ Dạ Hành Phiên** | Tà Đạo | Vạn Hồn Lục | Trúc Cơ | 35 | 28 | 200 | 195 | Chiêu: **Bách Quỷ Dạ Hành** / **Quỷ Vực** — *Phướn đen phất lên, trăm quỷ xếp hàng ra phố.* |
| `U_MINH_TOA_LIEN` | **U Minh Tỏa Liên** | Tà Đạo | Vạn Hồn Lục | Trúc Cơ | 33 | 24 | 200 | 175 | Chiêu: **U Minh Khóa Hồn** / **Tỏa Liên Trấn Giới** — *Xích quấn vào hồn chứ không quấn vào người.* |
| `DOAN_THUY_DOAN_DAO` | **Đoạn Thủy Đoản Đao** | Tà Đạo | Thái Nhất Cửu U Đao | Luyện Khí | 20 | 14 | 150 | 27 | Chiêu: **Đoạn Thủy Nhất Trảm** — *Chém xuống sông, nước đứng lại một nhịp.* |
| `U_ANH_TRONG_DAO` | **U Ảnh Trọng Đao** | Tà Đạo | Thái Nhất Cửu U Đao | Luyện Khí | 25 | 20 | 170 | 58 | Chiêu: **U Ảnh Bổ Sơn** — *Đao nặng nghìn cân, bóng đao còn nặng hơn.* |
| `CUU_U_TRAM_HON_DAO` | **Cửu U Trảm Hồn Đao** | Tà Đạo | Thái Nhất Cửu U Đao | Trúc Cơ | 39 | 28 | 210 | 215 | Chiêu: **Cửu U Trảm** / **Trảm Hồn Liên Đao** — *Một đao chín tầng u minh, chém người chém cả bóng.* |
| `DUONG_TRUNG_HO_LO` | **Dưỡng Trùng Hồ Lô** | Tà Đạo | Phệ Kim Trùng Kinh | Luyện Khí | 17 | 16 | 150 | 28 | Chiêu: **Trùng Triều Phệ Địch** — *Áp tai vào nghe tiếng ngàn trùng gặm vàng.* |
| `KIM_TRUNG_CHAM` | **Kim Trùng Châm** | Tà Đạo | Phệ Kim Trùng Kinh | Luyện Khí | 22 | 16 | 140 | 54 | Chiêu: **Kim Trùng Vạn Châm** — *Châm là ngòi trùng, độc là máu trùng.* |
| `TU_KIM_TRUNG_HAP` | **Tử Kim Trùng Hạp** | Tà Đạo | Phệ Kim Trùng Kinh | Trúc Cơ | 35 | 26 | 210 | 190 | Chiêu: **Tử Kim Trùng Triều** / **Trùng Giáp Hộ Thể** — *Hạp mở một khe, trời tối đi một nửa.* |

## 8. Hệ thống Phù Lục (`/luyenphu` — 35 loại, 5 bậc)

**5 Bậc Phù:** **Sơ Phù** (x1), **Trung Phù** (x1.3), **Cao Phù** (x1.7), **Cực Phù** (x2.2), **Cổ Phù** (x3)

| Mã | Tên phù lục | Nhóm | Giấy cần | Giá (LT) | Tỉ lệ TC | Miêu tả |
|---|---|---|---:|---:|---:|---|
| `PHONG_HANH` | **Phong Hành Phù** | Thân Pháp | 2 | 10 | 82% | Gia tăng tốc độ di chuyển (Speed II) trong 45 giây · Dùng là tiêu hao ngay |
| `TI_THUY` | **Tị Thủy Phù** | Phụ Trợ | 2 | 12 | 80% | Thở dưới nước & bơi nhanh trong 90 giây · Dùng là tiêu hao ngay |
| `LOI_PHU` | **Lôi Phù** | Công Kích | 3 | 22 | 62% | Triệu hoán 1 đạo lôi giáng trúng kẻ thù bị khóa · Dùng là tiêu hao ngay |
| `BAO_PHU` | **Bạo Phù** | Công Kích | 3 | 25 | 58% | Bùa bay lao thẳng vào kẻ địch rồi phát nổ dữ dội · Dùng là tiêu hao ngay |
| `KIM_CUONG_PHU` | **Kim Cương Phù** | Phòng Ngự | 3 | 20 | 68% | Hộ thể kim quang: giảm ST + khiên hấp thụ trong 30 giây · Dùng là tiêu hao ngay |
| `HOA_CAU_PHU` | **Hỏa Cầu Phù** | Công Kích | 3 | 18 | 66% | Phóng hỏa cầu xoáy phát nổ & thiêu đốt địch 5 giây · Dùng là tiêu hao ngay |
| `BANG_PHONG_PHU` | **Băng Phong Phù** | Khống Chế | 3 | 22 | 64% | Bùng nổ hàn khí đóng băng & làm chậm mạnh quanh mục tiêu · Dùng là tiêu hao ngay |
| `THAN_HANH_PHU` | **Thần Hành Phù** | Thân Pháp | 2 | 16 | 75% | Hóa luồng gió lướt vọt về phía trước & giảm ST rơi · Dùng là tiêu hao ngay |
| `TRI_LIEU_PHU` | **Trị Liệu Phù** | Phụ Trợ | 2 | 18 | 74% | Hồi ngay 35% HP & hồi máu dần (Regen II) trong 10 giây · Dùng là tiêu hao ngay |
| `THANH_THAN_PHU` | **Thanh Thần Phù** | Phụ Trợ | 2 | 16 | 74% | Hồi ngay 35% Linh Lực & xóa sạch hiệu ứng bất lợi · Dùng là tiêu hao ngay |
| `DINH_THAN_PHU` | **Định Thân Phù** | Khống Chế | 3 | 24 | 60% | Khóa quái và địch thấp cảnh giới 4 giây, ngang cấp 2.5 giây; phá được chiêu đang tụ thế · Dùng là tiêu hao ngay |
| `KIEM_KHI_PHU` | **Kiếm Khí Phù** | Công Kích | 4 | 28 | 56% | Phóng ra 5 đạo kiếm quang rẻ quạt xuyên kẻ địch phía trước · Dùng là tiêu hao ngay |
| `AN_THAN_PHU` | **Ẩn Thân Phù** | Thân Pháp | 3 | 20 | 68% | Ẩn hình vào hư không (Tàng hình + Speed I) 25 giây · Dùng là tiêu hao ngay |
| `PHA_GIAP_PHU` | **Phá Giáp Phù** | Khống Chế | 3 | 20 | 65% | Đánh dấu làm suy yếu & lộ diện kẻ địch trong 10 giây · Dùng là tiêu hao ngay |
| `TU_LINH_PHU` | **Tụ Linh Phù** | Phụ Trợ | 3 | 26 | 62% | Tụ linh khí quanh thân: nhận ngay tu vi & hồi linh lực · Dùng là tiêu hao ngay |
| `DON_THO_PHU` | **Độn Thổ Phù** | Thân Pháp | 3 | 24 | 64% | Độn thổ dịch chuyển tức thời 10 khối theo hướng nhìn · Dùng là tiêu hao ngay |
| `HOA_NHA` | **Hỏa Nha Phù** | Công Kích | 3 | 20 | 66% | Hóa ba con quạ lửa bám địch trong 18 ô · Trúc Cơ: giữ Shift để tế một lần 3 lá, chín con quạ |
| `NA_DI` | **Tiểu Na Di Phù** | Thân Pháp | 5 | 60 | 45% | Xé hư không dời đi 35-60 ô, cắt đứt mọi kiếm trận đang khóa · Chờ 15 giây giữa hai lần |
| `TRUY_HON` | **Truy Hồn Phù** | Khống Chế | 3 | 22 | 64% | Đánh ấn ký 30 giây: thấy hướng và khoảng cách của địch · Tinh Vẫn Chỉ tăng 20% tầm trong lúc đó |
| `HOI_NGUYEN` | **Hồi Nguyên Phù** | Phụ Trợ | 3 | 30 | 60% | Trong 5 giây hồi 30% linh lực và 15% máu · Trúng đòn nặng (trên 12% máu) thì đứt giữa chừng |
| `NGU_LOI` | **Ngũ Lôi Trấn Nhạc Phù** | Công Kích | 5 | 55 | 46% | Dán trận 12 ô trong 8 giây: tử lôi đánh liên tục, làm chậm địch · Chờ 10 giây giữa hai lần |
| `THE_THAN` | **Thế Thân Thảo Nhân Phù** | Phòng Ngự | 8 | 150 | 30% | Mang theo người: đòn kết liễu bị hình nhân gánh thay, còn 20% máu · Tự kích hoạt, chờ 60 giây giữa hai lần |
| `LOI_KICH` | **Lôi Kích Phù** | Công Kích | 3 | 20 | 62% | Ba đạo lôi liên hoàn bổ xuống một kẻ địch ở xa · Khắc vong linh và tà tu |
| `THIEN_LOI` | **Thiên Lôi Phù** | Công Kích | 6 | 90 | 38% | Gọi lôi kiếm oanh tạc bán kính 30 ô, bốn đợt · Chờ 25 giây giữa hai lần |
| `HUYET_BAO` | **Huyết Bạo Phù** | Công Kích | 4 | 34 | 54% | Hiến 10% máu, nổ huyết quang bán kính 10 ô quanh điểm ngắm · Hút lại máu theo số địch trúng |
| `HO_THE` | **Hộ Thể Phù** | Phòng Ngự | 3 | 24 | 64% | Linh quang hộ thể giảm 40% sát thương, 25 đến 60 giây · Gắn được vào ô Hộ Phù |
| `PHAN_CHAN` | **Phản Chấn Phù** | Phòng Ngự | 4 | 32 | 56% | Giảm 25% và phản lại 30% sát thương trong 20 giây · Gắn được vào ô Hộ Phù |
| `BICH_BA` | **Bích Ba Phù** | Phòng Ngự | 3 | 26 | 62% | Màn nước giảm 35%, dập lửa và đẩy lùi địch áp sát · Gắn được vào ô Hộ Phù |
| `NGU_PHONG` | **Ngự Phong Phù** | Thân Pháp | 3 | 20 | 68% | Cưỡi gió vọt cao, một phút nhảy xa và rơi nhẹ như lông · Dùng là tiêu hao ngay |
| `PHA_AO` | **Phá Ảo Phù** | Phụ Trợ | 3 | 18 | 66% | Soi rõ kẻ ẩn thân trong 32 ô, giải mù và choáng cho mình · Dùng là tiêu hao ngay |
| `PHONG_AN` | **Phong Ấn Phù** | Khống Chế | 5 | 48 | 48% | Phong ấn chiêu thức, thần thông và pháp bảo của địch 4 giây · Kẻ hơn một đại cảnh giới chỉ dính 1 giây; chờ 20 giây |
| `CAM_KHONG` | **Cấm Không Phù** | Khống Chế | 4 | 40 | 52% | Vùng 20 ô trong 15 giây: mọi kẻ địch đang bay bị kéo xuống · Chờ 30 giây giữa hai lần |
| `KHOI_LOI` | **Khôi Lỗi Phù** | Phụ Trợ | 6 | 70 | 44% | Gọi thiết khôi lỗi đánh thay trong 45 giây · Chờ 60 giây giữa hai lần |
| `TRUYEN_TONG` | **Truyền Tống Phù** | Thân Pháp | 4 | 45 | 58% | Tụ thế 3 giây rồi về giường hoặc điểm sinh; Shift thì về Chủ Thành · Trúng đòn là đứt trận |
| `TAM_DUOC` | **Tầm Dược Phù** | Phụ Trợ | 2 | 14 | 74% | Dò linh dược từ 100 năm trong 220 ô, chỉ đường tới gốc gần nhất · Dùng là tiêu hao ngay |

## 9. Toàn bộ Vật Phẩm (`VatPham`)

Tổng cộng **129** vật phẩm định danh trong `VatPham.java`:

| # | Mã | Tên vật phẩm | Vật liệu MC | Miêu tả |
|---:|---|---|---|---|
| 1 | `LINH_THACH_HA` | **Hạ Phẩm Linh Thạch** | `PLAYER_HEAD` | Linh thạch tinh khiết hạ phẩm (1) · Bán cho hệ thống: 10,000 tiền game · Hấp thu: +18 tu vi · Chuột phải: hấp thu tu vi \| Ngồi xổm: cất ví |
| 2 | `LINH_THACH_TRUNG` | **Trung Phẩm Linh Thạch** | `PLAYER_HEAD` | Bằng 10 hạ phẩm linh thạch (100,000 tiền) · Hấp thu: +180 tu vi · Chuột phải: hấp thu \| Ngồi xổm: cất ví |
| 3 | `LINH_THACH_THUONG` | **Thượng Phẩm Linh Thạch** | `PLAYER_HEAD` | Bằng 10 trung phẩm / 100 hạ phẩm (1,000,000 tiền) · Hấp thu: +1,800 tu vi · Chuột phải: hấp thu \| Ngồi xổm: cất ví |
| 4 | `LINH_THACH_CUC` | **Cực Phẩm Linh Thạch** | `PLAYER_HEAD` | Bằng 10 thượng phẩm / 1,000 hạ phẩm (10,000,000 tiền) · Hấp thu: +18,000 tu vi · Chuột phải: hấp thu \| Ngồi xổm: cất ví |
| 5 | `GIAY_LINH_CAN` | **Quyển Trục Trắc Linh** | `PAPER` | Chuột phải: thức tỉnh linh căn ngũ hành · Chỉ Phàm Nhân Đại Thành mới dùng được |
| 6 | `TRUC_CO_DAN` | **Trúc Cơ Đan** | `MAGMA_CREAM` | Luyện Khí: tăng tỉ lệ Trúc Cơ lần đột phá kế · Trúc Cơ trở lên: tăng nhẹ tỉ lệ độ kiếp kế · Không cộng dồn |
| 7 | `HO_MACH_DAN` | **Hộ Mạch Đan** | `HONEYCOMB` | Đột phá Trúc Cơ thất bại không mất tu vi · Dùng cho lần đột phá kế |
| 8 | `TI_LOI_DAN` | **Tị Lôi Đan** | `HEART_OF_THE_SEA` | Giảm sát thương sét ở lần độ kiếp kế · Không tăng tỉ lệ thành công |
| 9 | `TU_LINH_DAN` | **Tụ Linh Đan** | `GLOWSTONE_DUST` | Nhận tu vi bằng 10 phút tu luyện cơ bản |
| 10 | `HOI_LINH_DAN` | **Hồi Linh Đan** | `LAPIS_LAZULI` | Hồi 50% linh lực |
| 11 | `HOI_XUAN_DAN` | **Hồi Xuân Đan** | `GHAST_TEAR` | Hồi 40% máu |
| 12 | `TAY_LINH_DAN` | **Tẩy Linh Đan** | `DRAGON_BREATH` | Quay lại linh căn, có thể tốt hơn HOẶC tệ hơn |
| 13 | `TINH_TAM_DAN` | **Tịnh Tâm Đan** | `PRISMARINE_CRYSTALS` | Phục chi khả địch đãng nghiệp lực 40 điểm · Quy về thanh tĩnh |
| 14 | `TU_KHI_DAN` | **Tụ Khí Đan** | `SUGAR` | Nhận tu vi bằng 3.5 phút tu luyện cơ bản · Luyện tại /luyendan |
| 15 | `HO_TAM_DAN` | **Hộ Tâm Đan** | `GOLD_NUGGET` | Giảm 15% sát thương nhận vào trong 5 phút · Không tác dụng với lôi kiếp |
| 16 | `THANH_TAM_DAN` | **Thanh Tâm Đan** | `GLOW_INK_SAC` | Xóa hồi chiêu kỹ năng và pháp bảo, giảm 15 nghiệp lực · Rút nửa thời gian chờ đột phá, độ kiếp · Dùng lại sau 5 phút |
| 17 | `THANH_THAN_DAN` | **Thanh Thần Đan** | `LIGHT_BLUE_DYE` | Giải Bão Hòa Đan Điền khi ngồi thiền lâu · Tăng 15% tốc độ hấp thu linh khí trong 10 phút |
| 18 | `NGU_HON_DAN` | **Ngũ Hồn Đan** | `FERMENTED_SPIDER_EYE` | Nạp ngay 15 Hồn Lực cho Vạn Hồn Phiên đang cầm |
| 19 | `TA_DAN` | **Tà Đan** | `WITHER_ROSE` | Đan luyện từ oán hồn: nhận tu vi bằng 12 phút tu luyện · Phản phệ: tăng 20 nghiệp lực |
| 20 | `LINH_TRUNG_THUC` | **Kim Tinh Thực** | `GLOW_LICHEN` | Thức ăn của Phệ Kim Trùng: +25 Trùng Số, +15 Trùng ý · Hồi phục Trùng Phân Thân đang hiện |
| 21 | `DON_QUANG_PHU` | **Độn Quang Phù** | `MAP` | Dùng một lần: hóa độn quang lướt 18 ô về phía đang nhìn · Luyện Khí cũng dùng được, không tốn linh lực |
| 22 | `TU_LINH_TRAN_BAN` | **Tụ Linh Trận Bàn** | `LODESTONE` | Bày trận 30 phút: +25% nồng độ linh khí trong 50 ô · Cả tổ đội ngồi thiền đều được hưởng |
| 23 | `BI_CANH_THAO_DUOC` | **Lệnh Bài: Thảo Dược Cốc** | `SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE` | Mở bí cảnh Thảo Dược Cốc |
| 24 | `BI_CANH_CHIEN_TRUONG` | **Lệnh Bài: Cổ Chiến Trường** | `DUNE_ARMOR_TRIM_SMITHING_TEMPLATE` | Mở bí cảnh Cổ Chiến Trường |
| 25 | `BI_CANH_HOA_DIEM` | **Lệnh Bài: Hỏa Diễm Ma Quật** | `RIB_ARMOR_TRIM_SMITHING_TEMPLATE` | Mở bí cảnh Hỏa Diễm Ma Quật |
| 26 | `BI_CANH_HON_UYEN` | **Lệnh Bài: U Minh Hồn Uyên** | `SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE` | Mở bí cảnh U Minh Hồn Uyên |
| 27 | `BI_CANH_TIEN_PHU` | **Lệnh Bài: Tiên Phủ Tàn Tích** | `SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE` | Mở bí cảnh Tiên Phủ Tàn Tích |
| 28 | `TRUNG_HOI_XUAN_DAN` | **Trung Hồi Xuân Đan** | `PINK_DYE` | Hồi 60% máu |
| 29 | `DAI_HOI_XUAN_DAN` | **Đại Hồi Xuân Đan** | `MAGENTA_DYE` | Hồi 85% máu, xua độc và suy yếu |
| 30 | `TAI_SINH_DAN` | **Tái Sinh Đan** | `RABBIT_FOOT` | Hồi 4% máu mỗi giây trong 20 giây |
| 31 | `HUYET_TINH_DAN` | **Huyết Tinh Đan** | `RED_DYE` | Hồi 50% máu, thêm 15% sát thương trong 60 giây · Chính Đạo dùng tăng 6 nghiệp lực, Tà Đạo thì không |
| 32 | `HOAN_HON_DAN` | **Hoàn Hồn Đan** | `NETHER_STAR` | Trong 10 phút, đòn kết liễu đầu tiên không giết được ngươi · Sống lại với 40% máu |
| 33 | `BOI_NGUYEN_DAN` | **Bồi Nguyên Đan** | `GREEN_DYE` | Nhận tu vi bằng 6 phút tu luyện |
| 34 | `NGUNG_DAN` | **Ngưng Đan** | `CYAN_DYE` | Nhận tu vi bằng 18 phút tu luyện · Từ Trúc Cơ |
| 35 | `THONG_THIEN_DAN` | **Thông Thiên Đan** | `PURPLE_DYE` | Nhận tu vi bằng 40 phút tu luyện · Từ Trúc Cơ |
| 36 | `KET_KIM_DAN` | **Kết Kim Đan** | `GOLD_NUGGET` | Trúc Cơ: +10% tỉ lệ kết Kim Đan · Dược lực giữ 60 phút |
| 37 | `KHANG_KIEP_DAN` | **Kháng Kiếp Đan** | `BLUE_DYE` | Giảm 25% sát thương lôi kiếp trong 60 phút · Cộng cùng Tị Lôi Đan |
| 38 | `PHA_CANH_DAN` | **Phá Cảnh Đan** | `BLAZE_POWDER` | Nhận ngay 15% tu vi của tầng hiện tại · Đang ở bình cảnh: +8% tỉ lệ đột phá, độ kiếp trong 60 phút |
| 39 | `CUONG_BAO_DAN` | **Cuồng Bạo Đan** | `MAGMA_CREAM` | Tăng 25% mọi sát thương trong 90 giây · Đổi lại nhận thêm 10% sát thương |
| 40 | `KIM_THAN_DAN` | **Kim Thân Đan** | `GOLD_INGOT` | Giảm 20% sát thương nhận trong 90 giây |
| 41 | `THAN_HANH_DAN` | **Thần Hành Đan** | `SUGAR` | Đi nhanh và nhảy cao trong 120 giây |
| 42 | `PHA_GIAP_DAN` | **Phá Giáp Đan** | `FLINT` | Đòn đánh bỏ qua thêm 30% phòng ngự trong 90 giây |
| 43 | `KIEM_Y_DAN` | **Kiếm Ý Đan** | `PRISMARINE_SHARD` | Tăng 20% uy lực pháp thuật, thần thông trong 90 giây |
| 44 | `HAP_HUYET_DAN` | **Hấp Huyết Đan** | `BEETROOT` | Đòn đánh hút 8% máu trong 90 giây |
| 45 | `TAY_TUY_DAN` | **Tẩy Tủy Đan** | `WHITE_DYE` | Hoàn toàn bộ điểm tiềm năng đã cộng để phân lại |
| 46 | `CAI_MENH_DAN` | **Cải Mệnh Đan** | `DRAGON_BREATH` | Quay lại linh căn, chỉ nhận khi KHÔNG tệ hơn |
| 47 | `GIAI_DOC_DAN` | **Giải Độc Đan** | `LIME_DYE` | Giảm 60 đan độc, giải mọi độc tố |
| 48 | `TICH_COC_DAN` | **Tị Cốc Đan** | `WHEAT_SEEDS` | No bụng ngay và không đói trong 60 phút |
| 49 | `HAT_LINH_DUOC` | **Hạt Linh Dược** | `MELON_SEEDS` | Chuột phải lên đất cỏ hoặc cát để trồng vào Dược Viên · Xem vườn: /duocvien |
| 50 | `DUOC_SU` | **Dược Sừ** | `WOODEN_HOE` | Cầm khi hái linh dược để giữ nguyên năm tuổi · 35% được thêm hạt giống |
| 51 | `LIEM_NGOC` | **Liềm Ngọc** | `GOLDEN_HOE` | Giữ nguyên năm tuổi, luôn được hạt giống · 20% hái được hai gốc |
| 52 | `DAN_DUOC_LA_BAN` | **Dẫn Dược La Bàn** | `COMPASS` | Chuột phải: dò linh dược từ 100 năm trong 160 ô · Ngồi xổm + chuột phải: chỉ dò từ 1.000 năm |
| 53 | `LINH_BI` | **Linh Bì** | `RABBIT_HIDE` | Da yêu thú chứa linh khí nhẹ · Dùng trao đổi giáp da Luyện Khí |
| 54 | `YEU_DAN_SO` | **Yêu Đan Sơ Cấp** | `SLIME_BALL` | Nội đan kết tụ từ yêu thú cấp thấp · Dùng trao đổi trang bị Luyện Khí |
| 55 | `TINH_THIET` | **Tinh Thiết Khoáng** | `IRON_NUGGET` | Mảnh sắt tinh luyện có thể rèn pháp khí · Rơi từ quái và đào khoáng |
| 56 | `MOC_LINH` | **Mộc Linh Chi** | `DARK_OAK_SAPLING` | Gỗ linh chứa sinh khí tự nhiên · Dùng rèn Kiếm Gỗ Luyện Khí |
| 57 | `HUYEN_NGOC` | **Huyền Ngọc** | `EMERALD` | Ngọc quý ẩn chứa linh lực tinh thuần · Rơi hiếm từ yêu thú mạnh |
| 58 | `HON_THACH` | **Hồn Thạch** | `AMETHYST_CLUSTER` | Kết tinh linh hồn quý hiếm · Dùng chế tạo đồ Luyện Khí Cực Phẩm |
| 59 | `TRUNG_NOAN` | **Phệ Kim Trùng Noãn** | `TURTLE_EGG` | Trứng Phệ Kim Trùng còn thoi thóp linh tính · Đem tới Linh Trùng Sư: đổi kỳ thư, rèn Phệ Kim Trùng Thương |
| 60 | `U_HON_CHAU` | **U Hồn Châu** | `ECHO_SHARD` | Tinh hoa âm hồn ngưng tụ trăm năm · Ma Đạo Ẩn Sĩ dùng nó luyện và nâng cấp Vạn Hồn Phiên |
| 61 | `HUYEN_THIET` | **Huyền Thiết** | `RAW_IRON` | Sắt đen nặng gấp ba sắt thường |
| 62 | `KIM_THIET` | **Kim Thiết** | `RAW_COPPER` | Kim thiết sắc bén, dẫn lôi rất tốt |
| 63 | `XICH_DONG` | **Xích Đồng** | `COPPER_INGOT` | Đồng đỏ thấm địa hỏa |
| 64 | `HOANG_TINH` | **Hoàng Tinh** | `GLOWSTONE_DUST` | Tinh thể thổ hành ngưng tụ |
| 65 | `HAN_NGOC_TOAI_PHIEN` | **Hàn Ngọc Toái Phiến** | `PRISMARINE_CRYSTALS` | Mảnh vỡ hàn ngọc, lạnh thấu xương |
| 66 | `GO_DAO_LINH` | **Gỗ Đào Linh** | `CHERRY_SAPLING` | Gỗ đào trừ tà |
| 67 | `YEU_COT` | **Yêu Cốt** | `BONE` | Xương yêu thú cấp thấp |
| 68 | `YEU_HUYET` | **Yêu Huyết** | `RED_DYE` | Máu yêu thú còn ấm linh khí |
| 69 | `COT_CUNG` | **Cốt Cứng** | `BONE_MEAL` | Xương rắn như thép |
| 70 | `HUYET_TINH` | **Huyết Tinh** | `REDSTONE` | Máu ngưng thành tinh thể |
| 71 | `GAN_YEU` | **Gân Yêu** | `STRING` | Gân dai, kéo không đứt |
| 72 | `DA_CUNG` | **Da Cứng** | `LEATHER` | Da dày chống đao kiếm |
| 73 | `TINH_COT` | **Tinh Cốt** | `QUARTZ` | Xương trong như ngọc |
| 74 | `YEU_BI_THUONG_HANG` | **Yêu Bì Thượng Hạng** | `PHANTOM_MEMBRANE` | Da yêu thú thượng hạng |
| 75 | `TINH_HUYET` | **Tinh Huyết** | `NETHERITE_SCRAP` | Giọt tinh huyết bản mệnh của đại yêu |
| 76 | `NOI_DAN_SO_KY` | **Nội Đan Sơ Kỳ** | `CLAY_BALL` | Nội đan mới thành hình |
| 77 | `NOI_DAN_TRUNG_KY` | **Nội Đan Trung Kỳ** | `FIREWORK_STAR` | Nội đan đã tròn |
| 78 | `NOI_DAN_HAU_KY` | **Nội Đan Hậu Kỳ** | `ENDER_PEARL` | Nội đan sáng rực |
| 79 | `NOI_DAN_VIEN_MAN` | **Nội Đan Viên Mãn** | `ENDER_EYE` | Nội đan viên mãn, linh lực cuồn cuộn |
| 80 | `CHU_SA` | **Chu Sa** | `REDSTONE` | Bột đỏ dùng vẽ phù, thêm vào mỗi lần vẽ sẽ dễ ra phù bậc cao |
| 81 | `KIEM_COT` | **Kiếm Cốt** | `BONE` | Xương của người cả đời ôm kiếm, gõ vào nghe tiếng thép |
| 82 | `KIEM_Y_TOAI_PHIEN` | **Kiếm Ý Toái Phiến** | `PRISMARINE_SHARD` | Mảnh kiếm ý còn cứa được tay |
| 83 | `THANH_VAN_THIET` | **Thanh Vân Thiết** | `IRON_INGOT` | Sắt rèn trong mây, nhẹ như gỗ |
| 84 | `CUONG_COT` | **Cương Cốt** | `QUARTZ` | Xương rắn hơn thép, chặt chỉ tóe lửa |
| 85 | `HUYET_KHI_TINH_PHACH` | **Huyết Khí Tinh Phách** | `RED_DYE` | Khí huyết của thể tu ngưng thành châu |
| 86 | `MAN_HOANG_BI` | **Man Hoang Bì** | `LEATHER` | Da dày của loài thú thời hồng hoang |
| 87 | `DAO_VAN_NGOC` | **Đạo Vận Ngọc** | `EMERALD` | Trong ngọc có vân, nhìn lâu thấy như đang chảy |
| 88 | `PHU_VAN_LINH_THACH` | **Phù Văn Linh Thạch** | `LAPIS_LAZULI` | Đá khắc sẵn phù văn cổ |
| 89 | `THANH_TAM_THAO_PHACH` | **Thanh Tâm Thảo Phách** | `GREEN_DYE` | Hồn cỏ thanh tâm, ngửi là hết tạp niệm |
| 90 | `BO_DE_TU` | **Bồ Đề Tử** | `COCOA_BEANS` | Hạt bồ đề trăm lần tụng kinh |
| 91 | `XA_LOI_TOAI_PHIEN` | **Xá Lợi Toái Phiến** | `GLOWSTONE_DUST` | Mảnh xá lợi, đặt trong tối vẫn sáng |
| 92 | `KIM_QUANG_TRO` | **Kim Quang Tro** | `GUNPOWDER` | Tro hương trước tượng phật nghìn năm |
| 93 | `LOI_TINH` | **Lôi Tinh** | `AMETHYST_SHARD` | Tia sét bị nhốt trong tinh thể |
| 94 | `LOI_VAN_DONG` | **Lôi Văn Đồng** | `COPPER_INGOT` | Đồng bị sét đánh in thành vân |
| 95 | `LOI_KIEP_HOI` | **Lôi Kiếp Hôi** | `GUNPOWDER` | Tro còn lại sau một trận lôi kiếp |
| 96 | `DA_MAT_MA_TU` | **Da Mặt Ma Tu** | `RABBIT_HIDE` | Nhân bì, sờ vào vẫn thấy ấm |
| 97 | `MA_COT` | **Ma Cốt** | `WITHER_SKELETON_SKULL` | Xương đen, đêm nghe tiếng nghiến răng |
| 98 | `U_HON_TINH` | **U Hồn Tinh** | `ECHO_SHARD` | Tinh thể kết từ u hồn |
| 99 | `MA_KHI_KET_TINH` | **Ma Khí Kết Tinh** | `PURPLE_DYE` | Ma khí đặc tới mức cầm được |
| 100 | `HUYET_TINH_THACH` | **Huyết Tinh Thạch** | `REDSTONE` | Đá đỏ, nắm chặt thì rỉ máu |
| 101 | `NGUNG_HUYET_DAN_PHACH` | **Ngưng Huyết Đan Phách** | `NETHER_WART` | Cặn đan luyện bằng máu |
| 102 | `HUYET_MA_NHA` | **Huyết Ma Nha** | `GHAST_TEAR` | Răng nanh của huyết ma |
| 103 | `OAN_HON_TOAI_PHIEN` | **Oán Hồn Toái Phiến** | `DISC_FRAGMENT_5` | Mảnh oán hồn, áp tai nghe tiếng khóc |
| 104 | `BACH_COT_TINH` | **Bạch Cốt Tinh** | `BONE_BLOCK` | Tinh túy của vạn bộ xương trắng |
| 105 | `QUY_HOA_HACH` | **Quỷ Hỏa Hạch** | `BLUE_DYE` | Lõi của đốm lửa ma, lạnh như băng |
| 106 | `U_ANH_THIET` | **U Ảnh Thiết** | `NETHERITE_SCRAP` | Sắt không có bóng |
| 107 | `TRUNG_XAC_VANG` | **Trùng Xác Vàng** | `GOLD_NUGGET` | Xác lột của Phệ Kim Trùng |
| 108 | `TU_KIM_DOC_TUYEN` | **Tử Kim Độc Tuyến** | `SPIDER_EYE` | Túi độc tím ánh kim |
| 109 | `YEU_DAN_NHI_GIAI` | **Yêu Đan Nhị Giai** | `SLIME_BALL` | Nội đan của yêu thú Trúc Cơ |
| 110 | `HUYEN_TINH_THACH` | **Huyền Tinh Thạch** | `RAW_IRON` | Quặng tinh túy nằm sâu dưới địa mạch |
| 111 | `LINH_BI_NHI_GIAI` | **Linh Bì Nhị Giai** | `RABBIT_HIDE` | Da yêu thú Trúc Cơ, đao thường không rạch nổi |
| 112 | `HAN_NGOC_TINH` | **Hàn Ngọc Tinh** | `PRISMARINE_CRYSTALS` | Lõi hàn ngọc vạn năm chưa tan |
| 113 | `PHU_NANG_CAP` | **Phù Nâng Cấp** | `ENCHANTED_BOOK` | Bùa chú cường hóa trang bị Luyện Khí (+0 → +10) · Dùng tại /nangcap hoặc NPC Luyện Khí Sư |
| 114 | `PHU_BAO_HO` | **Phù Bảo Hộ** | `TOTEM_OF_UNDYING` | Ngăn trang bị rớt cấp khi cường hóa thất bại · Tự động kích hoạt trong /nangcap |
| 115 | `LINH_THAO` | **Linh Thảo** | `FERN` | Cỏ cây nhiễm linh khí, nguyên liệu luyện đan cơ bản · Mọc hoang khắp nơi, càng lâu năm càng quý |
| 116 | `HUYET_SAM` | **Huyết Sâm** | `NETHER_WART` | Rễ sâm đỏ như máu, bổ khí huyết |
| 117 | `BANG_TAM_LIEN` | **Băng Tâm Liên** | `BLUE_ORCHID` | Sen lạnh thanh tâm, dưỡng linh lực |
| 118 | `TU_DUONG_HOA` | **Tử Dương Hoa** | `SUNFLOWER` | Hoa hấp thu tinh hoa thái dương, khá hiếm |
| 119 | `THANH_LINH_CHI` | **Thanh Linh Chi** | `RED_MUSHROOM` | Linh chi xanh dưới tán rừng già, bồi nguyên cố bản |
| 120 | `U_MINH_THAO` | **U Minh Thảo** | `CRIMSON_ROOTS` | Cỏ hút âm khí mà lớn, dược tính âm hàn |
| 121 | `TUYET_LIEN` | **Thiên Sơn Tuyết Liên** | `LILY_OF_THE_VALLEY` | Hoa sen nở trên đỉnh tuyết, giải bách độc |
| 122 | `HOA_LONG_THAO` | **Hỏa Long Thảo** | `TORCHFLOWER` | Cỏ mọc cạnh địa hỏa, nhai vào như nuốt than |
| 123 | `HAI_LINH_THAO` | **Hải Linh Thảo** | `SEAGRASS` | Rong linh ven sông biển, dưỡng kinh mạch |
| 124 | `THIEN_LINH_QUA` | **Thiên Linh Quả** | `GLOW_BERRIES` | Linh quả trăm năm, cực hiếm · Chủ dược của Tị Lôi Đan |
| 125 | `NGOC_HOA` | **Hỏa Linh Ngọc** | `FIRE_CHARGE` | Khảm pháp bảo: +3 sát thương |
| 126 | `NGOC_THO` | **Thổ Linh Ngọc** | `RAW_GOLD` | Khảm pháp bảo: +2.5% phòng ngự |
| 127 | `NGOC_MOC` | **Mộc Linh Ngọc** | `LIME_DYE` | Khảm pháp bảo: +10 máu tối đa |
| 128 | `NGOC_THUY` | **Thủy Linh Ngọc** | `PRISMARINE_SHARD` | Khảm pháp bảo: +40 linh lực, +3% uy lực kỹ năng |
| 129 | `NGOC_KIM` | **Kim Linh Ngọc** | `QUARTZ` | Khảm pháp bảo: +3% chí mạng, +1% hút máu |

## 10. Luyện Đan & Phẩm Chất Đan (`/luyendan`)

**5 Phẩm Chất Đan:** **Hạ Phẩm** (dược lực x1, đan độc x1), **Trung Phẩm** (dược lực x1.2, đan độc x0.8), **Thượng Phẩm** (dược lực x1.45, đan độc x0.6), **Cực Phẩm** (dược lực x1.8, đan độc x0.35), **Đan Văn** (dược lực x2.3, đan độc x0.1)

| Nhóm | Tên đan | Cấp Đan Sư | Cảnh giới YC | Giá (LT) | Tỉ lệ gốc | TG (s) | XP | Nguyên liệu |
|---|---|---:|---|---:|---:|---:|---:|---|
| Hồi Phục | **Hồi Xuân Đan** | 0 | Phàm Nhân | 3 | 85% | 4 | 8 | Linh Thảo x2, Huyết Sâm x1 |
| Hồi Phục | **Hồi Linh Đan** | 2 | Luyện Khí | 4 | 80% | 5 | 12 | Linh Thảo x2, Băng Tâm Liên x1 |
| Hồi Phục | **Trung Hồi Xuân Đan** | 4 | Luyện Khí | 8 | 76% | 6 | 18 | Huyết Sâm x3, Thanh Linh Chi x1 |
| Hồi Phục | **Đại Hồi Xuân Đan** | 10 | Luyện Khí | 18 | 62% | 10 | 34 | Huyết Sâm x4, Thiên Sơn Tuyết Liên x1, Thanh Linh Chi x2 |
| Hồi Phục | **Tái Sinh Đan** | 9 | Luyện Khí | 20 | 62% | 10 | 32 | Thanh Linh Chi x4, Hải Linh Thảo x3, Yêu Huyết x2 |
| Hồi Phục | **Huyết Tinh Đan** | 7 | Luyện Khí | 14 | 66% | 8 | 26 | Huyết Sâm x3, Huyết Tinh x2, U Minh Thảo x1 |
| Hồi Phục | **Hoàn Hồn Đan** | 16 | Trúc Cơ | 70 | 42% | 18 | 80 | Thiên Linh Quả x1, Thiên Sơn Tuyết Liên x2, Oán Hồn Toái Phiến x1, Hồn Thạch x1 |
| Tu Luyện | **Tụ Khí Đan** | 1 | Luyện Khí | 3 | 85% | 4 | 10 | Linh Thảo x3, Yêu Đan Sơ Cấp x1 |
| Tu Luyện | **Bồi Nguyên Đan** | 3 | Luyện Khí | 5 | 78% | 5 | 16 | Thanh Linh Chi x2, Linh Thảo x2, Nội Đan Sơ Kỳ x1 |
| Tu Luyện | **Tụ Linh Đan** | 5 | Luyện Khí | 6 | 72% | 7 | 20 | Linh Thảo x4, Tử Dương Hoa x1, Yêu Đan Sơ Cấp x2 |
| Tu Luyện | **Ngưng Đan** | 11 | Trúc Cơ | 25 | 60% | 11 | 40 | Thanh Linh Chi x4, Tử Dương Hoa x3, Nội Đan Hậu Kỳ x1 |
| Tu Luyện | **Thông Thiên Đan** | 17 | Trúc Cơ | 80 | 42% | 18 | 85 | Thiên Linh Quả x1, Tử Dương Hoa x4, Yêu Đan Nhị Giai x2 |
| Tu Luyện | **Thanh Thần Đan** | 6 | Luyện Khí | 15 | 68% | 8 | 24 | Linh Thảo x4, Băng Tâm Liên x3, Yêu Đan Sơ Cấp x1 |
| Đột Phá | **Trúc Cơ Đan** | 9 | Luyện Khí | 25 | 55% | 12 | 40 | Tử Dương Hoa x3, Huyết Sâm x3, Huyền Ngọc x2 |
| Đột Phá | **Hộ Mạch Đan** | 10 | Luyện Khí | 18 | 58% | 12 | 40 | Băng Tâm Liên x3, Huyết Sâm x3, Tử Dương Hoa x1 |
| Đột Phá | **Tị Lôi Đan** | 14 | Trúc Cơ | 45 | 48% | 15 | 60 | Thiên Linh Quả x1, Băng Tâm Liên x5, Hồn Thạch x1 |
| Đột Phá | **Kết Kim Đan** | 15 | Trúc Cơ | 90 | 44% | 18 | 80 | Hỏa Long Thảo x4, Tử Dương Hoa x3, Yêu Đan Nhị Giai x2, Huyền Tinh Thạch x1 |
| Đột Phá | **Kháng Kiếp Đan** | 16 | Trúc Cơ | 80 | 42% | 18 | 80 | Thiên Sơn Tuyết Liên x3, Hải Linh Thảo x3, Lôi Tinh x1, Lôi Kiếp Hôi x3 |
| Đột Phá | **Phá Cảnh Đan** | 12 | Luyện Khí | 40 | 52% | 14 | 55 | Hỏa Long Thảo x2, Thanh Linh Chi x3, Nội Đan Hậu Kỳ x1 |
| Chiến Đấu | **Hộ Tâm Đan** | 4 | Luyện Khí | 10 | 72% | 7 | 20 | Huyết Sâm x3, Linh Bì x4, Yêu Đan Sơ Cấp x2 |
| Chiến Đấu | **Cuồng Bạo Đan** | 8 | Luyện Khí | 15 | 66% | 8 | 28 | Hỏa Long Thảo x2, Huyết Tinh x2, Yêu Đan Sơ Cấp x1 |
| Chiến Đấu | **Kim Thân Đan** | 8 | Luyện Khí | 15 | 66% | 8 | 28 | Tử Dương Hoa x2, Cương Cốt x1, Man Hoang Bì x1 |
| Chiến Đấu | **Thần Hành Đan** | 5 | Luyện Khí | 8 | 74% | 6 | 18 | Linh Thảo x3, Hải Linh Thảo x2, Gân Yêu x1 |
| Chiến Đấu | **Phá Giáp Đan** | 9 | Luyện Khí | 16 | 64% | 9 | 30 | U Minh Thảo x2, Kim Thiết x2, Tử Kim Độc Tuyến x1 |
| Chiến Đấu | **Kiếm Ý Đan** | 9 | Luyện Khí | 16 | 64% | 9 | 30 | Băng Tâm Liên x2, Kiếm Ý Toái Phiến x1, Linh Thảo x3 |
| Chiến Đấu | **Hấp Huyết Đan** | 9 | Luyện Khí | 16 | 64% | 9 | 30 | Huyết Sâm x3, Huyết Ma Nha x1, U Minh Thảo x1 |
| Đặc Biệt | **Thanh Tâm Đan** | 7 | Luyện Khí | 20 | 65% | 9 | 28 | Băng Tâm Liên x4, Tử Dương Hoa x1 |
| Đặc Biệt | **Giải Độc Đan** | 3 | Luyện Khí | 4 | 82% | 5 | 14 | Hải Linh Thảo x2, Linh Thảo x2 |
| Đặc Biệt | **Tị Cốc Đan** | 1 | Luyện Khí | 2 | 88% | 4 | 8 | Linh Thảo x2, Thanh Linh Chi x1 |
| Đặc Biệt | **Tẩy Tủy Đan** | 13 | Luyện Khí | 50 | 50% | 14 | 60 | Thiên Sơn Tuyết Liên x2, Thanh Tâm Thảo Phách x2, Huyền Ngọc x2 |
| Đặc Biệt | **Cải Mệnh Đan** | 20 | Trúc Cơ | 200 | 34% | 24 | 120 | Thiên Linh Quả x2, Thiên Sơn Tuyết Liên x3, Hỏa Long Thảo x3, Đạo Vận Ngọc x1 |

## 11. Trang Bị Luyện Khí, Trang Bị Hộ Thân & Công Cụ Phàm Nhân

### 11.1 Bộ Đồ Luyện Khí (`TrangBi` — cường hóa `+0 → +10` tại `/nangcap`)

| Mã | Tên trang bị | Vật liệu | HP | ST | Phòng ngự | Linh lực | Chí mạng | Hút máu |
|---|---|---|---:|---:|---:|---:|---:|---:|
| `KIEM_GO` | **Kiếm Gỗ Luyện Khí** | `WOODEN_SWORD` | +0 | +8.0 | +0% | +10 | +6.0% | +3.0% |
| `MU_DA` | **Mão Da Luyện Khí** | `LEATHER_HELMET` | +6.0 | +0 | +3.0% | +15 | +0% | +0% |
| `AO_DA` | **Đạo Bào Da Luyện Khí** | `LEATHER_CHESTPLATE` | +14.0 | +0 | +6.0% | +30 | +0% | +0% |
| `QUAN_DA` | **Hộ Thối Da Luyện Khí** | `LEATHER_LEGGINGS` | +10.0 | +0 | +4.5% | +20 | +0% | +0% |
| `GIAY_DA` | **Linh Hài Da Luyện Khí** | `LEATHER_BOOTS` | +6.0 | +0 | +3.0% | +15 | +0% | +0% |

**4 Phẩm chất Trang Bị:** **Hạ Phẩm** (x1.0), **Trung Phẩm** (x1.6), **Thượng Phẩm** (x2.4), **Cực Phẩm** (x3.6)

### 11.2 Sáu Ô Trang Bị Hộ Thân (`/hothan`)

| Ô | Tên | Tác dụng chính |
|---|---|---|
| `NOI_GIAP` | **Nội Giáp** | máu, phòng ngự |
| `HO_TAM_KINH` | **Hộ Tâm Kính** | giảm bạo kích, tự cứu mạng khi máu dưới 20% |
| `NGOC_BOI` | **Ngọc Bội** | linh lực, hồi linh, tu luyện, chống áp chế |
| `LINH_GIOI` | **Linh Giới** | chí mạng, hút máu |
| `HO_PHU` | **Hộ Phù** | tự kích hoạt cứu mạng khi máu dưới 25%; gắn được cả phù lục hộ thân |
| `PHAP_BAO` | **Pháp Bảo Hộ Thân** | giảm sát thương, phản đòn, chặn đạn |

### 11.3 Tám Bộ Cộng Hưởng Hộ Thân

| Bộ | Công pháp liên kết | 2 món | 4 món | 6 món |
|---|---|---|---|---|
| **Tán Tu** | Không cần | +6% máu | +5% mọi sát thương | Giảm 5% sát thương nhận |
| **Thanh Vân** | Thanh Vân Kiếm Quyết | +6% chí mạng | +12% uy lực chiêu | Xuyên thêm 15% phòng ngự, +10% đòn tay |
| **Man Hoang** | Man Hoang Luyện Thể Quyết | +10% máu | Giảm 8% sát thương nhận | Phản 12% sát thương, +12% đòn tay |
| **Thái Thanh** | Thái Thanh Đạo Đức Kinh | +12% linh lực | Hồi linh +0.4%/giây, +8% uy lực chiêu | +12% uy lực chiêu, giảm 6% sát thương nhận |
| **Đại Nhật** | Đại Nhật Như Lai Chú | Giảm 5% sát thương nhận | Phản 10% sát thương | Giảm 8% sát thương nhận, hồi 0.5% máu mỗi giây |
| **Thiên Ma** | Cửu U Phệ Hồn Điển | +6% uy lực chiêu | +4% hút máu | +12% uy lực chiêu, +8% đòn tay |
| **Huyết Hải** | Huyết Hải Kinh | +4% hút máu | +10% đòn tay | +5% hút máu, +10% mọi sát thương |
| **Vạn Hồn** | Vạn Hồn Lục | +5% uy lực chiêu | Xuyên thêm 10% phòng ngự | +12% uy lực chiêu, +4% hút máu |

### 11.4 Công Cụ Phàm Nhân (chế tạo ở bàn chế tạo)

| Mã | Tên công cụ | Vật liệu | Cơ chế / Miêu tả |
|---|---|---|---|
| `CUP_3X3` | **Siêu Cúp Phàm Nhân (3x3)** | `DIAMOND_PICKAXE` | Đào vùng 3x3 theo mặt khối · Sát thương thấp — chuyên dụng cho Phàm Nhân |
| `CUP_4X4` | **Siêu Cúp Phàm Nhân (4x4)** | `DIAMOND_PICKAXE` | Đào vùng 4x4 theo mặt khối · Sát thương thấp — chuyên dụng cho Phàm Nhân |
| `CUP_5X5` | **Siêu Cúp Phàm Nhân (5x5)** | `DIAMOND_PICKAXE` | Đào vùng 5x5 theo mặt khối · Sát thương thấp — chuyên dụng cho Phàm Nhân |
| `RIU_DON_MOC` | **Siêu Rìu Đốn Mộc (Chặt Cả Cây)** | `DIAMOND_AXE` | Chặt 1 gốc cây → hạ cả thân cây liên thông · Sát thương thấp — chuyên dụng cho Phàm Nhân |

## 12. Nhóm Vật Liệu Rơi Theo Hệ Phái (`DoHe`)

| Nhóm | Phe | Quý (2.5%) | Vừa (6%) | Thường (12%) | Rơi từ |
|---|---|---|---|---|---|
| **Kiếm Tu** | Chính Đạo | Kiếm Cốt | Kiếm Ý Toái Phiến | Thanh Vân Thiết | kiếm tu, Khô Lâu, Vindicator |
| **Thể Tu** | Chính Đạo | Cương Cốt | Huyết Khí Tinh Phách | Man Hoang Bì | thể tu, Thi Quỷ, Hoglin, Ravager |
| **Đạo Tu** | Chính Đạo | Đạo Vận Ngọc | Phù Văn Linh Thạch | Thanh Tâm Thảo Phách | đạo tu, Enderman, yêu thú hệ Thủy |
| **Phật Tu** | Chính Đạo | Xá Lợi Toái Phiến | Bồ Đề Tử | Kim Quang Tro | phật tu, Husk, Blaze |
| **Lôi Hệ** | Chính Đạo | Lôi Tinh | Lôi Văn Đồng | Lôi Kiếp Hôi | lôi tu, Creeper, Phantom, yêu thú hệ Lôi |
| **Ma Tu** | Tà Đạo | Da Mặt Ma Tu | Ma Cốt | Ma Khí Kết Tinh | ma tu, Phù Thủy, Khô Lâu Wither, Pillager |
| **Huyết Hải** | Tà Đạo | Huyết Tinh Thạch | Ngưng Huyết Đan Phách | Huyết Ma Nha | huyết tu, Piglin, Zoglin |
| **Vạn Hồn** | Tà Đạo | Oán Hồn Toái Phiến | Bạch Cốt Tinh | Quỷ Hỏa Hạch | hồn tu, Vex, Stray, thây ma ban đêm |
| **Cửu U / Phệ Trùng** | Tà Đạo | U Ảnh Thiết | Trùng Xác Vàng | Tử Kim Độc Tuyến | đao tu, trùng tu, nhện, Silverfish |
| **Yêu Thú và Khoáng Thạch** | Trung Lập | Yêu Đan Nhị Giai | Linh Bì Nhị Giai | Huyền Tinh Thạch | yêu thú từ Trúc Cơ |

## 13. Kỹ Nghệ, Bí Cảnh & Danh Hiệu

### 13.1 Mười Kỹ Nghệ Phàm Nhân (`/nghe`)

| Mã | Tên kỹ nghệ | Cách tăng cấp |
|---|---|---|
| `KHAI_KHOANG` | **Khai Khoáng** | Đào đá, đào quặng |
| `DON_MOC` | **Đốn Mộc** | Chặt gỗ |
| `THO_CONG` | **Thổ Công** | Xúc đất, cát, sỏi |
| `LINH_THUC` | **Linh Thực** | Thu hoạch cây chín |
| `NGU_PHU` | **Ngư Phủ** | Câu cá |
| `SAN_YEU` | **Săn Yêu** | Giết quái, thú |
| `REN_KHI` | **Rèn Khí** | Nung quặng, chế công cụ, giáp |
| `TRU_NGHE` | **Trù Nghệ** | Nấu đồ ăn trong lò |
| `LUYEN_DAN` | **Luyện Đan** | Pha thuốc |
| `PHU_VAN` | **Phù Văn** | Phù phép vật phẩm |

### 13.2 Năm Bí Cảnh (`/bicanh`)

| Mã | Tên bí cảnh | Cảnh giới | Thời gian | Hồi chiêu | Giá lệnh bài | Boss |
|---|---|---|---:|---:|---:|---|
| `THAO_DUOC_COC` | **Thảo Dược Cốc** | Luyện Khí tầng 1 → Luyện Khí tầng 9 | 15 phút | 60 phút | 60 LT | Bích Lân Xà Vương |
| `CO_CHIEN_TRUONG` | **Cổ Chiến Trường** | Luyện Khí tầng 5 → Trúc Cơ tầng 5 | 20 phút | 120 phút | 150 LT | Huyết Giáp Cốt Tướng |
| `HOA_DIEM_MA_QUAT` | **Hỏa Diễm Ma Quật** | Trúc Cơ tầng 1 → Trúc Cơ tầng 9 | 20 phút | 150 phút | 300 LT | Cửu U Viêm Vương |
| `U_MINH_HON_UYEN` | **U Minh Hồn Uyên** | Trúc Cơ tầng 4 → Kim Đan tầng 5 | 25 phút | 180 phút | 600 LT | U Minh Hồn Tôn |
| `TIEN_PHU_TAN_TICH` | **Tiên Phủ Tàn Tích** | Kim Đan tầng 1 → Nguyên Anh tầng 9 | 25 phút | 240 phút | 1500 LT | Tiên Tôn Tàn Hồn |

### 13.3 Danh Hiệu (`/danhhieu`)

| Mã | Tag | Tên | Điều kiện mở |
|---|---|---|---|
| `PHAM_NHAN` | `[Phàm Nhân]` | **Phàm Nhân** | Mở mặc định cho mọi người chơi |
| `TAN_THU` | `[Tân Thủ]` | **Tân Thủ** | Mở mặc định cho tân thủ |
| `TU_DAO` | `[Tu Đạo Giả]` | **Tu Đạo Giả** | Đạt cảnh giới Luyện Khí trở lên |
| `KIEM_TU` | `[Kiếm Tu]` | **Kiếm Tu** | Sở hữu hoặc nâng cấp vũ khí Luyện Khí +3 |
| `SAT_YEU` | `[Sát Yêu Giả]` | **Sát Yêu Giả** | Săn yêu thú đạt cấp Săn Yêu >= 5 |
| `THUONG_NHAN` | `[Thương Nhân]` | **Thương Nhân** | Tích lũy >= 500 hạ phẩm linh thạch trong ví |
| `TIEN_THANH` | `[Tiên Thành Khách]` | **Tiên Thành Khách** | Ghé thăm Chủ Thành Triều Không Gian |
| `DIET_THE` | `[Diệt Thế Đại Tiên]` | **Diệt Thế Đại Tiên** | Trụ đủ 60 giây Diệt Thế Lôi Kiếp, kết Kim Đan biến dị |
| `CHI_TON` | `[Chí Tôn]` | **Chí Tôn** | Danh hiệu đặc biệt (OP / Sự kiện) |
| `DOC_TON` | `[Độc Tôn]` | **Độc Tôn** | Danh hiệu đặc biệt (OP / Sự kiện) |

## 14. Toàn bộ Lệnh (Commands — `plugin.yml`)

| Lệnh | Bí danh (Aliases) | Quyền | Mô tả |
|---|---|---|---|
| `/tutien` | `/tt` | Mọi người chơi | Tro giup va lenh co ban |
| `/ttop` | `/ttadmin` | `tutien.admin` | Lenh OP rieng cho Tu Tien |
| `/menu` | `/ttmenu` | Mọi người chơi | Bang menu tong hop Tu Tien |
| `/hd` | `/huongdan`, `/help_tt` | Mọi người chơi | Huong dan tan thu Tu Tien |
| `/sachhd` | `/sach`, `/guide` | Mọi người chơi | Nhan sach huong dan tan thu |
| `/luuphai` | `/lp`, `/phai` | Mọi người chơi | Chon ngu dai luu phai tu luyen |
| `/tangkinh` | `/chuyentu` | Mọi người chơi | Tang Kinh Cac mua cong phap chuyen tu |
| `/congphap` | `/cp`, `/ngodao` | Mọi người chơi | Tien do ngo dao va chieu dac quyen cua cong phap |
| `/quayruong` | `/gacha`, `/ruong` | Mọi người chơi | Linh Bao Cac quay ruong ky ngo |
| `/rtp` | `/randomspawn` | Mọi người chơi | Random spawn the gioi chinh 10M block |
| `/spam` | `/chuthanh`, `/spawnthanh` | Mọi người chơi | Dich chuyen ve Chu Thanh (Trieu Khong Gian) |
| `/khonggian` | `/tkg`, `/trieukhonggian` | Mọi người chơi | Menu Trieu Khong Gian |
| `/danhhieu` | `/dh`, `/title` | Mọi người chơi | Chon danh hieu chat va tab |
| `/nangcap` | `/cuonghoa`, `/upgrade` | Mọi người chơi | Lo cuong hoa trang bi Luyen Khi |
| `/diemdanh` | `/dd`, `/daily` | Mọi người chơi | Diem danh nhan qua hang ngay |
| `/bxh` | `/top_tt`, `/toptuvi` | Mọi người chơi | Bang xep hang tu vi |
| `/tuvi` | `/thongtin`, `/chiso` | Mọi người chơi | Bang thong tin tu vi va chi so |
| `/tuluyen` | `/tl` | Mọi người chơi | Ngoi thien tu luyen (kem /sit ngoi cung) |
| `/sit` | `/ngoi` | Mọi người chơi | Ngoi xuong |
| `/phihanh` | `/ngukhi`, `/ngukiem`, `/bay` | Mọi người chơi | Phi hanh (Ngu Khi / Truc Co / Ngu Kiem / Kim Dan) |
| `/dotpha` | - | Mọi người chơi | Dot pha Truc Co |
| `/dokiep` | - | Mọi người chơi | Do loi kiep |
| `/kynang` | `/skill`, `/skills` | Mọi người chơi | Bang gan Phap Thuat (o 1-4) |
| `/tubao` | `/tuhuy` | Mọi người chơi | Ky nang co san Tu Bao (300% ban kinh & sat thuong tuy tu vi) |
| `/donquang` | `/dq` | Mọi người chơi | Bat tat Don Quang |
| `/bicanh` | `/bc`, `/dungeon` | Mọi người chơi | Menu bi canh (/bicanh roi de roi khoi) |
| `/daugia` | `/dg`, `/auction` | Mọi người chơi | Nha dau gia giua nguoi choi |
| `/uyap` | `/apche` | Mọi người chơi | Bat/tat Uy Ap theo canh gioi va tang (0 linh khi) |
| `/thanthong` | `/ttskill`, `/divine` | Mọi người chơi | Bang gan Than Thong (o Z/X/C/V/B) |
| `/nghe` | `/kynghe` | Mọi người chơi | Bang 10 ky nghe |
| `/tushop` | `/shoptt` | Mọi người chơi | Cua hang tu tien |
| `/shop` | `/shopkhoi`, `/cuahang` | Mọi người chơi | Cua hang toan bo khoi va tai nguyen Minecraft |
| `/ttgia` | `/setgia`, `/gia` | `tutien.admin` | Menu OP set gia do Tu Tien va khoi Minecraft |
| `/choden` | `/blackmarket`, `/cd` | Mọi người chơi | Cho den |
| `/linhthach` | `/lt`, `/vi` | Mọi người chơi | Vi linh thach va doi tien te |
| `/phabao` | `/pb`, `/phapbao` | Mọi người chơi | 4 o phap bao bay quanh than |
| `/phapkhi` | `/pk`, `/thuan` | Mọi người chơi | Menu trang bi phap khi (Ho Than Thuan) |
| `/luyenkhi` | `/lk`, `/renkh` | Mọi người chơi | Menu luyen che phap khi Luyen Khi ky |
| `/luyenphu` | `/phu`, `/vephu` | Mọi người chơi | Menu ve phu luc tu giay |
| `/khamngoc` | `/kham` | Mọi người chơi | Kham va thao linh ngoc tren phap bao |
| `/tui` | `/bag`, `/tuitruvat` | Mọi người chơi | Tui tru vat ca nhan |
| `/luyendan` | `/dan`, `/alchemy` | Mọi người chơi | Lo luyen dan |
| `/nhiemvu` | `/quest`, `/nv` | Mọi người chơi | Nhiem vu ngay va tuan |
| `/noitai` | `/bidong`, `/passive` | Mọi người chơi | Noi tai bi dong va lien chieu |
| `/bangtuvi` | - | Mọi người chơi | Bat tat bang ben phai |
| `/chieu` | `/battat`, `/togglechieu` | Mọi người chơi | Bat tat tung chieu theo nhom |
| `/hothan` | `/trangbi`, `/hotthan` | Mọi người chơi | 6 o trang bi ho than va bo theo he phai |
| `/duocvien` | `/dv`, `/linhduoc` | Mọi người chơi | Duoc Vien ca nhan trong linh duoc |

## 15. Tính năng nổi bật phiên bản v1.25.0

- **Tru Tiên Kiếm Trận 320 khối** (`TruTienTran.java`): Bật/tắt tại chỗ người thi triển đứng; 4 cự kiếm cao 320 khối cách tâm 100 khối cắm sâu 45 khối; hố bán kính 22 sâu 22, lõi sâu 40, rung màn hình trong 250 khối, mưa kiếm mỗi 0.6s.
- **Phá khối thật** (`PhaDiaHinh.java`): Áp dụng cho Tru Tiên Kiếm Trận, Chu Thiên Tinh Đấu Trận, Ngũ Hành Diệt Thế, Bàn Cổ Khai Thiên, Thiên Đạo Trấn Áp, Nhất Kiếm Khai Thiên Môn, Thiên Phạt Lôi Kiếp, Huyết Ma Phượng Hoàng, Tử Tiêu Thần Lôi, Thần Ấn và 4 pháp bảo rải hố. Chừa vùng bảo vệ (`trieu_khong_gian`, `tutien_bi_canh`), rương, lò, biển, linh dược.
- **Chính Đạo / Tà Đạo** (`PhePhai.java`): Khắc chế giữa Chính và Tà, công đức & sát khí.
- **Siêu phạm vi** (`SieuPham.java`): Vẽ và gây sát thương diện rộng 100–1000 khối tối ưu theo cụm người xem.
- **Đan độc & Phẩm chất đan** (`DanDuoc.java`): 5 bậc đan (Hạ → Đan Văn), cơ chế tích tụ và giải đan độc.
- **Linh Dược theo năm tuổi** (`LinhDuoc.java`): Dược mọc tự nhiên theo chunk từ 10 năm đến 10.000 năm, có Dược Viên riêng (`/duocvien`).
- **Bật/Tắt từng chiêu** (`BatTat.java`, `/chieu`): Người chơi tự bật/tắt chiêu và hiệu ứng phá khối theo ý.
- **Diệt Thế Lôi Kiếp** (`DietTheKiep.java`): Thử thách độ kiếp biến dị kết Kim Đan và mở danh hiệu `[Diệt Thế Đại Tiên]`.
- **Tán Tu Bot & Đấu Giá & Chợ Đen**: Bot tán tu đi săn, nhà đấu giá (`/daugia`), chợ đen (`/choden`), shop khối (`/shop`), OP Menu Editor (`/ttop menu`).
