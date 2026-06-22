package com.nhnacademy.library.embedding;

import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import com.nhnacademy.library.core.book.util.TextPreprocessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "scheduler.embedding.enabled=false",
        "spring.ai.openai.base-url=https://emb.java21.net",
        "spring.ai.openai.api-key=dummy",
        "spring.ai.openai.embedding.options.model=bge-m3"
})
class EmbeddingPracticeTest {

    @Autowired
    private EmbeddingService embeddingService;

    @Test
    void preprocessesHtmlText() {
        String input = "<p> <b>자바</b>의 정석</p>";

        String output = TextPreprocessor.preprocess(input);

        assertThat(output).isEqualTo("자바의 정석");
        System.out.println("전처리 결과: " + output);
    }

    @Test
    @EnabledIfEnvironmentVariable(
            named = "RUN_EXTERNAL_AI_TESTS",
            matches = "true"
    )
    void createsBgeM3EmbeddingWith1024Dimensions() {
        float[] embedding = embeddingService.getEmbedding("테스트");

        assertThat(embedding).hasSize(1024);
        System.out.println("차원 수: " + embedding.length);
    }

    @Test
    @EnabledIfEnvironmentVariable(
            named = "RUN_EXTERNAL_AI_TESTS",
            matches = "true"
    )
    void comparesSingleAndBatchEmbeddingTime() {
        List<String> texts = IntStream.range(0, 10)
                .mapToObj(i -> "텍스트 " + i)
                .toList();

        long start = System.currentTimeMillis();
        for (String text : texts) {
            float[] embedding = embeddingService.getEmbedding(text);
            assertThat(embedding).hasSize(1024);
        }
        long singleTime = System.currentTimeMillis() - start;

        start = System.currentTimeMillis();
        List<float[]> embeddings = embeddingService.getEmbedding(texts);
        long batchTime = System.currentTimeMillis() - start;

        assertThat(embeddings).hasSize(texts.size());
        assertThat(embeddings).allSatisfy(embedding ->
                assertThat(embedding).hasSize(1024)
        );

        System.out.println("1개씩: " + singleTime + "ms");
        System.out.println("배치: " + batchTime + "ms");
    }
}
