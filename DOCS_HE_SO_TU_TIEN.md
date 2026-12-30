# TƯ LIỆU & HỆ SỐ CÂN BẰNG — PLUGIN TU TIÊN (v1.6.2)

Tài liệu này tổng hợp **toàn bộ hệ số, công thức, tỷ lệ, chỉ số gốc và cấu hình** đang chạy thực tế trong source code plugin `TuTien` (bản `1.6.2`, đã vá lỗi `Tag.TALL_FLOWERS` trên Paper 1.21.11) để Chủ Nhân xem xét, cân chỉnh và giao cho **ZZ / ZC** nâng cấp.

---

## 0. Bản vá mới nhất (v1.6.2)

- **Lỗi trên server Paper 1.21.11 (`latest.log`)**:
  - `78` lần lỗi `ERROR` đỏ lòm (`54` lần `BlockBreakEvent` + `24` lần `BlockPlaceEvent`).
  - Stack trace:
    ```
    java.lang.NoSuchFieldError: Class org.bukkit.Tag does not have member field 'org.bukkit.Tag TALL_FLOWERS'
        at TuTien-1.6.1.jar//vn.devducthangtech.tutien.SuKien.laHoaCo(SuKien.java:115)
    ```
- **Nguyên nhân**: `pom.xml` compile bằng `paper-api 1.20.4-R0.1-SNAPSHOT` (còn `Tag.TALL_FLOWERS`), nhưng server chạy **Paper 1.21.11** (đã xóa field `Tag.TALL_FLOWERS`).
- **Cách sửa trong `SuKien.java`**:
  - Bỏ `Tag.TALL_FLOWERS`, thay bằng `Tag.FLOWERS.isTagged(m) || Tag.SMALL_FLOWERS.isTagged(m) || HOA_CAO.contains(s)`.
  - `HOA_CAO` gồm: `SUNFLOWER`, `LILAC`, `ROSE_BUSH`, `PEONY`, `PITCHER_PLANT`, `TORCHFLOWER`, `OPEN_EYEBLOSSOM`, `CLOSED_EYEBLOSSOM`.

---

## 1. Cảnh giới & Tăng trưởng (`config.yml` → `canh-gioi`, `CanhGioi.java`)

Mỗi đại cảnh giới có **9 tầng**. Công thức tu vi cần ở tầng `t`:
```
tuViCan(t) = round(tu-vi × he-so^(t - 1))
```

| Cảnh giới | Màu | `tu-vi` (tầng 1) | `he-so` | `tu-luyen`/phút | `hp` / `+tang` | `st` / `+tang` | `pn` / `+tang` | `ll` / `+tang` | `do-kiep` (%) |
| :--- | :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| **Luyện Khí** | `&a` | 2,800 | 1.6 | 10 | 24 / +8 | 1.2 / +0.25 | 2 / +2.5 | 80 / +40 | 0 |
| **Trúc Cơ** | `&b` | 120,000 | 1.6 | 40 | 110 / +20 | 3.5 / +0.60 | 22 / +3.0 | 450 / +120 | 15 |
| **Kim Đan** | `&6` | 900,000 | 1.6 | 120 | 300 / +45 | 9.0 / +1.40 | 42 / +3.0 | 1,600 / +350 | 12 |
| **Nguyên Anh** | `&d` | 6,000,000 | 1.6 | 320 | 700 / +90 | 22.0 / +3.00 | 60 / +2.5 | 5,000 / +900 | 9 |
| **Hóa Thần** | `&c` | 35,000,000 | 1.6 | 800 | 1,500 / +180 | 50.0 / +6.00 | 72 / +1.5 | 14,000 / +2,200 | 0 |

### Giới hạn & Điểm mỗi tầng
- `diem-moi-tang`: `+1` điểm kỹ năng, `+2` điểm tiềm năng.
- **Trần cứng trong `Luat.java`**:
  - HP tối đa: `1024`
  - Phòng ngự tối đa: `85%`
- **Phàm Nhân**:
  - `tong-cap-dai-thanh`: `100` (tổng cấp 10 kỹ nghệ)
  - `mau-dau`: `12` → `mau-dai-thanh`: `20`
  - `sat-thuong-dau`: `0.7` → `sat-thuong-dai-thanh`: `1.0`
  - `xp-ky-nghe(cap)` = `10 + 6 × cap`

---

## 2. Linh Căn & Ngũ Hành (`config.yml` → `linh-can`, `LinhCan.java`, `Luat.java`)

| Phẩm | Số hệ | `congMoiHe` (hardcode) | `ti-le` (%) | `truc-co` (%) | `toc-do` tu luyện |
| :--- | :---: | ---: | ---: | ---: | ---: |
| **Cực Phẩm** | 1 | `+0.40` (+40%) | 1% | 50% | **x3.0** |
| **Thượng Phẩm** | 2 | `+0.15` (+15%) | 7% | 35% | **x2.2** |
| **Trung Phẩm** | 3 | `+0.08` (+8%) | 22% | 22% | **x1.6** |
| **Hạ Phẩm** | 4 | `+0.05` (+5%) | 35% | 12% | **x1.2** |
| **Phế Phẩm** | 5 | `+0.03` (+3%) | 35% | 5% | **x1.0** |

**Tác dụng Ngũ Hành** (`k = linhCan.congMoiHe`):
- **Mộc**: `hp *= (1 + k)`
- **Kim**: `st *= (1 + k)`
- **Thủy**: `ll *= (1 + k)`
- **Thổ**: `pn += 25 × k`
- **Hỏa**: `kn *= (1 + k)`

**Điểm Tiềm Năng** (`tiemNang[0..3]`):
- Thể (0): `hp *= (1 + 0.01 × diem)`
- Lực (1): `st *= (1 + 0.01 × diem)`
- Thân/Thủ (2): `pn += 0.2 × diem`
- Linh (3): `ll *= (1 + 0.02 × diem)`
- Phí tẩy tiềm năng: `50` `LINH_THACH`.

---

## 3. Lưu Phái (`LuuPhai.java` — đang hardcode)

| Lưu phái | `stMul` | `hpMul` | `pnAdd` (%) | `mpMul` | `sitMul` | `critAdd` (%) | `hutMauAdd` (%) | Ghi chú |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | :--- |
| **Kiếm Tu** | `1.18` | `1.00` | `0.0` | `1.00` | `1.00` | `+8.0` | `0.0` | Cân bằng công thủ |
| **Thể Tu** | `1.10` | `1.35` | `+12.0` | `0.60` | `0.90` | `+2.0` | `0.0` | Trâu, bị giới hạn MP |
| **Đạo Tu** | `1.00` | `1.05` | `+4.0` | `1.45` | `1.60` | `+3.0` | `0.0` | Thêm `kn *= 1.25` trong `Luat.java` |
| **Phật Tu** | `0.95` | `1.20` | `+18.0` | `1.10` | `0.00` | `0.0` | `0.0` | Không ngồi thiền (`sitMul=0`) |
| **Ma Tu** | `1.25` | `0.95` | `0.0` | `0.85` | `0.85` | `+6.0` | `+6.0` | Cao sát thương + hút máu |

> **Chuyển Tu & Công Pháp**:
> - `cdMul = 1.0 + cuongDo / 100.0 + (daHocCongPhap ? 0.08 : 0.0)`
> - Áp lên cả `hp *= cdMul` và `st *= cdMul`.

---

## 4. Trang Bị Luyện Khí (`TrangBi.java` — đang hardcode)

**Công thức hệ số cường hóa**:
```
hs = pham.heSo × (1.0 + cap × 0.22)   (cap từ 0 → 10)
```
| Phẩm chất | `heSo` |
| :--- | ---: |
| Hạ Phẩm | `1.0` |
| Trung Phẩm | `1.6` |
| Thượng Phẩm | `2.4` |
| Cực Phẩm | `3.6` |

| Món | `hp` | `satThuong` | `phongNgu` (%) | `linhLuc` | `chiMang` (%) | `hutMau` (%) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| Kiếm Gỗ | 0 | 8.0 | 0 | 10 | 6.0 | 3.0 |
| Mão Da | 6.0 | 0 | 3.0 | 15 | 0 | 0 |
| Đạo Bào Da | 14.0 | 0 | 6.0 | 30 | 0 | 0 |
| Hộ Thối Da | 10.0 | 0 | 4.5 | 20 | 0 | 0 |
| Linh Hài Da | 6.0 | 0 | 3.0 | 15 | 0 | 0 |

- **Bộ 4 món Giáp Da**: `+15` HP, `+8%` Phòng Ngự.
- **Trần cứng**: chí mạng `<= 55%`, hút máu `<= 25%`.
- **Nâng cấp (`config.yml` → `nang-cap`)**: `ti-le-goc: 95.0%`, `giam-moi-cap: 7.5%`, `gia-lt-goc: 10`.

> **⚠️ Điểm cần lưu ý khi cân bằng hệ số nhân**:
> Hiện tại chỉ số **nhân chồng** nhiều tầng liên tiếp:
> `Cảnh giới × Ngũ hành × Tiềm năng × Lưu phái × Chuyển tu (cuongDo) × Công pháp` — rồi cộng thêm `Trang bị (pham.heSo × (1 + 0.22 × cap))` và `Pháp bảo (pham.heSo × (1 + 0.08 × cap))`!
> Nếu Chủ Nhân muốn giảm bớt lạm phát sát thương/máu, ưu tiên chỉnh: `he-so` của `TrangBi`/`PhaBao`, `stMul`/`hpMul` của `LuuPhai`, và `cuongDo` của Chuyển Tu.

---

## 5. Pháp Bảo & Linh Ngọc (`PhaBao.java` + `config.yml` → `phap-bao`)

**Công thức chỉ số Pháp Bảo**:
```
heSoTong = pham.heSo × (1 + 0.08 × cap)   (CAP_MAX = 10)
chiMang, hutMau nhân với sqrt(heSoTong)
```

| Phẩm | `heSo` | `uy` (thần thông) | `oKham` | Cảnh giới yêu cầu | `trongSo` (%) |
| :--- | ---: | ---: | :---: | :---: | ---: |
| Hạ Phẩm | 1.0 | 1.00 | 1 | 1 | 60.0% |
| Trung Phẩm | 1.6 | 1.25 | 2 | 1 | 27.0% |
| Thượng Phẩm | 2.4 | 1.60 | 3 | 2 | 10.0% |
| Cực Phẩm | 3.6 | 2.00 | 4 | 3 | 2.7% |
| Tiên Phẩm | 5.0 | 2.60 | 5 | 4 | 0.3% |

| Loại Pháp Bảo | Chỉ số gốc (`hp/st/pn/ll/crit/hut/kn`) | `goc` | `linhLuc` | `hoiChieu` | Nguyên liệu chế |
| :--- | :--- | ---: | ---: | ---: | :--- |
| Phi Kiếm | `0 / 6 / 0 / 0 / 4 / 0 / 0` | 5 | 35 | 12s | 12 Tinh Thiết |
| Hộ Tâm Kính | `12 / 0 / 4 / 0 / 0 / 0 / 0` | 0 | 40 | 30s | 12 Linh Bi |
| Đỉnh Lò | `6 / 3 / 0 / 15 / 0 / 0 / 0` | 3 | 45 | 18s | 10 Yêu Đan Sơ |
| Linh Châu | `0 / 0 / 0 / 40 / 0 / 0 / 5` | 0 | 0 | 45s | 2 Huyền Ngọc |
| Thần Ấn | `0 / 4 / 2 / 0 / 0 / 0 / 3` | 7 | 50 | 18s | 2 Hồn Thạch |
| Phong Linh Phiến | `0 / 3 / 0 / 0 / 3 / 0 / 0` | 3 | 30 | 14s | 10 Mộc Linh |

- **Linh Ngọc khảm**: Hỏa (`+3 ST`), Thổ (`+2.5% PN`), Mộc (`+10 HP`), Thủy (`+40 LL, +3% KN`), Kim (`+3% Crit, +1% Hút máu`).
- **Chi phí (`config.yml`)**: luyện `120` LT, ngưng tụ ngọc `40` LT, tháo ngọc `20` LT, tế luyện `30` LT (nhân `1.4^cap × pham.heSo`).
- **Tỉ lệ rơi**: ngọc từ quái `0.6%`, từ quặng quý `3.0%`, pháp bảo từ quái mạnh `0.4%`.

---

## 6. Kỹ Năng, Nội Tại & Liên Chiêu (`KyNang.java`, `NoiTai.java`, `ComboKyNang.java`)

### Kỹ năng (`MAX = 10`)
- Hệ số uy lực: `1 + 0.15 × (cap - 1)` (cấp 10 = `x2.35`).
- Linh lực: giảm `3%`/cấp (tối đa `-30%`).
- Hồi chiêu: giảm `5%`/cấp (tối đa `-50%`).
- Giá nâng gốc: `5 × cap²` (nhân `ky-nang.he-so-gia`).

| Kỹ năng | Mở khóa (CG.Tầng) | Linh lực | Hồi chiêu | `goc` |
| :--- | :---: | ---: | ---: | ---: |
| Lăng Ba Vi Bộ | 0.0 | 0 | 6s | 0 |
| Hỏa Cầu Thuật | 1.1 | 12 | 4s | 5 |
| Tốc Hành Ngự Phong (`NGU_KHI`) | 1.1 | 20, Luyện Khí 45% LL tối đa | 12s | 0 |
| Ngự Phong Thuật | 1.3 | 15 | 6s | 0 |
| Hồi Xuân Thuật | 1.5 | 30 | 15s | 0 |
| Kim Cang Hộ Thể | 1.7 | 40 | 25s | 0 |
| Ngự Kiếm Thuật | 2.1 | 60 | 8s | 8 |
| Dương Lôi (`LOI_DINH`) | 1.1 | 30, tối thiểu 40% LL tối đa | 20s | 14 |

### Nội tại bị động (`MAX = 5`, đeo tối đa `3`, giá nâng `20 × cap²`)
- **Tự Hồi Linh** (1.1): `+0.4% × c` LL/giây.
- **Hộ Thể Khí Thuẫn** (1.4): giảm `30% + 6% × c`, hồi `21 - c` giây.
- **Kiếm Ý Bộc Phát** (1.6): `8 + 2c`% gây `x(1.40 + 0.08c)` ST.
- **Linh Thần Hấp Thu** (2.1): hồi `3 + c`% LL, `1 + 0.5c`% HP mỗi mạng.
- **Bất Khuất** (2.5): trụ lại `15 + 3c`% HP, hồi `315 - 15c` giây.

### Liên chiêu (`cua-so-giay: 6`)
- `Hỏa Cầu → Ngự Kiếm → Dương Lôi` (**Thiên Lôi Kiếm Trận**): `x1.60`
- `Ngự Phong → Hỏa Cầu` (**Phong Hỏa Liên Thiên**): `x1.40`
- `Lăng Ba → Ngự Kiếm` (**Trục Ảnh Phi Kiếm**): `x1.35`
- `Lăng Ba → Hỏa Cầu` (**Lăng Ba Hỏa Vũ**): `x1.25`
- `Kim Cang → Hồi Xuân` (**Kim Thân Trường Xuân**): hồi thêm 15% HP, hoàn 10% LL.

---

## 7. Đột Phá, Độ Kiếp & Tu Luyện (`config.yml`, `Luat.java`)

- **Tu luyện**: cộng hưởng ngũ hành `+30%`, núi cao (`y >= 120`) `+20%`, ban đêm `+10%`, mỗi khối amethyst `+2%` (tối đa `+50%`).
- **Đột phá Trúc Cơ**: Trúc Cơ Đan `+20%`, thất bại mất `30%` tu vi tầng, hồi chiêu `10` phút.
- **Độ kiếp**: `9` tia sét, `20s`/tia, ST đầu `30%` HP tối đa, mỗi tia `+5%`, phòng ngự giảm tối đa `30%`, Tị Lôi Đan giảm `30%`, Trúc Cơ Đan `+5%` tia cuối, bán kính `30` block, hồi chiêu `30` phút.

---

## 8. Luyện Đan (`LuyenDan.java` + `config.yml` → `linh-thao`, `luyen-dan`)

- Tỉ lệ linh thảo rơi: hoa `8.0%`, cỏ `3.0%`, lá cây `1.5%`, mùa màng `5.0%`, quái `5.0%`.
- `luyen-dan.he-so-ti-le: 1.0`. Trần thành công: `95%`. Tỉ lệ ra 2 viên: tối đa `30%` (`2% × (cap - f.cap)`).

| Đan dược | Cấp ĐS | CG | Phí (LT) | Tỉ lệ gốc | Thời gian | XP |
| :--- | :---: | :---: | ---: | ---: | ---: | ---: |
| Hồi Xuân Đan | 0 | 0 | 3 | 85% | 4s | 8 |
| Tụ Khí Đan | 1 | 1 | 3 | 85% | 4s | 10 |
| Hồi Linh Đan | 2 | 1 | 4 | 80% | 5s | 12 |
| Hộ Tâm Đan | 4 | 1 | 10 | 72% | 7s | 20 |
| Tụ Linh Đan | 5 | 1 | 6 | 72% | 7s | 20 |
| Thanh Tâm Đan | 7 | 1 | 20 | 65% | 9s | 28 |
| Trúc Cơ Đan | 9 | 1 | 25 | 55% | 12s | 40 |
| Hộ Mạch Đan | 10 | 1 | 18 | 58% | 12s | 40 |
| Tị Lôi Đan | 14 | 2 | 45 | 48% | 15s | 60 |

---

## 9. Kinh tế, Quái rơi & Nhiệm vụ (`config.yml`)

- **Linh thạch rơi từ quặng kim cương**: Hạ `1.0%`, Trung `0.1%`, Thượng `0.01%`, Cực `0.001%`.
- **Hấp thụ linh thạch (tu vi)**: Hạ `30`, Trung `300`, Thượng `3,000`, Cực `30,000`.
- **Tỷ giá Vault**: bán Hạ phẩm `100`, mua Hạ phẩm `120`.
- **Quái rơi (`quai-roi`, boss/quái mạnh tự nhân `x2.2`)**:
  - LT Hạ `1.0%`, Trung `0.1%`, Thượng `0.01%`
  - Linh Bi `25%`, Yêu Đan Sơ `20%`, Tinh Thiết `15%`, Mộc Linh `12%`, Huyền Ngọc `4%`, Hồn Thạch `1.5%`, Phù Nâng Cấp `6%`, Phù Bảo Hộ `1%`
  - Đào quặng rơi Tinh Thiết: `8%`; chặt gỗ rơi Mộc Linh: `5%`.
- **Nhiệm vụ**: `3` ngày / `2` tuần, `he-so-thuong: 1.0`, tuần tặng pháp bảo `20%`.
- **Chợ Đen**: đổi hàng mỗi `60` phút, `7` món.
