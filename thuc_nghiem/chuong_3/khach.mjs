// Chương 3: máy khách viết theo đặc tả, chạy với máy chủ giả hoặc máy chủ thật.
// 1) npx @stoplight/prism-cli@5.16.0 mock dac_ta.yaml      (Node.js 24 trở lên, cổng 4010)
// 2) node khach.mjs http://127.0.0.1:4010
// Với máy chủ thật, đặt thêm biến TOKEN và ID_DON, ID_SAN_PHAM.
const goc = process.argv[2] ?? 'http://127.0.0.1:4010';
const dau = { 'Content-Type': 'application/json', ...(process.env.TOKEN && { Authorization: `Bearer ${process.env.TOKEN}` }) };
const idDon = process.env.ID_DON ?? 1, sp = Number(process.env.ID_SAN_PHAM ?? 1);
const goi = [
  ['đọc đơn', 'GET', `/api/don-hang/${idDon}`],
  ['đọc đơn không tồn tại', 'GET', '/api/don-hang/99999999'],
  ['tạo đơn', 'POST', '/api/don-hang', { dongHang: [{ sanPhamId: sp, soLuong: 1 }] }],
  ['tạo đơn sai số lượng', 'POST', '/api/don-hang', { dongHang: [{ sanPhamId: sp, soLuong: 0 }] }],
];
for (const [ten, method, duong, than] of goi) {
  const r = await fetch(goc + duong, { method, headers: dau, body: than && JSON.stringify(than) });
  console.log('KQ ch3', ten, '|', r.status, r.headers.get('content-type'), '|', (await r.text()).slice(0, 160));
}
