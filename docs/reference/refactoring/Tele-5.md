# Telegram chatId 식별자 정리

## 1. 목적

Telegram 담당 영역에서는 사용자를 Telegram `chatId`로 식별한다.

기존 코드 일부는 Telegram 계층 안에서도 `userId`라는 변수명과 파라미터명을 사용하고 있었다. 실제 값은 `chatId`였지만, core 계층의 일반 사용자 식별자와 Telegram 외부 식별자가 섞여 보일 수 있었다.

이번 수정은 Telegram 어댑터 경계에서는 `chatId` 명칭을 유지하고, core 서비스 호출 시 같은 값을 전달하는 구조를 명확히 하기 위한 것이다.

## 2. 변경 사항

### 2.1 TelegramFeedbackGateway 파라미터명 변경

Telegram gateway 포트의 사용자 식별자 파라미터명을 `userId`에서 `chatId`로 변경했다.

대상 메서드는 다음과 같다.

```java
Long createSearchSession(Long chatId, String query);

List<FeedbackResponse> getUserFeedback(Long chatId);

UserFeedbackProfile getUserFeedbackProfile(Long chatId);
```

### 2.2 LocalTelegramFeedbackGateway 구현 정리

`LocalTelegramFeedbackGateway`는 Telegram 어댑터 구현체이므로 파라미터명을 `chatId`로 맞췄다.

다만 위임 대상인 `FeedbackService`는 core 계층 서비스이므로 기존 `userId` 계약을 그대로 사용한다. 즉, Telegram의 `chatId` 값을 core의 사용자 식별자 값으로 전달한다.

```java
return feedbackService.createSearchSession(chatId, query);
```

### 2.3 명령어 Handler의 불필요한 별칭 제거

`/mystats`, `/preference` 처리에서 다음과 같은 별칭 변수를 제거했다.

```java
Long userId = chatId;
```

Telegram 계층에서는 다음처럼 `chatId`를 직접 사용한다.

```java
gateway.getUserFeedback(chatId);
gateway.getUserFeedbackProfile(chatId);
```

## 3. 역할 경계

이번 수정은 Telegram 담당 범위만 정리했다.

- Telegram 계층: `chatId` 명칭 사용
- core 계층: 기존 `userId` 명칭 유지
- RAG 개인화 점수 계산 및 `BookSearchResponse` 확장: core/RAG 담당 범위

따라서 `BookSearchResponse`, `BookRagService`, `FeedbackService`의 메서드 계약은 변경하지 않았다.

## 4. 개인화 DTO 관련 메모

AI 도서관 비서 컨트롤러는 Telegram에서 `/assistant/ask`로 호출한다.

요청 DTO는 자연어 질문만 전달한다.

```java
public record AskRequest(
        String message
) {
}
```

응답은 추천 도서별 피드백 버튼을 만들 수 있도록 `bookId`와 출력 문구 `text`를 함께 내려준다. 이 응답 DTO는 Telegram 전용이 아니라 controller와 Telegram gateway가 함께 사용하는 공용 DTO로 둔다.

```java
public record AssistantBookAnswer(
        Long bookId,
        String text
) {
}
```

컨트롤러 응답 타입은 단일 객체가 아니라 리스트다.

```java
@PostMapping("/ask")
public ResponseEntity<List<AssistantBookAnswer>> ask(@RequestBody AskRequest request) {
    List<AssistantBookAnswer> answers = aiLibraryAssistantAgent.ask(request.message());
    return ResponseEntity.ok(answers);
}
```

Telegram은 이 응답의 각 항목을 메시지로 전송하고, `bookId`를 사용해 GOOD/BAD 피드백 버튼을 붙인다.

## 5. core/agent 요청 반영 사항

core/agent 담당 쪽에서 Telegram 검색 요청은 `AiLibraryAssistantAgent` 호출용 테스트 컨트롤러인 `/assistant/ask`로 보내면 된다고 전달받았다.

초기 컨트롤러 예시는 다음처럼 단일 문자열 답변만 반환하는 형태였다.

```java
public record AskResponse(String answer) {
}
```

하지만 Telegram은 추천 도서마다 GOOD/BAD 피드백 버튼을 붙여야 한다. 피드백 버튼 callback에는 검색 세션 ID와 도서 ID가 필요하므로, 단일 답변 문자열만으로는 어떤 도서에 대한 피드백인지 저장할 수 없다.

따라서 Telegram 쪽 요구사항으로 응답 계약을 다음처럼 조정했다.

```text
단일 answer 문자열
→ 추천 도서별 응답 List
→ 각 항목은 bookId와 Telegram에 출력할 text 포함
```

최종 합의한 응답 형태는 다음과 같다.

```java
public record AssistantBookAnswer(
        Long bookId,
        String text
) {
}
```

컨트롤러는 `List<AssistantBookAnswer>`를 반환한다.

```java
@PostMapping("/ask")
public ResponseEntity<List<AssistantBookAnswer>> ask(@RequestBody AskRequest request) {
    return ResponseEntity.ok(aiLibraryAssistantAgent.ask(request.message()));
}
```

이렇게 하면 agent/core는 추천 결과를 자연어 문장으로 구성해서 `text`에 담고, Telegram은 `bookId`만 사용해 기존 피드백 저장 흐름을 유지할 수 있다.

## 6. Telegram 검색 흐름 변경

기존 Telegram 검색 흐름은 `BookRagService`를 직접 호출했다.

```java
List<BookAiRecommendationResponse> recommendations =
        bookRagService.recommendBooks(chatId, normalizedKeyword);

List<BookRecommendationDetails> books =
        recommendationAssembler.assemble(recommendations);
```

이 구조는 Telegram 계층이 RAG 내부 서비스와 추천 조립 로직을 직접 알고 있어야 했다.

수정 후에는 Telegram이 `AiLibraryAssistantGateway`를 통해 AI 도서관 비서 계약만 바라본다.

```java
List<AssistantBookAnswer> answers =
        assistantGateway.ask(normalizedKeyword);
```

Telegram은 응답 리스트를 순회하면서 각 항목을 메시지로 전송한다.

```java
messageSender.sendMessage(
        sender,
        chatId,
        searchResultFormatter.formatBook(i + 1, answer),
        keyboardFactory.createFeedbackKeyboard(searchSessionId, answer.bookId())
);
```

이 변경으로 Telegram 담당 영역은 다음 책임만 가진다.

- 사용자 입력을 `message`로 전달
- 응답 `text`를 Telegram 메시지로 출력
- 응답 `bookId`로 피드백 버튼 생성
- 검색 세션 생성 및 GOOD/BAD callback 저장 흐름 유지

RAG 검색, 개인화 점수 계산, AI 추천 문장 생성은 core/agent 담당 영역으로 분리한다.

## 7. 추가된 파일

이번 변경으로 추가된 주요 파일은 다음과 같다.

```text
src/main/java/com/nhnacademy/library/core/assistant/dto/AssistantBookAnswer.java
src/main/java/com/nhnacademy/library/front/api/AiLibraryAssistantController.java
src/main/java/com/nhnacademy/library/external/telegram/gateway/AiLibraryAssistantGateway.java
src/main/java/com/nhnacademy/library/external/telegram/gateway/HttpAiLibraryAssistantGateway.java
```

`AiLibraryAssistantAgent` 자체는 agent 담당자가 구현한 bean을 사용한다. 이 문서와 Telegram 코드는 agent 구현체를 새로 만들지 않는다.

## 8. 남은 확인 사항

agent 담당 구현체는 Spring bean 이름이 `aiLibraryAssistantAgent`로 등록되어 있어야 한다.

또한 `ask(String message)` 호출 결과는 `List<AssistantBookAnswer>` 형태로 내려와야 한다.

```java
List<AssistantBookAnswer> ask(String message);
```

만약 agent 쪽 실제 패키지나 메서드 시그니처가 다르면, `AiLibraryAssistantController`의 agent 연결 부분만 해당 계약에 맞춰 조정하면 된다.
