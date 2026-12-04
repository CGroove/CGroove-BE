# C.Groove API

> 대학 스트릿댄스 동아리 커뮤니티 · 행사 선착순 신청 플랫폼 C.Groove의 백엔드

- 서비스: https://cgroove.vercel.app · [시연 영상](https://www.youtube.com/watch?v=tm8GrfF0A9Y)
- 프론트엔드: [CGroove-FE](https://github.com/CGroove/CGroove-FE)
- 카카오테크 부트캠프 3기 - 주차별 과제로 시작한 1인 풀스택 프로젝트 (2025.10~12)

---

<br>

## 🌟 주요 기능

| 도메인 | 기능 |
|---|---|
| 회원 | 회원가입(프로필 이미지), 로그인 · 토큰 재발급, 정보 수정, 탈퇴 |
| 동아리 | 생성, 가입 신청 → 승인 · 거절, 역할 변경, 추방 |
| 게시글 | 전체 / 동아리 전용 공개 범위, 이미지 · 태그, 좋아요 · 댓글 |
| 행사 | 워크숍 · 배틀 등록, 정원 기반 선착순 신청, 참가자 관리 |

<br>

## 🛠 Tech Stack

| 구분 | 기술 |
|---|---|
| Language · Framework | Java 21, Spring Boot 3.5.7 |
| Data | Spring Data JPA, QueryDSL 5, MySQL (운영) · H2 (테스트) |
| Auth | Spring Security, JWT |
| Test | JUnit5, Mockito, Spring Security Test, JaCoCo |
| Infra | Oracle Cloud Always Free (VM · MySQL), Vercel (FE · `/api` 프록시) |

<br>

## 🏗 아키텍처

![아키텍처](docs/architecture.png)

- 브라우저는 Vercel과만 통신하고 `/api/*`는 Vercel이 백엔드로 넘깁니다. FE와 API가 같은 출처라 Refresh Token 쿠키(`HttpOnly`) · CORS 설정이 단순합니다

<br>

## 🗂 ERD

![ERD](docs/erd.png)

- **가입 · 신청은 상태로 관리**: `club_joins`는 신청 대기 → 승인 · 거절 · 취소 → 탈퇴, `event_joins`는 확정 · 취소 · 거절
- **동아리 안 역할**: 가입 승인 · 추방은 MANAGER 이상, 역할 변경 · 동아리 삭제는 LEADER만
- **대리키 + UNIQUE**: 처음엔 (회원, 대상) 복합 PK였지만, 상태를 두면서 대리키 + `UNIQUE(회원, 대상)`으로 바꿈
- 회원 · 동아리 · 게시글 · 행사 · 댓글은 Soft Delete (`@SQLDelete` + `is_deleted`)

<br>

## ⚡ 구현 포인트

| 주제 | 내용 | 근거 |
|---|---|---|
| 선착순 정원 | 비관적 락이 H2 테스트는 통과했지만, MySQL 8.0 컨테이너에서 정원 10 · 동시 50명 20회 모두 19명 확정. 락 전 일반 SELECT가 REPEATABLE READ 스냅샷을 고정한 게 원인 → 락을 맨 앞으로 + READ COMMITTED, 20회 모두 10명 | 5858b14, [`EventJoinConcurrencyTest`](cgroove/src/test/java/com/example/cgroove/concurrency/EventJoinConcurrencyTest.java) |
| N+1 | 목록 20개 조회 SQL 84개 → 6개 (fetchJoin만으로는 63개). 단일 연관은 fetchJoin, 태그 · 이미지 · 댓글 컬렉션은 batch fetch | 3e51048, [`ListQueryCountTest`](cgroove/src/test/java/com/example/cgroove/performance/ListQueryCountTest.java) |
| 테스트가 놓친 버그 | 보안 필터를 끈 컨트롤러 테스트가 재발급 401 · 권한 부족 401을 못 잡음 → 필터를 켠 통합 테스트로 재현 후 수정. 테스트 복구 중 게시글 · 행사 작성 500도 수정 | 9fe3ced · 1f1fee0, [`AuthFlowIntegrationTest`](cgroove/src/test/java/com/example/cgroove/integration/AuthFlowIntegrationTest.java) |

<br>

## 🧪 테스트

249개 · 라인 94.2% · 브랜치 74.0% (JaCoCo, dto · entity · config · exception · Q클래스 제외) · `./gradlew clean test jacocoTestReport`

<br>

## ☁️ 배포 · 로컬 실행

- 배포: `./deploy.sh`가 jar 빌드 → 서버 업로드 → systemd 재시작 → `/actuator/health` 확인까지 한 번에. 운영 설정(DB · JWT secret 등)은 모두 환경변수로 받고, 외부에는 health만 엽니다
- 로컬: JDK 21 · MySQL 8 (`cgroove-db`). `application-secret.example.yml`을 `application-secret.yml`로 복사해 `jwt.secret`을 넣은 뒤 `./gradlew bootRun`

<br>

## 🗓 이력

| 시기 | 내용 |
|---|---|
| 2025.10~12 | 개발, AWS EC2 + RDS 배포 |
| 2026.09 | Oracle Cloud로 이전, 인증 버그 수정, 동시성 · 쿼리 수 테스트 |
| 2026.10 | MySQL 선착순 락 수정 (5858b14) |
| 2026.12 | 보안 점검: 거절된 신청의 재신청 차단, 동아리 전용 글 권한 검증, JWT secret 기본값 제거 ([#1](https://github.com/CGroove/CGroove-BE/pull/1)) |
