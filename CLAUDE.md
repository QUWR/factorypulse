# FactoryPulse

가상 공장 설비 이벤트 파이프라인 포트폴리오 프로젝트다. 설비 1,000대가 보내는 센서 이벤트를 Kafka로 받아 TimescaleDB에 저장하고, 이상 탐지, 생산 계획 재배정, 야간 품질 검사를 한다. 기능 수보다 유실·중복·지연을 측정하고 개선한 숫자를 남기는 것이 목표다.

## 전체 흐름

```
simulator ──▶ Kafka: sensor-events (키 = equipmentId, 파티션 12)
                 ├──▶ ingest   ──▶ TimescaleDB (sensor_event hypertable)
                 └──▶ detector ──▶ Kafka: alarms ──▶ planner ──▶ Kafka: plan-events (Outbox)
batch: 밤마다 설비별 seq 누락 검사 + 시간별 집계 (Spring Batch)
```

## 모듈

| 모듈 | 종류 | 포트 | 역할 |
| --- | --- | --- | --- |
| `common` | 라이브러리 (`java-library`) | - | 이벤트 DTO와 JSON 변환만. Spring에 의존하지 않는다 |
| `simulator` | 실행 (Spring Boot) | 8081 | 설비 이벤트 생성·전송, 장애 모드(중복·지연) |
| `ingest` | 실행 | 8082 | sensor-events 소비 → TimescaleDB 저장, Flyway 마이그레이션 담당 |
| `detector` | 실행 (예정) | 8083 | 이상 탐지 → alarms |
| `planner` | 실행 (예정) | 8084 | 계획 재배정, Outbox |
| `batch` | 실행 (예정) | - | 야간 품질 검사·집계 |

- 의존 방향은 실행 모듈 → `common`만 허용한다. 서비스끼리는 코드로 의존하지 않고 Kafka로 통신한다.
- 서비스 모듈은 `tasks.jar { enabled = false }`로 일반 jar를 끈다. 결과물은 bootJar다.

## 기술 스택

Java 25 (Temurin) · Spring Boot 4.2.0 · Gradle 9.9.3 (Kotlin DSL) · Kafka 4.4.0 (KRaft 단일 노드) · TimescaleDB 2.32.2 (PostgreSQL 17) · Flyway · JdbcTemplate (JPA 사용 안 함) · Docker Compose · 이후 kind + Strimzi

## 명령어

- 인프라 기동: `docker compose -f infra/compose/docker-compose.yml up -d`
- 인프라 종료: `docker compose -f infra/compose/docker-compose.yml down` (`-v`는 DB 볼륨까지 지우므로 쓰지 않는다)
- 빌드: `./gradlew build` (Compose가 떠 있어야 ingest 테스트가 통과한다. 안 떠 있으면 `./gradlew build -x test`)
- 실행: `./gradlew :simulator:bootRun`, `./gradlew :ingest:bootRun`
- Kafka CLI: `docker exec -it kafka bash` 후 `/opt/kafka/bin/` 스크립트 사용
- 접속 정보: Kafka `localhost:9092`, DB `localhost:5432` / DB `factorypulse` / 사용자 `fp` / 비밀번호 `fp` (로컬 개발용)

## 꼭 지킬 것

- **Spring Boot 4 스타터**는 기술별로 나뉜다: `spring-boot-starter-kafka`, `-webmvc`, `-jdbc`, `-flyway`, `-actuator`. 테스트도 `-kafka-test`처럼 따로 있다.
- **Jackson 3**: 패키지는 `tools.jackson.*` (애너테이션만 `com.fasterxml.jackson.annotation` 그대로), 예외 `JacksonException`은 unchecked, 매퍼는 `JsonMapper.builder().build()`. Jackson 2 예제의 import를 그대로 쓰지 않는다.
- 의존성 버전은 Spring Boot BOM이 관리한다. 의존성에 버전을 적지 않는다.
- `common`에는 `@Component`를 붙이지 않는다. 각 서비스에서 `@Bean`으로 등록한다.
- Kafka 메시지 키는 항상 `equipmentId`다. 같은 설비의 순서가 이 키로 보장된다.
- 시간: 앱은 `Instant`, DB는 `timestamptz`, JDBC에는 `OffsetDateTime`(UTC)으로 넣는다. `LocalDateTime`은 쓰지 않는다.
- `sensor_event` hypertable의 PK는 `(event_id, event_time)`다. TimescaleDB 유니크 제약에는 시간 컬럼이 들어가야 한다.
- Flyway 파일은 `ingest/src/main/resources/db/migration/V{번호}__{이름}.sql`. 적용된 파일은 고치지 않고 새 버전을 추가한다. 마이그레이션은 `ingest`에서만 관리한다.
- `@Scheduled`를 쓰면 `@EnableScheduling`이 필요하다.

## Git

`docs/git-convention.md`를 따른다. 요약:

- 기능 코드는 `main`에 직접 커밋하지 않는다. `<type>/<설명>` 브랜치 → PR → Squash merge.
- 커밋 메시지: `<type>(<scope>): <한국어 제목>`
- type: `feat` `fix` `refactor` `perf` `test` `docs` `chore` `ci`
- scope: `common` `simulator` `ingest` `detector` `planner` `batch` `infra` `k8s`

## 문서

- `docs/adr/`: 기술 선택 기록 (템플릿 `docs/adr/template.md`)
- `docs/experiments/`: 실험 조건과 결과 (템플릿 `docs/experiments/template.md`)
- 진행 상황: @docs/progress.md
