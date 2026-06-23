package com.nhnacademy.library.external.telegram.callback;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.FeedbackRequest;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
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
        FeedbackService feedbackService = mock(FeedbackService.class);
        TelegramMessageSender messageSender =
                mock(TelegramMessageSender.class);
        AbsSender bot = mock(AbsSender.class);
        FeedbackCallbackHandler handler = new FeedbackCallbackHandler(
                feedbackService,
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
        verify(feedbackService).recordFeedback(requestCaptor.capture());
        FeedbackRequest request = requestCaptor.getValue();
        assertThat(request.chatId()).isEqualTo(100L);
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
