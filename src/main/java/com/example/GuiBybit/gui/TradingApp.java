package com.example.GuiBybit.gui;

import com.example.GuiBybit.connection.ConnectToBybit;
import com.example.GuiBybit.connection.ConnectionListener;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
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
            String apiKey = apiField.getText().trim();
            String secretKey = secretField.getText().trim();

            if (apiKey.isEmpty() || secretKey.isEmpty()) {
                showAlert("Ошибка", "Введите оба ключа!");
                return;
            }

            showLoadingScreen(primaryStage);

            new Thread(() -> {
                ConnectToBybit connection = new ConnectToBybit(apiKey, secretKey, new ConnectionListener() {
                    @Override
                    public void onConnected() {
                        Platform.runLater(() -> showMainScreen(primaryStage));
                    }

                    @Override
                    public void onAuthFailed(String errorMessage) {
                        Platform.runLater(() -> showAlert("Ошибка авторизации", errorMessage));
                        Platform.runLater(() -> start(primaryStage)); // возвращаем обратно на логин
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Platform.runLater(() -> showAlert("Ошибка", errorMessage));
                        Platform.runLater(() -> start(primaryStage));
                    }
                });

                connection.start();
            }).start();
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
        VBox vbox = new VBox(15, grid, loginButton);
        vbox.setAlignment(Pos.CENTER);

        Scene scene = new Scene(vbox, 400, 220);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /** Показывает окно загрузки */
    private void showLoadingScreen(Stage stage) {
        Label loadingLabel = new Label("Подключение к Bybit, подождите...");
        ProgressIndicator progress = new ProgressIndicator();
        VBox vbox = new VBox(15, loadingLabel, progress);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(30));

        stage.setScene(new Scene(vbox, 300, 150));
    }

    /** Показывает главное окно после успешного входа */
    private void showMainScreen(Stage stage) {
        Label welcome = new Label("✅ Подключено к Bybit Testnet!");
        VBox vbox = new VBox(15, welcome);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(30));

        stage.setScene(new Scene(vbox, 400, 200));
    }

    /** Всплывающее сообщение об ошибке */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

