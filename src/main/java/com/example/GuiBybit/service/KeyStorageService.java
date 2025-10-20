package com.example.GuiBybit.service;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.util.Base64;

@Service
public class KeyStorageService {
    private static final File CONFIG_FILE = new File("data/bybit_keys.enc");

    // Простой секретный ключ (16 символов = 128 бит)
    private static final String ENCRYPTION_KEY = "MySuperSecretKey";

    /** 🔹 Сохранить ключи в зашифрованном виде */
    public void saveKeys(String apiKey, String secretKey) {
        try {
            File parent = CONFIG_FILE.getParentFile();
            if (!parent.exists()) parent.mkdirs();

            String data = apiKey + ";" + secretKey;
            String encrypted = encrypt(data);

            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                writer.write(encrypted);
            }

            System.out.println("✅ Ключи зашифрованы и сохранены в " + CONFIG_FILE.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("❌ Ошибка при сохранении ключей: " + e.getMessage());
        }
    }

    /** 🔹 Загрузить ключи (расшифровка) */
    public String[] loadKeys() {
        if (!CONFIG_FILE.exists()) return new String[]{"", ""};
        try (BufferedReader reader = new BufferedReader(new FileReader(CONFIG_FILE))) {
            String encrypted = reader.readLine();
            if (encrypted == null || encrypted.isEmpty()) return new String[]{"", ""};

            String decrypted = decrypt(encrypted);
            String[] parts = decrypted.split(";");
            if (parts.length != 2) return new String[]{"", ""};

            System.out.println("🔹 Ключи расшифрованы из " + CONFIG_FILE.getAbsolutePath());
            return parts;
        } catch (Exception e) {
            System.err.println("❌ Ошибка при загрузке ключей: " + e.getMessage());
            return new String[]{"", ""};
        }
    }

    // ================== Вспомогательные методы ==================
    private String encrypt(String data) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        SecretKeySpec key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(), "AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes()));
    }

    private String decrypt(String encrypted) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        SecretKeySpec key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(), "AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decoded = Base64.getDecoder().decode(encrypted);
        return new String(cipher.doFinal(decoded));
    }
}
