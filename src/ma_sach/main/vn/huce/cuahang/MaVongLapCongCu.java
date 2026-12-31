package vn.huce.cuahang;
import com.nimbusds.jose.jwk.source.*;
import jakarta.persistence.*;
import jakarta.servlet.http.*;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.io.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.Path;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.cache.annotation.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.*;
import org.springframework.context.annotation.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.http.*;
import org.springframework.http.client.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.cors.*;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
// chuong_14_Tich_hop_mo_hinh_ngon_ngu_phia_may_chu
class MaVongLapCongCu {
    interface MoHinh {
        BuocTiep hoi(List<String> hoiThoai);
    }
    record BuocTiep(String traLoi, LoiGoiCongCu congCu) {}
    
    static String traLoi(MoHinh moHinh, Function<LoiGoiCongCu, String> thucThi,
                         String cauHoi, int soBuocToiDa) {
        var hoiThoai = new ArrayList<>(List.of("Người dùng: " + cauHoi));
        for (int buoc = 0; buoc < soBuocToiDa; buoc++) {
            BuocTiep b = moHinh.hoi(hoiThoai);
            if (b.congCu() == null) return b.traLoi();
            String kq;
            try {
                kq = thucThi.apply(b.congCu());
            } catch (RuntimeException e) {
                kq = "{\"loi\":\"Không thực hiện được\"}";
            }
            hoiThoai.add("Công cụ " + b.congCu().ten() + ": " + kq);
        }
        return "Yêu cầu cần nhân viên hỗ trợ.";
    }
}
