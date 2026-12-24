package com.example.parsecdemo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Needs a device or emulator, because the key lives in the Android Keystore. */
public class SessionStoreTest {
    private static final String TOKEN = "test-token-0123456789abcdef";

    private Settings settings;
    private SharedPreferences sp;

    @Before public void setUp() {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        settings = new Settings(ctx);
        sp = ctx.getSharedPreferences("openparsec_settings", Context.MODE_PRIVATE);
        settings.clearSession();
    }

    @After public void tearDown() { settings.clearSession(); }

    @Test public void roundTripStoresNoPlaintext() {
        settings.sessionId(TOKEN);
        assertEquals(TOKEN, settings.sessionId());
        assertFalse(sp.getAll().toString().contains(TOKEN));

        String first = sp.getString("sessionIdEnc", null);
        settings.sessionId(TOKEN);
        assertNotEquals("IV was reused", first, sp.getString("sessionIdEnc", null));
    }

    @Test public void migratesPlaintextToken() {
        sp.edit().putString("sessionId", TOKEN).commit();
        assertEquals(TOKEN, settings.sessionId());
        assertFalse(sp.contains("sessionId"));
        assertFalse(sp.getAll().toString().contains(TOKEN));
        assertEquals(TOKEN, settings.sessionId());
    }

    @Test public void unreadableTokenIsClearedAndLoginStillWorks() {
        for (String bad : new String[] { "", "AAAA", "not base64!", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" }) {
            settings.sessionId(TOKEN);
            sp.edit().putString("sessionIdEnc", bad).commit();
            assertNull(bad, settings.sessionId());
            assertFalse(bad, sp.contains("sessionIdEnc"));
        }
        settings.sessionId(TOKEN);
        assertEquals(TOKEN, settings.sessionId());
    }

    @Test public void lostKeyIsClearedNotFatal() {
        settings.sessionId(TOKEN);
        SessionCipher.deleteKey();
        assertNull(settings.sessionId());
        assertFalse(sp.contains("sessionIdEnc"));
    }

    @Test public void clearRemovesEverything() {
        settings.sessionId(TOKEN);
        settings.clearSession();
        assertNull(settings.sessionId());
        assertFalse(sp.contains("sessionIdEnc"));
    }
}
