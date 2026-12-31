package vn.huce.cuahang;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import jakarta.persistence.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.*;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
/** Các thực nghiệm của Chương 4, 5, 6, 8, 11. Chạy: mvn test -Pthuc-nghiem. Kết quả in ở các dòng bắt đầu bằng "KQ". */
@Tag("thuc-nghiem")
@SpringBootTest(properties = {"DB_PASSWORD=x", "thanh-toan.khoa-webhook=x", "logging.level.root=WARN"})
@AutoConfigureMockMvc
@Import({Nen.class, ThucNghiemTest.GhiSql.class})
class ThucNghiemTest {
    static final List<String> SQL = Collections.synchronizedList(new ArrayList<>());
    @TestConfiguration(proxyBeanMethods = false)
    static class GhiSql {
        @Bean HibernatePropertiesCustomizer ghi() {
            return p -> p.put("hibernate.session_factory.statement_inspector", (StatementInspector) s -> { SQL.add(s); return s; });
        }
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired SanPhamRepository sanPhamRepo;
    @Autowired KhachHangRepository khachRepo;
    @Autowired DonHangRepository donRepo;
    @Autowired TransactionTemplate tx;

    static void kq(String mau, Object... x) { System.out.println("KQ " + String.format(Locale.ROOT, mau, x)); }
    SanPham sp(int ton) { var s = new SanPham("Thử", 100); s.setTonKho(ton); return sanPhamRepo.save(s); }
    int ton(long id) { return jdbc.sql("select ton_kho from san_pham where id = ?").param(id).query(Integer.class).single(); }

    @Test void ch4DemTrongBean() throws Exception {
        class Dem { int thuong; final AtomicInteger nguyenTu = new AtomicInteger(); void tang() { thuong++; nguyenTu.incrementAndGet(); } }
        for (int lan = 1; lan <= 3; lan++) {
            var d = new Dem();
            MaDongThoi.demThanhCong(1000, () -> { d.tang(); return true; });
            kq("ch4 lan %d: int=%d AtomicInteger=%d", lan, d.thuong, d.nguyenTu.get());
        }
    }

    static class HoSo { public String ten; public String vaiTro = "KHACH"; }
    record SuaHoSo(String ten) {}
    @Test void ch5GanTruongNgoaiY() {
        var json = JsonMapper.builder().build();
        String than = "{\"ten\":\"An\",\"vaiTro\":\"QUAN_TRI\"}";
        var a = json.readerForUpdating(new HoSo()).<HoSo>readValue(than);
        var b = new HoSo(); b.ten = json.readValue(than, SuaHoSo.class).ten();
        kq("ch5 nhan thuc the: vaiTro=%s; nhan DTO: vaiTro=%s", a.vaiTro, b.vaiTro);
    }

    @Test void ch6CauLenhCuaHibernate() {
        long id = sp(1).getId();
        SQL.clear(); tx.executeWithoutResult(t -> sanPhamRepo.findById(id).orElseThrow().doiGia(200));
        kq("ch6 sua trong giao dich: %s", SQL.toString());
        SQL.clear(); sanPhamRepo.findById(id).orElseThrow().doiGia(300);
        kq("ch6 sua ngoai giao dich: %s; gia trong CSDL=%s", SQL.toString(), jdbc.sql("select don_gia from san_pham where id=?").param(id).query(Long.class).single());
        SQL.clear(); tx.executeWithoutResult(t -> sanPhamRepo.findById(id).orElseThrow().doiGia(200));
        kq("ch6 gan lai gia tri cu: %s", SQL.toString());
    }

    boolean khongBaoVe(long id) {
        return Boolean.TRUE.equals(tx.execute(t -> {
            int c = jdbc.sql("select ton_kho from san_pham where id=?").param(id).query(Integer.class).single();
            if (c <= 0) return false;
            jdbc.sql("update san_pham set ton_kho=? where id=?").params(c - 1, id).update();
            return true;
        }));
    }
    boolean coDieuKien(long id) { return tx.execute(t -> sanPhamRepo.truKho(id, 1)) == 1; }
    boolean lacQuan(long id) {
        try {
            return Boolean.TRUE.equals(MaThuLai.thuLai(10, () -> tx.execute(t -> {
                var s = sanPhamRepo.findById(id).orElseThrow();
                if (s.getTonKho() <= 0) return false;
                s.setTonKho(s.getTonKho() - 1); return true;
            })));
        } catch (ConcurrencyFailureException e) { return false; }
    }
    boolean biQuan(long id) {
        return Boolean.TRUE.equals(tx.execute(t -> {
            var s = sanPhamRepo.khoaDeSua(id).orElseThrow();
            if (s.getTonKho() <= 0) return false;
            s.setTonKho(s.getTonKho() - 1); return true;
        }));
    }
    @Test void ch8BanSanPhamCuoi() throws Exception {
        var cach = new LinkedHashMap<String, java.util.function.LongPredicate>();
        cach.put("khong bao ve", this::khongBaoVe); cach.put("co dieu kien", this::coDieuKien);
        cach.put("lac quan", this::lacQuan); cach.put("bi quan", this::biQuan);
        for (var c : cach.values()) { long id = sp(100).getId(); MaDongThoi.demThanhCong(100, () -> c.test(id)); }   // làm nóng
        for (var e : cach.entrySet()) {
            var don = new ArrayList<Integer>(); var con = new ArrayList<Integer>(); var ms = new ArrayList<Double>();
            for (int lan = 0; lan < 5; lan++) {
                long id = sp(1).getId(); long t0 = System.nanoTime();
                don.add(MaDongThoi.demThanhCong(100, () -> e.getValue().test(id)));
                ms.add((System.nanoTime() - t0) / 1e6); con.add(ton(id));
            }
            Collections.sort(ms);
            kq("ch8 %s: so don=%s ton cuoi=%s trung vi 100 yeu cau=%.1f ms", e.getKey(), don, con, ms.get(2));
        }
    }

    @Test void ch11MaTranQuyen() throws Exception {
        var a = khachRepo.save(new KhachHang("A")); var b = khachRepo.save(new KhachHang("B"));
        var don = donRepo.save(new DonHang(a, 1));
        record O(HttpMethod pt, String duong, String nguoi, int mongDoi) {}
        String xem = "/api/don-hang/" + don.getId(), khoa = "/api/don-hang/khoa/1";
        var maTran = List.of(
            new O(HttpMethod.GET, xem, "chua dang nhap", 401), new O(HttpMethod.GET, xem, "khach A", 200),
            new O(HttpMethod.GET, xem, "khach B", 404), new O(HttpMethod.GET, xem, "quan tri", 200),
            new O(HttpMethod.POST, khoa, "chua dang nhap", 401), new O(HttpMethod.POST, khoa, "khach A", 403),
            new O(HttpMethod.POST, khoa, "khach B", 403), new O(HttpMethod.POST, khoa, "quan tri", 200));
        int sai = 0;
        for (O o : maTran) {
            var yc = request(o.pt(), o.duong());
            if (!o.nguoi().equals("chua dang nhap")) {
                String id = o.nguoi().equals("khach A") ? a.getId().toString() : o.nguoi().equals("khach B") ? b.getId().toString() : "999999";
                yc = yc.with(jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority(o.nguoi().equals("quan tri") ? "ROLE_QUAN_TRI" : "ROLE_KHACH")));
            }
            int ma = mvc.perform(yc).andReturn().getResponse().getStatus();
            if (ma != o.mongDoi()) sai++;
            kq("ch11 %s %s | %s | mong doi %d | nhan %d%s", o.pt(), o.duong().replaceAll("\\d+", "{id}"), o.nguoi(), o.mongDoi(), ma, ma == o.mongDoi() ? "" : " | SAI");
        }
        kq("ch11 so o sai: %d/%d", sai, maTran.size());
    }

    /** So phản hồi thật với đặc tả thuc_nghiem/chuong_3/dac_ta.yaml: mã trạng thái, kiểu nội dung, trường bắt buộc, giá trị enum. */
    @Test @SuppressWarnings("unchecked") void ch3SoVoiDacTa() throws Exception {
        var a = khachRepo.save(new KhachHang("A"));
        var don = donRepo.save(new DonHang(a, 50_000)); long sp = sp(1).getId();
        Map<String, Object> dt = new org.yaml.snakeyaml.Yaml().load(java.nio.file.Files.readString(java.nio.file.Path.of("thuc_nghiem/chuong_3/dac_ta.yaml")));
        record Goi(String ten, HttpMethod pt, String mau, String duong, String than, boolean dangNhap) {}
        String tao = "/api/don-hang", mot = tao + "/{id}", than = "{\"dongHang\":[{\"sanPhamId\":%d,\"soLuong\":%d}]}";
        for (Goi g : List.of(
                new Goi("doc don", HttpMethod.GET, mot, tao + "/" + don.getId(), null, true),
                new Goi("doc don khong ton tai", HttpMethod.GET, mot, tao + "/99999999", null, true),
                new Goi("doc don khi chua dang nhap", HttpMethod.GET, mot, tao + "/" + don.getId(), null, false),
                new Goi("tao don", HttpMethod.POST, tao, tao, than.formatted(sp, 1), true),
                new Goi("tao don sai so luong", HttpMethod.POST, tao, tao, than.formatted(sp, 0), true),
                new Goi("tao don het hang", HttpMethod.POST, tao, tao, than.formatted(sp, 9), true))) {
            var yc = request(g.pt(), g.duong());
            if (g.than() != null) yc = yc.contentType(MediaType.APPLICATION_JSON).content(g.than());
            if (g.dangNhap()) yc = yc.with(jwt().jwt(j -> j.subject(a.getId().toString())));
            int ma; String loai, noiDung;
            try {
                var r = mvc.perform(yc).andReturn().getResponse();
                ma = r.getStatus(); loai = r.getContentType(); noiDung = r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            } catch (jakarta.servlet.ServletException e) { ma = 500; loai = null; noiDung = ""; }   // ngoại lệ không được xử lý
            var lech = new ArrayList<String>();
            var phanHoi = (Map<String, Object>) lay(dt, "paths", g.mau(), g.pt().name().toLowerCase(), "responses", String.valueOf(ma));
            if (phanHoi == null) lech.add("dac ta khong co ma " + ma);
            else {
                if (phanHoi.get("$ref") instanceof String r) phanHoi = (Map<String, Object>) lay(dt, r.substring(2).split("/"));
                var nd = (Map<String, Object>) phanHoi.get("content");
                if (nd == null) { if (!noiDung.isEmpty()) lech.add("dac ta khong neu noi dung, that tra " + loai); }
                else if (loai == null || !nd.containsKey(loai)) lech.add("kieu noi dung " + loai + " khac " + nd.keySet());
                else {
                    var ld = (Map<String, Object>) lay(nd, loai, "schema");
                    if (ld.get("$ref") instanceof String r) ld = (Map<String, Object>) lay(dt, r.substring(2).split("/"));
                    Map<String, Object> that = JsonMapper.builder().build().readValue(noiDung, Map.class);
                    for (String t : (List<String>) ld.getOrDefault("required", List.of())) if (!that.containsKey(t)) lech.add("thieu truong " + t);
                    for (var tt : ((Map<String, Map<String, Object>>) ld.get("properties")).entrySet())
                        if (tt.getValue().get("enum") instanceof List<?> l && !l.contains(that.get(tt.getKey()))) lech.add("gia tri la o " + tt.getKey());
                    for (String t : that.keySet()) if (!((Map<String, Object>) ld.get("properties")).containsKey(t)) lech.add("truong khong co trong dac ta: " + t);
                }
            }
            kq("ch3 %s: ma %d, %s", g.ten(), ma, lech.isEmpty() ? "khop" : "LECH " + lech);
        }
    }
    @SuppressWarnings("unchecked") static Object lay(Object goc, String... khoa) {
        for (String k : khoa) { if (goc == null) return null; goc = ((Map<String, Object>) goc).get(k); }
        return goc;
    }
}
