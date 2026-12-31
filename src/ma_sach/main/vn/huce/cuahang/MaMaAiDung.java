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
// chuong_15_Xu_ly_dong_thoi_va_lua_chon_cong_nghe
@Service
class HuyDonDung {
    private final JdbcClient jdbc;
    HuyDonDung(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Transactional
    public void huy(long donId, long khachId) {
        int soDong = jdbc.sql("""
            update don_hang set trang_thai = 'DA_HUY'
            where id = ? and khach_hang_id = ?
              and trang_thai in ('CHO_XU_LY', 'DA_THANH_TOAN')
            """).params(donId, khachId).update();
        if (soDong == 0) {
            boolean co = jdbc.sql(
                "select count(*) from don_hang where id = ? and khach_hang_id = ?")
                .params(donId, khachId).query(Integer.class).single() > 0;
            if (!co) throw new KhongTimThayException("Không có đơn " + donId);
            throw new DonKhongHuyDuoc(donId);
        }
        jdbc.sql("""
            update san_pham s
            set ton_kho = s.ton_kho + d.so_luong, phien_ban = s.phien_ban + 1
            from dong_hang d
            where d.don_hang_id = ? and d.san_pham_id = s.id
            """).param(donId).update();
    }
}
