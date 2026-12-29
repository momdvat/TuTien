# Quy Tắc Ngôn Ngữ Gốc — TuTien Plugin (BẮT BUỘC)

Mọi văn bản liên quan đến **tu tiên** trong plugin `TuTien` (cảnh giới, lưu phái, công pháp, danh hiệu, tên NPC, khu phố Chủ Thành, thông báo hệ thống, sách hướng dẫn tân thủ, quay rương, nghiệp lực, chuyển tu, scoreboard, bossbar, chat tag...) **PHẢI**:

1. Viết bản gốc bằng **tiếng Trung giản thể (简体中文)** trong `tools/zh_source.json`.
2. Chạy script `node tools/gen_vp.js` để dịch toàn bộ qua engine VietPhrase chính của hệ thống (`/home/container/core/vietphrase.js`, từ điển `vp_dict.tsv.gz` 562.792+ mục).
3. Xuất ra `src/main/resources/lang.yml` và nạp qua `Lang.java` trong plugin.

**Tuyệt đối không viết trực tiếp lời thoại tu tiên thuần Việt khô cứng trong mã Java.** Nếu cần thêm text mới, hãy thêm key tiếng Trung vào `tools/zh_source.json` rồi chạy lại `node tools/gen_vp.js`.
