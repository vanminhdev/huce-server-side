CREATE TABLE cong_viec (
    id           uuid PRIMARY KEY,
    chu_so_huu   bigint      NOT NULL,
    trang_thai   varchar(16) NOT NULL
        CHECK (trang_thai IN ('CHO', 'DANG_CHAY', 'XONG', 'LOI')),
    tien_do      int         NOT NULL DEFAULT 0,
    ket_qua      text,
    cap_nhat_luc timestamptz NOT NULL DEFAULT now()
);
