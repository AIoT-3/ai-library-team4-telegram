# AI Library Platform

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.10-brightgreen)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/technologies/downloads/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-pgvector-orange)](https://github.com/pgvector/pgvector)

공공 도서 데이터를 활용해 키워드 검색, 벡터 검색, 하이브리드 검색, RAG 기반 AI 추천으로 발전시키는 Spring Boot 학습 프로젝트입니다.

## 1. 기술 스택

- Java 21
- Spring Boot 3.5.10
- Spring Data JPA, QueryDSL
- PostgreSQL, pgvector
- RabbitMQ
- Spring AI
- Ollama `qwen2.5:latest`: RAG 추천 생성
- OpenAI 호환 BGE-M3 서버: 질문·도서 임베딩
- Caffeine: 동일 질문 L1 로컬 캐시
- Thymeleaf, Bootstrap, Tabler
- JUnit 5, Mockito, AssertJ

## 2. 주요 기능

### 일반 도서 검색

- 키워드 검색
- 의미 기반 벡터 검색
- 키워드와 벡터 결과를 RRF로 결합하는 하이브리드 검색
- 검색 방식별 Strategy 패턴

### RAG 도서 추천

- 질문 임베딩 생성
- PostgreSQL/pgvector 시맨틱 캐시 조회
- 하이브리드 검색으로 후보 100권 확보
- RRF 점수 필터링 및 상위 5권 선별
- 도서 설명과 AI 리뷰 요약을 각각 최대 300자로 제한한 컨텍스트 생성
- 리뷰 수, 평균 평점, AI 리뷰 요약을 추천 판단 근거로 사용
- Ollama를 이용한 추천 결과 생성
- 실제 검색 결과에 포함된 도서 ID만 허용
- AI가 빈 배열을 반환하면 검색 상위 도서를 fallback으로 제공

### 리뷰 및 AI 리뷰 요약

- 도서별 리뷰 등록과 페이징 조회
- 동일 사용자의 동일 도서 중복 리뷰 방지
- 평균 평점과 별점별 리뷰 수 비동기 집계
- RabbitMQ 기반 AI 리뷰 누적 요약
- 리뷰 통계와 AI 리뷰 요약을 일반 검색 결과 및 RAG 컨텍스트에 반영
- AI 요약 실패 메시지 재시도 및 DLQ 처리

### Telegram RAG 검색 및 피드백

- Telegram Long Polling 기반 자연어 RAG 검색
- 도서 표지, AI 관련도와 추천 사유 전송
- 도서별 GOOD/BAD Inline Keyboard 피드백
- 검색 세션 기반 중복 방지와 GOOD/BAD 변경
- 도서별·검색어별·최근·사용자별 피드백 통계 API
- 피드백 5건 이상인 도서에 제한된 RRF 보너스 적용
- LLM Context와 Prompt에 피드백 통계 반영

### 캐시

- Caffeine: 문자열이 동일한 질문의 최종 추천 결과 캐시
- PostgreSQL/pgvector: 의미가 유사한 질문의 추천 결과 캐시
- 유사도 기준: 코사인 유사도 `0.98` 이상
- TTL: 30분
- 만료 캐시 주기적 삭제
- 인기 질문 비동기 웜업

## 3. 웹 엔드포인트와 JSON API

도서 검색과 RAG 추천은 Thymeleaf 화면을 반환합니다. 리뷰 기능은 별도의 JSON
API를 제공합니다.

### 3.1. 일반 도서 검색

```http
GET /
```

요청 파라미터:

| 이름 | 타입 | 필수 | 설명 |
|---|---|---:|---|
| `keyword` | String | X | 검색어 |
| `isbn` | String | X | ISBN 조건 |
| `searchType` | String | X | `keyword`, `vector`, `hybrid` |
| `page` | Integer | X | 0부터 시작하는 페이지 번호 |
| `size` | Integer | X | 페이지 크기, 기본 24 |

예시:

```bash
curl "http://localhost:8080/?keyword=스프링&searchType=hybrid&page=0&size=24"
```

응답 화면:

```text
templates/index/index.html
```

처리 흐름:

```text
BookSearchController
→ BookSearchService
→ SearchStrategy 선택
→ 검색 결과 Page 반환
→ index/index.html 렌더링
```

### 3.2. AI 도서 추천

```http
GET /rag/recommend
```

요청 파라미터:

| 이름 | 타입 | 필수 | 설명 |
|---|---|---:|---|
| `question` | String | O | 자연어 도서 추천 질문 |

예시:

```bash
curl "http://localhost:8080/rag/recommend?question=스프링%20입문서%20추천"
```

응답 화면:

```text
templates/rag/result.html
```

화면 표시 정보:

- 도서 표지
- 제목
- 저자
- 출판사
- AI 관련도 점수
- 추천 이유

리뷰 수, 평균 평점, AI 리뷰 요약은 최종 화면 DTO에 직접 노출되지 않습니다.
이 값들은 검색 후보와 함께 LLM 컨텍스트에 전달되어 관련도와 추천 이유를
생성하는 근거로 사용됩니다.

처리 흐름:

```text
BookRagController
→ BookRagService
→ 질문 임베딩 생성
→ 시맨틱 캐시 조회
├─ Hit: 캐시 추천 반환
└─ Miss
   → RagSearchStrategy
   → 검색 결과에 리뷰 통계·AI 리뷰 요약 결합
   → RagContextBuilder가 리뷰 정보를 LLM 컨텍스트에 포함
   → RagRecommendationGenerator
   → Ollama 호출
   → PostgreSQL 시맨틱 캐시 저장
→ BookRagViewService
→ 실제 도서 정보 결합
→ rag/result.html 렌더링
```

### 3.3. 리뷰 등록

```http
POST /api/reviews
Content-Type: application/json
```

요청:

```json
{
  "bookId": 10,
  "reviewerId": "member-1",
  "rating": 5,
  "content": "설명이 이해하기 쉽고 예제가 좋습니다."
}
```

성공 응답:

```http
HTTP/1.1 201 Created
Location: /api/reviews/25
```

```json
{
  "reviewId": 25
}
```

리뷰 저장 이후 통계 집계와 AI 요약은 비동기로 실행됩니다.

### 3.4. 리뷰 목록 조회

```http
GET /api/books/{bookId}/reviews?page=0&size=10&sort=updatedAt,desc
```

응답:

```json
{
  "reviews": [
    {
      "id": 25,
      "bookId": 10,
      "reviewerId": "member-1",
      "rating": 5,
      "content": "설명이 이해하기 쉽고 예제가 좋습니다.",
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

### 3.5. 리뷰 통계 및 AI 요약 조회

```http
GET /api/books/{bookId}/review-summary
```

응답:

```json
{
  "bookId": 10,
  "reviewCount": 5,
  "averageRating": 4.40,
  "rating1Count": 0,
  "rating2Count": 0,
  "rating3Count": 1,
  "rating4Count": 1,
  "rating5Count": 3,
  "reviewSummary": "설명이 쉬워 입문자에게 적합하다는 평가가 많습니다.",
  "summaryDirty": false,
  "generating": false,
  "lastReviewedAt": "2026-06-23T10:00:00+09:00",
  "lastSummarizedAt": "2026-06-23T10:00:00+09:00"
}
```

상세 요청 검증, 오류 응답, 상태 필드 설명은
[리뷰 및 AI 리뷰 요약 API](review.md)를 참고합니다.

### 3.6. 검색 피드백 통계 API

```http
GET /api/admin/feedback/book/{bookId}/stats
GET /api/admin/feedback/stats?query=...
GET /api/admin/feedback/recent?days=7
GET /api/admin/feedback/user/{chatId}
```

도서별·검색어별 GOOD/BAD 개수, 긍정 비율과 피드백 점수를 조회합니다.
최근 피드백 조회 기간은 1~30일입니다.

데이터 모델, 응답 형식, Telegram Callback과 RAG 반영 정책은
[Telegram Bot 연동](telegram.md)을 참고합니다.

## 4. 검색 Strategy 구조

```text
SearchStrategy
├─ KeywordSearchStrategy
├─ VectorSearchStrategy
├─ HybridSearchStrategy
└─ RagSearchStrategy
```

`BookSearchService`는 요청의 `SearchType`에 맞는 Strategy를 선택하는 검색 진입점입니다.

| 클래스 | 지원 타입 | 역할 |
|---|---|---|
| `KeywordSearchStrategy` | `KEYWORD` | 문자열 조건 기반 검색 |
| `VectorSearchStrategy` | `VECTOR` | 임베딩 유사도 기반 검색 |
| `HybridSearchStrategy` | `HYBRID` | 키워드와 벡터 검색 실행 |
| `RagSearchStrategy` | `RAG` | RAG 프롬프트에 전달할 상위 도서 선별 |

### 하이브리드 검색

```text
키워드 검색 결과
       +
벡터 검색 결과
       ↓
RrfFusionService
       ↓
RRF 점수 내림차순 결과
```

RRF 점수:

```text
score = 1 / (RRF_K + rank)
RRF_K = 60
```

한 도서가 키워드와 벡터 검색에 모두 포함되면 두 점수가 합산됩니다.

### RAG Top-K 정책

| 설정 | 값 | 설명 |
|---|---:|---|
| Retrieval K | 100 | 하이브리드 검색 후보 수 |
| RRF 임계값 | 0.02 | 관련성이 낮은 후보 제거 |
| Rerank K | 5 | LLM에 전달할 최대 도서 수 |

임계값을 통과한 도서가 없다면 RRF 점수가 높은 상위 5권을 fallback으로 사용합니다.

## 5. RAG 구성요소

### `BookRagService`

RAG 전체 실행 순서만 조율합니다.

```text
입력 검증
→ 임베딩 생성
→ 캐시 조회
→ RAG 검색
→ AI 추천 생성
→ 캐시 저장
```

### `RagRecommendationGenerator`

- 검색 결과를 컨텍스트로 변환
- 프롬프트 생성
- Ollama 호출
- JSON 응답 파싱
- 검색 결과에 포함된 도서 ID만 허용
- 최대 5권 제한
- AI 추천이 비어 있으면 검색 결과 기반 fallback 생성

### `RagContextBuilder`

- ID, 제목, 저자, 출판사, 내용, 검색 점수 포함
- 리뷰가 있으면 리뷰 수와 평균 평점 포함
- 생성된 AI 리뷰 요약이 있으면 최대 300자까지 포함
- 도서 내용 최대 300자
- 불필요한 토큰 증가 방지

생성되는 컨텍스트 예시:

```text
### 도서 1
- ID: 10
- 제목: 자바 입문
- 저자: 홍길동
- 출판사: 테스트 출판사
- 내용: 자바 기초를 설명하는 책...
- 벡터 유사도: 87.5%
- 하이브리드 종합 점수: 0.0325
- 리뷰 수: 12개
- 평균 평점: 4.50/5.00
- AI 리뷰 요약: 설명이 쉽고 입문자에게 적합하다는 평가가 많습니다.
```

리뷰 정보가 없는 도서는 리뷰 관련 행을 컨텍스트에서 생략합니다.

### `PromptTemplate`

Ollama에 다음 규칙을 전달합니다.

- 입력 도서만 추천
- 입력의 실제 ID를 그대로 사용
- 관련도 0~100
- 최대 5권
- 순수 JSON 배열 반환
- 적절한 도서가 없으면 `[]` 반환

### `JsonParser`

- 코드 블록이 포함된 JSON 배열 추출
- 관련도 내림차순 정렬
- 중복 ID 중 높은 관련도 유지
- 잘못된 점수와 추천 이유 검증
- RAG에서는 `id=0`과 입력에 없는 ID 제거

## 6. AI 모델 구성

### 채팅 모델

```java
@Qualifier("ollamaChatModel")
```

설정:

```properties
spring.ai.ollama.base-url=http://ollama.example.com
spring.ai.ollama.chat.options.model=qwen2.5:latest
spring.ai.ollama.chat.options.temperature=0.3
```

### 임베딩 모델

```java
@Qualifier("openAiEmbeddingModel")
```

OpenAI 호환 API 형식의 BGE-M3 임베딩 서버를 사용합니다.

```properties
spring.ai.openai.base-url=https://embedding.example.com
spring.ai.openai.api-key=${EMBEDDING_API_KEY:dummy}
spring.ai.openai.embedding.options.model=bge-m3
```

Ollama starter도 임베딩 빈을 생성하므로 `EmbeddingService`에서 `openAiEmbeddingModel`을 명시해 충돌을 방지합니다.

## 7. 캐시 구조

### 7.1. Caffeine L1 캐시

적용 위치:

```java
BookRagService.recommendBooks(String question)
```

설정:

| 항목 | 값 |
|---|---:|
| 캐시 이름 | `bookRecommendations` |
| TTL | 30분 |
| 최대 항목 | 500 |
| 빈 결과 캐시 | 저장하지 않음 |

특징:

- 질문 문자열이 정확히 같을 때 Hit
- JVM 메모리 사용
- 애플리케이션 재시작 시 초기화

### 7.2. PostgreSQL 시맨틱 캐시

엔티티:

```text
BookSearchCache
```

테이블:

```text
book_search_cache
```

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGSERIAL | 캐시 ID |
| `query` | VARCHAR(500) | 원본 질문 |
| `query_embedding` | vector(1024) | 질문 임베딩 |
| `result` | TEXT | 추천 결과 JSON |
| `created_at` | TIMESTAMPTZ | 생성 시각 |
| `last_accessed_at` | TIMESTAMPTZ | 마지막 Hit 시각 |
| `access_count` | INTEGER | Hit 횟수 |
| `ttl_seconds` | INTEGER | 유효 시간 |

조회 조건:

```sql
생성 시각 + TTL > 현재 시각
AND 코사인 유사도 >= 0.98
ORDER BY 코사인 거리
LIMIT 1
```

pgvector 코사인 거리 연산자:

```sql
<=>
```

유사도 변환:

```sql
1.0 - cosine_distance
```

### 7.3. HNSW 인덱스

```sql
CREATE INDEX idx_book_search_cache_embedding
    ON book_search_cache
    USING hnsw (query_embedding vector_cosine_ops);
```

캐시가 많아졌을 때 모든 벡터를 순차 비교하지 않고 가까운 후보를 빠르게 탐색하기 위한 근사 최근접 이웃 인덱스입니다.

DDL:

```text
src/main/resources/db/book-search-cache.sql
```

### 7.4. 만료 캐시 정리

`SemanticCacheCleanupScheduler`가 기본 5분마다 만료 캐시를 삭제합니다.

```properties
cache.semantic.cleanup-delay-ms=300000
```

### 7.5. 캐시 웜업

`BookSearchEventListener`는 애플리케이션 준비 완료 이벤트를 받아 인기 질문을 미리 실행합니다.

```text
ApplicationReadyEvent
→ @Async
→ PopularQueries 순회
→ BookRagService.recommendBooks()
→ Caffeine 및 PostgreSQL 캐시 저장
```

기본 인기 질문:

- 자바 책 추천
- 파이썬 입문책
- 데이터베이스 공부책
- 스프링 부트 교재
- 알고리즘 문제집
- 프론트엔드 개발책
- 인공지능 입문
- C언어 기초

`@Async`를 사용하므로 웜업 완료를 기다리지 않고 서버가 사용자 요청을 처리할 수 있습니다.

## 8. 클래스별 역할

### 검색

| 파일 | 역할 |
|---|---|
| `BookSearchService.java` | SearchType에 맞는 Strategy 선택 |
| `SearchStrategy.java` | 검색 Strategy 공통 계약 |
| `KeywordSearchStrategy.java` | 키워드 검색 |
| `VectorSearchStrategy.java` | 벡터 검색 |
| `HybridSearchStrategy.java` | 키워드·벡터 검색 실행 |
| `RagSearchStrategy.java` | RRF 필터링, Retrieval/Rerank K 적용 |
| `RrfFusionService.java` | RRF 점수 계산, 중복 병합, 정렬 |

### RAG

| 파일 | 역할 |
|---|---|
| `BookRagService.java` | RAG 실행 순서 조율 |
| `RagRecommendationGenerator.java` | 프롬프트, LLM 호출, 응답 검증 |
| `RagContextBuilder.java` | 도서 목록을 LLM 컨텍스트로 변환 |
| `PromptTemplate.java` | AI 프롬프트 규칙 |
| `BookAiService.java` | Ollama 호출 및 지연 로깅 |
| `JsonParser.java` | AI JSON 응답 파싱·검증 |
| `TokenEstimator.java` | 입력 토큰 수 근사 추정 |

### 시맨틱 캐시

| 파일 | 역할 |
|---|---|
| `BookSearchCache.java` | PostgreSQL 캐시 엔티티 |
| `BookSearchCacheRepository.java` | JPA CRUD 저장소 |
| `BookSearchCacheRepositoryCustom.java` | pgvector 조회 계약 |
| `BookSearchCacheRepositoryImpl.java` | 유사도 조회와 만료 삭제 SQL |
| `SemanticCacheService.java` | 캐시 조회·저장 및 접근 통계 |
| `RecommendationCacheCodec.java` | 추천 목록과 JSON 변환 |
| `SemanticCacheCleanupScheduler.java` | 만료 캐시 주기적 정리 |
| `CacheConfig.java` | Caffeine L1 캐시 설정 |

### 리뷰 및 AI 요약

| 파일 | 역할 |
|---|---|
| `ReviewApiController.java` | 리뷰 등록, 목록, 통계 및 AI 요약 JSON API |
| `ReviewService.java` | 리뷰 저장과 생성 이벤트 발행 |
| `ReviewStatisticsService.java` | 리뷰 통계 재집계와 AI 요약 이벤트 발행 |
| `ReviewAiSummaryService.java` | AI 리뷰 요약 실행 흐름 조율 |
| `ReviewSummaryStateService.java` | 요약 전후 상태와 동시성 관리 |
| `ReviewSummaryGenerator.java` | 기존 요약과 신규 리뷰를 사용한 누적 요약 |
| `ReviewSummaryMessageProducer.java` | RabbitMQ 요약 메시지 발행 |
| `ReviewSummaryMessageListener.java` | 메시지 수신 후 AI 요약 실행 |
| `ReviewSummaryRabbitConfig.java` | Exchange, Queue, DLX, DLQ 구성 |

### 웹 화면

| 파일 | 역할 |
|---|---|
| `BookSearchController.java` | 일반 검색 화면 |
| `BookRagController.java` | AI 추천 화면 |
| `BookRagViewService.java` | 추천 ID와 실제 도서 정보 결합 |
| `BookRagRecommendationView.java` | 추천 결과 화면 DTO |
| `ReviewApiController.java` | 리뷰 JSON API |
| `BookReviewController.java` | 도서별 리뷰 화면 |
| `templates/index/index.html` | 일반 검색 및 AI 질문 입력 |
| `templates/rag/result.html` | AI 추천 결과 |
| `templates/review/reviews.html` | 리뷰 작성, 목록, 통계 및 AI 요약 화면 |

### 이벤트

| 파일 | 역할 |
|---|---|
| `BookSearchEventListener.java` | 시작 시 인기 질문 비동기 웜업 |
| `PopularQueries.java` | 웜업 질문 목록 |
| `ReviewCreatedEventListener.java` | 리뷰 저장 커밋 후 통계 갱신 |
| `ReviewAiSummaryEventListener.java` | 통계 저장 커밋 후 RabbitMQ 메시지 발행 |

## 9. PostgreSQL `team4-library` / `jm` 스키마

### 9.1. 접속 기준

현재 애플리케이션이 사용하는 PostgreSQL 기준:

| 항목 | 값 |
|---|---|
| Host | `s3.java21.net` |
| Port | `8000` |
| Database | `team4-library` |
| User | `team4` |
| 기본 Schema | `jm` |
| 보조 Schema | `public` |

Datasource URL:

```properties
spring.datasource.url=jdbc:postgresql://s3.java21.net:8000/team4-library?stringtype=unspecified&currentSchema=jm,public
spring.datasource.username=team4
```

DB 비밀번호는 문서나 Git에 저장하지 않고 실행 환경에서 관리합니다.

### 9.2. Entity와 테이블 매핑

| Java Entity | PostgreSQL 테이블 | 역할 |
|---|---|---|
| `Book` | `jm.books` | 도서 원본 정보와 임베딩 |
| `BookSearchCache` | `jm.book_search_cache` | 질문 임베딩과 AI 추천 JSON 캐시 |
| `BookReview` | `jm.book_review` | 사용자가 작성한 평점과 리뷰 |
| `BookReviewSummary` | `jm.book_review_summary` | 도서별 리뷰 통계와 AI 요약 |
| `BookSearchSession` | `jm.book_search_session` | Telegram 검색 1회의 사용자와 검색어 |
| `SearchFeedback` | `jm.book_search_feedback` | 검색 결과 도서의 GOOD/BAD 피드백 |

DTO, Service, Repository는 테이블이 아닙니다. `@Entity`가 선언된 클래스만
JPA를 통해 실제 테이블과 매핑됩니다.

### 9.3. 전체 ERD

```text
┌──────────────────────────────────┐
│             books                │
├──────────────────────────────────┤
│ id PK                            │
│ isbn UNIQUE                      │
│ title, author_name               │
│ publisher_name, image_url        │
│ book_content, embedding          │
│ created_at, updated_at           │
└──────┬────────────┬──────────────┘
       │ 1          │ 1
       │ :          │ :
       │ N          │ 0..1
┌──────▼─────────┐  ┌─────────────▼─────────────┐
│  book_review   │  │   book_review_summary     │
├────────────────┤  ├───────────────────────────┤
│ id PK          │  │ id PK                     │
│ book_id FK     │  │ book_id FK, UNIQUE        │
│ reviewer_id    │  │ review_count              │
│ rating         │  │ average_rating            │
│ content        │  │ rating_1_count ~ 5_count  │
│ created_at     │  │ review_summary            │
│ updated_at     │  │ summary state/timestamps  │
└────────────────┘  └───────────────────────────┘

┌──────────────────────────────┐
│     book_search_session      │
├──────────────────────────────┤
│ id PK                        │
│ chat_id                      │
│ query                        │
│ created_at                   │
└──────────────┬───────────────┘
               │ 1
               │ N
┌──────────────▼───────────────────────┐
│        book_search_feedback          │
├──────────────────────────────────────┤
│ id PK                                │
│ search_session_id FK                 │
│ book_id FK ───────────────── books   │
│ type (GOOD/BAD)                      │
│ created_at, updated_at               │
│ UNIQUE(search_session_id, book_id)   │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│          book_search_cache           │
├──────────────────────────────────────┤
│ id PK                                │
│ query                                │
│ query_embedding vector(1024)         │
│ result JSON text                     │
│ created_at, last_accessed_at         │
│ access_count, ttl_seconds            │
└──────────────────────────────────────┘
```

`book_search_cache`는 도서를 FK로 직접 참조하지 않고, 추천 결과를 JSON
문자열로 저장합니다.

### 9.4. 테이블 구조

#### `jm.books`

| 컬럼 그룹 | 주요 컬럼 | 설명 |
|---|---|---|
| 식별 | `id`, `isbn`, `source_sequence_no` | 내부 ID, ISBN, 원본 CSV 순번 |
| 서지 | `title`, `volume_title`, `subtitle` | 제목 정보 |
| 저자·출판 | `author_name`, `author_substance_name`, `publisher_name` | 저자와 출판사 |
| 날짜·가격 | `first_publish_date`, `edition_publish_date`, `price` | 출판일과 가격 |
| 콘텐츠 | `image_url`, `book_content`, `kdc_name` | 표지, 설명, 분류 |
| 상태 | `internet_bookstore_book_exists`, `portal_site_book_exists`, `isbn_no` | 외부 데이터 상태 |
| AI | `embedding vector(1024)` | 도서 검색 임베딩 |
| 감사 | `created_at`, `updated_at` | 생성·수정 시각 |

주요 제약:

- `id` PK
- `isbn` UNIQUE, NOT NULL
- `idx_book_isbn` 인덱스

#### `jm.book_search_cache`

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGSERIAL | 캐시 ID |
| `query` | VARCHAR(500) | 사용자 질문 |
| `query_embedding` | vector(1024) | 질문 임베딩 |
| `result` | TEXT | `BookAiRecommendationResponse` JSON |
| `created_at` | TIMESTAMPTZ | 생성 시각 |
| `last_accessed_at` | TIMESTAMPTZ | 마지막 Hit 시각 |
| `access_count` | INTEGER | Hit 횟수 |
| `ttl_seconds` | INTEGER | 유효 시간 |

주요 인덱스·제약:

- HNSW `vector_cosine_ops` 인덱스
- `created_at` 인덱스
- `ttl_seconds > 0` CHECK

#### `jm.book_review`

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGSERIAL | 리뷰 ID |
| `book_id` | BIGINT | `books.id` FK |
| `reviewer_id` | VARCHAR(100) | 작성자 식별값 |
| `rating` | INTEGER | 1~5 평점 |
| `content` | VARCHAR(2000) | 리뷰 내용 |
| `created_at` | TIMESTAMPTZ | 최초 작성 시각 |
| `updated_at` | TIMESTAMPTZ | 마지막 수정 시각 |

주요 제약:

- `UNIQUE(book_id, reviewer_id)`
- `CHECK(rating BETWEEN 1 AND 5)`
- `(book_id, created_at DESC)` 인덱스

#### `jm.book_review_summary`

| 컬럼 그룹 | 주요 컬럼 | 설명 |
|---|---|---|
| 식별 | `id`, `book_id` | 도서별 통계 ID와 FK |
| 집계 | `review_count`, `average_rating` | 전체 리뷰 수와 평균 평점 |
| 별점 | `rating_1_count` ~ `rating_5_count` | 별점별 리뷰 수 |
| AI | `review_summary` | AI 리뷰 요약 |
| 증분 상태 | `last_summarized_count`, `summary_dirty`, `generating` | 누적 요약 상태 |
| 시간 | `last_reviewed_at`, `last_summarized_at` | 최근 리뷰·요약 시각 |
| 동시성 | `version` | 낙관적 잠금 버전 |

주요 제약:

- `book_id` UNIQUE
- `books.id` FK

#### `jm.book_search_session`

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGSERIAL | 검색 세션 ID |
| `chat_id` | BIGINT | Telegram chat ID |
| `query` | VARCHAR(500) | 검색 질문 |
| `created_at` | TIMESTAMPTZ | 검색 시각 |

주요 제약:

- 공백 검색어 방지 CHECK
- `(chat_id, created_at DESC)` 인덱스

#### `jm.book_search_feedback`

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGSERIAL | 피드백 ID |
| `search_session_id` | BIGINT | `book_search_session.id` FK |
| `book_id` | BIGINT | `books.id` FK |
| `type` | VARCHAR(20) | `GOOD` 또는 `BAD` |
| `created_at` | TIMESTAMPTZ | 최초 생성 시각 |
| `updated_at` | TIMESTAMPTZ | GOOD/BAD 변경 시각 |

주요 제약:

- `UNIQUE(search_session_id, book_id)`
- `CHECK(type IN ('GOOD', 'BAD'))`
- 검색 세션 삭제 시 `ON DELETE CASCADE`
- `(book_id, type)` 및 `(created_at DESC)` 인덱스

### 9.5. 실제 DB 구조 확인

`psql` 접속:

```bash
psql -h s3.java21.net -p 8000 -U team4 -d team4-library
```

접속 후:

```sql
SET search_path TO jm, public;

\dt
\d books
\d book_search_cache
\d book_review
\d book_review_summary
\d book_search_session
\d book_search_feedback
```

Entity와 실제 테이블이 맞는지는 애플리케이션 시작 시 다음 설정으로 검증합니다.

```properties
spring.jpa.hibernate.ddl-auto=validate
```

## 10. 실행 방법

### 요구사항

- JDK 21
- Maven
- PostgreSQL 18 또는 호환 버전
- pgvector extension
- RabbitMQ
- Ollama 서버
- BGE-M3 임베딩 서버

### PostgreSQL 캐시 테이블 생성

```bash
psql -h <DB_HOST> -p <DB_PORT> -U <DB_USER> -d <DB_NAME> -W
```

```sql
SET search_path TO <SCHEMA>, public;
\i '/absolute/path/to/src/main/resources/db/book-search-cache.sql'
```

확인:

```sql
\d book_search_cache
```

리뷰 테이블은 다음 DDL로 생성합니다.

```text
src/main/resources/db/book-review.sql
```

RabbitMQ 기반 AI 리뷰 요약에는 다음 환경변수가 필요합니다.

```properties
RABBITMQ_PASSWORD=<password>
```

관련 설정:

```properties
app.rabbitmq.review-summary.enabled=true
app.review.min-count-for-summary=5
```

### 애플리케이션 실행

```bash
mvn spring-boot:run
```

접속:

```text
http://localhost:8080
```

## 11. 동작 검증

### 캐시 저장 확인

첫 번째 질문을 실행한 뒤:

```sql
SELECT id,
       query,
       access_count,
       ttl_seconds,
       created_at
FROM book_search_cache
ORDER BY id DESC;
```

### 시맨틱 캐시 Hit 확인

30분 안에 표현만 다른 유사 질문을 요청합니다.

예:

```text
첫 질문: 자바 책 추천
다음 질문: 자바 도서 추천
```

확인:

```sql
SELECT id,
       query,
       access_count,
       last_accessed_at
FROM book_search_cache
ORDER BY id DESC;
```

정상이라면 새 행 대신 기존 행의 `access_count`가 증가합니다.

주요 로그:

```text
[시맨틱 캐시 Miss]
[시맨틱 캐시 Hit]
[RAG Top-K] Retrieval 100권 → Rerank 5권
[RAG Context] books=5, characters=..., estimatedTokens=...
AI 호출 시작
AI 호출 완료
```

### 리뷰 정보가 RAG에 반영되는지 확인

리뷰 등록 후 통계와 AI 요약 생성이 완료되면 다음 순서로 확인합니다.

```text
POST /api/reviews
→ GET /api/books/{bookId}/review-summary
→ GET /rag/recommend?question=...
```

`review-summary` 응답에서 리뷰 수, 평균 평점, AI 요약을 확인합니다. RAG 실행
로그의 컨텍스트 크기가 변경되고, `RagContextBuilderTest`에서 해당 값이
프롬프트 컨텍스트에 포함되는지를 검증합니다.

## 12. 테스트

전체 테스트:

```bash
mvn test
```

컴파일:

```bash
mvn -DskipTests compile
```

주요 테스트:

| 테스트 | 검증 내용 |
|---|---|
| `BookRagServiceCacheTest` | 동일 질문 Caffeine Hit |
| `BookRagSemanticCacheIntegrationTest` | 유사 질문 캐시 흐름 |
| `SemanticCacheServiceTest` | DB 캐시 Hit/Miss/저장 |
| `BookSearchCacheTest` | 접근 횟수와 임베딩 방어 복사 |
| `RagSearchStrategyTest` | RRF 필터, Top-K, fallback |
| `RrfFusionServiceTest` | RRF 점수 병합 |
| `RagContextKComparisonTest` | K별 컨텍스트·추정 토큰 비교 |
| `JsonParserTest` | AI JSON 검증과 허용 ID 필터 |
| `BookRagViewServiceTest` | 추천 결과와 도서 정보 결합 |
| `BookSearchEventListenerTest` | 인기 질문 전체 웜업 |
| `ReviewApiControllerTest` | 리뷰 JSON API 요청·응답 |
| `ReviewStatisticsIntegrationTest` | 리뷰 통계와 검색 DTO 결합 |
| `ReviewAiSummaryIntegrationTest` | 최초 및 누적 AI 리뷰 요약 |
| `ReviewSummaryMessagingTest` | RabbitMQ Producer와 Consumer |
| `RagContextBuilderTest` | 리뷰 통계와 AI 요약의 RAG 컨텍스트 반영 |

## 13. 현재 제약사항

- Ollama 응답 지연은 서버 상태와 모델 크기에 영향을 받습니다.
- 토큰 수는 문자열 길이 기반 근사값이며 실제 과금 토큰과 다를 수 있습니다.
- Caffeine 캐시는 애플리케이션 재시작 시 초기화됩니다.
- 시맨틱 캐시는 PostgreSQL에 유지됩니다.
- HNSW는 근사 검색이므로 완전 탐색과 항상 동일한 결과를 보장하지는 않습니다.
- RRF `0.02`를 통과한 도서가 없으면 상위 검색 결과를 fallback으로 사용합니다.
- Ollama가 `[]` 또는 잘못된 ID를 반환하면 검색 상위 도서를 fallback 추천합니다.
- 리뷰 통계와 AI 요약은 비동기로 갱신되므로 리뷰 등록 직후 RAG에는 이전 값이
  사용될 수 있습니다.
- 이미 Caffeine 또는 시맨틱 캐시에 저장된 RAG 추천은 리뷰가 추가되어도 캐시
  만료 전까지 다시 생성되지 않습니다.
- RAG 최종 화면은 리뷰 정보를 별도 필드로 표시하지 않고 추천 판단 근거로만
  사용합니다.

## 14. 학습 문서

상세 학습 자료:

- [Step 4 성능과 비용](../step-4/01.performance-cost.md)
- [Step 4 Top-K 최적화](../step-4/02.topk-optimization.md)
- [Step 4 시맨틱 캐싱](../step-4/03.semantic-caching.md)
- [리뷰 및 AI 리뷰 요약 API](review.md)
- [Telegram Bot 연동](telegram.md)
- [전체 문서 인덱스](../index.md)

---

NHN Academy AI Library Project
