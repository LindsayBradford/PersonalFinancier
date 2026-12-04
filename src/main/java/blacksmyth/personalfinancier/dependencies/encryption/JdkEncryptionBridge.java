/**
 * Copyright (c) 2012, Lindsay Bradford and other Contributors.
 * All rights reserved.
 * 
 * This program and the accompanying materials  are made available 
 * under the terms of the BSD 3-Clause licence  which accompanies 
 * this distribution, and is available at
 * http://opensource.org/licenses/BSD-3-Clause
 */

package blacksmyth.personalfinancier.dependencies.encryption;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

import org.apache.commons.codec.binary.Hex;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import blacksmyth.general.ByteUtilities;

/**
 * A class implementing the 'Concrete Implementor class' of the Bridge pattern, allowing a bridge 
 * of all needed functionality between the application and the AES-256 encryption supplied by the JDK.
 * <p>
 * Content is written in the current format:
 * <pre>
 * magic(8) | version(1) | kdfId(1) | iterations(4) | salt(32) | nonce(12) | ciphertext | GCM tag(16)
 * </pre>
 * where everything before the ciphertext is the header, authenticated as GCM additional data.
 * The key is derived with PBKDF2-HMAC-SHA256.
 */

final class JdkEncryptionBridge implements IEncryptionBridge {
  
  private static final Logger LOG = LogManager.getLogger(JdkEncryptionBridge.class);

  /**
   * Implemented as a singleton, in keeping with the other bridges.
   */
  private static JdkEncryptionBridge instance;
  
  public static synchronized JdkEncryptionBridge getInstance() {
    if (instance == null) {
      instance = new JdkEncryptionBridge();
    }
    return instance;
  }
  
  protected JdkEncryptionBridge() {}
  
  @Override
  @Deprecated
  public String encrypt(char[] password, String content) {
    return Hex.encodeHexString(
        encrypt(
            password, 
            ByteUtilities.stringToBytes(
                content
            )
        )
    );
  }
  
  @Override
  public byte[] encrypt(char[] password, byte[] content) {
    LOG.info("Encrypting content against password supplied");

    byte[] salt  = AESBuilder.buildRandomByteArray(AESBuilder.SALT_BYTES);
    byte[] nonce = AESBuilder.buildRandomByteArray(AESBuilder.NONCE_BYTES);
    byte[] header = AESBuilder.buildHeader(AESBuilder.PBKDF2_SHA256_ITERATIONS, salt, nonce);

    try {
      byte[] key = AESBuilder.buildKey(AESBuilder.PBKDF2_SHA256, password, salt, AESBuilder.PBKDF2_SHA256_ITERATIONS);
      
      Cipher cipher = Cipher.getInstance(AESBuilder.GCM_TRANSFORMATION);
      cipher.init(
          Cipher.ENCRYPT_MODE, 
          new SecretKeySpec(key, AESBuilder.KEY_ALGORITHM), 
          new GCMParameterSpec(AESBuilder.TAG_BITS, nonce)
      );
      Arrays.fill(key, (byte) 0);
      cipher.updateAAD(header);
      
      byte[] encryptedContent = cipher.doFinal(content);
      
      return ByteBuffer.allocate(header.length + encryptedContent.length)
          .put(header)
          .put(encryptedContent)
          .array();
    } catch (GeneralSecurityException e) {
      // The algorithms used are mandatory in every JDK, so this is not an expected failure.
      throw new IllegalStateException("Encryption failed", e);
    }
  }
  
  @Override
  @Deprecated
  public String decrypt(char[] password, String content) {
    try {
      return ByteUtilities.bytesToString(
          decrypt(
              password, 
              Hex.decodeHex(
                  content
              )
          )
      );
    } catch (Exception e) {
      // TODO: handle
    }
    return null;
  }

  @Override
  public byte[] decrypt(char[] password, byte[] content) {
    LOG.info("Decrypting content against password supplied");
    
    if (content == null) {
      return null;
    }
    
    if (!AESBuilder.hasMagic(content)) {
      LOG.warn("Content is not in a recognised encrypted file format");
      return null;
    }
    
    if (content.length < AESBuilder.HEADER_BYTES + AESBuilder.TAG_BYTES) {
      LOG.warn("Content is too short to be a valid encrypted file");
      return null;
    }
    
    ByteBuffer buffer = ByteBuffer.wrap(content);
    
    buffer.position(AESBuilder.MAGIC.length);
    int version = Byte.toUnsignedInt(buffer.get());
    int kdfId = Byte.toUnsignedInt(buffer.get());
    int iterations = buffer.getInt();
    
    if (version != AESBuilder.FORMAT_VERSION || kdfId != AESBuilder.KDF_ID_PBKDF2_SHA256) {
      LOG.warn("Unsupported encrypted file format: version [{}], kdf [{}]", version, kdfId);
      return null;
    }
    
    if (iterations < 1 || iterations > AESBuilder.MAX_ACCEPTED_ITERATIONS) {
      LOG.warn("Unacceptable key derivation iteration count [{}]", iterations);
      return null;
    }
    
    byte[] salt = new byte[AESBuilder.SALT_BYTES];
    buffer.get(salt);
    
    byte[] nonce = new byte[AESBuilder.NONCE_BYTES];
    buffer.get(nonce);

    try {
      byte[] key = AESBuilder.buildKey(AESBuilder.PBKDF2_SHA256, password, salt, iterations);
      
      Cipher cipher = Cipher.getInstance(AESBuilder.GCM_TRANSFORMATION);
      cipher.init(
          Cipher.DECRYPT_MODE, 
          new SecretKeySpec(key, AESBuilder.KEY_ALGORITHM), 
          new GCMParameterSpec(AESBuilder.TAG_BITS, nonce)
      );
      Arrays.fill(key, (byte) 0);
      cipher.updateAAD(content, 0, AESBuilder.HEADER_BYTES);
      
      return cipher.doFinal(content, AESBuilder.HEADER_BYTES, content.length - AESBuilder.HEADER_BYTES);
    } catch (GeneralSecurityException e) {
      // Includes the tag mismatch (AEADBadTagException) that a wrong password or tampered file causes.
      LOG.warn(e);
      return null;
    }
  }

}

final class AESBuilder {
  private static final SecureRandom RANDOM = new SecureRandom();

  public static final String KEY_ALGORITHM = "AES";
  public static final int KEY_BITS = 256;
  
  public static final byte[] MAGIC = "PFAESGCM".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
  public static final int FORMAT_VERSION = 1;
  public static final int KDF_ID_PBKDF2_SHA256 = 1;
  
  public static final String PBKDF2_SHA256 = "PBKDF2WithHmacSHA256";
  public static final int PBKDF2_SHA256_ITERATIONS = 600_000;
  public static final int MAX_ACCEPTED_ITERATIONS = 10_000_000;

  public static final int SALT_BYTES = 32;
  public static final int NONCE_BYTES = 12;
  public static final int TAG_BITS = 128;
  public static final int TAG_BYTES = TAG_BITS / Byte.SIZE;
  
  public static final String GCM_TRANSFORMATION = "AES/GCM/NoPadding";

  // magic + version + kdfId + iterations + salt + nonce
  public static final int HEADER_BYTES = MAGIC.length + 1 + 1 + Integer.BYTES + SALT_BYTES + NONCE_BYTES;

  public static boolean hasMagic(byte[] content) {
    return content.length >= MAGIC.length && 
        Arrays.equals(Arrays.copyOfRange(content, 0, MAGIC.length), MAGIC);
  }
  
  public static byte[] buildHeader(int iterations, byte[] salt, byte[] nonce) {
    return ByteBuffer.allocate(HEADER_BYTES)
        .put(MAGIC)
        .put((byte) FORMAT_VERSION)
        .put((byte) KDF_ID_PBKDF2_SHA256)
        .putInt(iterations)
        .put(salt)
        .put(nonce)
        .array();
  }

  /**
   * Builds a hashed key from the supplied password and salt.
   */
  public static byte[] buildKey(String algorithm, char[] password, byte[] salt, int iterations) 
      throws GeneralSecurityException {
    PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
    try {
      return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
    } finally {
      spec.clearPassword();
    }
  }

  public static byte[] buildRandomByteArray(int arraySize) {
    byte[] array = new byte[arraySize];
    
    RANDOM.nextBytes(array);
    
    return array;
  }
}
