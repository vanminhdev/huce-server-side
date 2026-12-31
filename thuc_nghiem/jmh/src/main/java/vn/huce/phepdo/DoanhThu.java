package vn.huce.phepdo;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.openjdk.jmh.annotations.*;
/** Chương 2: doanh thu theo sản phẩm bằng vòng lặp, stream và parallelStream. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 10, time = 1)
@Fork(1)
public class DoanhThu {
    public record DongHang(String maSanPham, int soLuong, long donGia) {
        public long thanhTien() { return soLuong * donGia; }
    }
    List<DongHang> ds;

    @Setup public void taoDuLieu() {
        var r = new Random(1);
        ds = new ArrayList<>(1_000_000);
        for (int i = 0; i < 1_000_000; i++) ds.add(new DongHang("SP" + r.nextInt(1000), 1 + r.nextInt(5), 1000 * (1 + r.nextInt(500))));
    }
    @Benchmark public Map<String, Long> vongLap() {
        var kq = new HashMap<String, Long>();
        for (DongHang d : ds) kq.merge(d.maSanPham(), d.thanhTien(), Long::sum);
        return kq;
    }
    @Benchmark public Map<String, Long> stream() {
        return ds.stream().collect(Collectors.groupingBy(DongHang::maSanPham, Collectors.summingLong(DongHang::thanhTien)));
    }
    @Benchmark public Map<String, Long> parallelStream() {
        return ds.parallelStream().collect(Collectors.groupingBy(DongHang::maSanPham, Collectors.summingLong(DongHang::thanhTien)));
    }
}
