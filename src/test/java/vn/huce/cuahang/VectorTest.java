package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
// Chương 14
@Testcontainers
class VectorTest {
    @Container static PostgreSQLContainer db = new PostgreSQLContainer(
        DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));
    @Test void truyVanRag() {
        var j = JdbcClient.create(new DriverManagerDataSource(db.getJdbcUrl(), db.getUsername(), db.getPassword()));
        j.sql("CREATE EXTENSION IF NOT EXISTS vector").update();
        j.sql("CREATE TABLE doan_tai_lieu (id bigint, noi_dung text, pham_vi text, embedding vector(2))").update();
        j.sql("INSERT INTO doan_tai_lieu VALUES (1,'a','cong-khai','[1,2]'),(2,'b','noi-bo','[2,1]'),(3,'c','cong-khai','[2,1]')").update();
        String q = """
            SELECT id, noi_dung,
                   1 - (embedding <=> CAST(:cau_hoi AS vector)) AS do_tuong_dong
            FROM doan_tai_lieu
            WHERE pham_vi = ANY(:pham_vi_duoc_xem)
            ORDER BY embedding <=> CAST(:cau_hoi AS vector)
            LIMIT 5;
            """;
        var kq = j.sql(q).param("cau_hoi", "[1,2]").param("pham_vi_duoc_xem", new String[]{"cong-khai"}).query().listOfRows();
        assertThat(kq).extracting(r -> r.get("id")).containsExactly(1L, 3L);
        assertThat((Double) kq.get(1).get("do_tuong_dong")).isCloseTo(0.8, within(1e-9));
        assertThatThrownBy(() -> j.sql(q).param("cau_hoi", "[1,2]").param("pham_vi_duoc_xem", List.of("cong-khai", "x")).query().listOfRows())
            .isInstanceOf(org.springframework.jdbc.BadSqlGrammarException.class);
    }
    @Test void caNhoTrongSach() throws Exception {
        var j = JdbcClient.create(new DriverManagerDataSource(db.getJdbcUrl(), db.getUsername(), db.getPassword()));
        j.sql("CREATE EXTENSION IF NOT EXISTS vector").update();
        var cau = java.nio.file.Files.readString(java.nio.file.Path.of("src/ma_sach/khac/vecto-nho.sql")).split(";");
        j.sql(cau[0]).update(); j.sql(cau[1]).update();
        var kq = j.sql(cau[2]).query().listOfRows();
        assertThat(kq).extracting(r -> r.get("do_tuong_dong").toString()).containsExactly("1.00", "0.80", "0.00");
        assertThat(kq).extracting(r -> r.get("id")).containsExactly(1, 2, 3);
    }
}
