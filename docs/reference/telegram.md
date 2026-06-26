# Telegram Bot 연동

작성 기준일: 2026-06-23

## 0. 리팩토링
[Refactoring #1](../reference/refactoring/Tele-1.md)\
[Refactoring #2](../reference/refactoring/Tele-2.md)\
[Refactoring #3](../reference/refactoring/Tele-3.md)\
[Refactoring #4](../reference/refactoring/Tele-4.md)\
[Refactoring #6](../reference/refactoring/Tele-5.md)

## 전체 흐름 정리
[전체 흐름 정리](../reference/refactoring/TELEGRAM_FEEDBACK_FLOW.md)

## 1. 개요

Telegram Long Polling Bot을 통해 자연어 도서 추천 질문을 받고 기존 RAG
파이프라인의 추천 결과를 전송합니다.

현재 구현 범위:

- BotFather에서 생성한 Bot Token 및 username 설정
- 애플리케이션 시작 시 Long Polling Bot 등록
- `/start` 명령 처리
- 일반 텍스트를 RAG 추천 질문으로 처리
- 시맨틱 캐시 조회 및 LLM 추천 생성
- 도서 표지, 제목, 저자, 출판사 전송
- AI 관련도와 추천 사유 전송
- 도서별 `👍/👎` Inline Keyboard 전송
- Callback Query 기반 피드백 저장 및 GOOD/BAD 변경
- 도서별·검색어별·사용자별·최근 피드백 통계 조회
- `/stats 검색어`, `/mystats` 명령 처리
- 피드백 5건 이상인 도서의 RAG 후보 점수 보정
- 피드백 통계를 LLM Context와 Prompt에 반영
- 이미지 전송 실패 시 텍스트 메시지로 대체
- 미지원 명령어, 빈 결과 및 검색 오류 처리

---

## 2. 설정

실제 Token은 저장소에 커밋하지 않습니다.

프로젝트 루트 `.env`:

```properties
TELEGRAM_BOT_TOKEN=<BotFather에서 발급한 Token>
```

프로젝트 루트 `telegram.properties`:

```properties
telegram.bot.enabled=true
telegram.bot.token=${TELEGRAM_BOT_TOKEN}
telegram.bot.username=team4_library_bot
```

`username`에는 `@`를 포함하지 않습니다.

프로필 설정은 외부 파일을 불러옵니다.

```properties
spring.config.import=optional:file:./.env[.properties],optional:file:./telegram.properties,optional:file:./redis.properties
```

`.env`와 `telegram.properties`는 `.gitignore`에 포함되어야 합니다.

---

## 3. 시작과 종료

`TelegramBotConfig`는 다음 조건에서만 활성화됩니다.

```properties
telegram.bot.enabled=true
```

애플리케이션 시작:

```text
ApplicationReadyEvent
→ TelegramBotsApi 생성
→ LibraryTelegramBot 등록
→ Long Polling 세션 시작
```

애플리케이션 종료:

```text
@PreDestroy
→ BotSession 실행 여부 확인
→ Long Polling 세션 종료
```

정상 등록 로그:

```text
[Telegram] Bot registered successfully: @team4_library_bot
```

---

## 4. 사용자 메시지 처리

### `/start`

요청:

```text
/start
```

응답:

```text
AI 도서관 봇이 시작되었습니다.
```

### 일반 텍스트 검색

요청 예시:

```text
스프링 입문서 추천해줘
```

처리 흐름:

```text
Telegram Update
→ LibraryTelegramBot
→ BookRagService.recommendBooks()
→ 질문 임베딩 생성
→ 시맨틱 캐시 조회
├─ Hit: 저장된 AI 추천 반환
└─ Miss
   → 하이브리드 검색
   → RAG 상위 5권 선별
   → LLM 추천 생성
   → 시맨틱 캐시 저장
→ BookRecommendationAssembler
→ 실제 도서 정보 결합
→ TelegramSearchResultFormatter
→ TelegramMessageSender
```

응답 예시:

```text
"스프링 입문서 추천해줘" 검색 결과 5건
```

각 도서는 표지 이미지와 다음 캡션으로 전송합니다.

```text
1. 초보 웹 개발자를 위한 스프링 프로그래밍 입문
저자: 홍길동
출판사: 예제 출판사
AI 관련도: 95점
추천 사유: 스프링의 핵심 개념을 입문자 관점에서 설명합니다.
```

각 도서 메시지에는 피드백 버튼이 포함됩니다.

```text
[👍] [👎]
```

Callback 데이터(fb: feedback):

```text
fb:{searchSessionId}:{bookId}:{type}
```

예:

```text
fb:12:305:GOOD
```

같은 검색 세션의 같은 도서에 다시 피드백하면 새 행을 추가하지 않고 기존
피드백 유형과 `updated_at`을 변경합니다.

### 피드백 통계 명령

```text
/stats 스프링 입문서
/mystats
```

`/stats`는 검색어 전체의 GOOD/BAD 개수, 긍정 비율과 피드백 점수를
반환합니다. `/mystats`는 사용자가 남긴 최근 피드백을 최대 10건 표시합니다.

---

## 5. 오류 처리

| 조건 | 사용자 응답 |
|---|---|
| 지원하지 않는 `/` 명령 | `지원하지 않는 명령어입니다.` |
| 검색어가 비어 있음 | `검색어를 입력해주세요.` |
| 추천 결과 없음 | `검색 결과가 없습니다.` |
| 검색 중 예외 | `검색 중 오류가 발생했습니다. 다시 시도해주세요.` |
| 이미지 URL 없음 | 도서 정보를 텍스트 메시지로 전송 |
| 이미지 전송 실패 | 도서 정보를 텍스트 메시지로 대체 |

Bot 등록 실패와 검색 실패의 상세 원인은 서버 로그에 기록합니다.

---

## 6. 컴포넌트

| 컴포넌트 | 역할 |
|---|---|
| `TelegramBotProperties` | `telegram.bot` 설정 바인딩 |
| `TelegramBotConfig` | Bot 등록과 Long Polling 세션 생명주기 관리 |
| `LibraryTelegramBot` | Update 수신, 명령 분기, RAG 추천 흐름 조율 |
| `BookRagService` | 캐시 조회, 검색, LLM 추천 생성 |
| `BookRecommendationAssembler` | AI 추천 ID와 실제 도서 정보 결합 |
| `FeedbackService` | 검색 세션 생성, 피드백 저장·변경 및 통계 조회 |
| `TelegramKeyboardFactory` | 도서별 GOOD/BAD 버튼 생성 |
| `FeedbackCallbackHandler` | Callback 파싱, 피드백 저장 및 응답 |
| `TelegramSearchResultFormatter` | Telegram 헤더와 도서 캡션 생성 |
| `TelegramFeedbackFormatter` | `/stats`, `/mystats` 응답 생성 |
| `TelegramMessageSender` | 텍스트와 이미지 전송, 이미지 실패 fallback |

전체 패키지 구조:

```text
com.nhnacademy.library
├── core
│   ├── book
│   │   ├── dto
│   │   │   └── BookRecommendationDetails.java
│   │   └── service
│   │       └── rag
│   │           ├── BookRagService.java
│   │           ├── BookRecommendationAssembler.java
│   │           ├── RagContextBuilder.java
│   │           ├── RagRecommendationGenerator.java
│   │           └── PromptTemplate.java
│   └── feedback
│       ├── domain
│       │   ├── BookSearchSession.java
│       │   ├── SearchFeedback.java
│       │   └── FeedbackType.java
│       ├── dto
│       │   ├── FeedbackRequest.java
│       │   ├── FeedbackResponse.java
│       │   ├── FeedbackStats.java
│       │   ├── BookFeedbackStatistics.java
│       │   └── FeedbackCountStatistics.java
│       ├── repository
│       │   ├── BookSearchSessionRepository.java
│       │   └── SearchFeedbackRepository.java
│       └── service
│           └── FeedbackService.java
├── external
│   └── telegram
│       ├── bot
│       │   └── LibraryTelegramBot.java
│       ├── callback
│       │   └── FeedbackCallbackHandler.java
│       ├── config
│       │   ├── TelegramBotConfig.java
│       │   └── TelegramBotProperties.java
│       ├── formatter
│       │   ├── TelegramFeedbackFormatter.java
│       │   └── TelegramSearchResultFormatter.java
│       ├── keyboard
│       │   └── TelegramKeyboardFactory.java
│       └── sender
│           └── TelegramMessageSender.java
└── front
    └── api
        ├── FeedbackAdminController.java
        └── FeedbackApiExceptionHandler.java
```

### 클래스별 의존성 주입

모든 의존성은 생성자 주입을 사용하며 Lombok의 `@RequiredArgsConstructor`가
`private final` 필드의 생성자를 만듭니다.

| 클래스 | 주입받는 의존성 | 사용 목적 |
|---|---|---|
| `TelegramBotConfig` | `LibraryTelegramBot`, `TelegramBotProperties` | Bot 등록, username 로그, 세션 시작·종료 |
| `LibraryTelegramBot` | `TelegramBotProperties` | Bot Token과 username 제공 |
| `LibraryTelegramBot` | `BookRagService` | 자연어 질문의 RAG 추천 생성 |
| `LibraryTelegramBot` | `BookRecommendationAssembler` | 추천 ID와 도서 제목·표지 결합 |
| `LibraryTelegramBot` | `FeedbackService` | 검색 세션 생성, 통계 명령 처리 |
| `LibraryTelegramBot` | `FeedbackCallbackHandler` | Callback Update 우선 처리 |
| `LibraryTelegramBot` | `TelegramFeedbackFormatter` | `/stats`, `/mystats` 메시지 생성 |
| `LibraryTelegramBot` | `TelegramSearchResultFormatter` | 검색 헤더와 도서 캡션 생성 |
| `LibraryTelegramBot` | `TelegramKeyboardFactory` | 도서별 `👍/👎` 버튼 생성 |
| `LibraryTelegramBot` | `TelegramMessageSender` | 텍스트·이미지 전송 |
| `FeedbackCallbackHandler` | `FeedbackService` | Callback 피드백 저장·변경 |
| `FeedbackCallbackHandler` | `TelegramMessageSender` | Callback 성공·오류 알림 |
| `FeedbackService` | `BookSearchSessionRepository` | 검색 세션 저장·조회 |
| `FeedbackService` | `SearchFeedbackRepository` | 피드백 저장·변경·통계 집계 |
| `FeedbackService` | `BookRepository` | 피드백 대상 도서 검증 및 조회 |
| `RagSearchStrategy` | `FeedbackService` | 후보 도서 통계 일괄 조회 및 RRF 보정 |
| `RagSearchStrategy` | `HybridSearchStrategy` | 1차 검색 후보 100권 조회 |
| `RagRecommendationGenerator` | `BookAiService` | LLM 추천 생성 |
| `RagRecommendationGenerator` | `FeedbackService` | LLM Context용 도서별 통계 조회 |
| `BookRecommendationAssembler` | `BookRepository` | 추천 도서 정보 일괄 조회 |
| `FeedbackAdminController` | `FeedbackService` | 관리자 피드백 조회 API 제공 |

핵심 주입 흐름:

```text
TelegramBotConfig
└─ LibraryTelegramBot
   ├─ BookRagService
   ├─ BookRecommendationAssembler
   ├─ FeedbackService
   │  ├─ BookSearchSessionRepository
   │  ├─ SearchFeedbackRepository
   │  └─ BookRepository
   ├─ FeedbackCallbackHandler
   │  ├─ FeedbackService
   │  └─ TelegramMessageSender
   ├─ TelegramSearchResultFormatter
   ├─ TelegramFeedbackFormatter
   ├─ TelegramKeyboardFactory
   └─ TelegramMessageSender
```

---

## 7. 피드백 데이터 모델

### ERD

```text
┌──────────────────────────────┐
│            books             │
├──────────────────────────────┤
│ id                    BIGINT │
│ title           VARCHAR(500) │
│ ...                          │
└──────────────┬───────────────┘
               │ 1
               │ :
               │ N
┌──────────────▼───────────────────────┐
│        book_search_feedback          │
├──────────────────────────────────────┤
│ id                            BIGINT │
│ search_session_id             BIGINT │
│ book_id                       BIGINT │
│ type                     VARCHAR(20) │
│ created_at               TIMESTAMPTZ │
│ updated_at               TIMESTAMPTZ │
├──────────────────────────────────────┤
│ UNIQUE(search_session_id, book_id)   │
│ CHECK(type IN ('GOOD', 'BAD'))       │
└──────────────────▲───────────────────┘
                   │ N
                   │ :
                   │ 1
┌──────────────────┴───────────┐
│     book_search_session      │
├──────────────────────────────┤
│ id                    BIGINT │
│ chat_id               BIGINT │
│ query           VARCHAR(500) │
│ created_at       TIMESTAMPTZ │
└──────────────────────────────┘
```

관계:

```text
books 1 : N book_search_feedback
book_search_session 1 : N book_search_feedback
```

- 검색 한 번마다 `book_search_session` 한 행을 생성합니다.
- 검색 결과의 각 도서에 남긴 피드백은 `book_search_feedback`에 저장합니다.
- 하나의 검색 세션에는 여러 도서 피드백이 연결될 수 있습니다.
- 하나의 도서는 여러 검색 세션에서 피드백을 받을 수 있습니다.
- 검색 세션 삭제 시 연결된 피드백은 `ON DELETE CASCADE`로 삭제됩니다.
- 도서는 피드백이 존재하는 동안 삭제되지 않는 것을 전제로 하며 FK가 보호합니다.

### `book_search_session`

| 컬럼 | 설명 |
|---|---|
| `id` | 검색 세션 ID |
| `chat_id` | Telegram 채팅 사용자 ID |
| `query` | 사용자가 입력한 검색어 |
| `created_at` | 검색 세션 생성 시각 |

### `book_search_feedback`

| 컬럼 | 설명 |
|---|---|
| `id` | 피드백 ID |
| `search_session_id` | 검색 세션 FK |
| `book_id` | 도서 FK |
| `type` | `GOOD` 또는 `BAD` |
| `created_at` | 최초 생성 시각 |
| `updated_at` | 마지막 변경 시각 |

`(search_session_id, book_id)`는 유일합니다. 검색 세션 삭제 시 연결된 피드백도
삭제되며, `type`은 DB CHECK 제약으로 `GOOD`, `BAD`만 허용합니다.

### `TIMESTAMPTZ` 사용 이유

`TIMESTAMPTZ`는 PostgreSQL의 `TIMESTAMP WITH TIME ZONE` 타입입니다.
입력된 시간을 하나의 절대 시점으로 관리하며, 조회할 때 DB 세션의 시간대에
맞춰 표시합니다.

```text
2026-06-23 12:00:00+09:00
= 2026-06-23 03:00:00+00:00
```

두 값은 표기 시간대만 다르고 동일한 순간을 의미합니다. PostgreSQL은 입력한
`+09:00` 문자열 자체를 보존하는 것이 아니라 같은 순간으로 정규화해 관리합니다.

Java Entity에서는 `OffsetDateTime`과 매핑합니다.

```java
@Column(name = "created_at", nullable = false)
private OffsetDateTime createdAt;
```

`TIMESTAMP`와의 차이:

| PostgreSQL 타입 | Java 타입 | 특징 |
|---|---|---|
| `TIMESTAMP` | `LocalDateTime` | 시간대 정보가 없어 지역이 달라지면 해석이 모호할 수 있음 |
| `TIMESTAMPTZ` | `OffsetDateTime` | UTC 기준의 동일한 순간을 안전하게 표현 |

피드백 생성·수정 시각은 서버나 사용자의 시간대가 달라도 정확한 순서를 유지해야
하므로 `TIMESTAMPTZ`를 사용합니다. 이 타입은 Telegram 기능에만 한정되지 않으며,
프로젝트의 리뷰 생성·수정 시각과 검색 캐시 시각 등 절대 시점 기록에도
사용됩니다.

DDL:

```text
src/main/resources/db/book-search-feedback.sql
```

프로젝트 전체 PostgreSQL Entity·테이블 구조는
[플랫폼 PostgreSQL 스키마](platform.md#9-postgresql-team4-library--jm-스키마)를
참고합니다.

---

## 8. 피드백 반영 정책

피드백 점수:

```text
(GOOD 개수 - BAD 개수) / 전체 피드백 수
```

정책:

- 도서별 피드백이 5건 이상일 때만 검색과 LLM Context에 반영합니다.
- RRF 점수에는 `feedbackScore × 0.005`를 더합니다.
- 보너스 범위는 `-0.005 ~ +0.005`입니다.
- 원본 RRF 임계값 `0.02`는 그대로 사용합니다.
- 따라서 피드백은 후보 순서를 보조하지만 관련 없는 도서를 후보로 만들지 않습니다.

LLM Context 예:

```text
- 사용자 피드백: 좋았음 4건, 별로였음 1건, 긍정 비율 80.0%
```

Prompt 원칙:

- query와 도서 내용의 관련성을 최우선으로 평가합니다.
- 리뷰와 사용자 피드백은 보조 자료로만 사용합니다.
- 피드백이 없거나 5건 미만이라는 이유로 관련성 높은 도서를 제외하지 않습니다.
- 입력 Context에 없는 피드백을 추측하지 않습니다.

---

## 9. 관리자 피드백 API

Base URL:

```text
/api/admin/feedback
```

### 도서별 통계

```http
GET /api/admin/feedback/book/{bookId}/stats
```

### 검색어별 통계

```http
GET /api/admin/feedback/stats?query=스프링
```

응답:

```json
{
  "goodCount": 4,
  "badCount": 1,
  "totalCount": 5,
  "goodRatio": 0.8,
  "feedbackScore": 0.6
}
```

### 최근 피드백

```http
GET /api/admin/feedback/recent?days=7
```

`days`는 1~30만 허용합니다.

### 사용자별 피드백

```http
GET /api/admin/feedback/user/{chatId}
```

피드백 목록 응답 필드:

| 필드 | 설명 |
|---|---|
| `id` | 피드백 ID |
| `searchSessionId` | 검색 세션 ID |
| `chatId` | Telegram chat ID |
| `query` | 검색어 |
| `bookId` | 도서 ID |
| `bookTitle` | 도서 제목 |
| `type` | `GOOD` 또는 `BAD` |
| `createdAt` | 최초 생성 시각 |
| `updatedAt` | 마지막 변경 시각 |

잘못된 ID나 기간은 `400 Bad Request` JSON 응답을 반환합니다.

---

## 10. 동작 확인

1. 애플리케이션을 실행합니다.
2. 등록 성공 로그를 확인합니다.
3. Telegram에서 `@team4_library_bot` 채팅을 엽니다.
4. `/start`를 전송합니다.
5. 자연어 추천 질문을 전송합니다.
6. 검색 결과 헤더와 도서별 이미지·추천 사유·피드백 버튼을 확인합니다.
7. `👍` 또는 `👎`를 클릭하고 저장 알림을 확인합니다.
8. `/stats 검색어`와 `/mystats`를 확인합니다.

첫 질문에서 시맨틱 캐시가 Miss이면 LLM 호출 때문에 응답이 느릴 수 있습니다.
동일하거나 의미가 유사한 질문은 캐시 Hit 시 빠르게 반환됩니다.

---

## 11. 구현 및 테스트 상태

Step 5의 03~06은 하나의 검색 피드백 루프로 구현합니다.

```text
추천 결과
→ GOOD/BAD Inline 버튼
→ Callback Query
→ 피드백 저장
→ 도서별 피드백 점수 계산
→ 검색 랭킹 가중치 반영
→ LLM 프롬프트에 피드백 통계 반영
```

### 구현 진행 상태

| 단계 | 상태 | 현재 내용 |
|---|---|---|
| 1. 테이블과 Entity 설계 | ✅ 완료 | 검색 세션·도서 피드백 DDL과 Entity, PostgreSQL 적용 |
| 2. Repository와 Service | ✅ 완료 | 세션 생성, 피드백 저장·변경, 도서별·검색어별 통계 |
| 3. Inline Keyboard 전송 | ✅ 완료 | 도서별 GOOD/BAD 버튼과 `fb:{sessionId}:{bookId}:{type}` 생성 |
| 4. Callback Handler와 저장 | ✅ 완료 | Callback 우선 분기, 파싱, 저장·변경, Telegram 응답 |
| 5. 피드백 통계 조회 | ✅ 완료 | 도서·검색어·최근·사용자 API와 `/stats`, `/mystats` |
| 6. RAG 후보 가중치 반영 | ✅ 완료 | 최소 5건부터 RRF에 최대 ±0.005 보너스 적용 |
| 7. LLM Context와 Prompt 반영 | ✅ 완료 | 5건 이상 통계와 관련성 우선 규칙 반영 |
| 8. 통합 테스트 | ✅ 완료 | DB 저장·변경·통계, Callback, RAG, API 검증 |
| 9. 문서 갱신 | ✅ 완료 | 구현 구조, API, 정책과 테스트 결과 반영 |

주요 테스트:

| 테스트 | 검증 내용 |
|---|---|
| `FeedbackServiceIntegrationTest` | H2 DB 저장, GOOD/BAD 변경, 통계, 세션 소유자 검증 |
| `FeedbackAdminControllerTest` | 통계 API 계약과 오류 응답 |
| `TelegramKeyboardFactoryTest` | 버튼 및 Callback 데이터 |
| `FeedbackCallbackHandlerTest` | Callback 파싱과 Service 호출 |
| `RagSearchStrategyTest` | 최소 건수와 피드백 보너스 재정렬 |
| `RagContextBuilderTest` | 5건 이상 Context 포함, 미만 제외 |
| `PromptTemplateTest` | 관련성 우선·피드백 보조 규칙 |

전체 회귀 테스트:

```text
mvn test
Tests run: 67, Failures: 0, Errors: 0, Skipped: 3
BUILD SUCCESS
```

관련 학습 문서:

- [Telegram Bot 설정, Long Polling 내부 동작 원리](../step-5/01.telegram-bot-setup.md)
- [Telegram RAG 검색](../step-5/02.rag-search-via-telegram.md)
- [피드백 Entity와 Repository](../step-5/03.feedback-entity-repository.md)
- [피드백 UI와 Callback](../step-5/04.feedback-ui-callback-handler.md)
- [검색 피드백 연동](../step-5/05.feedback-search-integration.md)
- [LLM 프롬프트 가이드](../step-5/06.llm-prompt-guidelines.md)
