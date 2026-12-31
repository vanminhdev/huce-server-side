SELECT id, ngay_tao, tong_tien
FROM don_hang
WHERE khach_hang_id = :khach
  AND (ngay_tao, id) < (:ngayCuoi, :idCuoi)
ORDER BY ngay_tao DESC, id DESC
LIMIT 21;
