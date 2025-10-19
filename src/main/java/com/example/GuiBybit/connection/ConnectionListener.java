package com.example.GuiBybit.connection;

public interface ConnectionListener {
    void onConnected();                    // успешная аутентификация
    void onAuthFailed(String errorMessage); // ошибка при авторизации
    void onError(String errorMessage);      // общие ошибки
}
