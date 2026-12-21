package ru.mirea.project.android.security;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(AndroidJUnit4.class)
public class EncryptedTokenStoreTest {
    @Test
    public void encryptDecryptAndClearRefreshToken() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        EncryptedTokenStore store = new EncryptedTokenStore(context);
        String fixture = "fixture-refresh-token-not-a-real-credential";
        context.getSharedPreferences("encrypted_session", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit();

        try {
            store.saveRefreshToken(fixture);

            String ciphertext = context.getSharedPreferences(
                    "encrypted_session",
                    Context.MODE_PRIVATE
            ).getString("refresh_token_ciphertext", null);
            assertNotNull(ciphertext);
            assertNotEquals(fixture, ciphertext);
            assertEquals(fixture, store.getRefreshToken());

            store.clear();
            assertNull(store.getRefreshToken());
        } finally {
            store.clear();
        }
    }
}
