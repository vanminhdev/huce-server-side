package vn.huce.cuahang;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.*;
// Chương 7
@Entity
@Table(name = "don_hang")
public class DonHang {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "khach_hang_id")
    private KhachHang khachHang;

    @OneToMany(mappedBy = "donHang", cascade = CascadeType.ALL,
               orphanRemoval = true)
    private List<DongHangEntity> dongHang = new ArrayList<>();

    @Enumerated(EnumType.STRING) private TrangThai trangThai = TrangThai.CHO_XU_LY;
    private long tongTien;
    private OffsetDateTime ngayTao = OffsetDateTime.now();
    protected DonHang() {}
    DonHang(KhachHang k, long tongTien) { khachHang = k; this.tongTien = tongTien; }
    void them(SanPham sp, int sl) { dongHang.add(new DongHangEntity(this, sp, sl)); }
    public Long getId() { return id; }
    public KhachHang getKhachHang() { return khachHang; }
    public List<DongHangEntity> getDongHang() { return dongHang; }
    public TrangThai getTrangThai() { return trangThai; }
    public long getTongTien() { return tongTien; }
}
enum TrangThai { CHO_XU_LY, DA_THANH_TOAN, DA_HUY }
@Entity @Table(name = "khach_hang")
class KhachHang {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String ten;
    protected KhachHang() {}
    KhachHang(String ten) { this.ten = ten; }
    Long getId() { return id; }
    String getTen() { return ten; }
}
@Entity @Table(name = "dong_hang")
class DongHangEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "don_hang_id") private DonHang donHang;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "san_pham_id") private SanPham sanPham;
    private int soLuong;
    protected DongHangEntity() {}
    DongHangEntity(DonHang d, SanPham s, int sl) { donHang = d; sanPham = s; soLuong = sl; }
}
