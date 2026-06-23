package com.nhnacademy.library.core.feedback.repository;

import com.nhnacademy.library.core.feedback.domain.BookSearchSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Telegram 사용자의 도서 검색 세션 저장 및 조회를 담당하는 Repository입니다.
 * 사용자 검색 기록이나 최근 검색 명령을 구현할 때 사용
 *  관리 Entity: BookSearchSession
 *   - 기본키 타입: Long
 */
public interface BookSearchSessionRepository extends JpaRepository<BookSearchSession, Long> {
    List<BookSearchSession> findByChatIdOrderByCreatedAtDesc(Long chatId);
}
