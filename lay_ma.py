"""Trích các khối mã Java có dòng '% ma: Ten' trong chương sách thành tệp nguồn của dự án.
Chạy từ thư mục dự án: python3 lay_ma.py <thư mục Chuong>
Mã trong sách là bản gốc; các tệp do script tạo nằm ở gói cuahang, thư mục src/ma_sach/, không sửa tay."""
import glob, pathlib, re, shutil, sys

GOC = pathlib.Path(__file__).parent / 'src' / 'ma_sach'
IMPORT = '''package vn.huce.cuahang;
import static org.assertj.core.api.Assertions.*;
import com.nimbusds.jose.jwk.source.*;
import jakarta.persistence.*;
import jakarta.servlet.http.*;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.io.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.Path;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.cache.annotation.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.*;
import org.springframework.context.annotation.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.http.*;
import org.springframework.http.client.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.cors.*;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
'''
TEST = IMPORT + '''import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
'''
# khối là phần thân của một lớp @Configuration
CAU_HINH = {'Cors'}
# khối là một phương thức dùng trường repo của lớp bao quanh
CO_REPO = {'CungDoiTuong'}

def khoi(thu_muc):
    for tep in sorted(glob.glob(f'{thu_muc}/*.tex')):
        s = open(tep, encoding='utf-8').read().replace('\r\n', '\n')
        for m in re.finditer(r'% ma: (\S+)\n\\begin\{tcolorbox\}\[codebox\]\n'
                             r'\\begin\{minted\}\{(\w+)\}\n(.*?)\n\\end\{minted\}', s, re.S):
            yield pathlib.Path(tep).stem, m[1], m[2], m[3]

def main(thu_muc):
    shutil.rmtree(GOC, ignore_errors=True)
    for chuong, ten, ngon_ngu, ma in khoi(thu_muc):
        if ngon_ngu != 'java':
            p = GOC / 'khac' / f'{ten}.{ngon_ngu}'
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(ma + '\n', encoding='utf-8')
            continue
        kiem_thu = '@Test' in ma or '@ParameterizedTest' in ma
        cong_khai = re.search(r'^public (?:sealed |abstract |final )*(?:class|record|enum|interface) (\w+)', ma, re.M)
        la_lop = re.match(r'(@\w+(\(.*?\))?\s*)*(public |abstract |sealed |final )*(class|record|enum|interface|@interface) ', ma, re.S)
        than_phuong_thuc = re.search(r'^(static|public (?!class|record|enum|interface|sealed|abstract)|void|@Test|@Bean|@Transactional)', ma, re.M)
        ten_tep = 'Ma' + ten
        if la_lop and not re.search(r'^(static |void |@Test\nvoid|private static)', ma, re.M):
            than = ma
            ds = re.findall(r'^public (?:sealed |abstract |final )*(?:class|record|enum|interface) (\w+)', ma, re.M)
            if ds:
                ten_tep = ds[0]
                than = re.sub(r'^public ((?:sealed )?(?:class|record|enum|interface) (?!%s\b))' % ds[0], r'\1', ma, flags=re.M)
        else:
            than = ma.replace('public sealed interface', 'sealed interface').replace('\n', '\n    ')
            dau = ''
            if ten in CAU_HINH: dau = '@Configuration\n'
            if ten in CO_REPO:
                dau = '@Service\n'
                than = f'private final SanPhamRepository repo;\n    Ma{ten}(SanPhamRepository repo) {{ this.repo = repo; }}\n    ' + than
            than = f'{dau}class Ma{ten} {{\n    {than}\n}}'
        if kiem_thu:
            ten_tep += 'Test'
            than = re.sub(rf'^class Ma{ten} ', f'class Ma{ten}Test ', than, flags=re.M)
        p = GOC / ('test' if kiem_thu else 'main') / 'vn/huce/cuahang' / f'{ten_tep}.java'
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text((TEST if kiem_thu else IMPORT.replace('import static org.assertj.core.api.Assertions.*;\n', ''))
                     + f'// {chuong}\n{than}\n', encoding='utf-8')
main(sys.argv[1])
