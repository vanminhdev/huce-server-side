package vn.huce.cuahang;
import java.net.URI;
import java.util.*;
import org.springframework.core.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
// Chương 4, 5, 6, 11
@Service
class KhoService {
    private final SanPhamRepository repo;
    KhoService(SanPhamRepository repo) { this.repo = repo; }
    @Transactional public boolean truKho(Long id, int sl) { return repo.truKho(id, sl) == 1; }
}
@Service
class DonHangService {
    private final DonHangRepository donHangRepo;
    private final KhoService kho;

    public DonHangService(DonHangRepository donHangRepo, KhoService kho) {
        this.donHangRepo = donHangRepo;
        this.kho = kho;
    }
    @Transactional
    public DonHangResponse tao(TaoDonHangRequest yc) {
        for (var d : yc.dongHang())
            if (!kho.truKho(d.sanPhamId(), d.soLuong())) throw new HetHangException();
        return new DonHangResponse(1L, "CHO_XU_LY", 0);
    }
    @PreAuthorize("hasRole('QUAN_TRI')")
    public void khoaTaiKhoan(Long id) { /* ... */ }

    @Transactional(readOnly = true)
    public DonHangResponse chiTiet(Long donId, Long nguoiDungId) {
        return donHangRepo.findByIdAndKhachHangId(donId, nguoiDungId)
            .map(DonHangResponse::tu)
            .orElseThrow(() -> new KhongTimThayException("Không có đơn " + donId));
    }
}
@Service
class SanPhamService {
    private final SanPhamRepository repo;
    SanPhamService(SanPhamRepository repo) { this.repo = repo; }
    public List<Long> tim(String tuKhoa, int toiDa) {
        return repo.findByTenContainingIgnoreCase(tuKhoa).stream().limit(toiDa).map(SanPham::getId).toList();
    }
    @Transactional
    public void doiGia(Long id, long giaMoi) {
        SanPham sp = repo.findById(id)
            .orElseThrow(() -> new KhongTimThayException("Không có sản phẩm " + id));
        sp.doiGia(giaMoi);
    }
    public void doiGiaNgoaiGiaoDich(Long id, long giaMoi) { repo.findById(id).orElseThrow().doiGia(giaMoi); }
    public void goiQuaThis(Long id, long giaMoi) { this.doiGia(id, giaMoi); }
    @Transactional public void loiKhongKiemTra(Long id) { doiGia(id, 1); throw new IllegalStateException(); }
    @Transactional public void loiCoKiemTra(Long id) throws Exception { doiGia(id, 1); throw new Exception(); }
}
@RestController
@RequestMapping("/api/don-hang")
class DonHangController {
    private final DonHangService service;
    DonHangController(DonHangService service) { this.service = service; }

    @PostMapping
    ResponseEntity<DonHangResponse> tao(@Valid @RequestBody TaoDonHangRequest yc) {
        DonHangResponse kq = service.tao(yc);
        return ResponseEntity
            .created(URI.create("/api/don-hang/" + kq.id()))
            .body(kq);
    }
    @GetMapping("/{id}")
    DonHangResponse mot(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.chiTiet(id, Long.valueOf(jwt.getSubject()));
    }
    @PostMapping("/khoa/{id}") void khoa(@PathVariable Long id) { service.khoaTaiKhoan(id); }
}
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class XuLyLoi {
    @ExceptionHandler(KhongTimThayException.class)
    ProblemDetail khongTimThay(KhongTimThayException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                                                e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail saiDuLieu(MethodArgumentNotValidException e) {
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        p.setTitle("Dữ liệu không hợp lệ");
        p.setProperty("loi", e.getFieldErrors().stream()
            .map(f -> Map.of("truong", f.getField(),
                             "thongBao", String.valueOf(f.getDefaultMessage())))
            .toList());
        return p;
    }
}
// Chương 14
@Service
class CongCu {
    private final DonHangService donHangService;
    private final SanPhamService sanPhamService;
    CongCu(DonHangService d, SanPhamService s) { donHangService = d; sanPhamService = s; }
    private String json(Object o) { return new tools.jackson.databind.ObjectMapper().writeValueAsString(o); }

    String thucThi(LoiGoiCongCu goi, Long nguoiDungId) {
        return switch (goi.ten()) {
            case "tra_cuu_don_hang" -> json(
                donHangService.chiTiet(goi.so("don_id"), nguoiDungId));
            case "tim_san_pham" -> json(
                sanPhamService.tim(goi.chuoi("tu_khoa"), 5));
            default -> "{\"loi\":\"Công cụ không tồn tại\"}";
        };
    }
}
