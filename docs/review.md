# 리뷰 및 AI 리뷰 요약 API

작성 기준일: 2026-06-23

## 1. 개요

도서 리뷰 등록, 리뷰 목록 조회, 리뷰 통계 및 AI 요약 조회 기능을 제공합니다.

Base URL:

```text
/api
```

지원 API:

| Method | URL | 설명 |
|---|---|---|
| `POST` | `/api/reviews` | 리뷰 등록 |
| `GET` | `/api/books/{bookId}/reviews` | 도서별 리뷰 목록 조회 |
| `GET` | `/api/books/{bookId}/review-summary` | 도서별 리뷰 통계 및 AI 요약 조회 |

리뷰 등록 이후 통계 갱신과 AI 요약은 비동기로 처리됩니다. 따라서 등록 응답을
받은 직후 조회하면 통계 또는 AI 요약에 새 리뷰가 아직 반영되지 않았을 수
있습니다.

---

## 2. 공통 규칙

### 2.1 Content-Type

리뷰 등록 요청과 모든 API 응답은 JSON을 사용합니다.

```http
Content-Type: application/json
```

### 2.2 날짜와 시간

날짜와 시간은 UTC 오프셋을 포함하는 ISO 8601 형식입니다.

```text
2026-06-23T10:30:00+09:00
```

값이 아직 생성되지 않은 경우 `null`을 반환합니다.

### 2.3 페이지 번호

페이지 번호는 `0`부터 시작합니다.

### 2.4 공통 오류 응답

요청 검증 또는 비즈니스 규칙 위반 시 `400 Bad Request`를 반환합니다.

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "요청 값이 올바르지 않습니다.",
  "fieldErrors": {
    "rating": "5 이하여야 합니다"
  },
  "timestamp": "2026-06-23T10:30:00+09:00"
}
```

| 필드 | 타입 | 설명 |
|---|---|---|
| `status` | number | HTTP 상태 코드 |
| `error` | string | HTTP 상태 설명 |
| `message` | string | 오류 메시지 |
| `fieldErrors` | object | 필드별 검증 오류. 일반 비즈니스 오류이면 빈 객체 |
| `timestamp` | string | 오류 응답 생성 시각 |

Bean Validation의 기본 메시지를 사용하므로 `fieldErrors`의 상세 문구는 실행
환경의 메시지 설정에 따라 달라질 수 있습니다. 클라이언트는 문구보다 필드
이름을 기준으로 오류를 처리하는 것이 안전합니다.

---

## 3. 리뷰 등록

```http
POST /api/reviews
```

### 요청 본문

```json
{
  "bookId": 10,
  "reviewerId": "member-1",
  "rating": 5,
  "content": "설명이 이해하기 쉽고 예제가 좋습니다."
}
```

| 필드 | 타입 | 필수 | 제약 조건 |
|---|---|---:|---|
| `bookId` | number | O | 양수이며 실제 존재하는 도서 ID |
| `reviewerId` | string | O | 공백 불가, 최대 100자 |
| `rating` | number | O | 정수 1~5 |
| `content` | string | O | 공백 불가, 최대 2,000자 |

같은 `reviewerId`는 같은 도서에 리뷰를 한 번만 등록할 수 있습니다.

### 성공 응답

```http
HTTP/1.1 201 Created
Location: /api/reviews/25
Content-Type: application/json
```

```json
{
  "reviewId": 25
}
```

`Location` 헤더는 생성된 리뷰의 식별 URI를 나타냅니다. 현재 개별 리뷰 조회
API는 제공하지 않습니다.

### 오류 응답

요청 필드 검증 실패:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "요청 값이 올바르지 않습니다.",
  "fieldErrors": {
    "bookId": "널이어서는 안됩니다",
    "reviewerId": "공백일 수 없습니다",
    "rating": "5 이하여야 합니다",
    "content": "공백일 수 없습니다"
  },
  "timestamp": "2026-06-23T10:30:00+09:00"
}
```

비즈니스 규칙 위반:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "이미 해당 도서에 리뷰를 작성했습니다.",
  "fieldErrors": {},
  "timestamp": "2026-06-23T10:30:00+09:00"
}
```

발생 가능한 메시지:

| 조건 | `message` |
|---|---|
| 존재하지 않는 도서 | `도서를 찾을 수 없습니다.` |
| 같은 사용자의 중복 리뷰 | `이미 해당 도서에 리뷰를 작성했습니다.` |

### cURL 예시

```bash
curl -i -X POST 'http://localhost:8080/api/reviews' \
  -H 'Content-Type: application/json' \
  -d '{
    "bookId": 10,
    "reviewerId": "member-1",
    "rating": 5,
    "content": "설명이 이해하기 쉽고 예제가 좋습니다."
  }'
```

---

## 4. 도서별 리뷰 목록 조회

```http
GET /api/books/{bookId}/reviews
```

### 경로 변수

| 이름 | 타입 | 설명 |
|---|---|---|
| `bookId` | number | 조회할 도서 ID. 양수여야 하며 도서가 존재해야 함 |

### 쿼리 파라미터

Spring Data의 `Pageable` 형식을 사용합니다.

| 이름 | 타입 | 기본값 | 설명 |
|---|---|---|---|
| `page` | number | `0` | 조회할 페이지 번호 |
| `size` | number | `10` | 페이지당 리뷰 수 |
| `sort` | string | `updatedAt,desc` | 정렬 속성과 방향 |

요청 예시:

```http
GET /api/books/10/reviews?page=0&size=10&sort=updatedAt,desc
```

### 성공 응답

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "reviews": [
    {
      "id": 25,
      "bookId": 10,
      "reviewerId": "member-1",
      "rating": 5,
      "content": "설명이 이해하기 쉽습니다.",
      "createdAt": "2026-06-23T10:00:00+09:00",
      "updatedAt": "2026-06-23T10:00:00+09:00"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

리뷰 필드:

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | number | 리뷰 ID |
| `bookId` | number | 도서 ID |
| `reviewerId` | string | 리뷰 작성자 식별값 |
| `rating` | number | 평점 |
| `content` | string | 리뷰 내용 |
| `createdAt` | string | 최초 등록 시각 |
| `updatedAt` | string | 마지막 수정 시각 |

페이지 필드:

| 필드 | 타입 | 설명 |
|---|---|---|
| `reviews` | array | 현재 페이지의 리뷰 목록 |
| `page` | number | 현재 페이지 번호 |
| `size` | number | 페이지 크기 |
| `totalElements` | number | 전체 리뷰 수 |
| `totalPages` | number | 전체 페이지 수 |
| `first` | boolean | 첫 페이지 여부 |
| `last` | boolean | 마지막 페이지 여부 |

리뷰가 없으면 `reviews`는 빈 배열이며 페이지 메타데이터는 그대로 반환됩니다.

### 오류 응답

| 조건 | 상태 | `message` |
|---|---|---|
| `bookId`가 0 이하 | `400` | `도서 ID는 양수여야 합니다.` |
| 도서가 존재하지 않음 | `400` | `도서를 찾을 수 없습니다.` |

### cURL 예시

```bash
curl 'http://localhost:8080/api/books/10/reviews?page=0&size=10&sort=updatedAt,desc'
```

---

## 5. 리뷰 통계 및 AI 요약 조회

```http
GET /api/books/{bookId}/review-summary
```

### 경로 변수

| 이름 | 타입 | 설명 |
|---|---|---|
| `bookId` | number | 조회할 도서 ID. 양수여야 하며 도서가 존재해야 함 |

### 성공 응답

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "bookId": 10,
  "reviewCount": 2,
  "averageRating": 4.00,
  "rating1Count": 0,
  "rating2Count": 0,
  "rating3Count": 1,
  "rating4Count": 0,
  "rating5Count": 1,
  "reviewSummary": "설명이 쉬워 입문자에게 적합하지만 일부 내용은 보완이 필요합니다.",
  "summaryDirty": false,
  "generating": false,
  "lastReviewedAt": "2026-06-23T10:00:00+09:00",
  "lastSummarizedAt": "2026-06-23T10:00:00+09:00"
}
```

| 필드 | 타입 | nullable | 설명 |
|---|---|---:|---|
| `bookId` | number | X | 도서 ID |
| `reviewCount` | number | X | 전체 리뷰 수 |
| `averageRating` | number | X | 평균 평점, 소수점 둘째 자리까지 반올림 |
| `rating1Count` | number | X | 1점 리뷰 수 |
| `rating2Count` | number | X | 2점 리뷰 수 |
| `rating3Count` | number | X | 3점 리뷰 수 |
| `rating4Count` | number | X | 4점 리뷰 수 |
| `rating5Count` | number | X | 5점 리뷰 수 |
| `reviewSummary` | string | O | AI 리뷰 요약. 아직 생성되지 않았으면 `null` |
| `summaryDirty` | boolean | X | 최신 리뷰가 현재 AI 요약에 미반영되었는지 여부 |
| `generating` | boolean | X | AI 요약 생성 진행 여부 |
| `lastReviewedAt` | string | O | 가장 최근 리뷰 수정 시각 |
| `lastSummarizedAt` | string | O | AI 요약에 마지막으로 반영된 리뷰 시각 |

### 요약 상태 해석

| `summaryDirty` | `generating` | 의미 |
|---:|---:|---|
| `false` | `false` | 현재 저장된 요약이 최신 상태이거나 요약 대상 리뷰가 없음 |
| `true` | `false` | 새 리뷰가 반영되지 않았거나 요약 재시도가 필요함 |
| `true` | `true` | AI 요약을 생성하고 있음 |

리뷰 수가 `app.review.min-count-for-summary`보다 적으면 AI 요약을 생성하지
않습니다. 기본 최소 리뷰 수는 `5`입니다.

### 리뷰 통계가 아직 없는 경우

도서는 존재하지만 등록된 리뷰 또는 집계 결과가 없으면 빈 통계를 반환합니다.

```json
{
  "bookId": 10,
  "reviewCount": 0,
  "averageRating": 0.00,
  "rating1Count": 0,
  "rating2Count": 0,
  "rating3Count": 0,
  "rating4Count": 0,
  "rating5Count": 0,
  "reviewSummary": null,
  "summaryDirty": false,
  "generating": false,
  "lastReviewedAt": null,
  "lastSummarizedAt": null
}
```

### 오류 응답

| 조건 | 상태 | `message` |
|---|---|---|
| `bookId`가 0 이하 | `400` | `도서 ID는 양수여야 합니다.` |
| 도서가 존재하지 않음 | `400` | `도서를 찾을 수 없습니다.` |

### cURL 예시

```bash
curl 'http://localhost:8080/api/books/10/review-summary'
```

---

## 6. 비동기 처리 흐름

리뷰 등록 API는 리뷰 저장까지만 완료한 후 `201 Created`를 반환합니다.

```text
POST /api/reviews
    ↓
BookReview 저장
    ↓
201 Created
    ↓ 트랜잭션 커밋
ReviewCreatedEvent
    ↓
리뷰 통계 재집계 및 BookReviewSummary 저장
    ↓ 트랜잭션 커밋
ReviewAiSummaryEvent
    ↓
RabbitMQ 메시지 발행
    ↓
Consumer가 AI 요약 생성 및 저장
```

이 구조는 다음과 같은 조회 특성을 가집니다.

- 등록 직후 리뷰 목록에는 새 리뷰가 조회될 수 있습니다.
- 통계 갱신 전에는 `reviewCount`, `averageRating` 등이 이전 값일 수 있습니다.
- 최소 리뷰 수를 충족해도 AI 호출이 끝나기 전에는 `reviewSummary`가 이전
  값이거나 `null`일 수 있습니다.
- 클라이언트는 `summaryDirty`와 `generating`을 사용해 요약 상태를 표시할 수
  있습니다.

RabbitMQ 기능은 `app.rabbitmq.review-summary.enabled=true`일 때 활성화됩니다.
비활성화하면 리뷰와 통계는 저장되지만 RabbitMQ를 통한 AI 요약은 실행되지
않습니다.

---

## 7. AI 누적 요약 정책

최초 요약은 해당 도서의 전체 리뷰를 사용합니다. 이후에는 기존 요약과
`lastSummarizedAt` 이후 수정된 리뷰를 함께 사용해 누적 요약합니다.

요약 실행 조건:

```text
reviewCount >= app.review.min-count-for-summary
AND summaryDirty == true
AND generating == false
```

동시성 및 실패 처리:

- 비관적 쓰기 잠금과 `generating` 상태로 같은 도서의 중복 요약 실행을
  방지합니다.
- AI 호출 중에는 DB 트랜잭션을 유지하지 않습니다.
- AI 호출 또는 결과 저장 실패 시 `generating=false`,
  `summaryDirty=true`로 복구해 재시도할 수 있게 합니다.
- 처리 중 새 리뷰가 등록되면 완료된 요약 이후에도 `summaryDirty=true`를
  유지합니다.

---

## 8. 데이터 모델

### `book_review`

| 컬럼 | 타입 | 제약 및 설명 |
|---|---|---|
| `id` | BIGINT | 리뷰 ID |
| `book_id` | BIGINT | `books.id` 참조 |
| `reviewer_id` | VARCHAR(100) | 작성자 식별값 |
| `rating` | INTEGER | 1~5 |
| `content` | VARCHAR(2000) | 리뷰 내용 |
| `created_at` | TIMESTAMPTZ | 등록 시각 |
| `updated_at` | TIMESTAMPTZ | 수정 시각 |

`(book_id, reviewer_id)`에는 유일 제약 조건이 적용됩니다.

### `book_review_summary`

도서별 통계와 AI 요약 상태를 한 행으로 저장합니다.

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `book_id` | BIGINT | 도서별 유일 |
| `review_count` | BIGINT | 전체 리뷰 수 |
| `average_rating` | NUMERIC(3,2) | 평균 평점 |
| `rating_1_count` ~ `rating_5_count` | BIGINT | 별점별 리뷰 수 |
| `review_summary` | TEXT | AI 리뷰 요약 |
| `last_summarized_count` | BIGINT | 마지막 요약에 반영된 리뷰 수 |
| `summary_dirty` | BOOLEAN | 요약 갱신 필요 여부 |
| `generating` | BOOLEAN | 요약 생성 진행 여부 |
| `last_reviewed_at` | TIMESTAMPTZ | 최근 리뷰 수정 시각 |
| `last_summarized_at` | TIMESTAMPTZ | 마지막 요약 반영 시각 |
| `version` | BIGINT | 낙관적 잠금 버전 |

---

## 9. 설정

```properties
# AI 요약을 시작할 최소 리뷰 수
app.review.min-count-for-summary=5

# RabbitMQ 기반 AI 리뷰 요약 활성화
app.rabbitmq.review-summary.enabled=true

spring.rabbitmq.host=s4.java21.net
spring.rabbitmq.port=5672
spring.rabbitmq.username=team4
spring.rabbitmq.password=${RABBITMQ_PASSWORD}
spring.rabbitmq.virtual-host=/team4

rabbitmq.exchange.review-summary=team4-library-review
rabbitmq.queue.review-summary=team4-library-review-summary
rabbitmq.routing-key.review-summary=review.summary
rabbitmq.dlx.review-summary=team4-library-review-dlx
rabbitmq.dlq.review-summary=team4-library-review-summary-dlq
rabbitmq.dlq-routing-key.review-summary=review.summary.dlq
```

`RABBITMQ_PASSWORD`는 저장소에 커밋하지 않고 실행 환경의 환경변수로
설정합니다.

Consumer 재시도 횟수를 모두 소진한 메시지는 DLQ로 전달됩니다.

---

## 10. 테스트

API 계약 테스트:

```bash
mvn -Dtest=ReviewApiControllerTest test
```

리뷰 통계, AI 요약 및 메시징 테스트:

```bash
mvn \
  -Dtest=ReviewStatisticsIntegrationTest,ReviewAiSummaryIntegrationTest,ReviewSummaryMessagingTest \
  test
```

전체 테스트:

```bash
mvn test
```

주요 검증 항목:

- 리뷰 등록 `201 Created`, `Location` 헤더 및 응답 DTO
- 잘못된 요청의 JSON 오류 응답
- 리뷰 목록 페이징 응답
- 리뷰 통계 및 AI 요약 응답
- 리뷰 생성 후 통계 자동 갱신
- 최초 전체 요약과 이후 누적 요약
- RabbitMQ Producer와 Consumer 연결
- 실패 메시지의 재시도 및 DLQ 전달 설정

---

## 11. RAG 검색 연동

키워드 및 벡터 검색 Repository는 `book_review_summary`를 LEFT JOIN하여 다음
값을 `BookSearchResponse`에 함께 반환합니다.

| 필드 | 설명 |
|---|---|
| `reviewCount` | 도서의 전체 리뷰 수 |
| `averageRating` | 평균 평점 |
| `reviewSummary` | 생성된 AI 리뷰 요약 |

따라서 리뷰가 없는 도서도 검색 결과에서 제외되지 않습니다.

RAG 검색에서는 `RagContextBuilder`가 검색된 도서마다 리뷰 정보를 LLM
컨텍스트에 추가합니다.

```text
### 도서 1
- ID: 10
- 제목: 자바 입문
- 리뷰 수: 12개
- 평균 평점: 4.50/5.00
- AI 리뷰 요약: 설명이 쉽고 입문자에게 적합하다는 평가가 많습니다.
```

반영 규칙:

- 리뷰 수가 1개 이상일 때만 리뷰 수를 추가합니다.
- 평균 평점이 존재할 때만 평균 평점을 추가합니다.
- AI 리뷰 요약이 존재할 때만 요약을 추가합니다.
- AI 리뷰 요약은 최대 300자로 제한합니다.
- 리뷰 정보는 최종 RAG 화면의 별도 응답 필드가 아니라 추천 관련도와 추천
  이유를 생성하는 근거로 사용됩니다.

전체 흐름:

```text
리뷰 등록
→ 리뷰 통계 및 AI 요약 저장
→ 키워드·벡터 검색 결과에 리뷰 정보 결합
→ RagSearchStrategy가 상위 후보 선별
→ RagContextBuilder가 리뷰 정보를 컨텍스트에 포함
→ LLM이 추천 관련도와 추천 이유 생성
```

주의:

- 리뷰 통계와 요약은 비동기로 생성되므로 등록 직후 RAG에는 이전 값이 사용될
  수 있습니다.
- 기존 Caffeine 또는 시맨틱 캐시가 Hit하면 리뷰 등록 전 생성된 추천 결과가
  캐시 만료 전까지 반환될 수 있습니다.

관련 테스트:

```bash
mvn -Dtest=ReviewStatisticsIntegrationTest,RagContextBuilderTest test
```

---

## 12. 현재 제약 사항

- 리뷰 수정 및 삭제 API는 제공하지 않습니다.
- 개별 리뷰 조회 API는 제공하지 않습니다.
- 인증 기능과 연결되어 있지 않아 `reviewerId`를 요청 본문으로 받습니다.
- 존재하지 않는 도서와 중복 리뷰도 현재는 모두 `400 Bad Request`로
  반환합니다.
- 비동기 작업 완료를 알리는 별도 상태 조회 또는 푸시 API는 없습니다.
- 리뷰 변경 시 기존 RAG 추천 캐시를 즉시 무효화하지 않습니다.
- RAG 최종 화면 DTO에는 리뷰 수, 평균 평점, AI 리뷰 요약을 직접 노출하지
  않습니다.
- 텔레그램 알림은 구현되어 있지 않습니다.
