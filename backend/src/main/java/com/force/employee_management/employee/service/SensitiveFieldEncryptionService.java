package com.force.employee_management.employee.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class SensitiveFieldEncryptionService {

    private static final String VERSION_PREFIX = "v1:";
    private static final int NONCE_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int KEY_LENGTH_BYTES = 32;

    private final SecretKeySpec key;
    private final SecureRandom secureRandom = new SecureRandom();

    public SensitiveFieldEncryptionService(
            @Value("${app.bank-details.encryption-key}") String secret
    ) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Bank details encryption key must be configured");
        }

        try {
            byte[] keyBytes = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(keyBytes, 0, KEY_LENGTH_BYTES, "AES");
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not initialize bank details encryption", ex);
        }
    }

    public String encrypt(String value) {
        if (value == null) {
            return null;
        }

        try {
            byte[] nonce = new byte[NONCE_LENGTH_BYTES];
            secureRandom.nextBytes(nonce);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = ByteBuffer.allocate(nonce.length + ciphertext.length)
                    .put(nonce)
                    .put(ciphertext)
                    .array();

            return VERSION_PREFIX + Base64.getEncoder().encodeToString(encrypted);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not encrypt bank details", ex);
        }
    }

    public String decrypt(String value) {
        if (value == null) {
            return null;
        }
        if (!value.startsWith(VERSION_PREFIX)) {
            throw new IllegalStateException("Stored bank details use an unsupported encryption format");
        }

        try {
            byte[] encrypted = Base64.getDecoder().decode(value.substring(VERSION_PREFIX.length()));
            if (encrypted.length <= NONCE_LENGTH_BYTES) {
                throw new IllegalStateException("Stored bank details are invalid");
            }

            ByteBuffer buffer = ByteBuffer.wrap(encrypted);
            byte[] nonce = new byte[NONCE_LENGTH_BYTES];
            buffer.get(nonce);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Could not decrypt bank details", ex);
        }
    }
}
