package com.nhnacademy.library.core.book.service.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookEmbeddingService {

    @Value("${app.batch.embedding.request-size:32}")
    private int batchSize;

    private final EmbeddingService embeddingService;
    private final BookEmbeddingTransactionService transactionService;

    public int generateEmbeddings() {
        validateBatchSize();

        long queryStart = System.currentTimeMillis();
        List<BookEmbeddingTarget> targets = transactionService.findTargets(batchSize);
        long queryMs = System.currentTimeMillis() - queryStart;

        if (targets.isEmpty()) {
            log.info("임베딩을 생성할 도서가 없습니다.");
            return 0;
        }

        List<String> texts = targets.stream()
                .map(this::createCombinedText)
                .toList();

        long apiStart = System.currentTimeMillis();
        List<float[]> embeddings = embeddingService.getEmbedding(texts);
        long apiMs = System.currentTimeMillis() - apiStart;

        if (targets.size() != embeddings.size()) {
            throw new IllegalStateException(
                    "도서 수와 임베딩 수가 일치하지 않습니다. targets="
                            + targets.size() + ", embeddings=" + embeddings.size()
            );
        }

        long saveStart = System.currentTimeMillis();
        transactionService.saveEmbeddings(targets, embeddings);
        long saveMs = System.currentTimeMillis() - saveStart;

        log.info("임베딩 생성 완료: {}권, batchSize={}, 조회={}ms, API={}ms, 저장={}ms",
                targets.size(), batchSize, queryMs, apiMs, saveMs);

        return targets.size();
    }

    private void validateBatchSize() {
        if (batchSize < 1 || batchSize > 32) {
            throw new IllegalArgumentException(
                    "임베딩 요청 크기는 1권에서 32권 사이여야 합니다. 현재값=" + batchSize
            );
        }
    }

    private String createCombinedText(BookEmbeddingTarget target) {
        return """
                  제목: %s
                  저자: %s
                  내용: %s
                  """.formatted(
                preprocess(target.title()),
                preprocess(target.authorName()),
                preprocess(target.bookContent())
        );
    }

    private String preprocess(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}