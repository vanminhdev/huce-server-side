import http from 'k6/http';
import { check } from 'k6';
export const options = {
  vus: Number(__ENV.VUS), duration: __ENV.THOI_GIAN,
  summaryTrendStats: ['med', 'p(95)'], discardResponseBodies: true,
};
const N = 100000, KIEU = __ENV.KIEU;
export default function () {
  let url = __ENV.URL;
  if (KIEU === 'deu') url += 1 + Math.floor(Math.random() * N);
  if (KIEU === 'tap-trung') url += Math.random() < 0.8 ? 1 + Math.floor(Math.random() * 100) : 1 + Math.floor(Math.random() * N);
  check(http.get(url, { tags: { name: 'x' }, timeout: '60s' }), { ok: (r) => r.status === 200 });
}
export function handleSummary(d) {
  const m = d.metrics;
  return { stdout: JSON.stringify({ moiGiay: m.http_reqs.values.rate, trungVi: m.http_req_duration.values.med,
    p95: m.http_req_duration.values['p(95)'], loi: m.http_req_failed.values.rate }) + '\n' };
}
