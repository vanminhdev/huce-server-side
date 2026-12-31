"""Chương 1: thời gian từng giai đoạn của một yêu cầu, kết nối mới và kết nối dùng lại.
Cần curl. Chạy: python ket_noi.py https://api.github.com/ http://localhost:8080/api/chao"""
import json, os, statistics, subprocess, sys
O = ['time_namelookup', 'time_connect', 'time_appconnect', 'time_starttransfer', 'time_total']
MAU = '{' + ','.join(f'"{o}":%{{{o}}}' for o in O) + '}\n'

def do(url):
    # hai địa chỉ trong một lệnh curl: yêu cầu thứ hai dùng lại kết nối của yêu cầu thứ nhất
    r = subprocess.run(['curl', '-sS', '-w', MAU, '-o', os.devnull, url, '-o', os.devnull, url], capture_output=True, text=True, encoding='utf-8', errors='replace')
    if r.returncode: sys.exit(r.stderr)
    return [json.loads(d[d.index('{"time_namelookup"'):]) for d in r.stdout.splitlines() if '{"time_namelookup"' in d]

for url in sys.argv[1:] or sys.exit(__doc__):
    lan = [do(url) for _ in range(10)]
    for i, ten in enumerate(('kết nối mới', 'dùng lại kết nối')):
        print('KQ ch1', url, '|', ten, '|', ', '.join(f"{o[5:]} {statistics.median(x[i][o] for x in lan) * 1000:.1f} ms" for o in O))
