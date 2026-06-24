# Feedback API 리팩토링 정리

## 1. 리팩토링 배경

기존 피드백 기능은 **Telegram Bot 중심**으로 설계되어 있었다.

이로 인해 `core`, `service`, `dto`, `API` 계층에서도 Telegram 전용 용어인 `chatId`가 노출되는 문제가 있었다.

이번 리팩토링의 목적은 다음과 같다.

- Telegram 의존성을 `adapter` 계층 내부로 제한한다.
- Core 및 API 계층에서는 일반적인 사용자 식별자인 `userId`를 사용한다.
- Telegram 외의 Web, Mobile, 외부 API 클라이언트도 피드백 기능을 사용할 수 있게 한다.

---

## 2. 1차 리팩토링 범위

1차 리팩토링은 Telegram 전용 용어를 `core`, `service`, `dto`, `API` 노출 영역에서 제거하는 단계이다.

### 2.1 변경 요약

| 구분 | 변경 전 | 변경 후 |
|---|---|---|
| API 요청/응답 | `chatId` | `userId` |
| Service 계층 | `chatId` 중심 | `userId` 중심 |
| DTO | Telegram 용어 포함 | 일반 사용자 용어 사용 |
| DB 컬럼 | `chat_id` | 기존 유지 |
| Telegram Adapter 내부 | `chatId` | 기존 유지 |

### 2.2 1차 리팩토링 핵심

```text
core/service/dto/API 노출 이름에서 Telegram 전용 용어 제거
Java 코드에서는 userId 사용
DB 컬럼은 기존 chat_id 유지
Telegram adapter 내부 chatId는 유지
```

이 구조는 DB 마이그레이션 없이 API와 서비스 계층의 의미를 정리할 수 있는 가장 안전한 중간 단계이다.

---

## 3. 계층별 책임 분리

| 계층 | 사용하는 식별자 | 설명 |
|---|---|---|
| API Layer | `userId` | 외부 클라이언트가 사용하는 일반 사용자 식별자 |
| Service Layer | `userId` | Telegram에 종속되지 않는 비즈니스 로직 식별자 |
| DTO | `userId` | API 요청/응답에서 노출되는 필드 |
| Repository / Entity | `chatId` 또는 `chat_id` | 기존 DB 구조 유지 |
| Telegram Adapter | `chatId` | Telegram 플랫폼의 실제 chat id 처리 |

즉, 외부 API와 core 로직은 `userId`를 사용하고, Telegram 전용 `chatId`는 Telegram adapter 내부에서만 다룬다.

---


