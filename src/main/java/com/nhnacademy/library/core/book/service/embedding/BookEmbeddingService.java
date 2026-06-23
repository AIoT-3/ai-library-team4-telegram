package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookEmbeddingService {

    @Value("${app.batch.embedding.request-size:32}")
    private int batchSize;

    private final BookRepository bookRepository;
    private final EmbeddingService embeddingService;
    private final EntityManager entityManager;

    @Transactional
    public int generateEmbeddings() {
        validateBatchSize();

        List<Book> books =
                bookRepository.findAllByTitleIsNotNullAndBookContentIsNotNullAndEmbeddingIsNull(
                        PageRequest.of(0, batchSize)
                );

        if (books.isEmpty()) {
            log.info("임베딩을 생성할 도서가 없습니다.");
            return 0;
        }

        List<String> texts = books.stream()
                .map(this::createCombinedText)
                .toList();

        long apiStart = System.currentTimeMillis();
        List<float[]> embeddings = embeddingService.getEmbedding(texts);
        long apiMs = System.currentTimeMillis() - apiStart;

        if (books.size() != embeddings.size()) {
            throw new IllegalStateException(
                    "도서 수와 임베딩 수가 일치하지 않습니다. books=" + books.size()
                            + ", embeddings=" + embeddings.size()
            );
        }

        long saveStart = System.currentTimeMillis();

        for (int i = 0; i < books.size(); i++) {
            books.get(i).updateEmbedding(embeddings.get(i));
        }

        bookRepository.saveAll(books);
        bookRepository.flush();
        entityManager.clear();

        long saveMs = System.currentTimeMillis() - saveStart;

        log.info("임베딩 생성 완료: {}권, batchSize={}, API={}ms, 저장={}ms",
                books.size(), batchSize, apiMs, saveMs);

        return books.size();
    }

    private void validateBatchSize() {
        if (batchSize < 1 || batchSize > 32) {
            throw new IllegalArgumentException(
                    "임베딩 요청 크기는 1권에서 32권 사이여야 합니다. 현재값=" + batchSize
            );
        }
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