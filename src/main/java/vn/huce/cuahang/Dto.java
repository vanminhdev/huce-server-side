package vn.huce.cuahang;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
// Chương 5
record TaoDonHangRequest(
    @NotEmpty @Size(max = 50) List<@Valid DongHangRequest> dongHang,
    @Size(max = 500) String ghiChu) {}

record DongHangRequest(
    @NotNull Long sanPhamId,
    @Min(1) @Max(99) int soLuong) {}

record DonHangResponse(Long id, String trangThai, long tongTien) {
    static DonHangResponse tu(DonHang d) {
        return new DonHangResponse(d.getId(), d.getTrangThai().name(),
                                   d.getTongTien());
    }
}
class KhongTimThayException extends RuntimeException { KhongTimThayException(String s) { super(s); } }
class HetHangException extends RuntimeException {}
