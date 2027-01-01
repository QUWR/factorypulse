# 진행 상황

마지막 업데이트: 2027-01-01

## 주차 계획

| 주차 | 목표 | 상태 |
| --- | --- | --- |
| 0주 | 개발 환경, 멀티모듈 뼈대, 문서 뼈대 | ✅ 완료 |
| 1주 | 수집 기반: simulator → Kafka → ingest → TimescaleDB | ✅ 완료 (12/26) |
| 2주 | 멱등 저장(ON CONFLICT), DLT, detector, Prometheus·Grafana, Testcontainers | 🔄 진행 중 |
| 3주 | 장애·부하 실험, 배치 insert, 복제 3 | 예정 |
| 4~5주 | planner(Outbox), batch(야간 검사·집계) | 예정 |
| 6주 | kind + Strimzi로 K8s 배포 | 예정 |

## 1주 차 일차별

| 일차 | 할 일 | 상태 |
| --- | --- | --- |
| 1 | Compose 기동, Kafka CLI 실습 (키 파티셔닝, 컨슈머 그룹, LAG) | ✅ 12/9 |
| 2 | common 이벤트 양식(`SensorEvent`, `EquipmentStatus`, `EventJson`, `InvalidEventException`) + 시뮬레이터 기본 | ✅ common 12/22, 시뮬레이터 12/23 |
| 3 | Flyway `V1__sensor_event.sql`, ingest 컨슈머 v0 (`JdbcTemplate`로 한 건씩 INSERT) | ✅ 12/25 |
| 4 | 끝까지 흐르는지 확인, ingest 2대로 리밸런싱 관찰 | ✅ 12/25 (73,800건 일치, 한 대 강제 종료 시 유실 0건, 최대 지연 48.6초) |
| 5 | 시뮬레이터 장애 모드(중복·지연), `docker stats` 메모리 실측 | ✅ 12/26 (중복 1%에 평균 지연 약 3.9초, 전체 메모리 약 1.1GB) |
| 6 | 밀린 일, 기록 정리 | ✅ 12/26 |

## 현재 코드 상태

- `common`: 이벤트 양식과 JSON 변환 완료, 필수 값이 빠지거나 null이면 `InvalidEventException`. `SensorEvent`에는 시뮬레이터를 켤 때마다 바뀌는 실행 번호 `runId`가 있다(필수). `EventJsonTest` 7개 통과
- `simulator`: 설비 1,000대 이벤트를 1초마다 100대씩 전송 (PR #2). 장애 모드 `fp.sim.faults`(중복·지연)는 기본 꺼짐, 실행할 때 `--args`로 켠다 (PR #4). 정지와 과열은 `fp.sim.anomalies`로 만든다(각각 0.01% 확률로 시작, 정지 30번·과열 6번 이어짐). 만든 수는 `fp.sim.anomaly`로 센다. `GET /sim/last-seq`는 이번 실행의 `runId`와 설비별 마지막 번호를 알려 준다. 테스트 11개 통과
- `ingest`: `sensor-events`를 읽어 `sensor_event` 하이퍼테이블에 한 건씩 저장. 중복은 `ON CONFLICT DO NOTHING`으로 건너뛰고 `fp.ingest.received`, `fp.ingest.duplicate`로 센다. 저장 SQL은 `SensorEventRepositoryTest`가 Testcontainers로 띄운 TimescaleDB에서 검사한다. 실패한 이벤트는 `sensor-events-dlt`로 보낸다(깨진 JSON·빠진 값은 바로, 다른 오류는 0.5초 간격으로 3번 더 시도한 뒤). DLT는 `SensorEventDltListener`가 읽어 `failed_event`에 저장한다(잘못된 이벤트는 `DISCARDED`, 나머지는 `NEW`). `POST /admin/dlt/replay`가 `NEW`를 `sensor-events`로 다시 보내고 `REPLAYED`로 바꾼다. 테스트 13개 통과
- `detector` (8083): `sensor-events`를 `detector` 그룹으로 읽어 설비별 상태를 메모리에 두고 판단한다. `RUNNING`에서 `STOPPED`로 바뀌면 `EQUIPMENT_STOPPED`, 온도 이상(90도 초과 또는 최근 30개 평균에서 3 표준편차 밖)이 3번 연속이면 `TEMP_ANOMALY`를 `alarms`로 보낸다(같은 설비는 5분 동안 한 번). 늦은 이벤트는 `eventTime`으로 판단해 건수만 센다. 지표는 `fp.detector.alarm`, `fp.detector.late`. 테스트 11개 통과
- `infra/compose/docker-compose.yml`: Kafka 4.4.0, TimescaleDB 2.32.2, kafka-exporter 1.12.0(9308), Prometheus 3.17.0(9090), Grafana 13.4.1(3000). 컨테이너끼리는 `kafka:29092`로 접속한다. 토픽 자동 생성은 껐다
- 모니터링: 앱 3개가 `/actuator/prometheus`로 지표를 내놓고 Prometheus가 5초마다 모은다. 저장까지 걸린 시간은 `fp.ingest.e2e.latency`로 잰다. 대시보드는 `infra/grafana/provisioning/dashboards/factorypulse.json`에 있고 Grafana가 켜질 때 자동으로 불러온다 (http://localhost:3000/d/factorypulse)

## 2주 차 진행

| 할 일 | 상태 |
| --- | --- |
| 멱등 저장과 중복 건수 집계 | ✅ 12/27 |
| 저장소 테스트 (Testcontainers) | ✅ 12/28 |
| 에러 처리, DLT 토픽 | ✅ 12/28 |
| DLT 저장(`failed_event`), 재처리 API | ✅ 12/28 |
| 시뮬레이터가 정지·과열 만들기 | ✅ 12/29 |
| detector, alarms | ✅ 12/31 |
| Prometheus·Grafana | ✅ 12/31 |
| 유실 검사 SQL (`runId`, `GET /sim/last-seq`) | ✅ 1/1 |

중복 1%를 섞고 약 2분 측정한 결과 (각 1회)

| | 개선 전 (12/26) | 개선 후 (12/27) |
| --- | --- | --- |
| 평균 지연 | 3.85초 | 0.17초 |
| p99 지연 | 28.81초 | 0.43초 |
| 최대 지연 | 35.26초 | 1.10초 |

DB를 껐을 때 (12/28, 이벤트 1건씩, 각 1회)

| DB가 꺼진 시간 | 결과 |
| --- | --- |
| 잠깐 (이벤트가 약 17.5초 기다림) | 재시도 없이 저장됨 |
| 2분 이상 | 약 2분 2초 뒤 DLT로 이동. 시도마다 HikariCP 연결 대기 30초 × 4번 + 쉬는 시간 0.5초 × 3번 |

DLT로 간 정상 이벤트를 재처리하면 저장되고, 이미 저장된 이벤트를 다시 보내도 행은 늘지 않고 `fp.ingest.duplicate`만 1 늘었다 (12/28, 1건).

이상 감지 확인 (12/31, 정지·과열 확률 0.05%, 약 7분, 1회)

| | 시뮬레이터가 만든 수 | 알람 수 | DB에서 센 수 |
| --- | --- | --- | --- |
| 정지 | 18 | 18 | 18 |
| 과열 | 9 | 9 | 9 |

대시보드 확인: ingest를 약 3분 30초 껐다 켬 (12/31, 초당 100건, 1회, 그래프에서 읽은 값)

| | 평소 | ingest를 껐을 때 | 다시 켠 뒤 |
| --- | --- | --- | --- |
| 켜진 앱 | 3 | 2 | 3 |
| 받는 양 | 초당 100건 | 0 | 밀린 것을 읽는 동안 최고 약 410건(1분 평균), 이후 100건 |
| 밀린 수 (ingest) | 0~100 | 최대 약 21,000 | 약 1분 만에 0 근처 |
| 밀린 수 (detector) | 0~75 | 0 근처 | 0 근처 |
| p99 지연 | 약 0.35~0.44초 | 값 없음 | 30초 이상, 이후 약 0.35초 |

유실 검사 (`infra/sql/loss-check.sql`, 1/1)

있어야 할 번호(1번부터 시뮬레이터가 알려 준 마지막 번호까지)에서 DB에 있는 번호를 뺀다. `V3` 전에 저장된 행은 `run_id`가 NULL이라 검사하지 않는다.

| | 찾은 유실 |
| --- | --- |
| 평소 (초당 100건, 1회) | 0건 |
| 처음, 중간, 끝을 하나씩 지움 (`loss-check-test.sql`, 끝나면 되돌림) | 3건 모두 찾음 |

- 시뮬레이터가 꺼진 실행은 처음과 중간에서 빠진 것만 찾는다. 끝에서 빠진 것은 DB만으로는 알 수 없다.
- 번호를 받은 뒤 ingest의 LAG이 0이 되고 나서 검사한다. 아직 읽지 않은 이벤트도 유실로 나오기 때문이다. 지연 모드에서는 `delay-seconds`보다 길게 기다린 뒤 LAG을 본다. 늦게 보낼 이벤트는 아직 Kafka에도 없어서 LAG에 나타나지 않는다.
- `runId`는 필수라서 없는 이벤트는 DLT로 가고 `DISCARDED`가 된다. 그래서 바꾸기 전에 이전 코드로 남은 이벤트를 모두 읽었다(ingest와 detector의 LAG 0, 재처리할 `NEW` 0건 확인). 이벤트 양식에 필수 값을 추가할 때는 이 순서를 지킨다.
- ingest를 두 번 껐던 12/31의 이벤트는 총수로 비교했다. Kafka에 있던 136,900건이 모두 DB에 있었다.

## 다음 작업

1. 2주 차 ADR 정리
2. 3주 차 장애·부하 실험
