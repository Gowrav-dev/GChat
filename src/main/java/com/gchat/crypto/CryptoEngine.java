package com.gchat.crypto;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public class CryptoEngine {

    private static final String RSA_ALGORITHM = "RSA";
    private static final String RSA_TRANSFORMATION = "RSA/ECB/PKCS1Padding";
    
    private static final String AES_ALGORITHM = "AES";
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int AES_KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12; // 12 bytes standard IV for GCM
    private static final int GCM_TAG_LENGTH = 128; // 128 bits authentication tag

    /**
     * Generates a new RSA-2048 key pair.
     */
    public static KeyPair generateRSAKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance(RSA_ALGORITHM);
        keyPairGen.initialize(2048);
        return keyPairGen.generateKeyPair();
    }

    /**
     * Converts a PublicKey to its Base64 string representation.
     */
    public static String publicKeyToString(PublicKey publicKey) {
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    /**
     * Restores a PublicKey from its Base64 string representation.
     */
    public static PublicKey stringToPublicKey(String keyStr) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(keyStr);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance(RSA_ALGORITHM);
        return keyFactory.generatePublic(spec);
    }

    /**
     * Generates a random AES-256 key.
     */
    public static SecretKey generateAESKey() throws NoSuchAlgorithmException {
        KeyGenerator keyGen = KeyGenerator.getInstance(AES_ALGORITHM);
        keyGen.init(AES_KEY_SIZE);
        return keyGen.generateKey();
    }

    /**
     * Encrypts an AES key using the recipient's RSA public key.
     */
    public static byte[] encryptAESKeyWithRSA(SecretKey aesKey, PublicKey recipientPublicKey) throws Exception {
        Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, recipientPublicKey);
        return cipher.doFinal(aesKey.getEncoded());
    }

    /**
     * Decrypts an AES key using the local RSA private key.
     */
    public static SecretKey decryptAESKeyWithRSA(byte[] encryptedAesKey, PrivateKey localPrivateKey) throws Exception {
        Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, localPrivateKey);
        byte[] aesKeyBytes = cipher.doFinal(encryptedAesKey);
        return new SecretKeySpec(aesKeyBytes, AES_ALGORITHM);
    }

    /**
     * Encrypts cleartext using AES-GCM with a random IV.
     * Returns a combined byte array: [12-byte IV] + [ciphertext].
     */
    public static byte[] encryptAESGCM(String cleartext, SecretKey aesKey) throws Exception {
        byte[] iv = new byte[GCM_IV_LENGTH];
        SecureRandom random = new SecureRandom();
        random.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, spec);
        
        byte[] ciphertext = cipher.doFinal(cleartext.getBytes("UTF-8"));
        
        // Combine IV and Ciphertext
        byte[] combined = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
        
        return combined;
    }

    /**
     * Decrypts combined payload [12-byte IV] + [ciphertext] using AES-GCM.
     */
    public static String decryptAESGCM(byte[] combinedPayload, SecretKey aesKey) throws Exception {
        if (combinedPayload.length < GCM_IV_LENGTH) {
            throw new IllegalArgumentException("Payload too short; missing IV.");
        }

        byte[] iv = new byte[GCM_IV_LENGTH];
        byte[] ciphertext = new byte[combinedPayload.length - GCM_IV_LENGTH];
        
        System.arraycopy(combinedPayload, 0, iv, 0, GCM_IV_LENGTH);
        System.arraycopy(combinedPayload, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, aesKey, spec);
        
        byte[] cleartextBytes = cipher.doFinal(ciphertext);
        return new String(cleartextBytes, "UTF-8");
    }

    /**
     * Direct E2E Encryption wrapper: Encrypts data for a recipient.
     * Returns EncryptedResult containing Base64 encoded encrypted AES key and Base64 ciphertext.
     */
    public static EncryptedResult encryptForPeer(String cleartext, PublicKey peerPublicKey) throws Exception {
        SecretKey aesKey = generateAESKey();
        byte[] encryptedAesKey = encryptAESKeyWithRSA(aesKey, peerPublicKey);
        byte[] ciphertextBytes = encryptAESGCM(cleartext, aesKey);

        String encKeyBase64 = Base64.getEncoder().encodeToString(encryptedAesKey);
        String ciphertextBase64 = Base64.getEncoder().encodeToString(ciphertextBytes);

        return new EncryptedResult(encKeyBase64, ciphertextBase64);
    }

    /**
     * Direct E2E Decryption wrapper: Decrypts message using local private key.
     */
    public static String decryptFromPeer(String encKeyBase64, String ciphertextBase64, PrivateKey localPrivateKey) throws Exception {
        byte[] encryptedAesKey = Base64.getDecoder().decode(encKeyBase64);
        byte[] ciphertextBytes = Base64.getDecoder().decode(ciphertextBase64);

        SecretKey aesKey = decryptAESKeyWithRSA(encryptedAesKey, localPrivateKey);
        return decryptAESGCM(ciphertextBytes, aesKey);
    }

    public static class EncryptedResult {
        public final String encryptedKeyBase64;
        public final String ciphertextBase64;

        public EncryptedResult(String encryptedKeyBase64, String ciphertextBase64) {
            this.encryptedKeyBase64 = encryptedKeyBase64;
            this.ciphertextBase64 = ciphertextBase64;
        }
    }
}
