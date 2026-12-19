package com.example.blackspace.Config;

import java.util.Base64;
import java.nio.charset.StandardCharsets;

public final class ProfileUrlUtil {

    private ProfileUrlUtil() {}

    /**
     * Encodes a username to a URL-safe Base64 string (no padding).
     */
    public static String encode(String username) {
        if (username == null) return "";
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(username.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes a URL-safe Base64 string back to the original username.
     */
    public static String decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        try {
            return new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
