# TuTien Plugin (Paper 1.20.4+ / 1.21.11)

Plugin Minecraft Tu Tiên (`vn.devducthangtech.tutien.TuTienPlugin`) — phiên bản **1.25.0**.

## 📘 Tài liệu chính
- **[`TONG_HOP_TOAN_BO_PLUGIN.md`](TONG_HOP_TOAN_BO_PLUGIN.md)** — **Tổng hợp đầy đủ toàn bộ plugin**: 5 đại cảnh giới, 5 lưu phái, 15 bộ công pháp, 70 kỹ năng/pháp thuật, 13 thần thông, 5 nội tại, 18 pháp bảo, 67 pháp khí, 35 phù lục, 129 vật phẩm, 31 đan phương, trang bị luyện khí & hộ thân, 5 bí cảnh, 10 danh hiệu và 48 lệnh kèm miêu tả chi tiết.
- [`DOCS_HE_SO_TU_TIEN.md`](DOCS_HE_SO_TU_TIEN.md) — Tư liệu hệ số, công thức, tỷ lệ và chỉ số.
- [`HUONG_DAN_ADMIN_SETUP.md`](HUONG_DAN_ADMIN_SETUP.md) — Hướng dẫn thiết lập cho Admin/OP.
- [`PROMPT_CAI_TIEN_MOD.md`](PROMPT_CAI_TIEN_MOD.md), [`PROMPT_VIETPHRASE.md`](PROMPT_VIETPHRASE.md) — Định hướng nâng cấp & dịch thuật VietPhrase.

## Nội dung repo
- `src/` — Toàn bộ mã nguồn Java (88 file) & resources (`config.yml`, `lang.yml`, `plugin.yml`, `bi_canh.yml`, `yeu_thu_biomes.yml`, `luyenkhi/`).
- `pom.xml` — Cấu hình build Maven (`Java 17+`, `Paper API 1.20.4-R0.1-SNAPSHOT`).

## Phiên bản mới nhất
- **v1.25.0**: Tru Tiên Kiếm Trận 320 khối, hệ thống phá khối thật (`PhaDiaHinh`, `TruTienTran`), siêu phạm vi 100–1000 khối (`SieuPham`), Chính Đạo/Tà Đạo, 48 pháp khí công pháp, 35 phù lục, 31 đan phương & đan độc, linh dược năm tuổi & Dược Viên, 6 ô trang bị hộ thân.

## Build
```bash
mvn -q package
```
File output: `target/TuTien-1.25.0.jar`
