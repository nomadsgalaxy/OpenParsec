package com.example.parsecdemo;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateCheckerTest {
    private static final String REPO = "https://github.com/nomadsgalaxy/OpenParsec/";

    @Test public void acceptsOurReleaseDownloads() {
        assertTrue(UpdateChecker.isTrustedDownload(
                REPO + "releases/download/v0.2.0/openparsec-android-v0.2.0.apk"));
    }

    @Test public void refusesEverythingElse() {
        String[] bad = {
                null, "",
                "http://github.com/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
                "https://github.com.evil.example/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
                "https://github.com@evil.example/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
                "https://github.com:8443/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
                "https://evil.example/https://github.com/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
                "https://github.com/someone/OpenParsec/releases/download/v1/a.apk",
                "https://github.com/nomadsgalaxy/OpenParsec-fork/releases/download/v1/a.apk",
                REPO + "raw/main/a.apk",
                REPO + "releases/download/../../../../someone/OpenParsec/releases/download/v1/a.apk",
                REPO + "releases/download/%2e%2e/%2e%2e/a.apk",
                REPO + "releases/download/..\\..\\a.apk",
                REPO + "releases/download/v1/a.apk?next=https://evil.example",
                REPO + "releases/download/v1/a.apk\n",
                "intent://github.com/nomadsgalaxy/OpenParsec/releases/download/v1/a.apk",
        };
        for (String url : bad) {
            assertFalse(String.valueOf(url), UpdateChecker.isTrustedDownload(url));
        }
    }
}
