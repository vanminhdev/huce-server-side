package vn.huce.cuahang;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.MDC;
import org.springframework.context.annotation.*;
import org.springframework.core.*;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.*;
import org.springframework.web.filter.OncePerRequestFilter;
// Chương 4, 10, 13, 15
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class MaTheoDoiFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req,
            HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String ma = UUID.randomUUID().toString();
        MDC.put("maTheoDoi", ma);
        res.setHeader("X-Request-Id", ma);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove("maTheoDoi");
        }
    }
}
@Configuration
@EnableMethodSecurity
@EnableAsync
@org.springframework.cache.annotation.EnableCaching
class CauHinh {
    static final byte[] KHOA = "khoa-thu-nghiem-dai-du-32-byte-!!".getBytes(StandardCharsets.UTF_8);
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())      // chỉ khi token gửi bằng tiêu đề
            .sessionManagement(s -> s.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/xac-thuc/**", "/api/vi-du/**", "/api/bai-tap/**").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
            .build();
    }
    @Bean JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(new SecretKeySpec(KHOA, "HmacSHA256")).build();
    }
    @Bean
    ThreadPoolTaskExecutor tacVuNen() {
        var ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(4);
        ex.setMaxPoolSize(8);
        ex.setQueueCapacity(200);
        ex.setThreadNamePrefix("nen-");
        ex.setRejectedExecutionHandler(
            new ThreadPoolExecutor.CallerRunsPolicy());
        return ex;
    }
}
@Service
class BaoCao {
    private final BlockingQueue<String> ten = new LinkedBlockingQueue<>();
    public BlockingQueue<String> ten() { return ten; }
    @Async("tacVuNen")
    public void taoBaoCao(Long yeuCauId) { ten.add(Thread.currentThread().getName()); }
}
class ChuKy {
    static boolean hopLe(byte[] than, String chuKyHex, String khoa) {
        if (chuKyHex == null) return false;   // yêu cầu thiếu chữ ký
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                khoa.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] tinhDuoc = mac.doFinal(than);
            byte[] nhanDuoc = HexFormat.of().parseHex(chuKyHex);
            return MessageDigest.isEqual(tinhDuoc, nhanDuoc);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
// Chương 14
record LoiGoiCongCu(String ten, Map<String, Object> thamSo) {
    Long so(String k) { return ((Number) thamSo.get(k)).longValue(); }
    String chuoi(String k) { return (String) thamSo.get(k); }
}
