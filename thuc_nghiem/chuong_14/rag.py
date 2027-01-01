"""Chương 14: ảnh hưởng của độ dài đoạn tới tìm kiếm ngữ nghĩa, lưu vectơ bằng pgvector.
Cần Docker và Ollama. Chạy:
  ollama pull bge-m3
  python rag.py bge-m3                  đo tỷ lệ tìm đúng đoạn trong 5 kết quả đầu
  python rag.py bge-m3 qwen3:8b         thêm câu trả lời của mô hình, ghi ra tra_loi.csv để chấm tay
  python rag.py --gia                   chạy thử chương trình bằng vectơ đếm từ, kết quả không dùng làm số liệu"""
import csv, hashlib, json, math, os, pathlib, re, statistics, subprocess, sys, time, urllib.request
os.chdir(pathlib.Path(__file__).parent)
OLLAMA = os.environ.get('OLLAMA_HOST_URL', 'http://127.0.0.1:11434')
TEN = 'huce_ch14'
if len(sys.argv) < 2: sys.exit(__doc__)
MO_HINH, SINH = sys.argv[1], (sys.argv[2] if len(sys.argv) > 2 else None)

def goi(duong, than):
    yc = urllib.request.Request(OLLAMA + duong, json.dumps(than).encode(), {'Content-Type': 'application/json'})
    return json.load(urllib.request.urlopen(yc, timeout=1800))
def nhung(ds):
    if MO_HINH != '--gia': return goi('/api/embed', {'model': MO_HINH, 'input': ds})['embeddings']
    kq = []
    for d in ds:
        v = [0.0] * 256
        for t in re.findall(r'\w+', d.lower()): v[int(hashlib.md5(t.encode()).hexdigest(), 16) % 256] += 1
        n = math.sqrt(sum(x * x for x in v)) or 1
        kq.append([x / n for x in v])
    return kq
def sql(cau):
    r = subprocess.run(['docker', 'exec', '-i', TEN, 'psql', '-U', 'postgres', '-At', '-F', '\t', '-v', 'ON_ERROR_STOP=1'], input=cau, capture_output=True, text=True, encoding='utf-8')
    if r.returncode: sys.exit(r.stderr)
    return [d.split('\t') for d in r.stdout.splitlines()]
def chia(do_dai):
    """Ghép các câu liền nhau trong một mục đến khi đạt số từ tối đa; tiêu đề mục đặt ở đầu mỗi đoạn."""
    ds = []
    for muc in re.split(r'^# ', pathlib.Path('chinh_sach.md').read_text(encoding='utf-8'), flags=re.M)[1:]:
        tieu_de, than = muc.split('\n', 1)
        cau, gom = re.split(r'(?<=\.)\s+', than.strip()), []
        for c in cau:
            if gom and len(' '.join(gom + [c]).split()) > do_dai: ds.append(f'{tieu_de}: ' + ' '.join(gom)); gom = []
            gom.append(c)
        ds.append(f'{tieu_de}: ' + ' '.join(gom))
    return ds

hoi = [d.split('\t') for d in pathlib.Path('cau_hoi.tsv').read_text(encoding='utf-8').splitlines()]
co = [h for h in hoi if h[1]]
subprocess.run(['docker', 'rm', '-f', TEN], capture_output=True)
subprocess.run(['docker', 'run', '-d', '--name', TEN, '-e', 'POSTGRES_PASSWORD=x', 'pgvector/pgvector:pg18'], check=True, capture_output=True)
try:
    for _ in range(60):
        time.sleep(1)
        if subprocess.run(['docker', 'exec', TEN, 'pg_isready', '-h', '127.0.0.1', '-U', 'postgres'], capture_output=True).returncode == 0: break
    sql('create extension vector')
    print('KQ ch14 mô hình embedding:', MO_HINH, '| mô hình sinh:', SINH, '| ngày', time.strftime('%d/%m/%Y'))
    ghi = []
    for dai in (15, 40, 100):
        doan = chia(dai); v = nhung(doan)
        assert all(any(h[1] in d for d in doan) for h in co), [h for h in co if not any(h[1] in d for d in doan)]
        sql(f'drop table if exists doan; create table doan (id int, noi_dung text, vec vector({len(v[0])}));' +
            ''.join(f"insert into doan values ({i}, $q${d}$q$, '{x}');" for i, (d, x) in enumerate(zip(doan, v))))
        hang, tg = [], []
        for cau, dung in hoi:
            t = time.perf_counter()
            kq = sql(f"select id, noi_dung from doan order by vec <=> '{nhung([cau])[0]}' limit 5")
            tg.append(time.perf_counter() - t)
            if dung: hang.append(next((i + 1 for i, k in enumerate(kq) if dung in k[1]), 0))
            if SINH:
                nhac = ('Chỉ trả lời dựa trên các đoạn trong <tai_lieu>. Không có thông tin thì trả lời: "Tôi không tìm thấy thông tin này."\n<tai_lieu>\n'
                        + '\n'.join(f'[{k[0]}] {k[1]}' for k in kq) + f'\n</tai_lieu>\nCâu hỏi: {cau}')
                t = time.perf_counter()
                r = goi('/api/generate', {'model': SINH, 'prompt': nhac, 'stream': False, 'options': {'temperature': 0}})
                ghi.append([dai, cau, dung, r['response'].strip(), r.get('prompt_eval_count'), r.get('eval_count'), round(time.perf_counter() - t, 2), ''])
                with open('tam.jsonl', 'a', encoding='utf-8') as f: f.write(json.dumps(ghi[-1], ensure_ascii=False) + '\n')  # giữ kết quả nếu dừng giữa chừng
        n = len(co)
        print(f'KQ ch14 đoạn tối đa {dai} từ: {len(doan)} đoạn, đúng trong 1 kết quả đầu {sum(h == 1 for h in hang)}/{n}, trong 5 kết quả đầu {sum(h > 0 for h in hang)}/{n}, trung vị {statistics.median(tg) * 1000:.0f} ms mỗi câu')
    if SINH:
        with open('tra_loi.csv', 'w', newline='', encoding='utf-8-sig') as f:
            csv.writer(f).writerows([['do_dai_doan', 'cau_hoi', 'dap_an', 'tra_loi', 'token_vao', 'token_ra', 'giay', 'cham_dung_1_sai_0']] + ghi)
        print('Đã ghi tra_loi.csv, chấm tay cột cuối')
finally:
    subprocess.run(['docker', 'rm', '-f', TEN], capture_output=True)
