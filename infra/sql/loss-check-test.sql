-- 검사가 유실을 정말 찾는지 확인: 일부러 지우고, 검사하고, 되돌린다
\set snapshot `cat /tmp/last-seq.json`

BEGIN;

DELETE FROM sensor_event
WHERE run_id = (:'snapshot'::jsonb ->> 'runId')::uuid
  AND (   (equipment_id = 'EQ-0001' AND seq = 1)       -- 처음
       OR (equipment_id = 'EQ-0002' AND seq = 3)       -- 중간
       OR (equipment_id = 'EQ-0003' AND seq >= (:'snapshot'::jsonb -> 'lastSeqs' ->> 'EQ-0003')::bigint));   -- 끝

\i /tmp/loss-check.sql

ROLLBACK;   -- 지운 것을 모두 되돌림