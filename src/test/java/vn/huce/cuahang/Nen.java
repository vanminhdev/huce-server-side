package vn.huce.cuahang;
import org.springframework.boot.test.context.*;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
@TestConfiguration(proxyBeanMethods = false)
class Nen {
    @Bean @ServiceConnection PostgreSQLContainer db() { return new PostgreSQLContainer("postgres:18"); }
}
