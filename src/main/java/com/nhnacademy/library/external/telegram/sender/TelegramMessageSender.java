package com.nhnacademy.library.external.telegram.sender;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

/**
 * Telegram API를 사용한 메시지 및 이미지 전송을 담당합니다.
 */
@Slf4j
@Component
public class TelegramMessageSender {

    public void sendMessage(
            AbsSender bot,
            Long chatId,
            String text
    ) {
        sendMessage(bot, chatId, text, null);
    }

    public void sendMessage(
            AbsSender bot,
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard
    ) {
        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(text)
                .parseMode("Markdown")
                .replyMarkup(keyboard)
                .build();

        try {
            bot.execute(message);
        } catch (TelegramApiException e) {
            log.error("[Telegram] 메시지 전송 실패: chatId={}", chatId, e);
        }
    }

    /**
     * 이미지 URL이 있으면 사진과 캡션을 전송합니다.
     * 이미지가 없거나 사진 전송에 실패하면 텍스트 메시지로 대체합니다.
     */
    public void sendPhoto(
            AbsSender bot,
            Long chatId,
            String imageUrl,
            String caption,
            InlineKeyboardMarkup keyboard
    ) {
        if (imageUrl == null || imageUrl.isBlank()) {
            sendMessage(bot, chatId, caption, keyboard);
            return;
        }

        SendPhoto photo = SendPhoto.builder()
                .chatId(chatId.toString())
                .photo(new InputFile(imageUrl))
                .caption(truncateCaption(caption))
                .parseMode("Markdown")
                .replyMarkup(keyboard)
                .build();

        try {
            bot.execute(photo);
        } catch (TelegramApiException e) {
            log.warn(
                    "[Telegram] 이미지 전송 실패, 텍스트로 대체: chatId={}, imageUrl={}",
                    chatId,
                    imageUrl
            );
            sendMessage(bot, chatId, caption, keyboard);
        }
    }

    public void answerCallback(
            AbsSender bot,
            String callbackQueryId,
            String text,
            boolean showAlert
    ) {
        AnswerCallbackQuery answer = AnswerCallbackQuery.builder()
                .callbackQueryId(callbackQueryId)
                .text(text)
                .showAlert(showAlert)
                .build();

        try {
            bot.execute(answer);
        } catch (TelegramApiException exception) {
            log.error(
                    "[Telegram] Callback 응답 실패: callbackQueryId={}",
                    callbackQueryId,
                    exception
            );
        }
    }

    private String truncateCaption(String caption) {
        int maxLength = 1024;
        if (caption.length() <= maxLength) {
            return caption;
        }
        return caption.substring(0, maxLength - 3) + "...";
    }
}
