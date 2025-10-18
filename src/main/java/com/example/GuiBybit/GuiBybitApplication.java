package com.example.GuiBybit;


import com.example.GuiBybit.gui.TradingApp;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class GuiBybitApplication {

    public static void main(String[] args) {
        // Запускаем Spring Boot и получаем контекст
        ConfigurableApplicationContext context = SpringApplication.run(GuiBybitApplication.class, args);

        // Запускаем JavaFX GUI
        TradingApp.launch(TradingApp.class, args);
    }
}