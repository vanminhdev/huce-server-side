package vn.huce.phepdo;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
/** Chương 10: thời gian kiểm tra một mật khẩu theo tham số chi phí của bcrypt. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.SingleShotTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3)
@Measurement(iterations = 10)
@Fork(1)
public class BamMatKhau {
    @Param({"8", "10", "12", "14"}) int chiPhi;
    BCryptPasswordEncoder maHoa;
    String maBam;

    @Setup public void chuanBi() { maHoa = new BCryptPasswordEncoder(chiPhi); maBam = maHoa.encode("mat-khau-thu-nghiem"); }
    @Benchmark public boolean kiemTra() { return maHoa.matches("mat-khau-thu-nghiem", maBam); }
}
