package com.nhnacademy.library.external.telegram.callback;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FeedbackCallbackHandlerTest {

    @Test
    void parsesCallbackAndRecordsFeedback() {
        TelegramFeedbackGateway gateway =
                mock(TelegramFeedbackGateway.class);
        TelegramMessageSender messageSender =
                mock(TelegramMessageSender.class);
        AbsSender bot = mock(AbsSender.class);
        FeedbackCallbackHandler handler = new FeedbackCallbackHandler(
                gateway,
                messageSender
        );
        Chat chat = new Chat();
        chat.setId(100L);
        Message message = new Message();
        message.setChat(chat);
        CallbackQuery callback = new CallbackQuery();
        callback.setId("callback-1");
        callback.setMessage(message);
        callback.setData("fb:12:305:GOOD");
        Update update = new Update();
        update.setCallbackQuery(callback);

        handler.handle(bot, update);

        ArgumentCaptor<FeedbackRequest> requestCaptor =
                ArgumentCaptor.forClass(FeedbackRequest.class);
        verify(gateway).recordFeedback(requestCaptor.capture());
        FeedbackRequest request = requestCaptor.getValue();
        assertThat(request.userId()).isEqualTo(100L);
        assertThat(request.searchSessionId()).isEqualTo(12L);
        assertThat(request.bookId()).isEqualTo(305L);
        assertThat(request.type()).isEqualTo(FeedbackType.GOOD);
        verify(messageSender).answerCallback(
                bot,
                "callback-1",
                "👍 저장했습니다.",
                false
        );
    }
}
