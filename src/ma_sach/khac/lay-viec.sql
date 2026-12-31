SELECT id, noi_dung
FROM viec_can_lam
WHERE trang_thai = 'CHO'
ORDER BY id
LIMIT 10
FOR UPDATE SKIP LOCKED;
