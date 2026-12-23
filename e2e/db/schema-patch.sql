-- globalgates_full_ddl.sql 에 빠져 있지만 현재 앱 코드가 쓰는 변경.
-- 기존 마이그레이션 파일은 없는 컬럼을 drop 하다 멈춰서 필요한 것만 옮겼다.
-- full_ddl 을 최신으로 고치면 이 파일은 지운다.
ALTER TABLE tbl_subscription ADD COLUMN IF NOT EXISTS billing_key varchar(255);
ALTER TABLE tbl_subscription ADD COLUMN IF NOT EXISTS amount bigint;
ALTER TYPE oauth_provider ADD VALUE IF NOT EXISTS 'google';
