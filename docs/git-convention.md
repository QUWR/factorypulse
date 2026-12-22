# Git 컨벤션

FactoryPulse 저장소의 브랜치, 커밋, PR 규칙이다. 혼자 하는 프로젝트지만 기능 단위로 이력을 남겨, 무엇을 왜 바꿨는지 나중에 다시 볼 수 있게 한다.

## 1. 브랜치 전략: GitHub Flow

```
main ──●──────────────●──────────────●──────▶  항상 빌드되는 상태
        \            ↗ \            ↗
         ●──●──●──●─┘   ●──●──●───┘
     feat/common-event   feat/simulator
       (작업 → PR → Squash merge → 브랜치 삭제)
```

| 브랜치 | 규칙 |
| --- | --- |
| `main` | 항상 `./gradlew build`가 통과하는 상태를 유지한다. 기능 코드는 직접 커밋하지 않는다 |
| 작업 브랜치 | 작업 하나(진행 보드 작업 1개 정도)마다 하나 만들고, 머지 후 삭제한다 |

`main`에 직접 커밋해도 되는 경우: 오타 수정, README·문서 소폭 수정, 설정 한두 줄처럼 코드 동작에 영향이 없는 작은 `docs`·`chore` 변경.

### 브랜치 이름

`<type>/<짧은-설명>` 형식으로, 영어 소문자와 하이픈(kebab-case)을 쓴다. `type`은 아래 커밋 타입과 같다.

| 예 | 내용 |
| --- | --- |
| `feat/common-event` | common 이벤트 양식 추가 |
| `feat/simulator` | 설비 시뮬레이터 |
| `feat/ingest-consumer` | 수집 컨슈머 |
| `fix/ingest-time-offset` | 시간대 버그 수정 |
| `perf/ingest-batch-insert` | 배치 insert로 처리량 개선 (실험 결과 포함) |
| `docs/adr-kafka` | ADR 작성 |
| `chore/compose-prometheus` | Compose에 Prometheus 추가 |

## 2. 커밋 메시지

[Conventional Commits](https://www.conventionalcommits.org/ko/v1.0.0/) 형식을 따른다.

```
<type>(<scope>): <제목>        ← 필수, 50자 안팎

<본문>                          ← 선택. 무엇을, 왜 바꿨는지

<꼬리말>                        ← 선택. 관련 PR·이슈 (Refs #12)
```

### type

| type | 언제 | 예 |
| --- | --- | --- |
| `feat` | 새 기능 | `feat(simulator): 설비 1,000대 이벤트 전송` |
| `fix` | 버그 수정 | `fix(ingest): event_time을 UTC로 저장` |
| `refactor` | 동작은 같고 구조만 개선 | `refactor(common): EventJson 생성 방식 정리` |
| `perf` | 성능 개선 | `perf(ingest): 배치 insert로 변경` |
| `test` | 테스트 추가·수정 | `test(common): EventJson 왕복 변환 테스트` |
| `docs` | 문서 | `docs: Kafka 선택 ADR 추가` |
| `chore` | 빌드·설정·의존성·Compose | `chore(infra): Kafka·TimescaleDB Compose 추가` |
| `ci` | GitHub Actions 등 CI 설정 | `ci: PR 빌드 워크플로 추가` |

### scope (선택)

바꾼 모듈이나 영역을 적는다. 여러 곳에 걸치면 생략한다.

`common` · `simulator` · `ingest` · `detector` · `planner` · `batch` · `infra` · `k8s`

### 제목 규칙

- 한국어로 쓰고, 무엇을 했는지 한눈에 보이게 쓴다. "~ 추가", "~ 수정", "~ 변경"
- 끝에 마침표를 찍지 않는다.
- 50자 안팎으로 짧게 쓴다. 자세한 이유는 본문에 쓴다.

| 나쁜 예 | 좋은 예 |
| --- | --- |
| `수정` | `fix(ingest): 빈 메시지 파싱 시 예외 처리` |
| `작업 중` | `feat(simulator): 장애 모드(중복·지연) 설정 추가` |
| `feat: 시뮬레이터 만들고 토픽 설정하고 yml 바꿈` | 커밋을 나눈다: `chore(simulator): Kafka 프로듀서 설정` / `feat(simulator): sensor-events 토픽 생성` |

### 커밋 단위

- 커밋 하나에는 논리적인 변경 하나만 담는다.
- 작업 브랜치에서는 자주 커밋해도 된다. 머지할 때 Squash로 하나로 합쳐진다.

## 3. Pull Request

| 항목 | 규칙 |
| --- | --- |
| 제목 | 커밋 메시지 제목 규칙과 같다. Squash 머지 시 이 제목이 `main`의 커밋 메시지가 된다 |
| 본문 | `.github/pull_request_template.md` 양식을 채운다 (구현 내용 / 구현 이유 / 체크 목록) |
| 머지 전 | `./gradlew build`가 통과하는지 확인한다 |
| 머지 방식 | **Squash and merge** → 머지 후 **Delete branch** |
| 크기 | 진행 보드 작업 하나 정도. 너무 커지면 나눈다 |

실험(성능 개선, 장애 실험)이 들어간 PR은 본문에 개선 전후 숫자와 `docs/experiments/` 문서 링크를 남긴다.

## 4. 작업 흐름

```bash
# 1. main 최신화 후 브랜치 만들기
git switch main
git pull
git switch -c feat/common-event

# 2. 작업하면서 커밋
git add .
git commit -m "feat(common): SensorEvent record 추가"

# 3. GitHub에 올리기 (처음 한 번만 -u)
git push -u origin feat/common-event

# 4. GitHub에서 PR 생성 → 템플릿 작성 → Squash and merge → Delete branch

# 5. 로컬 정리
git switch main
git pull
git branch -d feat/common-event
```

## 5. 태그 (주차 마일스톤)

주차가 끝나면 `main`에 태그를 남긴다. 주차별 상태로 돌아가 보거나 비교할 때 쓴다.

```bash
git tag -a week-1 -m "1주 차: 시뮬레이터 → Kafka → 수집 → TimescaleDB"
git push origin week-1
```

## 6. 하지 않는 것

- `main`에 강제 푸시(`git push --force`)하지 않는다.
- 비밀번호, 토큰, `.env` 파일을 커밋하지 않는다.
- 빌드 결과물(`build/`, `.gradle/`)과 IDE 설정(`.idea/`)을 커밋하지 않는다 (`.gitignore`로 제외됨).
