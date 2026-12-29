package vn.devducthangtech.tutien;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import java.util.List;

/** Quyển sách hướng dẫn tân thủ (viết bằng tiếng Trung -> dịch qua VietPhrase). */
final class SachHuongDan {
    private SachHuongDan() {}

    static ItemStack tao() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK, 1);
        BookMeta meta = (BookMeta) book.getItemMeta();
        if (meta == null) return book;
        meta.setTitle(Lang.raw("book_title", "Tu tiên nhập môn bảo điển"));
        meta.setAuthor(Lang.raw("book_author", "Thiên đạo các"));
        meta.setPages(List.of(
                Lang.raw("book_page_1", "Chào mừng bước vào tiên đồ!"),
                Lang.raw("book_page_2", "Ngũ đại lưu phái: Kiếm, Thể, Đạo, Phật, Ma."),
                Lang.raw("book_page_3", "Công pháp & Chuyển tu tại Tàng Kinh Các."),
                Lang.raw("book_page_4", "Nghiệp lực quá cao sẽ bị ép buộc nhập ma!"),
                Lang.raw("book_page_5", "Dùng /spam để đến Tiên Vực Chủ Thành!")
        ));
        book.setItemMeta(meta);
        return book;
    }
}
