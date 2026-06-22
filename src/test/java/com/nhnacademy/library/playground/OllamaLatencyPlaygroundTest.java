package com.nhnacademy.library.playground;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 로컬 Ollama 호출 시간을 직접 확인하는 실습 테스트입니다.
 *
 * <p>전제:</p>
 * <ul>
 *   <li>ollama serve 실행 중</li>
 *   <li>ollama pull qwen2.5:0.5b 완료</li>
 * </ul>
 */
class OllamaLatencyPlaygroundTest {

    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final String MODEL = "qwen2.5:0.5b";

    @Test
    @EnabledIfEnvironmentVariable(
            named = "RUN_EXTERNAL_AI_TESTS",
            matches = "true"
    )
    @DisplayName("Ollama에 짧은 도서 추천 프롬프트를 보내고 응답 시간을 확인한다")
    void measureOllamaLatency() throws IOException, InterruptedException {
        String prompt = """
                너는 도서관 검색 assistant다.
                아래 검색 결과만 참고해서 사용자의 질문에 짧게 답해라.

                사용자 질문: 자바 프로그래밍 입문 책 추천해줘

                검색 결과:
                1. 자바 프로그래밍=Java programming
                2. Java 웹 프로그래밍: 입문과 활용
                3. 스프링 4 프로그래밍 입문

                답변은 한국어로 3문장 이내로 해라.
                """;

        long start = System.nanoTime();
        String responseJson = callOllama(prompt);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        System.out.println();
        System.out.println("==== Ollama Latency Practice ====");
        System.out.println("model     = " + MODEL);
        System.out.println("elapsedMs = " + elapsedMs);
        System.out.println("response  = " + extractResponse(responseJson));

        assertThat(responseJson).contains("\"done\":true");
        assertThat(extractResponse(responseJson)).isNotBlank();
    }

    private String callOllama(String prompt) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        String requestBody = """
                {
                  "model": "%s",
                  "prompt": %s,
                  "stream": false,
                  "options": {
                    "temperature": 0.2,
                    "num_predict": 120
                  }
                }
                """.formatted(MODEL, jsonString(prompt));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL))
                .timeout(Duration.ofMinutes(2))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    private String jsonString(String value) {
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");

        return "\"" + escaped + "\"";
    }

    private String extractResponse(String json) {
        String key = "\"response\":\"";
        int start = json.indexOf(key);
        if (start < 0) {
            return json;
        }

        start += key.length();
        StringBuilder response = new StringBuilder();
        boolean escaping = false;

        for (int i = start; i < json.length(); i++) {
            char ch = json.charAt(i);

            if (escaping) {
                switch (ch) {
                    case 'n' -> response.append('\n');
                    case 'r' -> response.append('\r');
                    case 't' -> response.append('\t');
                    case '"' -> response.append('"');
                    case '\\' -> response.append('\\');
                    default -> response.append(ch);
                }
                escaping = false;
                continue;
            }

            if (ch == '\\') {
                escaping = true;
            } else if (ch == '"') {
                break;
            } else {
                response.append(ch);
            }
        }

        return response.toString().trim();
    }
}
