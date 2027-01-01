-- 시뮬레이터를 켤 때마다 바뀌는 실행 번호. V3 전에 저장된 행은 어느 실행인지 몰라 NULL로 둔다
ALTER TABLE sensor_event ADD COLUMN run_id uuid;
