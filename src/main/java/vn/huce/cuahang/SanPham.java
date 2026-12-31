package vn.huce.cuahang;
import jakarta.persistence.*;
// Chương 6, 8
@Entity
@Table(name = "san_pham")
public class SanPham {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String ten;

    @Column(name = "don_gia", nullable = false)
    private long donGia;

    @Column(name = "ton_kho", nullable = false)
    private int tonKho;

    @Version
    private long phienBan;

    protected SanPham() {}              // JPA cần hàm tạo không tham số

    public SanPham(String ten, long donGia) {
        this.ten = ten;
        doiGia(donGia);
    }
    public void doiGia(long giaMoi) {
        if (giaMoi < 0) throw new IllegalArgumentException("Giá âm");
        this.donGia = giaMoi;
    }
    public Long getId() { return id; }
    public long getDonGia() { return donGia; }
    public int getTonKho() { return tonKho; }
    public void setTonKho(int t) { tonKho = t; }
    public long getPhienBan() { return phienBan; }
}
