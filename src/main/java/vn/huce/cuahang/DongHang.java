package vn.huce.cuahang;
// Chương 2
public record DongHang(String maSanPham, int soLuong, long donGia) {
    public DongHang {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng phải dương");
        }
    }
    public long thanhTien() {
        return soLuong * donGia;
    }
}
