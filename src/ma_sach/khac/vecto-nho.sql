CREATE TABLE chinh_sach (
    id        int PRIMARY KEY,
    noi_dung  text NOT NULL,
    vec       vector(2) NOT NULL
);
INSERT INTO chinh_sach VALUES
    (1, 'Đổi trả trong 7 ngày',     '[1,2]'),
    (2, 'Giao hàng trong 2 ngày',   '[2,1]'),
    (3, 'Bảo hành 12 tháng',        '[2,-1]');

SELECT id, round((1 - (vec <=> '[1,2]'))::numeric, 2) AS do_tuong_dong
FROM chinh_sach
ORDER BY vec <=> '[1,2]';
