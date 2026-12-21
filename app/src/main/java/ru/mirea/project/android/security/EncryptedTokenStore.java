package ru.mirea.project.android.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class EncryptedTokenStore {
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "blood_donor_refresh_token_key";
    private static final String PREFS_NAME = "encrypted_session";
    private static final String IV_KEY = "refresh_token_iv";
    private static final String CIPHERTEXT_KEY = "refresh_token_ciphertext";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private final SharedPreferences preferences;

    public EncryptedTokenStore(Context context) {
        Context appContext = context.getApplicationContext();
        preferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public synchronized void saveRefreshToken(String refreshToken)
            throws GeneralSecurityException, IOException {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new IllegalArgumentException("Refresh-токен не должен быть пустым");
        }

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] ciphertext = cipher.doFinal(refreshToken.getBytes(StandardCharsets.UTF_8));

        boolean saved = preferences.edit()
                .putString(IV_KEY, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .putString(CIPHERTEXT_KEY, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .commit();
        if (!saved) {
            throw new IOException("Не удалось сохранить зашифрованный refresh-токен");
        }
    }

    public synchronized String getRefreshToken() throws GeneralSecurityException {
        String encodedIv = preferences.getString(IV_KEY, null);
        String encodedCiphertext = preferences.getString(CIPHERTEXT_KEY, null);

        if (encodedIv == null && encodedCiphertext == null) {
            return null;
        }
        if (encodedIv == null || encodedCiphertext == null) {
            throw new GeneralSecurityException("Зашифрованный refresh-токен повреждён");
        }

        byte[] iv;
        byte[] ciphertext;
        try {
            iv = Base64.decode(encodedIv, Base64.NO_WRAP);
            ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP);
        } catch (IllegalArgumentException exception) {
            throw new GeneralSecurityException("Зашифрованный refresh-токен повреждён", exception);
        }

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        );
        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    public synchronized void clear() throws IOException {
        if (!preferences.edit().remove(IV_KEY).remove(CIPHERTEXT_KEY).commit()) {
            throw new IOException("Не удалось удалить refresh-токен");
        }
    }

    private SecretKey getOrCreateKey() throws GeneralSecurityException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        try {
            keyStore.load(null);
        } catch (IOException exception) {
            throw new GeneralSecurityException("Не удалось открыть Android Keystore", exception);
        }

        java.security.Key existingKey = keyStore.getKey(KEY_ALIAS, null);
        if (existingKey instanceof SecretKey) {
            return (SecretKey) existingKey;
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE_PROVIDER
        );
        keyGenerator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return keyGenerator.generateKey();
    }
}
