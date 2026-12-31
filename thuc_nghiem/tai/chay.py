"""Thực nghiệm đo tải của Chương 9 và Chương 15.
Cần: JDK 25, Maven, .NET SDK 10, Node.js, k6, Docker (Chương 9).
Chạy: python chay.py 9        bộ nhớ đệm
      python chay.py 15       so sánh ba nền tảng
Biến môi trường: THOI_GIAN (mặc định 20s cho mỗi ô), VUS (mặc định 50,200,500,1000)."""
import json, os, pathlib, platform, shutil, subprocess, sys, time, urllib.request
os.chdir(pathlib.Path(__file__).parent)
T = os.environ.get('THOI_GIAN', '20s')
VUS = [int(x) for x in os.environ.get('VUS', '50,200,500,1000').split(',')]
# Java trên Windows trả về tên cũ Asia/Saigon cho múi giờ Việt Nam; image postgres:18 không nhận tên này
MUI_GIO = '-Duser.timezone=Asia/Ho_Chi_Minh'
MVN = shutil.which('mvn') or sys.exit('Không thấy mvn')
K6 = shutil.which('k6.exe' if os.name == 'nt' else 'k6') or sys.exit('Không thấy k6')

def nen(cong, *lenh, **moi):
    p = subprocess.Popen(lenh, env={**os.environ, 'PORT': str(cong), **moi}, stdout=subprocess.DEVNULL)
    for _ in range(120):
        try: urllib.request.urlopen(f'http://localhost:{cong}/khong-co', timeout=1)
        except urllib.error.HTTPError: return p
        except OSError: time.sleep(0.5)
        else: return p
    p.kill(); sys.exit(f'Không khởi động được {lenh}')
def bo_nho(pid):
    try:
        import psutil
        return f'{psutil.Process(pid).memory_info().rss / 2**20:.0f} MB'
    except Exception: return 'cần cài psutil'
def k6(url, vus, kieu='', t=None):
    r = subprocess.run([K6, 'run', '--quiet', '--no-usage-report', '-e', f'URL={url}', '-e', f'VUS={vus}', '-e', f'THOI_GIAN={t or T}', '-e', f'KIEU={kieu}', 'k6.js'],
                       capture_output=True, text=True, encoding='utf-8')
    dong = [x for x in r.stdout.splitlines() if x.startswith('{')]
    if not dong: sys.exit(r.stderr)
    return json.loads(dong[-1])
def in_kq(ten, k, them=''):
    print(f"KQ {ten}: {k['moiGiay']:.0f} yêu cầu/giây, trung vị {k['trungVi']:.1f} ms, p95 {k['p95']:.1f} ms, lỗi {k['loi']*100:.2f}% {k['maLoi'] or ''} {them}", flush=True)

def moi_truong():
    print('KQ môi trường:', platform.platform(), '|', os.cpu_count(), 'nhân logic')
    for c in (['java', '-version'], ['dotnet', '--version'], ['node', '--version'], [K6, 'version']):
        try:
            r = subprocess.run(c, capture_output=True, text=True)
            print('KQ  ', [x for x in (r.stdout + r.stderr).splitlines() if 'Picked up' not in x][0])
        except OSError: print('KQ   thiếu', c[0])

def chuong_15():
    subprocess.run(['dotnet', 'publish', '-c', 'Release', '-o', 'dotnet/out', 'dotnet/tai.csproj', '-v', 'q'], check=True)
    cham = nen(8080, 'node', 'node/dich_vu_cham.mjs')
    jar = ['java', MUI_GIO, '-jar', 'spring/target/tai.jar']
    may = {'Spring Boot, luồng thường': (8081, jar, {}),
           'Spring Boot, virtual thread': (8081, jar + ['--spring.threads.virtual.enabled=true'], {}),
           'ASP.NET Core': (8082, ['dotnet', 'dotnet/out/tai.dll'], {}),
           'Node.js': (8083, ['node', 'node/may_chu.mjs'], {})}
    try:
        for ten, (cong, lenh, moi) in may.items():
            p = nen(cong, *lenh, **moi)
            try:
                k6(f'http://localhost:{cong}/cho', 50, t='5s')      # làm nóng
                for v in VUS: in_kq(f'ch15 chờ | {ten} | {v} người dùng', k6(f'http://localhost:{cong}/cho', v), bo_nho(p.pid))
                k6(f'http://localhost:{cong}/tinh', 8, t='5s')
                in_kq(f'ch15 tính | {ten} | 50 người dùng', k6(f'http://localhost:{cong}/tinh', 50), bo_nho(p.pid))
            finally: p.kill(); p.wait()
    finally: cham.kill()

def chuong_9():
    dk = lambda *a, **k: subprocess.run(['docker', *a], check=k.get('kt', True), capture_output=True, text=True, input=k.get('vao'))
    ten = ('huce_pg', 'huce_redis')
    dk('rm', '-f', *ten, kt=False)
    dk('run', '-d', '--name', ten[0], '-e', 'POSTGRES_PASSWORD=x', '-p', '55432:5432', 'postgres:18')
    dk('run', '-d', '--name', ten[1], '-p', '56379:6379', 'redis:8')
    p = None
    try:
        for _ in range(60):
            time.sleep(1)
            if dk('exec', ten[0], 'pg_isready', '-h', '127.0.0.1', '-U', 'postgres', kt=False).returncode == 0: break
        dk('exec', '-i', ten[0], 'psql', '-U', 'postgres', '-v', 'ON_ERROR_STOP=1', vao="""
            create table san_pham (id bigint primary key, ten text not null, don_gia bigint not null);
            create table danh_gia (san_pham_id bigint not null, diem int not null);
            insert into san_pham select g, 'Sản phẩm ' || g, g * 100 from generate_series(1, 100000) g;
            insert into danh_gia select 1 + g % 100000, 1 + g % 5 from generate_series(1, 5000000) g;
            create index on danh_gia (san_pham_id); vacuum analyze;""")
        p = nen(8081, 'java', MUI_GIO, '-jar', 'spring/target/tai.jar')
        goc = 'http://localhost:8081'
        k6(goc + '/san-pham/', 50, 'deu', '5s'); k6(goc + '/san-pham-dem/', 50, 'deu', '5s')
        for kieu in ('deu', 'tap-trung'):
            in_kq(f'ch9 không đệm | truy cập {kieu}', k6(goc + '/san-pham/', 50, kieu))
            dk('exec', ten[1], 'redis-cli', 'FLUSHALL')
            urllib.request.urlopen(urllib.request.Request(goc + '/dat-lai', method='POST'))
            k = k6(goc + '/san-pham-dem/', 50, kieu)
            d = json.load(urllib.request.urlopen(urllib.request.Request(goc + '/dat-lai', method='POST')))
            in_kq(f'ch9 có đệm | truy cập {kieu}', k, f"| tỷ lệ trúng {d['trung'] / d['tong'] * 100:.1f}%")
    finally:
        if p: p.kill(); p.wait()
        dk('rm', '-f', *ten, kt=False)

if len(sys.argv) != 2 or sys.argv[1] not in ('9', '15'): sys.exit(__doc__)
subprocess.run([MVN, '-q', '-B', '-f', 'spring/pom.xml', 'package', *os.environ.get('MVN_THEM', '').split()], check=True)
moi_truong()
{'9': chuong_9, '15': chuong_15}[sys.argv[1]]()
