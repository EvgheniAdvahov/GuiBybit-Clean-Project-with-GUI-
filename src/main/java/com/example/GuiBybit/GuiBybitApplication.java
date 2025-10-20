package com.example.GuiBybit;


import com.example.GuiBybit.Telegram.TelegramBotService;
import com.example.GuiBybit.gui.TradingApp;
import com.example.GuiBybit.utils.SpringContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class GuiBybitApplication {

    public static void main(String[] args) {

        // Запускаем Spring Boot (контекст автоматически устанавливается в SpringContextHolder)
        SpringApplication.run(GuiBybitApplication.class, args);

        // Пример: сразу отправляем сообщение в Telegram
        SpringContextHolder.getBean(TelegramBotService.class).sendMessage("🤖 GridBot Started!");

        // Запускаем JavaFX GUI
        TradingApp.launch(TradingApp.class, args);

    }
}