# Telegram Bot 리팩토링 및 개인화 기능 정리

## 1. 리팩토링 목적

이번 리팩토링의 목적은 Telegram Bot 기능이 하나의 클래스에 집중되지 않도록 책임을 분리하고, 명령어 처리 구조를 확장 가능한 형태로 개선하는 것이다.

기존에는 `LibraryTelegramBot` 클래스가 메시지 수신, 명령어 판단, 검색 요청 처리, 피드백 처리까지 여러 책임을 함께 가지고 있었다.

이를 개선하기 위해 Telegram Bot은 Update 수신과 흐름 분기만 담당하고, 실제 기능 처리는 각 전용 컴포넌트로 분리했다.

---

## 2. 리팩토링 전 문제점

- `LibraryTelegramBot` 클래스가 많은 책임을 가지고 있었다.
- 명령어가 추가될 때마다 Bot 클래스 내부 조건문이 늘어날 가능성이 있었다.
- `/stats`, `/mystats`, `/preference` 등 기능별 처리가 명확히 분리되지 않았다.
- Telegram API의 `chatId`와 서비스 내부의 `userId` 개념이 섞일 수 있었다.
- 잘못된 명령어 입력 시 어떤 명령어가 잘못되었는지 사용자에게 명확히 안내되지 않았다.
- 사용자 피드백을 저장하고 있었지만, 이를 개인화 선호 정보로 활용하는 구조는 부족했다.

---

## 3. 리팩토링 방향

Telegram Bot의 구조를 다음과 같이 분리했다.

```text
LibraryTelegramBot
├── Callback Query 처리
│   └── FeedbackCallbackHandler
│
├── 명령어 처리
│   └── TelegramCommandRouter
│       ├── StartCommandHandler
│       ├── HelpCommandHandler
│       ├── StatsCommandHandler
│       ├── MyStatsCommandHandler
│       └── PreferenceCommandHandler
│
└── 일반 검색 처리
    └── TelegramBookSearchUseCase
```

---

## 4. 주요 변경 사항

## 4.1 TelegramCommandRouter 추가

명령어 처리를 `TelegramCommandRouter`로 분리했다.

`TelegramCommandRouter`는 등록된 `TelegramCommandHandler` 목록을 순회하면서 현재 입력된 명령어를 처리할 수 있는 Handler를 찾는다.

```java
@Component
@RequiredArgsConstructor
public class TelegramCommandRouter {

    private final List<TelegramCommandHandler> handlers;
    private final TelegramMessageSender messageSender;

    public void route(AbsSender sender, Long chatId, String text) {
        handlers.stream()
                .filter(handler -> handler.supports(text))
                .findFirst()
                .ifPresentOrElse(
                        handler -> handler.handle(sender, chatId, text),
                        () -> messageSender.sendMessage(
                                sender,
                                chatId,
                                text + " 은/는 지원하지 않는 명령어입니다."
                        )
                );
    }
}
```

이를 통해 새로운 명령어가 추가되어도 Router 내부 조건문을 수정하지 않고, 새로운 Handler만 추가하면 된다.

---

## 4.2 TelegramCommandHandler 기반 명령어 분리

각 명령어는 `TelegramCommandHandler` 구현체로 분리했다.

```text
/start       → StartCommandHandler
/help        → HelpCommandHandler
/stats       → StatsCommandHandler
/mystats     → MyStatsCommandHandler
/preference  → PreferenceCommandHandler
```

각 Handler는 다음 두 가지 책임만 가진다.

```text
1. supports(text)
   - 현재 입력된 명령어를 자신이 처리할 수 있는지 판단한다.

2. handle(sender, chatId, text)
   - 실제 명령어 기능을 수행한다.
```

이 구조를 통해 명령어별 책임이 명확해지고, 기능 추가 및 수정 범위를 줄일 수 있었다.

---

## 4.3 /start 명령어 개선

`/start` 명령어는 봇 시작 안내와 함께 `/help` 명령어 사용을 유도하도록 개선했다.

```java
@Override
public void handle(AbsSender sender, Long chatId, String text) {
    messageSender.sendMessage(
            sender,
            chatId,
            "AI 도서관 봇이 시작되었습니다.\n\n/help 를 입력하면 사용 가능한 명령어를 볼 수 있습니다."
    );
}
```

이를 통해 사용자가 봇을 처음 실행했을 때 다음 행동을 쉽게 이해할 수 있도록 했다.

---

## 4.4 /help 명령어 추가

사용 가능한 명령어를 한 번에 확인할 수 있도록 `/help` 명령어를 추가했다.

```text
▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬
AI 도서관 봇 명령어 안내
▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬

[도서 검색]
❗ 명령어가 아닌 일반 문장을 입력하면 AI가 도서를 추천합니다.
▶ 예: 스프링 입문서 추천해줘

[시작]
/start
▶ 봇을 시작하고 기본 안내를 확인합니다.

[도움말]
/help
▶ 사용할 수 있는 명령어 목록을 확인합니다.

[피드백 통계]
/stats 검색어
▶ 특정 검색어에 대한 피드백 통계를 확인합니다.
▶ 예: /stats 스프링

/mystats
▶ 내가 남긴 도서 피드백 목록을 확인합니다.

[개인화]
/preference
▶ 내가 남긴 피드백을 기반으로 개인 선호 요약을 확인합니다.
```

`/stop` 명령어는 제외했다.  
사용자별로 봇을 실제 비활성화하려면 별도의 상태 저장 구조가 필요하기 때문에, 현재 단계에서는 불필요한 기능으로 판단했다.

---

## 4.5 잘못된 명령어 안내 개선

기존에는 지원하지 않는 명령어에 대해 단순히 안내 메시지만 출력했다.

개선 후에는 사용자가 입력한 명령어를 포함하여 어떤 명령어가 잘못되었는지 명확히 보여준다.

```java
text + " 은/는 지원하지 않는 명령어입니다."
```

예시:

```text
/string 은/는 지원하지 않는 명령어입니다.
```

이를 통해 사용자가 입력 실수를 더 쉽게 인지할 수 있다.

---

## 4.6 /stats 명령어 정리

`/stats` 명령어는 특정 검색어에 대한 피드백 통계를 조회하는 기능으로 정리했다.

예시:

```text
/stats 스프링
```

역할:

```text
특정 검색어 기준으로 GOOD / BAD 피드백 통계를 확인한다.
```

담당 클래스:

```text
StatsCommandHandler
```

---

## 4.7 /mystats 명령어 정리

`/mystats` 명령어는 사용자가 직접 남긴 도서 피드백 목록을 조회하는 기능으로 분리했다.

역할:

```text
현재 Telegram 사용자 기준으로 내가 남긴 GOOD / BAD 피드백 목록을 확인한다.
```

담당 클래스:

```text
MyStatsCommandHandler
```

---

## 4.8 /preference 명령어 추가

사용자의 피드백을 기반으로 개인 선호 요약을 확인할 수 있도록 `/preference` 명령어를 추가했다.

역할:

```text
사용자가 남긴 GOOD / BAD 피드백을 기반으로 개인 선호 정보를 요약한다.
```

예상 출력 정보:

```text
- 좋아요를 누른 검색어
- 싫어요를 누른 검색어
- 좋아요를 누른 도서
- 싫어요를 누른 도서
```

이를 통해 단순 피드백 조회를 넘어서, 사용자 선호 정보를 구성할 수 있는 기반을 마련했다.

---

## 5. chatId와 userId 구분

Telegram API에서는 메시지를 주고받기 위해 `chatId`를 사용한다.

하지만 서비스 내부에서는 사용자를 식별하는 의미로 `userId`를 사용한다.

따라서 Telegram Adapter 내부에서는 `chatId`를 사용하고, Core 또는 Gateway 계층으로 전달할 때는 `userId` 개념으로 변환한다.

```java
Long userId = chatId;
```

정리하면 다음과 같다.

```text
Telegram API 수신/전송 영역 → chatId
서비스 내부 피드백/개인화 영역 → userId
```

이렇게 구분함으로써 외부 API 용어와 내부 도메인 용어가 섞이는 문제를 줄였다.

---

## 6. 현재 명령어 목록

| 명령어 | 기능 |
|---|---|
| `/start` | 봇 시작 안내 |
| `/help` | 사용 가능한 명령어 목록 확인 |
| `/stats 검색어` | 특정 검색어에 대한 피드백 통계 확인 |
| `/mystats` | 내가 남긴 피드백 목록 확인 |
| `/preference` | 내 피드백 기반 개인 선호 요약 확인 |
| 일반 문장 | AI 도서 추천 요청 |

---

## 7. 개인화 기능 현재 상태

현재 개인화 기능은 다음 단계까지 구현했다.

```text
1. 사용자가 도서를 검색한다.
2. 추천 결과에 대해 GOOD / BAD 피드백을 남긴다.
3. 피드백은 userId 기준으로 저장된다.
4. /mystats 명령어로 내가 남긴 피드백 목록을 확인할 수 있다.
5. /preference 명령어로 피드백 기반 선호 요약을 확인할 수 있다.
```

현재 단계의 개인화는 추천 결과에 직접 반영되기 전 단계이다.

즉, 현재는 다음을 위한 기반 구축 단계이다.

```text
사용자 피드백 수집
→ 사용자 선호 프로필 생성
→ 이후 RAG 검색 및 LLM Context에 반영
```

---

## 8. Hallucination 방지 방향

도서 추천 시스템에서 가장 중요한 것은 LLM이 실제 DB에 없는 도서를 생성하지 않도록 막는 것이다.

이를 위해 다음 원칙을 적용할 예정이다.

```text
1. LLM은 반드시 검색된 도서 후보 안에서만 추천한다.
2. 후보에 없는 도서명, 저자명, 출판사명은 생성하지 않는다.
3. 현재 질문과 관련 없는 도서는 추천하지 않는다.
4. 관련 후보가 부족하면 억지로 추천하지 않고 부족하다고 응답한다.
5. 검색 관련도 임계값을 넘지 못한 결과는 fallback으로 추천하지 않는다.
```

즉, Hallucination 방지는 프롬프트만으로 처리하지 않고, 검색 결과 검증 로직과 함께 적용한다.

---

## 9. LLM Context 개선 방향

개인화 추천을 위해 LLM Context는 다음 구조로 개선할 예정이다.

```text
[역할]
너는 도서 추천 AI입니다.

[현재 사용자 질문]
사용자가 입력한 현재 검색 문장

[사용자 선호 정보]
GOOD / BAD 피드백 기반 선호 요약

[검색된 도서 후보]
RAG 검색으로 조회된 실제 DB 도서 목록

[추천 규칙]
- 반드시 후보 도서 안에서만 추천
- 현재 질문을 최우선으로 반영
- 사용자 선호는 보조 기준으로 반영
- 싫어요 경향과 유사한 도서는 우선순위를 낮춤
- 관련 없는 도서는 억지로 추천하지 않음
```

중요한 우선순위는 다음과 같다.

```text
현재 질문 > 검색된 실제 후보 > 사용자 선호
```

개인화 정보가 현재 질문보다 우선되면 추천 품질이 떨어질 수 있기 때문에, 사용자 선호는 보조 기준으로만 사용한다.

---

## 10. 내일 할 일

## 10.1 DB 상태 안정화

현재 `jm.books`가 사라지고 `ms.books`에 도서 데이터가 남아 있는 상태이므로, `ms.books`를 기준으로 `jm.books`를 복구한다.

실행 예정 SQL:

```sql
CREATE TABLE jm.books
(LIKE ms.books INCLUDING ALL);

INSERT INTO jm.books
SELECT *
FROM ms.books;

SELECT COUNT(*) FROM jm.books;
```

복구 후 피드백 데이터와 도서 ID가 꼬일 가능성이 있으므로 개발 테스트용 피드백 데이터는 초기화한다.

```sql
TRUNCATE TABLE jm.book_search_feedback, jm.book_search_session RESTART IDENTITY CASCADE;
```

---

## 10.2 Telegram 명령어 최종 테스트

다음 명령어가 정상 동작하는지 확인한다.

```text
/start
/help
/stats 스프링
/mystats
/preference
```

확인할 내용:

```text
- /start 입력 시 시작 안내 출력
- /help 입력 시 명령어 목록 출력
- 잘못된 명령어 입력 시 입력한 명령어 포함 안내 출력
- /stats 검색어 입력 시 검색어별 피드백 통계 출력
- /mystats 입력 시 내 피드백 목록 출력
- /preference 입력 시 내 선호 요약 출력
```

---

## 10.3 Hallucination 방지 로직 개선

RAG 검색 결과가 현재 질문과 충분히 관련이 없을 때, 아무 도서나 fallback으로 추천하지 않도록 개선한다.

현재 문제:

```text
임계값을 넘는 검색 결과가 없음
→ 검색 상위 5권을 fallback으로 사용
→ 질문과 무관한 도서가 추천될 수 있음
```

개선 방향:

```text
임계값을 넘는 검색 결과가 없음
→ 빈 결과 반환
→ 사용자에게 관련 도서를 찾지 못했다고 안내
```

목표:

```text
관련 없는 도서를 추천하는 것보다, 관련 도서를 찾지 못했다고 안내하는 것이 더 신뢰도 높은 동작이다.
```

---

## 10.4 사용자 선호 Context 생성

`UserFeedbackProfile`을 기반으로 LLM에 전달할 선호 Context 문자열을 생성한다.

예상 Context:

```text
[사용자 선호 정보]
- 좋아요를 누른 검색어: 스프링 입문서, 자바 백엔드
- 좋아요를 누른 도서: 토비의 스프링
- 싫어요를 누른 도서: 글쓰기 천재가 되다
- 사용자는 입문 난이도의 백엔드 개발서와 실무형 기술서를 선호하는 경향이 있습니다.
```

---

## 10.5 LLM Prompt 개선

기존 프롬프트에 다음 정보를 추가한다.

```text
1. 현재 사용자 질문
2. 사용자 선호 정보
3. 검색된 도서 후보
4. 후보 외 도서 생성 금지 규칙
5. 관련 없는 도서 추천 금지 규칙
```

프롬프트 개선 목표:

```text
- Hallucination 방지
- 후보 도서 기반 추천 강화
- 사용자 피드백 기반 개인화 반영
- 추천 사유 품질 개선
```

---

## 10.6 개인화 RAG 반영 방향 검토

우선은 RRF까지 바로 적용하지 않고, 다음 순서로 진행한다.

```text
1. 질문 기반 RAG 검색 수행
2. 사용자 피드백 프로필 조회
3. 검색 결과와 사용자 선호 정보를 함께 LLM Context에 전달
4. LLM이 현재 질문을 우선으로 하되, 사용자 선호를 보조 기준으로 반영
```

RRF는 이후 확장 단계로 남긴다.

```text
질문 기반 검색 결과
+
사용자 선호 기반 검색 결과
→ RRF로 결합
→ 최종 후보를 LLM Context에 전달
```

---

## 11. 정리

이번 리팩토링을 통해 Telegram Bot의 명령어 처리 구조를 확장 가능한 형태로 개선했다.

또한 `/mystats`, `/preference` 기능을 통해 사용자 피드백 기반 개인화 추천을 위한 기반을 마련했다.

다음 단계에서는 Hallucination 방지, 사용자 선호 Context 구성, LLM Prompt 개선을 통해 실제 추천 품질을 개선할 예정이다.