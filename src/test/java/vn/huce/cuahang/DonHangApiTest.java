package vn.huce.cuahang;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;
// Chương 12, nguyên văn
@SpringBootTest(properties = {"DB_PASSWORD=x", "thanh-toan.khoa-webhook=x"})
@AutoConfigureMockMvc
@Testcontainers
class DonHangApiTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer db =
        new PostgreSQLContainer("postgres:18");

    @Autowired MockMvc mvc;
    @Autowired KhachHangRepository khachRepo;
    @Autowired DonHangRepository donRepo;

    @Test
    void khachKhongXemDuocDonCuaNguoiKhac() throws Exception {
        KhachHang chu = khachRepo.save(new KhachHang("Chủ đơn"));
        DonHang don = donRepo.save(new DonHang(chu, 50_000));
        String duongDan = "/api/don-hang/" + don.getId();

        mvc.perform(get(duongDan).with(jwt().jwt(
                t -> t.subject(chu.getId().toString()))))
           .andExpect(status().isOk());
        mvc.perform(get(duongDan).with(jwt().jwt(
                t -> t.subject("999999"))))
           .andExpect(status().isNotFound());
    }
}
