# Telegram Bot / Feedback / 개인화 RAG 흐름 정리

## 1. 기능 목적

- Telegram Bot을 통해 사용자가 자연어로 도서를 검색한다.
- 추천 결과에 GOOD/BAD 피드백을 남긴다.
- 피드백은 사용자 선호 요약과 개인화 RAG Context에 활용된다.
- 사용자의 검색 요청, 추천 결과, 피드백 데이터를 연결하여 이후 개인화 추천 품질을 높이는 것이 목표다.

이 문서는 파일 목록을 설명하기 위한 문서가 아니라, 코드 리뷰에서 "사용자 요청이 들어오면 어떤 서비스와 DB를 거쳐 처리되는가"를 설명하기 위한 흐름 문서다.

## 2. 전체 패키지 구조

### `core.feedback`

검색 세션과 피드백의 도메인 중심 패키지다.

- `BookSearchSession`: 사용자의 검색 1회를 저장한다.
- `SearchFeedback`: 특정 검색 세션에서 특정 도서에 남긴 GOOD/BAD 피드백을 저장한다.
- `FeedbackService`: 검색 세션 생성, 피드백 저장/수정, 통계 조회, 사용자 선호 프로필 생성을 담당한다.
- `SearchFeedbackRepository`, `BookSearchSessionRepository`: 피드백 저장 및 통계 집계 쿼리를 담당한다.

### `external.telegram`

Telegram이라는 외부 채널을 애플리케이션 내부 기능으로 연결하는 어댑터 계층이다.

- `LibraryTelegramBot`: Telegram Update 진입점이다.
- `TelegramCommandRouter`: slash command를 적절한 handler로 라우팅한다.
- `TelegramCommandHandler` 구현체들: `/start`, `/help`, `/stats`, `/mystats`, `/preference`를 처리한다.
- `TelegramBookSearchUseCase`: 일반 자연어 메시지를 RAG 도서 검색으로 처리하고, 결과 메시지와 GOOD/BAD 버튼을 전송한다.
- `FeedbackCallbackHandler`: GOOD/BAD 버튼 callback을 파싱해서 피드백 저장 요청으로 변환한다.
- `TelegramFeedbackGateway`, `LocalTelegramFeedbackGateway`: Telegram 계층이 `FeedbackService`에 직접 강하게 묶이지 않도록 둔 포트/어댑터다.

### `front.api`

외부 HTTP Client가 피드백 기능을 호출할 수 있게 하는 REST API 진입점이다.

- `FeedbackController`: 검색 세션 생성과 피드백 저장 API를 제공한다.
- `FeedbackAdminController`: 도서/검색어/사용자 기준 피드백 통계와 내역 조회 API를 제공한다.

Telegram은 이 Controller를 직접 호출하지 않는다. Telegram은 `TelegramFeedbackGateway -> LocalTelegramFeedbackGateway -> FeedbackService` 경로로 내부 서비스를 호출한다.

### `core.personalization`

피드백 데이터를 LLM 프롬프트에 넣기 좋은 텍스트 Context로 바꾸는 계층이다.

- `UserPreferenceContextBuilder`: `UserFeedbackProfile`을 받아 "좋아요를 누른 검색어/도서", "싫어요를 누른 검색어/도서" 형태의 개인 선호 Context를 만든다.

### RAG 관련 서비스

RAG 검색과 LLM 추천 생성을 담당한다.

- `BookRagService`: 사용자 질문을 RAG 검색으로 연결하고, 사용자 선호 Context를 붙여 추천 생성기로 넘긴다.
- `RagSearchStrategy`: RAG에 넣을 후보 도서를 선별한다.
- `HybridSearchStrategy`: 키워드 검색과 벡터 검색을 합친다.
- `RrfFusionService`: 키워드/벡터 검색 결과 순위를 RRF 점수로 결합한다.
- `RagRecommendationGenerator`: 검색된 후보 도서 Context를 만들고 LLM을 호출한 뒤, LLM 결과가 검색 후보 안에 있는지 검증한다.
- `RagContextBuilder`: 후보 도서와 피드백 통계를 LLM 프롬프트용 도서 Context로 만든다.
- `PromptTemplate`: LLM에 전달할 JSON 응답 규칙과 hallucination 방지 규칙을 포함한 프롬프트를 만든다.

### DB 적재 / embedding 관련 서비스 또는 batch/scheduler

도서 원본 데이터와 벡터 검색용 embedding을 준비한다.

- `BookDataInitializer`: `init.enabled=true`일 때 CSV 초기화를 시작한다.
- `CsvBookParser`: CSV를 읽어 `BookRawData` 이벤트를 발행한다.
- `BookParsingEventListener`: 파싱된 데이터를 모아 `BookBatchService`에 전달한다.
- `BookBatchService`: CSV 원천 데이터를 `Book` 엔티티로 변환하고 중복 ISBN을 제거한다.
- `BookJdbcBatchRepository`: `books` 테이블에 배치 insert한다.
- `EmbeddingService`: Spring AI `EmbeddingModel`로 텍스트 embedding을 생성한다.
- `BookEmbeddingService`: embedding이 없는 도서를 조회하고 도서별 embedding을 생성해 저장한다.
- `EmbeddingBackfillRunner`: `embedding.backfill.enabled=true`일 때 애플리케이션 시작 시 전체 backfill을 수행한다.
- `EmbeddingScheduler`: `scheduler.embedding.enabled=true`일 때 주기적으로 embedding batch를 처리한다.

## 3. 주요 용어 정리

- `LibraryTelegramBot`: Telegram Long Polling Bot 구현체. 모든 Telegram Update가 처음 들어오는 진입점이다.
- `TelegramCommandRouter`: `/`로 시작하는 명령어를 지원 가능한 handler에 전달한다.
- `TelegramCommandHandler`: Telegram 명령어 처리 인터페이스다. 각 구현체가 하나의 명령어 책임을 가진다.
- `TelegramBookSearchUseCase`: 일반 자연어 메시지를 도서 RAG 검색으로 처리하는 Telegram 전용 유스케이스다.
- `FeedbackCallbackHandler`: Inline Keyboard의 GOOD/BAD 버튼 클릭 callback을 처리한다.
- `TelegramFeedbackGateway`: Telegram 계층에서 피드백 기능을 호출하기 위한 포트다.
- `LocalTelegramFeedbackGateway`: 같은 애플리케이션 안의 `FeedbackService`로 위임하는 gateway 구현체다.
- `FeedbackService`: 검색 세션 생성, 피드백 저장/수정, 피드백 조회, 사용자 선호 프로필 생성을 담당하는 core service다.
- `BookSearchSession`: 사용자의 검색 1회를 나타내는 DB 엔티티다.
- `SearchFeedback`: 특정 검색 세션에서 특정 도서에 남긴 GOOD/BAD 피드백 엔티티다.
- `FeedbackType`: `GOOD`, `BAD` 피드백 유형이다. 내부 score는 GOOD=1, BAD=-1이다.
- `UserFeedbackProfile`: 사용자가 좋아하거나 싫어한 검색어/도서 제목 목록을 담은 DTO다.
- `UserPreferenceContextBuilder`: 사용자 피드백 프로필을 LLM 프롬프트에 넣을 텍스트 Context로 변환한다.
- `BookRagService`: 자연어 질문을 RAG 검색과 LLM 추천 생성으로 연결하는 서비스다.
- 검색 세션: 사용자의 자연어 검색 1회를 피드백과 연결하기 위해 저장한 단위다.
- GOOD/BAD 피드백: 추천된 각 도서에 대해 사용자가 남기는 긍정/부정 반응이다.
- RAG: Retrieval-Augmented Generation. 먼저 DB에서 실제 후보 도서를 검색하고, 그 후보만 LLM에게 전달해 추천 문장을 생성하는 방식이다.
- Embedding: 텍스트 의미를 숫자 벡터로 변환한 데이터다. 현재 도서 embedding은 `books.embedding`에 저장된다.
- Semantic Cache: 의미가 유사한 질문의 추천 결과를 재사용하는 캐시다. 기존 구현은 `book_search_cache` 기반이었으나 현재 working tree에서는 관련 클래스와 SQL이 삭제된 상태다.
- Top-K: 검색 후보 중 상위 K개만 선택하는 전략이다. 현재 `RagSearchStrategy`는 1차 후보 100권에서 최종 5권을 선택한다.

## 4. 요청 흐름 1: Telegram 메시지 수신과 분기

흐름:

```text
Telegram Update
-> LibraryTelegramBot
-> Callback Query / Slash Command / 일반 자연어 메시지 분기
```

관련 파일:

- `src/main/java/com/nhnacademy/library/external/telegram/bot/LibraryTelegramBot.java`
- `src/main/java/com/nhnacademy/library/external/telegram/callback/FeedbackCallbackHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/router/TelegramCommandRouter.java`
- `src/main/java/com/nhnacademy/library/external/telegram/usecase/TelegramBookSearchUseCase.java`

핵심 코드:

```java
@Override
public void onUpdateReceived(Update update) {
    if (update.hasCallbackQuery()) {
        feedbackCallbackHandler.handle(this, update);
        return;
    }

    if (!update.hasMessage() || !update.getMessage().hasText()) {
        return;
    }

    Long chatId = update.getMessage().getChatId();
    String text = update.getMessage().getText();

    if (text.startsWith("/")) {
        commandRouter.route(this, chatId, text);
        return;
    }

    bookSearchUseCase.search(this, chatId, text);
}
```

책임:

- Callback Query는 GOOD/BAD 버튼 클릭이므로 `FeedbackCallbackHandler`로 보낸다.
- 텍스트 메시지가 아니면 처리하지 않는다.
- `/`로 시작하면 명령어로 보고 `TelegramCommandRouter`에 위임한다.
- 그 외 일반 문장은 자연어 도서 검색으로 보고 `TelegramBookSearchUseCase`에 위임한다.

## 5. 요청 흐름 2: 명령어 처리

관련 파일:

- `src/main/java/com/nhnacademy/library/external/telegram/router/TelegramCommandRouter.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/StartCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/HelpCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/StatsCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/MyStatsCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/PreferenceCommandHandler.java`

핵심 코드:

```java
public void route(AbsSender sender, Long chatId, String text) {
    handlers.stream()
            .filter(handler -> handler.supports(text))
            .findFirst()
            .ifPresentOrElse(
                    handler -> handler.handle(sender, chatId, text),
                    () -> messageSender.sendMessage(
                            sender,
                            chatId,
                            text + " 은/는 지원하지 않는 명령어입니다.\n\n/help 를 입력하면 사용 가능한 명령어를 볼 수 있습니다."
                    )
            );
}
```

책임:

- Spring이 주입한 `List<TelegramCommandHandler>`에서 `supports(text)`가 true인 handler를 찾는다.
- handler가 있으면 처리하고, 없으면 지원하지 않는 명령어 메시지를 보낸다.

명령어별 handler:

- `/start`: `StartCommandHandler`
  - 봇 시작 안내 메시지를 보낸다.
- `/help`: `HelpCommandHandler`
  - 사용 가능한 명령어와 자연어 검색 예시를 안내한다.
- `/stats 검색어`: `StatsCommandHandler`
  - 검색어 기준 GOOD/BAD 통계를 조회한다.
- `/mystats`: `MyStatsCommandHandler`
  - 현재 Telegram chatId를 userId로 사용해 내가 남긴 피드백 목록을 조회한다.
- `/preference`: `PreferenceCommandHandler`
  - GOOD/BAD 피드백 기반 사용자 선호 요약을 보여준다.

## 6. 요청 흐름 3: 자연어 도서 검색

흐름:

```text
사용자 자연어 입력
-> TelegramBookSearchUseCase
-> BookRagService.recommendBooks(userId, query)
-> 추천 결과 생성
-> 검색 세션 생성
-> 추천 도서에 GOOD/BAD 버튼 부착
```

관련 파일:

- `src/main/java/com/nhnacademy/library/external/telegram/usecase/TelegramBookSearchUseCase.java`
- `src/main/java/com/nhnacademy/library/core/book/service/rag/BookRagService.java`
- `src/main/java/com/nhnacademy/library/core/book/service/rag/BookRecommendationAssembler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/keyboard/TelegramKeyboardFactory.java`

핵심 코드:

```java
List<BookAiRecommendationResponse> recommendations =
        bookRagService.recommendBooks(chatId, normalizedKeyword);

List<BookRecommendationDetails> books =
        recommendationAssembler.assemble(recommendations);

if (books.isEmpty()) {
    messageSender.sendMessage(sender, chatId, "검색 결과가 없습니다.");
    return;
}

Long searchSessionId = gateway.createSearchSession(chatId, normalizedKeyword);

for (int i = 0; i < books.size(); i++) {
    BookRecommendationDetails book = books.get(i);

    messageSender.sendPhoto(
            sender,
            chatId,
            book.imageUrl(),
            searchResultFormatter.formatBook(i + 1, book),
            keyboardFactory.createFeedbackKeyboard(searchSessionId, book.id())
    );
}
```

책임:

- `chatId`를 `userId`로 보고 RAG 추천에 전달한다.
- LLM 추천 결과에는 도서 ID와 추천 사유가 들어 있으므로, `BookRecommendationAssembler`가 실제 `Book` 정보를 다시 조회해 Telegram 표시용 DTO로 결합한다.
- 추천 결과가 비어 있으면 검색 세션을 만들지 않는다.
- 추천 결과가 있으면 검색 1회를 `book_search_session`에 저장한다.
- 생성된 `searchSessionId`와 각 `bookId`를 GOOD/BAD 버튼 callback data에 넣어 이후 피드백 저장과 연결한다.

검색 세션을 만드는 이유:

- Telegram callback은 나중에 별도 Update로 들어온다.
- callback data에는 검색어 전체를 넣지 않고 `searchSessionId`를 넣는다.
- `book_search_session`을 통해 "어떤 사용자가 어떤 검색어로 검색했을 때 이 책에 피드백을 남겼는가"를 복원할 수 있다.

## 7. 요청 흐름 4: GOOD/BAD 피드백 저장

흐름:

```text
GOOD/BAD 버튼 클릭
-> FeedbackCallbackHandler
-> callback data 파싱
-> FeedbackRequest 생성
-> TelegramFeedbackGateway
-> LocalTelegramFeedbackGateway
-> FeedbackService
-> SearchFeedback 저장 또는 수정
```

관련 파일:

- `src/main/java/com/nhnacademy/library/external/telegram/keyboard/TelegramKeyboardFactory.java`
- `src/main/java/com/nhnacademy/library/external/telegram/callback/FeedbackCallbackHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/gateway/TelegramFeedbackGateway.java`
- `src/main/java/com/nhnacademy/library/external/telegram/gateway/LocalTelegramFeedbackGateway.java`
- `src/main/java/com/nhnacademy/library/core/feedback/service/FeedbackService.java`

버튼 생성 코드:

```java
return String.join(
        ":",
        CALLBACK_PREFIX,
        searchSessionId.toString(),
        bookId.toString(),
        type.name()
);
```

callback data 형식:

```text
fb:{searchSessionId}:{bookId}:{type}
```

예:

```text
fb:123:456:GOOD
fb:123:456:BAD
```

callback 파싱 코드:

```java
String[] parts = callback.getData().split(":");
if (parts.length != CALLBACK_PART_COUNT
        || !CALLBACK_PREFIX.equals(parts[0])) {
    throw new IllegalArgumentException("지원하지 않는 Callback 형식입니다.");
}

return new FeedbackRequest(
        callback.getMessage().getChatId(),
        Long.parseLong(parts[1]),
        Long.parseLong(parts[2]),
        FeedbackType.valueOf(parts[3])
);
```

책임:

- callback data 형식을 검증한다.
- Telegram message의 `chatId`를 userId로 사용한다.
- `searchSessionId`, `bookId`, `FeedbackType`을 파싱해 `FeedbackRequest`를 만든다.
- 저장 자체는 Telegram 계층이 하지 않고 gateway를 통해 core service로 넘긴다.

Gateway 위임 코드:

```java
@Override
public Long recordFeedback(FeedbackRequest request) {
    return feedbackService.recordFeedback(request);
}
```

책임:

- `LocalTelegramFeedbackGateway`는 현재 애플리케이션 내부 `FeedbackService`에 위임한다.
- 추후 Telegram과 feedback service가 물리적으로 분리되면 이 gateway 구현만 HTTP client 등으로 교체할 수 있다.

피드백 저장/수정 코드:

```java
BookSearchSession session = searchSessionRepository
        .findById(request.searchSessionId())
        .orElseThrow(() -> new IllegalArgumentException("검색 세션을 찾을 수 없습니다."));

if (!session.getUserId().equals(request.userId())) {
    throw new IllegalArgumentException("다른 사용자의 검색 세션에는 피드백을 남길 수 없습니다.");
}

return feedbackRepository
        .findBySearchSessionIdAndBookId(
                request.searchSessionId(),
                request.bookId()
        )
        .map(existing -> {
            existing.updateType(request.type());
            return existing.getId();
        })
        .orElseGet(() -> saveNewFeedback(request, session));
```

책임:

- 검색 세션이 실제로 있는지 확인한다.
- 세션의 userId와 요청 userId가 같은지 검증해 다른 사용자의 세션에 피드백을 남기지 못하게 한다.
- 같은 `searchSessionId + bookId` 피드백이 이미 있으면 새 행을 만들지 않고 type만 갱신한다.
- 없으면 `SearchFeedback`을 새로 저장한다.

## 8. 요청 흐름 5: 피드백 조회와 개인 선호 요약

관련 파일:

- `src/main/java/com/nhnacademy/library/external/telegram/command/StatsCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/MyStatsCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/command/PreferenceCommandHandler.java`
- `src/main/java/com/nhnacademy/library/external/telegram/formatter/TelegramFeedbackFormatter.java`
- `src/main/java/com/nhnacademy/library/core/personalization/UserPreferenceContextBuilder.java`

### `/stats 검색어`

```java
String query = text.substring("/stats".length()).trim();

messageSender.sendMessage(
        sender,
        chatId,
        feedbackFormatter.formatQueryStats(
                query,
                gateway.getQueryFeedbackStats(query)
        )
);
```

책임:

- 사용자가 입력한 검색어 기준으로 GOOD/BAD 집계를 조회한다.
- `FeedbackService.getQueryFeedbackStats(query)`는 `book_search_session.query`와 연결된 피드백을 합산한다.

### `/mystats`

```java
Long userId = chatId;

messageSender.sendMessage(
        sender,
        chatId,
        feedbackFormatter.formatUserFeedback(
                gateway.getUserFeedback(userId)
        )
);
```

책임:

- 현재 Telegram chatId를 userId로 사용한다.
- 해당 사용자가 남긴 피드백을 최신순으로 가져와 Telegram 메시지로 포맷한다.

### `/preference`

```java
Long userId = chatId;

UserFeedbackProfile profile = gateway.getUserFeedbackProfile(userId);

messageSender.sendMessage(
        sender,
        chatId,
        feedbackFormatter.formatUserPreference(profile)
);
```

책임:

- GOOD/BAD 피드백 기반 사용자 선호 프로필을 조회한다.
- 사용자가 좋아하거나 싫어한 검색어와 도서 제목을 Telegram 사용자에게 보여준다.

`TelegramFeedbackFormatter`와 `UserPreferenceContextBuilder`의 차이:

- `TelegramFeedbackFormatter`: 사람이 Telegram에서 읽을 메시지 포맷을 만든다.
- `UserPreferenceContextBuilder`: LLM 프롬프트에 넣을 Context를 만든다.
- 두 클래스는 같은 `UserFeedbackProfile` 데이터를 다룰 수 있지만 목적이 다르다. 하나는 UI 응답용이고, 다른 하나는 RAG 추천 판단 보조용이다.

## 9. 요청 흐름 6: 개인화 RAG Context

흐름:

```text
BookRagService
-> FeedbackService.getUserFeedbackProfile(userId)
-> UserFeedbackProfile
-> UserPreferenceContextBuilder
-> preferenceContext
-> RAG Prompt에 삽입
```

관련 파일:

- `src/main/java/com/nhnacademy/library/core/book/service/rag/BookRagService.java`
- `src/main/java/com/nhnacademy/library/core/feedback/service/FeedbackService.java`
- `src/main/java/com/nhnacademy/library/core/personalization/UserPreferenceContextBuilder.java`
- `src/main/java/com/nhnacademy/library/core/book/service/rag/PromptTemplate.java`

BookRagService 핵심 코드:

```java
public List<BookAiRecommendationResponse> recommendBooks(Long userId, String question) {
    String normalizedQuestion = normalizeQuestion(question);

    BookSearchRequest request = new BookSearchRequest(
            normalizedQuestion,
            null,
            SearchType.RAG,
            null
    );
    Page<BookSearchResponse> searchResult =
            ragSearchStrategy.search(PageRequest.of(0, 5), request);

    List<BookSearchResponse> books = searchResult.getContent();

    if (books.isEmpty()) {
        return List.of();
    }

    String preferenceContext = buildPreferenceContext(userId);

    return recommendationGenerator.generate(
            normalizedQuestion,
            books,
            preferenceContext
    );
}
```

책임:

- 질문을 정규화한다.
- RAG 검색 전략으로 실제 DB 후보 도서를 가져온다.
- 후보가 없으면 LLM 추천 생성을 중단한다.
- userId가 있으면 사용자 피드백 프로필을 조회해 개인화 Context를 만든다.
- 검색 후보 도서와 개인화 Context를 추천 생성기에 넘긴다.

개인화 Context 생성 코드:

```java
private String buildPreferenceContext(Long userId) {
    if (userId == null) {
        return userPreferenceContextBuilder.build(null);
    }
    UserFeedbackProfile profile = feedbackService.getUserFeedbackProfile(userId);
    return userPreferenceContextBuilder.build(profile);
}
```

책임:

- userId가 없는 호출은 개인화 없이 기본 Context를 만든다.
- Telegram 검색처럼 userId가 있는 호출은 사용자의 GOOD/BAD 이력을 반영한다.

UserPreferenceContextBuilder 핵심 코드:

```java
builder.append("[사용자 선호 정보]\n");

appendSection(builder, "좋아요를 누른 검색어", profile.likedQueries());
appendSection(builder, "싫어요를 누른 검색어", profile.dislikedQueries());
appendSection(builder, "좋아요를 누른 도서", profile.likedBookTitles());
appendSection(builder, "싫어요를 누른 도서", profile.dislikedBookTitles());

builder.append("현재 질문을 최우선으로 판단하고, 사용자 선호 정보는 보조 기준으로만 사용하세요.");
```

책임:

- GOOD/BAD 피드백 이력을 LLM이 읽을 수 있는 텍스트로 변환한다.
- 선호 정보가 현재 질문을 덮어쓰지 않도록 명시한다.

프롬프트 삽입 코드:

```java
String prompt = PromptTemplate.createJsonPrompt(
        question,
        context,
        preferenceContext
);
```

우선순위:

```text
1. 현재 사용자 질문
2. 검색된 실제 후보 도서
3. 사용자 선호 정보
```

개인화 정보는 추천 사유와 우선순위를 보조하는 기준이다. 사용자가 "스프링 입문서"를 물었는데 과거에 소설에 GOOD을 눌렀다는 이유만으로 소설을 추천하면 안 된다. 먼저 현재 질문과 DB 검색 후보의 관련성을 판단하고, 그 안에서 선호 정보를 참고해야 한다.

## 10. 외부 Feedback API와 Telegram 내부 Gateway의 차이

외부 HTTP API 흐름:

```text
외부 HTTP Client
-> FeedbackController
-> FeedbackService
-> DB
```

Telegram 흐름:

```text
Telegram
-> TelegramFeedbackGateway
-> LocalTelegramFeedbackGateway
-> FeedbackService
-> DB
```

관련 파일:

- `src/main/java/com/nhnacademy/library/front/api/FeedbackController.java`
- `src/main/java/com/nhnacademy/library/front/api/FeedbackAdminController.java`
- `src/main/java/com/nhnacademy/library/external/telegram/gateway/TelegramFeedbackGateway.java`
- `src/main/java/com/nhnacademy/library/external/telegram/gateway/LocalTelegramFeedbackGateway.java`
- `src/main/java/com/nhnacademy/library/core/feedback/service/FeedbackService.java`

HTTP Controller 코드:

```java
@PostMapping("/sessions")
public ResponseEntity<SearchSessionCreatedResponse> createSearchSession(
        @Valid @RequestBody SearchSessionCreateRequest request
) {
    Long searchSessionId = feedbackService.createSearchSession(
            request.userId(),
            request.query()
    );

    return ResponseEntity
            .created(URI.create("/api/feedback/sessions/" + searchSessionId))
            .body(new SearchSessionCreatedResponse(searchSessionId));
}

@PostMapping
public ResponseEntity<FeedbackRecordedResponse> recordFeedback(
        @Valid @RequestBody FeedbackRequest request
) {
    Long feedbackId = feedbackService.recordFeedback(request);

    return ResponseEntity
            .created(URI.create("/api/feedback/" + feedbackId))
            .body(new FeedbackRecordedResponse(feedbackId));
}
```

책임:

- `FeedbackController`는 외부 HTTP Client용 진입점이다.
- JSON request/response와 HTTP status를 다룬다.

Telegram Gateway 코드:

```java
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
}
```

책임:

- Telegram은 HTTP Controller를 직접 호출하지 않는다.
- Telegram 내부 유스케이스는 Gateway를 통해 같은 `FeedbackService`를 호출한다.
- 두 흐름은 진입점만 다르고 최종 저장/조회 규칙은 `FeedbackService`로 통일된다.

## 11. DB 구조와 저장되는 데이터

관련 파일:

- `src/main/java/com/nhnacademy/library/core/book/domain/Book.java`
- `src/main/java/com/nhnacademy/library/core/feedback/domain/BookSearchSession.java`
- `src/main/java/com/nhnacademy/library/core/feedback/domain/SearchFeedback.java`
- `src/main/resources/db/book-search-feedback.sql`
- `src/test/resources/schema-h2.sql`

### `books`

도서 원본 데이터와 RAG 검색 후보가 되는 데이터를 저장한다.

주요 컬럼:

- `id`: 도서 PK
- `isbn`: ISBN
- `title`: 제목
- `author_name`: 저자
- `publisher_name`: 출판사
- `book_content`: 도서 소개/내용
- `image_url`: Telegram 결과 이미지
- `embedding`: 도서 텍스트 embedding, PostgreSQL 기준 `vector(1024)`

Book 엔티티 embedding 코드:

```java
@Convert(converter = VectorConverter.class)
@Column(name = "embedding", columnDefinition = "vector(1024)")
@JdbcTypeCode(SqlTypes.VARCHAR)
private float[] embedding;
```

책임:

- `books.embedding`은 벡터 검색에서 query embedding과 비교되는 도서 벡터다.
- 현재 H2 테스트 스키마에서는 `embedding VARCHAR`로 대체한다.

### `book_search_session`

사용자의 검색 1회를 저장한다.

주요 컬럼:

- `id`: 검색 세션 PK
- `user_id`: Telegram chatId 또는 외부 API에서 전달한 userId
- `query`: 사용자가 입력한 검색어
- `created_at`: 검색 시각

엔티티 코드:

```java
@Entity
@Table(name = "book_search_session")
public class BookSearchSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "query", nullable = false, length = 500)
    private String query;
}
```

책임:

- 검색 결과에 붙은 GOOD/BAD 버튼이 나중에 눌려도, 어떤 검색어의 결과였는지 복원할 수 있게 한다.

### `book_search_feedback`

특정 검색 세션에서 특정 도서에 남긴 GOOD/BAD 피드백을 저장한다.

주요 컬럼:

- `id`: 피드백 PK
- `search_session_id`: `book_search_session.id` FK
- `book_id`: `books.id` FK
- `type`: `GOOD` 또는 `BAD`
- `created_at`, `updated_at`: 생성/수정 시각

SQL 핵심:

```sql
CREATE TABLE IF NOT EXISTS book_search_feedback (
    id BIGSERIAL PRIMARY KEY,
    search_session_id BIGINT NOT NULL,
    book_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_book_search_feedback_session
        FOREIGN KEY (search_session_id)
        REFERENCES book_search_session(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_book_search_feedback_book
        FOREIGN KEY (book_id)
        REFERENCES books(id),
    CONSTRAINT uk_book_search_feedback_session_book
        UNIQUE (search_session_id, book_id),
    CONSTRAINT chk_book_search_feedback_type
        CHECK (type IN ('GOOD', 'BAD'))
);
```

책임:

- 같은 검색 세션에서 같은 도서에는 피드백 1개만 저장한다.
- 사용자가 다시 누르면 `type`을 갱신한다.
- 검색 세션이 삭제되면 연결된 피드백도 삭제된다.

### embedding 관련 테이블 또는 컬럼

현재 코드 기준 embedding은 별도 테이블이 아니라 `books.embedding` 컬럼에 저장된다.

- `BookEmbeddingJdbcRepository.findPendingAfter(...)`: embedding이 null인 도서를 조회한다.
- `BookEmbeddingService`: 도서 제목/저자/내용을 합쳐 embedding input text를 만든다.
- `BookEmbeddingJdbcRepository.batchUpdateEmbeddings(...)`: 생성된 embedding을 `books.embedding`에 저장한다.
- `VectorBookSearchRepository`: `books.embedding`이 null이 아닌 도서만 대상으로 벡터 유사도 검색을 수행한다.

### semantic cache 관련 테이블

현재 working tree 기준으로 `book_search_cache` 관련 구현은 삭제된 상태다.

삭제 상태:

- `BookSearchCache.java`
- `BookSearchCacheRepository*.java`
- `SemanticCacheService.java`
- `SemanticCacheCleanupScheduler.java`
- `RecommendationCacheCodec.java`
- `src/main/resources/db/book-search-cache.sql`
- semantic cache 관련 테스트

기존 설계 문서에는 query embedding, result JSON, TTL, access count 등을 저장하는 semantic cache가 언급되어 있다. 하지만 현재 코드에는 실행 가능한 cache 계층이 없으므로, 리뷰에서는 "의도적으로 제거한 것인지, 개인화 RAG 도입 과정에서 빠진 것인지"를 확인해야 한다.

테이블 관계:

```text
books (1)
  |
  | book_search_feedback.book_id -> books.id
  v
book_search_feedback
  ^
  | book_search_feedback.search_session_id -> book_search_session.id
  |
book_search_session (1)
```

관계 의미:

- `book_search_session 1 : N book_search_feedback`
- `books 1 : N book_search_feedback`
- `book_search_feedback`는 검색 세션과 도서를 연결하는 피드백 이벤트다.

## 12. DB 적재 흐름

흐름:

```text
CSV 도서 데이터
-> CsvBookParser
-> BookParsedEvent / BookParsingCompleteEvent
-> BookParsingEventListener
-> BookBatchService
-> BookJdbcBatchRepository
-> books 테이블 적재
-> EmbeddingService / BookEmbeddingService
-> 도서별 embedding 생성
-> books.embedding 저장
-> vector search / RAG 검색에 사용
```

관련 파일:

- `src/main/java/com/nhnacademy/library/batch/init/BookDataInitializer.java`
- `src/main/java/com/nhnacademy/library/batch/init/parser/CsvBookParser.java`
- `src/main/java/com/nhnacademy/library/batch/init/Listener/BookParsingEventListener.java`
- `src/main/java/com/nhnacademy/library/batch/init/service/BookBatchService.java`
- `src/main/java/com/nhnacademy/library/batch/init/repository/BookJdbcBatchRepository.java`
- `src/main/java/com/nhnacademy/library/core/book/service/embedding/BookEmbeddingService.java`
- `src/main/java/com/nhnacademy/library/core/book/service/embedding/EmbeddingBackfillRunner.java`
- `src/main/java/com/nhnacademy/library/core/book/service/embedding/EmbeddingScheduler.java`

CSV 초기화 코드:

```java
@ConditionalOnProperty(name = "init.enabled", havingValue = "true")
public class BookDataInitializer implements ApplicationRunner {
    @Override
    public void run(ApplicationArguments args) throws Exception {
        long existingCount = bookRepository.count();

        if (existingCount > 0) {
            return;
        }

        int parsedCount = csvBookParser.parse(bookFile);
        long savedCount = bookRepository.count();
    }
}
```

책임:

- `init.enabled=true`일 때만 실행된다.
- 이미 `books` 테이블에 데이터가 있으면 중복 적재를 피하기 위해 건너뛴다.
- CSV 파싱은 `CsvBookParser`가 담당하고 실제 저장은 이벤트 흐름을 통해 수행된다.

Batch 저장 코드:

```java
List<BookRawData> uniqueBooks = removeDuplicatesByIsbn(rawBooks);

for (int start = 0; start < total; start += batchSize) {
    int end = Math.min(start + batchSize, total);
    List<Book> books = convertToEntities(uniqueBooks.subList(start, end));

    bookJdbcBatchRepository.batchInsert(books);
}
```

책임:

- 유효한 ISBN과 제목을 가진 데이터만 저장한다.
- 같은 ISBN은 한 권만 남긴다.
- JDBC batch insert로 대량 데이터를 `books` 테이블에 넣는다.

Embedding 대상 조회/저장 코드:

```java
SELECT id, title, author_name, book_content
FROM books
WHERE id > ?
  AND embedding IS NULL
  AND (
      title IS NOT NULL
      OR author_name IS NOT NULL
      OR book_content IS NOT NULL
  )
ORDER BY id
LIMIT ?
```

```java
UPDATE books
SET embedding = ?, updated_at = ?
WHERE id = ? AND embedding IS NULL
```

책임:

- embedding이 아직 없는 도서만 처리한다.
- 제목/저자/내용 중 하나라도 있는 도서를 대상으로 한다.
- 동시에 여러 작업이 돌아도 이미 채워진 embedding을 덮어쓰지 않도록 `embedding IS NULL` 조건으로 update한다.

Embedding 생성 코드:

```java
List<String> texts = books.stream()
        .map(this::createCombinedText)
        .toList();

List<float[]> embeddings = embeddingService.getEmbedding(texts);
```

책임:

- 도서별로 "제목/저자/내용"을 합친 텍스트를 만든다.
- Spring AI `EmbeddingModel`을 통해 1024차원 embedding을 생성한다.

Scheduler / Backfill:

- `EmbeddingBackfillRunner`: `embedding.backfill.enabled=true`일 때 애플리케이션 시작 시 남은 전체 embedding을 처리한다.
- `EmbeddingScheduler`: `scheduler.embedding.enabled=true`일 때 fixed delay로 `BookEmbeddingService.generateEmbeddings()`를 반복 실행한다.
- `application-dev.properties`, `application-prod.properties`에서는 `scheduler.embedding.enabled=true`로 설정되어 있다.

검증 관점:

- embedding이 완료되어야 벡터 검색과 RAG 추천 품질을 제대로 검증할 수 있다.
- embedding이 미완료여도 Telegram 명령어, callback, 피드백 저장 테스트는 가능하다.
- embedding이 미완료이면 `VectorBookSearchRepository`가 `book.embedding.isNotNull()` 조건으로 검색하므로 RAG 추천 후보 품질 검증은 제한된다.

## 13. 검색과 피드백 데이터의 관계

DB 관점 흐름:

1. 사용자가 "스프링 입문서 추천해줘"를 Telegram에 입력한다.
2. `TelegramBookSearchUseCase`가 `BookRagService.recommendBooks(chatId, query)`를 호출한다.
3. RAG 검색이 `books`에서 후보 도서를 조회한다.
4. LLM은 후보 도서 안에서 추천 결과를 생성한다.
5. Telegram은 추천 결과를 사용자에게 전송한다.
6. 추천 결과가 있으면 `book_search_session`에 `user_id=chatId`, `query="스프링 입문서 추천해줘"`를 저장한다.
7. 각 추천 도서 메시지에 `fb:{searchSessionId}:{bookId}:{GOOD|BAD}` 버튼을 붙인다.
8. 사용자가 특정 도서의 GOOD/BAD 버튼을 클릭한다.
9. `FeedbackCallbackHandler`가 callback data를 `FeedbackRequest`로 변환한다.
10. `FeedbackService.recordFeedback`가 `book_search_feedback`에 `search_session_id`, `book_id`, `type`을 저장하거나 수정한다.
11. 이후 `/mystats`, `/stats`, `/preference`에서 이 데이터를 조회한다.
12. 개인화 RAG에서는 같은 데이터를 `UserFeedbackProfile`로 요약해 LLM 프롬프트 Context에 넣는다.

핵심 연결:

```text
Telegram chatId
-> book_search_session.user_id

사용자 query
-> book_search_session.query

추천 도서 ID
-> books.id

GOOD/BAD 버튼
-> fb:{book_search_session.id}:{books.id}:{FeedbackType}

피드백 저장
-> book_search_feedback(search_session_id, book_id, type)
```

이 구조 덕분에 단순히 "사용자가 어떤 책을 좋아했다"만 저장하는 것이 아니라, "어떤 검색 의도에서 어떤 책을 좋게/나쁘게 봤는가"까지 저장된다.

## 14. Hallucination 방지 흐름

RAG 추천에서 중요한 규칙:

- LLM은 검색된 도서 후보 안에서만 추천해야 한다.
- 후보에 없는 도서명, 저자명, 출판사명은 생성하면 안 된다.
- 관련도 임계값을 통과한 후보가 없으면 억지로 fallback 추천하지 않는 방향을 검토해야 한다.
- 방지는 프롬프트만으로 충분하지 않다. 검색 결과 검증 로직과 함께 처리해야 한다.

프롬프트 규칙 코드:

```java
- id는 반드시 도서 데이터의 "- ID:" 숫자를 그대로 복사하세요.
- id를 0으로 만들거나 새로운 ID를 생성하지 마세요.
- 적절한 도서가 없다면 빈 배열 []을 반환하세요.
- 입력 데이터에 없는 필드는 추측하지 마세요.
```

책임:

- LLM에게 후보 도서 ID만 사용하도록 지시한다.
- 빈 결과가 가능하다는 선택지를 제공해 억지 추천을 줄인다.

검색 후보 검증 코드:

```java
Set<Long> retrievedBookIds = books.stream()
        .map(BookSearchResponse::getId)
        .collect(Collectors.toSet());

List<BookAiRecommendationResponse> recommendations =
        JsonParser.parseRecommendations(
                rawResponse,
                retrievedBookIds
        );
```

```java
List<BookAiRecommendationResponse> validRecommendations =
        recommendations.stream()
                .filter(recommendation ->
                        recommendation != null
                                && recommendation.id() > 0
                                && allowedBookIds.contains(recommendation.id())
                )
                .toList();
```

책임:

- LLM이 반환한 ID가 검색 후보 ID 목록에 포함된 경우만 통과시킨다.
- 후보 밖의 도서는 JSON에 있어도 최종 추천에서 제거된다.

현재 리뷰 포인트:

```java
if (recommendations.isEmpty()) {
    return createFallbackRecommendations(books);
}
```

현재 `RagRecommendationGenerator`는 검증 후 추천이 비면 검색 상위 도서를 fallback으로 반환한다. 이 fallback은 "DB에 없는 책을 생성하지 않는다"는 점에서는 안전하지만, "관련도 임계값을 통과한 후보가 없으면 억지 추천하지 않는다"는 방향과는 충돌할 수 있다. 코드 리뷰에서 빈 배열을 그대로 반환할지, 상위 후보 안내를 허용할지 조율해야 한다.

## 15. 코드 리뷰 조율 포인트

현재 조율해야 할 핵심은 `BookRagService`의 책임 범위다.

### 1. BookRagService 책임 범위

현재 `BookRagService`는 다음을 수행한다.

- 질문 정규화
- RAG 후보 검색 호출
- 사용자 피드백 프로필 조회
- 개인화 Context 생성
- LLM 추천 생성 호출

기존 diff 기준으로 이전 `BookRagService`는 다음도 담당했다.

- 질문 embedding 생성
- semantic cache 조회
- `BookSearchService`를 통한 검색 전략 실행
- semantic cache 저장

리뷰 질문:

- `BookRagService`가 RAG 전체 orchestration까지 책임질 것인가?
- semantic cache, embedding 생성, Top-K 후보 선별, LLM 추천 생성을 모두 한 서비스가 알도록 둘 것인가?
- 아니면 `RagSearchStrategy`, `RagRecommendationGenerator`, cache service, personalization builder를 더 명확히 분리할 것인가?

### 2. 기존 semantic cache / embedding 기반 흐름과 현재 working tree 변경 충돌

현재 working tree에서 semantic cache 관련 파일이 삭제되어 있다.

삭제된 주요 파일:

- `core/book/domain/BookSearchCache.java`
- `core/book/service/cache/SemanticCacheService.java`
- `core/book/service/cache/SemanticCacheCleanupScheduler.java`
- `core/book/service/cache/RecommendationCacheCodec.java`
- `src/main/resources/db/book-search-cache.sql`
- cache 관련 테스트

동시에 `BookRagService`에서는 `EmbeddingService` 직접 호출과 `SemanticCacheService` 조회/저장이 제거되었다.

리뷰 질문:

- semantic cache 제거가 의도된 아키텍처 변경인가?
- 개인화 Context가 들어오면 userId별 결과가 달라질 수 있는데, 기존 query-only cache key를 그대로 쓰면 개인화 결과가 섞일 수 있다. cache를 유지한다면 key에 userId 또는 preference version을 포함해야 하는가?
- cache를 제거한다면 기존 요구사항 문서와 테스트도 함께 정리해야 하는가?

### 3. 개인화 Context 방식

현재 방식은 `UserFeedbackProfile`을 텍스트로 만들어 프롬프트에 추가한다.

장점:

- 구현이 단순하다.
- GOOD/BAD 이력이 LLM 추천 사유에 바로 반영될 수 있다.

조율할 점:

- 현재는 선호 벡터가 아니라 검색어/도서 제목 요약 기반이다.
- 좋아한 도서의 embedding 평균을 만들어 retrieval 단계에 반영하는 방식은 아직 구현되어 있지 않다.
- 개인화 정보는 현재 질문과 검색 후보를 보조해야 하며, 검색 의도를 덮어쓰면 안 된다.

### 4. 추천 생성기와 RAG 검색 서비스 책임 분리

현재 역할:

- `RagSearchStrategy`: 후보 검색, Top-K, 피드백 보너스 반영
- `RagRecommendationGenerator`: Context 생성, LLM 호출, JSON 파싱, 후보 ID 검증, fallback 생성
- `BookRagService`: 두 계층을 묶고 개인화 Context를 추가

리뷰 질문:

- `RagRecommendationGenerator`가 fallback 생성까지 책임지는 것이 적절한가?
- hallucination 방지 검증은 `JsonParser`에 둘지, 별도 validator로 분리할지?
- `RagContextBuilder`가 도서 피드백 통계까지 포함하는 것이 retrieval 책임과 generation 책임 사이에서 적절한가?

### 5. 이후 Orchestrator 확장

향후 Orchestrator가 들어오면 다음 정보로 tool/API를 선택하도록 분리할 수 있다.

- `userId`
- `query`
- `intent`
- 필요한 tool parameter

예상 분기:

```text
intent=book_recommendation
-> BookRagService 또는 RAG tool 호출

intent=feedback_stats
-> FeedbackService / Feedback API 호출

intent=user_preference
-> FeedbackService.getUserFeedbackProfile 호출
```

이 구조를 고려하면 Telegram handler는 Telegram 입출력에 집중하고, 실제 기능은 core service 또는 usecase/tool 단위로 분리하는 편이 확장에 유리하다.

## 16. 최종 요약

- Telegram Bot 책임 분리: `LibraryTelegramBot`은 Update를 callback, command, natural language search로 분기하는 얇은 진입점이다.
- CommandRouter / Handler 구조: `TelegramCommandRouter`가 `TelegramCommandHandler` 목록에서 처리 가능한 handler를 찾아 `/start`, `/help`, `/stats`, `/mystats`, `/preference`를 실행한다.
- 자연어 검색 UseCase 분리: 일반 메시지는 `TelegramBookSearchUseCase`가 담당하며, RAG 추천 후 검색 세션을 만들고 GOOD/BAD 버튼을 붙인다.
- Feedback Gateway 도입: Telegram 계층은 `TelegramFeedbackGateway`를 통해 피드백 기능을 호출한다.
- HTTP Feedback API와 Telegram 내부 Gateway의 차이: HTTP는 `FeedbackController`, Telegram은 `LocalTelegramFeedbackGateway`로 진입하지만 둘 다 최종적으로 `FeedbackService`를 사용한다.
- GOOD/BAD 기반 사용자 선호 프로필: `FeedbackService.getUserFeedbackProfile`이 사용자의 좋아한/싫어한 검색어와 도서 제목을 모아 `UserFeedbackProfile`을 만든다.
- DB 검색 세션과 피드백 데이터 관계: `book_search_session`은 검색 1회, `book_search_feedback`은 그 검색에서 특정 도서에 남긴 GOOD/BAD를 저장한다.
- 도서 데이터 적재와 embedding 생성 흐름: CSV 데이터는 batch insert로 `books`에 적재되고, `BookEmbeddingService`와 scheduler/backfill이 `books.embedding`을 채운다.
- 개인화 RAG Context 확장 가능 구조: 현재는 사용자 피드백 요약을 프롬프트에 넣는 방식이며, 이후 선호 벡터 기반 retrieval 보정이나 Orchestrator tool 분기로 확장할 수 있다.

