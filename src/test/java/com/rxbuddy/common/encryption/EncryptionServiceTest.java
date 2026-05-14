package com.rxbuddy.common.encryption;

import com.rxbuddy.common.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Encryption Service Tests")
class EncryptionServiceTest {

    private EncryptionService encryptionService;
    private String testEncryptionKey;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        AppProperties.Encryption encryption = new AppProperties.Encryption();
        encryption.setAlgorithm("AES/GCM/NoPadding");
        encryption.setMasterKey("test-master-key-for-unit-tests!");
        appProperties.setEncryption(encryption);

        encryptionService = new EncryptionService(appProperties);
        testEncryptionKey = EncryptionService.generateEncryptionKey();
    }

    @Test
    @DisplayName("Should encrypt and decrypt a phone number correctly")
    void shouldEncryptAndDecryptPhone() {
        String phone = "9876543210";

        String encrypted = encryptionService.encrypt(phone, testEncryptionKey);
        String decrypted = encryptionService.decrypt(encrypted, testEncryptionKey);

        assertNotNull(encrypted);
        assertNotEquals(phone, encrypted);
        assertEquals(phone, decrypted);
    }

    @Test
    @DisplayName("Should encrypt and decrypt email correctly")
    void shouldEncryptAndDecryptEmail() {
        String email = "pharmacy@rxbuddy.com";

        String encrypted = encryptionService.encrypt(email, testEncryptionKey);
        String decrypted = encryptionService.decrypt(encrypted, testEncryptionKey);

        assertEquals(email, decrypted);
    }

    @Test
    @DisplayName("Should produce different ciphertext for same plaintext (random IV)")
    void shouldProduceDifferentCiphertext() {
        String plaintext = "9876543210";

        String encrypted1 = encryptionService.encrypt(plaintext, testEncryptionKey);
        String encrypted2 = encryptionService.encrypt(plaintext, testEncryptionKey);

        assertNotEquals(encrypted1, encrypted2, "Same plaintext should produce different ciphertext due to random IV");
    }

    @Test
    @DisplayName("Should handle null plaintext gracefully")
    void shouldHandleNullPlaintext() {
        assertNull(encryptionService.encrypt(null, testEncryptionKey));
        assertNull(encryptionService.decrypt(null, testEncryptionKey));
    }

    @Test
    @DisplayName("Should fail decryption with wrong key")
    void shouldFailWithWrongKey() {
        String plaintext = "sensitive-data";
        String encrypted = encryptionService.encrypt(plaintext, testEncryptionKey);

        String wrongKey = EncryptionService.generateEncryptionKey();

        assertThrows(RuntimeException.class, () ->
                encryptionService.decrypt(encrypted, wrongKey));
    }

    @Test
    @DisplayName("Should handle Unicode text")
    void shouldHandleUnicodeText() {
        String address = "123 मुख्य सड़क, पुणे";

        String encrypted = encryptionService.encrypt(address, testEncryptionKey);
        String decrypted = encryptionService.decrypt(encrypted, testEncryptionKey);

        assertEquals(address, decrypted);
    }

    @Test
    @DisplayName("Should generate unique encryption keys")
    void shouldGenerateUniqueKeys() {
        String key1 = EncryptionService.generateEncryptionKey();
        String key2 = EncryptionService.generateEncryptionKey();

        assertNotEquals(key1, key2);
        assertNotNull(key1);
        assertFalse(key1.isEmpty());
    }

    @Test
    @DisplayName("Should produce consistent SHA-256 hash")
    void shouldProduceConsistentHash() {
        String value = "9876543210";

        String hash1 = encryptionService.hash(value);
        String hash2 = encryptionService.hash(value);

        assertEquals(hash1, hash2);
        assertEquals(64, hash1.length()); // SHA-256 produces 64 hex chars
    }

    @Test
    @DisplayName("Should produce different hashes for different values")
    void shouldProduceDifferentHashes() {
        String hash1 = encryptionService.hash("9876543210");
        String hash2 = encryptionService.hash("9876543211");

        assertNotEquals(hash1, hash2);
    }

    @Test
    @DisplayName("Should handle null hash gracefully")
    void shouldHandleNullHash() {
        assertNull(encryptionService.hash(null));
    }
}
