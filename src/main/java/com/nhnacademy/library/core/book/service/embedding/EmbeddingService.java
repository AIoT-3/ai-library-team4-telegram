package com.nhnacademy.library.core.book.service.embedding;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 텍스트를 의미 비교와 벡터 검색에 사용할 임베딩 벡터로 변환하는 서비스입니다.
 *
 * 단일 텍스트와 여러 텍스트의 배치 임베딩 생성을 지원합니다.
 */
@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    public EmbeddingService(
            @Qualifier("openAiEmbeddingModel")
            EmbeddingModel embeddingModel
    ) {
        this.embeddingModel = embeddingModel;
    }

    // 단일 텍스트 임베딩
    public float[] getEmbedding(String text) {
        return embeddingModel.embed(text);
    }

    // 배치 임베딩
    public List<float[]> getEmbedding(List<String> texts) {
        return embeddingModel.embed(texts);
    }
}
