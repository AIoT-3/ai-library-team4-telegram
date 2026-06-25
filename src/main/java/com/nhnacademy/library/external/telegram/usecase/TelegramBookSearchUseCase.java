package com.nhnacademy.library.external.telegram.usecase;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookRecommendationDetails;
import com.nhnacademy.library.core.book.service.rag.BookRagService;
import com.nhnacademy.library.core.book.service.rag.BookRecommendationAssembler;
import com.nhnacademy.library.external.telegram.formatter.TelegramSearchResultFormatter;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.keyboard.TelegramKeyboardFactory;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramBookSearchUseCase {

    private final BookRagService bookRagService;
    private final BookRecommendationAssembler recommendationAssembler;
    private final TelegramFeedbackGateway gateway;
    private final TelegramSearchResultFormatter searchResultFormatter;
    private final TelegramKeyboardFactory keyboardFactory;
    private final TelegramMessageSender messageSender;

    /**
     * 자연어 검색을 RAG 추천으로 처리하고, 결과별 피드백 버튼을 붙여 전송한다.
     */
    public void search(AbsSender sender, Long chatId, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            messageSender.sendMessage(sender, chatId, "검색어를 입력해주세요.");
            return;
        }

        String normalizedKeyword = keyword.trim();

        try {
            List<BookAiRecommendationResponse> recommendations =
                    bookRagService.recommendBooks(chatId, normalizedKeyword);

            List<BookRecommendationDetails> books =
                    recommendationAssembler.assemble(recommendations);

            if (books.isEmpty()) {
                messageSender.sendMessage(sender, chatId, "검색 결과가 없습니다.");
                return;
            }

            Long searchSessionId = gateway.createSearchSession(chatId, normalizedKeyword);

            messageSender.sendMessage(
                    sender,
                    chatId,
                    searchResultFormatter.formatHeader(normalizedKeyword, books.size())
            );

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
        } catch (RuntimeException exception) {
            log.error("[Telegram] 검색 실패: keyword={}", normalizedKeyword, exception);
            messageSender.sendMessage(
                    sender,
                    chatId,
                    "검색 중 오류가 발생했습니다. 다시 시도해주세요."
            );
        }
    }
}
