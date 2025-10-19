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

import java.io.*;

public class TradingApp extends Application {

    private boolean mainScreenShown = false;
    private Label statusLabel;
    private Scene loginScene; // ✅ сохраняем сцену логина

    // 📁 Путь к файлу в папке "data"
    private static final File CONFIG_FILE = new File("data/bybit_keys.properties");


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

        // 🟢 Загружаем ключи при старте
        String[] keys = loadKeys();
        apiField.setText(keys[0]);
        secretField.setText(keys[1]);

        // Кнопка Login
        Button loginButton = new Button("Login");
        loginButton.setOnAction(e -> {
            String apiKey = apiField.getText().trim();
            String secretKey = secretField.getText().trim();

            if (apiKey.isEmpty() || secretKey.isEmpty()) {
                updateStatus("⚠️ Введите оба ключа!");
                return;
            }

            showLoadingScreen(primaryStage);

            new Thread(() -> {
                ConnectToBybit connection = new ConnectToBybit(apiKey, secretKey, new ConnectionListener() {
                    private boolean authenticated = false; // ✅ добавляем флаг

                    @Override
                    public void onConnected() {
                        authenticated = true; // ✅ успешная авторизация
                        if (!mainScreenShown) {
                            // 🟢 Сохраняем ключи при успешном подключении
                            saveKeys(apiKey, secretKey);
                            mainScreenShown = true;
                            Platform.runLater(() -> showMainScreen(primaryStage));
                        } else {
                            Platform.runLater(() -> updateStatus("🔄 Переподключение выполнено"));
                        }
                    }

                    @Override
                    public void onAuthFailed(String errorMessage) {
                        Platform.runLater(() -> {
                            showLoginScreen(primaryStage, apiField, secretField);
                            updateStatus("❌ Ошибка авторизации: " + errorMessage);
                        });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Platform.runLater(() -> {
                            if (authenticated) {
                                // ⚠️ если соединение потеряно после успешного входа
                                updateStatus("🟡 Потеряно соединение, переподключение...");
                            } else {
                                // ❌ если даже не успели авторизоваться
                                showLoginScreen(primaryStage, apiField, secretField);
                                updateStatus("🔴 Ошибка соединения: " + errorMessage);
                            }
                        });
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

        // Label для отображения статуса соединения
        statusLabel = new Label("Введите ключи и нажмите Login");
        statusLabel.setWrapText(true);

        // VBox для кнопки Login и статуса
        VBox vbox = new VBox(15, grid, loginButton, statusLabel);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(20));

        loginScene = new Scene(vbox, 450, 250);
        primaryStage.setScene(loginScene);
        primaryStage.show();
    }

    /** Показывает форму логина повторно (например после ошибки авторизации) */
    private void showLoginScreen(Stage stage, TextField apiField, PasswordField secretField) {
        stage.setScene(loginScene);
        apiField.clear();
        secretField.clear();
    }

    /** Показывает окно загрузки */
    private void showLoadingScreen(Stage stage) {
        Label loadingLabel = new Label("Подключение к Bybit, подождите...");
        ProgressIndicator progress = new ProgressIndicator();
        VBox vbox = new VBox(15, loadingLabel, progress);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(30));

        stage.setScene(new Scene(vbox, 350, 150));
    }

    /** Показывает главное окно после успешного входа */
    private void showMainScreen(Stage stage) {
        Label welcome = new Label("✅ Подключено к Bybit Testnet!");
        statusLabel = new Label("✅ Статус: Подключено");
        statusLabel.setWrapText(true);

        VBox vbox = new VBox(15, welcome, statusLabel);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(30));

        stage.setScene(new Scene(vbox, 450, 200));
    }

    /** Обновляет статус соединения */
    private void updateStatus(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message);
        }
    }

    /** 🔹 Сохраняет API и Secret Key в файл */
    private void saveKeys(String apiKey, String secretKey) {
        try {
            // Если папки data нет — создаём
            File parentDir = CONFIG_FILE.getParentFile();
            if (!parentDir.exists()) parentDir.mkdirs();

            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                writer.write("api=" + apiKey + "\n");
                writer.write("secret=" + secretKey + "\n");
            }
            System.out.println("✅ Ключи сохранены в " + CONFIG_FILE.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("Не удалось сохранить ключи: " + e.getMessage());
        }
    }

    /** 🔹 Загружает API и Secret Key из файла */
    private String[] loadKeys() {
        if (!CONFIG_FILE.exists()) return new String[]{"", ""};
        try (BufferedReader reader = new BufferedReader(new FileReader(CONFIG_FILE))) {
            String api = "", secret = "";
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("api=")) api = line.substring(4);
                else if (line.startsWith("secret=")) secret = line.substring(7);
            }
            System.out.println("🔹 Ключи загружены из " + CONFIG_FILE.getAbsolutePath());
            return new String[]{api, secret};
        } catch (IOException e) {
            return new String[]{"", ""};
        }
    }


}

