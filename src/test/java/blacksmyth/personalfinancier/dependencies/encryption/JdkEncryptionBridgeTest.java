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

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;

import java.util.Arrays;
import java.util.HexFormat;

import org.junit.BeforeClass;
import org.junit.Test;

public class JdkEncryptionBridgeTest {
  
  private static IEncryptionBridge testBridge;

  final String STRING_CONTENT = "yippySkippy!";
  final byte[] BINARY_CONTENT = { 0,1,2,3,4,5,6,7 };
  final byte[] BINARY_CONTENT_TRAILING_ZEROES = { 7,6,5,0,0 };

  final char[] VALID_PASSWORD = "hereIsThePassword".toCharArray();
  final char[] INVALID_PASSWORD = "hereIsTheBorkedPassword".toCharArray();
  
  // Content in the format used up to version 0.6: salt(32) | iv(16) | AES-256-CBC ciphertext, with no magic header. 
  // That format is no longer supported.
  final char[] LEGACY_PASSWORD = "legacyFixturePassword".toCharArray();
  final String LEGACY_CONTENT_HEX = 
      "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20" +
      "65666768696a6b6c6d6e6f7071727374" +
      "50a83a0ef398e53abe21ab79d73c918c5e1752460eaf9e811c8b8be7a575f81d";
  
  @BeforeClass
  public static void testSetup() {
    testBridge = new JdkEncryptionBridge();
  }
  
  @Test
  public void EncryptDecrypt_StringContent_SuccessfulDecryption() {
    
    String encryptedContent = 
        testBridge.encrypt(
            VALID_PASSWORD, 
            STRING_CONTENT
        );

    String decryptedContent = 
        testBridge.decrypt(
            VALID_PASSWORD, 
            encryptedContent
         );
    
    
    assertThat(decryptedContent, is(STRING_CONTENT));
  }
  
  @Test
  public void EncryptDecrypt_BinaryContent_SuccessfulDecryption() {

    byte[] encryptedContent = 
        testBridge.encrypt(
            VALID_PASSWORD, 
            BINARY_CONTENT
        );

    byte[] decryptedContent = 
        testBridge.decrypt(
            VALID_PASSWORD, 
            encryptedContent
         );

    
    assertThat(decryptedContent, is(BINARY_CONTENT));
  }

  @Test
  public void EncryptDecrypt_BinaryContentEndingInZeroes_ContentPreserved() {

    byte[] decryptedContent = 
        testBridge.decrypt(
            VALID_PASSWORD, 
            testBridge.encrypt(
                VALID_PASSWORD, 
                BINARY_CONTENT_TRAILING_ZEROES
            )
         );

    assertThat(decryptedContent, is(BINARY_CONTENT_TRAILING_ZEROES));
  }

  @Test
  public void EncryptDecrypt_EmptyContent_SuccessfulDecryption() {

    byte[] decryptedContent = 
        testBridge.decrypt(
            VALID_PASSWORD, 
            testBridge.encrypt(
                VALID_PASSWORD, 
                new byte[0]
            )
         );

    assertThat(decryptedContent, is(new byte[0]));
  }
  
  @Test
  public void EncryptDecrypt_StringContent_UnsuccessfulDecryption() {
    
    String encryptedContent = 
        testBridge.encrypt(
            VALID_PASSWORD, 
            STRING_CONTENT
        );

    String decryptedContent = 
        testBridge.decrypt(
            INVALID_PASSWORD, 
            encryptedContent
         );
    
    assertThat(decryptedContent, is(""));
  }
  
  @Test
  public void EncryptDecrypt_BinaryContent_UnsuccessfulDecryption() {

    byte[] encryptedContent = 
        testBridge.encrypt(
            VALID_PASSWORD, 
            BINARY_CONTENT
        );

    byte[] decryptedContent = 
        testBridge.decrypt(
            INVALID_PASSWORD, 
            encryptedContent
         );
    
    assertThat(decryptedContent, is(nullValue()));
  }

  @Test
  public void Decrypt_TamperedHeader_DecryptsToNull() {
    byte[] encryptedContent = testBridge.encrypt(VALID_PASSWORD, BINARY_CONTENT);
    
    // flip a bit in the salt.
    encryptedContent[AESBuilder.MAGIC.length + 6] ^= 1;
    
    assertThat(testBridge.decrypt(VALID_PASSWORD, encryptedContent), is(nullValue()));
  }

  @Test
  public void Decrypt_TamperedCiphertext_DecryptsToNull() {
    byte[] encryptedContent = testBridge.encrypt(VALID_PASSWORD, BINARY_CONTENT);
    
    encryptedContent[AESBuilder.HEADER_BYTES] ^= 1;
    
    assertThat(testBridge.decrypt(VALID_PASSWORD, encryptedContent), is(nullValue()));
  }

  @Test
  public void Decrypt_TruncatedContent_DecryptsToNull() {
    byte[] encryptedContent = testBridge.encrypt(VALID_PASSWORD, BINARY_CONTENT);
    
    assertThat(testBridge.decrypt(VALID_PASSWORD, Arrays.copyOf(encryptedContent, 20)), is(nullValue()));
    assertThat(
        testBridge.decrypt(VALID_PASSWORD, Arrays.copyOf(encryptedContent, AESBuilder.HEADER_BYTES + 4)), 
        is(nullValue())
    );
  }

  @Test
  public void Decrypt_NullContent_DecryptsToNull() {
    assertThat(testBridge.decrypt(VALID_PASSWORD, (byte[]) null), is(nullValue()));
  }

  @Test
  public void Decrypt_UnsupportedLegacyFormatContent_DecryptsToNull() {
    byte[] decryptedContent = 
        testBridge.decrypt(
            LEGACY_PASSWORD, 
            HexFormat.of().parseHex(LEGACY_CONTENT_HEX)
        );

    assertThat(decryptedContent, is(nullValue()));
  }
}
