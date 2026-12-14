package standnote_backend.email.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import standnote_backend.email.config.EmailProperties;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encrypts and decrypts transient email outbox payloads (OTPs / raw links)
 * using AES-256-GCM with a fresh 96-bit random IV per encryption.
 */
@Service
@RequiredArgsConstructor
public class EmailPayloadCryptoService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;

    private final EmailProperties emailProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    public String encrypt(String plaintext) {
        if (plaintext == null) {
            return null;
        }
        try {
            SecretKey key = resolveKey();
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt email delivery payload", ex);
        }
    }

    public String decrypt(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }
        try {
            SecretKey key = resolveKey();
            byte[] decoded = Base64.getDecoder().decode(encoded);
            if (decoded.length <= GCM_IV_LENGTH) {
                throw new IllegalStateException("Corrupted encrypted email payload");
            }

            ByteBuffer buffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[GCM_IV_LENGTH];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt email delivery payload", ex);
        }
    }

    private SecretKey resolveKey() throws Exception {
        String configured = emailProperties.getDelivery().getPayloadEncryptionKey();
        if (configured == null || configured.isBlank()) {
            throw new IllegalStateException("EMAIL_PAYLOAD_ENCRYPTION_KEY must be configured");
        }
        byte[] keyBytes;
        try {
            byte[] decoded = Base64.getDecoder().decode(configured.trim());
            if (decoded.length == 32) {
                keyBytes = decoded;
            } else {
                keyBytes = MessageDigest.getInstance("SHA-256")
                        .digest(configured.trim().getBytes(StandardCharsets.UTF_8));
            }
        } catch (IllegalArgumentException ignored) {
            keyBytes = MessageDigest.getInstance("SHA-256")
                    .digest(configured.trim().getBytes(StandardCharsets.UTF_8));
        }
        return new SecretKeySpec(keyBytes, "AES");
    }
}
