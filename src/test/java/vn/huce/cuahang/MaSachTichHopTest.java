package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validator;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
/** Các đoạn mã trong sách cần Spring và PostgreSQL. */
@SpringBootTest(properties = {"DB_PASSWORD=x", "thanh-toan.khoa-webhook=x"})
@AutoConfigureMockMvc
@Import(Nen.class)
class MaSachTichHopTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired SanPhamRepository sanPhamRepo;
    @Autowired KhachHangRepository khachRepo;
    @Autowired DonHangRepository donRepo;
    @Autowired TransactionTemplate tx;
    @Autowired EntityManagerFactory emf;
    @Autowired Validator validator;
    @Autowired MaCungDoiTuong cungDoiTuong;
    @Autowired TomTatRepository tomTat;
    @Autowired TaoDonService taoDon;
    @Autowired GhiDonService ghiDon;
    @Autowired GuiThuXacNhan thu;
    @Autowired KhoaRepository khoa;
    @Autowired DanhMucService danhMuc;
    @Autowired HuyDonService huyDon;
    @Autowired HuyDonLoi huyLoi;
    @Autowired HuyDonDung huyDung;
    @Autowired jakarta.persistence.EntityManager em;

    SanPham sp(String ten, long gia, int ton) {
        var s = new SanPham(ten, gia); s.setTonKho(ton); return sanPhamRepo.save(s);
    }
    int ton(SanPham s) { return sanPhamRepo.findById(s.getId()).orElseThrow().getTonKho(); }
    String tt(Long don) { return jdbc.sql("select trang_thai from don_hang where id=?").param(don).query(String.class).single(); }
    Long donCoHang(KhachHang k, SanPham s, int sl) {
        return tx.execute(x -> { var d = new DonHang(khachRepo.getReferenceById(k.getId()), 1); d.them(sanPhamRepo.getReferenceById(s.getId()), sl); return donRepo.save(d).getId(); });
    }
    static String khoi(String ten) throws Exception { return Files.readString(Path.of("src/ma_sach/khac/" + ten)); }

    @Test void huyController() throws Exception {
        mvc.perform(post("/api/vi-du/1/huy")).andExpect(status().isNoContent());
        mvc.perform(get("/api/vi-du/1")).andExpect(jsonPath("$.trangThai").value("DA_HUY"));
        mvc.perform(post("/api/vi-du/2/huy")).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Đơn đang giao, không hủy được"));
        mvc.perform(post("/api/vi-du/3/huy")).andExpect(status().isNotFound());
        mvc.perform(get("/api/vi-du/3")).andExpect(status().isNotFound());
    }
    @Test void rangBuocTuyChinh() {
        assertThat(validator.validate(new TaoSanPhamRequest("AB1234", "Áo", 0))).isEmpty();
        assertThat(validator.validate(new TaoSanPhamRequest("ab12", "Áo", 0))).extracting(v -> v.getMessage())
            .containsExactly("Mã sản phẩm gồm 2 chữ hoa và 4 chữ số");
        assertThat(validator.validate(new TaoSanPhamRequest(null, "Áo", 0))).hasSize(1);
    }
    @Test void nghiepVuThanhProblemDetail() {
        var xl = new XuLyLoiNghiepVu();
        var p = xl.nghiepVu(new DonKhongHuyDuoc(5));
        assertThat(p.getStatus()).isEqualTo(409);
        assertThat(p.getType().toString()).isEqualTo("https://cuahang.example/loi/don-khong-huy-duoc");
    }
    @Test void phienJpa() {
        var s = sp("Áo Khoác", 300, 1);
        var tk = emf.unwrap(SessionFactory.class).getStatistics(); tk.clear();
        assertThat(cungDoiTuong.cungMotDoiTuong(s.getId())).isTrue();
        assertThat(tk.getPrepareStatementCount()).isEqualTo(1);
        assertThat(tomTat.tim("khoác")).extracting(SanPhamTomTat::id).contains(s.getId());
    }
    @Test void dongDonGiuGiaCu() {
        var s = sp("Giày", 500, 9); var k = khachRepo.save(new KhachHang("K"));
        var don = donRepo.save(new DonHang(k, 0));
        long tien = tx.execute(x -> { var d = new DongDon(em.getReference(DonHang.class, don.getId()), em.find(SanPham.class, s.getId()), 3); em.persist(d); return d.thanhTien(); });
        assertThat(tien).isEqualTo(1500);
    }
    @Test void taoDonTronVen() {
        var a = sp("A", 100, 5); var b = sp("B", 10, 1); var k = khachRepo.save(new KhachHang("K"));
        long truoc = donRepo.count();
        assertThatThrownBy(() -> taoDon.tao(k.getId(), List.of(new DongHangRequest(a.getId(), 2), new DongHangRequest(b.getId(), 2))))
            .isInstanceOf(KhongDuHangException.class).hasMessageContaining("chỉ còn 1");
        assertThat(ton(a)).isEqualTo(5);
        assertThat(donRepo.count()).isEqualTo(truoc);
        Long id = taoDon.tao(k.getId(), List.of(new DongHangRequest(a.getId(), 2), new DongHangRequest(b.getId(), 1)));
        assertThat(donRepo.findById(id).orElseThrow().getTongTien()).isEqualTo(210);
        assertThat(ton(a)).isEqualTo(3);
    }
    @Test void suKienSauXacNhan() {
        ghiDon.ghi(11, false);
        assertThatThrownBy(() -> ghiDon.ghi(12, true)).isInstanceOf(IllegalStateException.class);
        assertThat(thu.daGui()).contains(11L).doesNotContain(12L);
    }
    @Test void khoaTheoThuTu() {
        var a = sp("K1", 1, 1); var b = sp("K2", 1, 1);
        var ds = tx.execute(x -> khoa.khoaTheoThuTu(List.of(b.getId(), a.getId())).stream().map(SanPham::getId).toList());
        assertThat(ds).containsExactly(a.getId(), b.getId());
    }
    @Test void boNhoDem() {
        danhMuc.ten("ao"); danhMuc.ten("ao");
        assertThat(danhMuc.soLanDoc()).isEqualTo(1);
        danhMuc.doiTen("ao"); danhMuc.ten("ao");
        assertThat(danhMuc.soLanDoc()).isEqualTo(2);
    }
    @Test void quyenDon() {
        var k = khachRepo.save(new KhachHang("Chủ")); var d = donRepo.save(new DonHang(k, 1));
        try {
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(k.getId().toString(), "", "ROLE_KHACH"));
            assertThat(huyDon.huy(d.getId())).startsWith("Đã hủy");
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("999999", "", "ROLE_KHACH"));
            assertThatThrownBy(() -> huyDon.huy(d.getId())).isInstanceOf(AccessDeniedException.class);
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("1", "", "ROLE_QUAN_TRI"));
            assertThat(huyDon.huy(d.getId())).startsWith("Đã hủy");
        } finally { SecurityContextHolder.clearContext(); }
    }
    @Test void thamSoHoa() {
        sp("' or '1'='1", 1, 1); sp("Khác", 1, 1);
        assertThat(MaThamSoHoa.timTheoTen(jdbc, "' or '1'='1")).hasSize(1);
        assertThat(jdbc.sql("select id from san_pham where ten = '" + "' or '1'='1" + "'").query(Long.class).list().size()).isGreaterThan(1);
    }
    @Test void doTruocCors() throws Exception {
        mvc.perform(options("/api/don-hang").header("Origin", "https://cuahang.example")
            .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://cuahang.example"))
            .andExpect(header().string("Access-Control-Allow-Methods", "GET,POST"))
            .andExpect(header().string("Access-Control-Allow-Headers", "authorization, content-type"))
            .andExpect(header().string("Access-Control-Max-Age", "3600"));
        mvc.perform(options("/api/don-hang").header("Origin", "https://khac.example").header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
    }
    @Test void huyDonDoAiViet() throws Exception {
        var k = khachRepo.save(new KhachHang("H"));
        var s = sp("H1", 1, 0); Long d = donCoHang(k, s, 2);
        huyLoi.huy(d);                                          // không cần là chủ đơn
        assertThat(tt(d)).isEqualTo("DA_HUY");
        var s2 = sp("H2", 1, 0); Long d2 = donCoHang(k, s2, 2);
        assertThatThrownBy(() -> huyDung.huy(d2, 999_999)).isInstanceOf(KhongTimThayException.class);
        assertThat(MaDongThoi.demThanhCong(20, () -> { huyDung.huy(d2, k.getId()); return true; })).isEqualTo(1);
        assertThat(ton(s2)).isEqualTo(2);
        assertThatThrownBy(() -> huyDung.huy(d2, k.getId())).isInstanceOf(DonKhongHuyDuoc.class);
        int hoanDu = 0;                                         // bản lỗi hoàn kho nhiều lần
        for (int v = 0; v < 10 && hoanDu == 0; v++) {
            var s3 = sp("H3" + v, 1, 0); Long d3 = donCoHang(k, s3, 2);
            MaDongThoi.demThanhCong(20, () -> { huyLoi.huy(d3); return true; });
            if (ton(s3) > 2) hoanDu++;
        }
        assertThat(hoanDu).isPositive();
    }
    @Test void cauLenhSql() throws Exception {
        for (String t : List.of("chi-muc-mot-phan", "khoa-chong-trung", "refresh-token", "cong-viec")) jdbc.sql(khoi(t + ".sql")).update();
        jdbc.sql("insert into refresh_token values ('\\x01', gen_random_uuid(), 7, now() + interval '1 day', null)").update();
        String dung = khoi("dung-refresh-token.sql");
        assertThat(jdbc.sql(dung).param("maBam", new byte[]{1}).query().listOfRows()).hasSize(1);
        assertThat(jdbc.sql(dung).param("maBam", new byte[]{1}).query().listOfRows()).isEmpty();
        var k = khachRepo.save(new KhachHang("T")); for (int i = 0; i < 30; i++) donRepo.save(new DonHang(k, i));
        var cuoi = jdbc.sql("select ngay_tao, id from don_hang where khach_hang_id=? order by ngay_tao desc, id desc limit 1 offset 4").param(k.getId()).query().singleRow();
        assertThat(jdbc.sql(khoi("phan-trang-khoa.sql")).param("khach", k.getId()).param("ngayCuoi", cuoi.get("ngay_tao")).param("idCuoi", cuoi.get("id")).query().listOfRows()).hasSize(21);
        for (int i = 0; i < 15; i++) jdbc.sql("insert into viec_can_lam(noi_dung) values ('v')").update();
        String lay = khoi("lay-viec.sql");
        tx.executeWithoutResult(x -> {
            var a = jdbc.sql(lay).query().listOfRows();
            var b = new ArrayList<Map<String, Object>>();
            var xong = new CountDownLatch(1);
            Thread.ofVirtual().start(() -> { tx.executeWithoutResult(y -> b.addAll(jdbc.sql(lay).query().listOfRows())); xong.countDown(); });
            try { xong.await(); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            assertThat(a).hasSize(10); assertThat(b).hasSize(5).doesNotContainAnyElementsOf(a);
        });
    }
}
