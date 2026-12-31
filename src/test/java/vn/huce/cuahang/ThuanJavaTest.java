package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
// Chương 2, 10, 13: không cần Spring
class ThuanJavaTest {
    @Test void ch2_stream() {
        var dongHang = List.of(new DongHang("A", 2, 10), new DongHang("B", 1, 50), new DongHang("A", 1, 10),
            new DongHang("C", 1, 40), new DongHang("D", 1, 1));
        Map<String, Long> doanhThu = dongHang.stream()
            .collect(Collectors.groupingBy(
                DongHang::maSanPham,
                Collectors.summingLong(DongHang::thanhTien)));

        List<String> banChay = doanhThu.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(3)
            .map(Map.Entry::getKey)
            .toList();
        assertThat(banChay).containsExactly("B", "C", "A");
        assertThatThrownBy(() -> new DongHang("A", 0, 1)).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void ch10_bamMatKhau() {
        var e = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        String a = e.encode("x"), b = e.encode("x");
        System.out.println("KQ ch10 ma bam: " + a);
        assertThat(a).startsWith("{bcrypt}").isNotEqualTo(b);
        assertThat(e.matches("x", a)).isTrue();
    }
    @Test void ch13_hmac_rfc4231_ca2() {
        byte[] than = "what do ya want for nothing?".getBytes(StandardCharsets.UTF_8);
        String mong = "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843";
        assertThat(ChuKy.hopLe(than, mong, "Jefe")).isTrue();
        assertThat(ChuKy.hopLe(than, mong.replace('5', '6'), "Jefe")).isFalse();
        assertThat(ChuKy.hopLe(than, "khong-phai-hex", "Jefe")).isFalse();
    }
    @Test void ch13_thieuChuKy() { assertThat(ChuKy.hopLe(new byte[0], null, "k")).isFalse(); }
}
