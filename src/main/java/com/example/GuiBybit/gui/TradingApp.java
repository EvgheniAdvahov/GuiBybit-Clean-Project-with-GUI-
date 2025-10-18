package com.example.GuiBybit.gui;

import com.example.GuiBybit.connection.ConnectToBybit;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class TradingApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Bybit Trading App");

        // Поля для ввода API Key и Secret Key
        Label apiLabel = new Label("API Key:");
        TextField apiField = new TextField();
        apiField.setPromptText("Введите ваш API Key");

        Label secretLabel = new Label("Secret Key:");
        PasswordField secretField = new PasswordField();
        secretField.setPromptText("Введите ваш Secret Key");

        // Кнопка Login
        Button loginButton = new Button("Login");
        loginButton.setOnAction(e -> {
            String apiKey = apiField.getText();
            String secretKey = secretField.getText();
            System.out.println("API Key: " + apiKey);
            System.out.println("Secret Key: " + secretKey);



            ConnectToBybit connection = new ConnectToBybit(apiKey, secretKey);
            connection.start();

            // Здесь можно вызвать метод для подключения к Bybit
        });

        // Размещение элементов в GridPane
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.setVgap(10);
        grid.setHgap(10);
        grid.setPadding(new Insets(20));

        grid.add(apiLabel, 0, 0);
        grid.add(apiField, 1, 0);
        grid.add(secretLabel, 0, 1);
        grid.add(secretField, 1, 1);

        // VBox для кнопки Login
        VBox vbox = new VBox(10, grid, loginButton);
        vbox.setAlignment(Pos.CENTER);

        Scene scene = new Scene(vbox, 400, 200);
        primaryStage.setScene(scene);
        primaryStage.show();
    }
}
