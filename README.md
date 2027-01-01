# FactoryPulse

가상 공장 설비 1,000대의 센서 이벤트를 Kafka로 수집해 이상을 감지하고, 설비가 멈추면 생산계획을 다시 배정하며, 밤마다 Spring Batch로 데이터 품질을 검사하고 집계하는 이벤트 파이프라인.

> 핵심 목표: 수집부터 저장까지 **유실·중복·지연을 숫자로 측정**하고, 브로커·컨슈머·DB 장애 상황에서 개선 전후를 비교한다.

## 목차

- [아키텍처](#아키텍처)
- [모듈 구조](#모듈-구조)
- [기술 스택](#기술-스택)
- [실험 결과](#실험-결과)
- [실행 방법](#실행-방법)
- [측정 환경](#측정-환경)
- [문서](#문서)

## 아키텍처

```mermaid
flowchart LR
  SIM[설비 시뮬레이터] --> SE
  subgraph KAFKA[Kafka]
    SE[sensor-events]
    AL[alarms]
    PE[plan-events]
  end
  SE --> ING[ingest<br/>멱등 저장 · DLT]
  SE --> DET[detector<br/>이상 감지]
  DET --> AL
  AL --> PLAN[planner<br/>재배정 · Outbox · 조회 API]
  PLAN --> PE
  ING --> DB[(PostgreSQL + TimescaleDB)]
  PLAN --> DB
  BATCH[batch<br/>품질 검사 · 집계] --> DB
```

- **실시간 경로:** 시뮬레이터 → `sensor-events` → ingest(저장), detector(이상 감지) → `alarms` → planner(생산계획 재배정) → `plan-events`
- **배치 경로:** 매일 밤 batch가 하루치 원본을 읽어 seq 누락(유실)을 검사하고 설비·시간별 가동률을 집계

## 모듈 구조

| 모듈 | 역할 | 포트 |
| --- | --- | --- |
| `common` | 이벤트 DTO(`SensorEvent`), JSON 변환 | - |
| `simulator` | 가상 설비 이벤트 생성 (장애 모드 포함) | 8081 |
| `ingest` | `sensor-events` 수집, 멱등 저장, DLT 재처리 | 8082 |
| `detector` | 이상 감지, `alarms` 발행 | 8083 |
| `planner` | 생산계획 재배정, Outbox, 조회 API | 8084 |
| `batch` | 야간 품질 검사·시간별 집계 (Spring Batch) | - |

## 기술 스택

| 영역 | 기술 |
| --- | --- |
| 언어·프레임워크 | Java 25, Spring Boot 4.2 |
| 메시징 | Apache Kafka 4.x (KRaft), Spring for Apache Kafka |
| 저장소 | PostgreSQL + TimescaleDB, Flyway, JdbcTemplate |
| 배치 | Spring Batch |
| 관측 | Micrometer, Prometheus, Grafana |
| 인프라 | Docker Compose, Kubernetes(kind), Strimzi |
| 테스트·실험 | JUnit 5, Testcontainers, k6, Toxiproxy |

기술별 선택 이유와 대안 비교는 [`docs/adr`](docs/adr)에 정리한다.

## 실험 결과

> 실험이 끝나면 채운다. 실험별 조건과 상세 결과는 [`docs/experiments`](docs/experiments)에 있다.

| # | 실험 | 개선 전 | 바꾼 설정 | 개선 후 |
| --- | --- | --- | --- | --- |
| 1 | 부하 증가 (설비 1천 → 1만 대) |  |  |  |
| 2 | 컨슈머 강제 종료 |  |  |  |
| 3 | 브로커 1대 장애 |  |  |  |
| 4 | DB 지연 |  |  |  |
| 5 | 중복·순서 뒤바뀜 이벤트 |  |  |  |
| 6 | 배치 중간 실패 후 재시작 |  |  |  |

## 실행 방법

```bash
# 1. 인프라 기동 (Kafka, TimescaleDB 등)
docker compose -f infra/compose/docker-compose.yml up -d

# 2. 빌드
./gradlew build -x test

# 3. 서비스 실행 (각각 별도 터미널 또는 IntelliJ 실행 설정)
#    sensor-events 토픽을 simulator가 만들므로 처음에는 simulator를 먼저 켠다
./gradlew :simulator:bootRun
./gradlew :ingest:bootRun
./gradlew :detector:bootRun
```

대시보드: http://localhost:3000/d/factorypulse (admin / admin, 로컬 전용)

### 유실 검사

simulator와 ingest가 켜져 있고 ingest의 LAG이 0에 가까울 때 실행한다 (PowerShell).

```powershell
# 1. 시뮬레이터가 몇 번까지 만들었는지 받아 두고 10초쯤 기다린다
#    지연 모드라면 delay-seconds(기본 30초)보다 길게 기다린다. 아직 보내지 않은 이벤트도 유실로 나오기 때문이다
curl.exe -s -o "$env:TEMP\last-seq.json" http://localhost:8081/sim/last-seq

# 2. DB에 없는 번호를 찾는다
docker cp "$env:TEMP\last-seq.json" timescaledb:/tmp/last-seq.json
docker cp infra/sql/loss-check.sql timescaledb:/tmp/loss-check.sql
docker exec timescaledb psql -U fp -d factorypulse -f /tmp/loss-check.sql
```

## 측정 환경

모든 실험 숫자는 아래 환경 기준이다.

| 항목 | 값 |
| --- | --- |
| 기기 | 노트북, Intel Core i5-1340P (12코어 / 16스레드), RAM 16GB |
| OS | Windows + WSL2 (메모리 10GB, 프로세서 8개 할당), Docker Desktop |
| JDK | Eclipse Temurin 25 |
| Spring Boot | 4.2.0 |
| Gradle | 9.9.3 |
| Kafka | 4.4.0 (apache/kafka 이미지, KRaft 단일 노드) |
| TimescaleDB | 2.32.2 (PostgreSQL 17.12) |
| k6 | 2.4.0 |
| kind / kubectl | 0.33.0 / 1.37.3 |

## 문서

- [`docs/adr`](docs/adr): 기술 선택 기록 (문제 / 대안 / 결정 / 포기한 것 / 검증 결과)
- [`docs/experiments`](docs/experiments): 실험 조건과 결과
- [`docs/git-convention.md`](docs/git-convention.md): 브랜치·커밋·PR 규칙
- [`docs/progress.md`](docs/progress.md): 주차별 진행 상황
