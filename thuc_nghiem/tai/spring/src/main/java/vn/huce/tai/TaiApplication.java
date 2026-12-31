package vn.huce.tai;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class TaiApplication {
    public static void main(String[] args) { SpringApplication.run(TaiApplication.class, args); }
}

/** Chương 15: việc chờ và việc tính toán. */
@RestController
class DongThoiController {
    private final RestClient cham = RestClient.builder()
        .baseUrl("http://localhost:8080")
        .requestFactory(new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .executor(Executors.newVirtualThreadPerTaskExecutor()).build()))
        .build();

    @GetMapping("/cho") String cho() { return cham.get().uri("/cham").retrieve().body(String.class); }
    @GetMapping("/tinh") int tinh() {
        int dem = 0;
        for (int i = 2; i <= 100_000; i++) {
            boolean nt = true;
            for (int j = 2; (long) j * j <= i; j++) if (i % j == 0) { nt = false; break; }
            if (nt) dem++;
        }
        return dem;
    }
}

/** Chương 9: chi tiết sản phẩm kèm điểm đánh giá trung bình, có và không có bộ nhớ đệm. */
@RestController
class SanPhamController {
    private final JdbcClient jdbc;
    private final StringRedisTemplate redis;
    private final AtomicLong trung = new AtomicLong(), tong = new AtomicLong();
    SanPhamController(JdbcClient jdbc, StringRedisTemplate redis) { this.jdbc = jdbc; this.redis = redis; }

    String doc(long id) {
        return jdbc.sql("""
            select json_build_object('id', s.id, 'ten', s.ten, 'donGia', s.don_gia,
                   'diem', round(avg(d.diem), 2), 'soDanhGia', count(d.diem))::text
            from san_pham s left join danh_gia d on d.san_pham_id = s.id
            where s.id = :id group by s.id
            """).param("id", id).query(String.class).single();
    }
    @GetMapping(value = "/san-pham/{id}", produces = "application/json") String khongDem(@PathVariable long id) { return doc(id); }

    @GetMapping(value = "/san-pham-dem/{id}", produces = "application/json") String coDem(@PathVariable long id) {
        tong.incrementAndGet();
        String khoa = "sp:" + id, v = redis.opsForValue().get(khoa);
        if (v != null) { trung.incrementAndGet(); return v; }
        v = doc(id);
        redis.opsForValue().set(khoa, v, Duration.ofSeconds(60));
        return v;
    }
    @PostMapping("/dat-lai") Map<String, Long> datLai() { return Map.of("trung", trung.getAndSet(0), "tong", tong.getAndSet(0)); }
}
