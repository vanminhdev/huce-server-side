package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.assertThat;
import static vn.huce.cuahang.TrangThaiDon.*;
import org.junit.jupiter.api.Test;
/** Chương 12: kiểm thử viết thêm sau khi PIT chỉ ra các đột biến sống sót. */
class BoSungSauPitTest {
    @Test void daThanhToanSangDangGiao() {
        assertThat(DA_THANH_TOAN.chuyenDuocSang(DANG_GIAO)).isTrue();
        assertThat(DA_THANH_TOAN.chuyenDuocSang(HOAN_TAT)).isFalse();
    }
    @Test void xoTheBuTheoTocDo() {
        long s = 1_000_000_000L;
        var xo = new MaXoThe.XoThe(1, 2, 0);               // tốc độ khác 1 để phân biệt nhân với chia
        assertThat(xo.lay(0)).isTrue();
        assertThat(xo.lay(s / 2)).isTrue();
    }
}
