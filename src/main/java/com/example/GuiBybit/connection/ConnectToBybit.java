package com.example.GuiBybit.connection;

import com.alibaba.fastjson.JSON;
import com.example.GuiBybit.Telegram.TelegramBotService;
import com.example.GuiBybit.gui.TradingApp;
import com.example.GuiBybit.utils.SpringContextHolder;
import com.fasterxml.jackson.databind.JsonNode;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.codec.binary.Hex;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.enums.ReadyState;
import org.java_websocket.handshake.ServerHandshake;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;


import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class ConnectToBybit {

    private final TelegramBotService notifier;

    private boolean isTradeAuthenticated = false; // ✅ добавили флаг
    private boolean isPrivateAuthenticated = false; // ✅ добавили флаг

    private long lastPingTimeTrade = 0;
    private long lastPingTimePrivate = 0;

    private static final Logger log = LoggerFactory.getLogger("MyGridBotApplication");


    private WebSocketClient privateWS;
    private WebSocketClient tradeWS;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final String apiKey;
    private final String apiSecret;
    private final ConnectionListener listener;

    public ConnectToBybit(String apiKey, String apiSecret, ConnectionListener listener) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.listener = listener;

        // Получаем Telegram-бота через SpringContextHolder
        this.notifier = SpringContextHolder.getBean(TelegramBotService.class);
    }

    private long tradeReconnectDelay = 1000;
    private long privateReconnectDelay = 1000;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private volatile boolean privateDisconnectedNotified = false;
    private volatile boolean tradeDisconnectedNotified = false;
    private final long MAX_RECONNECT_DELAY_MS = 8000;



    public void start() {
        connectTrade();
        connectPrivate();
    }

    /**
     * ====================== PRIVATE WS ======================
     **/
    private void connectPrivate() {
        try {
            URI uri = new URI("wss://stream-testnet.bybit.com/v5/private");
            privateWS = createWebSocket(uri, "[PRIVATE]",
                    () -> {
                        sendAuth(privateWS);
                        subscribePrivateChannels(privateWS);
                    },
                    this::reconnectPrivateWithDelay,
                    this::handlePrivateMessage
            );
            privateWS.connect();
        } catch (Exception e) {
            System.out.println("[PRIVATE] Error while creating WS: " + e.getMessage());
            reconnectPrivateWithDelay();
        }
    }

    private void subscribePrivateChannels(WebSocketClient ws) {
        if (ws != null && ws.getReadyState() == ReadyState.OPEN) {
            // Подписка на ордера
            Map<String, Object> subOrder = new HashMap<>();
            subOrder.put("req_id", UUID.randomUUID().toString());
            subOrder.put("op", "subscribe");
            subOrder.put("args", new String[]{"order"});
            ws.send(JSON.toJSONString(subOrder));
            System.out.println("[PRIVATE] 📡 Subscription to the order has been sent");

            // Подписка на исполнения
            Map<String, Object> subExec = new HashMap<>();
            subExec.put("req_id", UUID.randomUUID().toString());
            subExec.put("op", "subscribe");
            subExec.put("args", new String[]{"execution"});
            ws.send(JSON.toJSONString(subExec));
            System.out.println("[PRIVATE] 📡 Subscription to execution has been sent");
        } else {
            System.out.println("[PRIVATE] ⚠️ WebSocket is not ready for subscription");
        }
    }

    private void handlePrivateMessage(String message) {

        try {
            JsonNode root = objectMapper.readTree(message);

            // Пропускаем технические сообщения и игнорируем ответ auth
            if (message.contains("\"op\":\"subscribe\"") ||
                    (root.has("op") && root.get("op").asText().equals("auth"))) {
                return;
            }
            if (message.contains("\"op\":\"pong\"")) {
//                System.out.println("[PRIVATE] ✔️ Pong " + message);
                long latency = System.currentTimeMillis() - lastPingTimePrivate;
                System.out.println("✅[PRIVATE] Pong received (" + latency + " ms) "+ message);
                return;
            }

            // Проверяем наличие topic
            String topic = root.path("topic").asText("");

            switch (topic) {
                case "order":
//                    handleOrder(root);
                    break;
                default:
                    if (topic.startsWith("execution")) {
//                        handleExecution(root);
                    } else {
                        log.warn("UNKNOWN_TOPIC | {}", message);
                    }
            }

        } catch (Exception e) {
            log.error(" | ERROR | {}", e.getMessage());
        }
    }

    private void reconnectPrivateWithDelay() {
        System.out.println("[PRIVATE] Reconnecting in " + privateReconnectDelay + " ms");
        scheduler.schedule(this::connectPrivate, privateReconnectDelay, TimeUnit.MILLISECONDS);
        privateReconnectDelay = Math.min(privateReconnectDelay * 2, MAX_RECONNECT_DELAY_MS);
    }



    /**
     * ====================== TRADE WS ======================
     **/
    private void connectTrade() {
        try {
            URI uri = new URI("wss://stream-testnet.bybit.com/v5/trade");
            tradeWS = createWebSocket(uri, "[TRADE]",
                    () -> sendAuth(tradeWS),
                    this::reconnectTradeWithDelay,
                    this::handleTradeMessage
            );
            tradeWS.connect();
        } catch (Exception e) {
            System.out.println("[TRADE] Error while creating WS: " + e.getMessage());
            reconnectTradeWithDelay();
        }
    }

    private void onTradeReady() throws Exception {
        System.out.println("[TRADE] Connection is ready, you can set the grid");
//        // ⚡ Берём значения из Spring properties
//        String symbol = gridProps.getSymbol();
//        double qty = gridProps.getQty();
//        double step = gridProps.getStep();
//        double minPrice = gridProps.getMinPrice();
//        double maxPrice = gridProps.getMaxPrice();
//        try {
//            // ✅ Проверка параметров
//            validateGridParameters(minPrice, maxPrice, step, qty);
//
//        } catch (Exception e) {
//            // Логируем и выходим
//            log.error("❌ {}", e.getMessage());
//            //доработать Exception может отработать в другом методе
//            notifier.sendMessage("❌ Error checking grid parameters:");
//            System.err.println("❌ " + e.getMessage());
//            System.exit(1);
//        }
//        //        логика при старте
//        orderChecker.processingOnStart(tradeWS, qty, symbol, minPrice, maxPrice, step);

    }

    private void handleTradeMessage(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            if (message.contains("\"op\":\"pong\"")) {
                long latency = System.currentTimeMillis() - lastPingTimeTrade;
                System.out.println("✅[TRADE] Pong received (" + latency + " ms) "+ message);
                return;
            }
            System.out.println("[TRADE] Message: " + message);
        } catch (Exception e) {
            System.out.println("[TRADE] ⚠️ Error: " + e.getMessage());
        }
    }

    private void reconnectTradeWithDelay() {
        System.out.println("[TRADE] Reconnecting in " + tradeReconnectDelay + " ms");
        scheduler.schedule(this::connectTrade, tradeReconnectDelay, TimeUnit.MILLISECONDS);
        tradeReconnectDelay = Math.min(tradeReconnectDelay * 2, MAX_RECONNECT_DELAY_MS);
    }



    /**
     * ====================== ОБЩИЙ МЕТОД СОЗДАНИЯ WS ======================
     **/
    private WebSocketClient createWebSocket(URI uri, String tag,
                                            Runnable onOpenAction,
                                            Runnable onReconnect,
                                            java.util.function.Consumer<String> onMessageHandler) {
        return new WebSocketClient(uri) {
            @Override
            public void onOpen(ServerHandshake handshake) {
                System.out.println(tag + " Connected.");
                if (tag.equals("[PRIVATE]")) {
                    privateReconnectDelay = 1000;
                    privateDisconnectedNotified = false;
                    isPrivateAuthenticated = false; // ❗ сбрасываем при новом подключении
                }
                if (tag.equals("[TRADE]")) {
                    tradeReconnectDelay = 1000;
                    tradeDisconnectedNotified = false;
                    isTradeAuthenticated = false; // ❗ сбрасываем при новом подключении
                }
                onOpenAction.run();
                startPing(this, tag);
            }

            @Override
            public void onMessage(String message) {
                if (message.contains("\"op\":\"auth\"")) {
                    if (message.contains("\"retCode\":0") || message.contains("\"success\":true")) {
                        System.out.println("✅ Authenticated successfully " + tag);
                        log.info("{} AUTH_SUCCESS", tag);

                        if (tag.equals("[TRADE]")) isTradeAuthenticated = true;
                        if (tag.equals("[PRIVATE]")) isPrivateAuthenticated = true;

                        if (listener != null) listener.onConnected();
                    } else {
                        System.out.println("❌ Authentication failed " + tag);
                        log.info("{} AUTH_FAILED", tag);
                        if (listener != null) listener.onAuthFailed("Неверный API Key или Secret Key");
                        // ❌ закрываем соединение, НО не пытаемся переподключиться
                        this.close();
//                        Тут доделаем телеграм
                        notifier.sendMessage("❌ Authentication failure: " + tag);
//                        System.exit(1);
                    }
                    return;
                }
                onMessageHandler.accept(message);
            }

            @Override
            public void onClose(int code, String reason, boolean remote) {
                System.out.println(tag + " Closed: " + reason);

                if (tag.equals("[PRIVATE]")) {
                    log.warn("⚠️ [PRIVATE] Network problems!");
                    privateDisconnectedNotified = true;

                    if (isPrivateAuthenticated) {
                        onReconnect.run();
                    } else {
                        System.out.println("[PRIVATE] ❌ No reconnect — authentication failed earlier.");
                    }
                }
                if (tag.equals("[TRADE]")) {
                    log.warn("⚠️ [TRADE] Network problems!");
                    tradeDisconnectedNotified = true;

                    // ✅ переподключаемся только если ранее была успешная авторизация
                    if (isTradeAuthenticated) {
                        onReconnect.run();
                    } else {
                        System.out.println("[TRADE] ❌ No reconnect — authentication failed earlier.");
                    }
                }
            }

            @Override
            public void onError(Exception e) {
                System.out.println(tag + " Error: " + e.getMessage());
                if (listener != null) listener.onError(e.getMessage());
            }
        };
    }

    /**
     * ====================== АУТЕНТИФИКАЦИЯ ======================
     **/
    private void sendAuth(WebSocketClient ws) {
        long expires = Instant.now().toEpochMilli() + 10000;
        String payload = "GET/realtime" + expires;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(apiSecret.getBytes(), "HmacSHA256"));
            byte[] hmacSha256 = mac.doFinal(payload.getBytes());

            var args = List.of(apiKey, expires, Hex.encodeHexString(hmacSha256));
            var authMap = Map.of("req_id", UUID.randomUUID().toString(), "op", "auth", "args", args);

            String json = objectMapper.writeValueAsString(authMap);
            ws.send(json);
            System.out.println("Auth sent: " + json);
        } catch (Exception e) {
            System.out.println("Auth error: " + e.getMessage());
            if (listener != null) listener.onError("Auth error: " + e.getMessage());
        }
    }

    /**
     * ====================== ПИНГ ======================
     **/
    private void startPing(WebSocketClient ws, String tag) {
        scheduler.scheduleAtFixedRate(() -> {
            if (ws.getReadyState() == ReadyState.OPEN) {
                if (tag.equals("[TRADE]")) {
                    lastPingTimeTrade = System.currentTimeMillis();
                } else if (tag.equals("[PRIVATE]")) {
                    lastPingTimePrivate = System.currentTimeMillis();
                }
                ws.send("{\"op\":\"ping\"}");
                System.out.println(tag + " Ping sent");
            }
        }, 0, 20, TimeUnit.SECONDS);
    }



}