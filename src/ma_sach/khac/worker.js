import http from 'node:http';
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads';

function demSoNguyenTo(n) {
  let dem = 0;
  for (let i = 2; i <= n; i++) {
    let laNguyenTo = true;
    for (let j = 2; j * j <= i; j++) {
      if (i % j === 0) { laNguyenTo = false; break; }
    }
    if (laNguyenTo) dem++;
  }
  return dem;
}

if (isMainThread) {
  http.createServer((req, res) => {
    if (req.url === '/nang') {
      const w = new Worker(new URL(import.meta.url), { workerData: 3_000_000 });
      w.once('message', (kq) => res.end(String(kq)));
      w.once('error', () => { res.statusCode = 500; res.end(); });
    } else {
      res.end('ok');
    }
  }).listen(process.env.PORT ?? 3000);
} else {
  parentPort.postMessage(demSoNguyenTo(workerData));
}
