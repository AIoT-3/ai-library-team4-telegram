package com.nhnacademy.library.external.telegram.keyboard;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramKeyboardFactoryTest {

    private final TelegramKeyboardFactory factory =
            new TelegramKeyboardFactory();

    @Test
    void createsGoodAndBadFeedbackButtons() {
        var keyboard = factory.createFeedbackKeyboard(12L, 305L);
        var buttons = keyboard.getKeyboard().getFirst();

        assertThat(buttons).hasSize(2);
        assertThat(buttons.get(0).getText()).isEqualTo("👍");
        assertThat(buttons.get(0).getCallbackData())
                .isEqualTo("fb:12:305:GOOD");
        assertThat(buttons.get(1).getText()).isEqualTo("👎");
        assertThat(buttons.get(1).getCallbackData())
                .isEqualTo("fb:12:305:BAD");
    }
}
