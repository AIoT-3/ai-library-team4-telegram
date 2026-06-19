package com.nhnacademy.library.core.book.service.embedding;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmbeddingService {
    private final EmbeddingModel embeddingModel;
        // 단일 텍스트 임베딩
        public float[] getEmbedding(String text) {
            return embeddingModel.embed(text);
        }
        // 배치 임베딩
        public List<float[]> getEmbedding(List<String> texts) {
            return embeddingModel.embed(texts);
        }
}
