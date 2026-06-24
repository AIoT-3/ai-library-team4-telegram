## 4. 3차 리팩토링 범위

3차 리팩토링의 목적은 `LibraryTelegramBot`의 책임을 줄이고, Telegram Adapter 내부의 메시지 처리 구조를 명령어 처리와 검색 처리로 분리하는 것이다.

2.5차 리팩토링까지는 Telegram Adapter가 `FeedbackService`를 직접 의존하지 않도록 `TelegramFeedbackGateway`를 도입하였다.

하지만 `LibraryTelegramBot`은 여전히 다음 책임을 직접 가지고 있었다.

```text
Update 수신
Callback Query 분기
/start 명령 처리
/stats 명령 처리
/mystats 명령 처리
미지원 명령어 처리
일반 텍스트 검색 처리
RAG 추천 호출
추천 결과 조립
검색 세션 생성
Telegram 메시지 전송
검색 오류 처리
```

3차 리팩토링에서는 `LibraryTelegramBot`을 Telegram Update 수신과 라우팅 역할로 축소하고, 실제 명령어 처리와 검색 처리는 별도 컴포넌트로 분리하였다.

---

### 4.1 변경 전 구조

기존 구조에서는 `LibraryTelegramBot`이 Telegram 메시지 처리 흐름 대부분을 직접 담당하였다.

```text
LibraryTelegramBot
├─ Callback Query 처리
├─ /start 처리
├─ /stats 처리
├─ /mystats 처리
├─ 일반 텍스트 검색 처리
├─ BookRagService 호출
├─ BookRecommendationAssembler 호출
├─ TelegramFeedbackGateway 호출
├─ Formatter 호출
├─ KeyboardFactory 호출
└─ MessageSender 호출
```

이 구조는 기능이 늘어날수록 `LibraryTelegramBot`이 계속 커지는 문제가 있었다.

---

### 4.2 변경 후 구조

3차 리팩토링 이후 구조는 다음과 같다.

```text
LibraryTelegramBot
├─ Callback Query → FeedbackCallbackHandler
├─ Slash Command → TelegramCommandRouter
└─ 일반 텍스트 → TelegramBookSearchUseCase
```

`LibraryTelegramBot`은 더 이상 개별 명령어나 검색 흐름의 세부 로직을 직접 알지 않는다.

---

### 4.3 패키지 구조 변경

Telegram Adapter 내부에 `command`, `router`, `usecase` 패키지를 추가하였다.

```text
external.telegram
├── bot
│   └── LibraryTelegramBot
├── callback
│   └── FeedbackCallbackHandler
├── command
│   ├── TelegramCommandHandler
│   ├── StartCommandHandler
│   ├── StatsCommandHandler
│   └── MyStatsCommandHandler
├── router
│   └── TelegramCommandRouter
├── usecase
│   └── TelegramBookSearchUseCase
├── config
│   ├── TelegramBotConfig
│   └── TelegramBotProperties
├── formatter
│   ├── TelegramFeedbackFormatter
│   └── TelegramSearchResultFormatter
├── gateway
│   ├── TelegramFeedbackGateway
│   └── LocalTelegramFeedbackGateway
├── keyboard
│   └── TelegramKeyboardFactory
└── sender
    └── TelegramMessageSender
```

---

### 4.4 LibraryTelegramBot 책임 축소

`LibraryTelegramBot`은 Telegram Long Polling Bot 구현체로서 Update를 수신하고, Update 타입에 따라 적절한 컴포넌트로 위임한다.

변경 후 핵심 흐름은 다음과 같다.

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

    log.info("[Telegram] chatId={}, text={}", chatId, text);

    if (text.startsWith("/")) {
        commandRouter.route(this, chatId, text);
        return;
    }

    bookSearchUseCase.search(this, chatId, text);
}
```

변경 후 `LibraryTelegramBot`의 주요 책임은 다음으로 제한된다.

| 책임 | 설명 |
|---|---|
| Bot Token / Username 제공 | `TelegramLongPollingBot` 구현에 필요한 값 반환 |
| Update 수신 | Telegram Long Polling으로 들어온 Update 수신 |
| Callback 분기 | Callback Query는 `FeedbackCallbackHandler`로 위임 |
| Command 분기 | `/` 명령어는 `TelegramCommandRouter`로 위임 |
| 일반 메시지 분기 | 자연어 검색 요청은 `TelegramBookSearchUseCase`로 위임 |

---

### 4.5 TelegramCommandHandler 도입

명령어 처리 로직을 공통 인터페이스로 분리하였다.

```java
public interface TelegramCommandHandler {

    boolean supports(String text);

    void handle(AbsSender sender, Long chatId, String text);
}
```

각 명령어는 이 인터페이스를 구현한다.

| Handler | 담당 명령어 |
|---|---|
| `StartCommandHandler` | `/start` |
| `StatsCommandHandler` | `/stats 검색어` |
| `MyStatsCommandHandler` | `/mystats` |

이 구조를 통해 새로운 Telegram 명령어가 추가되더라도 `LibraryTelegramBot`을 수정하지 않고 Handler만 추가할 수 있다.

---

### 4.6 TelegramCommandRouter 추가

`TelegramCommandRouter`는 등록된 `TelegramCommandHandler` 목록 중 현재 명령어를 처리할 수 있는 Handler를 찾아 실행한다.

```text
TelegramCommandRouter
├─ StartCommandHandler
├─ StatsCommandHandler
└─ MyStatsCommandHandler
```

처리 가능한 Handler가 없으면 미지원 명령어 메시지를 전송한다.

```text
지원하지 않는 명령어입니다.
```

이로써 `LibraryTelegramBot` 안에 있던 `/start`, `/stats`, `/mystats`, 미지원 명령어 분기 로직이 제거되었다.

---

### 4.7 TelegramBookSearchUseCase 추가

일반 텍스트 검색 흐름은 `TelegramBookSearchUseCase`로 분리하였다.

`TelegramBookSearchUseCase`는 다음 흐름을 담당한다.

```text
일반 텍스트 검색어
→ BookRagService.recommendBooks()
→ BookRecommendationAssembler
→ TelegramFeedbackGateway.createSearchSession()
→ TelegramSearchResultFormatter
→ TelegramKeyboardFactory
→ TelegramMessageSender
```

이 분리를 통해 `LibraryTelegramBot`은 RAG 추천의 세부 흐름을 알 필요가 없어졌고, 검색 처리 로직은 독립적으로 테스트 가능한 구조가 되었다.

---

### 4.8 chatId와 userId 경계 정리

Telegram API에서 제공하는 식별자는 `chatId`이다.

따라서 Telegram Adapter 내부에서 메시지 전송 대상이나 Telegram 원본 식별자를 다룰 때는 `chatId`라는 이름을 유지한다.

다만 core feedback 영역은 Telegram에 종속되지 않아야 하므로 `TelegramFeedbackGateway`를 호출할 때는 `chatId`를 서비스 내부 사용자 식별자인 `userId`로 사용한다.

```text
Telegram chatId
  ↓ adapter boundary
userId
  ↓
TelegramFeedbackGateway
  ↓
FeedbackService
```

정리하면 다음과 같다.

| 위치 | 식별자 |
|---|---|
| Telegram API 수신 값 | `chatId` |
| Telegram 메시지 전송 대상 | `chatId` |
| Telegram Adapter 내부 로그 | `chatId` |
| Gateway 호출 파라미터 | `userId` |
| Core Feedback Service | `userId` |
| API 요청/응답 | `userId` |
| DB 컬럼 | `user_id` |

즉, `chatId`는 Telegram Adapter 내부 플랫폼 용어로만 남기고, core 영역으로 넘어가는 순간 `userId` 의미로 변환한다.

---

### 4.9 변경 전후 의존성 비교

변경 전:

```text
LibraryTelegramBot
├─ BookRagService
├─ BookRecommendationAssembler
├─ TelegramFeedbackGateway
├─ FeedbackCallbackHandler
├─ TelegramFeedbackFormatter
├─ TelegramSearchResultFormatter
├─ TelegramKeyboardFactory
└─ TelegramMessageSender
```

변경 후:

```text
LibraryTelegramBot
├─ TelegramBotProperties
├─ FeedbackCallbackHandler
├─ TelegramCommandRouter
└─ TelegramBookSearchUseCase
```

검색 처리 의존성은 `TelegramBookSearchUseCase`로 이동하였다.

```text
TelegramBookSearchUseCase
├─ BookRagService
├─ BookRecommendationAssembler
├─ TelegramFeedbackGateway
├─ TelegramSearchResultFormatter
├─ TelegramKeyboardFactory
└─ TelegramMessageSender
```

명령어 처리 의존성은 각 CommandHandler로 이동하였다.

```text
StartCommandHandler
└─ TelegramMessageSender

StatsCommandHandler
├─ TelegramFeedbackGateway
├─ TelegramFeedbackFormatter
└─ TelegramMessageSender

MyStatsCommandHandler
├─ TelegramFeedbackGateway
├─ TelegramFeedbackFormatter
└─ TelegramMessageSender
```

---

### 4.10 테스트 방향

3차 리팩토링 이후 테스트는 다음 단위로 분리할 수 있다.

| 테스트 대상 | 검증 내용 |
|---|---|
| `LibraryTelegramBotTest` | Callback, Command, 일반 메시지를 올바른 컴포넌트로 위임하는지 검증 |
| `TelegramCommandRouterTest` | 명령어에 맞는 Handler를 선택하는지 검증 |
| `StartCommandHandlerTest` | `/start` 응답 메시지 검증 |
| `StatsCommandHandlerTest` | `/stats 검색어` 통계 조회와 사용법 메시지 검증 |
| `MyStatsCommandHandlerTest` | `/mystats` 사용자 피드백 조회 검증 |
| `TelegramBookSearchUseCaseTest` | 검색 성공, 빈 결과, 예외 처리, 피드백 세션 생성 검증 |

---

### 4.11 3차 리팩토링 결론

3차 리팩토링을 통해 Telegram Bot의 책임을 다음과 같이 축소하였다.

| 항목 | 변경 전 | 변경 후 |
|---|---|---|
| Update 수신 | `LibraryTelegramBot` | `LibraryTelegramBot` |
| Callback 처리 | `LibraryTelegramBot` 내부 분기 | `FeedbackCallbackHandler` |
| 명령어 처리 | `LibraryTelegramBot` 내부 if문 | `TelegramCommandRouter` + `CommandHandler` |
| 일반 검색 처리 | `LibraryTelegramBot.handleSearch()` | `TelegramBookSearchUseCase` |
| RAG 호출 | `LibraryTelegramBot` | `TelegramBookSearchUseCase` |
| 피드백 통계 명령 | `LibraryTelegramBot` | `StatsCommandHandler`, `MyStatsCommandHandler` |

3차 리팩토링의 핵심은 다음과 같다.

> `LibraryTelegramBot`을 Telegram Update 수신과 라우팅 전용 컴포넌트로 줄이고,  
> 명령어 처리와 검색 처리 로직을 각각 Handler와 UseCase로 분리한다.

최종 구조는 다음과 같다.

```text
Telegram Update
  ↓
LibraryTelegramBot
  ├─ Callback Query → FeedbackCallbackHandler
  ├─ Slash Command → TelegramCommandRouter → TelegramCommandHandler
  └─ Text Search → TelegramBookSearchUseCase
```