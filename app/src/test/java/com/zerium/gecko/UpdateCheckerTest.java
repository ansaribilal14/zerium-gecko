package com.zerium.gecko;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateCheckerTest {

    @Test
    public void dueOnlyOnceADay() {
        long day = UpdateChecker.CHECK_INTERVAL_MS;
        assertTrue(UpdateChecker.isDue(0L, 1000L));
        assertFalse(UpdateChecker.isDue(1000L, 1000L + day - 1));
        assertTrue(UpdateChecker.isDue(1000L, 1000L + day));
    }

    @Test
    public void promptsOnlyForNewerUndismissedVersion() {
        assertTrue(UpdateChecker.shouldPrompt(20, 19, 0));
        assertFalse(UpdateChecker.shouldPrompt(19, 19, 0));
        assertFalse(UpdateChecker.shouldPrompt(18, 19, 0));
        assertFalse(UpdateChecker.shouldPrompt(20, 19, 20));
        assertTrue(UpdateChecker.shouldPrompt(21, 19, 20));
    }

    @Test
    public void parsesValidManifest() {
        UpdateChecker.Manifest m = UpdateChecker.parse(
                "{\"versionCode\":20,\"versionName\":\"1.2.3\","
                        + "\"apkUrl\":\"https://example.com/app.apk\",\"notes\":\"Hi\"}");
        assertEquals(20, m.versionCode);
        assertEquals("1.2.3", m.versionName);
        assertEquals("https://example.com/app.apk", m.apkUrl);
        assertEquals("Hi", m.notes);
    }

    @Test
    public void rejectsMalformedOrInsecureManifest() {
        assertNull(UpdateChecker.parse("not json"));
        assertNull(UpdateChecker.parse("{}"));
        assertNull(UpdateChecker.parse(
                "{\"versionCode\":20,\"apkUrl\":\"http://example.com/app.apk\"}"));
        assertNull(UpdateChecker.parse(
                "{\"versionCode\":0,\"apkUrl\":\"https://example.com/app.apk\"}"));
    }
}
