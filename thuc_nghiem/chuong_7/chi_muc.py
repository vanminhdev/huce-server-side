"""Chương 7: tác dụng của chỉ mục trên một triệu đơn hàng. Cần Docker. Chạy: python chi_muc.py"""
import re, statistics, subprocess, time

TEN = 'huce_ch7'
def sh(*a, vao=None, kt=True):
    return subprocess.run(a, input=vao, capture_output=True, text=True, encoding='utf-8', check=kt).stdout
def sql(cau):
    return sh('docker', 'exec', '-i', TEN, 'psql', '-U', 'postgres', '-At', '-v', 'ON_ERROR_STOP=1', vao=cau)
def do(ten, cau, lan=10):
    ms = []
    for _ in range(lan):
        kh = sql('EXPLAIN (ANALYZE, BUFFERS) ' + cau)
        ms.append(float(re.search(r'Execution Time: ([\d.]+)', kh)[1]))
    print(f'KQ ch7 {ten}: trung vi {statistics.median(ms):.3f} ms')
    print('\n'.join('   ' + d for d in kh.strip().split('\n')))

sh('docker', 'rm', '-f', TEN, kt=False)
sh('docker', 'run', '-d', '--name', TEN, '-e', 'POSTGRES_PASSWORD=x', 'postgres:18')
try:
    for _ in range(60):
        time.sleep(1)
        if subprocess.run(['docker', 'exec', TEN, 'pg_isready', '-h', '127.0.0.1', '-U', 'postgres'], capture_output=True).returncode == 0: break
    print('KQ ch7', sql('select version()').strip())
    sql("""CREATE TABLE don_hang (id bigint PRIMARY KEY, khach_hang_id bigint NOT NULL, tong_tien bigint NOT NULL, ngay_tao timestamptz NOT NULL);
        INSERT INTO don_hang SELECT g, 1 + g % 10000, g % 1000 * 1000, '2026-01-01'::timestamptz + g * interval '30 seconds' FROM generate_series(1, 1000000) g;
        VACUUM ANALYZE don_hang;""")
    q = 'SELECT id, ngay_tao, tong_tien FROM don_hang WHERE khach_hang_id = 77 ORDER BY ngay_tao DESC LIMIT 20'
    do('chua co chi muc', q)
    sql('CREATE INDEX ix_khach_ngay ON don_hang (khach_hang_id, ngay_tao DESC); ANALYZE don_hang;')
    do('co chi muc (khach_hang_id, ngay_tao)', q)
    sql('CREATE INDEX ix_ngay ON don_hang (ngay_tao DESC, id DESC); ANALYZE don_hang;')
    do('OFFSET 500000', 'SELECT id, ngay_tao FROM don_hang ORDER BY ngay_tao DESC, id DESC LIMIT 20 OFFSET 500000')
    moc = sql('SELECT ngay_tao, id FROM don_hang ORDER BY ngay_tao DESC, id DESC LIMIT 1 OFFSET 499999').strip().split('|')
    do('phan trang theo khoa', f"SELECT id, ngay_tao FROM don_hang WHERE (ngay_tao, id) < ('{moc[0]}', {moc[1]}) ORDER BY ngay_tao DESC, id DESC LIMIT 20")
finally:
    sh('docker', 'rm', '-f', TEN, kt=False)
