import http from 'node:http';
const agent = new http.Agent({ keepAlive: true });

function tinh() {
  let dem = 0;
  for (let i = 2; i <= 100_000; i++) {
    let nt = true;
    for (let j = 2; j * j <= i; j++) if (i % j === 0) { nt = false; break; }
    if (nt) dem++;
  }
  return dem;
}
http.createServer((req, res) => {
  if (req.url === '/cho') {
    http.get({ host: 'localhost', port: 8080, path: '/cham', agent }, (r) => r.pipe(res))
      .on('error', () => { res.statusCode = 502; res.end(); });
  } else if (req.url === '/tinh') {
    res.end(String(tinh()));
  } else { res.statusCode = 404; res.end(); }
}).listen(process.env.PORT ?? 8083);
