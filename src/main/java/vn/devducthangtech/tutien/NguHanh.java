package vn.devducthangtech.tutien;

enum NguHanh {
    KIM("Kim", "&e", "sát thương"), MOC("Mộc", "&2", "máu"), THUY("Thủy", "&9", "linh lực"),
    HOA("Hỏa", "&c", "uy lực kỹ năng"), THO("Thổ", "&6", "phòng ngự");
    final String ten, mau, cong;
    NguHanh(String ten, String mau, String cong) { this.ten = ten; this.mau = mau; this.cong = cong; }
}
