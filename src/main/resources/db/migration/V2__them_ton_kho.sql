ALTER TABLE san_pham ADD COLUMN ton_kho integer NOT NULL DEFAULT 0;
ALTER TABLE san_pham ADD CONSTRAINT ck_san_pham_ton_kho CHECK (ton_kho >= 0);
