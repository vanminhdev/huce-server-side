import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
// mã lỗi của k6: 1050 hết thời gian chờ, 1211 kết nối quá lâu, 1212 bị từ chối kết nối, 1220 kết nối bị ngắt, 14xx và 15xx là mã HTTP
const MA = [1000, 1050, 1200, 1210, 1211, 1212, 1220, 1500, 1502, 1503, 'khac'];
const dem = Object.fromEntries(MA.map((m) => [m, new Counter(`ma_${m}`)]));
export const options = {
  vus: Number(__ENV.VUS), duration: __ENV.THOI_GIAN,
  summaryTrendStats: ['med', 'p(95)'], discardResponseBodies: true,
};
const N = 100000, KIEU = __ENV.KIEU;
export default function () {
  let url = __ENV.URL;
  if (KIEU === 'deu') url += 1 + Math.floor(Math.random() * N);
  if (KIEU === 'tap-trung') url += Math.random() < 0.8 ? 1 + Math.floor(Math.random() * 100) : 1 + Math.floor(Math.random() * N);
  const r = http.get(url, { tags: { name: 'x' }, timeout: '60s' });
  if (r.error_code) {
    (dem[r.error_code] || dem.khac).add(1);
    if (!dem[r.error_code]) console.error(r.error_code, r.error);
  }
  check(r, { ok: (r) => r.status === 200 });
}
export function handleSummary(d) {
  const m = d.metrics;
  return { stdout: JSON.stringify({ moiGiay: m.http_reqs.values.rate, trungVi: m.http_req_duration.values.med,
    p95: m.http_req_duration.values['p(95)'], loi: m.http_req_failed.values.rate,
    maLoi: Object.fromEntries(MA.filter((x) => m[`ma_${x}`]).map((x) => [x, m[`ma_${x}`].values.count])) }) + '\n' };
}
