package vn.huce.cuahang;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
// Chương 6, 7, 8, 11
interface SanPhamRepository extends JpaRepository<SanPham, Long> {
    List<SanPham> findByTenContainingIgnoreCase(String tuKhoa);

    @Query("select s from SanPham s where s.donGia between :tu and :den")
    List<SanPham> timTheoGia(long tu, long den);

    @Modifying
    @Query("""
        update SanPham s
        set s.tonKho = s.tonKho - :sl, s.phienBan = s.phienBan + 1
        where s.id = :id and s.tonKho >= :sl
        """)
    int truKho(Long id, int sl);     // 0 nghĩa là không đủ hàng

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SanPham s where s.id = :id")
    Optional<SanPham> khoaDeSua(Long id);
}
interface KhachHangRepository extends JpaRepository<KhachHang, Long> {}
interface DonHangRepository extends JpaRepository<DonHang, Long> {
    @Query("""
        select d from DonHang d
        join fetch d.khachHang
        where d.trangThai = :tt
        """)
    List<DonHang> timKemKhach(TrangThai tt);
    List<DonHang> findByTrangThai(TrangThai tt);
    @Query("select d from DonHang d join fetch d.dongHang order by d.id")
    List<DonHang> kemDong(Pageable p);
    Optional<DonHang> findByIdAndKhachHangId(Long id, Long khachHangId);
}
