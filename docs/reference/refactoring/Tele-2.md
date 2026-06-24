## 2. 2차 리팩토링 범위

2차 리팩토링의 방향은 다음과 같다.

> Telegram이 직접 core feedback을 만지는 구조에서, 외부 클라이언트가 API로 피드백을 넣을 수 있는 구조로 전환한다.

즉, 기존에는 Telegram Bot 중심으로 피드백 기능이 사용되었지만, 2차 리팩토링 이후에는 Telegram이 아니어도 HTTP API를 통해 피드백을 입력할 수 있다.

```text

외부 클라이언트

  ↓ HTTP

/api/feedback

  ↓

FeedbackService

  ↓

book_search_session / book_search_feedback

```

---

### 2.1 Core Feedback 네이밍 정리

기존 core feedback 영역에는 Telegram 전용 식별자인 `chatId`가 남아 있었다.

2차 리팩토링에서는 core/service/dto/API 계층에서 Telegram 의존 네이밍을 제거하고, 일반 사용자 식별자인 `userId` 기준으로 정리하였다.

| 대상 | 변경 전 | 변경 후 |

|---|---|---|

| API 요청/응답 | `chatId` | `userId` |

| Service 파라미터 | `chatId` | `userId` |

| Repository 메서드 | `chatId` 기준 | `userId` 기준 |

| Entity 기준 필드 | `BookSearchSession.chatId` | `BookSearchSession.userId` |

| DB 컬럼 | `chat_id` | `user_id` |

주요 변경 내용은 다음과 같다.

- core feedback의 Telegram 의존 네이밍 정리

- `chatId` → `userId`

- `FeedbackRequest`, `FeedbackResponse` 반영

- `FeedbackService` 메서드 파라미터 및 내부 로직 반영

- Repository 메서드명 및 조회 기준 반영

- `BookSearchSession.userId` 기준으로 변경

---

### 2.2 피드백 입력 API 추가

2차 리팩토링에서는 외부 클라이언트가 피드백을 입력할 수 있도록 사용자용 API를 추가하였다.

추가된 API는 다음 2개이다.

| Method | URI | 설명 |

|---|---|---|

| `POST` | `/api/feedback/sessions` | 검색 결과 묶음을 만들기 위한 세션 생성 API |

| `POST` | `/api/feedback` | 특정 검색 세션의 특정 책에 GOOD/BAD 피드백을 등록하는 API |

---

### 2.3 Feedback Session 생성 API

검색 또는 추천 요청 결과를 하나의 피드백 세션으로 묶기 위한 API이다.

```http

POST /api/feedback/sessions

```

#### Request Body

```json

{

  "userId": 100,

  "query": "스프링"

}

```

| 필드 | 타입 | 필수 | 설명 |

|---|---|---|---|

| `userId` | `Long` | Y | 사용자 식별자 |

| `query` | `String` | Y | 사용자가 입력한 검색 또는 추천 질의 |

#### Response Body

```json

{

  "searchSessionId": 12

}

```

| 필드 | 타입 | 설명 |

|---|---|---|

| `searchSessionId` | `Long` | 생성된 검색 세션 ID |

---

### 2.4 Feedback 등록 API

특정 검색 세션의 특정 책에 대해 사용자의 피드백을 등록하는 API이다.

```http

POST /api/feedback

```

#### Request Body

```json

{

  "userId": 100,

  "searchSessionId": 12,

  "bookId": 305,

  "type": "GOOD"

}

```

| 필드 | 타입 | 필수 | 설명 |

|---|---|---|---|

| `userId` | `Long` | Y | 사용자 식별자 |

| `searchSessionId` | `Long` | Y | 피드백 대상 검색 세션 ID |

| `bookId` | `Long` | Y | 피드백 대상 도서 ID |

| `type` | `String` | Y | 피드백 타입. 예: `GOOD`, `BAD` |

#### Response Body

```json

{

  "feedbackId": 45

}

```

또는 구현에 따라 다음 응답 DTO를 사용한다.

```java

FeedbackRecordedResponse

```

---

### 2.5 Validation / Error Response 정리

API 입력값 검증과 에러 응답을 JSON 형태로 정리하였다.

주요 처리 내용은 다음과 같다.

- `userId` 필수값 검증

- `query` 필수값 검증

- `searchSessionId` 필수값 검증

- `bookId` 필수값 검증

- `type` 필수값 검증

- validation error JSON 응답 처리

예상 에러 응답 형태는 다음과 같다.

```json

{

  "status": 400,

  "message": "Validation failed",

  "errors": [

    {

      "field": "userId",

      "message": "must not be null"

    }

  ]

}

```

---

### 2.6 DB Migration 반영

2차 리팩토링에서는 DB 컬럼명도 Telegram 전용 용어에서 일반 사용자 용어로 변경하였다.

| 대상 | 변경 전 | 변경 후 |

|---|---|---|

| 컬럼명 | `jm.book_search_session.chat_id` | `jm.book_search_session.user_id` |

| 인덱스명 | `idx_book_search_session_chat_created_at` | `idx_book_search_session_user_created_at` |

변경 목적은 DB 스키마에서도 Telegram 전용 네이밍을 제거하고, core feedback 도메인을 일반 사용자 기준으로 정리하기 위함이다.

---

### 2.7 SQL / Schema 정리

DB migration에 맞춰 SQL 파일과 테스트용 schema도 함께 정리하였다.

수정 대상은 다음과 같다.

| 파일 | 변경 내용 |

|---|---|

| `src/main/resources/db/book-search-feedback.sql` | `chat_id` → `user_id`, 인덱스명 변경 |

| `src/test/resources/schema-h2.sql` | `chat_id` → `user_id`, 인덱스명 변경 |

정리 내용은 다음과 같다.

- `chat_id` → `user_id`

- `idx_book_search_session_chat_created_at` → `idx_book_search_session_user_created_at`

- 테스트 H2 schema도 운영 SQL과 동일한 네이밍으로 정리

---

### 2.8 2차 리팩토링 테스트

2차 리팩토링에 맞춰 Feedback API 테스트를 추가하였다.

추가 및 수정된 테스트 범위는 다음과 같다.

- `POST /api/feedback/sessions` API 테스트

- `POST /api/feedback` API 테스트

- validation error response 테스트

- `userId` 기반 FeedbackService 테스트 반영

- Repository 메서드 변경에 따른 테스트 수정

---

### 2.9 2차 리팩토링 검증

2차 리팩토링 이후 다음 항목을 검증하였다.

```bash

rg "chat_id|idx_book_search_session_chat_created_at"

```

검증 결과:

```text

결과 없음

```

즉, 기존 `chat_id` 컬럼명과 `chat` 기준 인덱스명은 제거되었다.

테스트도 정상 통과하였다.

```bash

mvn -q test

```

검증 결과:

```text

BUILD SUCCESS

```

---

### 2.10 2차 리팩토링 결론

2차 리팩토링을 통해 피드백 기능은 Telegram 전용 기능에서 API 기반 공통 기능으로 확장되었다.

정리하면 다음과 같다.

| 항목 | 결과 |

|---|---|

| core feedback 네이밍 | `chatId` → `userId` |

| DB 컬럼 | `chat_id` → `user_id` |

| 외부 입력 API | `/api/feedback/sessions`, `/api/feedback` 추가 |

| 응답 DTO | `FeedbackRecordedResponse` 추가 |

| validation | JSON error response 처리 |

| 테스트 | Feedback API 테스트 추가 |

| 검증 | `mvn -q test` 성공 |

2차 리팩토링의 핵심은 다음과 같다.

> “피드백은 Telegram 전용 기능”에서

> “피드백은 API로 받을 수 있는 공통 기능”으로 전환한다.

---

## 3. 2.5차 리팩토링 범위

2.5차 리팩토링의 목적은 Telegram Adapter가 core feedback 구현체인 `FeedbackService`에 직접 의존하지 않도록 분리하는 것이다.

2차 리팩토링으로 외부 API는 열렸지만, Telegram Bot은 여전히 같은 Spring 애플리케이션 안에 존재한다.

따라서 Telegram Bot이 자기 자신의 HTTP API를 호출하도록 바꾸는 것은 비효율적이다.

현재 구조는 다음과 같다.

```text

TelegramBot

  ↓

FeedbackService

```

2.5차 리팩토링에서는 이 직접 의존을 Gateway로 감싼다.

```text

TelegramBot

  ↓

TelegramFeedbackGateway

  ↓

LocalTelegramFeedbackGateway

  ↓

FeedbackService

```

---

### 3.1 TelegramFeedbackGateway 추가

Telegram Adapter에서 사용할 Gateway 인터페이스를 추가하였다.

```java

public interface TelegramFeedbackGateway {

    Long createSearchSession(Long userId, String query);

    Long recordFeedback(FeedbackRequest request);

    List<FeedbackResponse> getUserFeedback(Long userId);

    FeedbackStats getQueryFeedbackStats(String query);

}

```

이 인터페이스는 Telegram 쪽에서 필요한 피드백 기능만 노출한다.

---

### 3.2 LocalTelegramFeedbackGateway 추가

현재는 Telegram Bot과 core feedback이 같은 Spring 애플리케이션 안에 있으므로, 내부 `FeedbackService`를 호출하는 로컬 구현체를 둔다.

```java

@Component

@RequiredArgsConstructor

public class LocalTelegramFeedbackGateway implements TelegramFeedbackGateway {

    private final FeedbackService feedbackService;

    @Override

    public Long createSearchSession(Long userId, String query) {

        return feedbackService.createSearchSession(userId, query);

    }

    @Override

    public Long recordFeedback(FeedbackRequest request) {

        return feedbackService.recordFeedback(request);

    }

    @Override

    public List<FeedbackResponse> getUserFeedback(Long userId) {

        return feedbackService.getUserFeedback(userId);

    }

    @Override

    public FeedbackStats getQueryFeedbackStats(String query) {

        return feedbackService.getQueryFeedbackStats(query);

    }

}

```

---

### 3.3 Telegram Bot 의존성 변경

기존 Telegram Bot과 CallbackHandler는 `FeedbackService`를 직접 의존하였다.

변경 전:

```java

private final FeedbackService feedbackService;

```

변경 후:

```java

private final TelegramFeedbackGateway feedbackGateway;

```

이 변경을 통해 Telegram Adapter는 더 이상 core feedback 구현체에 직접 묶이지 않는다.

---

### 3.4 변경 전후 구조 비교

| 구분 | 구조 |

|---|---|

| 변경 전 | `TelegramBot → FeedbackService` |

| 변경 후 | `TelegramBot → TelegramFeedbackGateway → LocalTelegramFeedbackGateway → FeedbackService` |

변경 후 구조는 다음과 같은 장점이 있다.

- 같은 JVM 안에서 불필요한 HTTP 호출이 없다.

- Telegram Adapter가 `FeedbackService` 구현체에 직접 의존하지 않는다.

- 향후 Telegram Bot을 별도 프로세스로 분리할 때 `FeedbackApiClient` 구현체로 교체할 수 있다.

- 내부 호출과 외부 API 호출 방식을 선택 가능하게 만든다.

---

### 3.5 Telegram Callback 테스트 수정

Gateway 도입에 따라 Telegram callback 관련 테스트도 수정하였다.

수정 방향은 다음과 같다.

- 기존 `FeedbackService` mock 제거 또는 축소

- `TelegramFeedbackGateway` mock 사용

- Telegram callback 처리 로직이 Gateway를 통해 피드백을 기록하는지 검증

---

### 3.6 2.5차 리팩토링 결론

2.5차 리팩토링을 통해 Telegram Adapter는 더 이상 `FeedbackService`를 직접 의존하지 않는다.

정리하면 다음과 같다.

| 항목 | 결과 |

|---|---|

| Gateway 인터페이스 | `TelegramFeedbackGateway` 추가 |

| 로컬 구현체 | `LocalTelegramFeedbackGateway` 추가 |

| Telegram Bot 의존성 | `FeedbackService` → `TelegramFeedbackGateway` |

| CallbackHandler 의존성 | `FeedbackService` → `TelegramFeedbackGateway` |

| 테스트 | Gateway 도입에 맞춰 Telegram callback 테스트 수정 |

2.5차 리팩토링의 핵심은 다음과 같다.

> Telegram을 core feedback 구현체에서 분리해서,

> 나중에 내부 호출과 외부 API 호출을 선택 가능하게 만든다.

---

## 4. 이후 리팩토링 방향

현재까지의 구조는 다음과 같다.

```text

외부 클라이언트

  ↓ HTTP

/api/feedback

  ↓

FeedbackService

  ↓

DB

TelegramBot

  ↓ 내부 Gateway

TelegramFeedbackGateway

  ↓

LocalTelegramFeedbackGateway

  ↓

FeedbackService

  ↓

DB

```

향후 Telegram Bot을 별도 애플리케이션으로 분리할 경우, 다음과 같은 API Client 기반 구조로 전환할 수 있다.

```text

TelegramBot

  ↓ HTTP Client

/api/feedback

  ↓

Main Application

  ↓

FeedbackService

  ↓

DB

```

이를 위해 다음 단계에서는 `TelegramFeedbackGateway`의 다른 구현체로 `FeedbackApiClient`를 추가할 수 있다.

---

## 5. 최종 요약

| 단계 | 핵심 작업 | 결과 |

|---|---|---|

| 1차 | Telegram 용어 제거 | core/service/dto/API에서 `chatId` 제거 |

| 2차 | Feedback 입력 API 추가 | 외부 클라이언트가 API로 피드백 입력 가능 |

| 2.5차 | Telegram Gateway 도입 | Telegram이 `FeedbackService`를 직접 의존하지 않음 |

| 이후 | FeedbackApiClient 추가 가능 | Telegram Bot 외부 프로세스 분리 가능 |

최종적으로 이번 리팩토링은 다음 방향으로 진행되었다.

```text

Telegram 전용 피드백 기능

→ API 기반 공통 피드백 기능

→ Telegram Adapter와 core feedback 구현체 분리

→ 향후 외부 프로세스 분리 가능한 구조

```