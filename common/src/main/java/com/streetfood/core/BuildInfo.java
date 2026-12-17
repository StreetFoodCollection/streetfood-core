package com.streetfood.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Build-time identity embedded in the JAR; never invokes Git at runtime. */
public final class BuildInfo {
    public static final String COMMIT = readCommit();
    private BuildInfo() { }

    private static String readCommit() {
        try (var stream = BuildInfo.class.getResourceAsStream("/streetfood_core-build.properties")) {
            if (stream != null) {
                String record = new String(stream.readAllBytes(), StandardCharsets.US_ASCII);
                if (record.matches("commit=[0-9a-f]{40}\n")) return record.substring(7, 47);
            }
        } catch (IOException ignored) { }
        return "unknown";
    }
}
