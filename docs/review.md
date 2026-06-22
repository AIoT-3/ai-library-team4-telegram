# 리뷰 및 AI 리뷰 요약 API 문서

## 1. 문서 상태

작성 기준일: 2026-06-22

현재 구현 범위:

- 리뷰 생성 및 저장
- 동일 사용자의 동일 도서 중복 리뷰 방지
- 리뷰 생성 이벤트 발행
- 도서별 리뷰 통계 자동 갱신
- 평균 평점 및 별점별 리뷰 개수 집계
- 최소 리뷰 개수 확인
- 최초 전체 AI 리뷰 요약
- 마지막 요약 이후 리뷰를 사용하는 누적 요약
- AI 요약 중복 실행 방지
- AI 호출 실패 시 상태 복구
- H2 기반 통합 테스트
- PostgreSQL 리뷰 테이블 생성 및 저장 검증
- RabbitMQ 팀 사용자 `team4` 및 Virtual Host `/team4` 연결
- RabbitMQ Exchange, Queue, DLX 및 DLQ 자동 생성
- 리뷰 등록부터 RabbitMQ Consumer를 거친 AI 요약 저장 및 화면 출력 검증

기능 체크리스트:

- [x] 리뷰 HTTP Controller
- [x] 리뷰 작성 및 조회 HTML
- [x] `ReviewAiSummaryEvent` 발행 연결
- [x] RabbitMQ Producer 및 Consumer
- [x] RabbitMQ DLX 및 DLQ 구성
- [x] PostgreSQL + RabbitMQ + AI 요약 실제 통합 검증
- [x] RAG 검색 결과에 리뷰 통계와 요약 반영
- [ ] 텔레그램 알림

현재 문서는 구현된 HTTP API와 도메인, 서비스, 이벤트 및 Repository API를
함께 설명합니다.

---

## 2. 전체 처리 흐름

### 2.1 리뷰 생성 및 통계 갱신

```text
ReviewService.createReview()
    ↓
BookReview 저장
    ↓
ReviewCreatedEvent 발행
    ↓ 트랜잭션 커밋
ReviewCreatedEventListener
    ↓
ReviewStatisticsService.updateStatistics()
    ↓
BookReviewSummary 생성 또는 갱신
```

### 2.2 AI 리뷰 요약

현재는 서비스 직접 호출까지 구현되어 있습니다.

```text
ReviewAiSummaryService.generateSummary(bookId)
    ↓
최소 리뷰 개수 및 요약 필요 여부 확인
    ↓
최초 요약: 전체 리뷰 조회
누적 요약: 마지막 요약 이후 수정된 리뷰 조회
    ↓
기존 요약 + 신규 리뷰로 AI 호출
    ↓
BookReviewSummary에 요약 결과 저장
```

향후 RabbitMQ 연결 후의 목표 흐름:

```text
ReviewStatisticsService
    ↓
ReviewAiSummaryEvent
    ↓
RabbitMQ Producer
    ↓
RabbitMQ Queue
    ↓
RabbitMQ Consumer
    ↓
ReviewAiSummaryService.generateSummary(bookId)
```

---

## 3. 데이터 모델

### 3.1 `book_review`

사용자가 작성한 리뷰 원문을 저장합니다.

| 컬럼 | 타입 | 필수 | 설명 |
|---|---|---:|---|
| `id` | BIGINT | O | 리뷰 식별자 |
| `book_id` | BIGINT | O | 리뷰 대상 도서 ID |
| `reviewer_id` | VARCHAR(100) | O | 리뷰 작성자 식별값 |
| `rating` | INTEGER | O | 평점, 1점부터 5점 |
| `content` | VARCHAR(2000) | O | 리뷰 내용 |
| `created_at` | TIMESTAMPTZ | O | 최초 작성 시각 |
| `updated_at` | TIMESTAMPTZ | O | 마지막 수정 시각 |

제약 조건:

- `book_id`는 `books.id`를 참조합니다.
- `(book_id, reviewer_id)`는 유일해야 합니다.
- 같은 사용자는 같은 도서에 리뷰를 하나만 작성할 수 있습니다.
- 평점은 애플리케이션과 DB에서 1~5 범위를 검증합니다.

### 3.2 `book_review_summary`

도서별 리뷰 통계와 AI 요약 결과를 한 행으로 저장합니다.

| 컬럼 | 타입 | 필수 | 설명 |
|---|---|---:|---|
| `id` | BIGINT | O | 리뷰 요약 식별자 |
| `book_id` | BIGINT | O | 요약 대상 도서 ID, 도서별 유일 |
| `review_count` | BIGINT | O | 전체 리뷰 수 |
| `average_rating` | NUMERIC(3,2) | X | 평균 평점 |
| `rating_1_count` | BIGINT | O | 1점 리뷰 수 |
| `rating_2_count` | BIGINT | O | 2점 리뷰 수 |
| `rating_3_count` | BIGINT | O | 3점 리뷰 수 |
| `rating_4_count` | BIGINT | O | 4점 리뷰 수 |
| `rating_5_count` | BIGINT | O | 5점 리뷰 수 |
| `review_summary` | TEXT | X | AI가 생성한 리뷰 요약 |
| `last_summarized_count` | BIGINT | O | 마지막 요약에 반영된 리뷰 수 |
| `summary_dirty` | BOOLEAN | O | 요약 재생성 필요 여부 |
| `generating` | BOOLEAN | O | 현재 요약 생성 중인지 여부 |
| `last_reviewed_at` | TIMESTAMPTZ | X | 가장 최근 리뷰 수정 시각 |
| `last_summarized_at` | TIMESTAMPTZ | X | 요약에 반영된 마지막 리뷰 시각 |
| `version` | BIGINT | O | JPA 낙관적 잠금 버전 |

관계:

```text
books 1 ─── N book_review
books 1 ─── 0..1 book_review_summary
```

---

## 4. 요청 및 내부 DTO

### 4.1 `ReviewCreateRequest`

리뷰 생성 요청입니다.

```java
public record ReviewCreateRequest(
        Long bookId,
        String reviewerId,
        int rating,
        String content
) {
}
```

검증 규칙:

| 필드 | 규칙 |
|---|---|
| `bookId` | 서비스에서 실제 도서 존재 여부 확인 |
| `reviewerId` | 공백 불가, 최대 100자 |
| `rating` | 1 이상 5 이하 |
| `content` | 공백 불가, 최대 2,000자 |

예시:

```json
{
  "bookId": 100,
  "reviewerId": "member-1",
  "rating": 5,
  "content": "설명이 이해하기 쉽고 예제가 좋습니다."
}
```

### 4.2 `ReviewStatisticsDto`

JPQL 집계 쿼리의 결과를 전달합니다.

```java
public record ReviewStatisticsDto(
        Long reviewCount,
        Double averageRating,
        Long rating1Count,
        Long rating2Count,
        Long rating3Count,
        Long rating4Count,
        Long rating5Count,
        OffsetDateTime lastReviewedAt
) {
}
```

집계 함수 반환 타입에 맞춰 `COUNT`, `SUM`은 `Long`, `AVG`는 `Double`을
사용합니다. 엔티티에 반영할 때 평균 평점은 `BigDecimal`로 변환합니다.

### 4.3 `ReviewSummaryPreparation`

AI 요약 생성에 필요한 기존 요약과 신규 리뷰를 전달하는 내부 DTO입니다.

```java
public record ReviewSummaryPreparation(
        Long bookId,
        String bookTitle,
        String previousSummary,
        List<ReviewText> reviews,
        long summarizedReviewCount,
        OffsetDateTime summarizedThrough
) {
}
```

`ReviewText`:

```java
public record ReviewText(
        long rating,
        String content
) {
}
```

---

## 5. 서비스 API

### 5.1 `ReviewService`

리뷰 생성 유스케이스를 담당합니다.

#### `createReview`

```java
public Long createReview(ReviewCreateRequest request)
```

처리 순서:

1. 같은 사용자의 같은 도서 리뷰가 존재하는지 확인합니다.
2. 대상 도서를 조회합니다.
3. `BookReview` 엔티티를 생성합니다.
4. 리뷰를 저장합니다.
5. `ReviewCreatedEvent`를 발행합니다.
6. 생성된 리뷰 ID를 반환합니다.

반환값:

- 생성된 `BookReview.id`

발생 가능한 예외:

| 조건 | 예외 메시지 |
|---|---|
| 중복 리뷰 | `이미 해당 도서에 리뷰를 작성했습니다.` |
| 존재하지 않는 도서 | `도서를 찾을 수 없습니다.` |
| 평점 범위 오류 | `평점은 1점에서 5점 사이여야 합니다.` |
| 빈 리뷰 내용 | `리뷰 내용은 필수입니다.` |
| 2,000자 초과 | `리뷰 내용은 2000자를 초과할 수 없습니다.` |

### 5.2 `ReviewStatisticsService`

도서별 리뷰 통계를 다시 집계하고 저장합니다.

#### `updateStatistics`

```java
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void updateStatistics(Long bookId)
```

갱신 항목:

- 전체 리뷰 수
- 평균 평점
- 1~5점별 리뷰 수
- 마지막 리뷰 수정 시각
- `summaryDirty = true`

리뷰 생성 트랜잭션이 커밋된 뒤 독립된 새 트랜잭션으로 실행됩니다.

### 5.3 `ReviewAiSummaryService`

리뷰 요약 조건 검사부터 AI 호출과 결과 저장까지 조정합니다.

#### `generateSummary`

```java
public boolean generateSummary(Long bookId)
```

반환값:

| 값 | 의미 |
|---|---|
| `true` | AI 요약을 생성하고 저장함 |
| `false` | 최소 리뷰 개수 미달 또는 요약할 변경 사항이 없음 |

처리 조건:

```text
reviewCount >= app.review.min-count-for-summary
AND summaryDirty == true
AND generating == false
```

AI 호출에 실패하면 `generating`을 `false`로 복구하고 `summaryDirty`를
`true`로 유지한 뒤 예외를 다시 전달합니다.

### 5.4 `ReviewSummaryStateService`

AI 호출 전후의 DB 상태를 짧은 독립 트랜잭션으로 관리합니다.

#### `prepare`

```java
public Optional<ReviewSummaryPreparation> prepare(
        Long bookId,
        int minimumReviewCount
)
```

- `PESSIMISTIC_WRITE` 잠금으로 같은 도서의 중복 요약 실행을 방지합니다.
- 최초 요약이면 전체 리뷰를 조회합니다.
- 기존 요약이 있으면 `lastSummarizedAt` 이후 수정된 리뷰만 조회합니다.
- 작업을 시작할 때 `generating = true`로 변경합니다.

#### `complete`

```java
public void complete(
        ReviewSummaryPreparation preparation,
        String generatedSummary
)
```

- 생성된 AI 요약을 저장합니다.
- 요약에 반영된 리뷰 수와 시각을 저장합니다.
- 처리 중 새 리뷰가 추가됐다면 `summaryDirty`를 다시 `true`로 유지합니다.
- `generating = false`로 변경합니다.

#### `fail`

```java
public void fail(Long bookId)
```

- AI 호출 실패 후 `generating = false`로 복구합니다.
- 다음 작업에서 다시 시도할 수 있도록 `summaryDirty = true`로 설정합니다.

### 5.5 `ReviewSummaryGenerator`

기존 요약과 새 리뷰로 프롬프트를 만들고 AI를 호출합니다.

#### `generate`

```java
public String generate(ReviewSummaryPreparation preparation)
```

AI 요청 내용:

- 도서 제목
- 기존 리뷰 요약
- 신규 또는 수정 리뷰의 평점과 내용
- 장점, 단점, 추천 대상 포함 요청
- 리뷰에 없는 사실 생성 금지

현재 AI 호출은 기존 `BookAiService.askAboutBooks(prompt)`를 재사용합니다.

---

## 6. 이벤트 API

### 6.1 `ReviewCreatedEvent`

```java
public record ReviewCreatedEvent(
        Long reviewId,
        Long bookId
) {
}
```

리뷰 저장 직후 `ReviewService`가 발행합니다.

검증:

- `reviewId`는 양수여야 합니다.
- `bookId`는 양수여야 합니다.

### 6.2 `ReviewCreatedEventListener`

```java
@TransactionalEventListener(
        phase = TransactionPhase.AFTER_COMMIT
)
public void handleReviewCreated(ReviewCreatedEvent event)
```

리뷰 저장 트랜잭션이 커밋된 후 `ReviewStatisticsService`를 호출합니다.

### 6.3 `ReviewAiSummaryEvent`

```java
public record ReviewAiSummaryEvent(Long bookId) {
}
```

AI 리뷰 요약 요청을 표현합니다.

현재 이벤트 클래스만 구현되어 있으며 발행 및 RabbitMQ 연결은 아직 구현되지
않았습니다.

---

## 7. Repository API

### 7.1 `BookReviewRepository`

| 메서드 | 역할 |
|---|---|
| `findAllByBookId(bookId, pageable)` | 도서 리뷰 목록 페이지 조회 |
| `findByBookIdAndReviewerId(bookId, reviewerId)` | 사용자의 기존 리뷰 조회 |
| `existsByBookIdAndReviewerId(bookId, reviewerId)` | 중복 리뷰 확인 |
| `countByBookId(bookId)` | 도서 리뷰 개수 조회 |
| `findAllByBookIdOrderByUpdatedAtAsc(bookId)` | 최초 AI 요약용 전체 리뷰 조회 |
| `findAllByBookIdAndUpdatedAtAfterOrderByUpdatedAtAsc(...)` | 누적 요약용 변경 리뷰 조회 |
| `calculateStatisticsByBookId(bookId)` | 리뷰 수, 평균, 별점별 개수 집계 |

### 7.2 `BookReviewSummaryRepository`

| 메서드 | 역할 |
|---|---|
| `findByBookId(bookId)` | 도서별 통계 및 요약 조회 |
| `existsByBookId(bookId)` | 요약 행 존재 여부 확인 |
| `findForUpdateByBookId(bookId)` | 비관적 쓰기 잠금과 함께 요약 조회 |

---

## 8. 트랜잭션 및 동시성

### 리뷰 생성

`ReviewService.createReview()`는 하나의 트랜잭션에서 리뷰를 저장하고 이벤트를
발행합니다.

### 통계 갱신

`ReviewCreatedEventListener`는 `AFTER_COMMIT`에서 실행되고,
`ReviewStatisticsService`는 `REQUIRES_NEW`로 새 트랜잭션을 시작합니다.

따라서 리뷰 저장에 성공한 데이터만 통계에 반영됩니다.

### AI 요약

AI 호출 중에는 DB 트랜잭션을 계속 유지하지 않습니다.

```text
짧은 트랜잭션: 조건 확인 및 generating=true
    ↓
트랜잭션 없이 AI 호출
    ↓
짧은 트랜잭션: 결과 저장 및 generating=false
```

`findForUpdateByBookId()`의 `PESSIMISTIC_WRITE` 잠금과 `generating` 플래그로
동일 도서의 중복 요약 시작을 방지합니다. `version`은 엔티티 변경 충돌을
추가로 탐지하는 낙관적 잠금 필드입니다.

---

## 9. 설정

```properties
# AI 요약을 시작할 최소 리뷰 개수
app.review.min-count-for-summary=5
```

기본값은 `5`입니다.

테스트에서는 다음처럼 낮춰서 검증할 수 있습니다.

```properties
app.review.min-count-for-summary=2
```

RabbitMQ 연결 설정:

```properties
spring.rabbitmq.host=s4.java21.net
spring.rabbitmq.port=5672
spring.rabbitmq.username=team4
spring.rabbitmq.password=${RABBITMQ_PASSWORD}
spring.rabbitmq.virtual-host=/team4
```

비밀번호는 Git에 저장하지 않고 IntelliJ 실행 설정의 환경변수
`RABBITMQ_PASSWORD`로 관리합니다.

---

## 10. 테스트

### 단위 테스트

- `BookReviewTest`
  - 리뷰 생성
  - 평점 범위 검증
  - 리뷰 수정
- `ReviewCreatedEventTest`
  - 이벤트 ID 검증
- `ReviewServiceTest`
  - 리뷰 저장 후 이벤트 발행 검증

### 통합 테스트

- `ReviewStatisticsIntegrationTest`
  - 리뷰 저장
  - 이벤트 수신
  - 통계 갱신
  - 평균 평점과 별점별 개수 검증
- `ReviewAiSummaryIntegrationTest`
  - 최초 전체 리뷰 요약
  - 마지막 요약 이후 리뷰만 사용하는 누적 요약
  - 요약 결과 및 상태 저장 검증
- `ReviewSummaryMessagingTest`
  - RabbitMQ Producer 메시지 발행 검증
  - Consumer의 AI 요약 서비스 호출 검증
  - 처리 실패 시 예외 재전달 및 DLQ 처리 가능 여부 검증

### 실제 환경 검증

- PostgreSQL `book_review`, `book_review_summary` 저장 확인
- RabbitMQ 사용자 `team4`, Virtual Host `/team4` 인증 확인
- 리뷰 등록 후 `ReviewAiSummaryEvent` 발행 확인
- RabbitMQ 메시지 발행 및 Consumer 수신 확인
- 최소 리뷰 개수 도달 후 AI 리뷰 요약 생성 확인
- 생성된 요약의 PostgreSQL 저장 및 HTML 화면 출력 확인

실행 명령:

```bash
mvn -Dtest=ReviewStatisticsIntegrationTest,ReviewAiSummaryIntegrationTest,ReviewSummaryMessagingTest test
```

최근 실행 결과:

```text
Tests run: 5
Failures: 0
Errors: 0
BUILD SUCCESS
```

---

## 11. HTTP API

다음 JSON API가 구현되어 있습니다.

| Method | URL | 역할 |
|---|---|---|
| `POST` | `/api/reviews` | 리뷰 작성 |
| `GET` | `/api/books/{bookId}/reviews` | 도서 리뷰 목록 조회 |
| `GET` | `/api/books/{bookId}/review-summary` | 리뷰 통계와 AI 요약 조회 |

리뷰 생성 요청에는 `@Valid`가 적용되며 JPA 엔티티 대신 별도의 응답 DTO를
반환합니다.

---

## 12. 남은 구현 순서

1. RAG 검색 결과에 평균 평점, 리뷰 수, AI 요약 반영
2. 텔레그램 알림 연동
3. 전체 `mvn test` 실행
4. 운영 환경 RabbitMQ 계정 및 환경변수 설정 문서화
