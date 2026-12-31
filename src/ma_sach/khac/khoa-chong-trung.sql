CREATE TABLE khoa_yeu_cau (
    nguoi_dung_id bigint NOT NULL,
    khoa          uuid   NOT NULL,
    don_hang_id   bigint,
    tao_luc       timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (nguoi_dung_id, khoa)
);
