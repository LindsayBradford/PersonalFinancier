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

/**
 * An interface defining the 'Abstraction' of the Bridge pattern, allowing a bridge 
 * of all needed functionality between the application and some AES-256 encryption library.
 */

public interface IEncryptionBridge {
  
  /**
   * Encrypts the string content using supplied password. 
   * @param password
   * @param content
   * @return AES-256 encrypted content.
   */
  public String encrypt(char[] password, String content);

  /**
   * Decrypts the string content using the supplied password.
   * @param password
   * @param content
   * @return decrypted content.
   */
  public String decrypt(char[] password, String content);
  
  /**
   * Encrypts the binary content using supplied password. 
   * @param password
   * @param content
   * @return AES-256 encrypted content.
   */
  public byte[] encrypt(char[] password, byte[] content);

  /**
   * Decrypts the binary content using the supplied password.
   * @param password
   * @param content
   * @return decrypted content, or null if the content could not be decrypted with the password supplied.
   */
  public byte[] decrypt(char[] password, byte[] content);
  
  default String getName() {
    return this.getClass().getSimpleName();
  }
}
