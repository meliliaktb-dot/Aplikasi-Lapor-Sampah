package com.laporsampah.app.util;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** Hash kata sandi (SHA-256 + salt) dan pembuatan/verifikasi token sederhana. */
public final class SecurityUtil {
    private static final String SECRET = "LaporSampah-2026-SecretKey";
    private static final long TOKEN_TTL_MS = 7L * 24 * 60 * 60 * 1000;

    private SecurityUtil() {}

    public static class TokenInfo {
        public final int idUser;
        public final String role;

        TokenInfo(int idUser, String role) {
            this.idUser = idUser;
            this.role = role;
        }
    }

    public static String hashPassword(String plain) {
        byte[] salt = new byte[8];
        new SecureRandom().nextBytes(salt);
        String saltHex = toHex(salt);
        return saltHex + "$" + sha256(saltHex + plain);
    }

    public static boolean verifyPassword(String plain, String stored) {
        if (plain == null || stored == null) return false;
        int idx = stored.indexOf('$');
        if (idx <= 0) return false;
        String saltHex = stored.substring(0, idx);
        String hash = stored.substring(idx + 1);
        return hash.equals(sha256(saltHex + plain));
    }

    public static String createToken(int idUser, String role) {
        long expiry = System.currentTimeMillis() + TOKEN_TTL_MS;
        String payload = idUser + ":" + role + ":" + expiry;
        String encoded = Base64.encodeToString(payload.getBytes(StandardCharsets.UTF_8),
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        return encoded + "." + sha256(payload + SECRET);
    }

    public static TokenInfo verifyToken(String token) {
        if (token == null || token.isEmpty()) return null;
        int dot = token.lastIndexOf('.');
        if (dot <= 0) return null;
        try {
            String encoded = token.substring(0, dot);
            String signature = token.substring(dot + 1);
            String payload = new String(Base64.decode(encoded, Base64.URL_SAFE), StandardCharsets.UTF_8);
            if (!sha256(payload + SECRET).equals(signature)) return null;
            String[] parts = payload.split(":");
            if (parts.length != 3) return null;
            long expiry = Long.parseLong(parts[2]);
            if (System.currentTimeMillis() > expiry) return null;
            return new TokenInfo(Integer.parseInt(parts[0]), parts[1]);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
