package com.example.GuiBybit.Telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.DefaultAbsSender;
import org.telegram.telegrambots.bots.DefaultBotOptions;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Service
public class TelegramBotService extends DefaultAbsSender {

    private final String botToken;
    private final String chatId;
    private final Integer topicId;

    public TelegramBotService(
            @Value("${telegram.bot.token}") String botToken,
            @Value("${telegram.chat.id}") String chatId,
            @Value("${telegram.topic.id:0}") Integer topicId
    ) {
        super(new DefaultBotOptions());
        this.botToken = botToken;
        this.chatId = chatId;
        this.topicId = (topicId == 0 ? null : topicId);
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    public void sendMessage(String text) {
        SendMessage msg = new SendMessage(chatId, text);
        if (topicId != null) {
            msg.setMessageThreadId(topicId);
        }

        try {
            execute(msg);
            System.out.println("📨 Telegram: " + text);
        } catch (TelegramApiException e) {
            System.err.println("⚠️ Error sending Telegram message: " + e.getMessage());
        }
    }
}
