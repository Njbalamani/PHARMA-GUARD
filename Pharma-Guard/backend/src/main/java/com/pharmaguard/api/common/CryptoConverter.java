package com.pharmaguard.api.common;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-GCM field encryption for sensitive patient/reporter/narrative data at rest.
 * The key is supplied via the ENCRYPTION_KEY environment variable (base64, 32 bytes).
 * A development default is used only when the variable is absent.
 */
@Slf4j
@Converter
public class CryptoConverter implements AttributeConverter<String, String> {

    private static final String DEV_KEY = "UGhhcm1hR3VhcmREZXZFbmNyeXB0aW9uS2V5MzJCeSE=";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final byte[] KEY = resolveKey();

    private static byte[] resolveKey() {
        String configured = System.getenv("ENCRYPTION_KEY");
        if (configured == null || configured.isBlank()) {
            configured = System.getProperty("pharmaguard.encryption-key", DEV_KEY);
        }
        byte[] decoded = Base64.getDecoder().decode(configured);
        if (decoded.length != 32) {
            throw new IllegalStateException("ENCRYPTION_KEY must decode to exactly 32 bytes");
        }
        return decoded;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return "enc:v1:" + Base64.getEncoder().encodeToString(combined);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to encrypt sensitive field", ex);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return dbData;
        }
        if (!dbData.startsWith("enc:v1:")) {
            return dbData;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(dbData.substring("enc:v1:".length()));
            byte[] iv = new byte[IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            byte[] ciphertext = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, IV_LENGTH, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.error("Unable to decrypt sensitive field; check ENCRYPTION_KEY configuration");
            throw new IllegalStateException("Unable to decrypt sensitive field", ex);
        }
    }
}
