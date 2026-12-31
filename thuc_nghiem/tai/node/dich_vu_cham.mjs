// Dịch vụ ngoài giả: trả lời sau đúng 500 ms.
import http from 'node:http';
http.createServer((req, res) => setTimeout(() => res.end('ok'), 500)).listen(8080);
