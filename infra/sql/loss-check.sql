-- 유실 검사: 있어야 할 번호 - DB에 있는 번호 = 빠진 번호
-- 마지막 번호는 "만든" 번호다. 아직 안 보냈거나(지연 모드) 안 읽은(LAG) 이벤트도 유실로 나오므로 기다렸다가 검사한다

-- 시뮬레이터가 알려 준 번호를 읽어 snapshot에 담는다
\set snapshot `cat /tmp/last-seq.json`

-- 1. 지금 켜져 있는 실행: 처음, 중간, 끝을 모두 찾는다
WITH expected AS (      -- 있어야 할 번호: 설비마다 1번부터 마지막 번호까지
    SELECT device.key AS equipment_id, n AS seq
    FROM jsonb_each_text(:'snapshot'::jsonb -> 'lastSeqs') AS device
    CROSS JOIN generate_series(1, device.value::bigint) AS n
),
actual AS (             -- DB에 있는 번호: 이번 실행만
    SELECT equipment_id, seq
    FROM sensor_event
    WHERE run_id = (:'snapshot'::jsonb ->> 'runId')::uuid
)
SELECT e.equipment_id, e.seq AS missing_seq
FROM expected e
LEFT JOIN actual a ON a.equipment_id = e.equipment_id AND a.seq = e.seq   -- 같은 설비의 같은 번호끼리 짝짓기
WHERE a.seq IS NULL                                                       -- 짝이 없는 것 = 유실
ORDER BY e.equipment_id, e.seq;

-- 2. 모든 실행: 처음과 중간만 찾는다 (끝에서 빠진 것은 DB만으로는 알 수 없다)
WITH per_equipment AS (
    SELECT run_id, equipment_id, count(*) AS saved, max(seq) AS last_seq
    FROM sensor_event
    WHERE run_id IS NOT NULL
    GROUP BY run_id, equipment_id
)
SELECT run_id, sum(saved) AS saved,
       sum(last_seq - saved) AS missing
FROM per_equipment
GROUP BY run_id;