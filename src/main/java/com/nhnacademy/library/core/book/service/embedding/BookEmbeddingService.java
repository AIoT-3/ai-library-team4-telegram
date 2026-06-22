package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookEmbeddingService {

    private static final int BATCH_SIZE = 10;

    private final BookRepository bookRepository;
    private final EmbeddingService embeddingService;

    @Transactional
    public int generateEmbeddings() {
        List<Book> books =
                bookRepository.findAllByTitleIsNotNullAndBookContentIsNotNullAndEmbeddingIsNull(
                        PageRequest.of(0, BATCH_SIZE)
                );

        if (books.isEmpty()) {
            log.info("임베딩을 생성할 도서가 없습니다.");
            return 0;
        }

        List<String> texts = books.stream()
                .map(this::createCombinedText)
                .toList();

        List<float[]> embeddings =
                embeddingService.getEmbedding(texts);

        if (books.size() != embeddings.size()) {
            throw new IllegalStateException(
                    "도서 수와 임베딩 수가 일치하지 않습니다."
            );
        }

        for (int i = 0; i < books.size(); i++) {
            books.get(i).updateEmbedding(embeddings.get(i));
        }

        log.info("임베딩 생성 완료: {}권", books.size());
        return books.size();
    }

    private String createCombinedText(Book book) {
        return """
                  제목: %s
                  저자: %s
                  내용: %s
                  """.formatted(
                preprocess(book.getTitle()),
                preprocess(book.getAuthorName()),
                preprocess(book.getBookContent())
        );
    }

    private String preprocess(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}
