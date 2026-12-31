package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import static vn.huce.cuahang.TrangThaiDon.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.*;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.json.JsonMapper;
/** Các đoạn mã trong sách không cần cơ sở dữ liệu. */
class MaSachTest {
    static final List<DongHang> DS = List.of(new DongHang("A", 2, 100), new DongHang("B", 1, 50));

    @Test void chuong2() throws Exception {
        assertThat(CHO_XU_LY.chuyenDuocSang(DA_THANH_TOAN)).isTrue();
        assertThat(DANG_GIAO.chuyenDuocSang(DA_HUY)).isFalse();
        assertThat(MaKetQuaThanhToan.moTa(new MaKetQuaThanhToan.KetQuaThanhToan.ThanhCong("X"))).isEqualTo("Đã thanh toán, mã X");
        assertThat(MaNgayViet.ngayBanHang(Instant.parse("2026-12-31T17:30:00Z"))).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(MaTimGiaThapNhat.moTaGia(DS)).isEqualTo("50 đồng");
        assertThat(MaTimGiaThapNhat.moTaGia(List.of())).isEqualTo("Chưa có sản phẩm");
        var tep = Files.writeString(Files.createTempFile("dem", ".txt"), "a\n\nb\n");
        assertThat(MaDemDong.demDong(tep)).isEqualTo(2);
        assertThat(MaLenh.chay(new MaLenh.XuLyKho(), "xuat")).isEqualTo("Đã xuất kho");
        assertThat(new KhongDuHangException(7, 3)).hasMessage("Sản phẩm 7 chỉ còn 3");
    }
    @Test void thuLai() {
        var lan = new AtomicInteger();
        assertThat(MaThuLai.<String>thuLai(3, () -> {
            if (lan.incrementAndGet() < 3) throw new CannotAcquireLockException("x");
            return "xong";
        })).isEqualTo("xong");
        assertThatThrownBy(() -> MaThuLai.thuLai(2, () -> { throw new CannotAcquireLockException("x"); }))
            .isInstanceOf(CannotAcquireLockException.class);
    }
    @Test void dangNhapVaToken() {
        var dv = new DangNhapService(new BCryptPasswordEncoder(4));
        dv.dangKy("a@x.vn", "mat-khau-1");
        assertThat(dv.dung("a@x.vn", "mat-khau-1")).isTrue();
        assertThat(dv.dung("a@x.vn", "sai")).isFalse();
        assertThat(dv.dung("khong@x.vn", "mat-khau-1")).isFalse();

        var khoa = new SecretKeySpec(CauHinh.KHOA, "HmacSHA256");
        var boMa = NimbusJwtEncoder.withSecretKey(khoa).algorithm(MacAlgorithm.HS256).build();
        var luc = Instant.now();
        var jwt = NimbusJwtDecoder.withSecretKey(khoa).build().decode(MaCapToken.capToken(boMa, 7, List.of("KHACH"), luc));
        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getAudience()).containsExactly("cua-hang-api");
        assertThat(jwt.getClaimAsStringList("vai_tro")).containsExactly("KHACH");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }
    @Test void xoTheTheoViDuTrongSach() {
        long s = 1_000_000_000L;
        var xo = new MaXoThe.XoThe(3, 1, 0);
        assertThat(List.of(xo.lay(0), xo.lay(0), xo.lay(0), xo.lay(0))).containsExactly(true, true, true, false);
        assertThat(List.of(xo.lay(2 * s), xo.lay(2 * s), xo.lay(2 * s))).containsExactly(true, true, false);
    }
    @Test void maQr() {
        var u = MaMaQr.anhQr("970415", "113366668888", 500_000, "DH1024");
        assertThat(u.toString()).isEqualTo("https://img.vietqr.io/image/970415-113366668888-compact2.svg?amount=500000&addInfo=DH1024");
        assertThat(MaMaQr.anhQr("a", "1", 1, "DH 1&amount=9").toString()).endsWith("addInfo=DH%201%26amount%3D9");
    }
    @Tag("cham") @Test void hetThoiGianCho() throws Exception {
        var may = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        may.createContext("/", x -> { try { Thread.sleep(3000); } catch (InterruptedException e) { } x.close(); });
        may.start();
        var khach = MaGoiNgoai.taoKhachThanhToan("http://127.0.0.1:" + may.getAddress().getPort());
        long t = System.nanoTime();
        assertThatThrownBy(() -> khach.get().uri("/").retrieve().body(String.class)).isInstanceOf(ResourceAccessException.class);
        assertThat((System.nanoTime() - t) / 1_000_000).isBetween(900L, 2500L);
        may.stop(0);
    }
    @Test void chuKyCoThoiDiem() throws Exception {
        byte[] than = "{\"a\":1}".getBytes(StandardCharsets.UTF_8);
        var luc = Instant.ofEpochSecond(1_800_000_000L);
        var mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("k".getBytes(), "HmacSHA256"));
        mac.update("1800000000.".getBytes());
        String ky = HexFormat.of().formatHex(mac.doFinal(than));
        assertThat(MaChuKyThoiDiem.hopLeVaMoi(than, "1800000000", ky, "k", luc.plusSeconds(300))).isTrue();
        assertThat(MaChuKyThoiDiem.hopLeVaMoi(than, "1800000000", ky, "k", luc.plusSeconds(301))).isFalse();
        assertThat(MaChuKyThoiDiem.hopLeVaMoi(than, "1800000100", ky, "k", luc.plusSeconds(100))).isFalse();
        assertThat(MaChuKyThoiDiem.hopLeVaMoi(than, "abc", ky, "k", luc)).isFalse();
    }
    @Test void chuong14() {
        var json = JsonMapper.builder().build();
        assertThat(PhanLoaiYeuCau.doc(json, "{\"loai\":\"DOI_TRA\",\"tomTat\":\"x\"}").loai()).isEqualTo("DOI_TRA");
        assertThat(PhanLoaiYeuCau.doc(json, "{\"loai\":\"XOA_HET\",\"tomTat\":\"x\"}").loai()).isEqualTo("KHAC");
        assertThat(PhanLoaiYeuCau.doc(json, "Tôi nghĩ là đổi trả").loai()).isEqualTo("KHAC");
        assertThat(PhanLoaiYeuCau.doc(json, "null").loai()).isEqualTo("KHAC");

        var goi = new LoiGoiCongCu("tim_san_pham", Map.of("tu_khoa", "áo"));
        MaVongLapCongCu.MoHinh gia = ht -> ht.size() == 1
            ? new MaVongLapCongCu.BuocTiep(null, goi) : new MaVongLapCongCu.BuocTiep("Có " + ht.getLast(), null);
        assertThat(MaVongLapCongCu.traLoi(gia, g -> "[1]", "Có áo không?", 5)).isEqualTo("Có Công cụ tim_san_pham: [1]");
        var dem = new AtomicInteger();
        MaVongLapCongCu.MoHinh mai = ht -> { dem.incrementAndGet(); return new MaVongLapCongCu.BuocTiep(null, goi); };
        assertThat(MaVongLapCongCu.traLoi(mai, g -> { throw new IllegalStateException("bí mật"); }, "?", 4)).contains("nhân viên");
        assertThat(dem.get()).isEqualTo(4);
    }
    @Tag("cham") @Test void chuong15() throws Exception {
        assertThat(MaDoVirtual.chay(Executors.newFixedThreadPool(50), 1000)).isBetween(1990L, 2600L);
        assertThat(MaDoVirtual.chay(Executors.newVirtualThreadPerTaskExecutor(), 1000)).isBetween(99L, 600L);
        var gh = new MaGioiHanGoi.GioiHan(3);
        var dang = new AtomicInteger(); var max = new AtomicInteger();
        try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 30; i++) ex.submit(() -> gh.goi(() -> {
                max.accumulateAndGet(dang.incrementAndGet(), Math::max); Thread.sleep(10); return dang.decrementAndGet(); }));
        }
        assertThat(max.get()).isEqualTo(3);
        var mot = new MaGioiHanGoi.GioiHan(1);
        mot.goi(() -> { assertThatThrownBy(() -> CompletableFuture.supplyAsync(() -> {
            try { return mot.goi(() -> 1); } catch (Exception e) { throw new CompletionException(e); } }).join())
            .hasCauseInstanceOf(TimeoutException.class); return 0; });
    }
    @Test void phuLuc() {
        assertThat(MaStackHeap.tinhTien(250_000, 2)).isEqualTo(500_000);
        assertThat(MaStackHeap.taoDong("SP07").soLuong()).isEqualTo(2);
    }
}
