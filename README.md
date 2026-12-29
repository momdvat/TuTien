# TuTien Plugin (Paper 1.21.11)

Plugin Minecraft Tu Tiên (`vn.devducthangtech.tutien.TuTienPlugin`) — phiên bản **1.6.2**.

## Nội dung repo
- `src/` — Toàn bộ mã nguồn Java & resources (`config.yml`, `lang.yml`, `plugin.yml`).
- `DOCS_HE_SO_TU_TIEN.md` — **Tư liệu tổng hợp toàn bộ hệ số, công thức, tỷ lệ, chỉ số** để xem xét và cân chỉnh cho **ZZ / ZC** nâng cấp.
- `PROMPT_CAI_TIEN_MOD.md`, `PROMPT_VIETPHRASE.md` — Ghi chú định hướng nâng cấp & dịch thuật VietPhrase.
- `pom.xml` — Cấu hình build Maven (`Java 17+`, `Paper API`).

## Lịch sử vá lỗi gần nhất
- **v1.6.2**: Fix lỗi `java.lang.NoSuchFieldError: Class org.bukkit.Tag does not have member field 'org.bukkit.Tag TALL_FLOWERS'` tại `SuKien.laHoaCo(SuKien.java:115)` trên Paper 1.21.11 (78 lỗi ERROR trong `latest.log`: 54 `BlockBreakEvent` + 24 `BlockPlaceEvent`).

## Build
```bash
mvn -q package
```
File output: `target/TuTien-1.6.2.jar`
