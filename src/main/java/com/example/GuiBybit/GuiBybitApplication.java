package com.example.GuiBybit;


import com.example.GuiBybit.Telegram.TelegramBotService;
import com.example.GuiBybit.gui.TradingApp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class GuiBybitApplication {
    //Поидее везде кроме main
//    @Autowired
//    private TelegramBotService notifier;// Пример использования
//    notifier.sendMessage("🤖 GridBot Started!");

    public static void main(String[] args) {

        // Запускаем Spring Boot и получаем контекст
        ConfigurableApplicationContext context = SpringApplication.run(GuiBybitApplication.class, args);

        // Получаем TelegramBotService из контекста
        TelegramBotService notifier = context.getBean(TelegramBotService.class);

        // Пример использования
        notifier.sendMessage("🤖 GridBot Started!");

        // Запускаем JavaFX GUI
        TradingApp.launch(TradingApp.class, args);



    }
}