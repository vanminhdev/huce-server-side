package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {"DB_PASSWORD=x", "thanh-toan.khoa-webhook=x"})
@AutoConfigureMockMvc
@Import(Nen.class)
class KhangDinhTest {
    @Autowired MockMvc mvc; @Autowired JdbcClient jdbc; @Autowired SanPhamRepository sp; @Autowired DonHangRepository dh;
    @Autowired KhachHangRepository kh; @Autowired SanPhamService spService; @Autowired TransactionTemplate tx;
    @Autowired EntityManagerFactory emf; @Autowired BaoCao baoCao; @Autowired KhoService kho; @Autowired CongCu congCu;

    long moi(long gia, int ton) { var s = new SanPham("Bàn phím", gia); s.setTonKho(ton); return sp.save(s).getId(); }
    long gia(long id) { return sp.findById(id).orElseThrow().getDonGia(); }
    int ton(long id) { return sp.findById(id).orElseThrow().getTonKho(); }

    @Test void ch4_ch5_api() throws Exception {
        var k = jwt();
        mvc.perform(get("/api/chao").with(k)).andExpect(jsonPath("$.loiChao").value("Xin chào bạn")).andExpect(header().exists("X-Request-Id"));
        mvc.perform(get("/api/chao")).andExpect(status().isUnauthorized()).andExpect(header().exists("X-Request-Id"));
        long id = moi(5, 10);
        mvc.perform(post("/api/don-hang").with(k).contentType(MediaType.APPLICATION_JSON)
            .content("{\"dongHang\":[{\"sanPhamId\":" + id + ",\"soLuong\":3}]}"))
            .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/don-hang/1"));
        assertThat(ton(id)).isEqualTo(7);
        String r = mvc.perform(post("/api/don-hang").with(k).contentType(MediaType.APPLICATION_JSON)
            .content("{\"dongHang\":[{\"sanPhamId\":1,\"soLuong\":0}]}"))
            .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(r).contains("dongHang[0].soLuong"); System.out.println("KQ ch5 problem: " + r);
    }
    @Test void ch5_thieuSoLuong() throws Exception {
        for (String than : List.of("{\"dongHang\":[{\"sanPhamId\":1}]}", "{hong")) {
            var r = mvc.perform(post("/api/don-hang").with(jwt()).contentType(MediaType.APPLICATION_JSON).content(than)).andReturn().getResponse();
            assertThat(r.getContentType()).startsWith("application/problem+json");
            System.out.println("KQ ch5 than " + than + ": " + r.getStatus() + " " + r.getContentType() + " " + r.getContentAsString()); }
        System.out.println("KQ ch4 401 co X-Request-Id: " + mvc.perform(get("/api/chao")).andReturn().getResponse().getHeader("X-Request-Id"));
    }
    @Test void ch6_dirtyChecking() {
        long id = moi(100, 1);
        spService.doiGia(id, 200); assertThat(gia(id)).isEqualTo(200);
        spService.doiGiaNgoaiGiaoDich(id, 300); assertThat(gia(id)).isEqualTo(200);
        assertThat(sp.findByTenContainingIgnoreCase("PHÍM")).isNotEmpty();
        assertThat(sp.timTheoGia(200, 200)).isNotEmpty();
    }
    @Test void ch8_goiQuaThis_vaRollback() {
        long id = moi(100, 1);
        spService.goiQuaThis(id, 200); assertThat(gia(id)).isEqualTo(100);
        assertThatThrownBy(() -> spService.loiKhongKiemTra(id)); assertThat(gia(id)).isEqualTo(100);
        assertThatThrownBy(() -> spService.loiCoKiemTra(id)); assertThat(gia(id)).isEqualTo(1);
    }
    @Test void ch7_nCong1() {
        tx.executeWithoutResult(t -> { for (int i = 0; i < 20; i++) {
            var d = new DonHang(kh.save(new KhachHang("K" + i)), i); dh.save(d); } });
        var st = emf.unwrap(SessionFactory.class).getStatistics();
        st.clear(); tx.executeWithoutResult(t -> dh.findByTrangThai(TrangThai.CHO_XU_LY).forEach(d -> d.getKhachHang().getTen()));
        long truoc = st.getPrepareStatementCount();
        st.clear(); tx.executeWithoutResult(t -> dh.timKemKhach(TrangThai.CHO_XU_LY).forEach(d -> d.getKhachHang().getTen()));
        System.out.println("KQ ch7 so cau lenh: truoc=" + truoc + " sau=" + st.getPrepareStatementCount());
        assertThat(truoc).isGreaterThan(20); assertThat(st.getPrepareStatementCount()).isEqualTo(1);
        tx.executeWithoutResult(t -> { var x = sp.findById(moi(1, 1)).orElseThrow(); dh.findAll().forEach(d -> { d.them(x, 1); d.them(x, 2); }); });
        st.clear(); System.out.println("KQ ch7 phan trang kem tap hop: " + dh.kemDong(PageRequest.of(0, 5)).size());
    }
    @Test void ch8_khoaLacQuan_vaCapNhatCoDieuKien() {
        long id = moi(100, 1);
        var a = sp.findById(id).orElseThrow(); var b = sp.findById(id).orElseThrow();
        a.doiGia(1); sp.save(a); b.doiGia(2);
        assertThatThrownBy(() -> sp.save(b)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        var c = sp.findById(id).orElseThrow(); long pb = c.getPhienBan();
        kho.truKho(id, 1); 
        System.out.println("KQ ch8 phien ban truoc/sau truKho: " + pb + "/" + sp.findById(id).orElseThrow().getPhienBan());
        c.doiGia(9);
        assertThatThrownBy(() -> sp.save(c)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(ton(id)).isZero();
    }
    int dua(Callable<Boolean> viec) throws Exception {
        var ok = new AtomicInteger();
        try (var ex = Executors.newFixedThreadPool(8)) {
            var l = new ArrayList<Callable<Void>>();
            for (int i = 0; i < 100; i++) l.add(() -> { if (viec.call()) ok.incrementAndGet(); return null; });
            for (var f : ex.invokeAll(l)) try { f.get(); } catch (ExecutionException e) { /* bị từ chối */ }
        }
        return ok.get();
    }
    @Test void ch8_banSanPhamCuoi() throws Exception {
        long a = moi(1, 1), b = moi(1, 1), c = moi(1, 1), d = moi(1, 1);
        int khongBaoVe = dua(() -> tx.execute(t -> { int n = jdbc.sql("select ton_kho from san_pham where id=?").param(a).query(Integer.class).single();
            if (n < 1) return false; try { Thread.sleep(5); } catch (InterruptedException e) {} jdbc.sql("update san_pham set ton_kho=? where id=?").params(n - 1, a).update(); return true; }));
        int dieuKien = dua(() -> kho.truKho(b, 1));
        int lacQuan = dua(() -> tx.execute(t -> { var s = sp.findById(c).orElseThrow(); if (s.getTonKho() < 1) return false; s.setTonKho(s.getTonKho() - 1); return true; }));
        int biQuan = dua(() -> tx.execute(t -> { var s = sp.khoaDeSua(d).orElseThrow(); if (s.getTonKho() < 1) return false; s.setTonKho(s.getTonKho() - 1); return true; }));
        System.out.printf("KQ ch8 so don ban: khong bao ve=%d, dieu kien=%d, lac quan=%d, bi quan=%d%n", khongBaoVe, dieuKien, lacQuan, biQuan);
        assertThat(khongBaoVe).isGreaterThan(1); assertThat(List.of(dieuKien, lacQuan, biQuan)).containsOnly(1);
    }
    String token(String vaiTro, long han) throws Exception {
        var j = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder().subject("1").claim("vai_tro", List.of(vaiTro))
            .expirationTime(Date.from(Instant.now().plusSeconds(han))).build());
        j.sign(new MACSigner(CauHinh.KHOA)); return "Bearer " + j.serialize();
    }
    @Test void ch10_ch11_jwtVaVaiTro() throws Exception {
        mvc.perform(get("/api/chao").header("Authorization", token("KHACH", 900))).andExpect(status().isOk());
        mvc.perform(get("/api/chao").header("Authorization", token("KHACH", -900))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/don-hang/khoa/1").header("Authorization", token("QUAN_TRI", 900))).andExpect(status().isOk());
        mvc.perform(post("/api/don-hang/khoa/1").header("Authorization", token("KHACH", 900))).andExpect(status().isForbidden());
    }
    @Test void ch12_testCoYNghia() throws Exception {
        var chu = kh.save(new KhachHang("Chủ")); var d = dh.save(new DonHang(chu, 5));
        mvc.perform(get("/api/don-hang/" + d.getId()).with(jwt().jwt(t -> t.subject("" + chu.getId())))).andExpect(status().isOk());
        mvc.perform(get("/api/don-hang/" + d.getId()).with(jwt().jwt(t -> t.subject("" + (chu.getId() + 1))))).andExpect(status().isNotFound());
    }
    @Test void ch14_goiCongCu() {
        var chu = kh.save(new KhachHang("Chủ")); var d = dh.save(new DonHang(chu, 5));
        var goi = new LoiGoiCongCu("tra_cuu_don_hang", Map.of("don_id", d.getId(), "nguoi_dung_id", chu.getId()));
        assertThat(congCu.thucThi(goi, chu.getId())).contains("CHO_XU_LY");
        assertThatThrownBy(() -> congCu.thucThi(goi, chu.getId() + 1)).isInstanceOf(KhongTimThayException.class);
        assertThat(congCu.thucThi(new LoiGoiCongCu("xoa_het", Map.of()), 1L)).contains("không tồn tại");
    }
    @Test void ch13_onConflict() {
        String q = """
            INSERT INTO giao_dich (ma_ncc, don_hang_id, so_tien, thoi_diem)
            VALUES (:ma, :don, :tien, :luc)
            ON CONFLICT (ma_ncc) DO NOTHING;
            """;
        var luc = java.time.OffsetDateTime.now();
        int a = jdbc.sql(q).param("ma", "M1").param("don", 1L).param("tien", 5L).param("luc", luc).update();
        int b = jdbc.sql(q).param("ma", "M1").param("don", 1L).param("tien", 5L).param("luc", luc).update();
        assertThat(List.of(a, b)).containsExactly(1, 0);
    }
    @Test void ch15_nhomLuong() throws Exception { baoCao.taoBaoCao(1L); assertThat(baoCao.ten().poll(5, TimeUnit.SECONDS)).startsWith("nen-"); }
    @Test void ch7_chiMuc() {
        jdbc.sql("insert into khach_hang(ten) select 'k'||g from generate_series(1,1000) g").update();
        long k = jdbc.sql("select min(id) from khach_hang").query(Long.class).single();
        jdbc.sql("insert into don_hang(khach_hang_id,trang_thai,tong_tien,ngay_tao) select ?+g%10,'DA_HUY',g,now()-g*interval '1 minute' from generate_series(1,200000) g").param(k).update();
        String q = "EXPLAIN (ANALYZE, BUFFERS) SELECT id, ngay_tao, tong_tien FROM don_hang WHERE khach_hang_id = " + k + " ORDER BY ngay_tao DESC LIMIT 20";
        jdbc.sql("analyze").update(); in("truoc", q);
        jdbc.sql("CREATE INDEX ix_don_hang_khach_ngay ON don_hang (khach_hang_id, ngay_tao DESC)").update(); jdbc.sql("analyze").update(); in("sau", q);
        in("chi loc ngay_tao", "EXPLAIN (ANALYZE) SELECT id FROM don_hang WHERE ngay_tao = (select max(ngay_tao) from don_hang)");
        jdbc.sql("delete from don_hang where trang_thai = 'DA_HUY'").update();   // trả lại bảng nhỏ cho kiểm thử khác
    }
    void in(String ten, String q) { System.out.println("KQ ch7 EXPLAIN " + ten + "\n  " + String.join("\n  ", jdbc.sql(q).query(String.class).list())); }
}
