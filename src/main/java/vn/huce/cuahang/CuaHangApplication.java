package vn.huce.cuahang;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.boot.context.properties.*;
import org.springframework.web.bind.annotation.*;
// Chương 2, 12
@SpringBootApplication
@ConfigurationPropertiesScan
public class CuaHangApplication {
    public static void main(String[] args) {
        SpringApplication.run(CuaHangApplication.class, args);
    }
}
@RestController
class ChaoController {
    @GetMapping("/api/chao")
    Map<String, String> chao(@RequestParam(defaultValue = "bạn") String ten) {
        return Map.of("loiChao", "Xin chào " + ten);
    }
}
@Validated
@ConfigurationProperties("thanh-toan")
record ThanhToanCauHinh(@NotBlank String khoaWebhook) {}
