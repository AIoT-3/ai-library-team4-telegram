package com.nhnacademy.library.core.review.message;

import com.nhnacademy.library.core.review.listener.ReviewSummaryMessageListener;
import com.nhnacademy.library.core.review.service.ReviewAiSummaryService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewSummaryMessagingTest {

    @Test
    void producerSendsMessageToConfiguredExchangeAndRoutingKey() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        ReviewSummaryMessageProducer producer =
                new ReviewSummaryMessageProducer(rabbitTemplate);
        ReflectionTestUtils.setField(
                producer,
                "exchange",
                "team4-library-review"
        );
        ReflectionTestUtils.setField(
                producer,
                "routingKey",
                "review.summary"
        );

        producer.send(10L);

        verify(rabbitTemplate).convertAndSend(
                "team4-library-review",
                "review.summary",
                new ReviewSummaryMessage(10L)
        );
    }

    @Test
    void listenerDelegatesMessageToAiSummaryService() {
        ReviewAiSummaryService summaryService =
                mock(ReviewAiSummaryService.class);
        when(summaryService.generateSummary(10L)).thenReturn(true);
        ReviewSummaryMessageListener listener =
                new ReviewSummaryMessageListener(summaryService);

        listener.receive(new ReviewSummaryMessage(10L));

        verify(summaryService).generateSummary(10L);
    }

    @Test
    void listenerRethrowsFailureForRetryAndDeadLetterHandling() {
        ReviewAiSummaryService summaryService =
                mock(ReviewAiSummaryService.class);
        RuntimeException failure =
                new RuntimeException("AI 호출 실패");
        when(summaryService.generateSummary(10L))
                .thenThrow(failure);
        ReviewSummaryMessageListener listener =
                new ReviewSummaryMessageListener(summaryService);

        assertThatThrownBy(() ->
                listener.receive(new ReviewSummaryMessage(10L))
        ).isSameAs(failure);
    }
}
