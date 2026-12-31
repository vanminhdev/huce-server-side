CREATE TABLE refresh_token (
    ma_bam        bytea PRIMARY KEY,
    chuoi_id      uuid        NOT NULL,
    nguoi_dung_id bigint      NOT NULL,
    het_han       timestamptz NOT NULL,
    dung_luc      timestamptz
);
CREATE INDEX ix_refresh_token_chuoi ON refresh_token (chuoi_id);
