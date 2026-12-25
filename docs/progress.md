# 진행 상황

마지막 업데이트: 2026-12-25

## 주차 계획

| 주차 | 목표 | 상태 |
| --- | --- | --- |
| 0주 | 개발 환경, 멀티모듈 뼈대, 문서 뼈대 | ✅ 완료 |
| 1주 | 수집 기반: simulator → Kafka → ingest → TimescaleDB | 🔄 진행 중 |
| 2주 | 멱등 저장(ON CONFLICT), DLT, detector, Prometheus·Grafana, Testcontainers | 예정 |
| 3주 | 장애·부하 실험, 배치 insert, 복제 3 | 예정 |
| 4~5주 | planner(Outbox), batch(야간 검사·집계) | 예정 |
| 6주 | kind + Strimzi로 K8s 배포 | 예정 |

## 1주 차 일차별

| 일차 | 할 일 | 상태 |
| --- | --- | --- |
| 1 | Compose 기동, Kafka CLI 실습 (키 파티셔닝, 컨슈머 그룹, LAG) | ✅ 12/9 |
| 2 | common 이벤트 양식(`SensorEvent`, `EquipmentStatus`, `EventJson`, `InvalidEventException`) + 시뮬레이터 기본 | ✅ common 12/22, 시뮬레이터 12/23 |
| 3 | Flyway `V1__sensor_event.sql`, ingest 컨슈머 v0 (`JdbcTemplate`로 한 건씩 INSERT) | ✅ 12/25 |
| 4 | 끝까지 흐르는지 확인, ingest 2대로 리밸런싱 관찰 | 🔄 흐름 확인 ✅ 12/25 (28,100건 일치), 리밸런싱 ⏳ 다음 |
| 5 | 시뮬레이터 장애 모드(중복·지연), `docker stats` 메모리 실측 | |
| 6 | 밀린 일, 기록 정리 | |

## 현재 코드 상태

- `common`: 이벤트 양식과 JSON 변환 완료, `EventJsonTest` 3개 통과 (PR #1)
- `simulator`: 설비 1,000대 이벤트를 1초마다 100대씩 전송, 테스트 통과 (PR #2)
- `ingest`: `sensor-events`를 읽어 `sensor_event` 하이퍼테이블에 한 건씩 저장, 테스트 3개 통과. 중복 처리와 DLT는 2주 차
- `infra/compose/docker-compose.yml`: Kafka 4.4.0, TimescaleDB 2.32.2

## 다음 작업

1. 4일차: ingest를 2대로 늘려 리밸런싱 관찰 (코드 변경 없음)
2. 5일차: 시뮬레이터 장애 모드(중복·지연), `docker stats` 메모리 실측
