UPDATE refresh_token
SET dung_luc = now()
WHERE ma_bam = :maBam AND dung_luc IS NULL AND het_han > now()
RETURNING chuoi_id, nguoi_dung_id;
