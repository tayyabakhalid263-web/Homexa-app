package com.homexa.app.utils;

import android.os.Build;
import android.util.Base64;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Turns a password into a safe "hash" and checks passwords later.
 *
 * A hash is a scrambled version of the password that cannot be turned back
 * into the real password. We only ever store the hash, never the password.
 *
 * Method used: PBKDF2 (a standard, slow, password-hashing method built into Android)
 * together with a random "salt" (random extra data) for every user.
 */
public final class PasswordHelper {

    /** Length of the random salt in bytes. */
    private static final int SALT_BYTES = 16;

    /**
     * How many times the scrambling is repeated. A high number makes it slow for
     * hackers who try millions of guesses, but still quick enough for one login.
     */
    private static final int ITERATIONS = 120000;

    private static final String ALGORITHM_SHA256 = "PBKDF2WithHmacSHA256";
    // Android 7.x (API 24 and 25) does not have the SHA256 version, so we use SHA1 there.
    private static final String ALGORITHM_SHA1 = "PBKDF2WithHmacSHA1";

    private PasswordHelper() {
        // No instances.
    }

    /** Creates a new random salt and returns it as text, ready to store in the database. */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    /**
     * Hashes a password with the given salt.
     *
     * The result looks like:  PBKDF2WithHmacSHA256$120000$ab12cd...
     * It remembers which method and how many repeats were used, so passwords
     * can still be checked correctly even if we change these settings later.
     */
    public static String hashPassword(String password, String saltBase64) {
        String algorithm = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? ALGORITHM_SHA256
                : ALGORITHM_SHA1;
        byte[] hash = derive(password, saltBase64, algorithm, ITERATIONS);
        return algorithm + "$" + ITERATIONS + "$" + Base64.encodeToString(hash, Base64.NO_WRAP);
    }

    /**
     * Checks if a typed password matches a stored hash.
     * (This will be used by the Login screen in the next step.)
     */
    public static boolean verifyPassword(String password, String storedHash, String saltBase64) {
        if (password == null || storedHash == null || saltBase64 == null) {
            return false;
        }
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3) {
            return false;
        }
        try {
            String algorithm = parts[0];
            int iterations = Integer.parseInt(parts[1]);
            if ((!ALGORITHM_SHA256.equals(algorithm) && !ALGORITHM_SHA1.equals(algorithm))
                    || iterations < 1 || iterations > 2000000) return false;
            byte[] expected = Base64.decode(parts[2], Base64.NO_WRAP);
            byte[] actual = derive(password, saltBase64, algorithm, iterations);
            // MessageDigest.isEqual compares in constant time, which stops "timing attacks".
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Damaged stored value: a bad number, bad Base64 text, or an unknown method name.
            // A password check must never crash, so the answer is simply "not correct".
            return false;
        }
    }

    /** The actual PBKDF2 calculation. */
    private static byte[] derive(String password, String saltBase64, String algorithm, int iterations) {
        byte[] salt = Base64.decode(saltBase64, Base64.NO_WRAP);
        int keyBits = ALGORITHM_SHA256.equals(algorithm) ? 256 : 160;
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available on this device", e);
        } finally {
            // Wipe the password copy from memory.
            spec.clearPassword();
        }
    }
}
