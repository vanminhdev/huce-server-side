package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
// Chương 12, nguyên văn
@ExtendWith(MockitoExtension.class)
class DonHangServiceTest {
    @Mock DonHangRepository donHangRepo;
    @Mock KhoService kho;
    @InjectMocks DonHangService service;

    @Test
    void tuChoiKhiKhongDuHang() {
        when(kho.truKho(1L, 5)).thenReturn(false);

        var yc = new TaoDonHangRequest(
            List.of(new DongHangRequest(1L, 5)), null);

        assertThatThrownBy(() -> service.tao(yc))
            .isInstanceOf(HetHangException.class);
        verify(donHangRepo, never()).save(any());
    }
}
