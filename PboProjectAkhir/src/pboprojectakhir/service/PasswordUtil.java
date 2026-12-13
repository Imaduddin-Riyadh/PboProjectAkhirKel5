package pboprojectakhir.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Utilitas hashing password SHA-256 bersalt dengan verifikasi waktu konstan.
 */
public final class PasswordUtil {
    private static final String PREFIX = "sha256$";
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {}

    public static String hash(String plain) {
        if (plain == null) {
            throw new IllegalArgumentException("Password tidak boleh null.");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        String saltHex = toHex(salt);
        String digestHex = sha256Hex(saltHex + ":" + plain);
        return PREFIX + saltHex + "$" + digestHex;
    }

    public static boolean matches(String plain, String stored) {
        if (plain == null || stored == null || stored.isEmpty()) {
            return false;
        }
        if (isHashed(stored)) {
            String[] parts = stored.split("\\$", -1);
            if (parts.length != 3 || !"sha256".equals(parts[0])
                    || parts[1].length() != SALT_BYTES * 2 || parts[2].length() != 64) {
                return false;
            }
            String expected = sha256Hex(parts[1] + ":" + plain);
            String actual = parts[2].toLowerCase(Locale.ROOT);
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    actual.getBytes(StandardCharsets.UTF_8)
            );
        }
        // Fallback sementara untuk baris password plaintext warisan sebelum dimigrasi.
        return MessageDigest.isEqual(
                plain.getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma SHA-256 tidak tersedia.", e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            chars[i * 2] = HEX[v >>> 4];
            chars[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(chars);
    }
}
