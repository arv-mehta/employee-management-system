package com.force.employee_management.employee.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveFieldEncryptionServiceTest {

    private final SensitiveFieldEncryptionService encryptionService =
            new SensitiveFieldEncryptionService("test-only-bank-encryption-key");

    @Test
    void encryptsValuesWithRandomizedAuthenticatedCiphertext() {
        String plaintext = "123456789012";

        String firstCiphertext = encryptionService.encrypt(plaintext);
        String secondCiphertext = encryptionService.encrypt(plaintext);

        assertNotEquals(plaintext, firstCiphertext);
        assertNotEquals(firstCiphertext, secondCiphertext);
        assertEquals(plaintext, encryptionService.decrypt(firstCiphertext));
    }

    @Test
    void rejectsTamperedCiphertext() {
        String encrypted = encryptionService.encrypt("ABCDE1234F");
        String tampered = encrypted.substring(0, encrypted.length() - 1) + "A";

        assertThrows(IllegalStateException.class, () -> encryptionService.decrypt(tampered));
    }

    @Test
    void preservesNullOptionalValues() {
        assertTrue(encryptionService.encrypt(null) == null);
        assertTrue(encryptionService.decrypt(null) == null);
    }
}
